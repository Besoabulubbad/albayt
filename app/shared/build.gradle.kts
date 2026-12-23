plugins {
    id("albayt.kmp.library")
    id("albayt.compose")
    id("albayt.koin")
}

compose.resources {
    packageOfResClass = "app.albayt.app.shared.resources"
}

kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:designsystem"))
            implementation(project(":core:localization")) // AppTheme reads the UI language (ADR 0014)
            implementation(project(":core:navigation"))
            implementation(project(":core:common"))
            implementation(project(":core:platform"))
            implementation(project(":core:analytics"))
            implementation(project(":core:quran"))
            api(project(":core:audio")) // the recitation player (ADR 0007, 0024) and its downloads (0034)
            implementation(project(":core:astronomy"))
            implementation(project(":core:database"))
            implementation(project(":core:data"))
            implementation(project(":core:domain"))
            implementation(project(":core:model")) // the ayah the dock names
            // Features, as they land.
            implementation(project(":feature:home"))
            implementation(project(":feature:account"))
            implementation(project(":feature:quran-hub"))
            implementation(project(":feature:mushaf"))
            // initKoin returns Koin's KoinApplication and takes its KoinAppDeclaration.
            api(libs.koin.core)
            implementation(libs.koin.compose) // the shell starts the Mushaf font download (koinInject)
            implementation(libs.navigation3.runtime)
            implementation(libs.navigation3.ui)
            implementation(libs.androidx.lifecycle.viewmodelNavigation3)
            implementation(libs.androidx.savedstate) // the back stack's SavedStateConfiguration
        }
        androidMain.dependencies {
            api(libs.androidx.work.runtime) // WorkManagerSetup returns WorkManager's Configuration
            implementation(libs.androidx.activity.compose) // the window whose bars follow the app's look
            implementation(libs.androidx.core) // WindowCompat
            implementation(libs.kotlinx.coroutines.core)
        }
        named("androidHostTest").dependencies {
            implementation(libs.koin.test)
            implementation(libs.ktor.client.core) // the wiring test names the HTTP client's own types
            // The journeys: the real screens over the real Quran, used as a reader uses them.
            runtimeOnly(libs.compose.uiTestManifest) // the activity they run in
            implementation(libs.compose.uiTestJunit4)
            implementation(libs.compose.uiTest)
            implementation(libs.androidx.activity) // the journey through the whole app presses the activity's Back
            implementation(libs.androidx.testExt.junit) // the rule that gives a journey its activity
            implementation(libs.androidx.work.testing) // background work is held, not run, while a journey walks
            implementation(libs.robolectric)
            implementation(libs.robolectric.annotations)
            implementation(libs.robolectric.shadowsFramework)
            implementation(libs.junit)
        }
    }
}

// As in albayt.screenshot: the Compose test stack's older Espresso cannot start on the newest Robolectric.
dependencies {
    constraints {
        add("androidHostTestImplementation", libs.androidx.espresso.core) {
            because("Espresso < 3.7 cannot initialise on the API 37 Robolectric runtime")
        }
        add("androidHostTestImplementation", "androidx.test:core:1.7.0") {
            because("matches Espresso 3.7.0")
        }
    }
}
