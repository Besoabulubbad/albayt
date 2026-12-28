package app.albayt.app.shared

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import app.albayt.core.navigation.DhikrKey
import app.albayt.core.navigation.LivePlanKey
import app.albayt.core.navigation.MushafSearchKey
import app.albayt.core.navigation.QuranHubKey
import app.albayt.core.realtime.standin.Cast
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The keyboard never squeezes a page that is not written on (the owner's phones, 27 December 2026: "the shrinking
 * problem while moving between screens in quran search. the keyboard squeeze it"; docs/specs/screens/shell.md, "The
 * keyboard"). The real shell over the real Quran, one frame at a time, with a keyboard slower than any phone's: it
 * stands through the whole change of pages, and only then closes.
 *
 * What each page is held to is itself with no keyboard: every word of the Mushaf's page in the same box from the
 * first frame it is laid out in, on the way there, on the way back, and while a search opened from it takes the
 * keyboard; and a page of another feature the same.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class KeyboardNeverSqueezesTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private var phone = PhoneWithAKeyboard(compose)

    @After
    fun close() = phone.close()

    @Test
    fun a_result_opened_with_the_keyboard_up_is_the_page_it_is_with_none_from_its_first_frame() {
        phone.start()
        phone.open(QuranHubKey, MushafSearchKey())
        search()
        // With no keyboard: the page as it is.
        phone.keyboard(0f)
        openTheFirstResult()
        val page = settled()
        assertTrue(page.size > A_FEW, "the page's words are read: ${page.size}")
        phone.back()
        phone.see(RESULTS)

        // The same result, with the keyboard up to write.
        field().performClick()
        phone.keyboard(KEYBOARD)
        assertTrue(phone.writing(), "the field is in use")
        compose.mainClock.autoAdvance = false
        openTheFirstResult()
        compose.mainClock.advanceTimeByFrame()
        assertFalse(phone.writing(), "the search puts its keyboard away as it is left, not once it is gone")
        val going = frames(theKeyboardClosing())
        assertPageIn(going, page, "opened with the keyboard up")

        // Back while the reader is just open: it stays as it is until it is gone, and the search is not written in.
        phone.back()
        val coming = frames(List(A_CHANGE) { 0f })
        assertPageIn(coming, page, "on the way back", atLeast = LEAVING)
        compose.mainClock.autoAdvance = true
        phone.see(RESULTS)
        assertFalse(phone.writing(), "the results are come back to, not the writing")
    }

    @Test
    fun the_page_left_for_a_search_stays_as_it_is_while_the_field_takes_the_keyboard() {
        phone.start()
        phone.open(QuranHubKey, MushafSearchKey())
        search()
        phone.keyboard(0f)
        openTheFirstResult()
        val page = settled()

        compose.mainClock.autoAdvance = false
        phone.tap(SEARCH_THE_MUSHAF)
        // The keyboard is up faster than the page is gone.
        val leaving = frames(List(A_CHANGE) { frame -> minOf(KEYBOARD, KEYBOARD * frame / FAST) })
        assertPageIn(leaving, page, "left for the search", atLeast = LEAVING)
        compose.mainClock.autoAdvance = true
        phone.until("the search's field in use") { phone.writing() }

        // And come back to with the keyboard up, it is there whole at once.
        compose.mainClock.autoAdvance = false
        phone.back()
        val coming = frames(theKeyboardClosing())
        assertPageIn(coming, page, "come back to with the keyboard up")
    }

    @Test
    fun a_page_of_another_feature_is_whole_from_its_first_frame_too() {
        // «بث جديد» is a page of ذِكر that is written on; «التالي» leads to the live's own page, whose button stands
        // at its foot: in a page squeezed by the keyboard it would be half way up.
        writesATitle()
        phone.keyboard(0f)
        next().performClick()
        phone.see(BEGIN)
        compose.waitForIdle()
        val page = lines()
        assertTrue(page.size > A_FEW_LINES, "the check's lines are read: ${page.keys}")

        // The same again on another phone, and there the keyboard is up to write.
        phone.close()
        phone = PhoneWithAKeyboard(compose)
        writesATitle()
        phone.keyboard(KEYBOARD)
        next()
        compose.mainClock.autoAdvance = false
        next().performClick()
        val frames = mutableListOf<Map<String, Rect>>()
        theKeyboardClosing().forEach { height ->
            step(height)
            if (phone.shows(BEGIN)) frames += lines().filterKeys { it in page }
        }
        assertTrue(frames.size >= A_CHANGE, "the check was on the screen in ${frames.size} frames")
        frames.forEachIndexed { at, seen -> assertEquals(page, seen, "frame $at of the check") }
    }

    private fun writesATitle() {
        phone.start(Cast.owner)
        phone.open(DhikrKey, LivePlanKey())
        phone.see(TITLE)
        field().performScrollTo().performClick()
        field().performTextReplacement("تلاوة الليل")
    }

    private fun next() = compose.onAllNodes(hasText(NEXT)).onFirst().performScrollTo()

    // ---- The steps

    private fun search() {
        phone.until("the search's field") { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size == 1 }
        field().performTextReplacement("الصابرين")
        field().performImeAction()
        phone.see(RESULTS)
    }

    private fun field() = compose.onNode(hasSetTextAction())

    private fun openTheFirstResult() {
        compose.onAllNodes(hasText(PLACE, substring = true)).onFirst().performClick()
    }

    /** The keyboard's height in each frame: up through the change of the pages, then closing in a quarter second. */
    private fun theKeyboardClosing(): List<Float> =
        List(A_CHANGE) { KEYBOARD } + List(CLOSING) { KEYBOARD * (CLOSING - 1 - it) / CLOSING } + List(CLOSING) { 0f }

    /** One frame, with the keyboard at [height]. What is read from the device comes back between the frames. */
    private fun step(height: Float) {
        phone.keyboard(height)
        Thread.sleep(A_READ)
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
    }

    /** The words of the Mushaf's page in each frame that has any, while the keyboard goes through [heights]. */
    private fun frames(heights: List<Float>): List<Map<String, Rect>> = heights.map { height ->
        step(height)
        boxes()
    }.filter { it.isNotEmpty() }

    private fun boxes(): Map<String, Rect> =
        PhoneWithAKeyboard.words.boxes(compose.onRoot().fetchSemanticsNode().size.width)

    /** The page's words once the change is over and the pages beside it are there. */
    private fun settled(): Map<String, Rect> {
        phone.until("the page's words") { boxes().size > A_FEW }
        repeat(A_CHANGE) { step(0f) }
        return boxes()
    }

    private fun assertPageIn(
        frames: List<Map<String, Rect>>,
        page: Map<String, Rect>,
        how: String,
        atLeast: Int = A_CHANGE,
    ) {
        assertTrue(frames.size >= atLeast, "the page was laid out in ${frames.size} frames, $how")
        val moved = frames.mapIndexed { at, seen -> at to page.count { (word, box) -> seen[word] != box } }
            .filter { it.second > 0 }
        assertEquals(emptyList(), moved, "$how: (frame, words of ${page.size} not in their boxes)")
    }

    /** Every line on the screen, and where it is from the top. */
    private fun lines(): Map<String, Rect> = compose
        .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
        .fetchSemanticsNodes()
        .associate { node ->
            val words = node.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString { it.text }
            words to node.boundsInRoot.let { Rect(0f, it.top, it.width, it.bottom) }
        }

    private companion object {
        const val RESULTS = "١٥ موضعًا في ١٥ آية"
        const val PLACE = "السورة"
        const val SEARCH_THE_MUSHAF = "ابحث"
        const val TITLE = "العنوان"
        const val NEXT = "التالي: فحص الصوت"
        const val BEGIN = "ابدأ البث"

        /** A phone's keyboard, with its row of suggestions. */
        const val KEYBOARD = 320f

        /** A change of pages is 320 ms, which is 20 frames; a keyboard closes in about 250 ms. */
        const val A_CHANGE = 24
        const val CLOSING = 15

        /** A keyboard that is up in fewer frames than the leaving page has (120 ms). */
        const val FAST = 4
        const val LEAVING = 5

        /** More words than one line has, and more lines than one row says. */
        const val A_FEW = 40
        const val A_FEW_LINES = 4

        /** The real time between two frames, for what comes back from another thread. */
        const val A_READ = 6L
    }
}
