package app.qurancommunity.core.audio

import app.qurancommunity.core.common.AppError
import app.qurancommunity.core.common.AppResult
import app.qurancommunity.core.model.AyahKey
import app.qurancommunity.core.model.AyahTiming
import app.qurancommunity.core.model.SurahRecitation
import app.qurancommunity.core.model.WordTiming
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.utils.io.errors.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

/**
 * Recitations through our `recitation` Cloud Function (ADR 0007), called with the callable protocol over HTTPS: the
 * request is `{"data":{"surah":n}}` and the answer `{"result":{...}}`. The function holds the Quran Foundation
 * credentials; the app sends nothing but the surah number. Each surah is fetched once per app run.
 */
internal class FunctionRecitationSource(
    private val client: HttpClient,
    private val url: String = RECITATION_URL,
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
        val response = client.post(url) {
            contentType(ContentType.Application.Json)
            setBody("""{"data":{"surah":$surah}}""")
        }
        if (response.status.isSuccess()) {
            AppResult.Success(response.bodyAsText().also { parse(it) })
        } else {
            AppResult.Failure(AppError.Remote(response.status.value))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (@Suppress("SwallowedException") e: IOException) { // no connection: said as Offline, not a fault
        AppResult.Failure(AppError.Offline)
    } catch (e: IllegalArgumentException) {
        AppResult.Failure(AppError.Unexpected(e)) // an answer that is not a recitation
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
            )
        }

        private fun key(ayah: JsonObject): AyahKey {
            val (surah, number) = ayah.getValue("key").jsonPrimitive.content.split(':').map(String::toInt)
            return AyahKey(surah, number)
        }
    }
}
