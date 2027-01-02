plugins {
    id("albayt.kmp.library")
    id("albayt.compose")
    id("albayt.koin")
}

compose.resources {
    packageOfResClass = "app.albayt.app.shared.resources"
}

kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:designsystem"))
            implementation(project(":core:localization")) // AppTheme reads the UI language (ADR 0014)
            implementation(project(":core:navigation"))
            implementation(project(":core:common"))
            implementation(project(":core:ui")) // the shared words of a failure, for the update's line
            implementation(project(":core:platform"))
            implementation(project(":core:analytics"))
            implementation(project(":core:firebase")) // where usage counts go (ADR 0048)
            implementation(project(":core:quran"))
            api(project(":core:audio")) // the recitation player (ADR 0007, 0024) and its downloads (0034)
            implementation(project(":core:clip")) // the sound of a clip and what makes it (ADR 0074)
            implementation(project(":core:astronomy"))
            implementation(project(":core:database"))
            implementation(project(":core:data"))
            api(project(":core:domain")) // studyDoor is what a build binds its own StudyDoor with
            implementation(project(":core:realtime")) // the seam to the service, bound to nothing by default
            implementation(project(":core:live")) // the role the main page's line names (H1e)
            implementation(project(":core:model")) // the ayah the dock names
            // Features, as they land.
            implementation(project(":feature:home"))
            implementation(project(":feature:moon"))
            implementation(project(":feature:account"))
            implementation(project(":feature:quran"))
            implementation(project(":feature:mushaf"))
            implementation(project(":feature:shelf"))
            implementation(project(":feature:study"))
            implementation(project(":feature:clip"))
            implementation(project(":feature:dhikr"))
            implementation(project(":feature:live"))
            // initKoin returns Koin's KoinApplication and takes its KoinAppDeclaration.
            api(libs.koin.core)
            implementation(libs.koin.compose) // the shell starts the Mushaf font download (koinInject)
            // The shell decorates each page's entry; the dependency check reads that as part of its face.
            api(libs.navigation3.runtime)
            implementation(libs.navigation3.ui)
            implementation(libs.androidx.lifecycle.viewmodelNavigation3)
            implementation(libs.androidx.savedstate) // the back stack's SavedStateConfiguration
            implementation(libs.navigationevent.compose) // Back on the alarm's page is «ليس الآن»
        }
        androidMain.dependencies {
            api(libs.androidx.work.runtime) // WorkManagerSetup returns WorkManager's Configuration
            api(libs.androidx.activity) // showRingingAlarm is asked of the alarm's own window, a ComponentActivity
            implementation(libs.androidx.activity.compose) // the window whose bars follow the app's look
            implementation(libs.androidx.core) // WindowCompat
            implementation(libs.kotlinx.coroutines.core)
        }
        named("androidHostTest").dependencies {
            implementation(project(":core:testing")) // RecordingSink: what the app would have sent
            implementation(libs.koin.test)
            implementation(libs.kotlinx.coroutines.test) // two windows that wait for one ask
            implementation(libs.ktor.client.core) // the wiring test names the HTTP client's own types
            // The journeys: the real screens over the real Quran, used as a reader uses them.
            runtimeOnly(libs.compose.uiTestManifest) // the activity they run in
            implementation(libs.compose.uiTestJunit4)
            implementation(libs.compose.uiTest)
            implementation(libs.androidx.activity) // the journey through the whole app presses the activity's Back
            implementation(libs.androidx.testExt.junit) // the rule that gives a journey its activity
            // The reader's journey puts the app behind another and brings it back (the version the constraint below
            // holds the test stack to).
            implementation("androidx.test:core:1.7.0")
            // The daily reading's journey hands the app a notification's tap, as the phone does.
            implementation(libs.androidx.testMonitor)
            implementation(libs.androidx.work.testing) // background work is held, not run, while a journey walks
            implementation(libs.kotlinx.datetime) // the Moon's journey holds the clock in a city's own time
            // The dock's journey reads every page of the app from the registry its keys are saved with.
            implementation(libs.kotlinx.serialization.core)
            implementation(libs.kotlinx.serialization.json) // the main page's pictures read the reciter's own times
            implementation(libs.robolectric)
            implementation(libs.robolectric.annotations)
            implementation(libs.robolectric.shadowsFramework)
            implementation(libs.junit)
        }
    }
}

// The page check (docs/testing/quran.md, "Page rendering") lays real pages out on the real reader. With every check it
// lays out the pages listed in PageCheckTest; the whole Mushaf, all 604 pages, takes minutes and runs only with
// -PpageCheck=true, on the developer's machine, before any change to the page, its fonts or its layout is merged.
val PAGE_FORKS = 5
val pageCheck = providers.gradleProperty("pageCheck").map(String::toBoolean).orElse(false)

// The journeys through the Quran's own screens (the search drawn and typed, the arriving page timed, the pages laid
// out) are three quarters of this module's test time: 190 of 245 seconds, measured on 25 December 2026. They always
// run in the whole check. A change that touches nothing they stand on leaves them to it with -PquranJourneys=false,
// which only tooling/check/reach.sh passes, and only after reading what the change touched.
val quranJourneys = providers.gradleProperty("quranJourneys").map(String::toBoolean).orElse(true)

// The page check draws with the real page fonts when QPC_WOFF_DIR names a folder of them (never committed, ADR 0013).
// The arriving page is also timed with the surah-names font, when SURAH_NAMES_WOFF names its file.
val qpcWoffDir = providers.environmentVariable("QPC_WOFF_DIR").orElse("")
val surahNamesWoff = providers.environmentVariable("SURAH_NAMES_WOFF").orElse("")
tasks.withType<Test>().configureEach {
    // One program walks the whole app, page after page, over the whole Quran: in Gradle's own 512 MB it stood still.
    maxHeapSize = "1536m"
    // Declared, so a result with the fonts is never taken for one without them, nor a whole run for an ordinary one.
    inputs.property("qpcWoffDir", qpcWoffDir)
    environment("QPC_WOFF_DIR", qpcWoffDir.get())
    inputs.property("surahNamesWoff", surahNamesWoff)
    environment("SURAH_NAMES_WOFF", surahNamesWoff.get())
    // What tooling/face/film.sh asks for: the folder, the pictures and the moments. Read here, so that no kept
    // configuration answers with an earlier run's.
    listOf("FILMS", "FILM", "FILM_AT").forEach { environment(it, providers.environmentVariable(it).orElse("").get()) }
    inputs.property("pageCheck", pageCheck)
    inputs.property("quranJourneys", quranJourneys)
    // The whole run's classes refuse to run without this, so one that slips past the filter below fails loudly.
    systemProperty("albayt.pageCheck", pageCheck.get())
    if (pageCheck.get()) {
        // One class a screen; one JVM each.
        maxParallelForks = Runtime.getRuntime().availableProcessors().coerceIn(1, PAGE_FORKS)
        // The fonts' folder is outside the build, so a whole run is never answered from an earlier one.
        outputs.upToDateWhen { false }
        outputs.cacheIf { false }
    } else {
        // The whole package, whatever its classes are called. A pattern on class names once let two search proofs run
        // with every check (core/quran/build.gradle.kts).
        filter { excludeTestsMatching("app.albayt.app.shared.pagecheck.whole.*") }
        if (!quranJourneys.get()) {
            filter {
                excludeTestsMatching("app.albayt.app.shared.Search*")
                excludeTestsMatching("app.albayt.app.shared.ArrivingPageSpeedTest")
                excludeTestsMatching("app.albayt.app.shared.pagecheck.*")
            }
        }
    }
}

// As in albayt.screenshot: the Compose test stack's older Espresso cannot start on the newest Robolectric.
dependencies {
    constraints {
        add("androidHostTestImplementation", libs.androidx.espresso.core) {
            because("Espresso < 3.7 cannot initialise on the API 37 Robolectric runtime")
        }
        add("androidHostTestImplementation", "androidx.test:core:1.7.0") {
            because("matches Espresso 3.7.0")
        }
    }
}
