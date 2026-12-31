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
        // A part the place cannot go on from is deleted, and the file is asked for whole, once, without a word.
        ask(release, part, progress) ?: ask(release, part, progress) ?: Fetched.Service
    }

    /**
     * Asks the place for what is missing of [release]'s file. Null when the place cannot go on from the [part] that
     * is here (416): the part is deleted, and the next asking starts from the file's first byte.
     *
     * A connection that fails is told from a write that fails: each is caught where it happens, never guessed
     * afterwards from the room left on the phone.
     */
    private suspend fun ask(release: AppRelease, part: File, progress: (Float) -> Unit): Fetched? {
        val have = part.length()
        if (have == release.size) return Fetched.Whole
        if (free() < release.size - have + MARGIN_BYTES) return Fetched.NoSpace
        return try {
            client.prepareGet(release.url) {
                if (have > 0) header(HttpHeaders.Range, "bytes=$have-")
            }.execute { response ->
                when (response.status) {
                    HttpStatusCode.OK -> receive(response, part, have = 0, release, progress)
                    HttpStatusCode.PartialContent -> receive(response, part, have, release, progress)
                    HttpStatusCode.RequestedRangeNotSatisfiable -> unfit(part, have)
                    // The place refuses, or is unwell. What is here of the file is still the file's: it stays.
                    else -> Fetched.Service
                }
            }
        } catch (_: IOException) {
            Fetched.NoConnection
        }
    }

    /** The place cannot go on from the [have] bytes here: they are deleted. With none here, the place is at fault. */
    private fun unfit(part: File, have: Long): Fetched? {
        if (have == 0L) return Fetched.Service
        part.delete()
        return null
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
        val out = opened(part, append = have > 0) ?: return notWritten()
        out.use {
            var read = channel.readAvailable(buffer)
            // Never past the published size: what comes after it is not the file.
            while (read >= 0 && written <= release.size) {
                currentCoroutineContext().ensureActive()
                if (!out.wrote(buffer, read)) return notWritten()
                written += read
                if (written <= release.size) progress(written.toFloat() / release.size)
                read = channel.readAvailable(buffer)
            }
        }
        return when {
            written == release.size -> Fetched.Whole
            written > release.size -> Fetched.NotTheFile.also { part.delete() }
            else -> Fetched.NoConnection
        }
    }

    private fun opened(part: File, append: Boolean): FileOutputStream? = try {
        FileOutputStream(part, append)
    } catch (_: IOException) {
        null
    }

    private fun FileOutputStream.wrote(buffer: ByteArray, count: Int): Boolean = try {
        write(buffer, 0, count)
        true
    } catch (_: IOException) {
        false
    }

    /** A write failed. On a full phone that is why; on a phone with room it is nothing the app foresaw. */
    private fun notWritten(): Fetched = if (free() < MARGIN_BYTES) Fetched.NoSpace else Fetched.NotWritten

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
