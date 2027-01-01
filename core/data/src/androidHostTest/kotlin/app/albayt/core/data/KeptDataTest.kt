package app.albayt.core.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import app.albayt.core.common.AppClock
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.common.KeptApart
import app.albayt.core.database.UserDatabase
import app.albayt.core.database.databaseModule
import app.albayt.core.model.AyahKey
import app.albayt.core.model.CollectedVerse
import app.albayt.core.model.EarlierWording
import app.albayt.core.model.KeptFinding
import app.albayt.core.model.KeptWord
import app.albayt.core.model.MonthCount
import app.albayt.core.model.MushafPosition
import app.albayt.core.model.Note
import app.albayt.core.model.NotePlace
import app.albayt.core.model.RestingAyah
import app.albayt.core.model.StudySection
import app.albayt.core.model.StudyWord
import app.albayt.core.model.VerseCollection
import app.albayt.core.model.WordRange
import app.albayt.core.quran.Join
import app.albayt.core.quran.SearchQuery
import app.albayt.core.quran.SearchScope
import app.albayt.core.quran.SearchTerm
import app.albayt.core.quran.TermMode
import app.albayt.core.testing.FakeKeptApart
import app.albayt.core.testing.runAppTest
import app.cash.sqldelight.db.AfterVersion
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RuntimeEnvironment
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * What a person kept is still theirs after an update (docs/testing/README.md, "Changing what the app keeps").
 *
 * Each schema a published version made is kept under `:core:database`. Here each becomes a phone's real file, in the
 * place and under the name the app uses, holding what the published versions wrote in every table. The app then
 * opens it as it is wired today (the two Koin modules, nothing replaced but the clock and the threads), and every
 * row is read back through today's repositories: at once, after more is kept, and after the process is killed
 * without anything being closed.
 *
 * Schema 1 is carried to schema 2 by migration 1, which adds the table of notes and moves no row: a phone at schema
 * 1, in either of its kept forms, opens with every old row as it was and no note; a phone killed in the middle of
 * that migration opens whole. A phone at schema 2 has its notes too. Migration 2 adds the words of a study and moves
 * no row: a person's collections are their studies, with the name and the ayahs they had. Migration 3 adds what a
 * study is ordered with and what is concluded in it, and moves no row.
 */
class KeptDataTest : PlatformTest() {

    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val file: File get() = context.getDatabasePath(USER_DATABASE)

    /** The app's one running process, and the database the last one opened. */
    private var running: App? = null
    private var lastOpened: UserDatabase? = null

    /** What a killed process held open, kept so that nothing of it is closed while the test goes on. */
    private val dead = mutableListOf<Any>()

    @AfterTest
    fun theProcessEnds() = kill()

    // ---- What the next version must find

    @Test
    fun everything_a_person_kept_is_there_when_today_s_app_opens_it() = onEveryKeptSchema { kept ->
        val app = aPhoneAt(kept).openedByTodaysApp()
        app.holdsAllThatWasKept(kept)
    }

    @Test
    fun opening_the_file_changes_no_row_of_it() = onEveryKeptSchema { kept ->
        aPhoneAt(kept)
        val before = rows()
        openedByTodaysApp().collections.collections().first()
        assertEquals(
            before,
            rows(),
            "Opening a phone at $kept changed what it holds. Migration 1 adds the table of notes and moves no row, " +
                "so every row stays as it was; a migration that does move rows says here, row by row, what each " +
                "becomes.",
        )
    }

    // ---- Migration 1: schema 1 gains the table of notes

    @Test
    fun a_phone_at_schema_1_opens_with_every_row_it_had_and_an_empty_table_of_notes() = onEverySchema(1) { kept ->
        aPhoneAt(kept)
        val before = rows()
        assertEquals(emptyList(), rows("SELECT name FROM sqlite_master WHERE name = 'note'"), "$kept has notes")

        val app = openedByTodaysApp()
        app.holdsAllThatWasKept(kept)

        assertEquals(before, rows(), "A phone at $kept: the migration changed a row.")
        assertEquals(listOf(listOf("0")), rows("SELECT count(*) FROM note"))
        assertEquals(listOf(listOf(TODAY.toString())), rows("PRAGMA user_version"))
        // The old column of a note inside a collection stays, with what it held: no column is dropped.
        assertEquals(
            listOf(listOf("أعود إليها"), listOf("ملاحظة قديمة")),
            rows("SELECT note FROM collection_verse WHERE note IS NOT NULL ORDER BY added_at"),
        )

        // And a note written from then on is kept like everything else.
        app.notes.put(NotePlace.of(KURSI), "أول ملاحظة بعد التحديث")
        val again = killedAndStartedAgain()
        val written = Note(NotePlace.of(KURSI), "أول ملاحظة بعد التحديث", NOW_AT, NOW_AT)
        again.holdsAllThatWasKept(kept, notes = listOf(written))
    }

    @Test
    fun a_kill_in_the_middle_of_the_migration_leaves_the_file_whole() = onEverySchema(1) { kept ->
        aPhoneAt(kept)
        val before = rows()

        // The app's own opening of the file, with its own migration, stopped where the table of notes is made and
        // the file is not yet marked as carried forward: the disk as a kill at that moment leaves it.
        // The dying process keeps its journal beside the file, as a phone does (the test's own SQLite would keep it
        // in memory), so the next process finds the file with the journal of an unfinished change beside it.
        var disk = emptyMap<String, ByteArray>()
        val dying = AndroidSqliteDriver(
            UserDatabase.Schema,
            context,
            USER_DATABASE,
            callback = object : AndroidSqliteDriver.Callback(
                UserDatabase.Schema,
                AfterVersion(1) { driver ->
                    val made = driver.executeQuery(
                        identifier = null,
                        sql = "SELECT count(*) FROM sqlite_master WHERE name = 'note'",
                        mapper = { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getLong(0) else null) },
                        parameters = 0,
                    ).value
                    assertEquals(1L, made, "The migration had not made the table when the process was killed.")
                    disk = onTheDisk()
                },
            ) {
                override fun onConfigure(db: SupportSQLiteDatabase) {
                    db.query("PRAGMA journal_mode = TRUNCATE").use { it.moveToFirst() }
                }
            },
        )
        UserDatabase(dying).preferencesQueries.get("none").executeAsOneOrNull()
        dead += dying
        assertTrue(disk.isNotEmpty(), "The migration did not run: nothing was killed.")
        assertTrue(disk["$USER_DATABASE-journal"]?.isNotEmpty() == true, "No journal was left: ${disk.keys}")

        val again = startedAgainOn(disk)
        again.holdsAllThatWasKept(kept)
        assertEquals("ok", rows("PRAGMA integrity_check").single().single())
        assertEquals(before, rows(), "A phone at $kept, killed in the middle of the migration, lost or changed a row.")
        assertEquals(listOf(listOf("0")), rows("SELECT count(*) FROM note"))
        assertEquals(listOf(listOf(TODAY.toString())), rows("PRAGMA user_version"))

        // The second start is not the one that loses it, and the phone keeps from then on.
        again.notes.put(NotePlace.of(KURSI), "بعد الانقطاع")
        val third = killedAndStartedAgain()
        third.holdsAllThatWasKept(kept, notes = listOf(Note(NotePlace.of(KURSI), "بعد الانقطاع", NOW_AT, NOW_AT)))
    }

    @Test
    fun a_deleted_note_s_words_leave_the_phone_s_files() = onEveryKeptSchema { kept ->
        val app = aPhoneAt(kept).openedByTodaysApp()
        val place = NotePlace(67, 1, 5)
        app.notes.put(place, FIRST_WORDS.joinToString(" "))
        app.notes.put(place, LATER_WORDS.joinToString(" "))
        // The reading finds the note while it is kept, so finding nothing afterwards means something.
        assertTrue(wordsOnTheDisk(LATER_WORDS).size > MOST, "The note is kept, and the reading does not find it.")

        app.notes.delete(place)

        // The row is deleted, not marked; and its bytes are in no file of the database, journal and log included.
        assertEquals(emptyList(), rows("SELECT words FROM note WHERE surah = 67"))
        assertEquals(emptyList(), wordsOnTheDisk(FIRST_WORDS + LATER_WORDS), "A phone at $kept: ${onTheDisk().keys}")
        assertEquals("ok", rows("PRAGMA integrity_check").single().single())
        app.holdsAllThatWasKept(kept)

        // The next process finds the same: nothing it does on opening brings them back.
        killedAndStartedAgain().holdsAllThatWasKept(kept)
        assertEquals(emptyList(), wordsOnTheDisk(FIRST_WORDS + LATER_WORDS))
    }

    @Test
    fun a_phone_at_schema_2_has_its_notes() = onEverySchema(2) { kept ->
        val app = aPhoneAt(kept).openedByTodaysApp()
        // The last changed first; a run of ayahs and one ayah inside it are two notes.
        assertEquals(NOTES, app.notes.notes().first())
        assertEquals(NOTES[1], app.notes.note(NotePlace(1, 1, 3)).first())
        assertNull(app.notes.note(NotePlace.of(IKHLAS)).first())
    }

    // ---- Migration 2: a collection is a study, and a study has words

    @Test
    fun a_collection_of_any_phone_is_a_study_that_words_can_be_put_in() = onEveryKeptSchema { kept ->
        aPhoneAt(kept)
        val before = rows()
        val app = openedByTodaysApp()
        app.holdsAllThatWasKept(kept)
        assertEquals(before, rows(), "A phone at $kept: the migration changed a row.")
        val had = app.words.words(STUDY).first()
        assertEquals(wordsOf(kept), had)

        val word = StudyWord.Form("كلمة", null)
        assertTrue(app.words.setKept(STUDY, word, kept = true))
        app.words.stopAt(STUDY, word, WordRange(KURSI, 4, 4))
        val again = killedAndStartedAgain()
        assertEquals(had + KeptWord(word, WordRange(KURSI, 4, 4), NOW_AT), again.words.words(STUDY).first())
        assertEquals(listOf(NUR, KURSI), again.collections.verses(STUDY).first().map { it.key })
        assertEquals("دراسة", again.collections.collections().first().last().name)

        // A study that is deleted takes its words with it, and no word of another.
        again.collections.delete(STUDY)
        assertEquals(emptyList(), rows("SELECT word FROM study_word WHERE collection_id = '$STUDY'"))
    }

    // ---- Migration 3: a study has a question, sections, ties and findings; and a root has a note

    @Test
    fun a_study_of_any_phone_can_be_ordered_and_concluded_in_and_keeps_it_through_a_kill() = onEveryKeptSchema { kept ->
        aPhoneAt(kept)
        val before = rows()
        val app = openedByTodaysApp()
        app.holdsAllThatWasKept(kept)
        assertEquals(before, rows(), "A phone at $kept: the migration changed a row.")
        app.holdsWhatWasMade(kept)

        app.parts.ask(STUDY, "سؤال بعد التحديث")
        val section = app.parts.newSection(STUDY, "قسم بعد التحديث")
        app.parts.file(section, KURSI, filed = true)
        app.findings.put("after", STUDY, "خلاصة بعد التحديث", "after")
        app.findings.put("after", STUDY, "خلاصة عُدّلت", "a later visit")
        app.findings.restOn("after", STUDY, listOf(KURSI))
        app.roots.put("نور", "ملاحظة على جذر")

        val again = killedAndStartedAgain()
        assertEquals("سؤال بعد التحديث", again.parts.question(STUDY).first())
        assertEquals(setOf(KURSI), again.parts.sections().first().first { it.id == section }.ayahs)
        val finding = checkNotNull(again.findings.finding("after").first())
        assertEquals("خلاصة عُدّلت" to listOf("خلاصة بعد التحديث"), finding.words to finding.earlier.map { it.words })
        assertEquals(listOf(KURSI), finding.ayahs.map { it.key })
        assertEquals("ملاحظة على جذر", again.roots.note("نور").first()?.words)
    }

    @Test
    fun a_deleted_study_s_findings_and_every_wording_leave_the_phone_s_files() = onEveryKeptSchema { kept ->
        val app = aPhoneAt(kept).openedByTodaysApp()
        val study = app.collections.create("تُحذف")
        app.parts.ask(study, FIRST_WORDS.take(4).joinToString(" "))
        app.findings.put("gone", study, LATER_WORDS.joinToString(" "), "gone")
        app.findings.put("gone", study, FIRST_WORDS.drop(4).joinToString(" "), "a later visit")
        assertTrue(wordsOnTheDisk(LATER_WORDS).size > MOST, "The wording is kept, and the reading does not find it.")
        app.roots.put("حذف", LATER_WORDS.first())

        app.collections.delete(study)
        app.roots.delete("حذف")

        assertEquals(emptyList(), rows("SELECT words FROM finding_wording WHERE finding_id = 'gone'"))
        assertEquals(emptyList(), wordsOnTheDisk(FIRST_WORDS + LATER_WORDS), "A phone at $kept: ${onTheDisk().keys}")
        assertEquals("ok", rows("PRAGMA integrity_check").single().single())
        val again = killedAndStartedAgain()
        again.holdsAllThatWasKept(kept)
        again.holdsWhatWasMade(kept)
        assertEquals(emptyList(), wordsOnTheDisk(FIRST_WORDS + LATER_WORDS))
    }

    /** What a phone at schema 4 had made of «دراسة»; nothing on a phone that comes from before it. */
    private suspend fun App.holdsWhatWasMade(kept: File) {
        val there = versionOf(kept) >= WITH_FINDINGS
        assertEquals("أين ورد النور؟".takeIf { there }, parts.question(STUDY).first())
        assertEquals(
            listOf(StudySection("section-1", STUDY, "قسم", setOf(NUR))).filter { there },
            parts.sections().first(),
        )
        assertEquals(
            KeptFinding(
                "finding-1",
                STUDY,
                "ما خلصت إليه",
                at(6_110),
                at(6_130),
                listOf(RestingAyah(NUR, WordRange(NUR, 2, 2)), RestingAyah(KURSI)),
                listOf(EarlierWording("visit-2", "ما كتبته أولًا", at(6_110), at(6_130))),
            ).takeIf { there },
            findings.finding("finding-1").first(),
        )
        assertEquals("ما وجدته".takeIf { there }, roots.note("صلو").first()?.words)
    }

    @Test
    fun a_row_marked_deleted_stays_hidden_and_stays_in_the_file() = onEveryKeptSchema { kept ->
        val app = aPhoneAt(kept).openedByTodaysApp()

        // Hidden: the deleted collection, its verse, and the verse taken out of «دراسة» with its note.
        assertEquals(listOf(SAVED, STUDY), app.collections.collections().first().map { it.id })
        assertEquals(emptyList(), app.collections.verses(GONE).first())
        assertEquals(listOf(NUR, KURSI), app.collections.verses(STUDY).first().map { it.key })
        assertEquals(emptyList(), app.collections.placesOf(TAKEN_OUT).first())
        assertEquals(emptyList(), app.collections.placesOf(OF_THE_GONE).first())

        // Still in the file, as the published versions left them (the stage-3 map, open point 15).
        assertEquals(listOf(listOf("قديمة")), rows("SELECT name FROM collection WHERE deleted = 1"))
        assertEquals(
            listOf(listOf(GONE, "1", "1", null), listOf(STUDY, "94", "5", "ملاحظة قديمة")),
            rows("SELECT collection_id, surah, ayah, note FROM collection_verse WHERE deleted = 1 ORDER BY surah"),
        )
    }

    @Test
    fun a_phone_that_kept_nothing_opens_empty_and_keeps_from_then_on() = onEveryKeptSchema { kept ->
        val app = aPhoneAt(kept, rows = emptyList()).openedByTodaysApp()
        assertEquals(emptyList(), app.collections.collections().first())
        assertNull(app.reading.mushafPosition().first())
        assertEquals(emptyList(), app.searches.recent().first())
        assertEquals(emptyList(), app.notes.notes().first())

        val saved = app.collections.ensureDefault()
        app.collections.setMembership(KURSI, setOf(saved))
        assertEquals(listOf(KURSI), killedAndStartedAgain().collections.verses(saved).first().map { it.key })
    }

    // ---- After the update, and after a kill

    @Test
    fun what_is_kept_after_the_update_joins_what_was_kept_before_it() = onEveryKeptSchema { kept ->
        val app = aPhoneAt(kept).openedByTodaysApp()
        app.keepsMore()
        app.holdsWhatWasKeptAfter()

        // The process is killed with nothing closed, and the app starts again on what the disk held.
        val again = killedAndStartedAgain()
        again.holdsWhatWasKeptAfter()
        assertEquals("ok", rows("PRAGMA integrity_check").single().single())
    }

    @Test
    fun after_a_killed_process_everything_is_still_there() = onEveryKeptSchema { kept ->
        aPhoneAt(kept).openedByTodaysApp().holdsAllThatWasKept(kept)
        killedAndStartedAgain().holdsAllThatWasKept(kept)
        // And again: the second start is not the one that loses it.
        killedAndStartedAgain().holdsAllThatWasKept(kept)
    }

    @Test
    fun a_kill_in_the_middle_of_a_write_loses_that_write_alone() = onEveryKeptSchema { kept ->
        val app = aPhoneAt(kept).openedByTodaysApp()
        app.collections.collections().first()

        // The disk as it is while a write is half done: the collection is made, its verse is not yet in.
        var disk = emptyMap<String, ByteArray>()
        app.database.transaction {
            app.database.collectionsQueries.insertCollection("half", "نصف", 0, 9, NOW, NOW)
            disk = onTheDisk()
            app.database.collectionsQueries.putVerse("half", 1, 1, null, null, 1, NOW, NOW)
        }

        val again = startedAgainOn(disk)
        again.holdsAllThatWasKept(kept)
        assertEquals("ok", rows("PRAGMA integrity_check").single().single())
        assertEquals(emptyList(), rows("SELECT id FROM collection WHERE id = 'half'"))
    }

    // ---- What the published versions wrote, and how today's app reads it

    private suspend fun App.holdsAllThatWasKept(kept: File, notes: List<Note> = notesOf(kept)) {
        val told = "A phone at ${kept.parentFile?.name}/${kept.name}"

        // The notes: none on a phone that comes from schema 1, which had no table for them.
        assertEquals(notes, this.notes.notes().first(), told)

        // The shelf: «محفوظاتي» with its two bookmarks, then «دراسة» with a quote and its note.
        assertEquals(
            listOf(
                VerseCollection(SAVED, null, isDefault = true, verseCount = 2, changedAt = at(5_200)),
                VerseCollection(STUDY, "دراسة", false, verseCount = 2, at(6_300), wordsOf(kept).size)
                    .copy(findingCount = if (versionOf(kept) >= WITH_FINDINGS) 1 else 0),
            ),
            collections.collections().first(),
            told,
        )
        assertEquals(SAVED, collections.ensureDefault(), "$told: «محفوظاتي» was made a second time")
        assertEquals(
            listOf(CollectedVerse(KURSI, null, null), CollectedVerse(IKHLAS, null, null)),
            collections.verses(SAVED).first(),
            told,
        )
        assertEquals(
            listOf(CollectedVerse(NUR, WordRange(NUR, 1, 6), "أعود إليها"), CollectedVerse(KURSI, null, null)),
            collections.verses(STUDY).first(),
            told,
        )
        assertEquals(listOf(SAVED, STUDY), collections.placesOf(KURSI).first().map { it.collectionId }, told)
        assertEquals(listOf("أعود إليها"), collections.placesOf(NUR).first().map { it.note }, told)

        // The place in the Mushaf and the last pages, newest first.
        assertEquals(MushafPosition(42, KURSI), reading.mushafPosition().first(), told)
        assertEquals(listOf(42, 604, 1), reading.recentPages().first(), told)

        // The recent searches, newest first, each part of each as it was asked.
        assertEquals(SEARCHES.reversed().map { it.second }, searches.recent().first(), told)
        assertEquals(searches.recent().first(), keptSearches.kept().first().map { it.query }, told)

        // Every small value, under its key, word for word; and the two that this module reads itself.
        PREFERENCES.forEach { (key, value) -> assertEquals(value, preferences.get(key), "$told: $key") }
        assertEquals(MonthCount.FullMoon, monthCount.current(), told)
        assertTrue(usage.turnedOff(), "$told: the person had turned the counts off")
        assertTrue(usage.told.first(), told)

        // What no screen reads any more is not thrown away either (the hizb's place, the time with the Quran).
        val hizb = rows("SELECT surface, hizb, page FROM reading_position WHERE hizb IS NOT NULL")
        assertEquals(listOf(listOf("hizb", "3", "22")), hizb, told)
        assertEquals(listOf(listOf("2026-12-23", "600")), rows("SELECT day, seconds FROM reading_time"), told)
    }

    /** The person goes on using the app after the update: one of each kind of thing is kept or changed. */
    private suspend fun App.keepsMore() {
        collections.setMembership(FALAQ, setOf(SAVED, STUDY))
        collections.setNote(STUDY, FALAQ, "ملاحظة جديدة")
        collections.rename(STUDY, "دراستي")
        val made = collections.create("للحفظ")
        collections.setMembership(IKHLAS, setOf(SAVED, made))
        collections.move(STUDY, FALAQ, 0)
        reading.saveMushafPosition(MushafPosition(604, FALAQ))
        reading.pageOpened(300)
        searches.record(SearchQuery(listOf(SearchTerm("الفلق"))))
        preferences.put("reader.theme", "Light")
        preferences.put("reader.hideBars", "off")
        notes.put(NotePlace.of(FALAQ), "ملاحظة جديدة على آية")
        notes.put(NotePlace(113, 1, 5), "وملاحظة على السورة كلها")
        notes.put(NotePlace.of(FALAQ), "ملاحظة جديدة على آية ، ثم زيادة")
        notes.put(NotePlace(114, 1, 6), "تُكتب ثم تُحذف")
        notes.delete(NotePlace(114, 1, 6))
    }

    private suspend fun App.holdsWhatWasKeptAfter() {
        val all = collections.collections().first()
        assertEquals(listOf(null, "دراستي", "للحفظ"), all.map { it.name })
        assertEquals(listOf(3, 3, 1), all.map { it.verseCount })
        assertEquals(listOf(KURSI, IKHLAS, FALAQ), collections.verses(SAVED).first().map { it.key })
        assertEquals(
            listOf(
                CollectedVerse(FALAQ, null, "ملاحظة جديدة"),
                CollectedVerse(NUR, WordRange(NUR, 1, 6), "أعود إليها"),
                CollectedVerse(KURSI, null, null),
            ),
            collections.verses(STUDY).first(),
        )
        assertEquals(listOf(IKHLAS), collections.verses(all.last().id).first().map { it.key })
        assertEquals(MushafPosition(604, FALAQ), reading.mushafPosition().first())
        assertEquals(listOf(300, 42, 604, 1), reading.recentPages().first())
        assertEquals(
            listOf(SearchQuery(listOf(SearchTerm("الفلق")))) + SEARCHES.reversed().map { it.second },
            searches.recent().first(),
        )
        assertEquals("Light", preferences.get("reader.theme"))
        assertEquals("off", preferences.get("reader.hideBars"))
        assertEquals("Narrow", preferences.get("reader.margins"))
        assertEquals("ملاحظة جديدة على آية ، ثم زيادة", notes.note(NotePlace.of(FALAQ)).first()?.words)
        assertEquals("وملاحظة على السورة كلها", notes.note(NotePlace(113, 1, 5)).first()?.words)
        assertNull(notes.note(NotePlace(114, 1, 6)).first(), "a deleted note came back")
        assertEquals(emptyList(), rows("SELECT words FROM note WHERE surah = 114"))
    }

    // ---- A phone, the app on it, and the kill

    /** A phone whose database a published version made: the kept schema under the app's own name, with [rows]. */
    private fun aPhoneAt(kept: File, rows: List<Row> = rowsOf(kept)): KeptDataTest {
        kill()
        putOnTheDisk(emptyMap())
        kept.copyTo(file)
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            db.version = kept.nameWithoutExtension.toInt()
            rows.forEach { (sql, values) -> db.execSQL(sql, values.toTypedArray()) }
        }
        return this
    }

    private fun openedByTodaysApp(): App {
        kill()
        val app = App(context)
        assertNotSame(lastOpened, app.database, "The new process was handed the dead one's open database.")
        lastOpened = app.database
        running = app
        return app
    }

    /**
     * The process dies. Everything it held in memory is let go of, the open database among it, and nothing is
     * closed: no connection is shut, and nothing the app might do on its way out is done.
     */
    private fun kill() {
        running?.forgotten()
        running = null
    }

    /** Every file of the database as the disk holds it at this moment, closed or not. */
    private fun onTheDisk(): Map<String, ByteArray> =
        file.parentFile?.listFiles { found -> found.name.startsWith(USER_DATABASE) }.orEmpty()
            .associate { it.name to it.readBytes() }

    /**
     * Which of [words] stand in any file of the database as the disk holds it now, as SQLite writes text. A long
     * note is cut over several pages, so it is looked for word by word.
     */
    private fun wordsOnTheDisk(words: List<String>): List<String> {
        val held = onTheDisk().values
        return words.filter { word ->
            listOf(Charsets.UTF_8, Charsets.UTF_16LE, Charsets.UTF_16BE).any { form ->
                val bytes = word.toByteArray(form)
                held.any { file -> file.holds(bytes) }
            }
        }
    }

    private fun ByteArray.holds(part: ByteArray): Boolean {
        for (start in 0..size - part.size) {
            var same = 0
            while (same < part.size && this[start + same] == part[same]) same++
            if (same == part.size) return true
        }
        return false
    }

    /**
     * The process is killed: nothing is closed, nothing is flushed by the app, and the next process finds the files
     * as the disk held them.
     */
    private fun killedAndStartedAgain(): App = startedAgainOn(onTheDisk())

    /**
     * A new process on [disk]. The dead one still holds the old files open inside this test's own process, so the
     * new one is given the same bytes in files of their own: it meets the disk, and never the dead process.
     */
    private fun startedAgainOn(disk: Map<String, ByteArray>): App {
        kill()
        putOnTheDisk(disk)
        return openedByTodaysApp()
    }

    private fun putOnTheDisk(disk: Map<String, ByteArray>) {
        val folder = checkNotNull(file.parentFile).also { it.mkdirs() }
        folder.listFiles { found -> found.name.startsWith(USER_DATABASE) }?.forEach { it.delete() }
        disk.forEach { (name, bytes) -> File(folder, name).writeBytes(bytes) }
    }

    /** Today's app over the phone's file: the database and the repositories as `:app:shared` wires them. */
    private class App(context: Context) {
        private val graph = koinApplication {
            modules(
                module {
                    single<Context> { context }
                    single<AppClock> { Clock }
                    single<DispatcherProvider> { SameThread }
                    // The usage switch is also kept apart from the database: here, in the test's own memory.
                    single<KeptApart> { FakeKeptApart() }
                },
                databaseModule,
                dataModule,
            )
        }
        private val koin = graph.koin
        val database: UserDatabase = koin.get()
        val collections: CollectionsRepository = koin.get()
        val reading: ReadingRepository = koin.get()
        val searches: SearchHistoryRepository = koin.get()
        val keptSearches: KeptSearches = koin.get()
        val preferences: PreferencesRepository = koin.get()
        val notes: NotesRepository = koin.get()
        val words: StudyWordsRepository = koin.get()
        val parts: StudyPartsRepository = koin.get()
        val findings: FindingsRepository = koin.get()
        val roots: RootNotesRepository = koin.get()
        val monthCount: MonthCountStore = koin.get()
        val usage: UsageStore = koin.get()

        /**
         * Lets go of every object of the graph without closing any. A Koin module keeps what it has made, so
         * without this the next process would be handed this one's open database instead of opening the file.
         */
        fun forgotten() = graph.close()
    }

    private object Clock : AppClock {
        override val timeZone: TimeZone = TimeZone.UTC
        override fun now(): Instant = at(NOW)
    }

    /** Every read and write happens where it is asked for, so a row is on the disk when its call returns. */
    private object SameThread : DispatcherProvider {
        override val main: CoroutineDispatcher get() = Dispatchers.Unconfined
        override val io: CoroutineDispatcher get() = Dispatchers.Unconfined
        override val default: CoroutineDispatcher get() = Dispatchers.Unconfined
    }

    private fun onEveryKeptSchema(body: suspend (File) -> Unit) = runAppTest {
        val kept = keptSchemas()
        assertTrue(kept.isNotEmpty(), "No kept schema was found under :core:database")
        kept.forEach { body(it) }
    }

    /** On each kept form of schema [version]. */
    private fun onEverySchema(version: Int, body: suspend (File) -> Unit) = runAppTest {
        val kept = keptSchemas().filter { versionOf(it) == version }
        assertTrue(kept.isNotEmpty(), "No kept schema of version $version was found under :core:database")
        kept.forEach { body(it) }
    }

    /** The rows of [sql], or of every table of the person's own, read from the file beside the app. */
    private fun rows(sql: String? = null): List<List<String?>> =
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            fun read(query: String) = db.rawQuery(query, null).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(List(cursor.columnCount) { i -> cursor.getString(i) })
                }
            }
            if (sql != null) {
                read(sql)
            } else {
                // A table the file does not have yet (the notes, before migration 1) has no rows.
                val there = read("SELECT name FROM sqlite_master WHERE type = 'table'").map { it.single() }
                TABLES.filter { it in there }
                    .flatMap { table -> read("SELECT * FROM $table").map { listOf(table) + it }.sortedBy { "$it" } }
            }
        }

    private data class Row(val sql: String, val values: List<Any?>)

    private companion object {
        /** The file's name on every phone since v0.1.0. Renaming it would leave a person's data behind. */
        const val USER_DATABASE = "user.db"

        const val NOW = 20_000L

        // Ids as the app makes them.
        const val SAVED = "0b0e7a52-5d0c-4d43-9d55-2f3f0a6f1c01"
        const val STUDY = "7c1d9f1e-8a34-4c0b-b1a2-6e5d4c3b2a02"
        const val GONE = "e2f4a6c8-1b3d-4f5a-8c7e-9d0b1a2c3e03"

        val KURSI = AyahKey(2, 255)
        val IKHLAS = AyahKey(112, 1)
        val NUR = AyahKey(24, 35)
        val FALAQ = AyahKey(113, 1)
        val TAKEN_OUT = AyahKey(94, 5)
        val OF_THE_GONE = AyahKey(1, 1)

        val TABLES = listOf(
            "collection",
            "collection_verse",
            "note",
            "study_word",
            "study_question",
            "study_tie",
            "study_section",
            "section_ayah",
            "finding",
            "finding_ayah",
            "finding_wording",
            "root_note",
            "preference",
            "reading_position",
            "reading_time",
            "recent_page",
            "search_history",
        )

        fun at(millis: Long): Instant = Instant.fromEpochMilliseconds(millis)
        val NOW_AT: Instant = at(NOW)

        /**
         * The words of a note that is written, changed and deleted: its first form, and a later one about as long as
         * a note may be, which SQLite spreads over more than one page. No word of them stands anywhere else in the
         * file, and none is the Quran's.
         */
        val FIRST_WORDS: List<String> = (1..12).map { "مسودة$it" }
        val LATER_WORDS: List<String> = (100..320).map { "محذوفة$it" }

        /** More than this many of the later form's words are found wherever its bytes are. */
        const val MOST = 150

        /** The searches a person made, oldest first, as LocalSearchHistoryRepository has stored them since v0.1.0. */
        val SEARCHES = listOf(
            """{"terms":[{"text":"الصبر","mode":"Letters","join":"And"}],"scope":"quran"}""" to
                SearchQuery(listOf(SearchTerm("الصبر"))),
            """{"terms":[{"text":"رحم","mode":"Root","join":"And"},""" +
                """{"text":"الزكاة","mode":"Lemma","join":"Not"}],"scope":"surah","a":[2]}""" to
                SearchQuery(
                    listOf(SearchTerm("رحم", TermMode.Root), SearchTerm("الزكاة", TermMode.Lemma, Join.Not)),
                    SearchScope.Surah(2),
                ),
            """{"terms":[{"text":"كلمة أخرى","mode":"Phrase","join":"Or"}],"scope":"range","a":[2,1,3,9]}""" to
                SearchQuery(
                    listOf(SearchTerm("كلمة أخرى", TermMode.Phrase, Join.Or)),
                    SearchScope.Range(AyahKey(2, 1), AyahKey(3, 9)),
                ),
            """{"terms":[{"text":"نور","mode":"Letters","join":"And"}],"scope":"juz","a":[30]}""" to
                SearchQuery(listOf(SearchTerm("نور")), SearchScope.Juz(30)),
        )

        /**
         * Every key a published version has written (v0.1.0 to v0.10.0), with a value in the form that version
         * wrote. `downloads.invitation` was written until v0.9.0 and is read by nothing since v0.10.0.
         */
        val PREFERENCES = mapOf(
            "app.appearance" to "Dark",
            "app.textScale" to "1.3",
            "app.earlyVersions" to "on",
            "app.updateLeaveAsked" to "on",
            "reader.margins" to "Narrow",
            "reader.theme" to "Dark",
            "fonts.mobileData" to "WifiOnly",
            "tadhkira.current" to "t5",
            "tadhkira.seen" to "1798000000000",
            "tadhkira.bag" to "t3,t7,t1",
            "downloads.invitation" to "closed",
            "moon.city" to "108410",
            "moon.remind.kinds" to "Crescent,FullMoon",
            "moon.remind.moments" to "moment-1\u001F1798761600000\u001Fالقمر\u001Fالليلة",
            "moon.count" to "FullMoon",
            "usage.off" to "yes",
            "usage.told" to "yes",
        )

        private const val COLLECTION =
            "INSERT INTO collection (id, name, is_default, position, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?)"
        private const val VERSE = "INSERT INTO collection_verse (collection_id, surah, ayah, first_word, last_word, " +
            "position, note, added_at, updated_at, deleted) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
        private const val PLACE =
            "INSERT INTO reading_position (surface, hizb, page, surah, ayah, updated_at) VALUES (?, ?, ?, ?, ?, ?)"

        /** One phone's rows in every table, written with the statements the published versions used. */
        val ROWS: List<Row> = listOf(
            // «محفوظاتي» (no name of its own) with two bookmarks; «دراسة» with a quote and its note, then a verse.
            Row(COLLECTION, listOf(SAVED, null, 1, 1, 1_000, 5_200)),
            Row(COLLECTION, listOf(STUDY, "دراسة", 0, 2, 2_000, 6_300)),
            Row(VERSE, listOf(SAVED, 2, 255, null, null, 1, null, 5_100, 5_100, 0)),
            Row(VERSE, listOf(SAVED, 112, 1, null, null, 2, null, 5_200, 5_200, 0)),
            Row(VERSE, listOf(STUDY, 24, 35, 1, 6, 1, "أعود إليها", 6_100, 6_300, 0)),
            Row(VERSE, listOf(STUDY, 2, 255, null, null, 2, null, 6_200, 6_200, 0)),
            // A verse taken out of «دراسة» with its note, and a collection deleted with its verse: marked, not
            // removed.
            Row(VERSE, listOf(STUDY, 94, 5, null, null, 3, "ملاحظة قديمة", 6_250, 6_400, 1)),
            Row(COLLECTION, listOf(GONE, "قديمة", 0, 3, 3_000, 7_000)),
            Row("UPDATE collection SET deleted = 1 WHERE id = ?", listOf(GONE)),
            Row(VERSE, listOf(GONE, 1, 1, null, null, 1, null, 3_100, 7_000, 1)),
            // The place in the Mushaf and the last pages. No published version wrote a hizb's place or the time
            // with the Quran, though their tables were made: a row of each is here so that neither is thrown away.
            Row(PLACE, listOf("mushaf", null, 42, 2, 255, 8_000)),
            Row(PLACE, listOf("hizb", 3, 22, 2, 142, 8_100)),
            Row("INSERT INTO recent_page (page, opened_at) VALUES (?, ?)", listOf(1, 6_000)),
            Row("INSERT INTO recent_page (page, opened_at) VALUES (?, ?)", listOf(604, 7_000)),
            Row("INSERT INTO recent_page (page, opened_at) VALUES (?, ?)", listOf(42, 8_000)),
            Row("INSERT INTO reading_time (day, seconds) VALUES (?, ?)", listOf("2026-12-23", 600)),
        ) + SEARCHES.mapIndexed { i, (stored, _) ->
            Row("INSERT INTO search_history (query, searched_at) VALUES (?, ?)", listOf(stored, 9_000 + i))
        } + PREFERENCES.map { (key, value) ->
            Row("INSERT INTO preference (key, value) VALUES (?, ?)", listOf(key, value))
        }

        /** The schema's version today: what every phone is at once today's app has opened it. */
        val TODAY: Long = UserDatabase.Schema.version

        fun versionOf(kept: File): Int = kept.nameWithoutExtension.toInt()

        /**
         * The notes of a phone at schema 2, as today's app reads them: the last changed first. Schema 1 had no
         * table for them.
         */
        val NOTES = listOf(
            Note(NotePlace(2, 255, 255), "أعظم آية ، أحفظها", at(10_000), at(12_000)),
            Note(NotePlace(1, 1, 3), "ملاحظة على الآيات الثلاث\nفي سطرين", at(11_000), at(11_000)),
            Note(NotePlace(1, 2, 2), "ملاحظة على الثانية وحدها", at(10_500), at(10_500)),
        )

        fun notesOf(kept: File): List<Note> = if (versionOf(kept) >= 2) NOTES else emptyList()

        private const val NOTE =
            "INSERT INTO note (surah, from_ayah, to_ayah, words, written_at, changed_at) VALUES (?, ?, ?, ?, ?, ?)"

        /** The words of «دراسة» on a phone at schema 3: one walked to a place, one not walked. */
        val WORDS = listOf(
            KeptWord(StudyWord.Form("صَلَوٰة", "صلو"), WordRange(AyahKey(2, 43), 2, 2), at(6_200)),
            KeptWord(StudyWord.Root("صبر")),
        )

        fun wordsOf(kept: File): List<KeptWord> = if (versionOf(kept) >= WITH_WORDS) WORDS else emptyList()

        private const val WITH_WORDS = 3
        const val WITH_FINDINGS = 4

        /** What a phone at schema 4 had made of «دراسة», and a note on a root. */
        val MADE: List<Row> = listOf(
            Row(
                "INSERT INTO study_question (study_id, words, changed_at) " +
                    "VALUES (?, ?, ?)",
                listOf(STUDY, "أين ورد النور؟", 6_100),
            ),
            Row(
                "INSERT INTO study_section (id, study_id, name, position, made_at) " +
                    "VALUES (?, ?, ?, ?, ?)",
                listOf("section-1", STUDY, "قسم", 1, 6_100),
            ),
            Row(
                "INSERT INTO section_ayah (section_id, surah, ayah, filed_at) " +
                    "VALUES (?, ?, ?, ?)",
                listOf("section-1", 24, 35, 6_105),
            ),
            Row(
                "INSERT INTO finding (id, study_id, words, written_at, changed_at) " +
                    "VALUES (?, ?, ?, ?, ?)",
                listOf("finding-1", STUDY, "ما خلصت إليه", 6_110, 6_130),
            ),
            Row(
                "INSERT INTO finding_wording (id, finding_id, words, worded_at, replaced_at) " +
                    "VALUES (?, ?, ?, ?, ?)",
                listOf("visit-2", "finding-1", "ما كتبته أولًا", 6_110, 6_130),
            ),
            Row(
                "INSERT INTO finding_ayah (finding_id, surah, ayah, first_word, last_word, position) " +
                    "VALUES (?, ?, ?, ?, ?, ?)",
                listOf("finding-1", 24, 35, 2, 2, 1),
            ),
            Row(
                "INSERT INTO finding_ayah (finding_id, surah, ayah, first_word, last_word, position) " +
                    "VALUES (?, ?, ?, ?, ?, ?)",
                listOf("finding-1", 2, 255, null, null, 2),
            ),
            Row(
                "INSERT INTO root_note (root, words, written_at, changed_at) " +
                    "VALUES (?, ?, ?, ?)",
                listOf("صلو", "ما وجدته", 6_140, 6_140),
            ),
        )

        private const val WORD = "INSERT INTO study_word (collection_id, word, position, stopped_surah, " +
            "stopped_ayah, stopped_word, walked_at, added_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)"

        /**
         * A phone's rows at the schema of [kept]: what schema 1 held, from schema 2 the notes, from 3 the words, and
         * from 4 what the person made of a study.
         */
        fun rowsOf(kept: File): List<Row> = ROWS + MADE.filter {
            versionOf(kept) >= WITH_FINDINGS
        } + wordsOf(kept).mapIndexed { i, kept ->
            val at = kept.stoppedAt
            Row(
                WORD,
                listOf(
                    STUDY,
                    kept.word.code,
                    i + 1,
                    at?.key?.surah,
                    at?.key?.ayah,
                    at?.first,
                    kept.walkedAt?.toEpochMilliseconds(),
                    6_100,
                ),
            )
        } + notesOf(kept).map { note ->
            Row(
                NOTE,
                listOf(
                    note.place.surah,
                    note.place.fromAyah,
                    note.place.toAyah,
                    note.words,
                    note.writtenAt.toEpochMilliseconds(),
                    note.changedAt.toEpochMilliseconds(),
                ),
            )
        }

        /** Every kept schema under `:core:database`, found as SQLDelight's own check finds them, oldest first. */
        fun keptSchemas(): List<File> = generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, "core/database/src/commonMain/sqldelight/databases") }
            .first { it.isDirectory }
            .walk()
            .filter { it.isFile && it.extension == "db" }
            .sortedWith(compareBy<File> { it.nameWithoutExtension.toInt() }.thenBy { it.path })
            .toList()
    }
}
