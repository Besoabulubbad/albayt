package app.albayt.core.audio.radio

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The schedule over the real lengths of the app's one reciter, علي جابر. The app holds no table of them: a surah's
 * times reach a phone from the `recitation` function, one surah at a time, or from a surah the person downloaded. So
 * the table is read here from the function's own timings, `firebase/functions/src/timings/ali-jaber.json`, where it
 * stands in the repository; nothing of it is copied into the app. Runs on the JVM.
 *
 * **Which length a surah has on air is not chosen here** (the stage's map, open points 7 and 8). The two readings
 * the timings allow are both tried: a surah lasts until its last ayah's end, counted from the file's start (where
 * `RecitationPlayer` ends a surah today), or from its first ayah's start. The loop's whole length is written down for
 * each, so a change to the timings, which would move every listener's place, is seen here.
 */
class RadioRealTableTest {

    /** Every surah's ayahs as (from, to) in milliseconds, in the surahs' order. */
    private val timings: List<List<Pair<Long, Long>>> = run {
        val file = generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, "firebase/functions/src/timings/ali-jaber.json") }
            .first { it.exists() }
        val surahs = Json.parseToJsonElement(file.readText()).jsonObject
        (1..surahs.size).map { surah ->
            surahs.getValue("$surah").jsonObject.getValue("ayahs").jsonArray.map { ayah ->
                ayah.jsonArray[0].jsonPrimitive.long to ayah.jsonArray[1].jsonPrimitive.long
            }
        }
    }

    private val untilLastAyahsEnd: List<Long> = timings.map { ayahs -> ayahs.last().second }
    private val fromFirstAyahsStart: List<Long> = timings.map { ayahs -> ayahs.last().second - ayahs.first().first }

    @Test
    fun `the timings hold the 114 surahs`() {
        assertEquals(SURAHS, timings.size)
    }

    @Test
    fun `one loop to each surah's last ayah is 25 hours 24 minutes 57 seconds and 314 milliseconds`() {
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
