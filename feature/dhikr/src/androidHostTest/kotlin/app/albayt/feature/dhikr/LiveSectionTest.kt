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
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.domain.LiveHeard
import app.albayt.core.domain.WhyNotHeard
import app.albayt.core.live.LiveId
import app.albayt.core.live.Repeat
import app.albayt.core.live.Weekday
import app.albayt.core.model.HeardNow
import app.albayt.core.model.HeardPlace
import kotlinx.datetime.TimeZone
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * ذِكر's live part and the page of every live (design v10 W2, W2b, W2c, W2d, E3, X1; docs/specs/screens/dhikr.md),
 * laid out for real and read and pressed as a screen reader and a finger do: what stands under the two cards for each
 * thing the schedule can say, that a build with no service has nothing there, what the live's card says and offers for
 * each state of its sound on this phone, what each line says, what «ذكّرني» asks for from the card and from a row, the
 * sheets before the phone's questions, and that everything is reached at the largest text on the narrowest phone.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@Suppress("TooManyFunctions") // one test for each state of the part, and for each kind of person who looks
class LiveSectionTest {

    @get:Rule
    val compose = createComposeRule()

    private val asked = mutableListOf<ScheduleIntent>()
    private var live by mutableStateOf(ScheduleUiState())
    private var mayNotify by mutableStateOf(true)
    private var textScale by mutableStateOf(1f)

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val switch = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)
    private val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
    private val saidByItself = SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)

    private fun DpRect.rect() = Rect(left.value, top.value, right.value, bottom.value)

    @Composable
    private fun Scaled(content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, textScale), content = content)
    }

    private fun onDhikr(part: LivePart, state: ScheduleUiState = ScheduleUiState()) {
        live = state.copy(part = part)
        compose.setContent {
            Scaled {
                AppTheme {
                    DhikrScreen(
                        state = DhikrUiState(),
                        onIntent = {},
                        still = true,
                        live = live,
                        onLive = { asked += it },
                        mayNotify = mayNotify,
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    private fun onThePageOfEveryLive(part: LivePart, state: ScheduleUiState = ScheduleUiState()) {
        live = state.copy(part = part)
        compose.setContent {
            Scaled { AppTheme { ScheduleScreen(live, { asked += it }, mayNotify = mayNotify, still = true) } }
        }
        compose.waitForIdle()
    }

    private fun says(words: String) = compose.onAllNodes(hasText(words, substring = true)).fetchSemanticsNodes().size

    private fun known(onAir: List<LiveOnAir> = emptyList(), coming: List<LiveToCome> = emptyList()) =
        LivePart.Known(onAir, coming, NOW, TimeZone.UTC)

    // ---- A build with no service

    @Test
    fun with_no_service_nothing_of_a_live_is_on_the_page() {
        onDhikr(LivePart.NotHere)
        compose.onNodeWithText("تلاوة اليوم").assertExists()
        compose.onNodeWithText("القرآن").assertExists()
        LIVE_WORDS.forEach { assertEquals(0, says(it), "«$it» is on a page that has no service") }
        // The two cards, the top bar's title and its back: the page as it was built.
        compose.onAllNodes(heading).assertCountEquals(1)
    }

    // ---- A live on air (W2)

    @Test
    fun a_live_on_air_has_its_card_with_the_one_way_in_and_the_next_one_as_a_row() {
        onDhikr(known(listOf(evening), listOf(dawn, friday)))
        compose.onNode(hasText("البث المباشر") and heading).assertExists()
        compose.onNodeWithText("مباشر الآن").assertExists()
        // The card is heard as one: who recites, how many listen in words, the title and what was announced.
        val card = compose.onNode(hasText("تلاوة المساء") and hasText("القارئ: ⁨أحمد⁩") and hasText("١٬٤٢٠ يستمعون"))
        card.assert(hasText("الحزب ٣"))
        assertEquals(0, compose.onAllNodes(hasText("تلاوة المساء") and button).fetchSemanticsNodes().size)
        // This build has no sound for a live, so «استمع» is not drawn: the card says so in words under its button.
        compose.onNodeWithText("الاستماع من هنا يأتي في إصدار قادم.").assertExists()
        compose.onAllNodesWithText("استمع").assertCountEquals(0)
        // «ادخل البث» opens the live's own page, for this live.
        compose.onNode(hasText("ادخل البث") and button).performClick()
        assertEquals(listOf<ScheduleIntent>(ScheduleIntent.Open(evening.id)), asked)
        asked.clear()

        // «القادم» with «الكل», and one row: the next live, whose row is its bell's switch.
        compose.onNode(hasText("القادم") and heading).assertExists()
        compose.onNode(hasText("الكل") and button).performClick()
        assertEquals(listOf<ScheduleIntent>(ScheduleIntent.OpenAll), asked)
        val row = compose.onNode(hasText("تلاوة الفجر") and switch)
        row.assert(hasText("غدًا ٦:٠٠ ص ، القارئ: ⁨أنس⁩") and hasStateDescription("لم يُطلب التذكير"))
        compose.onAllNodesWithText("تلاوة الجمعة").assertCountEquals(0)
        row.performClick()
        assertEquals(ScheduleIntent.Remind(dawn.id, on = true, mayNotify = true), asked.last())
        assertTrue(row.getBoundsInRoot().rect().height >= TARGET)
    }

    @Test
    fun in_a_build_that_has_a_sound_for_a_live_the_card_has_two_ways() {
        onDhikr(known(listOf(evening), listOf(dawn, friday)), ScheduleUiState(canBeHeard = true))
        compose.onAllNodesWithText("الاستماع من هنا يأتي في إصدار قادم.").assertCountEquals(0)
        compose.onNode(hasText("استمع") and button).performClick()
        compose.onNode(hasText("ادخل البث") and button).performClick()
        assertEquals(listOf(ScheduleIntent.Listen(evening.id), ScheduleIntent.Open(evening.id)), asked)
    }

    /** What the card is while this phone hears the live, or does not: a row of docs/specs/live-heard-beside.md. */
    private class CardRow(
        val heard: LiveHeard,
        /** The line under the title. */
        val line: String,
        /** The outlined button and what it asks; null for whoever was put out. */
        val first: Pair<String, ScheduleIntent>?,
        /** The main button; what it asks is always the live's own page. */
        val main: String?,
        /** The line under the buttons. */
        val why: String? = null,
        val again: Boolean = false,
    )

    private fun on(now: HeardNow, line: String) = CardRow(
        heard = LiveHeard.On(evening.id, evening.title, now),
        line = line,
        first = "أوقف" to ScheduleIntent.StopListening,
        main = "افتح البث",
    )

    private fun over(why: WhyNotHeard, said: String, first: String = "استمع", again: Boolean = false) = CardRow(
        heard = LiveHeard.Over(evening.id, why),
        line = "الحزب ٣",
        first = first to when (why) {
            WhyNotHeard.NeedsLocalNetwork -> ScheduleIntent.AllowNetwork(orSettings = true)
            else -> ScheduleIntent.Listen(evening.id)
        },
        main = "ادخل البث",
        why = said,
        again = again,
    )

    private val cardRows = listOf(
        CardRow(LiveHeard.None, "الحزب ٣", "استمع" to ScheduleIntent.Listen(evening.id), "ادخل البث"),
        on(HeardNow.Joining, "جارٍ وصل الصوت"),
        on(HeardNow.Reciting(HeardPlace("البقرة", 152)), "تستمع الآن ، البقرة ١٥٢"),
        on(HeardNow.Reciting(null), "تستمع الآن"),
        on(HeardNow.Break, "تستمع الآن ، استراحة"),
        on(HeardNow.ReciterAway, "انقطع اتصال القارئ ، ننتظر عودته"),
        on(HeardNow.Returning, "انقطع الاتصال ، نعيد المحاولة."),
        over(WhyNotHeard.Failed(Cause.Offline), "تعذّر وصل الصوت ، لا اتصال الآن.", first = "أعد المحاولة"),
        over(WhyNotHeard.OtherPhone, "يُسمع هذا البث من هاتف آخر لك."),
        over(WhyNotHeard.RoomClosed, "توقّف صوت البث.", first = "أعد المحاولة"),
        over(
            WhyNotHeard.NeedsLocalNetwork,
            "لا يصل صوت البث إلا بإذن «الأجهزة المجاورة» في هاتفك.",
            first = "اسمح",
        ),
        CardRow(
            LiveHeard.Over(evening.id, WhyNotHeard.Removed),
            line = "الحزب ٣",
            first = null,
            main = null,
            why = "أُخرجت من هذا البث",
        ),
        // Another live is heard: this one's card is as if nothing were.
        CardRow(
            LiveHeard.On(dawn.id, dawn.title, HeardNow.Break),
            "الحزب ٣",
            "استمع" to ScheduleIntent.Listen(evening.id),
            "ادخل البث",
        ),
    )

    @Test
    fun the_card_says_what_is_heard_and_offers_what_helps_in_every_state_and_its_buttons_stay_in_their_place() {
        onDhikr(known(listOf(evening)), ScheduleUiState(canBeHeard = true))
        listOf(1f, LARGEST).forEach { size ->
            textScale = size
            val tops = mutableSetOf<Float>()
            cardRows.forEach { row ->
                live = live.copy(heard = row.heard, failedAgain = row.again)
                compose.waitForIdle()
                val said = "${row.heard} at $size"
                val card = compose.onNode(hasText(evening.title) and hasText("القارئ: ⁨أحمد⁩"))
                assertTrue(card.fetchSemanticsNode().config[SemanticsProperties.Text].any { it.text == row.line }, said)
                val buttons = compose.onAllNodes(button and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes()
                    .flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }
                    .filter { it in CARD_BUTTONS }
                assertEquals(setOfNotNull(row.first?.first, row.main), buttons.toSet(), said)
                row.first?.let { (words, asks) ->
                    asked.clear()
                    compose.onNode(hasText(words) and button).performScrollTo().performClick()
                    assertEquals(listOf(asks), asked, said)
                }
                row.main?.let { words ->
                    asked.clear()
                    val main = compose.onNode(hasText(words) and button).performScrollTo()
                    main.performClick()
                    assertEquals(listOf<ScheduleIntent>(ScheduleIntent.Open(evening.id)), asked, said)
                    tops += main.getBoundsInRoot().rect().top - card.getBoundsInRoot().rect().top
                }
                // Why it is not heard is said by itself, once, and nothing else on the card is.
                assertEquals(row.why?.let { 1 } ?: 0, WHY.sumOf { says(it) }, said)
                row.why?.let { compose.onNode(hasText(it) and saidByItself).assertExists() }
            }
            assertEquals(1, tops.map { (it * 10).toInt() }.toSet().size, "the button moved in the card: $tops")
        }
    }

    @Test
    fun a_second_failure_in_a_row_is_said_as_the_second() {
        // The cause that has a sentence of its own for a second time (docs/specs/errors.md, part 2).
        val failed = LiveHeard.Over(evening.id, WhyNotHeard.Failed(Cause.Unexpected))
        onDhikr(known(listOf(evening)), ScheduleUiState(canBeHeard = true, heard = failed))
        fun why() = compose.onNode(hasText("تعذّر وصل الصوت", substring = true)).fetchSemanticsNode()
            .config[SemanticsProperties.Text].single().text
        val before = why()
        live = live.copy(failedAgain = true)
        compose.waitForIdle()
        assertTrue(before != why(), "the second time it says what else there is to do")
    }

    @Test
    fun the_sheet_before_the_phones_question_about_its_network_offers_its_two_answers() {
        onDhikr(known(listOf(evening)), ScheduleUiState(canBeHeard = true, askingNetwork = true))
        compose.onNode(hasText("اسمح") and button).performClick()
        compose.onNode(hasText("ليس الآن") and button).performClick()
        assertEquals(listOf(ScheduleIntent.AllowNetwork(orSettings = false), ScheduleIntent.NetworkLater), asked)
    }

    @Test
    fun in_a_build_that_has_a_sound_for_a_live_the_reminders_card_promises_the_notice_alone() {
        onDhikr(known(coming = listOf(dawn.copy(reminded = true))), ScheduleUiState(canBeHeard = true))
        compose.onNodeWithText("يصلك تنبيه قبل موعده بقليل ، وآخر حين يبدأ.").assertExists()
        assertEquals(0, says("الاستماع من التطبيق يأتي في إصدار قادم."))
    }

    // ---- Nothing on air (W2b)

    @Test
    fun the_next_live_has_its_card_with_how_far_it_is_and_the_weeks_others_are_rows() {
        onDhikr(known(coming = listOf(dawn, monday, friday, later)))
        compose.onNode(hasText("البث القادم") and heading).assertExists()
        compose.onNode(hasText("تلاوة الفجر") and heading).assertExists()
        compose.onNodeWithText("غدًا ٦:٠٠ ص ، بعد ٩ ساعات ، القارئ: ⁨أنس⁩").assertExists()
        compose.onNode(hasText("ذكّرني") and button).performClick()
        assertEquals(listOf<ScheduleIntent>(ScheduleIntent.Remind(dawn.id, on = true, mayNotify = true)), asked)

        compose.onNode(hasText("هذا الأسبوع") and heading).assertExists()
        compose.onNode(hasText("تلاوة: سورة يس") and switch).assert(hasText("الاثنين ٧:٠٠ م ، القارئ: ⁨يوسف⁩"))
        // A week on, and further: they are behind «الكل», which stands on the week's head and nowhere else.
        compose.onAllNodesWithText("تلاوة الجمعة").assertCountEquals(0)
        compose.onAllNodesWithText(later.title).assertCountEquals(0)
        compose.onAllNodes(hasText("الكل") and button).assertCountEquals(1)
        assertEquals(0, says("مباشر"), "nothing is on air, and nothing says so")
    }

    @Test
    fun a_reminder_that_is_kept_shows_on_the_card_and_a_press_takes_it_back() {
        onDhikr(known(coming = listOf(dawn.copy(reminded = true), monday.copy(reminded = true))))
        compose.onAllNodesWithText("ذكّرني").assertCountEquals(0)
        compose.onNode(hasText("طُلب التذكير") and button).performClick()
        assertEquals(ScheduleIntent.Remind(dawn.id, on = false, mayNotify = true), asked.last())
        compose.onNode(hasText("تلاوة: سورة يس") and switch).assert(hasStateDescription("طُلب التذكير")).performClick()
        assertEquals(ScheduleIntent.Remind(monday.id, on = false, mayNotify = true), asked.last())
    }

    @Test
    fun a_choice_on_its_way_holds_the_cards_button() {
        onDhikr(known(coming = listOf(dawn)), ScheduleUiState(busy = setOf(dawn.id)))
        // The one button that cannot be used now is the card's: it is drawn, and says so to a screen reader.
        compose.onNode(button and SemanticsMatcher.keyIsDefined(SemanticsProperties.Disabled)).assertExists()
        compose.onNodeWithText("ذكّرني").performClick()
        assertEquals(emptyList(), asked)
    }

    @Test
    fun one_live_to_come_has_its_card_and_no_empty_section_and_a_later_one_puts_all_on_the_cards_head() {
        onDhikr(known(coming = listOf(soon)))
        compose.onNodeWithText("اليوم ٩:٠٨ م ، يبدأ بعد قليل ، القارئ: ⁨أنس⁩").assertExists()
        assertEquals(0, says("هذا الأسبوع"), "no head over an empty place")
        compose.onAllNodesWithText("الكل").assertCountEquals(0)

        live = live.copy(part = known(coming = listOf(dawn, later)))
        compose.waitForIdle()
        assertEquals(0, says("هذا الأسبوع"))
        compose.onNode(hasText("الكل") and button).assertExists()
    }

    @Test
    fun while_a_reminder_is_asked_for_the_page_says_what_it_brings_and_where_it_does_not_reach_this_phone_why() {
        onDhikr(known(coming = listOf(dawn.copy(reminded = true))))
        compose.onNodeWithText("نذكّرك بهذا البث").performScrollTo().assertExists()
        compose.onNodeWithText(WHAT_IT_BRINGS).assertExists()
        assertEquals(0, says("افتح الإعدادات"), "the phone lets the app notify: there is nothing to open")

        // The phone does not let the app notify: said under that leave's own line, with its button.
        mayNotify = false
        compose.waitForIdle()
        compose.onNodeWithText("الإشعارات متوقفة في إعدادات الهاتف.").performScrollTo().assertExists()
        compose.onNodeWithText("طلب التذكير محفوظ ، ولا يصل تنبيهه إلى هذا الهاتف حتى تسمح بالإشعارات.").assertExists()
        assertEquals(0, says("نذكّرك بهذا البث"), "nothing is promised to a phone that is told nothing")
        compose.onNode(hasText("افتح الإعدادات") and button).performScrollTo().performClick()
        assertEquals(ScheduleIntent.OpenNotifySettings, asked.last())

        // The person turned «أخبار حسابك» off on this phone: said, with the way to turn it on.
        mayNotify = true
        live = live.copy(told = Told.TurnedOff)
        compose.waitForIdle()
        compose.onNodeWithText("أخبار حسابك متوقفة على هذا الهاتف").performScrollTo().assertExists()
        compose.onNodeWithText("طلب التذكير محفوظ ، ولا يصل تنبيهه إلى هذا الهاتف حتى تشغّلها.").assertExists()
        assertEquals(0, says("نذكّرك بهذا البث"))
        compose.onNode(hasText("افتح أخبار حسابك") and button).performScrollTo().performClick()
        assertEquals(ScheduleIntent.OpenNews, asked.last())

        // Nothing tells this phone now: said, with nothing to press.
        live = live.copy(told = Told.NotTold)
        compose.waitForIdle()
        compose.onNodeWithText(
            "لا يصل التنبيه إلى هذا الهاتف الآن. نحاول مرة أخرى عند فتح التطبيق.",
        ).performScrollTo().assertExists()
        assertEquals(0, says("افتح"))

        // With no reminder asked for, nothing is said of one, whatever the phone allows.
        mayNotify = false
        live = live.copy(part = known(coming = listOf(dawn)), told = Told.Arrives)
        compose.waitForIdle()
        listOf("الإشعارات متوقفة", "محفوظ", "نذكّرك").forEach { assertEquals(0, says(it), it) }
        compose.onNode(hasText("ذكّرني") and button).performClick()
        assertEquals(ScheduleIntent.Remind(dawn.id, on = true, mayNotify = false), asked.last())
    }

    @Test
    fun a_reminder_promises_a_notice_before_the_hour_and_at_the_beginning_and_never_names_a_verse() {
        mayNotify = false
        onDhikr(
            known(coming = listOf(dawn.copy(reminded = true), monday)),
            ScheduleUiState(asking = monday.id),
        )
        // What the service now does (ADR 0054), said once on the sheet; and nothing that is not so.
        compose.onNodeWithText(WHY_THE_LEAVE).assertExists()
        listOf("مفعّل", "سيصلك", "آية").forEach { promise ->
            val said = hasText(promise, substring = true) or hasStateDescription(promise)
            assertEquals(0, compose.onAllNodes(said).fetchSemanticsNodes().size, "«$promise» is on the page")
        }
    }

    // ---- A visitor

    @Test
    fun a_visitor_is_offered_no_reminder_and_is_told_one_needs_an_account_with_the_way_in_where_there_is_one() {
        onDhikr(known(coming = listOf(dawn, monday, friday)), ScheduleUiState(viewer = Viewer()))
        // The next live's card and the rows stand, with nothing to press for a reminder.
        compose.onNode(hasText("تلاوة الفجر") and heading).assertExists()
        assertEquals(0, says("ذكّرني"))
        compose.onAllNodes(switch).assertCountEquals(0)
        compose.onNodeWithText("التذكير ببث يحتاج حسابًا").performScrollTo().assertExists()
        compose.onNodeWithText("يُرسل التنبيه إلى هاتف صاحب الحساب.").assertExists()
        // This build offers no way in: the page says what is so and offers nothing.
        assertEquals(0, says("دخول"))

        // The way in is offered, on trial: said, with its button.
        live = live.copy(viewer = Viewer(wayIn = true, onTrial = true))
        compose.waitForIdle()
        compose.onNodeWithText(
            "يُرسل التنبيه إلى هاتف صاحب الحساب. والدخول ما زال قيد التجربة.",
        ).performScrollTo().assertExists()
        compose.onNode(hasText("دخول") and button).performScrollTo().performClick()
        assertEquals(listOf<ScheduleIntent>(ScheduleIntent.SignIn), asked)

        // The same on the page of every live.
        asked.clear()
    }

    @Test
    fun a_visitor_on_the_page_of_every_live_has_rows_with_no_bell_and_the_same_card() {
        onThePageOfEveryLive(known(coming = listOf(dawn, monday)), ScheduleUiState(viewer = Viewer(wayIn = true)))
        compose.onAllNodes(switch).assertCountEquals(0)
        compose.onNodeWithText("التذكير ببث يحتاج حسابًا").performScrollTo().assertExists()
        compose.onNode(hasText("دخول") and button).performScrollTo().performClick()
        assertEquals(listOf<ScheduleIntent>(ScheduleIntent.SignIn), asked)
        // With no live to come there is nothing to be reminded of, and nothing is said of an account.
        live = live.copy(part = known())
        compose.waitForIdle()
        assertEquals(0, says("حسابًا"))
    }

    // ---- Whoever may set a live (S0)

    @Test
    fun a_reciter_has_the_line_that_sets_a_live_with_the_lives_they_set_and_nobody_else_has_it() {
        val mine = dawn.copy(mine = true, repeat = Repeat.Daily)
        onDhikr(known(coming = listOf(mine, monday)), ScheduleUiState(viewer = Viewer(signedIn = true, recites = true)))
        compose.onNode(hasText("لك دور القارئ في البيت") and hasText("بثك القادم: غدًا ٦:٠٠ ص")).assertExists()
        compose.onNode(hasText("بث جديد") and button).performClick()
        assertEquals(listOf<ScheduleIntent>(ScheduleIntent.NewLive), asked)
        // The lives they set, each a row that opens its page; another person's live is not among them.
        compose.onNode(hasText("ما حدّدته من بث") and heading).assertExists()
        val row = hasText("غدًا ٦:٠٠ ص ، يتكرر: كل يوم") and hasText("غيّره أو ألغِه") and button
        compose.onNode(row).performScrollTo().performClick()
        assertEquals(ScheduleIntent.OpenMine(dawn.id), asked.last())
        compose.onAllNodes(hasText("غيّره أو ألغِه")).assertCountEquals(1)
        // This build has no sound for a live, so nothing is begun from it, not even one about to begin.
        live = live.copy(part = known(coming = listOf(mine.copy(soon = true), monday)))
        compose.waitForIdle()
        assertEquals(0, says("ابدأ"))
        assertEquals(1, says("بث جديد"))

        // An owner recites with no other role: the line says what he may do, and that he has set no live.
        live = live.copy(
            part = known(coming = listOf(monday)),
            viewer = Viewer(signedIn = true, recites = true, owner = true),
        )
        compose.waitForIdle()
        compose.onNode(hasText("لك أن تتلو في البيت") and hasText("لم تحدّد بثًا بعد")).assertExists()
        assertEquals(0, says("ما حدّدته من بث"))

        // A member has no such line, and a schedule that cannot be known has none either.
        live = live.copy(viewer = Viewer(signedIn = true))
        compose.waitForIdle()
        listOf("بث جديد", "لك أن تتلو", "لك دور القارئ").forEach { assertEquals(0, says(it), it) }
        live = live.copy(part = LivePart.Unknown(Cause.Offline), viewer = Viewer(signedIn = true, recites = true))
        compose.waitForIdle()
        assertEquals(0, says("بث جديد"))
    }

    @Test
    fun where_a_live_is_heard_the_line_begins_one_that_is_near_and_returns_to_one_on_air() {
        val mine = dawn.copy(mine = true)
        val reciter = ScheduleUiState(viewer = Viewer(signedIn = true, recites = true), canBeHeard = true)
        onDhikr(known(coming = listOf(mine, monday)), reciter)
        // Its time has not come: the line is as it was.
        assertEquals(0, says("ابدأ"))
        compose.onNode(hasText("بث جديد") and button).assertExists()

        live = live.copy(part = known(coming = listOf(mine.copy(soon = true), monday)))
        compose.waitForIdle()
        compose.onNode(hasText("لك دور القارئ في البيت") and hasText("بثك جاهز: تلاوة الفجر")).assertExists()
        compose.onNode(hasText("ابدأ") and button).performClick()
        assertEquals(ScheduleIntent.Recite(dawn.id), asked.last())
        // «بث جديد» stands over the lives he set, and the live can still be changed or taken off.
        compose.onNode(hasText("بث جديد") and button).performScrollTo().performClick()
        assertEquals(ScheduleIntent.NewLive, asked.last())
        compose.onNode(hasText("غيّره أو ألغِه") and button).assertExists()

        // On air: his line and his live's own card both lead back to his page, and not to a listener's.
        val onAir = LiveOnAir(dawn.id, dawn.title, "أنس", Announced.Hizb(1), listeners = 3, mine = true)
        live = live.copy(part = known(onAir = listOf(onAir), coming = listOf(monday)))
        compose.waitForIdle()
        compose.onNode(hasText("بثك مباشر الآن: تلاوة الفجر", substring = true)).assertExists()
        assertEquals(0, says("ادخل البث"))
        val returns = compose.onAllNodes(hasText("عُد إلى بثك") and button)
        returns.assertCountEquals(2)
        repeat(2) { index ->
            asked.clear()
            returns[index].performScrollTo().performClick()
            assertEquals(listOf<ScheduleIntent>(ScheduleIntent.Recite(dawn.id)), asked)
        }
        // Another person's live is joined as ever, by him too.
        live = live.copy(part = known(onAir = listOf(onAir.copy(mine = false)), coming = emptyList()))
        compose.waitForIdle()
        compose.onNode(hasText("ادخل البث") and button).assertExists()
        assertEquals(0, says("عُد إلى بثك"))
    }

    // ---- Nothing at all, and not known

    @Test
    fun a_schedule_with_no_live_says_so_and_offers_nothing_to_press() {
        onDhikr(known())
        compose.onNode(hasText("البث المباشر") and heading).assertExists()
        compose.onNode(hasText("لا بث الآن")).assertExists()
        compose.onNodeWithText("لم يُعلن عن بث قادم بعد.").assertExists()
        listOf("مباشر الآن", "الكل", "ذكّرني", "أعد المحاولة").forEach { assertEquals(0, says(it), it) }
    }

    @Test
    fun with_no_connection_the_place_says_e3s_words_and_retry_asks_again() {
        onDhikr(LivePart.Unknown(Cause.Offline))
        compose.onNode(hasText("البث المباشر") and heading).assertExists()
        compose.onNodeWithText("لا نعرف مواعيد البث دون اتصال").assertExists()
        compose.onNodeWithText("نعرضها حين يعود الاتصال.").assertExists()
        compose.onNode(hasText("أعد المحاولة") and button).performClick()
        assertEquals(listOf<ScheduleIntent>(ScheduleIntent.Retry), asked)
        assertEquals(0, says("مباشر الآن"))
    }

    @Test
    fun a_service_that_does_not_answer_is_said_in_its_own_line_and_not_as_no_connection() {
        onDhikr(LivePart.Unknown(Cause.Service))
        compose.onNodeWithText("تعذّرت معرفة مواعيد البث").assertExists()
        compose.onNodeWithText("الخدمة لا تستجيب الآن ، حاول بعد قليل.").assertExists()
        assertEquals(0, says("دون اتصال"))
        compose.onNode(hasText("أعد المحاولة") and button).performClick()
        assertEquals(listOf<ScheduleIntent>(ScheduleIntent.Retry), asked)
    }

    @Test
    fun every_cause_has_words_in_the_schedules_place() {
        onDhikr(LivePart.Unknown(Cause.Offline))
        Cause.entries.forEach { cause ->
            live = live.copy(part = LivePart.Unknown(cause))
            compose.waitForIdle()
            val offline = cause == Cause.Offline || cause == Cause.Lost
            val title = if (offline) "لا نعرف مواعيد البث دون اتصال" else "تعذّرت معرفة مواعيد البث"
            compose.onNodeWithText(title).assertExists("no words for $cause")
        }
    }

    // ---- The sheet before the phone's question (X1), and the line over the page

    @Test
    fun the_sheet_says_what_the_leave_is_for_and_its_two_answers_ask_for_two_things() {
        mayNotify = false
        onDhikr(known(coming = listOf(dawn)), ScheduleUiState(asking = dawn.id))
        compose.onNode(hasText("نذكّرك قبل البث") and heading).assertExists()
        compose.onNodeWithText(WHY_THE_LEAVE).assertExists()
        compose.onNode(hasText("اسمح") and button).performClick()
        compose.onNode(hasText("ليس الآن") and button).performClick()
        assertEquals(listOf(ScheduleIntent.Allow, ScheduleIntent.NotNow), asked)

        live = live.copy(asking = null)
        compose.waitForIdle()
        compose.onAllNodesWithText("نذكّرك قبل البث").assertCountEquals(0)
    }

    @Test
    fun a_reminder_that_was_not_kept_is_said_by_itself_with_its_cause_and_a_way_to_try_again() {
        onDhikr(known(coming = listOf(dawn)), ScheduleUiState(said = ScheduleSaid.NotKept(Problem.of(Cause.Offline))))
        compose.onNode(hasText("تعذّر حفظ التذكير ، لا اتصال الآن.") and hasAnyAncestor(saidByItself)).assertExists()
        compose.onNode(hasText("أعد المحاولة") and button).performClick()
        assertEquals(listOf<ScheduleIntent>(ScheduleIntent.RetryRemind), asked)

        live = live.copy(said = ScheduleSaid.LiveBegan)
        compose.waitForIdle()
        compose.onNode(hasText("بدأ هذا البث.") and hasAnyAncestor(saidByItself)).assertExists()
        compose.onAllNodesWithText("أعد المحاولة").assertCountEquals(0)
        live = live.copy(said = ScheduleSaid.LiveGone)
        compose.waitForIdle()
        compose.onNode(hasText("لم يعد هذا البث في المواعيد.") and hasAnyAncestor(saidByItself)).assertExists()
        live = live.copy(said = ScheduleSaid.NeedsAccount)
        compose.waitForIdle()
        compose.onNode(hasText("التذكير يحتاج حسابًا.") and hasAnyAncestor(saidByItself)).assertExists()
    }

    // ---- Sizes

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun at_the_largest_text_on_the_narrowest_phone_everything_is_inside_the_screen_and_reached() {
        textScale = LARGEST
        onDhikr(known(listOf(evening), listOf(later)))
        val screen = compose.onNode(isRoot()).getBoundsInRoot().rect()
        val listenLater = "الاستماع من هنا يأتي في إصدار قادم."
        listOf("البث المباشر", "تلاوة المساء", "ادخل البث", listenLater, "القادم", later.title).forEach { words ->
            val place = compose.onNode(hasText(words)).performScrollTo().getBoundsInRoot().rect()
            assertTrue(place.left >= screen.left && place.right <= screen.right, "«$words» leaves the screen: $place")
        }
        compose.onNode(hasText("الكل") and button).performScrollTo().performClick()
        assertEquals(ScheduleIntent.OpenAll, asked.last())
        compose.onAllNodes(hasScrollAction()).assertCountEquals(1)
    }

    // ---- The page of every live

    @Test
    fun the_page_of_every_live_lists_them_all_on_air_first_with_what_each_recites_and_when_it_repeats() {
        onThePageOfEveryLive(known(listOf(evening), listOf(dawn, monday, friday, later, range)))
        compose.onNode(hasText("مواعيد البث") and heading).assertExists()
        // On air: no bell, and its line begins with the pill's words.
        val now = compose.onNode(hasText("تلاوة المساء"))
        now.assert(hasText("مباشر الآن ، القارئ: ⁨أحمد⁩") and hasText("الحزب ٣"))
        assertEquals(0, compose.onAllNodes(hasText("تلاوة المساء") and switch).fetchSemanticsNodes().size)

        compose.onNode(hasText("تلاوة الفجر") and switch).assert(hasText("الحزب ١ ، يتكرر: كل يوم"))
        compose.onNode(hasText("تلاوة الجمعة") and switch)
            .assert(hasText("الجمعة ٨ يناير ٨:٠٠ م ، القارئ: ⁨فاطمة⁩") and hasText("سورة الكهف ، يتكرر: الجمعة"))
        compose.onNode(hasText(later.title) and switch).performScrollTo()
            .assert(hasText("الجزء ٣٠ ، يتكرر: السبت ، الاثنين ، الخميس"))
        // A reciter with no name: the line says when, and nothing of who.
        val unnamed = compose.onNode(hasText("آيات الصيام") and switch).performScrollTo()
        unnamed.assert(hasText("الخميس ٢١ يناير ٩:٠٠ م") and hasText("من البقرة ١٨٣ إلى البقرة ١٨٧"))
        unnamed.performClick()
        assertEquals(ScheduleIntent.Remind(range.id, on = true, mayNotify = true), asked.last())

        compose.onNodeWithContentDescription("رجوع").performClick()
        assertEquals(ScheduleIntent.Back, asked.last())
    }

    @Test
    fun the_page_of_every_live_says_when_there_is_none_and_when_it_cannot_know() {
        onThePageOfEveryLive(known())
        compose.onNodeWithText("لا بث الآن").assertExists()
        compose.onAllNodes(switch).assertCountEquals(0)

        live = live.copy(part = LivePart.Unknown(Cause.Offline))
        compose.waitForIdle()
        compose.onNodeWithText("لا نعرف مواعيد البث دون اتصال").assertExists()
        compose.onNode(hasText("أعد المحاولة") and button).performClick()
        assertEquals(ScheduleIntent.Retry, asked.last())

        // Reached in a build with no service, which has no way to it: its bar, and nothing under it.
        live = live.copy(part = LivePart.NotHere)
        compose.waitForIdle()
        compose.onNodeWithText("مواعيد البث").assertExists()
        (LIVE_WORDS - setOf("البث", "مواعيد")).forEach { assertEquals(0, says(it), it) }
    }

    private companion object {
        /** A Friday, at nine in the evening. */
        val NOW: Instant = Instant.parse("2027-01-01T21:00:00Z")

        val evening = LiveOnAir(LiveId("evening"), "تلاوة المساء", "أحمد", Announced.Hizb(3), listeners = 1420)
        val dawn = LiveToCome(
            id = LiveId("dawn"),
            title = "تلاوة الفجر",
            reciter = "أنس",
            announced = Announced.Hizb(1),
            at = NOW + 9.hours,
            repeat = Repeat.Daily,
            soon = false,
            reminded = false,
        )
        val monday = dawn.copy(
            id = LiveId("monday"),
            title = "تلاوة: سورة يس",
            reciter = "يوسف",
            announced = Announced.Surah("يس"),
            at = NOW + 2.days + 22.hours,
            repeat = Repeat.Once,
        )
        val friday = dawn.copy(
            id = LiveId("friday"),
            title = "تلاوة الجمعة",
            reciter = "فاطمة",
            announced = Announced.Surah("الكهف"),
            at = NOW + 6.days + 23.hours,
            repeat = Repeat.OnDays(setOf(Weekday.Friday)),
        )
        val later = dawn.copy(
            id = LiveId("later"),
            title = "تلاوة الصباح والمساء من سورة البقرة إلى آخر سورة آل عمران",
            reciter = "عبد الرحمن بن عبد العزيز الأول",
            announced = Announced.Juz(30),
            at = NOW + 16.days,
            repeat = Repeat.OnDays(setOf(Weekday.Monday, Weekday.Thursday, Weekday.Saturday)),
        )
        val range = dawn.copy(
            id = LiveId("range"),
            title = "آيات الصيام",
            reciter = null,
            announced = Announced.Range("البقرة", 183, "البقرة", 187),
            at = NOW + 20.days,
            repeat = Repeat.Once,
        )
        val soon = dawn.copy(
            id = LiveId("soon"),
            title = "تلاوة المساء",
            at = NOW + 8.minutes,
            repeat = Repeat.Once,
            soon = true,
        )

        /** Every word the live's part can put on a page: none of them is on a page with no service. */
        val LIVE_WORDS = listOf(
            "البث", "مباشر", "القادم", "هذا الأسبوع", "الكل", "ذكّرني", "التذكير", "مواعيد", "أعد المحاولة",
            "القارئ", "يستمع", "الإشعارات", "بث جديد", "حساب", "دخول",
        )

        const val WHAT_IT_BRINGS =
            "يصلك تنبيه قبل موعده بقليل ، وآخر حين يبدأ. الاستماع من التطبيق يأتي في إصدار قادم."
        const val WHY_THE_LEAVE = "نحتاج إذن الإشعارات لنرسل لك تذكيرًا قبل موعده بقليل ، وآخر حين يبدأ."

        /** Every word a button of a live's card may have. */
        val CARD_BUTTONS = setOf("استمع", "أوقف", "أعد المحاولة", "اسمح", "ادخل البث", "افتح البث")

        /** A part of each line that says why a live is not heard. */
        val WHY = listOf("تعذّر وصل", "توقّف صوت", "هاتف آخر", "الأجهزة المجاورة", "أُخرجت")

        const val TARGET = 48f
        const val LARGEST = 2f
    }
}
