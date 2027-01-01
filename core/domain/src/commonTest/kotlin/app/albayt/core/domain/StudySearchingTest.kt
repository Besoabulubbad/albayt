package app.albayt.core.domain

import app.albayt.core.common.AppResult
import app.albayt.core.model.AddedWord
import app.albayt.core.model.AyahKey
import app.albayt.core.model.FoundForm
import app.albayt.core.model.FoundGroups
import app.albayt.core.model.MushafWriting
import app.albayt.core.model.SearchArea
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.StudySearch
import app.albayt.core.model.StudyWord
import app.albayt.core.model.WordRange
import app.albayt.core.model.WordStanding
import app.albayt.core.model.WordTie
import app.albayt.core.model.WordWay
import app.albayt.core.quran.StudyFound
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Instant

/** What the advanced search's pages ask of it besides its results (design v10 Q7a, Q7b, Q7c). */
class StudySearchingTest {

    private val actions = AyahActions(ShelfQuran(), ShelfCollections())
    private val kept = StudyWordsInMemory()
    private val place = WordRange(AyahKey(2, 3), 1, 1)
    private val salah = StudyWord.Form("صَلَوٰة", "صلو")
    private val one = StudySearch(SoughtWord("الصلاة"))

    private fun searching(searches: FewSearches) = StudySearching(searches, ShelfQuran(), actions, kept)
    private fun <T> AppResult<T>.value(): T = assertIs<AppResult.Success<T>>(this).value

    @Test
    fun a_word_s_ways_are_counted_and_its_own_writing_is_named_only_where_none_was_found_as_typed() = runAppTest {
        var drawn = false
        val searches = FewSearches(
            groups = FoundGroups(listOf(FoundForm(listOf(salah), listOf(place))), emptyList()),
            writings = listOf(MushafWriting("الصلوة", 58), MushafWriting("والصلوة", 3)),
        ) {
            // The second writing's places are all the first one's too, so it is not offered beside it.
            val written = it.first.text != "الصلاة"
            if (it.first.way == WordWay.AsDrawn && !drawn && !written) StudyFound.NOTHING else foundAt(listOf(place))
        }
        val ways = searching(searches).ways(" الصلاة ").value()
        assertEquals(0, ways.places[WordWay.AsDrawn])
        assertNull(ways.places[WordWay.Marked])
        assertEquals(listOf(MushafWriting("الصلوة", 1)), ways.writings, "with what a press of it finds")
        assertEquals(listOf<StudyWord>(salah), ways.forms)
        assertEquals(listOf("صلو"), ways.roots)
        drawn = true
        val marked = searching(searches).ways("الصَّلوة").value()
        assertEquals(emptyList(), marked.writings)
        assertEquals(WordWay.entries.toSet(), marked.places.keys, "a mark was typed, so it may be matched")
        assertEquals(emptyMap(), searching(searches).ways("  ").value().places)
    }

    @Test
    fun the_nearest_searches_let_go_of_one_condition_each_and_find_something() = runAppTest {
        val zakah = AddedWord(SoughtWord("الزكاة", WordWay.Root), WordTie.RightAfter)
        val all = StudySearch(
            SoughtWord("الصلاة", WordWay.Root),
            listOf(zakah),
            SearchArea.Juz(30),
            WordStanding.Last,
            SoughtWord("الصيام"),
        )
        val offered = StudySearching.looserThan(all)
        assertEquals(
            listOf(
                LooserBy.Tie("الزكاة"),
                LooserBy.Word("الزكاة"),
                LooserBy.Area,
                LooserBy.Standing,
                LooserBy.Without("الصيام"),
            ),
            offered.map { it.first },
        )
        val near = searching(
            FewSearches { if (it.area == SearchArea.WholeQuran) foundAt(listOf(place)) else StudyFound.NOTHING },
        ).looser(all).value()
        assertEquals(listOf(LooserSearch(LooserBy.Area, all.copy(area = SearchArea.WholeQuran), 1)), near)
        // A word that is either of two is no condition: it is never what stands in the way.
        val either = one.copy(added = listOf(zakah.copy(tie = WordTie.Either)))
        assertEquals(
            listOf<LooserBy>(
                LooserBy.Way("الصلاة", WordWay.Root),
            ),
            StudySearching.looserThan(either).map { it.first },
        )
    }

    @Test
    fun the_kept_searches_are_one_row_each_the_last_used_first() = runAppTest {
        actions.newCollection("الأولى", emptyList())
        actions.newCollection("الثانية", emptyList())
        val (second, first) = listOf("الثانية", "الأولى").map { name ->
            actions.studies().first().first { it.name == name }.id
        }
        val other = one.copy(standing = WordStanding.First)
        kept.setKept(first, StudyWord.Search(one), kept = true)
        kept.setKept(second, StudyWord.Search(one), kept = true)
        kept.setKept(second, StudyWord.Search(other), kept = true)
        kept.setKept(second, salah, kept = true)
        val searching = searching(FewSearches { foundAt(listOf(place)) })
        kept.now = Instant.fromEpochMilliseconds(5_000)
        searching.used(KeptSearchRow(one, second, "الثانية", 1, 1))
        val rows = searching.keptSearches().first().value()
        assertEquals(listOf(one, other), rows.map { it.search })
        assertEquals("الثانية", rows.first().studyName, "the study it was last used in")
        assertEquals(listOf(1, 1), rows.map { it.places })
    }
}
