package de.rakhman.contextualbridge

import org.jetbrains.kotlin.compiler.plugin.devkit.BetaAndRc
import org.jetbrains.kotlin.compiler.plugin.devkit.DevKitPropertiesDsl

fun DevKitPropertiesDsl<*>.config() {
    cliVersions("2.4.20", betaAndRc = BetaAndRc.LATEST)
    ideaVersions("263", includeRc = true, includeEap = true)
    // The newest dev build DevKit 0.2.0 supports. IDE nightlies on later 2.5.20 dev builds load this variant;
    // without it they fall back to the 2.5.0 variant, which doesn't link against the 2.5.20 compiler.
    testAgainst("2.5.20-dev-7220", forIde = false)
    defaultTestVersion("2.5.0")
    companionLibrary("plugin-annotations")
}
