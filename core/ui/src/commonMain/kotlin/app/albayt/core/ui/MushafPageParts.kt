package app.albayt.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import app.albayt.core.designsystem.component.AwaitedPage
import app.albayt.core.designsystem.component.BandMark
import app.albayt.core.designsystem.component.PageBar
import app.albayt.core.designsystem.component.PageHeadLine
import app.albayt.core.designsystem.component.PrintedAyah
import app.albayt.core.designsystem.component.PrintedLine
import app.albayt.core.designsystem.component.PrintedPage
import app.albayt.core.designsystem.component.ScrolledPage
import app.albayt.core.designsystem.printed
import app.albayt.core.designsystem.printedLineWidth
import app.albayt.core.designsystem.rememberPageLetters
import app.albayt.core.designsystem.rememberSurahNameFontFamily
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.AppLanguage
import app.albayt.core.model.AyahKey
import app.albayt.core.model.MushafLine
import app.albayt.core.model.MushafPage
import app.albayt.core.model.PageFont
import app.albayt.core.model.QuranMarks
import app.albayt.core.model.QuranWord
import app.albayt.core.model.ReaderPage
import app.albayt.core.model.Surah
import app.albayt.core.model.SurahNameFont
import app.albayt.core.ui.resources.Res
import app.albayt.core.ui.resources.mushaf_ayah_said
import app.albayt.core.ui.resources.mushaf_ayahs_few
import app.albayt.core.ui.resources.mushaf_ayahs_many
import app.albayt.core.ui.resources.mushaf_ayahs_one
import app.albayt.core.ui.resources.mushaf_ayahs_other
import app.albayt.core.ui.resources.mushaf_ayahs_two
import app.albayt.core.ui.resources.mushaf_ayahs_zero
import app.albayt.core.ui.resources.mushaf_band_ayahs
import app.albayt.core.ui.resources.mushaf_band_order
import app.albayt.core.ui.resources.mushaf_hizb
import app.albayt.core.ui.resources.mushaf_juz
import app.albayt.core.ui.resources.mushaf_order
import app.albayt.core.ui.resources.mushaf_page
import app.albayt.core.ui.resources.mushaf_page_of
import app.albayt.core.ui.resources.mushaf_quarter_starts
import app.albayt.core.ui.resources.mushaf_recited_now
import app.albayt.core.ui.resources.mushaf_sajda_place
import app.albayt.core.ui.resources.mushaf_surah
import org.jetbrains.compose.resources.stringResource

// A page of the Mushaf as every screen that shows one draws it: the reader, and a live as its reciter holds it. What a
// page is drawn with, what its lines are made of and what it says are here once, so that one of them can never draw a
// page the other would not.

/**
 * The fonts a page is drawn with, as each is known now: the page's own, and page 1's, which draws a surah's basmala.
 * Either is null until it has been told ([PageFont.Fallback] is an answer: the font is not on this phone). [names] is
 * the calligraphy of the surahs' bands, whose names are drawn as text without it.
 */
class PageFonts(val own: PageFont?, val basmala: PageFont?, val names: SurahNameFont?)

/**
 * What stands lit on a page: the ayah that is recited or arrived at, those that are selected, and the one a live's
 * listeners are shown; and the one word a moderator nudged its reciter at, which has the wavy line.
 */
class PageLights(
    val recited: AyahKey? = null,
    val shown: AyahKey? = null,
    val selected: (AyahKey) -> Boolean = { false },
    /**
     * The ayah a screen reader is told is being recited («تُتلى الآن»): the lit one, unless the caller lights an
     * ayah that is not heard (the verse a jump landed on).
     */
    val heard: AyahKey? = recited,
    val nudged: NudgedWord? = null,
)

/** A word of an ayah by its place in it, from the first: where a moderator nudged the one who recites (S3c). */
data class NudgedWord(val ayah: AyahKey, val position: Int)

/** What a finger does on a page's words, and where the selected ones stand (null when none is on this page). */
class PageTouch(
    val onTap: (line: Int, word: Int) -> Unit,
    val onLongPress: ((line: Int, word: Int) -> Unit)? = null,
    val onSelectionBounds: (Rect?) -> Unit = {},
)

/**
 * [page] of the printed Mushaf, in its own letters.
 *
 * **It is drawn once, in the letters it will keep.** While it is not known which font its words, or its basmala, are
 * drawn with, none is: the paper waits, with what stands around the page of [scrolled] in its place. So no page is laid
 * out in one font and again in another, and none of its codes is ever drawn by a font that is not its own
 * ([rememberPageLetters]).
 */
@Composable
fun MushafPageLines(
    page: ReaderPage,
    fonts: PageFonts,
    lights: PageLights,
    touch: PageTouch,
    format: AppFormatter,
    modifier: Modifier = Modifier,
    scrolled: ScrolledPage? = null,
) {
    val own = rememberPageLetters(fonts.own)
    val basmala = rememberPageLetters(fonts.basmala)
    val opensASurah = remember(page) { page.page.lines.any { it is MushafLine.Basmala } }
    val names = rememberSurahNameFontFamily(fonts.names)
    val framed = page.page.number <= MushafPage.FRAMED
    if (own == null || opensASurah && basmala == null) {
        if (scrolled != null) AwaitedPage(scrolled, modifier, framed)
        return
    }
    PrintedPage(
        lines = lines(page, lights, own.font, basmala?.font ?: PageFont.Fallback, format),
        modifier = modifier,
        framed = framed,
        scrolled = scrolled,
        pageFont = own.family,
        printedLineWidth = own.font.printedLineWidth(),
        surahNames = names,
        basmalaFont = basmala?.takeIf { it.font is PageFont.Exact }?.family,
        onWordTap = touch.onTap,
        onWordLongPress = touch.onLongPress,
        onSelectionBounds = touch.onSelectionBounds,
    )
}

/**
 * The line over a page: «سورة البقرة» for the surah open at its top, and «الجزء ٢ ، الحزب ٣». It keeps its room while
 * the page is not there yet, so the page's lines do not move when it comes. [margin] is the page's own side margin,
 * where the line does not stand inside it already.
 */
@Composable
fun MushafPageHead(page: ReaderPage?, margin: Dp? = null) = OnThePaper { print ->
    PageHeadLine(
        surah = page?.let { stringResource(Res.string.mushaf_surah, it.surah.name) }.orEmpty(),
        place = page?.let {
            print.parts(
                stringResource(Res.string.mushaf_juz, print.digits(it.juz)),
                stringResource(Res.string.mushaf_hizb, print.digits(it.hizb)),
            )
        }.orEmpty(),
        margin = margin,
    )
}

/** «الصفحة ٢٣» and «من ٦٠٤», at the two ends of the page bar; [margin] as for [MushafPageHead]. */
@Composable
fun MushafPageNumber(page: Int, margin: Dp? = null) = OnThePaper { print ->
    PageBar(
        page = stringResource(Res.string.mushaf_page, print.digits(page)),
        of = stringResource(Res.string.mushaf_page_of, print.digits(MushafPage.COUNT)),
        margin = margin,
    )
}

/**
 * What a printed Mushaf has on its paper beside the text: the lines over and under a page, and a surah's band. It is
 * the page's own, in Arabic and from the right in every language of the app; its words have no English
 * (docs/guides/english-words.md).
 */
@Composable
private fun OnThePaper(content: @Composable (print: AppFormatter) -> Unit) =
    CompositionLocalProvider(LocalLayoutDirection provides Print.language.direction) { content(Print) }

private val Print = AppFormatter(AppLanguage.Arabic)

/**
 * The page's lines for the printed page: the surah bands, the basmala, and the words. Each word goes with its ayah,
 * which a screen reader is given by name and then word by word in the words' own letters.
 */
@Composable
private fun lines(
    page: ReaderPage,
    lights: PageLights,
    font: PageFont,
    basmala: PageFont,
    format: AppFormatter,
): List<PrintedLine> {
    val ayahs = spokenAyahs(page, lights.heard, format)
    return page.page.lines.map { line ->
        when (line) {
            is MushafLine.SurahTitle -> band(page.bands.getValue(line.surah), format)
            is MushafLine.Basmala -> PrintedLine.Basmala(page.basmala.map { it.printed(basmala) })
            is MushafLine.Words -> PrintedLine.Words(
                words = line.words.map { it.printed(font, ayahs.getValue(it.ayah)) },
                centered = line.centered,
                highlighted = line.which { it == lights.recited },
                selected = line.which(lights.selected),
                shown = line.which { it == lights.shown },
                nudged = line.words.indices.filterTo(HashSet()) { line.words[it].isAt(lights.nudged) },
            )
        }
    }
}

private fun QuranWord.isAt(nudged: NudgedWord?): Boolean = ayah == nudged?.ayah && position == nudged.position

/** Which of the line's words are of an ayah that [lit] names. */
private inline fun MushafLine.Words.which(lit: (AyahKey) -> Boolean): Set<Int> =
    words.indices.filterTo(HashSet()) { lit(words[it].ayah) }

/** A surah's band: its name between its order and its count of ayahs. */
@Composable
private fun band(surah: Surah, format: AppFormatter) = PrintedLine.Band(
    surah = surah.number,
    name = stringResource(Res.string.mushaf_surah, surah.name),
    details = format.parts(
        pluralString(Ayahs, surah.ayahCount, format.digits(surah.ayahCount)),
        stringResource(Res.string.mushaf_order, format.digits(surah.number)),
    ),
    start = BandMark(stringResource(Res.string.mushaf_band_order), Print.digits(surah.number)),
    end = BandMark(stringResource(Res.string.mushaf_band_ayahs), Print.digits(surah.ayahCount)),
)

/**
 * The page's ayahs as a screen reader names them, each before its own words: «البقرة ، الآية ٢٥٥», as the ayah's sheet
 * names it. An ayah's surah is the one open at the top of the page, or one whose band is on the page.
 *
 * What the page shows the eye beside the words is said with them (the design's answers, round 4, point 7):
 * - the ayah that is [recited] has «تُتلى الآن» before its name. It is heard when the reader comes to that ayah; it
 *   is not said by itself each time the recitation moves, which would talk over the recitation;
 * - an ayah the print opens with the sign of a quarter has «بداية ربع حزب» between its name and its words;
 * - an ayah the print closes with the sign of a prostration has «موضع سجدة» after its words.
 *
 * The two signs are read from the page's own words ([QuranMarks]), so each is said where the page draws it.
 */
@Composable
private fun spokenAyahs(page: ReaderPage, recited: AyahKey?, format: AppFormatter): Map<AyahKey, PrintedAyah> {
    val signs = remember(page) { PageSigns.of(page) }
    val now = stringResource(Res.string.mushaf_recited_now)
    val quarter = stringResource(Res.string.mushaf_quarter_starts)
    val sajda = stringResource(Res.string.mushaf_sajda_place)
    return signs.ayahs.associateWith { key ->
        val surah = page.bands[key.surah] ?: page.surah
        val name = stringResource(Res.string.mushaf_ayah_said, format.surah(surah.name), format.digits(key.ayah))
        PrintedAyah(
            key = key,
            name = if (key == recited) format.parts(now, name) else name,
            opens = quarter.takeIf { key in signs.quarters },
            closes = sajda.takeIf { key in signs.sajdas },
        )
    }
}

/** A page's [ayahs] in its order, and those the print opens with a quarter's sign or closes with a sajda's. */
private class PageSigns(val ayahs: List<AyahKey>, val quarters: Set<AyahKey>, val sajdas: Set<AyahKey>) {
    companion object {
        fun of(page: ReaderPage): PageSigns {
            val words = page.page.lines.filterIsInstance<MushafLine.Words>().flatMap { it.words }
            return PageSigns(
                ayahs = words.map { it.ayah }.distinct(),
                quarters = words.filter { QuranMarks.startsQuarter(it.text) }.mapTo(HashSet()) { it.ayah },
                sajdas = words.filter { QuranMarks.marksSajda(it.text) }.mapTo(HashSet()) { it.ayah },
            )
        }
    }
}

/** A count of ayahs: «آية واحدة»، «آيتان»، «٧ آيات»، «٣٠ آية». */
val Ayahs = Plural(
    zero = Res.string.mushaf_ayahs_zero,
    one = Res.string.mushaf_ayahs_one,
    two = Res.string.mushaf_ayahs_two,
    few = Res.string.mushaf_ayahs_few,
    many = Res.string.mushaf_ayahs_many,
    other = Res.string.mushaf_ayahs_other,
)
