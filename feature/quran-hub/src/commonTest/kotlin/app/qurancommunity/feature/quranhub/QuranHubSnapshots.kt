package app.qurancommunity.feature.quranhub

import app.qurancommunity.core.domain.AdvancedAnswer
import app.qurancommunity.core.domain.AdvancedSearch
import app.qurancommunity.core.domain.AyahHit
import app.qurancommunity.core.domain.Change
import app.qurancommunity.core.domain.FontsProgress
import app.qurancommunity.core.domain.FormsRule
import app.qurancommunity.core.domain.FoundAyah
import app.qurancommunity.core.domain.IndexPart
import app.qurancommunity.core.domain.MobileData
import app.qurancommunity.core.domain.QuranIndex
import app.qurancommunity.core.domain.SearchAnswer
import app.qurancommunity.core.domain.SearchLevel
import app.qurancommunity.core.domain.SearchPlace
import app.qurancommunity.core.domain.TypedPlace
import app.qurancommunity.core.domain.WayOn
import app.qurancommunity.core.domain.WordsRule
import app.qurancommunity.core.model.Ayah
import app.qurancommunity.core.model.AyahKey
import app.qurancommunity.core.model.QuranWord
import app.qurancommunity.core.model.RecitationDownloads
import app.qurancommunity.core.model.RevelationPlace
import app.qurancommunity.core.model.Surah
import app.qurancommunity.core.testing.SnapshotCase
import app.qurancommunity.core.ui.ScreenState

/**
 * القرآن (design v8 C1, C4–C6) in its states. The verse is الفاتحة ٢, the sample used across the screenshot suites;
 * the real screen takes its words from the bundled text. Light and dark at 100, 130 and 200 %, also at 320 dp.
 */
internal val quranHubSnapshots = listOf(
    SnapshotCase("quran_index", fullMatrix = true) {
        QuranIndexScreen(QuranIndexUiState(ScreenState.Content(index)), {})
    },
    SnapshotCase("quran_index_invitation", fullMatrix = true) {
        QuranIndexScreen(QuranIndexUiState(ScreenState.Content(index), invite = true), {})
    },
    SnapshotCase("quran_index_juz") {
        QuranIndexScreen(QuranIndexUiState(ScreenState.Content(index), IndexTab.Juz), {})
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
    SnapshotCase("downloads_delete") { DownloadsScreen(downloading.copy(deleting = index.surahs[0]), {}) },
)

private val index = QuranIndex(
    surahs = listOf(
        Surah(1, "الفاتحة", 7, RevelationPlace.Meccan, 5, 1),
        Surah(2, "البقرة", 286, RevelationPlace.Medinan, 87, 2),
        Surah(114, "الناس", 6, RevelationPlace.Meccan, 21, 604),
    ),
    juz = listOf(IndexPart(1, 1, "الفاتحة", 1), IndexPart(2, 22, "البقرة", 142)),
    hizbs = listOf(IndexPart(1, 1, "الفاتحة", 1), IndexPart(2, 11, "البقرة", 75)),
)

/** الفاتحة is here, البقرة is coming and الناس waits its turn, with every page of the Mushaf here. */
private val downloading = DownloadsUiState(
    surahs = ScreenState.Content(index.surahs),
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
    surahs = ScreenState.Content(index.surahs),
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
    surahs = index.surahs,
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
