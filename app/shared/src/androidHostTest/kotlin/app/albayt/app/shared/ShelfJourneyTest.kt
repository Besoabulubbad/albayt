package app.albayt.app.shared

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.testing.RecordingSink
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

/**
 * The shelf as a person uses it (design v10 Q1c, E1), in the real shell over the real Quran and the app's own kept
 * data: the index's third tab, which is another feature's list; the empty shelf's way to the Mushaf; and an ayah
 * kept in the reader found on the shelf and opened.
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
        see("اجمع آيات تدرسها في مجموعة ، فتجدها هنا.")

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

    /** Selects an ayah of الفاتحة on the page, as a screen reader's double tap does: the reader takes it as a tap. */
    private fun select(ayah: Int) {
        val spoken = "الفاتحة ، الآية ${DIGITS[ayah]}،"
        until { compose.onAllNodes(hasContentDescription(spoken, substring = true)).fetchSemanticsNodes().size == 1 }
        compose.onNode(hasContentDescription(spoken, substring = true)).performSemanticsAction(SemanticsActions.OnClick)
        see(LISTEN)
    }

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

    private fun until(condition: () -> Boolean) = compose.waitUntil(WAIT, condition)

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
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
        const val BOOKMARK = "علامة"
        const val SAVED_LINE = "حُفظت في العلامات."
        const val COLLECTIONS = "مجموعاتي للدراسة"
        const val BOOKMARKS = "علاماتي"

        /** The ayahs of الفاتحة as the app writes their numbers. */
        val DIGITS = listOf("٠", "١", "٢", "٣", "٤", "٥", "٦", "٧")
        const val WAIT = 10_000L
    }
}
