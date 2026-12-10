package foo.bar

import de.rakhman.contextualbridge.ContextualBridge

class Logger {
    val lines = mutableListOf<String>()
}

@ContextualBridge
class Service(private val name: String) {
    val defaultTimes = 7

    context(logger: Logger)
    fun String.process(times: Int = defaultTimes, vararg tags: String): String {
        logger.lines += "$name:$this:$times:${tags.joinToString()}"
        return this
    }

    suspend fun Int.suspending(): Int = this + 1

    inline fun <reified T> Any.isA(): Boolean = this is T

    internal fun String.internalExt(): String = "internal $this"

    // not bridged:
    private fun String.privateExt() {}
    protected fun String.protectedExt() {}
}

context(_: Service, _: Logger)
fun test(): String {
    "a".process()
    "b".process(1, "x", "y")
    val isString = "s".isA<String>() && !1.isA<String>()
    return "$isString ${"z".internalExt()}"
}

fun box(): String {
    val logger = Logger()
    val result = with(Service("svc")) { with(logger) { test() } }
    if (result != "true internal z") return "Fail result: $result"
    if (logger.lines != listOf("svc:a:7:", "svc:b:1:x, y")) return "Fail log: ${logger.lines}"
    return "OK"
}
