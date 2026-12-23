package app.albayt.core.audio

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
import app.albayt.core.model.SurahRecitation
import app.albayt.core.model.WordTiming
import app.albayt.core.testing.runAppTest
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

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
}
