package app.albayt.buildlogic.release

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File
import java.security.MessageDigest

/**
 * Writes `latest.json`, the small file published beside the app file (ADR 0041). The app reads it to learn of a
 * newer version, fetches the file at [url], and installs it only if its size and SHA-256 are the ones written here.
 * The shape is the one `core:update`'s `ReleaseFile` reads; a field is only ever added, never changed.
 *
 * A version that holds the live of one house says `earlyOnly` (ADR 0059). The app passes that over; `promote.sh`
 * reads it, and keeps such a version in the earlier place. Every other version's file is without it.
 */
object ReleaseFile {

    @Suppress("LongParameterList") // one value for each field of the file
    fun write(
        version: ReleaseVersion,
        url: String,
        app: File,
        notes: String,
        lowestAllowed: ReleaseVersion,
        minSdk: Int,
        earlyOnly: Boolean = false,
        notesInEnglish: String = "",
    ): String {
        require(url.startsWith("https://")) { "The app file is fetched over HTTPS only: $url" }
        require(lowestAllowed.code <= version.code) {
            "The lowest version still allowed (${lowestAllowed.name}) is later than the version itself (${version.name})"
        }
        return buildJsonObject {
            put("versionCode", version.code)
            put("versionName", version.name)
            put("url", url)
            put("size", app.length())
            put("sha256", sha256(app))
            put("notes", notes)
            put("lowestAllowed", lowestAllowed.code)
            put("minSdk", minSdk)
            if (earlyOnly) put("earlyOnly", true)
            if (notesInEnglish.isNotBlank()) put("notesEnglish", notesInEnglish)
        }.toString()
    }

    fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(BUFFER)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private const val BUFFER = 64 * 1024
}
