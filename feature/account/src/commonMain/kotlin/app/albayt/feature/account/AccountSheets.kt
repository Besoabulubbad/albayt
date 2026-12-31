package app.albayt.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.NameField
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.component.TurningRing
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import app.albayt.core.live.AccountRules
import app.albayt.core.live.nameRefusal
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.ui.ProblemButton
import app.albayt.core.ui.words
import app.albayt.feature.account.resources.Res
import app.albayt.feature.account.resources.account_failed_because
import app.albayt.feature.account.resources.account_picture
import app.albayt.feature.account.resources.account_rules
import app.albayt.feature.account.resources.account_save_failed
import app.albayt.feature.account.resources.delete_busy
import app.albayt.feature.account.resources.delete_failed
import app.albayt.feature.account.resources.delete_owner
import app.albayt.feature.account.resources.delete_stays
import app.albayt.feature.account.resources.delete_text
import app.albayt.feature.account.resources.delete_title
import app.albayt.feature.account.resources.delete_yes
import app.albayt.feature.account.resources.keep_title
import app.albayt.feature.account.resources.leave_busy
import app.albayt.feature.account.resources.leave_failed
import app.albayt.feature.account.resources.leave_no
import app.albayt.feature.account.resources.leave_text
import app.albayt.feature.account.resources.leave_title
import app.albayt.feature.account.resources.leave_yes
import app.albayt.feature.account.resources.name_continue
import app.albayt.feature.account.resources.name_edit_note
import app.albayt.feature.account.resources.name_edit_title
import app.albayt.feature.account.resources.name_first_note
import app.albayt.feature.account.resources.name_first_text
import app.albayt.feature.account.resources.name_first_title
import app.albayt.feature.account.resources.name_placeholder
import app.albayt.feature.account.resources.name_save
import app.albayt.feature.account.resources.name_saving
import app.albayt.feature.account.resources.sign_in_apple
import app.albayt.feature.account.resources.sign_in_busy
import app.albayt.feature.account.resources.sign_in_failed
import app.albayt.feature.account.resources.sign_in_google
import app.albayt.feature.account.resources.sign_in_kept
import app.albayt.feature.account.resources.sign_in_none_here
import app.albayt.feature.account.resources.sign_in_ok
import app.albayt.feature.account.resources.sign_in_text
import app.albayt.feature.account.resources.sign_in_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The sheets that open over حسابي: «الدخول» (A4), the name people see (A4b, «عدّل»), the question before خروج, and
 * the question before «احذف حسابي».
 */
@Composable
internal fun AccountSheets(state: AccountUiState, onIntent: (AccountIntent) -> Unit, reducedMotion: Boolean) {
    SignInSheet(state.signIn, onIntent, reducedMotion)
    NameSheet(state.naming, onIntent, reducedMotion)
    LeaveSheet(state.leaving, onIntent, reducedMotion)
    DeleteSheet(state.deleting, onIntent, reducedMotion)
}

/**
 * «الدخول» (design v10 A4): what works without an account and what an account is for, a button for each way in this
 * build has and none besides, and the last line, which says what is kept and leads to the two pages it names.
 *
 * - **Signing in:** the buttons cannot be pressed, and a line under them says «جارٍ الدخول» beside a turning ring,
 *   while the provider's own sheet is in front or its answer is checked. The sheet does not close meanwhile.
 * - **A sign-in the person closed at the provider** says nothing: the sheet is as it was.
 * - **A sign-in that failed** is said over the buttons in its cause's own line, «تعذّر الدخول ، لا اتصال الآن.», with
 *   «أعد المحاولة», which tries the same way again; the buttons stay, so the other way can be tried.
 * - **A phone that cannot show the way in** (no Google services on it) has, in the place of the way's button, the
 *   one sentence that says so, and «حسنًا», which closes the sheet (the answers, round 5). The line of what is kept
 *   goes with the button: nothing is kept of a person who cannot enter.
 */
@Composable
private fun SignInSheet(sheet: SignInSheet?, onIntent: (AccountIntent) -> Unit, reducedMotion: Boolean) {
    val shown = lastOf(sheet)
    ModalSheet(
        visible = sheet != null,
        onDismiss = { onIntent(AccountIntent.CloseSignIn) },
        reducedMotion = reducedMotion,
        actions = {
            if (shown != null && shown.noneHere) {
                Button(
                    text = stringResource(Res.string.sign_in_ok),
                    onClick = { onIntent(AccountIntent.CloseSignIn) },
                    modifier = Modifier.fillMaxWidth().padding(top = Space.s4),
                    kind = ButtonKind.Secondary,
                )
            } else if (shown != null) {
                Column(Modifier.padding(top = Space.s4), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
                    shown.ways.forEach { way ->
                        Button(
                            text = stringResource(way.words()),
                            onClick = { onIntent(AccountIntent.SignIn(way)) },
                            modifier = Modifier.fillMaxWidth(),
                            kind = ButtonKind.Secondary,
                            enabled = shown.busy == null,
                        )
                    }
                    Working(Res.string.sign_in_busy, shown.busy != null, reducedMotion)
                    Kept(onIntent, enabled = shown.busy == null)
                }
            }
        },
    ) {
        if (shown != null) {
            SheetText(title = stringResource(Res.string.sign_in_title), text = stringResource(Res.string.sign_in_text))
            if (shown.noneHere) NoneHere()
            Failure(Res.string.sign_in_failed, shown.failed) { onIntent(AccountIntent.RetrySignIn) }
        }
    }
}

/** «لا دخول من هذا الهاتف: خدمات Google ليست عليه.», where the way's button stood; said by itself when it comes. */
@Composable
private fun NoneHere() {
    BasicText(
        stringResource(Res.string.sign_in_none_here),
        style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Space.s12)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

private fun SignInProvider.words(): StringResource = when (this) {
    SignInProvider.Google -> Res.string.sign_in_google
    SignInProvider.Apple -> Res.string.sign_in_apple
}

/**
 * The sheet's last line (A4, as rewritten so that it stays true: docs/design-requests.md), and under it the ways to
 * the two pages it names: «ما نحفظه عنك» and «قواعد البيت», which A7's caption says the sheet leads to.
 */
@Composable
private fun Kept(onIntent: (AccountIntent) -> Unit, enabled: Boolean) {
    BasicText(
        stringResource(Res.string.sign_in_kept),
        style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted, textAlign = TextAlign.Center),
        modifier = Modifier.fillMaxWidth().padding(top = Space.s2),
    )
    val keep = @Composable {
        Button(
            stringResource(Res.string.keep_title),
            { onIntent(AccountIntent.OpenWhatWeKeep) },
            kind = ButtonKind.Text,
            enabled = enabled,
        )
    }
    val rules = @Composable {
        Button(
            stringResource(Res.string.account_rules),
            { onIntent(AccountIntent.OpenRules) },
            kind = ButtonKind.Text,
            enabled = enabled,
        )
    }
    // Side by side while the two fit; from 130% one over the other, as two buttons go (design answers, sizes).
    if (LocalDensity.current.fontScale >= TextScales.mid) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            keep()
            rules()
        }
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            keep()
            rules()
        }
    }
}

/**
 * The sheet a name is chosen on. After a first sign-in (A4b): «اختر اسمًا يراه الناس», where the name shows and who
 * does not see the rest, the field, which starts with the first name the provider gave, what a name may be, and
 * «تابع». From «عدّل» (A1's caption; no frame draws it): its head, the field with the name as it is, «احفظ», and the
 * row «صورتك», which opens the pictures.
 *
 * - The field is in use, with the keyboard up, as soon as the sheet opens.
 * - The button cannot be pressed until the name may be kept: two to thirty characters, by the rules the service
 *   refuses with. A name the service did not take is said as the field's fault, in the line under it.
 * - While the name is on its way the button cannot be pressed and a line says «جارٍ الحفظ». A failure is said under
 *   the field in its cause's line, with «أعد المحاولة»; the words stay in the field.
 */
@Composable
private fun NameSheet(sheet: NameSheet?, onIntent: (AccountIntent) -> Unit, reducedMotion: Boolean) {
    val shown = lastOf(sheet)
    ModalSheet(
        visible = sheet != null,
        onDismiss = { onIntent(AccountIntent.CloseName) },
        reducedMotion = reducedMotion,
        actions = {
            if (shown != null) {
                Button(
                    text = stringResource(if (shown.first) Res.string.name_continue else Res.string.name_save),
                    onClick = { onIntent(AccountIntent.SaveName) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !shown.saving && nameRefusal(shown.text) == null,
                )
            }
        },
    ) {
        if (shown != null) NameAsking(shown, asking = sheet != null, onIntent, reducedMotion)
    }
}

@Composable
private fun NameAsking(
    sheet: NameSheet,
    asking: Boolean,
    onIntent: (AccountIntent) -> Unit,
    reducedMotion: Boolean,
) {
    val format = formatter()
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(asking) {
        if (asking) {
            focus.requestFocus()
            keyboard?.show()
        } else {
            // The name was given, or the asking closed: the keyboard goes before the sheet has left.
            keyboard?.hide()
        }
    }
    val longest = format.digits(AccountRules.LONGEST_NAME)
    Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        if (sheet.first) {
            SheetText(
                title = stringResource(Res.string.name_first_title),
                text = stringResource(Res.string.name_first_text),
            )
        } else {
            SheetTitle(stringResource(Res.string.name_edit_title))
        }
        NameField(
            value = sheet.text,
            onValueChange = { onIntent(AccountIntent.NameTyped(it)) },
            placeholder = stringResource(Res.string.name_placeholder),
            note = stringResource(if (sheet.first) Res.string.name_first_note else Res.string.name_edit_note, longest),
            refusing = sheet.refused,
            onDone = { onIntent(AccountIntent.SaveName) },
            focusRequester = focus,
        )
        Working(Res.string.name_saving, sheet.saving, reducedMotion)
        Failure(Res.string.account_save_failed, sheet.failed) { onIntent(AccountIntent.SaveName) }
        if (!sheet.first) {
            RowList(inSheet = true) {
                ListRow(
                    title = stringResource(Res.string.account_picture),
                    trailing = RowTrailing.Chevron,
                    onClick = { onIntent(AccountIntent.OpenPicture) },
                )
            }
        }
    }
}

/**
 * The question before خروج: what stays on the phone, then «خروج» over «ليس الآن». Leaving the sheet without an answer
 * signs nobody out. While the phone signs out the buttons cannot be pressed; a failure is said in its cause's line
 * with «أعد المحاولة», and the person is still signed in.
 */
@Composable
private fun LeaveSheet(sheet: LeaveSheet?, onIntent: (AccountIntent) -> Unit, reducedMotion: Boolean) {
    val shown = lastOf(sheet)
    ModalSheet(
        visible = sheet != null,
        onDismiss = { onIntent(AccountIntent.AnswerLeave(leave = false)) },
        reducedMotion = reducedMotion,
        actions = {
            Column(Modifier.padding(top = Space.s4), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
                Button(
                    text = stringResource(Res.string.leave_yes),
                    onClick = { onIntent(AccountIntent.AnswerLeave(leave = true)) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = shown?.busy != true,
                )
                Button(
                    text = stringResource(Res.string.leave_no),
                    onClick = { onIntent(AccountIntent.AnswerLeave(leave = false)) },
                    modifier = Modifier.fillMaxWidth(),
                    kind = ButtonKind.Secondary,
                    enabled = shown?.busy != true,
                )
            }
        },
    ) {
        SheetText(title = stringResource(Res.string.leave_title), text = stringResource(Res.string.leave_text))
        if (shown != null) {
            Working(Res.string.leave_busy, shown.busy, reducedMotion)
            Failure(Res.string.leave_failed, shown.failed) { onIntent(AccountIntent.AnswerLeave(leave = true)) }
        }
    }
}

/**
 * The question before «احذف حسابي» (no frame draws it; docs/design-requests.md): what goes, at once and for good,
 * what follows it at Google, and what stays on the phone; then «احذف حسابي» in the look of a deletion over «ليس
 * الآن». Leaving the sheet without an answer deletes nothing.
 *
 * - **While the account is deleted** the buttons cannot be pressed and a line says «جارٍ الحذف».
 * - **A failure** is said in its cause's line with «أعد المحاولة», and the account is still there.
 * - **An owner's account** is not deleted from the app: when the service says so, the sheet says it in one line and
 *   only «ليس الآن» can be pressed.
 */
@Composable
private fun DeleteSheet(sheet: DeleteSheet?, onIntent: (AccountIntent) -> Unit, reducedMotion: Boolean) {
    val shown = lastOf(sheet)
    ModalSheet(
        visible = sheet != null,
        onDismiss = { onIntent(AccountIntent.AnswerDelete(delete = false)) },
        reducedMotion = reducedMotion,
        actions = {
            Column(Modifier.padding(top = Space.s4), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
                Button(
                    text = stringResource(Res.string.delete_yes),
                    onClick = { onIntent(AccountIntent.AnswerDelete(delete = true)) },
                    modifier = Modifier.fillMaxWidth(),
                    kind = ButtonKind.Danger,
                    enabled = shown?.busy != true && shown?.refused != true,
                )
                Button(
                    text = stringResource(Res.string.leave_no),
                    onClick = { onIntent(AccountIntent.AnswerDelete(delete = false)) },
                    modifier = Modifier.fillMaxWidth(),
                    kind = ButtonKind.Secondary,
                    enabled = shown?.busy != true,
                )
            }
        },
    ) {
        SheetText(title = stringResource(Res.string.delete_title), text = stringResource(Res.string.delete_text))
        BasicText(
            stringResource(Res.string.delete_stays),
            style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
            modifier = Modifier.fillMaxWidth(),
        )
        if (shown != null) {
            Working(Res.string.delete_busy, shown.busy, reducedMotion)
            Failure(Res.string.delete_failed, shown.failed) { onIntent(AccountIntent.AnswerDelete(delete = true)) }
            if (shown.refused) {
                BasicText(
                    stringResource(Res.string.delete_owner),
                    style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Size.tapTarget)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
}

/** A sheet's head where it has no line under it (the board's `t-title` in a sheet), a heading for a screen reader. */
@Composable
internal fun SheetTitle(text: String) {
    BasicText(
        text,
        style = AppTheme.text.title.copy(color = AppTheme.colors.text),
        modifier = Modifier.semantics { heading() },
    )
}

/** A line that says a request is under way, beside a turning ring: nothing can be pressed until it is answered. */
@Composable
internal fun Working(words: StringResource, working: Boolean, reducedMotion: Boolean) {
    if (!working) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Size.tapTarget)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(Space.s8, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TurningRing(still = reducedMotion)
        BasicText(stringResource(words), style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted))
    }
}

/**
 * A request that failed, said where it was asked (docs/specs/errors.md, part 2): what could not be done ([what]),
 * then the cause's own line, «تعذّر الدخول ، لا اتصال الآن.», and «أعد المحاولة» at its end. A cause that trying again
 * cannot change has no button. From large text the button goes under the words. A screen reader is told when it
 * comes.
 */
@Composable
internal fun Failure(what: StringResource, problem: Problem?, onRetry: () -> Unit) {
    val words = problem?.words() ?: return
    val said = stringResource(Res.string.account_failed_because, stringResource(what), words.body)
    val style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted)
    val live = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    val retry = words.action(ProblemButton.Retry)
    val again = @Composable {
        if (retry != null) Button(retry, onRetry, kind = ButtonKind.Text)
    }
    if (LocalDensity.current.fontScale >= TextScales.large) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
            BasicText(said, style = style, modifier = live.fillMaxWidth())
            again()
        }
    } else {
        Row(Modifier.fillMaxWidth().heightIn(min = Size.tapTarget), verticalAlignment = Alignment.CenterVertically) {
            BasicText(said, style = style, modifier = live.weight(1f))
            again()
        }
    }
}

/** [value], or the last one there was: what a sheet showed stays in it while it leaves. */
@Composable
internal fun <T : Any> lastOf(value: T?): T? {
    val kept = remember { arrayOfNulls<Any>(1) }
    if (value != null) kept[0] = value
    @Suppress("UNCHECKED_CAST")
    return kept[0] as T?
}
