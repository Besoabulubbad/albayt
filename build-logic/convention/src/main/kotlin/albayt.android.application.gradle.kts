// The Android application shell (app:android): edge-to-edge Activity hosting the shared UI.
// Two flavours (ADR 0010): `direct` is the APK handed out, which updates itself; `play` is for Google Play later
// and must never contain self-update code or REQUEST_INSTALL_PACKAGES.
import app.albayt.buildlogic.libs
import app.albayt.buildlogic.store.StoreBuildCheckTask
import app.albayt.buildlogic.voice.VoiceBuildCheckTask
import app.albayt.buildlogic.voice.VoiceNetworkTask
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
// for the permission to install packages. Since the voice library joined the handed-out app (ADR 0058) it is also
// looked at for that library's module and for what it would add: the store's build carries none of it while no build
// of the store can reach a live. Nor does it hold the sign-in or the library that receives our own messages: the
// store's version begins without an account (ADR 0061), and the public privacy page says so.
androidComponents {
    onVariants(selector().withFlavor("distribution" to "play")) { variant ->
        val name = variant.name.replaceFirstChar(Char::uppercase)
        val storeRules = tasks.register<StoreBuildCheckTask>("check${name}StoreRules") {
            group = "verification"
            description = "Fails if the ${variant.name} build updates itself, or holds the voice or a sign-in."
            manifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
            classpath.set(variant.runtimeConfiguration.incoming.resolutionResult.rootComponent)
            forbiddenModules.set(setOf(":core:update", ":core:voice", ":core:accounts"))
            forbiddenPermissions.set(
                setOf(
                    "android.permission.REQUEST_INSTALL_PACKAGES",
                    "android.permission.RECORD_AUDIO",
                    "android.permission.CAMERA",
                    "android.permission.FOREGROUND_SERVICE_MICROPHONE",
                    "android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION",
                    "android.permission.ACCESS_LOCAL_NETWORK",
                ),
            )
            // The store's build never speaks plainly to any host (ADR 0059), whatever setting a build is given.
            forbiddenWords.set(
                setOf(
                    "android:networkSecurityConfig",
                    "android:usesCleartextTraffic=\"true\"",
                    "com.google.firebase.messaging",
                ),
            )
            report.set(layout.buildDirectory.file("reports/store-rules/${variant.name}.txt"))
        }
        tasks.named("check") { dependsOn(storeRules) }
    }
    // The voice in the handed-out app (ADR 0058, ADR 0059). Where the voice server is, is a setting of the build
    // (`-Palbayt.voiceServer=…`), and only a build that was given it carries the voice library at all
    // (`app/android/build.gradle.kts`). For a plain address on the house's own Wi-Fi the build writes into the app
    // the leave to speak plainly to that one host, and the question of the local network; for any other setting, or
    // none, it writes nothing. Then every `direct` build is looked at, on every `check`, against the setting it was
    // given. With none: nothing of the voice is in it, no module, no library, no microphone. With one: the camera
    // and screen sharing are out, the service that holds the sound names the microphone, and plain traffic goes to
    // that host or nowhere.
    onVariants(selector().withFlavor("distribution" to "direct")) { variant ->
        val name = variant.name.replaceFirstChar(Char::uppercase)
        val voiceServer = providers.gradleProperty("albayt.voiceServer").map { it.trim() }.orElse("")
        val voiceNetwork = tasks.register<VoiceNetworkTask>("make${name}VoiceNetwork") {
            address.set(voiceServer)
        }
        variant.sources.res?.addGeneratedSourceDirectory(voiceNetwork, VoiceNetworkTask::res)
        variant.sources.manifests.addGeneratedManifestFile(voiceNetwork, VoiceNetworkTask::manifest)
        val voiceRules = tasks.register<VoiceBuildCheckTask>("check${name}VoiceRules") {
            group = "verification"
            description = "Fails if the ${variant.name} build holds more of the voice than its setting allows (ADR 0058)."
            manifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
            classpath.set(variant.runtimeConfiguration.incoming.resolutionResult.rootComponent)
            address.set(voiceServer)
            made.set(voiceNetwork.flatMap(VoiceNetworkTask::res))
            report.set(layout.buildDirectory.file("reports/voice-rules/${variant.name}.txt"))
        }
        tasks.named("check") { dependsOn(voiceRules) }
    }
}
