package app.albayt.core.testing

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
 * Each case × variant is its own test, rendered through `AppPreview` and captured from its node once idle. Robolectric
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
                AppPreview(variant, night = case.screen == SnapshotScreen.NightPage) { case.content() }
            }
        }
        composeRule.onNodeWithTag(SNAPSHOT_TAG).captureRoboImage(
            filePath = "${case.name}_${variant.id}.png",
            roborazziOptions = tolerantOptions(),
        )
    }

    companion object {
        const val SDK = 36
        private const val DENSITY = "xxhdpi"
        const val DEVICE = "w390dp-h844dp-$DENSITY"
        private const val SNAPSHOT_TAG = "albayt-snapshot"

        /**
         * A 0.5 % pixel tolerance, as on iOS. Baselines recorded on macOS and verified on Linux CI differ only in the
         * anti-aliased edges of thin vector strokes (icons); text and colours match exactly. A changed glyph, colour or
         * layout moves far more pixels than this.
         */
        @OptIn(ExperimentalRoborazziApi::class)
        private fun tolerantOptions() = RoborazziOptions(
            compareOptions = RoborazziOptions.CompareOptions(changeThreshold = CHANGE_THRESHOLD),
        )

        private const val CHANGE_THRESHOLD = 0.005f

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
