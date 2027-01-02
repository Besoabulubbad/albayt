package app.albayt.core.audio.radio

import app.albayt.core.audio.ReciterTimes
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
import app.albayt.core.model.Reciter
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The station that is heard until the person chooses another: علي جابر's. A station is its reciter's, and its code is
 * the reciter's ([Reciter.code]); the code is the app's alone: no screen shows it and nothing sends it.
 */
const val FIRST_STATION: String = "ali-jaber"

/**
 * The moment every station's loop began: 1 January 2026, 00:00:00 UTC, in milliseconds since 1970 (ADR 0052). At
 * that moment the first surah began, and what is on air at any other moment follows from it and from the station's
 * table alone.
 *
 * **Changing this number changes what every phone plays,** at the moment its update is installed, and until every
 * phone has that update two versions of the app are on different air. So does changing a station's table. Neither is
 * changed without saying so in the version's notes.
 */
const val LOOP_BEGAN_MS: Long = 1_767_225_600_000L

/**
 * The stations as the app holds them, one for each reciter (ADR 0052, ADR 0077): nothing is asked of anyone. The first
 * station's table is made at build time from its reciter's own timings (the `albayt.radio.table` plugin); each other's
 * comes from the table of [times] its reciter's recitation is followed by, by the same rule: a surah is on air from
 * the beginning of its file to the end of its last ayah. Every loop began at [LOOP_BEGAN_MS]. So a station is known
 * with no connection, and the same on every phone that runs the same version.
 *
 * A code that is no station of this version is a failure, not a lack of connection.
 */
internal class OnAirStations(private val times: Map<Reciter, ReciterTimes> = emptyMap()) : RadioStations {
    private val making = Mutex()
    private val known = mutableMapOf(FIRST_STATION to RadioStation(FIRST_STATION, AliJaberTable.rows, LOOP_BEGAN_MS))

    override suspend fun station(id: String): AppResult<RadioStation> = making.withLock {
        val station = known[id] ?: times.entries.firstOrNull { it.key.code == id }?.let { (_, times) ->
            val rows = (1..AyahKey.SURAH_COUNT).map { StationSurah(lengthMs = times.surah(it).last().toMs) }
            RadioStation(id, rows, LOOP_BEGAN_MS).also { known[id] = it }
        }
        station?.let { AppResult.Success(it) } ?: AppResult.Failure(AppError.NotFound(id))
    }
}
