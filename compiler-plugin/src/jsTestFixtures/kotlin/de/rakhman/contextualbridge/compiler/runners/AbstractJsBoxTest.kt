package de.rakhman.contextualbridge.compiler.runners

import org.jetbrains.kotlin.compiler.plugin.devkit.runners.DevKitJsBoxTest
import de.rakhman.contextualbridge.compiler.configureTests

open class AbstractJsBoxTest : DevKitJsBoxTest({ configureTests() })
