// The second trial's phone (docs/research/voice-server.md; ADR 0058): a developer's app that joins a room of the
// voice server with a pass, listens, and opens the microphone when it has leave. It is not the app: no module of the
// app names it, it names none of them, and nothing here is handed out. It was where LiveKit's Android library was
// first tried; the app's own voice is now `:core:voice`, which took its client, its service and its manifest. This
// one stays as the trial's tool, with its own copy of the client (a tone in the microphone's place, three levels of
// cleaning, the call's sound path), until the owner's hearing with a second phone is done.
//
//   ./gradlew :tooling:voice-client:assembleDebug :tooling:voice-client:assembleDebugAndroidTest
//   node --experimental-strip-types tooling/voice-trial/emulator.ts     the trial on the emulator, with this Mac's server
//   ./gradlew :tooling:voice-client:assembleMeasure                     the library's weight in a shrunk build
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("albayt.detekt")
}

android {
    namespace = "app.albayt.tooling.voiceclient"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "app.albayt.tooling.voiceclient"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "trial"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        // What a published app would carry of the library: shrunk as a release is, for the one kind of processor the
        // phones of today have. It is built to be weighed (docs/research/voice-server.md) and is never handed out.
        create("measure") {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            ndk { abiFilters += "arm64-v8a" }
        }
    }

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

// A developer's build only: there is no release of this.
androidComponents {
    beforeVariants(selector().withBuildType("release")) { variant ->
        variant.enable = false
    }
}

dependencies {
    implementation(libs.livekit.android)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.androidx.core) // ServiceCompat, NotificationCompat, ContextCompat

    androidTestImplementation(libs.androidx.testExt.junit)
    androidTestImplementation(libs.androidx.testRunner)
    androidTestImplementation(libs.androidx.testMonitor)
    androidTestImplementation(libs.junit)
}
