package demo

import de.rakhman.contextualbridge.ContextualBridge

@ContextualBridge
class C {
    fun I.foo() {}
}

interface I

context(_: C)
fun test(i: I) {
    i.foo()
}