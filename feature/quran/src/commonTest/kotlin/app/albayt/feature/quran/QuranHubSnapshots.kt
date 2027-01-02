package app.albayt.feature.quran

import app.albayt.core.common.AppError
import app.albayt.core.common.Problem
import app.albayt.core.domain.AdvancedAnswer
import app.albayt.core.domain.AdvancedSearch
import app.albayt.core.domain.AyahHit
import app.albayt.core.domain.Change
import app.albayt.core.domain.FormsRule
import app.albayt.core.domain.IndexPart
import app.albayt.core.domain.IndexQuarter
import app.albayt.core.domain.QuranIndex
import app.albayt.core.domain.SearchAnswer
import app.albayt.core.domain.SearchLevel
import app.albayt.core.domain.SearchPlace
import app.albayt.core.domain.TypedPlace
import app.albayt.core.domain.WayOn
import app.albayt.core.domain.WordsRule
import app.albayt.core.model.AyahKey
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.StudyWord
import app.albayt.core.model.Surah
import app.albayt.core.model.TextForm
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen
import app.albayt.core.ui.ScreenState

/**
 * قُرآن outside the reader (the index is design v10 Q1) in its states. The verse is الفاتحة ٢, the sample used across
 * the screenshot suites; the real screen takes its words from the bundled text. Light and dark at 100, 130 and
 * 200 %, also at 320 dp.
 */
internal val quranHubSnapshots = listOf(
    // Q1. On a phone on its side the field and the tabs give way to the list; on a tablet it keeps its column.
    SnapshotCase("quran_index", fullMatrix = true, screen = SnapshotScreen.Page) {
        QuranIndexScreen(QuranIndexUiState(ScreenState.Content(index)), {})
    },
    // Q1b.
    SnapshotCase("quran_index_juz", fullMatrix = true) {
        QuranIndexScreen(QuranIndexUiState(ScreenState.Content(firstJuz), IndexTab.Juz), {})
    },
    SnapshotCase("quran_index_menu") {
        QuranIndexScreen(QuranIndexUiState(ScreenState.Content(index), menu = true), {}, reducedMotion = true)
    },
    // The wait of 400 ms before the blocks is the screen's own; the picture is of the blocks once they show.
    SnapshotCase("quran_index_loading") { QuranIndexContent(QuranIndexUiState(), blocks = true, onIntent = {}) },
    SnapshotCase("quran_index_error") {
        QuranIndexScreen(QuranIndexUiState(ScreenState.Error(AppError.Unexpected())), {})
    },
    SnapshotCase("search_recent") { SearchScreen(SearchUiState(recent = listOf("الصبر والصلاة", "الحمد")), {}) },
    SnapshotCase("search_results", fullMatrix = true) { SearchScreen(oneWord, {}) },
    // Q6 in each form of «عرض الآيات وأسماء السور» (ADR 0050). The first is the one the app starts with, the
    // printed shape, here while the pages' fonts are not on the device (Digital Khatt, by the same rules); it is
    // also drawn as a whole page, in its column.
    SnapshotCase("search_list", fullMatrix = true, screen = SnapshotScreen.Page) { SearchScreen(several, {}) },
    SnapshotCase("search_list_marked", fullMatrix = true) {
        SearchScreen(several.copy(form = TextForm.Marked), {})
    },
    SnapshotCase("search_list_bare", fullMatrix = true) {
        SearchScreen(several.copy(form = TextForm.Bare), {})
    },
    // «ادرس هذه الكلمة» over the results (Q6), for a typed word that two words of the text are written as.
    SnapshotCase("search_list_study", fullMatrix = true) {
        val words = listOf(StudyWord.Form("حَمْد", "حمد"), StudyWord.Written("لَهُمْ"))
        SearchScreen(several.copy(studies = words), {})
    },
    // Words in a row: as typed, with what is attached, and the words apart. Three readings, the widest row there is.
    SnapshotCase("search_phrase", fullMatrix = true) { SearchScreen(phrase, {}) },
    SnapshotCase("search_widened", fullMatrix = true) { SearchScreen(widened, {}) },
    // A phrase with a word wrong: the nearest ayahs, and the words apart beside them (search-rules §5).
    SnapshotCase("search_nearest", fullMatrix = true) { SearchScreen(nearest, {}) },
    SnapshotCase("search_place_nothing") { SearchScreen(placeOnly, {}) },
    SnapshotCase("search_quick", fullMatrix = true) { SearchScreen(quick, {}) },
    SnapshotCase("search_before_typing", fullMatrix = true) { SearchScreen(SearchUiState(recent = recent), {}) },
    SnapshotCase("search_open_surah") { SearchScreen(surahNamed, {}) },
    SnapshotCase("search_open_range") { SearchScreen(opening("٢:٢١٩-٢٢٠", range, "البقرة", ayahs = 286), {}) },
    SnapshotCase("search_open_page") { SearchScreen(opening("٢٥٥", TypedPlace.Page(255)), {}) },
    SnapshotCase("search_open_juz") { SearchScreen(opening("جزء ٢٩", TypedPlace.Juz(29), page = 562), {}) },
    SnapshotCase("search_advanced", fullMatrix = true) { SearchScreen(advanced.copy(panelOpen = true), {}) },
    SnapshotCase("search_advanced_results") { SearchScreen(advanced, {}) },
    SnapshotCase("search_advanced_nothing", fullMatrix = true) { SearchScreen(nothingChosen, {}) },
    // A search that could not be run (docs/specs/errors.md): the page's own first line, the cause's line, the one
    // button; and what is said when trying again failed once more.
    SnapshotCase("search_failed", fullMatrix = true) {
        SearchScreen(SearchUiState(query = "الحمد", problem = Problem.of(AppError.Unexpected())), {})
    },
    SnapshotCase("search_failed_again") {
        SearchScreen(SearchUiState(query = "الحمد", problem = Problem.of(AppError.Unexpected(), again = true)), {})
    },
) + downloadsSnapshots

private val fatiha = Surah(1, "الفاتحة", 7, RevelationPlace.Meccan, 5, 1)
private val baqara = Surah(2, "البقرة", 286, RevelationPlace.Medinan, 87, 2)
private val nas = Surah(114, "الناس", 6, RevelationPlace.Meccan, 21, 604)

/** The three surahs the search's pictures list. */
private val someSurahs = listOf(fatiha, baqara, nas)

/** The index as Q1 draws its start: a juz that opens with a surah, and juz that start inside one. */
private val index = QuranIndex(
    surahs = listOf(fatiha, baqara, Surah(3, "آل عمران", 200, RevelationPlace.Medinan, 89, 50), nas),
    juz = listOf(
        IndexPart(1, 1, 1, "الفاتحة", 1),
        IndexPart(2, 22, 2, "البقرة", 142),
        IndexPart(3, 42, 2, "البقرة", 253),
        IndexPart(4, 62, 3, "آل عمران", 93),
    ),
    hizbs = listOf(IndexPart(1, 1, 1, "الفاتحة", 1), IndexPart(2, 11, 2, "البقرة", 75)),
    // The first juz's two hizbs in quarters, as the Mushaf has them.
    quarters = listOf(
        IndexQuarter(1, 0, 1, "الفاتحة", 1),
        IndexQuarter(1, 1, 5, "البقرة", 26),
        IndexQuarter(1, 2, 7, "البقرة", 44),
        IndexQuarter(1, 3, 9, "البقرة", 60),
        IndexQuarter(2, 0, 11, "البقرة", 75),
        IndexQuarter(2, 1, 14, "البقرة", 92),
        IndexQuarter(2, 2, 17, "البقرة", 106),
        IndexQuarter(2, 3, 19, "البقرة", 124),
        IndexQuarter(3, 0, 22, "البقرة", 142),
    ),
)

/** The first juz whole, and the start of the second. */
private val firstJuz = index.copy(juz = index.juz.take(2))

private val hit = AyahHit(AyahKey(1, 2), emptyList())

private fun answer(
    level: SearchLevel?,
    counts: Map<SearchLevel, Int>,
    places: Int? = null,
    place: TypedPlace? = null,
) = SearchAnswer(level, listOf(hit), counts, places, quoted = false, emptyList(), emptyMap(), place, "الفاتحة")

private val oneWord = SearchUiState(
    query = "الحمد",
    answer = answer(SearchLevel.Attached, mapOf(SearchLevel.AsWritten to 1, SearchLevel.Attached to 23), places = 24),
    level = SearchLevel.Attached,
    places = 24,
    hits = listOf(hit),
    shown = listOf(SearchSamples.one),
)

/** A word found in three ayahs: the list as a person reads it, with a phrase matched and two matches in one ayah. */
private val several = oneWord.copy(
    answer = answer(SearchLevel.Attached, mapOf(SearchLevel.AsWritten to 3, SearchLevel.Attached to 3), places = 4),
    places = 4,
    hits = List(3) { hit },
    shown = SearchSamples.several,
)

private val phrase = several.copy(
    query = "رب العالمين",
    answer = answer(
        SearchLevel.Attached,
        mapOf(SearchLevel.AsWritten to 34, SearchLevel.Attached to 40, SearchLevel.AllWords to 42),
        places = 40,
    ),
    places = null,
    hits = List(40) { hit },
)

private val widened = oneWord.copy(
    query = "حمد رب",
    answer = answer(
        SearchLevel.AllForms,
        mapOf(SearchLevel.AsWritten to 0, SearchLevel.AllWords to 6, SearchLevel.AllForms to 42),
    ),
    level = SearchLevel.AllForms,
    places = null,
    shown = SearchSamples.several.take(1),
    hits = List(42) { hit },
)

private val nearest = oneWord.copy(
    query = "والحمد رب العالمين",
    answer = answer(
        SearchLevel.Nearest,
        mapOf(SearchLevel.AsWritten to 0, SearchLevel.Nearest to 1, SearchLevel.AllWords to 6),
    ),
    level = SearchLevel.Nearest,
    places = null,
)

private val placeOnly = SearchUiState(
    query = "٢:٣٠٠",
    answer = answer(null, emptyMap(), place = null),
)

/** The advanced search: by root in سورة الفاتحة. */
private val advanced = SearchUiState(
    query = "الحمد",
    hits = oneWord.hits,
    shown = oneWord.shown,
    advanced = AdvancedSearch(forms = FormsRule.Root, place = SearchPlace.Chapter(1)),
    found = AdvancedAnswer(oneWord.hits, places = 1, roots = listOf("حمد")),
    surahs = someSurahs,
)

/** Nothing under these choices, with the searches that do find something. */
private val nothingChosen = advanced.copy(
    query = "الصابرينن",
    hits = emptyList(),
    shown = emptyList(),
    advanced = AdvancedSearch(
        forms = FormsRule.AsTyped,
        words = WordsRule.Phrase,
        place = SearchPlace.Chapter(1),
        exclude = "الناس",
    ),
    found = AdvancedAnswer(
        ways = listOf(
            WayOn(Change.Spelling, "الصابرين", AdvancedSearch(), 15),
            WayOn(Change.Place, "الصابرينن", AdvancedSearch(), 2),
            WayOn(Change.Root, "الصابرينن", AdvancedSearch(), 93),
        ),
    ),
)

/**
 * «1:2» typed (design v10 Q6b): the row that opens it, with which ayah of how many, and the line under it. The ayah
 * is the search's one result, and the screen draws its row alone.
 */
private val quick = SearchUiState(
    query = "١:٢",
    answer = SearchAnswer(place = TypedPlace.Verse(AyahKey(1, 2)), placeSurah = "الفاتحة"),
    placeFacts = PlaceFacts(ayahs = 7),
    hits = listOf(AyahHit(AyahKey(1, 2), emptyList())),
    shown = listOf(SearchSamples.plain),
)

/**
 * Before typing (design v10 Q6c): the board's three recent searches, and one of ten words, whose row grows.
 */
private val recent = listOf(
    "الصبر والصلاة",
    "عباد الرحمن",
    "البقرة ٢٥٥",
    "الصبر الصلاة الزكاة الصدقة الإنفاق الإحسان البر التقوى الخشوع الذكر",
)

/**
 * A surah's name typed: the row that opens the surah, with its page, over what the name finds as a word. A sample of
 * the layout only: no word of the suite's one sample verse is a surah's name, so the row names the verse's own surah.
 */
private val surahNamed = oneWord.copy(
    answer = oneWord.answer?.copy(place = TypedPlace.Chapter(1)),
    placeFacts = PlaceFacts(page = 1),
)

private val range = TypedPlace.Verses(AyahKey(2, 219), AyahKey(2, 220))

/** A place typed that is all there is to show: its row and the line under it. */
private fun opening(
    query: String,
    place: TypedPlace,
    surah: String? = null,
    ayahs: Int? = null,
    page: Int? = null,
) = SearchUiState(
    query = query,
    answer = SearchAnswer(place = place, placeSurah = surah),
    placeFacts = PlaceFacts(ayahs, page).takeIf { ayahs != null || page != null },
)
