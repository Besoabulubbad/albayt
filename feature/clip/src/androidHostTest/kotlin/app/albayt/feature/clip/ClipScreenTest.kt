package app.albayt.feature.clip

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.clip.ClipChoice
import app.albayt.core.model.ClipDesign
import app.albayt.core.model.ClipFollow
import app.albayt.core.model.ClipShape
import app.albayt.core.model.MadeClip
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The page of a clip read and pressed as a screen reader and a finger do (design v10 V2 to V6). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class ClipScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val sent = mutableListOf<ClipIntent>()
    private val film = Film(MadeClip("albayt-1-6-6.mp4", 1_900_000))

    private fun show(state: ClipUiState = clip()) {
        compose.setContent { AppTheme { ClipScreen(state, { sent += it }, { 0 }, reducedMotion = true) } }
        // The picture is set off the main thread, as on a phone.
        compose.waitUntil(WAIT) {
            compose.waitForIdle()
            state.settled == null || compose.onAllNodesWithContentDescription("المقطع ،", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        sent.clear()
    }

    private fun press(text: String) = compose.onNodeWithText(text).performClick()

    @Test
    fun it_says_which_ayah_and_how_long_and_each_choice_opens_its_own() {
        show()
        compose.onNodeWithText("الفاتحة ٦ ، ٦ ثوانٍ").assertExists()
        compose.onNodeWithText("الآيات").performScrollTo().performClick()
        compose.onNodeWithText("المقاس").performScrollTo().performClick()
        compose.onNodeWithText("تتبّع الصوت").performScrollTo().performClick()
        assertEquals(
            listOf<ClipIntent>(
                ClipIntent.Open(ClipSheet.Ayahs),
                ClipIntent.Open(ClipSheet.Shape),
                ClipIntent.Open(ClipSheet.Follow),
            ),
            sent,
        )
    }

    @Test
    fun a_design_is_chosen_by_its_name() {
        show(clip().copy(choice = ClipChoice(ClipDesign.Paper)))
        compose.onNodeWithText("ورق").assertIsSelected()
        compose.onNodeWithText("الباب").performScrollTo().performClick()
        assertEquals(listOf<ClipIntent>(ClipIntent.Design(ClipDesign.Door)), sent)
    }

    @Test
    fun the_house_s_name_is_turned_on_and_off() {
        show(clip().copy(choice = ClipChoice(named = false)))
        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "متوقف"))
            .performScrollTo().performClick()
        assertEquals(listOf<ClipIntent>(ClipIntent.Named(true)), sent)
    }

    @Test
    fun the_picture_is_one_button_that_says_what_it_holds() {
        show()
        compose.onNodeWithContentDescription("المقطع ، الفاتحة ٦", substring = true).performClick()
        assertEquals(listOf<ClipIntent>(ClipIntent.PressPicture), sent)
    }

    @Test
    fun the_button_hands_over_the_clip_s_own_pictures() {
        show(clip().copy(choice = ClipChoice(ClipDesign.Light, ClipShape.Square)))
        compose.onNodeWithText("اصنع المقطع").assertIsEnabled().performClick()
        val frames = assertIs<ClipIntent.Make>(sent.single()).pictures()
        assertEquals(1080 to 1080, frames.width to frames.height)
        assertEquals(clip().lengthMs, frames.lengthMs)
    }

    @Test
    fun what_is_too_long_cannot_be_made_and_says_so() {
        show(clip(ClipSamples.content(5, 7, lengthMs = 196_000)))
        compose.onNodeWithText("حتى ثلاث دقائق في المقطع. اختر آيات أقل.").assertExists()
        compose.onNodeWithText("اصنع المقطع").assertIsNotEnabled()
    }

    @Test
    fun the_ayahs_go_by_steps_inside_the_surah() {
        show(clip(ClipSamples.content(6, 6)).copy(sheet = ClipSheet.Ayahs))
        // «من» may go back and not on; «إلى» on and not back: a run holds one ayah at least.
        compose.onNodeWithContentDescription("الآية السابقة").performClick()
        compose.onNodeWithContentDescription("الآية التالية").performClick()
        assertEquals(listOf<ClipIntent>(ClipIntent.Run(5, 6), ClipIntent.Run(6, 7)), sent)
    }

    @Test
    fun the_shape_and_the_following_are_chosen_from_their_sheets() {
        show(clip().copy(sheet = ClipSheet.Shape))
        press("مربع ١:١")
        assertEquals(listOf<ClipIntent>(ClipIntent.Shape(ClipShape.Square)), sent)
    }

    @Test
    fun the_following_is_by_word_or_by_ayah() {
        show(clip().copy(sheet = ClipSheet.Follow))
        press("آية آية")
        assertEquals(listOf<ClipIntent>(ClipIntent.Follow(ClipFollow.Ayahs)), sent)
    }

    @Test
    fun the_recitation_says_its_size_before_it_is_brought() {
        show(clip().copy(sheet = ClipSheet.Fetch(1_900_000)))
        compose.onNodeWithText("هذه الآية نحو ١٫٨ م.ب.", substring = true).assertExists()
        press("نزّل")
        press("ليس الآن")
        assertEquals(listOf<ClipIntent>(ClipIntent.Fetch, ClipIntent.CloseSheet), sent)
    }

    @Test
    fun with_no_connection_it_says_what_is_needed_and_is_tried_again() {
        show(clip().copy(sheet = ClipSheet.Fetch(1_900_000, problem = Problem.of(Cause.Offline))))
        compose.onNodeWithText("تحتاج تلاوة هذه الآية اتصالًا مرة واحدة.").assertExists()
        press("أعد المحاولة")
        assertEquals(listOf<ClipIntent>(ClipIntent.Fetch), sent)
    }

    @Test
    fun on_mobile_data_it_asks_for_this_part_alone() {
        show(clip().copy(sheet = ClipSheet.Network(1_900_000)))
        press("نزّل الآن")
        press("على Wi-Fi فقط")
        assertEquals(listOf<ClipIntent>(ClipIntent.FetchAnyway, ClipIntent.CloseSheet), sent)
    }

    @Test
    fun while_it_is_made_there_is_one_way_out_and_nothing_to_choose() {
        show(clip().copy(making = Making(percent = 42)))
        compose.onNodeWithText("٤٢٪ ، أبقِ البيت مفتوحًا حتى ينتهي.").assertExists()
        compose.onAllNodesWithText("المقاس").assertCountEquals(0)
        press("أوقف")
        assertEquals(listOf<ClipIntent>(ClipIntent.Stop), sent)
    }

    @Test
    fun what_was_not_made_says_why_and_is_tried_again() {
        show(clip().copy(making = Making(problem = Problem.of(Cause.Unexpected))))
        compose.onNodeWithText("تعذّر صنع المقطع.").assertExists()
        press("أعد المحاولة")
        assertIs<ClipIntent.Make>(sent.single())
    }

    @Test
    fun a_clip_that_is_ready_is_sent_or_saved() {
        show(clip().copy(film = film))
        compose.onNodeWithText("المقطع جاهز").assertExists()
        compose.onNodeWithText("شارك").performScrollTo().performClick()
        compose.onNodeWithText("احفظ في هاتفك").performScrollTo().performClick()
        assertEquals(listOf<ClipIntent>(ClipIntent.Share, ClipIntent.Save), sent)
    }

    @Test
    fun what_is_saved_says_where_and_is_not_saved_twice() {
        show(clip().copy(film = film.copy(said = Saved.Done)))
        compose.onNodeWithText("حُفظ في مقاطع هاتفك.").assertExists()
        compose.onNodeWithText("احفظ في هاتفك").assertIsNotEnabled()
    }

    @Test
    fun a_phone_that_cannot_save_it_offers_only_to_send_it() {
        show(clip().copy(film = film, saves = false))
        compose.onAllNodesWithText("احفظ في هاتفك").assertCountEquals(0)
        compose.onNode(hasText("شارك")).assertExists()
    }

    private companion object {
        const val WAIT = 10_000L
    }
}
