package app.albayt.app.shared

import android.content.Context
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.data.NotesRepository
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.model.AyahKey
import app.albayt.core.model.NotePlace
import app.albayt.core.testing.RecordingSink
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.concurrent.TimeUnit.MILLISECONDS
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Notes as a person uses them (docs/specs/screens.md, "Notes"), in the real shell over the real Quran and the app's
 * own kept data. An ayah is selected in the reader, «المزيد» leads to «ملاحظة», a note is typed with no button to
 * keep it, and the page is left; the shelf then shows it, it is opened and changed there, and deleted after its
 * question, and is gone from the shelf and from «المزيد». The same for a run of ayahs, with an ayah inside the run
 * keeping a note of its own; and a note on an ayah of a collection, seen and written from the collection's page.
 *
 * The phone turned, and the app killed, while a note is typed are `NotesKilledJourneyTest`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // the frame of the Mushaf's first page is drawn into a picture
class NotesJourneyTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val app: Context = RuntimeEnvironment.getApplication()
    private val sent = RecordingSink()

    @Before
    fun open() {
        startKoin {
            modules(appModules + module { single<Context> { app } } + module { single<AnalyticsSink> { sent } })
        }
        // The shell asks for the page fonts at its start. The work is taken, with the app's own workers, and held:
        // nothing is fetched while the journey walks.
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        compose.setContent { App() }
        // The app prepares القرآن behind its first screen; here it is waited for, however slow the machine.
        runBlocking { GlobalContext.get().get<PrepareQuran>()() }
    }

    @After
    fun close() = stopKoin()

    @Test
    fun a_note_on_an_ayah_is_written_found_on_the_shelf_changed_and_deleted_after_its_question() {
        openTheFirstPage()
        select(ayah = 2)
        tap(MORE)
        // The board's sheet: titled with the ayah, and its row says what it will do.
        see("الفاتحة ٢")
        see(WRITE_ONE)
        assertFalse(shows("شارك") || shows("انسخ"), "the bar has them: they are not in the sheet")
        tap(NOTE)

        // The note's page, over the reader: the ayah whole, and a field in use.
        see(WRITE_ONE)
        until { "ayah_action{action=note}" in sent.events }
        until { "screen_view{screen_name=note, from=reader}" in sent.events }
        assertTrue(showsVerse(ayah = 2))
        assertFalse(shows(NOTE_MENU), "there is no note to delete yet")
        field().performTextInput(FIRST)

        // Left with no button pressed: Back returns to the reader, where the ayah is still selected.
        back()
        see(LISTEN)
        tap(MORE)
        see(FIRST)
        assertFalse(shows(WRITE_ONE), "the row says the note's first line once there is one")
        back()
        gone(FIRST)
        leaveTheReader()

        foundOnTheShelfAndChangedThere()
        deletedAfterItsQuestion()

        // And it is gone from «المزيد»: the row says what it will do again.
        tap(OPEN_MUSHAF)
        see(OF_ALL)
        select(ayah = 2)
        tap(MORE)
        see(WRITE_ONE)
        gone(FIRST)
    }

    private fun foundOnTheShelfAndChangedThere() {
        // The shelf has it: its place, its first line, its day, and how many notes stand on how many ayahs.
        tap(SHELF)
        see(NOTES)
        see("ملاحظة واحدة على آية واحدة ، لك وحدك")
        noteRow("الفاتحة ٢", FIRST).assertExists()
        until { "note_save{new=yes}" in sent.events }
        assertEquals(FIRST, kept(NotePlace(1, 2, 2)))

        // Opened from the shelf, it is there to go on writing.
        noteRow("الفاتحة ٢", FIRST).performClick()
        see(NOTE_MENU)
        until { "shelf_open_item{kind=note}" in sent.events }
        until { "screen_view{screen_name=note, from=index}" in sent.events }
        assertEquals(FIRST, typed())
        write("$FIRST\n$SECOND")
        back()
        see(NOTES)
        // The row is still named by the first line; the second is in the note.
        noteRow("الفاتحة ٢", FIRST).assertExists()
        until { kept(NotePlace(1, 2, 2)) == "$FIRST\n$SECOND" }
        noteRow("الفاتحة ٢", FIRST).performClick()
        see(NOTE_MENU)
        assertEquals("$FIRST\n$SECOND", typed())
    }

    private fun deletedAfterItsQuestion() {
        // Deleting asks first; «أبقِها» keeps it.
        compose.onNodeWithContentDescription(NOTE_MENU).performClick()
        tap(DELETE_NOTE)
        see("حذف الملاحظة")
        see("تُحذف هذه الملاحظة من جهازك ولا تعود.")
        tap("أبقِها")
        gone("حذف الملاحظة")
        assertEquals("$FIRST\n$SECOND", kept(NotePlace(1, 2, 2)))
        compose.onNodeWithContentDescription(NOTE_MENU).performClick()
        tap(DELETE_NOTE)
        tap("احذف")

        // Its page closes; nothing else was kept, so the shelf is empty again, in the board's whole words.
        see(EMPTY)
        see("علّم آية أو اكتب ملاحظة ، فتجدها هنا.")
        gone(FIRST)
        assertEquals(emptyList(), notes())
        assertEquals(
            listOf("note_save{new=yes}", "note_save{new=no}"),
            sent.events.filter { it.startsWith("note_save") },
            "once for the visit that wrote it and once for the visit that changed it; deleting sends nothing",
        )
    }

    @Test
    fun a_note_on_a_run_of_ayahs_is_one_note_and_an_ayah_inside_the_run_keeps_its_own() {
        openTheFirstPage()
        select(ayah = 2)
        extendTo(ayah = 4)
        tap(MORE)
        see("الفاتحة ٢ إلى ٤")
        see(WRITE_RUN)
        tap(NOTE)

        // Every ayah of the run is shown whole over the field.
        see(WRITE_RUN)
        for (ayah in 2..4) assertTrue(showsVerse(ayah), "ayah $ayah of the run")
        assertFalse(showsVerse(5))
        field().performTextInput(ON_THE_RUN)
        back()
        see(LISTEN)

        // The third ayah alone is another place: its row offers a note of its own, not the run's.
        back()
        gone(LISTEN)
        select(ayah = 3)
        tap(MORE)
        see("الفاتحة ٣")
        see(WRITE_ONE)
        assertFalse(shows(ON_THE_RUN))
        tap(NOTE)
        see(WRITE_ONE)
        field().performTextInput(ON_THE_THIRD)
        back()
        see(LISTEN)
        leaveTheReader()

        theRunsNoteIsChangedAndDeletedAndTheAyahsOwnStays()
        // In the reader the run has no note again, and the third ayah still has its own.
        theRunsNoteLeftNoTraceInTheReader()
    }

    private fun theRunsNoteIsChangedAndDeletedAndTheAyahsOwnStays() {
        // Two notes on three ayahs: the third ayah is under both, and is counted once.
        tap(SHELF)
        see("ملاحظتان على ٣ آيات ، لك وحدك")
        noteRow("الفاتحة ٢ إلى ٤", ON_THE_RUN).assertExists()
        noteRow("الفاتحة ٣", ON_THE_THIRD).assertExists()
        assertEquals(ON_THE_RUN, kept(NotePlace(1, 2, 4)))
        assertEquals(ON_THE_THIRD, kept(NotePlace(1, 3, 3)))

        // The run's note is opened, changed, and deleted after its question; the ayah's own note stays.
        noteRow("الفاتحة ٢ إلى ٤", ON_THE_RUN).performClick()
        see(NOTE_MENU)
        see("الفاتحة ٢ إلى ٤")
        assertEquals(ON_THE_RUN, typed())
        write("$ON_THE_RUN ، ثم زيادة")
        // No button, and the page is not left: the moment after the key passes, and it is kept.
        untilKept(NotePlace(1, 2, 4), "$ON_THE_RUN ، ثم زيادة")
        compose.onNodeWithContentDescription(NOTE_MENU).performClick()
        tap(DELETE_NOTE)
        see("حذف الملاحظة")
        tap("احذف")
        see("ملاحظة واحدة على آية واحدة ، لك وحدك")
        gone(ON_THE_RUN)
        noteRow("الفاتحة ٣", ON_THE_THIRD).assertExists()
        assertEquals(listOf(NotePlace(1, 3, 3)), notes())
    }

    private fun theRunsNoteLeftNoTraceInTheReader() {
        noteRow("الفاتحة ٣", ON_THE_THIRD).performClick()
        see(NOTE_MENU)
        back()
        see(NOTES)
        tap("سورة")
        tap(FIRST_SURAH)
        see(OF_ALL)
        select(ayah = 2)
        extendTo(ayah = 4)
        tap(MORE)
        see(WRITE_RUN)
        back()
        back()
        gone(LISTEN)
        select(ayah = 3)
        tap(MORE)
        see(ON_THE_THIRD)
    }

    @Test
    fun an_ayah_of_a_collection_shows_its_note_and_a_note_is_written_from_the_collection_s_page() {
        // A collection of two ayahs, made as «أضف إلى مجموعة» makes one; the second has a note already.
        runBlocking {
            GlobalContext.get().get<AyahActions>().newCollection(COLLECTION, listOf(AyahKey(1, 2), AyahKey(1, 5)))
            GlobalContext.get().get<NotesRepository>().put(NotePlace(1, 5, 5), ON_THE_FIFTH)
        }
        tap(QURAN)
        tap(SHELF)
        tap(COLLECTION)
        see(COLLECTION_MENU)

        // The fifth ayah's note stands under it, and a press on it opens the note, not the Mushaf.
        val line = "ملاحظة ، $ON_THE_FIFTH"
        see(line)
        compose.onNodeWithContentDescription(line).performClick()
        see(NOTE_MENU)
        see("الفاتحة ٥")
        until { "screen_view{screen_name=note, from=collection}" in sent.events }
        assertEquals(ON_THE_FIFTH, typed())
        back()
        see(COLLECTION_MENU)

        // The second ayah has none: its menu leads to the page that writes one, and the line then shows here.
        compose.onNodeWithContentDescription("خيارات الفاتحة ٢").performClick()
        tap(NOTE)
        see(WRITE_ONE)
        field().performTextInput(FIRST)
        back()
        see(COLLECTION_MENU)
        see("ملاحظة ، $FIRST")
        // The note is the ayah's: it is on the shelf, and the collection is as it was.
        back()
        see(NOTES)
        noteRow("الفاتحة ٢", FIRST).assertExists()
        see("آيتان")
    }

    // ---- The steps

    private fun openTheFirstPage() {
        tap(QURAN)
        tap(FIRST_SURAH)
        // The test phone is on mobile data, so the reader asks once about the Mushaf's own fonts. This answer
        // fetches nothing.
        tap(WIFI_ONLY)
        gone(WIFI_ONLY)
        see(OF_ALL)
    }

    /** Selects an ayah of الفاتحة on the page, as a screen reader's double tap does: the reader takes it as a tap. */
    private fun select(ayah: Int) {
        ayahOnThePage(ayah).performSemanticsAction(SemanticsActions.OnClick)
        see(LISTEN)
    }

    /** Extends the selection to another ayah, as a screen reader's long press does. */
    private fun extendTo(ayah: Int) {
        ayahOnThePage(ayah).performSemanticsAction(SemanticsActions.OnLongClick)
        compose.waitForIdle()
    }

    private fun ayahOnThePage(ayah: Int): SemanticsNodeInteraction {
        val spoken = hasContentDescription("الفاتحة ، الآية ${DIGITS[ayah]}،", substring = true)
        until { compose.onAllNodes(spoken).fetchSemanticsNodes().size == 1 }
        return compose.onNode(spoken)
    }

    /** From the reader with an ayah selected back to the index: the first Back clears the selection. */
    private fun leaveTheReader() {
        back()
        gone(LISTEN)
        see(OF_ALL)
        back()
        see(SHELF)
        gone(OF_ALL)
    }

    /** Whether the note's page shows that ayah of الفاتحة, by where a screen reader hears it is. */
    private fun showsVerse(ayah: Int): Boolean = compose
        .onAllNodes(hasContentDescription("السورة ١ ، الفاتحة ${DIGITS[ayah]} ، الصفحة ١", substring = true))
        .fetchSemanticsNodes().isNotEmpty()

    private fun field(): SemanticsNodeInteraction {
        until { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size == 1 }
        return compose.onNode(hasSetTextAction())
    }

    /** What the note's field holds. */
    private fun typed(): String = field().fetchSemanticsNode().config[SemanticsProperties.EditableText].text

    /** A note's row on the shelf: its place and its first line, as one button. */
    private fun noteRow(place: String, firstLine: String): SemanticsNodeInteraction {
        val row = hasText(place) and hasText(firstLine)
        until { compose.onAllNodes(row).fetchSemanticsNodes().isNotEmpty() }
        return compose.onNode(row)
    }

    /** The words the device keeps at [place], read as the app reads them. */
    private fun kept(place: NotePlace): String? =
        runBlocking { GlobalContext.get().get<NotesRepository>().note(place).first()?.words }

    private fun notes(): List<NotePlace> =
        runBlocking { GlobalContext.get().get<NotesRepository>().notes().first().map { it.place } }

    private fun shows(label: String): Boolean =
        compose.onAllNodes(hasText(label) or hasContentDescription(label)).fetchSemanticsNodes().isNotEmpty()

    private fun tap(text: String) {
        see(text)
        compose.onNodeWithText(text).performClick()
    }

    private fun see(label: String) = compose.waitUntil(WAIT) { shows(label) }

    private fun gone(label: String) = compose.waitUntil(WAIT) { !shows(label) }

    private fun until(condition: () -> Boolean) = compose.waitUntil(WAIT, condition)

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    /**
     * The field's words are replaced by [words], as a person selects all and types: the field is pressed first, and
     * the page is seen to hold the new words before the journey goes on.
     */
    private fun write(words: String) {
        field().performClick()
        compose.waitForIdle()
        field().performTextReplacement(words)
        until { typed() == words }
    }

    /**
     * Waits until the device keeps [words] at [place], while time passes on the phone's own clock, which the test
     * turns by hand: the app waits on that clock, a moment after a key, before it keeps what was typed.
     */
    private fun untilKept(place: NotePlace, words: String) = compose.waitUntil(WAIT) {
        shadowOf(Looper.getMainLooper()).idleFor(STEP, MILLISECONDS)
        kept(place) == words
    }

    private companion object {
        const val QURAN = "قُرآن"
        const val FIRST_SURAH = "الفاتحة"
        const val SHELF = "المرجعيات"
        const val EMPTY = "لا شيء هنا بعد"
        const val OPEN_MUSHAF = "افتح المصحف"
        const val WIFI_ONLY = "على Wi-Fi فقط"
        const val OF_ALL = "من ٦٠٤"
        const val LISTEN = "استمع"
        const val MORE = "المزيد"
        const val NOTE = "ملاحظة"
        const val NOTES = "ملاحظاتي"
        const val WRITE_ONE = "اكتب ملاحظة على هذه الآية"
        const val WRITE_RUN = "اكتب ملاحظة على هذه الآيات"
        const val NOTE_MENU = "خيارات الملاحظة"
        const val DELETE_NOTE = "احذف الملاحظة"
        const val COLLECTION = "آيات الحمد"
        const val COLLECTION_MENU = "خيارات المجموعة"

        /** What the person writes. */
        const val FIRST = "أول ما كتبت عن هذه الآية"
        const val SECOND = "ثم سطر ثانٍ"
        const val ON_THE_RUN = "على الآيات الثلاث معًا"
        const val ON_THE_THIRD = "على الثالثة وحدها"
        const val ON_THE_FIFTH = "ملاحظة كُتبت من قبل"

        /** The ayahs of الفاتحة as the app writes their numbers. */
        val DIGITS = listOf("٠", "١", "٢", "٣", "٤", "٥", "٦", "٧")
        const val STEP = 100L
        const val WAIT = 30_000L
    }
}
