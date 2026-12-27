plugins {
    id("albayt.kmp.library")
}

kotlin {
    // Like the live's rules, these are built for the JVM and for Node beside the phones: where the listening runs,
    // and so where these rules are believed, is the first trial's to say (docs/specs/tracking-rules.md), and nothing
    // here closes either door. The rules name no library, and of the app only the live's own words.
    jvm()
    js {
        nodejs {
            // The longest tests walk every sequence of a small case. Mocha gives a test two seconds unless it is told.
            testTask { useMocha { timeout = "5m" } }
        }
    }

    sourceSets {
        commonMain.dependencies {
            // An ayah, a portion and a moment are the live's words (docs/specs/live-rules.md), and the rules say them.
            api(project(":core:live"))
        }
        // The dependency check reads the JVM's classes by themselves, and asks for the same line here.
        jvmMain.dependencies {
            api(project(":core:live"))
        }
        // The Quran's own counts decide what a word is: one test reads them from the bundled data, on Android.
        named("androidHostTest").dependencies {
            implementation(project(":core:quran"))
            implementation(project(":core:model"))
            implementation(project(":core:common"))
            implementation(libs.koin.core)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.robolectric)
            implementation(libs.robolectric.annotations)
            implementation(libs.robolectric.shadowsFramework) // RuntimeEnvironment
            implementation(libs.junit)
        }
    }
}
