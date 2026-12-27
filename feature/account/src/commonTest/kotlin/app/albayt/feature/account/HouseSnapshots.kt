package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.Look
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.PartStep
import app.albayt.core.live.Role
import app.albayt.core.live.RoleRefusal
import app.albayt.core.platform.AppVersion
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * «إدارة البيت» (design v10 O1 to O8; docs/specs/screens/account.md), which only an owner and a «مشرف أول» see and no
 * published build shows: the row on top of الإعدادات for each of the two, the owner's page, the accounts as each of
 * the two has them, a person's page with the question before a role is taken, an owner's page, and the record of
 * changes, each in each of its states. The people are the board's own examples. Light and dark at 100, 130 and
 * 200 %, also at 320 dp; the pages also on a phone on its side and on a tablet.
 */
internal val houseSnapshots = listOf(
    // O1: the row on top of الإعدادات, for an owner and for a «مشرف أول».
    SnapshotCase("settings_house_owner", fullMatrix = true, screen = SnapshotScreen.Page) {
        SettingsScreen(settings(HouseWay.Owner), {})
    },
    SnapshotCase("settings_house_roles", fullMatrix = true) { SettingsScreen(settings(HouseWay.Roles), {}) },

    // O2: every row, with what the owner sets as it is; the count of accounts in each of its states.
    SnapshotCase("house", fullMatrix = true, screen = SnapshotScreen.Page) { HouseScreen(wholeHouse, {}) },
    SnapshotCase("house_all_set", fullMatrix = true) {
        val people = listOf(PartShown(AppPart.Study, OpenFor.People, people = 4))
        HouseScreen(wholeHouse.copy(parts = people, subjects = 6, announced = true), {})
    },
    // What the owner sets could not be asked, and was never heard.
    SnapshotCase("house_not_known") {
        HouseScreen(HouseUiState(accounts = unknown(Cause.Offline), unasked = true), {})
    },
    // While the accounts are counted, as the page is before the wait has lasted: the line keeps its room and says
    // nothing yet. The same holds for the lists and the person's page that are being asked for, below; the grey
    // blocks that follow are pictured with the design system's own pieces.
    SnapshotCase("house_counting") { HouseScreen(HouseUiState(lastChange = at(today)), {}) },
    SnapshotCase("house_count_offline", fullMatrix = true) {
        HouseScreen(HouseUiState(accounts = unknown(Cause.Offline), lastChange = at(today.minusDays(1))), {})
    },
    SnapshotCase("house_count_service") { HouseScreen(HouseUiState(accounts = unknown(Cause.Service)), {}) },
    // The house on its first day: a few accounts, and no change yet.
    SnapshotCase("house_first_day") { HouseScreen(HouseUiState(accounts = AccountsCount.Known(3)), {}) },
    SnapshotCase("house_one_account") {
        HouseScreen(HouseUiState(accounts = AccountsCount.Known(1), lastChange = at(LocalDate(2026, 12, 21))), {})
    },
    SnapshotCase("house_two_accounts") {
        HouseScreen(HouseUiState(accounts = AccountsCount.Known(2), lastChange = at(LocalDate(2025, 12, 21))), {})
    },
    SnapshotCase("house_eleven_accounts") { HouseScreen(HouseUiState(accounts = AccountsCount.Known(11)), {}) },
    // A page that is not this person's to see: the rules' reason, and nothing else.
    SnapshotCase("house_closed_role", fullMatrix = true) {
        HouseScreen(HouseUiState(closed = HouseRefusal.NotForYourRole), {})
    },
    SnapshotCase("house_closed_account") { HouseScreen(HouseUiState(closed = HouseRefusal.NeedsAccount), {}) },

    // O3: everyone, for an owner.
    SnapshotCase("accounts", fullMatrix = true, screen = SnapshotScreen.Page) {
        AccountsScreen(owners(People.Found(everyone)), {})
    },
    SnapshotCase("accounts_moderators") {
        AccountsScreen(owners(People.Found(everyone)).copy(filter = RoleFilter.Moderators), {})
    },
    // A search that found two, and a chip none of them is under.
    SnapshotCase("accounts_search") {
        AccountsScreen(owners(People.Found(listOf(abuYusuf, ahmad)), words = "أحمد"), {})
    },
    SnapshotCase("accounts_nobody_under_chip", fullMatrix = true) {
        val found = owners(People.Found(listOf(abuYusuf, ahmad)), words = "أحمد")
        AccountsScreen(found.copy(filter = RoleFilter.Reciters), {})
    },
    SnapshotCase("accounts_nobody", fullMatrix = true) {
        AccountsScreen(owners(People.Found(emptyList()), words = "ahmad@"), {})
    },
    SnapshotCase("accounts_asking") { AccountsScreen(owners(People.Asking), {}) },
    SnapshotCase("accounts_offline", fullMatrix = true) { AccountsScreen(owners(failed(Cause.Offline)), {}) },
    SnapshotCase("accounts_service") { AccountsScreen(owners(failed(Cause.Service)), {}) },
    SnapshotCase("accounts_unexpected_again") {
        AccountsScreen(owners(People.Failed(Problem.of(Cause.Unexpected, again = true))), {})
    },
    // The longest name a person may choose with the longest tag and a long address; an account with no name yet;
    // and one whose provider gave no full name.
    SnapshotCase("accounts_long", fullMatrix = true) {
        AccountsScreen(owners(People.Found(listOf(long, nameless, abdullah.copy(fullName = null)))), {})
    },
    SnapshotCase("accounts_closed") { AccountsScreen(AccountsUiState(closed = HouseRefusal.NotForYourRole), {}) },

    // O3b: the search, for a «مشرف أول». No email is drawn, and a row he may not open has no chevron.
    SnapshotCase("roles", fullMatrix = true, screen = SnapshotScreen.Page) { AccountsScreen(AccountsUiState(), {}) },
    SnapshotCase("roles_found", fullMatrix = true) {
        val found = listOf(abuYusuf, ahmad, layla.copy(opens = false)).map { it.copy(email = PersonEmail.NotShown) }
        AccountsScreen(AccountsUiState(words = "أ", people = People.Found(found)), {})
    },
    SnapshotCase("roles_nobody", fullMatrix = true) {
        AccountsScreen(AccountsUiState(words = "ahmad@example", people = People.Found(emptyList())), {})
    },
    SnapshotCase("roles_asking") { AccountsScreen(AccountsUiState(words = "أحمد", people = People.Asking), {}) },
    SnapshotCase("roles_offline", fullMatrix = true) {
        AccountsScreen(AccountsUiState(words = "أحمد", people = failed(Cause.Offline)), {})
    },

    // O4: a person's page, as an owner sees it and as a «مشرف أول» does.
    SnapshotCase("person", fullMatrix = true, screen = SnapshotScreen.Page) { PersonScreen(shown(moderator), {}) },
    SnapshotCase("person_as_senior", fullMatrix = true) {
        val three = moderator.copy(email = PersonEmail.NotShown, choices = roleChoices - Role.SeniorModerator)
        PersonScreen(shown(three), {})
    },
    SnapshotCase("person_member_hidden_email") {
        val salma = moderator.copy(
            name = PersonName.Chosen("سلمى"),
            role = Role.Member,
            fullName = "سلمى خالد",
            email = PersonEmail.Hidden,
            number = "48217730",
        )
        PersonScreen(shown(salma), {})
    },
    SnapshotCase("person_no_names") {
        val bare = moderator.copy(name = PersonName.NotChosen, role = Role.Member, fullName = null, picture = null)
        PersonScreen(shown(bare.copy(email = PersonEmail.Hidden)), {})
    },
    // «مفتوح له»: a part for people with this person's switch on, one closed for all, and one open for everyone.
    SnapshotCase("person_parts", fullMatrix = true) {
        PersonScreen(shown(moderator).copy(parts = part(OpenFor.People, theirs = true)), {})
    },
    SnapshotCase("person_parts_closed", fullMatrix = true) {
        PersonScreen(shown(moderator).copy(parts = part(OpenFor.Nobody, theirs = false)), {})
    },
    SnapshotCase("person_parts_everyone") {
        PersonScreen(shown(moderator).copy(parts = part(OpenFor.Everyone, theirs = true)), {})
    },
    SnapshotCase("person_parts_failed", fullMatrix = true) {
        val said = PartSaid.Failed(AppPart.Study, Problem.of(Cause.Offline))
        PersonScreen(shown(moderator).copy(parts = part(OpenFor.People, theirs = false), partSaid = said), {})
    },
    SnapshotCase("person_parts_owner") {
        PersonScreen(shown(owner).copy(parts = part(OpenFor.People, theirs = true)), {})
    },
    SnapshotCase("person_long", fullMatrix = true) {
        val longest = moderator.copy(
            name = PersonName.Chosen(LONG_NAME),
            role = Role.SeniorModerator,
            fullName = "عبد الرحمن بن عبد العزيز بن محمد الأول",
            email = PersonEmail.Address(LONG_EMAIL),
            picture = 7,
        )
        PersonScreen(shown(longest), {})
    },
    // A role given with no question: on its way, then said with «تراجع».
    SnapshotCase("person_saving") { PersonScreen(shown(moderator).copy(saving = true), {}, reducedMotion = true) },
    SnapshotCase("person_given", fullMatrix = true) {
        val reciter = moderator.copy(role = Role.Reciter)
        PersonScreen(shown(reciter).copy(given = RoleGiven(Role.Reciter, before = Role.Member)), {})
    },
    SnapshotCase("person_given_long") {
        val longest = moderator.copy(name = PersonName.Chosen(LONG_NAME), role = Role.SeniorModerator)
        PersonScreen(shown(longest).copy(given = RoleGiven(Role.SeniorModerator, before = Role.Moderator)), {})
    },
    // A change that could not be asked, and one the service would not make: each reason in its own sentence.
    SnapshotCase("person_offline", fullMatrix = true) {
        PersonScreen(shown(moderator).copy(failed = Problem.of(Cause.Offline)), {})
    },
    SnapshotCase("person_unexpected_again") {
        PersonScreen(shown(moderator).copy(failed = Problem.of(Cause.Unexpected, again = true)), {})
    },
    SnapshotCase("person_storage") { PersonScreen(shown(moderator).copy(failed = Problem.of(Cause.Storage)), {}) },
    SnapshotCase("person_refused_already", fullMatrix = true) { PersonScreen(refused(RoleRefusal.AlreadySo), {}) },
    SnapshotCase("person_refused_only_owner") { PersonScreen(refused(RoleRefusal.OnlyAnOwner), {}) },
    SnapshotCase("person_refused_gives_nothing") { PersonScreen(refused(RoleRefusal.GivesNothing), {}) },
    SnapshotCase("person_refused_no_account") { PersonScreen(refused(RoleRefusal.NeedsAccount), {}) },
    SnapshotCase("person_refused_own") { PersonScreen(refused(RoleRefusal.NotYourOwn), {}) },
    SnapshotCase("person_refused_top_owner") { PersonScreen(refused(RoleRefusal.TopOwnerStays), {}) },
    SnapshotCase("person_refused_server") { PersonScreen(refused(RoleRefusal.OnlyTheServer), {}) },
    SnapshotCase("person_refused_only_top_owner") { PersonScreen(refused(RoleRefusal.OnlyTheTopOwner), {}) },
    SnapshotCase("person_refused_owner_member") { PersonScreen(refused(RoleRefusal.AnOwnerBecomesAMember), {}) },
    SnapshotCase("person_changed_elsewhere", fullMatrix = true) {
        PersonScreen(shown(moderator.copy(role = Role.Reciter)).copy(changedElsewhere = true), {})
    },

    // O4b: the question before a role is taken away or lowered, for each role and each thing that follows.
    SnapshotCase("person_question", fullMatrix = true, screen = SnapshotScreen.Page) {
        PersonScreen(asked(Role.Moderator, Role.Member), {})
    },
    SnapshotCase("person_question_moderator_to_reciter") { PersonScreen(asked(Role.Moderator, Role.Reciter), {}) },
    SnapshotCase("person_question_reciter") { PersonScreen(asked(Role.Reciter, Role.Member), {}) },
    SnapshotCase("person_question_reciter_to_moderator") { PersonScreen(asked(Role.Reciter, Role.Moderator), {}) },
    SnapshotCase("person_question_senior") { PersonScreen(asked(Role.SeniorModerator, Role.Member), {}) },
    SnapshotCase("person_question_senior_to_moderator") {
        PersonScreen(asked(Role.SeniorModerator, Role.Moderator), {})
    },
    SnapshotCase("person_question_senior_to_reciter") {
        PersonScreen(asked(Role.SeniorModerator, Role.Reciter), {})
    },
    SnapshotCase("person_question_busy") {
        val busy = asked(Role.Moderator, Role.Member)
        PersonScreen(busy.copy(question = busy.question?.copy(busy = true)), {}, reducedMotion = true)
    },
    SnapshotCase("person_question_offline", fullMatrix = true) {
        val failed = asked(Role.Moderator, Role.Member)
        PersonScreen(failed.copy(question = failed.question?.copy(failed = Problem.of(Cause.Offline))), {})
    },
    SnapshotCase("person_question_long", fullMatrix = true) {
        val longest = moderator.copy(name = PersonName.Chosen(LONG_NAME), role = Role.SeniorModerator)
        PersonScreen(shown(longest).copy(question = RoleQuestion(Role.SeniorModerator, Role.Reciter)), {})
    },

    // O4c: an owner's page as the top owner sees it, with the question; as another owner sees it; and the role of a
    // «مشرف أول» as another «مشرف أول» sees it.
    SnapshotCase("person_owner", fullMatrix = true, screen = SnapshotScreen.Page) { PersonScreen(shown(owner), {}) },
    SnapshotCase("person_owner_question", fullMatrix = true) {
        PersonScreen(shown(owner).copy(question = RoleQuestion(Role.Owner, Role.Member)), {})
    },
    SnapshotCase("person_owner_no_button") { PersonScreen(shown(owner.copy(removesOwnership = false)), {}) },
    SnapshotCase("person_senior_not_yours", fullMatrix = true) {
        val senior = moderator.copy(role = Role.SeniorModerator, email = PersonEmail.NotShown, choices = emptyList())
        PersonScreen(shown(senior), {})
    },

    // While the person is asked for, when there is no such account, and when it could not be asked.
    SnapshotCase("person_asking") { PersonScreen(PersonUiState(), {}) },
    SnapshotCase("person_gone", fullMatrix = true) { PersonScreen(PersonUiState(body = PersonBody.Gone), {}) },
    SnapshotCase("person_load_offline", fullMatrix = true) {
        PersonScreen(PersonUiState(body = PersonBody.Failed(Problem.of(Cause.Offline))), {})
    },
    SnapshotCase("person_load_service") {
        PersonScreen(PersonUiState(body = PersonBody.Failed(Problem.of(Cause.Service))), {})
    },
    SnapshotCase("person_closed") { PersonScreen(PersonUiState(closed = HouseRefusal.NotForYourRole), {}) },

    // O5: the record, with each kind of change, a person who deleted their account, and each form of "when".
    SnapshotCase("record", fullMatrix = true, screen = SnapshotScreen.Page) {
        RecordScreen(RecordUiState(entries = record), {})
    },
    SnapshotCase("record_long", fullMatrix = true) {
        val by = PersonName.Chosen(LONG_NAME)
        val of = PersonName.Chosen("Abdurrahman ibn Abdulaziz al-Awwal")
        val entries = listOf(
            RecordEntry(by, of, Role.Moderator, Role.SeniorModerator, at(today)),
            RecordEntry(PersonName.NotChosen, by, Role.SeniorModerator, Role.Reciter, at(today.minusDays(1))),
        )
        RecordScreen(RecordUiState(entries = entries), {})
    },
    // The lines the service itself writes, when it names an owner from its list: nobody gave them.
    SnapshotCase("record_by_service") {
        val entries = listOf(
            RecordEntry(PersonName.TheService, PersonName.Chosen("فاطمة"), Role.Member, Role.Owner, at(today)),
            RecordEntry(
                PersonName.TheService,
                PersonName.Chosen("عبد الله"),
                Role.Member,
                Role.TopOwner,
                at(LocalDate(2026, 12, 21)),
            ),
        )
        RecordScreen(RecordUiState(entries = entries), {})
    },
    // A part of the app opened and closed (O6), among the roles; the last is a part only another version has.
    SnapshotCase("record_parts", fullMatrix = true) {
        RecordScreen(RecordUiState(entries = partLines + record.take(2)), {})
    },
    SnapshotCase("record_empty", fullMatrix = true) { RecordScreen(RecordUiState(), {}) },
    SnapshotCase("record_closed") { RecordScreen(RecordUiState(closed = HouseRefusal.NotForYourRole), {}) },
)

private const val LONG_NAME = "عبد الرحمن بن عبد العزيز الأول"
private const val LONG_EMAIL = "abdurrahman.ibn.abdulaziz.alawwal@mail.example.com"

private val today = LocalDate(2026, 12, 26)

private fun LocalDate.minusDays(days: Int) = LocalDate.fromEpochDays(toEpochDays() - days)

private fun at(day: LocalDate, hour: Int = 9, minute: Int = 12) = ChangeTime(day, LocalTime(hour, minute), today)

/** The page as the board draws it (O2), with the one part, the first subjects and the line off. */
private val wholeHouse = HouseUiState(
    accounts = AccountsCount.Known(2140),
    lastChange = at(today),
    parts = listOf(PartShown(AppPart.Study, OpenFor.Everyone, people = 0)),
    subjects = 3,
    announced = false,
)

private fun unknown(cause: Cause) = AccountsCount.Unknown(Problem.of(cause))

private fun failed(cause: Cause) = People.Failed(Problem.of(cause))

private fun settings(way: HouseWay) = SettingsUiState(
    look = Look(),
    update = UpdateRow(AppVersion(1000, "1.0"), selfUpdating = true),
    moonReminders = false,
    signedIn = true,
    house = way,
)

private fun line(
    name: String,
    role: Role,
    fullName: String?,
    email: String?,
    number: String,
    picture: Int? = null,
) = PersonLine(
    number = number,
    name = PersonName.Chosen(name),
    picture = picture,
    role = role,
    fullName = fullName,
    email = email?.let { PersonEmail.Address(it) } ?: PersonEmail.Hidden,
    opens = true,
)

// The board's own people (O3, O3b).
private val abdullah = line("عبد الله", Role.Owner, "عبد الله الحسن", "abdullah@example.com", "20418835")
private val layla = line("ليلى", Role.SeniorModerator, "ليلى منصور", "layla@example.com", "71940026", picture = 14)
private val abuYusuf = line("أبو يوسف", Role.Moderator, "أحمد سليم", "ahmad@example.com", "33091248", picture = 6)
private val anan = line("عنان المصري", Role.Reciter, "عنان المصري", "anan@example.com", "56120977")
private val salma = line("سلمى", Role.Member, "سلمى خالد", email = null, number = "48217730")
private val ahmad = line("أحمد", Role.Member, "أحمد النجار", "ahmad.najjar@example.com", "90417352")
private val everyone = listOf(abdullah, layla, abuYusuf, anan, salma)

private val long =
    line(LONG_NAME, Role.SeniorModerator, "عبد الرحمن بن عبد العزيز بن محمد الأول", LONG_EMAIL, "61805524")
private val nameless = PersonLine(
    number = "83317209",
    name = PersonName.NotChosen,
    picture = null,
    role = Role.Member,
    fullName = null,
    email = PersonEmail.Hidden,
    opens = true,
)

private fun owners(people: People, words: String = "") = AccountsUiState(browses = true, words = words, people = people)

/** The board's own person (O4): أبو يوسف, a «مشرف», as an owner sees them. */
private val moderator = PersonShown(
    name = PersonName.Chosen("أبو يوسف"),
    picture = null,
    role = Role.Moderator,
    fullName = "أحمد سليم",
    email = PersonEmail.Address("ahmad@example.com"),
    number = "33091248",
    since = LocalDate(2026, 3, 14),
    choices = roleChoices,
)

/** The board's own owner (O4c), as the top owner sees them. */
private val owner = PersonShown(
    name = PersonName.Chosen("عبد الله"),
    picture = null,
    role = Role.Owner,
    fullName = "عبد الله الحسن",
    email = PersonEmail.Address("abdullah@example.com"),
    number = "33091248",
    since = LocalDate(2026, 3, 14),
    removesOwnership = true,
)

private fun part(to: OpenFor, theirs: Boolean) = listOf(PersonPart(AppPart.Study, to, theirs))

private fun shown(person: PersonShown) = PersonUiState(body = PersonBody.Shown(person))

private fun refused(why: RoleRefusal) = shown(moderator).copy(refused = why)

/** The question over the page of a person who holds [from] and would hold [to]. */
private fun asked(from: Role, to: Role) = shown(moderator.copy(role = from)).copy(question = RoleQuestion(from, to))

private val partLines = listOf(
    RecordPart(
        PersonName.Chosen("عبد الله"),
        AppPart.Study,
        PartStep.OpenedForOne,
        PersonName.Chosen("أبو يوسف"),
        at(today),
    ),
    RecordPart(PersonName.Chosen("عبد الله"), AppPart.Study, PartStep.ClosedForOne, PersonName.Deleted, at(today, 8)),
    RecordPart(PersonName.Chosen("ليلى"), AppPart.Study, PartStep.ForPeople, of = null, at(today.minusDays(1))),
    RecordPart(PersonName.Deleted, AppPart.Study, PartStep.ForEveryone, of = null, at(today.minusDays(1), 8)),
    RecordPart(PersonName.Chosen("ليلى"), AppPart.Study, PartStep.Closed, of = null, at(LocalDate(2026, 12, 21))),
    RecordPart(PersonName.Chosen("ليلى"), part = null, PartStep.Closed, of = null, at(LocalDate(2026, 12, 20))),
)
private val record = listOf(
    RecordEntry(PersonName.Chosen("عبد الله"), PersonName.Chosen("أبو يوسف"), Role.Member, Role.Moderator, at(today)),
    RecordEntry(PersonName.Chosen("ليلى"), PersonName.Chosen("نور"), Role.Moderator, Role.Reciter, at(today, 8, 40)),
    RecordEntry(
        PersonName.Chosen("عبد الله"),
        PersonName.Chosen("خالد"),
        Role.Reciter,
        Role.Member,
        at(today.minusDays(1), 18, 30),
    ),
    RecordEntry(
        PersonName.Chosen("عبد الله"),
        PersonName.Chosen("ليلى"),
        Role.Moderator,
        Role.SeniorModerator,
        at(LocalDate(2026, 12, 21)),
    ),
    RecordEntry(PersonName.Deleted, PersonName.Chosen("سلمى"), Role.Owner, Role.Member, at(LocalDate(2026, 3, 2))),
    RecordEntry(
        PersonName.Chosen("عبد الله"),
        PersonName.Deleted,
        Role.Member,
        Role.Reciter,
        at(LocalDate(2025, 11, 9)),
    ),
)
