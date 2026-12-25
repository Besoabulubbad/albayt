plugins {
    id("albayt.kmp.library")
    id("albayt.compose")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // Public API: ScreenState(AppError, Loadable), ScreenViewModel (ViewModel, Flow).
            api(project(":core:common"))
            api(project(":core:localization")) // Plural picks by PluralCategory (ADR 0014)
            api(libs.compose.components.resources) // Plural holds StringResources
            api(libs.androidx.lifecycle.viewmodel)
            api(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
        }
        named("androidHostTest").dependencies {
            // The words of a failure are read as the app reads them, from its resources.
            implementation(libs.robolectric)
            implementation(libs.robolectric.annotations)
            implementation(libs.junit)
        }
    }
}

compose.resources {
    packageOfResClass = "app.albayt.core.ui.resources"
}
