import de.rakhman.contextualbridge.config

plugins {
    kotlin("compiler.plugin.devkit.gradle-plugin")
}

pluginDevKit {
    config()
    compilerPlugin("compiler-plugin")
}
