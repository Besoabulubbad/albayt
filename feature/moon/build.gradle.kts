plugins {
    id("albayt.kmp.feature")
    id("albayt.screenshot")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:model")) // the moon and the city as the page shows them
            api(project(":core:common")) // MoonViewModel takes the DispatcherProvider
            api(project(":core:platform")) // the approximate location, the compass, the leave to notify
            api(libs.kotlinx.coroutines.core) // MoonReminding.choices is a Flow
            implementation(libs.kotlinx.datetime) // times in the city's own time
        }
        commonTest.dependencies {
            // The ViewModel test runs the real use cases over a fixed sky and a short city list.
            implementation(project(":core:data"))
            implementation(project(":core:analytics")) // the city's choice may be counted; here it is not
            implementation(libs.turbine)
        }
        // The city's search is pressed and typed into as a finger does, through Compose's test rule.
        named("androidHostTest").dependencies {
            implementation(libs.compose.uiTestJunit4)
            implementation(libs.compose.uiTest)
            implementation(libs.robolectric.annotations)
        }
    }
}

compose.resources {
    packageOfResClass = "app.albayt.feature.moon.resources"
}
