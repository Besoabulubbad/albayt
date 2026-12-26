package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.PersonId
import app.albayt.core.live.RequestRefusal
import app.albayt.core.live.RequestState
import app.albayt.core.live.Role
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.RequestForm
import app.albayt.core.realtime.RequestsState
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.refusalOrNull
import app.albayt.core.realtime.valueOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The request to become a reciter on Firebase (docs/specs/realtime.md, "The Android side"), held to this module's
 * own rules over a service kept in memory, which answers by the shared rules as the function does: what is being
 * written stays on the phone until it is sent, the state shows what each answer carried, a line with no answer is
 * sent again under the same name, and a sign-in that is no more is lost cleanly. What the real functions do is
 * shown against the emulator suite (`EmulatorContractTest`, `EmulatorRequestFlowTest`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RequestsOnFirebaseTest {

    private val form = RequestForm("جزء عمّ", "أن أتلو", "في المسجد", "بعد الفجر", "Asia/Amman")

    /**
     * The sign-in one phone's library keeps, over the one [service]: the fake service holds one phone's sign-in, and
     * these tests have several phones in one house.
     */
    private class OwnSignIns(private val service: FakeService) : SignIns {
        override var kept: String? = null
            private set
        private var renewals = 0

        override suspend fun enter(idToken: String): Entered {
            val id = "id-of-$idToken"
            service.signIns += id
            kept = id
            return Entered.As(id)
        }

        override suspend fun pass(renew: Boolean): Pass {
            val id = kept
            if (id == null || (renew && id !in service.signIns)) return Pass.Ended
            if (renew) renewals += 1
            return Pass.Held("$id#$renewals", service.records[id]?.role)
        }

        override fun leave() {
            kept = null
        }
    }

    /** One phone of [service], whose sheet answers as the person named [word]. */
    private class Phone(
        private val scope: CoroutineScope,
        val service: FakeService,
        word: String,
        val kept: FakeKept = FakeKept(),
    ) {
        val sheet = FakeSheet(SheetAnswer.Chosen(word, null))
        private val signIns = OwnSignIns(service)

        fun start() = AccountsOnFirebase(sheet, signIns, service, kept, { true }, MutableStateFlow(true), scope)
    }

    private fun TestScope.phone(service: FakeService, word: String) =
        Phone(CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)), service, word)

    /** [word] signs in on a phone of their own; with [role], the service's record says they hold it. */
    private suspend fun TestScope.signedIn(
        service: FakeService,
        word: String,
        role: Role = Role.Member,
    ): Pair<Phone, AccountsOnFirebase> {
        val phone = phone(service, word)
        val accounts = phone.start()
        val made = assertNotNull(accounts.session.signIn(SignInProvider.Google).valueOrNull())
        if (role != Role.Member) {
            service.records.getValue(made.id.value).role = role.name
            accounts.refresh()
        }
        return phone to accounts
    }

    private fun JsonObject.word(field: String): String? = (get(field) as? JsonPrimitive)?.content

    private fun FakeService.steps(): List<String> = houseAsks.map { it.word("step") ?: it.word("ask").orEmpty() }

    @Test
    fun signed_out_nothing_is_offered_and_every_request_needs_an_account_without_asking_the_service() = runTest {
        val service = FakeService()
        val accounts = phone(service, "reem").start()
        assertEquals(RequestsState(), accounts.requests.state.value)
        assertEquals(NoService.requests.state.value, accounts.requests.state.value)
        val someone = PersonId("someone")
        val answers = listOf(
            accounts.requests.refresh(),
            accounts.requests.begin(),
            accounts.requests.write(form),
            accounts.requests.send(),
            accounts.requests.takeBack(),
            accounts.requests.say(someone, "سلام"),
            accounts.requests.accept(someone),
            accounts.requests.decline(someone),
            accounts.requests.openRoom(someone, true),
            accounts.requests.enterRoom(someone),
        )
        answers.forEach { assertEquals(RequestRefusal.NeedsAccount, it.refusalOrNull()) }
        assertTrue(service.houseAsks.isEmpty() && service.passes.isEmpty(), "nothing of Firebase is asked")
    }

    @Test
    fun signing_in_serves_the_requests_and_asks_for_them_quietly_and_signing_out_forgets_them() = runTest {
        val service = FakeService()
        val (_, accounts) = signedIn(service, "reem")
        assertEquals(RequestsState(served = true), accounts.requests.state.value)
        assertEquals(listOf("requests"), service.steps(), "asked for once the person is signed in")
        accounts.requests.begin()
        assertNotNull(accounts.requests.state.value.mine)
        accounts.session.signOut()
        assertEquals(RequestsState(), accounts.requests.state.value)
    }

    @Test
    fun what_is_written_stays_on_the_phone_until_it_is_sent_and_is_found_again_after_the_app_closes() = runTest {
        val service = FakeService()
        val (phone, accounts) = signedIn(service, "reem")
        val me = accounts.account.state.value.account!!.id
        assertEquals(RequestRefusal.NoRequest, accounts.requests.write(form).refusalOrNull(), "nothing is begun")
        assertEquals(RequestState.BeingWritten, accounts.requests.begin().valueOrNull()?.request?.state)
        service.houseAsks.clear()

        assertEquals(form, accounts.requests.write(form).valueOrNull()?.form)
        assertEquals(form, accounts.requests.state.value.mine?.form)
        assertEquals(me.value to form, phone.kept.draft)
        assertTrue(service.houseAsks.isEmpty(), "no word of it leaves the phone")
        assertNull(service.requests.getValue(me.value).form?.word("what"), "the service holds that one was begun")

        // The app is closed and opened: the request is found as it was left, once the service is asked.
        val again = phone.start()
        again.refresh()
        assertEquals(form, again.requests.state.value.mine?.form)
        assertEquals(RequestState.BeingWritten, again.requests.state.value.mine?.request?.state)

        // Sent: the words go with it, as the function names them, and the phone keeps them no longer.
        service.houseAsks.clear()
        assertEquals(RequestState.Sent, again.requests.send().valueOrNull()?.request?.state)
        val sent = assertIs<JsonObject>(service.houseAsks.single()["form"])
        assertEquals(
            listOf("جزء عمّ", "أن أتلو", "في المسجد", "بعد الفجر", "Asia/Amman"),
            listOf("what", "seeking", "before", "times", "zone").map { sent.word(it) },
        )
        assertNull(phone.kept.draft)
        assertEquals(form, again.requests.state.value.mine?.form)
        // What was sent is not rewritten: the rules' own word, asked on the phone.
        val rewritten = again.requests.write(form.copy(wouldRecite = "سورة الكهف"))
        assertEquals(RequestRefusal.AlreadySo, rewritten.refusalOrNull())
        assertNull(phone.kept.draft)
    }

    @Test
    fun words_a_full_phone_cannot_keep_say_so_and_another_person_on_the_phone_is_not_given_them() = runTest {
        val service = FakeService()
        val (phone, accounts) = signedIn(service, "reem")
        accounts.requests.begin()
        phone.kept.full = true
        assertEquals(Answer.Failed(Cause.Storage), accounts.requests.write(form))
        assertEquals(RequestForm(), accounts.requests.state.value.mine?.form, "nothing is shown as kept")
        phone.kept.full = false
        accounts.requests.write(form)

        // She signs out, and someone else signs in on the same phone and begins a request of their own.
        accounts.session.signOut()
        phone.sheet.answer = SheetAnswer.Chosen("salma", null)
        accounts.session.signIn(SignInProvider.Google)
        assertEquals(RequestForm(), accounts.requests.begin().valueOrNull()?.form)
        assertEquals(RequestForm(), accounts.requests.state.value.mine?.form)
    }

    @Test
    fun those_who_answer_are_given_the_requests_that_were_sent_and_each_answer_shows_the_request_as_it_now_is() =
        runTest {
            val service = FakeService()
            val (_, asker) = signedIn(service, "reem")
            val (_, owner) = signedIn(service, "fatima", Role.Owner)
            val (_, other) = signedIn(service, "omar")
            val me = asker.account.state.value.account!!.id
            asker.requests.begin()
            asker.requests.write(form)
            owner.requests.refresh()
            assertEquals(emptyList(), owner.requests.state.value.toAnswer, "one being written is its person's alone")
            asker.requests.send()
            assertEquals(Answer.Done(Unit), owner.requests.refresh())
            val asked = assertNotNull(owner.requests.state.value.toAnswer).single()
            assertEquals(form, asked.form)
            assertEquals(me, asked.person.id)
            assertEquals(FakeService.SINCE, asked.memberSince.epochDay)
            other.requests.refresh()
            assertNull(other.requests.state.value.toAnswer, "a member answers none")
            assertEquals(RequestRefusal.NotYours, other.requests.say(me, "سلام").refusalOrNull())

            // The conversation: each side's own answer shows its line; the other side reads it when it asks.
            val said = owner.requests.say(me, "  متى يناسبك؟ ").valueOrNull()
            assertEquals(listOf(false to "متى يناسبك؟"), said?.conversation?.map { it.byThePerson to it.text })
            assertEquals(said, owner.requests.state.value.toAnswer?.single())
            val before = asker.requests.state.value.mine?.request?.state
            assertEquals(RequestState.Sent, before, "nothing arrives by itself")
            asker.refresh()
            assertEquals(RequestState.InConversation, asker.requests.state.value.mine?.request?.state)
            asker.requests.say(me, "مساء الجمعة")
            assertEquals(
                listOf(false to "متى يناسبك؟", true to "مساء الجمعة"),
                asker.requests.state.value.mine?.conversation?.map { it.byThePerson to it.text },
            )
            assertEquals(Answer.Failed(Cause.Unexpected), asker.requests.say(me, "   "))

            // Declined with its sentence, trimmed; with nothing in it, no sentence is sent at all.
            service.houseAsks.clear()
            assertEquals("نلتقي بعد رمضان", owner.requests.decline(me, " نلتقي بعد رمضان ").valueOrNull()?.declinedWith)
            assertEquals("نلتقي بعد رمضان", service.houseAsks.single().word("text"))
            assertEquals(RequestRefusal.Over, owner.requests.accept(me).refusalOrNull())
            asker.refresh()
            assertEquals("نلتقي بعد رمضان", asker.requests.state.value.mine?.declinedWith)
            assertEquals(RequestRefusal.NotYet, asker.requests.begin().refusalOrNull())
        }

    @Test
    fun accepting_gives_the_role_which_arrives_with_the_account_and_taking_back_empties_the_phone() = runTest {
        val service = FakeService()
        val (phone, asker) = signedIn(service, "reem")
        val (_, senior) = signedIn(service, "yusuf", Role.SeniorModerator)
        val me = asker.account.state.value.account!!.id
        asker.requests.begin()
        asker.requests.send()
        assertEquals(RequestState.Accepted, senior.requests.accept(me).valueOrNull()?.request?.state)
        asker.refresh()
        assertEquals(Role.Reciter, assertIs<SessionState.SignedIn>(asker.session.state.value).account.role)
        assertEquals(RequestState.Accepted, asker.requests.state.value.mine?.request?.state)
        assertEquals(RequestRefusal.HoldsARole, asker.requests.begin().refusalOrNull())

        // An owner accepts: the record of changes on that phone has the line before the answer, with nothing asked.
        val (_, owner) = signedIn(service, "fatima", Role.Owner)
        val (_, third) = signedIn(service, "nour")
        val asking = third.account.state.value.account!!.id
        third.requests.begin()
        third.requests.send()
        owner.requests.refresh()
        assertEquals(RequestState.Accepted, owner.requests.accept(asking).valueOrNull()?.request?.state)
        val line = assertNotNull(owner.house.state.value.record).first().change
        assertEquals(listOf(asking, Role.Member, Role.Reciter), listOf(line.of, line.from, line.to))

        val (other, second) = signedIn(service, "omar")
        second.requests.begin()
        second.requests.write(form)
        assertEquals(Answer.Done(Unit), second.requests.takeBack())
        assertNull(second.requests.state.value.mine)
        assertNull(other.kept.draft, "what was being written goes with the request")
        assertEquals(RequestRefusal.NoRequest, second.requests.takeBack().refusalOrNull())
        assertNull(phone.kept.draft)
    }

    @Test
    fun a_line_with_no_answer_is_sent_again_under_the_same_name_and_the_service_keeps_it_once() = runTest {
        val service = FakeService()
        val (_, asker) = signedIn(service, "reem")
        val me = asker.account.state.value.account!!.id
        asker.requests.begin()
        asker.requests.send()
        service.houseAsks.clear()
        // The service wrote the line, and its answer was lost on the way.
        service.answersLost = 1
        assertEquals(Answer.Failed(Cause.Lost), asker.requests.say(me, "مساء الجمعة"))
        val again = asker.requests.say(me, "مساء الجمعة").valueOrNull()
        assertEquals(listOf("مساء الجمعة"), again?.conversation?.map { it.text }, "one line, not two")
        val names = service.houseAsks.map { it.word("id") }
        assertEquals(names[0], names[1])
        assertTrue(Regex("[0-9a-f]{32}").matches(names[0].orEmpty()), "a name of the phone's own making")
        // The same words said again are another line, under another name.
        asker.requests.say(me, "مساء الجمعة")
        assertNotEquals(names[0], service.houseAsks.last().word("id"))
        assertEquals(2, asker.requests.state.value.mine?.conversation?.size)
    }

    @Test
    fun a_service_that_cannot_be_asked_says_its_cause_and_an_answer_that_cannot_be_read_is_a_fault_of_the_app() =
        runTest {
            val service = FakeService()
            val (_, asker) = signedIn(service, "reem")
            val me = asker.account.state.value.account!!.id
            for (cause in Cause.entries) {
                service.houseFailing = Asked.Failed(cause)
                val failed = Answer.Failed(cause)
                assertEquals(failed, asker.requests.refresh(), "$cause")
                assertEquals(failed, asker.requests.begin(), "$cause")
                assertEquals(failed, asker.requests.send(), "$cause")
                assertEquals(failed, asker.requests.takeBack(), "$cause")
                assertEquals(failed, asker.requests.say(me, "سلام"), "$cause")
                assertEquals(failed, asker.requests.accept(me), "$cause")
                assertEquals(failed, asker.requests.decline(me), "$cause")
            }
            assertEquals(RequestsState(served = true), asker.requests.state.value, "a failure changes nothing")
            // A word of the rules this version does not know, and an answer with no request in it.
            service.houseFailing = Asked.Refused("NoSuchReason")
            assertEquals(Answer.Failed(Cause.Unexpected), asker.requests.begin())
            service.houseFailing = Asked.Done(buildJsonObject { put("state", "Sent") })
            assertEquals(Answer.Failed(Cause.Unexpected), asker.requests.begin())
            assertIs<SessionState.SignedIn>(asker.session.state.value, "a failure signs nobody out")
        }

    @Test
    fun a_sign_in_that_is_no_more_is_lost_cleanly_by_the_request_that_learns_it() = runTest {
        val service = FakeService()
        val (phone, asker) = signedIn(service, "reem")
        val me = asker.account.state.value.account!!.id
        asker.requests.begin()
        asker.requests.write(form)
        // The account was deleted from another phone.
        service.records -= me.value
        service.signIns -= me.value
        assertEquals(RequestRefusal.NeedsAccount, asker.requests.send().refusalOrNull())
        assertIs<SessionState.SignedOut>(asker.session.state.value)
        assertEquals(RequestsState(), asker.requests.state.value)
        assertNull(phone.kept.account())

        // A pass the function does not take is renewed once, and the request asked again.
        val (_, second) = signedIn(service, "omar")
        service.freshFrom = 1
        service.houseAsks.clear()
        assertEquals(RequestState.BeingWritten, second.requests.begin().valueOrNull()?.request?.state)
        assertEquals(listOf("Start", "Start"), service.steps())
    }

    @Test
    fun deleting_the_account_takes_what_was_being_written_on_this_phone_with_it() = runTest {
        val service = FakeService()
        val (phone, asker) = signedIn(service, "reem")
        asker.requests.begin()
        asker.requests.write(form)
        assertNotNull(phone.kept.draft)
        assertEquals(Answer.Done(Unit), asker.session.deleteAccount())
        assertNull(phone.kept.draft)
        assertEquals(RequestsState(), asker.requests.state.value)
    }
}
