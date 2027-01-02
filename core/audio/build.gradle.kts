plugins {
    id("albayt.kmp.library")
    id("albayt.koin")
    id("albayt.radio.table")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    android {
        androidResources {
            enable = true // the download notification's strings, and the reciters' tables, which are assets
        }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:localization")) // a surah's name and the digits the phone shows
            implementation(project(":core:platform")) // whether the phone has a connection
            api(project(":core:model"))
            api(project(":core:common"))
            api(libs.koin.core) // audioModule is public
            // Reads the reciters' tables of times. Resources only: core:audio has no UI.
            implementation(libs.compose.components.resources)
            // The Compose compiler, required by the Compose plugin, needs the runtime on the classpath.
            implementation(libs.compose.runtime)
            api(libs.kotlinx.coroutines.core) // RecitationPlayer.state is a StateFlow
            implementation(libs.ktor.client.core) // calls the recitation function (ADR 0007)
            implementation(libs.kotlinx.serialization.json)
            api(libs.kotlinx.io.core) // the downloaded surahs' files (ADR 0034)
            implementation(libs.ktor.http)
            implementation(libs.ktor.utils) // IOException, caught when there is no connection
            implementation(libs.ktor.io) // reading the download's bytes as they arrive
        }
        androidMain.dependencies {
            // The recitation's player and its media session (ADR 0024).
            implementation(libs.media3.exoplayer)
            api(libs.media3.session) // PlaybackService is a MediaSessionService
            implementation(libs.guava) // MediaController.Builder.buildAsync returns a ListenableFuture
            implementation(libs.media3.common)
            implementation(libs.media3.extractor) // exact seeking in constant-bitrate MP3
            implementation(libs.androidx.core)
            implementation(libs.androidx.annotation) // RequiresApi, StringRes
            implementation(libs.ktor.client.okhttp)
            api(libs.androidx.work.runtime) // RecitationWorkerFactory is a WorkerFactory (ADR 0034)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
            implementation(libs.kotlinx.datetime) // the clock the weekly check is tested with
        }
        named("androidHostTest").dependencies {
            implementation(libs.robolectric)
            implementation(libs.robolectric.annotations)
            implementation(libs.robolectric.shadowsFramework) // Shadows, RuntimeEnvironment
            implementation(libs.junit)
        }
    }
}

// RadioRealTableTest reads the reciter's timings where the function keeps them, and holds the table made from them
// (albayt.radio.table) to what they give; declared, so a cached test result is reused only while they are unchanged.
tasks.withType<Test>().configureEach {
    inputs.file(rootProject.layout.projectDirectory.file("firebase/functions/src/timings/ali-jaber.json"))
        .withPathSensitivity(PathSensitivity.RELATIVE)
        .withPropertyName("reciterTimings")
}

compose.resources {
    packageOfResClass = "app.albayt.core.audio.resources"
}
