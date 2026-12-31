plugins {
    id("albayt.kmp.library")
    id("albayt.koin")
}

// The module on the Android emulator, with the voice server of this Mac (docs/specs/realtime.md, "The voice").
// It needs the server, a room and passes, so it is run by `tooling/voice-trial/module.ts` and never by itself:
//   ./gradlew :core:voice:assembleAndroidDeviceTest
//   node --experimental-strip-types tooling/voice-trial/module.ts

kotlin {
    android {
        androidResources {
            enable = true // the words of the notification that holds the sound
        }
    }
    sourceSets {
        commonMain.dependencies {
            // The voice as the app sees it (`Voice`), and the pass it is entered with, are the seam's
            // (docs/specs/realtime.md). The rules here answer that interface over a few narrow things, and name
            // no library.
            api(project(":core:realtime"))
            implementation(project(":core:common")) // a failure is one of the nine causes
            implementation(project(":core:live")) // the word of the ayah that was heard is read by the live's rules
            api(libs.kotlinx.coroutines.core) // the narrow things speak in flows and scopes
        }
        androidMain.dependencies {
            implementation(project(":core:localization")) // the notifications' words, in the app's language
            // LiveKit's Android library, with WebRTC (ADR 0058). This is the one module of the app that holds it.
            implementation(libs.livekit.android)
            implementation(libs.androidx.core) // ServiceCompat, NotificationCompat, ContextCompat
            implementation(project(":core:platform")) // NetworkInfo: whether the phone has a connection
            api(libs.koin.core) // voiceModule is public
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
        named("androidHostTest").dependencies {
            implementation(libs.robolectric)
            implementation(libs.robolectric.annotations)
            implementation(libs.robolectric.shadowsFramework)
            implementation(libs.robolectric.shadowapi) // ReflectionHelpers: a phone of another processor
            implementation(libs.junit)
        }
        named("androidDeviceTest").dependencies {
            implementation(libs.androidx.testExt.junit)
            implementation(libs.androidx.testMonitor)
            runtimeOnly(libs.androidx.testRunner) // AndroidJUnitRunner
            implementation(libs.junit)
        }
    }
}
