package app.albayt.feature.study

import app.albayt.core.testing.verifySnapshots
import kotlin.test.Test

class StudyScreenshotsIos {
    @Test
    fun screenshots() = verifySnapshots(studySnapshots + searchSnapshots + togetherSnapshots)
}
