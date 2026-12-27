package app.albayt.feature.live

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.FootPlace
import app.albayt.core.designsystem.component.FootPlaces
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.LocalReducedMotion
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.PersonMic
import app.albayt.core.designsystem.component.PersonRole
import app.albayt.core.designsystem.component.PersonVoice
import app.albayt.core.designsystem.component.RequestAnswer
import app.albayt.core.designsystem.component.RequestRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.component.StageGrid
import app.albayt.core.designsystem.component.StagePerson
import app.albayt.core.designsystem.component.StageSeat
import app.albayt.core.designsystem.component.WarningLine
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.feature.live.resources.Res
import app.albayt.feature.live.resources.live_mic_closed
import app.albayt.feature.live.resources.live_mic_open
import app.albayt.feature.live.resources.live_people_count
import app.albayt.feature.live.resources.recite_accept
import app.albayt.feature.live.resources.recite_accept_said
import app.albayt.feature.live.resources.recite_decline
import app.albayt.feature.live.resources.recite_decline_said
import app.albayt.feature.live.resources.recite_mute
import app.albayt.feature.live.resources.recite_mute_note
import app.albayt.feature.live.resources.recite_no_requests
import app.albayt.feature.live.resources.recite_no_requests_text
import app.albayt.feature.live.resources.recite_place_page
import app.albayt.feature.live.resources.recite_place_questions
import app.albayt.feature.live.resources.recite_place_questions_none
import app.albayt.feature.live.resources.recite_place_room
import app.albayt.feature.live.resources.recite_remove
import app.albayt.feature.live.resources.recite_remove_no
import app.albayt.feature.live.resources.recite_remove_note
import app.albayt.feature.live.resources.recite_remove_title
import app.albayt.feature.live.resources.recite_remove_yes
import app.albayt.feature.live.resources.recite_requests
import app.albayt.feature.live.resources.recite_stage
import app.albayt.feature.live.resources.recite_stage_full
import app.albayt.feature.live.resources.recite_take_down
import app.albayt.feature.live.resources.recite_take_down_note
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The places of a break, over the foot's own row: the page, the room with how many are on its stage, the questions. */
@Composable
internal fun BreakPlaces(
    live: RecitedLive,
    place: BreakPlace,
    format: AppFormatter,
    onIntent: (ReciteIntent) -> Unit,
) {
    val asks = live.requests.size
    val questions = live.questions.count
    FootPlaces(
        places = listOf(
            FootPlace(stringResource(Res.string.recite_place_page), AppIcon.Quran),
            FootPlace(
                label = stringResource(Res.string.recite_place_room, format.digits(live.stage.size)),
                icon = AppIcon.People,
                state = listOfNotNull(
                    onStageSaid(live.stage.size, format),
                    if (asks > 0) requestsSaid(asks, format) else null,
                ).let(format::parts),
                waits = asks > 0,
            ),
            FootPlace(
                label = if (questions > 0) {
                    stringResource(Res.string.recite_place_questions, format.number(questions))
                } else {
                    stringResource(Res.string.recite_place_questions_none)
                },
                icon = AppIcon.Ask,
                state = if (questions > 0) questionsSaid(questions, format) else null,
            ),
        ),
        selected = place.ordinal,
        onSelect = { onIntent(ReciteIntent.GoTo(BreakPlace.entries[it])) },
    )
}

/**
 * «الغرفة» (S5), in a break: everyone on the stage in circles that live with their voices, each but his own a way to
 * what he may do about that person; and under them everyone who asks to join, the longest waiting first, with the two
 * answers. While the stage is full that is said and nobody can be accepted.
 *
 * The board has the chat under the requests: it is not built, and nothing here speaks of it.
 */
@Composable
internal fun Room(
    live: RecitedLive,
    voices: RoomVoices,
    enabled: Boolean,
    format: AppFormatter,
    onIntent: (ReciteIntent) -> Unit,
    modifier: Modifier = Modifier,
) = Column(
    modifier.fillMaxSize().background(AppTheme.colors.bg).verticalScroll(rememberScrollState())
        .padding(top = Space.s8, bottom = Space.s14),
    verticalArrangement = Arrangement.spacedBy(Space.s8),
) {
    SectionHeader(
        stringResource(Res.string.recite_stage),
        value = stringResource(
            Res.string.live_people_count,
            format.digits(live.stage.size),
            format.digits(live.seats),
        ),
    )
    val open = stringResource(Res.string.live_mic_open)
    val closed = stringResource(Res.string.live_mic_closed)
    val act = { person: OnStage -> { onIntent(ReciteIntent.OpenPerson(person.id)) } }
    StageGrid(
        live.stage.map { person ->
            StageSeat(
                person = StagePerson(nameOf(person), person.picture),
                mic = if (person.micOpen) PersonMic.Open else PersonMic.Closed,
                micSaid = if (person.micOpen) open else closed,
                role = PersonRole.Reciter.takeIf { person.isReciter },
                voice = if (person.id in voices.speaking) {
                    PersonVoice.Heard { voices.levelOf(person.id) }
                } else {
                    PersonVoice.Still
                },
                onClick = act(person).takeIf { !person.isReciter },
            )
        },
        Modifier.padding(horizontal = Space.screenGutter),
        five = true,
    )
    Requests(live, enabled, format, onIntent)
}

@Composable
private fun Requests(live: RecitedLive, enabled: Boolean, format: AppFormatter, onIntent: (ReciteIntent) -> Unit) {
    val requests = live.requests
    SectionHeader(
        stringResource(Res.string.recite_requests),
        value = format.digits(requests.size).takeIf { requests.isNotEmpty() },
    )
    if (requests.isEmpty()) {
        EmptyState(
            title = stringResource(Res.string.recite_no_requests),
            body = stringResource(Res.string.recite_no_requests_text),
            action = null,
            onAction = { },
        )
        return
    }
    if (live.isFull) {
        WarningLine(
            stringResource(Res.string.recite_stage_full),
            Modifier.padding(horizontal = Space.screenGutter),
        )
    }
    RowList {
        requests.forEachIndexed { index, request ->
            if (index > 0) Divider()
            val name = nameOf(request)
            RequestRow(
                name = name,
                line = waitedWords(request.minutes, format),
                decline = RequestAnswer(
                    stringResource(Res.string.recite_decline),
                    stringResource(Res.string.recite_decline_said, format.isolate(name)),
                    { onIntent(ReciteIntent.Decline(request.id)) }.takeIf { enabled },
                ),
                accept = RequestAnswer(
                    stringResource(Res.string.recite_accept),
                    stringResource(Res.string.recite_accept_said, format.isolate(name)),
                    { onIntent(ReciteIntent.Accept(request.id)) }.takeIf { enabled && !live.isFull },
                ),
                picture = request.picture,
            )
        }
    }
}

/**
 * What he may do about a person of the stage (S5, by the rules: "mute, take down, remove", and never the reciter):
 * each with what comes of it. Removing cannot be undone, so it is asked once more in the same sheet.
 */
@Composable
internal fun PersonSheet(
    state: ReciteUiState,
    format: AppFormatter,
    onIntent: (ReciteIntent) -> Unit,
    still: Boolean,
) {
    val on = state.live
    val about = state.about
    val person = on?.stage?.firstOrNull { it.id == about?.person }
    val removing = about?.removing == true
    ModalSheet(
        visible = person != null,
        onDismiss = { onIntent(ReciteIntent.ClosePerson) },
        reducedMotion = still || LocalReducedMotion.current,
        actions = {
            if (removing) {
                TwoAnswers(
                    stay = stringResource(Res.string.recite_remove_no),
                    go = stringResource(Res.string.recite_remove_yes),
                    enabled = !state.busy,
                    onStay = { onIntent(ReciteIntent.ClosePerson) },
                    onGo = { onIntent(ReciteIntent.Remove) },
                )
            }
        },
    ) {
        if (person == null) return@ModalSheet
        if (removing) {
            SheetText(
                title = stringResource(Res.string.recite_remove_title),
                text = format.parts(nameOf(person), stringResource(Res.string.recite_remove_note)),
            )
            return@ModalSheet
        }
        SheetText(
            title = nameOf(person),
            text = stringResource(if (person.micOpen) Res.string.live_mic_open else Res.string.live_mic_closed),
        )
        val acts = listOfNotNull(
            Act(Res.string.recite_mute, Res.string.recite_mute_note, AppIcon.MicClosed, ReciteIntent.Mute)
                .takeIf { person.micOpen },
            Act(
                Res.string.recite_take_down,
                Res.string.recite_take_down_note,
                AppIcon.Listeners,
                ReciteIntent.TakeDown,
            ),
            Act(Res.string.recite_remove, Res.string.recite_remove_note, AppIcon.SignOut, ReciteIntent.AskRemove),
        )
        RowList(inSheet = true) {
            acts.forEachIndexed { index, act ->
                if (index > 0) Divider()
                ListRow(
                    title = stringResource(act.title),
                    subtitle = stringResource(act.note),
                    icon = act.icon,
                    onClick = { onIntent(act.asks) }.takeIf { !state.busy },
                )
            }
        }
    }
}

private class Act(
    val title: StringResource,
    val note: StringResource,
    val icon: AppIcon,
    val asks: ReciteIntent,
)
