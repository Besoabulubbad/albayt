package app.albayt.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.Card
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.LiveBlocks
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.OptionBox
import app.albayt.core.designsystem.component.PersonRowBlocks
import app.albayt.core.designsystem.component.RowListPart
import app.albayt.core.designsystem.component.SegmentedControl
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import app.albayt.core.localization.AppFormatter
import app.albayt.core.ui.Plural
import app.albayt.core.ui.pluralString
import app.albayt.feature.account.resources.Res
import app.albayt.feature.account.resources.account_back
import app.albayt.feature.account.resources.account_save_failed
import app.albayt.feature.account.resources.chosen_closed_now
import app.albayt.feature.account.resources.chosen_everyone_now
import app.albayt.feature.account.resources.chosen_nobody
import app.albayt.feature.account.resources.chosen_note
import app.albayt.feature.account.resources.chosen_pick
import app.albayt.feature.account.resources.chosen_when
import app.albayt.feature.account.resources.name_saving
import app.albayt.feature.account.resources.open_everyone
import app.albayt.feature.account.resources.open_nobody
import app.albayt.feature.account.resources.open_people
import app.albayt.feature.account.resources.part_close_title
import app.albayt.feature.account.resources.part_close_yes
import app.albayt.feature.account.resources.part_everyone_title
import app.albayt.feature.account.resources.part_everyone_to_nobody
import app.albayt.feature.account.resources.part_everyone_to_people
import app.albayt.feature.account.resources.part_everyone_yes
import app.albayt.feature.account.resources.part_people_title
import app.albayt.feature.account.resources.part_people_to_everyone
import app.albayt.feature.account.resources.part_people_to_nobody
import app.albayt.feature.account.resources.part_people_yes
import app.albayt.feature.account.resources.part_study_place
import app.albayt.feature.account.resources.part_unknown
import app.albayt.feature.account.resources.parts_note
import app.albayt.feature.account.resources.parts_people_few
import app.albayt.feature.account.resources.parts_people_many
import app.albayt.feature.account.resources.parts_people_one
import app.albayt.feature.account.resources.parts_people_other
import app.albayt.feature.account.resources.parts_people_two
import app.albayt.feature.account.resources.parts_people_zero
import app.albayt.feature.account.resources.parts_title
import app.albayt.feature.account.resources.take_no
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * «ما هو مفتوح», stateless (design v10 O6; docs/specs/screens/account.md): a card for each part of the app that can be
 * opened, with its name, where it is, and one choice of three: «مغلق», «لأشخاص», «للجميع» ([Choice]).
 *
 * - **A part that is for people** says how many in the place's stead, and «غيّرهم» opens their list.
 * - **A part whose place in the app is not built yet** says so under its choice: what is chosen is kept, and holds
 *   from the day it comes.
 * - **While a choice is on its way** a line in the card says so and no other press is taken. A failure is said there
 *   in its cause's line with «أعد المحاولة», and a refusal in the rules' own reason.
 * - **A choice that takes the part from someone** is asked about first, in a sheet.
 */
@Composable
fun PartsScreen(
    state: PartsUiState,
    onIntent: (PartsIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    Box(modifier.fillMaxSize()) {
        HousePage(stringResource(Res.string.parts_title), state.closed, { onIntent(PartsIntent.Back) }) {
            KnownOrAsked(
                fetching = state.fetching,
                known = state.parts.isNotEmpty(),
                onRetry = { onIntent(PartsIntent.Retry) },
                blocks = { LiveBlocks() },
            ) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.s24)) {
                    state.parts.forEach { part ->
                        PartCard(part, state.said?.takeIf { it.part == part.part }, onIntent, reducedMotion)
                    }
                    Caption(stringResource(Res.string.parts_note))
                }
            }
        }
        if (state.closed == null) Question(state.question, onIntent, reducedMotion)
    }
}

@Composable
private fun PartCard(shown: PartShown, said: PartSaid?, onIntent: (PartsIntent) -> Unit, reducedMotion: Boolean) {
    val format = formatter()
    val colors = AppTheme.colors
    Card(Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).padding(bottom = Space.s8)) {
        if (LocalDensity.current.fontScale >= TextScales.large) {
            Column(Modifier.fillMaxWidth()) {
                PartName(shown.part)
                Whom(shown, format, onIntent)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = Size.tapTarget),
                horizontalArrangement = Arrangement.spacedBy(Space.s8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PartName(shown.part, Modifier.weight(1f))
                Whom(shown, format, onIntent)
            }
        }
        Choice(shown.to) { onIntent(PartsIntent.Open(shown.part, it)) }
        SaidOfAPart(said, reducedMotion) { onIntent(PartsIntent.RetryChange) }
        shown.part.waits()?.let {
            BasicText(it, style = AppTheme.text.caption.copy(color = colors.textMuted))
        }
    }
}

@Composable
private fun PartName(part: AppPart, modifier: Modifier = Modifier) = BasicText(
    stringResource(part.title()),
    style = AppTheme.text.subhead.copy(color = AppTheme.colors.text),
    modifier = modifier.semantics { heading() },
)

/** How many the part is open for, which opens their list; or, where nobody is named, where the part is. */
@Composable
private fun Whom(shown: PartShown, format: AppFormatter, onIntent: (PartsIntent) -> Unit) {
    if (shown.to == OpenFor.People) {
        Button(
            text = pluralString(Named, shown.people, format.number(shown.people)),
            onClick = { onIntent(PartsIntent.OpenPeople(shown.part)) },
            kind = ButtonKind.Text,
        )
    } else {
        BasicText(
            stringResource(shown.part.place()),
            style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
        )
    }
}

/**
 * The three states as one choice: the board's segments, and from large text (150%) a box for each, one under the
 * other. In a third of a narrow phone's width «لأشخاص» at 200% breaks in the middle of the word.
 */
@Composable
private fun Choice(chosen: OpenFor, onChoose: (OpenFor) -> Unit) {
    if (LocalDensity.current.fontScale >= TextScales.large) {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
            OpenFor.entries.forEach { to ->
                OptionBox(stringResource(to.words()), selected = to == chosen, onSelect = { onChoose(to) })
            }
        }
    } else {
        SegmentedControl(
            options = OpenFor.entries.map { stringResource(it.words()) },
            selected = chosen.ordinal,
            onSelect = { onChoose(OpenFor.entries[it]) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** What became of the last change of a part: on its way, not asked and why, or refused and why. */
@Composable
internal fun SaidOfAPart(said: PartSaid?, reducedMotion: Boolean, onRetry: () -> Unit) {
    Working(Res.string.name_saving, said is PartSaid.Saving, reducedMotion)
    Failure(Res.string.account_save_failed, (said as? PartSaid.Failed)?.problem, onRetry)
    if (said is PartSaid.Refused) SaidLine(stringResource(said.why.words()))
}

private fun AppPart.place(): StringResource = when (this) {
    AppPart.Study -> Res.string.part_study_place
}

internal fun OpenFor.words(): StringResource = when (this) {
    OpenFor.Nobody -> Res.string.open_nobody
    OpenFor.People -> Res.string.open_people
    OpenFor.Everyone -> Res.string.open_everyone
}

/** «لا أحد بعد ، اخترهم»، «شخصان ، غيّرهما»، «٤ أشخاص ، غيّرهم». */
private val Named = Plural(
    Res.string.parts_people_zero,
    Res.string.parts_people_one,
    Res.string.parts_people_two,
    Res.string.parts_people_few,
    Res.string.parts_people_many,
    Res.string.parts_people_other,
)

/**
 * The one question before a part is taken from those who have it, or those named for it are let go: what the choice
 * does, then the act over «تراجع». Closing is in the danger's look; the other two open something, and are not. While
 * it is asked the buttons cannot be pressed; a failure is said in its cause's line with «أعد المحاولة».
 */
@Composable
private fun Question(question: PartQuestion?, onIntent: (PartsIntent) -> Unit, reducedMotion: Boolean) {
    val shown = lastOf(question)
    ModalSheet(
        visible = question != null,
        onDismiss = { onIntent(PartsIntent.Answer(change = false)) },
        reducedMotion = reducedMotion,
        actions = {
            if (shown != null) {
                Column(Modifier.padding(top = Space.s4), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
                    Button(
                        text = stringResource(shown.to.act()),
                        onClick = { onIntent(PartsIntent.Answer(change = true)) },
                        modifier = Modifier.fillMaxWidth(),
                        kind = if (shown.to == OpenFor.Nobody) ButtonKind.Danger else ButtonKind.Primary,
                        enabled = !shown.busy,
                    )
                    Button(
                        text = stringResource(Res.string.take_no),
                        onClick = { onIntent(PartsIntent.Answer(change = false)) },
                        modifier = Modifier.fillMaxWidth(),
                        kind = ButtonKind.Secondary,
                        enabled = !shown.busy,
                    )
                }
            }
        },
    ) {
        if (shown != null) {
            SheetText(
                title = stringResource(shown.to.title(), stringResource(shown.part.part.title())),
                text = stringResource(shown.words()),
            )
            Working(Res.string.name_saving, shown.busy, reducedMotion)
            Failure(Res.string.account_save_failed, shown.failed) { onIntent(PartsIntent.Answer(change = true)) }
        }
    }
}

private fun OpenFor.title(): StringResource = when (this) {
    OpenFor.Nobody -> Res.string.part_close_title
    OpenFor.People -> Res.string.part_people_title
    OpenFor.Everyone -> Res.string.part_everyone_title
}

private fun OpenFor.act(): StringResource = when (this) {
    OpenFor.Nobody -> Res.string.part_close_yes
    OpenFor.People -> Res.string.part_people_yes
    OpenFor.Everyone -> Res.string.part_everyone_yes
}

/** What the choice takes, and from whom. */
private fun PartQuestion.words(): StringResource = when {
    part.to == OpenFor.Everyone && to == OpenFor.People -> Res.string.part_everyone_to_people
    part.to == OpenFor.Everyone -> Res.string.part_everyone_to_nobody
    to == OpenFor.Everyone -> Res.string.part_people_to_everyone
    else -> Res.string.part_people_to_nobody
}

/**
 * The people a part is open for, stateless (O6, «غيّرهم»; no frame draws it): their rows as the accounts draw an
 * owner's, each of which opens its person's page, where the switch is; under them where that is said, and the way to
 * the accounts for one who is not here yet. Nobody named says so. A part that is not «لأشخاص» any more says what it
 * is now: there is no list to change.
 */
@Composable
fun ChosenScreen(state: ChosenUiState, onIntent: (ChosenIntent) -> Unit, modifier: Modifier = Modifier) {
    val format = formatter()
    val part = stringResource(state.part?.title() ?: Res.string.part_unknown)
    val title = format.parts(part, stringResource(Res.string.open_people))
    HousePage(title, state.closed, { onIntent(ChosenIntent.Back) }, modifier) {
        KnownOrAsked(
            fetching = state.fetching,
            known = state.people != null,
            onRetry = { onIntent(ChosenIntent.Retry) },
            blocks = { PersonRowBlocks() },
        ) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.s24)) {
                val people = state.people.orEmpty()
                when {
                    state.to == null || state.to != OpenFor.People -> NoList(state.to, onIntent)
                    people.isEmpty() -> EmptyState(
                        title = stringResource(Res.string.chosen_nobody),
                        body = stringResource(Res.string.chosen_note),
                        action = stringResource(Res.string.chosen_pick),
                        onAction = { onIntent(ChosenIntent.OpenAccounts) },
                        modifier = Modifier.padding(top = Space.s24),
                        icon = AppIcon.People,
                    )
                    else -> Named(people, format, onIntent)
                }
            }
        }
    }
}

/** The part is closed, open for everyone, or no part of this house: there is nobody to name. */
@Composable
private fun NoList(to: OpenFor?, onIntent: (ChosenIntent) -> Unit) = EmptyState(
    title = stringResource(
        if (to == OpenFor.Everyone) Res.string.chosen_everyone_now else Res.string.chosen_closed_now,
    ),
    body = stringResource(Res.string.chosen_when),
    action = stringResource(Res.string.account_back),
    onAction = { onIntent(ChosenIntent.Back) },
    modifier = Modifier.padding(top = Space.s24),
)

@Composable
private fun Named(people: List<PersonLine>, format: AppFormatter, onIntent: (ChosenIntent) -> Unit) {
    people.forEachIndexed { index, line ->
        RowListPart(first = index == 0, last = index == people.lastIndex) {
            PersonOfTheHouse(line, format) { onIntent(ChosenIntent.Open(line.number)) }
        }
    }
    Caption(stringResource(Res.string.chosen_note), Modifier.padding(top = Space.s4))
    Button(
        text = stringResource(Res.string.chosen_pick),
        onClick = { onIntent(ChosenIntent.OpenAccounts) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).padding(top = Space.s8),
        kind = ButtonKind.Secondary,
    )
}
