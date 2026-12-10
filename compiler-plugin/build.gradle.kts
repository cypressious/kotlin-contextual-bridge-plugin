plugins {
    id("devkit.compiler")
    alias(libs.plugins.gradle.maven.publish)
}

pluginDevKit {
    versionHierarchy {
        // 2.5.20: callable statuses split from class statuses, diagnostic factories lost their PSI type parameter.
        splitDev(2, 5, 20)
    }
    componentRegistrar = "de.rakhman.contextualbridge.compiler.ContextualBridgeCompilerPluginRegistrar"
    commandLineProcessor = "de.rakhman.contextualbridge.compiler.ContextualBridgeCommandLineProcessor"
}

// DevKit 0.2.0 can't run JVM box tests on 2.5.20 dev builds ("Unexpected test type: codegen/box"). The other tests
// still run there. Remove this after updating the DevKit.
tasks.withType<Test>().matching { it.name.startsWith("k2520_dev_") }.configureEach {
    filter.excludeTestsMatching("*.JvmBoxTestGenerated")
}
