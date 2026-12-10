package de.rakhman.contextualbridge.gradle

import de.rakhman.contextualbridge.PluginInfo
import org.gradle.api.Project
import org.gradle.api.provider.Provider
import org.jetbrains.kotlin.compiler.plugin.devkit.DevKitSupportPlugin
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilation
import org.jetbrains.kotlin.gradle.plugin.SubpluginOption

@Suppress("unused") // Used via reflection.
class ContextualBridgeGradlePlugin : DevKitSupportPlugin(PluginInfo.PLUGIN_INFO) {
    override fun apply(target: Project) {
        target.extensions.create("contextualBridge", ContextualBridgeGradleExtension::class.java)
    }

    override fun Project.shouldAddRuntimeDependency() =
        extensions.getByType(ContextualBridgeGradleExtension::class.java).shouldAddRuntimeDependency.get()

    override fun Project.applyToCompilation(
        kotlinCompilation: KotlinCompilation<*>
    ): Provider<List<SubpluginOption>> = providers.provider { emptyList() }
}
