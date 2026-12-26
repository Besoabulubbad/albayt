package app.albayt.feature.dhikr

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.component.ChoiceButton
import app.albayt.core.designsystem.component.ComingLiveCard
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.LiveBlocks
import app.albayt.core.designsystem.component.LiveCard
import app.albayt.core.designsystem.component.LocalReducedMotion
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.NoticeCard
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.SheetAnswers
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.component.Toast
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.live.LiveId
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.ui.NamedLine
import app.albayt.core.ui.ProblemButton
import app.albayt.core.ui.words
import app.albayt.feature.dhikr.resources.Res
import app.albayt.feature.dhikr.resources.live_all
import app.albayt.feature.dhikr.resources.live_began
import app.albayt.feature.dhikr.resources.live_bell_off
import app.albayt.feature.dhikr.resources.live_bell_on
import app.albayt.feature.dhikr.resources.live_blocked_text
import app.albayt.feature.dhikr.resources.live_gone
import app.albayt.feature.dhikr.resources.live_kept_text
import app.albayt.feature.dhikr.resources.live_kept_title
import app.albayt.feature.dhikr.resources.live_leave_allow
import app.albayt.feature.dhikr.resources.live_leave_later
import app.albayt.feature.dhikr.resources.live_leave_text
import app.albayt.feature.dhikr.resources.live_leave_title
import app.albayt.feature.dhikr.resources.live_next
import app.albayt.feature.dhikr.resources.live_next_one
import app.albayt.feature.dhikr.resources.live_no_way_in
import app.albayt.feature.dhikr.resources.live_none_text
import app.albayt.feature.dhikr.resources.live_none_title
import app.albayt.feature.dhikr.resources.live_not_kept
import app.albayt.feature.dhikr.resources.live_now
import app.albayt.feature.dhikr.resources.live_offline_text
import app.albayt.feature.dhikr.resources.live_offline_title
import app.albayt.feature.dhikr.resources.live_remind
import app.albayt.feature.dhikr.resources.live_remind_undo
import app.albayt.feature.dhikr.resources.live_reminded
import app.albayt.feature.dhikr.resources.live_retry
import app.albayt.feature.dhikr.resources.live_section
import app.albayt.feature.dhikr.resources.live_unknown_title
import app.albayt.feature.dhikr.resources.live_week
import org.jetbrains.compose.resources.stringResource

/**
 * The live's part of ذِكر, under the two cards (design v10 W2, W2b, W2c, E3), by what the schedule says:
 *
 * - **Not here** (a build with no service): nothing, as the page has been.
 * - **On its way:** nothing at first, then grey blocks in the part's shape.
 * - **A live on air (W2):** «البث المباشر» with the pill «مباشر الآن»; the live's card; then «القادم» with «الكل», and
 *   the next live as a row with its bell.
 * - **None on air, one to come (W2b):** «البث القادم» and that live's card with «ذكّرني»; then «هذا الأسبوع» with
 *   «الكل», and the week's other lives as rows.
 * - **None on air and none to come:** «البث المباشر», and a card that says so.
 * - **Not known, no connection (E3):** «البث المباشر», «لا نعرف مواعيد البث دون اتصال», «أعد المحاولة».
 * - **Not known, another cause:** «البث المباشر», «تعذّرت معرفة مواعيد البث» with the cause's own line and its button.
 *
 * And, whatever the schedule says:
 *
 * - **The live's card has no way in yet.** «استمع» and «انضم للبث» lead to the live's sound and its own screen,
 *   which come with the next pieces: a button that leads nowhere is not drawn, and the card says «الاستماع والدخول
 *   قريبًا» in their place.
 * - **«ذكّرني»** is the card's button for the next live and the bell of a row for the others; a row is its bell's
 *   switch, whole. The choice shown is the service's. A choice on its way holds the card's button still.
 * - **While a reminder is asked for, a card under the part says what that is today:** the choice is kept, and the
 *   notice itself is not sent yet. Where the phone does not let the app notify ([mayNotify] off), it says so too,
 *   with «افتح الإعدادات».
 */
@Composable
internal fun LiveSection(
    state: ScheduleUiState,
    onIntent: (ScheduleIntent) -> Unit,
    mayNotify: Boolean,
    still: Boolean,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    when (val part = state.part) {
        LivePart.NotHere -> Unit
        LivePart.Loading -> if (rememberLoadingBlocksShown(true)) LiveBlocks()
        is LivePart.Unknown -> {
            PlainHeader(stringResource(Res.string.live_section))
            UnknownCard(part.cause, onIntent)
        }
        is LivePart.Known -> {
            KnownPart(part, state.busy, format, onIntent, mayNotify, still)
            if (part.coming.any { it.reminded }) KeptCard(mayNotify, onIntent)
        }
    }
}

@Composable
private fun KnownPart(
    part: LivePart.Known,
    busy: Set<LiveId>,
    format: AppFormatter,
    onIntent: (ScheduleIntent) -> Unit,
    mayNotify: Boolean,
    still: Boolean,
) {
    val all = stringResource(Res.string.live_all)
    val openAll = { onIntent(ScheduleIntent.OpenAll) }
    val next = part.coming.firstOrNull()
    when {
        part.onAir.isNotEmpty() -> {
            SectionHeader(
                stringResource(Res.string.live_section),
                Modifier.heightIn(min = Size.tapTarget),
                onAir = stringResource(Res.string.live_now),
                still = still,
            )
            part.onAir.forEach { live -> OnAirCard(live, format) }
            if (next != null) {
                SectionHeader(stringResource(Res.string.live_next), link = all, onLink = openAll)
                RowList { ComingRow(next, part, format, onIntent, mayNotify) }
            }
        }
        next != null -> {
            // The week's other lives; the rest are a press away, behind «الكل».
            val week = part.coming.drop(1).filter { live ->
                live.at?.let { liveWhen(it, part.now, part.zone).thisWeek } ?: true
            }.take(WEEK_ROWS)
            val more = part.coming.size > 1
            if (week.isEmpty() && more) {
                SectionHeader(stringResource(Res.string.live_next_one), link = all, onLink = openAll)
            } else {
                PlainHeader(stringResource(Res.string.live_next_one))
            }
            ComingLiveCard(
                title = next.title,
                line = comingLine(next, part.now, part.zone, format, withAway = true),
                modifier = Modifier.padding(horizontal = Space.screenGutter),
            ) {
                ChoiceButton(
                    label = stringResource(if (next.reminded) Res.string.live_reminded else Res.string.live_remind),
                    on = next.reminded,
                    onClick = { onIntent(ScheduleIntent.Remind(next.id, !next.reminded, mayNotify)) },
                    icon = AppIcon.Reminders,
                    undoes = stringResource(Res.string.live_remind_undo),
                    enabled = next.id !in busy,
                )
            }
            if (week.isNotEmpty()) {
                SectionHeader(stringResource(Res.string.live_week), link = all, onLink = openAll)
                RowList {
                    week.forEachIndexed { index, live ->
                        if (index > 0) Divider()
                        ComingRow(live, part, format, onIntent, mayNotify)
                    }
                }
            }
        }
        else -> {
            PlainHeader(stringResource(Res.string.live_section))
            NoticeCard(
                stringResource(Res.string.live_none_title),
                stringResource(Res.string.live_none_text),
                Modifier.padding(horizontal = Space.screenGutter),
            )
        }
    }
}

/** A section's head with nothing to press at its end, as tall as one that has «الكل», so the sections stay level. */
@Composable
private fun PlainHeader(title: String) = SectionHeader(title, Modifier.heightIn(min = Size.tapTarget))

/** The card of a live on air (W2), with no way in yet. */
@Composable
internal fun OnAirCard(live: LiveOnAir, format: AppFormatter) {
    LiveCard(
        reciter = reciterLine(live.reciter, format),
        title = live.title,
        modifier = Modifier.padding(horizontal = Space.screenGutter).padding(bottom = Space.cardGap),
        line = announcedLine(live.announced, format),
        listeners = format.number(live.listeners),
        listenersSaid = listenersSaid(live.listeners, format),
        note = stringResource(Res.string.live_no_way_in),
    )
}

/** A live to come as a row (W2's «القادم», W2b's «هذا الأسبوع»): its title, when and who, and its bell. */
@Composable
internal fun ComingRow(
    live: LiveToCome,
    part: LivePart.Known,
    format: AppFormatter,
    onIntent: (ScheduleIntent) -> Unit,
    mayNotify: Boolean,
    note: String? = null,
) {
    ListRow(
        title = live.title,
        subtitle = comingLine(live, part.now, part.zone, format, withAway = false),
        note = note,
        strongTitle = true,
        trailing = RowTrailing.Bell(
            on = live.reminded,
            onChange = { on -> onIntent(ScheduleIntent.Remind(live.id, on, mayNotify)) },
            onLabel = stringResource(Res.string.live_bell_on),
            offLabel = stringResource(Res.string.live_bell_off),
            inAccent = true,
        ),
    )
}

/**
 * The card in the schedule's place while it cannot be known. With no connection it is E3's own; for any other cause
 * it says the cause's line, and offers «أعد المحاولة» where trying again can help.
 */
@Composable
internal fun UnknownCard(cause: Cause, onIntent: (ScheduleIntent) -> Unit) {
    val sides = Modifier.padding(horizontal = Space.screenGutter)
    val retry = { onIntent(ScheduleIntent.Retry) }
    if (cause == Cause.Offline || cause == Cause.Lost) {
        NoticeCard(
            stringResource(Res.string.live_offline_title),
            stringResource(Res.string.live_offline_text),
            sides,
            stringResource(Res.string.live_retry),
            retry,
        )
    } else {
        val words = Problem.of(cause).words()
        NoticeCard(
            stringResource(Res.string.live_unknown_title),
            words?.body.orEmpty(),
            sides,
            words?.action(ProblemButton.Retry),
            retry,
        )
    }
}

/**
 * Under the part while a reminder is asked for: the choice is kept, and no build sends a live's reminder yet (ADR
 * 0054, amended: "Not carried out by this: the live's reminders"), so the page says so and promises nothing. Where
 * the phone does not let the app notify ([mayNotify] off) it is said under the errors' own line for that leave,
 * with its button.
 */
@Composable
internal fun KeptCard(mayNotify: Boolean, onIntent: (ScheduleIntent) -> Unit) {
    val sides = Modifier.padding(horizontal = Space.screenGutter)
    Spacer(Modifier.height(Space.cardGap))
    if (mayNotify) {
        NoticeCard(stringResource(Res.string.live_kept_title), stringResource(Res.string.live_kept_text), sides)
    } else {
        val words = NamedLine.NotificationsOff.lines.words()
        NoticeCard(
            words.line,
            stringResource(Res.string.live_blocked_text),
            sides,
            words.action(ProblemButton.OpenSettings),
            { onIntent(ScheduleIntent.OpenNotifySettings) },
        )
    }
}

/**
 * The sheet before the phone's own question about notifications (X1), over the page: «اسمح» keeps the choice and
 * opens that question; «ليس الآن», the scrim and Back keep nothing, so it can be asked again. Its words are not the
 * board's, which promise a reminder: no build sends one yet, and the sheet says so.
 */
@Composable
internal fun LeaveSheet(state: ScheduleUiState, onIntent: (ScheduleIntent) -> Unit, still: Boolean) {
    ModalSheet(
        visible = state.asking != null,
        onDismiss = { onIntent(ScheduleIntent.NotNow) },
        reducedMotion = still || LocalReducedMotion.current,
        actions = {
            SheetAnswers(
                first = stringResource(Res.string.live_leave_allow),
                onFirst = { onIntent(ScheduleIntent.Allow) },
                second = stringResource(Res.string.live_leave_later),
                onSecond = { onIntent(ScheduleIntent.NotNow) },
            )
        },
    ) {
        SheetText(
            title = stringResource(Res.string.live_leave_title),
            text = stringResource(Res.string.live_leave_text),
        )
    }
}

/** The one line over the page after a press, at its foot: said by itself to a screen reader when it comes. */
@Composable
internal fun BoxScope.SaidLine(said: ScheduleSaid?, onIntent: (ScheduleIntent) -> Unit) {
    if (said == null) return
    val words = (said as? ScheduleSaid.NotKept)?.problem?.words()
    val text = when (said) {
        is ScheduleSaid.NotKept -> stringResource(Res.string.live_not_kept, words?.body.orEmpty())
        ScheduleSaid.LiveGone -> stringResource(Res.string.live_gone)
        ScheduleSaid.LiveBegan -> stringResource(Res.string.live_began)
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
            onAction = if (retry != null) ({ onIntent(ScheduleIntent.RetryRemind) }) else null,
        )
    }
}

/** W2b draws two rows under «هذا الأسبوع»; the page shows up to this many, and «الكل» the rest. */
private const val WEEK_ROWS = 4
