package app.albayt.buildlogic.radio

import app.albayt.buildlogic.radio.RadioTableCodegen.Row
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The radio's table as the rule of ADR 0052 gives it, over timings made up here. */
class RadioTableCodegenTest {

    /** 114 surahs of two ayahs: the first from [first] to 10 s, the second until 10 s and the surah's number more. */
    private fun timings(first: (Int) -> Long = { 4_000 }, drop: Int? = null, extra: String = ""): String =
        (1..RadioTableCodegen.SURAHS).filter { it != drop }.joinToString(",", "{", "$extra}") { surah ->
            val ayahs = "[[${first(surah)},10000],[10000,${10_000 + surah}]]"
            """"$surah":{"audioUrl":"https://audio.invalid/$surah.mp3","ayahs":$ayahs}"""
        }

    @Test
    fun `a surah is on air from its file's beginning to its last ayah's end`() {
        val rows = RadioTableCodegen.rows(timings())
        assertEquals(RadioTableCodegen.SURAHS, rows.size)
        assertEquals(Row(startMs = 0, lengthMs = 10_001), rows.first(), "what comes before the first ayah is on air")
        assertEquals(Row(startMs = 0, lengthMs = 10_114), rows.last())
    }

    @Test
    fun `a first ayah that starts below zero or at zero changes nothing a start is never before the file`() {
        val rows = RadioTableCodegen.rows(timings(first = { if (it == 19) -170 else 0 }))
        assertTrue(rows.all { it.startMs == 0L })
        assertEquals(10_019, rows[18].lengthMs)
    }

    @Test
    fun `timings that are not the 114 surahs fail the build`() {
        assertFailsWith<IllegalArgumentException> { RadioTableCodegen.rows(timings(drop = 57)) }
        val oneMore = ""","115":{"ayahs":[[0,1]]}"""
        assertFailsWith<IllegalArgumentException> { RadioTableCodegen.rows(timings(extra = oneMore)) }
        assertFailsWith<IllegalArgumentException> { RadioTableCodegen.rows("""{"1":{"ayahs":[]}}""") }
    }

    @Test
    fun `a surah with no time on air fails the build`() {
        val none = timings().replace("[10000,10007]", "[10000,0]")
        assertFailsWith<IllegalArgumentException> { RadioTableCodegen.rows(none) }
    }

    @Test
    fun `the source names its file holds one row for each surah and says the loop's length`() {
        val source = RadioTableCodegen.generate(timings(), "SomeTable", "some/timings.json")
        assertTrue(source.startsWith("// Generated from some/timings.json by albayt.radio.table."))
        assertTrue("internal object SomeTable {" in source)
        assertEquals(RadioTableCodegen.SURAHS, source.lines().count { it.trim().startsWith("StationSurah(") })
        assertTrue("StationSurah(lengthMs = 10114L, startMs = 0L), // 114" in source)
        val loop = (1..RadioTableCodegen.SURAHS).sumOf { 10_000L + it }
        assertTrue("One whole loop is $loop ms." in source)
    }
}
