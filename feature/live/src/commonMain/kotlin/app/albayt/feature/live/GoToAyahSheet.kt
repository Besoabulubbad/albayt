package app.albayt.feature.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.FixedAyah
import app.albayt.core.designsystem.component.LocalReducedMotion
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.SearchField
import app.albayt.core.designsystem.component.SearchFieldLabels
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.component.SheetTitle
import app.albayt.core.designsystem.component.WarningLine
import app.albayt.core.designsystem.component.lastOf
import app.albayt.core.designsystem.component.rememberPageFontFamilies
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import app.albayt.core.localization.AppFormatter
import app.albayt.core.ui.words
import app.albayt.feature.live.resources.Res
import app.albayt.feature.live.resources.live_goto
import app.albayt.feature.live.resources.live_goto_clear
import app.albayt.feature.live.resources.live_goto_field
import app.albayt.feature.live.resources.live_goto_go
import app.albayt.feature.live.resources.live_goto_here
import app.albayt.feature.live.resources.live_goto_none
import app.albayt.feature.live.resources.live_goto_now
import app.albayt.feature.live.resources.live_place_not_moved
import app.albayt.feature.live.resources.live_tool_back
import app.albayt.feature.live.resources.live_tool_back_said
import app.albayt.feature.live.resources.live_tool_on
import app.albayt.feature.live.resources.live_tool_on_said
import org.jetbrains.compose.resources.stringResource

/**
 * M3, while the place is moved by hand: an ayah is named, seen, and gone to. The field is in use with the keyboard up
 * as soon as the sheet opens. Under it stands the ayah that was named, whole, and at the sheet's bottom the one button
 * that takes the live's place there; while nothing is typed, the two steps of the page's row, which the sheet covers,
 * with where the place is now under them. The keyboard's own button only puts the keyboard away: it moves nothing.
 */
@Composable
internal fun GoToAyahSheet(
    state: LiveUiState,
    format: AppFormatter,
    onIntent: (LiveIntent) -> Unit,
    still: Boolean,
) {
    val page = state.page as? LivePage.OnAir
    val asking = page != null && state.tools?.goTo != null
    // What it showed stays in it while it leaves.
    val tools = lastOf(state.tools?.takeIf { asking })
    val now = tools?.goTo
    val enabled = page?.takesPresses == true && now?.going == false
    val does = { act: ToolIntent -> onIntent(LiveIntent.Tool(act)) }
    ModalSheet(
        visible = asking,
        onDismiss = { does(GoToIntent.Close) },
        reducedMotion = still || LocalReducedMotion.current,
        actions = { if (now != null) TheWayThere(now, enabled, does) },
    ) {
        if (tools == null || now == null) return@ModalSheet
        SheetTitle(stringResource(Res.string.live_goto))
        PlaceField(now.typed, asking) { does(GoToIntent.Type(it)) }
        val named = now.named
        when {
            now.typed.isBlank() -> Steps(tools, enabled, format, does)
            named != null -> NamedAyah(named, format)
            else -> Unnamed(now.names)
        }
    }
}

/** The ayah that stands under the field. */
private val GoToSheet.named: Named.An? get() = (names as? Named.An)?.takeIf { typed.isNotBlank() }

/** At the sheet's bottom: the button that takes the live to the ayah over it, and why it did not get there. */
@Composable
private fun TheWayThere(now: GoToSheet, enabled: Boolean, does: (ToolIntent) -> Unit) {
    if (now.problem != null) {
        WarningLine(
            stringResource(Res.string.live_place_not_moved, now.problem.words()?.body.orEmpty()),
            Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        )
    }
    val to = now.named?.takeIf { !it.isThere } ?: return
    Button(
        stringResource(Res.string.live_goto_go),
        { does(GoToIntent.Go(to.verse.address)) },
        Modifier.fillMaxWidth(),
        enabled = enabled,
    )
}

/** The field, in use as soon as the sheet opens; its keyboard goes before the sheet has left. */
@Composable
private fun PlaceField(typed: String, asking: Boolean, onType: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(asking) {
        if (asking) {
            focus.requestFocus()
            keyboard?.show()
        } else {
            keyboard?.hide()
        }
    }
    SearchField(
        value = typed,
        onValueChange = onType,
        placeholder = stringResource(Res.string.live_goto_field),
        labels = SearchFieldLabels(clear = stringResource(Res.string.live_goto_clear)),
        focusRequester = focus,
    )
}

/** The ayah that was named, as the wheel would have it: whole, in its page's font, with where it is. */
@Composable
private fun NamedAyah(named: Named.An, format: AppFormatter) {
    val verse = remember(named.verse, named.font, format) {
        named.verse.drawn(mapOf(named.verse.ayah.page to named.font), format)
    }
    FixedAyah(
        verse = verse,
        place = placeOf(named.verse, format),
        fonts = rememberPageFontFamilies(remember(verse) { listOf(verse.font) }),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        note = stringResource(Res.string.live_goto_here).takeIf { named.isThere },
        inSheet = true,
    )
}

/** Why no ayah stands under the field; nothing while what was typed is still read. */
@Composable
private fun Unnamed(names: Named) {
    val words = when (names) {
        Named.Nothing -> stringResource(Res.string.live_goto_none)
        is Named.Unreadable -> names.problem.words()?.body
        Named.NotYet, is Named.An -> null
    }
    if (words != null) SheetText(words, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

/** «السابقة» and «التالية», as M3 has them, and where they have taken the place. */
@Composable
private fun Steps(tools: ToolsAre, enabled: Boolean, format: AppFormatter, does: (ToolIntent) -> Unit) {
    val back = @Composable { modifier: Modifier ->
        Button(
            stringResource(Res.string.live_tool_back),
            { does(ToolIntent.Back) },
            modifier,
            ButtonKind.Secondary,
            icon = AppIcon.Collapse,
            enabled = enabled && tools.goesBack,
            said = stringResource(Res.string.live_tool_back_said),
        )
    }
    val on = @Composable { modifier: Modifier ->
        Button(
            stringResource(Res.string.live_tool_on),
            { does(ToolIntent.On) },
            modifier,
            ButtonKind.Secondary,
            enabled = enabled && tools.goesOn,
            said = stringResource(Res.string.live_tool_on_said),
            trailing = AppIcon.Expand,
        )
    }
    if (LocalDensity.current.fontScale >= TextScales.mid) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
            back(Modifier.fillMaxWidth())
            on(Modifier.fillMaxWidth())
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s8)) {
            back(Modifier.weight(1f))
            on(Modifier.weight(1f))
        }
    }
    val place = tools.place ?: return
    SheetText(
        stringResource(Res.string.live_goto_now, placeOf(place, format)),
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}
