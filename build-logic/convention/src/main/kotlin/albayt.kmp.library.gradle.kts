// Kotlin Multiplatform library: Android (AGP KMP library plugin) + iOS device and simulator.
// Every core:* and feature:* module starts here (docs/architecture/modules.md).
import app.albayt.buildlogic.libs
import app.albayt.buildlogic.library
import app.albayt.buildlogic.albaytNamespace
import app.albayt.buildlogic.version
import app.albayt.buildlogic.TestTmp
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("albayt.detekt")
    // dependency-analysis 3.x is applied per module (the root only aggregates `buildHealth`).
    id("com.autonomousapps.dependency-analysis")
}

kotlin {
    iosArm64()
    iosSimulatorArm64()

    android {
        namespace = albaytNamespace
        compileSdk {
            version = release(libs.version("android-compileSdk").toInt()) {
                minorApiLevel = libs.version("android-compileSdkMinor").toInt()
            }
        }
        minSdk = libs.version("android-minSdk").toInt()
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    sourceSets {
        commonTest.dependencies {
            implementation(libs.library("kotlin-test"))
        }
    }
}

// A test's temporary files go under the module's own build folder, emptied before each run. Left in the system's
// temporary folder they are never removed: by 26 December 2026 they had grown to 4.4 GB (downloads that the update's
// tests write, copies of the Quran's database, font files). The path is not an input: it differs between working
// copies, and a kept result must still be reused across them.
tasks.withType<Test>().configureEach {
    val folder = layout.buildDirectory.dir("tmp/tests/$name")
    jvmArgumentProviders.add(TestTmp(folder))
    doFirst {
        folder.get().asFile.apply {
            deleteRecursively()
            mkdirs()
        }
    }
}
