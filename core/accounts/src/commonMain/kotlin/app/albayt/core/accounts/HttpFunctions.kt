package app.albayt.core.accounts

import app.albayt.core.common.Cause
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.utils.io.errors.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * The service's functions, asked with the callable protocol over the app's own HTTP client, as the recitation and
 * `forgetInstall` already are: `{"data":{…}}` goes out with the sign-in's pass in `Authorization`, and
 * `{"result":{…}}` or `{"error":{"status":…,"message":…}}` comes back
 * (https://firebase.google.com/docs/functions/callable-reference). So no functions library of Firebase's is in the
 * app, and a request carries exactly these two things and nothing the app did not put there (ADR 0057).
 *
 * [base] is where the functions are, without a last slash: the function's name is added to it.
 *
 * A failure is told by what is known, never guessed (docs/specs/errors.md):
 * - no answer because the request never left or was cut: no connection if the phone says it has none, else a
 *   connection lost in the middle;
 * - no answer in [patience], or an answer that is an error of the service: the service;
 * - an answer that says the request itself was wrong, or one that cannot be read: a fault of the app.
 */
internal class HttpFunctions(
    client: HttpClient,
    private val base: String,
    private val connected: suspend () -> Boolean,
    patience: Duration = PATIENCE,
    private val said: (String) -> Unit = {},
) : Functions {

    /** The app's client, with a limit on how long one request is waited for. It shares the app's connections. */
    private val client = client.config {
        install(HttpTimeout) { requestTimeoutMillis = patience.inWholeMilliseconds }
    }

    override suspend fun ask(function: String, pass: String, asked: JsonObject): Asked = try {
        val response = client.post("$base/$function") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $pass")
            setBody(buildJsonObject { put("data", asked) }.toString())
        }
        read(function, response.status, response.bodyAsText())
    } catch (@Suppress("SwallowedException") e: HttpRequestTimeoutException) {
        Asked.Failed(Cause.Service).also { said("$function: no answer in time") }
    } catch (@Suppress("SwallowedException") e: IOException) {
        // The error's own words may hold an address; the kind of failure is what is said.
        Asked.Failed(if (connected()) Cause.Lost else Cause.Offline).also { said("$function: no connection") }
    }

    private fun read(function: String, status: HttpStatusCode, body: String): Asked {
        val answer = parse(body)
        if (status.isSuccess()) {
            val result = answer?.get("result") as? JsonObject
            val done = result?.get("done") as? JsonObject
            val refused = (result?.get("refused") as? JsonPrimitive)?.takeIf { it.isString }?.content
            return when {
                done != null -> Asked.Done(done)
                refused != null -> Asked.Refused(refused)
                else -> Asked.Failed(Cause.Unexpected).also { said("$function: an answer that cannot be read") }
            }
        }
        val error = answer?.get("error") as? JsonObject
        val code = (error?.get("status") as? JsonPrimitive)?.content
        val word = (error?.get("message") as? JsonPrimitive)?.content
        // Fixed words only: the status is a number and the code one of the protocol's own.
        said("$function: answered ${status.value} ${code.orEmpty()}")
        return when (code) {
            UNAUTHENTICATED -> Asked.Unknown(noAccount = word == NO_ACCOUNT)
            INVALID_ARGUMENT -> Asked.Failed(Cause.Unexpected)
            else -> Asked.Failed(Cause.Service)
        }
    }

    private fun parse(body: String): JsonObject? = try {
        json.parseToJsonElement(body) as? JsonObject
    } catch (@Suppress("SwallowedException") e: SerializationException) {
        null
    }

    companion object {
        /** A function is given a minute by the service; a person is not asked to wait that long. */
        val PATIENCE = 30.seconds

        const val UNAUTHENTICATED = "UNAUTHENTICATED"
        const val INVALID_ARGUMENT = "INVALID_ARGUMENT"

        /** The function's fixed word for "whoever asks has no account" (`firebase/functions/src/accounts`). */
        const val NO_ACCOUNT = "NoAccount"

        private val json = Json { ignoreUnknownKeys = true }

        /** Where a project's functions of [region] answer. */
        fun addressOf(project: String, region: String = REGION): String =
            "https://$region-$project.cloudfunctions.net"

        /** Beside the database, which the owner placed in Belgium (26 December 2026). */
        const val REGION = "europe-west1"
    }
}
