package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.AccountNumber
import app.albayt.core.live.DeviceId
import app.albayt.core.live.LiveId
import app.albayt.core.live.LocalDay
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId
import app.albayt.core.live.Refusal
import app.albayt.core.live.RequestRefusal
import app.albayt.core.live.Role
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.PassRefusal
import app.albayt.core.realtime.PassState
import app.albayt.core.realtime.VoicePass
import app.albayt.core.realtime.VoiceRoom
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The pass into a room's sound on Firebase, held to this module's own rules over a function that answers as a test
 * says: what is asked, what each answer is shown as, and that nothing stays of a pass its phone has no use for.
 * What the real function answers is shown against the emulator suite (`EmulatorContractTest`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class VoiceDoorOnFirebaseTest {

    private var person: Account? = account("reem")
    private var answer: suspend (JsonObject) -> Asked = { Asked.Done(given("a-pass")) }
    private val asked = ArrayList<JsonObject>()
    private var ended = 0

    private val door = VoiceDoorOnFirebase(
        me = { person },
        ask = { what ->
            asked += what
            answer(what)
        },
        ended = { ended += 1 },
        phone = DeviceId("this-phone"),
    ).apply { follow(person) }

    private fun account(id: String) =
        Account(PersonId(id), AccountNumber("12345678"), "ريم", null, Role.Member, LocalDay(1))

    private fun given(word: String?, until: Long? = UNTIL) = buildJsonObject {
        if (word != null) put("pass", word)
        put("room", "a-name-of-the-voice-servers")
        if (until != null) put("until", until)
    }

    private val live = VoiceRoom.OfLive(LiveId("live"))
    private val request = VoiceRoom.OfRequest(PersonId("nour"))

    @Test
    fun a_pass_is_asked_for_its_room_and_shown_until_it_is_handed_back() = runTest {
        val pass = VoicePass(live, "a-pass", Moment(UNTIL))
        assertEquals(PassState.None, door.state.value)
        assertEquals(Answer.Done(pass), door.ask(live))
        assertEquals(PassState.Given(pass), door.state.value)
        door.handBack()
        assertEquals(PassState.None, door.state.value)
        door.ask(request)
        assertEquals(PassState.Given(VoicePass(request, "a-pass", Moment(UNTIL))), door.state.value)
        // Exactly what the function is asked, and nothing of whose it is: the sign-in says that.
        assertEquals(
            listOf(
                buildJsonObject {
                    put("ask", "live")
                    put("live", "live")
                    put("phone", "this-phone")
                },
                buildJsonObject {
                    put("ask", "request")
                    put("person", "nour")
                },
            ),
            asked,
        )
    }

    @Test
    fun a_refusal_is_the_rules_own_word_for_its_kind_of_room() = runTest {
        for (why in Refusal.entries) {
            answer = { Asked.Refused(why.name) }
            assertEquals(Answer.Refused(PassRefusal.OfLive(why)), door.ask(live))
            assertEquals(PassState.Refused(live, PassRefusal.OfLive(why)), door.state.value)
        }
        for (why in RequestRefusal.entries) {
            answer = { Asked.Refused(why.name) }
            assertEquals(Answer.Refused(PassRefusal.OfRequest(why)), door.ask(request))
            assertEquals(PassState.Refused(request, PassRefusal.OfRequest(why)), door.state.value)
        }
        // A word the rules do not have, or have for the other kind of room, is a fault of the app and no reason.
        for ((room, word) in listOf(live to "RoomClosed", request to "NotBegun", live to "no-such-word")) {
            answer = { Asked.Refused(word) }
            assertEquals(Answer.Failed(Cause.Unexpected), door.ask(room), word)
            assertEquals(PassState.Failed(room, Cause.Unexpected), door.state.value)
        }
    }

    @Test
    fun a_failure_keeps_its_cause_and_an_answer_that_is_no_pass_is_none() = runTest {
        for (cause in Cause.entries) {
            answer = { Asked.Failed(cause) }
            assertEquals(Answer.Failed(cause), door.ask(live))
            assertEquals(PassState.Failed(live, cause), door.state.value)
        }
        for (broken in listOf(given(null), given(""), given("a-pass", until = null))) {
            answer = { Asked.Done(broken) }
            assertEquals(Answer.Failed(Cause.Unexpected), door.ask(live), broken.toString())
        }
    }

    @Test
    fun a_phone_nobody_is_signed_in_on_asks_nobody_and_a_sign_in_that_is_no_more_is_said() = runTest {
        person = null
        door.follow(null)
        assertEquals(Answer.Refused(PassRefusal.OfLive(Refusal.NeedsAccount)), door.ask(live))
        assertEquals(Answer.Refused(PassRefusal.OfRequest(RequestRefusal.NeedsAccount)), door.ask(request))
        assertTrue(asked.isEmpty())
        assertEquals(0, ended)
        person = account("reem")
        door.follow(person)
        answer = { Asked.Unknown(noAccount = true) }
        assertEquals(Answer.Refused(PassRefusal.OfLive(Refusal.NeedsAccount)), door.ask(live))
        assertEquals(1, ended)
    }

    @Test
    fun an_answer_that_comes_after_the_room_was_left_or_another_was_asked_for_shows_nothing() = runTest {
        val slow = CompletableDeferred<Asked>()
        answer = { slow.await() }
        val first = async { door.ask(live) }
        runCurrent()
        assertEquals(PassState.Asking(live), door.state.value)
        door.handBack()
        slow.complete(Asked.Done(given("late")))
        first.await()
        assertEquals(PassState.None, door.state.value)

        val slower = CompletableDeferred<Asked>()
        answer = { slower.await() }
        val second = async { door.ask(live) }
        runCurrent()
        answer = { Asked.Done(given("of-the-request")) }
        door.ask(request)
        slower.complete(Asked.Done(given("late")))
        second.await()
        assertEquals(PassState.Given(VoicePass(request, "of-the-request", Moment(UNTIL))), door.state.value)
    }

    @Test
    fun a_pass_goes_with_its_person_and_with_the_rules_leave_for_its_room() = runTest {
        door.ask(request)
        // The same person as the service gives them again: the pass stays.
        door.follow(account("reem").copy(role = Role.Reciter))
        door.takenBack { true }
        assertTrue(door.state.value is PassState.Given)
        door.takenBack { room -> room != request }
        assertEquals(PassState.None, door.state.value)
        door.ask(live)
        person = account("another")
        door.follow(person)
        assertEquals(PassState.None, door.state.value)
        // The word is never in what is printed.
        answer = { Asked.Done(given("the-very-word")) }
        door.ask(live)
        assertFalse("the-very-word" in door.state.value.toString())
    }

    private companion object {
        const val UNTIL = 1_800_000_000_000
    }
}
