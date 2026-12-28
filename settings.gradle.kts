rootProject.name = "albayt"

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        // LiveKit's Android library (ADR 0058; `:core:voice`, and the trial's app) names one library that is published
        // on JitPack alone: its maker's own copy of Twilio's audioswitch. Only that group is ever asked of JitPack.
        maven("https://jitpack.io") {
            mavenContent { includeGroup("com.github.davidliu") }
        }
    }
}

// Application shells
include(":app:android")
include(":app:shared")

// Core layers and features. A module is here only while it holds code, and docs/architecture/modules.md names
// every one (ModulesTest).
include(":core:model")
include(":core:common")
include(":core:localization")
include(":core:designsystem")
include(":core:ui")
include(":core:navigation")
include(":core:platform")
include(":core:quran")
include(":core:astronomy")
include(":core:audio")
include(":core:live")
include(":core:tracking")
include(":core:realtime")
include(":core:update")
include(":core:database")
include(":core:analytics")
include(":core:firebase")
include(":core:accounts")
// The sound of a live, by LiveKit's library: the one module of the app that holds it (ADR 0058)
include(":core:voice")
include(":core:data")
include(":core:domain")
include(":core:testing")

// Features
include(":feature:home")
include(":feature:moon")
include(":feature:account")
include(":feature:quran")
include(":feature:mushaf")
include(":feature:shelf")
include(":feature:dhikr")
include(":feature:live")

// The live's rules as the functions import them (docs/research/accounts-on-firebase-emulator.md)
include(":firebase:rules")
// The tracking's rules as the program on the Mac imports them (docs/research/verse-tracking.md, part 7)
include(":server:rules")

// Tooling
include(":tooling:konsist")
include(":tooling:detekt-rules")
include(":tooling:benchmark")
include(":tooling:tracking-check")
// The second trial's phone: LiveKit's Android library in an app of its own, kept as the trial's tool beside
// `:core:voice` (docs/research/voice-server.md)
include(":tooling:voice-client")
