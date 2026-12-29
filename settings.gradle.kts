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

rootProject.name = "FocusLauncher"

include(":app")
include(":core:domain")
include(":core:control-contract")
include(":core:data")
include(":core:ui-engine")
include(":core:ai")
include(":feature:onboarding")
include(":feature:home")
include(":feature:ai-insights")
