package app.albayt.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.AccountHead
import app.albayt.core.designsystem.component.AccountHeadBlocks
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.Card
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.OptionBox
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.component.Toast
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.live.Role
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.opening
import app.albayt.core.ui.ProblemButton
import app.albayt.core.ui.words
import app.albayt.feature.account.resources.Res
import app.albayt.feature.account.resources.account_back
import app.albayt.feature.account.resources.account_number
import app.albayt.feature.account.resources.account_save_failed
import app.albayt.feature.account.resources.accounts_email_hidden
import app.albayt.feature.account.resources.name_saving
import app.albayt.feature.account.resources.part_study_closed_for_all
import app.albayt.feature.account.resources.part_study_for_everyone
import app.albayt.feature.account.resources.person_changed_elsewhere
import app.albayt.feature.account.resources.person_failed
import app.albayt.feature.account.resources.person_gone
import app.albayt.feature.account.resources.person_parts
import app.albayt.feature.account.resources.person_remove_ownership
import app.albayt.feature.account.resources.person_remove_ownership_note
import app.albayt.feature.account.resources.person_role
import app.albayt.feature.account.resources.person_senior_note
import app.albayt.feature.account.resources.person_since
import app.albayt.feature.account.resources.person_title
import app.albayt.feature.account.resources.person_undo
import app.albayt.feature.account.resources.record_given
import app.albayt.feature.account.resources.settings_off
import app.albayt.feature.account.resources.settings_on
import app.albayt.feature.account.resources.take_moderator
import app.albayt.feature.account.resources.take_no
import app.albayt.feature.account.resources.take_ownership
import app.albayt.feature.account.resources.take_reciter
import app.albayt.feature.account.resources.take_senior
import app.albayt.feature.account.resources.take_senior_giving
import app.albayt.feature.account.resources.take_then_member
import app.albayt.feature.account.resources.take_then_role
import app.albayt.feature.account.resources.take_title
import app.albayt.feature.account.resources.take_words
import app.albayt.feature.account.resources.take_yes
import kotlinx.coroutines.delay
import kotlinx.datetime.number
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * «حساب», stateless (design v10 O4, O4b, O4c; docs/specs/screens/account.md): one person as the one who asks may see
 * them, and their role.
 *
 * - **The head** is the design system's: the name people see with the role's tag, the full name, the sign-in email
 *   for an owner's eyes alone («بريد مخفي» for one its person hid), and the account's number with since when.
 * - **«الدور»** is one choice among the roles the service says may be given, the one held marked. Giving asks
 *   nothing; taking away or lowering opens the question (O4b).
 * - **An owner's page** (O4c) has the role's own card in the options' place, and «أزل الإشراف العام» for the top owner
 *   alone. **A person whose role is not the asker's to change** has that card too, and no option.
 * - **While a role is on its way** the options cannot be pressed and a line says so. **A refusal** is said under
 *   the options in the rules' own reason; **a failure** in its cause's line with «أعد المحاولة»; **a role changed
 *   by someone else** in a line of its own.
 * - **«مفتوح لهذا الحساب»** (O4's «مفتوح له») is under the role for an owner's eyes alone: a switch for each part of
 *   the app, and no switch for one that is open for everyone. What became of a switch is said under them.
 * - **A role that was given** is said at the page's foot for five seconds, with «تراجع».
 * - **While the person is asked for:** grey blocks in the head's shape, once the wait has lasted. **An account that
 *   is no longer there** and **a failure** say so, with the way back or «أعد المحاولة».
 */
@Composable
fun PersonScreen(
    state: PersonUiState,
    onIntent: (PersonIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    Box(modifier.fillMaxSize()) {
        HousePage(stringResource(Res.string.person_title), state.closed, { onIntent(PersonIntent.Back) }) {
            when (val body = state.body) {
                PersonBody.Asking -> if (rememberLoadingBlocksShown(loading = true)) AccountHeadBlocks()
                is PersonBody.Failed -> {
                    val words = body.problem.words()
                    EmptyState(
                        title = stringResource(Res.string.person_failed),
                        body = words?.body,
                        action = words?.action(ProblemButton.Retry),
                        onAction = { onIntent(PersonIntent.Retry) },
                        modifier = Modifier.padding(top = Space.s24),
                    )
                }
                PersonBody.Gone -> EmptyState(
                    title = stringResource(Res.string.person_gone),
                    body = null,
                    action = stringResource(Res.string.account_back),
                    onAction = { onIntent(PersonIntent.Back) },
                    modifier = Modifier.padding(top = Space.s24),
                )
                is PersonBody.Shown -> Shown(body.person, state, onIntent, reducedMotion)
            }
        }
        if (state.closed == null) {
            val person = (state.body as? PersonBody.Shown)?.person
            Given(state.given.takeIf { person != null }, person?.name, onIntent)
            Question(state.question.takeIf { person != null }, person?.name, onIntent, reducedMotion)
        }
    }
}

@Composable
private fun Shown(
    person: PersonShown,
    state: PersonUiState,
    onIntent: (PersonIntent) -> Unit,
    reducedMotion: Boolean,
) {
    val format = formatter()
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.s24)) {
        Head(person, format)
        SectionHeader(stringResource(Res.string.person_role), Modifier.sectionSpace())
        if (person.choices.isEmpty()) {
            RoleCard(person, onIntent, enabled = !state.saving)
        } else {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(Space.s8),
            ) {
                person.choices.forEach { role ->
                    OptionBox(
                        title = stringResource(role.title()),
                        selected = role == person.role,
                        onSelect = { onIntent(PersonIntent.Choose(role)) },
                        subtitle = stringResource(role.about()),
                        enabled = !state.saving,
                    )
                }
            }
        }
        Said(state, onIntent, reducedMotion)
        if (state.parts.isNotEmpty()) Parts(state, onIntent, reducedMotion)
    }
}

/**
 * The parts of the app opened for this person by name (O4, «مفتوح له»). The switch of a closed part says what it
 * does: it opens the part for this account and for nobody else. A part whose place is not built yet says so.
 */
@Composable
private fun Parts(state: PersonUiState, onIntent: (PersonIntent) -> Unit, reducedMotion: Boolean) {
    SectionHeader(stringResource(Res.string.person_parts), Modifier.sectionSpace())
    RowList {
        state.parts.forEachIndexed { index, part ->
            if (index > 0) Divider()
            ListRow(
                title = stringResource(part.part.title()),
                subtitle = part.about()?.let { stringResource(it) },
                trailing = if (part.to == OpenFor.Everyone) {
                    RowTrailing.None
                } else {
                    RowTrailing.Toggle(
                        checked = part.theirs,
                        onCheckedChange = { onIntent(PersonIntent.SwitchPart(part.part, it)) },
                        onLabel = stringResource(Res.string.settings_on),
                        offLabel = stringResource(Res.string.settings_off),
                    )
                },
            )
        }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.s20).padding(top = Space.s4)) {
        SaidOfAPart(state.partSaid, reducedMotion) { onIntent(PersonIntent.RetryPart) }
    }
    state.parts.forEach { part -> part.part.waits()?.let { Caption(it) } }
}

/** Whom the part is open for beside this person, where the switch does not say it by itself. */
private fun PersonPart.about(): StringResource? = when (part) {
    AppPart.Study -> when (to) {
        OpenFor.Everyone -> Res.string.part_study_for_everyone
        OpenFor.Nobody -> Res.string.part_study_closed_for_all
        OpenFor.People -> null
    }
}

/** Who they are (O4): the full name, the email for an owner's eyes, and the number with since when. */
@Composable
private fun Head(person: PersonShown, format: AppFormatter) {
    val number = person.number.toLongOrNull()?.let(format::digits) ?: person.number
    val since = stringResource(
        Res.string.person_since,
        stringResource(monthName(person.since.month.number)),
        format.digits(person.since.year),
    )
    val hidden = stringResource(Res.string.accounts_email_hidden).takeIf { person.email == PersonEmail.Hidden }
    AccountHead(
        name = person.name.words(),
        pictureNumber = person.picture,
        role = person.role.tag(),
        line = listOfNotNull(person.fullName, hidden).takeIf { it.isNotEmpty() }?.let(format::parts),
        latin = (person.email as? PersonEmail.Address)?.text,
        number = format.parts(stringResource(Res.string.account_number, number), since),
    )
}

/**
 * The role where there is nothing to choose, as O4c draws an owner's: its name and what it is for, in a card. Under
 * an owner's, for the top owner alone, «أزل الإشراف العام» and the line that says who sees it; under a «مشرف
 * أول»'s, who gives and takes that role.
 */
@Composable
private fun RoleCard(person: PersonShown, onIntent: (PersonIntent) -> Unit, enabled: Boolean) {
    val colors = AppTheme.colors
    Card(Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter)) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s2)) {
            BasicText(stringResource(person.role.title()), style = AppTheme.text.label.copy(color = colors.text))
            BasicText(stringResource(person.role.about()), style = AppTheme.text.meta.copy(color = colors.textMuted))
        }
    }
    val note = when {
        person.removesOwnership -> Res.string.person_remove_ownership_note
        person.role == Role.SeniorModerator -> Res.string.person_senior_note
        else -> null
    }
    if (person.removesOwnership) {
        Button(
            text = stringResource(Res.string.person_remove_ownership),
            onClick = { onIntent(PersonIntent.AskRemoveOwnership) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).padding(top = Space.s6),
            kind = ButtonKind.Danger,
            enabled = enabled,
        )
    }
    if (note != null) {
        BasicText(
            stringResource(note),
            style = AppTheme.text.caption.copy(color = colors.textMuted),
            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.s20, vertical = Space.s8),
        )
    }
}

/** What the page says of the last change, under the role: on its way, refused and why, failed and why, or changed. */
@Composable
private fun Said(state: PersonUiState, onIntent: (PersonIntent) -> Unit, reducedMotion: Boolean) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.s20).padding(top = Space.s8)) {
        Working(Res.string.name_saving, state.saving, reducedMotion)
        Failure(Res.string.account_save_failed, state.failed) { onIntent(PersonIntent.RetryChange) }
        val line = when {
            state.refused != null -> state.refused.words()
            state.changedElsewhere -> Res.string.person_changed_elsewhere
            else -> null
        }
        if (line != null) {
            BasicText(
                stringResource(line),
                style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
                modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

/**
 * The line that says a role was given (O4b's caption): it stands at the page's foot for five seconds with «تراجع»,
 * and is said once. Its sentence is the record's own, so the two never differ.
 */
@Composable
private fun Given(given: RoleGiven?, name: PersonName?, onIntent: (PersonIntent) -> Unit) {
    if (given == null || name == null) return
    LaunchedEffect(given) {
        delay(GIVEN_MS)
        onIntent(PersonIntent.GivenShown)
    }
    // A role is given: a change to no role is asked about first, and has no such line.
    val role = given.role.named() ?: return
    val words = formatter().run {
        opening(stringResource(Res.string.record_given, stringResource(role), name.inSentence(this)))
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Toast(
            words,
            modifier = Modifier
                .padding(start = Space.s14, end = Space.s14, bottom = Space.s12)
                .semantics { liveRegion = LiveRegionMode.Polite },
            icon = AppIcon.Done,
            action = stringResource(Res.string.person_undo),
            onAction = { onIntent(PersonIntent.Undo) },
        )
    }
}

/**
 * The one question before a role is taken away or lowered (O4b), and before ownership is taken (O4c): whose role,
 * what goes with it at once, and what the account holds afterwards; then the act in the danger's look over «تراجع».
 * While it is asked the buttons cannot be pressed; a failure is said in its cause's line with «أعد المحاولة», and
 * nothing was changed.
 */
@Composable
private fun Question(
    question: RoleQuestion?,
    name: PersonName?,
    onIntent: (PersonIntent) -> Unit,
    reducedMotion: Boolean,
) {
    val shown = lastOf(question)
    val whose = lastOf(name)
    ModalSheet(
        visible = question != null,
        onDismiss = { onIntent(PersonIntent.Answer(take = false)) },
        reducedMotion = reducedMotion,
        actions = {
            if (shown != null) {
                val lost = shown.from.named()?.let { stringResource(it) }.orEmpty()
                Column(Modifier.padding(top = Space.s4), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
                    Button(
                        text = stringResource(Res.string.take_yes, lost),
                        onClick = { onIntent(PersonIntent.Answer(take = true)) },
                        modifier = Modifier.fillMaxWidth(),
                        kind = ButtonKind.Danger,
                        enabled = !shown.busy,
                    )
                    Button(
                        text = stringResource(Res.string.take_no),
                        onClick = { onIntent(PersonIntent.Answer(take = false)) },
                        modifier = Modifier.fillMaxWidth(),
                        kind = ButtonKind.Secondary,
                        enabled = !shown.busy,
                    )
                }
            }
        },
    ) {
        if (shown != null && whose != null) {
            val format = formatter()
            val lost = shown.from.named()?.let { stringResource(it) }.orEmpty()
            SheetText(
                title = stringResource(Res.string.take_title, lost, whose.inSentence(format)),
                text = shown.words(),
            )
            Working(Res.string.name_saving, shown.busy, reducedMotion)
            Failure(Res.string.account_save_failed, shown.failed) { onIntent(PersonIntent.Answer(take = true)) }
        }
    }
}

/**
 * What goes with the role at once, then what the account holds afterwards. The board's own, «يفقد أدوات المشرف فورًا ،
 * حتى لو كان في بث الآن. ويبقى عضوًا.», follows the person's gender; these speak of the account.
 */
@Composable
private fun RoleQuestion.words(): String {
    if (from.isOwner) return stringResource(Res.string.take_ownership)
    val goes = stringResource(
        when (from) {
            Role.Reciter -> Res.string.take_reciter
            // A «مشرف أول» made a «مشرف» keeps a moderator's tools, and loses only the giving of roles.
            Role.SeniorModerator -> if (to == Role.Moderator) Res.string.take_senior_giving else Res.string.take_senior
            else -> Res.string.take_moderator
        },
    )
    val then = to.named()?.let { stringResource(Res.string.take_then_role, stringResource(it)) }
        ?: stringResource(Res.string.take_then_member)
    return stringResource(Res.string.take_words, goes, then)
}

/** How long the line that says a role was given stands: the board's five seconds. */
private const val GIVEN_MS = 5_000L
