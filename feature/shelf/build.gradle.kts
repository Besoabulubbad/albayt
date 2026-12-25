plugins {
    id("albayt.kmp.feature")
    id("albayt.screenshot")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:model")) // a kept ayah, a collection, the form its verses are drawn in
            api(project(":core:analytics")) // the ViewModels count what is opened from the shelf
            api(project(":core:common")) // ShelfViewModel takes the clock: a bookmark's day is said against today
            api(libs.kotlinx.datetime) // the day a bookmark was kept is part of the shelf's state
            implementation(project(":core:platform")) // reduced motion for the sheets
        }
        commonTest.dependencies {
            // The ViewModel tests run the real use cases over fake data (see the Konsist rule's note).
            implementation(project(":core:data"))
            implementation(project(":core:quran"))
        }
        // The rows are read and pressed as a screen reader and a finger do, through Compose's test rule.
        named("androidHostTest").dependencies {
            implementation(libs.compose.uiTestJunit4)
            implementation(libs.compose.uiTest)
            implementation(libs.robolectric.annotations)
        }
    }
}

compose.resources {
    packageOfResClass = "app.albayt.feature.shelf.resources"
}
