# AGENTS.md

Notes for coding agents working on this repository. See [README.md](README.md) for what the plugin does.

## Working in this repository

- Use IntelliJ MCP server tools instead of shell commands for file operations.

Tool usage notes:
- `get_file_problems`: Pass `errorsOnly: false` to see warnings.
- `lint_files`: Inspect files individually to avoid batch timeout issues.ime.
- Java isn't on the `PATH`. Run Gradle with `JAVA_HOME=~/.jdks/corretto-21.0.13.1`.
- If a build fails with "Unable to delete directory" or the compiler runs out of memory, the IDE is probably building at
  the same time. Retry; don't run `./gradlew --stop`, which also stops the IDE's daemons.
- Kotlin warnings are errors (`allWarningsAsErrors`) in every build: the convention plugins in `build-logic`,
  `plugin-annotations` and `demo`. Each target version compiles the common code separately, so an API deprecated in only
  one version fails only that variant: run `./gradlew check`, not just the default version. Some warnings, such as
  unused variables, are only reported by the IDE in K2.

## Structure

The project is based on the `devkit` branch of
[compiler-plugin-template](https://github.com/Kotlin/compiler-plugin-template/tree/devkit) and uses the
[Kotlin Compiler Plugin DevKit](https://github.com/Kotlin/compiler-plugin-dev-kit) 0.2.0.

- `compiler-plugin`: FIR generator and checkers, IR body generation. Group `de.rakhman`, packages
  `de.rakhman.contextualbridge.*`, plugin ID `de.rakhman.contextualbridge`.
- `gradle-plugin`, `plugin-annotations`: included builds. `plugin-annotations` is compiled with Kotlin Gradle plugin
  2.2.0 (`kotlinMin`) for compatibility. The IDE may analyze its build script with a newer KGP and call
  `@OptIn(ExperimentalAbiValidation::class)` redundant: it isn't, removing it breaks the build.
- `gradle-plugin-test`: Gradle TestKit functional tests.
- `demo`: a standalone build that uses the plugin from source through included builds (`./gradlew -p demo run`). It's not
  part of `./gradlew check`. Opening it in the IDE imports the root build a second time, so duplicate modules
  (`kotlin-contextual-bridge.*` and `kotlin-contextual-bridge-plugin.*`) are expected.
- `build-logic/src/main/kotlin/de/rakhman/contextualbridge/devkit.kt`: the Kotlin and IDE versions the plugin is built
  and tested against.

## Multiversioning

The plugin jar holds a variant of the plugin for each target version; the compiler and the IDE load the one matching
their Kotlin version (DevKit "version resolution"). Code that differs between versions uses `expect`/`actual` in
`src/pre2520DevMain` and `src/post2520DevMain` (split in `compiler-plugin/build.gradle.kts` with
`versionHierarchy { splitDev(2, 5, 20) }`).

- Every supported version, including the dev builds that IDE nightlies use, needs its own variant. Without one, an IDE
  on Kotlin 2.5.20-dev falls back to the 2.5.0 variant and crashes with `NoClassDefFoundError`. To find the Kotlin
  version of an installed IDE, look for `2.x.y-dev-NNNN` in the jars under `plugins/Kotlin/lib/modules`.
- The 2.5.20 dev target is `testAgainst("2.5.20-dev-7220", forIde = false)`: the newest dev build DevKit 0.2.0 supports.
  With `forIde = true` (the default for dev builds) the test artifacts can't be resolved. DevKit 0.2.0 can't run JVM box
  tests on dev builds ("Unexpected test type: codegen/box"), so `compiler-plugin/build.gradle.kts` excludes them for
  that target only. After updating the DevKit, move to a newer dev build or `useLatestBootstrap()` and remove the
  exclusion.
- Don't reference IntelliJ classes such as `PsiElement` in plugin code: the embeddable compiler relocates them.
  Use the PSI-free diagnostic factory functions (`error1<A>(...)`, `warning0()`); the DevKit backports them.
- Check an API's availability in all target versions before using it. A local Kotlin checkout is at
  `~/IdeaProjects/kotlin`; `git tag --contains <commit>` tells the first release with a change.

## Tests

- `./gradlew :compiler-plugin:allTests` runs every target version; `defaultTest` runs only 2.5.0.
  `./gradlew check` also runs the functional tests.
- Test data is in `compiler-plugin/src/commonTest/data` (`box` and `diagnostics`). Update dumps with `-PupdateTestData`,
  then run again without it. Dumps are versioned (`foo.<version>.fir.txt`); the DevKit fails a test when a versioned
  dump equals its fallback ("No need for a separate dump file"): delete such files.
- `-PupdateTestData` also writes diagnostic markers into test sources (`<!DIAGNOSTIC!>`), including unexpected ones in
  box tests. Check `git diff` of the `.kt` test files after updating.
- Regenerate the ABI dumps of `plugin-annotations` with `./gradlew updateLegacyAbi` in `plugin-annotations`. Apple
  targets can't be dumped on Windows; the warnings about them are expected.

## Plugin design decisions

- If something can't be supported within the compiler plugin API contracts, report a diagnostic instead of using
  compiler internals. For example, members with inferred return types are an error (their types are only known after
  body resolution, and generation happens earlier), and so are default values that reference private or protected
  declarations.
- Bridges have the member's type parameters first, then the class's, so explicit type arguments start like those of the
  member.
- Generated declarations have no FIR source and IR offsets are `UNDEFINED_OFFSET`: real offsets point into another file
  and break JVM line numbers.

## Known IDE limitations

- "Unused" warnings on members that are only called through bridges are false positives.
