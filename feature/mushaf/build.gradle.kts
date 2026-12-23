plugins {
    id("albayt.kmp.feature")
    id("albayt.screenshot")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:model")) // the page, its lines and its ayahs
            api(project(":core:platform")) // MushafViewModel takes NetworkInfo; sharing a verse, reduced motion
            implementation(project(":core:common"))
        }
        commonTest.dependencies {
            // The ViewModel test runs the real use cases over fake data (see the Konsist rule's note).
            implementation(project(":core:data"))
            implementation(project(":core:quran"))
            implementation(project(":core:audio"))
        }
        // The reader's interaction tests (docs/testing/quran.md): real swipes through Compose's test rule.
        named("androidHostTest").dependencies {
            implementation(libs.compose.uiTestJunit4)
            implementation(libs.compose.uiTest)
            implementation(libs.robolectric.annotations)
        }
    }
}

compose.resources {
    packageOfResClass = "app.albayt.feature.mushaf.resources"
}
