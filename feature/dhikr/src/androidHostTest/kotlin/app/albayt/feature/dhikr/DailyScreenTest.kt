package app.albayt.feature.dhikr

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.domain.DailyCall
import app.albayt.core.domain.DailyRules
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

/**
 * «تلاوة اليوم» (ADR 0062; docs/specs/screens/daily-reading.md), read and pressed as a screen reader and a finger
 * do: what the hizb in hand and each recitation's row say, what each press asks for, the lines that speak only
 * when they have something to say, and a recitation's sheet.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class DailyScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val sent = mutableListOf<DailyIntent>()
    private var state by mutableStateOf(DailyUiState(loading = false, day = day(read = 3, ticked = 1)))
    private var leaves by mutableStateOf(DailyLeaves())
    private var asked = mutableListOf<String>()

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    private fun show() {
        compose.setContent { AppTheme { DailyScreen(state, { sent += it }, leaves = leaves, still = true) } }
        compose.waitForIdle()
    }

    private fun says(word: String) = compose.onAllNodes(hasText(word, substring = true)).fetchSemanticsNodes().size

    @Test
    fun the_hizb_in_hand_says_where_the_person_is_and_its_button_goes_on_from_there() {
        show()
        listOf("الحزب ٣", "الصفحة ٤ من ١٠", "البقرة ، من الصفحة ٢٢ إلى ٣١").forEach {
            compose.onNodeWithText(it).assertExists()
        }
        compose.onNode(hasText("تابع من الصفحة ٢٥") and button).performClick()
        assertEquals(listOf<DailyIntent>(DailyIntent.Read), sent)
    }

    @Test
    fun the_button_says_begin_before_the_beginning_and_the_next_hizb_when_none_of_it_is_read() {
        state = DailyUiState(loading = false, day = day(begun = false))
        show()
        compose.onNode(hasText("ابدأ") and button).assertExists()
        state = DailyUiState(loading = false, day = day(read = 0))
        compose.waitForIdle()
        compose.onNode(hasText("اقرأ الحزب ٣") and button).assertExists()
        compose.onNodeWithText("الصفحة ١ من ١٠").assertExists()
    }

    @Test
    fun each_recitation_says_its_time_and_its_call_and_a_press_opens_its_sheet() {
        show()
        compose.onNode(hasText("الفجر") and hasText("٦:١٠ ص ، مع الشمس ، إشعار ، قُرئت اليوم")).assertExists()
        compose.onNode(hasText("الصباح") and hasText("٧:٥٦ ص ، مع الشمس ، إشعار")).assertExists()
        compose.onNode(hasText("المساء") and hasText("٥:٥٠ م ، مع الشمس ، إشعار")).performScrollTo().performClick()
        compose.onNodeWithText("أضف وقتًا").performScrollTo().performClick()
        assertEquals(listOf(DailyIntent.OpenTime(DailyRules.EVENING), DailyIntent.Add), sent)
    }

    @Test
    fun at_six_times_no_more_can_be_added_and_one_that_is_off_says_so() {
        state = DailyUiState(loading = false, day = day(read = 3, more = 3))
        show()
        assertEquals(0, says("أضف وقتًا"))
        assertEquals(1, says("متوقفة"))
        assertEquals(3, says("تلاوة أخرى"))
    }

    @Test
    fun the_recommendation_is_said_once_and_counts_nothing() {
        show()
        compose.onNodeWithText("حزبان في اليوم: تختم القرآن في شهر.").assertExists()
        compose.onNodeWithText("لا نعدّ الأيام التي فاتتك.").assertExists()
        compose.onNodeWithText("الحزب ٣ من ٦٠").assertExists()
        compose.onNodeWithText("ابدأ من حزب آخر").performScrollTo().performClick()
        assertEquals(listOf<DailyIntent>(DailyIntent.Hizb.Open), sent)
    }

    @Test
    fun the_lines_speak_only_when_they_have_something_to_say_each_with_its_press() {
        leaves = DailyLeaves(allowNotifications = { asked += "notify" }, allowExact = { asked += "exact" })
        show()
        listOf("الأوقات لا تتبع الشمس بعد", "الإشعارات مغلقة", "المنبّه قد يتأخر دقائق").forEach {
            assertEquals(0, says(it), it)
        }

        state = DailyUiState(loading = false, day = day(read = 3, city = false, alarm = true))
        leaves = leaves.copy(notifications = false, exact = false)
        compose.waitForIdle()
        compose.onNode(hasText("افتح صفحة القمر") and button).performScrollTo().performClick()
        compose.onNode(hasText("اسمح") and button).performScrollTo().performClick()
        compose.onNode(hasText("افتح الإعدادات") and button).performScrollTo().performClick()
        assertEquals(listOf<DailyIntent>(DailyIntent.OpenCity), sent)
        assertEquals(listOf("notify", "exact"), asked)
        assertEquals(0, says("مع الشمس"), "with no city no time is the sun's")
    }

    @Test
    fun before_the_beginning_nothing_is_said_of_notifications_since_the_first_begin_asks() {
        state = DailyUiState(loading = false, day = day(begun = false))
        leaves = DailyLeaves(notifications = false)
        show()
        assertEquals(0, says("الإشعارات مغلقة"))
    }

    @Test
    fun the_alarms_line_is_only_for_a_recitation_that_rings() {
        leaves = DailyLeaves(exact = false)
        show()
        assertEquals(0, says("المنبّه قد يتأخر دقائق"), "none rings: nothing to say of alarms")
    }

    @Test
    fun a_recitations_sheet_changes_its_time_and_its_call_and_keeps_each_at_once() {
        state = DailyUiState(loading = false, day = day(read = 3), time = DailyRules.DAWN)
        show()
        compose.onNodeWithText("تلاوة الفجر").assertExists()
        compose.onNodeWithContentDescription("الساعة السابقة").performClick()
        compose.onNodeWithContentDescription("خمس دقائق أكثر").performClick()
        compose.onNodeWithText("منبّه").performClick()
        compose.onNodeWithText("بلا تنبيه").performClick()
        assertEquals(
            listOf<DailyIntent>(
                DailyIntent.Time.Hour(-1),
                DailyIntent.Time.Minute(1),
                DailyIntent.Time.Call(DailyCall.Alarm),
                DailyIntent.Time.Call(DailyCall.None),
            ),
            sent,
        )
        assertEquals(0, says("عُد إلى وقت الشمس"), "it is the sun's already")
        assertEquals(0, says("احذف هذا الوقت"), "the three are not deleted")
    }

    @Test
    fun a_time_the_person_set_has_the_way_back_to_the_sun_and_one_they_added_can_be_deleted() {
        state = DailyUiState(loading = false, day = day(read = 3, dawnAt = 5 * 60), time = DailyRules.DAWN)
        show()
        compose.onNodeWithText("وقت الشمس اليوم ٦:١٠ ص").assertExists()
        // 05:00: the minute stands at its hour's start.
        compose.onNodeWithContentDescription("خمس دقائق أقل").assertIsNotEnabled()
        compose.onNode(hasText("عُد إلى وقت الشمس") and button).performClick()

        state = DailyUiState(loading = false, day = day(read = 3, more = 1), time = "own1")
        compose.waitForIdle()
        assertEquals(0, says("عُد إلى وقت الشمس"))
        compose.onNode(hasText("احذف هذا الوقت") and button).performScrollTo().performClick()
        assertEquals(listOf<DailyIntent>(DailyIntent.Time.BySun, DailyIntent.Time.Delete), sent)
    }

    @Test
    fun a_phone_with_no_alarm_of_the_apps_is_not_offered_one() {
        leaves = DailyLeaves(alarms = false)
        state = DailyUiState(loading = false, day = day(read = 3, alarm = true), time = DailyRules.EVENING)
        show()
        assertEquals(0, says("منبّه"))
        // The row and the sheet say what it will be there: a notification.
        compose.onNode(hasText("المساء") and hasText("٥:٥٠ م ، مع الشمس ، إشعار")).assertExists()
    }

    @Test
    fun another_hizb_is_shown_with_where_it_begins() {
        state = DailyUiState(loading = false, day = day(read = 3), startFrom = third.copy(number = 1, firstPage = 1))
        show()
        compose.onNodeWithText("البقرة ، الصفحة ١").assertExists()
        compose.onNodeWithContentDescription("الحزب السابق").assertIsNotEnabled()
        compose.onNodeWithContentDescription("الحزب التالي").performClick()
        compose.onNode(hasText("ابدأ من هنا") and button).performClick()
        assertEquals(listOf<DailyIntent>(DailyIntent.Hizb.Step(1), DailyIntent.Hizb.Start), sent)
    }

    @Test
    fun a_mushaf_that_cannot_be_read_is_said_with_a_way_to_try_again() {
        state = DailyUiState(loading = false, failed = true)
        show()
        compose.onNodeWithText("تعذّرت قراءة أحزاب المصحف").assertExists()
        compose.onNode(hasText("أعد المحاولة") and button).performClick()
        compose.onNodeWithContentDescription("رجوع").performClick()
        assertEquals(listOf(DailyIntent.Retry, DailyIntent.Back), sent)
    }
}
