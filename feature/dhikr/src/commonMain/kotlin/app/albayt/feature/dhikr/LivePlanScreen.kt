package app.albayt.feature.dhikr

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.Chip
import app.albayt.core.designsystem.component.LocalReducedMotion
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.NameField
import app.albayt.core.designsystem.component.NoticeCard
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.SegmentedControl
import app.albayt.core.designsystem.component.SheetAnswers
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.component.Stepper
import app.albayt.core.designsystem.component.Toast
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.component.WarningLine
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.live.Weekday
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.ui.ProblemButton
import app.albayt.core.ui.words
import app.albayt.feature.dhikr.resources.Res
import app.albayt.feature.dhikr.resources.dhikr_back
import app.albayt.feature.dhikr.resources.live_hizb
import app.albayt.feature.dhikr.resources.live_juz
import app.albayt.feature.dhikr.resources.live_surah
import app.albayt.feature.dhikr.resources.plan_begin_where
import app.albayt.feature.dhikr.resources.plan_begun
import app.albayt.feature.dhikr.resources.plan_cancel
import app.albayt.feature.dhikr.resources.plan_cancel_no
import app.albayt.feature.dhikr.resources.plan_cancel_text
import app.albayt.feature.dhikr.resources.plan_cancel_text_near
import app.albayt.feature.dhikr.resources.plan_cancel_title
import app.albayt.feature.dhikr.resources.plan_cancel_yes
import app.albayt.feature.dhikr.resources.plan_daily
import app.albayt.feature.dhikr.resources.plan_days
import app.albayt.feature.dhikr.resources.plan_days_note
import app.albayt.feature.dhikr.resources.plan_gone
import app.albayt.feature.dhikr.resources.plan_hizb
import app.albayt.feature.dhikr.resources.plan_hour_said
import app.albayt.feature.dhikr.resources.plan_juz
import app.albayt.feature.dhikr.resources.plan_later
import app.albayt.feature.dhikr.resources.plan_less_day
import app.albayt.feature.dhikr.resources.plan_less_hizb
import app.albayt.feature.dhikr.resources.plan_less_hour
import app.albayt.feature.dhikr.resources.plan_less_juz
import app.albayt.feature.dhikr.resources.plan_less_minute
import app.albayt.feature.dhikr.resources.plan_less_surah
import app.albayt.feature.dhikr.resources.plan_minute_value
import app.albayt.feature.dhikr.resources.plan_more_day
import app.albayt.feature.dhikr.resources.plan_more_hizb
import app.albayt.feature.dhikr.resources.plan_more_hour
import app.albayt.feature.dhikr.resources.plan_more_juz
import app.albayt.feature.dhikr.resources.plan_more_minute
import app.albayt.feature.dhikr.resources.plan_more_surah
import app.albayt.feature.dhikr.resources.plan_name
import app.albayt.feature.dhikr.resources.plan_name_hint
import app.albayt.feature.dhikr.resources.plan_name_long
import app.albayt.feature.dhikr.resources.plan_name_note
import app.albayt.feature.dhikr.resources.plan_needs_account
import app.albayt.feature.dhikr.resources.plan_next
import app.albayt.feature.dhikr.resources.plan_no_begin
import app.albayt.feature.dhikr.resources.plan_not_a_reciter
import app.albayt.feature.dhikr.resources.plan_not_cancelled
import app.albayt.feature.dhikr.resources.plan_not_set
import app.albayt.feature.dhikr.resources.plan_not_yours
import app.albayt.feature.dhikr.resources.plan_now
import app.albayt.feature.dhikr.resources.plan_once
import app.albayt.feature.dhikr.resources.plan_passed
import app.albayt.feature.dhikr.resources.plan_refused
import app.albayt.feature.dhikr.resources.plan_repeat
import app.albayt.feature.dhikr.resources.plan_repeat_note
import app.albayt.feature.dhikr.resources.plan_save
import app.albayt.feature.dhikr.resources.plan_set
import app.albayt.feature.dhikr.resources.plan_surah
import app.albayt.feature.dhikr.resources.plan_surah_number
import app.albayt.feature.dhikr.resources.plan_title_mine
import app.albayt.feature.dhikr.resources.plan_title_new
import app.albayt.feature.dhikr.resources.plan_what
import app.albayt.feature.dhikr.resources.plan_when
import app.albayt.feature.dhikr.resources.plan_zone
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringResource

/**
 * «بث جديد» (design v10 S1), stateless; and the page of a live its person set. What the board draws is the title,
 * «ماذا ستقرأ؟» with its segments and its stepper, «العنوان», «الموعد» and «يتكرر». What it does not draw is ours
 * (docs/design-requests.md, "Decided, not asked"):
 *
 * - **The day and the hour are three steppers,** the board's own piece for a value that moves by one: the day
 *   («اليوم», «غدًا», then the weekday and its date), the hour, and the minute by fives. They are the phone's own
 *   clock, and a line under them says so.
 * - **The weekdays are seven chips,** from Saturday, shown only for «أيام محددة».
 * - **«من آية إلى آية» and «المشرفون» are not here.** No picker is drawn for a range's two ends; and the list of
 *   moderators gives nobody a tool until a live has people in it.
 * - **«الآن» and «لاحقًا»** stand under «الموعد» in a build that holds a live's sound, for a live that is not set yet.
 *   With «الآن» there is no day, no hour and no repeat to choose. In a build with no sound neither is here, nothing
 *   begins a live, and one plain line says so over the button.
 * - **Its foot** is one button, off until the plan is whole: «حدّد الموعد», or with «الآن» the board's «التالي: فحص
 *   الصوت». On a live's own page it is «احفظ التغيير», with «ألغِ هذا البث» under it, which asks first.
 * - **A live that is gone** has nothing to change: the page says so, and holds nothing else.
 *
 * With [still], whatever moves is held still: so do the theme's reduced motion and the pictures.
 */
@Composable
fun LivePlanScreen(
    state: LivePlanUiState,
    onIntent: (LivePlanIntent) -> Unit,
    modifier: Modifier = Modifier,
    still: Boolean = false,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    Box(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
        Column(Modifier.fillMaxSize()) {
            TopBar(
                title = stringResource(
                    if (state.live == null) Res.string.plan_title_new else Res.string.plan_title_mine,
                ),
                back = TopBarBack(stringResource(Res.string.dhikr_back)) { onIntent(LivePlanIntent.Back) },
            )
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.s24)) {
                when {
                    state.gone -> NoticeCard(
                        stringResource(Res.string.plan_gone),
                        "",
                        Modifier.padding(horizontal = Space.screenGutter).padding(top = Space.s12),
                    )
                    state.ready -> Form(state, format, onIntent)
                }
            }
        }
        PlanSaidLine(state.said.takeUnless { state.gone }, onIntent)
        CancelSheet(state, onIntent, still)
    }
}

@Composable
private fun Form(state: LivePlanUiState, format: AppFormatter, onIntent: (LivePlanIntent) -> Unit) {
    val sides = Modifier.padding(horizontal = Space.screenGutter)
    val between = Arrangement.spacedBy(Space.s8)
    SectionHeader(stringResource(Res.string.plan_what), Modifier.sectionSpace())
    Column(sides, verticalArrangement = between) {
        SegmentedControl(
            options = KINDS.map { stringResource(it.word()) },
            selected = KINDS.indexOf(state.kind),
            onSelect = { onIntent(LivePlanIntent.Kind(KINDS[it])) },
            modifier = Modifier.fillMaxWidth(),
        )
        Stepper(
            value = portionWords(state, format),
            onLess = { onIntent(LivePlanIntent.Step(-1)) }.takeIf { state.number > 1 },
            onMore = { onIntent(LivePlanIntent.Step(1)) }.takeIf { state.number < state.lastNumber },
            lessLabel = stringResource(state.kind.less()),
            moreLabel = stringResource(state.kind.more()),
        )
    }
    SectionHeader(stringResource(Res.string.plan_name), Modifier.sectionSpace())
    NameField(
        value = state.title,
        onValueChange = { onIntent(LivePlanIntent.Title(it)) },
        placeholder = stringResource(Res.string.plan_name_hint),
        // The board's `.field` keeps ten under itself.
        modifier = sides.padding(bottom = Space.s10),
        note = if (state.titleTooLong) {
            stringResource(Res.string.plan_name_long, format.digits(state.longest))
        } else {
            stringResource(Res.string.plan_name_note)
        },
        refusing = state.titleTooLong,
    )
    SectionHeader(stringResource(Res.string.plan_when), Modifier.sectionSpace())
    if (state.begins && state.live == null) {
        SegmentedControl(
            options = listOf(stringResource(Res.string.plan_now), stringResource(Res.string.plan_later)),
            selected = if (state.atOnce) 0 else 1,
            onSelect = { onIntent(LivePlanIntent.AtOnce(now = it == 0)) },
            modifier = sides.fillMaxWidth().padding(bottom = Space.s8),
        )
    }
    if (!state.atOnce) Later(state, format, onIntent)
    Column(sides.padding(top = Space.s16), verticalArrangement = Arrangement.spacedBy(Space.s12)) {
        when {
            !state.begins -> Caption(stringResource(Res.string.plan_no_begin))
            !state.atOnce -> Caption(stringResource(Res.string.plan_begin_where))
        }
        Button(
            text = stringResource(
                when {
                    state.live != null -> Res.string.plan_save
                    state.atOnce -> Res.string.plan_next
                    else -> Res.string.plan_set
                },
            ),
            onClick = { onIntent(LivePlanIntent.Submit) },
            modifier = Modifier.fillMaxWidth(),
            enabled = state.whole && !state.busy,
        )
        if (state.live != null) {
            Button(
                text = stringResource(Res.string.plan_cancel),
                onClick = { onIntent(LivePlanIntent.AskCancel) },
                modifier = Modifier.fillMaxWidth(),
                kind = ButtonKind.Danger,
                enabled = !state.busy,
            )
        }
    }
}

/** The room above and below a part's title (the board's `.sec`): the title belongs to what is under it. */
private fun Modifier.sectionSpace(): Modifier = padding(top = Space.s8, bottom = Space.s6)

/** A live for a later hour: its day, its hour and its minute, and whether it repeats. */
@Composable
private fun Later(state: LivePlanUiState, format: AppFormatter, onIntent: (LivePlanIntent) -> Unit) {
    val sides = Modifier.padding(horizontal = Space.screenGutter)
    val between = Arrangement.spacedBy(Space.s8)
    Column(sides, verticalArrangement = between) {
        Hour(state, format, onIntent)
        Caption(stringResource(Res.string.plan_zone))
        if (state.passed) {
            WarningLine(
                stringResource(Res.string.plan_passed),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
    SectionHeader(stringResource(Res.string.plan_repeat), Modifier.sectionSpace())
    Column(sides, verticalArrangement = between) { Repeats(state, onIntent) }
}

/** The day, the hour and the minute, each a stepper that stops at its ends. */
@Composable
private fun Hour(state: LivePlanUiState, format: AppFormatter, onIntent: (LivePlanIntent) -> Unit) {
    val last = state.today.plus(DatePeriod(days = DAYS_AHEAD))
    Stepper(
        value = dayWord(planDay(state.day, state.today), format),
        onLess = { onIntent(LivePlanIntent.Day(-1)) }.takeIf { state.day > state.today },
        onMore = { onIntent(LivePlanIntent.Day(1)) }.takeIf { state.day < last },
        lessLabel = stringResource(Res.string.plan_less_day),
        moreLabel = stringResource(Res.string.plan_more_day),
    )
    val clock = format.clock(state.hour, state.minute)
    Stepper(
        value = clock,
        onLess = { onIntent(LivePlanIntent.Hour(-1)) }.takeIf { state.hour > 0 },
        onMore = { onIntent(LivePlanIntent.Hour(1)) }.takeIf { state.hour < LAST_HOUR },
        lessLabel = stringResource(Res.string.plan_less_hour),
        moreLabel = stringResource(Res.string.plan_more_hour),
        said = stringResource(Res.string.plan_hour_said, clock),
    )
    Stepper(
        value = stringResource(Res.string.plan_minute_value, format.digits(state.minute)),
        onLess = { onIntent(LivePlanIntent.Minute(-1)) }.takeIf { state.minute > 0 },
        onMore = { onIntent(LivePlanIntent.Minute(1)) }.takeIf { state.minute < LAST_MINUTE },
        lessLabel = stringResource(Res.string.plan_less_minute),
        moreLabel = stringResource(Res.string.plan_more_minute),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Repeats(state: LivePlanUiState, onIntent: (LivePlanIntent) -> Unit) {
    SegmentedControl(
        options = REPEATS.map { stringResource(it.word()) },
        selected = REPEATS.indexOf(state.repeat),
        onSelect = { onIntent(LivePlanIntent.Repeats(REPEATS[it])) },
        modifier = Modifier.fillMaxWidth(),
    )
    if (state.repeat == RepeatKind.Days) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Space.s8),
            verticalArrangement = Arrangement.spacedBy(Space.s8),
        ) {
            WEEK.forEach { day ->
                Chip(
                    stringResource(day.word()),
                    selected = day in state.days,
                    onClick = { onIntent(LivePlanIntent.Weekly(day)) },
                )
            }
        }
        Caption(stringResource(Res.string.plan_days_note))
    }
    if (state.repeat != RepeatKind.Once) Caption(stringResource(Res.string.plan_repeat_note))
}

@Composable
private fun Caption(text: String) =
    BasicText(text, style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted))

/** «الحزب ٣», «الجزء ٣٠», «سورة الكهف»; a surah whose name cannot be read is said by its number. */
@Composable
private fun portionWords(state: LivePlanUiState, format: AppFormatter): String = when (state.kind) {
    PortionKind.Hizb -> stringResource(Res.string.live_hizb, format.digits(state.number))
    PortionKind.Juz -> stringResource(Res.string.live_juz, format.digits(state.number))
    PortionKind.Surah -> state.surah?.let { stringResource(Res.string.live_surah, format.surah(it)) }
        ?: stringResource(Res.string.plan_surah_number, format.digits(state.number))
}

/** The question before a live is taken off the schedule. «تراجع», the scrim and Back leave it where it is. */
@Composable
private fun CancelSheet(state: LivePlanUiState, onIntent: (LivePlanIntent) -> Unit, still: Boolean) {
    ModalSheet(
        visible = state.cancelling,
        onDismiss = { onIntent(LivePlanIntent.Keep) },
        reducedMotion = still || LocalReducedMotion.current,
        actions = {
            SheetAnswers(
                first = stringResource(Res.string.plan_cancel_yes),
                onFirst = { onIntent(LivePlanIntent.Cancel) },
                second = stringResource(Res.string.plan_cancel_no),
                onSecond = { onIntent(LivePlanIntent.Keep) },
            )
        },
    ) {
        SheetText(
            title = stringResource(Res.string.plan_cancel_title),
            text = stringResource(if (state.near) Res.string.plan_cancel_text_near else Res.string.plan_cancel_text),
        )
    }
}

/** The one line over the page after a press, at its foot: said by itself to a screen reader when it comes. */
@Composable
private fun BoxScope.PlanSaidLine(said: PlanSaid?, onIntent: (LivePlanIntent) -> Unit) {
    if (said == null) return
    val problem = (said as? PlanSaid.NotSet)?.problem ?: (said as? PlanSaid.NotCancelled)?.problem
    val words = problem?.words()
    val text = when (said) {
        is PlanSaid.NotSet -> stringResource(Res.string.plan_not_set, words?.body.orEmpty())
        is PlanSaid.NotCancelled -> stringResource(Res.string.plan_not_cancelled, words?.body.orEmpty())
        PlanSaid.HourPassed -> stringResource(Res.string.plan_passed)
        PlanSaid.NotAReciter -> stringResource(Res.string.plan_not_a_reciter)
        PlanSaid.NotYours -> stringResource(Res.string.plan_not_yours)
        PlanSaid.Begun -> stringResource(Res.string.plan_begun)
        PlanSaid.Gone -> stringResource(Res.string.plan_gone)
        PlanSaid.NeedsAccount -> stringResource(Res.string.plan_needs_account)
        PlanSaid.Refused -> stringResource(Res.string.plan_refused)
    }
    val retry = words?.action(ProblemButton.Retry)
    Box(Modifier.align(Alignment.BottomCenter)) {
        Toast(
            text,
            modifier = Modifier
                .padding(start = Space.s14, end = Space.s14, bottom = Space.s12)
                .semantics { liveRegion = LiveRegionMode.Polite },
            icon = AppIcon.Warning,
            action = retry,
            onAction = if (retry != null) ({ onIntent(LivePlanIntent.Retry) }) else null,
        )
    }
}

private fun PortionKind.word() = when (this) {
    PortionKind.Hizb -> Res.string.plan_hizb
    PortionKind.Juz -> Res.string.plan_juz
    PortionKind.Surah -> Res.string.plan_surah
}

private fun PortionKind.less() = when (this) {
    PortionKind.Hizb -> Res.string.plan_less_hizb
    PortionKind.Juz -> Res.string.plan_less_juz
    PortionKind.Surah -> Res.string.plan_less_surah
}

private fun PortionKind.more() = when (this) {
    PortionKind.Hizb -> Res.string.plan_more_hizb
    PortionKind.Juz -> Res.string.plan_more_juz
    PortionKind.Surah -> Res.string.plan_more_surah
}

private fun RepeatKind.word() = when (this) {
    RepeatKind.Once -> Res.string.plan_once
    RepeatKind.Daily -> Res.string.plan_daily
    RepeatKind.Days -> Res.string.plan_days
}

private val KINDS = PortionKind.entries
private val REPEATS = RepeatKind.entries

/** The week as an Arabic calendar writes it, from Saturday. */
private val WEEK = listOf(
    Weekday.Saturday,
    Weekday.Sunday,
    Weekday.Monday,
    Weekday.Tuesday,
    Weekday.Wednesday,
    Weekday.Thursday,
    Weekday.Friday,
)

private const val LAST_HOUR = 23
private const val LAST_MINUTE = 55

/** How far ahead the day's stepper goes: the view model's own bound. */
private const val DAYS_AHEAD = 60
