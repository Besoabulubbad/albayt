package app.albayt.buildlogic.quran

import java.io.File
import java.sql.DriverManager
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Builds the database from the real committed sources and checks what the app relies on. */
class QuranDatabaseBuilderTest {

    private val sources = File(System.getProperty("albayt.quranSources"))
    private val db: File by lazy {
        createTempDirectory("quran").toFile()
            .also { folder -> Runtime.getRuntime().addShutdownHook(Thread { folder.deleteRecursively() }) }
            .resolve("quran.db").also { out ->
            QuranDatabaseBuilder.build(
                QuranDatabaseBuilder.Sources(
                    tanzil = sources.resolve("quran-simple.txt"),
                    layout = sources.resolve("qpc-v1-15-lines.db"),
                    glyphWords = sources.resolve("qpc-v1-glyph-codes-wbw.json"),
                    textWords = sources.resolve("digital-khatt-v2.db"),
                    metadata = sources.resolve("quran-data.js"),
                    roots = sources.resolve("word-root.db"),
                    lemmas = sources.resolve("word-lemma.db"),
                    stems = sources.resolve("word-stem.db"),
                ),
                out,
            )
        }
    }

    private fun scalar(sql: String): String = DriverManager.getConnection("jdbc:sqlite:${db.absolutePath}").use { c ->
        c.createStatement().use { s -> s.executeQuery(sql).use { rs -> rs.next(); rs.getString(1) } }
    }

    @Test
    fun `counts match the printed mushaf`() {
        assertEquals("604", scalar("SELECT COUNT(DISTINCT page) FROM line"))
        assertEquals("6236", scalar("SELECT COUNT(*) FROM ayah"))
        assertEquals("6236", scalar("SELECT COUNT(*) FROM word WHERE is_end = 1"))
        assertEquals("77432", scalar("SELECT COUNT(*) FROM word WHERE is_end = 0"))
        assertEquals("114", scalar("SELECT COUNT(*) FROM line WHERE kind = 'surah'"))
    }

    @Test
    fun `known positions are where the print puts them`() {
        assertEquals("1", scalar("SELECT page FROM ayah WHERE surah = 1 AND ayah = 1"))
        assertEquals("2", scalar("SELECT page FROM ayah WHERE surah = 2 AND ayah = 1"))
        assertEquals("42", scalar("SELECT page FROM ayah WHERE surah = 2 AND ayah = 255"))
        assertEquals("604", scalar("SELECT page FROM ayah WHERE surah = 114 AND ayah = 1"))
    }

    @Test
    fun `the lines are those of the 1405H print`() {
        fun lastWord(page: Int, line: Int) =
            scalar("SELECT surah || ':' || ayah || ':' || position FROM word WHERE page = $page AND line = $line ORDER BY id DESC LIMIT 1")
        // Lines that 1421H and 1441H break elsewhere, as Quran.com's 1405H Mushaf ends them (22 December 2026).
        assertEquals("10:2:14", lastWord(208, 3))
        assertEquals("10:4:16", lastWord(208, 9))
        assertEquals("54:51:2", lastWord(531, 1))
        assertEquals("55:16:5", lastWord(531, 15))
        assertEquals("8820", scalar("SELECT COUNT(*) FROM line WHERE kind = 'ayah'"))
    }

    @Test
    fun `each page draws its font's glyphs once and in order, and page 254 is corrected`() {
        // 13:37 «بَعْدَ مَا» is one glyph in print: it stays on the first word, and the page ends at the mark of 13:42.
        assertEquals("FB8F", scalar("SELECT printf('%X', unicode(glyph)) FROM word WHERE surah = 13 AND ayah = 37 AND position = 8"))
        assertEquals("", scalar("SELECT glyph FROM word WHERE surah = 13 AND ayah = 37 AND position = 9"))
        assertEquals("FB90", scalar("SELECT printf('%X', unicode(glyph)) FROM word WHERE surah = 13 AND ayah = 37 AND position = 10"))
        assertEquals("FC14", scalar("SELECT printf('%X', unicode(glyph)) FROM word WHERE surah = 13 AND ayah = 42 AND is_end = 1"))
        assertEquals("1", scalar("SELECT COUNT(*) FROM word WHERE glyph = ''"))
        assertEquals("604", scalar("SELECT COUNT(DISTINCT page) FROM word WHERE unicode(glyph) = ${0xFB51}"))
    }

    @Test
    fun `a shifted or repeated glyph fails the build`() {
        val shipped = PageGlyphs.read(sources.resolve("qpc-v1-glyph-codes-wbw.json"))
        val pages = DriverManager.getConnection("jdbc:sqlite:${db.absolutePath}").use { c ->
            c.createStatement().executeQuery("SELECT id, page FROM word").use { rs ->
                buildMap { while (rs.next()) put(rs.getInt(1), rs.getInt(2)) }
            }
        }
        val printed = PageGlyphs.corrected(shipped, pages::getValue)
        PageGlyphs.validate(printed, pages::getValue)
        assertFailsWith<IllegalStateException>("as shipped") { PageGlyphs.validate(shipped, pages::getValue) }
        val repeated = printed.map { if (it.id == 5000) it.copy(codes = printed[4998].codes) else it }
        assertFailsWith<IllegalStateException>("a neighbour's glyph") { PageGlyphs.validate(repeated, pages::getValue) }
        assertFailsWith<IllegalStateException>("corrected twice") { PageGlyphs.corrected(printed, pages::getValue) }
    }

    @Test
    fun `every word's text is copied byte for byte from its source`() {
        val attach = "ATTACH '${sources.resolve("digital-khatt-v2.db").absolutePath}' AS t"
        DriverManager.getConnection("jdbc:sqlite:${db.absolutePath}").use { c ->
            c.createStatement().use { s ->
                s.execute(attach)
                val sql = "SELECT COUNT(*) FROM word w JOIN t.words tw ON tw.id = w.id " +
                    "WHERE w.text = tw.text AND w.surah = tw.surah AND w.ayah = tw.ayah"
                s.executeQuery(sql).use { rs ->
                    rs.next()
                    assertEquals(83668, rs.getInt(1))
                }
            }
        }
    }

    @Test
    fun `surahs, quarters and sajdas come from Tanzil's metadata`() {
        assertEquals("114", scalar("SELECT COUNT(*) FROM surah"))
        assertEquals("6236", scalar("SELECT SUM(ayahs) FROM surah"))
        assertEquals("286|medinan|87", scalar("SELECT ayahs || '|' || place || '|' || revelation_order FROM surah WHERE number = 2"))
        assertEquals("240", scalar("SELECT COUNT(*) FROM quarter"))
        assertEquals("2:142", scalar("SELECT surah || ':' || ayah FROM quarter WHERE number = 9")) // juz 2
        assertEquals("15", scalar("SELECT COUNT(*) FROM sajda"))
        assertEquals("0", scalar("SELECT COUNT(*) FROM pragma_table_info('sajda') WHERE name = 'kind'"))
    }

    @Test
    fun `repeated phrases are found from the text alone`() {
        assertEquals("2181", scalar("SELECT COUNT(DISTINCT phrase) FROM phrase_place"))
        assertEquals("6459", scalar("SELECT COUNT(*) FROM phrase_place"))
        assertEquals("24", scalar("SELECT MAX(last_word - first_word + 1) FROM phrase_place"))
        assertEquals("0", scalar("SELECT COUNT(*) FROM (SELECT phrase FROM phrase_place GROUP BY phrase HAVING COUNT(DISTINCT surah * 1000 + ayah) < 2)"))
        assertEquals("89", scalar("SELECT MAX(n) FROM (SELECT COUNT(*) n FROM phrase_place GROUP BY phrase)"))
    }

    @Test
    fun `each word carries its root, lemma and stem`() {
        assertEquals("1642", scalar("SELECT COUNT(*) FROM root"))
        assertEquals("50297", scalar("SELECT COUNT(root) FROM word")) // one extra link dropped
        assertEquals("73630", scalar("SELECT COUNT(lemma) FROM word")) // slipped links dropped, gaps filled
        assertEquals("77427", scalar("SELECT COUNT(stem) FROM word"))
        assertEquals("0", scalar("SELECT COUNT(*) FROM word WHERE is_end = 1 AND (root IS NOT NULL OR lemma IS NOT NULL OR stem IS NOT NULL)"))
        assertEquals("0", scalar("SELECT COUNT(*) FROM root WHERE letters LIKE '% %'"))
    }

    @Test
    fun `links that slipped onto a neighbouring word are repaired`() {
        fun lemma(surah: Int, ayah: Int, position: Int) = scalar(
            "SELECT IFNULL((SELECT l.clean FROM lemma l WHERE l.id = w.lemma), '-') FROM word w " +
                "WHERE surah = $surah AND ayah = $ayah AND position = $position",
        )
        assertEquals("ما", lemma(2, 181, 4), "a gap filled from the same word elsewhere")
        assertEquals("مومن", lemma(4, 162, 19), "«وَٱلْمُؤْمِنُونَ» was linked to the word before it, «المؤتون»")
        assertEquals("-", lemma(5, 5, 10), "«لَّكُمْ» was linked to «حِلّ»; no «لَّكُمْ» has a lemma to take")
        // No word is left with a lemma whose words have another root, unless it is written with that lemma.
        val astray = scalar(
            """SELECT COUNT(*) FROM word w JOIN lemma l ON l.id = w.lemma JOIN root r ON r.id = w.root
               WHERE l.clean = 'كان' AND r.letters <> 'كون'""",
        )
        assertEquals("0", astray, "«كبر» is no form of «كان»")
        assertEquals("108", scalar("SELECT COUNT(*) FROM word w JOIN root r ON r.id = w.root WHERE r.letters = 'فعل'"))
    }

    @Test
    fun `a word is under its own name and not under one that is read otherwise`() {
        fun words(lemma: String) =
            scalar("SELECT COUNT(*) FROM word w JOIN lemma l ON l.id = w.lemma WHERE l.text = '$lemma'")
        fun lemma(surah: Int, ayah: Int, position: Int) = scalar(
            "SELECT l.text FROM word w JOIN lemma l ON l.id = w.lemma " +
                "WHERE surah = $surah AND ayah = $ayah AND position = $position",
        )
        // The source has all of them under «مِن».
        assertEquals("3104" to "835", words("مِن") to words("مَن"))
        assertEquals(listOf("مِن", "مَن"), listOf(lemma(2, 8, 1), lemma(2, 8, 3)))
        assertEquals("مَن", lemma(27, 60, 1), "«أَمَّنْ»")
        assertEquals(lemma(8, 28, 2), lemma(2, 6, 1).replace('إ', 'أ').replace('ِ', 'َ'), "«أَنَّمَآ» is no «إِنّ»")
        assertEquals(lemma(12, 22, 1), lemma(3, 142, 6), "«وَلَمَّا» is no «لَم»")
    }

    @Test
    fun `chosen roots match published concordance counts`() {
        val counts = mapOf("صبر" to 103, "رحم" to 339, "علم" to 854, "كتب" to 319, "قول" to 1722, "ذكر" to 292, "امر" to 248, "نهي" to 56)
        counts.forEach { (letters, expected) ->
            assertEquals(expected.toString(), scalar("SELECT COUNT(*) FROM word w JOIN root r ON r.id = w.root WHERE r.letters = '$letters'"), letters)
        }
    }

    @Test
    fun `the text is copied, never edited`() {
        val line = sources.resolve("quran-simple.txt").readLines().first { it.startsWith("2|255|") }
        assertEquals(line.removePrefix("2|255|"), scalar("SELECT simple FROM ayah WHERE surah = 2 AND ayah = 255"))
        assertEquals("4", scalar("SELECT value FROM meta WHERE key = 'schema_version'"))
        assertEquals("1", scalar("PRAGMA user_version"))
        val digest = java.security.MessageDigest.getInstance("SHA-256").digest(db.readBytes())
        assertEquals(digest.joinToString("") { "%02x".format(it) }, db.resolveSibling("quran.version").readText())
    }
}
