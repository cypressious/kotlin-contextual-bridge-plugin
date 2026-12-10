package de.rakhman.contextualbridge.compiler.fir

import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.descriptors.Visibility
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirElement
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.MppCheckerKind
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.DeclarationCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirRegularClassChecker
import org.jetbrains.kotlin.fir.analysis.extensions.FirAdditionalCheckersExtension
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.getAnnotationByClassId
import org.jetbrains.kotlin.fir.expressions.FirResolvable
import org.jetbrains.kotlin.fir.expressions.FirResolvedQualifier
import org.jetbrains.kotlin.fir.references.toResolvedCallableSymbol
import org.jetbrains.kotlin.fir.resolve.getContainingClassSymbol
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.FirBasedSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirCallableSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.visitors.FirVisitorVoid

class ContextualBridgeCheckers(session: FirSession) : FirAdditionalCheckersExtension(session) {
    override val declarationCheckers: DeclarationCheckers = object : DeclarationCheckers() {
        override val regularClassCheckers: Set<FirRegularClassChecker> = setOf(ContextualBridgeClassChecker)
    }
}

/**
 * Reports the cases in which bridges cannot be generated for members that would otherwise be bridged:
 * - the class (or an outer class) is not accessible from a top-level declaration,
 * - the return type is inferred (only known after implicit type resolution, too late for the declaration generation),
 * - a default value references a declaration that is not accessible from a top-level declaration
 *   (the default value is copied into the bridge).
 */
object ContextualBridgeClassChecker : FirRegularClassChecker(MppCheckerKind.Common) {
    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirRegularClass) {
        val annotation = declaration.getAnnotationByClassId(ContextualBridgeNames.ANNOTATION_CLASS_ID, context.session) ?: return
        val classVisibility = declaration.symbol.bridgeVisibility(context.session)
        if (classVisibility == null) {
            reporter.reportOn(annotation.source, ContextualBridgeErrors.CONTEXTUAL_BRIDGE_NOT_APPLICABLE)
            return
        }
        for (member in declaration.symbol.memberExtensions(context.session)) {
            if (bridgeVisibility(classVisibility, member) == null) continue
            if (member.hasImplicitReturnType()) {
                reporter.reportOn(member.source, ContextualBridgeErrors.CONTEXTUAL_BRIDGE_IMPLICIT_RETURN_TYPE, member.name)
                continue
            }
            if (member is FirNamedFunctionSymbol) checkDefaultValues(member)
        }
    }

    @OptIn(SymbolInternals::class)
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkDefaultValues(member: FirNamedFunctionSymbol) {
        for (parameter in member.fir.valueParameters) {
            parameter.defaultValue?.accept(object : FirVisitorVoid() {
                override fun visitElement(element: FirElement) {
                    val referenced: FirBasedSymbol<*>? = when (element) {
                        is FirResolvable -> element.calleeReference.toResolvedCallableSymbol()
                        is FirResolvedQualifier -> element.qualifierSymbol
                        else -> null
                    }
                    if (referenced != null && !referenced.isAccessibleFromTopLevel(context.session)) {
                        reporter.reportOn(
                            element.source,
                            ContextualBridgeErrors.CONTEXTUAL_BRIDGE_INACCESSIBLE_DEFAULT_VALUE,
                            parameter.name,
                            (referenced as? FirCallableSymbol<*>)?.name ?: (referenced as FirClassLikeSymbol<*>).name,
                        )
                    }
                    element.acceptChildren(this)
                }
            })
        }
    }

    private fun FirBasedSymbol<*>.isAccessibleFromTopLevel(session: FirSession): Boolean {
        val (visibility, containingClass) = when (this) {
            is FirCallableSymbol<*> -> resolvedStatus.visibility to getContainingClassSymbol()
            is FirClassLikeSymbol<*> -> resolvedStatus.visibility to getContainingClassSymbol()
            else -> return true
        }
        if (visibility.isInaccessibleFromTopLevel()) return false
        return containingClass?.isAccessibleFromTopLevel(session) ?: true
    }

    private fun Visibility.isInaccessibleFromTopLevel(): Boolean =
        this == Visibilities.Private || this == Visibilities.PrivateToThis || this == Visibilities.Protected
}
