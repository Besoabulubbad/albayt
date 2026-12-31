package app.albayt.feature.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.tokens.Space
import app.albayt.feature.account.resources.Res
import app.albayt.feature.account.resources.account_back
import app.albayt.feature.account.resources.keep_counted
import app.albayt.feature.account.resources.keep_if_off
import app.albayt.feature.account.resources.keep_never
import app.albayt.feature.account.resources.keep_never_recording
import app.albayt.feature.account.resources.keep_not_joined
import app.albayt.feature.account.resources.keep_not_joined_told
import app.albayt.feature.account.resources.keep_ours
import app.albayt.feature.account.resources.keep_ours_blocked
import app.albayt.feature.account.resources.keep_ours_blocked_text
import app.albayt.feature.account.resources.keep_ours_chat
import app.albayt.feature.account.resources.keep_ours_chat_text
import app.albayt.feature.account.resources.keep_ours_deleted
import app.albayt.feature.account.resources.keep_ours_email
import app.albayt.feature.account.resources.keep_ours_email_text
import app.albayt.feature.account.resources.keep_ours_full_name
import app.albayt.feature.account.resources.keep_ours_full_name_text
import app.albayt.feature.account.resources.keep_ours_ids
import app.albayt.feature.account.resources.keep_ours_ids_text
import app.albayt.feature.account.resources.keep_ours_lives
import app.albayt.feature.account.resources.keep_ours_lives_text
import app.albayt.feature.account.resources.keep_ours_name
import app.albayt.feature.account.resources.keep_ours_number
import app.albayt.feature.account.resources.keep_ours_phone
import app.albayt.feature.account.resources.keep_ours_phone_text
import app.albayt.feature.account.resources.keep_ours_picture
import app.albayt.feature.account.resources.keep_ours_picture_text
import app.albayt.feature.account.resources.keep_ours_questions
import app.albayt.feature.account.resources.keep_ours_questions_text
import app.albayt.feature.account.resources.keep_ours_record
import app.albayt.feature.account.resources.keep_ours_record_text
import app.albayt.feature.account.resources.keep_ours_reminders
import app.albayt.feature.account.resources.keep_ours_reminders_text
import app.albayt.feature.account.resources.keep_ours_request
import app.albayt.feature.account.resources.keep_ours_request_text
import app.albayt.feature.account.resources.keep_ours_role
import app.albayt.feature.account.resources.keep_ours_role_text
import app.albayt.feature.account.resources.keep_ours_text
import app.albayt.feature.account.resources.keep_page
import app.albayt.feature.account.resources.keep_page_open
import app.albayt.feature.account.resources.keep_page_text
import app.albayt.feature.account.resources.keep_page_unopened
import app.albayt.feature.account.resources.keep_phone
import app.albayt.feature.account.resources.keep_phone_daily
import app.albayt.feature.account.resources.keep_phone_search
import app.albayt.feature.account.resources.keep_phone_shelf
import app.albayt.feature.account.resources.keep_phone_text
import app.albayt.feature.account.resources.keep_role
import app.albayt.feature.account.resources.keep_role_text
import app.albayt.feature.account.resources.keep_roles
import app.albayt.feature.account.resources.keep_roles_text
import app.albayt.feature.account.resources.keep_screens
import app.albayt.feature.account.resources.keep_screens_text
import app.albayt.feature.account.resources.keep_switch
import app.albayt.feature.account.resources.keep_switch_off
import app.albayt.feature.account.resources.keep_switch_on
import app.albayt.feature.account.resources.keep_title
import app.albayt.feature.account.resources.keep_told
import app.albayt.feature.account.resources.keep_told_number
import app.albayt.feature.account.resources.keep_told_text
import app.albayt.feature.account.resources.keep_told_text_account
import app.albayt.feature.account.resources.keep_told_text_signed_in
import app.albayt.feature.account.resources.keep_tool
import app.albayt.feature.account.resources.keep_tool_text
import app.albayt.feature.account.resources.settings_off
import app.albayt.feature.account.resources.settings_on
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** What is counted while the switch is on, each with its limits (design answers, round 3). */
private val counted: List<Pair<StringResource, StringResource>> = listOf(
    Res.string.keep_screens to Res.string.keep_screens_text,
    Res.string.keep_tool to Res.string.keep_tool_text,
    Res.string.keep_roles to Res.string.keep_roles_text,
)

/** What the service keeps of a signed-in person, each with the line under it where it has one. */
private val ours: List<Pair<StringResource, StringResource?>> = listOf(
    Res.string.keep_ours_name to null,
    Res.string.keep_ours_picture to Res.string.keep_ours_picture_text,
    Res.string.keep_ours_number to null,
    Res.string.keep_ours_email to Res.string.keep_ours_email_text,
    Res.string.keep_ours_full_name to Res.string.keep_ours_full_name_text,
    Res.string.keep_ours_ids to Res.string.keep_ours_ids_text,
    Res.string.keep_ours_role to Res.string.keep_ours_role_text,
    Res.string.keep_ours_record to Res.string.keep_ours_record_text,
    Res.string.keep_ours_request to Res.string.keep_ours_request_text,
    Res.string.keep_ours_questions to Res.string.keep_ours_questions_text,
    Res.string.keep_ours_chat to Res.string.keep_ours_chat_text,
)

/** Whom the person blocked, a row only while there is somebody. */
private val blocked: Pair<StringResource, StringResource?> =
    Res.string.keep_ours_blocked to Res.string.keep_ours_blocked_text

/** The phone's address, a row of «عندنا» only while the service holds it (ADR 0054, its amendment). */
private val phone: Pair<StringResource, StringResource?> =
    Res.string.keep_ours_phone to Res.string.keep_ours_phone_text

/** The lives' reminders the person asked for, and the lives they set: each a row only while the service keeps it. */
private val reminders: Pair<StringResource, StringResource?> =
    Res.string.keep_ours_reminders to Res.string.keep_ours_reminders_text
private val lives: Pair<StringResource, StringResource?> =
    Res.string.keep_ours_lives to Res.string.keep_ours_lives_text

/**
 * «ما نحفظه عنك» (design v10 A9): for a signed-in person «عندنا», what the service keeps of them; then what stays on
 * the phone, and «ما نعدّه» with its switch. «لا نحفظه أبدًا» speaks of the live, so it too is for a signed-in person;
 * the board has the chat in it, which is kept while its live runs and stands in «عندنا». «احذف حسابي» stands
 * on حسابي, under خروج, until the page's own row joins with what an account holds (the map of stage 5, version 7).
 *
 * - **«عندنا»** shows only to a signed-in person: a build with no service has no such person and no such group.
 *   **A row is shown only for what is kept today:** the phone's address has one only while the service holds it. So
 *   do the lives' reminders the person asked for, the lives they set with their time zone, and the people they blocked.
 * - **The counts and the account:** a signed-in person who is counted reads under «ما نعدّه» that the counts are not
 *   joined to the account; where the phone's address is kept, that it is the number Google knows the install by,
 *   which the counting tool carries too, and that nothing we are shown joins them.
 * - **The switch** «ساعدنا بتحسين البيت» is on until the person turns it off. Its words say which it is now.
 * - Nothing of the switch is drawn before it is read from the device, so it is never seen changing sides.
 * - **A build that counts nothing** shows no «ما نعدّه»: the page never says the app counts when it does not.
 * - **«صفحة الخصوصية»,** last, in every build: the public page that says all of it at length, opened in the phone's
 *   browser (Google Play asks that the app itself lead to it).
 * - **«ليصلك خبر التحديث»** is shown in the app that is told at once of a new version (ADR 0049): the one thing
 *   that needs is said, a random number for the install. While somebody is signed in the same number is what the
 *   phone hears by that the lives' schedule moved (ADR 0054, amended a third time), and the row says so.
 */
@Composable
fun WhatWeKeepScreen(state: WhatWeKeepUiState, onIntent: (WhatWeKeepIntent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
        TopBar(
            title = stringResource(Res.string.keep_title),
            back = TopBarBack(stringResource(Res.string.account_back)) { onIntent(WhatWeKeepIntent.Back) },
        )
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.s24)) {
            if (state.signedIn) Ours(state)
            SectionHeader(stringResource(Res.string.keep_phone), Modifier.sectionSpace())
            RowList {
                ListRow(title = stringResource(Res.string.keep_phone_shelf))
                Divider()
                ListRow(title = stringResource(Res.string.keep_phone_search))
                Divider()
                ListRow(title = stringResource(Res.string.keep_phone_daily))
            }
            // The phone's own backup takes them with it, so the page does not say "only" (owner, 24 December 2026).
            Note(stringResource(Res.string.keep_phone_text))
            if (state.signedIn) {
                SectionHeader(stringResource(Res.string.keep_never), Modifier.sectionSpace())
                RowList { ListRow(title = stringResource(Res.string.keep_never_recording)) }
            }
            if (state.told) {
                SectionHeader(stringResource(Res.string.keep_told), Modifier.sectionSpace())
                RowList {
                    ListRow(
                        title = stringResource(Res.string.keep_told_number),
                        subtitle = stringResource(
                            when {
                                !state.signedIn -> Res.string.keep_told_text
                                // The same number is the phone's address, where that is kept with the account.
                                state.addressKept -> Res.string.keep_told_text_account
                                else -> Res.string.keep_told_text_signed_in
                            },
                        ),
                    )
                }
            }
            val counting = state.counting
            if (state.counts && counting != null) {
                Counted(counting, state.holdsRole, onIntent)
                // A signed-in person who is counted: the counts and the account, exactly as it is.
                if (state.signedIn && !state.holdsRole) {
                    Note(
                        stringResource(
                            if (state.addressKept) Res.string.keep_not_joined_told else Res.string.keep_not_joined,
                        ),
                    )
                }
            }
            PublicPage(state.pageUnopened, onIntent)
        }
    }
}

/**
 * «في التفصيل», last on the page in every build: the row that opens the public privacy page in the phone's browser.
 * Where nothing on the phone opens a page ([unopened]), the row says so and gives the page's address.
 */
@Composable
private fun PublicPage(unopened: Boolean, onIntent: (WhatWeKeepIntent) -> Unit) {
    SectionHeader(stringResource(Res.string.keep_page), Modifier.sectionSpace())
    RowList {
        ListRow(
            title = stringResource(Res.string.keep_page_open),
            subtitle = if (unopened) {
                val address = PRIVACY_PAGE.removePrefix("https://").removeSuffix("/")
                stringResource(Res.string.keep_page_unopened, formatter().isolate(address))
            } else {
                stringResource(Res.string.keep_page_text)
            },
            trailing = RowTrailing.Leaves,
            onClick = { onIntent(WhatWeKeepIntent.OpenPage) },
        )
    }
}

/**
 * «عندنا», for a signed-in person: one row for each thing the service keeps of them and nothing kept that is not a
 * row, then where it is kept and when it goes (docs/design-requests.md, "Three sets of words rewritten"; ADR 0054).
 */
@Composable
private fun Ours(state: WhatWeKeepUiState) {
    SectionHeader(stringResource(Res.string.keep_ours), Modifier.sectionSpace())
    val more = listOfNotNull(
        phone.takeIf { state.addressKept },
        reminders.takeIf { state.remindersKept },
        lives.takeIf { state.livesKept },
        blocked.takeIf { state.blockedKept },
    )
    val kept = ours + more
    RowList {
        kept.forEachIndexed { index, (what, more) ->
            if (index > 0) Divider()
            ListRow(title = stringResource(what), subtitle = more?.let { stringResource(it) })
        }
    }
    Note(stringResource(Res.string.keep_ours_text))
    // What a deletion leaves, said where the person reads what is kept, and in the same words as the question
    // before «احذف حسابي» and the public page (docs/specs/public-pages.md, "Deleting an account").
    Note(stringResource(Res.string.keep_ours_deleted))
}

/**
 * «ما نعدّه». For a person who holds a role ([holdsRole]) the switch is replaced by one line, «لا نعدّ استخدامك ،
 * لأن لك دورًا في البيت.» (A9's caption), with the one word the phone keeps for it under it; the line about turning
 * the switch off goes with the switch.
 */
@Composable
private fun Counted(counting: Boolean, holdsRole: Boolean, onIntent: (WhatWeKeepIntent) -> Unit) {
    SectionHeader(stringResource(Res.string.keep_counted), Modifier.sectionSpace())
    RowList {
        if (holdsRole) {
            ListRow(title = stringResource(Res.string.keep_role), subtitle = stringResource(Res.string.keep_role_text))
        } else {
            ListRow(
                title = stringResource(Res.string.keep_switch),
                subtitle = stringResource(if (counting) Res.string.keep_switch_on else Res.string.keep_switch_off),
                trailing = RowTrailing.Toggle(
                    checked = counting,
                    onCheckedChange = { onIntent(WhatWeKeepIntent.Count(it)) },
                    onLabel = stringResource(Res.string.settings_on),
                    offLabel = stringResource(Res.string.settings_off),
                ),
            )
        }
        counted.forEach { (what, limits) ->
            Divider()
            ListRow(title = stringResource(what), subtitle = stringResource(limits))
        }
    }
    if (!holdsRole) Note(stringResource(Res.string.keep_if_off))
}

/** A line of plain words under a group of rows. */
@Composable
internal fun Note(text: String, modifier: Modifier = Modifier) {
    BasicText(
        text,
        style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
        modifier = modifier.fillMaxWidth().padding(horizontal = Space.s20).padding(top = Space.s10),
    )
}
