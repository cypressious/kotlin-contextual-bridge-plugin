package de.rakhman.contextualbridge.compiler.fir

import org.jetbrains.kotlin.diagnostics.PositioningStrategyKinds
import org.jetbrains.kotlin.diagnostics.error1
import org.jetbrains.kotlin.diagnostics.error2
import org.jetbrains.kotlin.diagnostics.warning0
import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactoryToRendererMap
import org.jetbrains.kotlin.diagnostics.KtDiagnosticsContainer
import org.jetbrains.kotlin.diagnostics.rendering.BaseDiagnosticRendererFactory
import org.jetbrains.kotlin.diagnostics.rendering.CommonRenderers
import org.jetbrains.kotlin.name.Name

// The PSI-free factory functions avoid referencing `PsiElement`, which is relocated in the embeddable compiler.
// Before 2.5.20 they are provided by the DevKit runtime.
object ContextualBridgeErrors : KtDiagnosticsContainer() {
    val CONTEXTUAL_BRIDGE_IMPLICIT_RETURN_TYPE by error1<Name>(PositioningStrategyKinds.DECLARATION_NAME)
    val CONTEXTUAL_BRIDGE_INACCESSIBLE_DEFAULT_VALUE by error2<Name, Name>()
    val CONTEXTUAL_BRIDGE_NOT_APPLICABLE by warning0()

    override fun getRendererFactory(): BaseDiagnosticRendererFactory = ContextualBridgeErrorMessages
}

object ContextualBridgeErrorMessages : BaseDiagnosticRendererFactory() {
    override val MAP: KtDiagnosticFactoryToRendererMap by KtDiagnosticFactoryToRendererMap("ContextualBridge") { map ->
        map.put(
            ContextualBridgeErrors.CONTEXTUAL_BRIDGE_IMPLICIT_RETURN_TYPE,
            "Cannot generate a contextual bridge for ''{0}'': its return type must be specified explicitly.",
            CommonRenderers.NAME,
        )
        map.put(
            ContextualBridgeErrors.CONTEXTUAL_BRIDGE_INACCESSIBLE_DEFAULT_VALUE,
            "Cannot generate a contextual bridge: the default value of ''{0}'' references ''{1}'', which is not accessible outside of the class.",
            CommonRenderers.NAME,
            CommonRenderers.NAME,
        )
        map.put(
            ContextualBridgeErrors.CONTEXTUAL_BRIDGE_NOT_APPLICABLE,
            "'@ContextualBridge' has no effect on local, expect, private or protected classes, annotation classes, or classes nested in such.",
        )
    }
}
