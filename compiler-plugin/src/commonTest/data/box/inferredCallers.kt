package foo.bar

import de.rakhman.contextualbridge.ContextualBridge

// Declarations with inferred types that call bridges are resolved in the IMPLICIT_TYPES phase,
// so the bridges are generated while implicit types are still being computed.
fun early() = with(C()) { "early".twice() + 1.label }

val earlyProperty get() = with(C()) { "prop".twice() }

@ContextualBridge
class C {
    fun String.twice(): String = this + this
    val Int.label: String get() = "#$this"

    // A member with an inferred type that itself uses another class's bridge.
    fun inferredMember() = with(D()) { "m".wrap() }
}

@ContextualBridge
class D {
    fun String.wrap(): String = "[$this]"
}

context(c: C)
fun bridged() = "x".twice() + 2.label

fun box(): String {
    val result = listOf(early(), earlyProperty, C().inferredMember(), with(C()) { bridged() }).joinToString()
    return if (result == "earlyearly#1, propprop, [m], xx#2") "OK" else "Fail: $result"
}
