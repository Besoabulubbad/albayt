package app.albayt.app.shared

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.model.AyahKey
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
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The shelf as a person uses it (design v10 Q1c, Q9, E1), in the real shell over the real Quran and the app's own
 * kept data: the index's third tab, which is another feature's list; an ayah kept in the reader found there and
 * opened; a collection made in the reader found as a card, opened, its ayahs moved, the collection renamed, an ayah
 * taken out, the collection deleted, with the bookmarks left as they were; and the empty shelf's way to the Mushaf.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // the frame of the Mushaf's first page is drawn into a picture
class ShelfJourneyTest {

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
    fun the_empty_shelf_leads_to_the_mushaf_and_an_ayah_kept_there_is_found_on_the_shelf_and_opened() {
        tap(QURAN)
        see(FIRST_SURAH)
        // The index's own list shows; the shelf is not asked for until its tab is chosen.
        assertFalse(shows(EMPTY))
        tap(SHELF)
        see(EMPTY)
        see("علّم آية أو اكتب ملاحظة ، فتجدها هنا.")
        gone(FIRST_SURAH)
        until { "index_tab{tab=shelf}" in sent.events }

        // «افتح المصحف»: nothing was read yet, so the Mushaf opens on its first page.
        tap(OPEN_MUSHAF)
        answerTheReadersQuestion()
        see(OF_ALL)
        see("الصفحة ١")

        select(ayah = 2)
        tap(BOOKMARK)
        see(SAVED_LINE)
        leaveTheReader()

        // Back on the index the tab is still the shelf, and it is no longer empty.
        see(BOOKMARKS)
        gone(EMPTY)
        see("الفاتحة ٢")
        see("الصفحة ١ ، اليوم")
        // No collection yet: its part says what will stand there, and «جديدة» is the way.
        see(COLLECTIONS)
        see("اجمع ما تدرسه في دراسة ، فتجده هنا.")

        tap("الفاتحة ٢")
        see(OF_ALL)
        until { "shelf_open_item{kind=bookmark}" in sent.events }
        until { "screen_view{screen_name=reader, from=index}" in sent.events }
        back()
        see(BOOKMARKS)

        // The other tabs are as they were, and coming back to the shelf finds it as it was left.
        tap("سورة")
        see(FIRST_SURAH)
        gone(BOOKMARKS)
        tap(SHELF)
        see("الفاتحة ٢")
    }

    @Test
    fun a_collection_made_in_the_reader_is_opened_reordered_renamed_emptied_of_an_ayah_and_deleted() {
        makeACollectionOfTwoAyahsInTheReader()
        openItFromTheShelf()
        moveItsFirstAyahDown()
        renameIt()
        takeItsSecondAyahOut()

        // An ayah opens the Mushaf at itself, and Back returns to the collection.
        row(2).performClick()
        see(OF_ALL)
        back()
        see(COLLECTION_MENU)

        deleteIt()
    }

    /** Ayah 2 is kept and put in a new collection from the line that says so; then ayah 5 joins it. */
    private fun makeACollectionOfTwoAyahsInTheReader() {
        tap(QURAN)
        tap(FIRST_SURAH)
        answerTheReadersQuestion()
        see(OF_ALL)

        select(ayah = 2)
        tap(BOOKMARK)
        tap(ADD_TO_COLLECTION)
        tap("دراسة جديدة")
        compose.onNode(hasSetTextAction()).performTextInput(NAME)
        tap("أضف")
        see("آية واحدة")
        back()
        gone("دراسة جديدة")

        select(ayah = 5)
        tap(BOOKMARK)
        tap(ADD_TO_COLLECTION)
        tap(NAME)
        see("آيتان")
        back()
        gone("دراسة جديدة")
        leaveTheReader()
    }

    /** On the shelf: its card, with how many ayahs it holds, and both bookmarks. The card opens its own page. */
    private fun openItFromTheShelf() {
        tap(SHELF)
        see(COLLECTIONS)
        see("آيتان")
        see("الفاتحة ٢")
        see("الفاتحة ٥")
        tap(NAME)

        // The collection's own page: its name, its count, its ayahs in the order they were put in.
        see(COLLECTION_MENU)
        see("آيتان")
        until { "shelf_open_item{kind=collection}" in sent.events }
        until { "screen_view{screen_name=collection, from=index}" in sent.events }
        assertTrue(top(row(2)) < top(row(5)), "the order they were put in")
    }

    /** Moving, by the row's menu: the first has no way up. */
    private fun moveItsFirstAyahDown() {
        compose.onNodeWithContentDescription("خيارات الفاتحة ٢").performClick()
        see(MOVE_DOWN)
        assertFalse(shows("حرّك لأعلى"))
        tap(MOVE_DOWN)
        until { top(row(5)) < top(row(2)) }
        gone(MOVE_DOWN)
    }

    /** Renaming, from the page's menu: the field starts from the name it has. */
    private fun renameIt() {
        compose.onNodeWithContentDescription(COLLECTION_MENU).performClick()
        tap("أعد التسمية")
        compose.onNode(hasSetTextAction()).performTextReplacement(NEW_NAME)
        tap("احفظ")
        see(NEW_NAME)
        gone("احفظ")
        gone(NAME)
    }

    /** Taking an ayah out asks first; its bookmark stays. */
    private fun takeItsSecondAyahOut() {
        compose.onNodeWithContentDescription("خيارات الفاتحة ٥").performClick()
        tap("أزل من الدراسة")
        see("إزالة الفاتحة ٥ من الدراسة")
        tap("أزل")
        until { rows(5) == 0 }
        see("آية واحدة")
        assertTrue(saved(5), "the bookmark of the ayah taken out stays")
    }

    /** Deleting asks first, by the collection's name; then its page closes and the shelf is under it. */
    private fun deleteIt() {
        compose.onNodeWithContentDescription(COLLECTION_MENU).performClick()
        tap("احذف الدراسة")
        see("حذف «$NEW_NAME»")
        see("تُحذف هذه الدراسة وأقسامها وخلاصاتها من جهازك ولا تعود. ملاحظاتك وعلاماتك تبقى كما هي.")
        tap("احذف")
        see(BOOKMARKS)
        gone(NEW_NAME)
        // The bookmarks are as they were: a collection deleted takes none off.
        see("الفاتحة ٢")
        see("الفاتحة ٥")
        assertTrue(saved(2) && saved(5))
        see("اجمع ما تدرسه في دراسة ، فتجده هنا.")
    }

    @Test
    fun a_collection_made_on_the_shelf_starts_empty_and_says_how_to_fill_it() {
        // Something must be kept for the shelf to have its headings: a bookmark, set as the reader sets one.
        runBlocking { GlobalContext.get().get<AyahActions>().toggleSaved(AyahKey(2, 255)) }
        tap(QURAN)
        tap(SHELF)
        see("البقرة ٢٥٥")
        see("الصفحة ٤٢ ، اليوم")

        tap("جديدة")
        see("دراسة جديدة")
        see("سؤالها ، إن شئت")
        compose.onNode(hasSetTextAction() and hasContentDescription("اسم الدراسة")).performTextInput(NAME)
        compose.onNode(hasSetTextAction() and hasContentDescription(ASKED_HERE)).performTextInput(QUESTION)
        tap("ابدأ")
        gone("دراسة جديدة")
        until { "collection_create{count=1}" in sent.events }

        // It opens at once, over its words, with the question it asks.
        see(COLLECTION_MENU)
        see(QUESTION)
        tap("الآيات")
        see("أضف إليها آيات من المصحف أو من مواضع كلمة ، فتجدها هنا.")
        // Back from a collection's page is the shelf, where it was opened from.
        back()
        see(BOOKMARKS)
        see(NAME)
    }

    /** Selects an ayah of الفاتحة on the page, as a screen reader's double tap does: the reader takes it as a tap. */
    private fun select(ayah: Int) {
        val spoken = "الفاتحة ، الآية ${DIGITS[ayah]}،"
        until { compose.onAllNodes(hasContentDescription(spoken, substring = true)).fetchSemanticsNodes().size == 1 }
        compose.onNode(hasContentDescription(spoken, substring = true)).performSemanticsAction(SemanticsActions.OnClick)
        see(LISTEN)
    }

    /** The row of an ayah of الفاتحة on a collection's page, by where it says it is. */
    private fun row(ayah: Int): SemanticsNodeInteraction =
        compose.onNode(hasContentDescription(placeOf(ayah), substring = true))

    /** How many rows of that ayah the collection's page shows. */
    private fun rows(ayah: Int): Int =
        compose.onAllNodes(hasContentDescription(placeOf(ayah), substring = true)).fetchSemanticsNodes().size

    private fun placeOf(ayah: Int) = "السورة ١ ، الفاتحة ${DIGITS[ayah]} ، الصفحة ١"

    private fun top(node: SemanticsNodeInteraction) = node.getUnclippedBoundsInRoot().top

    private fun saved(ayah: Int): Boolean =
        runBlocking { GlobalContext.get().get<AyahActions>().saved(AyahKey(1, ayah)).first() }

    /**
     * The test phone is on mobile data, so the reader asks once about the Mushaf's own fonts. This answer fetches
     * nothing.
     */
    private fun answerTheReadersQuestion() {
        tap(WIFI_ONLY)
        gone(WIFI_ONLY)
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

    private fun shows(label: String): Boolean =
        compose.onAllNodes(hasText(label) or hasContentDescription(label)).fetchSemanticsNodes().isNotEmpty()

    private fun tap(text: String) {
        see(text)
        compose.onNodeWithText(text).performClick()
    }

    private fun see(label: String) = compose.waitUntil(WAIT) { shows(label) }

    private fun gone(label: String) = compose.waitUntil(WAIT) { !shows(label) }

    private fun until(condition: () -> Boolean) = compose.until(WAIT, condition)

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private companion object {
        const val QURAN = "قُرآن"
        const val ASKED_HERE = "ما الذي تريد أن تفهمه؟"
        const val QUESTION = "أين وردت؟"
        const val FIRST_SURAH = "الفاتحة"
        const val SHELF = "المرجعيات"
        const val EMPTY = "لا شيء هنا بعد"
        const val OPEN_MUSHAF = "افتح المصحف"
        const val WIFI_ONLY = "على Wi-Fi فقط"
        const val OF_ALL = "من ٦٠٤"
        const val LISTEN = "استمع"
        const val BOOKMARK = "علامة"
        const val SAVED_LINE = "حُفظت في العلامات."
        const val ADD_TO_COLLECTION = "أضف إلى دراسة"
        const val COLLECTIONS = "دراساتي"
        const val BOOKMARKS = "علاماتي"
        const val COLLECTION_MENU = "خيارات الدراسة"
        const val MOVE_DOWN = "حرّك لأسفل"
        const val NAME = "آيات الحمد"
        const val NEW_NAME = "الحمد والاستعانة"

        /** The ayahs of الفاتحة as the app writes their numbers. */
        val DIGITS = listOf("٠", "١", "٢", "٣", "٤", "٥", "٦", "٧")
        const val WAIT = 10_000L
    }
}
