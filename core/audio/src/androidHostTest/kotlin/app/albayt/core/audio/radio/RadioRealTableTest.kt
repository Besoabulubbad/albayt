package app.albayt.core.audio.radio

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The schedule over the real lengths of the app's one reciter, علي جابر, and the table the app holds of them.
 *
 * **The table in the app is the one the timings give** (ADR 0052, "Confirmation"). The app's table is made at build
 * time from the function's own timings, `firebase/functions/src/timings/ali-jaber.json` (the `albayt.radio.table`
 * plugin); the timings file itself is not in the app. Here the same file is read where it stands in the repository,
 * the ADR's rule is applied to it in this test's own words, and the result is held against the app's table, surah
 * by surah. So the two cannot part: a change to the timings that the table did not follow, or a table made by
 * another rule, fails here. Runs on the JVM.
 *
 * **The rule** (ADR 0052): a surah is on air from the beginning of its file, so what is recited before the first
 * ayah is on air too, to the end of its last ayah; a start the timings give below zero is taken as zero. The other
 * reading the timings allow, from the first ayah's start, is kept below with its own loop length, so that it is seen
 * which of the two the app has.
 */
class RadioRealTableTest {

    /** Every surah's ayahs as (from, to) in milliseconds, in the surahs' order. */
    private val timings: List<List<Pair<Long, Long>>> = reciterTimings()

    private val untilLastAyahsEnd: List<Long> = timings.map { ayahs -> ayahs.last().second }
    private val fromFirstAyahsStart: List<Long> = timings.map { ayahs -> ayahs.last().second - ayahs.first().first }

    @Test
    fun `the timings hold the 114 surahs`() {
        assertEquals(SURAHS, timings.size)
    }

    @Test
    fun `the table in the app is the one the timings give by the rule of ADR 0052 surah by surah`() {
        val byTheRule = timings.map { ayahs ->
            // From the file's beginning: a first ayah that the timings start below zero does not move it before it.
            val start = minOf(ayahs.first().first, 0L).coerceAtLeast(0L)
            StationSurah(lengthMs = ayahs.last().second - start, startMs = start)
        }
        assertEquals(SURAHS, AliJaberTable.rows.size)
        AliJaberTable.rows.forEachIndexed { index, row -> assertEquals(byTheRule[index], row, "surah ${index + 1}") }
        // What comes before each first ayah is on air: the table's lengths are the last ayahs' ends.
        assertEquals(untilLastAyahsEnd, AliJaberTable.rows.map { it.lengthMs })
        assertEquals(LOOP_TO_LAST_AYAH_MS, AliJaberTable.rows.sumOf { it.lengthMs })
        val station = RadioStation(FIRST_STATION, AliJaberTable.rows, LOOP_BEGAN_MS)
        assertEquals(LOOP_TO_LAST_AYAH_MS, station.schedule.loopMs)
    }

    @Test
    fun `three surahs' first ayahs start below zero in the timings and their time on air starts at zero`() {
        val below = timings.withIndex().filter { it.value.first().first < 0 }.map { it.index + 1 }
        assertEquals(listOf(19, 23, 30), below)
        below.forEach { assertEquals(0L, AliJaberTable.rows[it - 1].startMs, "surah $it") }
    }

    @Test
    fun `one loop to each surah's last ayah is 25 hours 24 minutes 57 seconds and 314 milliseconds and is the app's`() {
        val schedule = RadioSchedule(untilLastAyahsEnd)
        assertEquals(SURAHS, schedule.surahs)
        assertEquals(LOOP_TO_LAST_AYAH_MS, schedule.loopMs)
        assertEquals(((25 * 60 + 24) * 60 + 57) * 1000L + 314, schedule.loopMs)
        assertEquals(18_180L, untilLastAyahsEnd.min(), "the shortest surah on air")
        assertEquals(108, untilLastAyahsEnd.indexOf(18_180L) + 1)
    }

    @Test
    fun `one loop without what comes before each first ayah is 25 hours 10 minutes and 888 milliseconds`() {
        val schedule = RadioSchedule(fromFirstAyahsStart)
        assertEquals(LOOP_FROM_FIRST_AYAH_MS, schedule.loopMs)
        assertEquals((25 * 60 + 10) * 60 * 1000L + 888, schedule.loopMs)
    }

    @Test
    fun `a loop reaches the 114 surahs in order and begins again exactly one loop later`() {
        for (table in listOf(untilLastAyahsEnd, fromFirstAyahsStart)) {
            val schedule = RadioSchedule(table)
            var place = schedule.at(LOOP_BEGAN_MS, LOOP_BEGAN_MS)
            assertEquals(1, place.surah, "the loop begins with the first surah")
            assertEquals(0L, place.intoMs)
            val reached = mutableListOf(place.surah)
            repeat(SURAHS) {
                assertEquals(table[place.surah - 1], place.untilChangeMs, "surah ${place.surah} is on air whole")
                place = schedule.at(LOOP_BEGAN_MS, place.changeAtMs)
                assertEquals(0L, place.intoMs, "surah ${place.surah} is joined at its start")
                reached += place.surah
            }
            assertEquals((1..SURAHS).toList() + 1, reached)
            assertEquals(LOOP_BEGAN_MS + schedule.loopMs, place.momentMs)
        }
    }

    @Test
    fun `ten years after the loop began the place is the one reached surah by surah`() {
        for (table in listOf(untilLastAyahsEnd, fromFirstAyahsStart)) {
            val schedule = RadioSchedule(table)
            // Subtracting one whole surah after another, some 3,450 loops of them, with nothing multiplied or divided.
            var left = TEN_YEARS_MS
            var index = 0
            var loops = 0
            while (left >= table[index]) {
                left -= table[index]
                index = (index + 1) % table.size
                if (index == 0) loops++
            }
            val place = schedule.at(LOOP_BEGAN_MS, LOOP_BEGAN_MS + TEN_YEARS_MS)
            assertEquals(index + 1, place.surah)
            assertEquals(left, place.intoMs, "not a millisecond gained or lost in $loops loops")
            assertEquals(TEN_YEARS_MS, loops * schedule.loopMs + table.take(index).sum() + place.intoMs)
        }
    }

    private companion object {
        const val SURAHS = 114

        /** Added up outside this code, from the same file (the stage's map says "about 25 hours 25 minutes"). */
        const val LOOP_TO_LAST_AYAH_MS = 91_497_314L
        const val LOOP_FROM_FIRST_AYAH_MS = 90_600_888L

        /** Any moment will do for a start; this one is 24 December 2026, 00:00 UTC. */
        const val LOOP_BEGAN_MS = 1_798_070_400_000L
        const val TEN_YEARS_MS = 3_652L * 24 * 60 * 60 * 1000 // ten years with two leap days
    }
}
