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
rootProject.name = "JagaQi"
include(":app")
// Aplikasi umpan: hanya untuk uji otomatis di emulator, tidak pernah diterbitkan.
include(":umpan")
