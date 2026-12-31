plugins {
    id("albayt.kmp.library")
    id("albayt.compose")
    id("albayt.tokens")
    id("albayt.screenshot")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:model")) // PageFont, in rememberMushafFontFamily's signature
            // The theme takes its layout direction from the UI language (ADR 0014).
            api(project(":core:localization"))
            // Generated Motion.kt exposes CubicBezierEasing; the palette and roles use runtime's @Immutable.
            api(libs.compose.animationCore)
            api(libs.compose.animation) // PageChange hands the navigation display its ContentTransform
            // The bundled fonts (Font(Res.font.…)).
            implementation(libs.compose.components.resources)
            implementation(libs.navigationevent.compose) // Back closes an open sheet first
            implementation(libs.kotlinx.coroutines.core) // PrintedPage reports the selection from a LaunchedEffect
        }
        androidMain.dependencies {
            implementation(libs.androidx.annotation) // IdRes: a place in a widget's layout
        }
        // The reader's interaction tests (docs/testing/quran.md): real taps through Compose's test rule.
        named("androidHostTest").dependencies {
            implementation(libs.compose.uiTestJunit4)
            implementation(libs.compose.uiTest)
            implementation(libs.robolectric.annotations)
            implementation(libs.robolectric.shadowsFramework) // the home screen a widget's pictures are drawn on
        }
    }
}

// PicturePickerTest reads the design's list of the pictures; declared, so a cached test result is reused only while
// the list is unchanged. (The pictures themselves reach the app through the plugin `albayt.tokens`.)
tasks.withType<Test>().configureEach {
    inputs.file(rootProject.layout.projectDirectory.file("design/v10/brand/avatars/avatars.json"))
        .withPathSensitivity(PathSensitivity.RELATIVE)
        .withPropertyName("personPictures")
}

compose.resources {
    publicResClass = false
    packageOfResClass = "app.albayt.core.designsystem.resources"
}
