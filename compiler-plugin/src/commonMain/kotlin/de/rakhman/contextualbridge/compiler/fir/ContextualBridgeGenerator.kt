package de.rakhman.contextualbridge.compiler.fir

import org.jetbrains.kotlin.KtSourceElement
import org.jetbrains.kotlin.descriptors.Modality
import org.jetbrains.kotlin.descriptors.Visibility
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.moduleData
import org.jetbrains.kotlin.fir.declarations.origin
import org.jetbrains.kotlin.fir.caches.FirLazyValue
import org.jetbrains.kotlin.fir.caches.firCachesFactory
import org.jetbrains.kotlin.fir.declarations.FirDeclarationOrigin
import org.jetbrains.kotlin.fir.declarations.FirPropertyBodyResolveState
import org.jetbrains.kotlin.fir.declarations.FirResolvePhase
import org.jetbrains.kotlin.fir.declarations.FirTypeParameter
import org.jetbrains.kotlin.fir.declarations.FirValueParameter
import org.jetbrains.kotlin.fir.declarations.FirValueParameterKind
import org.jetbrains.kotlin.fir.declarations.builder.buildNamedFunction
import org.jetbrains.kotlin.fir.declarations.builder.buildProperty
import org.jetbrains.kotlin.fir.declarations.builder.buildReceiverParameter
import org.jetbrains.kotlin.fir.declarations.builder.buildTypeParameter
import org.jetbrains.kotlin.fir.declarations.builder.buildValueParameter
import org.jetbrains.kotlin.fir.declarations.constructors
import org.jetbrains.kotlin.fir.declarations.impl.FirDefaultPropertyGetter
import org.jetbrains.kotlin.fir.declarations.impl.FirDefaultPropertySetter
import de.rakhman.contextualbridge.compiler.compat.setBridgeStatus
import org.jetbrains.kotlin.descriptors.EffectiveVisibility
import org.jetbrains.kotlin.fir.declarations.utils.fileNameForPluginGeneratedCallable
import org.jetbrains.kotlin.fir.declarations.utils.hasBackingFieldAttr
import org.jetbrains.kotlin.fir.FirImplementationDetail
import org.jetbrains.kotlin.fir.expressions.FirExpression
import org.jetbrains.kotlin.fir.expressions.buildResolvedArgumentList
import org.jetbrains.kotlin.fir.expressions.builder.buildFunctionCall
import org.jetbrains.kotlin.fir.expressions.builder.buildLiteralExpression
import org.jetbrains.kotlin.fir.expressions.builder.buildThrowExpression
import org.jetbrains.kotlin.fir.extensions.ExperimentalTopLevelDeclarationsGenerationApi
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.references.builder.buildResolvedNamedReference
import org.jetbrains.kotlin.fir.resolve.substitution.ConeSubstitutor
import org.jetbrains.kotlin.fir.resolve.substitution.substitutorByMap
import org.jetbrains.kotlin.fir.resolve.toRegularClassSymbol
import org.jetbrains.kotlin.fir.scopes.impl.toConeType
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirCallableSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirPropertySymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirReceiverParameterSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularPropertySymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirTypeParameterSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirValueParameterSymbol
import org.jetbrains.kotlin.fir.toEffectiveVisibility
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.toFirResolvedTypeRef
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.builder.buildResolvedTypeRef
import org.jetbrains.kotlin.fir.types.constructType
import org.jetbrains.kotlin.fir.types.isNullableString
import org.jetbrains.kotlin.fir.types.toLookupTag
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.types.ConstantValueKind
import org.jetbrains.kotlin.types.Variance

/**
 * Generates a top-level contextual bridge for every member extension function/property of `@ContextualBridge` classes:
 *
 * ```
 * @ContextualBridge
 * class C<T> { fun <R> String.foo(t: T, r: R = ...): Int }
 *
 * // generated:
 * context(c: C<T>)
 * fun <R, T> String.foo(t: T, r: R = ...): Int  // body generated in IR: c.foo(this, t, r)
 * ```
 */
@OptIn(ExperimentalTopLevelDeclarationsGenerationApi::class)
class ContextualBridgeGenerator(session: FirSession) : FirDeclarationGenerationExtension(session) {
    private val annotatedClasses: FirLazyValue<List<Pair<FirRegularClassSymbol, Visibility>>> =
        session.firCachesFactory.createLazyValue {
            session.predicateBasedProvider.getSymbolsByPredicate(ContextualBridgeNames.PREDICATE)
                .filterIsInstance<FirRegularClassSymbol>()
                .mapNotNull { cls -> cls.bridgeVisibility(session)?.let { cls to it } }
        }

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(ContextualBridgeNames.PREDICATE)
    }

    override fun getTopLevelCallableIds(): Set<CallableId> =
        annotatedClasses.getValue().flatMapTo(mutableSetOf()) { (cls, _) ->
            cls.memberExtensions(session).map { CallableId(cls.classId.packageFqName, it.name) }
        }

    override fun generateFunctions(callableId: CallableId, context: MemberGenerationContext?): List<FirNamedFunctionSymbol> {
        if (context != null) return emptyList()
        return bridgeCandidates(callableId).mapNotNull { (cls, member, visibility) ->
            if (member !is FirNamedFunctionSymbol) return@mapNotNull null
            BridgeBuilder(session, cls, member, visibility, callableId).buildFunction()
        }
    }

    override fun generateProperties(callableId: CallableId, context: MemberGenerationContext?): List<FirPropertySymbol> {
        if (context != null) return emptyList()
        return bridgeCandidates(callableId).mapNotNull { (cls, member, visibility) ->
            if (member !is FirPropertySymbol) return@mapNotNull null
            BridgeBuilder(session, cls, member, visibility, callableId).buildProperty()
        }
    }

    private fun bridgeCandidates(callableId: CallableId): List<Triple<FirRegularClassSymbol, FirCallableSymbol<*>, Visibility>> {
        if (callableId.classId != null) return emptyList()
        return annotatedClasses.getValue()
            .filter { (cls, _) -> cls.classId.packageFqName == callableId.packageName }
            .flatMap { (cls, classVisibility) ->
                cls.memberExtensions(session).mapNotNull { member ->
                    if (member.name != callableId.callableName || member.hasImplicitReturnType()) return@mapNotNull null
                    val visibility = bridgeVisibility(classVisibility, member) ?: return@mapNotNull null
                    Triple(cls, member, visibility)
                }
            }
    }
}

@OptIn(SymbolInternals::class)
private class BridgeBuilder(
    private val session: FirSession,
    private val ownerClass: FirRegularClassSymbol,
    private val member: FirCallableSymbol<*>,
    private val visibility: Visibility,
    private val callableId: CallableId,
) {
    private val key = ContextualBridgeKey(ownerClass, member)
    private val origin: FirDeclarationOrigin = key.origin
    // Bridges live in a synthetic file without text, so they must not point into the file of the class:
    // the JVM backend would emit line numbers that don't exist in the bridge's file.
    private val source: KtSourceElement? = null
    private val fileName = ownerClass.classId.relativeClassName.pathSegments().joinToString("_") +
            ContextualBridgeNames.FILE_NAME_SUFFIX

    private lateinit var typeParameters: List<FirTypeParameter>
    private lateinit var substitutor: ConeSubstitutor

    fun buildFunction(): FirNamedFunctionSymbol? {
        member as FirNamedFunctionSymbol
        val symbol = FirNamedFunctionSymbol(callableId)
        val raw = member.rawStatus
        val function = buildNamedFunction {
            resolvePhase = FirResolvePhase.BODY_RESOLVE
            moduleData = session.moduleData
            origin = this@BridgeBuilder.origin
            source = this@BridgeBuilder.source
            this.symbol = symbol
            name = callableId.callableName
            isLocal = false
            setBridgeStatus(
                visibility,
                effectiveVisibility,
                isOperator = raw.isOperator,
                isInfix = raw.isInfix,
                isSuspend = raw.isSuspend,
                isInline = raw.isInline,
            )
            this.typeParameters += createTypeParameters(symbol)
            contextParameters += createContextParameters(symbol)
            receiverParameter = createReceiverParameter(symbol)
            valueParameters += member.valueParameterSymbols.map { parameter ->
                buildValueParameter {
                    resolvePhase = FirResolvePhase.BODY_RESOLVE
                    moduleData = session.moduleData
                    origin = this@BridgeBuilder.origin
                    source = this@BridgeBuilder.source
                    returnTypeRef = parameter.resolvedReturnType.substituted().toFirResolvedTypeRef()
                    name = parameter.name
                    this.symbol = FirValueParameterSymbol()
                    containingDeclarationSymbol = symbol
                    isVararg = parameter.isVararg
                    isCrossinline = parameter.isCrossinline
                    isNoinline = parameter.isNoinline
                    // The actual default value is copied from the member in IR.
                    if (parameter.hasDefaultValue) defaultValue = createExpressionStub()
                }
            }
            returnTypeRef = member.resolvedReturnType.substituted().toFirResolvedTypeRef()
        }
        function.fileNameForPluginGeneratedCallable = fileName
        return function.symbol
    }

    fun buildProperty(): FirPropertySymbol? {
        member as FirPropertySymbol
        // A non-inline bridge cannot forward reified type arguments.
        if (member.typeParameterSymbols.any { it.isReified }) return null
        val symbol = FirRegularPropertySymbol(callableId)
        val setterVisibility = member.setterSymbol?.let { bridgeVisibility(visibility, it) }
        val property = buildProperty {
            resolvePhase = FirResolvePhase.BODY_RESOLVE
            moduleData = session.moduleData
            origin = this@BridgeBuilder.origin
            source = this@BridgeBuilder.source
            this.symbol = symbol
            name = callableId.callableName
            setBridgeStatus(visibility, effectiveVisibility)
            isLocal = false
            isVar = member.isVar && setterVisibility != null
            this.typeParameters += createTypeParameters(symbol)
            contextParameters += createContextParameters(symbol)
            receiverParameter = createReceiverParameter(symbol)
            returnTypeRef = member.resolvedReturnType.substituted().toFirResolvedTypeRef()
            getter = FirDefaultPropertyGetter(
                source = null,
                moduleData = session.moduleData,
                origin = this@BridgeBuilder.origin,
                propertyTypeRef = returnTypeRef,
                visibility = visibility,
                propertySymbol = symbol,
                modality = Modality.FINAL,
                effectiveVisibility = this@BridgeBuilder.effectiveVisibility,
                resolvePhase = FirResolvePhase.BODY_RESOLVE,
            )
            if (isVar) {
                setter = FirDefaultPropertySetter(
                    source = null,
                    moduleData = session.moduleData,
                    origin = this@BridgeBuilder.origin,
                    propertyTypeRef = returnTypeRef,
                    visibility = setterVisibility!!,
                    propertySymbol = symbol,
                    modality = Modality.FINAL,
                    effectiveVisibility = setterVisibility.toEffectiveVisibility(null as FirClassLikeSymbol<*>?),
                    resolvePhase = FirResolvePhase.BODY_RESOLVE,
                )
            }
            bodyResolveState = FirPropertyBodyResolveState.ALL_BODIES_RESOLVED
        }
        @OptIn(FirImplementationDetail::class)
        property.hasBackingFieldAttr = false
        property.fileNameForPluginGeneratedCallable = fileName
        return property.symbol
    }

    private val effectiveVisibility: EffectiveVisibility = visibility.toEffectiveVisibility(null as FirClassLikeSymbol<*>?)

    /**
     * Type parameters of the bridge: those of the member followed by those of the class, so that explicit type arguments
     * of calls start like those of calls to the member. Class type parameters whose name clashes are renamed.
     */
    private fun createTypeParameters(containingSymbol: FirCallableSymbol<*>): List<FirTypeParameter> {
        val classTypeParameters = ownerClass.typeParameterSymbols
        val memberTypeParameters = member.typeParameterSymbols
        val takenNames = memberTypeParameters.mapTo(mutableSetOf()) { it.name }
        val renamedClassTypeParameters = classTypeParameters.map { it to uniqueName(it.name, takenNames) }
        val allOriginal: List<Pair<FirTypeParameterSymbol, Name>> = memberTypeParameters.map { it to it.name } + renamedClassTypeParameters

        typeParameters = allOriginal.map { (original, name) ->
            buildTypeParameter {
                resolvePhase = FirResolvePhase.BODY_RESOLVE
                moduleData = session.moduleData
                origin = this@BridgeBuilder.origin
                source = this@BridgeBuilder.source
                this.name = name
                symbol = FirTypeParameterSymbol()
                containingDeclarationSymbol = containingSymbol
                variance = Variance.INVARIANT
                isReified = original.isReified
            }
        }
        substitutor = substitutorByMap(
            allOriginal.map { it.first }.zip(typeParameters.map { it.symbol.toConeType() }).toMap(),
            session,
        )
        for ((original, new) in allOriginal.map { it.first }.zip(typeParameters)) {
            new.replaceBounds(original.resolvedBounds.map { it.coneType.substituted().toFirResolvedTypeRef() })
        }
        return typeParameters
    }

    private fun ConeKotlinType.substituted(): ConeKotlinType = substitutor.substituteOrSelf(this)

    /** The context parameter for the class instance, followed by the context parameters of the member itself. */
    private fun createContextParameters(containingSymbol: FirCallableSymbol<*>): List<FirValueParameter> {
        val takenNames = mutableSetOf<Name>()
        member.contextParameterSymbols.mapTo(takenNames) { it.name }
        (member as? FirNamedFunctionSymbol)?.valueParameterSymbols?.mapTo(takenNames) { it.name }
        val ownerType = ownerClass.constructType(
            typeParameters.takeLast(ownerClass.typeParameterSymbols.size).map { it.symbol.toConeType() }.toTypedArray(),
        )
        val ownerParameter = createContextParameter(
            uniqueName(Name.identifier(ownerClass.name.asString().replaceFirstChar { it.lowercaseChar() }), takenNames),
            ownerType,
            containingSymbol,
        )
        return listOf(ownerParameter) + member.contextParameterSymbols.map {
            createContextParameter(it.name, it.resolvedReturnType.substituted(), containingSymbol)
        }
    }

    private fun createContextParameter(name: Name, type: ConeKotlinType, containingSymbol: FirCallableSymbol<*>) =
        buildValueParameter {
            resolvePhase = FirResolvePhase.BODY_RESOLVE
            moduleData = session.moduleData
            origin = this@BridgeBuilder.origin
            source = this@BridgeBuilder.source
            this.name = name
            symbol = FirValueParameterSymbol()
            returnTypeRef = type.toFirResolvedTypeRef()
            containingDeclarationSymbol = containingSymbol
            valueParameterKind = FirValueParameterKind.ContextParameter
        }

    private fun createReceiverParameter(containingSymbol: FirCallableSymbol<*>) = buildReceiverParameter {
        moduleData = session.moduleData
        origin = this@BridgeBuilder.origin
        source = this@BridgeBuilder.source
        symbol = FirReceiverParameterSymbol()
        typeRef = member.resolvedReceiverType!!.substituted().toFirResolvedTypeRef()
        containingDeclarationSymbol = containingSymbol
    }

    /** A placeholder for a default value, replaced in IR (same as the stub generated by the FIR plugin utilities). */
    private fun createExpressionStub(): FirExpression = buildThrowExpression {
        exception = buildFunctionCall {
            val throwableType = session.builtinTypes.throwableType.coneType
            val constructorSymbol = throwableType.toRegularClassSymbol(session)!!
                .constructors(session)
                .first {
                    it.valueParameterSymbols.size == 1 && it.valueParameterSymbols.first().resolvedReturnType.isNullableString
                }
            coneTypeOrNull = throwableType
            calleeReference = buildResolvedNamedReference {
                name = constructorSymbol.name
                resolvedSymbol = constructorSymbol
            }
            val messageExpression = buildLiteralExpression(
                source = null,
                kind = ConstantValueKind.String,
                value = "Stub for default value generated by ContextualBridge",
                setType = true,
            )
            argumentList = buildResolvedArgumentList(
                original = null,
                mapping = linkedMapOf(messageExpression to constructorSymbol.valueParameterSymbols.first().fir),
            )
        }
    }

    private fun uniqueName(base: Name, taken: MutableSet<Name>): Name {
        var candidate = base
        var index = 1
        while (candidate in taken) candidate = Name.identifier("${base.asString()}${index++}")
        taken += candidate
        return candidate
    }
}
