package app.albayt.core.database

import android.content.Context
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The guard of what the app keeps (docs/testing/README.md, "Changing what the app keeps"). People's phones hold the
 * database a published version made; the next version must open that file with everything in it. So every schema a
 * published version made is kept in the tree, none of them is ever altered, and each must become today's schema by
 * the migrations alone, opened by the app's own driver over a real file with Android's own SQLite.
 *
 * It fails when a `.sq` file's tables change without a migration and a newly kept schema. What the rows hold is
 * tested where the repositories are (`KeptDataTest` in `:core:data`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KeptSchemaTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val today = UserDatabase.Schema.version.toInt()

    /**
     * Every schema a published version made, by its file under `src/commonMain/sqldelight/databases` and the SHA-256
     * of that file. A change of schema adds a line; no line and no file is ever changed.
     */
    private val register = mapOf(
        // Version 1 as v0.1.0 to v0.8.0 made it, generated from v0.1.0's sources.
        "1.db" to "4cb81f0b75bb7417f719d8e5b505b76c65a1784b4113f8cdbb63bc067588de95",
        // Version 1 as v0.9.0 and v0.10.0 made it, generated from v0.9.0's sources: the same tables, with one
        // comment inside reading_position reworded. SQLite keeps a table's comments, so both forms are on phones.
        "as-v0.9.0-made-it/1.db" to "7f35f4141aff02729bf2106d211e4dd5ac19ab0b2bdb34d31ead5edeac389ca5",
        // Version 2 (25 December 2026): version 1 and the table of notes, `note`, which migration 1 adds.
        "2.db" to "e2083d8561950fcd2ce409a620a5398607b4783190b5f1435399ed02c8a672bc",
        // Version 3 (1 January 2027): version 2 and the words of a study, `study_word`, which migration 2 adds.
        "3.db" to "044337911bb5072dbb0afe5a2df4b738e6342590d139954ee451740f69e09c01",
        // Version 4 (1 January 2027): version 3 and what a study is ordered with and what is concluded in it, the
        // eight tables which migration 3 adds.
        "4.db" to "958e10203d5931ae64615863744bb3e9faafd5d39fa6bef4f0ae34cee3c13099",
    )

    @Test
    fun a_kept_schema_is_never_changed_and_each_is_in_the_register() {
        val kept = keptSchemas().associate { it.path to it.sha256 }
        assertEquals(
            register,
            kept,
            "The kept schemas are not the ones in the register (file to SHA-256). A kept schema is what phones " +
                "hold: it is never edited, regenerated or removed; restore it with git. A new schema is a new " +
                "file with a new line in the register. $STEPS",
        )
    }

    @Test
    fun every_version_of_the_schema_is_kept() {
        assertEquals(
            (1..today).toSet(),
            keptSchemas().map { it.version }.toSet(),
            "The schema is at version $today, and the kept schemas are not exactly versions 1 to $today. Each " +
                "migration is followed by keeping the schema it makes: " +
                "./gradlew :core:database:generateCommonMainUserDatabaseSchema, then its line in the register. $STEPS",
        )
    }

    @Test
    fun every_kept_schema_opened_by_the_app_becomes_today_s_schema() {
        val fresh = madeToday()
        keptSchemas().forEach { kept ->
            val file = aPhoneAt(kept)
            openedByTheApp()
            assertEquals(
                structureOf(fresh),
                structureOf(file),
                "A phone at $kept does not end with the tables the .sq files describe (expected: a database made " +
                    "today; actual: that phone after the migrations). A table of a person's own things is never " +
                    "changed by editing its .sq file alone: write the change as a migration " +
                    "(src/commonMain/sqldelight/migrations/${kept.version}.sqm carries version ${kept.version} " +
                    "forward), then keep the new schema. $STEPS",
            )
            assertEquals(today, versionOf(file), "A phone at $kept is not marked as carried forward.")
        }
    }

    @Test
    fun the_published_versions_all_made_the_same_tables() {
        // The finding of 24 December 2026: v0.1.0 to v0.10.0 differ in one comment, and in nothing SQLite acts on.
        val forms = keptSchemas().filter { it.version == 1 }
        assertEquals(2, forms.size)
        assertEquals(structureOf(forms[0].file), structureOf(forms[1].file))
        assertNotEquals(forms[0].sha256, forms[1].sha256)
    }

    @Test
    fun a_table_a_migration_adds_has_one_form_whether_a_phone_was_updated_or_began_with_it() {
        // SQLite keeps a table's own words in the file. The migration and the .sq file make the table with the same
        // words, so no second form of this schema is on phones (as happened to version 1 with a comment).
        fun File.wordsOfTheTable(table: String): String = read { db ->
            db.rawQuery("SELECT sql FROM sqlite_master WHERE name = '$table'", null).use { found ->
                found.moveToFirst()
                found.getString(0)
            }
        }
        // Each table a migration made, with the version it came with.
        val ofAStudy = listOf("study_question", "study_tie", "study_section", "section_ayah") +
            listOf("finding", "finding_ayah", "finding_wording", "root_note")
        (mapOf("note" to 2, "study_word" to 3) + ofAStudy.associateWith { 4 }).forEach { (table, since) ->
            val fresh = madeToday().wordsOfTheTable(table)
            assertTrue("CREATE TABLE $table" in fresh, fresh)
            keptSchemas().filter { it.version < since }.forEach { kept ->
                val file = aPhoneAt(kept)
                openedByTheApp()
                val migrated = file.wordsOfTheTable(table)
                assertEquals(fresh, migrated, "A phone updated from $kept made the table $table in other words.")
            }
        }
    }

    @Test
    fun a_database_already_at_today_s_schema_opens_unchanged() {
        val file = madeToday(USER_DATABASE) { database ->
            database.preferencesQueries.put("reader.theme", "Dark")
            database.collectionsQueries.insertCollection("a", "دراسة", 0, 1, 1_000, 1_000)
        }
        val structure = structureOf(file)
        val content = contentOf(file)
        val bytes = file.sha256()

        openedByTheApp { database ->
            assertEquals("Dark", database.preferencesQueries.get("reader.theme").executeAsOne())
        }

        assertEquals(structure, structureOf(file))
        assertEquals(content, contentOf(file))
        assertEquals(today, versionOf(file))
        assertEquals(bytes, file.sha256(), "Opening and reading wrote to the file.")
    }

    @Test
    fun a_database_from_a_newer_version_is_refused_and_left_as_it_is() {
        // What a later version might hold: today's tables, one more of its own, and its mark on the file.
        val file = madeToday(USER_DATABASE) { database ->
            database.preferencesQueries.put("reader.theme", "Dark")
            database.collectionsQueries.insertCollection("a", "دراسة", 0, 1, 1_000, 1_000)
        }
        file.write { db ->
            db.execSQL("CREATE TABLE of_a_later_version (id TEXT NOT NULL PRIMARY KEY, word TEXT NOT NULL)")
            db.execSQL("INSERT INTO of_a_later_version VALUES ('1', 'كلمة')")
            db.version = today + 1
        }
        val structure = structureOf(file)
        val content = contentOf(file)
        val bytes = file.sha256()

        // Each time it is opened: nothing of it is read, the app runs over an empty place, and says why.
        repeat(2) {
            val kept = UserDatabaseFile(context)
            val driver = kept.driver()
            val database = UserDatabase(driver)
            assertNull(database.preferencesQueries.get("reader.theme").executeAsOneOrNull())
            database.preferencesQueries.put("reader.theme", "Light")
            assertEquals("Light", database.preferencesQueries.get("reader.theme").executeAsOne())
            assertEquals(KeptNews.Newer, kept.news.value)
            kept.told()
            assertEquals(KeptNews.Newer, kept.news.value, "it is so until the app is updated")
            driver.close()
        }

        assertTrue(file.exists(), "The file was deleted.")
        assertEquals(bytes, file.sha256(), "The file was written to.")
        assertEquals(structure, structureOf(file))
        assertEquals(content, contentOf(file))
        assertEquals(today + 1, versionOf(file))
        assertTrue("of_a_later_version: [1, كلمة]" in content && "دراسة" in content, content)
    }

    @Test
    fun the_comparison_sees_every_kind_of_change() {
        // A check that cannot fail proves nothing: each of these is a different database, and must read as one.
        val base = "CREATE TABLE verse_note (id TEXT NOT NULL PRIMARY KEY, words TEXT NOT NULL DEFAULT '', at INTEGER)"
        val moved = "at INTEGER, words TEXT NOT NULL DEFAULT ''"
        val reordered = base.replace("words TEXT NOT NULL DEFAULT '', at INTEGER", moved)
        val index = "CREATE INDEX verse_note_by_time ON verse_note (at)"
        val different = listOf(
            listOf(base),
            listOf(base, index),
            listOf(base, "CREATE UNIQUE INDEX verse_note_by_time ON verse_note (at)"),
            listOf(base, "CREATE INDEX verse_note_by_time ON verse_note (at) WHERE at > 0"),
            listOf(base, "CREATE INDEX verse_note_by_time ON verse_note (at DESC)"),
            listOf(base, "ALTER TABLE verse_note ADD COLUMN colour TEXT"),
            listOf(base, "ALTER TABLE verse_note RENAME COLUMN words TO note"),
            listOf(base.replace("DEFAULT ''", "DEFAULT '-'")),
            listOf(base.replace("words TEXT NOT NULL", "words TEXT")),
            listOf(base.replace("at INTEGER", "at TEXT")),
            listOf(base.replace("id TEXT NOT NULL PRIMARY KEY, ", "id TEXT NOT NULL, ")),
            listOf(base.replace("at INTEGER)", "at INTEGER, words_first TEXT)")),
            listOf(reordered),
            listOf(base.replace("at INTEGER)", "at INTEGER) WITHOUT ROWID")),
            listOf(base, "CREATE TABLE tag (id TEXT NOT NULL PRIMARY KEY)"),
            listOf(base, "CREATE TABLE tag (id TEXT NOT NULL PRIMARY KEY, note TEXT REFERENCES verse_note (id))"),
            listOf(base, "CREATE VIEW notes AS SELECT words FROM verse_note"),
            listOf(base, "CREATE TRIGGER stamp AFTER INSERT ON verse_note BEGIN DELETE FROM verse_note; END"),
        ).map { statements -> structureAfter(statements) }
        assertEquals(different.size, different.toSet().size, different.joinToString("\n\n"))

        // And what is not a change reads the same: comments and spacing.
        val commented = base.replace("(id", "(\n    -- the note's own id\n    id").replace(", at", ",\n  at /* ms */")
        assertEquals(different.first(), structureAfter(listOf(commented)))
    }

    /** The newest kept schema is what a database made today is made of: nothing was changed since it was kept. */
    @Test
    fun a_database_made_today_is_the_newest_kept_schema() {
        val newest = keptSchemas().filter { it.version == today }
        assertTrue(newest.isNotEmpty(), "No kept schema of version $today. $STEPS")
        newest.forEach { kept ->
            assertEquals(
                structureOf(aPhoneAt(kept, "kept.db")),
                structureOf(madeToday()),
                "The .sq files no longer describe $kept, the newest kept schema. If a table changed, that is a " +
                    "migration and a newly kept schema; the kept file is not regenerated in place. $STEPS",
            )
        }
    }

    /** A phone whose database a published version made: the kept schema, marked with its version as the app does. */
    private fun aPhoneAt(kept: KeptSchema, name: String = USER_DATABASE): File {
        val file = noDatabase(name)
        kept.file.copyTo(file)
        file.write { it.version = kept.version }
        return file
    }

    /** A database the app makes today from nothing, with whatever [fill] writes, closed. */
    private fun madeToday(name: String = "today.db", fill: (UserDatabase) -> Unit = {}): File {
        val file = noDatabase(name)
        openedByTheApp(name, fill)
        return file
    }

    /** Opens the database as the app does, uses it, and closes it. The file is opened at the first use. */
    private fun openedByTheApp(name: String = USER_DATABASE, use: (UserDatabase) -> Unit = {}) {
        val driver = UserDatabaseFile(context, name).driver()
        try {
            val database = UserDatabase(driver)
            database.preferencesQueries.get("none").executeAsOneOrNull()
            use(database)
        } finally {
            driver.close()
        }
    }

    private fun structureAfter(statements: List<String>): String {
        val file = noDatabase("scratch.db")
        context.openOrCreateDatabase(file.name, Context.MODE_PRIVATE, null).use { db ->
            statements.forEach(db::execSQL)
        }
        return structureOf(file)
    }

    private fun noDatabase(name: String): File {
        context.deleteDatabase(name)
        return context.getDatabasePath(name).also { it.parentFile?.mkdirs() }
    }

    private companion object {
        const val STEPS = "The steps are in docs/testing/README.md, \"Changing what the app keeps\"."
    }
}
