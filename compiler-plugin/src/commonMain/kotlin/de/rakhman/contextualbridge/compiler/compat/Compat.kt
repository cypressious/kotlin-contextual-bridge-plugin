package de.rakhman.contextualbridge.compiler.compat

import org.jetbrains.kotlin.descriptors.EffectiveVisibility
import org.jetbrains.kotlin.descriptors.Visibility
import org.jetbrains.kotlin.fir.declarations.builder.FirNamedFunctionBuilder
import org.jetbrains.kotlin.fir.declarations.builder.FirPropertyBuilder

// The resolved status classes of callables were split from those of classes in 2.5.20.

/** Sets a resolved, final status on a bridge function. */
internal expect fun FirNamedFunctionBuilder.setBridgeStatus(
    visibility: Visibility,
    effectiveVisibility: EffectiveVisibility,
    isOperator: Boolean = false,
    isInfix: Boolean = false,
    isSuspend: Boolean = false,
    isInline: Boolean = false,
)

/** Sets a resolved, final status on a bridge property. */
internal expect fun FirPropertyBuilder.setBridgeStatus(visibility: Visibility, effectiveVisibility: EffectiveVisibility)
