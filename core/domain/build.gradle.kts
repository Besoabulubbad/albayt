plugins {
    id("albayt.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // Use cases speak the data layer's interfaces (repositories and the Quran engine's readers).
            api(project(":core:data"))
            api(project(":core:analytics")) // UsageCounting is the switch over Analytics
            api(project(":core:quran")) // the Quran engine's readers (QuranReader, QuranStudy)
            api(project(":core:audio")) // Listening wraps the recitation player (ADR 0024)
            implementation(project(":core:clip")) // Clips hides what makes a film (ADR 0074)
            api(project(":core:realtime")) // the seam to the service: RoleHeld follows its session
            api(project(":core:live")) // whether a role is one that is never counted; the live a page leaves
            api(project(":core:model"))
            api(project(":core:common"))
            api(libs.kotlinx.datetime) // LocalDate in the public API (reading time, the week)
            api(libs.kotlinx.coroutines.core)
            api(libs.koin.core)
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
            implementation(project(":core:quran"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
