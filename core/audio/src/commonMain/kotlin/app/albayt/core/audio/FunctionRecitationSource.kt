package app.albayt.core.audio

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.CorrectedClock
import app.albayt.core.common.unexpected
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahTiming
import app.albayt.core.model.Reciter
import app.albayt.core.model.SurahRecitation
import app.albayt.core.model.WordTiming
import io.ktor.client.HttpClient
import io.ktor.client.request.preparePost
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.utils.io.errors.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * Recitations through our `recitation` Cloud Function (ADR 0007), called with the callable protocol over HTTPS: the
 * request is `{"data":{"surah":n}}` and the answer `{"result":{...}}`. The function holds the Quran Foundation
 * credentials; the app sends nothing but the surah number. Each surah is fetched once per app run.
 *
 * **The answer's own time** (ADR 0052, "Whose clock"). Every answer of the function says when it was given, in its
 * `Date` header, and that time is handed to [clock] the moment the answer's head arrives, before its body is read:
 * it is what the radio's clock is corrected by. Any answer teaches it, also one that refuses: the time is the
 * server's whatever it says. An answer with no such header, or one that cannot be read, teaches nothing. Nothing
 * more is asked of the function for it, and nothing more is sent.
 */
internal class FunctionRecitationSource(
    private val client: HttpClient,
    private val url: String = RECITATION_URL,
    private val clock: CorrectedClock? = null,
) : RecitationSource, RecitationRecords {

    private val cache = mutableMapOf<Int, SurahRecitation>()

    override suspend fun surah(surah: Int): AppResult<SurahRecitation> {
        cache[surah]?.let { return AppResult.Success(it) }
        return when (val answer = record(surah)) {
            is AppResult.Success -> AppResult.Success(parse(answer.value).also { cache[surah] = it })
            is AppResult.Failure -> answer
        }
    }

    override suspend fun record(surah: Int): AppResult<String> = try {
        val request = client.preparePost(url) {
            contentType(ContentType.Application.Json)
            setBody("""{"data":{"surah":$surah}}""")
        }
        request.execute { response ->
            // The head has just arrived: the body, which for a long surah takes a while, is not waited for.
            serverTime(response.headers[HttpHeaders.Date])?.let { clock?.learn(it) }
            if (response.status.isSuccess()) {
                AppResult.Success(response.bodyAsText().also { parse(it) })
            } else {
                AppResult.Failure(AppError.Remote(response.status.value))
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (@Suppress("SwallowedException") e: IOException) { // no connection: said as Offline, not a fault
        AppResult.Failure(AppError.Offline)
    } catch (e: IllegalArgumentException) {
        AppResult.Failure(unexpected(e)) // an answer that is not a recitation
    }

    companion object {
        /** The deployed function (project quran-community-380a5, default region). */
        const val RECITATION_URL = "https://us-central1-quran-community-380a5.cloudfunctions.net/recitation"

        private val json = Json { ignoreUnknownKeys = true }

        /** The function's answer as a recitation; a malformed answer throws IllegalArgumentException. */
        fun parse(body: String): SurahRecitation {
            val result = json.parseToJsonElement(body).jsonObject["result"]?.jsonObject
            requireNotNull(result) { "no result" }
            val ayahs = result.getValue("ayahs").jsonArray.map { element ->
                val ayah = element.jsonObject
                AyahTiming(
                    key = key(ayah),
                    fromMs = ayah.getValue("from").jsonPrimitive.long,
                    toMs = ayah.getValue("to").jsonPrimitive.long,
                    words = ayah["words"]?.jsonArray.orEmpty().map { word ->
                        val (position, from, to) = word.jsonArray.map { it.jsonPrimitive.long }
                        WordTiming(position.toInt(), from, to)
                    },
                )
            }
            return SurahRecitation(
                surah = result.getValue("surah").jsonPrimitive.int,
                audioUrl = result.getValue("audioUrl").jsonPrimitive.content,
                ayahs = ayahs,
                reciter = Reciter.of(result["reciter"]?.jsonPrimitive?.content),
            )
        }

        /** [recitation] in the words [parse] reads: what is kept beside a downloaded surah of any reciter. */
        fun write(recitation: SurahRecitation): String = buildJsonObject {
            putJsonObject("result") {
                put("surah", recitation.surah)
                put("reciter", recitation.reciter.code)
                put("audioUrl", recitation.audioUrl)
                putJsonArray("ayahs") {
                    recitation.ayahs.forEach { ayah ->
                        addJsonObject {
                            put("key", "${ayah.key}")
                            put("from", ayah.fromMs)
                            put("to", ayah.toMs)
                        }
                    }
                }
            }
        }.toString()

        private fun key(ayah: JsonObject): AyahKey {
            val (surah, number) = ayah.getValue("key").jsonPrimitive.content.split(':').map(String::toInt)
            return AyahKey(surah, number)
        }
    }
}
