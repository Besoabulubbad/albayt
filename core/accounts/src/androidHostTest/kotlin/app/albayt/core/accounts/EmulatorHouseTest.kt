package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartId
import app.albayt.core.live.Role
import app.albayt.core.live.RoleRefusal
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.HouseState
import app.albayt.core.realtime.RecordLine
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.refusalOrNull
import app.albayt.core.realtime.valueOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * «إدارة البيت» as the Android app asks for it, against the Firebase emulator suite: Firebase's own Authentication
 * library and the app's own requests to the function `house`, with the real side of the seam bound
 * (`AccountsOnFirebase`). The steps are the ones the owner's pages take
 * (docs/specs/screens/account.md, O1 to O5), asked through the seam they ask through. One thing is replaced:
 * Google's sheet, by the emulator's made-up sign-in.
 *
 * A person learns of a role at their phone's next asking, which a test makes happen by name (`refresh`: the app
 * returns to the front). What is looked at from outside is read as the administrator, never through the app.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@LooperMode(LooperMode.Mode.INSTRUMENTATION_TEST)
class EmulatorHouseTest {

    private val quiet = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val house = EmulatorHouse(quiet)

    @Before
    fun onlyWithTheEmulators() = assumeTrue("asked for with -PaccountsEmulator=true", emulatorsAsked())

    @AfterTest
    fun ended() = quiet.cancel()

    private fun flow(test: suspend TestScope.() -> Unit) = runTest(timeout = 5.minutes, testBody = test)

    private fun EmulatorPhone.me(): Account = assertIs<SessionState.SignedIn>(accounts.session.state.value).account

    private fun EmulatorPhone.shown(): HouseState = accounts.house.state.value

    /** A member with a name people see that no other account has, and a picture. */
    private suspend fun aMember(person: Person, name: String): EmulatorPhone {
        val phone = house.signedIn(person)
        assertNotNull(phone.accounts.account.setName(name).valueOrNull())
        assertNotNull(phone.accounts.account.setPicture(PICTURE).valueOrNull())
        return phone
    }

    private fun unique(name: String) = "$name ${System.nanoTime() % MANY}"

    /** The pass this phone's requests carry, to ask the function with as anyone on the internet could. */
    private suspend fun EmulatorPhone.pass(): String =
        assertIs<Pass.Held>(FirebaseSignIns({ auth }, { true }).pass(renew = false)).word

    private fun JsonObject.text(field: String): String =
        getValue(field).jsonObject.getValue("stringValue").jsonPrimitive.content

    private fun finding(how: String, text: String) = buildJsonObject {
        put("ask", "find")
        put("how", how)
        put("text", text)
    }

    @Test
    fun an_owner_finds_a_person_gives_the_reciters_role_reads_it_in_the_record_and_takes_it_back() = flow {
        val yusuf = Person("يوسف", "Yusuf Ali Al-Amin")
        val name = unique("أبو يوسف")
        val member = aMember(yusuf, name)
        val owner = house.signedIn(Person("فاطمة", "فاطمة الزهراء"), Role.Owner)

        // The row on top of الإعدادات is an owner's: the list, the search, the record.
        assertTrue(owner.shown().browses && owner.shown().finds)
        val before = assertNotNull(owner.shown().record, "an owner reads the record from the sign-in on")
        assertTrue(owner.me().role.holdsARole, "and the session says a role is held, so nothing is counted")

        // The list of everyone has the person, as an owner may see them.
        val listed = assertNotNull(owner.accounts.house.everyone().valueOrNull()).first { it.face.id == member.me().id }
        assertEquals(member.me().face, listed.face)
        assertEquals(yusuf.fullName, listed.fullName)
        assertEquals(yusuf.email, listed.email)

        // Found by the account's number, the name people see, the full name in any letters, and the whole email.
        val found = assertNotNull(owner.accounts.house.find(member.me().number.digits).valueOrNull()).single()
        assertEquals(listed, found)
        assertEquals(setOf(Role.Reciter, Role.Moderator, Role.SeniorModerator), found.canBe)
        for (words in listOf(name, "  $name ", "yusuf ali al-amin", yusuf.email)) {
            val rows = assertNotNull(owner.accounts.house.find(words).valueOrNull(), words)
            assertTrue(rows.any { it.face.id == member.me().id }, "found by «$words»")
        }
        // A part of an email, of a name or of a number finds nobody.
        for (part in listOf(yusuf.email.substringBefore('@') + "@", name.dropLast(2), "Yusuf Ali", "4821")) {
            val rows = assertNotNull(owner.accounts.house.find(part).valueOrNull(), part)
            assertTrue(rows.none { it.face.id == member.me().id }, "not found by «$part»")
        }

        // The reciter's role is given: at once in the service, and the first line of the record before the answer.
        val given = assertNotNull(owner.accounts.house.setRole(member.me().id, Role.Reciter).valueOrNull())
        assertEquals(listOf(owner.me().id, member.me().id), listOf(given.by, given.of))
        assertEquals(Role.Member to Role.Reciter, given.from to given.to)
        val line = RecordLine(given, by = owner.me().face, of = member.me().face)
        val record = assertNotNull(owner.shown().record)
        assertEquals(line, record.first())
        assertEquals(before.take(FEW), record.drop(1).take(FEW), "over the lines that were there")
        assertEquals("Reciter", assertNotNull(house.document("accounts/${member.me().id.value}")).text("role"))
        // The person's page shows the role, and what may be given now.
        val now = assertNotNull(owner.accounts.house.find(member.me().number.digits).valueOrNull()).single()
        assertEquals(Role.Reciter, now.role)
        assertEquals(setOf(Role.Member, Role.Moderator, Role.SeniorModerator), now.canBe)

        // The person's own phone: what it last knew, until it next asks; then the role, kept and on the pass.
        assertEquals(Role.Member, member.me().role)
        member.accounts.refresh()
        assertEquals(Role.Reciter, member.me().role)
        assertEquals(Role.Reciter, member.kept.account()?.role)
        assertEquals("Reciter", assertIs<Pass.Held>(FirebaseSignIns({ member.auth }, { true }).pass(false)).role)
        // A reciter has no way into the owner's page.
        assertEquals(HouseState(), member.shown().copy(open = emptySet()))

        // Taken back: a second line over the first, and the person a member again at their next asking.
        val taken = assertNotNull(owner.accounts.house.setRole(member.me().id, Role.Member).valueOrNull())
        assertEquals(Role.Reciter to Role.Member, taken.from to taken.to)
        assertEquals(listOf(taken, given), owner.shown().record?.take(2)?.map { it.change })
        member.accounts.refresh()
        assertEquals(Role.Member, member.me().role)

        // The record is kept on the owner's phone: closed and opened with no connection, it is there at once.
        val kept = owner.shown().record
        house.failWith(Cause.Offline)
        owner.start()
        assertEquals(kept, owner.shown().record)
        assertTrue(owner.shown().browses)
        assertTrue(owner.me().role.holdsARole)
        house.failWith(null)
    }

    @Test
    fun a_senior_moderator_finds_people_is_sent_no_email_and_cannot_make_an_owner_or_a_senior() = flow {
        val person = Person("نور", "Nour Al-Huda")
        val member = aMember(person, unique("نور"))
        val owner = house.signedIn(Person("فاطمة", "فاطمة الزهراء"), Role.Owner)
        val senior = house.signedIn(Person("يوسف", "يوسف الصديق"))
        house.give(senior, Role.SeniorModerator)

        // «الأدوار»: the search, and no list, no record and no parts.
        assertEquals(HouseState(finds = true), senior.shown().copy(open = emptySet()))
        assertEquals(HouseRefusal.NotForYourRole, senior.accounts.house.everyone().refusalOrNull())
        assertTrue(senior.me().role.holdsARole)

        // Found by number and by the whole email; shown with the full name, and never with the email.
        val number = member.me().number.digits
        for (words in listOf(number, person.email, "nour al-huda")) {
            val row = assertNotNull(senior.accounts.house.find(words).valueOrNull(), words).single()
            assertEquals(member.me().face, row.face)
            assertEquals(person.fullName, row.fullName, "a «مشرف أول» sees the full name")
            assertNull(row.email)
            assertEquals(setOf(Role.Reciter, Role.Moderator), row.canBe)
        }

        // It is the SERVICE that sends none: the function's own answer, read as it arrived, has no email in it,
        // by any way of finding. Nothing is hidden by the app, because nothing was sent to hide.
        for (how in listOf("number" to number, "email" to person.email, "fullName" to person.fullName)) {
            val answer = assertIs<Asked.Done>(house.wire.ask("house", senior.pass(), finding(how.first, how.second)))
            val row = (answer.given.getValue("people") as JsonArray).single().jsonObject
            assertEquals(member.me().id.value, row.getValue("id").jsonPrimitive.content)
            assertFalse("email" in row, "the answer has no place for an email (${how.first})")
            assertFalse("@" in answer.given.toString(), "and no address anywhere in it")
            assertEquals(person.fullName, row.getValue("fullName").jsonPrimitive.content)
        }
        // The same question as an owner is answered with it.
        val asOwner = assertIs<Asked.Done>(house.wire.ask("house", owner.pass(), finding("number", number)))
        assertTrue(person.email in asOwner.given.toString())
        // And a member, a moderator and a reciter are sent nobody at all.
        val asMember = house.wire.ask("house", member.pass(), finding("number", number))
        assertEquals("NotForYourRole", assertIs<Asked.Refused>(asMember).why)

        // What a «مشرف أول» may give, and what the service refuses in the rules' own reasons.
        val id = member.me().id
        assertEquals(RoleRefusal.OnlyTheServer, senior.accounts.house.setRole(id, Role.Owner).refusalOrNull())
        assertEquals(RoleRefusal.OnlyTheServer, senior.accounts.house.setRole(id, Role.TopOwner).refusalOrNull())
        assertEquals(RoleRefusal.OnlyAnOwner, senior.accounts.house.setRole(id, Role.SeniorModerator).refusalOrNull())
        assertEquals(RoleRefusal.AlreadySo, senior.accounts.house.setRole(id, Role.Member).refusalOrNull())
        assertEquals(RoleRefusal.NotARole, senior.accounts.house.setRole(id, Role.Visitor).refusalOrNull())
        assertEquals(RoleRefusal.NotYourOwn, senior.accounts.house.setRole(senior.me().id, Role.Owner).refusalOrNull())
        assertEquals(
            RoleRefusal.OnlyTheTopOwner,
            senior.accounts.house.setRole(owner.me().id, Role.Member).refusalOrNull(),
        )
        assertEquals("Member", assertNotNull(house.document("accounts/${id.value}")).text("role"), "nothing changed")
        val moderator = assertNotNull(senior.accounts.house.setRole(id, Role.Moderator).valueOrNull())
        assertEquals(senior.me().id, moderator.by)
        assertNull(senior.shown().record, "the record is the owners'")
        // An owner reads the line a «مشرف أول» wrote, at the owner's next asking.
        owner.accounts.refresh()
        assertEquals(moderator, owner.shown().record?.first()?.change)
        assertEquals(senior.me().face, owner.shown().record?.first()?.by)
        // Opening a part is not his either.
        val study = PartId("study")
        assertEquals(
            HouseRefusal.NotForYourRole,
            senior.accounts.house.setPart(study, PartAccess.Closed).refusalOrNull(),
        )
    }

    @Test
    fun a_member_a_moderator_and_a_reciter_have_no_way_in_and_the_service_refuses_them_all_the_same() = flow {
        val other = house.signedIn(Person("سارة", "سارة الأمين"))
        for (role in listOf(Role.Member, Role.Moderator, Role.Reciter)) {
            val phone = house.signedIn(Person("أحمد", "أحمد الأمين"))
            if (role != Role.Member) house.give(phone, role)
            // Nothing offers the page: the row is drawn from this.
            assertEquals(HouseState(), phone.shown().copy(open = emptySet()), "$role")
            // A page reached all the same is refused by the service, in the rules' reason.
            val asked = phone.accounts.house
            assertEquals(HouseRefusal.NotForYourRole, asked.everyone().refusalOrNull(), "$role")
            assertEquals(HouseRefusal.NotForYourRole, asked.find(other.me().number.digits).refusalOrNull(), "$role")
            assertEquals(RoleRefusal.GivesNothing, asked.setRole(other.me().id, Role.Reciter).refusalOrNull(), "$role")
            assertEquals(
                HouseRefusal.NotForYourRole,
                asked.setPart(PartId("study"), PartAccess.Closed).refusalOrNull(),
                "$role",
            )
            for (ask in listOf("browse", "record", "parts")) {
                val answer = house.wire.ask("house", phone.pass(), buildJsonObject { put("ask", ask) })
                assertEquals("NotForYourRole", assertIs<Asked.Refused>(answer).why, "$role asks $ask")
            }
        }
        // Nobody signed in: the rules' answer, with nothing asked of the service.
        val visitor = house.newPhone(null)
        val asked = house.wire.asked.size
        assertEquals(HouseRefusal.NeedsAccount, visitor.accounts.house.everyone().refusalOrNull())
        assertEquals(HouseRefusal.NeedsAccount, visitor.accounts.house.find("x").refusalOrNull())
        val reciter = Role.Reciter
        assertEquals(RoleRefusal.GivesNothing, visitor.accounts.house.setRole(other.me().id, reciter).refusalOrNull())
        assertEquals(asked, house.wire.asked.size)
    }

    @Test
    fun a_role_taken_elsewhere_is_learned_at_the_next_press_and_closes_what_was_the_persons() = flow {
        val member = house.signedIn(Person("سارة", "سارة الأمين"))
        val owner = house.signedIn(Person("فاطمة", "فاطمة الزهراء"), Role.Owner)
        val senior = house.signedIn(Person("يوسف", "يوسف الصديق"))
        house.give(senior, Role.SeniorModerator)

        // An owner takes the role while the person's app is open. Nothing tells their phone: it shows what it knew.
        assertNotNull(owner.accounts.house.setRole(senior.me().id, Role.Member).valueOrNull())
        assertEquals(Role.SeniorModerator, senior.me().role)
        assertTrue(senior.shown().finds)

        // Their next press is refused by the service, and with the answer the phone has who they are now.
        val answer = senior.accounts.house.find(member.me().number.digits)
        assertEquals(HouseRefusal.NotForYourRole, answer.refusalOrNull())
        assertEquals(Role.Member, senior.me().role)
        assertEquals(HouseState(), senior.shown().copy(open = emptySet()), "and the row is gone")
        assertFalse(senior.me().role.holdsARole)
        val reciter = Role.Reciter
        assertEquals(RoleRefusal.GivesNothing, senior.accounts.house.setRole(member.me().id, reciter).refusalOrNull())
    }

    @Test
    fun an_owner_named_by_the_services_list_has_the_tag_and_the_page_after_the_next_start_with_no_sign_out() = flow {
        val person = Person("عبد الله", "عبد الله الأمين")
        val phone = house.signedIn(person)
        phone.accounts.account.setName(unique("عبد الله"))
        val member = phone.me()
        assertEquals(Role.Member, member.role)
        assertEquals(HouseState(), phone.shown().copy(open = emptySet()), "a member has no way in")

        // The owner writes this address first on the owners' list, as he did in the console. The app is closed.
        house.owners(top = person.email)

        // The next start: what was last known first, then the service's answer, with no sign-out and no sheet.
        phone.start()
        phone.accounts.refresh()
        val owner = phone.me()
        assertEquals(member.copy(role = Role.TopOwner), owner, "the same account, and the tag «مشرف عام»")
        assertTrue(owner.role.holdsARole, "the session says a role is held, so nothing is counted from here on")
        assertTrue(phone.shown().browses && phone.shown().finds, "and «إدارة البيت» is offered")
        assertEquals(1, phone.sheet.asked, "Google's sheet was shown once, at the first sign-in")
        assertEquals(0, phone.sheet.forgotten, "and nobody was signed out")
        assertEquals("TopOwner", assertIs<Pass.Held>(FirebaseSignIns({ phone.auth }, { true }).pass(false)).role)
        assertEquals(owner, phone.kept.account())

        // The record's first line is the service's own: nobody gave it, and it names this account.
        val line = assertNotNull(phone.shown().record).first()
        assertTrue(line.byService)
        assertNull(line.by)
        assertEquals(owner.face, line.of)
        assertEquals(Role.Member to Role.TopOwner, line.change.from to line.change.to)

        // The page's requests are granted, and an owner's account is not deleted from the app.
        assertTrue(assertNotNull(phone.accounts.house.everyone().valueOrNull()).any { it.face.id == owner.id })
        assertTrue(assertNotNull(phone.accounts.house.find(owner.number.digits).valueOrNull()).single().canBe.isEmpty())

        // The start after that, with no connection: an owner from the first moment, the record with him.
        house.failWith(Cause.Offline)
        phone.start()
        assertEquals(SessionState.SignedIn(owner), phone.accounts.session.state.value)
        assertEquals(line, phone.shown().record?.first())
        house.failWith(null)
    }

    @Test
    fun a_service_that_cannot_be_asked_is_said_with_its_cause_by_every_request_of_the_page() = flow {
        val member = house.signedIn(Person("سارة", "سارة الأمين"))
        val owner = house.signedIn(Person("فاطمة", "فاطمة الزهراء"), Role.Owner)
        val before = owner.shown()
        val number = member.me().number.digits
        val study = PartId("study")
        for (cause in house.causes) {
            house.failWith(cause)
            assertEquals(Answer.Failed(cause), owner.accounts.house.everyone(), "$cause")
            assertEquals(Answer.Failed(cause), owner.accounts.house.find(number), "$cause")
            assertEquals(Answer.Failed(cause), owner.accounts.house.find("سارة"), "$cause")
            assertEquals(Answer.Failed(cause), owner.accounts.house.setRole(member.me().id, Role.Reciter), "$cause")
            assertEquals(Answer.Failed(cause), owner.accounts.house.setPart(study, PartAccess.Closed), "$cause")
            // Asked quietly, at a return to the app: nothing is said and nothing is taken away.
            owner.accounts.refresh()
            assertEquals(before, owner.shown(), "$cause")
            assertIs<SessionState.SignedIn>(owner.accounts.session.state.value)
        }
        house.failWith(null)
        assertEquals("Member", assertNotNull(house.document("accounts/${member.me().id.value}")).text("role"))
        assertNotNull(owner.accounts.house.setRole(member.me().id, Role.Reciter).valueOrNull(), "mended, it is granted")
    }

    @Test
    fun an_account_deleted_elsewhere_signs_the_phone_out_at_the_pages_next_request() = flow {
        val person = Person("ليلى", "ليلى الأمين")
        val here = house.signedIn(person)
        val owner = house.signedIn(Person("فاطمة", "فاطمة الزهراء"), Role.Owner)
        house.give(here, Role.SeniorModerator)
        val there = house.newPhone(person)
        assertEquals(here.me().id, assertNotNull(there.accounts.session.signIn(GOOGLE).valueOrNull()).id)
        // An owner takes the role back, and the person deletes the account from the other phone.
        assertNotNull(owner.accounts.house.setRole(here.me().id, Role.Member).valueOrNull())
        there.accounts.refresh()
        assertEquals(Answer.Done(Unit), there.accounts.session.deleteAccount())

        // This phone still believes it is a «مشرف أول»'s. Its next request learns that the account is no more.
        assertEquals(HouseRefusal.NeedsAccount, here.accounts.house.find("12345678").refusalOrNull())
        assertIs<SessionState.SignedOut>(here.accounts.session.state.value)
        assertEquals(HouseState(), here.shown().copy(open = emptySet()))
        assertNull(here.kept.account())
        // The record keeps the lines, with nobody's face where the account was.
        owner.accounts.refresh()
        val lines = assertNotNull(owner.shown().record).take(2)
        assertEquals(listOf(Role.Member, Role.SeniorModerator), lines.map { it.change.to })
        assertTrue(lines.all { it.of == null && !it.byService }, "a deleted account is nobody, and no service's act")
    }

    private companion object {
        val GOOGLE = SignInProvider.Google
        const val PICTURE = 12
        const val FEW = 5
        const val MANY = 1_000_000_000L
    }
}
