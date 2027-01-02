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
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowListPart
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarAction
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.PartStep
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.opening
import app.albayt.core.model.Reciter
import app.albayt.core.ui.Plural
import app.albayt.core.ui.pluralString
import app.albayt.core.ui.words
import app.albayt.feature.account.resources.Res
import app.albayt.feature.account.resources.account_back
import app.albayt.feature.account.resources.account_failed_because
import app.albayt.feature.account.resources.air_line
import app.albayt.feature.account.resources.air_line_off
import app.albayt.feature.account.resources.air_line_on
import app.albayt.feature.account.resources.air_one_station
import app.albayt.feature.account.resources.air_stations
import app.albayt.feature.account.resources.air_stations_few
import app.albayt.feature.account.resources.air_stations_many
import app.albayt.feature.account.resources.air_two_stations
import app.albayt.feature.account.resources.house_accounts
import app.albayt.feature.account.resources.house_accounts_asking
import app.albayt.feature.account.resources.house_accounts_failed
import app.albayt.feature.account.resources.house_accounts_few
import app.albayt.feature.account.resources.house_accounts_many
import app.albayt.feature.account.resources.house_accounts_one
import app.albayt.feature.account.resources.house_accounts_other
import app.albayt.feature.account.resources.house_accounts_two
import app.albayt.feature.account.resources.house_accounts_zero
import app.albayt.feature.account.resources.house_not_known
import app.albayt.feature.account.resources.house_record
import app.albayt.feature.account.resources.house_record_last
import app.albayt.feature.account.resources.house_record_none
import app.albayt.feature.account.resources.house_title
import app.albayt.feature.account.resources.part_study_everyone
import app.albayt.feature.account.resources.part_study_nobody
import app.albayt.feature.account.resources.part_study_people
import app.albayt.feature.account.resources.part_unknown
import app.albayt.feature.account.resources.parts_title
import app.albayt.feature.account.resources.record_by
import app.albayt.feature.account.resources.record_empty
import app.albayt.feature.account.resources.record_empty_text
import app.albayt.feature.account.resources.record_given
import app.albayt.feature.account.resources.record_given_instead
import app.albayt.feature.account.resources.record_ownership_given
import app.albayt.feature.account.resources.record_ownership_taken
import app.albayt.feature.account.resources.record_part_closed
import app.albayt.feature.account.resources.record_part_closed_for
import app.albayt.feature.account.resources.record_part_everyone
import app.albayt.feature.account.resources.record_part_opened_for
import app.albayt.feature.account.resources.record_part_people
import app.albayt.feature.account.resources.record_taken
import app.albayt.feature.account.resources.record_top_owner
import app.albayt.feature.account.resources.requests_title
import app.albayt.feature.account.resources.requests_waiting_few
import app.albayt.feature.account.resources.requests_waiting_many
import app.albayt.feature.account.resources.requests_waiting_one
import app.albayt.feature.account.resources.requests_waiting_other
import app.albayt.feature.account.resources.requests_waiting_two
import app.albayt.feature.account.resources.requests_waiting_zero
import app.albayt.feature.account.resources.subjects_few
import app.albayt.feature.account.resources.subjects_many
import app.albayt.feature.account.resources.subjects_one
import app.albayt.feature.account.resources.subjects_other
import app.albayt.feature.account.resources.subjects_title
import app.albayt.feature.account.resources.subjects_two
import app.albayt.feature.account.resources.subjects_zero
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * A page of «إدارة البيت»: its bar with the way back, and under it what the page holds. Where the page is not this
 * person's to see ([closed]) it holds one thing: the rules' reason, and the way back. Nothing of anyone else is
 * drawn for a person who may not see it, and its bar has none of the page's [actions].
 */
@Composable
internal fun HousePage(
    title: String,
    closed: HouseRefusal?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: List<TopBarAction> = emptyList(),
    content: @Composable ColumnScope.() -> Unit,
) {
    val back = stringResource(Res.string.account_back)
    Column(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
        TopBar(title = title, back = TopBarBack(back, onBack), actions = actions.takeIf { closed == null }.orEmpty())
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
 * «إدارة البيت», stateless (design v10 O2), in the board's groups: the accounts and what is open; the question
 * subjects, the radio's stations and the announcement line; the record of changes. Between them, «طلبات التلاوة».
 * Each row's second line is what the service says of it.
 *
 * - **While the accounts are counted** the row keeps its second line's room, and says «جارٍ العدّ» only once the
 *   wait has lasted (design answers, point 24), so a count that comes at once is never seen arriving.
 * - **A count that could not be asked** says so in the row, with its cause; the page behind the row says it in full.
 * - **What the owner sets** is said as last known; a row with nothing known keeps its line's room while it is asked,
 *   and says «لم يُعرف بعد» once it could not be.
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
                Divider()
                ListRow(
                    title = stringResource(Res.string.parts_title),
                    subtitle = state.parts.map { stringResource(it.words()) }.takeIf { it.isNotEmpty() }
                        ?.let(format::parts) ?: notKnown(state.unasked),
                    icon = AppIcon.Locked,
                    trailing = RowTrailing.Chevron,
                    onClick = { onIntent(HouseIntent.OpenParts) },
                )
            }
            if (state.requests != null) {
                RowList(Modifier.padding(bottom = Space.s8)) {
                    RequestsRow(state.requests, format) { onIntent(HouseIntent.OpenRequests) }
                }
            }
            WhatTheOwnerSets(state, format, onIntent)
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

/** «مواضيع الأسئلة», «محطات الإذاعة» and «سطر الإعلان» (O2): the last two open one page, which holds both (O8). */
@Composable
private fun WhatTheOwnerSets(state: HouseUiState, format: AppFormatter, onIntent: (HouseIntent) -> Unit) {
    RowList(Modifier.padding(bottom = Space.s8)) {
        ListRow(
            title = stringResource(Res.string.subjects_title),
            subtitle = state.subjects?.let { pluralString(Subjects, it, format.number(it)) }
                ?: notKnown(state.unasked),
            icon = AppIcon.Ask,
            trailing = RowTrailing.Chevron,
            onClick = { onIntent(HouseIntent.OpenSubjects) },
        )
        Divider()
        ListRow(
            title = stringResource(Res.string.air_stations),
            subtitle = pluralString(Stations, Reciter.entries.size, format.number(Reciter.entries.size)),
            icon = AppIcon.OnAir,
            trailing = RowTrailing.Chevron,
            onClick = { onIntent(HouseIntent.OpenAir) },
        )
        Divider()
        ListRow(
            title = stringResource(Res.string.air_line),
            subtitle = when (state.announced) {
                true -> stringResource(Res.string.air_line_on)
                false -> stringResource(Res.string.air_line_off)
                null -> notKnown(state.unasked)
            },
            icon = AppIcon.Info,
            trailing = RowTrailing.Chevron,
            onClick = { onIntent(HouseIntent.OpenAir) },
        )
    }
}

/** The second line of a row with nothing known: its room while it is asked, and why it is empty once it was not. */
@Composable
private fun notKnown(unasked: Boolean): String =
    if (unasked) stringResource(Res.string.house_not_known) else NO_WORDS_YET

/** «دراسة للجميع»، «دراسة لأشخاص»، «دراسة مغلقة»: a part in one line, as O2 says it. */
private fun PartShown.words(): StringResource = when (part) {
    AppPart.Study -> when (to) {
        OpenFor.Nobody -> Res.string.part_study_nobody
        OpenFor.People -> Res.string.part_study_people
        OpenFor.Everyone -> Res.string.part_study_everyone
    }
}

/** «موضوعان»، «٤ مواضيع». */
private val Stations = Plural(
    Res.string.air_stations_many,
    Res.string.air_one_station,
    Res.string.air_two_stations,
    Res.string.air_stations_few,
    Res.string.air_stations_many,
    Res.string.air_stations_many,
)

private val Subjects = Plural(
    Res.string.subjects_zero,
    Res.string.subjects_one,
    Res.string.subjects_two,
    Res.string.subjects_few,
    Res.string.subjects_many,
    Res.string.subjects_other,
)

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
 * «سجل التغييرات», stateless (design v10 O5): one row for each role given or taken and each part of the app opened or
 * closed, newest first. The first line says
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

@Composable
private fun RecordItem.sentence(format: AppFormatter): String = when (this) {
    is RecordEntry -> sentence(format)
    is RecordPart -> sentence(format)
}

/**
 * What was done to a part of the app: «فُتح قسم «دراسة» للجميع», «أُغلق قسم «دراسة» عن حساب: أبو يوسف». The verb agrees
 * with «قسم», and never with a person or with the part's own name.
 */
@Composable
private fun RecordPart.sentence(format: AppFormatter): String {
    val name = stringResource(part?.title() ?: Res.string.part_unknown)
    val whom = of?.inSentence(format).orEmpty()
    return when (step) {
        PartStep.Closed -> stringResource(Res.string.record_part_closed, name)
        PartStep.ForPeople -> stringResource(Res.string.record_part_people, name)
        PartStep.ForEveryone -> stringResource(Res.string.record_part_everyone, name)
        PartStep.OpenedForOne -> stringResource(Res.string.record_part_opened_for, name, whom)
        PartStep.ClosedForOne -> stringResource(Res.string.record_part_closed_for, name, whom)
    }
}

/** What was done, and to whom: «أُعطي دور المشرف إلى: أبو يوسف», «أُزيل دور القارئ عن: خالد». */
@Composable
private fun RecordEntry.sentence(format: AppFormatter): String {
    val whom = of.inSentence(format)
    val gained = to.named()?.let { stringResource(it) }.orEmpty()
    val lost = from.named()?.let { stringResource(it) }.orEmpty()
    return when (kind) {
        RecordKind.Given -> format.opening(stringResource(Res.string.record_given, gained, whom))
        RecordKind.GivenInstead ->
            format.opening(stringResource(Res.string.record_given_instead, gained, lost, whom))
        RecordKind.Taken -> format.opening(stringResource(Res.string.record_taken, lost, whom))
        RecordKind.OwnershipGiven -> stringResource(Res.string.record_ownership_given, whom)
        RecordKind.OwnershipTaken -> stringResource(Res.string.record_ownership_taken, whom)
        RecordKind.TopOwnerNamed -> stringResource(Res.string.record_top_owner, whom)
    }
}
