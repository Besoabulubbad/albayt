plugins {
    id("albayt.kmp.feature")
    id("albayt.screenshot")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:model")) // the radio's timer, in the page's state
            api(project(":core:analytics")) // «افتح السورة التي تُتلى» is counted; a start names where it was asked
        }
        commonTest.dependencies {
            // The ViewModels are tested over the radio's real player and a sound that makes no noise.
            implementation(project(":core:audio"))
            implementation(project(":core:data"))
            implementation(project(":core:common"))
            implementation(libs.kotlinx.datetime) // the time zone of the clock the tests hold
            implementation(libs.turbine)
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
    packageOfResClass = "app.albayt.feature.dhikr.resources"
}
