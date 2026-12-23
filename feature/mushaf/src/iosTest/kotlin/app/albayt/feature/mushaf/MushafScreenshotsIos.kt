package app.albayt.feature.mushaf

import app.albayt.core.testing.verifySnapshots
import kotlin.test.Test

class MushafScreenshotsIos {
    @Test
    fun screenshots() = verifySnapshots(mushafSnapshots)
}
