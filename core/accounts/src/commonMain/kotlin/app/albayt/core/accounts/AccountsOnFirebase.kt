package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.AccountNumber
import app.albayt.core.live.AccountRefusal
import app.albayt.core.live.DeviceId
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveView
import app.albayt.core.live.LocalDay
import app.albayt.core.live.PersonId
import app.albayt.core.live.Role
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.Face
import app.albayt.core.realtime.House
import app.albayt.core.realtime.Lives
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.Notices
import app.albayt.core.realtime.OwnAccount
import app.albayt.core.realtime.OwnAccountState
import app.albayt.core.realtime.Realtime
import app.albayt.core.realtime.RecitingRequests
import app.albayt.core.realtime.Schedule
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionRefusal
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.VoiceDoor
import app.albayt.core.realtime.VoiceRoom
import app.albayt.core.realtime.VoiceState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * The first real thing behind the seam (docs/specs/realtime.md, "The Android side"; ADR 0054, ADR 0057): the
 * session, the person's own account, and roles with the owner's page ([HouseOnFirebase]), on Firebase. Everything
 * else of the seam is answered as a build with no service answers it ([NoService]), so no screen of the schedule,
 * a request to recite or a live is offered by a build that binds this.
 *
 * It is written over four narrow things ([ProviderSheet], [SignIns], [Functions], [KeptSession]) and names no
 * library. What it adds to them is the seam's own promises:
 *
 * - **The service decides.** Nothing here judges a name, a picture or a deletion: the function `account` is asked,
 *   and its answer, which is the rules' own, is passed on. No phone writes to the database.
 * - **Signed in from the first moment.** The account as the service last gave it is kept on the phone, so a start
 *   begins in "signed in" with the role last known, with or without a connection; the service is then asked again,
 *   quietly ([refresh]), and what it answers takes the kept account's place.
 * - **The role is the record's.** It is what `account` answers, read from the account's record at that moment; the
 *   pass is renewed at once whenever the answer says its claim was changed, or the pass the phone holds says
 *   another role (one given or taken by someone else since), so the claim on the phone is the record's copy.
 *   It is asked again at each start and each time the app returns to the front, and that is how a role given or
 *   taken elsewhere arrives. What the role holds of the house is asked with it, and shown with it.
 * - **A sign-in that is no more is lost cleanly.** When the service no longer knows the pass or its person (the
 *   account was deleted elsewhere, the sign-in was closed), the phone is signed out, what it kept of the account is
 *   forgotten, and the request that learned it answers that nobody is signed in.
 * - **A kept sign-in with no kept account is not this phone's.** The account's file is left out of the phone's
 *   backup; a sign-in that a backup carried to another phone therefore finds no account beside it and is dropped.
 * - **The way in is offered only while [early] says so** (docs/specs/screens/account.md, "Who is offered the way
 *   in"): to everyone else the session is a build's with no service, state for state. A person who is signed in
 *   stays so whatever [early] says.
 *
 * **The request to become a reciter** is the third area with something real behind it ([RequestsOnFirebase]): asked
 * of the function `house` with the same pass, and following who is signed in. What is being written is kept on the
 * phone, with the session ([KeptSession.draft]).
 *
 * **The lives' schedule** is the fourth ([ScheduleOnFirebase]): asked of `house` with the same pass, for whoever is
 * signed in. A phone nobody is signed in on has none, as a build with no service has none.
 *
 * **The pass into a room's sound** is the fifth ([VoiceDoorOnFirebase]): asked of the function `voicePass`.
 *
 * **A live** is the sixth ([LivesOnFirebase]): asked of `house`, and followed by the number the sound's room carries
 * ([sound]), for whoever is signed in. A phone nobody is signed in on is in no live.
 *
 * **The phone is told of its person's account** where the build gives what that needs of the phone ([telling]):
 * the phone's address is given to the service for a signed-in person who lets the app notify, and a word that
 * arrives becomes the phone's own notification ([NoticesOnFirebase]). Without it nothing tells this phone, and the
 * seam says so.
 *
 * **An open page that shows the lives follows them** where the build gives what that needs of the phone ([hearing]):
 * the service says that the schedule moved, and nothing of what, and it is asked for again ([ScheduleWord]).
 *
 * [connected] is the phone's own word on whether it has a connection, and [network] the same as it changes; [scope]
 * carries the quiet work; [sound] is the room of the voice server this phone is in, whose word is the number of a
 * live's state.
 */
// The session's three requests, the account's three, and the steps they share; and the four narrow things it is
// written over, the phone's word on its connection, the switch, its scope, and what telling the phone and hearing
// that the schedule moved need.
@Suppress("TooManyFunctions", "LongParameterList")
internal class AccountsOnFirebase(
    private val sheet: ProviderSheet,
    private val signIns: SignIns,
    private val functions: Functions,
    private val kept: KeptSession,
    private val connected: suspend () -> Boolean,
    early: Flow<Boolean>,
    private val scope: CoroutineScope,
    telling: Telling? = null,
    zone: () -> String = { UTC },
    sound: StateFlow<VoiceState> = MutableStateFlow(VoiceState.Left),
    clock: TimeSource.WithComparableMarks = TimeSource.Monotonic,
    network: Flow<Boolean> = emptyFlow(),
    hearing: Hearing? = null,
) : Realtime by NoService {

    /** One thing at a time changes who is signed in, and what the phone shows of them. */
    private val gate = Mutex()

    /** A sign-in is under way, from its press to its answer. */
    private val pressed = MutableStateFlow(false)

    private val wayIn = MutableStateFlow(kept.wayIn)
    private val sheetHere = MutableStateFlow(true)

    private val sessionState: MutableStateFlow<SessionState>
    private val accountState: MutableStateFlow<OwnAccountState>

    /** The session as the owner's page needs it: who asks, and what follows when the service knows them no more. */
    private val signed = object : Signed {
        override val account: Account? get() = signedIn()?.account

        override suspend fun ask(function: String, what: JsonObject): Asked =
            this@AccountsOnFirebase.ask(function, what)

        override suspend fun stillAs(account: Account, then: (Account) -> Unit) = gate.withLock {
            signedIn()?.account?.takeIf { it.id == account.id }?.let(then) ?: Unit
        }

        override suspend fun ended(account: Account) = gate.withLock {
            if (signedIn()?.account?.id == account.id) forgetThisPhone()
        }

        override suspend fun again() = refresh()
    }

    private val ownersPage = HouseOnFirebase(signed, kept)
    override val house: House get() = ownersPage

    /** The requests to recite, asked of `house` as whoever is signed in. */
    private val requestsSide = RequestsOnFirebase(
        me = { signedIn()?.account },
        ask = { what -> ask(HOUSE, what) },
        drafts = kept,
        ended = { gate.withLock { if (signedIn() != null) forgetThisPhone() } },
        roleGiven = { ownersPage.roleGiven() },
        seen = { noticesSide?.requestsSeen() },
    )
    override val requests: RecitingRequests get() = requestsSide

    /** The lives' schedule, asked of `house` as whoever is signed in; a phone nobody is signed in on has none. */
    private val scheduleSide = ScheduleOnFirebase(
        me = { signedIn()?.account },
        ask = { what -> ask(HOUSE, what) },
        ended = { gate.withLock { if (signedIn() != null) forgetThisPhone() } },
        zone = zone,
    )
    override val schedule: Schedule get() = scheduleSide

    /** The service's word that the schedule moved, for whoever is signed in; null: this build hears none. */
    private val scheduleWord: ScheduleWord? = hearing?.let {
        ScheduleWord(
            me = { signedIn()?.account },
            hearing = it,
            ask = { if (signedIn() != null) scheduleSide.again() },
            inTurn = { what -> gate.withLock { what() } },
            scope = scope,
        )
    }

    /**
     * This phone as a live knows it: a name drawn at each start of the app and kept nowhere, so that it says nothing
     * of the phone or of its person. The pass is asked with it, and entering a live is to be asked with the same one.
     */
    private val phone = DeviceId(Random.nextBytes(PHONE_NAME_BYTES).toHexString())

    /** The pass into a room's sound, asked of `voicePass` as whoever is signed in. */
    private val voiceSide = VoiceDoorOnFirebase(
        me = { signedIn()?.account },
        ask = { what -> ask(VOICE_PASS, what) },
        ended = { gate.withLock { if (signedIn() != null) forgetThisPhone() } },
        phone = phone,
    )
    override val voice: VoiceDoor get() = voiceSide

    /** A live, asked of `house` as whoever is signed in, with the name the pass is asked with. */
    private val livesSide = LivesOnFirebase(
        me = { signedIn()?.account },
        ask = { what -> ask(HOUSE, what) },
        ended = { gate.withLock { if (signedIn() != null) forgetThisPhone() } },
        phone = phone,
        scope = scope,
        voice = sound,
        news = object : LivesNews {
            override suspend fun seen(view: LiveView) = scheduleSide.sees(view)

            override fun blocked(face: Face) = accountState.update { mine ->
                if (mine.blocked.any { it.id == face.id }) mine else mine.copy(blocked = mine.blocked + face)
            }

            /** A pass into a live's sound goes when the live, as it was last sent, would no longer give it. */
            override fun moved() = voiceSide.takenBack { room -> room !is VoiceRoom.OfLive || holds(room.live) }
        },
        blocked = { accountState.value.blocked.mapTo(HashSet()) { it.id } },
        clock = clock,
    )
    override val lives: Lives get() = livesSide

    private fun holds(live: LiveId): Boolean = livesSide.holds(live)

    /** What this phone is told of the account, asked of `account` as whoever is signed in; null: nothing tells it. */
    private val noticesSide: NoticesOnFirebase? = telling?.let {
        NoticesOnFirebase(
            me = { signedIn()?.account },
            ask = { what -> ask(ACCOUNT, what) },
            ended = { gate.withLock { if (signedIn() != null) forgetThisPhone() } },
            kept = kept,
            telling = it,
            again = { then ->
                scope.launch {
                    refresh()
                    then()
                }
            },
            nothingWaits = { requestsSide.state.value.toAnswer.orEmpty().none { page -> page.request.state.open } },
            live = { id -> scheduleSide.wordsOf(id) },
        )
    }
    override val notices: Notices get() = noticesSide ?: NoService.notices

    /** The service's word that the announcement line was sent to the phones; null: nothing tells this phone. */
    private val lineWord: LineWord? = telling?.let {
        LineWord(
            me = { signedIn()?.account },
            kept = kept,
            board = it.board,
            ask = { ownersPage.lineTold() },
            scope = scope,
        )
    }

    /** A word arrived from the messaging service. True when it was the account's, the schedule's or the line's. */
    fun told(data: Map<String, String>): Boolean =
        scheduleWord?.told(data) == true || lineWord?.told(data) == true || noticesSide?.told(data) == true

    /** The messaging service gave this phone [address], at a start or because it changed. */
    suspend fun registered(address: String) {
        renewed()
        noticesSide?.registered(address)
    }

    /** The messaging service gave this phone a new number, of whichever kind: what it listened to is asked again. */
    suspend fun renewed() = gate.withLock { scheduleWord?.renewed() ?: Unit }

    init {
        val account = keptAccount()
        sessionState = MutableStateFlow(account?.let { SessionState.SignedIn(it) } ?: signedOut())
        accountState = MutableStateFlow(OwnAccountState(account))
        // What the role holds of the house, as the phone last had it: an owner's pages are theirs from this moment.
        ownersPage.show(account, account?.let { ownersPage.asKept(it) })
        requestsSide.follow(account)
        scheduleSide.follow(account)
        voiceSide.follow(account)
        livesSide.follow(account)
        noticesSide?.follow(account)
        scheduleWord?.follow(account)
        scope.launch {
            // Between two networks a phone has none for a moment, and nobody needs to hear of that. After a longer one
            // the live is looked at the moment there is a network again, and not when it would next have been tried.
            var hadNone = false
            network.collectLatest { there ->
                if (!there) delay(BETWEEN_NETWORKS)
                if (!there || hadNone) livesSide.lookNow()
                hadNone = !there
            }
        }
        scope.launch {
            early.collect { on ->
                if (wayIn.value != on) {
                    wayIn.value = on
                    kept.wayIn = on
                }
                sessionState.update { if (it is SessionState.SignedOut) signedOut() else it }
            }
        }
        if (account != null) scope.launch { refresh() }
    }

    /**
     * The account this phone is signed in with as the app starts: the one it kept, if the sign-in beside it is
     * that person's. Anything else is dropped, on both sides. A phone that kept no account does not ask the
     * sign-in's library anything: for a person who never signed in, nothing of it runs.
     */
    private fun keptAccount(): Account? {
        val account = kept.account() ?: return null
        if (signIns.kept == account.id.value) return account
        signIns.leave()
        kept.keep(null)
        return null
    }

    private fun ways(): Set<SignInProvider> =
        if (wayIn.value && sheetHere.value) setOf(SignInProvider.Google) else emptySet()

    private fun signedOut(): SessionState.SignedOut =
        ways().let {
            SessionState.SignedOut(it, onTrial = it.isNotEmpty(), noneHere = wayIn.value && !sheetHere.value)
        }

    /**
     * The state changes before the answer arrives: the account's, then what its role holds of the house, then the
     * session's. [known] is what the service just said of the house; without it, what the phone knew stays.
     */
    private fun show(account: Account?, firstName: String? = null, known: Known? = null) {
        // The people this account blocked stay with it, and with nobody who signs in after.
        accountState.update { was ->
            OwnAccountState(account, was.blocked.takeIf { account != null && was.account?.id == account.id }.orEmpty())
        }
        ownersPage.show(account, known)
        sessionState.value = account?.let { SessionState.SignedIn(it, firstName.takeIf { _ -> it.name == null }) }
            ?: signedOut()
        requestsSide.follow(account)
        scheduleSide.follow(account)
        voiceSide.follow(account)
        livesSide.follow(account)
        noticesSide?.follow(account)
        scheduleWord?.follow(account)
    }

    private fun signedIn(): SessionState.SignedIn? = sessionState.value as? SessionState.SignedIn

    override val session: Session = object : Session {
        override val state: StateFlow<SessionState> = sessionState

        override suspend fun signIn(with: SignInProvider): Answer<Account, SessionRefusal> = when {
            sessionState.value is SessionState.SignedIn -> Answer.Refused(SessionRefusal.AlreadySignedIn)
            with !in ways() -> Answer.Refused(SessionRefusal.NotOffered)
            // A second press while the first is under way: a screen should never have sent it.
            !pressed.compareAndSet(expect = false, update = true) -> Answer.Failed(Cause.Unexpected)
            else -> try {
                gate.withLock {
                    // No connection is said at once, before any sheet is in front
                    // (docs/specs/screens/account.md, A4).
                    if (connected()) signInWith(with) else Answer.Failed(Cause.Offline)
                }
            } finally {
                pressed.value = false
            }
        }

        override suspend fun signOut(): Answer<Unit, SessionRefusal> = gate.withLock {
            if (signedIn() == null) return Answer.Refused(SessionRefusal.NotSignedIn)
            // The phone's address is taken back while the service still knows who asks; the sign-out does not
            // wait long for it, and never fails for it.
            // So is the live this phone is in: who signs out has left it.
            livesSide.leaving()
            noticesSide?.leaving()
            forgetThisPhone()
            Answer.Done(Unit)
        }

        override suspend fun deleteAccount(): Answer<Unit, AccountRefusal> = gate.withLock {
            val mine = signedIn()?.account ?: return Answer.Refused(AccountRefusal.NeedsAccount)
            when (val asked = ask(ACCOUNT, DELETE)) {
                is Asked.Done -> {
                    // What the person was writing on this phone goes with the account.
                    requestsSide.forget(mine.id)
                    forgetThisPhone()
                    Answer.Done(Unit)
                }
                is Asked.Refused -> refusal(asked.why)
                // It is gone already, deleted from another phone: nobody is signed in here any more.
                is Asked.Unknown -> ended()
                is Asked.Failed -> Answer.Failed(asked.cause)
            }
        }
    }

    override val account: OwnAccount = object : OwnAccount {
        override val state: StateFlow<OwnAccountState> = accountState

        override suspend fun setName(name: String): Answer<Account, AccountRefusal> =
            change(
                buildJsonObject {
                    put("ask", "name")
                    put("name", name)
                },
            )

        override suspend fun setPicture(picture: Int?): Answer<Account, AccountRefusal> =
            change(
                buildJsonObject {
                    put("ask", "picture")
                    put("picture", picture)
                },
            )

        /** Taken off the list of the people this account blocked: a live they are both in shows their words again. */
        override suspend fun unblock(person: PersonId): Answer<Unit, AccountRefusal> {
            val answer = gate.withLock { unblocked(person) }
            if (answer is Answer.Done) livesSide.again(whole = true)
            return answer
        }
    }

    private suspend fun unblocked(person: PersonId): Answer<Unit, AccountRefusal> {
        if (signedIn() == null) return Answer.Refused(AccountRefusal.NeedsAccount)
        val asked = ask(
            ACCOUNT,
            buildJsonObject {
                put("ask", "unblock")
                put("person", person.value)
            },
        )
        return when (asked) {
            is Asked.Done -> {
                accountState.update { mine -> mine.copy(blocked = mine.blocked.filterNot { it.id == person }) }
                Answer.Done(Unit)
            }
            is Asked.Refused -> refusal(asked.why)
            is Asked.Unknown -> ended()
            is Asked.Failed -> Answer.Failed(asked.cause)
        }
    }

    /**
     * Asks the service who this person is now, and what their role holds of the house, quietly: at each start,
     * and each time the app returns to the front. A role given or taken elsewhere, a name or a picture changed on
     * another phone, a line the record gained and an account deleted elsewhere all arrive this way. A service that
     * cannot be asked changes nothing: the phone keeps what it last knew, and no failure is said for a question
     * nobody asked.
     *
     * The requests to recite are asked for after it, as quietly: a phone that is not told of an answer, a message
     * or a new request learns of one here, without opening its page. Then what the phone is told of is settled: its
     * address given, given again after a day, or taken back, as the person's choice and the phone's leave now say.
     */
    suspend fun refresh() {
        // A phone nobody is signed in on asks the service nothing (ADR 0057).
        if (signedIn() == null) return
        gate.withLock {
            val before = signedIn() ?: return
            when (val entered = enter()) {
                is Answer.Done -> {
                    // The house is asked before the role is shown, so a role that arrives arrives with its pages.
                    val account = entered.value.account
                    val known = ownersPage.known(account)
                    if (account != before.account) {
                        keepAndShow(account, before.firstName, known)
                    } else {
                        ownersPage.show(account, known)
                    }
                    accountState.update { it.copy(blocked = entered.value.blocked) }
                }
                is Answer.Refused -> forgetThisPhone()
                is Answer.Failed -> Unit
            }
        }
        if (signedIn() != null) requestsSide.again()
        // A pass into the room of a request goes when the request, as the service just gave it, has it closed.
        voiceSide.takenBack { room -> room !is VoiceRoom.OfRequest || requestsSide.roomIsOpen(room.person) }
        if (signedIn() != null) livesSide.again()
        if (signedIn() != null) scheduleSide.again()
        if (signedIn() != null) noticesSide?.settle()
    }

    // The sign-in, from the sheet to an account.

    private suspend fun signInWith(with: SignInProvider): Answer<Account, SessionRefusal> {
        sessionState.value = SessionState.SigningIn(with)
        try {
            return throughTheSheet()
        } finally {
            // Whatever ended it, also the person leaving the page: a sign-in that made no account is none.
            if (sessionState.value is SessionState.SigningIn) {
                signIns.leave()
                sessionState.value = signedOut()
            }
        }
    }

    private suspend fun throughTheSheet(): Answer<Account, SessionRefusal> = when (val chosen = sheet.ask()) {
        SheetAnswer.Closed -> Answer.Refused(SessionRefusal.Cancelled)
        SheetAnswer.NoneHere -> {
            // This phone has no way in after all, and the session says so from here on.
            sheetHere.value = false
            Answer.Refused(SessionRefusal.NotOffered)
        }
        is SheetAnswer.Failed -> Answer.Failed(chosen.cause)
        is SheetAnswer.Chosen -> when (val entered = signIns.enter(chosen.idToken)) {
            is Entered.Failed -> Answer.Failed(entered.cause)
            is Entered.As -> withAnAccount(chosen.firstName)
        }
    }

    /**
     * The first request after the service took the sign-in: it makes the account at a first sign-in. Once the
     * service has answered, what follows is not cut short by the page being left: an account that was made is
     * kept and shown, or the phone is signed out again.
     */
    private suspend fun withAnAccount(firstName: String?): Answer<Account, SessionRefusal> =
        withContext(NonCancellable) {
            when (val entered = enter()) {
                is Answer.Done -> if (keptAndShown(entered.value, firstName)) {
                    // Their request to recite, if they have one, is asked for quietly once they are signed in, and
                    // the phone's address is given if they let the app notify.
                    scope.launch {
                        requestsSide.again()
                        scheduleSide.again()
                        noticesSide?.settle()
                    }
                    Answer.Done(entered.value.account)
                } else {
                    // The account cannot be kept on this phone: a sign-in that would be lost at the next start.
                    forgetThisPhone()
                    Answer.Failed(Cause.Storage)
                }
                // The service took the sign-in and then did not know it: said as the service's failure.
                is Answer.Refused -> Answer.Failed(Cause.Service)
                is Answer.Failed -> entered
            }
        }

    private suspend fun keptAndShown(mine: Mine, firstName: String?): Boolean =
        keepAndShow(mine.account, firstName, ownersPage.known(mine.account)).also {
            accountState.update { it.copy(blocked = mine.blocked) }
        }

    /** What `enter` answers: the account, and the people it blocked. */
    private class Mine(val account: Account, val blocked: List<Face>)

    /** `account`'s `enter`: the account as its record has it now. Refused only when the sign-in is no more. */
    private suspend fun enter(): Answer<Mine, Unit> {
        val (asked, claim) = askedWith(ACCOUNT, ENTER)
        return when (asked) {
            is Asked.Done -> {
                val account = accountOf(asked.given)
                // The pass is renewed at once, so that it says the role the record holds, when the service says it
                // changed the claim, and when the pass this phone holds says another role than the record's: one
                // given or taken by someone else since. A pass with no role says "member". A renewal that fails is
                // mended by the next one; the role shown is the record's either way.
                val changed = (asked.given["renew"] as? JsonPrimitive)?.booleanOrNull == true
                val behind = account != null && (claim ?: Role.Member.name) != account.role.name
                if (changed || behind) signIns.pass(renew = true)
                account?.let { Answer.Done(Mine(it, blockedIn(asked.given))) } ?: Answer.Failed(Cause.Unexpected)
            }
            is Asked.Refused -> Answer.Failed(Cause.Unexpected)
            is Asked.Unknown -> Answer.Refused(Unit)
            is Asked.Failed -> Answer.Failed(asked.cause)
        }
    }

    // The account's own requests.

    private suspend fun change(what: JsonObject): Answer<Account, AccountRefusal> = gate.withLock {
        val before = signedIn() ?: return Answer.Refused(AccountRefusal.NeedsAccount)
        when (val asked = ask(ACCOUNT, what)) {
            is Asked.Done -> {
                val account = accountOf(asked.given) ?: return Answer.Failed(Cause.Unexpected)
                // The service has changed it; a phone too full to keep the change shows it all the same, and reads
                // it from the service again at its next start.
                keepAndShow(account, before.firstName)
                Answer.Done(account)
            }
            is Asked.Refused -> refusal(asked.why)
            is Asked.Unknown -> ended()
            is Asked.Failed -> Answer.Failed(asked.cause)
        }
    }

    /** The rules' own word as the seam's refusal. A word this app does not know is a fault of the app. */
    private fun refusal(word: String): Answer<Nothing, AccountRefusal> =
        AccountRefusal.entries.firstOrNull { it.name == word }?.let { Answer.Refused(it) }
            ?: Answer.Failed(Cause.Unexpected)

    /** The sign-in is no more: the phone is signed out, and the request is answered as a visitor's. */
    private suspend fun ended(): Answer<Nothing, AccountRefusal> {
        forgetThisPhone()
        return Answer.Refused(AccountRefusal.NeedsAccount)
    }

    /**
     * One request to [function], as whoever is signed in. A pass the function does not take is renewed once and
     * the request asked again: only a pass refused twice, or a person the service no longer has, is "no more".
     */
    private suspend fun ask(function: String, what: JsonObject): Asked = askedWith(function, what).first

    /** [ask], with the role the pass it was asked with says its person holds, or null when it says none. */
    private suspend fun askedWith(function: String, what: JsonObject): Pair<Asked, String?> {
        var renew = false
        while (true) {
            val held = when (val pass = signIns.pass(renew)) {
                is Pass.Held -> pass
                Pass.Ended -> return Asked.Unknown(noAccount = true) to null
                is Pass.Failed -> return Asked.Failed(pass.cause) to null
            }
            val asked = functions.ask(function, held.word, what)
            if (asked !is Asked.Unknown || asked.noAccount || renew) return asked to held.role
            renew = true
        }
    }

    private fun keepAndShow(account: Account, firstName: String?, known: Known? = null): Boolean {
        val written = kept.keep(account)
        show(account, firstName, known)
        return written
    }

    /** What came from the service is forgotten by this phone, and the provider is told to forget its choice. */
    private suspend fun forgetThisPhone() {
        signIns.leave()
        kept.keep(null)
        noticesSide?.forget()
        show(null)
        sheet.forget()
    }

    /** The account in a function's answer, as the seam has it; null for an answer that is not one. */
    private fun accountOf(given: JsonObject): Account? {
        val account = given["account"] as? JsonObject ?: return null
        val id = signIns.kept ?: return null
        val number = account.word("number")?.let(::AccountNumber)?.takeIf { it.wellFormed }
        val role = roleNamed(account.word("role"))?.takeIf { it.signedIn }
        val since = account.whole("since")
        return if (number == null || role == null || since == null) {
            null
        } else {
            Account(
                id = PersonId(id),
                number = number,
                name = account.word("name"),
                picture = account.whole("picture"),
                role = role,
                since = LocalDay(since),
            )
        }
    }

    /** The people an account blocked, each by the name and the picture they hold now. A service of before has none. */
    private fun blockedIn(given: JsonObject): List<Face> = (given["blocked"] as? JsonArray).orEmpty().mapNotNull {
        val face = it as? JsonObject
        face?.word("id")?.let { id -> Face(PersonId(id), face.word("name"), face.whole("picture")) }
    }

    private companion object {
        /** The function of the session's and the account's requests (`firebase/functions/src/accounts/`). */
        const val ACCOUNT = "account"

        /** The function a request to recite is asked of (`firebase/functions/src/accounts/requests.ts`). */
        const val HOUSE = "house"

        /** The function the pass into a room's sound is asked of (`firebase/functions/src/accounts/voice.ts`). */
        const val VOICE_PASS = "voicePass"

        /** As long as a drawn name that nobody draws twice. */
        const val PHONE_NAME_BYTES = 16

        /** The time zone a plan is sent with where the build names none: the world's own clock. */
        const val UTC = "UTC"

        /** Longer than a phone is without a network while it goes from one to another. */
        val BETWEEN_NETWORKS = 1.seconds

        val ENTER = buildJsonObject { put("ask", "enter") }
        val DELETE = buildJsonObject { put("ask", "delete") }
    }
}
