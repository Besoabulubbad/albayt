package app.albayt.feature.mushaf

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import app.albayt.core.designsystem.component.Divider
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
import app.albayt.feature.mushaf.resources.reader_study
import app.albayt.feature.mushaf.resources.reader_study_what
import org.jetbrains.compose.resources.stringResource

/**
 * «المزيد» (design v10 Q3b): a sheet titled with the selection's place, «البقرة ١٥٢», or «الملك ١ إلى ٥» for ayahs
 * that follow each other, over one list. Its first row is «ملاحظة», which opens the page the note of that place is
 * written on: under its name «اكتب ملاحظة على هذه الآية» while the place has no note, and the note's first line,
 * kept to one line, once it has.
 *
 * The second row, «ادرس», opens the study of the ayah ([study]: whether this build has it, ADR 0069). A study is of
 * one ayah, so over several the row is not drawn. Its line says «كلماتها وجذورها»: the board's «كلماتها والآيات
 * المتشابهة» comes with the similar ayahs. What the sheet held before (علامة، شارك، انسخ) is on the ayah bar, and a
 * surah's recitation is asked for in «التنزيلات».
 */
@Composable
internal fun MoreSheet(
    note: SelectionNote,
    study: Boolean,
    format: AppFormatter,
    onIntent: (MushafIntent) -> Unit,
) {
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
            if (study && place.single) {
                Divider()
                ListRow(
                    title = stringResource(Res.string.reader_study),
                    subtitle = stringResource(Res.string.reader_study_what),
                    icon = AppIcon.Study,
                    trailing = RowTrailing.Chevron,
                    onClick = { onIntent(MushafIntent.Study) },
                )
            }
        }
    }
}

/** The selected ayahs and their reference, each in its brackets: what share and copy carry ([quoted]). */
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
    return quoted(passage, reference)
}

/**
 * The ayahs' words from the text, in order, between the brackets that hold a verse in print, and under them
 * [reference] in square ones (copy-and-accessibility.md §1). The mark with an ayah's number stays where it parts one
 * ayah from the next; after a single ayah it would only say again what the reference says.
 */
internal fun quoted(passage: Passage, reference: String): String {
    val alone = passage.ayahs.size == 1
    val words = passage.ayahs.flatMap { it.words }.filterNot { alone && it.isAyahEnd }.joinToString(" ") { it.text }
    return "$VERSE_OPENS $words $VERSE_CLOSES\n[$reference]"
}

/** «﴿» and «﴾» by their codes: Unicode does not turn them with the text, so the opening one is the "right" one. */
private const val VERSE_OPENS = '\uFD3F'
private const val VERSE_CLOSES = '\uFD3E'
