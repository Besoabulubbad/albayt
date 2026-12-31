package app.albayt.feature.live

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.FixedAyah
import app.albayt.core.designsystem.component.FixedAyahInTwoLines
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.LiveAct
import app.albayt.core.designsystem.component.LiveEnteringBlocks
import app.albayt.core.designsystem.component.LiveMiddle
import app.albayt.core.designsystem.component.LiveTopBar
import app.albayt.core.designsystem.component.LiveWords
import app.albayt.core.designsystem.component.LocalReducedMotion
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.OnAirPill
import app.albayt.core.designsystem.component.PersonMic
import app.albayt.core.designsystem.component.PersonRole
import app.albayt.core.designsystem.component.PersonVoice
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.SheetFact
import app.albayt.core.designsystem.component.SheetPart
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.component.SheetTitle
import app.albayt.core.designsystem.component.StageGrid
import app.albayt.core.designsystem.component.StagePerson
import app.albayt.core.designsystem.component.StageSeat
import app.albayt.core.designsystem.component.StageStrip
import app.albayt.core.designsystem.component.SteadyRoom
import app.albayt.core.designsystem.component.SystemLine
import app.albayt.core.designsystem.component.Toast
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.component.VerseWheel
import app.albayt.core.designsystem.component.WarningLine
import app.albayt.core.designsystem.component.WheelBack
import app.albayt.core.designsystem.component.WheelHead
import app.albayt.core.designsystem.component.WheelHelp
import app.albayt.core.designsystem.component.WheelLook
import app.albayt.core.designsystem.component.WheelRun
import app.albayt.core.designsystem.component.WheelVerse
import app.albayt.core.designsystem.component.WheelWord
import app.albayt.core.designsystem.component.WheelWords
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.component.rememberPageFontFamilies
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import app.albayt.core.domain.LiveVerse
import app.albayt.core.domain.SoundState
import app.albayt.core.domain.SoundStop
import app.albayt.core.live.EndReason
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.PlaceHead
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.PageFont
import app.albayt.core.ui.NetworkLeaveSheet
import app.albayt.core.ui.ProblemButton
import app.albayt.core.ui.SoundLine
import app.albayt.core.ui.soundFailed
import app.albayt.core.ui.words
import app.albayt.feature.live.resources.Res
import app.albayt.feature.live.resources.live_ask
import app.albayt.feature.live.resources.live_ask_undo
import app.albayt.feature.live.resources.live_back
import app.albayt.feature.live.resources.live_chat_closed
import app.albayt.feature.live.resources.live_chat_closed_text
import app.albayt.feature.live.resources.live_chat_undo
import app.albayt.feature.live.resources.live_ended
import app.albayt.feature.live.resources.live_ended_not_begun
import app.albayt.feature.live.resources.live_ended_reciter_away
import app.albayt.feature.live.resources.live_entering
import app.albayt.feature.live.resources.live_fixed_chosen
import app.albayt.feature.live.resources.live_fixed_last
import app.albayt.feature.live.resources.live_fixed_none
import app.albayt.feature.live.resources.live_hand_cancel
import app.albayt.feature.live.resources.live_leave
import app.albayt.feature.live.resources.live_listen
import app.albayt.feature.live.resources.live_lost
import app.albayt.feature.live.resources.live_me
import app.albayt.feature.live.resources.live_mic_closed
import app.albayt.feature.live.resources.live_mic_open
import app.albayt.feature.live.resources.live_not_begun
import app.albayt.feature.live.resources.live_not_begun_later
import app.albayt.feature.live.resources.live_not_begun_soon
import app.albayt.feature.live.resources.live_not_entered
import app.albayt.feature.live.resources.live_ok
import app.albayt.feature.live.resources.live_people_count
import app.albayt.feature.live.resources.live_people_reciting
import app.albayt.feature.live.resources.live_people_stage
import app.albayt.feature.live.resources.live_people_title
import app.albayt.feature.live.resources.live_pill_lost
import app.albayt.feature.live.resources.live_reciter_away
import app.albayt.feature.live.resources.live_refused
import app.albayt.feature.live.resources.live_refused_text
import app.albayt.feature.live.resources.live_removed
import app.albayt.feature.live.resources.live_removed_text
import app.albayt.feature.live.resources.live_retry
import app.albayt.feature.live.resources.live_returning
import app.albayt.feature.live.resources.live_schedule
import app.albayt.feature.live.resources.live_sound_later
import app.albayt.feature.live.resources.live_sound_other
import app.albayt.feature.live.resources.live_strip_away
import app.albayt.feature.live.resources.live_strip_break
import app.albayt.feature.live.resources.live_strip_last
import app.albayt.feature.live.resources.live_strip_mic_closed
import app.albayt.feature.live.resources.live_strip_more
import app.albayt.feature.live.resources.live_strip_open
import app.albayt.feature.live.resources.live_strip_reciting
import app.albayt.feature.live.resources.live_strip_speaking
import app.albayt.feature.live.resources.live_untitled
import app.albayt.feature.live.resources.live_wheel_browsing
import app.albayt.feature.live.resources.live_wheel_finding
import app.albayt.feature.live.resources.live_wheel_following
import app.albayt.feature.live.resources.live_wheel_held
import app.albayt.feature.live.resources.live_wheel_here
import app.albayt.feature.live.resources.live_wheel_hint
import app.albayt.feature.live.resources.live_wheel_juz
import app.albayt.feature.live.resources.live_wheel_next
import app.albayt.feature.live.resources.live_wheel_no_place
import app.albayt.feature.live.resources.live_wheel_pick
import app.albayt.feature.live.resources.live_wheel_previous
import app.albayt.feature.live.resources.live_wheel_return
import app.albayt.feature.live.resources.live_wheel_stopped
import app.albayt.feature.live.resources.live_wheel_unsure
import app.albayt.feature.live.resources.live_word_marked
import app.albayt.feature.live.resources.live_word_next
import app.albayt.feature.live.resources.live_word_none
import app.albayt.feature.live.resources.recite_mic_closed
import app.albayt.feature.live.resources.recite_mic_open
import org.jetbrains.compose.resources.stringResource

/**
 * The listener's page of a live, stateless (design v10 L3a, L3c, L3d, L3g, L3h, L4c, L5, L6, L6a, L6b, L6d, X2). The
 * bar on top holds the way back, the live's title and, while the live runs, how many listen and the pill of its state.
 * Under it the page is what [LiveUiState.page] says:
 *
 * - **Entering (L6):** «جارٍ الدخول», with grey blocks in the live's shapes once the wait has lasted.
 * - **Not entered:** «تعذّر الدخول», the cause's own line where there is one, and «أعد المحاولة».
 * - **Not begun:** that the live has not begun, and «مواعيد البث». The page enters it when it begins.
 * - **On air, reciting (L3a):** the stage's strip, which opens everyone in the live (L3c), and the verse wheel,
 *   which follows the recitation until the person moves it (L3d) and says so in grey when no place is shown (L3h).
 * - **On air, a break (L4a, L4d):** the strip, the fixed ayah, and what stands in the chat's place. While the
 *   reciter's connection is lost, a line under the bar says so (L6b).
 * - **The phone's own connection lost (L6a):** the pill turns grey, the wheel holds, and a line says that the phone
 *   is trying again; when it stops trying, «تعذّر الاتصال» with «أعد المحاولة» and «اخرج».
 * - **Ended (L5), removed (L6d), refused:** said plainly, each with its one way on.
 *
 * **The sound** has one line at the page's foot, and only where there is something to say of it: that this build has
 * none, that it is being joined, or why it is not heard with the one thing to do. Where the phone needs its person's
 * leave to reach the voice server, a sheet says why before the phone asks.
 *
 * **The foot** is the person's own ([LiveFoot]): the hand, or on the stage their microphone and the way down. It stands
 * while the live runs, in a build that has a sound for a live, and the line over the page stands over it.
 *
 * On a short screen (under 480 of height, Z3) the stage folds into the bar's second line, which
 * opens everyone, and the wheel drops the ayah before and its line of help.
 *
 * **The voices** ([heard]) are what the rings and the bars live with, in a build that has a sound for a live. They
 * change with the voice, so they are read where they are drawn; only who speaks in a break is composed.
 *
 * With [still], whatever moves is held still: so do the theme's reduced motion and the pictures.
 */
@Composable
internal fun LiveScreen(
    state: LiveUiState,
    onIntent: (LiveIntent) -> Unit,
    modifier: Modifier = Modifier,
    heard: State<VoicesHeard> = remember { mutableStateOf(VoicesHeard()) },
    still: Boolean = false,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val voices = remember(heard, state.sound == SoundState.NotBuilt) {
        Voices(heard, there = state.sound != SoundState.NotBuilt)
    }
    BoxWithConstraints(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
        val room = pageRoom(maxHeight)
        Column(Modifier.fillMaxSize()) {
            // Where the keyboard leaves the chat too little under the bar, it waits until they have written (Z4).
            if (!room.tight) Bar(state, format, room.short, onIntent, still)
            when (val page = state.page) {
                is LivePage.Entering -> Entering(still)
                is LivePage.NotEntered -> NotEntered(page.problem, page.waits, onIntent)
                is LivePage.NotBegun -> Stopped(
                    title = stringResource(Res.string.live_not_begun),
                    text = stringResource(
                        if (page.soon) Res.string.live_not_begun_soon else Res.string.live_not_begun_later,
                    ),
                    act = LiveAct(stringResource(Res.string.live_schedule), { onIntent(LiveIntent.OpenSchedule) }),
                    icon = AppIcon.Pending,
                )
                is LivePage.OnAir -> OnAir(page, state, format, room, onIntent, voices, still)
                is LivePage.ConnectionLost -> Stopped(
                    title = stringResource(Res.string.live_lost),
                    text = (if (page.waits) WaitsForAConnection else Problem.of(page.cause)).words()?.body,
                    act = LiveAct(stringResource(Res.string.live_retry), { onIntent(LiveIntent.Retry) }),
                    second = LiveAct(stringResource(Res.string.live_leave), { onIntent(LiveIntent.Back) }),
                    icon = AppIcon.Warning,
                )
                is LivePage.Ended -> Stopped(
                    title = stringResource(
                        if (page.reason == EndReason.ReciterAway) {
                            Res.string.live_ended_reciter_away
                        } else {
                            Res.string.live_ended
                        },
                    ),
                    text = stringResource(Res.string.live_ended_not_begun).takeIf { page.reason == EndReason.NotBegun },
                    act = LiveAct(stringResource(Res.string.live_schedule), { onIntent(LiveIntent.OpenSchedule) }),
                    icon = AppIcon.Done,
                )
                LivePage.Removed -> Stopped(
                    title = stringResource(Res.string.live_removed),
                    text = stringResource(Res.string.live_removed_text),
                    act = LiveAct(stringResource(Res.string.live_ok), { onIntent(LiveIntent.Back) }),
                )
                is LivePage.Refused -> Stopped(
                    title = stringResource(Res.string.live_refused),
                    text = stringResource(Res.string.live_refused_text),
                    act = LiveAct(stringResource(Res.string.live_ok), { onIntent(LiveIntent.Back) }),
                )
            }
        }
        Sheets(state, format, room.short, onIntent, voices, still)
        // As on the reciter's page: over the sheets, or what did not come through would be said behind them.
        if (state.tools?.hasSheet == true) {
            SaidLine(state, format, onIntent, Modifier.align(Alignment.TopCenter).padding(top = Space.s6))
        }
    }
}

/** M5, and over it what may be done about one person of the stage; M3, M7 and M8: for whoever runs the live. */
@Composable
private fun RunningSheets(
    state: LiveUiState,
    voices: Voices,
    format: AppFormatter,
    short: Boolean,
    onIntent: (LiveIntent) -> Unit,
    still: Boolean,
) {
    val page = state.page as? LivePage.OnAir
    val live = page?.live
    val does = { act: ToolIntent -> onIntent(LiveIntent.Tool(act)) }
    val voiceOf = { person: OnStage ->
        live?.voiceOf(person, person.isHeard(live, voices), voices) ?: PersonVoice.Still
    }
    StageSheet(state, voiceOf, format, onIntent, still, short)
    val about = state.tools?.about
    val person = live?.stage?.firstOrNull { it.id == about?.person }
    PersonActsSheet(
        person = person,
        removing = about?.removing == true,
        busy = state.tools?.busy == true || page?.takesPresses != true,
        acts = PersonActs(
            close = { does(ToolIntent.ClosePerson) },
            mute = { does(ToolIntent.Mute(it)) },
            takeDown = { does(ToolIntent.TakeDown(it)) },
            askRemove = { does(ToolIntent.AskRemove) },
            remove = { does(ToolIntent.Remove(it)) },
        ),
        format = format,
        still = still,
    )
    GoToAyahSheet(state, format, onIntent, still)
    ReportedSheet(state, format, onIntent, still)
    EndForHimSheet(state, onIntent, still)
}

/** The reciter while he recites, and in a break whoever speaks: as the strip has it. */
private fun OnStage.isHeard(live: OnAirLive, voices: Voices): Boolean =
    if (live.phase == Phase.Reciting) isReciter && !live.isMuted else id in voices.speaking

/** Each sheet of the page. The live goes on under them. */
@Composable
private fun Sheets(
    state: LiveUiState,
    format: AppFormatter,
    short: Boolean,
    onIntent: (LiveIntent) -> Unit,
    voices: Voices,
    still: Boolean,
) {
    PeopleSheet(state, format, onIntent, voices, still)
    NetworkLeaveSheet(
        visible = state.askingNetwork && state.page is LivePage.OnAir,
        onAllow = { onIntent(LiveIntent.AllowNetwork(orSettings = false)) },
        onLater = { onIntent(LiveIntent.NotNow) },
        reducedMotion = still || LocalReducedMotion.current,
    )
    MicrophoneSheet(state, onIntent, still)
    LeaveStageSheet(state, onIntent, still)
    AskAyahSheet(state, format, onIntent, still)
    ListenChatSheet(state, format, onIntent, still)
    // Whoever runs the live does other things with a message than whoever listens (M6, L4e).
    if (state.tools == null) {
        ListenerMenuSheet(state, onIntent, still)
    } else {
        ChatMenuSheet(state.chat.menu, format, { onIntent(LiveIntent.InChat(it)) }, still)
    }
    PersonSheet(state, onIntent, still)
    RunningSheets(state, voices, format, short, onIntent, still)
}

/** The bar: the way back and the title always; the count and the pill while the phone is in the live or entering. */
@Composable
private fun Bar(
    state: LiveUiState,
    format: AppFormatter,
    short: Boolean,
    onIntent: (LiveIntent) -> Unit,
    still: Boolean,
) {
    val back = TopBarBack(stringResource(Res.string.live_back)) { onIntent(LiveIntent.Back) }
    val title = state.title ?: stringResource(Res.string.live_untitled)
    when (val page = state.page) {
        is LivePage.Entering -> LiveTopBar(
            title = title,
            back = back,
            line = stringResource(Res.string.live_entering),
            pill = { OnAirPill(pillWords(page.phase), off = true) },
        )
        is LivePage.OnAir -> {
            val live = page.live
            // On a short screen the stage is the bar's second line, and a press on it opens everyone (Z3).
            val first = (live.me.takeIf { !page.returning } ?: live.stage.firstOrNull()).takeIf { short }
            val folded = first != null
            LiveTopBar(
                title = title,
                back = back,
                line = when {
                    // On a short screen a cut is said here while the live is recited: the verse keeps its place.
                    short && page.returning && live.phase == Phase.Reciting -> lastingWords(page)
                    first != null -> format.parts(calledOnStrip(first), stripLine(page, first, state.standing))
                    else -> listenersLine(live.listeners, format)
                },
                pill = {
                    if (page.returning) {
                        OnAirPill(stringResource(Res.string.live_pill_lost), off = true)
                    } else {
                        OnAirPill(pillWords(live.phase), still = still)
                    }
                },
                onLine = { onIntent(LiveIntent.OpenPeople) }.takeIf { folded },
                lineDoes = stringResource(Res.string.live_strip_open).takeIf { folded },
            )
        }
        else -> LiveTopBar(title = title, back = back)
    }
}

/**
 * L6: «جارٍ الدخول» where the wheel will be, over grey blocks in the live's shapes once the wait has lasted. A page
 * that is held [still] for its picture is drawn as it stands after that wait.
 */
@Composable
private fun ColumnScope.Entering(still: Boolean) {
    Box(Modifier.weight(1f).fillMaxWidth().padding(bottom = Space.s16)) {
        val waited = rememberLoadingBlocksShown(true)
        if (waited || still) LiveEnteringBlocks()
        SystemLine(stringResource(Res.string.live_entering), Modifier.align(Alignment.Center))
    }
}

/**
 * What a stopped page says while the phone has no connection: the design's line for what goes on by itself when one
 * is back (docs/specs/errors.md, "Solve it first"). The buttons stay: the phone's word is no promise.
 */
private val WaitsForAConnection = Problem.BeingSolved(Cause.Offline)

@Composable
private fun ColumnScope.NotEntered(problem: Problem?, waits: Boolean, onIntent: (LiveIntent) -> Unit) {
    val words = problem?.words()
    // What is gone cannot be tried again: the way back is the bar's.
    val retry = if (problem == null) stringResource(Res.string.live_retry) else words?.action(ProblemButton.Retry)
    Stopped(
        title = stringResource(Res.string.live_not_entered),
        text = if (waits) WaitsForAConnection.words()?.body else words?.body,
        act = retry?.let { LiveAct(it, { onIntent(LiveIntent.Retry) }) },
        icon = AppIcon.Warning,
    )
}

/**
 * A page that says, in the live's place, why the live is not there: its words in the middle, one way on under them,
 * and a second where there are two («أعد المحاولة», «اخرج»). It scrolls where the words are taller than the room.
 */
@Composable
internal fun ColumnScope.Stopped(
    title: String,
    text: String?,
    act: LiveAct?,
    second: LiveAct? = null,
    icon: AppIcon? = null,
) {
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = Space.s24),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EmptyState(
            title = title,
            body = text,
            action = act?.label,
            onAction = { act?.onClick?.invoke() },
            icon = icon,
            back = second?.label,
            onBack = { second?.onClick?.invoke() },
        )
    }
}

/** The live while it runs: what stands over the wheel, the wheel or the break's own, and the sound's line. */
@Composable
private fun ColumnScope.OnAir(
    page: LivePage.OnAir,
    state: LiveUiState,
    format: AppFormatter,
    room: PageRoom,
    onIntent: (LiveIntent) -> Unit,
    voices: Voices,
    still: Boolean,
) {
    val live = page.live
    val reciting = live.phase == Phase.Reciting
    val chats = !reciting && state.hasChat
    Box(Modifier.weight(1f).fillMaxWidth()) {
        if (chats) {
            BreakWithChat(page, state, format, room, onIntent, voices)
        } else {
            Middle(page, state, format, room.short, onIntent, voices, still)
            // With the chat open over the page it is said there, where they are looking.
            if (!state.chatSheet && state.tools?.hasSheet != true) {
                SaidLine(state, format, onIntent, Modifier.align(Alignment.BottomCenter))
            }
        }
    }
    // While they write the keyboard has a third of the screen, and the foot waits. With the chat on the hand is beside
    // its field (L4a), and a person on the stage has a row of their own under it.
    val inTheField = chats && hasHandInTheField(state)
    val waits = chats && room.written
    if (waits || inTheField && state.standing !is Standing.Seated) return
    val enabled = page.takesPresses
    val ask = askOf(state, live, room.short, format)
    val chat = chatBehind(state, format, enabled, onIntent).takeIf { reciting }
    val tools = state.tools
    if (tools == null) {
        LiveFoot(state.standing, ask, enabled, voices.ofMe(live), onIntent, chat)
    } else {
        if (!reciting && !inTheField) BreakTools(state, enabled, format, onIntent)
        val tooled = ToolsRoom(reciting, room.short, enabled, hasTheHand = !inTheField)
        ToolsFoot(tools, state.standing, ask, tooled, voices.ofMe(live), format, onIntent, chat)
    }
}

/** The way to the chat while he recites, where the live has one. */
private fun chatBehind(
    state: LiveUiState,
    format: AppFormatter,
    enabled: Boolean,
    onIntent: (LiveIntent) -> Unit,
): (@Composable () -> Unit)? = if (state.hasChat) {
    { ChatRound(state.chat, format, enabled) { onIntent(LiveIntent.OpenChat) } }
} else {
    null
}

/**
 * A break whose chat is on (L4a): the stage's strip and the fixed ayah over the chat, and the hand beside its field.
 * While a person writes, the keyboard has a third of the screen (L4b): the two become a line each, which stay, and the
 * chat has the rest; where that is too little ([PageRoom.tight]: a phone on its side) it has all of it.
 */
@Composable
private fun BreakWithChat(
    page: LivePage.OnAir,
    state: LiveUiState,
    format: AppFormatter,
    room: PageRoom,
    onIntent: (LiveIntent) -> Unit,
    voices: Voices,
) {
    // They stand with the hand, and wait like the page's foot until the keyboard has gone.
    val hasTheTools = state.tools != null && hasHandInTheField(state) && !room.written
    Column(Modifier.fillMaxSize()) {
        if (room.written && !room.tight) WhileWriting(page, state, format, voices, onIntent)
        ChatOfTheLive(
            chat = state.chat,
            format = format,
            onChat = { onIntent(LiveIntent.InChat(it)) },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            over = if (room.written) null else ({ OverTheChat(page, state, format, room.short, onIntent, voices) }),
            above = if (hasTheTools) ({ BreakTools(state, page.takesPresses, format, onIntent) }) else null,
            start = if (hasHandInTheField(state)) {
                { HandInTheField(state, enabled = page.takesPresses, format, onIntent) }
            } else {
                null
            },
            line = { if (state.tools?.hasSheet != true) SaidLine(state, format, onIntent) },
        )
    }
}

/**
 * Whether a hand stands beside the chat's field (L4a). Somebody who was stopped from writing has no field (L6c), and
 * keeps their hand all the same: it is in the page's foot then.
 */
private fun hasHandInTheField(state: LiveUiState): Boolean =
    state.chat.writing != Writing.Stopped && (state.tools != null || state.standing is Standing.Listens)

/** The hand there: a listener's own, and for whoever runs the live the one with its number, the way to the stage. */
@Composable
private fun HandInTheField(
    state: LiveUiState,
    enabled: Boolean,
    format: AppFormatter,
    onIntent: (LiveIntent) -> Unit,
) {
    val tools = state.tools
    val listens = state.standing as? Standing.Listens
    when {
        tools != null -> StageRound(tools, enabled, format) { onIntent(LiveIntent.Tool(ToolIntent.OpenStage)) }
        listens != null -> HandRound(listens.hand, enabled) { onIntent(LiveIntent.Hand) }
    }
}

/** Over the chat in a break: whether the reciter is away, the strip, the fixed ayah, and the sound's line. */
@Composable
private fun OverTheChat(
    page: LivePage.OnAir,
    state: LiveUiState,
    format: AppFormatter,
    short: Boolean,
    onIntent: (LiveIntent) -> Unit,
    voices: Voices,
) = Column {
    Lasting(page)
    if (!short) Strip(page, state.standing, format, voices, onIntent)
    Fixed(page.live.place, state.fonts, format)
    val said = soundSaid(state, page.returning, onIntent)
    if (said != null) SoundWords(said)
}

/**
 * L4b: who speaks now and how many are on the stage, in one line that opens everyone; and the ayah in two lines, the
 * rest of it under a finger. "Nothing is hidden: speaker, ayah, chat and field are all still on screen".
 */
@Composable
internal fun WhileWriting(
    page: LivePage.OnAir,
    state: LiveUiState,
    format: AppFormatter,
    voices: Voices,
    onIntent: (LiveIntent) -> Unit,
) = Column {
    Strip(page, state.standing, format, voices, onIntent, compact = true)
    Fixed(page.live.place, state.fonts, format, compact = true)
}

/**
 * «اسأل عن الآية ١٥٢», of the ayah in the band, or of a break's fixed ayah (L4d). Null where nothing can be asked, and
 * in a break whose chat is on: its field has the place beside the hand then (L4a). Nor on a short screen for a person
 * on the stage: over their own row it would leave less than a line of the ayah.
 */
@Composable
private fun askOf(state: LiveUiState, live: OnAirLive, short: Boolean, format: AppFormatter): String? {
    val at = live.place as? PlaceShown.At
    val isChats = live.phase != Phase.Reciting && state.hasChat
    val hasItsPlace = !isChats && !(short && state.standing is Standing.Seated)
    if (!state.asks || at == null || !hasItsPlace) return null
    return stringResource(Res.string.live_ask, format.digits(at.band.key.ayah))
}

@Composable
private fun Middle(
    page: LivePage.OnAir,
    state: LiveUiState,
    format: AppFormatter,
    short: Boolean,
    onIntent: (LiveIntent) -> Unit,
    voices: Voices,
    still: Boolean,
) {
    val live = page.live
    val reciting = live.phase == Phase.Reciting
    LiveMiddle(
        modifier = Modifier.fillMaxSize(),
        holdsWheel = reciting,
        above = {
            when {
                // In a break nothing is read along: the line stands under the bar and the rest is under it (L6b).
                !reciting -> {
                    Lasting(page)
                    if (!short) Strip(page, state.standing, format, voices, onIntent)
                    Fixed(live.place, state.fonts, format)
                }
                // While it is recited the verse keeps its place, whatever is said (the owner): the cut's line
                // has the strip's own room for as long as it lasts, and on a short screen the bar says it.
                short -> Unit
                lastingWords(page) != null -> Box {
                    // The strip holds its room, unseen and unpressed, until the line goes.
                    Box(Modifier.alpha(0f).clearAndSetSemantics { }) {
                        Strip(page, state.standing, format, voices, onIntent = { })
                    }
                    Lasting(page, Modifier.matchParentSize())
                }
                else -> Strip(page, state.standing, format, voices, onIntent)
            }
        },
        wheel = {
            if (reciting) {
                Wheel(page, state, format, short, onIntent, voices, still)
            } else {
                // A break whose chat is on is another page ([BreakWithChat]).
                LiveWords(
                    stringResource(Res.string.live_chat_closed),
                    // Whoever holds the live while he is away opens it from here (M8).
                    text = stringResource(Res.string.live_chat_closed_text).takeIf { state.tools?.away == null },
                )
            }
        },
        below = {
            // While the live is recited what is said of its sound stands at the wheel's own foot (WheelFoot).
            if (state.sound == SoundState.NotBuilt || !reciting) SoundFoot(state, page.returning, onIntent)
        },
    )
}

/**
 * The [heard] voices as the page's pieces take them: how loud each person is, read where it is drawn. A build that has
 * no sound for a live ([there] is false) gives none, and the pieces stand as the board draws them.
 */
internal class Voices(private val heard: State<VoicesHeard>, private val there: Boolean) {
    private val each = HashMap<PersonId, () -> Float>()

    /** Who speaks in a break, and which of them has the strip's first place. */
    val speaking: Set<PersonId> by derivedStateOf { heard.value.speaking }
    val first: PersonId? by derivedStateOf { heard.value.first }

    /** The reciter's: nobody is heard over a microphone he closed, so it rests, whatever this build can hear. */
    fun ofReciter(live: OnAirLive): (() -> Float)? =
        if (live.isMuted) SILENCE else live.stage.firstOrNull { it.isReciter }?.let(::of)

    /** How loud this person's own microphone is as it is sent, for its mark: nothing of a quiet room. */
    fun ofMe(live: OnAirLive): () -> Float {
        val me = live.me ?: return SILENCE
        return { aboveTheRoom(heard.value.levels[me.id] ?: 0f) }
    }

    fun of(person: OnStage): (() -> Float)? =
        if (there) each.getOrPut(person.id) { { heard.value.levels[person.id] ?: 0f } } else null
}

/** The person holding this phone, in a break of a live on whose stage they are (L4c). */
private val OnAirLive.me: OnStage? get() = stage.firstOrNull { it.isMe }.takeIf { phase != Phase.Reciting }

/** «أنت» for the person holding this phone (L4c), and anyone else by their name. */
@Composable
private fun calledOnStrip(person: OnStage): String =
    if (person.isMe) stringResource(Res.string.live_me) else nameOf(person)

/**
 * What the strip's line says of its first person: reciting, reciting with his microphone closed, speaking in a break
 * ([speaks]), in a break, away, or the last heard before the cut. Of the person holding this phone it says how their
 * microphone is, as this phone has it and not as the live last heard.
 */
@Composable
private fun stripLine(
    page: LivePage.OnAir,
    first: OnStage,
    standing: Standing,
    speaks: Boolean = false,
): String = stringResource(
    when {
        first.isMe -> if (standing.isOpen) Res.string.recite_mic_open else Res.string.recite_mic_closed
        speaks -> Res.string.live_strip_speaking
        page.live.phase == Phase.ReciterAway -> Res.string.live_strip_away
        page.live.phase != Phase.Reciting -> Res.string.live_strip_break
        page.returning -> Res.string.live_strip_last
        page.live.isMuted -> Res.string.live_strip_mic_closed
        else -> Res.string.live_strip_reciting
    },
)

/**
 * The stage's strip (L3a, L4a): the reciter first, then up to four others and «+n». The ring and the bars of a sound
 * stand only while somebody is heard: the reciter while he recites, on a phone that is connected; and in a break
 * whoever speaks, who then has the first place («يتحدث الآن»). Where nobody does, the strip draws nobody as heard.
 *
 * A reciter who closed his microphone while he recites is not heard: his circle has the mark of a closed microphone in
 * place of the ring, and the line says so, by itself to a screen reader, whose person hears only silence.
 *
 * In a break a person who is on the stage themselves has the first place while nobody else speaks (L4c): «أنت», how
 * their microphone is, and with it open the ring of their own voice.
 */
@Composable
private fun Strip(
    page: LivePage.OnAir,
    standing: Standing,
    format: AppFormatter,
    voices: Voices,
    onIntent: (LiveIntent) -> Unit,
    compact: Boolean = false,
) {
    val live = page.live
    val reciting = live.phase == Phase.Reciting
    val speaker = live.stage.firstOrNull { it.id == voices.first }.takeIf { !reciting && !page.returning }
    val first = speaker ?: live.me.takeIf { !page.returning } ?: live.stage.firstOrNull() ?: return
    val others = live.stage - first
    val line = stripLine(page, first, standing, speaks = speaker != null)
    val muted = live.isMuted && !page.returning
    val who = if (first.isReciter) reciterSaid(first, format) else calledOnStrip(first)
    val isHeard = when {
        first.isMe -> standing.isOpen
        reciting -> !page.returning && !live.isMuted
        else -> speaker != null
    }
    StageStrip(
        speaker = StagePerson(nameOf(first), first.picture, called = calledOnStrip(first)),
        line = line,
        others = others.take(if (compact) 0 else STRIP_OTHERS).map { StagePerson(nameOf(it), it.picture) },
        said = format.parts(
            who,
            line,
            onStageSaid(live.stage.size, format),
            stringResource(Res.string.live_strip_open),
        ),
        // In one line the count is everyone's.
        more = if (compact) format.digits(live.stage.size) else moreThanDrawn(others.size, format),
        voice = live.voiceOf(first, isHeard, voices),
        mic = PersonMic.Closed.takeIf { muted },
        modifier = if (muted) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier,
        quiet = reciting,
        compact = compact,
        onOpen = { onIntent(LiveIntent.OpenPeople) },
    )
}

/** «+٤»: how many of the [others] on the stage the strip does not draw. */
@Composable
private fun moreThanDrawn(others: Int, format: AppFormatter): String? = (others - STRIP_OTHERS).takeIf { it > 0 }
    ?.let { stringResource(Res.string.live_strip_more, format.digits(it)) }

/** How [person]'s voice stands on this live's stage: [heard], as loud as they are; a reciter who is away is lost. */
private fun OnAirLive.voiceOf(person: OnStage, heard: Boolean, voices: Voices): PersonVoice = when {
    heard -> PersonVoice.Heard(voices.of(person))
    phase == Phase.ReciterAway && person.isReciter -> PersonVoice.Lost
    else -> PersonVoice.Still
}

/** A verse as the design system draws it: its words, its page and that page's font, and what is said of it. */
internal fun LiveVerse.drawn(pageFonts: Map<Int, PageFont>, format: AppFormatter): WheelVerse =
    WheelVerse(ayah.words, ayah.page, pageFonts[ayah.page] ?: PageFont.Fallback, verseSaid(this, format))

/**
 * The wheel (L3a, L3d, L3h, L6a), by what is shown of the Quran. With no place, it shows no verse and says in grey
 * that the place is not known; with a place whose verses the phone could not read, the cause's own line.
 */
@Composable
private fun Wheel(
    page: LivePage.OnAir,
    state: LiveUiState,
    format: AppFormatter,
    short: Boolean,
    onIntent: (LiveIntent) -> Unit,
    voices: Voices,
    still: Boolean,
) {
    val pageFonts = state.fonts
    val said = if (state.sound == SoundState.NotBuilt) null else soundSaid(state, page.returning, onIntent)
    val back = wayBack(state, page, short, format, isFree = said == null, onIntent)
    val foot = @Composable { WheelFoot(state, page, short, said, back?.act.takeIf { back?.inFoot == true }) }
    when (val place = page.live.place) {
        PlaceShown.None -> VerseWheel(
            head = headOf(page, placed = false, at = null, format),
            modifier = Modifier.fillMaxSize(),
            empty = stringResource(Res.string.live_wheel_no_place),
            foot = foot,
        )
        PlaceShown.Reading -> VerseWheel(
            head = headOf(page, placed = true, at = null, format),
            modifier = Modifier.fillMaxSize(),
            foot = foot,
        )
        is PlaceShown.Unreadable -> VerseWheel(
            head = WheelHead(stringResource(Res.string.live_wheel_held), WheelLook.Held),
            modifier = Modifier.fillMaxSize(),
            empty = place.problem.words()?.body,
            foot = foot,
        )
        is PlaceShown.At -> VerseWheel(
            run = remember(place.onHand, pageFonts, format) {
                WheelRun(place.onHand.last) { at -> place.onHand.verses[at]?.drawn(pageFonts, format) }
            },
            reciter = place.reciter.place,
            head = { at, browses ->
                val verse = place.onHand.verses[at]
                if (browses && !page.returning) {
                    WheelHead(
                        stringResource(Res.string.live_wheel_browsing),
                        WheelLook.Browsing,
                        verse?.let { placeOf(it, format) },
                        verse?.let { juzOf(it, format) },
                    )
                } else {
                    headOf(page, placed = true, at = verse, format)
                }
            },
            modifier = Modifier.fillMaxSize(),
            browsed = place.band.place.takeIf { place.held },
            // A phone that lost its connection holds the wheel still (L6a).
            onHeld = if (page.returning) null else ({ at, moving -> onIntent(LiveIntent.Browse(at, moving)) }),
            words = WheelWords(
                next = stringResource(Res.string.live_wheel_next),
                previous = stringResource(Res.string.live_wheel_previous),
                pick = stringResource(Res.string.live_wheel_pick),
            ),
            here = stringResource(Res.string.live_wheel_here),
            word = wordOf(state, place.band, page.takesPresses, format, onIntent),
            back = back?.act.takeIf { back?.inFoot == false },
            loudness = voices.ofReciter(page.live),
            // On a short screen the wheel holds the recited ayah and the next (Z3).
            short = short,
            still = still,
            foot = foot,
        )
    }
}

/**
 * The word of the ayah in the [band] that a moderator marked, or has just nudged the reciter at, and the press that
 * marks one (M2, M2b). Nobody else has any.
 */
@Composable
private fun wordOf(
    state: LiveUiState,
    band: LiveVerse,
    takesPresses: Boolean,
    format: AppFormatter,
    onIntent: (LiveIntent) -> Unit,
): WheelWord? {
    val tools = state.tools ?: return null
    val ayah = band.address
    val nudged = (state.said as? LiveSaid.Nudged)?.takeIf { it.ayah == ayah }?.word
    val marked = tools.marked?.takeIf { it.ayah == ayah }?.word ?: nudged
    val word = band.ayah.words.firstOrNull { it.position == marked && !it.isAyahEnd }?.text
    return WheelWord(
        marked = marked,
        onPress = if (takesPresses) {
            { at ->
                val act = if (at == null) ToolIntent.LetGo else ToolIntent.Mark(MarkedWord(ayah, at))
                onIntent(LiveIntent.Tool(act))
            }
        } else {
            null
        },
        next = stringResource(Res.string.live_word_next),
        none = stringResource(Res.string.live_word_none),
        state = word?.let { stringResource(Res.string.live_word_marked, format.isolate(it)) },
    )
}

/** «عُد مع القارئ ، الآية ١٥٢», and whether it stands at the wheel's foot or over the wheel's end. */
private class WayBack(val act: LiveAct, val inFoot: Boolean)

/**
 * The way back to the reciter, where there is a wheel that rolls. Over the wheel's end, as the board has it, it would
 * hide the ayah at large text and on a short screen: it has the foot there, where that [isFree] and has the room.
 */
@Composable
private fun wayBack(
    state: LiveUiState,
    page: LivePage.OnAir,
    short: Boolean,
    format: AppFormatter,
    isFree: Boolean,
    onIntent: (LiveIntent) -> Unit,
): WayBack? {
    val at = (page.live.place as? PlaceShown.At)?.takeIf { !page.returning } ?: return null
    val words = stringResource(Res.string.live_wheel_return, format.digits(at.reciter.key.ayah))
    val hides = LocalDensity.current.fontScale >= TextScales.large || short && state.sound != SoundState.NotBuilt
    return WayBack(LiveAct(words, { onIntent(LiveIntent.ReturnToReciter) }), inFoot = isFree && hides)
}

/**
 * The wheel's foot: the line of help over an ayah that can be moved, and in its place whatever there is to say of the
 * live's sound; or, at large text, the way [back] to the reciter while the person has rolled away. They share one room,
 * as tall as the tallest of them at this text size, whether anything is said or not: a sound that comes, fails and
 * returns never moves the verse over it, and the room is taken from the verse once.
 *
 * A build that has no sound for a live says so for good, under the card, and the help has the foot to itself.
 */
@Composable
private fun WheelFoot(state: LiveUiState, page: LivePage.OnAir, short: Boolean, said: SoundSaid?, back: LiveAct?) {
    val words = stringResource(Res.string.live_wheel_hint).takeIf { !short }
    val at = page.live.place as? PlaceShown.At
    if (state.sound == SoundState.NotBuilt && back == null) {
        if (at != null && words != null) WheelHelp(words) else Spacer(Modifier.height(Space.s10))
        return
    }
    SteadyRoom(
        tallest = {
            if (words != null) WheelHelp(words)
            if (back != null) WheelBack(back)
            if (state.sound != SoundState.NotBuilt) SoundsTallest()
        },
        // At large text what is free over the words is worth lines of a long ayah.
        atEnd = LocalDensity.current.fontScale >= TextScales.large,
    ) {
        when {
            said != null -> SoundWords(said)
            back != null && at?.browsing == true -> WheelBack(back)
            at != null && words != null -> WheelHelp(words)
        }
    }
}

/**
 * The wheel's head while the wheel is the recitation's: the ayah in the band ([at]) where there is one, and what the
 * head says of the place. A phone that is trying to return says «متوقف» whatever was last said (L6a). Otherwise the
 * words are the tracking's own for each of its five values (L3h); by hand, which the board does not draw, the head
 * follows over a place a person set ([placed]) and says that the place is not known while nobody has set one.
 */
@Composable
private fun headOf(page: LivePage.OnAir, placed: Boolean, at: LiveVerse?, format: AppFormatter): WheelHead {
    val following = Res.string.live_wheel_following to WheelLook.Following
    val unsure = Res.string.live_wheel_unsure to WheelLook.Held
    val (words, look) = when {
        page.returning -> Res.string.live_wheel_held to WheelLook.Held
        else -> when (page.live.head) {
            PlaceHead.Finding -> Res.string.live_wheel_finding to WheelLook.Held
            PlaceHead.Following -> following
            PlaceHead.Unsure -> unsure
            PlaceHead.Stopped -> Res.string.live_wheel_stopped to WheelLook.Held
            PlaceHead.ByHand -> if (placed) following else unsure
        }
    }
    return WheelHead(stringResource(words), look, at?.let { placeOf(it, format) }, at?.let { juzOf(it, format) })
}

@Composable
private fun juzOf(verse: LiveVerse, format: AppFormatter): String =
    stringResource(Res.string.live_wheel_juz, format.digits(verse.juz))

/** The fixed ayah of a break (L4a, L6b), or one plain line where the break shows none. */
@Composable
private fun Fixed(
    place: PlaceShown,
    pageFonts: Map<Int, PageFont>,
    format: AppFormatter,
    compact: Boolean = false,
) {
    when (place) {
        PlaceShown.Reading -> Unit
        PlaceShown.None -> SystemLine(stringResource(Res.string.live_fixed_none))
        is PlaceShown.Unreadable -> SystemLine(place.problem.words()?.body.orEmpty())
        is PlaceShown.At -> {
            // The font it is first drawn in is the one it keeps: a verse never changes its font while it is read.
            val verse = remember(place.reciter, format) { place.reciter.drawn(pageFonts, format) }
            val fonts = rememberPageFontFamilies(remember(verse) { listOf(verse.font) })
            val at = placeOf(place.reciter, format)
            if (compact) return FixedAyahInTwoLines(verse, at, fonts)
            FixedAyah(
                verse = verse,
                place = at,
                fonts = fonts,
                note = when (place.fixed) {
                    FixedWhy.Chosen -> stringResource(Res.string.live_fixed_chosen)
                    FixedWhy.LastRecited -> stringResource(Res.string.live_fixed_last)
                    null -> null
                },
            )
        }
    }
}

/** What is said of the live's sound: the [words], and the one thing the person can do about it, where there is one. */
internal class SoundSaid(val words: String, val act: LiveAct? = null)

/**
 * What there is to say of the sound (docs/specs/screens/live.md, "The sound of a live"): that this build has none,
 * that it is being joined, or why it is not heard, each of the last with the one thing the person can do. While the
 * live is heard there is nothing, and nothing while the page itself says that the phone is trying to return
 * ([returning]): one lost connection is said once.
 */
@Composable
private fun soundSaid(state: LiveUiState, returning: Boolean, onIntent: (LiveIntent) -> Unit): SoundSaid? {
    val sound = state.sound
    val hearAgain = { onIntent(LiveIntent.HearAgain) }
    val retry = LiveAct(stringResource(Res.string.live_retry), hearAgain)
    val listen = LiveAct(stringResource(Res.string.live_listen), hearAgain)
    val joining = SoundSaid(stringResource(SoundLine.Joining.line))
    if (returning && sound != SoundState.NotBuilt) return null
    return when (sound) {
        SoundState.NotBuilt -> SoundSaid(stringResource(Res.string.live_sound_later))
        SoundState.Joining -> joining
        is SoundState.On -> joining.takeIf { sound.returning }
        is SoundState.Failed -> SoundSaid(soundFailed(Problem.of(sound.cause, again = state.soundAgain)), retry)
        is SoundState.Stopped -> when (sound.why) {
            SoundStop.OtherSound -> SoundSaid(stringResource(Res.string.live_sound_other), listen)
            SoundStop.OtherPhone -> SoundSaid(stringResource(SoundLine.OtherPhone.line), listen)
            SoundStop.RoomClosed -> SoundSaid(stringResource(SoundLine.Closed.line), retry)
        }
        SoundState.NeedsLocalNetwork -> SoundSaid(
            stringResource(SoundLine.NetworkRefused.line),
            LiveAct(
                stringResource(SoundLine.NetworkAllow.line),
                { onIntent(LiveIntent.AllowNetwork(orSettings = true)) },
            ),
        )
        SoundState.Off -> null
    }
}

/**
 * What is said of the sound at the page's foot, where no wheel stands to say it: in a break, in a room that is always
 * there; and in a build with no sound for a live, whose one line never changes.
 */
@Composable
private fun SoundFoot(state: LiveUiState, returning: Boolean, onIntent: (LiveIntent) -> Unit) {
    val said = soundSaid(state, returning, onIntent)
    if (state.sound == SoundState.NotBuilt) {
        if (said != null) SoundWords(said)
    } else {
        SteadyRoom(tallest = { SoundsTallest() }) { if (said != null) SoundWords(said) }
    }
}

/** The longest things that can be said of a sound, with each button they have: what its room is measured by. */
@Composable
private fun SoundsTallest() {
    val causes = Cause.entries.flatMap { listOf(Problem.of(it, again = false), Problem.of(it, again = true)) }
    val stopped = listOf(Res.string.live_sound_other, SoundLine.OtherPhone.line).map { stringResource(it) }
    listOf(
        causes.map { soundFailed(it) }.maxBy { it.length } to Res.string.live_retry,
        stringResource(SoundLine.NetworkRefused.line) to SoundLine.NetworkAllow.line,
        stopped.maxBy { it.length } to Res.string.live_listen,
    ).forEach { (words, act) -> SoundWords(SoundSaid(words, LiveAct(stringResource(act), {}))) }
}

/**
 * [said] in one line. With something to do, its button is beside the words, and under them from large text (150%);
 * the words are then said by themselves to a screen reader.
 */
@Composable
internal fun SoundWords(said: SoundSaid) {
    val act = said.act
    if (act == null) {
        SystemLine(said.words, Modifier.padding(top = Space.s4, bottom = Space.s8))
        return
    }
    val byItself = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    if (LocalDensity.current.fontScale >= TextScales.large) {
        Column(
            Modifier.fillMaxWidth().padding(bottom = Space.s4),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SystemLine(said.words, byItself.padding(top = Space.s4))
            Button(act.label, act.onClick, kind = ButtonKind.Text)
        }
    } else {
        Row(Modifier.fillMaxWidth().padding(end = Space.s8), verticalAlignment = Alignment.CenterVertically) {
            SystemLine(said.words, byItself.weight(1f))
            Button(act.label, act.onClick, kind = ButtonKind.Text)
        }
    }
}

/**
 * What lasts is said under the bar, on the tint, for as long as it does (L6a, L6b; the answers, B3): that the phone
 * lost its connection and is trying again, or waits for the phone to have one, and that the reciter's is lost. It
 * covers nothing that is pressed, and is said by itself to a screen reader when it comes. That it is right again is
 * the dark line over the foot ([SaidLine]).
 *
 * In a break it stands under the bar and what is under it moves down. While the live is recited the verse keeps its
 * place (the owner, 30 December 2026), so the line takes the stage's strip's room and nothing moves; on a short
 * screen, where the stage is the bar's second line, that line says it.
 */
@Composable
private fun Lasting(page: LivePage.OnAir, modifier: Modifier = Modifier) {
    val words = lastingWords(page) ?: return
    WarningLine(
        words,
        modifier
            .padding(start = Space.screenGutter, end = Space.screenGutter, bottom = Space.s8)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** The words of what lasts on the page now, if anything does. */
@Composable
private fun lastingWords(page: LivePage.OnAir): String? = when {
    page.returning && page.waits -> WaitsForAConnection.words()?.body
    page.returning -> stringResource(Res.string.live_returning)
    page.live.phase == Phase.ReciterAway -> stringResource(Res.string.live_reciter_away)
    else -> null
}

/**
 * The one line over the page's foot, for its time, said by itself to a screen reader when it comes: that the phone
 * is back, that the reciter is back, and what became of the person's hand, their seat or their microphone. «ألغِ»
 * takes back the hand that was just raised, and «تراجع» a question or a nudge.
 */
@Composable
internal fun SaidLine(
    state: LiveUiState,
    format: AppFormatter,
    onIntent: (LiveIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val said = state.said ?: return
    val text = said.words(format)
    val cancel = when (said) {
        is LiveSaid.InChat -> stringResource(Res.string.live_chat_undo).takeIf { said.what is ChatSaid.ReportSent }
        is LiveSaid.HandSent -> stringResource(Res.string.live_hand_cancel)
        is LiveSaid.QuestionSent, is LiveSaid.Nudged -> stringResource(Res.string.live_ask_undo)
        else -> null
    }
    Box(modifier) {
        Toast(
            text,
            modifier = Modifier
                .padding(start = Space.s14, end = Space.s14, bottom = Space.s12)
                .semantics { liveRegion = LiveRegionMode.Polite },
            icon = said.icon,
            action = cancel,
            onAction = {
                onIntent(
                    when (said) {
                        is LiveSaid.QuestionSent -> LiveIntent.TakeBackQuestion
                        is LiveSaid.InChat -> LiveIntent.TakeBackReport
                        is LiveSaid.Nudged -> LiveIntent.Tool(ToolIntent.TakeBackNudge)
                        else -> LiveIntent.Hand
                    },
                )
            },
        )
    }
}

/**
 * Everyone in the live (L3c, L3k): what is recited in it as a row, then «على المنصة» with how many of the stage's
 * seats are taken, that only the reciter is heard while he recites, the stage as a grid, and at the foot how many
 * listen. Whoever is heard has the ring and, under their name, that they are («يقرأ الآن», «يتحدث الآن»). A press on
 * somebody else opens what may be done about them: «بلّغ» and «احجب» ([PersonSheet]).
 */
@Composable
private fun PeopleSheet(
    state: LiveUiState,
    format: AppFormatter,
    onIntent: (LiveIntent) -> Unit,
    voices: Voices,
    still: Boolean,
) {
    val live = (state.page as? LivePage.OnAir)?.live
    ModalSheet(
        visible = state.people && live != null,
        onDismiss = { onIntent(LiveIntent.ClosePeople) },
        reducedMotion = still || LocalReducedMotion.current,
    ) {
        if (live == null) return@ModalSheet
        SheetTitle(stringResource(Res.string.live_people_title))
        // What is recited in it, once it was read from the Mushaf, as a row of its own.
        state.portion?.let { portion ->
            val (what, ends) = portionParts(portion, format)
            RowList(Modifier.padding(top = Space.s8), inSheet = true) {
                ListRow(what, subtitle = ends, icon = AppIcon.Quran)
            }
        }
        Column(Modifier.padding(top = Space.s12), verticalArrangement = Arrangement.spacedBy(Space.s4)) {
            SheetPart(
                stringResource(Res.string.live_people_stage),
                value = stringResource(
                    Res.string.live_people_count,
                    format.digits(live.stage.size),
                    format.digits(live.seats),
                ),
            )
            if (live.phase == Phase.Reciting) SheetText(stringResource(Res.string.live_people_reciting))
        }
        // In the stage's own order, which does not change while the sheet is open: nobody jumps place.
        StageGrid(
            seatsOf(live, state.standing.isOpen, voices, onIntent),
            Modifier.padding(top = Space.s12, bottom = Space.s8),
        )
        // Apart, at the foot: who listens is not on the stage.
        SheetFact(listenersLine(live.listeners, format), AppIcon.Listeners)
    }
}

/**
 * The stage's people as the grid draws them: each with their microphone's mark, the ring while they are heard, and
 * then that they are, in the strip's words. [mineIsOpen] is this person's own microphone as this phone has it: closed
 * here, it is shown closed before the live has heard of it.
 */
@Composable
private fun seatsOf(
    live: OnAirLive,
    mineIsOpen: Boolean,
    voices: Voices,
    onIntent: (LiveIntent) -> Unit,
): List<StageSeat> {
    val reciting = live.phase == Phase.Reciting
    val open = stringResource(Res.string.live_mic_open)
    val closed = stringResource(Res.string.live_mic_closed)
    val heardNow = stringResource(if (reciting) Res.string.live_strip_reciting else Res.string.live_strip_speaking)
    return live.stage.map { person ->
        val isOpen = if (person.isMe) mineIsOpen else person.micOpen
        val heard = when {
            reciting -> person.isReciter && person.micOpen
            person.isMe -> isOpen && person.id in voices.speaking
            else -> person.id in voices.speaking
        }
        StageSeat(
            person = StagePerson(nameOf(person), person.picture),
            mic = if (isOpen) PersonMic.Open else PersonMic.Closed,
            micSaid = if (isOpen) open else closed,
            role = PersonRole.Reciter.takeIf { person.isReciter },
            voice = live.voiceOf(person, heard, voices),
            now = heardNow.takeIf { heard },
            onClick = { onIntent(LiveIntent.OpenPerson(person.id)) }.takeIf { !person.isMe },
        )
    }
}

/** «٩ من ٩ ، ١٬٤٢٠ يستمعون»: how many of the stage's seats are taken, and how many listen. */
private val SILENCE = { 0f }

/** L3a: "up to four others, then «+٤»". */
private const val STRIP_OTHERS = 4
