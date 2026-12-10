package de.rakhman.contextualbridge.compiler.runners

import org.jetbrains.kotlin.compiler.plugin.devkit.runners.DevKitJsDiagnosticTest
import de.rakhman.contextualbridge.compiler.configureTests

open class AbstractJsDiagnosticTest : DevKitJsDiagnosticTest({ configureTests() })
