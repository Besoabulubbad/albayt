package app.albayt.app.shared

import android.content.Context
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.navigation.MushafKey
import app.albayt.feature.quran.SearchRoute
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
import kotlin.test.assertEquals

/**
 * The search before anything is typed, and a typed place (design v10 Q6c, Q6b), as a reader uses them: the real
 * screen over the real Quran and the phone's own kept searches. The numbers a row says are the Quran's.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class SearchBeforeTypingJourneyTest {

    @get:Rule
    val compose = createComposeRule()

    private val opened = mutableListOf<AppNavKey>()

    @Before
    fun open() {
        startKoin {
            modules(appModules + module { single<Context> { RuntimeEnvironment.getApplication() } })
        }
        compose.setContent { AppTheme { SearchRoute(query = null, navigator = RecordingNavigator(opened)) } }
        // The app prepares the search behind its first screen; here it is waited for, however slow the machine.
        runBlocking { GlobalContext.get().get<PrepareQuran>()() }
    }

    @After
    fun close() = stopKoin()

    @Test
    fun a_recent_search_is_removed_alone_and_another_is_searched_again() {
        listOf("الصابرين", "رحمة").forEach { words ->
            type(words)
            field().performImeAction()
            see("السورة", part = true)
        }
        compose.onNodeWithContentDescription("امسح").performClick()
        see("آخر ما بحثت عنه")
        see("رحمة")
        see("الصابرين")

        compose.onNodeWithContentDescription("امسح رحمة").performClick()
        gone("رحمة")
        see("الصابرين")

        tap("الصابرين")
        see("١٥ موضعًا في ١٥ آية")
        gone("آخر ما بحثت عنه")
    }

    @Test
    fun a_typed_place_has_one_row_that_says_where_it_is_and_opens_it() {
        type("الرحمن ٥٢")
        see("افتح الرحمن ٥٢")
        see("الآية ٥٢ من ٧٨")
        see(HINT)

        type("2:255")
        see("افتح البقرة ٢٥٥")
        see("الآية ٢٥٥ من ٢٨٦")

        type("جزء ٢٩")
        see("افتح الجزء ٢٩")
        see("الصفحة ٥٦٢")

        // A surah's name that is also a word: its row stands over what the word finds, without the line under it.
        type("الرحمن")
        see("افتح سورة الرحمن")
        see("الصفحة ٥٣١")
        see("السورة", part = true)
        gone(HINT)

        type("٢٥٥")
        see(HINT)
        tap("افتح الصفحة ٢٥٥")
        compose.waitUntil(WAIT) { opened.isNotEmpty() }
        assertEquals<List<AppNavKey>>(listOf(MushafKey(page = 255)), opened)
    }

    // What a reader does and sees.

    private fun field(): SemanticsNodeInteraction = compose.onNode(hasContentDescription(FIELD) and hasSetTextAction())

    private fun type(text: String) {
        field().performTextClearance()
        field().performTextInput(text)
        settle()
    }

    private fun tap(text: String) {
        see(text)
        compose.onAllNodesWithText(text)[0].performClick()
        settle()
    }

    private fun see(text: String, part: Boolean = false) {
        val found = compose.onAllNodesWithText(text, substring = part)
        compose.waitUntil(WAIT) { found.fetchSemanticsNodes().isNotEmpty() }
        found[0].assertIsDisplayed()
    }

    private fun gone(text: String) =
        compose.waitUntil(WAIT) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty() }

    /** The search runs on real threads: wait for it, then for the screen. */
    private fun settle() {
        repeat(SETTLE) {
            Thread.sleep(STEP)
            compose.mainClock.advanceTimeBy(STEP)
            compose.waitForIdle()
        }
    }

    private companion object {
        const val FIELD = "ابحث ، أو اكتب سورة وآية"
        const val HINT = "اكتب سورة وآية لتفتحها مباشرة."
        const val WAIT = 10_000L
        const val SETTLE = 8
        const val STEP = 40L
    }
}
