import de.rakhman.contextualbridge.config
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask

plugins {
    kotlin("compiler.plugin.devkit.compiler-plugin")
}

pluginDevKit { config() }

tasks.withType<KotlinCompilationTask<*>>().configureEach {
    compilerOptions.allWarningsAsErrors = true
}