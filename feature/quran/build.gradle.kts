plugins {
    id("albayt.kmp.feature")
    id("albayt.screenshot")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:analytics")) // the index counts the tab a person chooses
            api(project(":core:model")) // surahs, ayahs and search results
            api(project(":core:platform")) // DownloadsViewModel takes NetworkInfo; reduced motion for the sheets
            api(project(":core:analytics")) // DownloadsViewModel counts what is asked for and stopped
            implementation(project(":core:common"))
        }
        commonTest.dependencies {
            // The ViewModel test runs the real use cases over fake data (see the Konsist rule's note).
            implementation(project(":core:data"))
            implementation(project(":core:quran"))
            implementation(libs.turbine)
        }
    }
}

compose.resources {
    packageOfResClass = "app.albayt.feature.quran.resources"
}
