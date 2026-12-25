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
        // The reader's interaction tests (docs/testing/quran.md): real taps through Compose's test rule.
        named("androidHostTest").dependencies {
            implementation(libs.compose.uiTestJunit4)
            implementation(libs.compose.uiTest)
            implementation(libs.robolectric.annotations)
        }
    }
}

compose.resources {
    publicResClass = false
    packageOfResClass = "app.albayt.core.designsystem.resources"
}
