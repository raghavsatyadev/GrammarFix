import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(appkit.plugins.kotlin.multiplatform)
  alias(appkit.plugins.kotlin.multiplatform.library)
  alias(appkit.plugins.compose.multiplatform)
  alias(appkit.plugins.compose.compiler)
  alias(appkit.plugins.kotlin.serialization)
  alias(appkit.plugins.ksp)
  alias(appkit.plugins.room3)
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
      baseName = "GrammarFixLib"
      isStatic = true
    }
  }

  iosSimulatorArm64 {
    binaries.framework {
      baseName = "GrammarFixLib"
      isStatic = true
    }
  }

  sourceSets {
    commonMain.dependencies {
      // AppKit 0.2.0 (catalog `appkit`): diagnostics, updater contract + dialog, settings drop,
      // Dark/Light theme (reveal + expressive controls + type), adaptive onboarding, shared UI.
      api(appkit.bundles.appkit.diagnostics)
      api(appkit.bundles.appkit.updater.play.clean)
      api(appkit.appkit.settings.transfer)
      api(appkit.bundles.appkit.theme)
      api(appkit.bundles.appkit.energy)
      implementation(appkit.appkit.onboarding)
      // Offline voice dictation (mic capture, model download, recognition).
      implementation(appkit.appkit.tinyasr)
      implementation(appkit.bundles.appkit.ui)
      implementation(appkit.bundles.compose.mp)
      implementation(appkit.bundles.koin.mp)
      implementation(appkit.bundles.lifecycle.mp)
      implementation(appkit.bundles.navigation.mp)
      implementation(appkit.ktor.client.core)
      implementation(appkit.ktor.client.logging)
      implementation(appkit.kotlinx.serialization.json)
      // The SQLite driver differs per target: encrypted on Android, the bundled one elsewhere.
      api(appkit.room3.runtime.mp)
    }

    androidMain.dependencies {
      implementation(projects.llamaAndroid)
      implementation(projects.kirinkiAndroid)
      implementation(appkit.appkit.encrypted.database)
      implementation(appkit.androidx.compose.ui.tooling.preview)
      implementation(appkit.androidx.activity.compose)
      implementation(appkit.ktor.client.okhttp)
      // Android runs the newer androidx Nav3 / Lifecycle builds; iOS (and JVM) stay on the
      // JetBrains multiplatform builds from commonMain.
      implementation(appkit.bundles.navigation)
      implementation(appkit.lifecycle.viewmodel.navigation3)
    }

    val jvmMain by getting {
      dependencies {
        implementation(appkit.ktor.client.okhttp)
        implementation(appkit.room.sqlite.bundled.mp)
      }
    }

    val iosMain by creating {
      dependencies {
        implementation(appkit.ktor.client.darwin)
        implementation(appkit.room.sqlite.bundled.mp)
      }
    }
  }

  compilerOptions { freeCompilerArgs.add("-Xexpect-actual-classes") }
}

// CMP 1.13 pulls androidx Compose 1.13 onto Android; keep every androidx Compose core group on the
// Android-only version so animation, foundation, runtime and ui never mix. iOS, JVM, common
// metadata
// and KSP configurations stay on what CMP resolves.
val composeUi: String = appkit.versions.compose.ui.get()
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
  androidRuntimeClasspath(appkit.androidx.compose.ui.tooling)

  // Room's compiler runs per target, not once for common code.
  listOf("kspAndroid", "kspJvm", "kspIosArm64", "kspIosSimulatorArm64").forEach {
    add(it, appkit.room3.compiler.mp)
  }
}
