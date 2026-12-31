package app.albayt.core.update

import app.albayt.core.common.DispatcherProvider
import io.ktor.client.HttpClient
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpStatusCode
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Reads the small file published beside the app file (ADR 0041) from [url]. Anything but a well-formed file, of a
 * small file's size, is the place's own fault, and is told apart from a place that could not be reached.
 */
internal class HttpReleaseFeed(
    private val client: HttpClient,
    private val url: String,
    private val dispatchers: DispatcherProvider,
) : ReleaseFeed {

    override suspend fun latest(): FeedAnswer = withContext(dispatchers.io) {
        try {
            client.prepareGet(url).execute { response ->
                val file = if (response.status == HttpStatusCode.OK) small(response)?.let(ReleaseFile::parse) else null
                file?.let(FeedAnswer::Named) ?: FeedAnswer.NotTheFile
            }
        } catch (_: IOException) {
            FeedAnswer.NoConnection
        }
    }

    /** The answer's text, read no further than a small file goes: null when there is more. */
    private suspend fun small(response: HttpResponse): String? {
        val channel = response.bodyAsChannel()
        val bytes = ByteArray(MAX_BYTES + 1)
        var size = 0
        var read = 0
        while (read >= 0 && size < bytes.size) {
            size += read
            read = channel.readAvailable(bytes, size, bytes.size - size)
        }
        return if (size > MAX_BYTES) null else bytes.decodeToString(0, size)
    }

    private companion object {
        /** The file is a few hundred bytes; an answer far larger is not it. */
        const val MAX_BYTES = 16 * 1024
    }
}
