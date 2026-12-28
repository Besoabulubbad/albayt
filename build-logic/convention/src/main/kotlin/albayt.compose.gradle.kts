// Compose Multiplatform for a KMP library module: compiler plugin, runtime/foundation/ui, resources,
// preview tooling. Material is not added, here or anywhere: the components are core:designsystem's own.
import app.albayt.buildlogic.libs
import app.albayt.buildlogic.library

plugins {
    // Declared here (not only in albayt.kmp.library) so this script gets the `kotlin { android { … } }` accessors.
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    android {
        androidResources {
            enable = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            // `api`: a UI module's public composables expose @Composable (runtime), Modifier (ui) and
            // foundation types such as PaddingValues in their signatures — they are part of its ABI.
            api(libs.library("compose-runtime"))
            api(libs.library("compose-foundation"))
            api(libs.library("compose-ui"))
            implementation(libs.library("compose-components-resources"))
            implementation(libs.library("compose-uiToolingPreview"))
        }
        androidMain.dependencies {
            implementation(libs.library("compose-uiTooling"))
        }
    }
}
