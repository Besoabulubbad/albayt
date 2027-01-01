package app.albayt.feature.study

import app.albayt.core.common.AppError
import app.albayt.core.common.Problem
import app.albayt.core.domain.AyahHit
import app.albayt.core.domain.FoundAyah
import app.albayt.core.domain.KeptSearchRow
import app.albayt.core.domain.LooserBy
import app.albayt.core.domain.LooserSearch
import app.albayt.core.domain.WaysOfAWord
import app.albayt.core.model.AddedWord
import app.albayt.core.model.AyahKey
import app.albayt.core.model.MushafWriting
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.SearchArea
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.StudySearch
import app.albayt.core.model.StudyWord
import app.albayt.core.model.Surah
import app.albayt.core.model.WholeShape
import app.albayt.core.model.WordRange
import app.albayt.core.model.WordStanding
import app.albayt.core.model.WordTie
import app.albayt.core.model.WordWay
import app.albayt.core.model.WrittenShape
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.dataOrNull

/**
 * The advanced search in its states (design v10 Q7a, Q7, Q7b, Q7c) and how the Mushaf writes a form (C2). As on the
 * pages beside them, the verses are of الفاتحة for the picture and the counts are the board's: the app's own are
 * proven over the whole Quran (docs/testing/search.md).
 */
internal val searchSnapshots = listOf(
    SnapshotCase("search_start", fullMatrix = true, screen = SnapshotScreen.Page) { SearchStartScreen(start, {}) },
    SnapshotCase("search_start_none") { SearchStartScreen(SearchStartUiState(ScreenState.Empty), {}) },
    SnapshotCase("search_start_error") { SearchStartScreen(SearchStartUiState(ScreenState.Error(broken)), {}) },

    SnapshotCase("search_conditions", fullMatrix = true, screen = SnapshotScreen.Page) {
        ConditionsScreen(conditions, {})
    },
    SnapshotCase("search_conditions_blank", fullMatrix = true) { ConditionsScreen(ConditionsUiState(), {}) },
    SnapshotCase("search_conditions_none") { ConditionsScreen(conditions.copy(found = 0), {}) },
    SnapshotCase("search_conditions_error") {
        ConditionsScreen(ConditionsUiState(problem = Problem.of(broken)), {})
    },
    sheet("ways", ConditionSheet.Ways(WordAt.First)),
    sheet("tie", ConditionSheet.Tie(0)),
    sheet("area", ConditionSheet.Area),
    sheet("surahs", ConditionSheet.Surahs),
    sheet("juz", ConditionSheet.Juz),
    sheet("ayahs", ConditionSheet.Ayahs),
    sheet("standing", ConditionSheet.Standing),
    sheet("without", ConditionSheet.Without),

    SnapshotCase("search_found", fullMatrix = true, screen = SnapshotScreen.Page) { FoundScreen(found, {}) },
    // A kept search while «دراسة» is closed for the person (Q8L): the simple list.
    SnapshotCase("search_found_locked", fullMatrix = true) { FoundScreen(found.copy(locked = true), {}) },
    SnapshotCase("search_found_beside") { FoundScreen(beside, {}) },
    SnapshotCase("search_found_forms", fullMatrix = true) { FoundScreen(byForm, {}) },
    SnapshotCase("search_found_surahs") { FoundScreen(bySurah, {}) },
    SnapshotCase("search_found_keep", fullMatrix = true) {
        FoundScreen(found.copy(keeping = true), {}, reducedMotion = true)
    },
    SnapshotCase("search_found_none", fullMatrix = true) { FoundScreen(none, {}) },
    SnapshotCase("search_found_none_near") { FoundScreen(none.copy(looser = emptyList()), {}) },
    SnapshotCase("search_found_loading") {
        FoundContent(found.copy(counts = ScreenState.Loading), blocks = true, onIntent = {})
    },
    SnapshotCase("search_found_error") {
        FoundScreen(found.copy(counts = ScreenState.Error(broken), problem = Problem.of(broken)), {})
    },

    SnapshotCase("study_word_shapes", fullMatrix = true, screen = SnapshotScreen.Page) {
        WordStudyScreen(drawn, {})
    },
)

private fun sheet(name: String, sheet: ConditionSheet) =
    SnapshotCase("search_sheet_$name", fullMatrix = name in setOf("ways", "ayahs", "without", "surahs")) {
        // «دون كلمة» opens with nothing typed, so with nothing to count.
        val ways = if (sheet == ConditionSheet.Without) WaysOfAWord(emptyMap()) else conditions.ways
        ConditionsScreen(conditions.copy(sheet = sheet, ways = ways), {}, reducedMotion = true)
    }

private val broken = AppError.Unexpected()

private val names = mapOf(1 to "الفاتحة", 2 to "البقرة", 3 to "آل عمران", 4 to "النساء", 5 to "المائدة")

private fun tied(tie: WordTie, second: String = "الزكاة") =
    StudySearch(SoughtWord("الصلاة"), listOf(AddedWord(SoughtWord(second), tie)))

private val start = SearchStartUiState(
    kept = ScreenState.Content(
        listOf(
            KeptSearchRow(tied(WordTie.SameAyah), "c1", "الصلاة", ayahs = 26, places = 28),
            // The same words looked for elsewhere: each of the two says its conditions.
            KeptSearchRow(tied(WordTie.SameAyah).copy(area = SearchArea.Juz(1)), "c1", "الصلاة", 3, 3),
            KeptSearchRow(StudySearch(SoughtWord("صلى على")), "c2", "الدعاء في القرآن", ayahs = 5, places = 5),
        ),
    ),
    surahNames = names,
)

internal val conditions = ConditionsUiState(
    search = tied(WordTie.SameAyah),
    found = 26,
    surahs = names.map { (number, name) -> Surah(number, name, 7, RevelationPlace.Meccan, number, 1) },
    ways = WaysOfAWord(
        places = mapOf(
            WordWay.AsTyped to 67,
            WordWay.AsDrawn to 0,
            WordWay.AllForms to 83,
            WordWay.Root to 99,
        ),
        writings = listOf(MushafWriting("الصلوة", 58)),
        forms = listOf(StudyWord.Form("صَلَوٰة", "صلو")),
        roots = listOf("صلو"),
    ),
    ayahs = TypedAyahs("البقرة ١", "آل عمران", AyahKey(2, 1), null),
)

private val two = WordRange(AyahKey(1, 2), 2, 2)
private val five = WordRange(AyahKey(1, 5), 2, 2)
private val six = WordRange(AyahKey(1, 6), 2, 2)
private val seven = WordRange(AyahKey(1, 7), 2, 2)

private val shown: Map<AyahHit, FoundAyah> = mapOf(
    AyahHit(two.key, listOf(two)) to StudySamples.two(2),
    AyahHit(five.key, listOf(five)) to StudySamples.five(2),
    AyahHit(six.key, listOf(six)) to StudySamples.six(2),
    AyahHit(seven.key, listOf(seven)) to StudySamples.seven(2),
)

private fun verse(place: WordRange, beside: Beside? = null) = FoundLine.Verse(AyahHit(place.key, listOf(place)), beside)

internal val found = FoundUiState(
    search = tied(WordTie.SameAyah),
    counts = ScreenState.Content(FoundCounts(ayahs = 26, places = 28, surahs = 14)),
    lines = listOf(two, five, six, seven).map { verse(it) },
    shown = shown,
    surahNames = names,
)

/** The second word is in the ayah after; the search is kept in two studies, and had more words than are searched. */
private val beside = found.copy(
    search = tied(WordTie.NextAyah),
    counts = ScreenState.Content(FoundCounts(ayahs = 2, places = 2, surahs = 1, dropped = true)),
    lines = listOf(verse(five), verse(six, Beside.After), verse(seven)),
    keptIn = listOf("الصلاة", "الدعاء في القرآن"),
)

internal val byForm = found.copy(
    look = FoundLook.ByForm,
    lines = listOf(
        FoundLine.Part(PartName.Form(listOf(StudyWord.Form("صَلَوٰة", "صلو"))), 26, open = true),
        verse(two),
        verse(five),
        FoundLine.Part(PartName.Form(listOf(StudyWord.Form("مُصَلِّين", "صلو"))), 2, open = false),
    ),
)

private val bySurah = found.copy(
    look = FoundLook.BySurah,
    lines = names.keys.map { FoundLine.Part(PartName.Surah(it), if (it == 1) 1 else 6, open = false) },
)

internal val none = FoundUiState(
    search = tied(WordTie.RightAfter).copy(standing = WordStanding.First, without = SoughtWord("الصيام")),
    counts = ScreenState.Empty,
    surahNames = names,
    looser = listOf(
        LooserSearch(LooserBy.Tie("الزكاة"), tied(WordTie.SameAyah), 26),
        LooserSearch(LooserBy.Word("الزكاة"), StudySearch(SoughtWord("الصلاة")), 62),
        LooserSearch(LooserBy.Without("الصيام"), tied(WordTie.RightAfter), 1),
    ),
)

/** C2, with the letters and the counts the board draws. */
internal val drawn = word.copy(
    part = WordPart.Shapes,
    word = ScreenState.Content(
        requireNotNull(word.word.dataOrNull).copy(
            shapes = listOf(
                shape("صلوة", 67, "الصلوة" to 58, "صلوة" to 6, "بالصلوة" to 3),
                shape("صلوت", 9, "الصلوت" to 5, "صلوت" to 4),
                shape("صلات", 7, "صلاتهم" to 5, "صلاته" to 2),
            ),
        ),
    ),
)

private fun shape(letters: String, places: Int, vararg wholes: Pair<String, Int>): WrittenShape {
    val form = StudyWord.Form("صَلَوٰة", "صلو")
    return WrittenShape(
        letters,
        places,
        wholes.map { (whole, count) -> WholeShape(StudyWord.Shape(form, whole), count) },
    )
}
