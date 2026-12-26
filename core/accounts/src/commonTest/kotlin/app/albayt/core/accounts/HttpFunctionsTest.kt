package app.albayt.core.accounts

import app.albayt.core.common.Cause
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.utils.io.errors.IOException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

/**
 * The requests to the functions as they leave the phone and as their answers are read (the callable protocol,
 * https://firebase.google.com/docs/functions/callable-reference).
 */
class HttpFunctionsTest {

    private val asked = buildJsonObject {
        put("ask", "name")
        put("name", "سلمى")
    }

    private fun functions(
        connected: Boolean = true,
        said: (String) -> Unit = {},
        answer: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ) = HttpFunctions(HttpClient(MockEngine(answer)), BASE, { connected }, 200.milliseconds, said)

    private suspend fun answered(status: HttpStatusCode, body: String, connected: Boolean = true): Asked =
        functions(connected) { respond(body, status) }.ask("account", "the-pass", asked)

    @Test
    fun a_request_carries_the_pass_and_what_is_asked_and_nothing_else_of_the_phone() = runTest {
        var sent: HttpRequestData? = null
        var body = ""
        val functions = functions {
            sent = it
            body = it.body.toByteArray().decodeToString()
            respond("""{"result":{"done":{}}}""")
        }
        functions.ask("account", "the-pass", asked)
        val request = checkNotNull(sent)
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("$BASE/account", request.url.toString())
        assertEquals("Bearer the-pass", request.headers[HttpHeaders.Authorization])
        assertEquals("""{"data":{"ask":"name","name":"سلمى"}}""", body)
        // Nothing a library of Firebase's would add by itself: no install's number, no messaging address.
        val names = request.headers.names().map(String::lowercase)
        val firebases = listOf("firebase", "x-firebase", "x-goog")
        assertTrue(names.none { name -> firebases.any(name::startsWith) }, "$names")
    }

    @Test
    fun a_granted_request_and_a_refused_one_are_told_apart_by_the_functions_own_words() = runTest {
        val done = answered(HttpStatusCode.OK, """{"result":{"done":{"account":{"number":"48217730"}}}}""")
        assertEquals(JsonPrimitive("48217730"), (assertIs<Asked.Done>(done).given["account"] as JsonObject)["number"])
        val refused = answered(HttpStatusCode.OK, """{"result":{"refused":"NameTooShort"}}""")
        assertEquals("NameTooShort", assertIs<Asked.Refused>(refused).why)
    }

    @Test
    fun a_pass_the_function_does_not_take_says_whether_its_person_is_gone() = runTest {
        val refused = """{"error":{"message":"WORD","status":"UNAUTHENTICATED"}}"""
        val gone = answered(HttpStatusCode.Unauthorized, refused.replace("WORD", "NoAccount"))
        assertTrue(assertIs<Asked.Unknown>(gone).noAccount)
        val stale = answered(HttpStatusCode.Unauthorized, refused.replace("WORD", "Unauthenticated"))
        assertEquals(false, assertIs<Asked.Unknown>(stale).noAccount)
    }

    @Test
    fun an_error_is_the_services_unless_the_function_says_the_request_itself_was_wrong() = runTest {
        val wrong = """{"error":{"message":"Ask","status":"INVALID_ARGUMENT"}}"""
        assertEquals(Asked.Failed(Cause.Unexpected), answered(HttpStatusCode.BadRequest, wrong))
        val services = listOf(
            HttpStatusCode.InternalServerError to """{"error":{"message":"Unexpected","status":"INTERNAL"}}""",
            HttpStatusCode.ServiceUnavailable to """{"error":{"message":"NoNumber","status":"UNAVAILABLE"}}""",
            HttpStatusCode.TooManyRequests to """{"error":{"message":"TooMany","status":"RESOURCE_EXHAUSTED"}}""",
            // A function that is not deployed, or one the project does not let be called: no words of ours at all.
            HttpStatusCode.NotFound to "<html>Page not found</html>",
            HttpStatusCode.Forbidden to "<html>Forbidden</html>",
            HttpStatusCode.Unauthorized to "<html>Unauthorized</html>",
            HttpStatusCode.BadGateway to "",
        )
        for ((status, body) in services) assertEquals(Asked.Failed(Cause.Service), answered(status, body), "$status")
    }

    @Test
    fun an_answer_that_cannot_be_read_is_a_fault_of_the_app() = runTest {
        val unreadable =
            listOf("", "not json", "[]", """{"result":{}}""", """{"result":{"refused":7}}""", """{"result":"done"}""")
        for (body in unreadable) {
            assertEquals(Asked.Failed(Cause.Unexpected), answered(HttpStatusCode.OK, body), body)
        }
    }

    @Test
    fun a_request_that_never_arrives_is_no_connection_or_a_connection_lost_by_the_phones_own_word() = runTest {
        val said = ArrayList<String>()
        suspend fun cut(connected: Boolean): Asked =
            functions(connected, said::add) { throw IOException("203.0.113.7 refused") }.ask("account", "p", asked)
        assertEquals(Asked.Failed(Cause.Offline), cut(connected = false))
        assertEquals(Asked.Failed(Cause.Lost), cut(connected = true))
        // What is said in the phone's log is the kind: never the error's own words, which may hold an address.
        assertTrue(said.isNotEmpty() && said.none { "203" in it }, "$said")
    }

    @Test
    fun a_service_that_does_not_answer_in_time_is_the_service() = runTest {
        val silent = functions { awaitCancellation() }
        assertEquals(Asked.Failed(Cause.Service), silent.ask("account", "p", asked))
    }

    @Test
    fun what_is_said_of_an_answer_is_its_number_and_the_protocols_code_and_nothing_of_the_person() = runTest {
        val said = ArrayList<String>()
        functions(said = said::add) {
            respond("""{"error":{"message":"NoAccount","status":"UNAUTHENTICATED"}}""", HttpStatusCode.Unauthorized)
        }.ask("account", "the-pass", asked)
        assertEquals(listOf("account: answered 401 UNAUTHENTICATED"), said)
    }

    @Test
    fun the_functions_address_is_made_from_the_projects_id_and_belgium() {
        assertEquals("https://europe-west1-some-project.cloudfunctions.net", HttpFunctions.addressOf("some-project"))
    }

    private companion object {
        const val BASE = "https://europe-west1-demo.cloudfunctions.net"
    }
}
