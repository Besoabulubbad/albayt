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
import app.albayt.core.designsystem.component.LiveAct
import app.albayt.core.designsystem.component.LiveBlocks
import app.albayt.core.designsystem.component.LiveCard
import app.albayt.core.designsystem.component.LocalReducedMotion
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.NoticeCard
import app.albayt.core.designsystem.component.ReciterStrip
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
import app.albayt.core.domain.LiveHeard
import app.albayt.core.domain.WhyNotHeard
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.HeardNow
import app.albayt.core.ui.NamedLine
import app.albayt.core.ui.ProblemButton
import app.albayt.core.ui.SoundLine
import app.albayt.core.ui.onCard
import app.albayt.core.ui.soundFailed
import app.albayt.core.ui.words
import app.albayt.feature.dhikr.resources.Res
import app.albayt.feature.dhikr.resources.live_all
import app.albayt.feature.dhikr.resources.live_began
import app.albayt.feature.dhikr.resources.live_bell_off
import app.albayt.feature.dhikr.resources.live_bell_on
import app.albayt.feature.dhikr.resources.live_blocked_text
import app.albayt.feature.dhikr.resources.live_gone
import app.albayt.feature.dhikr.resources.live_enter
import app.albayt.feature.dhikr.resources.live_kept_text
import app.albayt.feature.dhikr.resources.live_kept_text_heard
import app.albayt.feature.dhikr.resources.live_kept_title
import app.albayt.feature.dhikr.resources.live_leave_allow
import app.albayt.feature.dhikr.resources.live_leave_later
import app.albayt.feature.dhikr.resources.live_leave_text
import app.albayt.feature.dhikr.resources.live_leave_title
import app.albayt.feature.dhikr.resources.live_listen
import app.albayt.feature.dhikr.resources.live_listen_later
import app.albayt.feature.dhikr.resources.live_mine_begin
import app.albayt.feature.dhikr.resources.live_mine_next
import app.albayt.feature.dhikr.resources.live_mine_none
import app.albayt.feature.dhikr.resources.live_mine_open
import app.albayt.feature.dhikr.resources.live_mine_owner
import app.albayt.feature.dhikr.resources.live_mine_ready
import app.albayt.feature.dhikr.resources.live_mine_reciter
import app.albayt.feature.dhikr.resources.live_mine_return
import app.albayt.feature.dhikr.resources.live_mine_running
import app.albayt.feature.dhikr.resources.live_mine_section
import app.albayt.feature.dhikr.resources.live_needs_account
import app.albayt.feature.dhikr.resources.live_new
import app.albayt.feature.dhikr.resources.live_next
import app.albayt.feature.dhikr.resources.live_next_one
import app.albayt.feature.dhikr.resources.live_none_text
import app.albayt.feature.dhikr.resources.live_none_title
import app.albayt.feature.dhikr.resources.live_not_kept
import app.albayt.feature.dhikr.resources.live_now
import app.albayt.feature.dhikr.resources.live_off_open
import app.albayt.feature.dhikr.resources.live_off_text
import app.albayt.feature.dhikr.resources.live_off_title
import app.albayt.feature.dhikr.resources.live_offline_text
import app.albayt.feature.dhikr.resources.live_offline_title
import app.albayt.feature.dhikr.resources.live_open
import app.albayt.feature.dhikr.resources.live_put_out
import app.albayt.feature.dhikr.resources.live_remind
import app.albayt.feature.dhikr.resources.live_remind_undo
import app.albayt.feature.dhikr.resources.live_reminded
import app.albayt.feature.dhikr.resources.live_retry
import app.albayt.feature.dhikr.resources.live_section
import app.albayt.feature.dhikr.resources.live_sign_in
import app.albayt.feature.dhikr.resources.live_stop
import app.albayt.feature.dhikr.resources.live_unknown_title
import app.albayt.feature.dhikr.resources.live_untold_text
import app.albayt.feature.dhikr.resources.live_untold_title
import app.albayt.feature.dhikr.resources.live_visitor_text
import app.albayt.feature.dhikr.resources.live_visitor_title
import app.albayt.feature.dhikr.resources.live_visitor_trial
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
 * - **The live's card has two ways** (W2, W2d): «ادخل البث» opens the live's own page, and «استمع» plays its sound
 *   where the person is ([OnAirCard]). Where this build has no sound for a live, the card has the first alone and says
 *   that listening comes later, in a line under its button.
 * - **«ذكّرني»** is the card's button for the next live and the bell of a row for the others; a row is its bell's
 *   switch, whole. The choice shown is the service's. A choice on its way holds the card's button still. It is
 *   offered to someone signed in: a visitor's card and rows have none, and a card under the part says why.
 * - **While a reminder is asked for, a card under the part says what it brings,** and where it does not reach this
 *   phone, why ([KeptCard]).
 * - **Whoever may set a live has their line over the part (S0),** with the lives they set.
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
            if (state.viewer.recites) MineStrip(part, state.viewer, state.canBeHeard, format, onIntent)
            KnownPart(part, state, format, onIntent, mayNotify, still)
            ReminderCard(state, part, mayNotify, onIntent)
        }
    }
}

/**
 * The line of whoever may set a live (S0), between the two cards and the live's part: what they hold, their next
 * live or that they have set none, and «بث جديد». Under it, the lives they set and that have not begun, each a row
 * that opens its page, where it is changed or taken off the schedule.
 *
 * In a build that has a sound for a live ([heard]), the line's one button is what he came for: «عُد إلى بثك» while his
 * live is on air, «ابدأ» once one of his is about to begin (S0: "a scheduled live shows here with «ابدأ» when its
 * time comes"), and «بث جديد» otherwise, which then stands over the lives he set.
 */
@Composable
private fun MineStrip(
    part: LivePart.Known,
    viewer: Viewer,
    heard: Boolean,
    format: AppFormatter,
    onIntent: (ScheduleIntent) -> Unit,
) {
    val mine = part.coming.filter { it.mine }
    val new = LiveAct(stringResource(Res.string.live_new), { onIntent(ScheduleIntent.NewLive) })
    val own = if (heard) ownLive(part, onIntent) else null
    ReciterStrip(
        title = stringResource(if (viewer.owner) Res.string.live_mine_owner else Res.string.live_mine_reciter),
        modifier = Modifier.padding(horizontal = Space.screenGutter).padding(top = Space.cardGap),
        line = own?.line ?: mine.firstOrNull()
            ?.let { stringResource(Res.string.live_mine_next, whenLine(it, part.now, part.zone, format)) }
            ?: stringResource(Res.string.live_mine_none),
        action = own?.act ?: new,
    )
    if (mine.isEmpty()) return
    if (own != null) {
        SectionHeader(stringResource(Res.string.live_mine_section), link = new.label, onLink = new.onClick)
    } else {
        PlainHeader(stringResource(Res.string.live_mine_section))
    }
    RowList {
        mine.forEachIndexed { index, live ->
            if (index > 0) Divider()
            val about = listOfNotNull(whenLine(live, part.now, part.zone, format), repeatLine(live.repeat, format))
            ListRow(
                title = live.title,
                subtitle = format.parts(about),
                note = stringResource(Res.string.live_mine_open),
                strongTitle = true,
                trailing = RowTrailing.Chevron,
                onClick = { onIntent(ScheduleIntent.OpenMine(live.id)) },
            )
        }
    }
}

/** What the line says of a live of his that is on air or about to begin, and its one act. */
private class OwnLive(val line: String, val act: LiveAct)

/** The live of his that asks for him now: the one on air, or else the first about to begin. Null with neither. */
@Composable
private fun ownLive(part: LivePart.Known, onIntent: (ScheduleIntent) -> Unit): OwnLive? {
    val running = part.onAir.firstOrNull { it.mine }
    val ready = part.coming.firstOrNull { it.mine && it.soon }
    return when {
        running != null -> OwnLive(
            stringResource(Res.string.live_mine_running, running.title),
            LiveAct(stringResource(Res.string.live_mine_return), { onIntent(ScheduleIntent.Recite(running.id)) }),
        )
        ready != null -> OwnLive(
            stringResource(Res.string.live_mine_ready, ready.title),
            LiveAct(stringResource(Res.string.live_mine_begin), { onIntent(ScheduleIntent.Recite(ready.id)) }),
        )
        else -> null
    }
}

/**
 * Under the part, what a reminder is for whoever looks. A visitor is offered none: a reminder is sent to the phone
 * of an account, so the card says that, with «دخول» where this build offers the way in. For someone signed in who
 * asked for one, the card says what it brings ([KeptCard]).
 */
@Composable
internal fun ReminderCard(
    state: ScheduleUiState,
    part: LivePart.Known,
    mayNotify: Boolean,
    onIntent: (ScheduleIntent) -> Unit,
) {
    val viewer = state.viewer
    when {
        viewer.signedIn ->
            if (part.coming.any { it.reminded }) KeptCard(mayNotify, state.told, onIntent, state.canBeHeard)
        part.coming.isNotEmpty() -> {
            Spacer(Modifier.height(Space.cardGap))
            val onTrial = viewer.wayIn && viewer.onTrial
            val text = if (onTrial) Res.string.live_visitor_trial else Res.string.live_visitor_text
            NoticeCard(
                stringResource(Res.string.live_visitor_title),
                stringResource(text),
                Modifier.padding(horizontal = Space.screenGutter),
                stringResource(Res.string.live_sign_in).takeIf { viewer.wayIn },
                { onIntent(ScheduleIntent.SignIn) }.takeIf { viewer.wayIn },
            )
        }
    }
}

@Composable
private fun KnownPart(
    part: LivePart.Known,
    state: ScheduleUiState,
    format: AppFormatter,
    onIntent: (ScheduleIntent) -> Unit,
    mayNotify: Boolean,
    still: Boolean,
) {
    val busy = state.busy
    // «ذكّرني» is offered to someone signed in: a visitor's card and rows have none.
    val reminds = state.viewer.signedIn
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
            part.onAir.forEach { live -> OnAirCard(live, state, format, onIntent) }
            if (next != null) {
                SectionHeader(stringResource(Res.string.live_next), link = all, onLink = openAll)
                RowList { ComingRow(next, part, format, onIntent, mayNotify, reminds = reminds) }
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
                action = if (reminds) {
                    {
                        ChoiceButton(
                            label = stringResource(
                                if (next.reminded) Res.string.live_reminded else Res.string.live_remind,
                            ),
                            on = next.reminded,
                            onClick = { onIntent(ScheduleIntent.Remind(next.id, !next.reminded, mayNotify)) },
                            icon = AppIcon.Reminders,
                            undoes = stringResource(Res.string.live_remind_undo),
                            enabled = next.id !in busy,
                        )
                    }
                } else {
                    null
                },
            )
            if (week.isNotEmpty()) {
                SectionHeader(stringResource(Res.string.live_week), link = all, onLink = openAll)
                RowList {
                    week.forEachIndexed { index, live ->
                        if (index > 0) Divider()
                        ComingRow(live, part, format, onIntent, mayNotify, reminds = reminds)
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

/**
 * The card of a live on air (W2), and while this phone hears it (W2d; docs/specs/live-heard-beside.md). «ادخل البث»
 * opens the live's own page. «استمع» plays its sound where the person is and is «أوقف» while it does: the line then
 * says what is heard, in the place of what was announced, and the main button is «افتح البث». Why a live that was asked
 * for is not heard stands under the buttons, which stay where they are. Whoever was put out of the live is told so,
 * and is offered neither.
 *
 * In a build with no sound for a live, a line under the card's one button says that listening comes later. A person's
 * own live is returned to and not listened to: where a live can be heard, its button is «عُد إلى بثك», the way into his
 * own page.
 */
@Composable
internal fun OnAirCard(
    live: LiveOnAir,
    state: ScheduleUiState,
    format: AppFormatter,
    onIntent: (ScheduleIntent) -> Unit,
) {
    val listens = state.canBeHeard && !live.mine
    val now = (state.heard as? LiveHeard.On)?.takeIf { listens && it.live == live.id }?.now
    val why = (state.heard as? LiveHeard.Over)?.takeIf { listens && it.live == live.id }?.why
    val isOut = why == WhyNotHeard.Removed
    val announced = announcedLine(live.announced, format)
    LiveCard(
        reciter = reciterLine(live.reciter, format),
        title = live.title,
        modifier = Modifier.padding(horizontal = Space.screenGutter).padding(bottom = Space.cardGap),
        line = now?.onCard(format) ?: announced,
        lineOnAir = now?.isSounding == true,
        lineRoom = if (listens) {
            listOfNotNull(announced) + HEARD_WITHOUT_A_PLACE.map { it.onCard(format) }
        } else {
            emptyList()
        },
        listeners = format.number(live.listeners),
        listenersSaid = listenersSaid(live.listeners, format),
        listen = if (listens && !isOut) listenAct(live, now, why, onIntent) else null,
        join = if (isOut) null else openAct(live, state.canBeHeard, isHeard = now != null, onIntent),
        note = if (state.canBeHeard) why?.said(state.failedAgain) else stringResource(Res.string.live_listen_later),
        noteIsNews = why != null,
    )
}

/** Every line of a live that is heard but the one with a place, which is no longer than the longest of these. */
private val HEARD_WITHOUT_A_PLACE =
    listOf(HeardNow.Joining, HeardNow.Reciting(null), HeardNow.Break, HeardNow.ReciterAway, HeardNow.Returning)

/** The outlined button of a live on air: what this phone's listening to it needs next. */
@Composable
private fun listenAct(
    live: LiveOnAir,
    now: HeardNow?,
    why: WhyNotHeard?,
    onIntent: (ScheduleIntent) -> Unit,
): LiveAct {
    val listen = { onIntent(ScheduleIntent.Listen(live.id)) }
    return when {
        now != null ->
            LiveAct(stringResource(Res.string.live_stop), { onIntent(ScheduleIntent.StopListening) }, AppIcon.Stop)
        why == WhyNotHeard.NeedsLocalNetwork ->
            LiveAct(stringResource(SoundLine.NetworkAllow.line), { onIntent(ScheduleIntent.AllowNetwork(true)) })
        why is WhyNotHeard.Failed || why == WhyNotHeard.RoomClosed ->
            LiveAct(stringResource(ProblemButton.Retry.label), listen)
        else -> LiveAct(stringResource(Res.string.live_listen), listen, AppIcon.Play)
    }
}

/** The main button of a live on air: the way into its page, or into his own of whoever recites it. */
@Composable
private fun openAct(
    live: LiveOnAir,
    canBeHeard: Boolean,
    isHeard: Boolean,
    onIntent: (ScheduleIntent) -> Unit,
): LiveAct = when {
    canBeHeard && live.mine ->
        LiveAct(stringResource(Res.string.live_mine_return), { onIntent(ScheduleIntent.Recite(live.id)) })
    isHeard -> LiveAct(stringResource(Res.string.live_open), { onIntent(ScheduleIntent.Open(live.id)) })
    else -> LiveAct(stringResource(Res.string.live_enter), { onIntent(ScheduleIntent.Open(live.id)) })
}

/** Why a live that was asked for is not heard, in the words the live's own page says it with. */
@Composable
private fun WhyNotHeard.said(again: Boolean): String = when (this) {
    is WhyNotHeard.Failed -> soundFailed(Problem.of(cause, again))
    WhyNotHeard.RoomClosed -> stringResource(SoundLine.Closed.line)
    WhyNotHeard.OtherPhone -> stringResource(SoundLine.OtherPhone.line)
    WhyNotHeard.NeedsLocalNetwork -> stringResource(SoundLine.NetworkRefused.line)
    WhyNotHeard.Removed -> stringResource(Res.string.live_put_out)
}

/**
 * A live to come as a row (W2's «القادم», W2b's «هذا الأسبوع»): its title, when and who, and its bell. Without
 * [reminds] (a visitor's) it has no bell and is not a switch: its lines are heard together all the same.
 */
@Composable
internal fun ComingRow(
    live: LiveToCome,
    part: LivePart.Known,
    format: AppFormatter,
    onIntent: (ScheduleIntent) -> Unit,
    mayNotify: Boolean,
    note: String? = null,
    reminds: Boolean = true,
) {
    ListRow(
        title = live.title,
        modifier = if (reminds) Modifier else Modifier.semantics(mergeDescendants = true) {},
        subtitle = comingLine(live, part.now, part.zone, format, withAway = false),
        note = note,
        strongTitle = true,
        trailing = if (reminds) {
            RowTrailing.Bell(
                on = live.reminded,
                onChange = { on -> onIntent(ScheduleIntent.Remind(live.id, on, mayNotify)) },
                onLabel = stringResource(Res.string.live_bell_on),
                offLabel = stringResource(Res.string.live_bell_off),
                inAccent = true,
            )
        } else {
            RowTrailing.None
        },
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
 * Under the part while a reminder is asked for: what it brings, a notice a little before the live's hour and another
 * when it begins (ADR 0054), and, in a build with no sound for a live, that listening is not in the app yet. Where it
 * does not reach this phone, the card says why, with the way to mend it:
 *
 * - the phone does not let the app notify ([mayNotify] off): the errors' own line for that leave, and «افتح
 *   الإعدادات»;
 * - the person turned «أخبار حسابك» off on this phone: «افتح أخبار حسابك»;
 * - nothing tells this phone now: said, with nothing to press.
 */
@Composable
internal fun KeptCard(mayNotify: Boolean, told: Told, onIntent: (ScheduleIntent) -> Unit, heard: Boolean = false) {
    val sides = Modifier.padding(horizontal = Space.screenGutter)
    Spacer(Modifier.height(Space.cardGap))
    when {
        !mayNotify -> {
            val words = NamedLine.NotificationsOff.lines.words()
            NoticeCard(
                words.line,
                stringResource(Res.string.live_blocked_text),
                sides,
                words.action(ProblemButton.OpenSettings),
                { onIntent(ScheduleIntent.OpenNotifySettings) },
            )
        }
        told == Told.TurnedOff -> NoticeCard(
            stringResource(Res.string.live_off_title),
            stringResource(Res.string.live_off_text),
            sides,
            stringResource(Res.string.live_off_open),
            { onIntent(ScheduleIntent.OpenNews) },
        )
        told == Told.NotTold -> NoticeCard(
            stringResource(Res.string.live_untold_title),
            stringResource(Res.string.live_untold_text),
            sides,
        )
        else -> {
            val text = if (heard) Res.string.live_kept_text_heard else Res.string.live_kept_text
            NoticeCard(stringResource(Res.string.live_kept_title), stringResource(text), sides)
        }
    }
}

/**
 * The sheet before the phone's own question about notifications (X1), over the page: «اسمح» keeps the choice and
 * opens that question; «ليس الآن», the scrim and Back keep nothing, so it can be asked again. It says what the leave
 * is for: a reminder a little before the live's hour, and another when it begins.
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
        ScheduleSaid.NeedsAccount -> stringResource(Res.string.live_needs_account)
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
