package app.albayt.feature.dhikr

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.live.LiveId
import app.albayt.core.live.Weekday
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * «بث جديد» (S1) and the page of a live its person set, laid out and read as a screen reader and a finger do: what
 * stands on it and what does not, each control by its name and what a press of it asks, the foot's button off until
 * the plan is whole, the one plain line that nothing begins a live yet, every sentence the page says after a press,
 * and the page at the largest text on the narrowest phone.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class LivePlanScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val asked = mutableListOf<LivePlanIntent>()
    private var plan by mutableStateOf(NEW)
    private var textScale by mutableStateOf(1f)

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
    private val saidByItself = SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)

    private fun DpRect.rect() = Rect(left.value, top.value, right.value, bottom.value)

    @Composable
    private fun Scaled(content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, textScale), content = content)
    }

    private fun onThePage(state: LivePlanUiState = NEW) {
        plan = state
        compose.setContent { Scaled { AppTheme { LivePlanScreen(plan, { asked += it }, still = true) } } }
        compose.waitForIdle()
    }

    /** The foot's button stands there and cannot be pressed: a button that is off is no button to a screen reader. */
    private fun isOff(words: String) {
        compose.onNodeWithText(words).performScrollTo().assertExists()
        compose.onAllNodes(hasText(words) and button).assertCountEquals(0)
    }

    /** Whether the chip of [day] is drawn, and said, as chosen. */
    private fun chosen(day: String): Boolean {
        val isChosen = isSelected() or hasAnyAncestor(isSelected())
        return compose.onAllNodes(hasText(day) and isChosen).fetchSemanticsNodes().isNotEmpty()
    }

    private fun says(words: String) = compose.onAllNodes(hasText(words, substring = true)).fetchSemanticsNodes().size

    @Test
    fun a_new_live_has_what_is_recited_its_title_its_hour_and_its_repeat_and_nothing_that_is_not_built() {
        onThePage()
        compose.onNode(hasText("بث جديد") and heading).assertExists()
        listOf(
            "ماذا ستقرأ؟",
            "العنوان",
            "الموعد",
            "يتكرر",
        ).forEach { compose.onNode(hasText(it) and heading).assertExists() }
        listOf("حزب", "جزء", "سورة", "لا", "كل يوم", "أيام محددة").forEach { compose.onNodeWithText(it).assertExists() }
        compose.onNodeWithText("الحزب ١").assertExists()
        compose.onNodeWithText("اليوم").assertExists()
        compose.onNode(hasText("١٠:٠٠ م")).assertExists()
        compose.onNodeWithText("الدقيقة ٠").assertExists()
        compose.onNodeWithText("بتوقيت هاتفك. يراه كل مستمع بتوقيته.").assertExists()
        // The one plain line: no live is begun from the app yet.
        compose.onNodeWithText(NO_BEGIN).performScrollTo().assertExists()
        // The foot's one button, off until the plan is whole.
        isOff("حدّد الموعد")
        // What S1 draws and is not built, and what belongs to a live that is already set.
        listOf("ابدأ", "لاحقًا", "المشرفون", "من آية", "فحص الصوت", "ألغِ", "احفظ", "ورد البيت").forEach {
            assertEquals(0, says(it), "«$it» is on the page")
        }
        // «الموعد» has no «الآن»: a live is not begun at once from here.
        compose.onAllNodesWithText("الآن").assertCountEquals(0)
        // The weekdays are for «أيام محددة» alone.
        assertEquals(0, says("السبت"))
    }

    @Test
    fun where_a_live_is_heard_it_is_set_for_now_or_for_later_and_now_goes_on_to_the_check() {
        onThePage(NEW.copy(begins = true, atOnce = true))
        // The board's two words, and nothing of an hour while «الآن» is chosen.
        compose.onNode(hasText("الآن") and isSelected()).assertExists()
        listOf("بتوقيت هاتفك", "يتكرر", "كل يوم", "بدء البث من التطبيق").forEach { assertEquals(0, says(it), it) }
        isOff("التالي: فحص الصوت")
        plan = plan.copy(title = "تلاوة الليل", passed = true)
        compose.waitForIdle()
        compose.onNode(hasText("التالي: فحص الصوت") and button).performScrollTo().performClick()
        compose.onNodeWithText("لاحقًا").performScrollTo().performClick()
        assertEquals(listOf(LivePlanIntent.Submit, LivePlanIntent.AtOnce(now = false)), asked)

        plan = plan.copy(atOnce = false, passed = false)
        compose.waitForIdle()
        compose.onNodeWithText("بتوقيت هاتفك. يراه كل مستمع بتوقيته.").assertExists()
        compose.onNode(hasText("يتكرر") and heading).assertExists()
        compose.onNodeWithText("حين يقترب موعده تجد «ابدأ» في ذِكر.").performScrollTo().assertExists()
        compose.onNode(hasText("حدّد الموعد") and button).assertExists()
        assertEquals(0, says("بدء البث من التطبيق"))

        // A live that is set already has its hour: it is changed, and not begun from its form.
        plan = plan.copy(live = LiveId("one"))
        compose.waitForIdle()
        compose.onAllNodesWithText("الآن").assertCountEquals(0)
        compose.onNode(hasText("احفظ التغيير") and button).assertExists()
    }

    @Test
    fun each_control_is_named_and_asks_one_thing() {
        onThePage(NEW.copy(day = LocalDate(2027, 1, 3), hour = 6, minute = 30))
        compose.onNodeWithText("جزء").performClick()
        compose.onNodeWithContentDescription("الحزب التالي").performClick()
        // At its first value the way down is off, and still named.
        compose.onNodeWithContentDescription("الحزب السابق").assertIsNotEnabled()
        compose.onNode(hasSetTextAction()).performTextInput("تلاوة")
        compose.onNodeWithText("الأحد").assertExists()
        compose.onNodeWithContentDescription("اليوم السابق").performScrollTo().performClick()
        compose.onNodeWithContentDescription("اليوم التالي").performClick()
        compose.onNodeWithContentDescription("الساعة السابقة").performScrollTo().performClick()
        compose.onNodeWithContentDescription("الساعة التالية").performClick()
        compose.onNodeWithContentDescription("خمس دقائق أقل").performScrollTo().performClick()
        compose.onNodeWithContentDescription("خمس دقائق أكثر").performClick()
        compose.onNodeWithText("أيام محددة").performScrollTo().performClick()
        assertEquals(
            listOf(
                LivePlanIntent.Kind(PortionKind.Juz),
                LivePlanIntent.Step(1),
                LivePlanIntent.Title("تلاوة"),
                LivePlanIntent.Day(-1),
                LivePlanIntent.Day(1),
                LivePlanIntent.Hour(-1),
                LivePlanIntent.Hour(1),
                LivePlanIntent.Minute(-1),
                LivePlanIntent.Minute(1),
                LivePlanIntent.Repeats(RepeatKind.Days),
            ),
            asked,
        )
        // The hour is heard with what it is.
        compose.onNodeWithText("الساعة ٦:٣٠ ص").assertExists()
    }

    @Test
    fun the_weekdays_are_seven_chips_from_saturday_and_the_page_says_the_days_own_is_always_one() {
        onThePage(WHOLE)
        val days = listOf("السبت", "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة")
        val places = days.map { compose.onNodeWithText(it).performScrollTo().getBoundsInRoot().rect() }
        // Right to left, from Saturday: each is after the one before it on its line, or on a line under it.
        places.zipWithNext { before, after -> assertTrue(after.top > before.top || after.right <= before.left + 1f) }
        // The day is a Friday, and Friday is chosen: no line asks for a day, since one is always there.
        assertTrue(chosen("الجمعة"))
        assertFalse(chosen("الاثنين"))
        compose.onNodeWithText("يوم الموعد واحد من أيام التكرار دائمًا.").assertExists()
        assertEquals(0, says("اختر يومًا"))
        compose.onNodeWithText("الاثنين").performScrollTo().performClick()
        assertEquals(listOf<LivePlanIntent>(LivePlanIntent.Weekly(Weekday.Monday)), asked)
        plan = WHOLE.copy(days = setOf(Weekday.Friday, Weekday.Monday))
        compose.waitForIdle()
        assertTrue(chosen("الاثنين"))
        compose.onNodeWithText("يبقى في ساعته عندك حين يتغير التوقيت.").assertExists()
        // A live that does not repeat on chosen days has no chips, and no line about them.
        plan = WHOLE.copy(repeat = RepeatKind.Daily)
        compose.waitForIdle()
        assertEquals(0, says("يوم الموعد واحد من أيام التكرار دائمًا."))
        plan = WHOLE
        compose.waitForIdle()
        compose.onNode(hasText("حدّد الموعد") and button).performScrollTo().assertIsEnabled().performClick()
        assertEquals(LivePlanIntent.Submit, asked.last())
    }

    @Test
    fun what_keeps_a_plan_from_being_whole_is_said_where_it_is() {
        onThePage(WHOLE.copy(passed = true))
        compose.onNode(hasText("هذا الموعد مضى. اختر موعدًا قادمًا.")).performScrollTo().assertExists()
        isOff("حدّد الموعد")
        plan = WHOLE.copy(title = "ت".repeat(61))
        compose.waitForIdle()
        compose.onNodeWithText("أطول عنوان ٦٠ حرفًا.").performScrollTo().assertExists()
        isOff("حدّد الموعد")
        // A surah the bundled text does not name is said by its number, never guessed.
        plan = WHOLE.copy(surah = null)
        compose.waitForIdle()
        compose.onNodeWithText("السورة ١٨").performScrollTo().assertExists()
        // On its way, the button holds still.
        plan = WHOLE.copy(busy = true)
        compose.waitForIdle()
        isOff("حدّد الموعد")
    }

    @Test
    fun a_live_its_person_set_is_saved_or_cancelled_and_cancelling_asks_first() {
        onThePage(MINE)
        compose.onNode(hasText("بثك") and heading).assertExists()
        compose.onNodeWithText("سورة الكهف").assertExists()
        compose.onNode(hasText("احفظ التغيير") and button).performScrollTo().performClick()
        compose.onNode(hasText("ألغِ هذا البث") and button).performScrollTo().performClick()
        assertEquals(listOf(LivePlanIntent.Submit, LivePlanIntent.AskCancel), asked)
        compose.onAllNodesWithText("حدّد الموعد").assertCountEquals(0)
        assertEquals(0, says("تلغي هذا البث؟"))

        plan = MINE.copy(cancelling = true)
        compose.waitForIdle()
        compose.onNode(hasText("تلغي هذا البث؟") and heading).assertExists()
        compose.onNodeWithText("يُزال من المواعيد. من طلب التذكير به لا يصله تنبيه.").assertExists()
        compose.onNode(hasText("ألغِ البث") and button).performClick()
        compose.onNode(hasText("تراجع") and button).performClick()
        assertEquals(listOf(LivePlanIntent.Cancel, LivePlanIntent.Keep), asked.takeLast(2))
        // Those who were told it is near have their notice taken down, and the question says so.
        plan = MINE.copy(cancelling = true, near = true)
        compose.waitForIdle()
        compose.onNodeWithText("يُزال من المواعيد. من وصله تنبيه بقرب موعده يُسحب تنبيهه.").assertExists()
    }

    @Test
    fun what_the_service_refused_is_said_by_itself_in_its_own_sentence_and_a_failure_with_a_way_to_try_again() {
        onThePage(MINE)
        val sentences = mapOf(
            PlanSaid.HourPassed to "هذا الموعد مضى. اختر موعدًا قادمًا.",
            PlanSaid.NotAReciter to "ليس لك دور يحدّد بثًا.",
            PlanSaid.NotYours to "هذا البث ليس لك.",
            PlanSaid.Begun to "بدأ هذا البث ، فلا يُغيَّر ولا يُلغى.",
            PlanSaid.NeedsAccount to "تحديد بث يحتاج حسابًا.",
            PlanSaid.Refused to "تعذّر ذلك الآن.",
        )
        for ((said, words) in sentences) {
            plan = MINE.copy(said = said)
            compose.waitForIdle()
            compose.onNode(hasText(words) and hasAnyAncestor(saidByItself)).assertExists()
            compose.onAllNodesWithText("أعد المحاولة").assertCountEquals(0)
        }
        plan = MINE.copy(said = PlanSaid.NotSet(Problem.of(Cause.Offline)))
        compose.waitForIdle()
        compose.onNode(hasText("تعذّر حفظ الموعد ، لا اتصال الآن.") and hasAnyAncestor(saidByItself)).assertExists()
        compose.onNode(hasText("أعد المحاولة") and button).performClick()
        assertEquals(listOf<LivePlanIntent>(LivePlanIntent.Retry), asked)
        plan = MINE.copy(said = PlanSaid.NotCancelled(Problem.of(Cause.Service)))
        compose.waitForIdle()
        compose.onNode(
            hasText("تعذّر إلغاء البث ، الخدمة لا تستجيب الآن ، حاول بعد قليل.") and hasAnyAncestor(saidByItself),
        )
            .assertExists()
    }

    @Test
    fun a_live_that_is_gone_has_nothing_to_change_and_one_not_read_yet_shows_no_plan() {
        onThePage(MINE.copy(gone = true, said = PlanSaid.Gone))
        compose.onNodeWithText("لم يعد هذا البث في المواعيد.").assertExists()
        listOf("ماذا ستقرأ؟", "العنوان", "احفظ", "ألغِ").forEach { assertEquals(0, says(it), it) }
        plan = MINE.copy(ready = false)
        compose.waitForIdle()
        listOf("ماذا ستقرأ؟", "العنوان", "احفظ", "ألغِ", "لم يعد").forEach { assertEquals(0, says(it), it) }
        compose.onNodeWithContentDescription("رجوع").performClick()
        assertEquals(listOf<LivePlanIntent>(LivePlanIntent.Back), asked)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun at_the_largest_text_on_the_narrowest_phone_everything_is_inside_the_screen_and_reached() {
        textScale = LARGEST
        onThePage(MINE)
        val screen = compose.onNode(isRoot()).getBoundsInRoot().rect()
        val reached = listOf(
            hasText("سورة الكهف"), hasText("تلاوة الجمعة"), hasText("٨:٣٠ م"), hasText("الدقيقة ٣٠"),
            hasText("الجمعة"),
            hasText(NO_BEGIN), hasText("احفظ التغيير") and button, hasText("ألغِ هذا البث") and button,
            hasContentDescription("السورة التالية"), hasContentDescription("خمس دقائق أكثر"),
        )
        reached.forEach { matcher ->
            val nodes = compose.onAllNodes(matcher)
            val place = nodes[nodes.fetchSemanticsNodes().lastIndex].performScrollTo().getBoundsInRoot().rect()
            assertTrue(place.left >= screen.left - HAIR && place.right <= screen.right + HAIR, "$matcher is at $place")
        }
        // Each of a stepper's two buttons is still a whole target.
        val more = compose.onNodeWithContentDescription("الساعة التالية").performScrollTo().getBoundsInRoot().rect()
        assertTrue(more.width >= TARGET - HAIR && more.height >= TARGET - HAIR, "the hour's way up is $more")
    }

    private companion object {
        val TODAY = LocalDate(2027, 1, 1)
        val NEW = LivePlanUiState(longest = 60, today = TODAY, day = TODAY, hour = 22, minute = 0)
        val WHOLE = NEW.copy(
            kind = PortionKind.Surah,
            number = 18,
            surah = "الكهف",
            title = "تلاوة الجمعة",
            day = LocalDate(2027, 1, 8),
            hour = 20,
            minute = 30,
            repeat = RepeatKind.Days,
            days = setOf(Weekday.Friday),
        )
        val MINE = WHOLE.copy(live = LiveId("friday"))

        const val NO_BEGIN = "بدء البث من التطبيق يأتي مع الصوت ، في إصدار قادم. " +
            "الآن تحدّد الموعد ، فيظهر في المواعيد ويُذكَّر به من طلب."
        const val TARGET = 48f
        const val LARGEST = 2f
        const val HAIR = 0.5f
    }
}
