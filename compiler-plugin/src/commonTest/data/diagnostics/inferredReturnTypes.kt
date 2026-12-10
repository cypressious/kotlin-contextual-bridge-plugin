// RUN_PIPELINE_TILL: FRONTEND

package foo.bar

import de.rakhman.contextualbridge.ContextualBridge

interface Base {
    fun String.overridden(): Int
}

@ContextualBridge
abstract class C : Base {
    // Inferred return types: not supported, reported as errors.
    fun String.<!CONTEXTUAL_BRIDGE_IMPLICIT_RETURN_TYPE!>expressionBody<!>() = length
    fun String.<!CONTEXTUAL_BRIDGE_IMPLICIT_RETURN_TYPE!>expressionBodyUnit<!>() = println(this)
    fun <T> T.<!CONTEXTUAL_BRIDGE_IMPLICIT_RETURN_TYPE!>generic<!>() = listOf(this)
    fun String.<!CONTEXTUAL_BRIDGE_IMPLICIT_RETURN_TYPE!>lambda<!>() = { length }
    fun String.<!CONTEXTUAL_BRIDGE_IMPLICIT_RETURN_TYPE, IMPLICIT_NOTHING_RETURN_TYPE!>nothing<!>() = error(this)
    suspend fun String.<!CONTEXTUAL_BRIDGE_IMPLICIT_RETURN_TYPE!>suspending<!>() = length
    infix fun Int.<!CONTEXTUAL_BRIDGE_IMPLICIT_RETURN_TYPE!>plusInfix<!>(other: Int) = this + other
    override fun String.<!CONTEXTUAL_BRIDGE_IMPLICIT_RETURN_TYPE!>overridden<!>() = length
    val Int.<!CONTEXTUAL_BRIDGE_IMPLICIT_RETURN_TYPE!>getterExpression<!> get() = this
    var Int.<!CONTEXTUAL_BRIDGE_IMPLICIT_RETURN_TYPE!>mutable<!>
        get() = this
        set(value) {}
    internal fun String.<!CONTEXTUAL_BRIDGE_IMPLICIT_RETURN_TYPE!>internalInferred<!>() = length

    // Inferred, but not bridged anyway: no error.
    private fun String.privateInferred() = length
    protected fun String.protectedInferred() = length
    fun noReceiverInferred() = 1
    val noReceiverProperty = 1

    // Explicit return types: bridged.
    fun String.explicit(): Int = length
    fun String.explicitUnit(): Unit = println(this)
    fun String.blockBodyImplicitUnit() { println(this) }
    fun String.explicitNothing(): Nothing = error(this)
    val Int.explicitProperty: Int get() = this
}

context(c: C)
fun test() {
    "a".explicit()
    "a".explicitUnit()
    "a".blockBodyImplicitUnit()
    1.explicitProperty

    "a".<!UNRESOLVED_REFERENCE!>expressionBody<!>()
    "a".<!UNRESOLVED_REFERENCE!>expressionBodyUnit<!>()
    "a".<!UNRESOLVED_REFERENCE!>generic<!>()
    "a".<!UNRESOLVED_REFERENCE!>lambda<!>()
    "a".<!UNRESOLVED_REFERENCE!>overridden<!>()
    1.<!UNRESOLVED_REFERENCE!>getterExpression<!>
    1.<!UNRESOLVED_REFERENCE!>mutable<!>
    "a".<!UNRESOLVED_REFERENCE!>internalInferred<!>()
    "a".<!UNRESOLVED_REFERENCE!>privateInferred<!>()
    "a".<!UNRESOLVED_REFERENCE!>protectedInferred<!>()
}
