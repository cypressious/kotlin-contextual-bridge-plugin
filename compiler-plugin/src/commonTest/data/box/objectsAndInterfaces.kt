package foo.bar

import de.rakhman.contextualbridge.ContextualBridge

@ContextualBridge
object Formatter {
    var prefix: String = ">"
    fun String.formatted(): String = prefix + this
    infix fun Int.times(s: String): String = s.repeat(this)
    operator fun String.unaryMinus(): String = reversed()
}

@ContextualBridge
interface Scope {
    val Int.doubled: Int
    fun String.shout(): String = uppercase() + "!"
}

class ScopeImpl : Scope {
    override val Int.doubled: Int get() = this * 2
}

class Outer {
    @ContextualBridge
    class Nested {
        fun Int.inc2(): Int = this + 2
    }
}

context(_: Formatter, _: Scope, _: Outer.Nested)
fun test(): String = "a".formatted() + (3 times "b") + (-"cd") + 4.doubled + "hi".shout() + 1.inc2()

fun box(): String {
    val result = with(Formatter) { with(ScopeImpl()) { with(Outer.Nested()) { test() } } }
    return if (result == ">abbbdc8HI!3") "OK" else "Fail: $result"
}
