package app.albayt.feature.shelf

import app.albayt.core.testing.verifySnapshots
import kotlin.test.Test

class ShelfScreenshotsIos {
    @Test
    fun screenshots() = verifySnapshots(shelfSnapshots + arrangedSnapshots)
}
