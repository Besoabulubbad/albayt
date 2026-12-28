package app.albayt.feature.quran

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.domain.SearchAnswer
import app.albayt.core.domain.TypedPlace
import app.albayt.core.model.AyahKey
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/**
 * The rows of the search before typing and of a typed place (design v10 Q6c, Q6b), tapped as a person taps them:
 * each does its one thing, its × is a target of its own, and a row answers from one side of the screen to the other.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class SearchRowsTest {

    @get:Rule
    val compose = createComposeRule()

    private val sent = mutableListOf<SearchIntent>()

    private fun show(state: SearchUiState) {
        compose.setContent { AppTheme { SearchScreen(state, { sent += it }) } }
        compose.waitForIdle()
        sent.clear()
    }

    @Test
    fun a_recent_search_is_searched_again_removed_alone_or_cleared_with_the_rest() {
        show(SearchUiState(recent = listOf(PATIENCE, SERVANTS)))
        compose.onNodeWithText(SERVANTS).performClick()
        compose.onNodeWithContentDescription("امسح $PATIENCE").performClick()
        compose.onNodeWithText("امسح").performClick()
        assertEquals(
            listOf(SearchIntent.Pick(SERVANTS), SearchIntent.Forget(PATIENCE), SearchIntent.ForgetRecent),
            sent,
        )
    }

    @Test
    fun the_remove_button_and_the_clear_button_are_whole_targets_that_do_not_meet() {
        show(SearchUiState(recent = listOf(PATIENCE, SERVANTS)))
        val clear = compose.onNode(hasText("امسح") and clickable)
        val remove = compose.onNodeWithContentDescription("امسح $PATIENCE")
        listOf(clear, remove).forEach { it.assertWidthIsAtLeast(TARGET).assertHeightIsAtLeast(TARGET) }
        val above = clear.getUnclippedBoundsInRoot()
        val under = remove.getUnclippedBoundsInRoot()
        assert(above.bottom <= under.top) { "«امسح» ends at ${above.bottom}, the first × starts at ${under.top}" }
    }

    @Test
    fun a_row_answers_at_the_very_sides_of_the_screen() {
        show(SearchUiState(recent = listOf(PATIENCE)))
        val row = compose.onNodeWithText(PATIENCE).getUnclippedBoundsInRoot()
        val middle = (row.top + row.bottom) / 2
        val width = compose.onRoot().getUnclippedBoundsInRoot().right
        assertEquals(0.dp, row.left, "the row starts at the screen's side")
        assertEquals(width, row.right, "and ends at the other")
        // Right to left: the row's start, with its clock, is at the right.
        compose.onRoot().performTouchInput { click(Offset((width - EDGE).toPx(), middle.toPx())) }
        assertEquals(listOf<SearchIntent>(SearchIntent.Pick(PATIENCE)), sent)
    }

    @Test
    fun the_row_of_a_typed_place_opens_it_and_says_where_it_is() {
        val answer = SearchAnswer(place = TypedPlace.Verse(AyahKey(55, 52)), placeSurah = "الرحمن")
        show(SearchUiState(query = "الرحمن ٥٢", answer = answer, placeFacts = PlaceFacts(ayahs = 78)))
        compose.onNodeWithText("الآية ٥٢ من ٧٨").assertExists()
        compose.onNodeWithText("اكتب سورة وآية لتفتحها مباشرة.").assertExists()
        compose.onNodeWithText("افتح الرحمن ٥٢").performClick()
        assertEquals(listOf<SearchIntent>(SearchIntent.OpenPlace), sent)
    }

    private companion object {
        const val PATIENCE = "الصبر والصلاة"
        const val SERVANTS = "عباد الرحمن"
        val TARGET = 48.dp
        val EDGE = 3.dp
        val clickable = SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)
    }
}
