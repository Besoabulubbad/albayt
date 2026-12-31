package app.albayt.feature.shelf

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.albayt.core.analytics.Analytics
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.NoteWords
import app.albayt.core.domain.Notes
import app.albayt.core.domain.OpenNote
import app.albayt.core.domain.VerseListLook
import app.albayt.core.model.AyahKey
import app.albayt.core.model.NotePlace
import app.albayt.core.model.PageFont
import app.albayt.core.model.TextForm
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.expectingFailure
import app.albayt.core.testing.runAppTest
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.dataOrNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * The page a note is written on (docs/specs/screens.md, "Notes") over the real use case, notes kept in memory and a
 * small Quran: what is typed is kept a moment after a key, at once when the app leaves the front and when the page
 * is closed; a note that was only looked at is not touched; and a note is deleted only after its question.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class NoteViewModelTest {

    private val quran = ShelfQuran()
    private val kept = ShelfNotes()
    private val settings = AppSettings(ShelfPrefs())
    private val fonts = ShelfFonts()
    private val sent = RecordingSink()

    private val kursi = NotePlace(2, 255, 255)
    private val opening = NotePlace(67, 1, 5)

    /** Where a page's ViewModel is held, as the app holds one for each page of its history. */
    private val held = ViewModelStore()

    /**
     * The page of [place], with its ViewModel held as the app holds it: made through the store, so that clearing
     * the store is what closing the page is.
     */
    private fun TestScope.page(place: NotePlace, dispatchers: TestDispatcherProvider): NoteViewModel {
        val notes = Notes(quran, kept, dispatchers)
        val factory = viewModelFactory {
            initializer { NoteViewModel(place, notes, VerseListLook(settings, fonts), Analytics(sent)) }
        }
        val model = ViewModelProvider.create(held, factory)[place.toString(), NoteViewModel::class]
        testScheduler.advanceUntilIdle()
        return model
    }

    private fun TestScope.idle() = testScheduler.advanceUntilIdle()

    /** Less than the wait after a key, and the rest of it. */
    private fun TestScope.almost() = advanceTimeBy(NoteViewModel.KEEP_AFTER - STEP)
    private fun TestScope.theRest() {
        advanceTimeBy(STEP + STEP)
        runCurrent()
    }

    private val NoteViewModel.open: OpenNote get() = assertNotNull(state.value.note.dataOrNull)

    // ---- Opening

    @Test
    fun a_place_with_no_note_opens_on_its_ayah_with_an_empty_field_and_nothing_to_delete() = runAppTest { d ->
        val model = page(kursi, d)
        assertEquals("البقرة", model.open.surahName)
        assertEquals(listOf(AyahKey(2, 255)), model.open.verses.map { it.ayah.key })
        assertEquals("", model.state.value.text)
        assertFalse(model.state.value.kept)
        assertEquals(emptyList(), sent.events, "opening a note's page sends nothing of its own")
    }

    @Test
    fun a_place_that_has_a_note_opens_with_its_words_to_go_on_writing() = runAppTest { d ->
        kept.put(opening, "ما كتبته من قبل\nفي سطرين")
        val model = page(opening, d)
        assertEquals("ما كتبته من قبل\nفي سطرين", model.state.value.text)
        assertTrue(model.state.value.kept)
        assertEquals((1..5).map { AyahKey(67, it) }, model.open.verses.map { it.ayah.key }, "every ayah of the run")
    }

    @Test
    fun the_ayahs_are_in_the_form_chosen_in_the_settings_with_their_fonts_in_hand() = runAppTest { d ->
        val model = page(opening, d)
        assertEquals(TextForm.Printed, model.state.value.form)
        assertEquals((1..5).associateWith { PageFont.Fallback }, model.state.value.fonts)
        val arrived = fonts.arrive(3)
        idle()
        assertSame(arrived, model.state.value.fonts[3], "a font that arrives later takes the fallback's place")
        settings.setTextForm(TextForm.Bare)
        idle()
        assertEquals(TextForm.Bare, model.state.value.form, "a page that is open changes its form at once")
    }

    // ---- Kept as typed

    @Test
    fun what_is_typed_is_on_the_device_a_moment_after_its_key_with_no_button_pressed() = runAppTest { d ->
        val model = page(kursi, d)
        model.onIntent(NoteIntent.Typed("أ"))
        assertEquals("أ", model.state.value.text, "the field has it at once")
        almost()
        assertNull(kept.at(kursi), "not yet")
        theRest()
        assertEquals("أ", kept.at(kursi))
        assertTrue(model.state.value.kept, "there is a note to delete now")
    }

    @Test
    fun keys_that_come_while_a_keeping_waits_are_kept_with_it_and_typing_on_is_never_left_unkept() = runAppTest { d ->
        val model = page(kursi, d)
        // A key every 200 ms for three seconds: a wait that started over with each key would keep nothing till the end.
        var typed = ""
        repeat(15) {
            typed += "ك"
            model.onIntent(NoteIntent.Typed(typed))
            advanceTimeBy(200.milliseconds)
            runCurrent()
            val behind = typed.length - (kept.at(kursi)?.length ?: 0)
            assertTrue(behind <= 3, "after ${typed.length} keys the device is $behind keys behind")
        }
        idle()
        assertEquals(typed, kept.at(kursi))
        assertTrue(kept.asked.size < 15, "and not one writing for each key: ${kept.asked.size}")
    }

    @Test
    fun leaving_the_app_keeps_what_is_typed_at_once() = runAppTest { d ->
        val model = page(kursi, d)
        model.onIntent(NoteIntent.Typed("كتبتُ ثم خرجتُ من التطبيق"))
        model.onIntent(NoteIntent.Left)
        runCurrent()
        assertEquals("كتبتُ ثم خرجتُ من التطبيق", kept.at(kursi), "without the wait: the phone may end the app")
        idle()
        assertEquals(1, kept.asked.size, "and what waited is not written a second time")
    }

    @Test
    fun closing_the_page_keeps_what_is_typed_though_the_page_is_gone() = runAppTest { d ->
        val model = page(kursi, d)
        model.onIntent(NoteIntent.Typed("آخر ما كتبت قبل الرجوع"))
        // Closed before the moment after the key has passed: by its arrow, the phone's Back, or any other way.
        model.closedAsTheAppClosesIt()
        idle()
        assertEquals("آخر ما كتبت قبل الرجوع", kept.at(kursi))
    }

    @Test
    fun a_note_that_was_only_looked_at_is_not_touched() = runAppTest { d ->
        kept.put(opening, "كما هي")
        kept.asked.clear()
        val model = page(opening, d)
        model.onIntent(NoteIntent.Left)
        model.closedAsTheAppClosesIt()
        idle()
        assertEquals(emptyList(), kept.asked, "nothing was typed, so nothing is written")
        assertEquals("كما هي", kept.at(opening))
        assertEquals(emptyList(), sent.events)
    }

    @Test
    fun a_page_that_could_not_be_read_deletes_nothing_when_it_is_closed() = runAppTest { d ->
        kept.put(kursi, "ملاحظة لا تُمس")
        kept.asked.clear()
        kept.broken = true
        val model = page(kursi, d)
        assertIs<ScreenState.Error>(model.state.value.note)
        // A key cannot reach a page that shows no field; if one did, it is not taken.
        model.onIntent(NoteIntent.Typed(""))
        model.onIntent(NoteIntent.Typed("لا يُكتب"))
        kept.broken = false
        model.closedAsTheAppClosesIt()
        idle()
        assertEquals(emptyList(), kept.asked)
        assertEquals("ملاحظة لا تُمس", kept.at(kursi))
    }

    @Test
    fun what_is_kept_has_no_empty_lines_at_its_ends_while_the_field_keeps_them_as_typed() = runAppTest { d ->
        val model = page(kursi, d)
        model.onIntent(NoteIntent.Typed("\n\nسطر\n\nوآخر\n\n"))
        idle()
        assertEquals("سطر\n\nوآخر", kept.at(kursi))
        assertEquals("\n\nسطر\n\nوآخر\n\n", model.state.value.text, "the field is the person's, as they left it")
    }

    @Test
    fun an_emptied_note_is_deleted_and_the_menu_goes_with_it() = runAppTest { d ->
        kept.put(kursi, "تُمحى حرفًا حرفًا")
        val model = page(kursi, d)
        assertTrue(model.state.value.kept)
        model.onIntent(NoteIntent.Typed("  \n "))
        idle()
        assertNull(kept.at(kursi))
        assertFalse(model.state.value.kept, "there is no note left to delete")
        // Written again, it is a note again.
        model.onIntent(NoteIntent.Typed("من جديد"))
        idle()
        assertEquals("من جديد", kept.at(kursi))
        assertTrue(model.state.value.kept)
    }

    // ---- The limit

    @Test
    fun the_field_takes_no_more_than_a_note_may_hold_and_says_how_near_it_is() = runAppTest { d ->
        val model = page(kursi, d)
        model.onIntent(NoteIntent.Typed("م".repeat(NoteWords.NEAR_LIMIT - 1)))
        assertNull(model.state.value.count, "far from the limit nothing is counted on the screen")
        model.onIntent(NoteIntent.Typed("م".repeat(NoteWords.NEAR_LIMIT)))
        assertEquals(NoteWords.NEAR_LIMIT, model.state.value.count)
        assertFalse(model.state.value.full)

        model.onIntent(NoteIntent.Typed("م".repeat(NoteWords.MAX_LENGTH + 50)))
        assertEquals(NoteWords.MAX_LENGTH, model.state.value.text.length)
        assertTrue(model.state.value.full)
        assertEquals(NoteWords.MAX_LENGTH, model.state.value.count)
        idle()
        assertEquals(NoteWords.MAX_LENGTH, kept.at(kursi)?.length)
        // A key past the limit changes nothing, and writes nothing again.
        val written = kept.asked.size
        model.onIntent(NoteIntent.Typed("م".repeat(NoteWords.MAX_LENGTH) + "ز"))
        idle()
        assertEquals(written, kept.asked.size)
    }

    // ---- Deleting

    @Test
    fun deleting_asks_first_and_keeping_it_changes_nothing() = runAppTest { d ->
        kept.put(kursi, "تبقى")
        val model = page(kursi, d)
        model.onIntent(NoteIntent.Menu(open = true))
        assertTrue(model.state.value.menu)
        model.onIntent(NoteIntent.AskDelete)
        assertFalse(model.state.value.menu)
        assertTrue(model.state.value.deleting)
        model.onIntent(NoteIntent.AnswerDelete(delete = false))
        idle()
        assertFalse(model.state.value.deleting)
        assertEquals("تبقى", kept.at(kursi))
    }

    @Test
    fun a_deleted_note_is_gone_its_page_closes_and_closing_brings_nothing_back() = runAppTest { d ->
        kept.put(kursi, "تُحذف")
        val model = page(kursi, d)
        // Something is typed, and still waits to be kept, when the note is deleted.
        model.onIntent(NoteIntent.Typed("تُحذف مع ما زيد عليها"))
        model.onIntent(NoteIntent.AskDelete)
        model.onIntent(NoteIntent.AnswerDelete(delete = true))
        runCurrent()
        assertNull(kept.at(kursi))
        assertEquals(NoteEffect.Back, model.effects.first())
        model.closedAsTheAppClosesIt()
        idle()
        assertNull(kept.at(kursi), "what was in the field is not kept in the deleted note's place")
        assertEquals(emptyList(), sent.events, "deleting is not counted: no question of the plan asks for it")
    }

    // ---- What cannot be done

    @Test
    fun a_place_that_cannot_be_read_says_so_once_and_is_read_again_when_asked() = runAppTest { d ->
        quran.broken = true
        val model = page(kursi, d)
        assertIs<ScreenState.Error>(model.state.value.note)
        model.onIntent(NoteIntent.Retry)
        idle()
        assertIs<ScreenState.Error>(model.state.value.note)
        assertEquals(listOf(ERROR), sent.events, "once in a visit, however often it is tried again")
        quran.broken = false
        model.onIntent(NoteIntent.Retry)
        idle()
        assertEquals(listOf(AyahKey(2, 255)), model.open.verses.map { it.ayah.key })
    }

    @Test
    fun a_place_that_cannot_be_read_says_why_and_says_more_when_trying_again_fails() = runAppTest { d ->
        quran.broken = true
        val model = page(kursi, d)
        assertEquals(Problem.NeedsPerson(Cause.Unexpected), model.state.value.problem, "the cause's line, its button")
        model.onIntent(NoteIntent.Retry)
        idle()
        assertEquals(Problem.NeedsPerson(Cause.Unexpected, again = true), model.state.value.problem)
        quran.broken = false
        model.onIntent(NoteIntent.Retry)
        idle()
        assertNull(model.state.value.problem, "a page that shows says no failure")
    }

    @Test
    fun work_that_throws_before_the_field_shows_says_the_unexpected_words_and_does_not_end_the_app() = runAppTest { d ->
        fonts.breaks = IllegalStateException("the font's file does not read")
        val model = expectingFailure { failures ->
            page(kursi, d).also {
                val handed = failures.seen.map { it.message }
                assertEquals(listOf(fonts.breaks?.message), handed, "handed to the one place")
            }
        }
        assertIs<ScreenState.Error>(model.state.value.note)
        assertEquals(Problem.NeedsPerson(Cause.Unexpected), model.state.value.problem)
        assertEquals(listOf(ERROR), sent.events)
        // «أعد المحاولة» reads the page anew.
        fonts.breaks = null
        model.onIntent(NoteIntent.Retry)
        idle()
        assertEquals(listOf(AyahKey(2, 255)), model.open.verses.map { it.ayah.key })
        assertNull(model.state.value.problem)
    }

    @Test
    fun work_that_throws_once_the_field_shows_leaves_the_page_and_what_was_typed() = runAppTest { d ->
        val model = page(kursi, d)
        model.onIntent(NoteIntent.Typed("ما كُتب يبقى"))
        fonts.breaks = IllegalStateException("the font's file does not read")
        expectingFailure {
            fonts.arrive(42)
            idle()
        }
        assertIs<ScreenState.Content<OpenNote>>(model.state.value.note, "the page is not taken")
        assertNull(model.state.value.problem)
        assertEquals("ما كُتب يبقى", model.state.value.text)
        assertEquals("ما كُتب يبقى", kept.at(kursi), "and it was kept all the same")
    }

    @Test
    fun what_cannot_be_kept_is_said_stays_in_the_field_and_is_kept_when_tried_again() = runAppTest { d ->
        val model = page(kursi, d)
        kept.failing = true
        model.onIntent(NoteIntent.Typed("لم تُحفظ بعد"))
        idle()
        assertEquals(NoteFailure.Keep, model.state.value.failed)
        assertEquals(Cause.Unexpected, model.state.value.failedBy)
        assertEquals("لم تُحفظ بعد", model.state.value.text, "nothing typed is thrown away")
        assertNull(kept.at(kursi))

        kept.failing = false
        model.onIntent(NoteIntent.TryAgain)
        idle()
        assertNull(model.state.value.failed)
        assertEquals("لم تُحفظ بعد", kept.at(kursi))
    }

    @Test
    fun the_next_key_tries_again_by_itself_after_a_failure() = runAppTest { d ->
        val model = page(kursi, d)
        kept.failing = true
        model.onIntent(NoteIntent.Typed("أ"))
        idle()
        assertEquals(NoteFailure.Keep, model.state.value.failed)
        kept.failing = false
        model.onIntent(NoteIntent.Typed("أب"))
        idle()
        assertNull(model.state.value.failed)
        assertEquals("أب", kept.at(kursi))
    }

    @Test
    fun a_note_that_cannot_be_deleted_stays_and_the_page_says_so() = runAppTest { d ->
        kept.put(kursi, "تبقى إلى أن تُحذف")
        val model = page(kursi, d)
        kept.failing = true
        model.onIntent(NoteIntent.AnswerDelete(delete = true))
        idle()
        assertEquals(NoteFailure.Delete, model.state.value.failed)
        assertEquals("تبقى إلى أن تُحذف", kept.at(kursi))
        kept.failing = false
        model.onIntent(NoteIntent.TryAgain)
        runCurrent()
        assertNull(kept.at(kursi))
        assertEquals(NoteEffect.Back, model.effects.first())
    }

    // ---- Counted

    @Test
    fun a_note_first_written_is_counted_once_as_new_however_long_the_person_goes_on_typing() = runAppTest { d ->
        val model = page(kursi, d)
        model.onIntent(NoteIntent.Typed("أول"))
        idle()
        model.onIntent(NoteIntent.Typed("أول ثم ثانٍ"))
        idle()
        model.onIntent(NoteIntent.Typed(""))
        idle()
        model.onIntent(NoteIntent.Typed("ثم من جديد"))
        idle()
        assertEquals(listOf("note_save{new=yes}"), sent.events, "never its words, their length or its place")
    }

    @Test
    fun a_note_that_was_there_and_is_changed_is_counted_once_as_not_new() = runAppTest { d ->
        kept.put(kursi, "قديمة")
        val model = page(kursi, d)
        model.onIntent(NoteIntent.Typed("قديمة وزيادة"))
        idle()
        model.onIntent(NoteIntent.Typed("قديمة وزيادة أخرى"))
        idle()
        assertEquals(listOf("note_save{new=no}"), sent.events)
    }

    @Test
    fun typing_that_leaves_the_note_as_it_was_and_typing_that_keeps_nothing_are_not_counted() = runAppTest { d ->
        kept.put(kursi, "كما هي")
        val same = page(kursi, d)
        same.onIntent(NoteIntent.Typed("كما هي\n"))
        idle()
        val none = page(opening, d)
        none.onIntent(NoteIntent.Typed("   "))
        idle()
        assertEquals(emptyList(), sent.events)
    }

    @Test
    fun a_person_who_types_and_leaves_before_the_moment_has_passed_is_counted_too_and_once() = runAppTest { d ->
        val model = page(kursi, d)
        model.onIntent(NoteIntent.Typed("كتبتُ وخرجتُ في الحال"))
        model.closedAsTheAppClosesIt()
        idle()
        assertEquals("كتبتُ وخرجتُ في الحال", kept.at(kursi))
        assertEquals(listOf("note_save{new=yes}"), sent.events)

        // The next visit changes it, waits for it to be kept, and then leaves: one count, not two.
        val again = page(kursi, d)
        again.onIntent(NoteIntent.Typed("كتبتُ وخرجتُ في الحال ، ثم عدت"))
        idle()
        again.closedAsTheAppClosesIt()
        idle()
        assertEquals(listOf("note_save{new=yes}", "note_save{new=no}"), sent.events)
    }

    @Test
    fun leaving_with_the_note_as_it_was_or_with_nothing_that_shows_is_not_counted() = runAppTest { d ->
        kept.put(kursi, "كما هي")
        val same = page(kursi, d)
        same.onIntent(NoteIntent.Typed("كما هي "))
        same.closedAsTheAppClosesIt()
        idle()
        val none = page(opening, d)
        none.onIntent(NoteIntent.Typed("  "))
        none.closedAsTheAppClosesIt()
        idle()
        assertEquals(emptyList(), sent.events)
        assertEquals("كما هي", kept.at(kursi))
        assertNull(kept.at(opening))
    }

    /**
     * What the app does when a page is gone for good: its ViewModels are cleared, so their work is cancelled and
     * each is told that it is over.
     */
    @Suppress("UnusedReceiverParameter") // the test reads as what happens to the page
    private fun NoteViewModel.closedAsTheAppClosesIt() = held.clear()

    private companion object {
        val STEP: Duration = 50.milliseconds
        const val ERROR = "screen_state{screen_name=note, state=error}"
    }
}
