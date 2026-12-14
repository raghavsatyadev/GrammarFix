import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.kotlin.multiplatform)
  alias(libs.plugins.kotlin.multiplatform.library)
  alias(libs.plugins.compose.multiplatform)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.ksp)
  alias(libs.plugins.androidx.room3)
}

// The exported schema is committed: it is what makes a later migration reviewable.
room3 { schemaDirectory("$projectDir/schemas") }

kotlin {
  compilerOptions { optIn.add("androidx.compose.material3.ExperimentalMaterial3Api") }

  android {
    namespace = libs.versions.sharedAndroidId.get()
    minSdk = libs.versions.minSdk.get().toInt()
    compileSdk {
      version =
        release(libs.versions.compileSdk.get().toInt()) {
          minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }
    androidResources.enable = true
    compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
  }

  jvm()

  iosArm64 {
    binaries.framework {
      baseName = "SCUSLib"
      isStatic = true
    }
  }

  iosSimulatorArm64 {
    binaries.framework {
      baseName = "SCUSLib"
      isStatic = true
    }
  }

  sourceSets {
    commonMain.dependencies {
      // AppKit 0.1.0 (catalog `appkit`): diagnostics, updater contract + dialog, settings drop,
      // Dark/Light theme (reveal + expressive controls + type), shared UI components.
      api(appkit.bundles.appkit.diagnostics)
      api(appkit.bundles.appkit.updater.play.clean)
      api(appkit.appkit.settings.transfer)
      api(appkit.bundles.appkit.theme)
      implementation(appkit.bundles.appkit.ui)
      implementation(libs.bundles.compose.mp)
      implementation(libs.bundles.koin.mp)
      implementation(libs.bundles.lifecycle.mp)
      implementation(libs.ktor.client.core)
      implementation(libs.ktor.client.logging)
      implementation(libs.kotlinx.serialization.json)
      // Room 3 is KMP-native: one driver, every target.
      api(libs.androidx.room3.runtime)
      api(libs.androidx.sqlite.bundled)
    }

    androidMain.dependencies {
      implementation(projects.llamaAndroid)
      implementation(libs.compose.ui.preview)
      implementation(libs.compose.activity)
      implementation(libs.ktor.client.okhttp)
      // Android runs the newer androidx Nav3 / Lifecycle builds; iOS (and JVM) stay on the
      // JetBrains multiplatform builds from commonMain.
      implementation(libs.navigation3.ui)
      implementation(libs.navigation3.runtime)
      implementation(libs.lifecycle.viewmodel.navigation3)
    }

    val jvmMain by getting {
      dependencies {
        implementation(libs.ktor.client.okhttp)
      }
    }

    val iosMain by creating {
      dependencies {
        implementation(libs.ktor.client.darwin)
      }
    }
  }

  compilerOptions { freeCompilerArgs.add("-Xexpect-actual-classes") }
}

// CMP 1.13 pulls androidx Compose 1.13 onto Android; keep every androidx Compose core group on the
// Android-only version so animation, foundation, runtime and ui never mix. iOS, JVM, common
// metadata
// and KSP configurations stay on what CMP resolves.
val composeUi: String = libs.versions.compose.ui.get()
val alignedComposeGroups =
  setOf(
    "androidx.compose.animation",
    "androidx.compose.foundation",
    "androidx.compose.runtime",
    "androidx.compose.ui",
  )

configurations
  .matching { it.name.startsWith("android", ignoreCase = true) }
  .configureEach {
    resolutionStrategy.eachDependency {
      val alignRipple =
        requested.group == "androidx.compose.material" &&
          requested.name.startsWith("material-ripple")
      if (requested.group in alignedComposeGroups || alignRipple) {
        useVersion(composeUi)
        because("one androidx Compose version on Android")
      }
    }
  }

dependencies {
  androidRuntimeClasspath(libs.compose.ui.tooling)

  // Room's compiler runs per target, not once for common code.
  listOf("kspAndroid", "kspJvm", "kspIosArm64", "kspIosSimulatorArm64").forEach {
    add(it, libs.androidx.room3.compiler)
  }
}
