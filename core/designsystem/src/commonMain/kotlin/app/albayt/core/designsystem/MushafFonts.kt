package app.albayt.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily
import app.albayt.core.designsystem.component.PrintedAyah
import app.albayt.core.designsystem.component.PrintedWord
import app.albayt.core.model.MushafPage
import app.albayt.core.model.PageFont
import app.albayt.core.model.QuranMarks
import app.albayt.core.model.QuranWord
import app.albayt.core.model.SurahNameFont
import app.albayt.core.model.drawnWith
import kotlinx.coroutines.CoroutineDispatcher

/**
 * This word for a printed page drawn in [font]: drawn with its code in the page's own font, or with its letters in
 * Digital Khatt, and read out as its letters whichever draws it, as part of [ayah]. The end mark of an ayah is drawn
 * and not read: the ayah's name says its number. The pause marks and the signs of a quarter and of a prostration
 * are drawn and passed over when it is read ([QuranMarks.spoken]); the ayah's name and its last words say the two
 * signs. The one place where a word of the verse data becomes what a page draws, so that a code never reaches a
 * screen reader.
 */
fun QuranWord.printed(font: PageFont, ayah: PrintedAyah? = null): PrintedWord =
    PrintedWord(drawn = drawnWith(font), spoken = text.takeUnless { isAyahEnd }?.let(QuranMarks::spoken), ayah = ayah)

/**
 * The printed line's width in ems of the page's letters, for `PrintedPage`: a full line's, or inside the frame of
 * pages 1 and 2 their widest line's. Null for Digital Khatt, which has none.
 */
fun PageFont.printedLineWidth(): Float? = when (this) {
    PageFont.Fallback -> null
    is PageFont.Exact -> if (page <= MushafPage.FRAMED) FRAMED_LINE else PRINTED_LINE
}

/**
 * QPC V1 (1405H), measured on all 604 pages (tooling/mushaf-check): the widest line is under 14.7 ems on 94 % of them,
 * so those pages share one letter size. The widest page (15.1) is drawn 3 % smaller to fit.
 */
internal const val PRINTED_LINE = 14.7f

/** The widest line of pages 1 and 2 (page 1, line 4). Their fonts are cut at three quarters, to fit in the frame. */
private const val FRAMED_LINE = 9.42f

/** The surah-name calligraphy font as a family, or null while it cannot be read here (the name is drawn as text). */
@Composable
fun rememberSurahNameFontFamily(font: SurahNameFont?): FontFamily? =
    font?.let { remember(it.file, it.bytes) { fontFamilyOf("qf-surah-names", it.file, it.bytes) } }

/** A downloaded font, read: a TTF [file] on Android, [bytes] on iOS. Null when it cannot be read. */
internal expect fun fontFamilyOf(identity: String, file: String?, bytes: ByteArray?): FontFamily?

/**
 * The page's own font as a family, read; platform-specific because Android draws files and iOS draws bytes. Null when
 * its file is no longer there. The last pages' families are kept, so that a page that comes back is not read again.
 */
internal expect fun exactPageFontFamily(font: PageFont.Exact): FontFamily?

/**
 * The page's own font, read now and held: drawing with it never goes back to its file. Null when the file is no
 * longer there (Android keeps only the latest pages' files): the caller then draws with Digital Khatt. It reads a
 * file, so it is called off the main thread where that can be ([rememberPageFontFamilies]).
 */
internal expect fun loadedPageFontFamily(font: PageFont.Exact): FontFamily?

/**
 * Where verses are laid out before they are needed (the live's wheel): a thread of their own, one after another, on
 * Android, whose text can be laid out away from the screen's thread. On the iPhone, whose text cannot, the screen's
 * own, a verse at a time between its frames.
 */
internal expect val verseLayoutAhead: CoroutineDispatcher
