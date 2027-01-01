package app.albayt.feature.shelf

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.albayt.core.designsystem.component.ResultRow
import app.albayt.core.designsystem.component.ResultVerse
import app.albayt.core.designsystem.component.RowNote
import app.albayt.core.designsystem.component.TextLink
import app.albayt.core.designsystem.component.VerseList
import app.albayt.core.domain.FoundAyah
import app.albayt.core.localization.AppFormatter
import app.albayt.core.model.PageFont
import app.albayt.core.model.TextForm
import app.albayt.feature.shelf.resources.Res
import app.albayt.feature.shelf.resources.shelf_page
import app.albayt.feature.shelf.resources.shelf_surah_number
import org.jetbrains.compose.resources.stringResource

/**
 * An ayah as the shelf's pages show one (ADR 0050): the whole verse in the form the person chose, then where it is,
 * «السورة ٢ ، البقرة ٤٥ ، الصفحة ٧», drawn as a result of the search is drawn, with nothing lit. A screen reader
 * hears where it is and then the verse's own words with their marks, whichever form is drawn.
 *
 * - On a collection's page a press opens the Mushaf at the ayah ([onClick]), the ⋮ at the end of its line opens its
 *   [menu], and the first line of the person's note on it stands under it ([note]).
 * - Over the field a note is written in it only shows the verse: it has none of the three.
 * - Among the ayahs a finding may rest on it says whether it is [chosen], and on the finding's own page a press on a
 *   word of it means that word ([onWord]).
 */
@Composable
internal fun ListVerse(
    found: FoundAyah,
    look: VerseLook,
    format: AppFormatter,
    onClick: (() -> Unit)?,
    menu: TextLink? = null,
    note: RowNote? = null,
    chosen: Boolean? = null,
    onWord: ((Int) -> Unit)? = null,
) {
    val ayah = found.ayah
    val verse = when (look.form) {
        TextForm.Bare -> ResultVerse.Text(found.bare.words, found.bare.lit)
        TextForm.Marked -> ResultVerse.Text(found.marked.words, found.marked.lit)
        TextForm.Printed -> {
            val font = look.pageFonts[ayah.page] ?: PageFont.Fallback
            ResultVerse.Printed(ayah.words, found.highlighted, ayah.page, font)
        }
    }
    ResultRow(
        verse = verse,
        place = format.parts(
            stringResource(Res.string.shelf_surah_number, format.digits(ayah.key.surah)),
            format.reference(found.surahName, ayah.key.ayah),
            stringResource(Res.string.shelf_page, format.digits(ayah.page)),
        ),
        spoken = remember(found) { found.marked.words.joinToString(" ") },
        onClick = onClick,
        fonts = look.families,
        menu = menu,
        list = VerseList.Collection,
        note = note,
        chosen = chosen,
        onWord = onWord,
    )
}
