package app.albayt.feature.quran

import app.albayt.core.testing.verifySnapshots
import kotlin.test.Test

class QuranHubScreenshotsIos {
    @Test
    fun screenshots() = verifySnapshots(quranHubSnapshots)
}
