package app.albayt.feature.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowListPart
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.live.HouseRefusal
import app.albayt.core.localization.AppFormatter
import app.albayt.core.ui.Plural
import app.albayt.core.ui.pluralString
import app.albayt.core.ui.words
import app.albayt.feature.account.resources.Res
import app.albayt.feature.account.resources.account_back
import app.albayt.feature.account.resources.account_failed_because
import app.albayt.feature.account.resources.house_accounts
import app.albayt.feature.account.resources.house_accounts_asking
import app.albayt.feature.account.resources.house_accounts_failed
import app.albayt.feature.account.resources.house_accounts_few
import app.albayt.feature.account.resources.house_accounts_many
import app.albayt.feature.account.resources.house_accounts_one
import app.albayt.feature.account.resources.house_accounts_other
import app.albayt.feature.account.resources.house_accounts_two
import app.albayt.feature.account.resources.house_accounts_zero
import app.albayt.feature.account.resources.house_record
import app.albayt.feature.account.resources.house_record_last
import app.albayt.feature.account.resources.house_record_none
import app.albayt.feature.account.resources.house_title
import app.albayt.feature.account.resources.record_by
import app.albayt.feature.account.resources.record_empty
import app.albayt.feature.account.resources.record_empty_text
import app.albayt.feature.account.resources.record_given
import app.albayt.feature.account.resources.record_given_instead
import app.albayt.feature.account.resources.record_ownership_given
import app.albayt.feature.account.resources.record_ownership_taken
import app.albayt.feature.account.resources.record_taken
import app.albayt.feature.account.resources.record_top_owner
import app.albayt.feature.account.resources.requests_title
import app.albayt.feature.account.resources.requests_waiting_few
import app.albayt.feature.account.resources.requests_waiting_many
import app.albayt.feature.account.resources.requests_waiting_one
import app.albayt.feature.account.resources.requests_waiting_other
import app.albayt.feature.account.resources.requests_waiting_two
import app.albayt.feature.account.resources.requests_waiting_zero
import org.jetbrains.compose.resources.stringResource

/**
 * A page of «إدارة البيت»: its bar with the way back, and under it what the page holds. Where the page is not this
 * person's to see ([closed]) it holds one thing: the rules' reason, and the way back. Nothing of anyone else is
 * drawn for a person who may not see it.
 */
@Composable
internal fun HousePage(
    title: String,
    closed: HouseRefusal?,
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
            content()
        }
    }
}

/**
 * «إدارة البيت», stateless (design v10 O2), with the rows whose pages exist: «الحسابات والأدوار» in its own list, and
 * «سجل التغييرات» in its own, as the board groups them. Each row's second line is what the service says: how many
 * accounts there are, and when the record's newest line was written.
 *
 * - **While the accounts are counted** the row keeps its second line's room, and says «جارٍ العدّ» only once the
 *   wait has lasted (design answers, point 24), so a count that comes at once is never seen arriving.
 * - **A count that could not be asked** says so in the row, with its cause; the page behind the row says it in full.
 */
@Composable
fun HouseScreen(state: HouseUiState, onIntent: (HouseIntent) -> Unit, modifier: Modifier = Modifier) {
    HousePage(stringResource(Res.string.house_title), state.closed, { onIntent(HouseIntent.Back) }, modifier) {
        val format = formatter()
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.s24)) {
            RowList(Modifier.padding(top = Space.s4, bottom = Space.s8)) {
                ListRow(
                    title = stringResource(Res.string.house_accounts),
                    subtitle = accountsLine(state.accounts, format),
                    icon = AppIcon.People,
                    trailing = RowTrailing.Chevron,
                    onClick = { onIntent(HouseIntent.OpenAccounts) },
                )
            }
            if (state.requests != null) {
                RowList(Modifier.padding(bottom = Space.s8)) {
                    RequestsRow(state.requests, format) { onIntent(HouseIntent.OpenRequests) }
                }
            }
            RowList {
                ListRow(
                    title = stringResource(Res.string.house_record),
                    subtitle = state.lastChange
                        ?.let { stringResource(Res.string.house_record_last, it.dayWords(format)) }
                        ?: stringResource(Res.string.house_record_none),
                    icon = AppIcon.Record,
                    trailing = RowTrailing.Chevron,
                    onClick = { onIntent(HouseIntent.OpenRecord) },
                )
            }
        }
    }
}

/**
 * «طلبات التلاوة» (ADR 0054): the requests to become a reciter, with how many wait for an answer: «لا طلب ينتظر
 * ردًّا», «طلب واحد ينتظر ردًّا», «٣ طلبات تنتظر ردًّا». A row of «إدارة البيت» for an owner, and of الإعدادات for
 * a «مشرف أول», who has no such page.
 */
@Composable
internal fun RequestsRow(waiting: Int, format: AppFormatter, onOpen: () -> Unit) {
    ListRow(
        title = stringResource(Res.string.requests_title),
        subtitle = pluralString(Waiting, waiting, format.number(waiting)),
        icon = AppIcon.Reciter,
        trailing = RowTrailing.Chevron,
        onClick = onOpen,
    )
}

private val Waiting = Plural(
    Res.string.requests_waiting_zero,
    Res.string.requests_waiting_one,
    Res.string.requests_waiting_two,
    Res.string.requests_waiting_few,
    Res.string.requests_waiting_many,
    Res.string.requests_waiting_other,
)

@Composable
private fun accountsLine(accounts: AccountsCount, format: AppFormatter): String {
    val waited = rememberLoadingBlocksShown(accounts is AccountsCount.Asking)
    return when (accounts) {
        // The line's room is kept, so the row does not grow when the count arrives.
        AccountsCount.Asking -> if (waited) stringResource(Res.string.house_accounts_asking) else NO_WORDS_YET
        is AccountsCount.Known -> pluralString(Accounts, accounts.count, format.number(accounts.count))
        is AccountsCount.Unknown -> stringResource(
            Res.string.account_failed_because,
            stringResource(Res.string.house_accounts_failed),
            accounts.problem.words()?.line.orEmpty(),
        )
    }
}

/** «حساب واحد»، «حسابان»، «٣ حسابات»، «٢٬١٤٠ حسابًا». */
private val Accounts = Plural(
    Res.string.house_accounts_zero,
    Res.string.house_accounts_one,
    Res.string.house_accounts_two,
    Res.string.house_accounts_few,
    Res.string.house_accounts_many,
    Res.string.house_accounts_other,
)

/** A line that holds its room and says nothing: a space that does not break. */
private const val NO_WORDS_YET = " "

/**
 * «سجل التغييرات», stateless (design v10 O5): one row for each role given or taken, newest first. The first line says
 * what was done and to whom; the second, who did it and when. Both hold for anyone: no verb follows a person's
 * gender, and each name stands after a colon as its person wrote it. A line whose person deleted their account
 * stays, with «حساب محذوف» where the name was.
 *
 * A record with no line yet says what will be written here.
 */
@Composable
fun RecordScreen(state: RecordUiState, onIntent: (RecordIntent) -> Unit, modifier: Modifier = Modifier) {
    HousePage(stringResource(Res.string.house_record), state.closed, { onIntent(RecordIntent.Back) }, modifier) {
        val format = formatter()
        if (state.entries.isEmpty()) {
            EmptyState(
                title = stringResource(Res.string.record_empty),
                body = stringResource(Res.string.record_empty_text),
                action = null,
                onAction = {},
                modifier = Modifier.padding(top = Space.s24),
                icon = AppIcon.Record,
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(top = Space.s4, bottom = Space.s24),
            ) {
                itemsIndexed(state.entries) { index, entry ->
                    RowListPart(first = index == 0, last = index == state.entries.lastIndex) {
                        ListRow(
                            title = entry.sentence(format),
                            // A line of the record is read as one: what was done, by whom and when.
                            modifier = Modifier.semantics(mergeDescendants = true) {},
                            subtitle = format.parts(
                                stringResource(Res.string.record_by, entry.by.inSentence(format)),
                                entry.at.words(format),
                            ),
                        )
                    }
                }
            }
        }
    }
}

/** What was done, and to whom: «أُعطي دور المشرف إلى: أبو يوسف», «أُزيل دور القارئ عن: خالد». */
@Composable
private fun RecordEntry.sentence(format: AppFormatter): String {
    val whom = of.inSentence(format)
    val gained = to.named()?.let { stringResource(it) }.orEmpty()
    val lost = from.named()?.let { stringResource(it) }.orEmpty()
    return when (kind) {
        RecordKind.Given -> stringResource(Res.string.record_given, gained, whom)
        RecordKind.GivenInstead -> stringResource(Res.string.record_given_instead, gained, lost, whom)
        RecordKind.Taken -> stringResource(Res.string.record_taken, lost, whom)
        RecordKind.OwnershipGiven -> stringResource(Res.string.record_ownership_given, whom)
        RecordKind.OwnershipTaken -> stringResource(Res.string.record_ownership_taken, whom)
        RecordKind.TopOwnerNamed -> stringResource(Res.string.record_top_owner, whom)
    }
}
