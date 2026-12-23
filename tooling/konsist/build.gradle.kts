plugins {
    alias(libs.plugins.kotlinJvm)
    id("albayt.detekt")
    alias(libs.plugins.dependencyAnalysis)
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    testImplementation(libs.konsist)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlin.testJunit)
    testImplementation(libs.junit)
}

tasks.test {
    // NamesTest reads every tracked file, documents too, so this task has no complete list of inputs: it always runs.
    outputs.upToDateWhen { false }
    outputs.cacheIf { false }
    // Konsist reads the whole repository, so its inputs are every Kotlin source file — never build outputs,
    // which would create undeclared task dependencies.
    listOf("app", "core", "feature").forEach { dir ->
        inputs.files(
            rootProject.fileTree(dir) {
                include("**/*.kt", "**/*.kts")
                exclude("**/build/**")
            },
        ).withPropertyName("${dir}Sources").withPathSensitivity(PathSensitivity.RELATIVE)
    }
}
