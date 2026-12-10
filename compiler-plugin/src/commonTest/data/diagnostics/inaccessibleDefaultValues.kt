// RUN_PIPELINE_TILL: FRONTEND

package foo.bar

import de.rakhman.contextualbridge.ContextualBridge

private fun privateTopLevel() = 1
internal fun internalTopLevel() = 2

@ContextualBridge
open class C {
    private val secret = 1
    protected val protectedValue = 2
    internal val internalValue = 3
    val publicValue = 4
    private fun privateFun() = 5

    private class PrivateNested { val x = 6 }
    private object PrivateObject { val y = 7 }

    fun String.privateProperty(x: Int = <!CONTEXTUAL_BRIDGE_INACCESSIBLE_DEFAULT_VALUE!>secret<!>) {}
    fun String.protectedProperty(x: Int = <!CONTEXTUAL_BRIDGE_INACCESSIBLE_DEFAULT_VALUE!>protectedValue<!>) {}
    fun String.privateFunction(x: Int = <!CONTEXTUAL_BRIDGE_INACCESSIBLE_DEFAULT_VALUE!>privateFun()<!> + 1) {}
    fun String.privateTopLevelFunction(x: Int = <!CONTEXTUAL_BRIDGE_INACCESSIBLE_DEFAULT_VALUE!>privateTopLevel()<!>) {}
    fun String.privateClass(x: Int = <!CONTEXTUAL_BRIDGE_INACCESSIBLE_DEFAULT_VALUE!><!CONTEXTUAL_BRIDGE_INACCESSIBLE_DEFAULT_VALUE!>PrivateNested()<!>.x<!>) {}
    fun String.privateObject(x: Int = <!CONTEXTUAL_BRIDGE_INACCESSIBLE_DEFAULT_VALUE!><!CONTEXTUAL_BRIDGE_INACCESSIBLE_DEFAULT_VALUE!>PrivateObject<!>.y<!>) {}
    fun String.inLambda(x: () -> Int = { <!CONTEXTUAL_BRIDGE_INACCESSIBLE_DEFAULT_VALUE!>secret<!> }) {}

    // Accessible from a top-level declaration of the same module: fine.
    fun String.internal(x: Int = internalValue + internalTopLevel()) {}
    fun String.public(x: Int = publicValue, y: Int = x + length) {}
    fun String.local(x: Int = run { val local = 1; local + 1 }) {}

    // Not bridged, so not checked.
    private fun String.notBridged(x: Int = secret) {}
}
