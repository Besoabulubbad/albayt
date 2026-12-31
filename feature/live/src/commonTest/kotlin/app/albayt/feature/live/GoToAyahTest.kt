package app.albayt.feature.live

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.Ayah
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.Role
import app.albayt.core.live.StateAsk
import app.albayt.core.model.AyahKey
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.testing.runAppTest
import app.albayt.feature.live.LiveSaid.Pressed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * «اذهب إلى آية» from a moderator's phone (design v10 M3, by hand; docs/specs/screens/live.md, "Going to an ayah"),
 * over the stand-in for the service: where the live was taken is read on the reciter's own phone.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("TooManyFunctions") // one test for each thing the sheet does
class GoToAyahTest : ModeratorCheck() {

    private val LiveViewModel.sheet get() = tools.goTo
    private val LiveViewModel.shown get() = sheet?.names as? Named.An
    private val LiveViewModel.named get() = shown?.verse?.key

    private fun TestScope.types(page: LiveViewModel, text: String) = does(page, GoToIntent.Type(text))

    @Test
    fun an_ayah_is_named_seen_and_gone_to_for_everyone() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, ToolIntent.Mark(MarkedWord(HERE, 2)))
        does(page, GoToIntent.Open)
        assertEquals(GoToSheet(), page.sheet)
        assertTrue(page.state.value.isCovered, "Back closes the sheet")
        types(page, "153")
        assertEquals(AyahKey(2, 153), page.named, "a number is an ayah of the surah that is recited")
        assertEquals(HERE, reciter.sees().place, "nothing moves by typing")
        assertEquals(MarkedWord(HERE, 2), page.tools.marked)

        does(page, GoToIntent.Go(Ayah(2, 153)))
        assertEquals(Ayah(2, 153), reciter.sees().place)
        assertNull(page.sheet, "it closes once the live is there")
        assertNull(page.said, "what was done needs no word")
        assertNull(page.tools.marked, "the word was of the ayah they left")
        assertEquals(153, page.at.band.key.ayah)
        // From there the steps go on.
        does(page, ToolIntent.On)
        assertEquals(Ayah(2, 154), reciter.sees().place)
    }

    @Test
    fun an_ayah_of_another_surah_far_from_the_wheel_is_gone_to_and_the_steps_begin_there() =
        runAppTest { dispatchers ->
            val page = page(dispatchers)
            does(page, GoToIntent.Open)
            types(page, "1:3")
            does(page, GoToIntent.Go(Ayah(1, 3)))
            assertEquals(Ayah(1, 3), reciter.sees().place)
            assertEquals(AyahKey(1, 3), page.at.band.key)
            does(page, ToolIntent.Back)
            assertEquals(Ayah(1, 2), reciter.sees().place)
        }

    /** A person in the middle of a name is not told that it is none; an ayah that is named is shown at once. */
    @Test
    fun that_the_words_name_no_place_is_said_once_they_rest() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, GoToIntent.Open)
        types(page, "a")
        assertEquals<Named?>(Named.NotYet, page.sheet?.names)
        pass(200.milliseconds)
        types(page, "ab")
        pass(200.milliseconds)
        assertEquals<Named?>(Named.NotYet, page.sheet?.names, "in the middle of a word")
        pass(100.milliseconds)
        assertEquals<Named?>(Named.Nothing, page.sheet?.names)

        types(page, "153")
        assertEquals(AyahKey(2, 153), page.named)
        types(page, "153a")
        assertEquals(AyahKey(2, 153), page.named, "until the words have rested")
        pass(300.milliseconds)
        assertEquals<Named?>(Named.Nothing, page.sheet?.names)
        // An address with no ayah is no place either.
        types(page, "287")
        pass(300.milliseconds)
        assertEquals<Named?>(Named.Nothing, page.sheet?.names)
    }

    @Test
    fun an_empty_field_names_nothing_and_what_is_read_late_does_not_come_into_it() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, GoToIntent.Open)
        typed.slow = 1.seconds
        types(page, "150")
        types(page, " ")
        pass(1.seconds)
        assertEquals(GoToSheet(typed = " "), page.sheet)
        types(page, "150")
        does(page, GoToIntent.Close)
        pass(1.seconds)
        assertNull(page.sheet, "nor open the sheet again")
    }

    @Test
    fun the_live_goes_to_the_ayah_that_stood_there_as_they_pressed() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, GoToIntent.Open)
        types(page, "150")
        typed.slow = 1.seconds
        types(page, "151")
        assertEquals(AyahKey(2, 150), page.named, "it stays until the next is read")
        does(page, GoToIntent.Go(Ayah(2, 151)))
        assertEquals(HERE, reciter.sees().place, "what was not seen is not gone to")
        pass(1.seconds)
        assertEquals(AyahKey(2, 151), page.named)
        // The finger went down over 150, and 151 came under it before the press was handed on.
        does(page, GoToIntent.Go(Ayah(2, 150)))
        assertEquals(HERE, reciter.sees().place)
        does(page, GoToIntent.Go(Ayah(2, 151)))
        assertEquals(Ayah(2, 151), reciter.sees().place)
    }

    @Test
    fun the_ayah_the_live_is_at_says_so_as_it_comes_and_goes_and_is_not_gone_to() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, GoToIntent.Open)
        types(page, "143")
        assertEquals(false, page.shown?.isThere)
        does(reciter, PlaceAsk.MovePlace(NEXT))
        assertEquals(true, page.shown?.isThere)
        does(page, GoToIntent.Go(NEXT))
        assertEquals(false, page.sheet?.going)
        does(reciter, PlaceAsk.MovePlace(Ayah(2, 144)))
        assertEquals(false, page.shown?.isThere)
    }

    /** With nothing typed the sheet has the steps of the row it covers, and says where they take the place. */
    @Test
    fun the_steps_go_on_in_it_and_the_place_is_told_as_they_do() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, GoToIntent.Open)
        assertEquals(HERE, page.tools.place?.address)
        house.slow = 1.seconds
        does(page, ToolIntent.On)
        does(page, ToolIntent.On)
        assertEquals(Ayah(2, 144), page.tools.place?.address, "where the presses take it")
        pass(3.seconds)
        assertEquals(Ayah(2, 144), reciter.sees().place)
        assertEquals(GoToSheet(), page.sheet, "a step does not close it")
    }

    @Test
    fun on_its_way_it_takes_no_second_press_and_it_closes_when_the_live_is_there() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        house.slow = 1.seconds
        does(page, GoToIntent.Open)
        types(page, "150")
        does(page, GoToIntent.Go(Ayah(2, 150)))
        assertEquals(true, page.sheet?.going)
        does(page, GoToIntent.Go(Ayah(2, 150)))
        pass(1.seconds)
        assertNull(page.sheet)
        assertEquals(Ayah(2, 150), reciter.sees().place)
    }

    @Test
    fun what_did_not_come_through_is_said_in_it_and_pressed_again_it_goes() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, GoToIntent.Open)
        types(page, "150")
        for (cause in Cause.entries) {
            house.failWith(cause)
            does(page, GoToIntent.Go(Ayah(2, 150)))
            val sheet = assertNotNull(page.sheet, "$cause")
            assertEquals(Problem.of(cause), sheet.problem)
            assertEquals("150" to false, sheet.typed to sheet.going)
            assertNull(page.said, "$cause: said once, where it was pressed")
            assertEquals(HERE, reciter.sees().place)
        }
        house.failWith(null)
        does(page, GoToIntent.Go(Ayah(2, 150)))
        assertEquals(Ayah(2, 150), reciter.sees().place)
        assertNull(page.sheet)
    }

    /** What they went on typing is not taken from under their fingers, whichever way the first one ends. */
    @Test
    fun what_is_typed_while_the_live_goes_stays_there() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, GoToIntent.Open)
        types(page, "150")
        house.slow = 1.seconds
        does(page, GoToIntent.Go(Ayah(2, 150)))
        types(page, "151")
        pass(1.seconds)
        assertEquals(Ayah(2, 150), reciter.sees().place)
        assertEquals("151", page.sheet?.typed)

        does(page, GoToIntent.Go(Ayah(2, 151)))
        types(page, "152")
        house.failWith(Cause.Service)
        pass(1.seconds)
        assertEquals("152" to null, page.sheet?.typed to page.sheet?.problem)
        val problem = Problem.of(Cause.Service)
        assertEquals<LiveSaid?>(LiveSaid.NotDone(Pressed.MovePlace, problem), page.said, "of 151, and not of 152")
    }

    @Test
    fun a_mushaf_that_could_not_be_read_is_said_as_that_and_not_as_no_place() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, GoToIntent.Open)
        typed.broken = true
        types(page, "150")
        assertIs<Named.Unreadable>(page.sheet?.names)
        typed.broken = false
        types(page, "15")
        assertEquals(AyahKey(2, 15), page.named)
        quran.broken = true
        types(page, "151")
        assertIs<Named.Unreadable>(page.sheet?.names)
    }

    @Test
    fun a_break_the_end_and_the_role_close_it_and_it_opens_in_no_break() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, GoToIntent.Open)
        does(page, GoToIntent.Close)
        assertNull(page.sheet)
        does(page, GoToIntent.Open)
        does(reciter, StateAsk.StartBreak)
        assertNull(page.sheet, "the place is held in a break")
        does(page, GoToIntent.Open)
        assertNull(page.sheet)
        does(reciter, StateAsk.Resume)
        assertNull(page.sheet, "nothing opens by itself")
        does(page, GoToIntent.Open)
        assertNotNull(page.sheet)
        val owner = house.phone("owners-phone").also { it.signInAs(Cast.topOwner) }
        owner.house.setRole(Cast.moderator.id, Role.Member)
        runCurrent()
        owner.house.setRole(Cast.moderator.id, Role.Moderator)
        runCurrent()
        assertNull(page.sheet)
        does(page, GoToIntent.Open)
        does(reciter, StateAsk.End())
        assertNull(page.state.value.tools)
    }

    @Test
    fun a_phone_cut_off_keeps_what_was_typed_and_goes_there_once_it_is_back() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, GoToIntent.Open)
        types(page, "150")
        phone.dropConnection()
        runCurrent()
        does(page, GoToIntent.Go(Ayah(2, 150)))
        assertEquals("150" to false, page.sheet?.typed to page.sheet?.going)
        phone.comeBack()
        runCurrent()
        assertEquals(AyahKey(2, 150), page.named)
        does(page, GoToIntent.Go(Ayah(2, 150)))
        assertEquals(Ayah(2, 150), reciter.sees().place)
    }
}
