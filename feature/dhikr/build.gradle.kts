plugins {
    id("albayt.kmp.feature")
    id("albayt.screenshot")
}

kotlin {
    sourceSets {
        commonTest.dependencies {
            implementation(libs.turbine)
        }
        // The page is read and pressed as a screen reader and a finger do, through Compose's test rule.
        named("androidHostTest").dependencies {
            implementation(project(":core:model")) // the theme the page is drawn in names the form of Quran text
            implementation(libs.compose.uiTestJunit4)
            implementation(libs.compose.uiTest)
            implementation(libs.robolectric.annotations)
        }
    }
}

compose.resources {
    packageOfResClass = "app.albayt.feature.dhikr.resources"
}
