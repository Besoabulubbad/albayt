package app.albayt.tooling.konsist

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The app has one name (ADR 0037): «البيت», and `albayt` in code. Its earlier names may appear only where history is
 * kept. Every tracked file is read, and its path too.
 */
class NamesTest {

    @Test
    fun `no earlier name of the app outside history`() {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }
            .first { File(it, "settings.gradle.kts").exists() }
        val tracked = ProcessBuilder("git", "ls-files", "-z").directory(root).start()
            .inputStream.readBytes().toString(Charsets.UTF_8)
            .split('\u0000').filter { it.isNotEmpty() }
        assertTrue(tracked.size > MANY_FILES, "git listed only ${tracked.size} files")

        val found = tracked.filterNot(::isHistory).flatMap { path ->
            val inPath = EARLIER.filter { path.lowercase().contains(it) }.map { "$path: in its path" }
            val file = File(root, path)
            val bytes = if (file.isFile) file.readBytes() else ByteArray(0)
            val text = if (bytes.contains(0)) "" else bytes.toString(Charsets.UTF_8).replace(KEPT, "").lowercase()
            inPath + EARLIER.filter { text.contains(it) }.map { "$path: in its text" }
        }
        assertTrue(found.isEmpty(), "An earlier name of the app (ADR 0037):\n" + found.joinToString("\n"))
    }

    /** The decisions, the requests to the designer, and the content as it was delivered with the earlier designs. */
    private fun isHistory(path: String) = path.startsWith("docs/adr/") ||
        path == "docs/design-requests.md" ||
        path.startsWith("design/data/")

    private companion object {
        const val MANY_FILES = 500

        // Written in two halves, so that this file does not hold the names it forbids.
        val EARLIER = listOf(
            "quran" + "community",
            "quran-" + "community",
            "al" + "moflihon",
            "al" + "muflihun",
            "مجتمع" + " القرآن",
            "المفل" + "حون",
        )

        /** The Firebase project's id cannot be renamed (ADR 0037). */
        const val KEPT = "quran-" + "community-380a5"
    }
}
