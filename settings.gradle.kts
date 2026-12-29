pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2") }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2") }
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
include(":system:alarm")
include(":system:blocker")
include(":feature:onboarding")
include(":feature:home")
include(":feature:agenda")
include(":feature:proofs-notes")
include(":feature:ai-insights")
include(":screenshot-tests")
