// Scores a listening engine on recorded recitation (docs/testing/verse-tracking.md, layer 3; the README here). The
// engine itself is not in the build: it is run beside it, and what it reported is read from files. What a listener
// would have been shown is decided by the app's own rules, `:core:tracking`, and by nothing written here.
//
//   ./gradlew -q :tooling:tracking-check:run --args="COUNTS EVENTS TRUTH ..."
plugins {
    alias(libs.plugins.kotlinJvm)
    id("albayt.detekt")
    alias(libs.plugins.dependencyAnalysis)
    application
}

kotlin {
    jvmToolchain(21)
}

application {
    mainClass.set("app.albayt.tooling.trackingcheck.ScoreKt")
}

dependencies {
    implementation(project(":core:tracking"))
    implementation(project(":core:live"))

    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlin.testJunit)
}
