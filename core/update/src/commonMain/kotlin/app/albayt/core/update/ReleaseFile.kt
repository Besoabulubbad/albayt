package app.albayt.core.update

import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppVersion
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put

/**
 * The small file published beside the app file (ADR 0041), `latest.json`:
 *
 * ```json
 * { "versionCode": 1001, "versionName": "0.1.1", "url": "https://…/albayt-0.1.1.apk",
 *   "size": 8412345, "sha256": "…64 hex…", "notes": "…", "lowestAllowed": 1000, "minSdk": 26 }
 * ```
 *
 * `minSdk` may be left out (any Android), and so may `notesEnglish`, the same line for a reader of English. A field
 * this version does not know is passed over, so a later version of the file can say more.
 *
 * It is also how the app remembers the last version it learned of. A file that does not hold every field, in its
 * right form, is no file: [parse] returns null, and nothing is offered from it.
 */
object ReleaseFile {

    fun parse(text: String): AppRelease? = runCatching {
        val file = Json.parseToJsonElement(text).jsonObject
        AppRelease(
            version = AppVersion(file.value("versionCode").int, file.text("versionName")),
            url = file.text("url"),
            size = file.value("size").long,
            sha256 = file.text("sha256").lowercase(),
            notes = file.text("notes"),
            lowestAllowed = file.value("lowestAllowed").int,
            minSdk = if ("minSdk" in file) file.value("minSdk").int else 0,
            notesInEnglish = if (ENGLISH in file) file.text(ENGLISH) else "",
        )
    }.getOrNull()?.takeIf(::wellFormed)

    fun write(release: AppRelease): String = buildJsonObject {
        put("versionCode", release.version.code)
        put("versionName", release.version.name)
        put("url", release.url)
        put("size", release.size)
        put("sha256", release.sha256)
        put("notes", release.notes)
        put("lowestAllowed", release.lowestAllowed)
        put("minSdk", release.minSdk)
        if (release.notesInEnglish.isNotEmpty()) put(ENGLISH, release.notesInEnglish)
    }.toString()

    /** The app file is fetched over HTTPS only, and its checksum is a whole SHA-256. */
    private fun wellFormed(release: AppRelease): Boolean =
        release.version.code > 0 &&
            release.version.name.isNotBlank() &&
            release.url.startsWith("https://") &&
            release.size > 0 &&
            SHA_256.matches(release.sha256) &&
            release.lowestAllowed in 0..release.version.code &&
            release.minSdk >= 0

    private fun JsonObject.value(key: String): JsonPrimitive =
        (getValue(key) as JsonPrimitive).also { require(!it.isString) { "$key is not a number" } }

    private fun JsonObject.text(key: String): String =
        (getValue(key) as JsonPrimitive).also { require(it.isString) { "$key is not text" } }.content

    /** The version's line in English; a file may be without it. */
    private const val ENGLISH = "notesEnglish"

    private val SHA_256 = Regex("[0-9a-f]{64}")
}
