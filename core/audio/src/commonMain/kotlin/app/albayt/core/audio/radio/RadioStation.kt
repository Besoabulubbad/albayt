package app.albayt.core.audio.radio

import app.albayt.core.common.AppResult
import app.albayt.core.model.RadioOnAir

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
 * **What a surah's time on air is** is ADR 0052's to say, and the table's maker follows it (the `albayt.radio.table`
 * plugin): from the beginning of the surah's file, so what is recited before the first ayah is on air too, to the
 * end of its last ayah. This class takes any table.
 *
 * It is refused when the table is empty, when a length is zero or less, when a start is below zero, or when the loop
 * is longer than can be counted.
 *
 * @param id the station's own code, the one it is asked for by.
 */
data class RadioStation(val id: String, val table: List<StationSurah>, val loopBeganMs: Long) {

    internal val schedule = RadioSchedule(table.map { it.lengthMs })

    /** What is on air at [momentMs], in milliseconds since 1970, whether or not anyone listens. */
    fun onAirAt(momentMs: Long): StationMoment = schedule.at(loopBeganMs, momentMs).let { place ->
        StationMoment(RadioOnAir(place.surah, place.nextSurah), place.changeAtMs)
    }

    init {
        table.forEachIndexed { index, surah ->
            require(surah.startMs >= 0) {
                "Surah ${index + 1} is on air from ${surah.startMs} ms of its file: a file has nothing before its start"
            }
        }
    }
}

/** The surah a station is on and the one after it ([onAir]), until [changesAtMs]. */
data class StationMoment(val onAir: RadioOnAir, val changesAtMs: Long)

/**
 * Where a station's table and the start of its loop come from: in the app, from the app itself ([OnAirStations],
 * ADR 0052). The player asks at every start.
 *
 * A failure for lack of a connection is said as such; any other is said as a failure.
 */
fun interface RadioStations {
    suspend fun station(id: String): AppResult<RadioStation>
}
