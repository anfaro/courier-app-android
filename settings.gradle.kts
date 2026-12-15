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

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "courier-app-android"

include(":app")
include(":core:designsystem")
include(":core:database")
include(":core:network")
include(":core:data")
include(":feature:auth")
include(":feature:home")
include(":feature:customers")
include(":feature:clusters")
include(":feature:sessions")
include(":feature:settings")
include(":feature:map")
include(":feature:gallery")
include(":feature:admin")
