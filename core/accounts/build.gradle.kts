plugins {
    id("albayt.kmp.library")
    id("albayt.koin")
}

// The contract and the whole flow against the Firebase emulator suite (docs/specs/realtime.md, "The Android side").
// They need the emulators running, so they are asked for by name and never run with the ordinary checks:
//   firebase/emulator.sh "cd ../.. && ./gradlew :core:accounts:testAndroidHostTest -PaccountsEmulator=true"
val accountsEmulator = providers.gradleProperty("accountsEmulator").map(String::toBoolean).orElse(false)

kotlin {
    android {
        androidResources {
            enable = true // the words of the account's notifications
        }
    }
    sourceSets {
        commonMain.dependencies {
            // The seam this module stands behind (docs/specs/realtime.md), and the live's words it answers in.
            api(project(":core:realtime"))
            implementation(project(":core:live"))
            implementation(project(":core:common")) // a failure is one of the nine causes
            implementation(libs.kotlinx.coroutines.core)
            // The functions are asked with the callable protocol over the app's own HTTP client (ADR 0057): no
            // functions library of Firebase's is added.
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.http)
            implementation(libs.ktor.utils) // IOException, caught when there is no connection
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.serialization.core) // SerializationException: an answer that is not JSON
        }
        androidMain.dependencies {
            implementation(project(":core:localization")) // the notifications' words, in the app's language
            // Firebase Authentication, at the version the pinned list holds together (ADR 0048, ADR 0057).
            implementation(project.dependencies.platform(libs.firebase.bom))
            implementation(libs.firebase.auth)
            implementation(libs.firebase.common) // FirebaseApp: is Firebase there at all, and the project's id
            // Google's sheet (ADR 0057): Credential Manager, its Play services side for phones before Android 14,
            // and the library that reads Google's answer.
            implementation(libs.androidx.credentials)
            runtimeOnly(libs.androidx.credentials.playServicesAuth)
            implementation(libs.googleid)
            // A phone is told of its person's account (ADR 0054): the phone's address at Firebase Cloud Messaging,
            // which is the install's own id, and Android's notifications to say what arrived.
            implementation(libs.firebase.messaging)
            implementation(libs.firebase.installations)
            implementation(libs.androidx.core) // NotificationCompat
            implementation(project(":core:platform")) // NetworkInfo: whether the phone has a connection
            api(libs.koin.core) // accountsModule is public
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
        named("androidHostTest").dependencies {
            implementation(project(":core:testing")) // the seam's contract
            implementation(libs.robolectric)
            implementation(libs.robolectric.annotations)
            implementation(libs.robolectric.shadowsFramework) // RuntimeEnvironment
            implementation(libs.junit)
            implementation(libs.ktor.client.okhttp)
        }
    }
}

tasks.withType<Test>().configureEach {
    inputs.property("accountsEmulator", accountsEmulator)
    systemProperty("albayt.accountsEmulator", accountsEmulator.get().toString())
}
