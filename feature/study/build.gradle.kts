plugins {
    id("albayt.kmp.feature")
    id("albayt.screenshot")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:model")) // an ayah's words, a word and its places
            api(project(":core:analytics")) // a page that cannot be read is counted
            api(project(":core:common"))
            implementation(project(":core:platform")) // reduced motion for the sheets
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.datetime) // the day a finding was written, as the shelf's clock has it
            // The ViewModel tests run the real use cases over fake data (see the Konsist rule's note).
            implementation(project(":core:data"))
            implementation(project(":core:quran"))
        }
        // The pages are read and pressed as a screen reader and a finger do, through Compose's test rule.
        named("androidHostTest").dependencies {
            implementation(libs.compose.uiTestJunit4)
            implementation(libs.compose.uiTest)
            implementation(libs.robolectric.annotations)
        }
    }
}

compose.resources {
    packageOfResClass = "app.albayt.feature.study.resources"
}
