package app.albayt.feature.quran

import app.albayt.core.common.AppError
import app.albayt.core.domain.AdvancedAnswer
import app.albayt.core.domain.AdvancedSearch
import app.albayt.core.domain.AyahHit
import app.albayt.core.domain.Change
import app.albayt.core.domain.FontsProgress
import app.albayt.core.domain.FormsRule
import app.albayt.core.domain.FoundAyah
import app.albayt.core.domain.IndexPart
import app.albayt.core.domain.IndexQuarter
import app.albayt.core.domain.MobileData
import app.albayt.core.domain.QuranIndex
import app.albayt.core.domain.SearchAnswer
import app.albayt.core.domain.SearchLevel
import app.albayt.core.domain.SearchPlace
import app.albayt.core.domain.TypedPlace
import app.albayt.core.domain.WayOn
import app.albayt.core.domain.WordsRule
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.QuranWord
import app.albayt.core.model.RecitationDownloads
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Surah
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
    SnapshotCase("search_widened", fullMatrix = true) { SearchScreen(widened, {}) },
    SnapshotCase("search_place_nothing") { SearchScreen(placeOnly, {}) },
    SnapshotCase("search_quick") { SearchScreen(quick, {}) },
    SnapshotCase("search_advanced", fullMatrix = true) { SearchScreen(advanced.copy(panelOpen = true), {}) },
    SnapshotCase("search_advanced_results") { SearchScreen(advanced, {}) },
    SnapshotCase("search_advanced_nothing", fullMatrix = true) { SearchScreen(nothingChosen, {}) },
    SnapshotCase("downloads", fullMatrix = true) { DownloadsScreen(downloading, {}) },
    SnapshotCase("downloads_waiting") { DownloadsScreen(waiting, {}) },
    SnapshotCase("downloads_question") {
        DownloadsScreen(waiting.copy(question = NetworkQuestion(listOf(2), pages = false, bytes = 125_000_000)), {})
    },
    SnapshotCase("downloads_delete") { DownloadsScreen(downloading.copy(deleting = fatiha), {}) },
)

private val fatiha = Surah(1, "الفاتحة", 7, RevelationPlace.Meccan, 5, 1)
private val baqara = Surah(2, "البقرة", 286, RevelationPlace.Medinan, 87, 2)
private val nas = Surah(114, "الناس", 6, RevelationPlace.Meccan, 21, 604)

/** The three surahs the search's and the downloads' pictures list. */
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

/** الفاتحة is here, البقرة is coming and الناس waits its turn, with every page of the Mushaf here. */
private val downloading = DownloadsUiState(
    surahs = ScreenState.Content(someSurahs),
    recitation = RecitationDownloads(
        present = mapOf(1 to 1_437_907L),
        queue = listOf(2, 114),
        running = true,
        fraction = 0.6f,
    ),
    pages = FontsProgress(present = 604, running = false),
    network = MobileData.Allowed,
)

/** Everything waits for Wi-Fi, and الفاتحة failed. */
private val waiting = DownloadsUiState(
    surahs = ScreenState.Content(someSurahs),
    recitation = RecitationDownloads(queue = listOf(2), failed = setOf(1)),
    pages = FontsProgress(present = 120, running = false),
    network = MobileData.WifiOnly,
)

private val fatiha2 = Ayah(
    key = AyahKey(1, 2),
    page = 1,
    words = listOf("ٱلْحَمْدُ", "لِلَّهِ", "رَبِّ", "ٱلْعَٰلَمِينَ", "۝٢").mapIndexed { i, text ->
        QuranWord(i, AyahKey(1, 2), i + 1, "", text, isAyahEnd = i == 4)
    },
    tanzilText = "",
)

private val hit = AyahHit(AyahKey(1, 2), emptyList())

private fun answer(
    level: SearchLevel?,
    counts: Map<SearchLevel, Int>,
    places: Int? = null,
    place: TypedPlace? = null,
) = SearchAnswer(level, listOf(hit), counts, places, quoted = false, emptyList(), emptyMap(), place, "الفاتحة")

private val oneWord = SearchUiState(
    query = "الحمد",
    answer = answer(SearchLevel.AsWritten, mapOf(SearchLevel.AsWritten to 1, SearchLevel.AllWords to 23), places = 1),
    level = SearchLevel.AsWritten,
    hits = listOf(hit),
    shown = listOf(FoundAyah(fatiha2, "الفاتحة", setOf(0), juz = 1)),
)

private val widened = oneWord.copy(
    query = "حمد رب",
    answer = answer(
        SearchLevel.AllForms,
        mapOf(SearchLevel.AsWritten to 0, SearchLevel.AllWords to 6, SearchLevel.AllForms to 42),
    ),
    level = SearchLevel.AllForms,
    shown = listOf(FoundAyah(fatiha2, "الفاتحة", setOf(0, 2), juz = 1)),
    hits = List(42) { hit },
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

/** «1:2» typed: the row that opens it, and the verse. */
private val quick = SearchUiState(
    query = "١:٢",
    answer = SearchAnswer(place = TypedPlace.Verse(AyahKey(1, 2)), placeSurah = "الفاتحة"),
    hits = listOf(AyahHit(AyahKey(1, 2), emptyList())),
    shown = listOf(FoundAyah(fatiha2, "الفاتحة", emptySet(), juz = 1)),
)
