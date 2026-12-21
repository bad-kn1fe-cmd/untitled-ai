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

rootProject.name = "AI Roleplay"

val desktopOnly = providers.gradleProperty("desktopOnly").orNull?.toBoolean() == true
if (desktopOnly) {
  include(":shared", ":desktopApp")
} else {
  include(":app", ":backdrop", ":shared", ":desktopApp")
}
