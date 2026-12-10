package de.rakhman.contextualbridge.compiler

import org.jetbrains.kotlin.compiler.plugin.devkit.services.configurePlugin
import org.jetbrains.kotlin.test.builders.TestConfigurationBuilder

fun TestConfigurationBuilder.configureTests() {
    configurePlugin(ContextualBridgeCompilerPluginRegistrar())
}
