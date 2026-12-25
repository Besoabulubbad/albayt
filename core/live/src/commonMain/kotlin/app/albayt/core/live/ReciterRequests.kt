package app.albayt.core.live

/** "Its states: being written, sent, in conversation, accepted, declined, taken back" (ADR 0054). */
enum class RequestState {
    BeingWritten,
    Sent,
    InConversation,
    Accepted,
    Declined,
    TakenBack,
    ;

    /** Sent and not answered: it can be written in, answered, and heard. */
    val open: Boolean get() = this == Sent || this == InConversation

    /** Answered or taken back. */
    val over: Boolean get() = this == Accepted || this == Declined || this == TakenBack
}

/**
 * A person's request to become a reciter, as the rules need it: whose it is, where it stands, since when, and
 * whether its private room is open. Its texts, and how long they are kept, are the service's.
 */
data class ReciterRequest(
    val person: PersonId,
    val state: RequestState,
    /** When it came to this state. */
    val since: Moment,
    val roomOpen: Boolean = false,
)

sealed interface RequestAsk {
    /** Begin writing a request. */
    data object Start : RequestAsk

    /** Send what was written. */
    data object Send : RequestAsk

    /** Read the request and its conversation. */
    data object Read : RequestAsk

    /** Write in its conversation. */
    data object Write : RequestAsk

    /** Open the private room the person is heard in. */
    data object OpenRoom : RequestAsk
    data object CloseRoom : RequestAsk
    data object EnterRoom : RequestAsk
    data object Accept : RequestAsk
    data object Decline : RequestAsk

    /** "The person ... can take it back at any moment." */
    data object TakeBack : RequestAsk
}

enum class RequestRefusal {
    NeedsAccount,

    /** Only a member asks: a person who holds a role already has one choice, and it is taken. */
    HoldsARole,

    /** "Only the person and those who may answer can read any of it; the rules refuse everyone else." */
    NotYours,

    /** Only those who may give the reciter's role answer it and open its room. */
    OnlyThoseWhoAnswer,

    /** Only the person writes, sends and takes back their own request. */
    OnlyThePerson,

    /** "One request at a time." */
    OneAtATime,

    /** "Asking again is possible after a week." */
    NotYet,

    /** There is no request. */
    NoRequest,

    /** It was not sent yet: nobody but the person reads it, and it has no conversation. */
    NotSent,

    /** It was answered or taken back. */
    Over,

    /** Its room is not open. */
    RoomClosed,

    /** The rule that gives any role refused to give this one. */
    RoleNotGiven,

    AlreadySo,
}

enum class RequestAudience { ThePerson, ThoseWhoAnswer }

/** What is told. A new message is told as "there is one", and nothing of it (ADR 0054). */
enum class RequestNotice { Sent, NewMessage, RoomOpened, RoomClosed, Accepted, Declined, TakenBack }

data class RequestTell(val to: RequestAudience, val what: RequestNotice)

sealed interface RequestOutcome {
    /** [role] is the line for the record of changes when the request was accepted. */
    data class Done(
        val request: ReciterRequest,
        val tell: List<RequestTell> = emptyList(),
        val role: RoleChange? = null,
    ) : RequestOutcome

    data class Refused(val why: RequestRefusal, val role: RoleRefusal? = null) : RequestOutcome
}

/**
 * The rules of a request to become a reciter (ADR 0054): [by] asks [ask] of the request of [person], whose current
 * or last request is [request] (null when they never made one, or it was deleted).
 *
 * Only the person and those who may give the reciter's role (an owner or a «مشرف أول») may read or answer; either
 * side may write while it is open; accepting gives the role through [changeRole], the rule that gives any role.
 */
fun decideRequest(
    request: ReciterRequest?,
    person: Holder,
    by: Holder,
    ask: RequestAsk,
    at: Moment,
    numbers: LiveNumbers = LiveNumbers(),
): RequestOutcome {
    val theirs = by.id == person.id
    val answers = !theirs && by.role.givesTheRecitersRole
    return when {
        !by.role.signedIn -> refused(RequestRefusal.NeedsAccount)
        !theirs && !answers -> refused(RequestRefusal.NotYours)
        ask == RequestAsk.Start -> start(request, person, theirs, at, numbers)
        request == null || request.state == RequestState.TakenBack -> refused(RequestRefusal.NoRequest)
        theirs -> request.askedByThePerson(ask, at)
        else -> request.askedByOneWhoAnswers(person, by, ask, at)
    }
}

private fun refused(why: RequestRefusal): RequestOutcome = RequestOutcome.Refused(why)

private fun ReciterRequest.now(state: RequestState, at: Moment, vararg tell: RequestTell): RequestOutcome =
    RequestOutcome.Done(copy(state = state, since = at, roomOpen = roomOpen && state.open), tell.toList())

private fun toThePerson(what: RequestNotice) = RequestTell(RequestAudience.ThePerson, what)

private fun toThoseWhoAnswer(what: RequestNotice) = RequestTell(RequestAudience.ThoseWhoAnswer, what)

private fun start(request: ReciterRequest?, person: Holder, theirs: Boolean, at: Moment, numbers: LiveNumbers) = when {
    !theirs -> refused(RequestRefusal.OnlyThePerson)
    person.role != Role.Member -> refused(RequestRefusal.HoldsARole)
    request != null && !request.state.over -> refused(RequestRefusal.OneAtATime)
    request?.state == RequestState.Declined && at < request.since + numbers.askToReciteAgainAfter ->
        refused(RequestRefusal.NotYet)
    else -> RequestOutcome.Done(ReciterRequest(person.id, RequestState.BeingWritten, at))
}

/** Why a request that is not open refuses what needs an open one. */
private fun ReciterRequest.notOpen(): RequestRefusal =
    if (state == RequestState.BeingWritten) RequestRefusal.NotSent else RequestRefusal.Over

private fun ReciterRequest.askedByThePerson(ask: RequestAsk, at: Moment): RequestOutcome = when (ask) {
    RequestAsk.Start -> refused(RequestRefusal.OneAtATime)
    RequestAsk.Send -> send(at)
    RequestAsk.Read -> RequestOutcome.Done(this)
    RequestAsk.Write -> when {
        state.open -> now(RequestState.InConversation, at, toThoseWhoAnswer(RequestNotice.NewMessage))
        else -> refused(notOpen())
    }
    RequestAsk.EnterRoom -> if (roomOpen) RequestOutcome.Done(this) else refused(RequestRefusal.RoomClosed)
    RequestAsk.TakeBack -> takeBack(at)
    RequestAsk.OpenRoom, RequestAsk.CloseRoom, RequestAsk.Accept, RequestAsk.Decline ->
        refused(RequestRefusal.OnlyThoseWhoAnswer)
}

private fun ReciterRequest.send(at: Moment): RequestOutcome = when {
    state == RequestState.BeingWritten -> now(RequestState.Sent, at, toThoseWhoAnswer(RequestNotice.Sent))
    state.open -> refused(RequestRefusal.AlreadySo)
    else -> refused(RequestRefusal.Over)
}

/** "Taking a request back deletes [it] at once." One that was never sent leaves without a word to anyone. */
private fun ReciterRequest.takeBack(at: Moment): RequestOutcome = when {
    state.over -> refused(RequestRefusal.Over)
    state == RequestState.BeingWritten -> now(RequestState.TakenBack, at)
    else -> now(RequestState.TakenBack, at, toThoseWhoAnswer(RequestNotice.TakenBack))
}

private fun ReciterRequest.askedByOneWhoAnswers(
    person: Holder,
    by: Holder,
    ask: RequestAsk,
    at: Moment,
): RequestOutcome = when {
    ask == RequestAsk.Start || ask == RequestAsk.Send || ask == RequestAsk.TakeBack ->
        refused(RequestRefusal.OnlyThePerson)
    // A request that is still being written is the person's alone.
    state == RequestState.BeingWritten -> refused(RequestRefusal.NotSent)
    ask == RequestAsk.Read -> RequestOutcome.Done(this)
    !state.open -> refused(RequestRefusal.Over)
    ask == RequestAsk.Write -> now(RequestState.InConversation, at, toThePerson(RequestNotice.NewMessage))
    ask == RequestAsk.Accept -> accept(person, by, at)
    ask == RequestAsk.Decline -> now(RequestState.Declined, at, toThePerson(RequestNotice.Declined))
    else -> room(ask)
}

private fun ReciterRequest.room(ask: RequestAsk): RequestOutcome = when {
    ask == RequestAsk.EnterRoom -> if (roomOpen) RequestOutcome.Done(this) else refused(RequestRefusal.RoomClosed)
    roomOpen == (ask == RequestAsk.OpenRoom) -> refused(RequestRefusal.AlreadySo)
    roomOpen -> RequestOutcome.Done(copy(roomOpen = false), listOf(toThePerson(RequestNotice.RoomClosed)))
    else -> RequestOutcome.Done(copy(roomOpen = true), listOf(toThePerson(RequestNotice.RoomOpened)))
}

/** "Accepting gives the role through the same function that gives any role, so it is written in the record." */
private fun ReciterRequest.accept(person: Holder, by: Holder, at: Moment): RequestOutcome =
    when (val given = changeRole(by, person, Role.Reciter, at)) {
        is RoleOutcome.Refused -> RequestOutcome.Refused(RequestRefusal.RoleNotGiven, given.why)
        is RoleOutcome.Given -> RequestOutcome.Done(
            copy(state = RequestState.Accepted, since = at, roomOpen = false),
            listOf(toThePerson(RequestNotice.Accepted)),
            given.change,
        )
    }
