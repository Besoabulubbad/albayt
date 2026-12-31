plugins {
    id("albayt.kmp.library")
    id("albayt.compose")
    id("albayt.koin")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // platformModule is a Koin Module; LocationProvider returns AppResult.
            api(libs.koin.core)
            api(project(":core:common"))
            implementation(project(":core:localization")) // the choice of the app's language, kept by each platform
            api(libs.kotlinx.coroutines.core) // AppUpdates.state is a StateFlow
        }
        androidMain.dependencies {
            // LocationManagerCompat, ContextCompat; the permission launcher.
            implementation(libs.androidx.core)
            implementation(libs.androidx.annotation) // what only a newer Android has (the phone's word of a call)
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.activity) // ActivityResultContracts
            implementation(libs.androidx.lifecycle.runtimeCompose) // a leave is read again when the screen returns
        }
        named("androidHostTest").dependencies {
            // The compass's arithmetic runs on Android's own sensor code.
            implementation(libs.kotlin.test)
            implementation(libs.robolectric)
            implementation(libs.robolectric.annotations)
            implementation(libs.robolectric.shadowsFramework) // the alarm that was set, and what was notified
            implementation(libs.junit)
        }
    }
}
