package de.rakhman.contextualbridge

import com.autonomousapps.kit.gradle.Plugin
import com.autonomousapps.kit.gradle.Repositories
import com.autonomousapps.kit.gradle.Repository
import org.jetbrains.kotlin.compiler.plugin.devkit.test.AbstractDevKitGradleProject
import org.jetbrains.kotlin.compiler.plugin.devkit.test.pluginUnderTestVersion

open class ContextualBridgeProject(multiplatform: Boolean = false) :
    AbstractDevKitGradleProject(multiplatform = multiplatform) {
    override val defaultImports: List<String>
        get() = listOf("de.rakhman.contextualbridge.ContextualBridge")

    override val pluginUnderTest: Plugin
        get() = Plugin("de.rakhman.contextualbridge", pluginUnderTestVersion)

    override fun repositories(defaults: List<Repository>): Repositories {
        return super.repositories(defaults + Repository.MAVEN_LOCAL)
    }

    override fun StringBuilder.onBuildScript() {
        appendLine("java { targetCompatibility = JavaVersion.VERSION_1_8 }")
        appendLine(
            "kotlin { compilerOptions { jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_1_8 } }"
        )
    }
}
