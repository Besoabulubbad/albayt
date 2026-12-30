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
 * «أوقات التلاوة» and a recitation's sheet (the board's T4 and T4b), as a person and a screen reader meet them:
 * each recitation with its switch, the alarm's group, what a sheet says of its time and how each choice is kept.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class DailyTimesScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val sent = mutableListOf<DailyIntent>()
    private var state by mutableStateOf(dailyState(day(read = 3, ticked = 1)))
    private var leaves by mutableStateOf(DailyLeaves())
    private var asked = mutableListOf<String>()

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val switch = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)
    private val radio = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
    private val chosen = SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)

    private fun showTimes() {
        compose.setContent { AppTheme { DailyTimesScreen(state, { sent += it }, leaves = leaves, still = true) } }
        compose.waitForIdle()
    }

    private fun says(word: String) = compose.onAllNodes(hasText(word, substring = true)).fetchSemanticsNodes().size

    @Test
    fun the_times_page_lists_each_recitation_with_its_switch_and_opens_its_sheet() {
        state = dailyState(day(read = 3, alarm = true))
        showTimes()
        compose.onNode(hasText("الفجر") and hasText("٦:١٠ ص ، مع الشمس ، إشعار")).assertExists()
        compose.onNode(hasText("المساء") and hasText("٥:٥٠ م ، مع الشمس ، منبّه")).performClick()
        compose.onAllNodes(switch)[0].performClick()
        compose.onNodeWithText("أضف تلاوة").performScrollTo().performClick()
        compose.onNodeWithText("صوت المنبّه").performScrollTo().performClick()
        compose.onNodeWithText("ابدأ من حزب آخر").performScrollTo().performClick()
        compose.onNode(hasText("عمّان") and hasText("أوقات التلاوة من شمسها")).performScrollTo().performClick()
        assertEquals(
            listOf<DailyIntent>(
                DailyIntent.OpenTime(DailyRules.EVENING),
                DailyIntent.Switch(DailyRules.DAWN, on = false),
                DailyIntent.Add,
                DailyIntent.Sound,
                DailyIntent.Hizb.Open,
                DailyIntent.OpenCity,
            ),
            sent,
        )
        listOf("الحزب ٣ من ٦٠", "البقرة ، الصفحة ٢٥").forEach { compose.onNodeWithText(it).assertExists() }
    }

    @Test
    fun the_snooze_switch_asks_for_its_own_and_a_phone_with_no_alarm_has_no_alarm_group() {
        showTimes()
        compose.onNode(hasText("بعد عشر دقائق") and hasText("زر في صفحة المنبّه يعيده بعد عشر دقائق"))
            .performScrollTo()
            .performClick()
        assertEquals(listOf<DailyIntent>(DailyIntent.Snooze(on = false)), sent)

        leaves = DailyLeaves(alarms = false)
        compose.waitForIdle()
        listOf("صوت المنبّه", "بعد عشر دقائق").forEach { assertEquals(0, says(it), it) }
    }

    @Test
    fun at_six_recitations_no_more_can_be_added_and_one_that_is_off_says_so() {
        state = dailyState(day(read = 3, more = 3))
        showTimes()
        assertEquals(0, says("أضف تلاوة"))
        assertEquals(1, says("متوقفة"))
        compose.onNode(hasText("تلاوة ٩:٠٠ م") and hasText("بلا تذكير")).assertExists()
    }

    @Test
    fun the_note_of_the_exact_alarm_stands_only_where_an_alarm_is_set_and_the_phone_does_not_let_it() {
        leaves = DailyLeaves(exact = false, allowExact = { asked += "exact" })
        showTimes()
        assertEquals(0, says("المنبّه يحتاج إذنًا"), "none rings: nothing to say of alarms")

        state = dailyState(day(read = 3, alarm = true))
        compose.waitForIdle()
        compose.onNodeWithText("المنبّه يحتاج إذنًا من إعدادات الهاتف").assertExists()
        compose.onNode(hasText("افتح الإعدادات") and button).performClick()
        assertEquals(listOf("exact"), asked)
    }

    @Test
    fun a_recitations_sheet_says_what_its_time_follows_and_keeps_each_choice_at_once() {
        state = dailyState(day(read = 3), time = DailyRules.DAWN)
        showTimes()
        compose.onNodeWithText("تلاوة الفجر").assertExists()
        compose.onNodeWithText("٦:١٠ ص اليوم ، مع أول الضوء. يتبع الشمس يومًا بيوم.").assertExists()
        compose.onNode(hasText("إشعار") and hasText("سطر هادئ بين إشعاراتك.") and radio and chosen).assertExists()
        compose.onNodeWithText("وقت أختاره").performClick()
        compose.onNode(hasText("منبّه") and radio).performScrollTo().performClick()
        compose.onNode(hasText("بلا تذكير") and radio).performScrollTo().performClick()
        assertEquals(
            listOf<DailyIntent>(
                DailyIntent.Time.Choose,
                DailyIntent.Time.Call(DailyCall.Alarm, mayNotify = true),
                DailyIntent.Time.Call(DailyCall.None, mayNotify = true),
            ),
            sent,
        )
        assertEquals(0, says("عُد إلى وقت الشمس"), "it is the sun's already")
        assertEquals(0, says("احذف هذه التلاوة"), "the three are not deleted")
    }

    @Test
    fun a_time_the_person_chose_opens_the_clock_again_and_has_the_way_back_to_the_sun() {
        state = dailyState(day(read = 3, dawnAt = 5 * 60), time = DailyRules.DAWN)
        showTimes()
        compose.onNode(hasText("٥:٠٠ ص") and button).performClick()
        compose.onNode(hasText("عُد إلى وقت الشمس") and button).performClick()
        compose.onNodeWithText("مع الشمس").performClick()
        assertEquals(
            listOf<DailyIntent>(DailyIntent.Time.Choose, DailyIntent.Time.BySun, DailyIntent.Time.BySun),
            sent,
        )
    }

    @Test
    fun a_recitation_the_person_added_has_its_time_alone_and_can_be_deleted() {
        state = dailyState(day(read = 3, more = 1), time = "own1")
        showTimes()
        // «مع الشمس» is still said by the rows of the page under the sheet; the sheet offers no such choice.
        listOf("وقت أختاره", "عُد إلى وقت الشمس").forEach { assertEquals(0, says(it), it) }
        compose.onNode(hasText("احذف هذه التلاوة") and button).performScrollTo().performClick()
        assertEquals(listOf<DailyIntent>(DailyIntent.Time.Delete), sent)
    }

    @Test
    fun a_phone_with_no_clock_of_its_own_steps_a_chosen_time() {
        leaves = DailyLeaves(clock = false)
        state = dailyState(day(read = 3, dawnAt = 5 * 60), time = DailyRules.DAWN)
        showTimes()
        compose.onNodeWithContentDescription("الساعة السابقة").performClick()
        // 05:00: the minute stands at its hour's start.
        compose.onNodeWithContentDescription("خمس دقائق أقل").assertIsNotEnabled()
        compose.onNodeWithContentDescription("خمس دقائق أكثر").performClick()
        assertEquals(listOf<DailyIntent>(DailyIntent.Time.Hour(-1), DailyIntent.Time.Minute(1)), sent)
    }

    @Test
    fun a_phone_with_no_alarm_of_the_apps_is_not_offered_one_and_an_alarm_that_needs_its_leave_says_so() {
        leaves = DailyLeaves(alarms = false)
        state = dailyState(day(read = 3, alarm = true), time = DailyRules.EVENING)
        showTimes()
        assertEquals(0, compose.onAllNodes(hasText("منبّه") and radio).fetchSemanticsNodes().size)
        // The row and the sheet say what it will be there: a notification.
        compose.onNode(hasText("إشعار") and radio and chosen).assertExists()

        leaves = DailyLeaves(exact = false)
        compose.waitForIdle()
        compose.onNode(hasText("منبّه") and radio and chosen).assertExists()
        assertEquals(
            2,
            says("المنبّه يحتاج إذنًا من إعدادات الهاتف"),
            "at the page's top, and under the sheet's choice",
        )
    }
}
