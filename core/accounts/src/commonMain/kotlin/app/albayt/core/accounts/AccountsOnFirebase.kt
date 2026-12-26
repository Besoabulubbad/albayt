package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.AccountNumber
import app.albayt.core.live.AccountRefusal
import app.albayt.core.live.LocalDay
import app.albayt.core.live.PersonId
import app.albayt.core.live.Role
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.OwnAccount
import app.albayt.core.realtime.OwnAccountState
import app.albayt.core.realtime.Realtime
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionRefusal
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.SignInProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put

/**
 * The first real thing behind the seam (docs/specs/realtime.md, "The Android side"; ADR 0054, ADR 0057): the
 * session and the person's own account, on Firebase. Everything else of the seam is answered as a build with no
 * service answers it ([NoService]), so no screen of the owner's page, the schedule, a request to recite or a live
 * is offered by a build that binds this.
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
 *   pass is renewed at once whenever the answer says its claim was changed, so the claim on the phone is its copy.
 *   It is asked again at each start and each time the app returns to the front, and that is how a role given or
 *   taken elsewhere arrives.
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
 * of the function `house` with the same pass, and following who is signed in. [drafts] is what the phone keeps of a
 * request being written; [now] is the phone's clock.
 *
 * [connected] is the phone's own word on whether it has a connection; [scope] carries the quiet work.
 */
@Suppress("TooManyFunctions") // the session's three requests, the account's three, and the steps they share
internal class AccountsOnFirebase(
    private val sheet: ProviderSheet,
    private val signIns: SignIns,
    private val functions: Functions,
    private val kept: KeptSession,
    private val connected: suspend () -> Boolean,
    early: Flow<Boolean>,
    private val scope: CoroutineScope,
    drafts: KeptDraft,
    now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : Realtime by NoService {

    /** One thing at a time changes who is signed in. */
    private val gate = Mutex()

    private val wayIn = MutableStateFlow(kept.wayIn)
    private val sheetHere = MutableStateFlow(true)

    private val sessionState: MutableStateFlow<SessionState>
    private val accountState: MutableStateFlow<OwnAccountState>

    /** The requests to recite, asked of `house` as whoever is signed in. */
    private val requestsSide = RequestsOnFirebase(
        me = { signedIn()?.account },
        ask = { what -> ask(what, HOUSE) },
        drafts = drafts,
        ended = { gate.withLock { if (signedIn() != null) forgetThisPhone() } },
        now = now,
    )
    override val requests: RecitingRequests get() = requestsSide

    init {
        val account = keptAccount()
        sessionState = MutableStateFlow(account?.let { SessionState.SignedIn(it) } ?: signedOut())
        accountState = MutableStateFlow(OwnAccountState(account))
        requestsSide.follow(account)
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
        ways().let { SessionState.SignedOut(it, onTrial = it.isNotEmpty()) }

    /** The state changes before the answer arrives, and the account's before the session's. */
    private fun show(account: Account?, firstName: String? = null) {
        accountState.value = OwnAccountState(account)
        sessionState.value = account?.let { SessionState.SignedIn(it, firstName.takeIf { _ -> it.name == null }) }
            ?: signedOut()
        requestsSide.follow(account)
    }

    private fun signedIn(): SessionState.SignedIn? = sessionState.value as? SessionState.SignedIn

    override val session: Session = object : Session {
        override val state: StateFlow<SessionState> = sessionState

        override suspend fun signIn(with: SignInProvider): Answer<Account, SessionRefusal> = when {
            sessionState.value is SessionState.SignedIn -> Answer.Refused(SessionRefusal.AlreadySignedIn)
            with !in ways() -> Answer.Refused(SessionRefusal.NotOffered)
            // A second press while the first is under way: a screen should never have sent it.
            !gate.tryLock() -> Answer.Failed(Cause.Unexpected)
            else -> try {
                // No connection is said at once, before any sheet is in front (docs/specs/screens/account.md, A4).
                if (connected()) signInWith(with) else Answer.Failed(Cause.Offline)
            } finally {
                gate.unlock()
            }
        }

        override suspend fun signOut(): Answer<Unit, SessionRefusal> = gate.withLock {
            if (signedIn() == null) return Answer.Refused(SessionRefusal.NotSignedIn)
            forgetThisPhone()
            Answer.Done(Unit)
        }

        override suspend fun deleteAccount(): Answer<Unit, AccountRefusal> = gate.withLock {
            val mine = signedIn()?.account ?: return Answer.Refused(AccountRefusal.NeedsAccount)
            when (val asked = ask(DELETE)) {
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

        /**
         * The list of people an account blocked comes with the live, where blocking is asked: the service has no
         * such request yet, and no screen of this build offers one. Asked all the same, it is a fault of the app.
         */
        override suspend fun unblock(person: PersonId): Answer<Unit, AccountRefusal> =
            if (signedIn() == null) Answer.Refused(AccountRefusal.NeedsAccount) else Answer.Failed(Cause.Unexpected)
    }

    /**
     * Asks the service who this person is now, quietly: at each start, and each time the app returns to the front.
     * A role given or taken elsewhere, a name or a picture changed on another phone, and an account deleted
     * elsewhere all arrive this way. A service that cannot be asked changes nothing: the phone keeps what it last
     * knew, and no failure is said for a question nobody asked.
     *
     * The requests to recite are asked for after it, as quietly: nothing tells a phone of an answer, a message or
     * a new request, so this is when a person learns of one without opening its page.
     */
    suspend fun refresh() {
        if (signedIn() == null || !gate.tryLock()) return
        try {
            val before = signedIn() ?: return
            when (val entered = enter()) {
                is Answer.Done -> if (entered.value != before.account) keepAndShow(entered.value, before.firstName)
                is Answer.Refused -> forgetThisPhone()
                is Answer.Failed -> Unit
            }
        } finally {
            gate.unlock()
        }
        if (signedIn() != null) requestsSide.refresh()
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
                is Answer.Done -> if (keepAndShow(entered.value, firstName)) {
                    // Their request to recite, if they have one, is asked for quietly once they are signed in.
                    scope.launch { requestsSide.refresh() }
                    entered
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

    /** `account`'s `enter`: the account as its record has it now. Refused only when the sign-in is no more. */
    private suspend fun enter(): Answer<Account, Unit> = when (val asked = ask(ENTER)) {
        is Asked.Done -> {
            val account = accountOf(asked.given)
            // The claim was changed: the pass is renewed at once, so that it says the role the record holds. A
            // renewal that fails is mended by the next one; the role shown is the record's either way.
            if ((asked.given["renew"] as? JsonPrimitive)?.booleanOrNull == true) signIns.pass(renew = true)
            account?.let { Answer.Done(it) } ?: Answer.Failed(Cause.Unexpected)
        }
        is Asked.Refused -> Answer.Failed(Cause.Unexpected)
        is Asked.Unknown -> Answer.Refused(Unit)
        is Asked.Failed -> Answer.Failed(asked.cause)
    }

    // The account's own requests.

    private suspend fun change(what: JsonObject): Answer<Account, AccountRefusal> = gate.withLock {
        val before = signedIn() ?: return Answer.Refused(AccountRefusal.NeedsAccount)
        when (val asked = ask(what)) {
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
     * One request to [function], `account` unless another is named, as whoever is signed in. A pass the function
     * does not take is renewed once and the request asked again: only a pass refused twice, or a person the service
     * no longer has, is "no more".
     */
    private suspend fun ask(what: JsonObject, function: String = ACCOUNT): Asked {
        var renew = false
        while (true) {
            val pass = when (val held = signIns.pass(renew)) {
                is Pass.Held -> held.word
                Pass.Ended -> return Asked.Unknown(noAccount = true)
                is Pass.Failed -> return Asked.Failed(held.cause)
            }
            val asked = functions.ask(function, pass, what)
            if (asked !is Asked.Unknown || asked.noAccount || renew) return asked
            renew = true
        }
    }

    private fun keepAndShow(account: Account, firstName: String?): Boolean {
        val written = kept.keep(account)
        show(account, firstName)
        return written
    }

    /** What came from the service is forgotten by this phone, and the provider is told to forget its choice. */
    private suspend fun forgetThisPhone() {
        signIns.leave()
        kept.keep(null)
        show(null)
        sheet.forget()
    }

    /** The account in a function's answer, as the seam has it; null for an answer that is not one. */
    private fun accountOf(given: JsonObject): Account? {
        val account = given["account"] as? JsonObject ?: return null
        val id = signIns.kept ?: return null
        val number = account.word("number")?.let(::AccountNumber)?.takeIf { it.wellFormed }
        val role = account.word("role")?.let { word -> Role.entries.firstOrNull { it.name == word && it.signedIn } }
        val since = (account["since"] as? JsonPrimitive)?.intOrNull
        return if (number == null || role == null || since == null) {
            null
        } else {
            Account(
                id = PersonId(id),
                number = number,
                name = account.word("name"),
                picture = (account["picture"] as? JsonPrimitive)?.intOrNull,
                role = role,
                since = LocalDay(since),
            )
        }
    }

    /** A field that holds text, or null: for a field that is not there, is empty of a value, or holds a number. */
    private fun JsonObject.word(field: String): String? =
        (get(field) as? JsonPrimitive)?.takeIf { it !is JsonNull && it.isString }?.content

    private companion object {
        /** The function every request here is one of (`firebase/functions/src/accounts/account.ts`). */
        const val ACCOUNT = "account"

        /** The function a request to recite is asked of (`firebase/functions/src/accounts/requests.ts`). */
        const val HOUSE = "house"

        val ENTER = buildJsonObject { put("ask", "enter") }
        val DELETE = buildJsonObject { put("ask", "delete") }
    }
}
