# Kotlin Contextual Bridge

**AI NOTE: fully vibe coded**

A Kotlin compiler plugin that generates [context parameter](https://kotlinlang.org/docs/context-parameters.html)
bridges for member extensions.

```kotlin
@ContextualBridge
class C {
    fun String.foo(x: Int = 0) {}
    var Int.bar: Int
        get() = this
        set(v) {}

    // ignored, no receiver
    fun baz() {}
}

// generated:
context(c: C)
fun String.foo(x: Int = 0) = with(c) { foo(x = x) }

context(c: C)
var Int.bar: Int
    get() = with(c) { bar }
    set(v) { with(c) { bar = v } }
```

Member extensions can then be called wherever a `C` is available as a context argument,
without bringing `C` into scope as a receiver:

```kotlin
context(c: C)
fun useBridges() {
    "a".foo()
    5.bar = 7
}
```

## Behavior

`@ContextualBridge` can be applied to classes, interfaces and objects (including companion and nested ones).
For each member extension function and property declared in the annotated class, a top-level bridge is generated in
the package of the class. The bridge

- takes the class instance as its first context parameter, followed by the context parameters of the member,
- has the type parameters of the member followed by those of the class (clashing class type parameters are renamed).
  Calls to bridges of generic classes that pass explicit type arguments must therefore also pass the class's:
  `listOf(1).atLeastMin<Int, Int>()` for `fun <R : T> List<R>.atLeastMin()` in `class Bounded<T>`,
- keeps the extension receiver, value parameters (including `vararg`, `crossinline` and `noinline`) and default values,
- keeps the `operator`, `infix`, `suspend` and `inline` (and `reified`) modifiers,
- has the member's visibility, restricted by the visibility of the class: bridges for `internal` members are `internal`.
  Private and protected members are not bridged. A `var` whose setter is not visible becomes a `val` bridge.

On the JVM, the bridges of class `C` are compiled into the file facade `CContextualBridgesKt`.

### Errors and warnings

Some members cannot be bridged. They are reported instead of being silently skipped:

| Diagnostic                                     | Severity | Cause                                                                                                                                                         |
|------------------------------------------------|----------|---------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `CONTEXTUAL_BRIDGE_IMPLICIT_RETURN_TYPE`       | error    | The member's return type is inferred (`fun A.f() = ...`, `val A.p get() = ...`). Bridges are declared before bodies are resolved, so the type must be explicit. Block-bodied functions without a return type return `Unit` and are fine. |
| `CONTEXTUAL_BRIDGE_INACCESSIBLE_DEFAULT_VALUE` | error    | A default value references a private or protected declaration. Default values are copied into the top-level bridge, where such declarations are not accessible. |
| `CONTEXTUAL_BRIDGE_NOT_APPLICABLE`             | warning  | The annotation has no effect: the class is local, `expect`, private or protected (or nested in such a class), or an annotation class.                          |

## Demo

[`demo`](demo) is a standalone Gradle build that applies the plugin from the sources of this repository (as included
builds, so nothing needs to be published). It uses bridges of a JSON writer and of exchange rates in functions with
context parameters. Run it with:

```bash
./gradlew -p demo run
```

## Project structure

The project is based on the [`devkit` branch](https://github.com/Kotlin/compiler-plugin-template/tree/devkit) of the
compiler plugin template and uses the [Kotlin Compiler Plugin DevKit](https://github.com/Kotlin/compiler-plugin-dev-kit).

- [`compiler-plugin`](compiler-plugin/src/commonMain/kotlin) is the compiler plugin:
  - `fir/ContextualBridgeGenerator` declares the bridges (FIR),
  - `fir/ContextualBridgeCheckers` reports the members that cannot be bridged,
  - `ir/ContextualBridgeIrGenerationExtension` generates the bridge bodies and default values (IR).
- [`plugin-annotations`](plugin-annotations/src/commonMain/kotlin) contains the `@ContextualBridge` annotation.
- [`gradle-plugin`](gradle-plugin/src/main/kotlin) is the Gradle plugin `de.rakhman.contextualbridge`, which adds the
  compiler plugin and the annotations to Kotlin compilations.
- [`gradle-plugin-test`](gradle-plugin-test/src/functionalTest/kotlin) contains Gradle functional tests.

### Supported versions

The plugin is compiled and tested against every Kotlin release from 2.4.20 on (including the 2.5.0 betas and RCs) and
against IntelliJ IDEA 2026.3, see [`devkit.kt`](build-logic/src/main/kotlin/de/rakhman/contextualbridge/devkit.kt).

Kotlin 2.5.20 changes the API of declaration statuses, so it has its own source set,
`compiler-plugin/src/post2520DevMain`. The jar also contains a variant for the dev build `2.5.20-dev-7220`, the newest
one DevKit 0.2.0 supports. IDE nightlies on later 2.5.20 dev builds load it. Its diagnostics and JS tests run, but its
JVM box tests are skipped: DevKit 0.2.0 can't run them on 2.5.20 dev builds (see `compiler-plugin/build.gradle.kts`).

## Tests

Tests are in [`compiler-plugin/src/commonTest/data`](compiler-plugin/src/commonTest/data):
`box` for codegen tests (JVM and JS) and `diagnostics` for diagnostics tests.

| Command                                                  | What it does                                  |
|----------------------------------------------------------|-----------------------------------------------|
| `./gradlew :compiler-plugin:defaultTest`                 | runs the tests against Kotlin 2.5.0           |
| `./gradlew :compiler-plugin:allTests`                    | runs the tests against every supported version |
| `./gradlew :compiler-plugin:defaultTest -PupdateTestData` | updates the expected test data                |
| `./gradlew check`                                        | runs all tests, including the Gradle tests    |

The DevKit does not support Gradle's isolated projects.
