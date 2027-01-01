package app.albayt.feature.study

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.domain.ComparedSide
import app.albayt.core.model.AyahKey
import app.albayt.core.model.StudyWord
import app.albayt.core.model.WordRange
import app.albayt.core.model.WordSide
import app.albayt.core.model.WordWay
import app.albayt.core.ui.dataOrNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Words together, read and pressed as a screen reader and a finger do (design v10 C3, Q8b, Q1c, Q7e). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h1400dp-xxhdpi")
class TogetherScreensTest {

    @get:Rule
    val compose = createComposeRule()

    private val sent = mutableListOf<Any>()

    private fun show(page: @Composable () -> Unit) {
        compose.setContent { AppTheme { page() } }
        compose.waitForIdle()
        sent.clear()
    }

    private fun press(text: String) = compose.onNodeWithText(text).performClick()

    @Test
    fun each_list_of_neighbours_shows_three_and_leads_to_the_rest_where_there_is_more() {
        show { WordStudyScreen(near, { sent += it }) }
        // Four before it and four after, and two with it: those are all there are.
        assertEquals(2, compose.onAllNodesWithText("الكل").fetchSemanticsNodes().size)
        compose.onNodeWithText("أول الآية").assertDoesNotExist()
        compose.onAllNodesWithText("الكل")[0].performClick()
        compose.onNode(hasText("عَلَىٰ")).performClick()
        val row = requireNotNull(near.word.dataOrNull?.neighbours).before[1]
        assertEquals(
            listOf<Any>(WordStudyIntent.OpenSide(WordSide.Before), WordStudyIntent.OpenWord(row.word)),
            sent,
        )
    }

    @Test
    fun the_whole_list_has_the_start_of_the_ayah_among_its_rows() {
        show { BesideScreen(all, { sent += it }) }
        compose.onNodeWithText("قبلها مباشرة").assertExists()
        press("أول الآية")
        assertEquals(listOf<Any>(BesideIntent.Open(requireNotNull(all.rows.dataOrNull).last().word)), sent)
    }

    @Test
    fun an_ayah_turns_to_the_ayahs_like_it_and_each_opens_its_own_page() {
        show { AyahStudyScreen(alike, { sent += it }) }
        compose.onNodeWithText("٣ آيات تشاركها أربع كلمات متتابعة أو أكثر").assertExists()
        sent.clear()
        press("الكلمات")
        compose.onNode(hasContentDescription("الفاتحة ٧", substring = true)).performClick()
        assertEquals(
            listOf<Any>(AyahStudyIntent.Part(AyahPart.Words), AyahStudyIntent.OpenAlike(AyahKey(1, 7))),
            sent,
        )
    }

    @Test
    fun a_run_that_ayahs_share_says_how_long_it_is_and_where_and_opens_its_places() {
        show { AlikeScreen(runs, { sent += it }) }
        sent.clear()
        compose.onNode(hasContentDescription("في ٦ آيات", substring = true)).performClick()
        assertEquals(listOf<Any>(AlikeIntent.Open(StudyWord.Run(WordRange(AyahKey(1, 5), 1, 4)))), sent)
    }

    @Test
    fun two_words_are_typed_each_in_its_field_and_read_row_by_row() {
        show { CompareScreen(CompareUiState(), { sent += it }) }
        compose.onNodeWithText("اكتب كلمتين لتقارن بينهما.").assertExists()
        fun field(name: String) = compose.onNode(hasSetTextAction() and hasContentDescription(name))
        field("الكلمة الأولى").performTextInput("نور")
        field("الكلمة الثانية").performTextInput("هدى")
        assertEquals(listOf<Any>(CompareIntent.TypeFirst("نور"), CompareIntent.TypeSecond("هدى")), sent)
    }

    @Test
    fun the_table_opens_a_word_and_the_control_opens_a_list() {
        show { CompareScreen(compared, { sent += it }) }
        compose.onNode(hasContentDescription("المواضع ، صَلَوٰة ٨٣ ، زَكَوٰة ٣٢")).assertExists()
        sent.clear()
        press("زَكَوٰة")
        press("الثانية وحدها ٦")
        press("بأي صورة")
        press("احفظ في دراسة")
        assertEquals(
            listOf<Any>(
                CompareIntent.OpenSecond,
                CompareIntent.Show(ComparedSide.Second),
                CompareIntent.Choose(open = true),
                CompareIntent.InList(FoundIntent.Keep(asking = true)),
            ),
            sent,
        )
    }

    @Test
    fun the_sheet_of_ways_is_for_both_words() {
        show { CompareScreen(compared.copy(choosing = true), { sent += it }, reducedMotion = true) }
        press("الجذر كله")
        assertTrue(CompareIntent.Take(WordWay.Root) in sent)
    }
}
