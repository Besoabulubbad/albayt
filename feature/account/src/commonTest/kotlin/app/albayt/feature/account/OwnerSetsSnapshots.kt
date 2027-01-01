package app.albayt.feature.account

import androidx.compose.runtime.Composable
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.Announcement
import app.albayt.core.live.AnnouncementRefusal
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.QuestionSubject
import app.albayt.core.live.Role
import app.albayt.core.live.SubjectId
import app.albayt.core.live.SubjectsRefusal
import app.albayt.core.live.TellingRefusal
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus

/**
 * What an owner sets (design v10 O6 to O8; docs/specs/screens/account.md): what is open with the question before a
 * part is taken, the people of a part, the question subjects with their three sheets, and the radio with the
 * announcement line, each in each of its states. Light and dark at 100, 130 and 200 %, also at 320 dp; the pages also
 * on a phone on its side and on a tablet.
 */
internal val ownerSetsSnapshots = listOf(
    // O6
    SnapshotCase("parts", fullMatrix = true, screen = SnapshotScreen.Page) { PartsScreen(parts(OpenFor.Everyone), {}) },
    SnapshotCase("parts_people", fullMatrix = true) { PartsScreen(parts(OpenFor.People, 4), {}) },
    SnapshotCase("parts_people_nobody") { PartsScreen(parts(OpenFor.People, 0), {}) },
    SnapshotCase("parts_closed_for_all") { PartsScreen(parts(OpenFor.Nobody), {}) },
    SnapshotCase("parts_saving") {
        PartsScreen(parts(OpenFor.Nobody).copy(said = PartSaid.Saving(study)), {}, reducedMotion = true)
    },
    SnapshotCase("parts_failed", fullMatrix = true) {
        PartsScreen(parts(OpenFor.Nobody).copy(said = PartSaid.Failed(study, Problem.of(Cause.Offline))), {})
    },
    SnapshotCase("parts_refused") {
        PartsScreen(parts(OpenFor.Everyone).copy(said = PartSaid.Refused(study, HouseRefusal.NoSuchPart)), {})
    },
    SnapshotCase("parts_last_known", fullMatrix = true) {
        PartsScreen(parts(OpenFor.Everyone).copy(fetching = Fetching.Failed(Problem.of(Cause.Offline))), {})
    },
    SnapshotCase("parts_offline", fullMatrix = true) {
        PartsScreen(PartsUiState(fetching = Fetching.Failed(Problem.of(Cause.Offline))), {})
    },
    SnapshotCase("parts_closed") { PartsScreen(PartsUiState(closed = HouseRefusal.NotForYourRole), {}) },
    // The one question, for each thing a choice takes.
    SnapshotCase("parts_question_close", fullMatrix = true) {
        PartsScreen(asked(OpenFor.Everyone, OpenFor.Nobody), {}, reducedMotion = true)
    },
    SnapshotCase("parts_question_people") {
        PartsScreen(asked(OpenFor.Everyone, OpenFor.People), {}, reducedMotion = true)
    },
    SnapshotCase("parts_question_let_go", fullMatrix = true) {
        PartsScreen(asked(OpenFor.People, OpenFor.Nobody), {}, reducedMotion = true)
    },
    SnapshotCase("parts_question_everyone", fullMatrix = true) {
        PartsScreen(asked(OpenFor.People, OpenFor.Everyone), {}, reducedMotion = true)
    },
    SnapshotCase("parts_question_busy") {
        val state = asked(OpenFor.Everyone, OpenFor.Nobody)
        PartsScreen(state.copy(question = state.question?.copy(busy = true)), {}, reducedMotion = true)
    },
    SnapshotCase("parts_question_failed", fullMatrix = true) {
        val state = asked(OpenFor.Everyone, OpenFor.Nobody)
        val failed = state.question?.copy(failed = Problem.of(Cause.Offline))
        PartsScreen(state.copy(question = failed), {}, reducedMotion = true)
    },

    // The people of a part, which «غيّرهم» opens.
    SnapshotCase("chosen", fullMatrix = true, screen = SnapshotScreen.Page) { ChosenScreen(chosen(named), {}) },
    SnapshotCase("chosen_nobody", fullMatrix = true) { ChosenScreen(chosen(emptyList()), {}) },
    SnapshotCase("chosen_everyone_now") { ChosenScreen(chosen(emptyList()).copy(to = OpenFor.Everyone), {}) },
    SnapshotCase("chosen_closed_now") { ChosenScreen(chosen(emptyList()).copy(to = OpenFor.Nobody), {}) },
    SnapshotCase("chosen_offline") {
        ChosenScreen(ChosenUiState(fetching = Fetching.Failed(Problem.of(Cause.Offline)), part = study), {})
    },
    SnapshotCase("chosen_closed") {
        ChosenScreen(ChosenUiState(closed = HouseRefusal.NotForYourRole, part = study), {})
    },

    // O7
    SnapshotCase("subjects", fullMatrix = true, screen = SnapshotScreen.Page) { SubjectsScreen(subjects(four), {}) },
    SnapshotCase("subjects_two") { SubjectsScreen(subjects(four.take(2)), {}) },
    // Six, the most there may be: no plus. The longest name and line a subject may have.
    SnapshotCase("subjects_six_long", fullMatrix = true) { SubjectsScreen(subjects(six), {}) },
    SnapshotCase("subjects_changed") {
        SubjectsScreen(subjects(four).copy(note = SubjectsNote.ChangedElsewhere), {})
    },
    SnapshotCase("subjects_last_known") {
        SubjectsScreen(subjects(four).copy(fetching = Fetching.Failed(Problem.of(Cause.Service))), {})
    },
    SnapshotCase("subjects_offline") {
        SubjectsScreen(SubjectsUiState(fetching = Fetching.Failed(Problem.of(Cause.Offline))), {})
    },
    SnapshotCase("subjects_closed") { SubjectsScreen(SubjectsUiState(closed = HouseRefusal.NotForYourRole), {}) },
    SnapshotCase("subject_new", fullMatrix = true) { Sheet(SubjectSheet.Write(four, id = null)) },
    SnapshotCase("subject_edit", fullMatrix = true) { Sheet(edited) },
    SnapshotCase("subject_edit_of_two") { Sheet(edited.copy(read = four.take(2))) },
    SnapshotCase("subject_twice") {
        val twice = SubjectSheet.Write(four, null, name = "التلاوة", refused = SubjectsRefusal.SameNameTwice)
        Sheet(twice)
    },
    SnapshotCase("subject_changed_under_it", fullMatrix = true) {
        Sheet(edited.copy(refused = SubjectsRefusal.ChangedElsewhere))
    },
    SnapshotCase("subject_saving") { Sheet(edited.copy(saving = true)) },
    SnapshotCase("subject_failed", fullMatrix = true) { Sheet(edited.copy(failed = Problem.of(Cause.Offline))) },
    SnapshotCase("subject_place", fullMatrix = true) { Sheet(SubjectSheet.Move(six, six[2])) },
    SnapshotCase("subject_place_saving") { Sheet(SubjectSheet.Move(four, four[1], saving = true)) },
    SnapshotCase("subject_remove", fullMatrix = true) { Sheet(SubjectSheet.Remove(four, four[2])) },
    SnapshotCase("subject_remove_failed") {
        Sheet(SubjectSheet.Remove(four, four[2], failed = Problem.of(Cause.Service)))
    },

    // O8
    SnapshotCase("air", fullMatrix = true, screen = SnapshotScreen.Page) { AirScreen(air(""), {}) },
    SnapshotCase("air_shown", fullMatrix = true) { AirScreen(air(LINE, shown = true), {}) },
    SnapshotCase("air_ask", screen = SnapshotScreen.Page) {
        AirScreen(air(LINE, shown = true).copy(asking = true), {})
    },
    SnapshotCase("air_told") {
        val told = air(LINE, shown = true).let { it.copy(kept = it.kept?.copy(told = true)) }
        AirScreen(told.copy(lastSent = ChangeTime(NewYear, NINE, NewYear)), {})
    },
    SnapshotCase("air_tell_next", fullMatrix = true) {
        val next = ChangeTime(NewYear.plus(1, DateTimeUnit.DAY), NINE, NewYear)
        AirScreen(air(LINE, shown = true).copy(lastSent = ChangeTime(NewYear, NINE, NewYear), nextFrom = next), {})
    },
    SnapshotCase("air_tell_soon") {
        AirScreen(air(LINE, shown = true).copy(tellRefused = TellingRefusal.TooSoon), {})
    },
    SnapshotCase("air_tell_offline") {
        AirScreen(air(LINE, shown = true).copy(tellFailed = Problem.of(Cause.Offline)), {})
    },
    SnapshotCase("air_typed", fullMatrix = true) { AirScreen(air("").copy(text = LINE), {}) },
    SnapshotCase("air_link") { AirScreen(air("").copy(text = "انظر albayt.app"), {}) },
    SnapshotCase("air_nothing_to_show") {
        AirScreen(air("").copy(refused = AnnouncementRefusal.NothingToShow), {})
    },
    SnapshotCase("air_saving") { AirScreen(air("").copy(text = LINE, saving = true), {}, reducedMotion = true) },
    SnapshotCase("air_failed", fullMatrix = true) {
        AirScreen(air("").copy(text = LINE, failed = Problem.of(Cause.Offline)), {})
    },
    SnapshotCase("air_last_known") {
        AirScreen(air(LINE, shown = true).copy(fetching = Fetching.Failed(Problem.of(Cause.Offline))), {})
    },
    SnapshotCase("air_offline") { AirScreen(AirUiState(fetching = Fetching.Failed(Problem.of(Cause.Offline))), {}) },
    SnapshotCase("air_closed") { AirScreen(AirUiState(closed = HouseRefusal.NotForYourRole), {}) },
)

private val study = AppPart.Study

private fun parts(to: OpenFor, people: Int = 0) =
    PartsUiState(fetching = Fetching.Done, parts = listOf(PartShown(study, to, people)))

private fun asked(from: OpenFor, to: OpenFor): PartsUiState {
    val state = parts(from, people = if (from == OpenFor.People) 4 else 0)
    return state.copy(question = PartQuestion(state.parts.single(), to))
}

private fun person(name: String, role: Role, full: String?, email: PersonEmail, number: String, picture: Int?) =
    PersonLine(number, PersonName.Chosen(name), picture, role, full, email, opens = true)

private val named = listOf(
    person("أبو يوسف", Role.Moderator, "أحمد سليم", PersonEmail.Address("ahmad@example.com"), "33091248", 6),
    person("سلمى", Role.Member, "سلمى خالد", PersonEmail.Hidden, "48217730", null),
)

private fun chosen(people: List<PersonLine>) =
    ChosenUiState(fetching = Fetching.Done, part = study, to = OpenFor.People, people = people)

/** Sample subjects: three of the board's and one of engineering's, with no word for the board's fourth. */
private val four = listOf(
    QuestionSubject(SubjectId("1"), "شرح كلمات", "معنى كلمة في الآية"),
    QuestionSubject(SubjectId("2"), "آيات متصلة", "آيات أخرى في معناها"),
    QuestionSubject(SubjectId("3"), "التلاوة", "نطق أو وقف"),
    QuestionSubject(SubjectId("4"), "تدبّر", ""),
)

private val six = four + listOf(
    QuestionSubject(SubjectId("5"), "موضوع باسم طويل لا يزيد ع", "سطر طويل يوضّح الموضوع ولا يزيد على ما يجوز له هنا"),
    QuestionSubject(SubjectId("6"), "السادس", "آخر ما يكون"),
)

private fun subjects(list: List<QuestionSubject>) = SubjectsUiState(fetching = Fetching.Done, subjects = list)

private val edited = SubjectSheet.Write(four, SubjectId("1"), name = "شرح الكلمات", about = "معنى كلمة في الآية")

@Composable
private fun Sheet(sheet: SubjectSheet) = SubjectsScreen(subjects(four).copy(sheet = sheet), {}, reducedMotion = true)

private const val LINE = "بث جديد غدًا بعد الفجر ، نقرأ فيه الحزب الأول معًا"

private val NewYear = LocalDate(2027, 1, 1)
private val NINE = LocalTime(9, 41)

private fun air(line: String, shown: Boolean = false) =
    AirUiState(fetching = Fetching.Done, kept = Announcement(line, shown), text = line)
