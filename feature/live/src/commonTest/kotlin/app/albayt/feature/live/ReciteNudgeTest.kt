package app.albayt.feature.live

import app.albayt.core.live.Ayah
import app.albayt.core.live.Notice
import app.albayt.core.live.PersonId
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.StageAsk
import app.albayt.core.model.AyahKey
import app.albayt.core.realtime.Lives
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * A moderator's nudge as the reciter has it (design v10 S3c; docs/specs/screens/live.md, "A nudge from a moderator"),
 * over the stand-in for the service and its real rules, with two who run the live on phones of their own.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReciteNudgeTest : ReciterInABreak() {

    private val felt = ArrayList<ReciteEffect>()

    private suspend fun TestScope.reciting(
        dispatchers: TestDispatcherProvider,
        lives: Lives = phone.lives,
    ): ReciteViewModel {
        val page = inABreak(dispatchers, lives)
        backgroundScope.launch { page.effects.collect { felt += it } }
        does(page, ReciteIntent.Resume)
        assertTrue(page.on.reciting)
        return page
    }

    private suspend fun TestScope.nudges(phone: StandInPhone, word: Int?, ayah: Ayah = HERE) =
        asks(phone, PlaceAsk.Nudge(ayah, word))

    private val ReciteViewModel.nudge get() = state.value.nudge
    private val nudged get() = felt.count { it == ReciteEffect.Nudged }

    @Test
    fun it_comes_with_where_it_is_and_whose_and_is_felt_once() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        val khalid = comes(Cast.moderator)
        assertNull(page.nudge)
        nudges(khalid, word = 2)
        assertEquals(HisNudge(KEY, 2, Cast.moderator.id, "خالد"), page.nudge)
        assertEquals(1, nudged)
        // What comes after it of the live says nothing of it again.
        val sara = comes(Cast.sara)
        asks(sara, StageAsk.RaiseHand)
        assertEquals(1, nudged)
        assertEquals(2, page.nudge?.word)
        // One who only listens is known to him by nudging, and is on no list of his.
        assertFalse(page.on.stage.any { it.id == Cast.moderator.id })
    }

    @Test
    fun it_goes_as_he_says_that_he_saw_it_as_he_reads_on_and_with_a_break() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        val khalid = comes(Cast.moderator)
        nudges(khalid, word = 2)
        does(page, ReciteIntent.NudgeSeen)
        assertNull(page.nudge)

        house.pass(10.seconds)
        nudges(khalid, word = null)
        assertEquals(HisNudge(KEY, null, Cast.moderator.id, "خالد"), page.nudge)
        // The same ayah pressed again is where he is, not on from there.
        does(page, ReciteIntent.TapWord(HERE.ayah, 0, 0))
        assertEquals(KEY, page.nudge?.ayah)
        does(page, ReciteIntent.TapWord(NEXT.ayah, 0, 0))
        assertEquals(NEXT.ayah, page.on.place?.key?.ayah)
        assertNull(page.nudge)

        house.pass(10.seconds)
        nudges(khalid, word = 1, NEXT)
        does(page, ReciteIntent.StartBreak)
        assertNull(page.nudge)
        does(page, ReciteIntent.Resume)
        assertNull(page.nudge)
        assertEquals(3, nudged)
    }

    /**
     * The place moves by itself where the Mac hears him, and a moderator may move it: that is reading on too, but the
     * nudge stands for ten seconds, or it could go before he looked.
     */
    @Test
    fun it_stands_for_ten_seconds_where_the_place_moves_without_his_press() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        val khalid = comes(Cast.moderator)
        nudges(khalid, word = 2)
        advanceTimeBy(1.seconds)
        asks(khalid, PlaceAsk.MovePlace(NEXT))
        advanceTimeBy(8.seconds)
        assertEquals(KEY, page.nudge?.ayah)
        advanceTimeBy(2.seconds)
        assertNull(page.nudge)
    }

    @Test
    fun back_at_its_ayah_it_stays_and_after_ten_seconds_goes_as_he_reads_on() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        val khalid = comes(Cast.moderator)
        nudges(khalid, word = 2)
        asks(khalid, PlaceAsk.MovePlace(NEXT))
        asks(khalid, PlaceAsk.MovePlace(HERE))
        advanceTimeBy(11.seconds)
        assertEquals(KEY, page.nudge?.ayah, "he went back over it: he has not read on")
        asks(khalid, PlaceAsk.MovePlace(NEXT))
        assertNull(page.nudge)
    }

    /** The next one has its own ten seconds, whatever is left of the first one's. */
    @Test
    fun a_second_nudge_stands_for_its_own_ten_seconds() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        val khalid = comes(Cast.moderator)
        val huda = comes(Cast.otherModerator)
        nudges(khalid, word = 2)
        advanceTimeBy(8.seconds)
        nudges(huda, word = 1)
        asks(khalid, PlaceAsk.MovePlace(NEXT))
        advanceTimeBy(8.seconds)
        assertEquals("هدى", page.nudge?.name)
        advanceTimeBy(3.seconds)
        assertNull(page.nudge)
    }

    @Test
    fun of_two_the_newest_stands_and_each_takes_back_their_own() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        val khalid = comes(Cast.moderator)
        val huda = comes(Cast.otherModerator)
        nudges(khalid, word = 1)
        nudges(huda, word = 3)
        assertEquals("هدى" to 3, page.nudge?.let { it.name to it.word })
        assertEquals(2, nudged)
        asks(khalid, PlaceAsk.TakeBackNudge)
        assertEquals("هدى", page.nudge?.name, "the other one's stays")
        asks(huda, PlaceAsk.TakeBackNudge)
        assertNull(page.nudge)
        assertEquals(2, nudged, "a nudge taken back is not felt")
    }

    /** A service that does not say who yet: the nudge itself is told, and any that is taken back takes it away. */
    @Test
    fun without_whose_it_is_it_has_no_name_and_is_there_all_the_same() = runAppTest { dispatchers ->
        val before = object : Lives by phone.lives {
            override val told: Flow<Notice> = phone.lives.told.map {
                when (it) {
                    is Notice.Nudged -> it.copy(by = null)
                    is Notice.NudgeTakenBack -> it.copy(by = null)
                    else -> it
                }
            }
        }
        val page = reciting(dispatchers, before)
        val khalid = comes(Cast.moderator)
        nudges(khalid, word = 2)
        assertEquals(HisNudge(KEY, 2, by = null, name = null), page.nudge)
        asks(khalid, PlaceAsk.TakeBackNudge)
        assertNull(page.nudge)
    }

    /** The line names the ayah once its word is on a page he has turned from. */
    @Test
    fun his_page_knows_whether_the_word_is_in_front_of_him() = runAppTest { dispatchers ->
        val page = reciting(dispatchers)
        does(page, ReciteIntent.Shown(HERE.ayah))
        nudges(comes(Cast.moderator), word = 2)
        assertTrue(page.state.value.mushaf.hasInFront(KEY))
        does(page, ReciteIntent.Shown(HERE.ayah + 1))
        assertFalse(page.state.value.mushaf.hasInFront(KEY))
        assertEquals(KEY, page.nudge?.ayah, "it stays: turning a page is not reading on")
        does(page, ReciteIntent.Shown(HERE.ayah))
        assertTrue(page.state.value.mushaf.hasInFront(KEY))
    }

    /** Somebody who never chose a name nudges him: the line has none, and never an address. */
    @Test
    fun one_with_no_name_is_a_moderator_to_him() = runAppTest { dispatchers ->
        val faceless = object : Lives by phone.lives {
            override val told: Flow<Notice> = phone.lives.told.map {
                if (it is Notice.Nudged) it.copy(by = PersonId("nobody-he-was-told-of")) else it
            }
        }
        val page = reciting(dispatchers, faceless)
        nudges(comes(Cast.moderator), word = 2)
        assertEquals(PersonId("nobody-he-was-told-of") to null, page.nudge?.let { it.by to it.name })
    }

    private companion object {
        /** The first ayah of what he announced, where his live begins. */
        val HERE = Ayah(2, 142)
        val NEXT = Ayah(2, 143)
        val KEY = AyahKey(2, 142)
    }
}
