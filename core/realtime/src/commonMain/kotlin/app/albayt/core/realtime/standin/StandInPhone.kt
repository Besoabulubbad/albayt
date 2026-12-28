package app.albayt.core.realtime.standin

import app.albayt.core.common.Cause
import app.albayt.core.live.AccountRefusal
import app.albayt.core.live.Ask
import app.albayt.core.live.Asker
import app.albayt.core.live.DeviceId
import app.albayt.core.live.Event
import app.albayt.core.live.LiveId
import app.albayt.core.live.Notice
import app.albayt.core.live.Outcome
import app.albayt.core.live.PersonId
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.Refusal
import app.albayt.core.live.Role
import app.albayt.core.live.StateAsk
import app.albayt.core.live.Way
import app.albayt.core.live.deleteRefusal
import app.albayt.core.live.names
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.House
import app.albayt.core.realtime.HouseState
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.Lives
import app.albayt.core.realtime.Notices
import app.albayt.core.realtime.NoticesState
import app.albayt.core.realtime.OwnAccount
import app.albayt.core.realtime.OwnAccountState
import app.albayt.core.realtime.PassState
import app.albayt.core.realtime.Realtime
import app.albayt.core.realtime.RecitingRequests
import app.albayt.core.realtime.RequestsState
import app.albayt.core.realtime.Schedule
import app.albayt.core.realtime.ScheduleState
import app.albayt.core.realtime.SeenLive
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionRefusal
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.VoiceDoor
import app.albayt.core.realtime.valueOrNull
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

/**
 * One phone in the stand-in's house: the whole seam, as that phone has it. It is signed out until someone signs
 * in on it, and what a provider would say of that person is told to it beforehand ([holds]).
 */
class StandInPhone internal constructor(
    private val service: StandInHouse,
    val device: DeviceId,
    private val offered: Set<SignInProvider>,
) : Realtime {

    private val held = HashMap<SignInProvider, Identity>()
    private var signingIn: SignInProvider? = null
    private var joining: LiveId? = null
    private var way: Way? = null
    private var gaveUp = false
    private var lastSeen: SeenLive? = null

    /** Whom a notice named to this phone in the live it follows. */
    private var named: Set<PersonId> = emptySet()
    private var lastSchedule: ScheduleState.Known? = null

    /** The live this phone follows. */
    internal var following: LiveId? = null
        private set

    /** The phone has no connection. */
    internal var cut = false
        private set

    private val sessionState = MutableStateFlow<SessionState>(SessionState.SignedOut(offered))
    private val accountState = MutableStateFlow(OwnAccountState(account = null))
    private val houseState = MutableStateFlow(HouseState())
    private val scheduleState = MutableStateFlow<ScheduleState>(ScheduleState.Loading)
    private val requestsState = MutableStateFlow(RequestsState())
    private val liveState = MutableStateFlow<LiveLink>(LiveLink.Out)
    private val passState = MutableStateFlow<PassState>(PassState.None)
    private val noticesState = MutableStateFlow<NoticesState>(NoticesState.NotHere)

    /** The person's choice on this phone: told of their account's news, until they turn it off. */
    private var wantsNotices = true

    /**
     * Whether the phone lets the app notify: Android's leave, which a test gives or takes as a person would in the
     * phone's own settings. The seam learns of it when it is told to look ([Notices.leaveAnswered]).
     */
    var allowsNotices = true
    private val toldHere =
        MutableSharedFlow<Notice>(extraBufferCapacity = TOLD_KEPT, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /**
     * Whoever signs in on this phone with [with] is the person [identity] names. A provider nothing was said of
     * shows its sheet and has it closed.
     */
    fun holds(identity: Identity, with: SignInProvider = SignInProvider.Google): StandInPhone {
        held[with] = identity
        return this
    }

    /** Signs in as one of the cast, in one step: for a test that begins with someone signed in. */
    suspend fun signInAs(member: CastMember): Account =
        checkNotNull(holds(member.identity).session.signIn(SignInProvider.Google).valueOrNull()) {
            "the stand-in did not sign ${member.id.value} in"
        }

    /** The phone loses its connection, and the service sees it go. */
    suspend fun dropConnection() {
        cut = true
        service.served {
            val live = following
            if (live != null) raise(live, Event.Dropped(asker(this).id, device, now))
        }
    }

    /** The connection is back. A live the phone had not given up on is entered again, the way it was in. */
    suspend fun comeBack() {
        cut = false
        service.served {
            val live = following
            val way = way
            if (live != null && way != null && !gaveUp) {
                raise(live, Event.Asked(asker(this), PresenceAsk.Enter(way), now))
            }
        }
    }

    /** Who asks from this phone, as the service knows them: the account signed in here, or a visitor. */
    internal fun asker(ledger: Ledger): Asker {
        val person = ledger.devices[device]
        return if (person == null) {
            Asker(PersonId("visitor:${device.value}"), Role.Visitor, device)
        } else {
            Asker(person, ledger.holder(person).role, device)
        }
    }

    /** The house as this phone is shown it now, and what it was [told] since the last time. */
    internal fun show(ledger: Ledger, told: List<Notice>, failing: Cause? = null) {
        val person = ledger.devices[device]?.let { ledger.people[it] }
        val provider = signingIn
        sessionState.value = when {
            person != null -> {
                val firstName = held.values.firstOrNull { ledger.identities[it.key] == person.account.id }?.firstName
                SessionState.SignedIn(person.account, firstName.takeIf { person.account.name == null })
            }
            provider != null -> SessionState.SigningIn(provider)
            else -> SessionState.SignedOut(offered)
        }
        accountState.value = ledger.ownAccount(person)
        houseState.value = ledger.houseState(person?.account)
        requestsState.value = ledger.requestsState(person?.account)
        val cause = if (cut) Cause.Offline else failing
        scheduleState.value = if (cause != null) {
            ScheduleState.Unknown(cause, lastSchedule)
        } else {
            ledger.schedule(person?.account?.id).also { lastSchedule = it }
        }
        liveState.value = link(ledger, told)
        passState.value = ledger.stillGood(passState.value, asker(ledger))
        val shownLeave = (noticesState.value as? NoticesState.Here)?.allowed ?: allowsNotices
        noticesState.value = if (person == null) NoticesState.NotHere else NoticesState.Here(wantsNotices, shownLeave)
        // The service tells a phone only while its person wants it and the phone allows it.
        if (wantsNotices && shownLeave) ledger.silent -= device else ledger.silent += device
        // A phone with no connection hears nothing, and what it missed is not said again: its state is whole.
        if (!cut) told.forEach(toldHere::tryEmit)
    }

    /** How this phone is in its live, with the faces of those whom a notice named to it, now ([told]) or before. */
    private fun link(ledger: Ledger, told: List<Notice>): LiveLink {
        val id = following ?: return joining?.let { LiveLink.Joining(it) } ?: LiveLink.Out
        val asker = asker(ledger)
        val live = ledger.lives[id] ?: return LiveLink.Lost(id, Cause.Gone)
        val held = live.people[asker.id]?.links?.containsKey(device) == true
        return when {
            gaveUp || cut && !held -> LiveLink.Lost(id, Cause.Lost).also { gaveUp = true }
            cut -> LiveLink.Returning(lastSeen ?: ledger.seen(live, asker))
            else -> {
                named += told.mapNotNull { it.names }
                LiveLink.In(ledger.seen(live, asker, named).also { lastSeen = it })
            }
        }
    }

    // The session.

    override val session: Session = object : Session {
        override val state: StateFlow<SessionState> = sessionState

        override suspend fun signIn(with: SignInProvider): Answer<Account, SessionRefusal> {
            if (sessionState.value is SessionState.SignedIn) return Answer.Refused(SessionRefusal.AlreadySignedIn)
            if (with !in offered) return Answer.Refused(SessionRefusal.NotOffered)
            signingIn = with
            service.served { }
            try {
                return service.asked(this@StandInPhone) {
                    val identity = held[with]
                    signingIn = null
                    if (identity == null) {
                        Answer.Refused(SessionRefusal.Cancelled)
                    } else {
                        val id = accountOf(identity)
                        becomes(id)
                        Answer.Done(people.getValue(id).account)
                    }
                }
            } finally {
                signingIn = null
                settle()
            }
        }

        override suspend fun signOut(): Answer<Unit, SessionRefusal> = service.asked(this@StandInPhone) {
            if (devices[device] == null) {
                Answer.Refused(SessionRefusal.NotSignedIn)
            } else {
                becomes(null)
                Answer.Done(Unit)
            }
        }

        override suspend fun deleteAccount(): Answer<Unit, AccountRefusal> = service.asked(this@StandInPhone) {
            val id = devices[device]
            val refusal = deleteRefusal(id?.let { holder(it).role } ?: Role.Visitor)
            when {
                id == null || refusal != null -> Answer.Refused(refusal ?: AccountRefusal.NeedsAccount)
                else -> {
                    becomes(null)
                    delete(id)
                    Answer.Done(Unit)
                }
            }
        }
    }

    /**
     * This phone is now [person]'s, or nobody's. PROPOSED (the map of stage 5, point 8): a live being heard goes
     * on, as the listening of whoever the phone now is: the one leaves and the other enters the same way.
     */
    private fun Ledger.becomes(person: PersonId?) {
        val live = following
        val way = way
        if (live != null) raise(live, Event.Asked(asker(this), PresenceAsk.Leave, now))
        if (person == null) devices.remove(device) else devices[device] = person
        if (live != null && way != null) {
            val entered = raise(live, Event.Asked(asker(this), PresenceAsk.Enter(way), now))
            if (entered !is Outcome.Done) stopFollowing()
        }
        passState.value = PassState.None
    }

    /** Shows the phone what is so now, also when the request that changed it was given up half-way. */
    private suspend fun settle() = withContext(NonCancellable) { service.served { } }

    private fun stopFollowing() {
        following = null
        named = emptySet()
        way = null
        gaveUp = false
        lastSeen = null
    }

    // The areas whose work is the ledger's own.

    override val account: OwnAccount = StandInAccount(service, this, accountState)
    override val house: House = StandInOwnersPage(service, this, houseState)
    override val schedule: Schedule = StandInSchedule(service, this, scheduleState)
    override val requests: RecitingRequests = StandInRequests(service, this, requestsState)
    override val voice: VoiceDoor = StandInVoice(service, this, passState)

    // The account's notices on this phone.

    override val notices: Notices = object : Notices {
        override val state: StateFlow<NoticesState> = noticesState

        override suspend fun want(on: Boolean): Answer<Unit, Nothing> = service.asked(this@StandInPhone) {
            wantsNotices = on
            Answer.Done(Unit)
        }

        override suspend fun leaveAnswered() {
            noticesState.value = (noticesState.value as? NoticesState.Here)?.copy(allowed = allowsNotices)
                ?: noticesState.value
            settle()
        }
    }

    // A live.

    override val lives: Lives = object : Lives {
        override val state: StateFlow<LiveLink> = liveState
        override val told: Flow<Notice> = toldHere

        override suspend fun ask(live: LiveId, ask: Ask): Answer<Unit, Refusal> {
            if (ask is PresenceAsk.Enter && following == null) {
                joining = live
                service.served { }
            }
            var answer: Answer<Unit, Refusal>? = null
            try {
                return service.asked(this@StandInPhone) { asked(live, ask) }.also { answer = it }
            } finally {
                joining = null
                if (ask == PresenceAsk.Leave && following == live) {
                    // A phone that left without the service hearing of it is, to the service, a phone that dropped.
                    val unheard = answer == null || answer is Answer.Failed
                    withContext(NonCancellable) {
                        service.served { if (unheard) raise(live, Event.Dropped(asker(this).id, device, now)) }
                    }
                    stopFollowing()
                }
                settle()
            }
        }
    }

    private fun Ledger.asked(live: LiveId, ask: Ask): Answer<Unit, Refusal> {
        val other = following?.takeIf { it != live }
        // A phone follows one live at a time: entering another, or beginning one, leaves the first.
        if (other != null && (ask is PresenceAsk.Enter || ask == StateAsk.Begin)) {
            raise(other, Event.Asked(asker(this), PresenceAsk.Leave, now))
            stopFollowing()
        }
        // A live nobody has heard of is one that is over.
        val asker = asker(this)
        val outcome = raise(live, Event.Asked(asker, ask, now)) ?: return Answer.Refused(Refusal.LiveEnded)
        return when (outcome) {
            is Outcome.Refused -> Answer.Refused(outcome.why)
            is Outcome.Done -> {
                // The phone follows the live the rules hold it in: entered, or begun by its reciter.
                val link = outcome.state.people[asker.id]?.links?.get(device)
                if (link != null) {
                    following = live
                    way = link.way
                    gaveUp = false
                }
                Answer.Done(Unit)
            }
        }
    }

    private companion object {
        const val TOLD_KEPT = 64
    }
}
