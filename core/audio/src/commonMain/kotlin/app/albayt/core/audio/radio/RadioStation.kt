package app.albayt.core.audio.radio

import app.albayt.core.common.AppResult

/**
 * One surah in a station's table: the part of the surah's file that is on air. It begins [startMs] into the file and
 * lasts [lengthMs]; what the file holds before and after it is never heard on the radio.
 *
 * Both numbers are the station's, the same for every phone: a place on air is never worked out from the timings a
 * phone happens to hold for a surah, which may be a few days older on one phone than on another (ADR 0034,
 * "Freshness").
 */
data class StationSurah(val lengthMs: Long, val startMs: Long = 0)

/**
 * A station (design v10 R1, R2): one reciter's loop through the Quran. [table] has one row for each surah, in order,
 * and [loopBeganMs] is a moment at which the first surah began, in milliseconds since 1970 on the clock the
 * [RadioPlayer] is given. Where a place on air is, for any moment, follows from these two alone ([RadioSchedule]).
 *
 * **What it does not decide.** Which length a surah has on air, and whether what a file holds before its first ayah
 * is on air, is whoever fills the table's to say (the stage's map, open points 7 and 8): the first is [StationSurah]'s
 * length, the second its start. Where the table and the loop's start come from is not decided either (points 1 to 5).
 *
 * It is refused when the table is empty, when a length is zero or less, when a start is below zero, or when the loop
 * is longer than can be counted.
 *
 * @param id the station's own code, the one it is asked for by.
 */
data class RadioStation(val id: String, val table: List<StationSurah>, val loopBeganMs: Long) {

    internal val schedule = RadioSchedule(table.map { it.lengthMs })

    init {
        table.forEachIndexed { index, surah ->
            require(surah.startMs >= 0) {
                "Surah ${index + 1} is on air from ${surah.startMs} ms of its file: a file has nothing before its start"
            }
        }
    }
}

/**
 * Where a station's table and the start of its loop come from. This is the seam the radio's source of the moment
 * sits behind (the stage's map, version 6): the player asks it at every start, so a station that was changed is
 * joined as it is now.
 *
 * A failure for lack of a connection is said as such; any other is said as a failure.
 */
fun interface RadioStations {
    suspend fun station(id: String): AppResult<RadioStation>
}
