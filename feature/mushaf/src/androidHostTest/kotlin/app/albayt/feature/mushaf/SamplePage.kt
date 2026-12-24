package app.albayt.feature.mushaf

import app.albayt.core.domain.ReaderPage
import app.albayt.core.model.AyahKey
import app.albayt.core.model.MushafLine
import app.albayt.core.model.MushafPage
import app.albayt.core.model.QuranWord
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Surah
import app.albayt.core.ui.ScreenState

/** An ayah for the interaction tests: they place it on the page of the same number. */
internal fun sampleAyah(number: Int) = AyahKey(3, number)

/** A page of fifteen lines of two words; line n is of ayah [ayah] (n), by default the page's one ayah. */
internal fun samplePage(number: Int, ayah: (line: Int) -> Int = { number }) = ReaderPage(
    page = MushafPage(
        number,
        List(15) { index ->
            val key = sampleAyah(ayah(index + 1))
            val words = listOf("أول", "ثان").mapIndexed { i, text ->
                QuranWord(i, key, i + 1, "", text, isAyahEnd = i == 1)
            }
            MushafLine.Words(index + 1, centered = false, words)
        },
    ),
    surah = Surah(3, "آل عمران", 200, RevelationPlace.Medinan, 89, 50),
    juz = 3,
    hizb = 5,
    quarter = 4,
    bands = emptyMap(),
    basmala = emptyList(),
)

/**
 * A page of fifteen lines of two words where every word is an ayah of its own (line n holds ayahs 2n − 1 and 2n), so
 * an ayah's stop is exactly where its word is, and a touch in it is a touch on the word.
 */
internal fun wordPage(number: Int) = samplePage(number).let { sample ->
    sample.copy(
        page = MushafPage(
            number,
            List(15) { index ->
                val words = listOf("أول", "ثان").mapIndexed { i, text ->
                    QuranWord(i, sampleAyah(index * 2 + i + 1), 1, "", text, isAyahEnd = false)
                }
                MushafLine.Words(index + 1, centered = false, words)
            },
        ),
    )
}

/**
 * The reader's state after [intent], as its ViewModel leaves it, for the tests that draw the screen without one. What
 * hides and shows the top bar is the ViewModel's own rule ([barTapped], [barLeft]); a tapped ayah is selected, which
 * brings the bar back, and a tap on the selected ayah clears it.
 */
internal fun MushafUiState.after(intent: MushafIntent): MushafUiState = when (intent) {
    is MushafIntent.Shown -> copy(current = intent.page).let { if (intent.turned) it.barLeft() else it }
    MushafIntent.TapOutside -> if (selection != null) copy(selection = null) else barTapped()
    MushafIntent.Rested -> barLeft()
    is MushafIntent.TapWord -> {
        val line = (pages[intent.page] as? ScreenState.Content)?.data?.page?.lines?.getOrNull(intent.line)
        val key = (line as? MushafLine.Words)?.words?.getOrNull(intent.word)?.ayah
        when {
            key == null -> this
            selection?.contains(key) == true -> copy(selection = null)
            else -> copy(selection = AyahSpan(key, key), barHidden = false)
        }
    }
    else -> this
}
