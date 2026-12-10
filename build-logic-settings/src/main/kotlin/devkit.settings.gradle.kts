plugins {
    kotlin("compiler.plugin.devkit")
}

gradle.lifecycle.beforeProject {
    group = "de.rakhman"
    version = "0.1.0-SNAPSHOT"
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}
