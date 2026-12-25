package app.albayt.core.audio

import app.albayt.core.common.AppClock
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.CorrectedClock
import app.albayt.core.model.AyahKey
import app.albayt.core.model.SurahRecitation
import app.albayt.core.model.WordTiming
import app.albayt.core.testing.runAppTest
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.time.TestTimeSource

class FunctionRecitationSourceTest {

    private val answer = """
        {"result":{"surah":1,"audioUrl":"https://download.quranicaudio.com/quran/ali_jaber/001.mp3",
         "ayahs":[{"key":"1:1","from":0,"to":6493,"words":[[1,0,630]]},{"key":"1:2","from":6493,"to":12000,"words":[]}]}}
    """.trimIndent()

    @Test
    fun a_surah_is_asked_for_by_number_alone_and_read_with_its_timings() = runAppTest {
        val sent = mutableListOf<String>()
        val engine = MockEngine { request ->
            sent += (request.body as TextContent).text
            respond(answer, HttpStatusCode.OK)
        }
        val source = FunctionRecitationSource(HttpClient(engine), url = "https://fn/recitation")
        val recitation = assertIs<AppResult.Success<SurahRecitation>>(source.surah(1)).value
        assertEquals(listOf("""{"data":{"surah":1}}"""), sent, "nothing but the surah number")
        assertEquals("https://download.quranicaudio.com/quran/ali_jaber/001.mp3", recitation.audioUrl)
        assertEquals(AyahKey(1, 2), recitation.ayahs[1].key)
        assertEquals(listOf(WordTiming(1, 0, 630)), recitation.ayahs[0].words)
        source.surah(1)
        assertEquals(1, sent.size, "fetched once per run")
    }

    @Test
    fun a_failed_call_is_a_failure_not_a_crash() = runAppTest {
        val down = FunctionRecitationSource(HttpClient(MockEngine { respond("{}", HttpStatusCode.ServiceUnavailable) }))
        assertEquals(AppError.Remote(503), assertIs<AppResult.Failure>(down.surah(2)).error)
        val odd = FunctionRecitationSource(HttpClient(MockEngine { respond("""{"error":{}}""", HttpStatusCode.OK) }))
        assertIs<AppError.Unexpected>(assertIs<AppResult.Failure>(odd.surah(2)).error)
    }

    // The answer's own time (ADR 0052, "Whose clock")

    /** A phone whose clock is four minutes fast, and the clock the radio reads, taught by the function's answers. */
    private val phone = object : AppClock {
        override val timeZone: TimeZone = TimeZone.UTC
        override fun now(): Instant = SERVER + 4.minutes
    }
    private val clock = CorrectedClock(phone, TestTimeSource())

    private fun answering(status: HttpStatusCode, body: String, date: String?) = FunctionRecitationSource(
        HttpClient(MockEngine { respond(body, status, date?.let { headersOf(HttpHeaders.Date, it) } ?: headersOf()) }),
        url = "https://fn/recitation",
        clock = clock,
    )

    @Test
    fun the_time_of_an_answer_corrects_the_radios_clock() = runAppTest {
        assertEquals(SERVER + 4.minutes, clock.now(), "the phone's own clock until an answer comes")
        assertIs<AppResult.Success<SurahRecitation>>(answering(HttpStatusCode.OK, answer, DATE).surah(1))
        assertTrue(clock.corrected)
        assertEquals(SERVER, clock.now())
    }

    @Test
    fun an_answer_that_refuses_carries_the_servers_time_all_the_same() = runAppTest {
        assertIs<AppResult.Failure>(answering(HttpStatusCode.TooManyRequests, "{}", DATE).surah(1))
        assertEquals(SERVER, clock.now())
    }

    @Test
    fun an_answer_with_no_time_or_one_that_cannot_be_read_or_an_absurd_one_teaches_nothing() = runAppTest {
        listOf(null, "", "now", "Fri, 25 Dec 2026 12:00:00", "Sun, 06 Nov 1994 08:49:37 GMT").forEach { date ->
            val got = answering(HttpStatusCode.OK, answer, date).surah(1)
            assertIs<AppResult.Success<SurahRecitation>>(got, "the recitation is had whatever its head says: $date")
            assertFalse(clock.corrected, "$date")
            assertEquals(SERVER + 4.minutes, clock.now())
        }
    }

    @Test
    fun a_surah_already_had_asks_nothing_and_teaches_nothing_again() = runAppTest {
        var date = DATE
        val engine = MockEngine { respond(answer, HttpStatusCode.OK, headersOf(HttpHeaders.Date, date)) }
        val source = FunctionRecitationSource(HttpClient(engine), url = "https://fn/recitation", clock = clock)
        source.surah(1)
        date = "Fri, 25 Dec 2026 13:00:00 GMT"
        source.surah(1)
        assertEquals(1, engine.requestHistory.size)
        assertEquals(SERVER, clock.now())
    }

    @Test
    fun a_source_given_no_clock_reads_its_answers_as_before() = runAppTest {
        val engine = MockEngine { respond(answer, HttpStatusCode.OK, headersOf(HttpHeaders.Date, DATE)) }
        assertIs<AppResult.Success<SurahRecitation>>(FunctionRecitationSource(HttpClient(engine)).surah(1))
    }

    private companion object {
        const val DATE = "Fri, 25 Dec 2026 12:00:00 GMT"
        val SERVER: Instant = Instant.parse("2026-12-25T12:00:00Z")
    }
}
