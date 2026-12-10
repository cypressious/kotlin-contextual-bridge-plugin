package de.rakhman.contextualbridge

/**
 * Instructs the contextual-bridge compiler plugin to generate a top-level *contextual bridge* for every
 * member extension function and member extension property declared in the annotated class, interface or object.
 *
 * ```
 * @ContextualBridge
 * class C {
 *     fun String.foo(x: Int = 0) {}
 * }
 *
 * // generated:
 * context(c: C)
 * fun String.foo(x: Int = 0) = with(c) { foo(x = x) }
 * ```
 *
 * Bridges are only generated for public and internal members with an explicitly declared (or `Unit`) return type.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class ContextualBridge
