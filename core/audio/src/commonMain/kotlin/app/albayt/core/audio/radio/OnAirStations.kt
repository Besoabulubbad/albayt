package app.albayt.core.audio.radio

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult

/**
 * The app's one station for now, by its own code: علي جابر, حفص عن عاصم. The code is the app's alone: no screen
 * shows it and nothing sends it.
 */
const val FIRST_STATION: String = "ali_jaber"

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
 * The stations as the app holds them (ADR 0052): nothing is asked of anyone. A station's table is made at build
 * time from its reciter's own timings (the `albayt.radio.table` plugin), and every loop began at [LOOP_BEGAN_MS].
 * So a station is known with no connection, and the same on every phone that runs the same version.
 *
 * A code that is no station of this version is a failure, not a lack of connection.
 */
internal class OnAirStations : RadioStations {

    private val known: Map<String, RadioStation> = listOf(
        RadioStation(FIRST_STATION, AliJaberTable.rows, LOOP_BEGAN_MS),
    ).associateBy { it.id }

    override suspend fun station(id: String): AppResult<RadioStation> = known[id]?.let { AppResult.Success(it) }
        ?: AppResult.Failure(AppError.NotFound(id))
}
