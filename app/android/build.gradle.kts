plugins {
    id("albayt.android.application")
}

/** The small file beside the app file of the newest release (ADR 0041). */
val updateFeed = "https://github.com/Besoabulubbad/albayt/releases/latest/download/latest.json"

android {
    namespace = "app.albayt"

    defaultConfig {
        // Permanent after the first store upload (ADR 0037).
        applicationId = "app.albayt"
        versionCode = 1
        versionName = "0.1.0"
    }

    buildFeatures {
        resValues = true
    }

    productFlavors {
        named("direct") {
            // Where the handed-out app asks for its next version (ADR 0041). A build for a trial names another place.
            resValue("string", "update_feed", providers.gradleProperty("albayt.updateFeed").getOrElse(updateFeed))
        }
    }
}

dependencies {
    implementation(project(":app:shared"))
    implementation(project(":core:audio")) // RecitationDownloaderOwner, for the transfer service (ADR 0034)
    implementation(project(":core:common")) // the notifications' look
    "directImplementation"(project(":core:update")) // only the handed-out app updates itself (ADR 0010)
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
