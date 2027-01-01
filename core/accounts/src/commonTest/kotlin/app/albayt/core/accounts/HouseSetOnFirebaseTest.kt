package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.Announcement
import app.albayt.core.live.AnnouncementRefusal
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartId
import app.albayt.core.live.PartStep
import app.albayt.core.live.PersonId
import app.albayt.core.live.Role
import app.albayt.core.live.SubjectDraft
import app.albayt.core.live.SubjectsRefusal
import app.albayt.core.live.TellingRefusal
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.HouseState
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.refusalOrNull
import app.albayt.core.realtime.valueOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * What is left of the owner's page on Firebase (O4's «مفتوح له», O6 to O8), over a service kept in memory that
 * answers `house` as the function does: one person's switch, the people a part is open for, the record's lines
 * about a part, the question subjects, the announcement line, and what the phone keeps of all of it. The access
 * tests of ADR 0040 are here for the phone's side: closed, open for one, open for all, kept with no connection,
 * closed at the next answer.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HouseSetOnFirebaseTest {

    private class Phone(
        private val scope: CoroutineScope,
        val service: FakeService = FakeService(),
        val sheet: FakeSheet = FakeSheet(),
        val kept: FakeKept = FakeKept(),
        private val early: Flow<Boolean> = MutableStateFlow(true),
        /** Each phone keeps its own sign-in: two of these tests have two phones and one service. */
        private val signIns: SignIns = PhoneSignIns(service),
    ) {
        fun start() = AccountsOnFirebase(sheet, signIns, service, kept, { true }, early, scope)
    }

    private fun TestScope.phone(service: FakeService = FakeService()) =
        Phone(CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)), service)

    private fun AccountsOnFirebase.me(): Account = assertIs<SessionState.SignedIn>(session.state.value).account

    private suspend fun Phone.signedInAs(role: Role, word: String? = null): AccountsOnFirebase {
        word?.let { sheet.answer = SheetAnswer.Chosen(it, null) }
        val accounts = start()
        val account = assertNotNull(accounts.session.signIn(SignInProvider.Google).valueOrNull())
        service.records.getValue(account.id.value).role = role.name
        accounts.refresh()
        return accounts
    }

    private fun Phone.someone(id: String = "yusuf", number: String = "33091248"): PersonId {
        val mail = "$id@example.com"
        service.records[id] =
            FakeService.Record("أبو يوسف", 3, number, "Member", FakeService.SINCE, "Yusuf Ali", mail)
        return PersonId(id)
    }

    private fun Phone.lastAsk(): JsonObject = service.asked.last()

    private fun JsonObject.text(field: String): String = (getValue(field) as JsonPrimitive).content

    private val study = PartId("study")
    private val furqan = PartId("furqan")

    // A part: the access tests.

    @Test
    fun a_part_is_closed_open_for_one_and_no_other_open_for_all_kept_offline_and_closed_at_the_next_answer() = runTest {
        val service = FakeService()
        val ownersPhone = phone(service)
        val membersPhone = phone(service)
        val owner = ownersPhone.signedInAs(Role.Owner, "word-of-owner")
        val member = membersPhone.signedInAs(Role.Member, "word-of-member")
        val other = ownersPhone.someone()
        // Closed by default: nobody has it.
        assertEquals(setOf(study), member.house.state.value.open)
        // Open for one person, and for no other.
        assertEquals(Answer.Done(Unit), owner.house.setPartFor(furqan, member.me().id, open = true))
        assertEquals(
            listOf("partFor", "furqan", member.me().id.value, "true"),
            ownersPhone.service.asked.first { it.text("ask") == "partFor" }
                .let { listOf(it.text("ask"), it.text("part"), it.text("person"), it.text("open")) },
        )
        assertEquals(PartAccess.Chosen(setOf(member.me().id)), owner.house.state.value.parts?.last()?.access)
        assertEquals(setOf(study), owner.house.state.value.open, "open for the person named, an owner or not")
        member.refresh()
        assertEquals(setOf(study, furqan), member.house.state.value.open)
        assertEquals(listOf(member.me().id), owner.house.chosen(furqan).valueOrNull()?.map { it.face.id })
        assertEquals("chosen" to "furqan", ownersPhone.lastAsk().let { it.text("ask") to it.text("part") })
        // Kept with no connection: the app closed and opened, with a service that cannot be asked.
        service.failing = Asked.Failed(Cause.Offline)
        assertEquals(setOf(study, furqan), membersPhone.start().house.state.value.open)
        assertEquals(
            PartAccess.Chosen(setOf(member.me().id)),
            ownersPhone.start().house.state.value.parts?.last()?.access,
            "and an owner's page of what is open says what was last known",
        )
        service.failing = null
        // Open for all.
        assertEquals(Answer.Done(Unit), owner.house.setPart(furqan, PartAccess.Everyone))
        assertEquals(setOf(study, furqan), owner.house.state.value.open)
        assertEquals(HouseRefusal.OpenForEveryone, owner.house.setPartFor(furqan, other, open = true).refusalOrNull())
        // Closed: taken away at the phone's next answer, and not before.
        assertEquals(Answer.Done(Unit), owner.house.setPart(furqan, PartAccess.Closed))
        assertEquals(setOf(study, furqan), member.house.state.value.open, "the member's phone has not asked yet")
        member.refresh()
        assertEquals(setOf(study), member.house.state.value.open)
        assertEquals(setOf(study), membersPhone.start().house.state.value.open, "and that is what is kept")
        // The record's lines about the part, newest first, with who did it; none of them among the roles' lines.
        val lines = assertNotNull(owner.house.state.value.opened)
        assertEquals(
            listOf(PartStep.Closed to null, PartStep.ForEveryone to null, PartStep.OpenedForOne to member.me().id),
            lines.map { it.change.step to it.change.of },
        )
        assertTrue(lines.all { it.by?.id == owner.me().id && it.change.part == furqan })
        assertEquals(member.me().id, lines.last().of?.id)
        assertEquals(emptyList(), owner.house.state.value.record)
    }

    @Test
    fun a_no_that_says_the_part_changed_under_the_page_shows_it_as_it_is() = runTest {
        val phone = phone()
        val someone = phone.someone()
        val owner = phone.signedInAs(Role.Owner)
        // Another owner opened «دراسة»'s neighbour for everyone since this phone last asked.
        phone.service.parts = mutableMapOf(
            "study" to ("Everyone" to emptyList()),
            "furqan" to ("Everyone" to emptyList()),
        )
        assertEquals(PartAccess.Closed, owner.house.state.value.parts?.last()?.access, "what the phone believed")
        assertEquals(HouseRefusal.OpenForEveryone, owner.house.setPartFor(furqan, someone, open = true).refusalOrNull())
        assertEquals(
            PartAccess.Everyone,
            owner.house.state.value.parts?.last()?.access,
            "asked again before the answer",
        )
        assertEquals(setOf(study, furqan), owner.house.state.value.open)
        assertEquals(HouseRefusal.NoSuchPerson, owner.house.setPartFor(study, PersonId("nobody"), true).refusalOrNull())
        assertEquals(HouseRefusal.NoSuchPart, owner.house.chosen(PartId("none")).refusalOrNull())
        // A word this app does not know is its own fault, and each cause is passed on.
        phone.service.failing = Asked.Refused("NoSuchReason")
        assertEquals(Answer.Failed(Cause.Unexpected), owner.house.setPartFor(furqan, someone, open = true))
        assertEquals(Answer.Failed(Cause.Unexpected), owner.house.chosen(furqan))
        for (cause in Cause.entries) {
            phone.service.failing = Asked.Failed(cause)
            assertEquals(Answer.Failed(cause), owner.house.setPartFor(furqan, someone, open = false), "$cause")
            assertEquals(Answer.Failed(cause), owner.house.chosen(furqan), "$cause")
            assertEquals(Answer.Failed(cause), owner.house.refresh(), "$cause")
        }
        phone.service.failing = null
        assertEquals(Answer.Done(Unit), owner.house.refresh())
    }

    @Test
    fun what_an_owner_sets_is_shown_to_nobody_else_and_a_role_lost_takes_it_from_the_phone() = runTest {
        val phone = phone()
        val someone = phone.someone()
        for (role in Role.entries.filter { it.signedIn && !it.isOwner }) {
            val accounts = phone(phone.service).signedInAs(role, "word-of-$role")
            val state = accounts.house.state.value
            assertNull(state.parts, "$role")
            assertNull(state.opened, "$role")
            assertNull(state.subjects, "$role")
            assertNull(state.announcement, "$role")
            assertEquals(HouseRefusal.NotForYourRole, accounts.house.setPartFor(study, someone, true).refusalOrNull())
            assertEquals(HouseRefusal.NotForYourRole, accounts.house.chosen(study).refusalOrNull(), "$role")
            assertEquals(
                SubjectsRefusal.NotForYourRole,
                accounts.house.setSubjects(phone.service.subjects, emptyList()).refusalOrNull(),
                "$role",
            )
            assertEquals(
                AnnouncementRefusal.NotForYourRole,
                accounts.house.setAnnouncement("سطر", shown = true).refusalOrNull(),
                "$role",
            )
            assertEquals(Answer.Done(Unit), accounts.house.refresh(), "$role asks again what is theirs")
        }
        // An owner made a member elsewhere: the service's no has the phone ask who its person is now, and what
        // was an owner's is gone from what is shown and from what is kept.
        val owner = phone.signedInAs(Role.Owner, "word-of-owner")
        assertNotNull(owner.house.state.value.subjects)
        assertTrue(assertNotNull(phone.kept.house).contains("subjects"))
        phone.service.records.getValue(owner.me().id.value).role = "Member"
        assertEquals(
            SubjectsRefusal.NotForYourRole,
            owner.house.setSubjects(phone.service.subjects, emptyList()).refusalOrNull(),
        )
        assertEquals(Role.Member, owner.me().role)
        assertEquals(HouseState(open = setOf(study)), owner.house.state.value)
        assertTrue(!assertNotNull(phone.kept.house).contains("subjects"))
        // Signed out, nothing of the house is kept.
        owner.session.signOut()
        assertNull(phone.kept.house)
        // A phone nobody is signed in on asks nobody, and is answered as the rules answer a visitor.
        val asks = phone.service.asks.size
        assertEquals(HouseRefusal.NeedsAccount, owner.house.refresh().refusalOrNull())
        assertEquals(HouseRefusal.NeedsAccount, owner.house.setPartFor(study, someone, true).refusalOrNull())
        assertEquals(HouseRefusal.NeedsAccount, owner.house.chosen(study).refusalOrNull())
        assertEquals(SubjectsRefusal.NeedsAccount, owner.house.setSubjects(emptyList(), emptyList()).refusalOrNull())
        assertEquals(AnnouncementRefusal.NeedsAccount, owner.house.setAnnouncement("سطر", true).refusalOrNull())
        assertEquals(asks, phone.service.asks.size)
    }

    // The question subjects.

    @Test
    fun the_subjects_are_set_as_a_whole_list_and_nothing_is_written_over_another_owners_change() = runTest {
        val service = FakeService()
        val phone = phone(service)
        val owner = phone.signedInAs(Role.Owner, "word-of-owner")
        val other = phone(service).signedInAs(Role.TopOwner, "word-of-top")
        val read = assertNotNull(owner.house.state.value.subjects)
        assertEquals(listOf("شرح كلمات", "آيات متصلة", "التلاوة"), read.map { it.name })
        val drafts = read.map { SubjectDraft(it.id, it.name, it.about) }
        val added =
            assertNotNull(owner.house.setSubjects(read, drafts + SubjectDraft(null, " تدبّر ", "")).valueOrNull())
        assertEquals("تدبّر", added.last().name)
        assertEquals(added, owner.house.state.value.subjects, "the state changed before the answer")
        // As it left the phone: the list that was read, and the list asked for, a new subject with no id.
        val asked = phone.lastAsk()
        assertEquals("setSubjects", asked.text("ask"))
        assertEquals(subjectsSaid(read), asked["read"])
        assertEquals(draftsSaid(drafts + SubjectDraft(null, " تدبّر ", "")), asked["to"])
        // The other owner's phone still shows the three: its change is refused, and it is shown the four.
        assertEquals(read, other.house.state.value.subjects)
        assertEquals(
            SubjectsRefusal.ChangedElsewhere,
            other.house.setSubjects(read, drafts.take(2)).refusalOrNull(),
        )
        assertEquals(added, other.house.state.value.subjects, "asked again before the answer")
        // Kept with no connection, from a start's first moment.
        service.failing = Asked.Failed(Cause.Offline)
        assertEquals(added, phone.start().house.state.value.subjects)
        for (cause in Cause.entries) {
            service.failing = Asked.Failed(cause)
            assertEquals(Answer.Failed(cause), owner.house.setSubjects(added, drafts), "$cause")
        }
        assertEquals(added, owner.house.state.value.subjects)
        // Each of the rules' reasons is passed on; a word this app does not know is its own fault.
        for (word in SubjectsRefusal.entries - SubjectsRefusal.NotForYourRole - SubjectsRefusal.ChangedElsewhere) {
            service.failing = Asked.Refused(word.name)
            assertEquals(word, owner.house.setSubjects(added, drafts).refusalOrNull())
        }
        service.failing = Asked.Refused("NoSuchReason")
        assertEquals(Answer.Failed(Cause.Unexpected), owner.house.setSubjects(added, drafts))
        // An answer with no subjects in it is no answer.
        service.failing = null
        service.spoil = { JsonObject(it - "subjects") }
        assertEquals(Answer.Failed(Cause.Unexpected), owner.house.setSubjects(added, drafts))
    }

    // The announcement line.

    @Test
    fun the_line_is_written_by_an_owner_and_reaches_another_persons_phone_only_while_it_is_on() = runTest {
        val service = FakeService()
        val ownersPhone = phone(service)
        val membersPhone = phone(service)
        val owner = ownersPhone.signedInAs(Role.Owner, "word-of-owner")
        val member = membersPhone.signedInAs(Role.Member, "word-of-member")
        assertEquals(Announcement("", shown = false), owner.house.state.value.announcement)
        assertNull(member.house.state.value.line)
        val written = Announcement("بث جديد غدًا بعد الفجر", shown = true)
        assertEquals(Answer.Done(written), owner.house.setAnnouncement("  بث جديد غدًا\nبعد الفجر ", shown = true))
        assertEquals(
            listOf("setAnnouncement", "  بث جديد غدًا\nبعد الفجر ", "true"),
            ownersPhone.lastAsk().let { listOf(it.text("ask"), it.text("text"), it.text("shown")) },
        )
        assertEquals(written, owner.house.state.value.announcement, "the state changed before the answer")
        assertEquals(written.text, owner.house.state.value.line, "an owner is shown it as everyone is")
        assertNull(member.house.state.value.line, "the member's phone has not asked yet")
        member.refresh()
        assertEquals(written.text, member.house.state.value.line)
        assertNull(member.house.state.value.announcement, "how it is kept is the owners' to read")
        // Kept with no connection, on both phones.
        service.failing = Asked.Failed(Cause.Offline)
        assertEquals(written.text, membersPhone.start().house.state.value.line)
        assertEquals(written, ownersPhone.start().house.state.value.announcement)
        service.failing = null
        // Hidden: it keeps its words for the owner, and is gone from the member's phone at its next asking.
        assertEquals(Answer.Done(written.copy(shown = false)), owner.house.setAnnouncement(written.text, shown = false))
        assertNull(owner.house.state.value.line)
        member.refresh()
        assertNull(member.house.state.value.line)
        assertNull(membersPhone.start().house.state.value.line, "and that is what is kept")
        // A service from before the line says nothing of one: what the phone knew stays.
        owner.house.setAnnouncement(written.text, shown = true)
        member.refresh()
        service.saysTheLine = false
        member.refresh()
        assertEquals(written.text, member.house.state.value.line)
        // Each of the rules' reasons, each cause, and a word this app does not know.
        for (word in AnnouncementRefusal.entries - AnnouncementRefusal.NotForYourRole) {
            service.failing = Asked.Refused(word.name)
            assertEquals(word, owner.house.setAnnouncement("سطر", shown = true).refusalOrNull())
        }
        for (cause in Cause.entries) {
            service.failing = Asked.Failed(cause)
            assertEquals(Answer.Failed(cause), owner.house.setAnnouncement("سطر", shown = true), "$cause")
        }
        service.failing = Asked.Refused("NoSuchReason")
        assertEquals(Answer.Failed(Cause.Unexpected), owner.house.setAnnouncement("سطر", shown = true))
        service.failing = null
        assertEquals(written, owner.house.state.value.announcement, "none of them changed anything")
    }

    @Test
    fun the_line_is_sent_as_the_page_read_it_and_a_no_shows_the_line_as_it_is() = runTest {
        val service = FakeService()
        val phone = phone(service)
        val owner = phone.signedInAs(Role.Owner, "word-of-owner")
        val line = Announcement("سطر", shown = true)
        val sent = line.copy(told = true, lastSent = service.tellsAt)
        owner.house.setAnnouncement(line.text, shown = true)
        assertEquals(Answer.Done(sent), owner.house.tellLine("سطر"))
        assertEquals(listOf("tellLine", "سطر"), phone.lastAsk().let { listOf(it.text("ask"), it.text("read")) })
        assertEquals(sent, owner.house.state.value.announcement)
        assertEquals(sent, phone.start().house.state.value.announcement, "and is kept")
        // Another owner changed it under the page.
        service.announcement = Announcement("غيره", shown = true)
        assertEquals(TellingRefusal.ChangedElsewhere, owner.house.tellLine("سطر").refusalOrNull())
        assertEquals("غيره", owner.house.state.value.announcement?.text, "the state changed before the answer")
        for (word in TellingRefusal.entries - TellingRefusal.NotForYourRole) {
            service.failing = Asked.Refused(word.name)
            assertEquals(word, owner.house.tellLine("غيره").refusalOrNull())
        }
        for (cause in Cause.entries) {
            service.failing = Asked.Failed(cause)
            assertEquals(Answer.Failed(cause), owner.house.tellLine("غيره"), "$cause")
        }
    }

    @Test
    fun a_service_from_before_the_parts_lines_and_the_settings_leaves_what_it_does_say_in_place() = runTest {
        val phone = phone()
        val someone = phone.someone()
        phone.service.saysPartLines = false
        val owner = phone.signedInAs(Role.Owner)
        assertEquals(Answer.Done(Unit), owner.house.setPartFor(furqan, someone, open = true))
        assertEquals(PartAccess.Chosen(setOf(someone)), owner.house.state.value.parts?.last()?.access)
        assertEquals(emptyList(), owner.house.state.value.opened, "no lines were said, and none are made up")
        // What was kept for one person is not read for the next who signs in on the phone.
        val kept = assertNotNull(phone.kept.house)
        assertTrue(kept.contains(owner.me().id.value))
        owner.session.signOut()
        phone.sheet.answer = SheetAnswer.Chosen("word-of-noor", "نور")
        assertNotNull(phone.start().session.signIn(SignInProvider.Google).valueOrNull())
        phone.kept.house = kept
        phone.service.failing = Asked.Failed(Cause.Offline)
        assertEquals(
            HouseState(),
            phone.start().house.state.value,
            "nothing of the owner's is shown to the next person",
        )
    }
}
