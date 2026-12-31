plugins {
    id("albayt.kmp.feature")
    id("albayt.screenshot")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:model")) // an ayah's address and a page's font, in the page's state
            api(project(":core:common")) // a failure's cause, in the page's state
            api(project(":core:realtime")) // the page is built over the seam's lives, its schedule and its session
            api(project(":core:live")) // a live's id, its states and the rules' own refusals
            api(libs.kotlinx.coroutines.core) // the sound of a live says its state as a StateFlow
            api(libs.kotlinx.datetime) // the phone's own zone, in which the hour of a message is said
            // The phone's own questions (its network, its notifications, the microphone), the screen kept lit, and a call
            // or a lost connection, which the listener's page is given to close a microphone by.
            api(project(":core:platform"))
            implementation(libs.navigationevent.compose) // Back on air asks before it ends a live
        }
        commonTest.dependencies {
            implementation(project(":core:quran")) // the view model's verses are read through a small Quran
            implementation(project(":core:audio")) // the live's turn among the app's sounds
            implementation(project(":core:data")) // the reciter's page reads its pages past a reading it never moves
            implementation(libs.androidx.lifecycle.viewmodel) // a page is closed as the app closes one
        }
        // The page is read and pressed as a screen reader and a finger do, through Compose's test rule.
        named("androidHostTest").dependencies {
            implementation(libs.compose.uiTestJunit4)
            implementation(libs.compose.uiTest)
            implementation(libs.robolectric.annotations)
            implementation(libs.robolectric.shadowsFramework) // RuntimeEnvironment: the film reads the app's own Quran
        }
    }
}

compose.resources {
    packageOfResClass = "app.albayt.feature.live.resources"
}

// What tooling/face/film.sh asks for: the folder, the pictures, the moments and the page fonts. Read here, so that no
// kept configuration answers with an earlier run's.
tasks.withType<Test>().configureEach {
    listOf("FILMS", "FILM", "FILM_AT", "QPC_WOFF_DIR").forEach {
        environment(it, providers.environmentVariable(it).orElse("").get())
    }
}
