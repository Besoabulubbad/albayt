package app.albayt.core.localization

import org.junit.Test
import java.io.File
import kotlin.test.assertEquals

/** The names in Latin letters are Tanzil's, one for each surah, and nothing of the meanings beside them is taken. */
class SurahsInLatinTest {

    @Test
    fun `each surah has the name its source gives it`() {
        val source = generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, "core/quran/sources/quran-data.js") }.first { it.exists() }.readText()
        val named = Regex("""\[\d+, \d+, \d+, \d+, '([^']*)', "([^"]*)"""").findAll(source)
            .associate { it.groupValues[1] to it.groupValues[2].replace('\'', '’') }
        assertEquals(SURAHS, named.size)
        assertEquals(named, SurahsInLatin)
    }

    private companion object {
        const val SURAHS = 114
    }
}
