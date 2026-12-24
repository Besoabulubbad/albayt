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
    }
}

compose.resources {
    packageOfResClass = "app.albayt.feature.home.resources"
}
