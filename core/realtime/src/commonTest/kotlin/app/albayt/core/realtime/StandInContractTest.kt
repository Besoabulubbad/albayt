package app.albayt.core.realtime

import app.albayt.core.common.Cause
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.testing.ContractWorld
import app.albayt.core.testing.RealtimeContract
import app.albayt.core.testing.Who
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration

/** The stand-in's house as the contract asks for one: its cast are the contract's people. */
internal class StandInWorld(val house: StandInHouse = StandInHouse()) : ContractWorld {
    private var phones = 0

    override suspend fun phone(who: Who): Realtime {
        phones += 1
        val phone = house.phone("${who.name}-$phones")
        when (who) {
            Who.TopOwner -> phone.signInAs(Cast.topOwner)
            Who.Owner -> phone.signInAs(Cast.owner)
            Who.SeniorModerator -> phone.signInAs(Cast.seniorModerator)
            Who.Moderator -> phone.signInAs(Cast.moderator)
            Who.Reciter -> phone.signInAs(Cast.reciter)
            Who.Member -> phone.signInAs(Cast.sara)
            Who.OtherMember -> phone.signInAs(Cast.nour)
            Who.ThirdMember -> phone.signInAs(Cast.omar)
            Who.Newcomer -> SignInProvider.entries.forEach { phone.holds(Cast.newcomer, it) }
            Who.Visitor -> Unit
        }
        return phone
    }

    override suspend fun pass(time: Duration) = house.pass(time)

    override suspend fun failWith(cause: Cause?) = house.failWith(cause)
}

/** The seam's contract, asked of the stand-in (docs/specs/realtime.md, "The contract"). */
class StandInContractTest {

    @Test
    fun `the stand-in keeps every promise of the seam`() = runTest {
        val broken = RealtimeContract.failures(this) { StandInWorld() }
        assertTrue(
            broken.isEmpty(),
            "${broken.size} of ${RealtimeContract.promises.size} do not hold:\n" + broken.joinToString("\n"),
        )
    }

    @Test
    fun `the contract is the one this page was written against`() {
        // A promise that is dropped is dropped on purpose: the count is changed here, with the page.
        assertEquals(PROMISES, RealtimeContract.promises.size)
        assertEquals(PROMISES, RealtimeContract.promises.map { it.name }.toSet().size, "each promise has its own name")
    }

    private companion object {
        const val PROMISES = 36
    }
}
