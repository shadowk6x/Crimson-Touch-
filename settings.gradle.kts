rootProject.name = "Crimson-Touch"

pluginManagement {
    buildscript {
        repositories {
            mavenCentral()
            google()
        }
    }
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
                includeGroupAndSubgroups("androidx")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.10.0"
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}

include(":app")
include(":core:model")
include(":core:network")
include(":core:repository")
include(":core:ui")
include(":feature:management")
