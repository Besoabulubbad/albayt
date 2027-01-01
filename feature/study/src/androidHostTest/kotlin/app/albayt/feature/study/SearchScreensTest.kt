package app.albayt.feature.study

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.model.AddedWord
import app.albayt.core.model.AyahKey
import app.albayt.core.model.SearchArea
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.StudyWord
import app.albayt.core.model.WordTie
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

/** The advanced search's pages read and pressed as a screen reader and a finger do (design v10 Q7a to Q7c, C2). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class SearchScreensTest {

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
    fun each_row_opens_its_own_choices_and_the_foot_says_how_many_ayahs_there_are() {
        show { ConditionsScreen(conditions, { sent += it }) }
        press("صلتها بالأولى")
        press("أين")
        press("موضعها في الآية")
        press("دون كلمة")
        press("أزلها")
        press("كلمة أخرى")
        press("البحث البسيط")
        press("اعرض ٢٦ آية")
        assertEquals(
            listOf<Any>(
                ConditionsIntent.Sheet(ConditionSheet.Tie(0)),
                ConditionsIntent.Sheet(ConditionSheet.Area),
                ConditionsIntent.Sheet(ConditionSheet.Standing),
                ConditionsIntent.Sheet(ConditionSheet.Without),
                ConditionsIntent.RemoveWord(0),
                ConditionsIntent.AddWord,
                ConditionsIntent.Simple,
                ConditionsIntent.Show,
            ),
            sent,
        )
    }

    @Test
    fun another_word_is_typed_at_once_and_each_field_is_heard_by_its_own_name() {
        show {
            var state by remember { mutableStateOf(ConditionsUiState()) }
            ConditionsScreen(state, {
                if (it == ConditionsIntent.AddWord) {
                    val added = state.search.added + AddedWord(SoughtWord(""))
                    state = state.copy(search = state.search.copy(added = added))
                }
            })
        }
        press("كلمة أخرى")
        compose.onNode(hasSetTextAction() and hasContentDescription("ومعها")).assertIsFocused()
        press("كلمة أخرى")
        compose.onNode(hasSetTextAction() and hasContentDescription("ومعها ٢")).assertIsFocused()
        compose.onNode(hasSetTextAction() and hasContentDescription("الكلمة")).assertExists()
    }

    @Test
    fun under_a_sheet_the_page_s_field_is_not_written_on() {
        var state by mutableStateOf(conditions)
        show { ConditionsScreen(state, {}, reducedMotion = true, writes = true) }
        fun field(name: String) = compose.onNode(hasSetTextAction() and hasContentDescription(name))
        field("الكلمة").assertIsFocused()
        state = conditions.copy(sheet = ConditionSheet.Ayahs, ayahs = TypedAyahs())
        compose.waitForIdle()
        field("من").assertIsFocused()
        state = conditions
        compose.waitForIdle()
        field("الكلمة").performClick().assertIsFocused()
        state = conditions.copy(sheet = ConditionSheet.Ways(WordAt.First))
        compose.waitForIdle()
        field("الكلمة").assertIsNotFocused()
        state = conditions.copy(sheet = ConditionSheet.Without)
        compose.waitForIdle()
        field("دون كلمة").assertIsFocused()
    }

    @Test
    fun with_no_word_there_is_nothing_to_show() {
        show { ConditionsScreen(ConditionsUiState(), { sent += it }) }
        compose.onNodeWithText("اكتب كلمة أولًا").assertIsNotEnabled()
    }

    @Test
    fun the_ways_of_a_word_say_which_is_chosen_and_a_writing_of_the_mushaf_is_taken_by_a_press() {
        val sheet = ConditionSheet.Ways(WordAt.First)
        show { ConditionsScreen(conditions.copy(sheet = sheet), { sent += it }, reducedMotion = true) }
        compose.onNode(hasText("صَلَوٰة ، مع كل ما يتصل بها")).assertIsSelected()
        press("الصلوة ٥٨")
        compose.onNode(hasText("ص\u00A0ل\u00A0و ، بكل صيغه")).performClick()
        assertEquals(
            listOf<Any>(
                ConditionsIntent.TakeDrawn(WordAt.First, "الصلوة"),
                ConditionsIntent.Take(WordAt.First, WordWay.Root),
            ),
            sent,
        )
    }

    @Test
    fun the_tie_and_the_surahs_are_chosen_in_their_sheets() {
        show {
            ConditionsScreen(conditions.copy(sheet = ConditionSheet.Tie(0)), { sent += it }, reducedMotion = true)
        }
        press("قريبة منها ، حتى خمس كلمات")
        assertEquals(listOf<Any>(ConditionsIntent.Tie(0, WordTie.Near)), sent)
    }

    @Test
    fun a_chosen_surah_says_it_is_chosen() {
        val search = conditions.search.copy(area = SearchArea.Surahs(setOf(2)))
        val state = conditions.copy(search = search, sheet = ConditionSheet.Surahs)
        show { ConditionsScreen(state, { sent += it }, reducedMotion = true) }
        compose.onNodeWithText("البقرة").assertIsSelected()
        press("آل عمران")
        compose.onNodeWithText("تمّ").assertIsDisplayed()
        press("تمّ")
        assertEquals(listOf<Any>(ConditionsIntent.TurnSurah(3), ConditionsIntent.Sheet(null)), sent)
    }

    @Test
    fun the_result_opens_its_ayahs_its_conditions_its_looks_and_what_is_kept_of_it() {
        show { FoundScreen(found, { sent += it }) }
        press("حسب الصيغة")
        press("احفظ في دراسة")
        press("موضعًا موضعًا")
        compose.onNodeWithContentDescription("شروط البحث").performClick()
        compose.onNode(hasContentDescription("الفاتحة ٥", substring = true)).performClick()
        assertTrue(
            sent.containsAll(
                listOf(
                    FoundIntent.Look(FoundLook.ByForm),
                    FoundIntent.Keep(asking = true),
                    FoundIntent.Walk,
                    FoundIntent.Conditions,
                    FoundIntent.OpenAyah(AyahKey(1, 5)),
                ),
            ),
        )
    }

    @Test
    fun a_heading_opens_and_closes_and_a_nearer_search_is_one_press_away() {
        show { FoundScreen(byForm, { sent += it }) }
        compose.onNode(hasText("مُصَلِّين")).performClick()
        val form = PartName.Form(listOf(StudyWord.Form("مُصَلِّين", "صلو")))
        assertTrue(FoundIntent.Turn(form) in sent)
    }

    @Test
    fun with_nothing_found_the_nearest_searches_are_offered() {
        show { FoundScreen(none, { sent += it }) }
        compose.onNode(hasText("من غير كلمة الزكاة")).performClick()
        assertEquals(listOf<Any>(FoundIntent.Take(none.looser[1])), sent)
    }

    @Test
    fun every_written_word_of_a_form_opens_its_own_places() {
        show { WordStudyScreen(drawn, { sent += it }) }
        compose.onNodeWithText("كُتبت هذه الصيغة في المصحف على ثلاث صور. الحروف كما رُسمت ، بلا تشكيل.").assertExists()
        press("صلوت ٤")
        press("المواضع")
        val word = requireNotNull(drawn.word.dataOrNull).shapes[1].wholes[1].word
        assertEquals(listOf<Any>(WordStudyIntent.OpenWord(word), WordStudyIntent.Show(WordPart.Places)), sent)
    }
}
