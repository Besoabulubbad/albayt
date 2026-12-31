package app.albayt.feature.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.LiveAct
import app.albayt.core.designsystem.component.LiveBottomRow
import app.albayt.core.designsystem.component.LocalReducedMotion
import app.albayt.core.designsystem.component.MicrophoneLook
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.OptionTile
import app.albayt.core.designsystem.component.OptionTiles
import app.albayt.core.designsystem.component.OwnMicrophone
import app.albayt.core.designsystem.component.RoundAct
import app.albayt.core.designsystem.component.RoundActLook
import app.albayt.core.designsystem.component.RoundMark
import app.albayt.core.designsystem.component.SeatRow
import app.albayt.core.designsystem.component.SheetAnswers
import app.albayt.core.designsystem.component.SheetSend
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.core.ui.words
import app.albayt.feature.live.LiveSaid.Pressed
import app.albayt.feature.live.resources.Res
import app.albayt.feature.live.resources.live_ask_asked
import app.albayt.feature.live.resources.live_ask_before
import app.albayt.feature.live.resources.live_ask_cancel
import app.albayt.feature.live.resources.live_ask_not_sent
import app.albayt.feature.live.resources.live_ask_not_undone
import app.albayt.feature.live.resources.live_ask_send
import app.albayt.feature.live.resources.live_ask_sent
import app.albayt.feature.live.resources.live_ask_stays
import app.albayt.feature.live.resources.live_ask_text
import app.albayt.feature.live.resources.live_ask_title
import app.albayt.feature.live.resources.live_hand
import app.albayt.feature.live.resources.live_hand_not_cancelled
import app.albayt.feature.live.resources.live_hand_not_sent
import app.albayt.feature.live.resources.live_hand_said
import app.albayt.feature.live.resources.live_hand_said_full
import app.albayt.feature.live.resources.live_hand_sending
import app.albayt.feature.live.resources.live_hand_sent
import app.albayt.feature.live.resources.live_hand_up
import app.albayt.feature.live.resources.live_leave_stage
import app.albayt.feature.live.resources.live_leave_stage_no
import app.albayt.feature.live.resources.live_leave_stage_text
import app.albayt.feature.live.resources.live_leave_stage_title
import app.albayt.feature.live.resources.live_leave_stage_yes
import app.albayt.feature.live.resources.live_mic_allow
import app.albayt.feature.live.resources.live_mic_later
import app.albayt.feature.live.resources.live_mic_not_opened
import app.albayt.feature.live.resources.live_mic_text
import app.albayt.feature.live.resources.live_mic_title
import app.albayt.feature.live.resources.live_not_ended
import app.albayt.feature.live.resources.live_nudge_not_sent
import app.albayt.feature.live.resources.live_nudge_not_undone
import app.albayt.feature.live.resources.live_nudge_soon
import app.albayt.feature.live.resources.live_nudge_stays
import app.albayt.feature.live.resources.live_nudged
import app.albayt.feature.live.resources.live_nudged_word
import app.albayt.feature.live.resources.live_own_mic
import app.albayt.feature.live.resources.live_own_mic_elsewhere
import app.albayt.feature.live.resources.live_own_mic_held
import app.albayt.feature.live.resources.live_own_mic_opening
import app.albayt.feature.live.resources.live_place_not_moved
import app.albayt.feature.live.resources.live_reciter_back
import app.albayt.feature.live.resources.live_returned
import app.albayt.feature.live.resources.live_said_accepted
import app.albayt.feature.live.resources.live_said_accepted_open
import app.albayt.feature.live.resources.live_said_away
import app.albayt.feature.live.resources.live_said_call
import app.albayt.feature.live.resources.live_said_came_down
import app.albayt.feature.live.resources.live_said_cut
import app.albayt.feature.live.resources.live_said_hand_gone
import app.albayt.feature.live.resources.live_said_may_open
import app.albayt.feature.live.resources.live_said_muted
import app.albayt.feature.live.resources.live_said_now_open
import app.albayt.feature.live.resources.live_said_recitation
import app.albayt.feature.live.resources.live_said_returned_closed
import app.albayt.feature.live.resources.live_said_seat_gone
import app.albayt.feature.live.resources.live_said_taken_down
import app.albayt.feature.live.resources.live_stage_not_left
import app.albayt.feature.live.resources.recite_close_mic
import app.albayt.feature.live.resources.recite_mic_closed
import app.albayt.feature.live.resources.recite_mic_open
import app.albayt.feature.live.resources.recite_mic_refused
import app.albayt.feature.live.resources.recite_not_done
import app.albayt.feature.live.resources.recite_open_mic
import app.albayt.feature.live.resources.recite_open_settings
import org.jetbrains.compose.resources.stringResource

/** The person's own microphone is open and sent, by this phone's word. */
internal val Standing.isOpen: Boolean
    get() = (this as? Standing.Seated)?.microphone == OwnMicrophoneIs.Open

/**
 * The foot of the listener's page, by where the person stands: the hand (L3g), or on the stage their microphone, filled
 * by [level], and «غادر المنصة» (L4c). Off ([enabled] is false) while the phone is cut off from the live (L6a: "the
 * buttons off").
 *
 * [ask] is what «اسأل عن الآية ١٥٢» says of the ayah in the band (L3a, L3d) or of a break's (L4d): beside the hand,
 * alone where no hand is offered, and over the row of a person on the stage.
 * [chat] is the chat's button, which joins the hand while the live is recited and its chat is on (L3i).
 *
 * [stage]: for whoever runs the live, their way to the requests and the stage (M5), in the hand's place and wherever
 * they stand. Everything else of the foot is theirs as it is a listener's.
 */
@Composable
internal fun LiveFoot(
    standing: Standing,
    ask: String?,
    enabled: Boolean,
    level: () -> Float,
    onIntent: (LiveIntent) -> Unit,
    chat: (@Composable () -> Unit)? = null,
    stage: (@Composable () -> Unit)? = null,
) {
    val asks: (@Composable () -> Unit)? = ask?.let { says -> { AskButton(says, enabled, onIntent) } }
    when (standing) {
        Standing.None -> FootRow(stage, chat, asks)
        is Standing.Listens ->
            FootRow(stage ?: { HandRound(standing.hand, enabled) { onIntent(LiveIntent.Hand) } }, chat, asks)
        is Standing.Seated -> Column {
            FootRow(stage, chat, asks)
            if (enabled) Refused(standing.microphone, onIntent)
            SeatRow(
                microphone = ownMicrophone(standing.microphone, enabled, level) { onIntent(LiveIntent.Microphone) },
                leave = LiveAct(stringResource(Res.string.live_leave_stage), { onIntent(LiveIntent.AskLeaveStage) }),
                enabled = enabled && !standing.leaving,
            )
        }
    }
}

/** The round buttons there are, and beside them the wide one: any of the three may be missing, and all of them. */
@Composable
internal fun FootRow(
    hand: (@Composable () -> Unit)?,
    chat: (@Composable () -> Unit)?,
    wide: (@Composable () -> Unit)?,
) {
    val rounds: @Composable () -> Unit = {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s8)) {
            hand?.invoke()
            chat?.invoke()
        }
    }
    when {
        hand != null || chat != null -> LiveBottomRow(rounds, wide)
        wide != null -> LiveBottomRow(round = wide)
    }
}

@Composable
private fun AskButton(says: String, enabled: Boolean, onIntent: (LiveIntent) -> Unit) =
    Button(says, { onIntent(LiveIntent.Ask) }, Modifier.fillMaxWidth(), icon = AppIcon.Ask, enabled = enabled)

/**
 * «لا نستطيع فتح الميكروفون», with the phone's question once more, or its settings where it asks no more (X2). It
 * stands over the row and not in what scrolls, so that a person who was accepted and cannot speak sees why at any size.
 */
@Composable
private fun Refused(microphone: OwnMicrophoneIs, onIntent: (LiveIntent) -> Unit) {
    val act = when (microphone) {
        OwnMicrophoneIs.RefusedOnce -> Res.string.live_mic_allow
        OwnMicrophoneIs.RefusedForGood -> Res.string.recite_open_settings
        else -> return
    }
    SoundWords(
        SoundSaid(
            stringResource(Res.string.recite_mic_refused),
            LiveAct(stringResource(act), { onIntent(LiveIntent.Microphone) }),
        ),
    )
}

/**
 * The hand in its looks: plain; dark with a check once the live has the request; and dark with no check while a press
 * on it is on its way, when it takes no other. What it is, a screen reader hears as its state.
 */
@Composable
internal fun HandRound(hand: HandIs, enabled: Boolean, onPress: () -> Unit) = RoundAct(
    icon = AppIcon.Hand,
    label = stringResource(if (hand == HandIs.Up) Res.string.live_hand_up else Res.string.live_hand),
    onClick = onPress,
    look = if (hand == HandIs.Down) RoundActLook.Plain else RoundActLook.On,
    mark = RoundMark.Check.takeIf { hand == HandIs.Up },
    state = when (hand) {
        HandIs.Down -> null
        HandIs.OnItsWay -> stringResource(Res.string.live_hand_sending)
        HandIs.Up -> stringResource(Res.string.live_hand_sent)
    },
    enabled = enabled,
)

/** Their microphone in the words and the looks the reciter's has (`ReciteScreen`), and the few that are a seat's. */
@Composable
private fun ownMicrophone(
    microphone: OwnMicrophoneIs,
    enabled: Boolean,
    level: () -> Float,
    onPress: () -> Unit,
): OwnMicrophone {
    val open = stringResource(Res.string.recite_mic_open)
    val closed = stringResource(Res.string.recite_mic_closed)
    val opening = stringResource(Res.string.live_own_mic_opening)
    val held = stringResource(Res.string.live_own_mic_held)
    val room = listOf(open, closed, opening, held)
    val opens = stringResource(Res.string.recite_open_mic)
    val closes = stringResource(Res.string.recite_close_mic)
    val none = stringResource(Res.string.live_own_mic)
    return when (microphone.takeIf { enabled } ?: OwnMicrophoneIs.NoSound) {
        OwnMicrophoneIs.Open -> OwnMicrophone(MicrophoneLook.Open, closes, open, onPress, room, level)
        // A press while it opens is a change of mind.
        OwnMicrophoneIs.Opening -> OwnMicrophone(MicrophoneLook.Waiting, closes, opening, onPress, room)
        OwnMicrophoneIs.Closed, OwnMicrophoneIs.RefusedOnce, OwnMicrophoneIs.RefusedForGood ->
            OwnMicrophone(MicrophoneLook.Closed, opens, closed, onPress, room)
        OwnMicrophoneIs.HeldClosed -> OwnMicrophone(MicrophoneLook.Waiting, none, held, null, room)
        OwnMicrophoneIs.NoSound -> OwnMicrophone(MicrophoneLook.Waiting, none, closed, null, room)
        OwnMicrophoneIs.OnAnotherPhone -> OwnMicrophone(
            look = MicrophoneLook.Waiting,
            label = none,
            said = stringResource(Res.string.live_own_mic_elsewhere),
            onPress = null,
        )
    }
}

/** What each line over the page says. */
@Suppress("CyclomaticComplexMethod") // one line for each thing that is said: the list is the point
@Composable
internal fun LiveSaid.words(format: AppFormatter): String = when (this) {
    is LiveSaid.InChat -> what.words(format)
    is LiveSaid.QuestionSent ->
        stringResource(
            Res.string.live_ask_sent,
            format.digits(about.ayah.ayah),
            format.isolate(format.subject(subject)),
        )
    LiveSaid.QuestionAskedBefore -> stringResource(Res.string.live_ask_before)
    LiveSaid.QuestionStays -> stringResource(Res.string.live_ask_stays)
    LiveSaid.Returned -> stringResource(Res.string.live_returned)
    LiveSaid.ReciterIsBack -> stringResource(Res.string.live_reciter_back)
    is LiveSaid.HandSent ->
        stringResource(if (stageFull) Res.string.live_hand_said_full else Res.string.live_hand_said)
    LiveSaid.AcceptedOpen -> stringResource(Res.string.live_said_accepted_open)
    LiveSaid.NowOpen -> stringResource(Res.string.live_said_now_open)
    LiveSaid.Accepted -> stringResource(Res.string.live_said_accepted)
    LiveSaid.MayOpen -> stringResource(Res.string.live_said_may_open)
    LiveSaid.HandGone -> stringResource(Res.string.live_said_hand_gone)
    LiveSaid.SeatGone -> stringResource(Res.string.live_said_seat_gone)
    LiveSaid.CameDown -> stringResource(Res.string.live_said_came_down)
    LiveSaid.TakenDown -> stringResource(Res.string.live_said_taken_down)
    LiveSaid.Muted -> stringResource(Res.string.live_said_muted)
    LiveSaid.ClosedForRecitation -> stringResource(Res.string.live_said_recitation)
    LiveSaid.ClosedAway -> stringResource(Res.string.live_said_away)
    LiveSaid.ClosedByCall -> stringResource(Res.string.live_said_call)
    LiveSaid.ClosedByCut -> stringResource(Res.string.live_said_cut)
    LiveSaid.ReturnedClosed -> stringResource(Res.string.live_said_returned_closed)
    is LiveSaid.Nudged -> {
        val at = if (word == null) Res.string.live_nudged else Res.string.live_nudged_word
        stringResource(at, format.digits(ayah.ayah))
    }
    LiveSaid.NudgeTooSoon -> stringResource(Res.string.live_nudge_soon)
    LiveSaid.NudgeStays -> stringResource(Res.string.live_nudge_stays)
    is LiveSaid.NotDone -> notDone(what, problem)
}

@Composable
private fun notDone(what: Pressed, problem: Problem): String = stringResource(
    when (what) {
        Pressed.RaiseHand -> Res.string.live_hand_not_sent
        Pressed.TakeBackHand -> Res.string.live_hand_not_cancelled
        Pressed.OpenMicrophone -> Res.string.live_mic_not_opened
        Pressed.LeaveStage -> Res.string.live_stage_not_left
        Pressed.SendQuestion -> Res.string.live_ask_not_sent
        Pressed.TakeBackQuestion -> Res.string.live_ask_not_undone
        Pressed.MovePlace -> Res.string.live_place_not_moved
        Pressed.Nudge -> Res.string.live_nudge_not_sent
        Pressed.TakeBackNudge -> Res.string.live_nudge_not_undone
        Pressed.OnTheStage, Pressed.AboutAReport -> Res.string.recite_not_done
        Pressed.EndTheLive -> Res.string.live_not_ended
    },
    problem.words()?.body.orEmpty(),
)

/** The mark before a line: the hand's of a request, the microphone's of what is said of it (L3g, L4c), or none. */
internal val LiveSaid.icon: AppIcon?
    get() = when {
        this is LiveSaid.HandSent -> AppIcon.Hand
        this is LiveSaid.QuestionSent -> AppIcon.Done
        this is LiveSaid.InChat -> if (what is ChatSaid.NotDone) AppIcon.Warning else AppIcon.Done
        this is LiveSaid.Nudged || this == LiveSaid.NudgeTooSoon -> AppIcon.Nudge
        this is LiveSaid.NotDone -> AppIcon.Warning
        saysItIsClosed -> AppIcon.MicClosed
        saysItIsOpen -> AppIcon.MicOpen
        else -> null
    }

/**
 * X2, before the phone's own question about the microphone: that the request was accepted, what the leave is for, that
 * nothing is recorded, «اسمح», and «ليس الآن», which gives the seat back. The scrim and Back only close it: the person
 * keeps the seat with the microphone closed, and a press on the microphone's line opens it again.
 */
@Composable
internal fun MicrophoneSheet(state: LiveUiState, onIntent: (LiveIntent) -> Unit, still: Boolean) = ModalSheet(
    visible = state.seatSheet == SeatSheet.AskMicrophone && state.page is LivePage.OnAir,
    onDismiss = { onIntent(LiveIntent.CloseSeatSheet) },
    reducedMotion = still || LocalReducedMotion.current,
    actions = {
        SheetAnswers(
            first = stringResource(Res.string.live_mic_allow),
            onFirst = { onIntent(LiveIntent.AllowMicrophone) },
            second = stringResource(Res.string.live_mic_later),
            onSecond = { onIntent(LiveIntent.NotNowMicrophone) },
        )
    },
) {
    SheetText(title = stringResource(Res.string.live_mic_title), text = stringResource(Res.string.live_mic_text))
}

/**
 * L3e: the ayah the question is about, the live's own subjects two by two, and «أرسل السؤال» once one is chosen. A
 * subject that was asked about this ayah already says so in its line, and is not chosen again: "one question per
 * person, ayah and subject".
 */
@Composable
internal fun AskAyahSheet(
    state: LiveUiState,
    format: AppFormatter,
    onIntent: (LiveIntent) -> Unit,
    still: Boolean,
) {
    val onAir = state.page as? LivePage.OnAir
    // What it held is drawn while it goes down.
    var last by remember { mutableStateOf(state.askSheet) }
    LaunchedEffect(state.askSheet) { if (state.askSheet != null) last = state.askSheet }
    val sheet = state.askSheet ?: last ?: return
    ModalSheet(
        visible = state.askSheet != null && onAir != null,
        onDismiss = { onIntent(LiveIntent.CloseAsk) },
        reducedMotion = still || LocalReducedMotion.current,
        actions = {
            SheetSend(
                cancel = stringResource(Res.string.live_ask_cancel),
                onCancel = { onIntent(LiveIntent.CloseAsk) },
                send = stringResource(Res.string.live_ask_send),
                onSend = { onIntent(LiveIntent.SendQuestion) },
                ready = sheet.chosen != null && onAir?.takesPresses == true,
            )
        },
    ) {
        val about = format.reference(sheet.about.surahName, sheet.about.ayah.ayah)
        SheetText(
            title = stringResource(Res.string.live_ask_title, about),
            text = stringResource(Res.string.live_ask_text),
        )
        val before = stringResource(Res.string.live_ask_asked)
        OptionTiles(
            options = sheet.subjects.map { subject ->
                val asked = subject.id in sheet.asked
                OptionTile(
                    format.subject(subject.name),
                    if (asked) before else subject.about?.let(format::subject),
                    enabled = !asked,
                )
            },
            chosen = sheet.subjects.indexOfFirst { it.id == sheet.chosen }.takeIf { it >= 0 },
            onChoose = { onIntent(LiveIntent.ChooseSubject(sheet.subjects[it].id)) },
        )
    }
}

/** «تغادر المنصة؟», asked once, with what comes of it. */
@Composable
internal fun LeaveStageSheet(state: LiveUiState, onIntent: (LiveIntent) -> Unit, still: Boolean) = ModalSheet(
    visible = state.seatSheet == SeatSheet.LeaveStage && state.page is LivePage.OnAir,
    onDismiss = { onIntent(LiveIntent.CloseSeatSheet) },
    reducedMotion = still || LocalReducedMotion.current,
    actions = {
        SheetAnswers(
            first = stringResource(Res.string.live_leave_stage_yes),
            onFirst = { onIntent(LiveIntent.LeaveStage) },
            second = stringResource(Res.string.live_leave_stage_no),
            onSecond = { onIntent(LiveIntent.CloseSeatSheet) },
        )
    },
) {
    SheetText(
        title = stringResource(Res.string.live_leave_stage_title),
        text = stringResource(Res.string.live_leave_stage_text),
    )
}
