package app.albayt.core.audio.radio

import app.albayt.core.audio.Clock
import app.albayt.core.audio.RecitationSource
import app.albayt.core.audio.START_MS
import app.albayt.core.audio.Source
import app.albayt.core.common.AppResult
import app.albayt.core.common.CorrectedClock
import app.albayt.core.model.SurahRecitation
import app.albayt.core.testing.runAppTest
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.headersOf
import io.ktor.http.toHttpDate
import io.ktor.util.date.GMTDate
import io.ktor.utils.io.errors.IOException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The time a station is joined by, from the host its surah is about to be fetched from (ADR 0077). */
class StationSoundTest {
    private val asked = mutableListOf<HttpRequestData>()

    private class Surahs(private val url: String) : RecitationSource {
        override suspend fun surah(surah: Int): AppResult<SurahRecitation> =
            AppResult.Success((Source().surah(surah) as AppResult.Success).value.copy(audioUrl = url))
    }

    private fun TestScope.clock() = CorrectedClock(Clock(testScheduler), testScheduler.timeSource)

    private fun TestScope.sound(
        clock: CorrectedClock,
        url: String = "https://host.invalid/001.mp3",
        answer: suspend MockRequestHandleScope.() -> HttpResponseData,
    ) = StationSound(
        Surahs(url),
        HttpClient(
            MockEngine(
                MockEngineConfig().apply {
                    // The wait for an answer runs on the test's own time.
                    dispatcher = StandardTestDispatcher(testScheduler)
                    addHandler {
                        asked += it
                        answer()
                    }
                },
            ),
        ),
        clock,
    )

    private fun MockRequestHandleScope.dated(ms: Long) =
        respond("", headers = headersOf(HttpHeaders.Date, GMTDate(ms).toHttpDate()))

    @Test
    fun the_hosts_time_corrects_the_clock_and_is_asked_for_once() = runAppTest {
        val clock = clock()
        val sound = sound(clock) { dated(START_MS + HOUR) }
        sound.surah(1)
        assertEquals((START_MS + HOUR) / SECOND, clock.now().epochSeconds)
        sound.surah(2)
        val request = asked.single()
        assertEquals(HttpMethod.Head, request.method)
        assertEquals("https://host.invalid/001.mp3", request.url.toString(), "the file's own address, nothing added")
    }

    @Test
    fun a_surah_on_the_phone_asks_nobody() = runAppTest {
        sound(clock(), url = "file:///kept/001.mp3") { dated(START_MS) }.surah(1)
        assertEquals(emptyList(), asked)
    }

    @Test
    fun a_host_that_does_not_say_leaves_the_phones_clock_and_the_surah_is_answered() = runAppTest {
        val answers = listOf<suspend MockRequestHandleScope.() -> HttpResponseData>(
            { respond("") },
            { respond("", headers = headersOf(HttpHeaders.Date, "yesterday")) },
            { throw IOException("no connection") },
            { awaitCancellation() },
        )
        answers.forEach { answer ->
            val clock = clock()
            assertIs<AppResult.Success<SurahRecitation>>(sound(clock, answer = answer).surah(1))
            assertEquals(START_MS + testScheduler.currentTime, clock.now().toEpochMilliseconds())
        }
    }
}
