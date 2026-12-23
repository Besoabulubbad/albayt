package app.albayt.feature.home

import app.albayt.core.testing.verifySnapshots
import kotlin.test.Test

class HomeScreenshotsIos {
    @Test
    fun screenshots() = verifySnapshots(homeSnapshots)
}
