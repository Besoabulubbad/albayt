plugins {
    id("albayt.kmp.feature")
    id("albayt.screenshot")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:platform")) // mobile data, reduced motion for the sheets
        }
        commonTest.dependencies {
            // The ViewModel test runs the real use cases over fake data (see the Konsist rule's note).
            implementation(project(":core:data"))
            implementation(project(":core:quran"))
        }
    }
}

compose.resources {
    packageOfResClass = "app.albayt.feature.quranhub.resources"
}
