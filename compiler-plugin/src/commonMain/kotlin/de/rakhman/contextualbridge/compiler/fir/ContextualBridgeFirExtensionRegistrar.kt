package de.rakhman.contextualbridge.compiler.fir

import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrar

class ContextualBridgeFirExtensionRegistrar : FirExtensionRegistrar() {
    override fun ExtensionRegistrarContext.configurePlugin() {
        +::ContextualBridgeGenerator
        +::ContextualBridgeCheckers
        registerDiagnosticContainers(ContextualBridgeErrors)
    }
}
