package app.albayt.feature.study

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.model.AyahKey
import app.albayt.core.model.StudyWord
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.StudyPicked
import app.albayt.core.ui.dataOrNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The pages of «دراسة» read and pressed as a screen reader and a finger do (design v10 Q8, C1, C1b, C5). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class StudyScreensTest {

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
    fun an_ayah_s_words_say_their_root_and_its_places_and_one_with_no_root_says_so() {
        show { AyahStudyScreen(ayah, { sent += it }) }
        compose.onNode(hasContentDescription("الجذر ع\u00A0ب\u00A0د ، ٢٧٥ موضعًا", substring = true)).performClick()
        assertEquals(listOf<Any>(AyahStudyIntent.OpenWord(StudyWord.Form("عَبَدَ", "عبد"))), sent)
        assertEquals(
            2,
            compose.onAllNodes(hasContentDescription("بلا جذر", substring = true)).fetchSemanticsNodes().size,
        )
        compose.onNodeWithText("من اللغة").assertExists()
    }

    @Test
    fun the_arrows_and_the_foot_ask_for_what_they_say() {
        show { AyahStudyScreen(ayah, { sent += it }) }
        compose.onNodeWithContentDescription("الآية السابقة").performClick()
        compose.onNodeWithContentDescription("الآية التالية").performClick()
        press("ملاحظة")
        press("علامة")
        press("إلى دراسة")
        assertEquals(
            listOf<Any>(
                AyahStudyIntent.Turn(AyahKey(1, 4)),
                AyahStudyIntent.Turn(AyahKey(1, 6)),
                AyahStudyIntent.OpenNote,
                AyahStudyIntent.Bookmark,
                AyahStudyIntent.ToStudy,
            ),
            sent,
        )
    }

    @Test
    fun the_sheet_of_the_studies_puts_it_in_one_and_makes_another() {
        show { AyahStudyScreen(ayah.copy(pick = pick), { sent += it }, reducedMotion = true) }
        press("الدعاء في القرآن")
        press("دراسة جديدة")
        assertEquals(
            listOf<Any>(
                AyahStudyIntent.Picked(StudyPicked.In("c2")),
                AyahStudyIntent.Picked(StudyPicked.Naming(asking = true)),
            ),
            sent,
        )
    }

    @Test
    fun a_word_s_page_counts_its_places_and_its_ayahs_open_the_mushaf() {
        show { WordStudyScreen(word, { sent += it }) }
        compose.onNodeWithText("٨٣ موضعًا في ٨٣ آية").assertExists()
        press("الجذر كله ٩٩")
        press("موضعًا موضعًا")
        press("إلى دراسة")
        assertTrue(
            sent.containsAll(
                listOf(WordStudyIntent.Part(wholeRoot = true), WordStudyIntent.Walk, WordStudyIntent.ToStudy),
            ),
        )
        sent.clear()
        compose.onNode(hasContentDescription("الفاتحة ٢", substring = true)).performClick()
        assertTrue(WordStudyIntent.OpenAyah(AyahKey(1, 2)) in sent)
    }

    @Test
    fun the_root_s_forms_each_open_their_own_page() {
        show { WordStudyScreen(word.copy(wholeRoot = true), { sent += it }) }
        compose.onNode(hasText("بلا صيغة")).assertHasClickAction()
        compose.onNode(hasText("صَلَّىٰ")).performClick()
        assertTrue(WordStudyIntent.OpenForm(StudyWord.Form("صَلَّىٰ", "صلو")) in sent)
    }

    @Test
    fun a_walk_goes_on_by_its_button_and_by_a_finger_that_moves_right() {
        show { WalkScreen(walk, { sent += it }) }
        compose.onNode(hasText("الموضع ١٢ من ٨٣", substring = true)).assertExists()
        press("التالي")
        press("السابق")
        compose.onNode(hasContentDescription("الفاتحة ٥", substring = true)).performTouchInput { swipeRight() }
        assertEquals(listOf<Any>(WalkIntent.Later, WalkIntent.Earlier, WalkIntent.Later), sent)
        compose.onNodeWithText("الصلاة والصبر ، الدعاء في القرآن").assertExists()
    }

    @Test
    fun the_last_place_says_so_and_goes_no_further() {
        val last = requireNotNull(walk.place.dataOrNull).copy(number = walk.places)
        show { WalkScreen(walk.copy(place = ScreenState.Content(last)), { sent += it }) }
        compose.onNodeWithText("بلغت آخر المواضع.").assertExists()
        compose.onNodeWithText("التالي").assertIsNotEnabled()
        compose.onAllNodesWithText("السابق").assertCountEquals(1)
    }
}
