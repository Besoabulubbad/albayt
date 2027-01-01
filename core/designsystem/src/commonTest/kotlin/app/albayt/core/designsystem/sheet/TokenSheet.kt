package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.FixedColors
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.VerseSizes
import app.albayt.core.testing.SnapshotCase

/** The design system on one page: every colour role, every text role and every icon, in the current variant. */
val designSystemSnapshots = listOf(
    SnapshotCase("tokenSheet_colors") { ColorSheet() },
    SnapshotCase("tokenSheet_text") { TextSheet() },
    SnapshotCase("tokenSheet_icons", fullMatrix = true) { IconSheet() },
) + componentSnapshots + verseSnapshots + barSnapshots + homeSnapshots + moonSnapshots + searchSnapshots +
    searchRowSnapshots + radioSnapshots + shelfSnapshots + noteSnapshots + personSnapshots + liveSnapshots +
    chatSnapshots + dailyReadingSnapshots + studySnapshots

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSheet() {
    val p = AppTheme.colors
    val page = AppTheme.page
    val groups = listOf(
        "surfaces" to listOf(p.bg, p.surface, p.surface2, p.line, p.lineSoft),
        "text" to listOf(p.text, p.textMuted),
        "accent" to listOf(p.accent, p.onAccent, p.accentInk, p.accentTint, p.onAccentTint, p.searchHighlight),
        "status" to listOf(p.danger, p.scrim),
        "the page" to listOf(
            page.paper, page.ink, page.muted, page.line, page.neutral, page.recited, page.shown, page.shownRing,
        ),
        "the moon" to listOf(FixedColors.moonLit, FixedColors.moonDark, FixedColors.moonSun, FixedColors.moonSummerSun),
        "profile pictures" to listOf(
            p.avatarDisc, p.avatarLine, p.avatarDark, p.avatarLight, p.avatarFace, p.avatarAccent,
        ),
    )
    Column(Modifier.padding(Space.s16), verticalArrangement = Arrangement.spacedBy(Space.s12)) {
        groups.forEach { (name, colors) ->
            BasicText(name, style = AppTheme.text.label.copy(color = p.text))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s8)) {
                colors.forEach { Swatch(it) }
            }
        }
    }
}

@Composable
private fun Swatch(color: Color) = Box(
    Modifier
        .size(Size.tapTarget)
        .background(color, RoundedCornerShape(Radius.small))
        .border(Border.hairline, AppTheme.colors.lineSoft, RoundedCornerShape(Radius.small)),
)

@Composable
private fun TextSheet() {
    val t = AppTheme.text
    val ink = AppTheme.colors.text
    // The thirteen styles, largest first, as the board's K5 lists them.
    val ui = listOf(
        t.display, t.title, t.count, t.subhead, t.body, t.button, t.field, t.label, t.chip, t.metaStrong, t.meta,
        t.captionStrong, t.caption,
    )
    // A verse at each share of the page's letter that the design names.
    val verse = listOf(VerseSizes.studyAyah, VerseSizes.breakAyah, VerseSizes.collection, VerseSizes.searchResult)
    Column(Modifier.padding(Space.s16), verticalArrangement = Arrangement.spacedBy(Space.s4)) {
        ui.forEach { BasicText("البيت ١٢٣", style = it.copy(color = ink)) }
        verse.forEach { BasicText(fatiha2.joinToString(" "), style = AppTheme.verse(it).copy(color = ink)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IconSheet() {
    FlowRow(
        Modifier.padding(Space.s16),
        horizontalArrangement = Arrangement.spacedBy(Space.s12),
        verticalArrangement = Arrangement.spacedBy(Space.s12),
    ) {
        AppIcon.entries.forEach {
            Icon(it, contentDescription = null, tint = AppTheme.colors.text, size = Size.iconLarge)
        }
    }
}
