package app.albayt.firebase.rules

import app.albayt.core.live.Role
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** A live crosses the edge whole, and what the edge answers about it is what the rules answer. */
class LivesEdgeTest {

    private fun plan(title: String = "تلاوة المساء", repeat: String = "Once", days: Array<String> = emptyArray()) =
        text(
            json(
                "title" to title,
                "portion" to json("kind" to "Hizb", "number" to 3),
                "day" to DAY,
                "minute" to MINUTE,
                "repeat" to repeat,
                "days" to days,
            ),
        )

    private fun set(by: Role = Role.Reciter, plan: String = plan(), at: Double? = HOUR, now: Double = NOW): dynamic =
        read(setLive("live-1", "reciter", by.name, plan, at, now))

    private fun kept(said: dynamic): String = text(said.live)

    private fun whats(said: dynamic, to: String): List<String> =
        said.tell.unsafeCast<Array<dynamic>>().filter { it.to == to }.map { it.what.unsafeCast<String>() }

    @Test
    fun `a live is set by a reciter and an owner and by nobody else`() {
        for (role in Role.entries) {
            val said = set(by = role)
            val expected = when {
                role == Role.Visitor -> "NeedsAccount"
                role.recites -> null
                else -> "NotAReciter"
            }
            assertEquals(expected, said.refused.unsafeCast<String?>(), role.name)
        }
        assertEquals("HourPassed", set(at = NOW).refused.unsafeCast<String?>())
        val live = set().live
        assertEquals("Scheduled", live.phase.unsafeCast<String>())
        assertEquals(HOUR, live.at.unsafeCast<Double>())
        assertEquals("reciter", live.reciter.unsafeCast<String>())
        assertEquals("تلاوة المساء", live.title.unsafeCast<String>())
        assertEquals(3, live.portion.number.unsafeCast<Int>())
        assertEquals(DAY, live.day.unsafeCast<Int>())
        assertEquals(MINUTE, live.minute.unsafeCast<Int>())
        // Set to begin now, it is about to begin, with no hour.
        val now = set(at = null).live
        assertEquals("AboutToBegin", now.phase.unsafeCast<String>())
        assertNull(now.at.unsafeCast<Double?>())
    }

    @Test
    fun `a plan's fault is the rules' and a title is kept without the spaces around it`() {
        assertNull(planFault(plan()))
        assertEquals("NoTitle", planFault(plan(title = "  ")))
        assertEquals("TitleTooLong", planFault(plan(title = "ت".repeat(61))))
        assertEquals("NoDays", planFault(plan(repeat = "OnDays")))
        // The plan's day is a Saturday: chosen days that leave it out are a fault, by the rules' own word.
        assertEquals("DayNotAmongDays", planFault(plan(repeat = "OnDays", days = arrayOf("Friday"))))
        assertNull(planFault(plan(repeat = "OnDays", days = arrayOf("Saturday"))))
        assertNull(planFault(plan(repeat = "OnDays", days = arrayOf("Friday", "Saturday"))))
        assertEquals("تلاوة الفجر", set(plan = plan(title = "  تلاوة   الفجر ")).live.title.unsafeCast<String>())
        assertFailsWith<IllegalArgumentException> { planFault(plan(repeat = "Weekly")) }
    }

    @Test
    fun `time brings a live near its hour and ends one nobody began and each is told once`() {
        val live = kept(set())
        val before = read(liveAt(live, HOUR - 11 * MINUTE_MS))
        assertEquals("Scheduled", before.live.phase.unsafeCast<String>())
        assertEquals(emptyList(), whats(before, "Reminded"))
        val near = read(liveAt(kept(before), HOUR - 10 * MINUTE_MS))
        assertEquals("AboutToBegin", near.live.phase.unsafeCast<String>())
        assertEquals(listOf("AboutToBegin"), whats(near, "Reminded"))
        // Asked again a minute later from what was kept, nobody is told again.
        val still = read(liveAt(kept(near), HOUR - 9 * MINUTE_MS))
        assertEquals(emptyList(), whats(still, "Reminded"))
        val over = read(liveAt(kept(still), HOUR + 60 * MINUTE_MS))
        assertEquals("Ended", over.live.phase.unsafeCast<String>())
        assertEquals("NotBegun", over.live.endReason.unsafeCast<String>())
        assertEquals(listOf("CalledOff"), whats(over, "Reminded"))
        assertEquals(emptyList(), whats(over, "TheService"))
    }

    @Test
    fun `a live is changed and cancelled as the rules decide`() {
        val live = kept(set())
        assertEquals("NotTheReciter", read(replanLive(live, "other", "Reciter", null, null, NOW)).refused)
        assertEquals("NeedsAccount", read(replanLive(live, "other", "Visitor", null, null, NOW)).refused)
        assertEquals(true, read(replanLive(live, "an-owner", "Owner", null, null, NOW)).cancelled)
        val changed = read(replanLive(live, "reciter", "Reciter", plan(title = "تلاوة الفجر"), HOUR + HOUR_MS, NOW))
        assertEquals("تلاوة الفجر", changed.live.title.unsafeCast<String>())
        assertEquals(HOUR + HOUR_MS, changed.live.at.unsafeCast<Double>())
        assertEquals("HourPassed", read(replanLive(live, "reciter", "Reciter", plan(), NOW, NOW)).refused)
        val near = kept(read(liveAt(live, HOUR - 5 * MINUTE_MS)))
        val off = read(replanLive(near, "reciter", "Reciter", null, null, HOUR - 4 * MINUTE_MS))
        assertEquals(listOf("CalledOff"), whats(off, "Reminded"))
        assertFailsWith<IllegalArgumentException> { replanLive(live, "reciter", "Reciter", plan(), null, NOW) }
        // The schedule knows of a live that runs that it does, and not who is in it: it is refused as begun, whoever
        // is away from it, and one whose chat alone is left is over.
        val refusals = listOf("Reciting", "Break", "ReciterAway", "AfterChat").map { phase ->
            val running = read(live)
            running.phase = phase
            read(replanLive(text(running), "reciter", "Reciter", null, null, NOW)).refused.unsafeCast<String>()
        }
        assertEquals(listOf("AlreadyBegun", "AlreadyBegun", "AlreadyBegun", "LiveEnded"), refusals)
    }

    @Test
    fun `a reminder is refused as the rules refuse it`() {
        assertEquals("NeedsAccount", reminderRefusal("Visitor", "Scheduled", true))
        assertNull(reminderRefusal("Member", "Scheduled", true))
        assertNull(reminderRefusal("Member", "AboutToBegin", true))
        assertEquals("AlreadyBegun", reminderRefusal("Member", "Reciting", true))
        assertNull(reminderRefusal("Member", "Reciting", false))
        assertEquals("NoSuchLive", reminderRefusal("Member", "Ended", true))
        assertEquals("NoSuchLive", reminderRefusal("Member", null, false))
    }

    private companion object {
        const val NOW = 1_798_826_400_000.0
        const val MINUTE_MS = 60_000.0
        const val HOUR_MS = 60 * MINUTE_MS
        const val HOUR = NOW + 3 * HOUR_MS
        const val DAY = 20_820
        const val MINUTE = 21 * 60
    }
}
