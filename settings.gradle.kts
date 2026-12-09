pluginManagement {
    repositories {
        google()
        if (providers.gradleProperty("ciMavenCentralMirror").orNull == "true") {
            maven("https://maven-central.storage-download.googleapis.com/maven2")
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        if (providers.gradleProperty("ciMavenCentralMirror").orNull == "true") {
            maven("https://maven-central.storage-download.googleapis.com/maven2")
        }
        mavenCentral()
    }
}
rootProject.name = "TungPlayer"
include(":app")
include(":game-library")
include(":engine-windows")
if (providers.gradleProperty("box64Probe").orNull == "true") {
    include(":runtime-probe")
    project(":runtime-probe").projectDir = file("engine-windows/probe")
}
if (providers.gradleProperty("wineProbe").orNull == "true") {
    include(":wine-probe")
    project(":wine-probe").projectDir = file("engine-windows/wine-probe")
}
