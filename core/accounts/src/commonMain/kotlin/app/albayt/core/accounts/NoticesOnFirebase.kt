package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.Role
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.Notices
import app.albayt.core.realtime.NoticesState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

/**
 * A phone is told of its person's account (ADR 0054; docs/specs/realtime.md, "A phone is told"): their request to
 * recite was answered, there is a new message in its conversation, a request arrived for them to answer, or they
 * were given a role. The service sends the kind of what happened to that person's phones and to no other
 * (`firebase/functions/src/accounts/house.ts`, `tellPhones`); this side gives the service the phone's address, takes
 * it back, and turns a word that arrives into the phone's own notification, in the app's words.
 *
 * - **The address is given only for a signed-in person who lets the app notify:** the person's own choice on this
 *   phone, on until turned off, and the phone's leave, both. While either is not so the service holds nothing of
 *   this phone ([settle]).
 * - **It is given again once a day,** so that the service knows the phone is still there (it forgets one it has not
 *   seen for two months), and whenever the messaging service gives the phone a new one ([registered]).
 * - **It is taken back** when the person turns the notices off, when the phone no longer lets the app notify, and at
 *   a sign-out, before the sign-in is forgotten ([leaving]). A deleted account takes every address of its phones
 *   with it, at the service.
 * - **Nothing is shown that was not meant for whoever is signed in:** a word is shown only when the service was
 *   given this phone's address for that very person. The service keeps an address for one account at a time.
 * - **A word also asks the service what is so now** ([again]), so that a role, an answer or a message is in the app
 *   when it is opened, and on a page that is open.
 *
 * [me] is who is signed in, or null; [ask] is one request to the function `account` as that person; [ended] is told
 * when the service no longer knows them; [again] asks the service what is so now, the schedule too, and then runs
 * what it is handed; [live] says what a notice of a live says, from the schedule as it was just asked, or null for a
 * live that is on it no more.
 */
@Suppress("LongParameterList") // the session's three, the phone's three, and the two a word sets going
internal class NoticesOnFirebase(
    private val me: () -> Account?,
    private val ask: suspend (JsonObject) -> Asked,
    private val ended: suspend () -> Unit,
    private val kept: KeptSession,
    private val telling: Telling,
    private val again: (then: suspend () -> Unit) -> Unit,
    private val nothingWaits: () -> Boolean,
    private val live: (String) -> LiveWords? = { LiveWords(null, null) },
    private val leaveWaits: Duration = LEAVE_WAITS,
) : Notices {

    private val gate = Mutex()
    private val shown = MutableStateFlow<NoticesState>(NoticesState.NotHere)
    override val state: StateFlow<NoticesState> = shown

    /** Why the address could not be given when it was last tried, or null. */
    private var failed: Cause? = null

    /** Who is signed in changed: the state says what is known at once, before the service is asked anything. */
    fun follow(account: Account?) {
        val same = account != null && account.id.value == shownFor
        shownFor = account?.id?.value
        if (!same) failed = null
        shown.value = if (account == null) NoticesState.NotHere else here()
    }

    private var shownFor: String? = null

    private fun here() = NoticesState.Here(
        wanted = !kept.noticesOff,
        allowed = telling.board.allowed(),
        failed = failed,
    )

    override suspend fun want(on: Boolean): Answer<Unit, Nothing> = gate.withLock {
        val who = me() ?: return Answer.Failed(Cause.Unexpected)
        // The phone's leave is the phone's to give: wanted without it, the choice is kept and nothing is given yet.
        val cause = when {
            !on -> takeBack(who)
            telling.board.allowed() -> give(who)
            else -> null
        }
        if (me()?.id != who.id) return Answer.Failed(Cause.Unexpected)
        if (cause == null) kept.noticesOff = !on
        // What is said of giving the phone is about the last time it was tried: off, nothing is owed.
        if (on || cause == null) failed = cause
        shown.value = here()
        cause?.let { Answer.Failed(it) } ?: Answer.Done(Unit)
    }

    override suspend fun leaveAnswered() = settle()

    /**
     * What follows from who is signed in, their choice and the phone's leave, quietly: the address is given, or
     * taken back. It is asked at a sign-in, at each start and each return to the front. A service that cannot be
     * asked is asked again the next time; a give that failed is said in the state, a take-back that failed is not,
     * since such a phone shows nothing either way.
     */
    suspend fun settle(): Unit = gate.withLock {
        val who = me() ?: return
        val wanted = !kept.noticesOff
        val allowed = telling.board.allowed()
        val cause = if (wanted && allowed) give(who) else takeBack(who).let { null }
        if (me()?.id == who.id) {
            failed = cause
            shown.value = NoticesState.Here(wanted, allowed, cause)
        }
    }

    /** The messaging service gave this phone [address], at a start or because it changed. */
    suspend fun registered(address: String) {
        if (kept.address != address) kept.address = address
        settle()
    }

    /**
     * «خروج», before the sign-in is forgotten: the address is taken back while the service still knows who asks.
     * It is not waited for beyond [leaveWaits], and a sign-out never fails for it: an address that could not be
     * taken back stays with the account until someone signs in on this phone and is told (it is then theirs), or two
     * months pass; meanwhile nothing sent to it is shown, since nobody is signed in.
     */
    suspend fun leaving(): Unit = gate.withLock {
        val who = me() ?: return
        // The session is ending anyway: a service that no longer knows this person is not told to end it.
        withTimeoutOrNull(leaveWaits) { takeBack(who, endIfGone = false) }
        forget()
    }

    /** Nobody is signed in any more: nothing of the account's is left in the phone's notifications. */
    fun forget() {
        kept.given = null
        failed = null
        NoticePlace.entries.forEach(telling.board::clear)
    }

    /** A page of a request came to the front: what was said of the requests has been seen. */
    fun requestsSeen() {
        telling.board.clear(NoticePlace.OwnRequest)
        telling.board.clear(NoticePlace.RequestsToAnswer)
    }

    /**
     * A word arrived from the messaging service. True when it is one of the account's, whatever is then done with
     * it; false for a word of another kind, which is somebody else's to read.
     */
    fun told(data: Map<String, String>): Boolean {
        val kind = data[KIND]?.takeIf { it in KINDS } ?: return false
        // Shown only to the person the service was given this phone's address for: a word meant for another person,
        // or for nobody, is the account's all the same, and nobody's to see.
        val who = me()?.takeIf { !kept.noticesOff && kept.given?.person == it.id.value }
        if (who != null) {
            if (kind in LIVE_KINDS) data[LIVE]?.let { ofALive(kind, it) } else show(kind, data[ROLE])
        }
        return true
    }

    /**
     * A word of a live the person asked to be reminded of (`lives.ts`). It holds its kind and the live's id: who
     * recites and what was announced are asked of the schedule, so the notice is in the app's words and says what
     * is so now. A live that is gone by then is told of no more. No word of it names a verse.
     */
    private fun ofALive(kind: String, id: String) {
        val board = telling.board
        if (kind == LIVE_OFF) {
            // It was cancelled, moved away or never begun: what was said of it goes, and nothing is shown.
            board.clear(NoticePlace.Live)
            again { }
            return
        }
        again {
            val words = live(id)
            val still = me()?.takeIf { !kept.noticesOff && kept.given?.person == it.id.value }
            if (words != null && still != null) {
                board.show(
                    if (kind == LIVE_BEGAN) {
                        Notice.LiveBegan(words.title, words.reciter)
                    } else {
                        Notice.LiveSoon(words.title, words.reciter)
                    },
                )
            }
        }
    }

    private fun show(kind: String, role: String?) {
        val board = telling.board
        when (kind) {
            // "Losing a role is one quiet line and no notification": what was said of a role given goes.
            ROLE_TAKEN -> board.clear(NoticePlace.Account)
            // Taken back: nothing is shown, and a notice of a new request goes once none waits for an answer.
            TAKEN_BACK -> Unit
            else -> noticeOf(kind, role)?.let(board::show)
        }
        again { if (kind == TAKEN_BACK && nothingWaits()) board.clear(NoticePlace.RequestsToAnswer) }
    }

    /** The address is given, unless the service has it for this person since less than a day. Null when it is there. */
    private suspend fun give(who: Account): Cause? {
        val address = when (val reached = reached()) {
            is Reached.At -> reached.address
            is Reached.Failed -> return reached.cause
        }
        val given = kept.given?.takeIf { it.person == who.id.value }
        val now = telling.now()
        val there = given?.address == address
        if (there && now - (given?.at ?: now) in 0 until AGAIN_AFTER_MS) return null
        // The messaging service gave the phone a new address: the old one is taken off first. Whatever the service
        // answers to that, short of no longer knowing this person, the new one is given: an old address left behind
        // is dead, and goes at the first word sent to it.
        val gone = given != null && !there && ask(asking(LEAVE, given.address)) is Asked.Unknown
        return if (gone) noMore() else given(who, address, now, there)
    }

    /** The address this phone is reached at: the one the messaging service last said, or asked of it now. */
    private suspend fun reached(): Reached = kept.address?.let { Reached.At(it) }
        ?: telling.address.now().also { if (it is Reached.At) kept.address = it.address }

    /** One ask to keep [address] for [who]. [there]: the service has it already, and is told it is still there. */
    private suspend fun given(who: Account, address: String, now: Long, there: Boolean): Cause? =
        when (val asked = ask(asking(PHONE, address))) {
            is Asked.Done -> null.also { kept.given = GivenAddress(who.id.value, address, now) }
            is Asked.Refused -> Cause.Unexpected
            is Asked.Unknown -> noMore()
            // The service has this address already, and is only not told today that the phone is still there:
            // that is no failure, and it is told at the next return.
            is Asked.Failed -> asked.cause.takeUnless { there }
        }

    /** The address is taken back, if the service holds one of this phone for this person. Null when it holds none. */
    private suspend fun takeBack(who: Account, endIfGone: Boolean = true): Cause? {
        val given = kept.given ?: return null
        if (given.person != who.id.value) return null.also { kept.given = null }
        return when (val asked = ask(asking(LEAVE, given.address))) {
            is Asked.Done -> null.also { kept.given = null }
            is Asked.Refused -> Cause.Unexpected
            is Asked.Unknown -> if (endIfGone) noMore() else Cause.Unexpected
            is Asked.Failed -> asked.cause
        }
    }

    /** The service no longer knows this person: the session ends, and with it everything here. */
    private suspend fun noMore(): Cause {
        ended()
        return Cause.Unexpected
    }

    private fun asking(what: String, address: String) = buildJsonObject {
        put("ask", what)
        put("address", address)
    }

    private fun noticeOf(kind: String, role: String?): Notice? = when (kind) {
        ROLE_GIVEN -> roleNamed(role)?.takeIf { it.signedIn && it != Role.Member }?.let { Notice.RoleGiven(it) }
        "request-accepted" -> Notice.Accepted
        "request-declined" -> Notice.Declined
        "request-message" -> Notice.Message
        "requests-new" -> Notice.NewRequest
        "requests-message" -> Notice.MessageToAnswer
        else -> null
    }

    companion object {
        /** The field of a word that says its kind, and the one that says which role was given. */
        const val KIND = "kind"
        const val ROLE = "role"

        /** The field of a live's word that says which live. */
        const val LIVE = "live"

        private const val LIVE_SOON = "live-soon"
        private const val LIVE_BEGAN = "live-began"
        private const val LIVE_OFF = "live-off"
        private val LIVE_KINDS = setOf(LIVE_SOON, LIVE_BEGAN, LIVE_OFF)

        private const val ROLE_GIVEN = "role-given"
        private const val ROLE_TAKEN = "role-taken"
        private const val TAKEN_BACK = "requests-taken-back"

        /** The kinds of word the service sends one phone (`house.ts`, `PhoneWord`). Any other is not the account's. */
        val KINDS = setOf(
            ROLE_GIVEN,
            ROLE_TAKEN,
            "request-accepted",
            "request-declined",
            "request-message",
            "requests-new",
            "requests-message",
            TAKEN_BACK,
        ) + LIVE_KINDS

        private const val PHONE = "phone"
        private const val LEAVE = "leave"

        /** The service forgets a phone it has not seen for two months; once a day keeps it well inside that. */
        private val AGAIN_AFTER_MS = 1.days.inWholeMilliseconds

        /** How long a sign-out waits for the service to take the address back. */
        private val LEAVE_WAITS = 5.seconds
    }
}
