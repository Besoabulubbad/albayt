package app.albayt.feature.live

import app.albayt.core.testing.verifySnapshots
import kotlin.test.Test

class ToolsScreenshotsIos {
    @Test
    fun screenshots() = verifySnapshots(toolsSnapshots)
}
