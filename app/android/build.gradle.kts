import app.albayt.buildlogic.release.ReleaseFilesTask
import app.albayt.buildlogic.release.ReleaseVersion
import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.variant.ResValue
import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

plugins {
    id("albayt.android.application")
    alias(libs.plugins.googleServices)
    alias(libs.plugins.firebaseCrashlytics)
}

/** Where the releases are published (ADR 0041): the app file and the small file beside it. */
val releases = "https://github.com/Besoabulubbad/albayt/releases"

/**
 * The version being built. The release workflow gives the tag's (`-Palbayt.version=0.1.0`); without it the build is
 * a developer's, older than every release.
 */
val release: ReleaseVersion =
    providers.gradleProperty("albayt.version").map(ReleaseVersion::parse).getOrElse(ReleaseVersion.Development)

/**
 * The key releases are signed with. It lives only in GitHub's secrets and with the owner (ADR 0010); the release
 * workflow, or a trial on the owner's machine, names it through the environment. Without it a release build is
 * unsigned and cannot be installed.
 */
val keystore: String? = providers.environmentVariable("ALBAYT_KEYSTORE").orNull

/**
 * The app's Firebase settings (`google-services.json`) are not in the repository: the release workflow and a trial
 * put the file beside this one. Without it the build still works, and that app counts nothing and reports no crash.
 */
googleServices {
    missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN
}

android {
    namespace = "app.albayt"

    defaultConfig {
        // Permanent after the first store upload (ADR 0037).
        applicationId = "app.albayt"
        versionCode = release.code
        versionName = release.name
    }

    buildFeatures {
        resValues = true
    }

    signingConfigs {
        if (keystore != null) {
            create("release") {
                // The second scheme is what every phone we support checks; the third lets the key be changed one
                // day without losing the installed apps.
                enableV2Signing = true
                enableV3Signing = true
                storeFile = file(keystore)
                storePassword = providers.environmentVariable("ALBAYT_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("ALBAYT_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("ALBAYT_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
        }
    }

    // The voice library's native code is carried for the two kinds of processor phones have (ADR 0058,
    // docs/specs/realtime.md, "The voice"). Its code for the two kinds of an Intel processor is left out: it is
    // 31 MB that no phone the app runs on would load, and for one of the two LiveKit's own part has no code at
    // all. On such a device the voice is not bound (`carries`, `:core:voice`). Only the `direct` build holds the
    // library, so for the store's build these lines leave out nothing.
    packaging {
        jniLibs {
            excludes += setOf(
                "lib/x86/liblkjingle_peerconnection_so.so",
                "lib/x86_64/liblkjingle_peerconnection_so.so",
                "lib/x86_64/liblivekit_ffi.so",
                // The loader LiveKit's own part is found with (JNA) comes for seven kinds of processor, three of
                // which no Android of today runs on. It is kept for the two the voice is carried for.
                "lib/x86/libjnidispatch.so",
                "lib/x86_64/libjnidispatch.so",
                "lib/armeabi/libjnidispatch.so",
                "lib/mips/libjnidispatch.so",
                "lib/mips64/libjnidispatch.so",
            )
        }
    }

    // `DeveloperBuild` has two files: the debug build's, which can bind the stand-in for the service, and the one
    // of every build that is handed out or measured, which holds nothing (docs/specs/realtime.md, "What is bound").
    sourceSets {
        getByName("release").kotlin.directories.add("src/published/kotlin")
        getByName("benchmark").kotlin.directories.add("src/published/kotlin")
    }
}

androidComponents {
    // The stand-in for the service, in a developer's build alone and only when asked for
    // (`-Palbayt.standIn=true`, or the name of one of its people): off by default, and no other build reads it.
    onVariants(selector().withBuildType("debug")) { variant ->
        val standIn = providers.gradleProperty("albayt.standIn").orElse("")
        variant.resValues.put(variant.makeResValueKey("string", "stand_in"), standIn.map { ResValue(it) })
    }
    onVariants(selector().withFlavor("distribution" to "direct")) { variant ->
        // Where the handed-out app asks for its next version (ADR 0041). Only a release asks by itself: a
        // developer's build asks nowhere, unless a trial names a place (`-Palbayt.updateFeed=https://…`).
        val release = variant.buildType == "release"
        val published = if (release) "$releases/latest/download/latest.json" else ""
        val feed = providers.gradleProperty("albayt.updateFeed").orElse(published)
        variant.resValues.put(variant.makeResValueKey("string", "update_feed"), feed.map { ResValue(it) })
        // The earlier place, asked too by a person who chose early versions (ADR 0043): the small file of the
        // standing release `early`, which every tried version is copied to (`-Palbayt.updateFeedEarly=` for a trial).
        val publishedEarly = if (release) "$releases/download/early/latest.json" else ""
        val early = providers.gradleProperty("albayt.updateFeedEarly").orElse(publishedEarly)
        variant.resValues.put(variant.makeResValueKey("string", "update_feed_early"), early.map { ResValue(it) })
        // Where the voice server is (ADR 0058, ADR 0059; CLAUDE.md: "the live server's address and keys come from
        // build settings"): `-Palbayt.voiceServer=ws://192.168.1.23:7880` for the Mac on the house's Wi-Fi, or the same
        // line in `~/.gradle/gradle.properties`, never in the repository. Without it the app has no voice at all. It
        // is an address and never a key: the way in is a pass a function makes (ADR 0054). What a plain address adds
        // to the app (plain traffic to that one host, the local network's question) is written by the build
        // (`make…VoiceNetwork`, build-logic) and read back on every `check` (`check…VoiceRules`).
        val voiceServer = providers.gradleProperty("albayt.voiceServer").orElse("")
        variant.resValues.put(variant.makeResValueKey("string", "voice_server"), voiceServer.map { ResValue(it) })

        if (release) {
            tasks.register<ReleaseFilesTask>("directReleaseFiles") {
                group = "publishing"
                description = "The signed app file and the small file beside it, as a release publishes them."
                apkFolder.set(variant.artifacts.get(SingleArtifact.APK))
                loader.set(variant.artifacts.getBuiltArtifactsLoader())
                // Asked of the task itself, so a release is never made under the developer's version or unsigned.
                version.set(providers.gradleProperty("albayt.version").orElse(""))
                signed.set(keystore != null)
                lowestAllowed.set(providers.gradleProperty("albayt.lowestAllowed"))
                minSdk.set(libs.versions.android.minSdk.get().toInt())
                notes.set(providers.gradleProperty("albayt.releaseNotes").orElse(""))
                downloadFrom.set("$releases/download")
                into.set(layout.buildDirectory.dir("release"))
                // "No version for everyone carries a plain address" (ADR 0059): the files a release publishes are
                // never made from a build that was given the house's own voice server.
                val plainVoice = voiceServer.map { it.trim().startsWith("ws://") }
                doFirst {
                    check(!plainVoice.get()) {
                        "albayt.voiceServer is a plain address of the house's Wi-Fi: no release is published with it (ADR 0059)."
                    }
                }
            }
        }
    }
}

dependencies {
    implementation(project(":app:shared"))
    implementation(project(":core:audio")) // RecitationDownloaderOwner, for the transfer service (ADR 0034)
    implementation(project(":core:common")) // the notifications' look
    implementation(project(":core:firebase")) // keeps words out of crash reports, from the first moment
    "debugImplementation"(project(":core:realtime")) // a developer's build can bind the stand-in for the service
    "directImplementation"(project(":core:update")) // only the handed-out app updates itself (ADR 0010)
    // The word that a version was published (ADR 0049): only the app that updates itself listens for it.
    "directImplementation"(platform(libs.firebase.bom))
    "directImplementation"(libs.firebase.messaging)
    "directImplementation"(libs.firebase.common) // FirebaseApp: is Firebase there at all
    "directImplementation"(project(":core:domain")) // the switch «النسخ المبكرة»
    // The session and the person's own account on Firebase (ADR 0054, ADR 0057). Only the app that has the switch
    // «النسخ المبكرة» offers the way in, so only it holds the sign-in's libraries.
    "directImplementation"(project(":core:accounts"))
    // The sound of a live, by LiveKit's library (ADR 0058). Only the app that has a service behind the seam can be
    // given a pass into a room, so only it holds the library; the store's build is checked for it
    // (`check…StoreRules`), and this one for what the library may add (`check…VoiceRules`).
    "directImplementation"(project(":core:voice"))
    "directImplementation"(libs.kotlinx.coroutines.core)
    implementation(libs.androidx.activity) // enableEdgeToEdge
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen) // the lit door before the first frame (design v10 I3)
    implementation(libs.compose.runtime) // setContent { App() }
    implementation(libs.compose.ui)
    implementation(libs.koin.android) // androidContext()
    implementation(libs.koin.core) // initKoin's KoinAppDeclaration
    implementation(libs.androidx.work.runtime) // Configuration.Provider
    // Installs the app's profile when it comes as a file, and lets the speed tests compile it.
    runtimeOnly(libs.androidx.profileinstaller)
}
