// A feature module = one area of screens. Library + Compose + Koin + what every feature uses in the same way
// (docs/architecture/modules.md). The rest a feature declares itself, as it uses it: core:common, core:platform,
// core:analytics, Turbine. The dependency check is strict for features, so nothing is given that one of them might
// not use, or might show in its public face when another does not.
import app.albayt.buildlogic.libs
import app.albayt.buildlogic.library

plugins {
    id("albayt.kmp.library")
    id("albayt.compose")
    id("albayt.koin")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:model"))
            api(project(":core:ui"))
            api(project(":core:navigation"))
            api(project(":core:domain"))
            api(libs.library("koin-core"))
            api(libs.library("navigation3-runtime")) // a feature's entries are its public face
            implementation(project(":core:localization"))
            implementation(project(":core:designsystem"))
            implementation(libs.library("koin-compose"))
            implementation(libs.library("koin-composeViewmodel"))
            implementation(libs.library("androidx-lifecycle-viewmodel"))
            implementation(libs.library("androidx-lifecycle-viewmodelCompose"))
            implementation(libs.library("androidx-lifecycle-runtimeCompose"))
            implementation(libs.library("kotlinx-coroutines-core"))
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
            implementation(libs.library("kotlinx-coroutines-test"))
        }
    }
}
