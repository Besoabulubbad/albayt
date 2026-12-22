package app.qurancommunity.feature.mushaf

import app.qurancommunity.core.domain.ReaderPage
import app.qurancommunity.core.model.AyahKey
import app.qurancommunity.core.model.MushafLine
import app.qurancommunity.core.model.MushafPage
import app.qurancommunity.core.model.QuranWord
import app.qurancommunity.core.model.RevelationPlace
import app.qurancommunity.core.model.Surah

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
