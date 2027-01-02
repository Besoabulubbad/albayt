plugins {
    id("albayt.kmp.feature")
    id("albayt.screenshot")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:model")) // the run of a clip, and a clip made
            api(project(":core:common"))
            api(project(":core:designsystem")) // the clip as it is drawn, and a choice of its looks
            api(project(":core:platform")) // the network in use, the screen kept lit, reduced motion
            implementation(libs.navigationevent.compose) // Back from a clip being made, or made, returns to its setting
        }
        named("androidHostTest").dependencies {
            implementation(libs.compose.uiTestJunit4)
            implementation(libs.compose.uiTest)
            implementation(libs.robolectric.annotations)
        }
    }
}

compose.resources {
    packageOfResClass = "app.albayt.feature.clip.resources"
}
