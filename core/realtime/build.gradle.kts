plugins {
    id("albayt.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // The seam speaks the live's own words (a role, a request, a refusal), and its stand-in asks the same
            // rules the service will (docs/specs/realtime.md). No network library and nothing of Firebase is here:
            // what talks to a real server is bound behind these interfaces from its own module (ADR 0054).
            api(project(":core:live"))
            api(project(":core:common")) // a failure is one of the nine causes
            api(libs.kotlinx.coroutines.core) // every area is a StateFlow and requests that suspend
            api(libs.koin.core) // realtimeModule: the default binding, and the stand-in's
        }
        commonTest.dependencies {
            implementation(project(":core:testing")) // the seam's contract, which every implementation passes
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
