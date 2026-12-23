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
import app.albayt.core.designsystem.tokens.MoonColors
import app.albayt.core.designsystem.tokens.MushafLightColors
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.testing.SnapshotCase

/** The design system on one page: every colour role, every text role and every icon, in the current variant. */
val designSystemSnapshots = listOf(
    SnapshotCase("tokenSheet_colors") { ColorSheet() },
    SnapshotCase("tokenSheet_text") { TextSheet() },
    SnapshotCase("tokenSheet_icons", fullMatrix = true) { IconSheet() },
) + componentSnapshots + verseSnapshots + barSnapshots + homeSnapshots + communitySnapshots + searchSnapshots +
    adminSnapshots

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSheet() {
    val p = AppTheme.colors
    val groups = listOf(
        "surfaces" to listOf(p.bg, p.surface, p.surfaceSunk, p.mushafBg, p.line, p.lineStrong),
        "text" to listOf(p.text, p.textMuted, p.textFaint, p.iconQuiet),
        "accent" to listOf(p.accent, p.accentTint, p.onAccent, p.onAccentMuted, p.accentRing, p.accentSoft),
        "reading" to listOf(p.selection, p.reflectTint, p.onReflectTint, p.noteBg, p.noteText),
        "spelling" to listOf(p.formAlt, p.formAltTint),
        "status" to listOf(p.danger, p.live, p.inverse, p.onInverse, p.onInverseMuted, p.inverseTrack, p.scrim),
        "moon and page" to listOf(MoonColors.lit, MoonColors.shadow, MushafLightColors.page),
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
        .size(Size.touchMin)
        .background(color, RoundedCornerShape(Radius.s))
        .border(Border.hairline, AppTheme.colors.line, RoundedCornerShape(Radius.s)),
)

@Composable
private fun TextSheet() {
    val t = AppTheme.text
    val ink = AppTheme.colors.text
    val ui = listOf(t.titleL, t.title, t.subhead, t.body, t.bodyS, t.label, t.meta, t.caption, t.verseNumber)
    val quran = listOf(t.quranHero, t.quranCard, t.quranAttach)
    Column(Modifier.padding(Space.s16), verticalArrangement = Arrangement.spacedBy(Space.s4)) {
        ui.forEach { BasicText("البيت ١٢٣", style = it.copy(color = ink)) }
        quran.forEach { BasicText("ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ", style = it.copy(color = ink)) }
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
            Icon(it, contentDescription = null, tint = AppTheme.colors.text, size = Size.iconL)
        }
    }
}
