package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import app.albayt.core.designsystem.component.CollectionCardLine
import app.albayt.core.designsystem.component.CollectionCardWords
import app.albayt.core.designsystem.component.MenuItem
import app.albayt.core.designsystem.component.MenuSheet
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.ShelfBlocks
import app.albayt.core.designsystem.component.VerseRowBlocks
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.testing.SnapshotCase

/**
 * The shelf's own pieces (the board's Q1c): the heading with «جديدة» and its plus, the grid of collections with an
 * even and an odd number of cards and a name long enough to wrap, a menu of words alone, and the grey blocks of the
 * shelf and of a list of verses. Sample copy only. Light and dark at 100, 130 and 200 %, also at 320 dp.
 */
internal val shelfSnapshots = listOf(
    SnapshotCase("shelfCards", fullMatrix = true) { ShelfCardsSheet() },
    SnapshotCase("shelfBlocks") { ShelfBlocks() },
    SnapshotCase("verseRowBlocks") { VerseRowBlocks() },
    SnapshotCase("menuOfWords", fullMatrix = true) {
        val items = listOf("أعد التسمية", "احذف الدراسة").map { MenuItem(null, it, onClick = noop) }
        MenuSheet(visible = true, items = items, onDismiss = noop, reducedMotion = true)
    },
)

private val noop: () -> Unit = {}

@Composable
private fun ShelfCardsSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
    SectionHeader("دراساتي", link = "جديدة", onLink = noop, linkIcon = AppIcon.Add)
    CollectionCardLine(
        CollectionCardWords("آيات الصبر", "كلمتان ، ١٢ آية", "اليوم", noop),
        CollectionCardWords("الدعاء في القرآن", "٨ آيات", "الجمعة", noop),
    )
    CollectionCardLine(
        CollectionCardWords("آيات الشكر والحمد والثناء على الله في السور المكية", "آية واحدة", "٣ أكتوبر", noop),
        second = null,
    )
}
