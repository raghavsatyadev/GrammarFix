@file:Suppress("UnstableApiUsage")
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
  repositories {
    google()
    mavenCentral()
    gradlePluginPortal()
  }
}

plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
  repositories {
    google()
    mavenCentral()
    mavenLocal { content { includeGroup("com.github.raghavsatyadev.AppKit") } }
    gradlePluginPortal()
    maven(url = "https://jitpack.io")
    maven("https://maven.pkg.jetbrains.space/public/p/compose/dev")
  }
  // Shared AppKit modules and versions (appkit.*); app-specific versions stay in libs.
  versionCatalogs { create("appkit") { from("com.github.raghavsatyadev.AppKit:catalog:0.2.35") } }
}

rootProject.buildFileName = "project.gradle.kts"

rootProject.name = "GrammarFix"

include(":composeApp", ":androidCMP", ":llamaAndroid", ":kirinkiAndroid", ":baselineprofile")
