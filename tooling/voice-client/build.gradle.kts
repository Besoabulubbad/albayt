// The second trial's phone (docs/research/voice-server.md; ADR 0058, proposed): a developer's app that joins a room
// of the voice server with a pass, listens, and opens the microphone when it has leave. It is not the app: no
// module of the app names it, it names none of them, and nothing here is handed out. It exists so that LiveKit's
// Android library is tried in one place, with what it adds written down, before `:core:voice` is built.
//
//   ./gradlew :tooling:voice-client:assembleDebug :tooling:voice-client:assembleDebugAndroidTest
//   tooling/voice-trial/emulator.sh        the trial on the emulator, with this Mac's voice server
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
