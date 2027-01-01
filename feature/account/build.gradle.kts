plugins {
    id("albayt.kmp.feature")
    id("albayt.screenshot")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:designsystem")) // a wallpaper is part of its pages' state
            api(project(":core:localization")) // SettingsViewModel takes the language's choice
            api(project(":core:common")) // SettingsViewModel takes the clock
            api(project(":core:platform")) // AppUpdates, which the update's row shows
            api(project(":core:model")) // how the month is counted is part of the settings' state
            api(project(":core:analytics")) // SettingsViewModel counts which setting was changed
            api(libs.kotlinx.datetime) // the last check's hour, and the day an account was made, are part of the state
            api(project(":core:realtime")) // حسابي is built over the seam: the session and the person's own account
            api(project(":core:live")) // a role, and what a name may be, in the rules' own words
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
