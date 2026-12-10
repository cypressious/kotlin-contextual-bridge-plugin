package de.rakhman.contextualbridge.compiler.runners

import org.jetbrains.kotlin.compiler.plugin.devkit.runners.DevKitJvmBoxTest
import de.rakhman.contextualbridge.compiler.configureTests

open class AbstractJvmBoxTest : DevKitJvmBoxTest({ configureTests() })
