package app.albayt.core.domain

import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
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
    private val shelf = Shelf(quran, collections, actions)

    private val sabr = AyahKey(2, 153)
    private val kursi = AyahKey(2, 255)

    private suspend fun content(): ShelfContent =
        assertIs<AppResult.Success<ShelfContent>>(shelf.content().first()).value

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
        assertIs<AppResult.Failure>(Shelf(quran, collections, actions).content().first())
        quran.broken = false
        collections.broken = true
        assertIs<AppResult.Failure>(shelf.content().first(), "the kept data itself cannot be read")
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

        shelf.move(id, third, down = false)
        assertEquals(listOf(sabr, third, kursi), order())
        shelf.move(id, sabr, down = true)
        assertEquals(listOf(third, sabr, kursi), order())
        shelf.move(id, third, down = false)
        shelf.move(id, kursi, down = true)
        assertEquals(listOf(third, sabr, kursi), order(), "the first has nothing above it, the last nothing under it")
        shelf.move(id, AyahKey(114, 1), down = true)
        assertEquals(listOf(third, sabr, kursi), order(), "an ayah that is not in it moves nothing")
    }

    @Test
    fun an_ayah_is_read_once_however_often_its_collection_changes() = runAppTest {
        shelf.create("الصبر")
        val id = content().collections.single().id
        actions.setCollected(listOf(sabr, kursi), id, collected = true)
        opened(id)
        val read = quran.ayahsRead
        shelf.move(id, kursi, down = false)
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
        assertEquals(1, shelf.create("الصبر"))
        assertEquals(2, shelf.create("الدعاء"))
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
}
