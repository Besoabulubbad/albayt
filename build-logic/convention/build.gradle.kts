plugins {
    `kotlin-dsl`
}

group = "app.albayt.buildlogic"

kotlin {
    jvmToolchain(21)
}

dependencies {
    // Plugin artifacts that the precompiled script plugins apply by id.
    implementation(libs.android.gradlePlugin)
    implementation(libs.kotlin.gradlePlugin)
    implementation(libs.kotlin.composeCompilerGradlePlugin)
    implementation(libs.compose.gradlePlugin)
    implementation(libs.detekt.gradlePlugin)
    implementation(libs.dependencyAnalysis.gradlePlugin)
    implementation(libs.roborazzi.gradlePlugin)

    // design/v10/tokens.json → Kotlin (albayt.tokens, ADR 0001). Parsed as a JsonElement tree, so no serialization
    // compiler plugin is needed inside the build logic.
    implementation(libs.kotlinx.serialization.json)

    // core/quran/sources → the bundled quran.db (albayt.quran.database, ADR 0015). Build time only, never in the app.
    implementation(libs.sqlite.jdbc)

    testImplementation(libs.kotlin.test)
}

tasks.test {
    // The generator test runs against the real token file, so the build logic is proven on every `check`.
    val tokens = rootDir.parentFile.resolve("design/v10/tokens.json")
    inputs.file(tokens).withPathSensitivity(PathSensitivity.NONE) // a changed token file runs the test again
    systemProperty("albayt.tokensFile", tokens.absolutePath)
    systemProperty("albayt.quranSources", rootDir.parentFile.resolve("core/quran/sources").absolutePath)
    // The pictures' generator runs against the design's own 72 files and their list, for the same reason.
    val pictures = rootDir.parentFile.resolve("design/v10/brand/avatars")
    inputs.dir(pictures).withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("albayt.picturesDir", pictures.absolutePath)
}
