package de.rakhman.contextualbridge.compiler.ir

import de.rakhman.contextualbridge.compiler.fir.ContextualBridgeKey
import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.backend.common.lower.DeclarationIrBuilder
import org.jetbrains.kotlin.fir.backend.FirMetadataSource
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.UNDEFINED_OFFSET
import org.jetbrains.kotlin.ir.builders.irBlockBody
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irGet
import org.jetbrains.kotlin.ir.builders.irReturn
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.declarations.IrDeclarationOrigin
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrMetadataSourceOwner
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.declarations.IrParameterKind
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.declarations.IrTypeParameter
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrGetValue
import org.jetbrains.kotlin.ir.expressions.impl.IrGetValueImpl
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.defaultType
import org.jetbrains.kotlin.ir.util.IrTypeParameterRemapper
import org.jetbrains.kotlin.ir.util.deepCopyWithSymbols
import org.jetbrains.kotlin.ir.util.remapTypes
import org.jetbrains.kotlin.ir.visitors.IrElementTransformerVoid
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import org.jetbrains.kotlin.ir.visitors.acceptVoid
import org.jetbrains.kotlin.ir.visitors.transformChildrenVoid

/**
 * Generates bodies (and default values) for the bridges declared by
 * [de.rakhman.contextualbridge.compiler.fir.ContextualBridgeGenerator].
 */
class ContextualBridgeIrGenerationExtension : IrGenerationExtension {
    override fun generate(moduleFragment: IrModuleFragment, pluginContext: IrPluginContext) {
        moduleFragment.acceptChildrenVoid(BridgeBodyGenerator(pluginContext))
    }
}

private class BridgeBodyGenerator(private val context: IrPluginContext) : IrVisitorVoid() {
    override fun visitElement(element: IrElement) {
        if (element is IrModuleFragment || element is IrFile) element.acceptChildrenVoid(this)
    }

    override fun visitSimpleFunction(declaration: IrSimpleFunction) {
        val key = declaration.bridgeKey() ?: return
        val original = findOriginal<IrSimpleFunction>(declaration, key)
        generateDelegatingBody(declaration, original)
        copyDefaultValues(declaration, original)
    }

    override fun visitProperty(declaration: IrProperty) {
        val key = declaration.bridgeKey() ?: return
        val bridgeGetter = declaration.getter!!
        val original = findOriginal<IrProperty>(bridgeGetter, key)
        generateDelegatingBody(bridgeGetter, original.getter!!)
        declaration.setter?.let { generateDelegatingBody(it, original.setter!!) }
    }

    private fun IrDeclaration.bridgeKey(): ContextualBridgeKey? =
        (origin as? IrDeclarationOrigin.GeneratedByPlugin)?.pluginKey as? ContextualBridgeKey

    /** Finds the member the bridge delegates to: the first context parameter is the instance of its class. */
    private inline fun <reified T : IrDeclaration> findOriginal(bridge: IrSimpleFunction, key: ContextualBridgeKey): T {
        val ownerParameter = bridge.parameters.first { it.kind == IrParameterKind.Context }
        val ownerClass = ownerParameter.type.classOrNull!!.owner
        return ownerClass.declarations.filterIsInstance<T>().singleOrNull {
            ((it as IrMetadataSourceOwner).metadata as? FirMetadataSource)?.fir?.symbol == key.original
        } ?: error("Cannot find the original declaration for the contextual bridge ${bridge.name} in ${ownerClass.name}")
    }

    /** `bridge(ctx0, ctx..., ext, args...) = ctx0.original(ctx..., ext, args...)` */
    private fun generateDelegatingBody(bridge: IrSimpleFunction, original: IrSimpleFunction) {
        val mapping = parameterMapping(bridge, original)
        // The bridge lives in a synthetic file without text, so the body must not carry source offsets.
        val builder = DeclarationIrBuilder(context, bridge.symbol, UNDEFINED_OFFSET, UNDEFINED_OFFSET)
        bridge.body = builder.irBlockBody {
            val call = irCall(original.symbol, bridge.returnType).apply {
                for (index in original.typeParameters.indices) {
                    // The member's type parameters come first in the bridge.
                    typeArguments[index] = bridge.typeParameters[index].defaultType
                }
                for (parameter in original.parameters) {
                    arguments[parameter] = irGet(mapping.getValue(parameter))
                }
            }
            +irReturn(call)
        }
    }

    /**
     * Maps the parameters of [original] to those of [bridge]:
     * dispatch receiver -> first context parameter, context parameters -> remaining context parameters,
     * extension receiver -> extension receiver, regular parameters -> regular parameters.
     */
    private fun parameterMapping(bridge: IrSimpleFunction, original: IrSimpleFunction): Map<IrValueParameter, IrValueParameter> {
        val bridgeContext = bridge.parameters.filter { it.kind == IrParameterKind.Context }
        val bridgeExtension = bridge.parameters.singleOrNull { it.kind == IrParameterKind.ExtensionReceiver }
        val bridgeRegular = bridge.parameters.filter { it.kind == IrParameterKind.Regular }
        var contextIndex = 1
        var regularIndex = 0
        return original.parameters.associateWith { parameter ->
            when (parameter.kind) {
                IrParameterKind.DispatchReceiver -> bridgeContext[0]
                IrParameterKind.Context -> bridgeContext[contextIndex++]
                IrParameterKind.ExtensionReceiver -> bridgeExtension!!
                IrParameterKind.Regular -> bridgeRegular[regularIndex++]
            }
        }
    }

    /**
     * Copies the default values of the member, rewriting references to its parameters (including `this` of the class)
     * and its type parameters (including those of the class) to the ones of the bridge.
     */
    private fun copyDefaultValues(bridge: IrSimpleFunction, original: IrSimpleFunction) {
        val mapping = parameterMapping(bridge, original).toMutableMap()
        val ownerClass = original.parent as IrClass
        ownerClass.thisReceiver?.let { mapping[it] = mapping.getValue(original.dispatchReceiverParameter!!) }

        val originalTypeParameters = original.typeParameters + ownerClass.allTypeParameters()
        val typeRemapper = IrTypeParameterRemapper(originalTypeParameters.zip(bridge.typeParameters).toMap())

        for ((originalParameter, bridgeParameter) in mapping) {
            if (originalParameter.parent != original) continue
            val defaultValue = originalParameter.defaultValue ?: continue
            val copy = defaultValue.deepCopyWithSymbols(bridge)
            copy.transformChildrenVoid(object : IrElementTransformerVoid() {
                override fun visitGetValue(expression: IrGetValue): IrExpression {
                    val replacement = mapping[expression.symbol.owner] ?: return super.visitGetValue(expression)
                    return IrGetValueImpl(UNDEFINED_OFFSET, UNDEFINED_OFFSET, replacement.type, replacement.symbol, expression.origin)
                }
            })
            copy.remapTypes(typeRemapper)
            // The copy comes from another file, so its offsets are meaningless in the bridge's synthetic file.
            copy.acceptVoid(object : IrVisitorVoid() {
                override fun visitElement(element: IrElement) {
                    element.startOffset = UNDEFINED_OFFSET
                    element.endOffset = UNDEFINED_OFFSET
                    element.acceptChildrenVoid(this)
                }
            })
            bridgeParameter.defaultValue = copy
        }
    }

    /** Type parameters in the order used by FIR for the class type: own ones first, then those of outer classes for inner classes. */
    private fun IrClass.allTypeParameters(): List<IrTypeParameter> =
        typeParameters + if (isInner) (parent as IrClass).allTypeParameters() else emptyList()
}
