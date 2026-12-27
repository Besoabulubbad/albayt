// Root build: plugins are declared here (apply false) so every module resolves the same versions, and
// repository-wide tooling (dependency analysis, the build-logic test suite) is configured once.
plugins {
    base
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidTest) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.sqldelight) apply false
    alias(libs.plugins.googleServices) apply false
    alias(libs.plugins.firebaseCrashlytics) apply false
    alias(libs.plugins.dependencyAnalysis)
}

tasks.check {
    dependsOn(gradle.includedBuild("build-logic").task(":convention:test"))
}

// The analyser's per-module tasks are never taken from the build cache: their cache key misses a change of package
// (a rename of the package, ADR 0021 and ADR 0037, restored summaries naming the old classes and buildHealth reported
// every module as unused). They are quick to recompute.
subprojects {
    tasks.configureEach {
        if (javaClass.name.startsWith("com.autonomousapps.")) {
            outputs.doNotCacheIf("dependency-analysis cache keys miss package moves") { true }
        }
    }
}

// `./gradlew buildHealth`. Applied per module by the convention plugins; the root aggregates. Every category fails,
// in every module.
dependencyAnalysis {
    structure {
        // Compose Multiplatform: we declare org.jetbrains.compose.* coordinates, which resolve to androidx.compose.*
        // on Android. One bundle so the analyser does not ask for the androidx twins.
        bundle("compose-multiplatform") {
            listOf("runtime", "foundation", "ui", "material3", "animation", "components").forEach {
                includeGroup("org.jetbrains.compose.$it")
            }
            listOf("runtime", "foundation", "ui", "material3", "animation").forEach {
                includeGroup("androidx.compose.$it")
            }
        }
        // The JetBrains multiplatform forks of AndroidX resolve to Google's artifacts on Android (as in Sojourn).
        bundle("lifecycle") {
            includeGroup("org.jetbrains.androidx.lifecycle")
            includeGroup("androidx.lifecycle")
        }
        bundle("savedstate") {
            includeGroup("org.jetbrains.androidx.savedstate")
            includeGroup("androidx.savedstate")
        }
        bundle("navigationevent") {
            includeGroup("org.jetbrains.androidx.navigationevent")
            includeGroup("androidx.navigationevent")
        }
        bundle("navigation3") {
            includeGroup("org.jetbrains.androidx.navigation3")
            includeGroup("androidx.navigation3")
        }
        // koinViewModel() is inline, so its bytecode points at koin-core-viewmodel.
        bundle("koin-viewmodel") {
            includeDependency("io.insert-koin:koin-compose-viewmodel")
            includeDependency("io.insert-koin:koin-core-viewmodel")
        }
        // LiveKit's library speaks in WebRTC's types and OkHttp's (an address server, the client it may be handed),
        // and brings both at the versions it was built with (ADR 0058). `:core:voice` names LiveKit alone, so that
        // the three never drift apart; nothing else in the app declares LiveKit.
        bundle("livekit") {
            primary("io.livekit:livekit-android")
            includeDependency("io.livekit:livekit-android")
            includeDependency("io.github.webrtc-sdk:android-prefixed")
            includeDependency("com.squareup.okhttp3:okhttp")
        }
    }
    issues {
        all {
            onAny { severity("warn") }
            onUnusedDependencies {
                severity("fail")
                // albayt.kmp.library gives every module kotlin-test, ready for its first test.
                exclude("org.jetbrains.kotlin:kotlin-test")
            }
            onUsedTransitiveDependencies {
                severity("fail")
                // The JUnit bridge and reflection come with the test runtime, not with our code (as in Sojourn).
                exclude("org.jetbrains.kotlin:kotlin-test-junit", "org.jetbrains.kotlin:kotlin-reflect")
                // Nullness marks on WorkManager's own signatures, carried into the classes that override them; our
                // code never writes one.
                exclude("org.jspecify:jspecify")
            }
            onIncorrectConfiguration { severity("fail") }
            onCompileOnly { severity("fail") }
            onRuntimeOnly { severity("fail") }
            onUnusedAnnotationProcessors { severity("fail") }
            onRedundantPlugins { severity("fail") }
        }
        project(":app:android") {
            onIncorrectConfiguration {
                severity("fail")
                // The analyser looks at the debug build only and asks for `directDebugImplementation`; every
                // `direct` build updates itself (ADR 0010).
                exclude(":core:update")
                // The word that a version was published is the handed-out app's too (ADR 0049).
                exclude(":core:domain", "com.google.firebase:firebase-messaging", "com.google.firebase:firebase-common")
                // The stand-in for the service is bound by the debug build alone, of either flavour
                // (docs/specs/realtime.md); here too the analyser asks for `directDebugImplementation`.
                exclude(":core:realtime")
                // The session and the account on Firebase are bound by every `direct` build (ADR 0057).
                exclude(":core:accounts")
                // The sound of a live is bound by every `direct` build that was given a voice server (ADR 0058).
                exclude(":core:voice")
            }
        }
    }
}
