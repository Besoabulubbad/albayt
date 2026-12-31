package app.albayt.core.designsystem.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import app.albayt.core.designsystem.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

/**
 * The parts many pages are made of, as a screen reader meets them: a chip says whether it is chosen where it is
 * pressed, a night of the month can be chosen by whoever hears it, the dimmed page beside a sheet has a name, and a
 * row that is only read is heard as one.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class HeardPartsTest {

    @get:Rule
    val compose = createComposeRule()

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    @Test
    fun a_chip_says_whether_it_is_chosen_where_it_is_pressed() {
        var chosen by mutableStateOf(false)
        compose.setContent { AppTheme { Chip("قرّاء", selected = chosen, onClick = { chosen = !chosen }) } }

        val chip = compose.onNode(hasText("قرّاء") and hasClickAction())
        chip.assertIsNotSelected()
        chip.performClick()
        chip.assertIsSelected()
    }

    @Test
    fun a_filled_chip_that_does_something_is_a_button_and_not_a_choice() {
        compose.setContent { AppTheme { Chip("دلّني", selected = true, onClick = {}, action = true) } }

        compose.onNode(hasText("دلّني") and button).assertExists()
        assertEquals(0, compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).size())
    }

    @Test
    fun a_night_of_the_month_is_chosen_by_whoever_hears_it() {
        var chosen by mutableStateOf<Int?>(0)
        val cells = List(NIGHTS) { MonthCell("${it + 1}", lit = 0.5f, waxing = true, spoken = "الليلة ${it + 1}") }
        compose.setContent { AppTheme { MonthGrid(cells, selected = chosen, onSelect = { chosen = it }) } }

        val third = compose.onNode(hasContentDescription("الليلة 3") and button)
        third.assertIsNotSelected()
        third.performSemanticsAction(SemanticsActions.OnClick)
        third.assertIsSelected()
        assertEquals(2, chosen)
    }

    @Test
    fun the_dimmed_page_beside_a_sheet_is_heard_as_what_it_does() {
        var open by mutableStateOf(true)
        compose.setContent {
            AppTheme {
                ModalSheet(visible = open, onDismiss = { open = false }, reducedMotion = true) { SheetTitle("مدينتك") }
            }
        }

        val close = compose.onNode(hasContentDescription("أغلق") and hasClickAction())
        close.assert(SemanticsMatcher.expectValue(SemanticsProperties.TraversalIndex, 1f)) // after the sheet
        close.performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(false, open)
        compose.onNodeWithText("مدينتك").assertDoesNotExist()
    }

    @Test
    fun a_row_that_is_only_read_is_heard_as_one() {
        compose.setContent { AppTheme { ListRow(title = "بريد الدخول", subtitle = "يراه المشرف العام وحده") } }

        compose.onNode(hasText("بريد الدخول") and hasText("يراه المشرف العام وحده")).assertExists()
    }

    private fun SemanticsNodeInteractionCollection.size() = fetchSemanticsNodes().size

    private companion object {
        const val NIGHTS = 7
    }
}
