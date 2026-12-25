package app.albayt.core.live

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** A live that repeats (the answers, point 16). */
class PlanTest {

    /** 1 January 1970 was a Thursday, and 25 December 2026, day 20,812, is a Friday. */
    @Test
    fun `a day knows its weekday`() {
        assertEquals(Weekday.Thursday, LocalDay(0).weekday)
        assertEquals(Weekday.Wednesday, LocalDay(-1).weekday)
        assertEquals(Weekday.Friday, LocalDay(20_812).weekday)
    }

    @Test
    fun `a live that does not repeat has no next time`() {
        assertNull(PLAN.next(recited = true))
    }

    @Test
    fun `a daily live is the next day at the same minute with the hizb after the last one recited`() {
        val plan = PLAN.copy(repeat = Repeat.Daily)
        assertEquals(NextTime(plan.day + 1, plan.minute, Portion.Hizb(4)), plan.next(recited = true))
        assertEquals(NextTime(plan.day + 1, plan.minute, Portion.Hizb(3)), plan.next(recited = false))
    }

    @Test
    fun `a live on chosen days is the next of those days`() {
        val friday = LocalDay(20_812)
        val plan = PLAN.copy(day = friday, repeat = Repeat.OnDays(setOf(Weekday.Monday, Weekday.Friday)))
        assertEquals(friday + 3, plan.next(recited = true)?.day)
        assertEquals(friday + 7, plan.copy(repeat = Repeat.OnDays(setOf(Weekday.Friday))).next(recited = true)?.day)
        assertNull(plan.copy(repeat = Repeat.OnDays(emptySet())).next(recited = true))
    }

    @Test
    fun `the hizb after a juz is the one after its second and after the sixtieth comes the first`() {
        assertEquals(
            Portion.Hizb(7),
            PLAN.copy(portion = Portion.Juz(3), repeat = Repeat.Daily).next(recited = true)?.portion,
        )
        assertEquals(Portion.Hizb(1), Portion.after(60))
        assertEquals(Portion.Hizb(1), Portion.after(null))
        // After a surah or a range the hizb cannot be said without the Quran's data: the service fills it.
        val surah = PLAN.copy(portion = Portion.Surah(18), repeat = Repeat.Daily)
        assertEquals(NextTime(surah.day + 1, surah.minute, null), surah.next(recited = true))
    }
}
