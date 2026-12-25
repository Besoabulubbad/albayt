package app.albayt.core.audio.radio

import app.albayt.core.audio.START_MS
import app.albayt.core.audio.Source
import app.albayt.core.audio.TICK
import app.albayt.core.model.RadioOnAir
import app.albayt.core.model.RadioState
import app.albayt.core.testing.runAppTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The radio's player over the real lengths of the app's one reciter ([reciterTimings]), with each surah on air from
 * its file's start to its last ayah's end: one of the two tables the timings allow, and the one
 * `RecitationPlayer` follows today. Which table a station has is not chosen here (the stage's map, open points 7
 * and 8). Runs on the JVM, on the test's own time.
 */
class RadioRealStationTest {

    private val timings = reciterTimings()
    private val table = timings.map { ayahs -> StationSurah(lengthMs = ayahs.last().second) }

    @Test
    fun `through the short surahs and round the loop's end a phone is where the schedule says, second by second`() =
        runAppTest {
            // Three seconds before the hundredth surah ends: fifteen changes follow, the loop's end among them.
            val untilThen = table.take(FROM_SURAH).sumOf { it.lengthMs } - 3 * SECOND
            val station = RadioStation(ID, table, loopBeganMs = START_MS - untilThen)
            val engine = runningEngine()
            val source = Source()
            val player = radio(engine, station, source)
            val expected = (FROM_SURAH..table.size).toList() + listOf(1, 2)
            val runMs = 3 * SECOND + (FROM_SURAH + 1..table.size).sumOf { table[it - 1].lengthMs } +
                table[0].lengthMs + 3 * SECOND

            player.start(ID)
            val heard = mutableListOf<Int>()
            repeat((runMs / SECOND).toInt()) {
                pass(SECOND)
                val place = station.schedule.at(station.loopBeganMs, START_MS + testScheduler.currentTime)
                when (val state = player.state.value) {
                    is RadioState.Playing -> {
                        assertEquals(RadioOnAir(place.surah, place.nextSurah), state.onAir)
                        assertEquals(place.intoMs, engine.position().ms, "in surah ${place.surah}")
                        if (heard.lastOrNull() != place.surah) heard += place.surah
                    }
                    // Between a change and the look after it, and never longer.
                    else -> assertTrue(place.intoMs <= TICK, "$state, ${place.intoMs} ms into surah ${place.surah}")
                }
            }
            assertEquals(expected, heard, "every surah was heard, in order, and after the last the first")
            assertEquals(source.asked.distinct(), source.asked, "and each was asked for once")
        }

    /**
     * What a file holds before its first ayah is where the time a file takes to open can pass without an ayah being
     * touched, if that part is on air (the map's point 8). These are the numbers `screens.md` gives for it.
     */
    @Test
    fun `eighteen surahs have nothing before their first ayah and the rest have two seconds or more`() {
        val before = timings.map { ayahs -> ayahs.first().first }
        val none = before.withIndex().filter { it.value < SECOND / 2 }.map { it.index + 1 }
        assertEquals(listOf(16, 17, 19, 21, 23, 24, 25, 26, 27, 29, 30, 31, 32, 33, 34, 35, 36, 37), none)
        assertEquals(2_038L, before.filter { it >= SECOND / 2 }.min(), "the shortest of the others, surah 9")
        assertEquals(9, before.indexOf(2_038L) + 1)
        assertEquals(22_528L, before.max())
    }

    /** A sound that is heard out after a change ends inside the surah's last ayah: none is shorter than the limit. */
    @Test
    fun `no last ayah is shorter than the two seconds a late sound may be heard out`() {
        assertEquals(2_662L, timings.minOf { ayahs -> ayahs.last().second - ayahs.last().first })
    }

    private companion object {
        const val FROM_SURAH = 100
    }
}
