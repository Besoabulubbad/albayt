package app.albayt.buildlogic.release

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** A release's version, and the small file that describes it (ADR 0041). */
class ReleaseVersionTest {

    @Test
    fun `a version's number grows whenever the version does`() {
        val inOrder = listOf("0.0.1", "0.0.2", "0.1.0", "0.1.1", "0.2.0", "0.10.0", "1.0.0", "1.0.999", "1.1.0", "2.0.0")
        val codes = inOrder.map { ReleaseVersion.parse(it).code }
        assertEquals(codes.sorted(), codes)
        assertEquals(codes.size, codes.toSet().size)
        assertEquals(1_000, ReleaseVersion.parse("0.1.0").code)
        assertEquals(1_001, ReleaseVersion.parse("0.1.1").code)
        assertEquals(1_002_003, ReleaseVersion.parse("1.2.3").code)
        assertEquals("1.2.3", ReleaseVersion.parse(" 1.2.3 ").name)
    }

    @Test
    fun `a developer's build is older than every release`() {
        assertTrue(ReleaseVersion.Development.code < ReleaseVersion.parse("0.1.0").code)
        assertTrue(ReleaseVersion.Development.code > 0, "Android needs a number above nothing")
    }

    @Test
    fun `what is not a version fails the build`() {
        listOf("", "1", "1.2", "v1.2.3", "1.2.3-beta", "1.2.x", "0.0.0", "1.1000.0", "1.0.1000", "2100.0.0").forEach {
            assertFailsWith<IllegalArgumentException>(it) { ReleaseVersion.parse(it) }
        }
    }

    @Test
    fun `the small file describes the app file it stands beside`() {
        val app = File.createTempFile("albayt", ".apk").apply {
            deleteOnExit()
            writeBytes(ByteArray(3) { it.toByte() })
        }
        val text = ReleaseFile.write(
            version = ReleaseVersion.parse("0.1.1"),
            url = "https://example.org/v0.1.1/albayt.apk",
            app = app,
            notes = "صفحة القمر",
            lowestAllowed = ReleaseVersion.parse("0.1.0"),
            minSdk = 26,
        )
        val file = Json.parseToJsonElement(text).jsonObject
        // The names and the kinds `core:update` reads: change one here and there, never one alone.
        assertEquals(
            setOf("versionCode", "versionName", "url", "size", "sha256", "notes", "lowestAllowed", "minSdk"),
            file.keys,
        )
        assertEquals(1_001, file.getValue("versionCode").jsonPrimitive.int)
        assertEquals("0.1.1", file.getValue("versionName").jsonPrimitive.content)
        assertEquals(3L, file.getValue("size").jsonPrimitive.long)
        // SHA-256 of the three bytes 00 01 02.
        assertEquals(
            "ae4b3280e56e2faf83f414a6e3dabe9d5fbe18976544c05fed121accb85b53fc",
            file.getValue("sha256").jsonPrimitive.content,
        )
        assertEquals(1_000, file.getValue("lowestAllowed").jsonPrimitive.int)
        assertEquals(26, file.getValue("minSdk").jsonPrimitive.int)
    }

    @Test
    fun `a version's line is written in English too when it has one`() {
        val app = File.createTempFile("albayt", ".apk").apply { deleteOnExit() }
        val version = ReleaseVersion.parse("0.1.1")
        val text = ReleaseFile.write(
            version, "https://example.org/a.apk", app, "صفحة القمر", version, 26, notesInEnglish = "The moon's page",
        )
        assertEquals(
            "The moon's page",
            Json.parseToJsonElement(text).jsonObject.getValue("notesEnglish").jsonPrimitive.content,
        )
    }

    @Test
    fun `a version with the live of one house says that it is for the earlier place alone`() {
        val app = File.createTempFile("albayt", ".apk").apply {
            deleteOnExit()
            writeBytes(ByteArray(1))
        }
        val version = ReleaseVersion.parse("0.1.1")
        val text = ReleaseFile.write(version, "https://example.org/a.apk", app, "", version, 26, earlyOnly = true)
        // Written this way, with no space: `promote.sh` reads it (docs/guides/release.md).
        assertTrue("\"earlyOnly\":true" in text, text)
        assertTrue("earlyOnly" !in ReleaseFile.write(version, "https://example.org/a.apk", app, "", version, 26))
    }

    @Test
    fun `a file that would lock everyone out or be fetched in the clear is refused`() {
        val app = File.createTempFile("albayt", ".apk").apply {
            deleteOnExit()
            writeBytes(ByteArray(1))
        }
        val version = ReleaseVersion.parse("0.1.1")
        assertFailsWith<IllegalArgumentException> {
            ReleaseFile.write(version, "https://example.org/a.apk", app, "", ReleaseVersion.parse("0.1.2"), 26)
        }
        assertFailsWith<IllegalArgumentException> {
            ReleaseFile.write(version, "http://example.org/a.apk", app, "", version, 26)
        }
    }
}
