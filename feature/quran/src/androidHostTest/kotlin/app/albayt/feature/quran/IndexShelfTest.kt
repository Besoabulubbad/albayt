package app.albayt.feature.quran

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.domain.QuranIndex
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Surah
import app.albayt.core.ui.ScreenState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * «المرجعيات», the index's third tab (design v10 Q1c), whose list is another feature's ([IndexShelf]): the index asks
 * for it only once its tab is chosen, shows its rows in place of its own and its sheets over everything, and lets go
 * of it when another tab is chosen. So the index opens exactly as it did before it had this tab: nothing of the
 * shelf is made, read or drawn on its first frame.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class IndexShelfTest {

    @get:Rule
    val compose = createComposeRule()

    private val sent = mutableListOf<QuranIndexIntent>()
    private val fatiha = Surah(1, "الفاتحة", 7, RevelationPlace.Meccan, 5, 1)
    private val index = QuranIndex(listOf(fatiha), juz = emptyList(), hizbs = emptyList(), quarters = emptyList())
    private var state by mutableStateOf(QuranIndexUiState(ScreenState.Content(index)))

    /** How often the index asked for the shelf. */
    private var asked = 0

    private fun show() {
        compose.setContent {
            AppTheme {
                QuranIndexScreen(state, { sent += it }, shelf = {
                    asked++
                    IndexShelf(rows = { item { BasicText(ROW) } }, over = { BasicText(SHEET) })
                })
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun the_index_opens_without_asking_for_the_shelf() {
        show()
        compose.onNodeWithText("الفاتحة").assertExists()
        assertEquals(0, asked, "nothing of the shelf is made while another tab shows")
        compose.onAllNodesWithText(ROW).assertCountEquals(0)
        compose.onAllNodesWithText(SHEET).assertCountEquals(0)
        compose.onNodeWithText(TAB).assertIsNotSelected()
    }

    @Test
    fun the_third_tab_is_chosen_like_the_others() {
        show()
        compose.onNodeWithText(TAB).performClick()
        assertEquals(listOf<QuranIndexIntent>(QuranIndexIntent.SelectTab(IndexTab.Shelf)), sent)
        assertEquals(0, asked, "a press alone shows nothing: the tab is the state's")
    }

    @Test
    fun once_its_tab_is_chosen_the_shelf_s_rows_take_the_list_and_its_sheets_stand_over_the_page() {
        show()
        state = state.copy(tab = IndexTab.Shelf)
        compose.waitForIdle()
        assertTrue(asked > 0)
        compose.onNodeWithText(TAB).assertIsSelected()
        compose.onNodeWithText(ROW).assertExists()
        compose.onNodeWithText(SHEET).assertExists()
        compose.onAllNodesWithText("الفاتحة").assertCountEquals(0)
        // The head, the field and the tabs are the index's, whichever tab shows.
        compose.onNodeWithText("قُرآن").assertExists()
        compose.onNodeWithText("سورة").assertExists()
    }

    @Test
    fun another_tab_chosen_lets_go_of_the_shelf() {
        state = state.copy(tab = IndexTab.Shelf)
        show()
        compose.onNodeWithText(ROW).assertExists()
        state = state.copy(tab = IndexTab.Surahs)
        compose.waitForIdle()
        compose.onAllNodesWithText(ROW).assertCountEquals(0)
        compose.onAllNodesWithText(SHEET).assertCountEquals(0)
        compose.onNodeWithText("الفاتحة").assertExists()
    }

    private companion object {
        const val TAB = "المرجعيات"
        const val ROW = "a row of the shelf"
        const val SHEET = "a sheet of the shelf"
    }
}
