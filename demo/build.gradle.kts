plugins {
    kotlin("jvm") version "2.5.0"
    id("de.rakhman.contextualbridge")
    application
}

application {
    mainClass = "demo.MainKt"
}

kotlin {
    compilerOptions.allWarningsAsErrors = true
}
