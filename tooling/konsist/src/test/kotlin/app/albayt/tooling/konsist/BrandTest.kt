package app.albayt.tooling.konsist

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The app's icon, splash and notification mark are the design's own files (design/v10/brand), copied into each app.
 * A copy that drifts from its original fails here, so the brand is changed in the design's folder first.
 */
class BrandTest {

    private val root = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "settings.gradle.kts").exists() }

    @Test
    fun `the Android brand resources are the design's files`() {
        val design = File(root, "design/v10/brand/android/res")
        val app = File(root, "app/android/src/main/res")
        val originals = design.walkTopDown().filter { it.isFile }.map { it.relativeTo(design).path }.toList()
        assertTrue(originals.size >= ANDROID_FILES, "The design's Android resources are missing: $originals")
        val drifted = originals.filterNot { path -> File(app, path).sameAs(File(design, path)) }
        assertTrue(drifted.isEmpty(), "Not the design's file in app/android: $drifted")
    }

    @Test
    fun `the mark drawn inside the app is the design's file`() {
        val mark = File(root, "core/designsystem/src/commonMain/composeResources/drawable/brand_mark.xml")
        assertTrue(mark.sameAs(File(root, "design/v10/brand/android/res/drawable/ic_stat_bayt.xml")), "brand_mark.xml")
    }

    @Test
    fun `the iOS icons and the lit mark are the design's files`() {
        val design = File(root, "design/v10/brand")
        val assets = File(root, "iosApp/iosApp/Assets.xcassets")
        val pairs = mapOf(
            "AppIcon.appiconset/app-icon-1024.png" to "png/ios-1024.png",
            "AppIcon.appiconset/app-icon-1024-dark.png" to "png/ios-1024-dark.png",
            "AppIcon.appiconset/app-icon-1024-tinted.png" to "png/ios-1024-tinted.png",
            "SplashMark.imageset/mark-lit.svg" to "svg/mark-lit.svg",
        )
        val drifted = pairs.filterNot { (copy, original) -> File(assets, copy).sameAs(File(design, original)) }.keys
        assertTrue(drifted.isEmpty(), "Not the design's file in iosApp: $drifted")
        // The one-colour mark has no colour of its own in the design; the splash gives it the brand's black.
        val mark = File(design, "svg/mark.svg").readText().replace("currentColor", BLACK)
        assertTrue(File(assets, "SplashMark.imageset/mark.svg").readText() == mark, "The splash's mark has drifted")
    }

    private fun File.sameAs(other: File): Boolean = exists() && readBytes().contentEquals(other.readBytes())

    private companion object {
        const val ANDROID_FILES = 8
        const val BLACK = "#0B0B0C"
    }
}
