package app.albayt.core.domain

import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
import app.albayt.core.model.NotePlace
import app.albayt.core.model.StudyWord
import app.albayt.core.model.WordRange
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The shelf (design v10 Q1c, Q9) over collections kept in memory and a small Quran. */
class ShelfTest {

    private val start = Instant.fromEpochMilliseconds(1_800_000_000_000)
    private val collections = ShelfCollections(start)
    private val quran = ShelfQuran()
    private val actions = AyahActions(quran, collections)
    private val notes = ShelfNotes(start)
    private val sabrWord = StudyWord.Form("صَبْر", "صبر")
    private val shukr = StudyWord.Form("شُكْر", "شكر")
    private val study = FewWords(
        mapOf(
            sabrWord to listOf(2, 67, 67).mapIndexed { i, surah -> WordRange(AyahKey(surah, i + 1), 1, 1) },
            shukr to listOf(WordRange(AyahKey(2, 9), 2, 2), WordRange(AyahKey(67, 9), 1, 1)),
        ),
    )
    private val words = StudyWordsInMemory(start)
    private val partsKept = StudyPartsInMemory({ collections.named() }) { study, key ->
        collections.addAll(study, listOf(key))
    }
    private val parts = StudyParts(partsKept, actions)
    private val findingsKept = FindingsInMemory(start) { collections.named() }

    // Made in the test: the dispatchers are to go by the test's own clock.
    private val findings by lazy { Findings(verses(quran), findingsKept, actions, TestDispatcherProvider()) }
    private val shelf by lazy { Shelf(quran, collections, actions, notes, words, study, parts, findings) }

    private val sabr = AyahKey(2, 153)
    private val kursi = AyahKey(2, 255)

    private suspend fun content(): ShelfContent =
        assertIs<AppResult.Success<ShelfContent>>(shelf.content().first()).value

    /** As the page asks it: in the list that the page shows. */
    private suspend fun move(id: String, key: AyahKey, down: Boolean) =
        shelf.move(id, key, down, collections.verses(id).first().map { it.key })

    private suspend fun opened(id: String): OpenCollection? =
        assertIs<AppResult.Success<OpenCollection?>>(shelf.collection(id).first()).value

    @Test
    fun before_anything_is_kept_the_shelf_is_empty() = runAppTest {
        assertTrue(content().isEmpty)
        // «العلامات» exists once a bookmark was ever set; with every bookmark off again the shelf is still empty.
        actions.toggleSaved(sabr)
        actions.toggleSaved(sabr)
        assertTrue(content().isEmpty)
    }

    @Test
    fun the_collections_are_the_named_ones_the_last_made_first() = runAppTest {
        actions.toggleSaved(sabr)
        shelf.create("الصبر")
        shelf.create("الدعاء")
        val names = content().collections.map { it.name }
        assertEquals(listOf("الدعاء", "الصبر"), names, "«العلامات» is not one of them")
        assertFalse(content().isEmpty)
    }

    @Test
    fun a_bookmark_says_its_surah_its_page_and_its_moment() = runAppTest {
        actions.toggleSaved(sabr)
        val row = content().bookmarks.single()
        assertEquals(BookmarkRun(sabr, sabr, start), row.run)
        assertEquals("البقرة", row.surahName)
        assertEquals(153, row.page, "the page its ayah is printed on")
    }

    @Test
    fun ayahs_kept_with_one_press_are_one_row_that_opens_at_the_first() = runAppTest {
        (1..5).forEach { actions.toggleSaved(AyahKey(67, it)) }
        collections.now = start + 3.minutes
        actions.toggleSaved(sabr)
        val rows = content().bookmarks
        assertEquals(listOf(sabr, AyahKey(67, 1)), rows.map { it.run.first }, "the last kept first")
        assertEquals(AyahKey(67, 5), rows.last().run.last)
        assertEquals("الملك", rows.last().surahName)
        assertEquals(1, rows.last().page, "the page of its first ayah")
    }

    @Test
    fun a_page_is_asked_for_once_however_often_the_shelf_changes() = runAppTest {
        actions.toggleSaved(sabr)
        content()
        content()
        assertEquals(1, quran.positionsAsked)
        actions.toggleSaved(kursi)
        content()
        assertEquals(2, quran.positionsAsked, "only the new bookmark's page")
    }

    @Test
    fun a_shelf_that_cannot_be_read_says_so() = runAppTest {
        actions.toggleSaved(sabr)
        quran.broken = true
        assertIs<AppResult.Failure>(shelf.content().first())
        assertIs<AppResult.Failure>(
            Shelf(quran, collections, actions, notes, words, study, parts, findings).content().first(),
        )
        quran.broken = false
        collections.broken = true
        assertIs<AppResult.Failure>(shelf.content().first(), "the kept data itself cannot be read")
        collections.broken = false
        notes.broken = true
        assertIs<AppResult.Failure>(shelf.content().first(), "the notes cannot be read")
    }

    @Test
    fun the_notes_are_rows_the_last_changed_first_each_with_its_place_and_its_first_line() = runAppTest {
        notes.put(NotePlace.of(sabr), "\n  ملاحظة على الصبر  \nوسطر ثانٍ")
        notes.now = start + 3.minutes
        notes.put(NotePlace(67, 1, 5), "على أول الملك")
        val rows = content().notes
        assertEquals(listOf(NotePlace(67, 1, 5), NotePlace.of(sabr)), rows.map { it.place })
        assertEquals(listOf("الملك", "البقرة"), rows.map { it.surahName })
        assertEquals(listOf("على أول الملك", "ملاحظة على الصبر"), rows.map { it.firstLine })
        assertEquals(start + 3.minutes, rows.first().changedAt)
        // A note alone is something kept: the shelf is not empty, though no ayah has a bookmark.
        assertFalse(content().isEmpty)
        assertEquals(emptyList(), content().bookmarks)
    }

    @Test
    fun the_ayahs_noted_are_counted_once_each_however_many_notes_stand_on_them() = runAppTest {
        assertEquals(0, content().notedAyahs)
        notes.put(NotePlace(67, 1, 5), "على الخمس")
        notes.put(NotePlace(67, 3, 3), "على الثالثة وحدها")
        notes.put(NotePlace(67, 4, 6), "على ثلاث ، منها واحدة جديدة")
        notes.put(NotePlace.of(sabr), "في سورة أخرى")
        assertEquals(4, content().notes.size)
        assertEquals(7, content().notedAyahs, "الملك ١ إلى ٦ and البقرة ١٥٣")
        notes.delete(NotePlace(67, 1, 5))
        assertEquals(5, content().notedAyahs, "الملك ٣ إلى ٦ and البقرة ١٥٣")
    }

    @Test
    fun an_ayah_of_a_collection_shows_its_own_note_wherever_the_ayah_is() = runAppTest {
        shelf.create("الصبر")
        shelf.create("الدعاء")
        val (dua, sabrId) = content().collections.map { it.id }
        actions.setCollected(listOf(sabr, kursi), sabrId, collected = true)
        actions.setCollected(listOf(sabr), dua, collected = true)
        assertEquals(emptyMap(), opened(sabrId)?.notes)

        notes.put(NotePlace.of(sabr), "ملاحظتي\nوسطرها الثاني")
        // A note on a run that holds the ayah is the run's, not the ayah's.
        notes.put(NotePlace(2, 250, 255), "على آيات تنتهي بآية الكرسي")
        assertEquals(mapOf(sabr to "ملاحظتي"), opened(sabrId)?.notes)
        assertEquals(mapOf(sabr to "ملاحظتي"), opened(dua)?.notes, "the note is the ayah's, not a collection's")

        // Taken out of a collection and put back, the ayah still has its note; so has it once the collection is gone.
        shelf.remove(sabrId, sabr)
        assertEquals(emptyMap(), opened(sabrId)?.notes)
        actions.setCollected(listOf(sabr), sabrId, collected = true)
        assertEquals(mapOf(sabr to "ملاحظتي"), opened(sabrId)?.notes)
        shelf.delete(sabrId)
        assertEquals(setOf(NotePlace(2, 250, 255), NotePlace.of(sabr)), content().notes.map { it.place }.toSet())
    }

    @Test
    fun a_collection_opens_with_its_ayahs_whole_in_the_person_s_order() = runAppTest {
        shelf.create("الصبر")
        val id = content().collections.single().id
        actions.setCollected(listOf(sabr, kursi), id, collected = true)
        val open = assertNotNull(opened(id))
        assertEquals("الصبر", open.name)
        assertEquals(listOf(sabr, kursi), open.verses.map { it.ayah.key })
        val first = open.verses.first()
        assertEquals("البقرة", first.surahName)
        assertEquals(listOf("كلمة", "من", "الآية"), first.marked.words, "the whole verse, as the data holds it")
        assertEquals(first.marked.words, first.bare.words)
        assertTrue(first.highlighted.isEmpty() && first.marked.lit.isEmpty() && first.bare.lit.isEmpty(), "nothing lit")
        assertEquals(4, first.ayah.words.size, "the Mushaf's words, the end mark among them")
    }

    @Test
    fun moving_goes_one_place_and_stops_at_the_ends() = runAppTest {
        shelf.create("الصبر")
        val id = content().collections.single().id
        val third = AyahKey(67, 1)
        actions.setCollected(listOf(sabr, kursi, third), id, collected = true)
        suspend fun order() = opened(id)?.verses?.map { it.ayah.key }

        move(id, third, down = false)
        assertEquals(listOf(sabr, third, kursi), order())
        move(id, sabr, down = true)
        assertEquals(listOf(third, sabr, kursi), order())
        move(id, third, down = false)
        move(id, kursi, down = true)
        assertEquals(listOf(third, sabr, kursi), order(), "the first has nothing above it, the last nothing under it")
        move(id, AyahKey(114, 1), down = true)
        assertEquals(listOf(third, sabr, kursi), order(), "an ayah that is not in it moves nothing")
    }

    @Test
    fun an_ayah_is_read_once_however_often_its_collection_changes() = runAppTest {
        shelf.create("الصبر")
        val id = content().collections.single().id
        actions.setCollected(listOf(sabr, kursi), id, collected = true)
        opened(id)
        val read = quran.ayahsRead
        move(id, kursi, down = false)
        opened(id)
        assertEquals(read, quran.ayahsRead)
    }

    @Test
    fun a_name_is_changed_only_to_one_that_can_be_used() = runAppTest {
        shelf.create("الصبر")
        shelf.create("الدعاء")
        val (dua, sabrId) = content().collections.map { it.id }
        assertTrue(shelf.rename(sabrId, "  آيات   الصبر "))
        assertEquals("آيات الصبر", opened(sabrId)?.name, "kept as a name is kept")
        assertFalse(shelf.rename(sabrId, "الدعاء"), "another collection has it")
        assertFalse(shelf.rename(sabrId, "   "), "nothing in it shows")
        assertEquals("آيات الصبر", opened(sabrId)?.name)
        assertTrue(shelf.rename(sabrId, "آيات الصبر"), "the name it has already is no one else's")
        assertEquals("الدعاء", opened(dua)?.name)
    }

    @Test
    fun making_a_collection_says_how_many_there_are_and_refuses_a_name_in_use() = runAppTest {
        assertEquals(1, shelf.create("الصبر")?.many)
        val second = shelf.create("الدعاء")
        assertEquals(2, second?.many)
        assertEquals("الدعاء", opened(assertNotNull(second).id)?.name, "it is opened by its own id")
        assertNull(shelf.create(" الصبر "))
        assertNull(shelf.create(""))
        assertEquals(2, content().collections.size)
        assertEquals(0, content().collections.first().verseCount, "a collection made here starts with no ayah")
    }

    @Test
    fun deleting_a_collection_never_takes_a_bookmark_off() = runAppTest {
        actions.toggleSaved(sabr)
        shelf.create("الصبر")
        shelf.create("الدعاء")
        val (dua, sabrId) = content().collections.map { it.id }
        actions.setCollected(listOf(sabr), sabrId, collected = true)
        actions.setCollected(listOf(sabr), dua, collected = true)

        shelf.delete(sabrId)
        assertNull(opened(sabrId), "it is gone, and its page with it")
        assertEquals(listOf(sabr), content().bookmarks.map { it.run.first }, "the bookmark stays")
        assertTrue(actions.saved(sabr).first())
        assertEquals(listOf(sabr), opened(dua)?.verses?.map { it.ayah.key }, "and so does the other collection")
    }

    @Test
    fun taking_an_ayah_out_of_a_collection_leaves_its_bookmark_and_its_other_collections() = runAppTest {
        actions.toggleSaved(sabr)
        shelf.create("الصبر")
        shelf.create("الدعاء")
        val (dua, sabrId) = content().collections.map { it.id }
        actions.setCollected(listOf(sabr, kursi), sabrId, collected = true)
        actions.setCollected(listOf(sabr), dua, collected = true)

        shelf.remove(sabrId, sabr)
        assertEquals(listOf(kursi), opened(sabrId)?.verses?.map { it.ayah.key })
        assertTrue(actions.saved(sabr).first(), "the bookmark stays")
        assertEquals(listOf(sabr), opened(dua)?.verses?.map { it.ayah.key })
        shelf.remove(sabrId, kursi)
        assertEquals(emptyList(), opened(sabrId)?.verses, "an empty collection is still a collection")
    }

    @Test
    fun the_bookmarks_are_not_a_collection_that_opens() = runAppTest {
        actions.toggleSaved(sabr)
        assertNull(opened(ShelfCollections.SAVED))
        assertNull(opened("no such collection"))
    }

    @Test
    fun a_study_holds_its_words_with_their_places_and_where_each_walk_stopped() = runAppTest {
        shelf.create("الصبر")
        val id = content().collections.single().id
        words.setKept(id, sabrWord, kept = true)
        words.setKept(id, shukr, kept = true)
        assertEquals(
            listOf(StudyWordRow(sabrWord, 3, null), StudyWordRow(shukr, 2, null)),
            opened(id)?.words,
            "in the order they were added",
        )
        assertNull(opened(id)?.goOn, "nobody has walked yet")

        words.stopAt(id, sabrWord, WordRange(AyahKey(67, 2), 1, 1))
        assertEquals(StudyWordRow(sabrWord, 3, 2), opened(id)?.goOn)
        words.now = start + 3.minutes
        words.stopAt(id, shukr, WordRange(AyahKey(2, 9), 2, 2))
        assertEquals(shukr, opened(id)?.goOn?.word, "the last one gone on with")
        // A walk that reached its end is not one to go on with; the one before it is.
        words.stopAt(id, shukr, WordRange(AyahKey(67, 9), 1, 1))
        assertEquals(true, opened(id)?.words?.last()?.finished)
        assertEquals(sabrWord, opened(id)?.goOn?.word)
    }

    @Test
    fun a_study_whose_words_cannot_be_read_says_so() = runAppTest {
        shelf.create("الصبر")
        val id = content().collections.single().id
        words.setKept(id, sabrWord, kept = true)
        study.broken = true
        assertIs<AppResult.Failure>(shelf.collection(id).first())
    }

    @Test
    fun a_study_is_made_with_the_question_it_asks() = runAppTest {
        shelf.create("الصلاة", "أين وردت؟")
        shelf.create("الزكاة", "  ")
        val (zakah, salah) = content().collections.map { it.id }
        assertEquals("أين وردت؟", opened(salah)?.question)
        assertEquals(null, opened(zakah)?.question)
    }

    @Test
    fun its_ayahs_stand_under_their_sections_and_those_in_none_come_last() = runAppTest {
        shelf.create("الصلاة")
        val id = content().collections.single().id
        val (a, b, c) = listOf(AyahKey(2, 3), AyahKey(2, 43), AyahKey(67, 1)).onEach {
            actions.setCollected(listOf(it), id, collected = true)
        }
        fun groups(open: OpenCollection?) =
            open?.groups.orEmpty().map { group -> group.section?.name to group.verses.map { it.ayah.key } }
        assertEquals(listOf(null to listOf(a, b, c)), groups(opened(id)))
        parts.newSection(id, "قسم")
        parts.newSection(id, "آخر")
        val (first, second) = parts.sections(id).first()
        listOf(a, c).forEach { parts.file(first.id, it, filed = true) }
        parts.file(second.id, c, filed = true)
        assertEquals(listOf("قسم" to listOf(a, c), "آخر" to listOf(c), null to listOf(b)), groups(opened(id)))
        // In its section the last ayah goes before the first, past the one between them that is in no section.
        shelf.move(id, c, down = false, shown = listOf(a, c))
        assertEquals(listOf("قسم" to listOf(c, a), "آخر" to listOf(c), null to listOf(b)), groups(opened(id)))
        shelf.move(id, c, down = true, shown = listOf(c, a))
        assertEquals(listOf(a, c), groups(opened(id)).first().second)
        // At the end of the list it is shown in there is nowhere to go.
        shelf.move(id, b, down = true, shown = listOf(b))
        parts.file(first.id, b, filed = true)
        assertEquals(listOf("قسم", "آخر"), groups(opened(id)).map { it.first }, "none is without a section now")
    }

    @Test
    fun a_word_of_a_study_moves_one_place_and_is_taken_out() = runAppTest {
        shelf.create("الصلاة")
        val id = content().collections.single().id
        listOf(sabrWord, shukr).forEach { words.setKept(id, it, kept = true) }
        shelf.moveWord(id, shukr, down = false)
        assertEquals(listOf(shukr, sabrWord), opened(id)?.words?.map { it.word })
        shelf.moveWord(id, shukr, down = false)
        shelf.moveWord(id, sabrWord, down = true)
        assertEquals(listOf(shukr, sabrWord), opened(id)?.words?.map { it.word })
        shelf.removeWord(id, shukr)
        assertEquals(listOf(sabrWord), opened(id)?.words?.map { it.word })
    }

    @Test
    fun what_was_concluded_in_a_study_is_on_its_page() = runAppTest {
        shelf.create("الصلاة")
        shelf.create("الزكاة")
        val (zakah, salah) = content().collections.map { it.id }
        findings.keep("f", salah, "ما خلصت إليه", FindingVisit("f", ""))
        parts.tie(salah, zakah, tied = true)
        assertEquals(listOf("ما خلصت إليه"), opened(salah)?.findings?.map { it.words })
        assertEquals(emptyList(), opened(zakah)?.findings)
        assertEquals(listOf("الصلاة"), opened(zakah)?.tied?.map { it.name })
    }
}
