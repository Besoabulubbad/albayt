import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    alias(libs.plugins.kotlinJvm)
    id("qurancommunity.detekt")
    alias(libs.plugins.dependencyAnalysis)
}

kotlin {
    jvmToolchain(21)
    compilerOptions {
        // detekt 1.23.8 runs these rules on its own Kotlin 2.0 runtime. Kotlin 2.5 can no longer build for 2.0, so 2.2 is
        // the lowest level it offers; every module's detekt task runs the rules and is the check that they still load.
        apiVersion.set(KotlinVersion.KOTLIN_2_2)
        languageVersion.set(KotlinVersion.KOTLIN_2_2)
    }
}

dependencies {
    // Provided by detekt at analysis time (detekt's extension guide).
    compileOnly(libs.detekt.api)

    testImplementation(libs.detekt.api)
    testImplementation(libs.detekt.test)
    testImplementation(libs.detekt.testUtils)
    testImplementation(libs.detekt.kotlinCompiler)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlin.testJunit)
}
