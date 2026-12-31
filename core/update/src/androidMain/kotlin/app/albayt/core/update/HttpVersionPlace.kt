package app.albayt.core.update

import app.albayt.core.common.DispatcherProvider
import app.albayt.core.platform.AppRelease
import io.ktor.client.HttpClient

/**
 * Reads the small file of one version at that version's own address (ADR 0049): [address] with [VERSION] in the
 * place of the version's name. The name is made from the version's number, as the build makes the number from the
 * name (ADR 0041: `major × 1 000 000 + minor × 1 000 + patch`).
 */
internal class HttpVersionPlace(
    private val client: HttpClient,
    private val address: String,
    private val dispatchers: DispatcherProvider,
) : VersionPlace {

    override suspend fun version(code: Int): AppRelease? {
        val answer = HttpReleaseFeed(client, address.replace(VERSION, nameOf(code)), dispatchers).latest()
        return (answer as? FeedAnswer.Named)?.release
    }

    private fun nameOf(code: Int): String = "${code / MAJOR}.${code % MAJOR / MINOR}.${code % MINOR}"

    internal companion object {
        /** Where the version's name goes in the address. */
        const val VERSION = "{version}"
        private const val MAJOR = 1_000_000
        private const val MINOR = 1_000
    }
}
