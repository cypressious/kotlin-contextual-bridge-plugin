package foo.bar

import de.rakhman.contextualbridge.ContextualBridge

@ContextualBridge
class Defaults<T>(val fallback: T) {
    val base = 10
    fun compute(x: Int) = x * 2

    fun String.describe(
        a: Int = base,                         // member of the class (implicit `this`)
        b: Int = this@Defaults.base + 1,       // explicit `this` of the class
        c: Int = length,                       // extension receiver (implicit)
        d: String = this + "!",                // extension receiver (explicit)
        e: Int = a + c,                        // earlier parameter
        f: Int = compute(e),                   // member function
        g: () -> Int = { a * 100 },            // lambda capturing a parameter
        h: T = fallback,                       // class type parameter
        i: List<T> = listOf(h, fallback),      // generic expression
        j: Int = Companion.CONST,              // companion member
    ): String = listOf(a, b, c, d, e, f, g(), h, i, j).joinToString()

    fun <R> R.withMemberTypeParameter(r: List<R> = listOf(this, this)): Int = r.size

    companion object {
        const val CONST = 42
    }
}

context(_: Defaults<String>)
fun test(): String = listOf(
    "abc".describe(),
    "xy".describe(a = 1, d = "D", h = "H"),
    "z".describe(1, 2, 3, "4", 5, 6, { 7 }, "8", listOf("9"), 0),
    1.withMemberTypeParameter().toString(),
).joinToString(" | ")

fun box(): String {
    val result = with(Defaults("fb")) { test() }
    val expected = "10, 11, 3, abc!, 13, 26, 1000, fb, [fb, fb], 42 | " +
            "1, 11, 2, D, 3, 6, 100, H, [H, fb], 42 | " +
            "1, 2, 3, 4, 5, 6, 7, 8, [9], 0 | 2"
    return if (result == expected) "OK" else "Fail: $result"
}
