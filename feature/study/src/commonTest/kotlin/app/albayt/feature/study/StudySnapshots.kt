package app.albayt.feature.study

import app.albayt.core.common.AppError
import app.albayt.core.common.Problem
import app.albayt.core.domain.AyahContext
import app.albayt.core.domain.StudiedAyah
import app.albayt.core.domain.StudiedWord
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahWord
import app.albayt.core.model.RootForm
import app.albayt.core.model.RootForms
import app.albayt.core.model.StudyWord
import app.albayt.core.model.TextForm
import app.albayt.core.model.VerseCollection
import app.albayt.core.model.WordPlaces
import app.albayt.core.model.WordRange
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.StudyName
import app.albayt.core.ui.StudyPick
import kotlin.time.Instant

/**
 * The three pages of «دراسة» in their states: one ayah (design v10 Q8), one word with its places and its root's forms
 * (C1, C1b), and its places one by one (C5); with the sheets that open over them. Verses are in Digital Khatt: the
 * pages' own fonts are never in the repository (ADR 0013). Light and dark at 100, 130 and 200 %, also at 320 dp;
 * each page also on a phone on its side and on a tablet.
 */
internal val studySnapshots = listOf(
    SnapshotCase("study_ayah", fullMatrix = true, screen = SnapshotScreen.WidePage) { AyahStudyScreen(ayah, {}) },
    SnapshotCase("study_ayah_around", fullMatrix = true, screen = SnapshotScreen.WidePage) {
        AyahStudyScreen(ayah.copy(around = 1, context = context, saved = true), {})
    },
    SnapshotCase("study_ayah_loading") { AyahStudyContent(AyahStudyUiState(), blocks = true, onIntent = {}) },
    SnapshotCase("study_ayah_error", fullMatrix = true) {
        AyahStudyScreen(AyahStudyUiState(ScreenState.Error(broken), problem = Problem.of(broken)), {})
    },
    SnapshotCase("study_pick", fullMatrix = true) {
        AyahStudyScreen(ayah.copy(pick = pick), {}, reducedMotion = true)
    },
    SnapshotCase("study_pick_none") {
        AyahStudyScreen(ayah.copy(pick = pick.copy(studies = emptyList())), {}, reducedMotion = true)
    },
    SnapshotCase("study_pick_naming", fullMatrix = true) {
        AyahStudyScreen(ayah.copy(pick = pick.copy(naming = true)), {}, reducedMotion = true)
    },

    SnapshotCase("study_word", fullMatrix = true, screen = SnapshotScreen.Page) { WordStudyScreen(word, {}) },
    SnapshotCase("study_word_marked") { WordStudyScreen(word.copy(form = TextForm.Marked), {}) },
    SnapshotCase("study_word_root", fullMatrix = true, screen = SnapshotScreen.Page) {
        WordStudyScreen(word.copy(wholeRoot = true), {})
    },
    // A word with neither a root nor a second place: no chips, and no walk.
    SnapshotCase("study_word_rootless", fullMatrix = true) { WordStudyScreen(rootless, {}) },
    SnapshotCase("study_word_surahs", fullMatrix = true) {
        WordStudyScreen(word.copy(surahs = true), {}, reducedMotion = true)
    },
    SnapshotCase("study_word_loading") { WordStudyContent(WordStudyUiState(), blocks = true, onIntent = {}) },
    SnapshotCase("study_word_gone", fullMatrix = true) { WordStudyScreen(WordStudyUiState(ScreenState.Empty), {}) },
    SnapshotCase("study_word_error", fullMatrix = true) {
        WordStudyScreen(WordStudyUiState(ScreenState.Error(broken), problem = Problem.of(broken)), {})
    },

    SnapshotCase("study_walk", fullMatrix = true, screen = SnapshotScreen.Page) { WalkScreen(walk, {}) },
    // Nothing kept yet, at the first place, with no ayah around it.
    SnapshotCase("study_walk_first", fullMatrix = true) {
        WalkScreen(walk.copy(place = at(1), around = 0, note = null, studies = emptyList()), {})
    },
    SnapshotCase("study_walk_last", fullMatrix = true) { WalkScreen(walk.copy(place = at(PLACES), around = 2), {}) },
    SnapshotCase("study_walk_menu", fullMatrix = true) {
        WalkScreen(walk.copy(menu = true), {}, reducedMotion = true)
    },
    SnapshotCase("study_walk_loading") { WalkContent(WalkUiState(walk.word), blocks = true, onIntent = {}) },
    SnapshotCase("study_walk_error", fullMatrix = true) {
        WalkScreen(WalkUiState(walk.word, ScreenState.Error(broken), problem = Problem.of(broken)), {})
    },
)

private val broken = AppError.Unexpected()

private fun form(name: String, root: String?) = StudyWord.Form(name, root)

/** الفاتحة ٥ word by word. The counts are for the picture: the app's own are proven over the whole Quran. */
internal val ayah = AyahStudyUiState(
    ScreenState.Content(
        StudiedAyah(
            verse = StudySamples.five(),
            hizb = 1,
            words = listOf(
                AyahWord(1, form("إِيَّا", null), null, 24),
                AyahWord(2, form("عَبَدَ", "عبد"), "عبد", 275),
                AyahWord(3, form("إِيَّا", null), null, 24),
                AyahWord(4, form("ٱسْتَعِينُ", "عون"), "عون", 11),
            ),
            before = AyahKey(1, 4),
            after = AyahKey(1, 6),
        ),
    ),
)

private val context = AyahContext(before = listOf(StudySamples.two()), after = listOf(StudySamples.six()))

private fun collection(id: String, name: String, ayahs: Int, words: Int) =
    VerseCollection(id, name, isDefault = false, ayahs, Instant.fromEpochMilliseconds(0), words)

internal val pick = StudyPick(
    studies = listOf(collection("c1", "الصلاة والصبر", 12, 2), collection("c2", "الدعاء في القرآن", 8, 0)),
    holding = setOf("c1"),
    name = StudyName("", limit = 40),
    naming = false,
)

private const val PLACES = 83

/** The word of the board's C1, at places of الفاتحة for the picture, with the counts the board draws. */
private val salah = form("صَلَوٰة", "صلو")
private val places = listOf(2, 5, 6, 7).map { WordRange(AyahKey(1, it), 2, 2) } +
    (1..PLACES - 4).map { WordRange(AyahKey(2 + it % 4, it), 1, 1) }.sortedBy { it.key.surah }

internal val word = WordStudyUiState(
    word = ScreenState.Content(
        StudiedWord(
            places = WordPlaces(salah, places),
            root = RootForms(
                root = "صلو",
                forms = listOf(
                    RootForm(salah, PLACES),
                    RootForm(form("صَلَّىٰ", "صلو"), 12),
                    RootForm(form("مُصَلِّين", "صلو"), 3),
                    RootForm(StudyWord.Formless("صلو"), 1),
                ),
                places = 99,
                ayahs = 90,
            ),
            surahNames = mapOf(1 to "الفاتحة", 2 to "البقرة", 3 to "آل عمران", 4 to "النساء", 5 to "المائدة"),
        ),
    ),
    shown = mapOf(
        0 to StudySamples.two(2),
        1 to StudySamples.five(2),
        2 to StudySamples.six(2),
        3 to StudySamples.seven(2),
    ),
)

private val rootless = WordStudyUiState(
    word = ScreenState.Content(
        StudiedWord(
            WordPlaces(StudyWord.Written("إِيَّاكَ"), listOf(WordRange(AyahKey(1, 5), 1, 1))),
            root = null,
            surahNames = mapOf(1 to "الفاتحة"),
        ),
    ),
    shown = mapOf(0 to StudySamples.five(1)),
)

private fun at(number: Int) = ScreenState.Content(
    WalkPlace(number, StudySamples.five(2), AyahContext(listOf(StudySamples.two()), listOf(StudySamples.six()))),
)

internal val walk = WalkUiState(
    word = salah,
    place = at(12),
    places = PLACES,
    note = "ما يأتي قبل هذا الموضع وما يأتي بعده في السورة كلها ، وما أريد أن أعود إليه",
    studies = listOf("الصلاة والصبر", "الدعاء في القرآن"),
)
