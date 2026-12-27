package app.albayt.core.accounts

import app.albayt.core.live.LiveId
import app.albayt.core.realtime.InVoice
import app.albayt.core.realtime.SentOut
import app.albayt.core.realtime.VoiceName
import app.albayt.core.realtime.VoiceRoom
import app.albayt.core.realtime.VoiceState
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.time.Duration.Companion.milliseconds

/**
 * The program beside the voice server (ADR 0059), standing in for itself in the emulators: it says that it is there,
 * and answers each of the service's orders as [answer] says. It holds no voice server: of a room it keeps the word
 * alone, which is what a phone in the room is told ([soundOf]). It reads and writes as the administrator; what the
 * real program may do is tried from outside (`firebase/functions/emulator/voice-orders.test.ts`).
 */
internal class MadeUpMac(private val http: HttpClient, private val scope: CoroutineScope) {
    class Order(val kind: String, val room: String, val word: Long?)

    /** Every order it was given, in the order it met them. */
    val orders = CopyOnWriteArrayList<Order>()
    var answer: (Order) -> String = { "Done" }

    /** Whether the service hears from it. */
    @Volatile
    var there = true
        private set

    private val words = MutableStateFlow(emptyMap<String, Long>())
    private val closed = MutableStateFlow(emptySet<String>())
    private val met = HashSet<String>()

    suspend fun start() {
        hearing(System.currentTimeMillis())
        scope.launch {
            var saidAt = System.currentTimeMillis()
            while (true) {
                try {
                    if (there && System.currentTimeMillis() - saidAt > SAYS_SO_MS) {
                        saidAt = System.currentTimeMillis()
                        hearing(saidAt)
                    }
                    round()
                } catch (@Suppress("SwallowedException") e: java.io.IOException) {
                    // The emulator did not take the connection: asked again at the next round.
                }
                delay(EVERY)
            }
        }
    }

    /** The Mac is gone: the service has not heard from it for a long while. */
    suspend fun leaves() {
        there = false
        hearing(1)
    }

    /**
     * The sound of [live]'s room as a phone in it is told of it, while [joined] says it is in: the state's number is
     * the room's word.
     */
    fun soundOf(live: StateFlow<LiveId?>): StateFlow<VoiceState> = combine(live, words, closed) { id, words, closed ->
        when (id?.value) {
            null -> VoiceState.Left
            in closed -> VoiceState.Out(VoiceRoom.OfLive(id), SentOut.Closed)
            else -> VoiceState.In(
                VoiceRoom.OfLive(id),
                InVoice(VoiceName("me"), emptySet(), hasLeave = false, microphoneOpen = false, words[id.value]),
            )
        }
    }.stateIn(scope, SharingStarted.Eagerly, VoiceState.Left)

    private suspend fun hearing(at: Long) {
        written("private/voice", """{"fields":{"heard":{"integerValue":"$at"},"since":{"integerValue":"1"}}}""")
    }

    private suspend fun round() {
        val asked = http.post("$DOCUMENTS:runQuery") {
            header(HttpHeaders.Authorization, ADMINISTRATOR)
            contentType(ContentType.Application.Json)
            setBody("""{"structuredQuery":{"from":[{"collectionId":"voiceOrders"}]}}""")
        }
        if (!asked.status.isSuccess()) return
        for (row in Json.parseToJsonElement(asked.bodyAsText()).jsonArray) {
            val document = row.jsonObject["document"]?.jsonObject ?: continue
            val number = (document.getValue("name") as JsonPrimitive).content.substringAfterLast('/')
            if (met.add(number)) carryOut(number, document.getValue("fields").jsonObject)
        }
    }

    private suspend fun carryOut(number: String, fields: JsonObject) {
        fun word(field: String, kind: String) = (fields[field]?.jsonObject?.get(kind) as? JsonPrimitive)?.content
        if (word("answer", "stringValue") != null) return
        val order = Order(
            kind = word("kind", "stringValue").orEmpty(),
            room = word("room", "stringValue").orEmpty(),
            word = word("word", "integerValue")?.toLong(),
        )
        orders += order
        val said = answer(order)
        if (said == "Done") {
            if (order.kind == "CloseRoom") closed.update { it + order.room }
            if (order.word != null) words.update { it + (order.room to order.word) }
        }
        written(
            "voiceOrders/$number?updateMask.fieldPaths=answer&currentDocument.exists=true",
            """{"fields":{"answer":{"stringValue":"$said"}}}""",
        )
    }

    private suspend fun written(path: String, body: String): HttpResponse = http.patch("$DOCUMENTS/$path") {
        header(HttpHeaders.Authorization, ADMINISTRATOR)
        contentType(ContentType.Application.Json)
        setBody(body)
    }

    private companion object {
        const val DOCUMENTS = "http://127.0.0.1:8180/v1/projects/$PROJECT/databases/(default)/documents"
        const val ADMINISTRATOR = "Bearer owner"
        const val SAYS_SO_MS = 20_000L
        val EVERY = 20.milliseconds
    }
}
