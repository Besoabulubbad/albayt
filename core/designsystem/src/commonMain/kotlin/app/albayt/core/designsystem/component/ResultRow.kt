package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.toSize
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.loadedPageFontFamily
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.VerseSizes
import app.albayt.core.model.PageFont
import app.albayt.core.model.QuranWord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A verse as a result of the search shows it, in the form the person chose in الإعدادات (ADR 0050). Every form
 * is the whole verse, from the verse data, with the words the search matched lit.
 */
sealed interface ResultVerse {

    /**
     * Ordinary text: the verse's [words] in order, those at [lit] (0-based) marked. The words are given as they are
     * to be read, with their vowel marks or without.
     */
    data class Text(val words: List<String>, val lit: Set<Int>) : ResultVerse

    /**
     * The printed shape (the board's Q6r): each of the ayah's Mushaf [words] as its page prints it, the last being
     * the ayah's end mark; those at [lit] (0-based) marked. [font] is the font of the page the ayah is printed on,
     * [page]; while that font is not on the device, Digital Khatt draws the same words from their letters.
     */
    data class Printed(val words: List<QuranWord>, val lit: Set<Int>, val page: Int, val font: PageFont) : ResultVerse
}

/**
 * The list of verses a [ResultRow] stands in. It sets the size of the printed shape, which the design gives for
 * each (design answers, "Sizes": the table of verse sizes): a result of the search at 0.75 of the page's letter
 * (`verseSize.searchResult`), an ayah of a collection at 0.85 (`verseSize.collection`, the board's Q9r). The two
 * text forms are the app's own text and are the same size in every list.
 */
enum class VerseList(internal val share: Float) {
    Search(VerseSizes.searchResult),
    Collection(VerseSizes.collection),
}

/**
 * A result of the search (the board's `.sr` in Q6; owner, 24 December 2026): a flat row from one side of the screen
 * to the other, with `lineSoft` under it and no card. The whole [verse], however long, then one short line in `meta`
 * that says where it is ([place]: «السورة ٢ ، البقرة ١٥٣ ، الصفحة ٢٣»). 16 from the sides, 6 above and 8 under.
 *
 * A match is lit as the design lights it: in the light theme a band of `searchHighlight` behind the whole word, in
 * the dark theme the word itself in `accentInk`.
 *
 * A screen reader is given the row as one block: [place], then [spoken], which is the verse's own words with their
 * marks whatever is drawn, and never a page font's codes.
 *
 * It is also a verse of any other list of verses, with nothing lit (ADR 0050: one form for them all); [list] says
 * which, for the size of the printed shape. Such a row may have a [menu]: ⋮ at the end of the line that says where
 * the verse is, in `textMuted`, 36 of the line's room inside its own whole 48 target. It is a button of its own,
 * heard as the menu's label, and a tap on it does not open the verse.
 *
 * Where the ayah has a note of the person's own, the row may show its first line ([note]) under the line that says
 * where the verse is ([RowNote]). And a row that only shows its verse, over the field a note is written in, has no
 * [onClick]: it is then no button, and is read as the verse it is.
 *
 * Where a word of it may be chosen, the printed shape gives [onWord] the place of the one that is pressed. Where the
 * verse itself is chosen among others, [chosen] says whether it is, with a still check at the end of its line.
 */
@Composable
fun ResultRow(
    verse: ResultVerse,
    place: String,
    spoken: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    fonts: PageFontFamilies? = null,
    menu: TextLink? = null,
    list: VerseList = VerseList.Search,
    note: RowNote? = null,
    chosen: Boolean? = null,
    onWord: ((Int) -> Unit)? = null,
) {
    val colors = AppTheme.colors
    val said = spokenVerse(listOf(place), listOf(spoken))
    val press = if (onClick != null) {
        Modifier.tappable(RectangleShape, Role.Button, onClick, ringInside = true)
    } else {
        Modifier
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(press)
            .lineUnder(colors.lineSoft)
            .semantics(mergeDescendants = true) {
                contentDescription = said
                if (chosen != null) selected = chosen
            }
            .padding(start = Space.screenGutter, end = Space.screenGutter, top = Space.s6, bottom = Space.s8),
    ) {
        when (verse) {
            is ResultVerse.Text -> VerseAsText(verse)
            is ResultVerse.Printed -> PrintedVerse(
                words = verse.words,
                lit = verse.lit,
                page = verse.page,
                family = (verse.font as? PageFont.Exact)?.let { fonts?.family(it) },
                share = list.share,
                onWord = onWord,
            )
        }
        PlaceLine(place, menu, chosen)
        if (note != null) NoteLine(note)
    }
}

/** Where the verse is, and at the line's end what the row ends with: its ⋮, or the check of one that is chosen. */
@Composable
private fun PlaceLine(place: String, menu: TextLink?, chosen: Boolean?) {
    val colors = AppTheme.colors
    val where = AppTheme.text.meta.copy(color = colors.textMuted)
    if (menu == null && chosen == null) {
        BasicText(place, style = where, modifier = Modifier.padding(top = Space.s2))
        return
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        BasicText(place, style = where, modifier = Modifier.weight(1f).padding(top = Space.s2))
        if (menu != null) {
            IconButton(
                icon = AppIcon.Menu,
                label = menu.label,
                onClick = menu.onClick,
                modifier = Modifier.takingRoom(BoardMeasure.rowButton),
                tint = colors.textMuted,
                size = Size.iconMedium,
            )
        } else {
            // The room is kept, so that choosing a verse moves nothing.
            Box(Modifier.size(Size.icon)) {
                if (chosen == true) {
                    Icon(AppIcon.Done, contentDescription = null, tint = colors.text, size = Size.icon)
                }
            }
        }
    }
}

/**
 * The first [line] of the person's note on a row's ayah, and what a press on it does. A screen reader hears
 * [spoken], which says that it is a note before its words.
 */
data class RowNote(val line: String, val spoken: String, val onClick: () -> Unit)

/**
 * A note's first line under a verse's row: the note's icon at the size of an icon in a line of meta, in `textMuted`,
 * and the line in `meta`, in `text`, on one line, cut with «…» where the row is too narrow for it. The line is a
 * button of its own, a whole 48 high, and a press on it does not open the verse.
 */
@Composable
private fun NoteLine(note: RowNote) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Size.tapTarget)
            .tappable(RoundedCornerShape(Radius.inner), Role.Button, note.onClick, ringInside = true)
            .clearAndSetSemantics { contentDescription = note.spoken },
        horizontalArrangement = Arrangement.spacedBy(Space.s6),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(AppIcon.Note, contentDescription = null, tint = colors.textMuted, size = Size.iconMini)
        BasicText(
            note.line,
            style = AppTheme.text.meta.copy(color = colors.text),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * The verse as ordinary text, in the app's own text font at the size of `body`: the letters people read every day,
 * which is what makes a list of results quick to read (owner, 24 December 2026; ADR 0050). It wraps as text wraps,
 * follows the person's text size as the app's words do, and is never cut. A phrase that matched is one band.
 */
@Composable
private fun VerseAsText(verse: ResultVerse.Text) {
    val colors = AppTheme.colors
    // In the dark theme the band is transparent and the matched words carry the accent instead.
    val banded = colors.searchHighlight.alpha > 0f
    val style = AppTheme.text.body.copy(color = colors.text)
    val text = remember(verse, banded, colors) {
        val ayah = VerseAyah(verse.words, marker = null, verse.lit)
        verseText(listOf(ayah), matched = if (banded) colors.text else colors.accentInk, space = TEXT_SPACE)
    }
    val probe = LocalVerseProbe.current
    val tell = remember(probe) { probe?.let { TextProbe(it) } }
    QuranText(
        text = text.text,
        style = style,
        // The row says the verse, with its marks, whatever is drawn: the text here says nothing of its own.
        modifier = Modifier.clearAndSetSemantics { }
            .then(if (tell != null) Modifier.onGloballyPositioned { tell.placed(it) } else Modifier),
        bands = if (banded) text.matches else emptyList(),
        band = colors.searchHighlight,
        bandBottom = RESULT_BAND_BOTTOM,
        onLayout = tell?.let { told -> { layout -> told.laidOut(verse, text.matches, style.fontFamily, layout) } },
    )
}

/** Between two words of ordinary text: the text font's own space. */
private const val TEXT_SPACE = " "

/** A result's band reaches to 84% of its line (the board's `.sr .hl`). */
private const val RESULT_BAND_BOTTOM = 0.84f

/**
 * The page fonts the verses of a list are drawn with. Each is read once, off the main thread where it is known
 * before its row is drawn, and held while the list is on screen: a row that comes back into sight draws with it
 * again, whether or not the font's file is still kept.
 */
@Stable
class PageFontFamilies internal constructor() {

    /** A page's font as read, or null where it could not be. Fonts are told apart as the objects they are. */
    private val read = HashMap<PageFont.Exact, FontFamily?>()

    internal fun family(font: PageFont.Exact): FontFamily? {
        if (font !in read) read[font] = loadedPageFontFamily(font)
        return read[font]
    }

    internal fun notRead(fonts: Collection<PageFont>): List<PageFont.Exact> =
        fonts.filterIsInstance<PageFont.Exact>().filter { it !in read }

    internal fun take(families: Map<PageFont.Exact, FontFamily?>) {
        families.forEach { (font, family) -> if (font !in read) read[font] = family }
    }
}

/**
 * The families for [fonts], the page fonts of the verses a list holds. The fonts of rows not drawn yet are read
 * ahead, off the main thread; a row drawn before that reads its own.
 */
@Composable
fun rememberPageFontFamilies(fonts: Collection<PageFont>): PageFontFamilies {
    val families = remember { PageFontFamilies() }
    LaunchedEffect(fonts) {
        val wanted = families.notRead(fonts)
        if (wanted.isNotEmpty()) {
            families.take(withContext(Dispatchers.Default) { wanted.associateWith(::loadedPageFontFamily) })
        }
    }
    return families
}

/**
 * What a test reads a drawn result's verse from (docs/testing/search.md, "Drawing"): a verse tells it of every word
 * it drew, as it drew it. The app sets no probe, and a verse with none is laid out and drawn exactly as one with a
 * probe. A screen reader is given nothing of it.
 */
fun interface VerseProbe {
    fun drawn(verse: DrawnVerse)
}

/**
 * A verse as it was laid out: its [words] in order, the room it has on screen ([room], in the root's coordinates),
 * and whether any of it was [cut].
 */
class DrawnVerse(val words: List<DrawnWord>, val room: Rect, val cut: Boolean)

/**
 * A word as it was drawn: what its font was given ([drawn]: the word's letters, or its code in a page's font), the
 * [font], whether it was drawn as a match ([lit]), and where it is ([box], in the root's coordinates).
 */
class DrawnWord(val drawn: String, val font: FontFamily?, val lit: Boolean, val box: Rect)

/** The probe of the test that is laying results out; null in the app. */
val LocalVerseProbe = staticCompositionLocalOf<VerseProbe?> { null }

/** The whole room a verse has, in the root's coordinates: also the part of it that a list has scrolled out of sight. */
internal fun LayoutCoordinates.roomInRoot(): Rect = Rect(positionInRoot(), size.toSize())

/** Tells [probe] of a verse drawn as text, once it is both laid out and placed. */
private class TextProbe(private val probe: VerseProbe) {
    private var laid: (LayoutCoordinates) -> DrawnVerse = { DrawnVerse(emptyList(), it.roomInRoot(), cut = false) }
    private var at: LayoutCoordinates? = null

    fun laidOut(verse: ResultVerse.Text, matches: List<IntRange>, font: FontFamily?, layout: TextLayoutResult) {
        laid = { place ->
            val origin = place.roomInRoot().topLeft
            var start = 0
            val words = verse.words.map { word ->
                val range = start until start + word.length
                start += word.length + TEXT_SPACE.length
                // Lit is read from what the text was given to draw, not from what it was asked to light.
                val lit = matches.any { range.first >= it.first && range.last <= it.last }
                val box = layout.getPathForRange(range.first, range.last + 1).getBounds().translate(origin)
                DrawnWord(word, font, lit, box)
            }
            DrawnVerse(words, place.roomInRoot(), cut = layout.hasVisualOverflow)
        }
        at?.takeIf { it.isAttached }?.let { probe.drawn(laid(it)) }
    }

    fun placed(place: LayoutCoordinates) {
        at = place
        probe.drawn(laid(place))
    }
}
