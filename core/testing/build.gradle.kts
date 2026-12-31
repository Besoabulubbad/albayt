plugins {
    id("albayt.kmp.library")
    id("albayt.compose")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // SnapshotCase and the runners render through AppPreview.
            api(project(":core:designsystem"))
            // runAppTest and TestDispatcherProvider for ViewModel and use-case tests.
            api(project(":core:common"))
            // Fakes for the platform adapters.
            api(project(":core:platform"))
            // RecordingSink: what the app would have sent.
            api(project(":core:analytics"))
            // The seam's contract, which the module of every implementation runs (RealtimeContract).
            api(project(":core:realtime"))
            api(project(":core:live"))
            implementation(libs.kotlin.test)
            api(libs.kotlinx.coroutines.test)
            api(libs.kotlinx.coroutines.core)
        }
        androidMain.dependencies {
            // ScreenshotSuite: its subclasses inherit the runner, config and compose rule.
            api(libs.robolectric)
            api(libs.robolectric.annotations)
            // RuntimeEnvironment: a whole-screen variant is drawn on a device of its own size.
            implementation(libs.robolectric.shadowsFramework)
            api(libs.junit)
            api(libs.compose.uiTestJunit4)
            implementation(libs.roborazzi)
            implementation(libs.roborazzi.core)
            implementation(libs.differ) // RoborazziOptions.CompareOptions (the screenshot tolerance)
            // The stage of the main page's moving pictures stands in the app's theme: its language, and its settings.
            implementation(project(":core:localization"))
            implementation(project(":core:model"))
            // Registers the test activity for the compose rule under Robolectric; needed at runtime only.
            runtimeOnly(libs.compose.uiTestManifest)
        }
        iosMain.dependencies {
            // Brings Compose's ui-test (runSkikoComposeUiTest) transitively.
            implementation(libs.roborazzi.composeIos)
        }
    }
}
