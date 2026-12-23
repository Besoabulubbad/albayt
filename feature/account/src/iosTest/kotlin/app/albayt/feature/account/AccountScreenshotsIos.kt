package app.albayt.feature.account

import app.albayt.core.testing.verifySnapshots
import kotlin.test.Test

class AccountScreenshotsIos {
    @Test
    fun screenshots() = verifySnapshots(accountSnapshots)
}
