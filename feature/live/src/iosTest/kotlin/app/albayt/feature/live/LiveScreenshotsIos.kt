package app.albayt.feature.live

import app.albayt.core.testing.verifySnapshots
import kotlin.test.Test

class LiveScreenshotsIos {
    @Test
    fun screenshots() = verifySnapshots(liveSnapshots)
}
