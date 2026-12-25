package app.albayt.core.live

import app.albayt.core.live.RequestState.Accepted
import app.albayt.core.live.RequestState.BeingWritten
import app.albayt.core.live.RequestState.Declined
import app.albayt.core.live.RequestState.InConversation
import app.albayt.core.live.RequestState.Sent
import app.albayt.core.live.RequestState.TakenBack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

/** The request to become a reciter, with its conversation and its room (ADR 0054). */
class ReciterRequestsTest {

    private val person = Holder(PersonId("person"), Role.Member)
    private val owner = Holder(PersonId("owner"), Role.Owner)
    private val senior = Holder(PersonId("senior"), Role.SeniorModerator)

    private fun request(state: RequestState, roomOpen: Boolean = false) = ReciterRequest(
        person.id,
        state,
        START,
        roomOpen,
    )

    private fun ask(request: ReciterRequest?, by: Holder, ask: RequestAsk, of: Holder = person) =
        decideRequest(request, of, by, ask, START + 1.seconds)

    private fun RequestOutcome.refusal(): RequestRefusal? = (this as? RequestOutcome.Refused)?.why

    private fun RequestOutcome.state(): RequestState? = (this as? RequestOutcome.Done)?.request?.state

    private val allAsks = listOf(
        RequestAsk.Start, RequestAsk.Send, RequestAsk.Read, RequestAsk.Write, RequestAsk.OpenRoom,
        RequestAsk.CloseRoom, RequestAsk.EnterRoom, RequestAsk.Accept, RequestAsk.Decline, RequestAsk.TakeBack,
    )

    @Test
    fun `only the person and those who may give the reciter's role read or answer and everyone else is refused`() {
        val states = listOf<ReciterRequest?>(null) +
            RequestState.entries.flatMap { listOf(request(it), request(it, roomOpen = true)) }
        val all = Role.entries.flatMap { role -> states.flatMap { state -> allAsks.map { Triple(role, state, it) } } }
        for ((role, state, ask) in all) {
            val refusal = ask(state, Holder(PersonId("another"), role), ask).refusal()
            when {
                role == Role.Visitor -> assertEquals(RequestRefusal.NeedsAccount, refusal, "$role $ask $state")
                !role.givesTheRecitersRole -> assertEquals(RequestRefusal.NotYours, refusal, "$role $ask $state")
                else -> assertTrue(refusal != RequestRefusal.NotYours)
            }
        }
    }

    private val answering = setOf(RequestAsk.OpenRoom, RequestAsk.CloseRoom, RequestAsk.Accept, RequestAsk.Decline)

    /** What the person's own request answers in each state: a refusal, or the state it comes to. */
    private fun byThePerson(state: RequestState, ask: RequestAsk): Pair<RequestRefusal?, RequestState?> = when {
        ask == RequestAsk.Start -> startingAgain(state)
        state == TakenBack -> no(RequestRefusal.NoRequest)
        ask in answering -> no(RequestRefusal.OnlyThoseWhoAnswer)
        ask == RequestAsk.Read -> null to state
        ask == RequestAsk.EnterRoom -> no(RequestRefusal.RoomClosed)
        state == BeingWritten -> if (ask == RequestAsk.Send) null to Sent else writtenOnly(ask)
        state == Sent || state == InConversation -> when (ask) {
            RequestAsk.Send -> no(RequestRefusal.AlreadySo)
            RequestAsk.Write -> null to InConversation
            else -> null to TakenBack
        }
        else -> no(RequestRefusal.Over)
    }

    /** A week has not passed since a decline, so asking again is refused here. */
    private fun startingAgain(state: RequestState): Pair<RequestRefusal?, RequestState?> = when (state) {
        Accepted, TakenBack -> null to BeingWritten
        Declined -> no(RequestRefusal.NotYet)
        BeingWritten, Sent, InConversation -> no(RequestRefusal.OneAtATime)
    }

    /** A request that is being written has no conversation yet, and can be taken back. */
    private fun writtenOnly(ask: RequestAsk): Pair<RequestRefusal?, RequestState?> =
        if (ask == RequestAsk.Write) no(RequestRefusal.NotSent) else null to TakenBack

    /** What one who may answer is answered in each state. */
    private fun byOneWhoAnswers(state: RequestState, ask: RequestAsk): Pair<RequestRefusal?, RequestState?> = when {
        ask == RequestAsk.Start -> no(RequestRefusal.OnlyThePerson)
        state == TakenBack -> no(RequestRefusal.NoRequest)
        ask == RequestAsk.Send || ask == RequestAsk.TakeBack -> no(RequestRefusal.OnlyThePerson)
        // A request that is still being written is the person's alone.
        state == BeingWritten -> no(RequestRefusal.NotSent)
        ask == RequestAsk.Read -> null to state
        state == Accepted || state == Declined -> no(RequestRefusal.Over)
        else -> whileOpen(state, ask)
    }

    private fun whileOpen(state: RequestState, ask: RequestAsk): Pair<RequestRefusal?, RequestState?> = when (ask) {
        RequestAsk.Write -> null to InConversation
        RequestAsk.OpenRoom -> null to state
        RequestAsk.CloseRoom -> no(RequestRefusal.AlreadySo)
        RequestAsk.EnterRoom -> no(RequestRefusal.RoomClosed)
        RequestAsk.Accept -> null to Accepted
        else -> null to Declined
    }

    private fun no(why: RequestRefusal): Pair<RequestRefusal?, RequestState?> = why to null

    @Test
    fun `every request in every state by the person and by one who answers`() {
        val all = RequestState.entries.flatMap { state -> allAsks.map { state to it } }
        assertEquals(RequestState.entries.size * allAsks.size, all.size)
        for ((state, ask) in all) {
            val own = ask(request(state), person, ask)
            assertEquals(byThePerson(state, ask), own.refusal() to own.state(), "the person, $ask, $state")
            for (by in listOf(owner, senior)) {
                val answered = ask(request(state), by, ask)
                val expected = byOneWhoAnswers(state, ask)
                assertEquals(expected, answered.refusal() to answered.state(), "${by.role}, $ask, $state")
            }
        }
    }

    @Test
    fun `a member writes sends talks is heard and is accepted through the rule that gives any role`() {
        val written = ask(null, person, RequestAsk.Start)
        assertEquals(BeingWritten, written.state())
        val sent = ask(request(BeingWritten), person, RequestAsk.Send)
        assertEquals(
            listOf(RequestTell(RequestAudience.ThoseWhoAnswer, RequestNotice.Sent)),
            (sent as RequestOutcome.Done).tell,
        )
        // Either side writes while it is open, and the other is told only that there is a message.
        val answered = ask(sent.request, senior, RequestAsk.Write) as RequestOutcome.Done
        assertEquals(listOf(RequestTell(RequestAudience.ThePerson, RequestNotice.NewMessage)), answered.tell)
        val replied = ask(answered.request, person, RequestAsk.Write) as RequestOutcome.Done
        assertEquals(listOf(RequestTell(RequestAudience.ThoseWhoAnswer, RequestNotice.NewMessage)), replied.tell)
        // The room is opened by those who answer; the person and they enter it, and nobody else.
        val room = ask(replied.request, owner, RequestAsk.OpenRoom) as RequestOutcome.Done
        assertTrue(room.request.roomOpen)
        for (by in listOf(
            person,
            owner,
            senior,
        )) assertIs<RequestOutcome.Done>(ask(room.request, by, RequestAsk.EnterRoom))
        for (role in listOf(Role.Member, Role.Reciter, Role.Moderator)) {
            assertEquals(
                RequestRefusal.NotYours,
                ask(room.request, Holder(PersonId("x"), role), RequestAsk.EnterRoom).refusal(),
            )
        }
        assertEquals(RequestRefusal.AlreadySo, ask(room.request, senior, RequestAsk.OpenRoom).refusal())
        val accepted = ask(room.request, senior, RequestAsk.Accept) as RequestOutcome.Done
        assertEquals(Accepted, accepted.request.state)
        assertTrue(!accepted.request.roomOpen)
        assertEquals(RoleChange(senior.id, person.id, Role.Member, Role.Reciter, START + 1.seconds), accepted.role)
        assertEquals(listOf(RequestTell(RequestAudience.ThePerson, RequestNotice.Accepted)), accepted.tell)
    }

    @Test
    fun `only a member asks and one request at a time`() {
        for (role in Role.entries) {
            val outcome = ask(null, Holder(person.id, role), RequestAsk.Start, of = Holder(person.id, role))
            when (role) {
                Role.Member -> assertEquals(BeingWritten, outcome.state())
                Role.Visitor -> assertEquals(RequestRefusal.NeedsAccount, outcome.refusal())
                else -> assertEquals(RequestRefusal.HoldsARole, outcome.refusal())
            }
        }
        for (state in listOf(BeingWritten, Sent, InConversation)) {
            assertEquals(RequestRefusal.OneAtATime, ask(request(state), person, RequestAsk.Start).refusal())
        }
    }

    @Test
    fun `asking again is possible a week after a decline and at once after taking back`() {
        val declined = ask(request(InConversation, roomOpen = true), owner, RequestAsk.Decline) as RequestOutcome.Done
        assertEquals(listOf(RequestTell(RequestAudience.ThePerson, RequestNotice.Declined)), declined.tell)
        assertTrue(!declined.request.roomOpen)
        val since = declined.request.since
        assertEquals(
            RequestRefusal.NotYet,
            decideRequest(declined.request, person, person, RequestAsk.Start, since + 7.days - 1.seconds).refusal(),
        )
        assertEquals(
            BeingWritten,
            decideRequest(declined.request, person, person, RequestAsk.Start, since + 7.days).state(),
        )
        // Taking back ends it at once: nothing is left to read, and a new one can be written.
        val takenBack = ask(
            request(InConversation, roomOpen = true),
            person,
            RequestAsk.TakeBack,
        ) as RequestOutcome.Done
        assertEquals(listOf(RequestTell(RequestAudience.ThoseWhoAnswer, RequestNotice.TakenBack)), takenBack.tell)
        assertTrue(!takenBack.request.roomOpen)
        for (by in listOf(
            person,
            owner,
        )) assertEquals(RequestRefusal.NoRequest, ask(takenBack.request, by, RequestAsk.Read).refusal())
        assertEquals(BeingWritten, ask(takenBack.request, person, RequestAsk.Start).state())
        // A request never sent is taken back without telling anyone.
        assertTrue((ask(request(BeingWritten), person, RequestAsk.TakeBack) as RequestOutcome.Done).tell.isEmpty())
    }

    @Test
    fun `nobody answers their own request and a role the rule refuses is not given`() {
        // A «مشرف أول» is not a member, so has no request; had one stayed, it is still not theirs to answer.
        val own = decideRequest(ReciterRequest(senior.id, Sent, START), senior, senior, RequestAsk.Accept, START)
        assertEquals(RequestRefusal.OnlyThoseWhoAnswer, own.refusal())
        // The person became an owner meanwhile: the rule that gives any role refuses, and says why.
        val outcome = ask(request(Sent), senior, RequestAsk.Accept, of = Holder(person.id, Role.Owner))
        assertEquals(RequestOutcome.Refused(RequestRefusal.RoleNotGiven, RoleRefusal.OnlyTheTopOwner), outcome)
    }

    @Test
    fun `an open room is entered and closed and closes with the request`() {
        val open = request(Sent, roomOpen = true)
        assertIs<RequestOutcome.Done>(ask(open, person, RequestAsk.EnterRoom))
        assertEquals(RequestRefusal.OnlyThoseWhoAnswer, ask(open, person, RequestAsk.CloseRoom).refusal())
        val closed = ask(open, owner, RequestAsk.CloseRoom) as RequestOutcome.Done
        assertTrue(!closed.request.roomOpen)
        assertEquals(listOf(RequestTell(RequestAudience.ThePerson, RequestNotice.RoomClosed)), closed.tell)
        assertEquals(RequestRefusal.RoomClosed, ask(closed.request, owner, RequestAsk.EnterRoom).refusal())
    }
}
