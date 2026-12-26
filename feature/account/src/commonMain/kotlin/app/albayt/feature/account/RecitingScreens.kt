package app.albayt.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.AccountHead
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.NoteField
import app.albayt.core.designsystem.component.PersonRow
import app.albayt.core.designsystem.component.PersonRowBlocks
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.component.Toast
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.live.RequestState
import app.albayt.core.localization.AppFormatter
import app.albayt.core.realtime.RequestForm
import app.albayt.core.realtime.Said
import app.albayt.feature.account.resources.Res
import app.albayt.feature.account.resources.account_since
import app.albayt.feature.account.resources.leave_no
import app.albayt.feature.account.resources.reciting_accepted
import app.albayt.feature.account.resources.reciting_accepted_text
import app.albayt.feature.account.resources.reciting_again
import app.albayt.feature.account.resources.reciting_again_now
import app.albayt.feature.account.resources.reciting_again_on
import app.albayt.feature.account.resources.reciting_answer
import app.albayt.feature.account.resources.reciting_begin
import app.albayt.feature.account.resources.reciting_begin_failed
import app.albayt.feature.account.resources.reciting_beginning
import app.albayt.feature.account.resources.reciting_declined
import app.albayt.feature.account.resources.reciting_declined_at
import app.albayt.feature.account.resources.reciting_declined_with
import app.albayt.feature.account.resources.reciting_discard
import app.albayt.feature.account.resources.reciting_discard_text
import app.albayt.feature.account.resources.reciting_discard_title
import app.albayt.feature.account.resources.reciting_draft_failed
import app.albayt.feature.account.resources.reciting_failed
import app.albayt.feature.account.resources.reciting_intro_1
import app.albayt.feature.account.resources.reciting_intro_2
import app.albayt.feature.account.resources.reciting_intro_4
import app.albayt.feature.account.resources.reciting_intro_text
import app.albayt.feature.account.resources.reciting_intro_title
import app.albayt.feature.account.resources.reciting_kept
import app.albayt.feature.account.resources.reciting_notice_arrives
import app.albayt.feature.account.resources.reciting_notice_never
import app.albayt.feature.account.resources.reciting_notice_not_here
import app.albayt.feature.account.resources.reciting_open_text
import app.albayt.feature.account.resources.reciting_send
import app.albayt.feature.account.resources.reciting_send_failed
import app.albayt.feature.account.resources.reciting_send_incomplete
import app.albayt.feature.account.resources.reciting_sending
import app.albayt.feature.account.resources.reciting_sent
import app.albayt.feature.account.resources.reciting_sent_at
import app.albayt.feature.account.resources.reciting_take_back
import app.albayt.feature.account.resources.reciting_take_back_failed
import app.albayt.feature.account.resources.reciting_take_back_text
import app.albayt.feature.account.resources.reciting_take_back_title
import app.albayt.feature.account.resources.reciting_taken_back
import app.albayt.feature.account.resources.reciting_taking_back
import app.albayt.feature.account.resources.reciting_talked
import app.albayt.feature.account.resources.reciting_talked_at
import app.albayt.feature.account.resources.reciting_title
import app.albayt.feature.account.resources.reciting_written
import app.albayt.feature.account.resources.reciting_zone
import app.albayt.feature.account.resources.request_accept
import app.albayt.feature.account.resources.request_accept_failed
import app.albayt.feature.account.resources.request_accept_text
import app.albayt.feature.account.resources.request_accept_title
import app.albayt.feature.account.resources.request_accepted_at
import app.albayt.feature.account.resources.request_accepting
import app.albayt.feature.account.resources.request_decline
import app.albayt.feature.account.resources.request_decline_failed
import app.albayt.feature.account.resources.request_decline_field
import app.albayt.feature.account.resources.request_decline_note
import app.albayt.feature.account.resources.request_decline_text
import app.albayt.feature.account.resources.request_decline_text_told
import app.albayt.feature.account.resources.request_decline_title
import app.albayt.feature.account.resources.request_declined_at
import app.albayt.feature.account.resources.request_declined_with
import app.albayt.feature.account.resources.request_declining
import app.albayt.feature.account.resources.request_form
import app.albayt.feature.account.resources.request_gone
import app.albayt.feature.account.resources.request_gone_text
import app.albayt.feature.account.resources.request_no
import app.albayt.feature.account.resources.request_title
import app.albayt.feature.account.resources.requests_answered
import app.albayt.feature.account.resources.requests_empty
import app.albayt.feature.account.resources.requests_empty_arrives
import app.albayt.feature.account.resources.requests_empty_not_here
import app.albayt.feature.account.resources.requests_empty_text
import app.albayt.feature.account.resources.requests_failed
import app.albayt.feature.account.resources.requests_open
import app.albayt.feature.account.resources.requests_row_accepted
import app.albayt.feature.account.resources.requests_row_declined
import app.albayt.feature.account.resources.requests_row_sent
import app.albayt.feature.account.resources.requests_row_talked
import app.albayt.feature.account.resources.requests_title
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * «طلبك أن تتلو», stateless: a member's own request to become a reciter (ADR 0054; docs/specs/screens/account.md,
 * "The request to recite"). One page for the whole of it, as the service says where it stands:
 *
 * - **No request:** what one is, who reads it, how an answer is learnt of and how long it is kept; then «ابدأ الطلب».
 * - **Being written:** the four questions, each a tall field with one plain line that says why it is asked, and
 *   the phone's time zone under the days and hours; «أرسل الطلب» once each has words; «احذف ما كتبت».
 * - **Sent, in conversation:** where it stands, what was written, the conversation with its field, «اسحب الطلب».
 * - **Accepted, declined:** the answer, with the decline's sentence if one was given and the day asking again
 *   becomes possible; what was written and what was said, read and not changed.
 *
 * The page says only what is true: whether a notice of an answer or of a message comes to this phone, and it
 * promises none that will not come.
 */
@Composable
fun RecitingRequestScreen(
    state: RecitingRequestUiState,
    onIntent: (RecitingRequestIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    val format = formatter()
    val title = stringResource(Res.string.reciting_title)
    Box(modifier.fillMaxSize()) {
        RequestFrame(title, state.closed, { onIntent(RecitingRequestIntent.Back) }) {
            Stale(state.stale) { onIntent(RecitingRequestIntent.Shown) }
            when (val stage = state.stage) {
                RecitingStage.Asking -> if (rememberLoadingBlocksShown(true)) PersonRowBlocks()
                is RecitingStage.Unknown ->
                    NotAsked(Res.string.reciting_failed, stage.problem) { onIntent(RecitingRequestIntent.Shown) }
                RecitingStage.None -> Intro(state, onIntent, reducedMotion)
                RecitingStage.Writing -> Writing(state, onIntent, reducedMotion, format)
                is RecitingStage.Sent -> Sent(state, stage.standing, onIntent, reducedMotion, format)
            }
        }
        TakenBack(state.takenBack, onIntent)
        TakeBackSheet(state, onIntent, reducedMotion)
    }
}

/** What a request is, before anything is asked of the person. */
@Composable
private fun Intro(state: RecitingRequestUiState, onIntent: (RecitingRequestIntent) -> Unit, reducedMotion: Boolean) {
    SheetText(
        title = stringResource(Res.string.reciting_intro_title),
        text = stringResource(Res.string.reciting_intro_text),
        modifier = Modifier.padding(horizontal = Space.s20).padding(top = Space.s8),
    )
    Column(Modifier.padding(top = Space.s12), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        Words(stringResource(Res.string.reciting_intro_1))
        Words(stringResource(Res.string.reciting_intro_2))
        Words(stringResource(state.notice.words()))
        Words(stringResource(Res.string.reciting_intro_4))
    }
    Refused(state.refused)
    Asked(state, RecitingWork.Beginning, onIntent, reducedMotion)
    Button(
        text = stringResource(Res.string.reciting_begin),
        onClick = { onIntent(RecitingRequestIntent.Begin) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).padding(top = Space.s12),
        enabled = state.work == null,
    )
}

/** What is being asked of the service, and what could not be asked, each in its line. */
@Composable
private fun Asked(
    state: RecitingRequestUiState,
    work: RecitingWork,
    onIntent: (RecitingRequestIntent) -> Unit,
    reducedMotion: Boolean,
) {
    val (busy, failed) = when (work) {
        RecitingWork.Beginning -> Res.string.reciting_beginning to Res.string.reciting_begin_failed
        RecitingWork.Sending -> Res.string.reciting_sending to Res.string.reciting_send_failed
        RecitingWork.TakingBack -> Res.string.reciting_taking_back to Res.string.reciting_take_back_failed
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.s20)) {
        Working(busy, state.work == work, reducedMotion)
        if (state.failedAt == work) Failure(failed, state.failed) { onIntent(RecitingRequestIntent.Retry) }
    }
}

/** The four questions. A field takes no key while the request is on its way. */
@Composable
private fun Writing(
    state: RecitingRequestUiState,
    onIntent: (RecitingRequestIntent) -> Unit,
    reducedMotion: Boolean,
    format: AppFormatter,
) {
    val colors = AppTheme.colors
    Words(stringResource(Res.string.reciting_intro_2), Modifier.padding(top = Space.s8))
    RequestQuestion.entries.forEach { question ->
        Column(
            Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).padding(top = Space.s16),
            verticalArrangement = Arrangement.spacedBy(Space.s8),
        ) {
            BasicText(
                stringResource(question.words()),
                style = AppTheme.text.label.copy(color = colors.text),
                modifier = Modifier.semantics { heading() },
            )
            val answer = state.form.answer(question)
            NoteField(
                value = answer,
                onValueChange = { onIntent(RecitingRequestIntent.Typed(question, it)) },
                placeholder = stringResource(Res.string.reciting_answer),
                note = stringResource(question.why()),
                count = count(answer.length, RequestForm.LONGEST_ANSWER, format),
            )
            if (question == RequestQuestion.SuitableTimes) {
                BasicText(
                    stringResource(Res.string.reciting_zone, format.isolate(state.timeZone)),
                    style = AppTheme.text.caption.copy(color = colors.textMuted),
                    modifier = Modifier.padding(horizontal = Space.s4),
                )
            }
        }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.s20).padding(top = Space.s8)) {
        if (state.failedAt == null) {
            Failure(Res.string.reciting_draft_failed, state.draftFailed) { onIntent(RecitingRequestIntent.Retry) }
        }
    }
    Refused(state.refused)
    Asked(state, RecitingWork.Sending, onIntent, reducedMotion)
    Asked(state, RecitingWork.TakingBack, onIntent, reducedMotion)
    if (!state.form.complete) Words(stringResource(Res.string.reciting_send_incomplete))
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).padding(top = Space.s8),
        verticalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        Button(
            text = stringResource(Res.string.reciting_send),
            onClick = { onIntent(RecitingRequestIntent.Send) },
            modifier = Modifier.fillMaxWidth(),
            enabled = state.work == null && state.form.complete,
        )
        Button(
            text = stringResource(Res.string.reciting_discard),
            onClick = { onIntent(RecitingRequestIntent.AskTakeBack) },
            modifier = Modifier.fillMaxWidth(),
            kind = ButtonKind.Text,
            enabled = state.work == null,
        )
    }
}

/** Sent and waiting, or answered: where it stands, what was written, and its conversation. */
@Composable
private fun Sent(
    state: RecitingRequestUiState,
    standing: RequestStanding,
    onIntent: (RecitingRequestIntent) -> Unit,
    reducedMotion: Boolean,
    format: AppFormatter,
) {
    when (standing) {
        is RequestStanding.Open -> Standing(
            title = stringResource(if (standing.talked) Res.string.reciting_talked else Res.string.reciting_sent),
            lines = listOf(
                stringResource(
                    if (standing.talked) Res.string.reciting_talked_at else Res.string.reciting_sent_at,
                    standing.since.words(format),
                ),
                stringResource(Res.string.reciting_open_text),
                stringResource(state.notice.words()),
            ),
        )
        is RequestStanding.Accepted -> Standing(
            title = stringResource(Res.string.reciting_accepted),
            lines = listOf(
                stringResource(Res.string.reciting_accepted_text, standing.at.words(format)),
                stringResource(Res.string.reciting_kept),
            ),
        )
        is RequestStanding.Declined -> Declined(state, standing, onIntent, reducedMotion, format)
    }
    Answers(stringResource(Res.string.reciting_written), state.form, format)
    val open = standing is RequestStanding.Open
    Conversation(state.conversation, person = null, over = !open, format = format)
    if (!open) return
    ComposerField(
        composer = state.composer,
        onWrote = { onIntent(RecitingRequestIntent.Wrote(it)) },
        onSay = { onIntent(RecitingRequestIntent.Say) },
        main = true,
        reducedMotion = reducedMotion,
        format = format,
        told = state.notice != NoticeLine.Never,
    )
    Refused(state.refused)
    Asked(state, RecitingWork.TakingBack, onIntent, reducedMotion)
    Button(
        text = stringResource(Res.string.reciting_take_back),
        onClick = { onIntent(RecitingRequestIntent.AskTakeBack) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).padding(top = Space.s8),
        kind = ButtonKind.Danger,
        enabled = state.work == null,
    )
}

/** A decline: when, the sentence if one was given, and the day asking again becomes possible. */
@Composable
private fun Declined(
    state: RecitingRequestUiState,
    standing: RequestStanding.Declined,
    onIntent: (RecitingRequestIntent) -> Unit,
    reducedMotion: Boolean,
    format: AppFormatter,
) {
    val again = if (standing.mayAskAgain) {
        stringResource(Res.string.reciting_again_now)
    } else {
        stringResource(Res.string.reciting_again_on, standing.againOn.words(standing.at.today, format))
    }
    Standing(
        title = stringResource(Res.string.reciting_declined),
        lines = listOf(
            stringResource(Res.string.reciting_declined_at, standing.at.words(format)),
            again,
            stringResource(Res.string.reciting_kept),
        ),
    )
    if (standing.sentence != null) Sentence(stringResource(Res.string.reciting_declined_with), standing.sentence)
    Refused(state.refused)
    Asked(state, RecitingWork.Beginning, onIntent, reducedMotion)
    if (standing.mayAskAgain) {
        Button(
            text = stringResource(Res.string.reciting_again),
            onClick = { onIntent(RecitingRequestIntent.Begin) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).padding(top = Space.s8),
            kind = ButtonKind.Secondary,
            enabled = state.work == null,
        )
    }
}

/** The line that says the request was deleted: at the page's foot for four seconds, and said once. */
@Composable
private fun TakenBack(shown: Boolean, onIntent: (RecitingRequestIntent) -> Unit) {
    if (!shown) return
    LaunchedEffect(Unit) {
        delay(LINE_MS)
        onIntent(RecitingRequestIntent.TakenBackShown)
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Toast(
            stringResource(Res.string.reciting_taken_back),
            modifier = Modifier
                .padding(start = Space.s14, end = Space.s14, bottom = Space.s12)
                .semantics { liveRegion = LiveRegionMode.Polite },
            icon = AppIcon.Done,
        )
    }
}

/**
 * The question before a request is taken back, or what was written is deleted: what goes, at once and for good.
 * Leaving the sheet is «ليس الآن», and changes nothing.
 */
@Composable
private fun TakeBackSheet(
    state: RecitingRequestUiState,
    onIntent: (RecitingRequestIntent) -> Unit,
    reducedMotion: Boolean,
) {
    val writing = lastOf(state.stage.takeIf { state.takingBack }) == RecitingStage.Writing
    ModalSheet(
        visible = state.takingBack,
        onDismiss = { onIntent(RecitingRequestIntent.AnswerTakeBack(takeBack = false)) },
        reducedMotion = reducedMotion,
        actions = {
            Column(Modifier.padding(top = Space.s4), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
                Button(
                    text = stringResource(if (writing) Res.string.reciting_discard else Res.string.reciting_take_back),
                    onClick = { onIntent(RecitingRequestIntent.AnswerTakeBack(takeBack = true)) },
                    modifier = Modifier.fillMaxWidth(),
                    kind = ButtonKind.Danger,
                )
                Button(
                    text = stringResource(Res.string.leave_no),
                    onClick = { onIntent(RecitingRequestIntent.AnswerTakeBack(takeBack = false)) },
                    modifier = Modifier.fillMaxWidth(),
                    kind = ButtonKind.Secondary,
                )
            }
        },
    ) {
        SheetText(
            title = stringResource(
                if (writing) Res.string.reciting_discard_title else Res.string.reciting_take_back_title,
            ),
            text = stringResource(
                if (writing) Res.string.reciting_discard_text else Res.string.reciting_take_back_text,
            ),
        )
    }
}

/**
 * «طلبات التلاوة», stateless: the requests those who may give the reciter's role answer, newest first, those that
 * wait for an answer over those that were answered (which the service keeps for thirty days). A row is the design
 * system's person's row: the name the person chose, since when they are in the house, the request's first words,
 * and where it stands.
 */
@Composable
fun RequestsScreen(state: RequestsUiState, onIntent: (RequestsIntent) -> Unit, modifier: Modifier = Modifier) {
    val format = formatter()
    RequestFrame(stringResource(Res.string.requests_title), state.closed, { onIntent(RequestsIntent.Back) }, modifier) {
        Stale(state.stale) { onIntent(RequestsIntent.Shown) }
        when (val requests = state.requests) {
            RequestList.Asking -> if (rememberLoadingBlocksShown(true)) PersonRowBlocks()
            is RequestList.Failed ->
                NotAsked(Res.string.requests_failed, requests.problem) { onIntent(RequestsIntent.Shown) }
            is RequestList.Known -> if (requests.rows.isEmpty()) {
                EmptyState(
                    title = stringResource(Res.string.requests_empty),
                    body = stringResource(
                        when (state.notice) {
                            NoticeLine.Arrives -> Res.string.requests_empty_arrives
                            NoticeLine.NotOnThisPhone -> Res.string.requests_empty_not_here
                            NoticeLine.Never -> Res.string.requests_empty_text
                        },
                    ),
                    action = null,
                    onAction = {},
                    modifier = Modifier.padding(top = Space.s24),
                    icon = AppIcon.Reciter,
                )
            } else {
                val (open, answered) = requests.rows.partition { it.state.open }
                RequestRows(Res.string.requests_open, open, onIntent, format)
                RequestRows(Res.string.requests_answered, answered, onIntent, format)
            }
        }
    }
}

@Composable
private fun RequestRows(
    title: StringResource,
    rows: List<RequestRow>,
    onIntent: (RequestsIntent) -> Unit,
    format: AppFormatter,
) {
    if (rows.isEmpty()) return
    SectionHeader(stringResource(title), Modifier.sectionSpace())
    RowList {
        rows.forEachIndexed { index, row ->
            if (index > 0) Divider()
            val stands = when (row.state) {
                RequestState.InConversation -> Res.string.requests_row_talked
                RequestState.Accepted -> Res.string.requests_row_accepted
                RequestState.Declined -> Res.string.requests_row_declined
                RequestState.Sent, RequestState.BeingWritten, RequestState.TakenBack -> Res.string.requests_row_sent
            }
            PersonRow(
                name = row.name.words(),
                picture = row.picture,
                lines = listOfNotNull(
                    since(row.since, format),
                    row.firstWords.takeIf { it.isNotEmpty() },
                    stringResource(stands, row.at.words(format)),
                ),
                account = true,
                trailing = RowTrailing.Chevron,
                onClick = { onIntent(RequestsIntent.Open(row.person)) },
            )
        }
    }
}

/** «في البيت منذ مارس ٢٠٢٦». */
@Composable
private fun since(day: LocalDate, format: AppFormatter): String =
    stringResource(Res.string.account_since, stringResource(monthName(day.month.number)), format.digits(day.year))

/**
 * One request, stateless, for one who answers it: who asks and since when they are in the house, where the request
 * stands, the whole of what was written, the conversation with its field, and «اقبل» over «اعتذر». Each of the two
 * is asked about first, in a sheet. After the answer nothing can be written or pressed.
 */
@Composable
fun RequestAnswerScreen(
    state: RequestAnswerUiState,
    onIntent: (RequestAnswerIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    val format = formatter()
    val name = lastOf((state.stage as? AnswerStage.Shown)?.name)
    Box(modifier.fillMaxSize()) {
        RequestFrame(stringResource(Res.string.request_title), state.closed, { onIntent(RequestAnswerIntent.Back) }) {
            Stale(state.stale) { onIntent(RequestAnswerIntent.Shown) }
            when (val stage = state.stage) {
                AnswerStage.Asking -> if (rememberLoadingBlocksShown(true)) PersonRowBlocks()
                is AnswerStage.Unknown ->
                    NotAsked(Res.string.reciting_failed, stage.problem) { onIntent(RequestAnswerIntent.Shown) }
                AnswerStage.Gone -> EmptyState(
                    title = stringResource(Res.string.request_gone),
                    body = stringResource(Res.string.request_gone_text),
                    action = null,
                    onAction = {},
                    modifier = Modifier.padding(top = Space.s24),
                )
                is AnswerStage.Shown -> Opened(state, stage, onIntent, reducedMotion, format)
            }
            // The reason of a request that is no longer there is said over what the page now holds.
            if (state.stage !is AnswerStage.Shown) Refused(state.refused)
        }
        AcceptSheet(state.accepting, name, onIntent, reducedMotion, format)
        DeclineSheet(state.declining, name, state.told, onIntent, reducedMotion, format)
    }
}

@Composable
private fun Opened(
    state: RequestAnswerUiState,
    stage: AnswerStage.Shown,
    onIntent: (RequestAnswerIntent) -> Unit,
    reducedMotion: Boolean,
    format: AppFormatter,
) {
    val name = stage.name.words()
    AccountHead(name = name, pictureNumber = stage.picture, line = since(stage.since, format))
    when (val standing = stage.standing) {
        is RequestStanding.Open -> Words(
            stringResource(
                if (standing.talked) Res.string.requests_row_talked else Res.string.requests_row_sent,
                standing.since.words(format),
            ),
        )
        is RequestStanding.Accepted ->
            Words(stringResource(Res.string.request_accepted_at, standing.at.words(format)))
        is RequestStanding.Declined -> {
            Words(stringResource(Res.string.request_declined_at, standing.at.words(format)))
            if (standing.sentence != null) {
                Sentence(stringResource(Res.string.request_declined_with), standing.sentence)
            }
        }
    }
    Answers(stringResource(Res.string.request_form), state.form, format)
    val open = stage.standing is RequestStanding.Open
    Conversation(state.conversation, person = name, over = !open, format = format)
    Refused(state.refused)
    if (!open) return
    ComposerField(
        composer = state.composer,
        onWrote = { onIntent(RequestAnswerIntent.Wrote(it)) },
        onSay = { onIntent(RequestAnswerIntent.Say) },
        main = false,
        reducedMotion = reducedMotion,
        format = format,
        told = state.told,
    )
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).padding(top = Space.s16),
        verticalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        Button(
            text = stringResource(Res.string.request_accept),
            onClick = { onIntent(RequestAnswerIntent.AskAccept) },
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            text = stringResource(Res.string.request_decline),
            onClick = { onIntent(RequestAnswerIntent.AskDecline) },
            modifier = Modifier.fillMaxWidth(),
            kind = ButtonKind.Secondary,
        )
    }
}

/**
 * The question before «اقبل»: what the account gains at once, and where that is written. Its head names the person
 * after a colon, as they wrote their name. Leaving the sheet is «تراجع».
 */
@Composable
private fun AcceptSheet(
    sheet: AcceptSheet?,
    name: PersonName?,
    onIntent: (RequestAnswerIntent) -> Unit,
    reducedMotion: Boolean,
    format: AppFormatter,
) {
    val shown = lastOf(sheet)
    ModalSheet(
        visible = sheet != null,
        onDismiss = { onIntent(RequestAnswerIntent.AnswerAccept(accept = false)) },
        reducedMotion = reducedMotion,
        actions = {
            Column(Modifier.padding(top = Space.s4), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
                Button(
                    text = stringResource(Res.string.request_accept),
                    onClick = { onIntent(RequestAnswerIntent.AnswerAccept(accept = true)) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = shown?.busy != true,
                )
                Button(
                    text = stringResource(Res.string.request_no),
                    onClick = { onIntent(RequestAnswerIntent.AnswerAccept(accept = false)) },
                    modifier = Modifier.fillMaxWidth(),
                    kind = ButtonKind.Secondary,
                    enabled = shown?.busy != true,
                )
            }
        },
    ) {
        SheetText(
            title = stringResource(Res.string.request_accept_title, name?.inSentence(format).orEmpty()),
            text = stringResource(Res.string.request_accept_text),
        )
        if (shown != null) {
            Working(Res.string.request_accepting, shown.busy, reducedMotion)
            Failure(Res.string.request_accept_failed, shown.failed) {
                onIntent(RequestAnswerIntent.AnswerAccept(accept = true))
            }
        }
    }
}

/**
 * «اعتذر», with the sentence it may carry: what the person will read, and when they may ask again. [told]: the
 * service tells the person's phones of the answer, which the sheet then says.
 */
@Composable
private fun DeclineSheet(
    sheet: DeclineSheet?,
    name: PersonName?,
    told: Boolean,
    onIntent: (RequestAnswerIntent) -> Unit,
    reducedMotion: Boolean,
    format: AppFormatter,
) {
    val shown = lastOf(sheet)
    ModalSheet(
        visible = sheet != null,
        onDismiss = { onIntent(RequestAnswerIntent.AnswerDecline(decline = false)) },
        reducedMotion = reducedMotion,
        actions = {
            Column(Modifier.padding(top = Space.s4), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
                Button(
                    text = stringResource(Res.string.request_decline),
                    onClick = { onIntent(RequestAnswerIntent.AnswerDecline(decline = true)) },
                    modifier = Modifier.fillMaxWidth(),
                    kind = ButtonKind.Danger,
                    enabled = shown?.busy != true,
                )
                Button(
                    text = stringResource(Res.string.request_no),
                    onClick = { onIntent(RequestAnswerIntent.AnswerDecline(decline = false)) },
                    modifier = Modifier.fillMaxWidth(),
                    kind = ButtonKind.Secondary,
                    enabled = shown?.busy != true,
                )
            }
        },
    ) {
        SheetText(
            title = stringResource(Res.string.request_decline_title, name?.inSentence(format).orEmpty()),
            text = stringResource(
                if (told) Res.string.request_decline_text_told else Res.string.request_decline_text,
            ),
        )
        if (shown != null) {
            val text = shown.text
            NoteField(
                value = text,
                onValueChange = { onIntent(RequestAnswerIntent.SentenceTyped(it)) },
                placeholder = stringResource(Res.string.request_decline_field),
                note = stringResource(Res.string.request_decline_note),
                count = count(text.length, Said.LONGEST, format),
            )
            Working(Res.string.request_declining, shown.busy, reducedMotion)
            Failure(Res.string.request_decline_failed, shown.failed) {
                onIntent(RequestAnswerIntent.AnswerDecline(decline = true))
            }
        }
    }
}

/** How long a line of confirmation stands: four seconds. */
private const val LINE_MS = 4_000L

/** Whether a notice of the answer or of a message reaches this phone, as the person's own page says it. */
private fun NoticeLine.words(): StringResource = when (this) {
    NoticeLine.Arrives -> Res.string.reciting_notice_arrives
    NoticeLine.NotOnThisPhone -> Res.string.reciting_notice_not_here
    NoticeLine.Never -> Res.string.reciting_notice_never
}
