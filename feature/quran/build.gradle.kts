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
            api(project(":core:common")) // AppResult: what the search's ViewModel is given back
            api(libs.kotlinx.coroutines.core) // the search follows whether the study is locked
        }
        commonTest.dependencies {
            // The ViewModel test runs the real use cases over fake data (see the Konsist rule's note).
            implementation(project(":core:data"))
            implementation(project(":core:quran"))
            implementation(libs.turbine)
        }
        // The search's rows are tapped as a person taps them, through Compose's test rule.
        named("androidHostTest").dependencies {
            implementation(libs.compose.uiTestJunit4)
            implementation(libs.compose.uiTest)
            implementation(libs.robolectric.annotations)
            // The pictures of the results over the real Quran are taken here, outside the kept ones.
            implementation(libs.roborazzi)
            implementation(libs.roborazzi.core)
            implementation(libs.robolectric.shadowsFramework) // the screen each of those pictures is drawn on
        }
    }
}

compose.resources {
    packageOfResClass = "app.albayt.feature.quran.resources"
}

// The pictures of the results over the real Quran are drawn with the pages' own fonts, when QPC_WOFF_DIR names a
// folder of them, and the index's with the surah-names font, when SURAH_NAMES_WOFF names its file (neither is ever
// committed, ADR 0013); without them the pictures are not made.
val qpcWoffDir = providers.environmentVariable("QPC_WOFF_DIR").orElse("")
val surahNamesWoff = providers.environmentVariable("SURAH_NAMES_WOFF").orElse("")
tasks.withType<Test>().configureEach {
    inputs.property("qpcWoffDir", qpcWoffDir)
    inputs.property("surahNamesWoff", surahNamesWoff)
    environment("QPC_WOFF_DIR", qpcWoffDir.get())
    environment("SURAH_NAMES_WOFF", surahNamesWoff.get())
}
