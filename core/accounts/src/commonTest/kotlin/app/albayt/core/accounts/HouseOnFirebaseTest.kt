package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.HouseAsk
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.Moment
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartId
import app.albayt.core.live.PersonId
import app.albayt.core.live.Role
import app.albayt.core.live.RoleChange
import app.albayt.core.live.RoleRefusal
import app.albayt.core.live.houseRefusal
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.Face
import app.albayt.core.realtime.HouseState
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.PartRow
import app.albayt.core.realtime.RecordLine
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.refusalOrNull
import app.albayt.core.realtime.valueOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Roles and the owner's page on Firebase, held to this module's own rules over a service kept in memory, which
 * answers `house` as the function does and asks the shared rules as it does: whom the house is for, each request
 * as it leaves the phone, every refusal and every failure, and what the phone keeps. What the real function and
 * the real database answer is shown against the emulator suite (`EmulatorContractTest`, `EmulatorHouseTest`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HouseOnFirebaseTest {

    private val google = SignInProvider.Google

    private class Phone(
        private val scope: CoroutineScope,
        val service: FakeService = FakeService(),
        val sheet: FakeSheet = FakeSheet(),
        val kept: FakeKept = FakeKept(),
        var early: Flow<Boolean> = MutableStateFlow(true),
    ) {
        fun start() = AccountsOnFirebase(sheet, service, service, kept, { true }, early, scope)
    }

    private fun TestScope.phone() =
        Phone(CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)))

    private fun AccountsOnFirebase.me(): Account = assertIs<SessionState.SignedIn>(session.state.value).account

    /** The app, with its person signed in and holding [role] as the service has it. */
    private suspend fun Phone.signedInAs(role: Role): AccountsOnFirebase {
        val accounts = start()
        val account = assertNotNull(accounts.session.signIn(google).valueOrNull())
        service.records.getValue(account.id.value).role = role.name
        accounts.refresh()
        assertEquals(role, accounts.me().role)
        return accounts
    }

    /** Someone else of the house, as the service keeps them. */
    private fun Phone.someone(
        id: String = "yusuf",
        role: Role = Role.Member,
        name: String? = "أبو يوسف",
        number: String = "33091248",
    ): PersonId {
        service.records[id] = FakeService.Record(
            name = name,
            picture = 3,
            number = number,
            role = role.name,
            since = FakeService.SINCE,
            fullName = "Yusuf Ali",
            email = "$id@example.com",
        )
        return PersonId(id)
    }

    private fun Phone.houseAsks(): List<JsonObject> =
        service.asks.zip(service.asked).filter { it.first.startsWith("house.") }.map { it.second }

    private fun JsonObject.text(field: String): String = (getValue(field) as JsonPrimitive).content

    // Whom the house is for.

    @Test
    fun what_a_role_holds_of_the_house_is_the_rules_and_is_there_from_the_first_moment_of_a_start() = runTest {
        for (role in Role.entries.filter { it.signedIn }) {
            val phone = phone()
            val state = phone.signedInAs(role).house.state.value
            assertEquals(houseRefusal(role, HouseAsk.Find) == null, state.finds, "$role finds")
            assertEquals(houseRefusal(role, HouseAsk.Browse) == null, state.browses, "$role has the list")
            assertEquals(houseRefusal(role, HouseAsk.ReadRecord) == null, state.record != null, "$role, the record")
            assertEquals(houseRefusal(role, HouseAsk.ReadParts) == null, state.parts != null, "$role, the parts")
            // The app is closed and opened with no service: the same, before anything is asked. What the service
            // last said of the house is kept on the phone, what is open among it (ADR 0040).
            phone.service.failing = Asked.Failed(Cause.Offline)
            assertEquals(
                state,
                phone.start().house.state.value,
                "$role, at the next start",
            )
        }
    }

    @Test
    fun a_phone_nobody_is_signed_in_on_has_a_build_with_no_services_house_and_asks_nobody() = runTest {
        // With the way in offered and without it: nothing is asked for a person who has not signed in (ADR 0057).
        for (offered in listOf(true, false)) {
            val phone = phone().apply {
                early = MutableStateFlow(offered)
                kept.wayIn = offered
            }
            val accounts = phone.start()
            val someone = phone.someone()
            accounts.refresh()
            val house = accounts.house
            assertEquals(NoService.house.state.value, house.state.value, "state for state")
            // What is asked all the same is answered by the shared rules, as they answer a visitor.
            assertEquals(HouseRefusal.NeedsAccount, house.everyone().refusalOrNull())
            assertEquals(HouseRefusal.NeedsAccount, house.find("33091248").refusalOrNull())
            assertEquals(HouseRefusal.NeedsAccount, house.setPart(PartId("study"), PartAccess.Closed).refusalOrNull())
            for (to in Role.entries) {
                assertEquals(RoleRefusal.GivesNothing, house.setRole(someone, to).refusalOrNull(), "a visitor, $to")
            }
            assertTrue(phone.service.asks.isEmpty(), "the function takes no request without a sign-in")
            assertTrue(phone.service.passes.isEmpty())
        }
    }

    // Finding.

    @Test
    fun the_list_is_the_owners_and_each_person_is_shown_as_the_service_sent_them() = runTest {
        val phone = phone()
        val someone = phone.someone()
        val owner = phone.signedInAs(Role.Owner)
        val rows = assertNotNull(owner.house.everyone().valueOrNull())
        assertEquals(setOf(owner.me().id, someone), rows.map { it.face.id }.toSet())
        val row = rows.first { it.face.id == someone }
        assertEquals(Face(someone, "أبو يوسف", 3), row.face)
        assertEquals("33091248", row.number.digits)
        assertEquals(Role.Member, row.role)
        assertEquals(FakeService.SINCE, row.since.epochDay)
        assertEquals("Yusuf Ali", row.fullName)
        assertEquals("yusuf@example.com", row.email)
        assertEquals(setOf(Role.Reciter, Role.Moderator, Role.SeniorModerator), row.canBe)
        // Nobody gives themselves a role.
        assertTrue(rows.first { it.face.id == owner.me().id }.canBe.isEmpty())

        // A «مشرف أول» is sent a full name and no email, and has no list: nothing is hidden here or added.
        val other = phone()
        other.someone()
        val senior = other.signedInAs(Role.SeniorModerator)
        assertEquals(HouseRefusal.NotForYourRole, senior.house.everyone().refusalOrNull())
        val found = assertNotNull(senior.house.find("33091248").valueOrNull()).single()
        assertEquals("Yusuf Ali", found.fullName)
        assertNull(found.email)
        assertEquals(setOf(Role.Reciter, Role.Moderator), found.canBe)
        // Who sees what is the service's alone: what it sends is passed on, with nothing taken out here.
        other.service.spoil = { answer ->
            answer.changing("people") { JsonObject(it + ("email" to JsonPrimitive("sent@example.com"))) }
        }
        assertEquals("sent@example.com", senior.house.find("33091248").valueOrNull()?.single()?.email)
    }

    @Test
    fun words_are_asked_for_as_what_they_are_a_number_a_whole_email_or_a_name() = runTest {
        val phone = phone()
        val someone = phone.someone()
        val owner = phone.signedInAs(Role.Owner)
        phone.service.asks.clear()
        phone.service.asked.clear()

        fun asked(): List<Pair<String, String>> =
            phone.houseAsks().map { it.text("how") to it.text("text") }.also {
                phone.service.asks.clear()
                phone.service.asked.clear()
            }

        assertEquals(someone, owner.house.find(" 33091248 ").valueOrNull()?.single()?.face?.id)
        assertEquals(listOf("number" to "33091248"), asked(), "eight digits are an account's number")
        assertEquals(someone, owner.house.find("yusuf@example.com").valueOrNull()?.single()?.face?.id)
        assertEquals(listOf("email" to "yusuf@example.com"), asked())
        assertTrue(assertNotNull(owner.house.find("yusuf@").valueOrNull()).isEmpty(), "a part of an email")
        asked()
        // A name is looked for both ways, and a person found both ways is one person.
        assertEquals(someone, owner.house.find("أبو يوسف").valueOrNull()?.single()?.face?.id)
        assertEquals(setOf("name" to "أبو يوسف", "fullName" to "أبو يوسف"), asked().toSet())
        assertEquals(someone, owner.house.find("yusuf ALI").valueOrNull()?.single()?.face?.id)
        asked()
        phone.service.records.getValue("yusuf").name = "Yusuf Ali"
        assertEquals(1, owner.house.find("Yusuf Ali").valueOrNull()?.size)
        asked()
        // Digits that are no account number are a name's.
        assertTrue(assertNotNull(owner.house.find("3309").valueOrNull()).isEmpty())
        assertEquals(setOf("name", "fullName"), asked().map { it.first }.toSet())
        // Nothing sought: nobody found, and nobody asked.
        assertTrue(assertNotNull(owner.house.find("   ").valueOrNull()).isEmpty())
        assertTrue(asked().isEmpty())
    }

    @Test
    fun finding_with_no_words_is_still_only_for_the_roles_that_find() = runTest {
        val member = phone().signedInAs(Role.Member)
        assertEquals(HouseRefusal.NotForYourRole, member.house.find("  ").refusalOrNull())
        assertEquals(HouseRefusal.NotForYourRole, member.house.find("x").refusalOrNull())
    }

    // Giving and taking a role.

    @Test
    fun a_role_given_is_in_the_record_before_the_answer_and_is_kept_on_the_phone() = runTest {
        val phone = phone()
        val someone = phone.someone()
        val owner = phone.signedInAs(Role.Owner)
        val states = ArrayList<HouseState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { owner.house.state.collect { states += it } }
        assertEquals(emptyList(), owner.house.state.value.record)

        val at = phone.service.now
        val given = assertNotNull(owner.house.setRole(someone, Role.Reciter).valueOrNull())
        assertEquals(RoleChange(owner.me().id, someone, Role.Member, Role.Reciter, Moment(at)), given)
        assertEquals("Reciter", phone.service.records.getValue("yusuf").role)
        val line = RecordLine(given, by = owner.me().face, of = Face(someone, "أبو يوسف", 3))
        assertEquals(listOf(line), owner.house.state.value.record)
        assertEquals(listOf(line), states.last().record, "the state changed before the answer")
        assertEquals(listOf("house.give", "house.record"), phone.service.asks.takeLast(2))

        // Taking it back is giving "member", and is written too.
        val taken = assertNotNull(owner.house.setRole(someone, Role.Member).valueOrNull())
        assertEquals(listOf(taken, given), owner.house.state.value.record?.map { it.change })

        // Closed and opened with no connection: the record as the phone last had it, from the first moment.
        phone.service.failing = Asked.Failed(Cause.Offline)
        assertEquals(owner.house.state.value.record, phone.start().house.state.value.record)
        // Signed out, nothing of it is left on the phone.
        phone.service.failing = null
        val again = phone.start()
        again.session.signOut()
        assertNull(phone.kept.record)
        assertNull(again.house.state.value.record)
    }

    @Test
    fun a_line_someone_else_wrote_reaches_an_owner_with_the_list_of_everyone() = runTest {
        val phone = phone()
        val someone = phone.someone()
        val owner = phone.signedInAs(Role.Owner)
        assertEquals(emptyList(), owner.house.state.value.record)
        // A «مشرف أول» gives a role from another phone. Nothing tells this one.
        val layla = phone.someone("layla", Role.SeniorModerator, name = "ليلى", number = "55120934")
        phone.service.records.getValue("yusuf").role = "Moderator"
        phone.service.lines += FakeService.Line("layla", "yusuf", "Member", "Moderator", 7_000)
        assertEquals(emptyList(), owner.house.state.value.record)

        // The owner opens «إدارة البيت», which asks for the list: the record is asked for beside it.
        phone.service.asks.clear()
        assertEquals(3, owner.house.everyone().valueOrNull()?.size)
        assertEquals(setOf("house.browse", "house.record"), phone.service.asks.toSet())
        val line = assertNotNull(owner.house.state.value.record).single()
        assertEquals(Face(layla, "ليلى", 3) to Face(someone, "أبو يوسف", 3), line.by to line.of)
        assertNotNull(phone.kept.record, "and it is kept")

        // One who has no list has no record: nothing is asked beside a search, or beside a list that is refused.
        val other = phone()
        other.someone()
        val senior = other.signedInAs(Role.SeniorModerator)
        other.service.asks.clear()
        senior.house.find("33091248")
        senior.house.everyone()
        assertEquals(listOf("house.find", "house.browse"), other.service.asks)
    }

    @Test
    fun the_record_says_who_was_deleted_since_and_what_the_service_itself_gave() = runTest {
        val phone = phone()
        val owner = phone.signedInAs(Role.TopOwner)
        val me = owner.me().id.value
        phone.someone(name = null)
        phone.service.lines += listOf(
            FakeService.Line("(server)", me, "Member", "TopOwner", 1_000),
            FakeService.Line(me, "(deleted)", "Member", "Reciter", 2_000),
            FakeService.Line("(deleted)", "yusuf", "Member", "Moderator", 3_000),
        )
        owner.refresh()
        val record = assertNotNull(owner.house.state.value.record)
        assertEquals(listOf(3_000L, 2_000L, 1_000L), record.map { it.change.at.ms }, "newest first")
        // An account with no name chosen yet is there, without one; a deleted account is nobody.
        assertEquals(null to Face(PersonId("yusuf"), null, 3), record[0].by to record[0].of)
        assertFalse(record[0].byService)
        assertEquals(owner.me().face to null, record[1].by to record[1].of)
        // The owner the service named from its list: nobody gave it, and nobody was deleted.
        assertEquals(RecordLine(record[2].change, by = null, of = owner.me().face, byService = true), record[2])
        assertEquals(Role.TopOwner, record[2].change.to)
    }

    @Test
    fun every_refusal_of_a_role_is_the_services_own_word_and_one_this_app_does_not_know_is_its_fault() = runTest {
        val phone = phone()
        val someone = phone.someone()
        val senior = phone.signedInAs(Role.SeniorModerator)
        val other = phone.someone("layla", Role.Owner, number = "55120934")
        assertEquals(RoleRefusal.OnlyTheServer, senior.house.setRole(someone, Role.Owner).refusalOrNull())
        assertEquals(RoleRefusal.OnlyAnOwner, senior.house.setRole(someone, Role.SeniorModerator).refusalOrNull())
        assertEquals(RoleRefusal.AlreadySo, senior.house.setRole(someone, Role.Member).refusalOrNull())
        assertEquals(RoleRefusal.NotARole, senior.house.setRole(someone, Role.Visitor).refusalOrNull())
        assertEquals(RoleRefusal.NotYourOwn, senior.house.setRole(senior.me().id, Role.Owner).refusalOrNull())
        assertEquals(RoleRefusal.OnlyTheTopOwner, senior.house.setRole(other, Role.Member).refusalOrNull())
        assertEquals(RoleRefusal.NeedsAccount, senior.house.setRole(PersonId("nobody"), Role.Reciter).refusalOrNull())
        assertEquals("Member", phone.service.records.getValue("yusuf").role, "a refusal changes nothing")
        assertNull(senior.house.state.value.record, "and a «مشرف أول» has no record to read")

        for (word in RoleRefusal.entries) {
            phone.service.failing = Asked.Refused(word.name)
            assertEquals(word, senior.house.setRole(someone, Role.Reciter).refusalOrNull())
        }
        phone.service.failing = Asked.Refused("NoSuchReason")
        assertEquals(Answer.Failed(Cause.Unexpected), senior.house.setRole(someone, Role.Reciter))
        assertEquals(Answer.Failed(Cause.Unexpected), senior.house.find("أبو يوسف"))
        assertEquals(Answer.Failed(Cause.Unexpected), senior.house.everyone())
        assertEquals(Answer.Failed(Cause.Unexpected), senior.house.setPart(PartId("study"), PartAccess.Closed))
    }

    // What cannot be asked.

    @Test
    fun every_cause_a_request_fails_with_is_passed_on_and_changes_nothing() = runTest {
        val phone = phone()
        val someone = phone.someone()
        val owner = phone.signedInAs(Role.Owner)
        owner.house.setRole(someone, Role.Reciter)
        val before = owner.house.state.value
        for (cause in Cause.entries) {
            phone.service.failing = Asked.Failed(cause)
            assertEquals(Answer.Failed(cause), owner.house.everyone(), "$cause")
            assertEquals(Answer.Failed(cause), owner.house.find("33091248"), "$cause")
            assertEquals(Answer.Failed(cause), owner.house.find("أبو يوسف"), "$cause")
            assertEquals(Answer.Failed(cause), owner.house.setRole(someone, Role.Member), "$cause")
            assertEquals(Answer.Failed(cause), owner.house.setPart(PartId("study"), PartAccess.Closed), "$cause")
            // Asked quietly, a service that cannot be asked says nothing and takes nothing away.
            owner.refresh()
            assertEquals(before, owner.house.state.value, "$cause")
            assertIs<SessionState.SignedIn>(owner.session.state.value, "a failure signs nobody out")
        }
        phone.service.failing = null
        assertNotNull(owner.house.setRole(someone, Role.Member).valueOrNull(), "mended, it is granted")
    }

    @Test
    fun an_answer_that_is_not_what_it_must_be_is_a_fault_of_the_app_and_shows_nothing() = runTest {
        val phone = phone()
        val someone = phone.someone()
        val owner = phone.signedInAs(Role.Owner)
        val before = owner.house.state.value
        // A person with no number, a role this app does not know, a line with no moment, a part in no state.
        val spoiled: List<(JsonObject) -> JsonObject> = listOf(
            { answer -> answer.changing("people") { JsonObject(it - "number") } },
            { answer -> answer.changing("people") { JsonObject(it + ("role" to JsonPrimitive("Caliph"))) } },
            { answer ->
                answer.changing("people") { JsonObject(it + ("canBe" to JsonArray(listOf(JsonPrimitive("Caliph"))))) }
            },
            { answer -> JsonObject(answer - "line" - "people") },
        )
        for (spoil in spoiled) {
            phone.service.spoil = spoil
            assertEquals(Answer.Failed(Cause.Unexpected), owner.house.everyone())
            assertEquals(Answer.Failed(Cause.Unexpected), owner.house.find("33091248"))
        }
        assertEquals(Answer.Failed(Cause.Unexpected), owner.house.setRole(someone, Role.Reciter))
        // A record or parts that cannot be read are not shown in the place of what was known, nor kept in it.
        val kept = phone.kept.record
        phone.service.spoil = { answer -> JsonObject(answer + NOTHING_READABLE) }
        owner.refresh()
        assertEquals(before, owner.house.state.value)
        // A record one of whose lines has no moment: the same.
        phone.service.lines += FakeService.Line("(server)", owner.me().id.value, "Member", "Owner", 1_000)
        phone.service.spoil = { answer -> answer.changing("lines") { JsonObject(it - "at") } }
        owner.refresh()
        owner.house.everyone()
        assertEquals(before, owner.house.state.value)
        assertEquals(kept, phone.kept.record)
        phone.service.spoil = { it }
        owner.refresh()
        // Read again, it is shown: the service's own line, and the role that was given though its answer was not read.
        assertEquals(setOf(Role.Owner, Role.Reciter), owner.house.state.value.record?.map { it.change.to }?.toSet())
    }

    private fun JsonObject.changing(list: String, each: (JsonObject) -> JsonObject): JsonObject {
        val rows = get(list) as? JsonArray ?: return this
        return JsonObject(this + (list to JsonArray(rows.map { each(it as JsonObject) })))
    }

    @Test
    fun a_sign_in_that_is_no_more_signs_the_phone_out_at_the_request_that_learns_it() = runTest {
        val asks: List<suspend (AccountsOnFirebase, PersonId) -> Any?> = listOf(
            { accounts, _ -> accounts.house.everyone().refusalOrNull() },
            { accounts, _ -> accounts.house.find("33091248").refusalOrNull() },
            { accounts, _ -> accounts.house.setPart(PartId("study"), PartAccess.Closed).refusalOrNull() },
            { accounts, someone -> accounts.house.setRole(someone, Role.Reciter).refusalOrNull() },
        )
        val answers = asks.map { ask ->
            val phone = phone()
            val someone = phone.someone()
            val owner = phone.signedInAs(Role.Owner)
            // The account was deleted from another phone: its pass still reads as good.
            phone.service.records -= owner.me().id.value
            val answer = ask(owner, someone)
            assertIs<SessionState.SignedOut>(owner.session.state.value)
            assertNull(owner.house.state.value.record)
            assertFalse(owner.house.state.value.browses)
            assertNull(phone.kept.account())
            assertNull(phone.kept.record)
            answer
        }
        val needs = HouseRefusal.NeedsAccount
        assertEquals(listOf(needs, needs, needs, RoleRefusal.GivesNothing), answers, "answered as a visitor is")
    }

    // A role changed elsewhere.

    @Test
    fun a_role_taken_elsewhere_closes_the_pages_at_the_persons_next_press() = runTest {
        val asks: List<suspend (AccountsOnFirebase, PersonId) -> Any?> = listOf(
            { accounts, _ -> accounts.house.find("33091248").refusalOrNull() },
            { accounts, someone -> accounts.house.setRole(someone, Role.Reciter).refusalOrNull() },
        )
        val answers = asks.map { ask ->
            val phone = phone()
            val someone = phone.someone()
            val senior = phone.signedInAs(Role.SeniorModerator)
            // An owner takes the role on another phone. Nothing tells this one: it shows what it last knew.
            phone.service.records.getValue(senior.me().id.value).role = "Member"
            assertTrue(senior.house.state.value.finds)
            assertEquals(Role.SeniorModerator, senior.me().role)
            // The press: the service's no, and with it who the person is now.
            val answer = ask(senior, someone)
            assertEquals(Role.Member, senior.me().role, "the role arrived before the answer")
            assertFalse(senior.house.state.value.finds)
            assertEquals(Role.Member, phone.kept.account()?.role)
            answer
        }
        assertEquals(listOf(HouseRefusal.NotForYourRole, RoleRefusal.GivesNothing), answers)
    }

    @Test
    fun an_owner_lowered_elsewhere_loses_the_record_from_the_phone_at_the_next_asking() = runTest {
        val phone = phone()
        val someone = phone.someone()
        val owner = phone.signedInAs(Role.Owner)
        owner.house.setRole(someone, Role.Reciter)
        assertNotNull(phone.kept.record)
        phone.service.records.getValue(owner.me().id.value).role = "SeniorModerator"
        // Only an owner makes a «مشرف أول»: the service's no shows that this phone's role is out of date.
        assertEquals(RoleRefusal.OnlyAnOwner, owner.house.setRole(someone, Role.SeniorModerator).refusalOrNull())
        assertEquals(Role.SeniorModerator, owner.me().role)
        assertEquals(HouseState(open = setOf(PartId("study")), finds = true), owner.house.state.value)
        assertNull(phone.kept.record, "the record is an owner's, and leaves the phone with the role")
    }

    @Test
    fun a_role_given_by_the_owners_list_arrives_with_its_pages_at_the_next_start_with_no_sign_out() = runTest {
        val phone = phone()
        val accounts = phone.start()
        val member = assertNotNull(accounts.session.signIn(google).valueOrNull())
        assertEquals(HouseState(open = setOf(PartId("study"))), accounts.house.state.value)
        assertFalse(member.role.holdsARole)

        // The service names this person the top owner, from its list, and writes so in the record.
        phone.service.records.getValue(member.id.value).role = "TopOwner"
        phone.service.lines += FakeService.Line("(server)", member.id.value, "Member", "TopOwner", 5_000)
        val writes = phone.kept.writes

        val started = phone.start()
        val owner = started.me()
        assertEquals(member.copy(role = Role.TopOwner), owner)
        assertTrue(owner.role.holdsARole, "from here on the session says a role is held, so nothing is counted")
        val state = started.house.state.value
        assertTrue(state.browses && state.finds)
        val line = assertNotNull(state.record).single()
        assertEquals(RecordLine(line.change, by = null, of = owner.face, byService = true), line)
        assertEquals(Role.TopOwner, line.change.to)
        assertNotNull(state.parts)
        assertNotNull(started.house.everyone().valueOrNull(), "and the service gives the list")
        // Nobody signed out or in again: one sheet, one sign-in, and the account kept once more.
        assertEquals(1, phone.sheet.asked)
        assertEquals(0, phone.sheet.forgotten)
        assertEquals(0, phone.service.left)
        assertEquals(writes + 1, phone.kept.writes)
        assertEquals("TopOwner", phone.service.claim, "the pass was renewed, and says the role")

        // The start after that, with no connection: an owner from the first moment, record and all.
        phone.service.failing = Asked.Failed(Cause.Offline)
        val offline = phone.start()
        assertEquals(SessionState.SignedIn(owner), offline.session.state.value)
        assertEquals(state.record, offline.house.state.value.record)
        assertTrue(offline.house.state.value.browses)
    }

    // What is open.

    @Test
    fun what_is_open_is_asked_for_the_person_and_an_owner_sets_it() = runTest {
        val phone = phone()
        val someone = phone.someone()
        val owner = phone.signedInAs(Role.Owner)
        val study = PartId("study")
        val furqan = PartId("furqan")
        // The parts as the function has them at first, which an owner reads whole.
        assertEquals(
            listOf(study to PartAccess.Everyone, PartId("diyaa") to PartAccess.Closed, furqan to PartAccess.Closed),
            owner.house.state.value.parts?.map { it.id to it.access },
        )
        assertEquals(setOf(study), owner.house.state.value.open)
        phone.service.asks.clear()
        owner.refresh()
        assertEquals(listOf("account.enter", "house.record", "house.parts", "house.settings"), phone.service.asks)
        assertEquals(setOf(study), owner.house.state.value.open, "from the parts, which an owner is given whole")

        assertEquals(Answer.Done(Unit), owner.house.setPart(furqan, PartAccess.Chosen(setOf(someone, owner.me().id))))
        val chosen = PartRow(furqan, PartAccess.Chosen(setOf(someone, owner.me().id)))
        assertEquals(chosen, owner.house.state.value.parts?.last())
        assertEquals(setOf(study, furqan), owner.house.state.value.open, "the state changed before the answer")
        assertEquals(HouseRefusal.NoSuchPart, owner.house.setPart(PartId("none"), PartAccess.Closed).refusalOrNull())
        assertEquals(
            HouseRefusal.NoSuchPerson,
            owner.house.setPart(study, PartAccess.Chosen(setOf(PersonId("nobody")))).refusalOrNull(),
        )

        // The same person as a member asks what is open for them, and is told that and nothing of the parts.
        phone.service.records.getValue(owner.me().id.value).role = "Member"
        phone.service.asks.clear()
        owner.refresh()
        assertEquals(HouseState(open = setOf(study, furqan)), owner.house.state.value)
        assertEquals(listOf("account.enter", "house.open"), phone.service.asks)
        assertEquals(HouseRefusal.NotForYourRole, owner.house.setPart(study, PartAccess.Closed).refusalOrNull())

        // A service that cannot be asked takes nothing away; closed for everyone, it is closed at the next asking.
        phone.service.failing = Asked.Failed(Cause.Lost)
        owner.refresh()
        assertEquals(setOf(study, furqan), owner.house.state.value.open)
        phone.service.failing = null
        phone.service.parts?.put("study", "Closed" to emptyList())
        owner.refresh()
        assertEquals(setOf(furqan), owner.house.state.value.open)
        // Signed out, the phone is told of nothing: what was the person's is gone with them.
        owner.session.signOut()
        assertEquals(HouseState(), owner.house.state.value)
    }

    @Test
    fun what_was_open_for_one_person_is_not_shown_to_the_next_who_signs_in_on_the_phone() = runTest {
        val phone = phone()
        val first = phone.signedInAs(Role.Member)
        phone.service.parts = mutableMapOf("furqan" to ("Chosen" to listOf(first.me().id.value)))
        first.refresh()
        assertEquals(setOf(PartId("furqan")), first.house.state.value.open)
        first.session.signOut()
        // Another person, for whom nothing is open.
        phone.sheet.answer = SheetAnswer.Chosen("word-of-noor", "نور")
        val accounts = phone.start()
        assertNotNull(accounts.session.signIn(google).valueOrNull())
        assertEquals(emptySet(), accounts.house.state.value.open)
    }

    @Test
    fun a_phone_remembers_that_nothing_is_open_apart_from_not_having_been_told() = runTest {
        val phone = phone()
        phone.service.parts = mutableMapOf("study" to ("Closed" to emptyList()))
        val member = phone.signedInAs(Role.Member)
        member.refresh()
        assertEquals(emptySet(), member.house.state.value.open)
        assertEquals(emptySet(), phone.start().house.state.value.open, "as it opens, before any answer")
    }

    private companion object {
        val NOTHING_READABLE = mapOf(
            "lines" to JsonPrimitive("none"),
            "parts" to JsonPrimitive("none"),
            "open" to JsonPrimitive("none"),
        )
    }
}
