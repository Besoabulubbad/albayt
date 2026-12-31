package app.albayt.feature.live

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.BarFact
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.LiveAct
import app.albayt.core.designsystem.component.LiveTopBar
import app.albayt.core.designsystem.component.LocalReducedMotion
import app.albayt.core.designsystem.component.MicrophoneLook
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.NotHeardNotice
import app.albayt.core.designsystem.component.OnAirPill
import app.albayt.core.designsystem.component.OwnMicrophone
import app.albayt.core.designsystem.component.ReciterAct
import app.albayt.core.designsystem.component.ReciterFoot
import app.albayt.core.designsystem.component.ReciterTopBar
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.component.SystemLine
import app.albayt.core.designsystem.component.Toast
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.component.UnheardFoot
import app.albayt.core.designsystem.component.WarningLine
import app.albayt.core.designsystem.component.lastOf
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Shares
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import app.albayt.core.live.EndReason
import app.albayt.core.live.Phase
import app.albayt.core.live.Refusal
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.ui.NudgedWord
import app.albayt.core.ui.ProblemButton
import app.albayt.core.ui.words
import app.albayt.feature.live.resources.Res
import app.albayt.feature.live.resources.live_back
import app.albayt.feature.live.resources.live_ended
import app.albayt.feature.live.resources.live_ended_not_begun
import app.albayt.feature.live.resources.live_leave
import app.albayt.feature.live.resources.live_lost
import app.albayt.feature.live.resources.live_ok
import app.albayt.feature.live.resources.live_pill_lost
import app.albayt.feature.live.resources.live_retry
import app.albayt.feature.live.resources.live_returned
import app.albayt.feature.live.resources.live_untitled
import app.albayt.feature.live.resources.recite_allow
import app.albayt.feature.live.resources.recite_begin
import app.albayt.feature.live.resources.recite_begin_needs_mic
import app.albayt.feature.live.resources.recite_begin_needs_network
import app.albayt.feature.live.resources.recite_begin_note
import app.albayt.feature.live.resources.recite_beginning
import app.albayt.feature.live.resources.recite_begins_at
import app.albayt.feature.live.resources.recite_begins_at_why
import app.albayt.feature.live.resources.recite_break
import app.albayt.feature.live.resources.recite_check_title
import app.albayt.feature.live.resources.recite_clock_said
import app.albayt.feature.live.resources.recite_close_mic
import app.albayt.feature.live.resources.recite_closed_by_him
import app.albayt.feature.live.resources.recite_end_lasted
import app.albayt.feature.live.resources.recite_end_listeners
import app.albayt.feature.live.resources.recite_end_no
import app.albayt.feature.live.resources.recite_end_questions
import app.albayt.feature.live.resources.recite_end_title
import app.albayt.feature.live.resources.recite_end_yes
import app.albayt.feature.live.resources.recite_ended_away
import app.albayt.feature.live.resources.recite_ended_by_moderator
import app.albayt.feature.live.resources.recite_ended_lasted
import app.albayt.feature.live.resources.recite_headset
import app.albayt.feature.live.resources.recite_headset_why
import app.albayt.feature.live.resources.recite_heard_now
import app.albayt.feature.live.resources.recite_join_here
import app.albayt.feature.live.resources.recite_leave_text
import app.albayt.feature.live.resources.recite_leave_title
import app.albayt.feature.live.resources.recite_leave_yes
import app.albayt.feature.live.resources.recite_listeners_none_yet
import app.albayt.feature.live.resources.recite_loading
import app.albayt.feature.live.resources.recite_mic
import app.albayt.feature.live.resources.recite_mic_closed
import app.albayt.feature.live.resources.recite_mic_joining
import app.albayt.feature.live.resources.recite_mic_open
import app.albayt.feature.live.resources.recite_mic_ready
import app.albayt.feature.live.resources.recite_mic_refused
import app.albayt.feature.live.resources.recite_mic_shut
import app.albayt.feature.live.resources.recite_mic_speak
import app.albayt.feature.live.resources.recite_mic_why
import app.albayt.feature.live.resources.recite_mics_closed
import app.albayt.feature.live.resources.recite_more
import app.albayt.feature.live.resources.recite_needs_account
import app.albayt.feature.live.resources.recite_network
import app.albayt.feature.live.resources.recite_network_ready
import app.albayt.feature.live.resources.recite_network_refused
import app.albayt.feature.live.resources.recite_network_why
import app.albayt.feature.live.resources.recite_no_answer
import app.albayt.feature.live.resources.recite_no_role
import app.albayt.feature.live.resources.recite_no_voice
import app.albayt.feature.live.resources.recite_no_voice_text
import app.albayt.feature.live.resources.recite_not_begun
import app.albayt.feature.live.resources.recite_not_done
import app.albayt.feature.live.resources.recite_not_done_refused
import app.albayt.feature.live.resources.recite_not_yours
import app.albayt.feature.live.resources.recite_not_yours_text
import app.albayt.feature.live.resources.recite_nudge_done
import app.albayt.feature.live.resources.recite_nudged
import app.albayt.feature.live.resources.recite_nudged_by
import app.albayt.feature.live.resources.recite_nudged_word
import app.albayt.feature.live.resources.recite_nudged_word_by
import app.albayt.feature.live.resources.recite_open_in_break
import app.albayt.feature.live.resources.recite_open_mic
import app.albayt.feature.live.resources.recite_open_settings
import app.albayt.feature.live.resources.recite_place
import app.albayt.feature.live.resources.recite_place_none
import app.albayt.feature.live.resources.recite_refused
import app.albayt.feature.live.resources.recite_resume
import app.albayt.feature.live.resources.recite_resume_note
import app.albayt.feature.live.resources.recite_resume_note_all
import app.albayt.feature.live.resources.recite_resume_note_chat
import app.albayt.feature.live.resources.recite_resume_note_others
import app.albayt.feature.live.resources.recite_retry
import app.albayt.feature.live.resources.recite_returned_break
import app.albayt.feature.live.resources.recite_role_gone
import app.albayt.feature.live.resources.recite_role_gone_text
import app.albayt.feature.live.resources.recite_sent_in_break
import app.albayt.feature.live.resources.recite_sent_now
import app.albayt.feature.live.resources.recite_show_another
import app.albayt.feature.live.resources.recite_shown
import app.albayt.feature.live.resources.recite_shown_none
import app.albayt.feature.live.resources.recite_silent
import app.albayt.feature.live.resources.recite_unheard_closed
import app.albayt.feature.live.resources.recite_unheard_cut
import app.albayt.feature.live.resources.recite_unheard_failed_break
import app.albayt.feature.live.resources.recite_unheard_here
import app.albayt.feature.live.resources.recite_unheard_joining
import app.albayt.feature.live.resources.recite_unheard_leave
import app.albayt.feature.live.resources.recite_unheard_network
import app.albayt.feature.live.resources.recite_unheard_other
import app.albayt.feature.live.resources.recite_unheard_phone
import app.albayt.feature.live.resources.recite_unheard_stopped
import app.albayt.feature.live.resources.recite_unheard_title
import app.albayt.feature.live.resources.recite_voice_away
import app.albayt.feature.live.resources.recite_why_closed
import app.albayt.feature.live.resources.recite_why_cut
import app.albayt.feature.live.resources.recite_why_joining
import app.albayt.feature.live.resources.recite_why_leave
import app.albayt.feature.live.resources.recite_why_phone
import app.albayt.feature.live.resources.recite_why_stopped
import app.albayt.feature.live.resources.recite_will_show
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** What the phone says of one leave the reciter's page needs: the microphone, or the devices of the house's Wi-Fi. */
enum class PhoneLeave {
    /** It has not been asked on this page: the row says what it is for, with «اسمح». */
    NotAsked,

    Allowed,

    /** The person, or the phone, said no: the phone's settings are the way on. */
    Refused,
}

/** The two leaves as the phone has them. [network] is needed only where the voice server is on the house's Wi-Fi. */
data class PhoneLeaves(val microphone: PhoneLeave, val network: PhoneLeave = PhoneLeave.Allowed)

/** What the page asks of the phone, where its person gives a leave. */
class PhoneAsks(val microphone: () -> Unit, val localNetwork: () -> Unit)

/**
 * The reciter's page of his live, stateless (design v10 S2, S3, S3b, S4, S7), by what [ReciteUiState.page] says:
 *
 * - **The check (S2):** the microphone, and where the voice server is on the house's Wi-Fi the leave to reach it, each
 *   with «اسمح» until the phone gives it, or its refusal with «افتح الإعدادات»; how loud his microphone is before
 *   anything is sent ([before], read while drawing; null where there is none to draw); what his voice is taken by;
 *   the ayah the live begins at; and «ابدأ البث», off until every leave is given, so that nothing is asked once he is
 *   on air.
 *   The rows of the tracking and of the moderators are not drawn: the place is set by hand, and nobody attends before
 *   it begins.
 * - **On air (S3, S4):** the bar with the pill, the clock, how many listen and the ⋯; the Mushaf page; and the foot
 *   with the one round button and his own microphone, which fills with his voice ([level], read while drawing).
 * - **While nobody hears him** the foot's whole place says so and why, with the one thing that can be done, and the
 *   page over it is faded and takes no press.
 * - **S3b:** the two acts of an ayah he holds his finger on. **S7:** the sheet that asks before the live ends.
 * - **Everything else** is said plainly, each with its one way on.
 *
 * Not drawn, each for the piece that builds it: the chat's chip and the questions' of the bar, the three places of
 * the break, S7's switch and its row of questions, and the word marked in the recited ayah.
 *
 * With [still], whatever moves is held still: so do the theme's reduced motion and the pictures.
 */
@Composable
fun ReciteScreen(
    state: ReciteUiState,
    leaves: PhoneLeaves,
    phone: PhoneAsks,
    onIntent: (ReciteIntent) -> Unit,
    modifier: Modifier = Modifier,
    level: () -> Float = { 0f },
    before: () -> Float? = { null },
    voices: RoomVoices = RoomVoices(),
    still: Boolean = false,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    BoxWithConstraints(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
        val room = pageRoom(maxHeight)
        Column(Modifier.fillMaxSize()) {
            when (val page = state.page) {
                is RecitePage.OnAir ->
                    OnAir(state, page.live, leaves, phone, format, room, onIntent, level, voices, still)
                else -> {
                    LiveTopBar(
                        title = barTitle(state),
                        back = TopBarBack(stringResource(Res.string.live_back)) { onIntent(ReciteIntent.Back) },
                        line = checkLine(state, format),
                    )
                    if (page is RecitePage.Check) {
                        Check(page, state, leaves, phone, format, onIntent, before)
                    } else {
                        Said(page, format, onIntent)
                    }
                }
            }
        }
        val about = state.about
        PersonActsSheet(
            person = state.live?.stage?.firstOrNull { it.id == about?.person },
            removing = about?.removing == true,
            busy = state.busy,
            acts = PersonActs(
                close = { onIntent(ReciteIntent.ClosePerson) },
                mute = { onIntent(ReciteIntent.Mute) },
                takeDown = { onIntent(ReciteIntent.TakeDown) },
                askRemove = { onIntent(ReciteIntent.AskRemove) },
                remove = { onIntent(ReciteIntent.Remove) },
            ),
            format = format,
            still = still,
        )
        ChatSheet(state, format, onIntent, still)
        ChatMenuSheet(state.chat.menu, format, { onIntent(ReciteIntent.InChat(it)) }, still, writes = !state.chatSheet)
        EndSheet(state, format, onIntent, still)
        LeaveSheet(state, onIntent, still)
        Column(Modifier.align(Alignment.TopCenter)) {
            state.nudge?.takeIf { state.live?.reciting == true }?.let { nudge ->
                val atTheWord = nudge.word != null && state.mushaf.hasInFront(nudge.ayah)
                NudgeLine(nudge, atTheWord, format, onIntent)
            }
            // On air it is said over the foot ([OnAir]). Where there is no foot, and over a sheet, at the page's top:
            // what came of a press in the chat's sheet is said while it is open.
            if (state.live == null || state.underASheet) {
                saidWords(state.said, state.live, format)?.let { SaidToast(it, state.said) }
            }
        }
    }
}

/** «فحص قبل البث» for the check; the live's own title for whatever else is said before or after it is on air. */
@Composable
private fun barTitle(state: ReciteUiState): String = when {
    state.page is RecitePage.Check -> stringResource(Res.string.recite_check_title)
    else -> state.title ?: stringResource(Res.string.live_untitled)
}

/** Under the check's title, what he is about to begin: its title, and what it recites once that is read. */
@Composable
private fun checkLine(state: ReciteUiState, format: AppFormatter): String? =
    if (state.page !is RecitePage.Check) {
        null
    } else {
        listOfNotNull(state.title, state.portion?.let { portionWords(it, format) })
            .takeIf { it.isNotEmpty() }?.let(format::parts)
    }

// S2.

@Composable
private fun ColumnScope.Check(
    page: RecitePage.Check,
    state: ReciteUiState,
    leaves: PhoneLeaves,
    phone: PhoneAsks,
    format: AppFormatter,
    onIntent: (ReciteIntent) -> Unit,
    before: () -> Float?,
) {
    val network = leaves.network.takeIf { state.onThisNetwork }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = Space.s4)) {
        RowList {
            MicrophoneRow(leaves.microphone, phone.microphone, before)
            Divider()
            if (network != null) {
                NetworkRow(network, phone.localNetwork)
                Divider()
            }
            ListRow(
                title = stringResource(Res.string.recite_headset),
                subtitle = stringResource(Res.string.recite_headset_why),
                icon = AppIcon.Headset,
            )
            state.portion?.from?.let { first ->
                Divider()
                ListRow(
                    title = stringResource(Res.string.recite_begins_at),
                    subtitle = stringResource(Res.string.recite_begins_at_why),
                    icon = AppIcon.Here,
                    trailing = RowTrailing.Value(placeWords(first, format)),
                )
            }
        }
    }
    Begin(
        page,
        lacks = when {
            leaves.microphone != PhoneLeave.Allowed -> Res.string.recite_begin_needs_mic
            network != null && network != PhoneLeave.Allowed -> Res.string.recite_begin_needs_network
            else -> null
        },
        onIntent,
    )
}

/** «ابدأ البث» over one line: how the live begins, or, while a leave is missing ([lacks]), that it does not. */
@Composable
private fun Begin(page: RecitePage.Check, lacks: StringResource?, onIntent: (ReciteIntent) -> Unit) =
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).padding(top = Space.s8, bottom = Space.s14),
        verticalArrangement = Arrangement.spacedBy(Space.s6),
    ) {
        page.failed?.let { failed ->
            WarningLine(
                stringResource(Res.string.recite_not_begun, failed.words()),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Button(
            stringResource(if (page.beginning) Res.string.recite_beginning else Res.string.recite_begin),
            { onIntent(ReciteIntent.Begin) },
            Modifier.fillMaxWidth(),
            enabled = lacks == null && !page.beginning,
        )
        BasicText(
            stringResource(lacks ?: Res.string.recite_begin_note),
            style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted, textAlign = TextAlign.Center),
            modifier = Modifier.fillMaxWidth(),
        )
    }

/** His microphone: its leave, and once that is given how loud it is, where there is a level to draw ([before]). */
@Composable
private fun MicrophoneRow(leave: PhoneLeave, ask: () -> Unit, before: () -> Float?) {
    // The row is made again when a level comes or goes, and not when it moves.
    val measured by remember(before) { derivedStateOf { before() != null } }
    LeaveRow(
        title = Res.string.recite_mic,
        line = when (leave) {
            PhoneLeave.Allowed -> if (measured) Res.string.recite_mic_speak else Res.string.recite_mic_ready
            PhoneLeave.NotAsked -> Res.string.recite_mic_why
            PhoneLeave.Refused -> Res.string.recite_mic_refused
        },
        icon = AppIcon.Reciter,
        leave = leave,
        ask = ask,
        given = if (measured) RowTrailing.Voice { before() ?: 0f } else RowTrailing.Check,
    )
}

/** The leave to reach the voice server on the house's own Wi-Fi. */
@Composable
private fun NetworkRow(leave: PhoneLeave, ask: () -> Unit) = LeaveRow(
    title = Res.string.recite_network,
    line = when (leave) {
        PhoneLeave.Allowed -> Res.string.recite_network_ready
        PhoneLeave.NotAsked -> Res.string.recite_network_why
        PhoneLeave.Refused -> Res.string.recite_network_refused
    },
    icon = AppIcon.OnAir,
    leave = leave,
    ask = ask,
)

/**
 * One leave of the phone's (S2): what it is for with «اسمح», that it is [given], or its refusal with the way on.
 */
@Composable
private fun LeaveRow(
    title: StringResource,
    line: StringResource,
    icon: AppIcon,
    leave: PhoneLeave,
    ask: () -> Unit,
    given: RowTrailing = RowTrailing.Check,
) = ListRow(
    title = stringResource(title),
    subtitle = stringResource(line),
    icon = icon,
    trailing = when (leave) {
        PhoneLeave.Allowed -> given
        PhoneLeave.NotAsked -> RowTrailing.Button(stringResource(Res.string.recite_allow), ask, filled = true)
        PhoneLeave.Refused -> RowTrailing.Button(stringResource(Res.string.recite_open_settings), ask)
    },
)

/** Why a request did not come through: its cause's own line, that the voice is not there, or that no answer came. */
@Composable
private fun Tried.words(): String = problem?.words()?.body
    ?: stringResource(if (voiceAway) Res.string.recite_voice_away else Res.string.recite_no_answer)

// S3 and S4.

@Composable
private fun ColumnScope.OnAir(
    state: ReciteUiState,
    live: RecitedLive,
    leaves: PhoneLeaves,
    phone: PhoneAsks,
    format: AppFormatter,
    room: PageRoom,
    onIntent: (ReciteIntent) -> Unit,
    level: () -> Float,
    voices: RoomVoices,
    still: Boolean,
) {
    val enabled = !state.busy && !live.returning
    // Where the keyboard leaves too little between the bar and the foot, they wait until he has written.
    if (!room.tight) Bar(state, live, format, onIntent, still)
    // A place he leaves is as he left it when he comes back: the page he was at above all, which he recites on from.
    // So a page that a question opened is a place of its own.
    val whole = Modifier.weight(1f)
    val aside = state.mushaf.aside?.takeIf { state.place == BreakPlace.Page }
    rememberSaveableStateHolder().SaveableStateProvider(state.place.name + (aside?.nth ?: "")) {
        when (state.place) {
            BreakPlace.Page -> Page(state, live, format, onIntent, whole)
            BreakPlace.Room -> Room(live, state.chat, voices, enabled, room.written, format, onIntent, whole)
            BreakPlace.Questions -> QuestionsPage(live.questions, state.subject, enabled, format, onIntent, whole)
        }
    }
    // What came of a press, and that he is back, is said over the foot and whatever stands on it, for its time: the
    // bar keeps its state and its clock in sight (S3f; the answers, B3).
    if (!state.underASheet) {
        saidWords(state.said, live, format)?.let { SaidToast(it, state.said, Modifier.overWhatFollows()) }
    }
    state.answering?.let { AnsweringCard(it, live.questions, state.subject, enabled, room.short, format, onIntent) }
    if (live.unheard) {
        Unheard(
            live,
            leaves,
            phone,
            LiveAct(stringResource(Res.string.recite_break), { onIntent(ReciteIntent.StartBreak) }).takeIf { enabled },
            onIntent,
        )
    } else {
        if (!room.tight) Foot(state, live, leaves, phone, format, room, onIntent, level)
    }
}

/** The bar over his page: where the live stands, how long it has lasted, how many listen, its chat, and the ⋯. */
@Composable
private fun Bar(
    state: ReciteUiState,
    live: RecitedLive,
    format: AppFormatter,
    onIntent: (ReciteIntent) -> Unit,
    still: Boolean,
) = ReciterTopBar(
    pill = {
        if (live.returning) {
            OnAirPill(stringResource(Res.string.live_pill_lost), off = true)
        } else {
            OnAirPill(pillWords(live.phase), still = still)
        }
    },
    pills = listOf(
        pillWords(Phase.Reciting),
        pillWords(Phase.Break),
        stringResource(Res.string.live_pill_lost),
    ),
    clock = BarFact(
        clockWords(live.onAirFor, format),
        stringResource(Res.string.recite_clock_said, lastedWords(live.onAirFor, format)),
    ),
    listeners = listenersFact(live, format),
    chat = barChat(state, format, onIntent),
    more = TopBarBack(stringResource(Res.string.recite_more)) { onIntent(ReciteIntent.AskEnd) },
)

/**
 * The foot of S3 and S4: the round button, his microphone's line, and in a break its places. With large text and on a
 * short screen the card of an ayah that is shown (S6b) has the room of the places and of the foot's last line: its way
 * back is to the list, where they stand again.
 */
@Composable
private fun Foot(
    state: ReciteUiState,
    live: RecitedLive,
    leaves: PhoneLeaves,
    phone: PhoneAsks,
    format: AppFormatter,
    room: PageRoom,
    onIntent: (ReciteIntent) -> Unit,
    level: () -> Float,
) {
    val cardAlone = state.answering != null && (room.short || LocalDensity.current.fontScale >= TextScales.large)
    // Nor does he go anywhere while he writes: the keyboard has their room.
    val hidesPlaces = live.reciting || cardAlone || room.written
    val label = stringResource(if (live.reciting) Res.string.recite_break else Res.string.recite_resume)
    ReciterFoot(
        act = if (live.reciting) ReciterAct.Pause else ReciterAct.Play,
        label = label,
        onAct = { onIntent(if (live.reciting) ReciteIntent.StartBreak else ReciteIntent.Resume) },
        microphone = ownMicrophone(live.heard, level) { onIntent(ReciteIntent.Microphone) },
        caption = stringResource(footLine(live, state.chat)).takeUnless { cardAlone },
        passing = passing(live, backNow = state.said is ReciteSaid.Returned)?.let { stringResource(it) },
        enabled = !state.busy && !live.returning,
        short = room.short,
        places = if (hidesPlaces) null else ({ BreakPlaces(live, state.place, format, onIntent) }),
        notice = notice(live, leaves, phone, onIntent),
    )
}

/** The Mushaf's page he reads from, and in a break the one the listeners' ayah is chosen on. */
@Composable
private fun Page(
    state: ReciteUiState,
    live: RecitedLive,
    format: AppFormatter,
    onIntent: (ReciteIntent) -> Unit,
    modifier: Modifier,
) = ReciteMushaf(
    mushaf = state.mushaf,
    lit = remember(live.going, live.place, live.shown, state.nudge) {
        val word = state.nudge?.takeIf { live.reciting }?.let { at -> at.word?.let { NudgedWord(at.ayah, it) } }
        LitAyah(live.going ?: live.place?.key, live.shown?.key, word)
    },
    caption = caption(state, live, format),
    barHidden = state.sheet != null,
    format = format,
    onIntent = onIntent,
    // Nobody hears him: the page gives way to what says so, and he does not recite on from it unknowing.
    modifier = modifier.alpha(if (live.unheard) Shares.faded else 1f),
)

/** How many listen: the number, and for nobody the words, by whether anybody has been there. */
@Composable
private fun listenersFact(live: RecitedLive, format: AppFormatter): BarFact {
    val nobodyYet = stringResource(Res.string.recite_listeners_none_yet)
    val nobodyNow = listenersLine(0, format)
    val nobody = (if (live.someoneCame) nobodyNow else nobodyYet).takeIf { live.listeners == 0 }
    return BarFact(
        format.number(live.listeners),
        nobody ?: listenersLine(live.listeners, format),
        AppIcon.Listeners,
        room = format.number(MANY),
        words = nobody,
        wordsRoom = listOf(nobodyYet, nobodyNow),
    )
}

/** The number of listeners the bar keeps room for. */
private const val MANY = 9_999

/** The one line over the page bar: where the listeners are shown him, or in a break what they are shown. */
@Composable
private fun caption(state: ReciteUiState, live: RecitedLive, format: AppFormatter): String {
    val place = if (live.reciting) live.place else live.shown
    return when {
        live.reciting && place == null -> stringResource(Res.string.recite_place_none)
        place == null -> stringResource(Res.string.recite_shown_none)
        live.reciting -> stringResource(Res.string.recite_place, placeWords(place, format))
        // Which one is shown, the card over the foot says.
        state.answering != null -> stringResource(Res.string.recite_show_another)
        else -> stringResource(Res.string.recite_shown, placeWords(place, format))
    }
}

/** What the round button does besides what it says: what it closes, and that it opens his microphone. */
private fun footLine(live: RecitedLive, chat: ChatIs): StringResource = when {
    live.reciting -> Res.string.recite_mics_closed
    live.othersOnStage && chat.isOpen -> Res.string.recite_resume_note_all
    live.othersOnStage -> Res.string.recite_resume_note_others
    chat.isOpen -> Res.string.recite_resume_note_chat
    else -> Res.string.recite_resume_note
}

/** His microphone and its control: open, it fills with his voice; closed, a press opens it; on its way, it waits. */
@Composable
private fun ownMicrophone(heard: Heard, level: () -> Float, onPress: () -> Unit): OwnMicrophone {
    val open = stringResource(Res.string.recite_mic_open)
    val closed = stringResource(Res.string.recite_mic_closed)
    val joining = stringResource(Res.string.recite_mic_joining)
    val shut = stringResource(Res.string.recite_mic_shut)
    val room = listOf(open, closed, joining, shut)
    return when (heard) {
        Heard.Yes ->
            OwnMicrophone(MicrophoneLook.Open, stringResource(Res.string.recite_close_mic), open, onPress, room, level)
        Heard.InBreak, Heard.ClosedByHim ->
            OwnMicrophone(MicrophoneLook.Closed, stringResource(Res.string.recite_open_mic), closed, onPress, room)
        else -> OwnMicrophone(
            look = MicrophoneLook.Waiting,
            label = stringResource(Res.string.recite_mic),
            said = if (heard == Heard.Joining) joining else shut,
            onPress = null,
            room = room,
        )
    }
}

/**
 * What stands in the place of the foot's last line: what he did himself, and what is so for a moment and mends by
 * itself. Null where the line is the foot's own. That he is heard again after his connection came back ([backNow]) is
 * said by the line over the foot, and the foot is his own again at once.
 */
private fun passing(live: RecitedLive, backNow: Boolean): StringResource? = when {
    live.heardNow && backNow -> null
    live.heardNow -> heardNowWords(live)
    !live.reciting -> when (live.heard) {
        Heard.Yes -> if (live.listeners > 0) Res.string.recite_open_in_break else Res.string.recite_sent_in_break
        Heard.Joining -> Res.string.recite_unheard_joining
        else -> null
    }
    live.heard == Heard.ClosedByHim -> Res.string.recite_closed_by_him
    live.heard == Heard.Cut -> Res.string.recite_unheard_cut
    live.heard == Heard.Yes -> Res.string.recite_silent.takeIf { live.silent }
    else -> Res.string.recite_unheard_joining
}

/**
 * Nobody hears him, and it waits for him or has lasted: the foot's place is this alone, with why and the one thing
 * that mends it; and with the pause, so that he may stop for whoever listens until it is mended.
 */
@Composable
private fun Unheard(
    live: RecitedLive,
    leaves: PhoneLeaves,
    phone: PhoneAsks,
    pause: LiveAct?,
    onIntent: (ReciteIntent) -> Unit,
) {
    val heard = live.heard
    UnheardFoot(
        title = stringResource(
            if (heard == Heard.OtherPhone) Res.string.recite_unheard_here else Res.string.recite_unheard_title,
        ),
        text = when (heard) {
            Heard.NoLeave -> stringResource(Res.string.recite_why_leave)
            Heard.PhoneRefuses -> stringResource(Res.string.recite_why_phone)
            Heard.MicrophoneClosed -> stringResource(Res.string.recite_why_closed)
            Heard.Cut -> stringResource(Res.string.recite_why_cut)
            Heard.NeedsLocalNetwork -> stringResource(Res.string.recite_network_why)
            Heard.OtherPhone -> stringResource(Res.string.recite_unheard_other)
            Heard.Stopped -> stringResource(Res.string.recite_why_stopped)
            is Heard.Failed -> heard.problem.words()?.body.orEmpty()
            else -> stringResource(Res.string.recite_why_joining)
        },
        act = mending(heard, leaves, phone) { onIntent(ReciteIntent.TryToBeHeard) },
        other = pause,
    )
}

/** The one thing that can be done about not being heard; null where the phone is trying by itself. */
@Composable
private fun mending(heard: Heard, leaves: PhoneLeaves, phone: PhoneAsks, again: () -> Unit): LiveAct? = when (heard) {
    Heard.Yes, Heard.InBreak, Heard.ClosedByHim, Heard.Cut -> null
    Heard.PhoneRefuses -> LiveAct(allowWords(leaves.microphone), phone.microphone)
    Heard.NeedsLocalNetwork -> LiveAct(allowWords(leaves.network), phone.localNetwork)
    Heard.MicrophoneClosed -> LiveAct(stringResource(Res.string.recite_open_mic), again)
    Heard.OtherPhone -> LiveAct(stringResource(Res.string.recite_join_here), again)
    Heard.Joining, Heard.NoLeave, Heard.Stopped, is Heard.Failed ->
        LiveAct(stringResource(Res.string.recite_retry), again)
}

@Composable
private fun allowWords(leave: PhoneLeave) =
    stringResource(if (leave == PhoneLeave.Refused) Res.string.recite_open_settings else Res.string.recite_allow)

/**
 * In a break, that his sound is not there, why, and the one thing that can be done: a line over the foot, since a
 * break may be silent and nobody waits for him. Null while it is as it should be, and while he recites, where not
 * being heard takes the foot's place ([Unheard]).
 */
@Composable
private fun notice(
    live: RecitedLive,
    leaves: PhoneLeaves,
    phone: PhoneAsks,
    onIntent: (ReciteIntent) -> Unit,
): (@Composable () -> Unit)? {
    if (live.reciting) return null
    val words = when (val heard = live.heard) {
        Heard.Yes, Heard.InBreak, Heard.ClosedByHim, Heard.Joining -> return null
        Heard.NoLeave -> stringResource(Res.string.recite_unheard_leave)
        Heard.Cut -> stringResource(Res.string.recite_unheard_cut)
        Heard.PhoneRefuses -> stringResource(Res.string.recite_unheard_phone)
        Heard.MicrophoneClosed -> stringResource(Res.string.recite_unheard_closed)
        Heard.NeedsLocalNetwork -> stringResource(Res.string.recite_unheard_network)
        Heard.OtherPhone -> stringResource(Res.string.recite_unheard_other)
        Heard.Stopped -> stringResource(Res.string.recite_unheard_stopped)
        is Heard.Failed -> stringResource(
            Res.string.recite_unheard_failed_break,
            heard.problem.words()?.body.orEmpty(),
        )
    }
    val act = mending(live.heard, leaves, phone) { onIntent(ReciteIntent.TryToBeHeard) }
    return { NotHeardNotice(words, act = act) }
}

// What is said in the live's place.

@Composable
private fun ColumnScope.Said(page: RecitePage, format: AppFormatter, onIntent: (ReciteIntent) -> Unit) {
    val back = LiveAct(stringResource(Res.string.live_ok), { onIntent(ReciteIntent.Back) })
    when (page) {
        RecitePage.Loading -> Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
            SystemLine(stringResource(Res.string.recite_loading))
        }
        RecitePage.NoVoice -> Stopped(
            title = stringResource(Res.string.recite_no_voice),
            text = stringResource(Res.string.recite_no_voice_text),
            act = back,
        )
        is RecitePage.Lost -> Stopped(
            title = stringResource(Res.string.live_lost),
            text = page.failed.words(),
            act = LiveAct(stringResource(Res.string.live_retry), { onIntent(ReciteIntent.Return) })
                .takeIf { page.failed.problem?.words()?.let { it.action(ProblemButton.Retry) != null } ?: true },
            second = LiveAct(stringResource(Res.string.live_leave), { onIntent(ReciteIntent.Back) }),
            icon = AppIcon.Warning,
        )
        is RecitePage.Ended -> Stopped(
            title = stringResource(Res.string.live_ended),
            text = endedWords(page, format),
            act = back,
            icon = AppIcon.Done,
        )
        RecitePage.RoleGone -> Stopped(
            title = stringResource(Res.string.recite_role_gone),
            text = stringResource(Res.string.recite_role_gone_text),
            act = back,
        )
        is RecitePage.Refused -> Stopped(
            title = stringResource(
                when (page.why) {
                    Refusal.NotTheReciter -> Res.string.recite_not_yours
                    Refusal.NotAReciter -> Res.string.recite_no_role
                    Refusal.NeedsAccount -> Res.string.recite_needs_account
                    else -> Res.string.recite_refused
                },
            ),
            text = stringResource(Res.string.recite_not_yours_text).takeIf { page.why == Refusal.NotTheReciter },
            act = back,
        )
        is RecitePage.Check, is RecitePage.OnAir -> Unit
    }
}

/** How it ended, where it was not he who ended it; and how long it lasted. */
@Composable
private fun endedWords(page: RecitePage.Ended, format: AppFormatter): String? {
    val how = when (page.reason) {
        EndReason.ByAModerator -> stringResource(Res.string.recite_ended_by_moderator)
        EndReason.ReciterAway -> stringResource(Res.string.recite_ended_away)
        EndReason.NotBegun -> stringResource(Res.string.live_ended_not_begun)
        EndReason.ByTheReciter, null -> null
    }
    val lasted = page.lasted?.let { stringResource(Res.string.recite_ended_lasted, lastedWords(it, format)) }
    return listOfNotNull(how, lasted).takeIf { it.isNotEmpty() }?.joinToString(" ")
}

/**
 * S3c: who nudged him, and where; the word itself has the wavy line on his page. It stays until «تمّ», or until he
 * reads on. The name stands first, as of one who says it, so that it is never taken for the word. Without a word in
 * front of him ([atTheWord] is false: the ayah alone, or he has turned the page already) it names the ayah.
 */
@Composable
private fun NudgeLine(nudge: HisNudge, atTheWord: Boolean, format: AppFormatter, onIntent: (ReciteIntent) -> Unit) {
    val name = nudge.name?.let(format::isolate)
    val at = format.digits(nudge.ayah.ayah)
    Toast(
        text = when {
            name != null && atTheWord -> stringResource(Res.string.recite_nudged_word_by, name)
            name != null -> stringResource(Res.string.recite_nudged_by, name, at)
            atTheWord -> stringResource(Res.string.recite_nudged_word)
            else -> stringResource(Res.string.recite_nudged, at)
        },
        modifier = Modifier
            .padding(horizontal = Space.s14, vertical = Space.s6)
            .semantics { liveRegion = LiveRegionMode.Polite },
        icon = AppIcon.Nudge,
        action = stringResource(Res.string.recite_nudge_done),
        onAction = { onIntent(ReciteIntent.NudgeSeen) },
    )
}

/** «يسمعك المستمعون الآن.», and while nobody listens «صوتك يصل إلى البث الآن.». */
private fun heardNowWords(live: RecitedLive): StringResource =
    if (live.listeners > 0) Res.string.recite_heard_now else Res.string.recite_sent_now

/**
 * The words of the one line after a press or a return. Back while he recites and heard, it says that he is (S3f); back
 * with a microphone that is not heard, only that he is back; back in a break, what to press.
 */
@Composable
private fun saidWords(said: ReciteSaid?, live: RecitedLive?, format: AppFormatter): String? = when (said) {
    null -> null
    is ReciteSaid.Returned -> stringResource(
        when {
            said.inBreak -> Res.string.recite_returned_break
            live?.heard == Heard.Yes -> heardNowWords(live)
            else -> Res.string.live_returned
        },
    )
    is ReciteSaid.WillShow -> stringResource(Res.string.recite_will_show, placeWords(said.place, format))
    is ReciteSaid.NotDone -> notDone(said.problem)
    is ReciteSaid.DoneInChat -> doneInChat(said.act, said.name, format)
}

/** The one line itself, the dark one, said by itself to a screen reader when it comes. */
@Composable
private fun SaidToast(text: String, said: ReciteSaid?, modifier: Modifier = Modifier) {
    Box(modifier) {
        Toast(
            text,
            modifier = Modifier
                .padding(horizontal = Space.s14, vertical = Space.s6)
                .semantics { liveRegion = LiveRegionMode.Polite },
            icon = AppIcon.Warning.takeIf { said is ReciteSaid.NotDone },
        )
    }
}

/**
 * Over what stands before it in a column, at that one's foot, and taking no room of its own: a line of confirmation
 * covers for its time, and moves nothing.
 */
private fun Modifier.overWhatFollows(): Modifier = layout { measurable, constraints ->
    val line = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
    layout(line.width, 0) { line.place(0, -line.height) }
}

@Composable
private fun notDone(problem: Problem?): String = problem?.words()?.body
    ?.let { stringResource(Res.string.recite_not_done, it) }
    ?: stringResource(Res.string.recite_not_done_refused)

// S7.

/** «أنهِ البث؟»: what was recited, how long and to how many, and the two answers. «تراجع», the scrim and Back stay. */
@Composable
private fun EndSheet(state: ReciteUiState, format: AppFormatter, onIntent: (ReciteIntent) -> Unit, still: Boolean) {
    val live = lastOf(state.live)
    ModalSheet(
        visible = state.sheet == LeavingSheet.End && state.live != null,
        onDismiss = { onIntent(ReciteIntent.Stay) },
        reducedMotion = still || LocalReducedMotion.current,
        actions = {
            TwoAnswers(
                stay = stringResource(Res.string.recite_end_no),
                go = stringResource(Res.string.recite_end_yes),
                enabled = !state.busy,
                onStay = { onIntent(ReciteIntent.Stay) },
                onGo = { onIntent(ReciteIntent.End) },
            )
        },
    ) {
        if (live == null) return@ModalSheet
        SheetText(
            title = stringResource(Res.string.recite_end_title),
            text = state.portion?.let { portionWords(it, format) } ?: state.title.orEmpty(),
        )
        RowList(inSheet = true) {
            ListRow(
                stringResource(Res.string.recite_end_lasted),
                trailing = RowTrailing.Value(lastedWords(live.onAirFor, format)),
            )
            Divider()
            ListRow(
                stringResource(Res.string.recite_end_listeners),
                trailing = RowTrailing.Value(format.number(live.listeners)),
            )
            if (live.questions.count > 0) {
                Divider()
                ListRow(
                    stringResource(Res.string.recite_end_questions),
                    trailing = RowTrailing.Value(onAyahsWords(live.questions, format)),
                )
            }
        }
    }
}

/** With no connection the live cannot be ended: what going out does is said, and the choice is his. */
@Composable
private fun LeaveSheet(state: ReciteUiState, onIntent: (ReciteIntent) -> Unit, still: Boolean) = ModalSheet(
    visible = state.sheet == LeavingSheet.LeaveCut,
    onDismiss = { onIntent(ReciteIntent.Stay) },
    reducedMotion = still || LocalReducedMotion.current,
    actions = {
        TwoAnswers(
            stay = stringResource(Res.string.recite_end_no),
            go = stringResource(Res.string.recite_leave_yes),
            enabled = true,
            onStay = { onIntent(ReciteIntent.Stay) },
            onGo = { onIntent(ReciteIntent.End) },
        )
    },
) {
    SheetText(
        title = stringResource(Res.string.recite_leave_title),
        text = stringResource(Res.string.recite_leave_text),
    )
}

/** S7's two answers side by side, the danger form last; from 130% one over the other, so neither is broken. */
@Composable
internal fun TwoAnswers(stay: String, go: String, enabled: Boolean, onStay: () -> Unit, onGo: () -> Unit) {
    val no = @Composable { modifier: Modifier -> Button(stay, onStay, modifier, kind = ButtonKind.Secondary) }
    val yes = @Composable { modifier: Modifier ->
        Button(go, onGo, modifier, kind = ButtonKind.Danger, enabled = enabled)
    }
    if (LocalDensity.current.fontScale >= TextScales.mid) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
            yes(Modifier.fillMaxWidth())
            no(Modifier.fillMaxWidth())
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s8)) {
            no(Modifier.weight(1f))
            yes(Modifier.weight(1f))
        }
    }
}
