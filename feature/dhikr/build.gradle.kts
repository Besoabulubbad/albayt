plugins {
    id("albayt.kmp.feature")
    id("albayt.screenshot")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:model")) // the radio's timer, in the page's state
            api(project(":core:analytics")) // «افتح السورة التي تُتلى» is counted; a start names where it was asked
            api(project(":core:common")) // the clock the live's lines are read by, and a failure's cause in the state
            api(project(":core:realtime")) // the live's part is built over the seam's schedule
            api(project(":core:live")) // a live's id and how it repeats, in the rules' own words
            api(libs.kotlinx.datetime) // the time zone the lives' hours are said in is part of the state
            api(libs.kotlinx.coroutines.core) // the minute's beat the lives' schedule is given is a Flow
            implementation(project(":core:platform")) // the phone's leave to notify, asked before «ذكّرني»
        }
        commonTest.dependencies {
            // The ViewModels are tested over the radio's real player and a sound that makes no noise.
            implementation(project(":core:audio"))
            implementation(project(":core:data"))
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
