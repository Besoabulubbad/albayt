package app.albayt.core.testing

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import app.albayt.core.designsystem.preview.AppPreview
import app.albayt.core.designsystem.preview.PreviewVariant
import app.albayt.core.designsystem.preview.PreviewVariants
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The Android screenshot runner. A module declares one subclass in `androidHostTest`:
 *
 * ```
 * class DesignSystemScreenshots(case: SnapshotCase, variant: PreviewVariant) : ScreenshotSuite(case, variant) {
 *     companion object {
 *         @JvmStatic @ParameterizedRobolectricTestRunner.Parameters(name = "{0}[{1}]")
 *         fun parameters() = screenshotParameters(designSystemSnapshots)
 *     }
 * }
 * ```
 *
 * Each case × variant is its own test, rendered through `AppPreview` and captured from its node once idle. Every case
 * is also held once to what a screen reader needs of a page ([HeardRules]). Robolectric
 * renders on the API 36 runtime with native graphics (Sojourn found the API 37 runtime dropping Compose frames).
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [ScreenshotSuite.SDK], qualifiers = ScreenshotSuite.DEVICE)
abstract class ScreenshotSuite(private val case: SnapshotCase, private val variant: PreviewVariant) {

    /**
     * A variant that is a whole screen is drawn on a device of that size. It is set before the next rule opens the
     * window; every other variant keeps the class's device, so its pictures are what they were.
     */
    @get:Rule(order = 0)
    val device: ExternalResource = object : ExternalResource() {
        override fun before() {
            val height = variant.heightDp ?: return
            val turn = if (variant.widthDp > height) "land" else "port"
            RuntimeEnvironment.setQualifiers("w${variant.widthDp}dp-h${height}dp-$turn-$DENSITY")
        }
    }

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    @Test
    fun screenshot() {
        composeRule.setContent {
            Box(Modifier.testTag(SNAPSHOT_TAG)) {
                AppPreview(
                    variant,
                    night = case.screen == SnapshotScreen.NightPage,
                    wide = case.screen == SnapshotScreen.WidePage,
                ) { case.content() }
            }
        }
        composeRule.onNodeWithTag(SNAPSHOT_TAG).captureRoboImage(
            filePath = "${case.name}_${variant.id}.png",
            roborazziOptions = tolerantOptions(),
        )
        // What is heard is the same in every variant, so it is asked of one.
        if (variant == PreviewVariants.Standard.first()) {
            val broken = HeardRules.broken(composeRule)
            if (broken.isNotEmpty()) throw AssertionError("As a screen reader meets it: " + broken.joinToString("; "))
        }
    }

    companion object {
        const val SDK = 36
        private const val DENSITY = "xxhdpi"
        const val DEVICE = "w390dp-h844dp-$DENSITY"
        private const val SNAPSHOT_TAG = "albayt-snapshot"

        /**
         * How much of a picture may differ from the kept one.
         *
         * - **Where the pictures are recorded, none of it.** They are recorded on a Mac with Apple's chip, and there
         *   a fresh drawing is the kept picture byte for byte (measured on 24 December 2026: all 1198 Android
         *   pictures). So no change passes unseen. The smallest real ones measured that day: an icon drawn at 18
         *   where it was 20 moved 0.026 % of a picture's pixels, and a button's icon at 16 where it was 20 moved
         *   0.31 %. Both would have passed under the 0.5 % this check allowed everywhere before.
         * - **On any other machine, 0.5 %,** as before. Pictures recorded on macOS and drawn on Linux differ in the
         *   anti-aliased edges of thin strokes (icons); how much has not been measured again, so that machine keeps
         *   its room until it is.
         */
        @OptIn(ExperimentalRoborazziApi::class)
        internal fun tolerantOptions() = RoborazziOptions(
            compareOptions = RoborazziOptions.CompareOptions(changeThreshold = changeThreshold()),
        )

        /** The share of a picture's pixels that may differ on a machine with this system and this chip. */
        fun changeThreshold(
            os: String = System.getProperty("os.name").orEmpty(),
            chip: String = System.getProperty("os.arch").orEmpty(),
        ): Float = if (os.startsWith("Mac") && chip == "aarch64") EXACT else OTHER_MACHINES

        private const val EXACT = 0f
        private const val OTHER_MACHINES = 0.005f

        /**
         * Every case in `PreviewVariants.Standard`; cases marked `fullMatrix` in all of `PreviewVariants.Matrix`; a
         * case that is a whole `screen` also in `PreviewVariants.Screens`.
         */
        fun screenshotParameters(cases: List<SnapshotCase>): List<Array<Any>> = cases.flatMap { case ->
            val variants = if (case.fullMatrix) PreviewVariants.Matrix else PreviewVariants.Standard
            val screens = if (case.screen != null) PreviewVariants.Screens else emptyList()
            (variants + screens).map { arrayOf<Any>(case, it) }
        }
    }
}

/**
 * Compares [picture], drawn by the test itself (a widget, which no screen of the app holds), with the one kept as
 * [name], as closely as a screen's is.
 */
fun comparePicture(picture: Bitmap, name: String) =
    picture.captureRoboImage(filePath = "$name.png", roborazziOptions = ScreenshotSuite.tolerantOptions())
