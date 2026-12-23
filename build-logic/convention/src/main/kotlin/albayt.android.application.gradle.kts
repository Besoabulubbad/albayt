// The Android application shell (app:android): edge-to-edge Activity hosting the shared UI.
// Two flavours (ADR 0010): `direct` is the APK handed out, which updates itself; `play` is for Google Play later
// and must never contain self-update code or REQUEST_INSTALL_PACKAGES.
import app.albayt.buildlogic.libs
import app.albayt.buildlogic.store.StoreBuildCheckTask
import app.albayt.buildlogic.version
import com.android.build.api.artifact.SingleArtifact
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("albayt.detekt")
    id("com.autonomousapps.dependency-analysis")
}

android {
    compileSdk {
        version = release(libs.version("android-compileSdk").toInt()) {
            minorApiLevel = libs.version("android-compileSdkMinor").toInt()
        }
    }

    defaultConfig {
        minSdk = libs.version("android-minSdk").toInt()
        targetSdk = libs.version("android-targetSdk").toInt()
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("direct") {
            dimension = "distribution"
            isDefault = true
        }
        create("play") {
            dimension = "distribution"
        }
    }

    buildTypes {
        release {
            // R8 on; keep rules live in proguard-rules.pro and are completed in the release phase.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // What the speed tests drive (tooling/benchmark): the release build, signed with the debug key so that it
        // installs on a test device. Never handed out.
        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
            isDebuggable = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

// The dependency check of ADR 0010: every `play` build is looked at, on every `check`, for self-update code and
// for the permission to install packages.
androidComponents {
    onVariants(selector().withFlavor("distribution" to "play")) { variant ->
        val name = variant.name.replaceFirstChar(Char::uppercase)
        val storeRules = tasks.register<StoreBuildCheckTask>("check${name}StoreRules") {
            group = "verification"
            description = "Fails if the ${variant.name} build can update itself (ADR 0010)."
            manifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
            classpath.set(variant.runtimeConfiguration.incoming.resolutionResult.rootComponent)
            forbiddenModules.set(setOf(":core:update"))
            forbiddenPermissions.set(setOf("android.permission.REQUEST_INSTALL_PACKAGES"))
            report.set(layout.buildDirectory.file("reports/store-rules/${variant.name}.txt"))
        }
        tasks.named("check") { dependsOn(storeRules) }
    }
}
