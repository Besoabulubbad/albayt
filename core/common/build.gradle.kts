plugins {
    id("albayt.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.datetime)
        }
        named("androidHostTest").dependencies {
            // Connections is judged over Android's own description of a network.
            implementation(libs.robolectric)
            implementation(libs.robolectric.annotations)
            implementation(libs.robolectric.shadowsFramework)
            implementation(libs.junit)
        }
    }
}
