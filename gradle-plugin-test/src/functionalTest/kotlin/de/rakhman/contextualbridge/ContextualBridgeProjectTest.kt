package de.rakhman.contextualbridge

import com.autonomousapps.kit.GradleBuilder.build
import org.intellij.lang.annotations.Language
import org.jetbrains.kotlin.compiler.plugin.devkit.test.assertOutputContains
import org.junit.Test

class ContextualBridgeProjectTest {
    @Test
    fun testHasAnnotationsDependency() {
        val project =
            object : ContextualBridgeProject() {
                    override fun sources() = listOf(source(simpleFile))
                }
                .gradleProject
        val result = build(project.rootDir, "dependencies", "--configuration", "compileClasspath")
        result.assertOutputContains("de.rakhman:plugin-annotations")
    }

    @Test
    fun testCompiles() {
        val project =
            object : ContextualBridgeProject() {
                    override fun sources() = listOf(source(simpleFile))
                }
                .gradleProject
        build(project.rootDir, "build")
    }
}

@Language("kotlin")
private val simpleFile =
    """
    @ContextualBridge
    class C {
        fun String.foo(x: Int = 0): String = this + x
        val Int.bar: Int get() = this + 1
    }

    context(c: C)
    fun useBridges(): String = "a".foo() + 1.bar

    fun main() {
        val result = context(C()) { useBridges() }
        require(result == "a02") { result }
    }
    """
        .trimIndent()
