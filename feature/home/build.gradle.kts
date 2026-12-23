plugins {
    id("albayt.kmp.feature")
    id("albayt.screenshot")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:common")) // HomeViewModel takes the DispatcherProvider
        }
        commonTest.dependencies {
            // The ViewModel test runs the real use cases over fake data (see the Konsist rule's note).
            implementation(project(":core:data"))
            implementation(project(":core:quran"))
            implementation(libs.kotlinx.datetime)
            implementation(libs.turbine)
        }
    }
}

compose.resources {
    packageOfResClass = "app.albayt.feature.home.resources"
}
