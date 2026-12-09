pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS); repositories { google(); mavenCentral() } }
rootProject.name = "TungPlayer"
include(":app")
include(":game-library")
include(":engine-windows")
if (providers.gradleProperty("box64Probe").orNull == "true") {
    include(":runtime-probe")
    project(":runtime-probe").projectDir = file("engine-windows/probe")
}
