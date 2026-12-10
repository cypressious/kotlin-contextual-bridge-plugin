import de.rakhman.contextualbridge.config
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask

plugins {
    kotlin("compiler.plugin.devkit.gradle-plugin")
}

pluginDevKit {
    config()
    compilerPlugin("compiler-plugin")
}

tasks.withType<KotlinCompilationTask<*>>().configureEach {
    compilerOptions.allWarningsAsErrors = true
}
