package app.albayt.feature.mushaf

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.Passage
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.written
import app.albayt.feature.mushaf.resources.Res
import app.albayt.feature.mushaf.resources.reader_more_run
import app.albayt.feature.mushaf.resources.reader_note
import app.albayt.feature.mushaf.resources.reader_note_write
import app.albayt.feature.mushaf.resources.reader_note_write_run
import app.albayt.feature.mushaf.resources.reader_range_ref
import app.albayt.feature.mushaf.resources.reader_range_title_across
import app.albayt.feature.mushaf.resources.reader_share_ref
import org.jetbrains.compose.resources.stringResource

/**
 * «المزيد» (design v10 Q3b): a sheet titled with the selection's place, «البقرة ١٥٢», or «الملك ١ إلى ٥» for ayahs
 * that follow each other, over one list. Its row is «ملاحظة», which opens the page the note of that place is
 * written on: under its name «اكتب ملاحظة على هذه الآية» while the place has no note, and the note's first line,
 * kept to one line, once it has.
 *
 * The board's second row, «ادرس», is not drawn: its place («دراسة») does not exist yet. What the sheet held before
 * (علامة، شارك، انسخ) is on the ayah bar, and a surah's recitation is asked for in «التنزيلات».
 */
@Composable
internal fun MoreSheet(note: SelectionNote, format: AppFormatter, onIntent: (MushafIntent) -> Unit) {
    val place = note.place
    val title = if (place.single) {
        format.reference(note.surahName, place.fromAyah)
    } else {
        stringResource(
            Res.string.reader_more_run,
            format.surah(note.surahName),
            format.digits(place.fromAyah),
            format.digits(place.toAyah),
        )
    }
    // The board keeps 8 between the head and the list, where a sheet's parts are 12 apart.
    Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        SheetHead(title)
        RowList(inSheet = true) {
            ListRow(
                title = stringResource(Res.string.reader_note),
                subtitle = note.firstLine?.let(format::written) ?: stringResource(
                    if (place.single) Res.string.reader_note_write else Res.string.reader_note_write_run,
                ),
                icon = AppIcon.Note,
                trailing = RowTrailing.Chevron,
                // The person's own words are kept to one line; the app's own sentence wraps like any other.
                subtitleOnOneLine = note.firstLine != null,
                onClick = { onIntent(MushafIntent.OpenNote) },
            )
        }
    }
}

/** The selected ayahs' words from the text, in order, then their reference: what share and copy carry. */
@Composable
internal fun passageText(passage: Passage, format: AppFormatter): String {
    val from = passage.from
    val to = passage.to
    val first = passage.names.getValue(from.surah)
    val reference = when {
        from == to -> stringResource(Res.string.reader_share_ref, first, format.digits(from.ayah))
        from.surah == to.surah ->
            stringResource(Res.string.reader_range_ref, first, format.digits(from.ayah), format.digits(to.ayah))
        else -> stringResource(
            Res.string.reader_range_title_across,
            first,
            format.digits(from.ayah),
            passage.names.getValue(to.surah),
            format.digits(to.ayah),
        )
    }
    return passage.ayahs.joinToString(" ") { ayah -> ayah.words.joinToString(" ") { it.text } } + "\n" + reference
}
