package de.rakhman.contextualbridge

import org.jetbrains.kotlin.compiler.plugin.devkit.DevKitTestGroup
import org.jetbrains.kotlin.compiler.plugin.devkit.generateDevKitTestsWithJUnit5
import de.rakhman.contextualbridge.compiler.runners.AbstractJvmBoxTest
import de.rakhman.contextualbridge.compiler.runners.AbstractJvmDiagnosticTest

fun main() = generateDevKitTestsWithJUnit5 {
    testClass<AbstractJvmDiagnosticTest> {
        model("diagnostics")
    }

    testClass<AbstractJvmBoxTest> {
        model("box")
    }
    addExtraTests()
}

expect fun DevKitTestGroup.addExtraTests()
