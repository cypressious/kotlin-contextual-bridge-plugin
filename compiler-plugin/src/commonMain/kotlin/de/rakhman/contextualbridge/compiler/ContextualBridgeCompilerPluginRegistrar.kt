package de.rakhman.contextualbridge.compiler

import de.rakhman.contextualbridge.compiler.fir.ContextualBridgeFirExtensionRegistrar
import de.rakhman.contextualbridge.compiler.ir.ContextualBridgeIrGenerationExtension
import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.compiler.plugin.devkit.DevKitComponentRegistrar
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrarAdapter

class ContextualBridgeCompilerPluginRegistrar : DevKitComponentRegistrar {
    override fun CompilerPluginRegistrar.ExtensionStorage.registerExtensions(configuration: CompilerConfiguration) {
        FirExtensionRegistrarAdapter.registerExtension(ContextualBridgeFirExtensionRegistrar())
        IrGenerationExtension.registerExtension(ContextualBridgeIrGenerationExtension())
    }
}
