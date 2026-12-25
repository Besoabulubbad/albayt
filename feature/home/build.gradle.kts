plugins {
    id("albayt.kmp.feature")
    id("albayt.screenshot")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:model")) // the moon as the main page shows it
            api(project(":core:analytics")) // a tap on a locked place is counted
            api(project(":core:common")) // HomeViewModel takes the DispatcherProvider
        }
        commonTest.dependencies {
            // The ViewModel test runs the real use case over a fixed sky (see the Konsist rule's note).
            implementation(project(":core:data"))
            implementation(libs.kotlinx.datetime)
            implementation(libs.turbine)
        }
        // The line «قريبًا» is watched as the page comes and goes, through Compose's test rule.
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
