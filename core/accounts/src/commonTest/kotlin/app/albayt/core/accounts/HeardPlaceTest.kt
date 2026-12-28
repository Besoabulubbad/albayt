package app.albayt.core.accounts

import app.albayt.core.live.Ask
import app.albayt.core.live.Asker
import app.albayt.core.live.Ayah
import app.albayt.core.live.DeviceId
import app.albayt.core.live.Event
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveState
import app.albayt.core.live.LocalDay
import app.albayt.core.live.Moment
import app.albayt.core.live.Opening
import app.albayt.core.live.Outcome
import app.albayt.core.live.PersonId
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.PlaceHead
import app.albayt.core.live.PlaceHeard
import app.albayt.core.live.Plan
import app.albayt.core.live.Portion
import app.albayt.core.live.Role
import app.albayt.core.live.StateAsk
import app.albayt.core.live.decide
import app.albayt.core.live.openLive
import app.albayt.core.live.seenBy
import app.albayt.core.realtime.SeenLive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.TestTimeSource

/** The wheel of one phone, whatever arrives first (docs/specs/realtime.md, "The wheel that follows him"). */
class HeardPlaceTest {
    private val ahmad = Asker(PersonId("ahmad"), Role.Reciter, DeviceId("phone"))
    private val reem = Asker(PersonId("reem"), Role.Member, DeviceId("other"))

    private fun LiveState.go(ask: Ask): LiveState =
        assertIs<Outcome.Done>(decide(Event.Asked(ahmad, ask, asOf))).state

    private fun LiveState.sent() = SeenLive(seenBy(reem), emptyMap(), emptyList())

    private fun <T> orders(of: List<T>): List<List<T>> =
        if (of.isEmpty()) listOf(of) else of.flatMap { first -> orders(of - first).map { listOf(first) + it } }

    @Test
    fun every_order_of_a_press_and_of_what_was_heard_around_it_ends_in_the_same_wheel() {
        val plan = Plan("تلاوة", Portion.Hizb(1), LocalDay(20_000), minute = 0)
        val opened = openLive(LiveId("live"), ahmad, plan, null, Moment(0), emptySet())
        val before = assertIs<Opening.Opened>(opened).state.go(StateAsk.Begin).go(PlaceAsk.MovePlace(FIRST))
        val after = before.go(PlaceAsk.MovePlace(PRESSED))
        val count = after.placeCount
        assertEquals(before.placeCount + 1, count)
        // The service's word, and the Mac's: the ayah of before the press, the press as it heard of it, and the next.
        val arrives = listOf(
            after.sent(),
            PlaceHeard(count - 1, OLD, PlaceHead.Following, said = 1),
            PlaceHeard(count, PRESSED, PlaceHead.Finding, said = 2),
            PlaceHeard(count, NEXT, PlaceHead.Following, said = 3),
        )
        // Each of the four once, and any one of them a second time.
        val rows = orders(arrives.indices.toList()).flatMap { row ->
            listOf(row) + row.flatMap { again -> (0..row.size).map { row.take(it) + again + row.drop(it) } }
        }
        assertTrue(rows.size > orders(arrives).size)
        for (row in rows) {
            val phone = HeardPlace(TestTimeSource())
            var live = before.sent()
            var knows = false
            for (each in row) {
                when (val word = arrives[each]) {
                    // A phone takes a live only when it is newer than the one it holds.
                    is SeenLive -> live = word
                    is PlaceHeard -> phone.told(word)
                }
                knows = knows || each != 1
                val shown = phone.into(live).view.place
                if (knows) assertTrue(shown != OLD && shown != FIRST, "$row shows $shown after the press")
            }
            val wheel = phone.into(live)
            assertEquals(NEXT to PlaceHead.Following, wheel.view.place to wheel.head, "$row")
        }
    }

    private companion object {
        val FIRST = Ayah(2, 255)
        val OLD = Ayah(2, 256)
        val PRESSED = Ayah(2, 260)
        val NEXT = Ayah(2, 261)
    }
}
