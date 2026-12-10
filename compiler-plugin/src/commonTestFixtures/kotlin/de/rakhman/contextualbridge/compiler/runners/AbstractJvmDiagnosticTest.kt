package de.rakhman.contextualbridge.compiler.runners

import org.jetbrains.kotlin.compiler.plugin.devkit.runners.DevKitJvmDiagnosticTest
import de.rakhman.contextualbridge.compiler.configureTests

open class AbstractJvmDiagnosticTest : DevKitJvmDiagnosticTest({ configureTests() })
