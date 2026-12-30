plugins { alias(appkit.plugins.android.library) }

kotlin { jvmToolchain(21) }

// Kirinki speech-to-text (Apache-2.0), built from source: v0.3.0 is on neither Maven Central nor
// JitPack. `kirinki/` is a git submodule pinned to 6a85a4f; run `git submodule update --init` after
// cloning. Model weights are downloaded by the app when the user asks for them.
android {
  namespace = "ai.feanorlabs.kirinki"
  compileSdk {
    version =
      release(libs.versions.compileSdk.get().toInt()) {
        minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
      }
  }
  ndkVersion = libs.versions.ndk.get()

  defaultConfig {
    minSdk = libs.versions.minSdk.get().toInt()
    // Phones, plus x86_64 so emulator builds can test dictation.
    ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
    consumerProguardFiles("kirinki/android/consumer-rules.pro")
    externalNativeBuild {
      cmake {
        // Debug-built kernels are unusably slow. The STL is static so it cannot collide with the
        // libc++_shared.so that llama.cpp ships. Upstream warnings must not break this build.
        arguments +=
          listOf(
            "-DCMAKE_BUILD_TYPE=Release",
            "-DANDROID_STL=c++_static",
            "-DKIRINKI_ENABLE_WERROR=OFF",
            "-DKIRINKI_BUILD_TESTS=OFF",
          )
      }
    }
  }

  sourceSets { getByName("main") { kotlin.directories += "kirinki/android/src/main/kotlin" } }

  externalNativeBuild {
    cmake {
      path = file("kirinki/android/src/main/cpp/CMakeLists.txt")
      version = libs.versions.cmake.get()
    }
  }

  buildFeatures { buildConfig = false }
}
