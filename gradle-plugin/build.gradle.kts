plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    id("devkit.gradle")
}

gradlePlugin {
    plugins {
        create("ContextualBridgePlugin") {
            id = "de.rakhman.contextualbridge"
            displayName = "Kotlin Contextual Bridge"
            description = "Generates context-parameter bridges for member extensions of @ContextualBridge classes"
            implementationClass = "de.rakhman.contextualbridge.gradle.ContextualBridgeGradlePlugin"
        }
    }
}
