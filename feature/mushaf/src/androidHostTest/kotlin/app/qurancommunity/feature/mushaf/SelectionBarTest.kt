package app.qurancommunity.feature.mushaf

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import app.qurancommunity.core.designsystem.AppTheme
import app.qurancommunity.core.domain.ReaderPage
import app.qurancommunity.core.model.AyahKey
import app.qurancommunity.core.model.MushafLine
import app.qurancommunity.core.model.MushafPage
import app.qurancommunity.core.model.QuranWord
import app.qurancommunity.core.model.RevelationPlace
import app.qurancommunity.core.model.Surah
import app.qurancommunity.core.ui.ScreenState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The ayah bar and page turns (owner, 2026-12-22): it is on screen only while the open page holds part of the
 * selection, comes back with that page, and follows a selection extended to another page.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class SelectionBarTest {

    @get:Rule
    val compose = createComposeRule()

    private var state by mutableStateOf(
        MushafUiState(
            opening = 50,
            current = 50,
            pages = (49..52).associateWith { ScreenState.Content(page(it)) },
            selection = AyahSpan(ayahOf(50), ayahOf(50)),
        ),
    )

    @Test
    fun the_bar_leaves_with_its_page_and_comes_back_with_it() {
        show()
        assertBar(shown = true)
        turnForward()
        assertBar(shown = false)
        turnForward()
        assertBar(shown = false)
        repeat(2) { turnBack() }
        assertBar(shown = true)
    }

    @Test
    fun extending_the_selection_to_the_next_page_shows_the_bar_on_both() {
        show()
        turnForward()
        assertBar(shown = false)
        state = state.copy(selection = AyahSpan(ayahOf(50), ayahOf(51)))
        assertBar(shown = true)
        turnBack()
        assertBar(shown = true)
        repeat(2) { turnForward() }
        assertBar(shown = false)
    }

    @Test
    fun a_selection_moved_to_another_page_leaves_no_bar_on_the_first() {
        show()
        repeat(2) { turnForward() }
        state = state.copy(selection = AyahSpan(ayahOf(52), ayahOf(52)))
        assertBar(shown = true)
        repeat(2) { turnBack() }
        assertBar(shown = false)
    }

    private fun show() = compose.setContent { AppTheme { MushafScreen(state, {}) } }

    private fun assertBar(shown: Boolean) {
        compose.waitForIdle()
        compose.onAllNodesWithContentDescription("احفظ").assertCountEquals(if (shown) 1 else 0)
    }

    /** The Mushaf opens right to left: the next page comes from the left. */
    private fun turnForward() = swipe { swipeRight() }

    private fun turnBack() = swipe { swipeLeft() }

    private fun swipe(gesture: TouchInjectionScope.() -> Unit) {
        // The bar is a window of its own while it shows: the page is the first root.
        compose.onAllNodes(isRoot())[0].performTouchInput(gesture)
        compose.waitForIdle()
    }

    private fun ayahOf(page: Int) = AyahKey(3, page)

    /** A page of one ayah, numbered as the page is. */
    private fun page(number: Int): ReaderPage {
        val words = listOf("أول", "ثان").mapIndexed { i, text ->
            QuranWord(i, ayahOf(number), i + 1, "", text, isAyahEnd = i == 1)
        }
        return ReaderPage(
            page = MushafPage(number, List(15) { MushafLine.Words(it + 1, centered = false, words) }),
            surah = Surah(3, "آل عمران", 200, RevelationPlace.Medinan, 89, 50),
            juz = 3,
            hizb = 5,
            quarter = 4,
            bands = emptyMap(),
            basmala = emptyList(),
        )
    }
}
