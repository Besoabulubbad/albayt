package app.albayt.feature.live

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.LiveAct
import app.albayt.core.designsystem.component.LocalReducedMotion
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.PersonRole
import app.albayt.core.designsystem.component.PersonVoice
import app.albayt.core.designsystem.component.RequestAnswer
import app.albayt.core.designsystem.component.RequestRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.SheetPart
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.component.SheetTitle
import app.albayt.core.designsystem.component.StageRow
import app.albayt.core.designsystem.component.SystemLine
import app.albayt.core.designsystem.component.lastOf
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.live.Phase
import app.albayt.core.localization.AppFormatter
import app.albayt.feature.live.resources.Res
import app.albayt.feature.live.resources.live_hand
import app.albayt.feature.live.resources.live_hand_up
import app.albayt.feature.live.resources.live_me
import app.albayt.feature.live.resources.live_mic_closed
import app.albayt.feature.live.resources.live_mic_open
import app.albayt.feature.live.resources.live_mute
import app.albayt.feature.live.resources.live_mute_said
import app.albayt.feature.live.resources.live_people_count
import app.albayt.feature.live.resources.live_people_title
import app.albayt.feature.live.resources.live_person_acts
import app.albayt.feature.live.resources.live_requests_count
import app.albayt.feature.live.resources.live_requests_wait
import app.albayt.feature.live.resources.live_strip_speaking
import app.albayt.feature.live.resources.live_take_down
import app.albayt.feature.live.resources.live_take_down_said
import app.albayt.feature.live.resources.recite_accept
import app.albayt.feature.live.resources.recite_accept_said
import app.albayt.feature.live.resources.recite_decline
import app.albayt.feature.live.resources.recite_decline_said
import app.albayt.feature.live.resources.recite_no_requests
import app.albayt.feature.live.resources.recite_stage
import app.albayt.feature.live.resources.recite_stage_full
import org.jetbrains.compose.resources.stringResource

/**
 * M5: the requests to join and the stage, for whoever runs the live. The requests first, the longest waiting first,
 * each with its two answers. They are answered in a break: while the live is recited they stand there, off, and a line
 * says when. Then the stage, each person with what one press does about them, and by a press on their name with all
 * that may be done ([PersonActsSheet]). Nobody does anything about the reciter, nor about themselves.
 *
 * On a [short] screen the bar has the stage's line in the place of how many listen (Z3): it is said here then.
 *
 * At its end a moderator asks to join as anyone does: their hand is the way here.
 */
@Composable
internal fun StageSheet(
    state: LiveUiState,
    voices: (OnStage) -> PersonVoice,
    format: AppFormatter,
    onIntent: (LiveIntent) -> Unit,
    still: Boolean,
    short: Boolean = false,
) {
    val page = state.page as? LivePage.OnAir
    val tools = state.tools
    val does = { act: ToolIntent -> onIntent(LiveIntent.Tool(act)) }
    val live = lastOf(page?.live) ?: return
    val now = lastOf(tools) ?: return
    ModalSheet(
        visible = tools?.stage == true && page != null,
        onDismiss = { does(ToolIntent.CloseStage) },
        reducedMotion = still || LocalReducedMotion.current,
    ) {
        val title = stringResource(Res.string.live_people_title)
        val onStage = stringResource(
            Res.string.live_people_count,
            format.digits(live.stage.size),
            format.digits(live.seats),
        )
        if (short) {
            SheetText(title = title, text = format.parts(onStage, listenersLine(live.listeners, format)))
        } else {
            SheetTitle(title, value = onStage)
        }
        Requests(now, live, format, enabled = !now.busy && page?.takesPresses == true, does)
        SheetPart(stringResource(Res.string.recite_stage)) {
            RowList(inSheet = true) {
                live.stage.forEachIndexed { index, person ->
                    if (index > 0) Divider()
                    Seated(person, voices(person), format, enabled = !now.busy && page?.takesPresses == true, does)
                }
            }
        }
        (state.standing as? Standing.Listens)?.let { OwnRequest(it.hand, page?.takesPresses == true, onIntent) }
    }
}

@Composable
private fun Requests(
    tools: ToolsAre,
    live: OnAirLive,
    format: AppFormatter,
    enabled: Boolean,
    does: (ToolIntent) -> Unit,
) {
    val requests = tools.requests
    if (requests.isEmpty()) return SystemLine(stringResource(Res.string.recite_no_requests))
    val inBreak = live.phase != Phase.Reciting
    val full = live.stage.size >= live.seats
    SheetPart(
        title = stringResource(Res.string.live_requests_count, format.digits(requests.size)),
        note = when {
            !inBreak -> stringResource(Res.string.live_requests_wait)
            full -> stringResource(Res.string.recite_stage_full)
            else -> null
        },
    ) {
        RowList(inSheet = true) {
            requests.forEachIndexed { index, request ->
                if (index > 0) Divider()
                val name = nameOf(request)
                RequestRow(
                    name = name,
                    line = waitedWords(request.minutes, format),
                    decline = RequestAnswer(
                        stringResource(Res.string.recite_decline),
                        stringResource(Res.string.recite_decline_said, format.isolate(name)),
                        { does(ToolIntent.Decline(request.id)) }.takeIf { enabled && inBreak },
                    ),
                    accept = RequestAnswer(
                        stringResource(Res.string.recite_accept),
                        stringResource(Res.string.recite_accept_said, format.isolate(name)),
                        { does(ToolIntent.Accept(request.id)) }.takeIf { enabled && inBreak && !full },
                    ),
                    picture = request.picture,
                )
            }
        }
    }
}

@Composable
private fun Seated(
    person: OnStage,
    voice: PersonVoice,
    format: AppFormatter,
    enabled: Boolean,
    does: (ToolIntent) -> Unit,
) {
    val name = if (person.isMe) stringResource(Res.string.live_me) else nameOf(person)
    val mayAct = !person.isReciter && !person.isMe
    StageRow(
        name = name,
        line = stringResource(
            when {
                voice is PersonVoice.Heard && !person.isReciter -> Res.string.live_strip_speaking
                person.micOpen -> Res.string.live_mic_open
                else -> Res.string.live_mic_closed
            },
        ),
        picture = person.picture,
        role = PersonRole.Reciter.takeIf { person.isReciter },
        voice = voice,
        mute = RequestAnswer(
            stringResource(Res.string.live_mute),
            stringResource(Res.string.live_mute_said, format.isolate(name)),
            { does(ToolIntent.Mute(person.id)) }.takeIf { enabled },
            AppIcon.MicClosed,
        ).takeIf { mayAct && person.micOpen },
        takeDown = RequestAnswer(
            stringResource(Res.string.live_take_down),
            stringResource(Res.string.live_take_down_said, format.isolate(name)),
            { does(ToolIntent.TakeDown(person.id)) }.takeIf { enabled },
        ).takeIf { mayAct },
        open = LiveAct(stringResource(Res.string.live_person_acts), { does(ToolIntent.OpenPerson(person.id)) })
            .takeIf { mayAct },
    )
}

/** «اطلب الانضمام», for a moderator who listens; sent, the way to take it back. */
@Composable
private fun OwnRequest(hand: HandIs, enabled: Boolean, onIntent: (LiveIntent) -> Unit) = Button(
    stringResource(if (hand == HandIs.Up) Res.string.live_hand_up else Res.string.live_hand),
    { onIntent(LiveIntent.Hand) },
    Modifier.fillMaxWidth(),
    kind = ButtonKind.Secondary,
    icon = AppIcon.Hand,
    enabled = enabled && hand != HandIs.OnItsWay,
)
