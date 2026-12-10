package demo

import de.rakhman.contextualbridge.ContextualBridge

/**
 * A JSON writer whose API consists of member extensions.
 * Without the plugin, they can only be called with a [JsonWriter] receiver in scope (`with(writer) { ... }`).
 * With `@ContextualBridge`, they can also be called in any function that has a [JsonWriter] context parameter.
 */
@ContextualBridge
class JsonWriter(private val indent: String? = null) {
    fun Any?.toJson(): String = when (this) {
        null -> "null"
        is String -> quoted
        is Number, is Boolean -> toString()
        is Map<*, *> -> entries.map { (key, value) -> "${key.toString().quoted}: ${value.toJson()}" }.block("{", "}")
        is Iterable<*> -> map { it.toJson() }.block("[", "]")
        else -> error("Cannot convert ${this::class} to JSON")
    }

    val String.quoted: String
        get() = "\"" + replace("\\", "\\\\").replace("\"", "\\\"") + "\""

    private fun List<String>.block(open: String, close: String): String = when {
        isEmpty() -> open + close
        indent == null -> joinToString(", ", open, close)
        else -> joinToString(",\n", "$open\n", "\n$close") { it.prependIndent(indent) }
    }
}
