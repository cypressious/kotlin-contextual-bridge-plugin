// RUN_PIPELINE_TILL: FRONTEND

package foo.bar

import de.rakhman.contextualbridge.ContextualBridge

<!CONTEXTUAL_BRIDGE_NOT_APPLICABLE!>@ContextualBridge<!>
private class PrivateClass {
    fun String.foo() {}
}

class Outer {
    <!CONTEXTUAL_BRIDGE_NOT_APPLICABLE!>@ContextualBridge<!>
    protected class ProtectedNested {
        fun String.bar() {}
    }

    private class PrivateOuter {
        <!CONTEXTUAL_BRIDGE_NOT_APPLICABLE!>@ContextualBridge<!>
        class InsidePrivate {
            fun String.baz() {}
        }
    }
}

fun local() {
    <!CONTEXTUAL_BRIDGE_NOT_APPLICABLE!>@ContextualBridge<!>
    class Local {
        fun String.qux() {}
    }
}

@ContextualBridge
internal class InternalClass {
    fun String.internalBridge() {}
}

context(_: PrivateClass, _: InternalClass)
private fun test() {
    "a".<!UNRESOLVED_REFERENCE!>foo<!>()
    "a".<!UNRESOLVED_REFERENCE!>bar<!>()
    "a".<!UNRESOLVED_REFERENCE!>baz<!>()
    "a".internalBridge()
}

fun noContext() {
    "a".<!NO_CONTEXT_ARGUMENT!>internalBridge<!>()
}
