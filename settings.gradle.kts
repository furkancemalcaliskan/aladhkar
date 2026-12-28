pluginManagement {
    repositories {
        google()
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
rootProject.name = "aladhkar"
include(":shared")
if (providers.gradleProperty("aladhkarPlatform").orNull != "ios") {
    include(":androidApp")
}
