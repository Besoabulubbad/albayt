plugins {
    id("albayt.kmp.library")
    id("albayt.compose")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core) // LanguageChoice.language is a StateFlow
        }
        named("androidHostTest").dependencies {
            implementation(libs.robolectric)
            implementation(libs.robolectric.shadowsFramework)
            implementation(libs.robolectric.annotations)
            implementation(libs.junit)
        }
    }
}
