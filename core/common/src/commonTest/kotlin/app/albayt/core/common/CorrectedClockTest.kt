package app.albayt.core.common

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.TestTimeSource

/**
 * The corrected clock (ADR 0052, "Whose clock") over a phone's clock that the test sets and a steady clock that the
 * test moves: time passes on both with [pass], and the phone's own clock alone is changed with [Phone.set].
 */
class CorrectedClockTest {

    private class Phone(var now: Instant) : AppClock {
        override val timeZone: TimeZone = TimeZone.of("Asia/Amman")
        override fun now(): Instant = now

        /** The person, or the network, sets the phone's clock: no time passes. */
        fun set(to: Instant) {
            now = to
        }
    }

    private val steady = TestTimeSource()
    private val phone = Phone(NOON)
    private val clock = CorrectedClock(phone, steady)

    private fun pass(time: Duration, vararg phones: Phone = arrayOf(phone)) {
        steady += time
        phones.forEach { it.now += time }
    }

    @Test
    fun with_no_answer_it_is_the_phones_clock_as_it_is() {
        assertFalse(clock.corrected)
        assertEquals(NOON, clock.now())
        pass(90.seconds)
        assertEquals(NOON + 90.seconds, clock.now())
        // Also when the phone's clock is changed: there is nothing else to go by.
        phone.set(NOON - 3.hours)
        assertEquals(NOON - 3.hours, clock.now())
        assertEquals(phone.today(), clock.today(), "today is the phone's")
    }

    @Test
    fun an_answer_corrects_it_and_time_goes_on_from_there() {
        // The phone is four minutes fast.
        clock.learn(NOON - 4.minutes)
        assertTrue(clock.corrected)
        assertEquals(NOON - 4.minutes, clock.now())
        pass(10.seconds + 250.milliseconds)
        assertEquals(NOON - 4.minutes + 10.seconds + 250.milliseconds, clock.now())
        assertEquals(NOON + 10.seconds + 250.milliseconds, phone.now(), "the phone's own clock is as it was")
    }

    @Test
    fun the_phones_clock_changed_by_an_hour_afterwards_does_not_move_it() {
        clock.learn(NOON)
        pass(5.minutes)
        phone.set(phone.now() + 1.hours)
        assertEquals(NOON + 5.minutes, clock.now(), "set an hour ahead")
        pass(5.minutes)
        phone.set(phone.now() - 2.hours)
        assertEquals(NOON + 10.minutes, clock.now(), "and back")
    }

    @Test
    fun two_phones_an_hour_apart_taught_by_the_same_answer_agree_within_the_answers_one_second() {
        val early = Phone(NOON - 30.minutes)
        val late = Phone(NOON + 30.minutes)
        val first = CorrectedClock(early, steady)
        val second = CorrectedClock(late, steady)
        assertEquals(1.hours, second.now() - first.now(), "an hour apart before any answer")

        // The same answer reaches one phone a little after the other; its time is whole seconds.
        first.learn(NOON)
        pass(700.milliseconds, early, late)
        second.learn(NOON)
        val apart = (second.now() - first.now()).absoluteValue
        assertTrue(apart < 1.seconds, "they are $apart apart")
        pass(6.hours, early, late)
        assertEquals(apart, (second.now() - first.now()).absoluteValue, "and stay so")
    }

    @Test
    fun a_missing_or_absurd_time_is_ignored() {
        // Before the app existed, and too far ahead to be an answer of ours.
        clock.learn(Instant.parse("1994-11-06T08:49:37Z"))
        clock.learn(CorrectedClock.EARLIEST - 1.seconds)
        clock.learn(CorrectedClock.LATEST)
        clock.learn(Instant.parse("2262-01-01T00:00:00Z"))
        assertFalse(clock.corrected)
        assertEquals(NOON, clock.now())

        // The bounds themselves: the first moment that counts, and the last.
        clock.learn(CorrectedClock.LATEST - 1.seconds)
        assertTrue(clock.corrected)
        assertEquals(CorrectedClock.LATEST - 1.seconds, clock.now())
        val other = CorrectedClock(phone, steady)
        other.learn(CorrectedClock.EARLIEST)
        assertEquals(CorrectedClock.EARLIEST, other.now())
    }

    @Test
    fun an_absurd_time_after_a_good_one_leaves_the_good_one() {
        clock.learn(NOON - 4.minutes)
        clock.learn(Instant.parse("1994-11-06T08:49:37Z"))
        pass(1.seconds)
        assertEquals(NOON - 4.minutes + 1.seconds, clock.now())
    }

    @Test
    fun a_phone_whose_clock_is_days_wrong_is_corrected_all_the_same() {
        phone.set(NOON + 9.days)
        clock.learn(NOON)
        assertEquals(NOON, clock.now())
    }

    @Test
    fun a_later_answer_is_taken_when_it_says_a_later_time_and_left_when_it_says_an_earlier_one() {
        // The first answer was cut off almost a whole second early.
        clock.learn(NOON)
        pass(10.seconds)
        // The next one says the time has reached 12:00:10.900 at least: nearer the truth.
        clock.learn(NOON + 10.seconds + 900.milliseconds)
        assertEquals(NOON + 10.seconds + 900.milliseconds, clock.now())
        pass(10.seconds)
        // One that says less than the clock already knows sets nothing back.
        clock.learn(NOON + 20.seconds)
        assertEquals(NOON + 20.seconds + 900.milliseconds, clock.now())
    }

    @Test
    fun what_was_learned_an_hour_ago_gives_way_to_the_next_answer_whatever_it_says() {
        clock.learn(NOON)
        pass(CorrectedClock.RENEW_AFTER - 1.seconds)
        clock.learn(NOON + 30.minutes)
        assertEquals(NOON + CorrectedClock.RENEW_AFTER - 1.seconds, clock.now(), "not yet: it says an earlier time")
        pass(1.seconds)
        // The phone's steady clock ran two seconds fast in that hour.
        clock.learn(NOON + CorrectedClock.RENEW_AFTER - 2.seconds)
        assertEquals(NOON + CorrectedClock.RENEW_AFTER - 2.seconds, clock.now())
    }

    @Test
    fun the_bounds_are_the_first_of_january_2026_and_2100() {
        assertEquals(Instant.parse("2026-01-01T00:00:00Z"), CorrectedClock.EARLIEST)
        assertEquals(Instant.parse("2100-01-01T00:00:00Z"), CorrectedClock.LATEST)
    }

    private companion object {
        val NOON: Instant = Instant.parse("2026-12-25T12:00:00Z")
    }
}
