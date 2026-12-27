package app.albayt.feature.live

import app.albayt.core.testing.verifySnapshots
import kotlin.test.Test

class ReciteScreenshotsIos {
    @Test
    fun screenshots() = verifySnapshots(reciteSnapshots)
}
