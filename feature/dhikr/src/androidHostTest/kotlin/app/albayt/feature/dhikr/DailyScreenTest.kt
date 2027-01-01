package app.albayt.feature.dhikr

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.domain.DailyRules
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

/**
 * «تلاوة اليوم» and «أوقات التلاوة» (ADR 0062; docs/specs/screens/daily-reading.md; the board's T0 to T7), read and
 * pressed as a screen reader and a finger do: the first opening, the day, «أتممت الحزب», the times' page with its
 * note, a recitation's sheet, and the sheet that asks for the leave.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class DailyScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val sent = mutableListOf<DailyIntent>()
    private var state by mutableStateOf(dailyState(day(read = 3, ticked = 1)))
    private var leaves by mutableStateOf(DailyLeaves())

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    private fun show() {
        compose.setContent { AppTheme { DailyScreen(state, { sent += it }, leaves = leaves, still = true) } }
        compose.waitForIdle()
    }

    private fun says(word: String) = compose.onAllNodes(hasText(word, substring = true)).fetchSemanticsNodes().size

    @Test
    fun the_first_opening_says_what_the_reading_is_and_begin_is_its_one_filled_button() {
        state = dailyState(day(begun = false))
        leaves = DailyLeaves(notifications = false)
        show()
        compose.onNodeWithText("ثلاث تلاوات في اليوم ، حزب في كل تلاوة ، من حيث وقفت.").assertExists()
        compose.onNodeWithText("نوصي بتلاوتين في اليوم على الأقل: حزبان جزء ، وجزء كل يوم ختمة كل شهر.").assertExists()
        compose.onNodeWithText("تغيّر كل هذا متى شئت من أوقات التلاوة.").assertExists()
        compose.onNode(hasText("الفجر") and hasText("٦:١٠ ص ، مع أول الضوء")).assertExists()
        compose.onNode(hasText("الصباح") and hasText("٧:٥٦ ص ، بعد الشروق بقليل")).assertExists()
        compose.onNode(hasText("المساء") and hasText("٥:٥٠ م ، مع الغروب")).assertExists()
        compose.onNode(hasText("عمّان") and hasText("الأوقات من شمسها ، وتتبعها يومًا بيوم")).assertExists()
        assertEquals(0, says("الحزب"), "no hizb and no count before the beginning")
        assertEquals(0, compose.onAllNodes(hasContentDescription("أوقات التلاوة")).fetchSemanticsNodes().size)

        compose.onNode(hasText("ابدأ") and button).performClick()
        assertEquals(listOf<DailyIntent>(DailyIntent.Begin(mayNotify = false)), sent)
    }

    @Test
    fun on_the_first_opening_a_rows_chip_changes_how_it_calls_and_the_row_opens_its_sheet() {
        state = dailyState(day(begun = false))
        show()
        compose.onNode(hasContentDescription("تذكير الفجر: إشعار") and button).performClick()
        compose.onNode(hasText("المساء") and hasText("٥:٥٠ م ، مع الغروب")).performClick()
        compose.onNode(hasText("عمّان") and button).performScrollTo().performClick()
        assertEquals(
            listOf<DailyIntent>(
                DailyIntent.NextCall(DailyRules.DAWN, alarms = true, mayNotify = true),
                DailyIntent.OpenTime(DailyRules.EVENING),
                DailyIntent.OpenCity,
            ),
            sent,
        )
    }

    @Test
    fun with_no_city_the_first_opening_offers_to_choose_one_and_says_the_times_until_then() {
        state = dailyState(day(begun = false, city = false))
        show()
        compose.onNode(hasText("اختر مدينتك") and hasText("حتى ذلك: ٥:٠٠ ص ، ٧:٠٠ ص ، ٦:٠٠ م")).assertExists()
        compose.onNode(hasText("الصباح") and hasText("٧:٠٠ ص ، بعد الشروق بقليل")).assertExists()
    }

    @Test
    fun the_day_says_the_hizb_how_far_and_where_and_its_button_goes_on_from_there() {
        show()
        compose.onNode(hasText("الحزب ٣") and hasText("٣ من ١٠ صفحات")).assertExists()
        compose.onNodeWithText("البقرة ، من الصفحة ٢٢ إلى ٣١").assertExists()
        compose.onNode(hasText("تابع من الصفحة ٢٥") and button).performClick()
        compose.onNodeWithContentDescription("أوقات التلاوة").performClick()
        assertEquals(listOf<DailyIntent>(DailyIntent.Read, DailyIntent.OpenTimes), sent)
    }

    @Test
    fun a_hizb_that_is_not_opened_says_how_many_pages_it_has_and_its_button_begins_it() {
        state = dailyState(day(read = 0))
        show()
        compose.onNode(hasText("الحزب ٣") and hasText("١٠ صفحات")).assertExists()
        compose.onNode(hasText("ابدأ الحزب ٣") and button).assertExists()
    }

    @Test
    fun todays_rows_say_what_was_read_and_how_each_calls_and_nothing_marks_one_that_was_not_read() {
        state = dailyState(day(read = 3, ticked = 1, alarm = true, quietMorning = true))
        show()
        compose.onNodeWithText("تلاوات اليوم").assertExists()
        // The dawn's was read: the tick, and the hizb that was read in it.
        compose.onNode(hasText("الفجر") and hasText("٦:١٠ ص") and hasText("الحزب ٢")).assertExists()
        compose.onNode(hasText("المساء") and hasText("٥:٥٠ م")).performScrollTo().performClick()
        assertEquals(listOf<DailyIntent>(DailyIntent.OpenTime(DailyRules.EVENING)), sent)
        listOf("لم تُقرأ", "فاتتك تلاوة", "متأخر").forEach { assertEquals(0, says(it), it) }
    }

    @Test
    fun a_recitation_that_is_off_is_not_among_todays_and_one_the_person_added_is_named_by_its_time() {
        state = dailyState(day(read = 3, more = 3))
        show()
        assertEquals(1, says("تلاوة ٩:٠٠ م"))
        assertEquals(0, says("تلاوة ٩:٤٥ م"), "the second is off")
        assertEquals(1, says("تلاوة ١٠:٣٠ م"))
        assertEquals(0, says("متوقفة"))
    }

    @Test
    fun where_the_phone_does_not_notify_a_row_that_would_call_says_so() {
        state = dailyState(day(read = 3, quietMorning = true))
        leaves = DailyLeaves(notifications = false)
        show()
        assertEquals(2, says("بلا إذن الإشعارات"), "the dawn's and the evening's; the morning's does not call")
    }

    @Test
    fun the_khatma_says_the_hizb_of_the_sixty_and_counts_no_days() {
        show()
        compose.onNodeWithText("الحزب ٣ من ٦٠").assertExists()
        compose.onNodeWithText("لا نعدّ الأيام التي فاتتك.").assertExists()
        assertEquals(0, says("نوصي"), "the recommendation is the first opening's alone")
    }

    @Test
    fun a_finished_hizb_is_said_with_what_comes_next_and_the_way_to_read_on_now() {
        state = dailyState(day(read = 0, ticked = 2, hizb = fourth), finished = third)
        show()
        compose.onNodeWithText("أتممت الحزب ٣").assertExists()
        compose.onNode(hasText("الحزب ٣") and hasText("١٠ من ١٠ صفحات")).assertExists()
        compose.onNodeWithText("البقرة ١٤٢ إلى ٢٠٢").assertExists()
        // The two rows say and open nothing: they are words.
        listOf("التلاوة القادمة", "المساء ، ٥:٥٠ م", "الحزب ٤", "من الصفحة ٣٢ ، مع التلاوة القادمة").forEach {
            compose.onNodeWithText(it).assertExists()
        }
        compose.onNode(hasText("اقرأ من الحزب ٤ الآن") and button).performScrollTo().performClick()
        assertEquals(listOf<DailyIntent>(DailyIntent.Read), sent)
    }

    @Test
    fun after_the_days_last_what_comes_next_is_tomorrows_first() {
        state = dailyState(day(read = 0, ticked = 3, hizb = fourth), finished = third, at = dailyAt(19))
        show()
        compose.onNodeWithText("الفجر ، غدًا ٦:١٠ ص").assertExists()
    }

    @Test
    fun the_sheet_before_the_phones_question_says_what_the_leave_is_for_and_has_two_answers() {
        state = dailyState(day(read = 0), asking = true)
        show()
        compose.onNodeWithText("نذكّرك بتلاوتك").assertExists()
        compose.onNodeWithText("نحتاج إذن الإشعارات لنذكّرك في أوقات تلاوتك.").assertExists()
        compose.onNode(hasText("اسمح") and button).performClick()
        compose.onNode(hasText("ليس الآن") and button).performClick()
        assertEquals(listOf<DailyIntent>(DailyIntent.Leave.Allow, DailyIntent.Leave.NotNow), sent)
    }

    @Test
    fun another_hizb_is_chosen_from_a_list_that_opens_at_the_one_in_hand_and_asks_once() {
        state = dailyState(day(read = 3)).copy(hizbs = hizbs)
        compose.setContent { AppTheme { DailyHizbsScreen(state, { sent += it }, still = true) } }
        // The third hizb is in hand: the list begins at its juz, the second.
        compose.onNodeWithText("الجزء ٢").assertIsDisplayed()
        assertEquals(0, compose.onAllNodes(hasText("الجزء ١")).fetchSemanticsNodes().size)
        // It is in the list as the others are, and the only one that says so.
        compose.onNode(hasText("أنت هنا") and button).assert(hasText("البقرة ، الآية ١٤٢"))
        compose.onNode(hasText("آل عمران ، الآية ٩٣") and button).performClick()
        assertEquals(listOf<DailyIntent>(DailyIntent.Hizb.Ask(7)), sent)

        sent.clear()
        state = state.copy(startFrom = hizbs[6])
        compose.onNodeWithText("تبدأ من الحزب ٧؟").assertExists()
        compose.onNodeWithText("من آل عمران ، الصفحة ٦٢. موضعك الآن الحزب ٣ ، الصفحة ٢٥.").assertExists()
        compose.onNode(hasText("ابدأ من هنا") and button).performClick()
        compose.onNode(hasText("ليس الآن") and button).performClick()
        assertEquals(listOf<DailyIntent>(DailyIntent.Hizb.Start, DailyIntent.CloseSheet), sent)
    }

    @Test
    fun the_list_of_hizbs_says_that_the_mushaf_cannot_be_read() {
        state = DailyUiState(loading = false, failed = true)
        compose.setContent { AppTheme { DailyHizbsScreen(state, { sent += it }, still = true) } }
        compose.onNodeWithText("تعذّرت قراءة أحزاب المصحف").assertExists()
        compose.onNode(hasText("أعد المحاولة") and button).performClick()
        assertEquals(listOf<DailyIntent>(DailyIntent.Retry), sent)
    }

    @Test
    fun a_mushaf_that_cannot_be_read_is_said_with_a_way_to_try_again_on_both_pages() {
        state = DailyUiState(loading = false, failed = true)
        show()
        compose.onNodeWithText("تعذّرت قراءة أحزاب المصحف").assertExists()
        compose.onNode(hasText("أعد المحاولة") and button).performClick()
        compose.onNodeWithContentDescription("رجوع").performClick()
        assertEquals(listOf<DailyIntent>(DailyIntent.Retry, DailyIntent.Back), sent)
        assertEquals(0, compose.onAllNodes(hasContentDescription("أوقات التلاوة")).fetchSemanticsNodes().size)
    }
}
