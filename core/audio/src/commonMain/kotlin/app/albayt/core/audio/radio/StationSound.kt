package app.albayt.core.audio.radio

import app.albayt.core.audio.RecitationSource
import app.albayt.core.audio.serverTime
import app.albayt.core.common.AppResult
import app.albayt.core.common.CorrectedClock
import app.albayt.core.model.SurahRecitation
import io.ktor.client.HttpClient
import io.ktor.client.request.head
import io.ktor.http.HttpHeaders
import io.ktor.utils.io.errors.IOException
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

/**
 * The surahs of a reciter whose times are in the app, as their station plays them (ADR 0077). Of علي جابر's the
 * service's answer also says what time it is, which the radio's [clock] is corrected by (ADR 0052). Nothing is asked
 * of a service for these, so the time is read from the host the surah is about to be fetched from: the head of the
 * same file is asked for, with nothing added, and only while the clock has no fresh answer. A surah kept on the phone
 * asks nobody, and the phone's own clock then serves. So does it when the host does not say within [WAIT].
 */
internal class StationSound(
    private val surahs: RecitationSource,
    private val client: HttpClient,
    private val clock: CorrectedClock,
) : RecitationSource by surahs {

    override suspend fun surah(surah: Int): AppResult<SurahRecitation> {
        val got = surahs.surah(surah)
        val asked = (got as? AppResult.Success)?.value?.takeUnless { it.onPhone }
        if (asked != null && clock.stale) askTime(asked.audioUrl)
        return got
    }

    private suspend fun askTime(url: String) {
        try {
            val said = withTimeoutOrNull(WAIT) { client.head(url).headers[HttpHeaders.Date] } ?: return
            serverTime(said)?.let(clock::learn)
        } catch (@Suppress("SwallowedException") e: IOException) {
            // No connection: the sound itself says so a moment later.
        }
    }

    private companion object {
        /** How long a station waits for the time before it is joined on the phone's own clock. */
        val WAIT = 1_500.milliseconds
    }
}
