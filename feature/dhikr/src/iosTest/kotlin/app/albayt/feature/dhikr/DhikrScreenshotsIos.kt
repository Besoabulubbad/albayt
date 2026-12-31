package app.albayt.feature.dhikr

import app.albayt.core.testing.verifySnapshots
import kotlin.test.Test

class DhikrScreenshotsIos {
    @Test
    fun screenshots() = verifySnapshots(dhikrSnapshots + dailySnapshots + liveSnapshots)
}
