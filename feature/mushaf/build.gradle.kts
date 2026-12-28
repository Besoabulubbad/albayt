plugins {
    id("albayt.kmp.feature")
    id("albayt.screenshot")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:model")) // the page, its lines and its ayahs
            api(project(":core:platform")) // MushafViewModel takes NetworkInfo; sharing a verse, reduced motion
            api(project(":core:analytics")) // MushafViewModel counts what is done with the selected ayahs
            implementation(project(":core:common"))
        }
        commonTest.dependencies {
            // The ViewModel test runs the real use cases over fake data (see the Konsist rule's note).
            implementation(project(":core:data"))
            implementation(project(":core:quran"))
            implementation(project(":core:audio"))
            implementation(project(":core:realtime")) // the live whose dock stands under the page
            implementation(project(":core:live"))
            implementation(libs.kotlinx.datetime) // the test clock's time zone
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

// The reader's tests over the real Mushaf draw each page with its own font when QPC_WOFF_DIR names a folder of the
// page fonts (never committed, ADR 0013), and with Digital Khatt otherwise.
val qpcWoffDir = providers.environmentVariable("QPC_WOFF_DIR").orElse("")
tasks.withType<Test>().configureEach {
    inputs.property("qpcWoffDir", qpcWoffDir)
    environment("QPC_WOFF_DIR", qpcWoffDir.get())
}
