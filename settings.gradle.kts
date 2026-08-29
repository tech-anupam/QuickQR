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

rootProject.name = "QuickQR"

include(":app")
include(":core")
include(":core-ui")
include(":core-database")
include(":core-qr")
include(":core-export")
include(":core-permissions")
include(":feature-home")
include(":feature-create")
include(":feature-studio")
include(":feature-myqr")
include(":feature-scanner")
include(":feature-trash")
include(":feature-settings")
