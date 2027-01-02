plugins {
    id("albayt.kmp.library")
    id("albayt.koin")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    android {
        androidResources {
            enable = true // the table of times is an asset; the folder a clip is shared from is named in XML
        }
    }
    sourceSets {
        commonMain.dependencies {
            api(project(":core:model"))
            api(project(":core:common"))
            api(libs.koin.core) // clipModule is public
            api(libs.kotlinx.coroutines.core) // the voice says where it is in flows
            // Reads the bundled table of times. Resources only: core:clip has no UI.
            implementation(libs.compose.components.resources)
            // The Compose compiler, required by the Compose plugin, needs the runtime on the classpath.
            implementation(libs.compose.runtime)
            implementation(libs.ktor.client.core) // one ayah's part of the recitation's file
            implementation(libs.ktor.http)
            implementation(libs.ktor.io)
            implementation(libs.kotlinx.io.core)
        }
        androidMain.dependencies {
            implementation(libs.media3.exoplayer) // the clip heard before it is made
            implementation(libs.media3.common)
            implementation(libs.media3.extractor)
            api(libs.androidx.core) // FileProvider, which ClipFiles is: a clip is handed to the app the person chose
            implementation(libs.androidx.annotation)
            implementation(libs.androidx.annotationExperimental) // Media3 marks what may still change with it
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
        named("androidHostTest").dependencies {
            implementation(libs.robolectric)
            implementation(libs.robolectric.annotations)
            implementation(libs.robolectric.shadowsFramework)
            implementation(libs.junit)
        }
    }
}

compose.resources {
    packageOfResClass = "app.albayt.core.clip.resources"
}
