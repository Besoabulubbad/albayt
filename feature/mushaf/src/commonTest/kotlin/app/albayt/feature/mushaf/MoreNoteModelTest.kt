package app.albayt.feature.mushaf

import app.albayt.core.analytics.Analytics
import app.albayt.core.audio.RecitationPlayer
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.Listening
import app.albayt.core.domain.ReadMushaf
import app.albayt.core.domain.ReaderSettings
import app.albayt.core.model.AyahKey
import app.albayt.core.model.NotePlace
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.NoteKey
import app.albayt.core.testing.FakeScreenReader
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * «المزيد» in the reader (design v10 Q3b; docs/specs/screens.md, "Notes"), over the real use cases: the selection's
 * place for a note, the first line of the note that is kept there, the way to the note's page, and a selection
 * that has no such place.
 */
class MoreNoteModelTest {

    /** Every page opens with the ayah whose number is the page, in surah 2; surah 3 begins on page 287. */
    private val quran = readerQuran()

    /** What the reader would have counted. */
    private val sent = RecordingSink()

    private fun TestScope.model(page: Int, written: Written = Written()) = MushafViewModel(
        MushafKey(page = page),
        ReadMushaf(quran, Reading()),
        AyahActions(quran, Collections()),
        Network(metered = false),
        ReaderSettings(Prefs()),
        Listening(RecitationPlayer(Recitations(), Engine(), backgroundScope, tickMs = 100), quran),
        listeningSettings(),
        Kept(Fonts(present = 604)),
        FakeScreenReader(),
        notes(quran, written),
        Analytics(sent),
        silentRadio(),
        noLive(),
    )

    @Test
    fun more_holds_the_note_of_the_selected_ayah_and_opens_its_page() = runAppTest {
        val model = model(page = 40)
        val effects = mutableListOf<MushafEffect>()
        backgroundScope.launch { model.effects.collect(effects::add) }
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        testScheduler.advanceUntilIdle()
        assertEquals(SelectionNote(NotePlace(2, 40, 40), "البقرة"), model.state.value.note, "no note is kept there yet")

        model.onIntent(MushafIntent.More(open = true))
        assertTrue(model.state.value.moreOpen)
        model.onIntent(MushafIntent.OpenNote)
        testScheduler.runCurrent()

        assertEquals(listOf<MushafEffect>(MushafEffect.Open(NoteKey(2, 40, 40))), effects)
        assertFalse(model.state.value.moreOpen, "the sheet closes under the note's page")
        assertNotNull(model.state.value.selection, "the ayah is still selected when the person comes back")
        assertEquals(
            listOf("ayah_select{count=one}", "ayah_action{action=more}", "ayah_action{action=note}"),
            sent.events,
            "never which ayah",
        )
    }

    @Test
    fun the_row_says_the_first_line_of_the_note_kept_at_that_very_place_and_follows_it() = runAppTest {
        val written = Written()
        written.put(NotePlace(2, 40, 40), "\nالسطر الأول\nوالثاني")
        val model = model(page = 40, written)
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        testScheduler.advanceUntilIdle()
        assertEquals("السطر الأول", model.state.value.note?.firstLine)

        // A run that begins at that ayah is another place, with a note of its own or none.
        model.onIntent(MushafIntent.LongPressWord(page = 41, line = 0, word = 0))
        testScheduler.advanceUntilIdle()
        assertEquals(SelectionNote(NotePlace(2, 40, 41), "البقرة"), model.state.value.note)
        written.put(NotePlace(2, 40, 41), "على الآيتين")
        testScheduler.advanceUntilIdle()
        assertEquals("على الآيتين", model.state.value.note?.firstLine, "written while the ayahs are selected")

        // Back to the one ayah: its own note again; and gone from the row once it is deleted.
        model.onIntent(MushafIntent.LongPressWord(page = 40, line = 0, word = 0))
        testScheduler.advanceUntilIdle()
        assertEquals("السطر الأول", model.state.value.note?.firstLine)
        written.delete(NotePlace(2, 40, 40))
        testScheduler.advanceUntilIdle()
        assertEquals(SelectionNote(NotePlace(2, 40, 40), "البقرة"), model.state.value.note)

        // With the selection cleared there is no place, and no line follows a note any more.
        model.onIntent(MushafIntent.CloseSheet)
        written.put(NotePlace(2, 40, 40), "بعد أن أُلغي التحديد")
        testScheduler.advanceUntilIdle()
        assertNull(model.state.value.note)
    }

    @Test
    fun ayahs_of_two_surahs_have_no_place_for_a_note_so_more_holds_nothing_and_does_not_open() = runAppTest {
        // Page 286 opens with the last ayah of البقرة, page 287 with the first of آل عمران.
        val model = model(page = 286)
        val effects = mutableListOf<MushafEffect>()
        backgroundScope.launch { model.effects.collect(effects::add) }
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.TapWord(page = 286, line = 0, word = 0))
        model.onIntent(MushafIntent.LongPressWord(page = 287, line = 0, word = 0))
        testScheduler.advanceUntilIdle()
        assertEquals(AyahSpan(AyahKey(2, 286), AyahKey(3, 1)), model.state.value.selection)
        assertNotNull(model.state.value.passage, "the ayahs can still be copied and shared")
        assertNull(model.state.value.note)

        model.onIntent(MushafIntent.More(open = true))
        model.onIntent(MushafIntent.OpenNote)
        testScheduler.advanceUntilIdle()
        testScheduler.runCurrent()
        assertFalse(model.state.value.moreOpen)
        assertEquals(emptyList(), effects)
        assertFalse(sent.events.any { "more" in it || "note" in it }, "${sent.events}")

        // Shortened to the ayahs of one surah, it has its place again.
        model.onIntent(MushafIntent.LongPressWord(page = 285, line = 0, word = 0))
        testScheduler.advanceUntilIdle()
        assertEquals(NotePlace(2, 285, 286), model.state.value.note?.place)
    }
}
