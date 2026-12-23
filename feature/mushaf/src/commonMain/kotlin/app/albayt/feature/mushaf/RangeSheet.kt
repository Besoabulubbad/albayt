package app.albayt.feature.mushaf

import androidx.compose.runtime.Composable
import app.albayt.core.designsystem.component.AyahAction
import app.albayt.core.designsystem.component.AyahSheet
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.domain.Passage
import app.albayt.core.localization.AppFormatter
import app.albayt.feature.mushaf.resources.Res
import app.albayt.feature.mushaf.resources.reader_copy
import app.albayt.feature.mushaf.resources.reader_range_ref
import app.albayt.feature.mushaf.resources.reader_range_title
import app.albayt.feature.mushaf.resources.reader_range_title_across
import app.albayt.feature.mushaf.resources.reader_share
import app.albayt.feature.mushaf.resources.reader_share_ref
import app.albayt.feature.mushaf.resources.reader_sheet_title
import org.jetbrains.compose.resources.stringResource

/**
 * The sheet for ayahs chosen by long presses: «البقرة ٢–٥» (or «البقرة ٢٨٦ – آل عمران ٣» across surahs), with شارك and
 * انسخ, which carry every ayah's words from the text in order, then the reference. After the first press it names the
 * one ayah and says how to extend it.
 */
@Composable
internal fun RangeSheet(passage: Passage, format: AppFormatter, onIntent: (MushafIntent) -> Unit) {
    val from = passage.from
    val to = passage.to
    val first = passage.names.getValue(from.surah)
    val last = passage.names.getValue(to.surah)
    val title = when {
        from == to -> stringResource(Res.string.reader_sheet_title, first, format.digits(from.ayah))
        from.surah == to.surah ->
            stringResource(Res.string.reader_range_title, first, format.digits(from.ayah), format.digits(to.ayah))
        else -> stringResource(
            Res.string.reader_range_title_across,
            first,
            format.digits(from.ayah),
            last,
            format.digits(to.ayah),
        )
    }
    val text = passageText(passage, format)
    AyahSheet(
        title = title,
        actions = listOf(
            AyahAction(AppIcon.Share, stringResource(Res.string.reader_share), { onIntent(MushafIntent.Share(text)) }),
            AyahAction(AppIcon.Copy, stringResource(Res.string.reader_copy), { onIntent(MushafIntent.Copy(text)) }),
        ),
        ask = null,
    )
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
