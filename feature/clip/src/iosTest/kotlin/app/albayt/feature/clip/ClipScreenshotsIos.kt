package app.albayt.feature.clip

import app.albayt.core.testing.verifySnapshots
import kotlin.test.Test

class ClipScreenshotsIos {
    @Test
    fun screenshots() = verifySnapshots(clipSnapshots)
}
