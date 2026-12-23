package app.albayt.feature.quranhub

import app.albayt.core.testing.verifySnapshots
import kotlin.test.Test

class QuranHubScreenshotsIos {
    @Test
    fun screenshots() = verifySnapshots(quranHubSnapshots)
}
