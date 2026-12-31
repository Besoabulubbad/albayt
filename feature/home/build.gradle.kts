plugins {
    id("albayt.kmp.feature")
    id("albayt.screenshot")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:localization")) // the language that is asked for and answered
            api(project(":core:model")) // the moon as the main page shows it
            api(project(":core:common")) // HomeViewModel takes the DispatcherProvider
            api(project(":core:realtime")) // HomeViewModel follows the session for the head's way to the account
        }
        commonTest.dependencies {
            // The ViewModel test runs the real use case over a fixed sky (see the Konsist rule's note).
            implementation(project(":core:data"))
            implementation(project(":core:analytics")) // the city's choice may be counted; here it is not
            implementation(project(":core:live")) // the stand-in's people, who sign in for the head's tests
            implementation(libs.kotlinx.datetime)
            implementation(libs.turbine)
        }
        // The head is pressed and read as a screen reader reads it, through Compose's test rule.
        named("androidHostTest").dependencies {
            implementation(libs.compose.uiTestJunit4)
            implementation(libs.compose.uiTest)
            implementation(libs.robolectric.annotations)
        }
    }
}

compose.resources {
    packageOfResClass = "app.albayt.feature.home.resources"
}
