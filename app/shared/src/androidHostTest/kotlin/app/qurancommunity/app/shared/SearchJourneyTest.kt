package app.qurancommunity.app.shared

import android.content.Context
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import app.qurancommunity.core.designsystem.AppTheme
import app.qurancommunity.core.domain.PrepareQuran
import app.qurancommunity.core.navigation.AppNavKey
import app.qurancommunity.core.navigation.MushafKey
import app.qurancommunity.core.navigation.Navigator
import app.qurancommunity.core.navigation.Tab
import app.qurancommunity.feature.quranhub.SearchRoute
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
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The search as a reader uses it (owner, 2026-12-22): the real screen over the real Quran. They type, press the
 * keyboard's search key, and must see the results, with the keyboard gone. The numbers are the concordance's.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class SearchJourneyTest {

    @get:Rule
    val compose = createComposeRule()

    private val opened = mutableListOf<AppNavKey>()
    private val keyboard = RuntimeEnvironment.getApplication().getSystemService(InputMethodManager::class.java)

    @Before
    fun open() {
        startKoin {
            modules(appModules + module { single<Context> { RuntimeEnvironment.getApplication() } })
        }
        compose.setContent { AppTheme { SearchRoute(query = null, navigator = navigator) } }
        // The app prepares the search behind its first screen; here it is waited for, however slow the machine.
        runBlocking { GlobalContext.get().get<PrepareQuran>()() }
    }

    @After
    fun close() = stopKoin()

    @Test
    fun a_root_is_searched_and_the_search_key_shows_its_results() {
        tap(ADVANCED)
        tap("الجذر")
        type("صبر")
        pressSearch()
        see("١٠٣ مواضع في ٩٣ آية")
        see("الجذر: ص ب ر")
        assertKeyboardGone()
    }

    @Test
    fun a_root_may_be_typed_letter_by_letter() {
        tap(ADVANCED)
        tap("الجذر")
        type("ص ب ر")
        pressSearch()
        see("١٠٣ مواضع في ٩٣ آية")
    }

    @Test
    fun a_root_that_is_no_word_of_the_quran_is_found() {
        tap(ADVANCED)
        tap("الجذر")
        type("جحم")
        pressSearch()
        see("الجذر: ج ح م")
        see("٢٦ موضعًا في ٢٦ آية")
    }

    @Test
    fun after_a_search_that_finds_nothing_the_next_one_works() {
        tap(ADVANCED)
        type("ظظظظ")
        pressSearch()
        see(NOTHING)
        type("صبر")
        pressSearch()
        gone(NOTHING)
        seeResults()
        assertKeyboardGone()
    }

    @Test
    fun nothing_found_is_never_said_while_a_word_is_being_typed() {
        tap(ADVANCED)
        val word = "المستضعفين"
        word.indices.forEach { i ->
            field().performTextInput(word[i].toString())
            settle()
            assertTrue(isGone(NOTHING) && isGone(NOTHING_SIMPLE), "«${word.take(i + 1)}» says nothing was found")
        }
        seeResults()
    }

    @Test
    fun typing_with_the_choices_open_shows_the_results_and_the_choices_come_back() {
        tap(ADVANCED)
        see("صيغ الكلمة")
        type("رحمة")
        gone("صيغ الكلمة")
        seeResults()
        tap(ADVANCED)
        see("صيغ الكلمة")
        compose.onNode(hasText("اعرض", substring = true)).assertIsDisplayed().performClick()
        gone("صيغ الكلمة")
        seeResults()
        assertKeyboardGone()
    }

    @Test
    fun the_marks_typed_are_checked_and_those_left_out_are_not() {
        tap(ADVANCED)
        compose.onNodeWithText("طابق التشكيل").performScrollTo().performClick()
        type("ملك")
        pressSearch()
        val any = count()
        type("مُلك")
        pressSearch()
        val marked = count()
        assertTrue(marked in 1..<any, "«مُلك» $marked, «ملك» $any")
    }

    @Test
    fun a_word_the_chosen_surah_does_not_have_offers_the_whole_quran() {
        tap(ADVANCED)
        tap("سورة")
        tap("سورة الفاتحة")
        type("صبر")
        pressSearch()
        see(NOTHING)
        see("في كل القرآن")
        tap("في كل القرآن")
        seeResults()
        gone(NOTHING)
    }

    @Test
    fun a_misspelled_word_offers_the_nearest_one() {
        tap(ADVANCED)
        type("الصابرينن")
        pressSearch()
        see("هل تقصد: الصابرين؟")
        tap("هل تقصد: الصابرين؟")
        seeResults()
    }

    @Test
    fun an_excluded_word_is_applied_and_its_search_key_closes_the_keyboard_too() {
        type("الصبر")
        tap(ADVANCED)
        val before = shownOnButton()
        compose.onNode(hasContentDescription("كلمات لا تريدها في الآية") and hasSetTextAction())
            .performScrollTo().performTextInput("الصلاة")
        settle()
        assertTrue(shownOnButton() < before, "fewer ayahs without «الصلاة»")
        compose.onNode(hasContentDescription("كلمات لا تريدها في الآية") and hasSetTextAction()).performImeAction()
        gone("صيغ الكلمة")
        see("دون: الصلاة", part = true)
        seeResults()
        assertKeyboardGone()
    }

    @Test
    fun the_openings_of_one_letter_are_found() {
        tap(ADVANCED)
        type("ق")
        pressSearch()
        see("موضع واحد في آية واحدة")
    }

    @Test
    fun a_typed_place_opens_in_both_searches() {
        val places = mapOf(
            "22:21" to MushafKey(verseKey = "22:21"),
            "بقرة ٤٠" to MushafKey(verseKey = "2:40"),
            "٢٥٥" to MushafKey(page = 255),
        )
        places.keys.forEach(::open)
        tap(ADVANCED)
        places.keys.forEach(::open)
        assertEquals<List<AppNavKey>>(places.values.toList() + places.values, opened)
    }

    @Test
    fun leaving_the_advanced_search_goes_back_to_the_simple_one() {
        tap(ADVANCED)
        tap("الجذر")
        type("صبر")
        pressSearch()
        see("الجذر: ص ب ر")
        tap("البحث البسيط")
        gone("الجذر: ص ب ر")
        see("كما كتبتها", part = true)
    }

    @Test
    fun the_simple_search_key_and_reading_on_put_the_keyboard_away() {
        type("الصابرين")
        pressSearch()
        see("١٥ موضعًا في ١٥ آية")
        assertKeyboardGone()
        type("الصابرين")
        field().performClick()
        compose.onNode(hasScrollToNodeAction()).performTouchInput { swipeUp() }
        assertKeyboardGone()
    }

    @Test
    fun clearing_the_text_goes_back_to_typing() {
        type("الصابرين")
        pressSearch()
        assertKeyboardGone()
        compose.onNodeWithContentDescription("امسح").performClick()
        settle()
        field().assertIsFocused()
        field().performTextInput("صبر")
        settle()
        seeResults()
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    fun on_a_small_phone_the_results_button_is_in_sight_under_the_choices() {
        type("صبر")
        seeResults()
        tap(ADVANCED)
        see("اعرض", part = true)
    }

    // What a reader does and sees.

    private fun field(): SemanticsNodeInteraction = compose.onNode(hasContentDescription(FIELD) and hasSetTextAction())

    private fun type(text: String) {
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasContentDescription(FIELD) and hasSetTextAction())
        field().performTextClearance()
        field().performTextInput(text)
        settle()
    }

    private fun pressSearch() {
        field().performImeAction()
        settle()
    }

    private fun open(text: String) {
        val before = opened.size
        type(text)
        pressSearch()
        compose.waitUntil(WAIT) { opened.size > before }
    }

    private fun tap(text: String) {
        settle()
        compose.waitUntil(WAIT) { !isGone(text) }
        compose.onAllNodesWithText(text)[0].performClick()
        settle()
    }

    private fun see(text: String, part: Boolean = false) {
        val found = compose.onAllNodesWithText(text, substring = part)
        compose.waitUntil(WAIT) { found.fetchSemanticsNodes().isNotEmpty() }
        found[0].assertIsDisplayed()
    }

    private fun isGone(text: String) = compose.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty()

    private fun gone(text: String) = compose.waitUntil(WAIT) { isGone(text) }

    /** The first verse is on screen, with its place under it: «السورة ٢ ، البقرة ، …». */
    private fun seeResults() = see("السورة", part = true)

    private fun count(): Int = numberIn(compose.onAllNodesWithText(" في ", substring = true)[0], after = " في ")

    private fun shownOnButton(): Int = numberIn(compose.onNode(hasText("اعرض", substring = true)), after = "اعرض ")

    private fun numberIn(node: SemanticsNodeInteraction, after: String): Int {
        val texts = node.fetchSemanticsNode().config[SemanticsProperties.Text]
        val digits = texts.joinToString("") { it.text }.substringAfter(after).takeWhile { it in '٠'..'٩' }
        return digits.map { it - '٠' }.fold(0) { n, d -> n * TEN + d }
    }

    private fun assertKeyboardGone() {
        settle()
        assertFalse(shadowOf(keyboard).isSoftInputVisible, "the keyboard is still up")
        val fields = compose.onAllNodes(hasContentDescription(FIELD) and hasSetTextAction())
        if (fields.fetchSemanticsNodes().isNotEmpty()) fields[0].assertIsNotFocused()
    }

    /** The search runs on real threads: wait for it, then for the screen. */
    private fun settle() {
        repeat(SETTLE) {
            Thread.sleep(STEP)
            compose.mainClock.advanceTimeBy(STEP)
            compose.waitForIdle()
        }
    }

    private val navigator = object : Navigator {
        override fun goTo(key: AppNavKey) {
            opened += key
        }
        override fun back() = false
        override fun popTo(key: AppNavKey) = Unit
        override fun goToReplacing(key: AppNavKey, replaces: (AppNavKey) -> Boolean) = Unit
        override fun openTab(tab: Tab) = Unit
        override fun resetTo(path: List<AppNavKey>) = Unit
    }

    private companion object {
        const val ADVANCED = "بحث متقدم"
        const val NOTHING = "لم نجد آية بهذه الاختيارات"
        const val NOTHING_SIMPLE = "لم نجد شيئًا"
        const val FIELD = "آية، كلمات، سورة، ٢:٢١٩"
        const val WAIT = 10_000L
        const val SETTLE = 8
        const val STEP = 40L
        const val TEN = 10
    }
}
