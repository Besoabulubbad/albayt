package app.albayt.feature.mushaf

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.domain.Passage
import app.albayt.core.model.Ayah
import app.albayt.core.model.NotePlace
import app.albayt.core.ui.ScreenState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * «المزيد» on the real screen (design v10 Q3b; docs/specs/screens.md, "Notes"): a sheet titled with the selection's
 * place over one list, whose row «ملاحظة» says what it will do, or the first line of the note that is there; what
 * the sheet held before is no longer in it; and a selection with no place for a note has no «المزيد» at all.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class MoreSheetTest {

    @get:Rule
    val compose = createComposeRule()

    private val intents = mutableListOf<MushafIntent>()

    /** Page 50 holds one ayah, which is selected, and its words are read; «المزيد» is open over it. */
    private var state by mutableStateOf(
        MushafUiState(
            opening = 50,
            look = ReadingLook(),
            current = 50,
            fonts = inDigitalKhatt,
            pages = mapOf(50 to ScreenState.Content(samplePage(50))),
            selection = AyahSpan(sampleAyah(50), sampleAyah(50)),
            tapped = sampleAyah(50),
            passage = Passage(
                from = sampleAyah(50),
                to = sampleAyah(50),
                ayahs = listOf(Ayah(sampleAyah(50), 50, emptyList(), "")),
                names = mapOf(3 to SURAH),
            ),
            note = SelectionNote(NotePlace.of(sampleAyah(50)), SURAH),
            moreOpen = true,
        ),
    )

    @Test
    fun the_sheet_is_titled_with_the_ayah_and_its_row_says_what_it_will_do() {
        show()
        compose.onNodeWithText("آل عمران ٥٠").assert(isHeading())
        val row = compose.onNode(hasText("ملاحظة") and hasClickAction())
        row.assert(hasText("اكتب ملاحظة على هذه الآية"))
        row.assertHeightIsAtLeast(48.dp)
        // An open sheet hides the ayah bar.
        compose.onAllNodesWithText("استمع").assertCountEquals(0)

        row.performClick()
        assertEquals(MushafIntent.OpenNote, intents.last())
    }

    @Test
    fun what_the_bar_already_has_and_what_has_no_place_yet_are_not_in_the_sheet() {
        show()
        // The bar has them (Q3): they left the sheet. «ادرس» shows where «دراسة» is open, and a recitation is asked
        // for in «التنزيلات».
        listOf("علامة", "محفوظة", "شارك", "انسخ", "ادرس", "التلاوة على جهازك").forEach {
            compose.onAllNodesWithText(it).assertCountEquals(0)
        }
        compose.onAllNodes(hasText("نزّل تلاوة", substring = true)).assertCountEquals(0)
    }

    @Test
    fun one_ayah_can_be_studied_from_the_sheet_where_the_study_is_open_and_a_run_cannot() {
        state = state.copy(studyOpen = true)
        show()
        val row = compose.onNode(hasText("ادرس") and hasClickAction())
        row.assert(hasText("كلماتها وجذورها")).performClick()
        assertEquals(MushafIntent.Study, intents.last())
        state = state.copy(note = SelectionNote(NotePlace(3, 50, 54), SURAH))
        compose.waitForIdle()
        compose.onAllNodesWithText("ادرس").assertCountEquals(0)
    }

    @Test
    fun a_note_that_is_there_shows_its_first_line_on_one_line() {
        state = state.copy(note = state.note?.copy(firstLine = LONG))
        show()
        val row = compose.onNode(hasText("ملاحظة") and hasClickAction())
        // A screen reader hears the whole line; the eye sees as much of it as one line holds.
        row.assert(hasText(LONG))
        compose.onAllNodesWithText("اكتب ملاحظة على هذه الآية").assertCountEquals(0)
        val long = row.getBoundsInRoot()
        state = state.copy(note = state.note?.copy(firstLine = "قصيرة"))
        compose.waitForIdle()
        val short = compose.onNode(hasText("ملاحظة") and hasClickAction()).getBoundsInRoot()
        assertEquals(short.bottom - short.top, long.bottom - long.top, "a long first line makes its row no taller")
    }

    @Test
    fun ayahs_that_follow_each_other_are_named_as_a_run_and_the_row_speaks_of_them() {
        state = state.copy(note = SelectionNote(NotePlace(3, 50, 54), SURAH))
        show()
        compose.onNodeWithText("آل عمران ٥٠ إلى ٥٤").assert(isHeading())
        compose.onNode(hasText("ملاحظة") and hasClickAction()).assert(hasText("اكتب ملاحظة على هذه الآيات"))
    }

    @Test
    fun a_selection_with_no_place_for_a_note_has_no_more_on_its_bar() {
        // Ayahs of two surahs: a note is written on ayahs of one.
        state = state.copy(note = null, moreOpen = false)
        show()
        listOf("استمع", "انسخ", "شارك", "علامة").forEach { compose.onNodeWithText(it).assertExists() }
        compose.onAllNodesWithText("المزيد").assertCountEquals(0)

        // And the sheet does not show though it is asked for: there is nothing to put in it.
        state = state.copy(moreOpen = true)
        compose.waitForIdle()
        compose.onAllNodesWithText("ملاحظة").assertCountEquals(0)
        assertTrue(intents.none { it is MushafIntent.SheetAction }, "$intents")
    }

    private fun show() = compose.setContent { AppTheme { MushafScreen(state, { intents += it }) } }

    private fun isHeading() = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    private companion object {
        const val SURAH = "آل عمران"
        const val LONG = "هذه الآية أعود إليها كلما ضاق صدري ، " +
            "وأكتب هنا ما فهمته منها وما أريد أن أتذكره في كل مرة أقرؤها"
    }
}
