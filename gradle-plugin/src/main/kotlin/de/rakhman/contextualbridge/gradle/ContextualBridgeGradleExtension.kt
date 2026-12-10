package de.rakhman.contextualbridge.gradle

import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.Property

open class ContextualBridgeGradleExtension(objectFactory: ObjectFactory) {
    /** Whether the `plugin-annotations` library (which contains `@ContextualBridge`) is added to the compilations. */
    val shouldAddRuntimeDependency: Property<Boolean> =
        objectFactory.property(Boolean::class.java).convention(true)
}
