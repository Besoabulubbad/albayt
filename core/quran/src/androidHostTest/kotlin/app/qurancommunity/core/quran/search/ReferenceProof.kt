package app.qurancommunity.core.quran.search

import app.qurancommunity.core.common.AppResult
import app.qurancommunity.core.common.DefaultDispatcherProvider
import app.qurancommunity.core.model.AyahKey
import app.qurancommunity.core.quran.IndexedQuranSearch
import app.qurancommunity.core.quran.PlatformTest
import app.qurancommunity.core.quran.QuranDatabaseProvider
import app.qurancommunity.core.quran.Reference
import app.qurancommunity.core.quran.ReferenceWords
import app.qurancommunity.core.quran.SqlQuranReader
import app.qurancommunity.core.quran.newTestStorage
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Every reference form of docs/specs/search-rules.md §8, for every ayah, page, juz, hizb and surah, and the places
 * just outside them. Surah names and ayah counts come from Tanzil's quran-data.js, not from the engine.
 */
class ReferenceProof : PlatformTest() {

    private val engine by lazy {
        val dispatchers = DefaultDispatcherProvider()
        val provider = QuranDatabaseProvider(newTestStorage())
        IndexedQuranSearch(provider, SqlQuranReader(provider, dispatchers), dispatchers)
    }

    /** As the app's strings will give them (search-rules §8). */
    private val words = ReferenceWords(
        page = setOf("ص", "صفحة", "الصفحة"),
        juz = setOf("جزء", "الجزء"),
        hizb = setOf("حزب", "الحزب"),
        surah = setOf("سورة"),
    )

    /** (name, ayah count) per surah, from Tanzil's metadata. */
    private val surahs: List<Pair<String, Int>> by lazy {
        val js = generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, "core/quran/sources/quran-data.js") }.first { it.exists() }.readText()
        Regex("""\[\d+, (\d+), \d+, \d+, '([^']+)'""")
            .findAll(js.substringAfter("QuranData.Sura = [").substringBefore("];"))
            .map { it.groupValues[2] to it.groupValues[1].toInt() }.toList()
    }

    @Test
    fun `every ayah in every form, and the ayah after the last`() = runBlocking {
        val problems = mutableListOf<String>()
        surahs.forEachIndexed { i, (name, count) ->
            val s = i + 1
            // «ص n» is a page (search-rules §8); سورة ص is reached with «سورة ص n» or «38:n».
            val nameIsPageWord = name == "ص"
            for (a in 1..count) {
                val key = AyahKey(s, a)
                listOf("$s:$a", "${arabic(s)}:${arabic(a)}", "$s : $a", "سورة $name ${arabic(a)}")
                    .forEach { typed -> expect(typed, Reference.Ayah(key), problems) }
                expect("$name $a", if (nameIsPageWord) Reference.Page(a) else Reference.Ayah(key), problems)
            }
            expect("$s:${count + 1}", null, problems)
            expect("$name ${count + 1}", if (nameIsPageWord) Reference.Page(count + 1) else null, problems)
            // A name alone is the surah; «ال» may be left out.
            expect(name, Reference.Surah(s), problems)
            expect("سورة $name", Reference.Surah(s), problems)
            if (name.startsWith("ال") && name.length > 3) expect(name.removePrefix("ال"), Reference.Surah(s), problems)
        }
        expect("115:1", null, problems)
        expect("0:1", null, problems)
        report("${surahs.sumOf { it.second }} ayahs in 5 forms and 114 surahs", problems)
    }

    @Test
    fun `every page, juz and hizb, and the ones that do not exist`() = runBlocking {
        val problems = mutableListOf<String>()
        for (n in 1..PAGES) {
            expect("ص ${arabic(n)}", Reference.Page(n), problems)
            expect("صفحة $n", Reference.Page(n), problems)
            // A number alone is a page (owner, 2026-12-22).
            expect("$n", Reference.Page(n), problems)
            expect(" ${arabic(n)} ", Reference.Page(n), problems)
        }
        for (n in 1..JUZ) expect("الجزء ${arabic(n)}", Reference.Juz(n), problems)
        for (n in 1..HIZB) expect("حزب $n", Reference.Hizb(n), problems)
        listOf(
            "ص 0",
            "ص ${PAGES + 1}",
            "0",
            "${PAGES + 1}",
            arabic(PAGES + 1),
            "99999999999",
            "الجزء ${JUZ + 1}",
            "حزب ${HIZB + 1}",
            "جزء 0",
        ).forEach { expect(it, null, problems) }
        // «ص» with a number is a page; سورة ص is typed with «سورة» (search-rules §8).
        expect("سورة ص ٥", Reference.Ayah(AyahKey(SAD, 5)), problems)
        expect("ص", Reference.Surah(SAD), problems)
        report("$PAGES pages, $JUZ juz, $HIZB hizb", problems)
    }

    @Test
    fun `ranges, in both dash forms, and backwards ranges`() = runBlocking {
        val problems = mutableListOf<String>()
        val random = Random(SEED)
        repeat(SAMPLES) {
            val s = 1 + random.nextInt(surahs.size)
            val (name, count) = surahs[s - 1]
            val a = 1 + random.nextInt(count)
            val b = 1 + random.nextInt(count)
            val expected = when {
                b < a -> null
                a == b -> Reference.Ayah(AyahKey(s, a))
                else -> Reference.Ayahs(AyahKey(s, a), AyahKey(s, b))
            }
            expect("$name ${arabic(a)}–${arabic(b)}", expected, problems)
            expect("$s:$a-$b", expected, problems)
            expect("$name $a - $b", expected, problems)
        }
        expect("البقرة 285-${surahs[1].second + 1}", null, problems)
        report("$SAMPLES ranges in 3 forms", problems)
    }

    private suspend fun expect(typed: String, expected: Reference?, problems: MutableList<String>) {
        val actual = (engine.reference(typed, words) as AppResult.Success).value
        if (actual != expected) problems += "«$typed»: $actual, expected $expected"
    }

    private fun arabic(n: Int) = n.toString().map { '٠' + (it - '0') }.joinToString("")

    private fun report(what: String, problems: List<String>) {
        println("references: $what: ${problems.size} problems")
        assertTrue(
            problems.isEmpty(),
            "$what: ${problems.size} problems, first ones:\n" + problems.take(SHOWN).joinToString("\n"),
        )
    }

    private companion object {
        const val PAGES = 604
        const val JUZ = 30
        const val HIZB = 60
        const val SAD = 38
        const val SAMPLES = 2000
        const val SEED = 20261204
        const val SHOWN = 30
    }
}
