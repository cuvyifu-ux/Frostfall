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
        // 经典 Xposed API（仅 compileOnly）
        maven("https://api.xposed.info/")
    }
}

rootProject.name = "Frostfall"
include(":app")
