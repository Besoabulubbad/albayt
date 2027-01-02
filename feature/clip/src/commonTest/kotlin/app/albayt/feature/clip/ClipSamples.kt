package app.albayt.feature.clip

import app.albayt.core.domain.ClipContent
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.ClipRun
import app.albayt.core.model.ClipScore
import app.albayt.core.model.MushafLine
import app.albayt.core.model.MushafPage
import app.albayt.core.model.QuranWord
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.SaidWord
import app.albayt.core.model.Surah

/**
 * Clips of الفاتحة for this module's pictures and tests. The words of its ayahs 5 and 6 were copied by a script from
 * `StudySamples` (`:feature:study`), which has them from the bundled data, not typed. They are drawn in Digital Khatt:
 * the pages' own fonts are never in the repository (ADR 0013). When a word is said is made up, a second to each.
 */
internal object ClipSamples {
    private val five = listOf(
        "إِيَّاكَ",
        "نَعْبُدُ",
        "وَإِيَّاكَ",
        "نَسْتَعِينُ",
        "۝٥",
    )
    private val six = listOf(
        "ٱهْدِنَا",
        "ٱلصِّرَٰطَ",
        "ٱلْمُسْتَقِيمَ",
        "۝٦",
    )

    private val fatiha = Surah(1, "الفاتحة", 7, RevelationPlace.Meccan, 5, 1)
    private val texts = mapOf(5 to five, 6 to six)
    private val page = MushafPage(
        1,
        listOf(
            MushafLine.Words(5, centered = false, ayah(5).words + ayah(6).words.take(1)),
            MushafLine.Words(6, centered = false, ayah(6).words.drop(1)),
        ),
    )

    private fun ayah(number: Int): Ayah {
        val key = AyahKey(1, number)
        val words = texts.getValue(number)
        return Ayah(
            key,
            page = 1,
            words = words.mapIndexed { i, text ->
                QuranWord(
                    i,
                    key,
                    i + 1,
                    "",
                    text,
                    isAyahEnd = i == words.lastIndex,
                )
            },
            tanzilText = "",
        )
    }

    /** الفاتحة from [from] to [to], of its ayahs 5 and 6; or, [lengthMs] long, a run too long for a clip. */
    fun content(
        from: Int = 6,
        to: Int = 6,
        lengthMs: Long? = null,
        joinedBefore: Boolean = false,
        joinedAfter: Boolean = false,
    ): ClipContent {
        val run = ClipRun(1, from, to)
        val ayahs = (from..minOf(to, 6)).map(::ayah)
        val said = ayahs.flatMap { ayah -> ayah.words.dropLast(1).map { ayah.key.ayah to it.position } }
            .mapIndexed { at, (number, place) -> SaidWord(number, place, at * 1_000L) }
        val length = lengthMs ?: (said.size * 1_000L + 500)
        return ClipContent(
            run = run,
            lengthMs = length,
            surah = fatiha,
            ayahs = ayahs,
            pages = listOf(page),
            places = ayahs.map { it.key }.associateWith {
                AyahPosition(
                    it,
                    1,
                    juz = 1,
                    hizb = 1,
                    quarter = 1,
                    sajda = false,
                )
            },
            score = ClipScore(run, length, said, joinedBefore, joinedAfter),
            bytes = 1_800_000,
        )
    }
}
