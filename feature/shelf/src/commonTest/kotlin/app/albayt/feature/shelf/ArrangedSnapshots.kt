package app.albayt.feature.shelf

import androidx.compose.runtime.Composable
import app.albayt.core.common.AppError
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.OpenFinding
import app.albayt.core.domain.RestingVerse
import app.albayt.core.model.AyahKey
import app.albayt.core.model.EarlierWording
import app.albayt.core.model.Finding
import app.albayt.core.model.StudySection
import app.albayt.core.model.TiedStudy
import app.albayt.core.model.VerseCollection
import app.albayt.core.model.WordRange
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen
import app.albayt.core.ui.KeptDay
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.StudyName
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * A study arranged (design v10 Q9 to Q9c): its question over its words, its ayahs under its sections, what was
 * concluded, and everything that opens over them; the page of one finding (Q9d) with the page its ayahs are chosen on;
 * and the note on a root (C4).
 */
internal val arrangedSnapshots = listOf(
    SnapshotCase("study_arranged", fullMatrix = true, screen = SnapshotScreen.Page) {
        CollectionScreen(arranged.copy(part = StudyPart.Words), {})
    },
    // «دراسة» closed for this person (Q8L): a word has the lock, and what the person kept and wrote is theirs still.
    SnapshotCase("study_locked", fullMatrix = true) {
        CollectionScreen(arranged.copy(part = StudyPart.Words, locked = true), {})
    },
    SnapshotCase("study_sections", fullMatrix = true, screen = SnapshotScreen.Page) { CollectionScreen(arranged, {}) },
    SnapshotCase("study_findings", fullMatrix = true, screen = SnapshotScreen.Page) {
        CollectionScreen(arranged.copy(part = StudyPart.Findings), {})
    },
    SnapshotCase("study_findings_none", fullMatrix = true) {
        CollectionScreen(studying.copy(part = StudyPart.Findings), {})
    },
    SnapshotCase("study_menu", fullMatrix = true) { over(arranged.copy(menu = true)) },
    SnapshotCase("study_menu_new") { over(studying.copy(menu = true)) },
    SnapshotCase("study_verse_menu", fullMatrix = true) {
        over(arranged.copy(clips = true, verseMenu = AyahInStudy(AyahKey(1, 2), "s1")))
    },
    SnapshotCase("study_word_menu", fullMatrix = true) { asking(StudyAsked.WordMenu(walked.word)) },
    SnapshotCase("study_word_takeOut", fullMatrix = true) { asking(StudyAsked.TakeOut(walked.word)) },
    SnapshotCase("study_section_menu", fullMatrix = true) { asking(StudyAsked.SectionMenu(sections.first())) },
    SnapshotCase("study_section_delete", fullMatrix = true) { asking(StudyAsked.DeleteSection(sections.first())) },
    SnapshotCase("study_section_new", fullMatrix = true) {
        asking(StudyAsked.NameSection(null, null, StudyName("", limit = 40)))
    },
    SnapshotCase("study_section_taken") {
        asking(StudyAsked.NameSection(sections.last(), null, StudyName("الأمر بها", limit = 40, taken = true)))
    },
    SnapshotCase("study_section_notKept") {
        val failed = StudyName("مع الصبر", limit = 40, usable = true, failed = Cause.Storage)
        asking(StudyAsked.NameSection(null, null, failed))
    },
    SnapshotCase("study_file", fullMatrix = true) { asking(StudyAsked.File(AyahKey(1, 2))) },
    SnapshotCase("study_question", fullMatrix = true) { asking(StudyAsked.Question(QUESTION)) },
    SnapshotCase("study_question_new") { asking(StudyAsked.Question("")) },
    SnapshotCase("study_question_notKept") { asking(StudyAsked.Question(QUESTION, Cause.Storage)) },
    SnapshotCase("study_tie", fullMatrix = true) { asking(StudyAsked.Tie(others)) },

    SnapshotCase("finding", fullMatrix = true, screen = SnapshotScreen.Page) { FindingScreen(finding, {}) },
    SnapshotCase("finding_new", fullMatrix = true, screen = SnapshotScreen.Page) {
        FindingScreen(FindingUiState(ScreenState.Content(OpenFinding("c1", "الصلاة"))), {})
    },
    SnapshotCase("finding_menu", fullMatrix = true) { opened(FindingSheet.Menu) },
    SnapshotCase("finding_delete", fullMatrix = true) { opened(FindingSheet.Delete) },
    SnapshotCase("finding_wordings", fullMatrix = true) {
        opened(FindingSheet.Wordings(mapOf("v1" to KeptDay.Yesterday, "v2" to october)))
    },
    SnapshotCase("finding_ayah", fullMatrix = true) { opened(FindingSheet.Ayah(AyahKey(1, 5))) },
    SnapshotCase("finding_words", fullMatrix = true) { opened(FindingSheet.Words(AyahKey(1, 5))) },
    SnapshotCase("finding_not_kept", fullMatrix = true) {
        FindingScreen(finding.copy(failed = FindingFailure.Keep, failedBy = Cause.Storage), {})
    },
    SnapshotCase("finding_loading") { FindingContent(FindingUiState(), blocks = true, onIntent = {}) },
    SnapshotCase("finding_error", fullMatrix = true) {
        FindingScreen(FindingUiState(ScreenState.Error(broken), problem = Problem.of(broken)), {})
    },

    SnapshotCase("finding_ayahs", fullMatrix = true, screen = SnapshotScreen.Page) {
        val chosen = setOf(AyahKey(1, 5), AyahKey(1, 7))
        FindingAyahsScreen(FindingAyahsUiState(ScreenState.Content(ShelfSamples.verses), chosen), {})
    },
    SnapshotCase("finding_ayahs_none", fullMatrix = true) {
        FindingAyahsScreen(FindingAyahsUiState(ScreenState.Empty), {})
    },
    SnapshotCase("finding_ayahs_error") {
        FindingAyahsScreen(FindingAyahsUiState(ScreenState.Error(broken), problem = Problem.of(broken)), {})
    },

    SnapshotCase("root_note", fullMatrix = true, screen = SnapshotScreen.Page) {
        RootNoteScreen("صلو", RootNoteUiState(open = true, text = CONCLUDED, kept = true), {})
    },
    SnapshotCase("root_note_new", fullMatrix = true) { RootNoteScreen("صلو", RootNoteUiState(open = true), {}) },
    SnapshotCase("root_note_delete", fullMatrix = true) {
        val asked = RootNoteUiState(open = true, text = CONCLUDED, kept = true, deleting = true)
        RootNoteScreen("صلو", asked, {}, reducedMotion = true)
    },
)

@Composable
private fun over(state: CollectionUiState) = CollectionScreen(state, {}, reducedMotion = true)

@Composable
private fun asking(asked: StudyAsked) = over(arranged.copy(asked = asked))

@Composable
private fun opened(sheet: FindingSheet) = FindingScreen(finding.copy(over = sheet), {}, reducedMotion = true)

private val broken = AppError.Unexpected()
private val october = KeptDay.Date(LocalDate(2026, 10, 3), false)
private val someDay = Instant.fromEpochMilliseconds(0)

private const val CONCLUDED = "قرأت المواضع كلها ، وهذا ما خلصت إليه الآن.\nوسأعود إليه بعد أن أقرأها مرة أخرى"

private val sections = listOf(
    StudySection("s1", "c1", "الأمر بها", setOf(AyahKey(1, 2), AyahKey(1, 5))),
    StudySection("s2", "c1", "أوقاتها وأحوالها", emptySet()),
)

private val others = listOf(
    VerseCollection("c2", "الصبر", false, 8, someDay, 1) to true,
    VerseCollection("c3", "ما جاء في القرآن عن الشكر والحمد", false, 1, someDay, 0) to false,
)

private fun concluded(id: String, words: String, ayahs: Int, wordings: Int) =
    Finding(id, "c1", "الصلاة", words, someDay, ayahs, wordings)

private val concluded = listOf(
    FindingRow(concluded("f1", CONCLUDED, ayahs = 2, wordings = 2), KeptDay.Today),
    FindingRow(concluded("f2", "لم أجد موضعًا آخر بهذا المعنى", ayahs = 0, wordings = 0), october),
    FindingRow(concluded("f3", "", ayahs = 1, wordings = 0), KeptDay.Weekday(DayOfWeek.FRIDAY)),
)

private val arranged = studying.copy(
    collection = ScreenState.Content(
        (studying.collection as ScreenState.Content).data.copy(
            name = "الصلاة",
            question = QUESTION,
            sections = sections,
            tied = listOf(TiedStudy("c2", "الصبر"), TiedStudy("c4", "الزكاة")),
            findings = concluded.map { it.finding },
        ),
    ),
    findings = concluded,
)

private val finding = FindingUiState(
    finding = ScreenState.Content(
        OpenFinding(
            "c1",
            "الصلاة",
            CONCLUDED,
            someDay,
            someDay,
            ayahs = ShelfSamples.verses.drop(1).mapIndexed { i, verse ->
                val word = WordRange(verse.ayah.key, 2, 2).takeIf { i == 0 }
                RestingVerse(if (word == null) verse else verse.copy(highlighted = setOf(1)), word)
            },
            earlier = listOf(
                EarlierWording("v1", "قرأت المواضع كلها", someDay, someDay),
                EarlierWording("v2", "بدأت بالمواضع التي في البقرة ، ولم أنته منها بعد", someDay, someDay),
            ),
        ),
    ),
    written = october,
    changed = KeptDay.Yesterday,
    text = CONCLUDED,
)
