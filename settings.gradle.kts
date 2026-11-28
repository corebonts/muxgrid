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

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "MuxGrid"

include(":app")
include(":core:model")
include(":core:htsp")
include(":core:data")
include(":core:player-core")
include(":core:player")
include(":core:designsystem")
include(":feature:mobile")
include(":feature:tv")
include(":desktop:player")
include(":desktop")
