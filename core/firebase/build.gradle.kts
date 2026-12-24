plugins {
    id("albayt.kmp.library")
    id("albayt.koin")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:analytics")) // firebaseModule gives the AnalyticsSink
            api(libs.koin.core) // firebaseModule is public
            api(libs.ktor.client.core) // InstallForgetter takes the HTTP client; it asks our function to delete an install
            implementation(libs.ktor.http)
            implementation(libs.ktor.utils) // IOException, caught when there is no connection
            implementation(libs.kotlinx.coroutines.core)
        }
        androidMain.dependencies {
            // Firebase's own Android libraries, at the versions its list of versions holds together (ADR 0048).
            implementation(project.dependencies.platform(libs.firebase.bom))
            implementation(libs.firebase.analytics)
            implementation(libs.firebase.crashlytics)
            implementation(libs.firebase.installations) // deleted when the person turns counting off
            implementation(project(":core:common")) // DispatcherProvider
            implementation(libs.koin.android) // androidContext()
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
    }
}
