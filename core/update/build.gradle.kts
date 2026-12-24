plugins {
    id("albayt.kmp.library")
    id("albayt.koin")
}

kotlin {
    android {
        androidResources {
            enable = true // the update notification's words
        }
    }
    sourceSets {
        commonMain.dependencies {
            api(project(":core:platform")) // AppUpdates, which this module carries out
            api(project(":core:common"))
            api(libs.koin.core) // updateModule is public
            api(libs.kotlinx.coroutines.core) // the engine's scope
            implementation(libs.kotlinx.serialization.json) // the small file beside the app file
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.core) // the small file and the app file, over HTTPS
            implementation(libs.ktor.client.okhttp)
            implementation(libs.ktor.http)
            implementation(libs.ktor.io)
            implementation(libs.androidx.core) // NotificationCompat
            implementation(project(":core:localization")) // the notification's digits
            api(libs.androidx.work.runtime) // UpdateWorkerFactory is a WorkerFactory
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.kotlinx.datetime) // the test clock's time zone
        }
        named("androidHostTest").dependencies {
            implementation(libs.ktor.client.mock)
            implementation(libs.androidx.work.testing) // the background check, run by hand
            implementation(libs.guava) // WorkManager answers a question about its work with a ListenableFuture
            implementation(libs.robolectric)
            implementation(libs.robolectric.annotations)
            implementation(libs.robolectric.shadowsFramework)
            implementation(libs.robolectric.shadowapi) // a SigningInfo to fill, for the signer's test
            implementation(libs.junit)
        }
    }
}
