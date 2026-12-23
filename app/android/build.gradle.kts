plugins {
    id("albayt.android.application")
}

android {
    namespace = "app.albayt"

    defaultConfig {
        // Permanent after the first store upload (ADR 0037).
        applicationId = "app.albayt"
        versionCode = 1
        versionName = "0.1.0"
    }
}

dependencies {
    implementation(project(":app:shared"))
    implementation(project(":core:audio")) // RecitationDownloaderOwner, for the transfer service (ADR 0034)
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
