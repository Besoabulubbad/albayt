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
import app.albayt.feature.account.resources.keep_phone
import app.albayt.feature.account.resources.keep_phone_search
import app.albayt.feature.account.resources.keep_phone_shelf
import app.albayt.feature.account.resources.keep_phone_text
import app.albayt.feature.account.resources.keep_roles
import app.albayt.feature.account.resources.keep_roles_text
import app.albayt.feature.account.resources.keep_screens
import app.albayt.feature.account.resources.keep_screens_text
import app.albayt.feature.account.resources.keep_search
import app.albayt.feature.account.resources.keep_search_text
import app.albayt.feature.account.resources.keep_switch
import app.albayt.feature.account.resources.keep_switch_off
import app.albayt.feature.account.resources.keep_switch_on
import app.albayt.feature.account.resources.keep_title
import app.albayt.feature.account.resources.keep_told
import app.albayt.feature.account.resources.keep_told_number
import app.albayt.feature.account.resources.keep_told_text
import app.albayt.feature.account.resources.keep_tool
import app.albayt.feature.account.resources.keep_tool_text
import app.albayt.feature.account.resources.settings_off
import app.albayt.feature.account.resources.settings_on
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** What is counted while the switch is on, each with its limits (design answers, round 3). */
private val counted: List<Pair<StringResource, StringResource>> = listOf(
    Res.string.keep_screens to Res.string.keep_screens_text,
    Res.string.keep_search to Res.string.keep_search_text,
    Res.string.keep_tool to Res.string.keep_tool_text,
    Res.string.keep_roles to Res.string.keep_roles_text,
)

/**
 * «ما نحفظه عنك» (design v10 A9), with what exists today: what stays on the phone, and «ما نعدّه» with its switch.
 * The groups «عندنا» and «لا نحفظه أبدًا», and «احذف حسابي», speak of an account and of the live, and join with them
 * (stage 5).
 *
 * - **The switch** «ساعدنا بتحسين البيت» is on until the person turns it off. Its words say which it is now.
 * - Nothing of the switch is drawn before it is read from the device, so it is never seen changing sides.
 * - **A build that counts nothing** shows no «ما نعدّه»: the page never says the app counts when it does not.
 * - **«ليصلك خبر التحديث»** is shown in the app that is told at once of a new version (ADR 0049): the one thing
 *   that needs is said, a random number for the install.
 */
@Composable
fun WhatWeKeepScreen(state: WhatWeKeepUiState, onIntent: (WhatWeKeepIntent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
        TopBar(
            title = stringResource(Res.string.keep_title),
            back = TopBarBack(stringResource(Res.string.account_back)) { onIntent(WhatWeKeepIntent.Back) },
        )
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.s24)) {
            SectionHeader(stringResource(Res.string.keep_phone), Modifier.sectionSpace())
            RowList {
                ListRow(title = stringResource(Res.string.keep_phone_shelf))
                Divider()
                ListRow(title = stringResource(Res.string.keep_phone_search))
            }
            // The phone's own backup takes them with it, so the page does not say "only" (owner, 24 December 2026).
            Note(stringResource(Res.string.keep_phone_text))
            if (state.told) {
                SectionHeader(stringResource(Res.string.keep_told), Modifier.sectionSpace())
                RowList {
                    ListRow(
                        title = stringResource(Res.string.keep_told_number),
                        subtitle = stringResource(Res.string.keep_told_text),
                    )
                }
            }
            val counting = state.counting
            if (state.counts && counting != null) Counted(counting, onIntent)
        }
    }
}

@Composable
private fun Counted(counting: Boolean, onIntent: (WhatWeKeepIntent) -> Unit) {
    SectionHeader(stringResource(Res.string.keep_counted), Modifier.sectionSpace())
    RowList {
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
        counted.forEach { (what, limits) ->
            Divider()
            ListRow(title = stringResource(what), subtitle = stringResource(limits))
        }
    }
    Note(stringResource(Res.string.keep_if_off))
}

/** A line of plain words under a group of rows. */
@Composable
private fun Note(text: String) {
    BasicText(
        text,
        style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.s20).padding(top = Space.s10),
    )
}

private fun Modifier.sectionSpace(): Modifier = padding(top = Space.s8, bottom = Space.s6)
