package app.albayt.feature.account

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Chip
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.PersonRow
import app.albayt.core.designsystem.component.PersonRowBlocks
import app.albayt.core.designsystem.component.RowListPart
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SearchField
import app.albayt.core.designsystem.component.SearchFieldLabels
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.core.ui.ProblemButton
import app.albayt.core.ui.words
import app.albayt.feature.account.resources.Res
import app.albayt.feature.account.resources.accounts_all
import app.albayt.feature.account.resources.accounts_email_hidden
import app.albayt.feature.account.resources.accounts_failed
import app.albayt.feature.account.resources.accounts_find_hint
import app.albayt.feature.account.resources.accounts_members
import app.albayt.feature.account.resources.accounts_moderators
import app.albayt.feature.account.resources.accounts_nobody
import app.albayt.feature.account.resources.accounts_nobody_here
import app.albayt.feature.account.resources.accounts_owners
import app.albayt.feature.account.resources.accounts_reciters
import app.albayt.feature.account.resources.accounts_search
import app.albayt.feature.account.resources.accounts_search_clear
import app.albayt.feature.account.resources.accounts_title
import app.albayt.feature.account.resources.house_roles
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The accounts, stateless (design v10 O3 and O3b; docs/specs/screens/account.md).
 *
 * - **For an owner** («الحسابات»): the field, the five chips, and everyone: the circle, the name people see with the
 *   role's tag, the full name, and the sign-in email set left to right, or «بريد مخفي» with the account's number
 *   for a person who hid it. Every row opens its person's page.
 * - **For a «مشرف أول»** («الأدوار»): the field, in use with the keyboard up as the page opens, the line that says
 *   what finds a person, and under it only the people who match. No email is drawn. A row opens its person's page
 *   only where the role is his to change, and has no chevron otherwise.
 * - **While the service is asked** and nothing was found before, grey blocks in the rows' shape, once the wait has
 *   lasted (design answers, point 24). **A search that found nobody** says so, with what finds a person. **Nobody
 *   under the chosen chip** is «لا أحد». **A failure** is the cause's own line with «أعد المحاولة».
 */
@Composable
fun AccountsScreen(state: AccountsUiState, onIntent: (AccountsIntent) -> Unit, modifier: Modifier = Modifier) {
    val title = stringResource(if (state.browses) Res.string.accounts_title else Res.string.house_roles)
    HousePage(title, state.closed, { onIntent(AccountsIntent.Back) }, modifier) {
        val focus = remember { FocusRequester() }
        // A «مشرف أول» has nothing to read before he types: the field is in use as the page opens (O3b). On the way
        // back from a person's page it holds his words and their people, and the keyboard stays down over them.
        if (!state.browses) LaunchedEffect(Unit) { if (state.words.isEmpty()) focus.requestFocus() }
        SearchField(
            value = state.words,
            onValueChange = { onIntent(AccountsIntent.Typed(it)) },
            placeholder = stringResource(Res.string.accounts_search),
            labels = SearchFieldLabels(clear = stringResource(Res.string.accounts_search_clear)),
            modifier = Modifier.padding(horizontal = Space.screenGutter).padding(bottom = Space.s10),
            onSearch = { onIntent(AccountsIntent.Search) },
            focusRequester = focus,
        )
        if (state.browses) Chips(state.filter, onIntent) else FindHint()
        People(state, onIntent)
    }
}

/** «ابحث بالاسم أو رقم الحساب ، أو البريد كاملًا.»: what finds a person, under a «مشرف أول»'s field (O3b). */
@Composable
private fun FindHint() {
    BasicText(
        stringResource(Res.string.accounts_find_hint),
        style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.s20).padding(bottom = Space.s10),
    )
}

/** The five chips over the list (O3), one chosen. They move sideways where the screen is too narrow for them. */
@Composable
private fun Chips(chosen: RoleFilter, onIntent: (AccountsIntent) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Space.screenGutter)
            .padding(bottom = Space.s10)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Space.s6),
    ) {
        RoleFilter.entries.forEach { filter ->
            Chip(
                text = stringResource(filter.words()),
                selected = filter == chosen,
                onClick = { onIntent(AccountsIntent.Filter(filter)) },
            )
        }
    }
}

private fun RoleFilter.words(): StringResource = when (this) {
    RoleFilter.All -> Res.string.accounts_all
    RoleFilter.Owners -> Res.string.accounts_owners
    RoleFilter.Moderators -> Res.string.accounts_moderators
    RoleFilter.Reciters -> Res.string.accounts_reciters
    RoleFilter.Members -> Res.string.accounts_members
}

@Composable
private fun ColumnScope.People(state: AccountsUiState, onIntent: (AccountsIntent) -> Unit) {
    val format = formatter()
    val blocks = rememberLoadingBlocksShown(state.people is People.Asking)
    LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(bottom = Space.s24)) {
        when (val people = state.people) {
            People.Idle -> Unit
            People.Asking -> if (blocks) item(key = "blocks") { PersonRowBlocks() }
            is People.Found -> found(people, state.listed.orEmpty(), format, onIntent)
            is People.Failed -> item(key = "failed") {
                val words = people.problem.words()
                EmptyState(
                    title = stringResource(Res.string.accounts_failed),
                    body = words?.body,
                    action = words?.action(ProblemButton.Retry),
                    onAction = { onIntent(AccountsIntent.Retry) },
                )
            }
        }
    }
}

private fun LazyListScope.found(
    people: People.Found,
    listed: List<PersonLine>,
    format: AppFormatter,
    onIntent: (AccountsIntent) -> Unit,
) {
    when {
        // A search that found nobody: said, with what does find a person.
        people.all.isEmpty() -> item(key = "nobody") {
            EmptyState(
                title = stringResource(Res.string.accounts_nobody),
                body = stringResource(Res.string.accounts_find_hint),
                action = null,
                onAction = {},
            )
        }
        // People were found, and none of them is under the chosen chip.
        listed.isEmpty() -> item(key = "nobody-here") {
            EmptyState(
                title = stringResource(Res.string.accounts_nobody_here),
                body = null,
                action = null,
                onAction = {},
            )
        }
        else -> itemsIndexed(listed, key = { _, line -> line.number }) { index, line ->
            RowListPart(first = index == 0, last = index == listed.lastIndex) {
                PersonOfTheHouse(line, format) { onIntent(AccountsIntent.Open(line.number)) }
            }
        }
    }
}

/**
 * One person (the board's `.acc`): the full name under the name people see, then the sign-in email, set left to
 * right, or «بريد مخفي ، ٤٨٢١٧٧٣٠» for a person who hid it. A row that leads nowhere has no chevron and is no button.
 */
@Composable
internal fun PersonOfTheHouse(line: PersonLine, format: AppFormatter, onOpen: () -> Unit) {
    val hidden = when (line.email) {
        PersonEmail.Hidden -> format.parts(
            stringResource(Res.string.accounts_email_hidden),
            line.number.toLongOrNull()?.let(format::digits) ?: line.number,
        )
        PersonEmail.NotShown, is PersonEmail.Address -> null
    }
    PersonRow(
        name = line.name.words(),
        picture = line.picture,
        role = line.role.tag(),
        lines = listOfNotNull(line.fullName, hidden),
        latin = (line.email as? PersonEmail.Address)?.text,
        account = true,
        trailing = if (line.opens) RowTrailing.Chevron else RowTrailing.None,
        onClick = onOpen.takeIf { line.opens },
    )
}
