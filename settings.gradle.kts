pluginManagement {
  repositories {
    google {
      content {
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
        includeGroupByRegex("androidx.*")
      }
    }
    mavenCentral()
    gradlePluginPortal()
  }
}

plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()
  }
}

rootProject.name = "Rozmora"

include(":app")
include(":feature:voice-parser")
include(":feature:rozmora-grid")

project(":feature:voice-parser").projectDir = file("feature/voice-parser")
project(":feature:rozmora-grid").projectDir = file("feature/rozmora-grid")
