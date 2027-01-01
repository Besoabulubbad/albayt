package app.albayt.feature.study

import app.albayt.core.common.AppError
import app.albayt.core.common.Problem
import app.albayt.core.domain.ComparedSide
import app.albayt.core.domain.ComparedWord
import app.albayt.core.domain.ComparedWords
import app.albayt.core.domain.WaysOfAWord
import app.albayt.core.model.AddedWord
import app.albayt.core.model.AyahKey
import app.albayt.core.model.Neighbour
import app.albayt.core.model.NeighbourCount
import app.albayt.core.model.Neighbours
import app.albayt.core.model.SharedRun
import app.albayt.core.model.SimilarAyah
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.StudySearch
import app.albayt.core.model.StudyWord
import app.albayt.core.model.WordRange
import app.albayt.core.model.WordSide
import app.albayt.core.model.WordWay
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.dataOrNull

/**
 * Words together in their states: «الجوار» (design v10 C3) and its whole lists, «المتشابهة» of an ayah (Q8b), «الآيات
 * المتشابهة» of the shelf (Q1c) and «قارن كلمتين» (Q7e). The words and the counts are the board's; the verses are of
 * الفاتحة for the picture, and what is lit in them there is of the picture too.
 */
internal val togetherSnapshots = listOf(
    SnapshotCase("study_word_beside", fullMatrix = true, screen = SnapshotScreen.Page) { WordStudyScreen(near, {}) },
    SnapshotCase("study_beside_all", fullMatrix = true) { BesideScreen(all, {}) },
    SnapshotCase("study_beside_error") {
        BesideScreen(all.copy(rows = ScreenState.Error(broken), problem = Problem.of(broken)), {})
    },

    SnapshotCase("study_ayah_alike", fullMatrix = true, screen = SnapshotScreen.WidePage) {
        AyahStudyScreen(alike, {})
    },
    SnapshotCase("study_ayah_alike_none", fullMatrix = true) {
        AyahStudyScreen(
            alike.copy(alike = AyahAlike(StudySamples.five(), emptyList()), shown = emptyMap()),
            {},
        )
    },

    SnapshotCase("study_alike", fullMatrix = true, screen = SnapshotScreen.Page) { AlikeScreen(runs, {}) },
    SnapshotCase("study_alike_loading") { AlikeContent(AlikeUiState(), blocks = true, onIntent = {}) },
    SnapshotCase("study_alike_error") {
        AlikeScreen(AlikeUiState(ScreenState.Error(broken), problem = Problem.of(broken)), {})
    },

    SnapshotCase("study_compare", fullMatrix = true, screen = SnapshotScreen.Page) { CompareScreen(compared, {}) },
    SnapshotCase("study_compare_blank", fullMatrix = true) { CompareScreen(CompareUiState(), {}) },
    SnapshotCase("study_compare_none") {
        CompareScreen(
            compared.copy(side = ComparedSide.Second, found = FoundUiState(counts = ScreenState.Empty)),
            {},
        )
    },
    SnapshotCase("study_compare_ways", fullMatrix = true) {
        CompareScreen(compared.copy(choosing = true, ways = ways), {}, reducedMotion = true)
    },
    SnapshotCase("study_compare_error") { CompareScreen(CompareUiState(problem = Problem.of(broken)), {}) },
)

private val broken = AppError.Unexpected()
private val salah = StudyWord.Form("صَلَوٰة", "صلو")
private val zakah = StudyWord.Form("زَكَوٰة", "زكو")

private fun beside(side: WordSide, by: Neighbour, count: Int) = NeighbourCount(StudyWord.Beside(salah, side, by), count)

private fun beside(side: WordSide, vararg rows: Pair<String, Int>) =
    rows.map { (name, count) -> beside(side, Neighbour.Word(StudyWord.Form(name, null)), count) }

/** C3, with the words and the counts the board draws. */
internal val near = drawn.copy(
    part = WordPart.Beside,
    word = ScreenState.Content(
        requireNotNull(drawn.word.dataOrNull).copy(
            neighbours = Neighbours(
                before = beside(WordSide.Before, "أَقَامَ" to 39, "عَلَىٰ" to 6, "إِنّ" to 4) +
                    beside(WordSide.Before, Neighbour.Edge, 2),
                after = beside(WordSide.After, "ءَاتَى" to 19, "إِنّ" to 5, "مِن" to 4, "ذَٰلِك" to 2),
                with = beside(WordSide.With, "ٱللَّه" to 41, "أَقَامَ" to 40),
            ),
        ),
    ),
)

internal val all = BesideUiState(
    form = salah,
    side = WordSide.Before,
    rows = ScreenState.Content(requireNotNull(near.word.dataOrNull?.neighbours).before),
)

private val key = AyahKey(1, 5)

internal val alike = ayah.copy(
    part = AyahPart.Alike,
    alike = AyahAlike(
        StudySamples.five(1, 2),
        listOf(2, 6, 7).map { SimilarAyah(AyahKey(1, it), 4, emptyList()) },
    ),
    shown = mapOf(0 to StudySamples.two(1, 2), 1 to StudySamples.six(1, 2), 2 to StudySamples.seven(1, 2)),
)

internal val runs = AlikeUiState(
    runs = ScreenState.Content(
        listOf(
            SharedRun(StudyWord.Run(WordRange(AyahKey(1, 7), 1, 9)), 2),
            SharedRun(StudyWord.Run(WordRange(key, 1, 4)), 6),
            SharedRun(StudyWord.Run(WordRange(AyahKey(1, 2), 1, 4)), 11),
        ),
    ),
    shown = mapOf(
        0 to StudySamples.seven(1, 2, 3, 4),
        1 to StudySamples.five(1, 2, 3, 4),
        2 to StudySamples.two(1, 2, 3, 4),
    ),
)

internal val compared = CompareUiState(
    search = StudySearch(SoughtWord("الصلاة"), added = listOf(AddedWord(SoughtWord("الزكاة")))),
    compared = ComparedWords(
        first = ComparedWord(SoughtWord("الصلاة"), salah, places = 83, ayahs = 78, surahs = 31),
        second = ComparedWord(SoughtWord("الزكاة"), zakah, places = 32, ayahs = 32, surahs = 19),
        ayahs = mapOf(ComparedSide.Together to 26, ComparedSide.First to 52, ComparedSide.Second to 6),
    ),
    found = found,
)

private val ways = listOf(
    WaysOfAWord(mapOf(WordWay.AsTyped to 67, WordWay.AsDrawn to 0, WordWay.AllForms to 83, WordWay.Root to 99)),
    WaysOfAWord(mapOf(WordWay.AsTyped to 30, WordWay.AsDrawn to 0, WordWay.AllForms to 32, WordWay.Root to 59)),
)
