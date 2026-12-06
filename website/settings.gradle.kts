// Standalone build for the MonitoRate website. Kept separate from the Android build on purpose,
// so the site builds on any JDK 21 machine without the Android SDK.
pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories { mavenCentral() }
}

rootProject.name = "monitorate-website"
