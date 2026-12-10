package de.rakhman.contextualbridge.compiler.compat

import org.jetbrains.kotlin.descriptors.EffectiveVisibility
import org.jetbrains.kotlin.descriptors.Modality
import org.jetbrains.kotlin.descriptors.Visibility
import org.jetbrains.kotlin.fir.declarations.builder.FirNamedFunctionBuilder
import org.jetbrains.kotlin.fir.declarations.builder.FirPropertyBuilder
import org.jetbrains.kotlin.fir.declarations.impl.FirResolvedCallableDeclarationStatusImpl

internal actual fun FirNamedFunctionBuilder.setBridgeStatus(
    visibility: Visibility,
    effectiveVisibility: EffectiveVisibility,
    isOperator: Boolean,
    isInfix: Boolean,
    isSuspend: Boolean,
    isInline: Boolean,
) {
    status = FirResolvedCallableDeclarationStatusImpl(visibility, Modality.FINAL, effectiveVisibility).apply {
        this.isOperator = isOperator
        this.isInfix = isInfix
        this.isSuspend = isSuspend
        this.isInline = isInline
    }
}

internal actual fun FirPropertyBuilder.setBridgeStatus(visibility: Visibility, effectiveVisibility: EffectiveVisibility) {
    status = FirResolvedCallableDeclarationStatusImpl(visibility, Modality.FINAL, effectiveVisibility)
}
