import java.util.Properties

plugins {
  alias(appkit.plugins.android.application)
  alias(appkit.plugins.compose.multiplatform)
  alias(appkit.plugins.compose.compiler)
  alias(appkit.plugins.kotlin.serialization)
  alias(libs.plugins.screenshot)
  alias(appkit.plugins.baselineprofile)
}

// Compose HotSwan hot reload is opt-in (-Photswan=true). Applied unconditionally it rewrites the
// DevDebug classes with interpreter hooks, which crash the layoutlib screenshot-test JVM
// ("Interpreter.dispatch called before the runtime was initialized").
if (providers.gradleProperty("hotswan").orNull == "true") {
  apply(plugin = "com.github.skydoves.compose.hotswan.compiler")
}

kotlin { jvmToolchain(21) }

// Release signing, from the untracked secret.properties at the repo root. Without it the release
// build is left unsigned rather than failing.
val signingProps =
  Properties().apply {
    rootProject.file("secret.properties").takeIf { it.exists() }?.inputStream()?.use(::load)
  }

// ABI split for release APK builds only: llama.cpp is arm64-v8a there, while debug and benchmark
// builds keep x86_64 for emulators. -PenableAbiSplits overrides.
val enableAbiSplits =
  providers
    .gradleProperty("enableAbiSplits")
    .map { it.toBoolean() }
    .orElse(
      gradle.startParameter.taskNames
        .map { it.substringAfterLast(':') }
        .let { tasks ->
          tasks.any { it.matches(Regex("(assemble|package|install)(Git|Prod)?Release")) } &&
            tasks.none { task ->
              listOf("bundle", "debug", "benchmark", "nonMinified", "BaselineProfile").any {
                task.contains(it, ignoreCase = true)
              }
            }
        }
    )
    .get()

android {
  experimentalProperties["android.experimental.enableScreenshotTest"] = true
  namespace = libs.versions.nameSpace.get()
  compileSdk {
    version =
      release(libs.versions.compileSdk.get().toInt()) {
        minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
      }
  }
  buildToolsVersion = libs.versions.buildTools.get()
  // Without it AGP cannot find the strip tool, and llama.cpp ships with 60 MB of debug symbols.
  ndkVersion = libs.versions.ndk.get()

  defaultConfig {
    minSdk = libs.versions.minSdk.get().toInt()
    targetSdk = libs.versions.targetSdk.get().toInt()
    versionCode = libs.versions.versionCode.get().toInt()
    versionName = libs.versions.versionName.get()

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }
  flavorDimensions += "isPlayStoreVersion"
  productFlavors {
    create("Prod") {
      dimension = "isPlayStoreVersion"
      applicationId = libs.versions.appIdProd.get()
      resValue("string", "app_name", libs.versions.releaseAppName.get())
      buildConfigField("boolean", "SELF_UPDATE_ENABLED", "false")
    }
    // The APK on GitHub releases: the Prod app plus the self-updater.
    create("Git") {
      dimension = "isPlayStoreVersion"
      applicationId = libs.versions.appIdProd.get()
      resValue("string", "app_name", libs.versions.releaseAppName.get())
      buildConfigField("boolean", "SELF_UPDATE_ENABLED", "true")
    }
    create("Dev") {
      dimension = "isPlayStoreVersion"
      applicationId = "${libs.versions.appIdProd.get()}.debug"
      resValue("string", "app_name", "${libs.versions.releaseAppName.get()} [D]")
      buildConfigField("boolean", "SELF_UPDATE_ENABLED", "true")
    }
  }
  buildFeatures {
    resValues = true
    // MainActivity reads BuildConfig.DEBUG to gate developer-only UI (the Playground tab).
    buildConfig = true
  }
  signingConfigs {
    create("release") {
      signingProps.getProperty("storeFile")?.let { storeFile = file(it) }
      storePassword = signingProps.getProperty("storePassword")
      keyAlias = signingProps.getProperty("keyAlias")
      keyPassword = signingProps.getProperty("keyPassword")
    }
  }
  buildTypes {
    getByName("release") {
      if (signingProps.getProperty("storeFile") != null) {
        signingConfig = signingConfigs.getByName("release")
      }
      // The model runs on 64-bit ARM only, so do not install on devices that could never use it.
      // AGP rejects abiFilters together with ABI splits, which include only arm64-v8a.
      if (!enableAbiSplits) {
        ndk { abiFilters += "arm64-v8a" }
      }
      isMinifyEnabled = true
      isShrinkResources = true
      vcsInfo { include = false }
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }
  androidResources { localeFilters += listOf("en") }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = false
  }
  splits {
    abi {
      isEnable = enableAbiSplits
      reset()
      if (enableAbiSplits) {
        include("arm64-v8a")
        isUniversalApk = false
      }
    }
  }
  packaging {
    resources {
      excludes +=
        listOf(
          "/META-INF/{AL2.0,LGPL2.1}",
          "DebugProbesKt.bin",
          "kotlin-tooling-metadata.json",
          "META-INF/native-image/**",
          "META-INF/third_party_licenses/**",
        )
    }
    // llama.cpp dlopen()s its CPU backend variants by path, so they must exist on disk.
    jniLibs { useLegacyPackaging = true }
  }
  testOptions {
    unitTests {
      isIncludeAndroidResources = true
    }
  }
}

androidComponents {
  // CI records baseline profiles on an x86_64 emulator; only the published release stays ARM-only.
  finalizeDsl { android ->
    if (!enableAbiSplits) {
      listOf("nonMinifiedRelease", "benchmarkRelease").forEach { name ->
        android.buildTypes.findByName(name)?.ndk?.abiFilters?.add("x86_64")
      }
    }
  }
  beforeVariants { variant ->
    if (
      (variant.flavorName == "Dev" && variant.buildType != "debug") ||
        (variant.flavorName != "Dev" && variant.buildType == "debug")
    ) {
      variant.enable = false
    }
  }
}

// Profiles are generated by :baselineprofile (CI: baseline-profile.yml) and committed under
// androidCMP/src/main, so a normal build never launches an emulator.
baselineProfile {
  automaticGenerationDuringBuild = false
  saveInSrc = true
  mergeIntoMain = true
  dexLayoutOptimization = true
}

// Keep every androidx Compose core group on one version: CMP 1.13 drags in 1.13 artifacts, and
// mixed Compose versions crash R8 builds at runtime. This module is Android-only, so align all.
val composeUi: String = appkit.versions.compose.ui.get()
val alignedComposeGroups =
  setOf(
    "androidx.compose.animation",
    "androidx.compose.foundation",
    "androidx.compose.runtime",
    "androidx.compose.ui",
  )

configurations.configureEach {
  resolutionStrategy.eachDependency {
    val alignRipple =
      requested.group == "androidx.compose.material" && requested.name.startsWith("material-ripple")
    if (requested.group in alignedComposeGroups || alignRipple) {
      useVersion(composeUi)
      because("one androidx Compose version on Android")
    }
  }
}

dependencies {
  implementation(projects.composeApp)
  implementation(appkit.androidx.profileinstaller)
  "baselineProfile"(project(":baselineprofile"))
  implementation(appkit.androidx.splashscreen)
  implementation(appkit.androidx.compose.ui.tooling.preview)
  implementation(appkit.androidx.activity.compose)
  implementation(appkit.bundles.compose.mp)
  // Keep androidx foundation on the same version as androidx.compose.ui.
  implementation(appkit.androidx.compose.foundation)
  implementation(appkit.bundles.koin.mp)
  implementation(appkit.koin.android)
  implementation(appkit.koin.androidx.compose)
  // The installer (REQUEST_INSTALL_PACKAGES) only in the Dev and Git flavors, never Prod.
  "DevImplementation"(appkit.appkit.updater.android.installer)
  "GitImplementation"(appkit.appkit.updater.android.installer)
  debugImplementation(appkit.androidx.compose.ui.tooling)
  debugImplementation(libs.leakcanary.android)

  // Testing
  testImplementation(appkit.junit)
  testImplementation(appkit.ktor.client.mock)
  testImplementation(appkit.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation(libs.androidx.sqlite.bundled.jvm)
  testImplementation(appkit.androidx.compose.ui.test.junit4)

  androidTestImplementation(projects.llamaAndroid)
  androidTestImplementation(appkit.junit)
  androidTestImplementation(appkit.androidx.junit)
  androidTestImplementation(appkit.androidx.runner)
  androidTestImplementation(appkit.androidx.espresso.core)
  androidTestImplementation(appkit.androidx.compose.ui.test.junit4)
  debugImplementation(appkit.androidx.compose.ui.test.manifest)

  screenshotTestImplementation(appkit.screenshot.validation.api)
  screenshotTestImplementation(appkit.androidx.compose.ui.tooling)
}
