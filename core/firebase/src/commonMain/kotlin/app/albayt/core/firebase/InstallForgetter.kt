package app.albayt.core.firebase

import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlin.coroutines.cancellation.CancellationException

/**
 * Asks for what one install sent to be deleted (ADR 0039, ADR 0048). Firebase deletes an install's counts only when
 * asked from a server, so the phone asks our `forgetInstall` function, with the callable protocol over HTTPS:
 * `{"data":{"install":"…"}}`. It sends the random number Firebase gave this install and nothing else; the function
 * passes it on to Firebase and keeps nothing.
 *
 * This is the only time the app reads that number, and the only thing sent after the switch is turned off.
 */
class InstallForgetter(private val client: HttpClient, private val url: String = FORGET_URL) {

    /** True once the function has taken the request. Anything else is false, and it is asked again later. */
    suspend operator fun invoke(install: String): Boolean = try {
        val response = client.post(url) {
            contentType(ContentType.Application.Json)
            setBody("""{"data":{"install":"$install"}}""")
        }
        response.status.isSuccess()
    } catch (e: CancellationException) {
        throw e
    } catch (@Suppress("SwallowedException", "TooGenericExceptionCaught") e: Exception) {
        // No connection, or an answer that cannot be read: asked again the next time. Never a reason to stop the app.
        false
    }

    companion object {
        /** The deployed function (project quran-community-380a5, default region). */
        const val FORGET_URL = "https://us-central1-quran-community-380a5.cloudfunctions.net/forgetInstall"

        /** What Firebase gives an install: 32 letters and digits of a number written in base 16. */
        fun looksLikeAnInstall(
            text: String,
        ): Boolean = text.length == LENGTH && text.all { it in '0'..'9' || it in 'a'..'f' }

        private const val LENGTH = 32
    }
}
