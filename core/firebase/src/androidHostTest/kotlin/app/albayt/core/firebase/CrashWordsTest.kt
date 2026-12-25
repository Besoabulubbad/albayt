package app.albayt.core.firebase

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** A crash report carries the kind of error and its place in the code, and no words (tracking plan, rule 12). */
class CrashWordsTest {

    private val cause = IllegalStateException("no ayah 2:286 in collection «ورد الصباح»")
    private val error = IllegalArgumentException("page 44 is out of range", cause)

    @Test
    fun `an error is handed on as its kind and its place in the code, without its words`() {
        val bare = wordless(error)
        assertEquals("java.lang.IllegalArgumentException", bare.message)
        assertTrue(bare.stackTrace.contentEquals(error.stackTrace))
        assertEquals("java.lang.IllegalStateException", bare.cause?.message)
        assertTrue(bare.cause!!.stackTrace.contentEquals(cause.stackTrace))
    }

    @Test
    fun `nothing the error said is left anywhere in what is handed on`() {
        val written = wordless(error).stackTraceToString()
        listOf("44", "2:286", "ورد", "range", "collection").forEach { word ->
            assertFalse(word in written, "«$word» is still in the report")
        }
    }

    @Test
    fun `an error it suppressed is not carried, at any depth`() {
        val closing = RuntimeException("while closing page 44 of «ورد الصباح»")
        error.addSuppressed(closing)
        cause.addSuppressed(RuntimeException("2:286 again"))
        val bare = wordless(error)
        assertTrue(bare.suppressed.isEmpty())
        assertTrue(bare.cause!!.suppressed.isEmpty())
        val written = bare.stackTraceToString()
        listOf("closing", "ورد", "again", "2:286").forEach { word ->
            assertFalse(word in written, "«$word» is still in the report")
        }
    }

    @Test
    fun `an error that names itself as its cause, or a long chain of causes, still ends`() {
        var chain: Throwable = RuntimeException("first")
        repeat(40) { chain = RuntimeException("page $it", chain) }
        var depth = 0
        var at: Throwable? = wordless(chain)
        while (at != null) {
            depth++
            at = at.cause
        }
        assertTrue(depth <= 9)
    }

    @Test
    fun `the app's crash is passed on to what handled crashes before, once`() {
        val seen = mutableListOf<Throwable>()
        val handler = WithoutWords { _, passed -> seen += passed }
        val thread = Thread.currentThread()
        handler.uncaughtException(thread, error)
        assertEquals(1, seen.size)
        assertTrue(seen.single() is Wordless)
        assertSame(error.stackTrace.first(), seen.single().stackTrace.first())
    }
}
