package de.rakhman.contextualbridge

import org.jetbrains.kotlin.compiler.plugin.devkit.DevKitTestGroup
import de.rakhman.contextualbridge.compiler.runners.AbstractJsBoxTest
import de.rakhman.contextualbridge.compiler.runners.AbstractJsDiagnosticTest

actual fun DevKitTestGroup.addExtraTests() {
    testClass<AbstractJsDiagnosticTest> {
        model("diagnostics")
    }

    testClass<AbstractJsBoxTest> {
        model("box")
    }
}
