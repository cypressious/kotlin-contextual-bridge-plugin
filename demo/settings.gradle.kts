// A standalone build that uses the plugin from the sources of this repository.
// Run it with `./gradlew -p demo run` from the repository root.
pluginManagement {
    // Provides the Gradle plugin `de.rakhman.contextualbridge`.
    includeBuild("../gradle-plugin")
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

// Provide the artifacts that the Gradle plugin adds: the compiler plugin and the annotations.
includeBuild("..")
includeBuild("../plugin-annotations")

rootProject.name = "contextual-bridge-demo"
