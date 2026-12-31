package app.albayt.feature.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.Card
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.NoteField
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.live.RequestRefusal
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.written
import app.albayt.core.realtime.RequestForm
import app.albayt.core.realtime.Said
import app.albayt.core.ui.ProblemButton
import app.albayt.core.ui.words
import app.albayt.feature.account.resources.Res
import app.albayt.feature.account.resources.account_back
import app.albayt.feature.account.resources.conversation
import app.albayt.feature.account.resources.conversation_empty
import app.albayt.feature.account.resources.conversation_failed
import app.albayt.feature.account.resources.conversation_field
import app.albayt.feature.account.resources.conversation_field_note
import app.albayt.feature.account.resources.conversation_field_note_told
import app.albayt.feature.account.resources.conversation_house
import app.albayt.feature.account.resources.conversation_over
import app.albayt.feature.account.resources.conversation_send
import app.albayt.feature.account.resources.conversation_sending
import app.albayt.feature.account.resources.conversation_you
import app.albayt.feature.account.resources.house_closed_account
import app.albayt.feature.account.resources.reciting_count
import app.albayt.feature.account.resources.reciting_no_answer
import app.albayt.feature.account.resources.reciting_q_before
import app.albayt.feature.account.resources.reciting_q_before_why
import app.albayt.feature.account.resources.reciting_q_looking
import app.albayt.feature.account.resources.reciting_q_looking_why
import app.albayt.feature.account.resources.reciting_q_times
import app.albayt.feature.account.resources.reciting_q_times_why
import app.albayt.feature.account.resources.reciting_q_would
import app.albayt.feature.account.resources.reciting_q_would_why
import app.albayt.feature.account.resources.reciting_stale
import app.albayt.feature.account.resources.reciting_zone_sent
import app.albayt.feature.account.resources.record_day
import app.albayt.feature.account.resources.record_day_year
import app.albayt.feature.account.resources.request_refused_already
import app.albayt.feature.account.resources.request_refused_answers
import app.albayt.feature.account.resources.request_refused_none
import app.albayt.feature.account.resources.request_refused_not_sent
import app.albayt.feature.account.resources.request_refused_not_yet
import app.albayt.feature.account.resources.request_refused_not_yours
import app.albayt.feature.account.resources.request_refused_one
import app.albayt.feature.account.resources.request_refused_over
import app.albayt.feature.account.resources.request_refused_person
import app.albayt.feature.account.resources.request_refused_role
import app.albayt.feature.account.resources.request_refused_role_not_given
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// What the three pages of a request to recite share (ADR 0054). No frame of the design draws them: each piece is
// made of the design system's own (the tall field of A5, a card, a section's head, the lines of a sheet), and the
// conversation is the plainest honest thing, since the design system has no bubble yet (the live's chat, L4, is not
// built): one card for each line, with who wrote it and when over its words.

/** The question a field asks. */
internal fun RequestQuestion.words(): StringResource = when (this) {
    RequestQuestion.WouldRecite -> Res.string.reciting_q_would
    RequestQuestion.LookingFor -> Res.string.reciting_q_looking
    RequestQuestion.RecitedBefore -> Res.string.reciting_q_before
    RequestQuestion.SuitableTimes -> Res.string.reciting_q_times
}

/** Why it is asked: "nothing is asked that the page does not say why it asks" (ADR 0054). */
internal fun RequestQuestion.why(): StringResource = when (this) {
    RequestQuestion.WouldRecite -> Res.string.reciting_q_would_why
    RequestQuestion.LookingFor -> Res.string.reciting_q_looking_why
    RequestQuestion.RecitedBefore -> Res.string.reciting_q_before_why
    RequestQuestion.SuitableTimes -> Res.string.reciting_q_times_why
}

/**
 * The rules' own reason, each in its sentence. It has no `else`: a new reason does not compile until it has its
 * words. [RequestRefusal.RoomClosed] is never said: no page asks for the room yet, and one that did is at fault.
 */
internal fun RequestRefusal.words(): StringResource = when (this) {
    RequestRefusal.NeedsAccount -> Res.string.house_closed_account
    RequestRefusal.HoldsARole -> Res.string.request_refused_role
    RequestRefusal.NotYours -> Res.string.request_refused_not_yours
    RequestRefusal.OnlyThoseWhoAnswer -> Res.string.request_refused_answers
    RequestRefusal.OnlyThePerson -> Res.string.request_refused_person
    RequestRefusal.OneAtATime -> Res.string.request_refused_one
    RequestRefusal.NotYet -> Res.string.request_refused_not_yet
    RequestRefusal.NoRequest -> Res.string.request_refused_none
    RequestRefusal.NotSent -> Res.string.request_refused_not_sent
    RequestRefusal.Over, RequestRefusal.RoomClosed -> Res.string.request_refused_over
    RequestRefusal.RoleNotGiven -> Res.string.request_refused_role_not_given
    RequestRefusal.AlreadySo -> Res.string.request_refused_already
}

/** A day by itself: «٢ يناير», with its year when it is not [today]'s. */
@Composable
internal fun LocalDate.words(today: LocalDate, format: AppFormatter): String {
    val month = stringResource(monthName(month.number))
    return if (year == today.year) {
        stringResource(Res.string.record_day, format.digits(day), month)
    } else {
        stringResource(Res.string.record_day_year, format.digits(day), month, format.digits(year))
    }
}

/**
 * A page of a request: its bar with the way back, and under it what the page holds, which scrolls. Where the page is
 * not this person's ([closed]) it holds one thing: the rules' reason, and the way back.
 */
@Composable
internal fun RequestFrame(
    title: String,
    closed: RequestRefusal?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val back = stringResource(Res.string.account_back)
    Column(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
        TopBar(title = title, back = TopBarBack(back, onBack))
        if (closed != null) {
            EmptyState(
                title = stringResource(closed.words()),
                body = null,
                action = back,
                onAction = onBack,
                modifier = Modifier.padding(top = Space.s24),
                icon = AppIcon.Locked,
            )
        } else {
            Column(
                Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(bottom = Space.s24),
                content = content,
            )
        }
    }
}

/** A line of the page's own words, in `meta`. */
@Composable
internal fun Words(text: String, modifier: Modifier = Modifier) {
    BasicText(
        text,
        style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
        modifier = modifier.fillMaxWidth().padding(horizontal = Space.s20),
    )
}

/** Where the request stands: its state in `subhead`, a heading, and what follows from it under it. */
@Composable
internal fun Standing(title: String, lines: List<String>, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Card(modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).padding(top = Space.s4)) {
        BasicText(
            title,
            style = AppTheme.text.subhead.copy(color = colors.text),
            modifier = Modifier.semantics { heading() },
        )
        lines.forEach { BasicText(it, style = AppTheme.text.meta.copy(color = colors.textMuted)) }
    }
}

/** The sentence a decline carried, as it was written, under the line that says what it is. */
@Composable
internal fun Sentence(label: String, sentence: String) {
    val colors = AppTheme.colors
    Card(Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).padding(top = Space.s8)) {
        Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(Space.s4)) {
            BasicText(label, style = AppTheme.text.caption.copy(color = colors.textMuted))
            BasicText(formatter().written(sentence), style = AppTheme.text.body.copy(color = colors.text))
        }
    }
}

/** The rules' own no, said where it was asked. A screen reader is told when it comes. */
@Composable
internal fun Refused(why: RequestRefusal?) {
    if (why == null) return
    BasicText(
        stringResource(why.words()),
        style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Size.tapTarget)
            .padding(horizontal = Space.s20, vertical = Space.s8)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** What is shown is what the phone last knew: the service could not be asked again. */
@Composable
internal fun Stale(problem: Problem?, onRetry: () -> Unit) {
    if (problem == null) return
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.s20)) {
        Failure(Res.string.reciting_stale, problem, onRetry)
    }
}

/** A page that could not be asked for at all: what, why, and «أعد المحاولة» where trying again means something. */
@Composable
internal fun NotAsked(what: StringResource, problem: Problem, onRetry: () -> Unit) {
    val words = problem.words()
    EmptyState(
        title = stringResource(what),
        body = words?.body,
        action = words?.action(ProblemButton.Retry),
        onAction = onRetry,
        modifier = Modifier.padding(top = Space.s24),
    )
}

/**
 * What was written, question by question, read and not changed: each question in `caption`, its answer under it as
 * the person wrote it. The phone's time zone stands under the days and hours it was sent with.
 */
@Composable
internal fun Answers(title: String, form: RequestForm, format: AppFormatter) {
    val colors = AppTheme.colors
    SectionHeader(title, Modifier.sectionSpace())
    Card(Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter)) {
        RequestQuestion.entries.forEach { question ->
            Column(
                Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(Space.s2),
            ) {
                BasicText(
                    stringResource(question.words()),
                    style = AppTheme.text.caption.copy(color = colors.textMuted),
                )
                BasicText(
                    form.answer(question).takeIf { it.isNotBlank() }?.let(format::written)
                        ?: stringResource(Res.string.reciting_no_answer),
                    style = AppTheme.text.body.copy(color = colors.text),
                )
                if (question == RequestQuestion.SuitableTimes && form.timeZone.isNotBlank()) {
                    BasicText(
                        stringResource(Res.string.reciting_zone_sent, format.isolate(form.timeZone)),
                        style = AppTheme.text.caption.copy(color = colors.textMuted),
                    )
                }
            }
        }
    }
}

/**
 * A request's conversation, oldest first, so the newest line is at the bottom: one card for each line, with which
 * side wrote it and when over its words. [person] names the request's person to those who answer; to the person
 * themselves their own lines are «أنت». The other side is «البيت» to both: a line never says who of the house
 * wrote it. With [over], nothing is written after the answer, and the page says so.
 */
@Composable
internal fun Conversation(lines: List<SaidLine>, person: String?, over: Boolean, format: AppFormatter) {
    val colors = AppTheme.colors
    SectionHeader(stringResource(Res.string.conversation), Modifier.sectionSpace())
    if (lines.isEmpty()) Words(stringResource(Res.string.conversation_empty))
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter),
        verticalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        lines.forEach { line ->
            val byThePerson = line.mine == (person == null)
            val who = when {
                !byThePerson -> stringResource(Res.string.conversation_house)
                person == null -> stringResource(Res.string.conversation_you)
                else -> format.isolate(person)
            }
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                    verticalArrangement = Arrangement.spacedBy(Space.s4),
                ) {
                    BasicText(
                        format.parts(who, line.at.words(format)),
                        style = AppTheme.text.caption.copy(color = colors.textMuted),
                    )
                    BasicText(format.written(line.text), style = AppTheme.text.body.copy(color = colors.text))
                }
            }
        }
    }
    if (over) Words(stringResource(Res.string.conversation_over), Modifier.padding(top = Space.s8))
}

/**
 * The conversation's field, with «أرسل» under it. While a line is on its way neither can be used and a line says
 * so; a line that was not sent says so, in its cause's words, with «أعد المحاولة», and its words stay in the field.
 * [main]: «أرسل» is the page's one main action. [told]: the service tells the other side that there is a message,
 * which the field's note then says; without it the note says the line is read when the app is opened.
 */
@Composable
internal fun ComposerField(
    composer: Composer,
    onWrote: (String) -> Unit,
    onSay: () -> Unit,
    main: Boolean,
    reducedMotion: Boolean,
    format: AppFormatter,
    told: Boolean = false,
) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).padding(top = Space.s12),
        verticalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        NoteField(
            value = composer.text,
            onValueChange = onWrote,
            placeholder = stringResource(Res.string.conversation_field),
            note = stringResource(
                if (told) Res.string.conversation_field_note_told else Res.string.conversation_field_note,
            ),
            count = count(composer.text.length, Said.LONGEST, format),
        )
        Working(Res.string.conversation_sending, composer.sending, reducedMotion)
        Failure(Res.string.conversation_failed, composer.failed, onSay)
        Button(
            text = stringResource(Res.string.conversation_send),
            onClick = onSay,
            modifier = Modifier.fillMaxWidth(),
            kind = if (main) ButtonKind.Primary else ButtonKind.Secondary,
            icon = AppIcon.Send,
            enabled = !composer.sending && composer.text.isNotBlank(),
        )
    }
}

/** How much is written and how much may be: «٣٨ / ٢٠٠٠». */
@Composable
internal fun count(written: Int, most: Int, format: AppFormatter): String =
    stringResource(Res.string.reciting_count, format.digits(written), format.digits(most))
