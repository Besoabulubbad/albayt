plugins {
    id("albayt.kmp.feature")
    id("albayt.screenshot")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:common")) // SettingsViewModel takes the clock
            api(project(":core:platform")) // AppUpdates, which the update's row shows
            api(project(":core:model")) // how the month is counted is part of the settings' state
            api(project(":core:analytics")) // SettingsViewModel counts which setting was changed
            api(libs.kotlinx.datetime) // the last check's hour, in the phone's own time, is part of the state
        }
        commonTest.dependencies {
            implementation(project(":core:data")) // the settings are kept through its preferences
            implementation(libs.turbine)
        }
        // A row's line is read as a screen reader and an eye do, through Compose's test rule.
        named("androidHostTest").dependencies {
            implementation(libs.compose.uiTestJunit4)
            implementation(libs.compose.uiTest)
            implementation(libs.robolectric.annotations)
        }
    }
}

compose.resources {
    packageOfResClass = "app.albayt.feature.account.resources"
}
