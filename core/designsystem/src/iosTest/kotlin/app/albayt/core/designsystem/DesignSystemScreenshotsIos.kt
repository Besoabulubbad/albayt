package app.albayt.core.designsystem

import app.albayt.core.designsystem.sheet.designSystemSnapshots
import app.albayt.core.testing.AtBothEnds
import app.albayt.core.testing.verifySnapshots
import kotlin.test.Test

class DesignSystemScreenshotsIos {
    @Test
    fun screenshots() = verifySnapshots(designSystemSnapshots, AtBothEnds)
}
