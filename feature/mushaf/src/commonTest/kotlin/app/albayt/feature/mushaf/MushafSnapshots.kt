package app.albayt.feature.mushaf

import app.albayt.core.domain.ReaderPage
import app.albayt.core.model.AyahKey
import app.albayt.core.model.MushafLine
import app.albayt.core.model.MushafPage
import app.albayt.core.model.QuranWord
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Surah
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.ui.ScreenState

/**
 * The reader (design v10 Q2): its bar, then a page opening a surah (its line, band, basmala, lines) with the
 * arrival verse lit, and the page bar; a page that failed to open; and the page with its top bar hidden. The words
 * are الفاتحة ٢, the sample used across the screenshot suites; the real reader draws the bundled text line by line.
 * Light and dark at 100, 130 and 200 %, also at 320 dp.
 */
internal val mushafSnapshots = listOf(
    SnapshotCase("reader_page", fullMatrix = true) { MushafScreen(reading, {}) },
    SnapshotCase("reader_error") { MushafScreen(MushafUiState(failed = true), {}) },
    // The top bar hidden (design answers, B.6): its room stays, and the page stands where it stood.
    SnapshotCase("reader_bar_hidden") { MushafScreen(reading.copy(barHidden = true), {}) },
)

private val words = listOf("ٱلْحَمْدُ", "لِلَّهِ", "رَبِّ", "ٱلْعَٰلَمِينَ", "۝٢")

private fun line(number: Int, key: AyahKey, centered: Boolean = false) = MushafLine.Words(
    number,
    centered,
    words.mapIndexed { i, text -> QuranWord(i, key, i + 1, "", text, isAyahEnd = i == words.lastIndex) },
)

private val surah = Surah(1, "الفاتحة", 7, RevelationPlace.Meccan, 5, 1)

private val page = ReaderPage(
    page = MushafPage(
        1,
        listOf(MushafLine.SurahTitle(1, 1), MushafLine.Basmala(2)) +
            (3..7).map { line(it, if (it == 4) AyahKey(1, 2) else AyahKey(1, 3)) } +
            line(8, AyahKey(1, 3), centered = true),
    ),
    surah = surah,
    juz = 1,
    hizb = 1,
    quarter = 1,
    bands = mapOf(1 to surah),
    basmala = line(0, AyahKey(1, 1)).words.dropLast(1),
)

private val reading = MushafUiState(
    opening = 1,
    current = 1,
    pages = mapOf(1 to ScreenState.Content(page)),
    highlight = AyahKey(1, 2),
)
