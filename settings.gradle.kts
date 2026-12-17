rootProject.name = "MahjongTournamentSuite"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        // A copy of Maven Central asked first when the environment names one (the CI sets MTS_MAVEN_MIRROR): Maven
        // Central answers 429 to busy shared runners. What the copy lacks still comes from Maven Central. Unset (any
        // computer of the team) nothing changes. Written twice: pluginManagement cannot read the rest of this file.
        System.getenv("MTS_MAVEN_MIRROR")?.takeIf { it.isNotBlank() }?.let {
            maven(it) { name = "mavenMirror" }
            // The copy lacks some plugins (foojay-resolver), and a 429 of Maven Central stops the search there.
            gradlePluginPortal()
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        // A copy of Maven Central asked first when the environment names one (the CI sets MTS_MAVEN_MIRROR): Maven
        // Central answers 429 to busy shared runners. What the copy lacks still comes from Maven Central. Unset (any
        // computer of the team) nothing changes. Written twice: pluginManagement cannot read the rest of this file.
        System.getenv("MTS_MAVEN_MIRROR")?.takeIf { it.isNotBlank() }?.let { maven(it) { name = "mavenMirror" } }
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

include(":adminApp")
include(":designsystem")
include(":screenshotTesting")
include(":ui")
include(":playerApp")
include(":androidApp")
include(":suite")
include(":domain")
include(":data")
