package foo.bar

import de.rakhman.contextualbridge.ContextualBridge

@ContextualBridge
class C {
    var log = ""

    fun String.foo(x: Int = 0) {
        log += "foo($this, $x);"
    }

    var Int.bar: Int
        get() = this + 1
        set(v) {
            log += "bar($this, $v);"
        }

    // ignored, no receiver
    fun baz() {}
    val x = 2
}

context(c: C)
fun useBridges(): Int {
    "a".foo()
    "b".foo(42)
    5.bar = 7
    return 1.bar
}

fun box(): String {
    val c = C()
    val result = with(c) { useBridges() }
    if (result != 2) return "Fail result: $result"
    if (c.log != "foo(a, 0);foo(b, 42);bar(5, 7);") return "Fail log: ${c.log}"
    return "OK"
}
