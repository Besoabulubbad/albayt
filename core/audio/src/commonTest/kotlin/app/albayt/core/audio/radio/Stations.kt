package app.albayt.core.audio.radio

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import kotlinx.coroutines.CompletableDeferred

/**
 * The stations a test gives the radio: where a real app will ask whatever holds "what is on air now", a test hands
 * over the table and the loop's start itself. While [error] is set the station cannot be had.
 */
internal class Stations(var station: RadioStation) : RadioStations {
    val asked = mutableListOf<String>()
    var error: AppError? = null

    /** A slow answer: while it is set, an answer waits until it is let go. */
    var held: CompletableDeferred<Unit>? = null

    override suspend fun station(id: String): AppResult<RadioStation> {
        asked += id
        held?.await()
        return error?.let { AppResult.Failure(it) } ?: AppResult.Success(station)
    }
}
