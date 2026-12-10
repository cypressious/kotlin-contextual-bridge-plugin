package foo.bar

import de.rakhman.contextualbridge.ContextualBridge

@ContextualBridge
class Box<T>(val value: T) {
    fun <R> List<R>.pairWith(extra: T = value): List<Pair<R, T>> = map { it to extra }

    val <R> List<R>.firstOrValue: Any?
        get() = firstOrNull() ?: value

    // class and member type parameters with the same name
    fun <T> T.describe(): String = "$this/$value"
}

@ContextualBridge
class Bounded<T : Comparable<T>>(val min: T) {
    // Bounds of class and member type parameters, including one referencing the other.
    fun <R : T> List<R>.atLeastMin(): List<T> = filter { it >= min }
    fun <K, V : Collection<K>> Map<K, V>.flatKeys(extra: T): String = "${keys.sortedBy { it.toString() }}/$extra"
}

context(_: Bounded<Int>)
fun testBounded(): String =
    // Explicit type arguments: the member's first, then the class's.
    listOf(1, 5, 3).atLeastMin<Int, Int>().toString() + mapOf("a" to listOf("a")).flatKeys(9)

context(box: Box<String>)
fun test(): String {
    val pairs = listOf(1, 2).pairWith()
    val pairs2 = listOf(3).pairWith("y")
    val first = emptyList<Int>().firstOrValue
    val described = 42.describe()
    return "$pairs|$pairs2|$first|$described"
}

fun box(): String {
    val result = with(Box("x")) { test() }
    if (result != "[(1, x), (2, x)]|[(3, y)]|x|42/x") return "Fail: $result"
    val bounded = with(Bounded(3)) { testBounded() }
    return if (bounded == "[5, 3][a]/9") "OK" else "Fail bounded: $bounded"
}
