package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import app.albayt.core.designsystem.component.AyahAction
import app.albayt.core.designsystem.component.AyahSheet
import app.albayt.core.designsystem.component.SheetSurface
import app.albayt.core.designsystem.component.SurahBand
import app.albayt.core.designsystem.component.VerseAyah
import app.albayt.core.designsystem.component.VerseCard
import app.albayt.core.designsystem.component.VersePlay
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.testing.SnapshotCase

/**
 * The verse components. The sample is the whole of al-Fatiha 2, as the app shows a verse: never cut.
 * Screens take the words from the bundled text (core:quran); here they are a fixed sample for the screenshots.
 */
internal val verseSnapshots = listOf(
    SnapshotCase("verseCards", fullMatrix = true) { VerseCardsSheet() },
    SnapshotCase("ayahSheet", fullMatrix = true) { AyahSheetSample() },
    SnapshotCase("verseInLtr") { VerseInLtrSheet() },
)

/**
 * A verse inside a left-to-right (English) screen: the interface follows the language, the Quran text stays right to
 * left and starts on the right (ADR 0014). The sample ref is the Arabic one; English copy comes with English.
 */
@Composable
private fun VerseInLtrSheet() = CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Column(Modifier.padding(Space.screenGutter), verticalArrangement = Arrangement.spacedBy(Space.s16)) {
        VerseCard(ref = "الفاتحة ٢", words = fatiha2, highlighted = setOf(2, 3), marker = "۝٢")
        SurahBand("الفاتحة", "مكية ، ٧ آيات", basmala = fatiha2)
    }
}

internal val fatiha2 = listOf("ٱلْحَمْدُ", "لِلَّهِ", "رَبِّ", "ٱلْعَٰلَمِينَ")
private val noop: () -> Unit = {}

@Composable
private fun VerseCardsSheet() = Column(
    Modifier.padding(Space.screenGutter),
    verticalArrangement = Arrangement.spacedBy(Space.s12),
) {
    VerseCard(
        ref = "الفاتحة ٢",
        words = fatiha2,
        highlighted = setOf(2, 3),
        marker = "۝٢",
        play = VersePlay("استمع", noop),
        onClick = noop,
    )
    VerseCard(ref = null, words = fatiha2, highlighted = setOf(0), marker = "۝٢", details = "الفاتحة ، الصفحة ١")
    // A passage: every ayah whole, each closed by its own mark; a matched phrase is one band.
    VerseCard(
        ref = "الفاتحة ٢",
        ayahs = listOf(VerseAyah(fatiha2, "۝٢", highlighted = setOf(0, 1)), VerseAyah(fatiha2, "۝٢")),
    )
}

@Composable
private fun AyahSheetSample() = SheetSurface {
    AyahSheet(
        title = "الفاتحة ، الآية ٢",
        doors = "في بابين: الحمد ، الربوبية",
        actions = listOf(
            AyahAction(AppIcon.Play, "استمع", noop, primary = true),
            AyahAction(AppIcon.PlayFromHere, "من هنا", noop),
            AyahAction(AppIcon.Save, "احفظ", noop),
            AyahAction(AppIcon.Share, "شارك", noop),
            AyahAction(AppIcon.Copy, "انسخ", noop),
        ),
        ask = AyahAction(AppIcon.Ask, "اسأل عنها في المجتمع", noop),
    )
}
