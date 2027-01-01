package app.albayt.core.domain

import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
import app.albayt.core.model.StudyWord
import app.albayt.core.model.WordPlaces
import app.albayt.core.model.WordRange
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Where a walk of a word's places goes on, and a word's own new study (design v10 Q9, C5; ADR 0069). */
class StudyingTest {

    private val quran = ShelfQuran()
    private val actions = AyahActions(quran, ShelfCollections())
    private val kept = StudyWordsInMemory()
    private val word = StudyWord.Form("صَبْر", "صبر")
    private val places = WordPlaces(word, listOf(3, 9, 9, 20).mapIndexed { i, ayah -> place(ayah, i + 1) })
    private val studying by lazy {
        Studying(quran, FewWords(mapOf(word to places.places)), verses(quran), actions, kept)
    }

    private fun place(ayah: Int, at: Int) = WordRange(AyahKey(2, ayah), at, at)

    private suspend fun study(): String {
        assertEquals(1, studying.newStudy("الصبر", word))
        return studying.studies().first().single().id
    }

    @Test
    fun a_new_study_for_a_word_gathers_from_it_at_once() = runAppTest {
        val id = study()
        assertEquals(setOf(id), studying.studiesWith(word).first())
        assertNull(studying.newStudy(" الصبر ", word), "a name one of them has makes none")
        assertEquals(1, studying.studies().first().size)
        studying.setKept(id, word, kept = false)
        assertEquals(emptySet(), studying.studiesWith(word).first())
    }

    @Test
    fun a_walk_goes_on_where_it_stopped_and_one_at_its_end_begins_again() = runAppTest {
        val id = study()
        assertEquals(1, studying.goesOnAt(id, places), "nobody has walked it")
        studying.stopAt(id, word, places.places[2])
        assertEquals(3, studying.goesOnAt(id, places), "the second place of one ayah is its own")
        studying.stopAt(id, word, places.places.last())
        assertEquals(1, studying.goesOnAt(id, places))
        assertEquals(1, studying.goesOnAt("gone", places), "a study that is no longer there")
    }

    @Test
    fun a_place_the_data_has_moved_goes_on_at_the_first_one_after_it() {
        assertEquals(2, places.numberOf(place(5, 1)))
        assertEquals(4, places.numberOf(place(99, 1)), "past them all: the last")
    }

    @Test
    fun an_ayah_has_its_neighbours_past_a_surah_s_end_and_its_context_only_within_it() = runAppTest {
        suspend fun ayah(surah: Int, ayah: Int) =
            assertNotNull((studying.ayah(AyahKey(surah, ayah)) as? AppResult.Success)?.value)
        assertNull(ayah(2, 1).before, "the first ayah there is")
        assertEquals(AyahKey(2, 2), ayah(2, 1).after)
        assertEquals(AyahKey(114, 1), ayah(113, 5).after, "past a surah's end")
        assertEquals(AyahKey(113, 5), ayah(114, 1).before)
        assertNull(ayah(114, 6).after, "the last ayah of all")

        suspend fun around(surah: Int, ayah: Int) =
            assertNotNull((studying.around(AyahKey(surah, ayah), 2) as? AppResult.Success)?.value)
        assertEquals(emptyList(), around(114, 1).before, "never of the surah before it")
        assertEquals(listOf(2, 3), around(114, 1).after.map { it.ayah.key.ayah })
        assertEquals(listOf(4, 5), around(114, 6).before.map { it.ayah.key.ayah })
        assertEquals(emptyList(), around(114, 6).after)
        assertNull((studying.ayah(AyahKey(114, 7)) as? AppResult.Success)?.value, "no such ayah")
    }
}
