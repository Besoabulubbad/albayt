package app.albayt.feature.moon

import app.albayt.core.testing.verifySnapshots
import kotlin.test.Test

class MoonScreenshotsIos {
    @Test
    fun screenshots() = verifySnapshots(moonSnapshots)
}
