// Speed tests (docs/testing/README.md, "How the device tests are run"): Macrobenchmark measures the real app from
// outside, as a person meets it. A separate test module, as the library requires; it installs and drives the
// `direct` build of the app.
//
//   ./gradlew :tooling:benchmark:connectedBenchmarkAndroidTest
//
// Numbers from an emulator are for checking that the tests run, never for a bar (docs/testing/README.md).
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.test")
    id("albayt.detekt")
}

android {
    namespace = "app.albayt.tooling.benchmark"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // The app has two flavours (ADR 0010); the speed tests drive the one that is handed out.
        missingDimensionStrategy("distribution", "direct")
    }

    buildTypes {
        // Matches the app's `benchmark` build type: the release build, signed with the debug key so it installs.
        create("benchmark") {
            isDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
        }
    }

    targetProjectPath = ":app:android"
    experimentalProperties["android.experimental.self-instrumenting"] = true

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

// Only the benchmark build type is built: a debug build of the app would measure nothing true.
androidComponents {
    beforeVariants(selector().all()) { variant ->
        variant.enable = variant.buildType == "benchmark"
    }
}

dependencies {
    implementation(libs.androidx.benchmark.macro)
    implementation(libs.androidx.testExt.junit)
    implementation(libs.androidx.uiautomator)
    implementation(libs.junit)
}
