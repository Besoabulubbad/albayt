package app.albayt.core.update

import app.albayt.core.common.DispatcherProvider
import app.albayt.core.platform.AppRelease
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest

/** Whether an app file is signed by the same key as the app that is running. */
internal fun interface SameSigner {
    fun signed(file: File): Boolean
}

/**
 * The app file in the app's own folder (ADR 0041). While it is fetched it is `albayt-<code>.apk.part`; it becomes
 * `albayt-<code>.apk` only after it passed its checks, so a file under that name is always one that may be installed.
 *
 * A fetch goes on from the bytes already here (an HTTP range), so a cut download resumes and ends in the same file.
 */
internal class PhoneAppFile(
    private val client: HttpClient,
    private val folder: File,
    private val sameSigner: SameSigner,
    private val dispatchers: DispatcherProvider,
    /** The room left on the phone, in bytes. */
    private val free: () -> Long = { folder.usableSpace },
) : AppFile {

    /** The checked file of [release]. */
    fun checked(release: AppRelease) = File(folder, "albayt-${release.version.code}.apk")

    private fun part(release: AppRelease) = File(folder, "albayt-${release.version.code}.apk.part")

    override suspend fun ready(release: AppRelease): Boolean = withContext(dispatchers.io) {
        checked(release).let { it.exists() && it.length() == release.size }
    }

    override suspend fun fetch(release: AppRelease, progress: (Float) -> Unit): Fetched = withContext(dispatchers.io) {
        folder.mkdirs()
        val part = part(release)
        // More than the whole file cannot be a part of it: start over.
        if (part.length() > release.size) part.delete()
        val have = part.length()
        if (have == release.size) return@withContext Fetched.Whole
        if (free() < release.size - have + MARGIN_BYTES) return@withContext Fetched.NoSpace
        try {
            client.prepareGet(release.url) {
                if (have > 0) header(HttpHeaders.Range, "bytes=$have-")
            }.execute { response ->
                when (response.status) {
                    HttpStatusCode.OK -> receive(response, part, have = 0, release, progress)
                    HttpStatusCode.PartialContent -> receive(response, part, have, release, progress)
                    else -> {
                        // The part does not fit the file (416), or the place is unwell: start over next time.
                        part.delete()
                        Fetched.NoConnection
                    }
                }
            }
        } catch (_: IOException) {
            if (free() < MARGIN_BYTES) Fetched.NoSpace else Fetched.NoConnection
        }
    }

    /** Writes the answer after the [have] bytes already here, until the file is whole or the connection ends. */
    private suspend fun receive(
        response: HttpResponse,
        part: File,
        have: Long,
        release: AppRelease,
        progress: (Float) -> Unit,
    ): Fetched {
        val channel = response.bodyAsChannel()
        val buffer = ByteArray(BUFFER_BYTES)
        var written = have
        FileOutputStream(part, have > 0).use { out ->
            var read = channel.readAvailable(buffer)
            // Never past the published size: what comes after it is not the file.
            while (read >= 0 && written <= release.size) {
                currentCoroutineContext().ensureActive()
                out.write(buffer, 0, read)
                written += read
                if (written <= release.size) progress(written.toFloat() / release.size)
                read = channel.readAvailable(buffer)
            }
        }
        return if (written == release.size) Fetched.Whole else Fetched.NoConnection
    }

    override suspend fun check(release: AppRelease): Boolean = withContext(dispatchers.io) {
        val part = part(release)
        val passes = part.exists() &&
            part.length() == release.size &&
            sha256(part) == release.sha256 &&
            sameSigner.signed(part)
        if (passes) {
            checked(release).delete()
            check(part.renameTo(checked(release))) { "The checked app file could not be kept" }
        } else {
            part.delete()
        }
        passes
    }

    override suspend fun clear(keep: AppRelease?) = withContext(dispatchers.io) {
        val kept = keep?.let { setOf(checked(it).name, part(it).name) }.orEmpty()
        folder.listFiles { file -> file.name.startsWith("albayt-") && file.name !in kept }?.forEach { it.delete() }
        Unit
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(BUFFER_BYTES)
        file.inputStream().use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { byte ->
            HEX[(byte.toInt() shr NIBBLE) and LOW].toString() + HEX[byte.toInt() and LOW]
        }
    }

    private companion object {
        const val BUFFER_BYTES = 64 * 1024

        /** Room left on the phone beyond the file itself. */
        const val MARGIN_BYTES = 8L * 1024 * 1024
        const val HEX = "0123456789abcdef"
        const val NIBBLE = 4
        const val LOW = 0x0F
    }
}
