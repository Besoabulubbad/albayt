package app.albayt.feature.live

import app.albayt.core.common.Cause
import app.albayt.core.live.Phase
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.SubjectId
import app.albayt.core.model.AyahKey
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.testing.runAppTest
import app.albayt.core.ui.ScreenState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import app.albayt.core.live.Ayah as LiveAyah

/**
 * What the listeners asked, as the reciter has it in a break (design v10 S6, S6b; docs/specs/screens/live.md, "The
 * questions of a break"): the most asked first, one subject alone, an ayah of them shown and the next, and nobody who
 * asked named anywhere.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReciteQuestionsTest : ReciterInABreak() {

    /** The live's own subjects, as his phone was sent them. */
    private val subjects: List<SubjectId>
        get() = assertIs<LiveLink.In>(phone.lives.state.value).seen.subjects.map { it.id }

    private suspend fun TestScope.asksAbout(phone: StandInPhone, ayah: Int, vararg under: Int) =
        under.forEach { asks(phone, PlaceAsk.AskAbout(LiveAyah(2, ayah), subjects[it])) }

    /** Three people: 153 is asked about three times, 151 twice and 160 once; the second subject twice in all. */
    private suspend fun TestScope.threeAsk() {
        val (sara, nour, omar) = listOf(comes(Cast.sara), comes(Cast.nour), comes(Cast.omar))
        asksAbout(sara, 151, 0, 1)
        asksAbout(sara, 153, 0)
        asksAbout(nour, 153, 0)
        asksAbout(omar, 153, 1)
        asksAbout(omar, 160, 0)
    }

    private fun ReciteViewModel.list(under: SubjectId? = null) =
        on.questions.under(under).map { asked -> asked.ayah.ayah to (under?.let(asked::under) ?: asked.count) }

    private fun StandInPhone.isShown() = assertIs<LiveLink.In>(lives.state.value).seen.view.place

    @Test
    fun the_most_asked_stands_first_each_with_its_count_by_subject_and_no_name() = runAppTest { dispatchers ->
        val page = inABreak(dispatchers)
        assertEquals(Questions(), page.on.questions)
        threeAsk()
        assertEquals(listOf(153 to 3, 151 to 2, 160 to 1), page.list())
        assertEquals(6, page.on.questions.count)
        assertEquals(listOf(4, 2), page.on.questions.subjects.map { it.count })
        assertEquals(listOf(2, 1), page.on.questions.ayahs.first().subjects.map { it.count })
        // Nobody who asked is in anything the page holds.
        val asked = page.on.questions.toString()
        listOf(Cast.sara, Cast.nour, Cast.omar).forEach { assertFalse(it.id.value in asked || it.name in asked) }

        does(page, ReciteIntent.Under(subjects[1]))
        assertEquals(subjects[1], page.state.value.subject)
        assertEquals(listOf(151 to 1, 153 to 1), page.list(subjects[1]).sortedBy { it.first })
        does(page, ReciteIntent.Under(null))
        assertNull(page.state.value.subject)
    }

    @Test
    fun an_ayah_of_them_is_shown_and_ticked_and_the_next_is_the_first_not_shown() = runAppTest { dispatchers ->
        val page = inABreak(dispatchers)
        threeAsk()
        val listener = comes(Cast.layla)
        does(page, ReciteIntent.GoTo(BreakPlace.Questions))
        assertNull(page.state.value.answering)

        does(page, ReciteIntent.Answer(LiveAyah(2, 153)))
        assertEquals(LiveAyah(2, 153), listener.isShown())
        assertEquals(BreakPlace.Page, page.state.value.place)
        assertEquals(Aside(AyahKey(2, 153), 153, nth = 1), page.state.value.mushaf.aside, "its page opens at it")
        assertNull(page.state.value.mushaf.turnTo, "and the one he recites from is not turned")
        assertEquals(AyahKey(2, 153), page.state.value.answering?.place?.key)
        assertTrue(assertNotNull(page.state.value.answering).wasShown)
        assertEquals(151, page.on.questions.next(null)?.ayah?.ayah)

        does(page, ReciteIntent.Answer(LiveAyah(2, 151)))
        does(page, ReciteIntent.Answer(LiveAyah(2, 160)))
        assertNull(page.on.questions.next(null), "all of them were shown")
        assertEquals(listOf(true, true, true), page.on.questions.ayahs.map { it.wasShown })

        // The list again, and one that is shown already: its page opens anew all the same.
        does(page, ReciteIntent.GoTo(BreakPlace.Questions))
        does(page, ReciteIntent.Answer(LiveAyah(2, 160)))
        assertEquals(Aside(AyahKey(2, 160), 160, nth = 4), page.state.value.mushaf.aside)
        assertEquals(LiveAyah(2, 160), listener.isShown())
    }

    @Test
    fun an_ayah_he_presses_himself_is_not_one_of_the_questions() = runAppTest { dispatchers ->
        val page = inABreak(dispatchers)
        threeAsk()
        does(page, ReciteIntent.Answer(LiveAyah(2, 153)))
        assertNotNull(page.state.value.answering)
        // Also when it was asked about: the way back to the list is for one he came to from it.
        does(page, ReciteIntent.TapWord(142, 0, 0))
        assertEquals(AyahKey(2, 142), page.on.shown?.key)
        assertNull(page.state.value.answering)
    }

    @Test
    fun one_that_did_not_arrive_leaves_him_at_the_list_and_is_said() = runAppTest { dispatchers ->
        val page = inABreak(dispatchers)
        threeAsk()
        does(page, ReciteIntent.GoTo(BreakPlace.Questions))
        house.failWith(Cause.Offline)
        does(page, ReciteIntent.Answer(LiveAyah(2, 153)))
        assertEquals(BreakPlace.Questions, page.state.value.place)
        assertNull(page.state.value.mushaf.aside)
        assertIs<ReciteSaid.NotDone>(page.state.value.said)
        house.failWith(null)
    }

    @Test
    fun play_leaves_them_and_the_next_break_has_what_was_asked_meanwhile() = runAppTest { dispatchers ->
        val page = inABreak(dispatchers)
        threeAsk()
        does(page, ReciteIntent.Under(subjects[1]))
        does(page, ReciteIntent.Answer(LiveAyah(2, 153)))
        does(page, ReciteIntent.Resume)
        assertEquals(Phase.Reciting, page.on.phase)
        assertNull(page.state.value.answering)
        assertNull(page.state.value.subject, "the next break begins with the whole list")
        does(page, ReciteIntent.Answer(LiveAyah(2, 151)))
        assertEquals(BreakPlace.Page, page.state.value.place)
        // A question comes in both states; it is seen in the break.
        asksAbout(comes(Cast.layla), 160, 0, 1)
        does(page, ReciteIntent.StartBreak)
        assertEquals(setOf(153 to 3, 160 to 3, 151 to 2), page.list().toSet())
        assertNull(page.state.value.answering, "a break begins with the ayah he left, and not with a question")
    }

    /** He stops at page 150 and shows three ayahs: one of the page he stopped at's own, and two of the questions. */
    @Test
    fun a_question_opens_its_page_beside_his_and_play_closes_it() = runAppTest { dispatchers ->
        val page = inABreak(dispatchers)
        threeAsk()
        does(page, ReciteIntent.Resume)
        does(page, ReciteIntent.Shown(150))
        does(page, ReciteIntent.StartBreak)
        does(page, ReciteIntent.Answer(LiveAyah(2, 153)))
        assertIs<ScreenState.Content<*>>(page.state.value.mushaf.pages[153], "it is read")
        // He turns that page and shows another ayah there: nothing opens anew, and the card goes.
        does(page, ReciteIntent.Shown(154))
        does(page, ReciteIntent.TapWord(154, 0, 0))
        assertEquals(AyahKey(2, 154), page.on.shown?.key)
        assertEquals(1, page.state.value.mushaf.aside?.nth)
        assertNull(page.state.value.answering)
        does(page, ReciteIntent.Resume)
        assertNull(page.state.value.mushaf.aside, "his own page is before him")
        assertNull(page.state.value.mushaf.turnTo, "and it was never turned")

        // His own page turned by himself, to show an ayah of another: the play turns it back, a question or not.
        does(page, ReciteIntent.StartBreak)
        does(page, ReciteIntent.Shown(170))
        does(page, ReciteIntent.TapWord(170, 0, 0))
        does(page, ReciteIntent.Answer(LiveAyah(2, 151)))
        does(page, ReciteIntent.Shown(152))
        does(page, ReciteIntent.Resume)
        assertNull(page.state.value.mushaf.aside)
        assertEquals(150, page.state.value.mushaf.turnTo)
    }

    @Test
    fun the_way_back_is_to_the_list_then_to_his_own_page_and_only_there_to_the_end() = runAppTest { dispatchers ->
        val page = inABreak(dispatchers)
        threeAsk()
        does(page, ReciteIntent.GoTo(BreakPlace.Questions))
        does(page, ReciteIntent.Answer(LiveAyah(2, 153)))
        // From the room he is back at the page he was looking at.
        does(page, ReciteIntent.GoTo(BreakPlace.Room))
        does(page, ReciteIntent.Back)
        assertNotNull(page.state.value.answering)
        does(page, ReciteIntent.Back)
        assertEquals(BreakPlace.Questions, page.state.value.place)
        assertNull(page.state.value.sheet)
        does(page, ReciteIntent.Back)
        assertEquals(BreakPlace.Page, page.state.value.place)
        assertNull(page.state.value.mushaf.aside)
        does(page, ReciteIntent.Back)
        assertEquals(LeavingSheet.End, page.state.value.sheet)
    }
}
