package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.NoteField
import app.albayt.core.designsystem.component.ResultRow
import app.albayt.core.designsystem.component.ResultVerse
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowNote
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SheetSurface
import app.albayt.core.designsystem.component.TextLink
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.testing.SnapshotCase

/**
 * A note's own pieces: the field of several lines (the board's A5), empty, with words, and at its limit with its
 * line and its count; the row «ملاحظة» of «المزيد» (Q3b) before a note is written and with a note's first line, cut
 * to one line; a note's row on the shelf; and a verse's row with the first line of its note under it, and one that
 * only shows its verse. Sample copy only. Light and dark at 100, 130 and 200 %, also at 320 dp.
 */
internal val noteSnapshots = listOf(
    SnapshotCase("noteField", fullMatrix = true) { NoteFieldSheet() },
    SnapshotCase("noteRows", fullMatrix = true) { NoteRowsSheet() },
    // The owner's page (O7, O8): a row with a button at each end, and the lower field of one line.
    SnapshotCase("rowsWithTwoButtons", fullMatrix = true) { TwoButtonRowsSheet() },
    SnapshotCase("lineField", fullMatrix = true) { LineFieldSheet() },
)

private val noop: () -> Unit = {}
private const val LONG = "هذه الآية أعود إليها كلما ضاق صدري ، وأكتب هنا ما فهمته منها وما أريد أن أتذكره في كل مرة"

@Composable
private fun NoteFieldSheet() = Column(
    Modifier.padding(Space.screenGutter),
    verticalArrangement = Arrangement.spacedBy(Space.s16),
) {
    NoteField("", {}, placeholder = "اكتب ملاحظة على هذه الآية")
    NoteField("$LONG.\n\nوسطر بعد سطر فارغ.", {}, placeholder = "اكتب ملاحظة على هذه الآية")
    NoteField(
        "$LONG ، $LONG.",
        {},
        placeholder = "اكتب ملاحظة على هذه الآية",
        note = "حتى ٢٠٠٠ حرفًا.",
        refusing = true,
        count = "٢٠٠٠ / ٢٠٠٠",
    )
    NoteField("قاربت الحد.", {}, placeholder = "اكتب ملاحظة على هذه الآية", count = "١٨٥٠ / ٢٠٠٠")
}

@Composable
private fun TwoButtonRowsSheet() = RowList(Modifier.padding(vertical = Space.s16)) {
    val order = RowTrailing.Action(AppIcon.Order, "غيّر المكان", noop)
    val edit = RowTrailing.Action(AppIcon.Edit, "عدّل", noop)
    ListRow("شرح كلمات", subtitle = "معنى كلمة في الآية", start = order, trailing = edit)
    Divider()
    ListRow("آيات متصلة", start = order, trailing = edit)
    Divider()
    ListRow(LONG, subtitle = LONG, start = order, trailing = edit)
}

@Composable
private fun LineFieldSheet() = Column(
    Modifier.padding(Space.screenGutter),
    verticalArrangement = Arrangement.spacedBy(Space.s16),
) {
    NoteField("", {}, placeholder = "سطر واحد يراه الجميع", note = "حتى ٨٠ حرفًا.", count = "٠ / ٨٠", oneLine = true)
    NoteField(LONG, {}, placeholder = "سطر واحد يراه الجميع", note = "حتى ٨٠ حرفًا.", count = "٨٠ / ٨٠", oneLine = true)
}

@Composable
private fun NoteRowsSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s16)) {
    SheetSurface {
        RowList(inSheet = true) {
            ListRow(
                "ملاحظة",
                subtitle = "اكتب ملاحظة على هذه الآية",
                icon = AppIcon.Note,
                trailing = RowTrailing.Chevron,
                onClick = noop,
            )
            Divider()
            ListRow(
                "ملاحظة",
                subtitle = LONG,
                icon = AppIcon.Note,
                trailing = RowTrailing.Chevron,
                subtitleOnOneLine = true,
                onClick = noop,
            )
        }
    }
    RowList {
        ListRow(
            "الفاتحة ٢",
            subtitle = LONG,
            icon = AppIcon.Note,
            trailing = RowTrailing.Chevron,
            note = "اليوم",
            subtitleOnOneLine = true,
            onClick = noop,
        )
        Divider()
        ListRow(
            "الملك ١ إلى ٥",
            subtitle = "ملاحظة قصيرة",
            icon = AppIcon.Note,
            trailing = RowTrailing.Chevron,
            note = "الجمعة",
            subtitleOnOneLine = true,
            onClick = noop,
        )
    }
    Column {
        ResultRow(
            verse = ResultVerse.Text(fatiha2, emptySet()),
            place = "السورة ١ ، الفاتحة ٢ ، الصفحة ١",
            spoken = fatiha2.joinToString(" "),
            onClick = noop,
            menu = TextLink("خيارات الفاتحة ٢", noop),
            note = RowNote(LONG, "ملاحظة ، $LONG", noop),
        )
        // Over the field a note is written in: the verse alone, and no button.
        ResultRow(
            verse = ResultVerse.Text(fatiha2, emptySet()),
            place = "السورة ١ ، الفاتحة ٢ ، الصفحة ١",
            spoken = fatiha2.joinToString(" "),
            onClick = null,
        )
    }
}
