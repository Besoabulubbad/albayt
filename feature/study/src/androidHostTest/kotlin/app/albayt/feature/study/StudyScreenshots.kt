package app.albayt.feature.study

import app.albayt.core.designsystem.preview.PreviewVariant
import app.albayt.core.testing.ScreenshotSuite
import app.albayt.core.testing.SnapshotCase
import org.robolectric.ParameterizedRobolectricTestRunner

class StudyScreenshots(case: SnapshotCase, variant: PreviewVariant) : ScreenshotSuite(case, variant) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}[{1}]")
        fun parameters() = screenshotParameters(studySnapshots + searchSnapshots + togetherSnapshots)
    }
}
