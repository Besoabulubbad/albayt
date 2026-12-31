package app.albayt.feature.account

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.Provider
import app.albayt.core.analytics.ScreenName
import app.albayt.core.analytics.ScreenStateCode
import app.albayt.core.analytics.SignInOutcome
import app.albayt.core.analytics.SignInReason
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.AccountRefusal
import app.albayt.core.live.AccountRules
import app.albayt.core.live.RequestState
import app.albayt.core.live.Role
import app.albayt.core.live.deleteRefusal
import app.albayt.core.live.nameAsKept
import app.albayt.core.live.nameRefusal
import app.albayt.core.navigation.AboutKey
import app.albayt.core.navigation.PictureKey
import app.albayt.core.navigation.RecitingRequestKey
import app.albayt.core.navigation.RulesKey
import app.albayt.core.navigation.SettingsKey
import app.albayt.core.navigation.WhatWeKeepKey
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.OwnAccount
import app.albayt.core.realtime.RecitingRequests
import app.albayt.core.realtime.RequestsState
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionRefusal
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate

/**
 * حسابي (design v10 A1, A1b), with the sheets that open over it: «الدخول» (A4), the name people see (A4b) and
 * «عدّل», and the question before خروج. It is built over the seam to the service ([Session], [OwnAccount];
 * docs/specs/realtime.md) and never learns what is behind it.
 *
 * - **Whom the page is shown to is the session's to say,** from the page's first frame. A build with no service
 *   has a visitor with no way in, so its page is the one it has had since it was built, and nothing here is ever
 *   asked of the service.
 * - **The service decides.** A request changes nothing on the page by itself: the page follows the session, and an
 *   answer only closes the sheet that asked, or says in it why it could not be done.
 * - **An answer is one of three, and each is said in its own words.** Done says nothing. A refusal is the rules'
 *   own: a name the service does not take is said under the field, in the line that says what a name may be. A
 *   failure is one of the nine causes and is said in that cause's line, with «أعد المحاولة»
 *   (docs/specs/errors.md, rows K5 to K8). A sheet that failed stays, with what was typed.
 * - **The name's sheet opens by itself after a first sign-in** ([NameSheet.first]): an account has no name until
 *   its person chooses one, and the page shows nothing of the account before that.
 * - **«احذف حسابي» asks first,** and says what goes and what stays before anything is asked of the service. The
 *   service deletes; when it has, the session says nobody is signed in, and the page is a visitor's. An owner's
 *   account is not deleted from the app: the row is not shown to one, and a refusal that arrives all the same is said
 *   in the sheet.
 * - **[signInOpen]:** the page was opened by the main page's «دخول», so the sheet «الدخول» is open over it at once,
 *   if this build has a way in.
 *
 * Counted (tracking plan v3.15, Q11 and Q13): `sign_in_prompt` each time the sheet opens here, `sign_in_result` for
 * each sign-in that ends, and the sign-in's dead end once in a visit (`screen_state`). Nothing is sent of a person
 * who holds a role, and nothing of the account itself: no name, no number, no picture.
 */
class AccountViewModel(
    signInOpen: Boolean,
    private val session: Session,
    private val account: OwnAccount,
    private val analytics: Analytics,
    private val requests: RecitingRequests,
) : ScreenViewModel<AccountUiState, AccountIntent, AccountEffect>(firstState(session.state.value, signInOpen)) {

    /** How many sign-ins in a row failed: the second says more than the first. */
    private var signInFailures = 0
    private var nameFailures = 0
    private var leaveFailures = 0
    private var deleteFailures = 0
    private var deadEndCounted = false

    init {
        if (currentState.signIn != null) analytics.log(AnalyticsEvent.SignInPrompt(SignInReason.Account))
        setState { copy(reciting = recitingRow(session.state.value, requests.state.value)) }
        launch { session.state.collect(::follow) }
        // The row of the request to recite follows who is there and where their request stands.
        launch {
            combine(session.state, requests.state, ::recitingRow).collect { row -> setState { copy(reciting = row) } }
        }
    }

    @Suppress("CyclomaticComplexMethod") // one line for each thing the page can be asked: the list is the point
    override fun handle(intent: AccountIntent) {
        when (intent) {
            AccountIntent.Back -> sendEffect(AccountEffect.Back)
            AccountIntent.OpenSettings -> sendEffect(AccountEffect.Open(SettingsKey))
            AccountIntent.OpenAbout -> sendEffect(AccountEffect.Open(AboutKey))
            AccountIntent.OpenRules -> sendEffect(AccountEffect.Open(RulesKey))
            AccountIntent.OpenWhatWeKeep -> sendEffect(AccountEffect.Open(WhatWeKeepKey))
            AccountIntent.OpenReciting ->
                if (currentState.reciting != null) sendEffect(AccountEffect.Open(RecitingRequestKey))
            AccountIntent.OpenPicture -> openPicture()
            AccountIntent.AskSignIn -> askSignIn()
            is AccountIntent.SignIn -> signIn(intent.with)
            AccountIntent.RetrySignIn -> currentState.signIn?.failedWith?.let(::signIn)
            AccountIntent.CloseSignIn -> closeSignIn()
            AccountIntent.Edit -> edit()
            is AccountIntent.NameTyped -> typed(intent.text)
            AccountIntent.SaveName -> saveName()
            AccountIntent.CloseName -> closeName()
            AccountIntent.CopyNumber -> copyNumber()
            AccountIntent.CopiedShown -> setState { copy(copied = false) }
            AccountIntent.AskLeave -> askLeave()
            is AccountIntent.AnswerLeave -> answerLeave(intent.leave)
            AccountIntent.AskDelete -> askDelete()
            is AccountIntent.AnswerDelete -> answerDelete(intent.delete)
        }
    }

    /** The page follows the session: who is there, and which sheets still have something to ask. */
    private fun follow(state: SessionState) {
        when (state) {
            is SessionState.SignedOut -> setState {
                val ways = waysOf(state)
                copy(
                    who = AccountWho.Visitor(ways, state.onTrial),
                    // A sheet that offers a way this build does not have is not shown. One whose way this phone
                    // turned out not to have stays, to say so.
                    signIn = when {
                        ways.isNotEmpty() -> signIn?.copy(ways = ways)
                        state.noneHere -> signIn?.let { SignInSheet(ways, noneHere = true) }
                        else -> null
                    },
                    naming = null,
                    leaving = null,
                    deleting = null,
                    copied = false,
                )
            }
            // The provider's sheet is in front, or its answer is being checked: the page is the visitor's still.
            is SessionState.SigningIn -> setState { copy(signIn = signIn?.copy(busy = state.with, failed = null)) }
            is SessionState.SignedIn -> setState {
                val member = memberOf(state.account)
                copy(
                    who = member,
                    signIn = null,
                    naming = when {
                        // An account has no name until its person chooses one: the sheet asks, by itself.
                        member.name == null -> naming ?: firstName(state.firstName)
                        // The name was chosen: the sheet that asked for it has nothing left to ask.
                        naming?.first == true -> null
                        else -> naming
                    },
                )
            }
        }
    }

    // «الدخول» (A4).

    private fun askSignIn() {
        val ways = (currentState.who as? AccountWho.Visitor)?.ways.orEmpty()
        if (ways.isEmpty() || currentState.signIn != null) return
        signInFailures = 0
        setState { copy(signIn = SignInSheet(ways)) }
        analytics.log(AnalyticsEvent.SignInPrompt(SignInReason.Account))
    }

    private fun closeSignIn() {
        // A sign-in under way is the provider's to end: its sheet is in front, and closing ours would hide it.
        if (currentState.signIn?.busy != null) return
        setState { copy(signIn = null) }
    }

    private fun signIn(with: SignInProvider) {
        val sheet = currentState.signIn ?: return
        if (sheet.busy != null || with !in sheet.ways) return
        setState { copy(signIn = sheet.copy(busy = with, failed = null, failedWith = null)) }
        launch {
            when (val answer = session.signIn(with)) {
                is Answer.Done -> {
                    signInFailures = 0
                    // "People who hold a role are never counted" (tracking plan, rule 6): not this once either.
                    if (!answer.value.role.holdsARole) count(SignInOutcome.Done, with)
                    setState { copy(signIn = null) }
                }
                is Answer.Refused -> when (answer.why) {
                    // The person closed the provider's sheet: nothing happened, and nothing is said.
                    SessionRefusal.Cancelled -> {
                        count(SignInOutcome.Cancel, with)
                        setState { copy(signIn = signIn?.copy(busy = null)) }
                    }
                    // Someone is signed in already: the session says who, and the page follows it.
                    SessionRefusal.AlreadySignedIn -> setState { copy(signIn = null) }
                    // A way the sheet drew and the build does not have is a fault of the app, not of the person.
                    // A phone with no Google services: the sheet already says so, in its own sentence.
                    SessionRefusal.NotOffered ->
                        if (currentState.signIn?.noneHere == true) {
                            count(SignInOutcome.Error, with)
                        } else {
                            signInFailed(with, Cause.Unexpected)
                        }
                    SessionRefusal.NotSignedIn -> signInFailed(with, Cause.Unexpected)
                }
                is Answer.Failed -> signInFailed(with, answer.cause)
            }
        }
    }

    private fun signInFailed(with: SignInProvider, cause: Cause) {
        count(SignInOutcome.Error, with)
        val again = signInFailures > 0
        signInFailures++
        setState { copy(signIn = signIn?.copy(busy = null, failed = Problem.of(cause, again), failedWith = with)) }
        if (!deadEndCounted) {
            deadEndCounted = true
            val state = if (cause == Cause.Offline) ScreenStateCode.Offline else ScreenStateCode.Error
            analytics.log(AnalyticsEvent.ScreenState(ScreenName.SignIn, state))
        }
    }

    private fun count(outcome: SignInOutcome, with: SignInProvider) {
        val provider = when (with) {
            SignInProvider.Google -> Provider.Google
            SignInProvider.Apple -> Provider.Apple
        }
        analytics.log(AnalyticsEvent.SignInResult(outcome, provider))
    }

    // The name people see (A4b, «عدّل»).

    private fun edit() {
        val member = currentState.who as? AccountWho.Member ?: return
        if (currentState.naming != null) return
        nameFailures = 0
        setState { copy(naming = NameSheet(first = false, text = member.name.orEmpty())) }
    }

    /** The field's words, kept to a name's length: a key past it changes nothing. */
    private fun typed(text: String) {
        val naming = currentState.naming ?: return
        if (naming.saving) return
        setState { copy(naming = naming.copy(text = typedOf(text), refused = false, failed = null)) }
    }

    private fun saveName() {
        val naming = currentState.naming ?: return
        if (naming.saving || nameRefusal(naming.text) != null) return
        // The same name asks nothing of the service.
        if (!naming.first && nameAsKept(naming.text) == (currentState.who as? AccountWho.Member)?.name) {
            setState { copy(naming = null) }
            return
        }
        setState { copy(naming = naming.copy(saving = true, refused = false, failed = null)) }
        launch {
            when (val answer = account.setName(naming.text)) {
                // The page shows the name with the answer, so that no frame shows an account without one.
                is Answer.Done -> setState { copy(who = memberOf(answer.value), naming = null) }
                is Answer.Refused -> when (answer.why) {
                    AccountRefusal.NameTooShort, AccountRefusal.NameTooLong ->
                        setState { copy(naming = this.naming?.copy(saving = false, refused = true)) }
                    // It is so already, or nobody is signed in any more: the session says which, and the page follows.
                    AccountRefusal.AlreadySo, AccountRefusal.NeedsAccount -> setState { copy(naming = null) }
                    // Not a name's refusals: a fault of the app.
                    AccountRefusal.NoSuchPicture, AccountRefusal.AnOwnerStays -> nameFailed(Cause.Unexpected)
                }
                is Answer.Failed -> nameFailed(answer.cause)
            }
        }
    }

    private fun nameFailed(cause: Cause) {
        val again = nameFailures > 0
        nameFailures++
        setState { copy(naming = naming?.copy(saving = false, failed = Problem.of(cause, again))) }
    }

    /**
     * The sheet is left with no name kept. «عدّل» closes and changes nothing. After a first sign-in the account
     * still has no name, and the page has nothing to show without one: حسابي is left, and asks again the next time
     * it is opened.
     */
    private fun closeName() {
        val naming = currentState.naming ?: return
        if (naming.saving) return
        if (naming.first) sendEffect(AccountEffect.Back) else setState { copy(naming = null) }
    }

    /** The pictures are chosen by a person who has a name: its letter is the first of them. */
    private fun openPicture() {
        val member = currentState.who as? AccountWho.Member ?: return
        if (member.name == null) return
        setState { copy(naming = null) }
        sendEffect(AccountEffect.Open(PictureKey))
    }

    private fun copyNumber() {
        val member = currentState.who as? AccountWho.Member ?: return
        sendEffect(AccountEffect.Copy(member.number))
        setState { copy(copied = true) }
    }

    // خروج.

    private fun askLeave() {
        if (currentState.who !is AccountWho.Member || currentState.leaving != null) return
        if (currentState.deleting != null) return
        leaveFailures = 0
        setState { copy(leaving = LeaveSheet()) }
    }

    private fun answerLeave(leave: Boolean) {
        val leaving = currentState.leaving ?: return
        if (leaving.busy) return
        if (!leave) {
            setState { copy(leaving = null) }
            return
        }
        setState { copy(leaving = LeaveSheet(busy = true)) }
        launch {
            when (val answer = session.signOut()) {
                // Signed out, or nobody was signed in: the session says so, and the page is a visitor's again.
                is Answer.Done, is Answer.Refused -> setState { copy(leaving = null) }
                is Answer.Failed -> {
                    val again = leaveFailures > 0
                    leaveFailures++
                    setState { copy(leaving = LeaveSheet(failed = Problem.of(answer.cause, again))) }
                }
            }
        }
    }

    // «احذف حسابي».

    private fun askDelete() {
        val member = currentState.who as? AccountWho.Member ?: return
        // An owner's account is not deleted from the app (the rules' `deleteRefusal`): the row is not shown to one.
        if (deleteRefusal(member.role) != null) return
        if (currentState.deleting != null || currentState.leaving != null) return
        deleteFailures = 0
        setState { copy(deleting = DeleteSheet()) }
    }

    private fun answerDelete(delete: Boolean) {
        val deleting = currentState.deleting ?: return
        if (deleting.busy) return
        // The service has said no once: asking again would be answered the same.
        if (!delete || deleting.refused) {
            setState { copy(deleting = null) }
            return
        }
        setState { copy(deleting = DeleteSheet(busy = true)) }
        launch {
            when (val answer = session.deleteAccount()) {
                // Deleted: the session says nobody is signed in, and the page is a visitor's again.
                is Answer.Done -> setState { copy(deleting = null) }
                is Answer.Refused -> when (answer.why) {
                    AccountRefusal.AnOwnerStays -> setState { copy(deleting = DeleteSheet(refused = true)) }
                    // Nobody is signed in any more: the session says so, and the page follows it.
                    AccountRefusal.NeedsAccount -> setState { copy(deleting = null) }
                    // Not a deletion's refusals: a fault of the app.
                    AccountRefusal.NameTooShort,
                    AccountRefusal.NameTooLong,
                    AccountRefusal.NoSuchPicture,
                    AccountRefusal.AlreadySo,
                    -> deleteFailed(Cause.Unexpected)
                }
                is Answer.Failed -> deleteFailed(answer.cause)
            }
        }
    }

    private fun deleteFailed(cause: Cause) {
        val again = deleteFailures > 0
        deleteFailures++
        setState { copy(deleting = deleting?.let { DeleteSheet(failed = Problem.of(cause, again)) }) }
    }

    /**
     * Work of this page that threw what nothing caught: the sheet that was asking says so and stays, so nothing is
     * left turning. With no sheet asking, the shell says it over the page.
     */
    override fun failed(cause: Cause) {
        val state = currentState
        val signingIn = state.signIn?.busy
        when {
            signingIn != null -> signInFailed(signingIn, cause)
            state.naming?.saving == true -> nameFailed(cause)
            state.leaving?.busy == true -> setState { copy(leaving = LeaveSheet(failed = Problem.of(cause))) }
            state.deleting?.busy == true -> deleteFailed(cause)
            else -> super.failed(cause)
        }
    }

    private companion object {
        fun firstState(session: SessionState, signInOpen: Boolean): AccountUiState = when (session) {
            is SessionState.SignedOut -> waysOf(session).let { ways ->
                AccountUiState(
                    who = AccountWho.Visitor(ways, session.onTrial),
                    signIn = SignInSheet(ways).takeIf { signInOpen && ways.isNotEmpty() },
                )
            }
            // A sign-in was under way when the page was made anew: its sheet is shown until the session says more.
            is SessionState.SigningIn ->
                AccountUiState(AccountWho.Visitor(), signIn = SignInSheet(listOf(session.with), busy = session.with))
            is SessionState.SignedIn -> memberOf(session.account).let { member ->
                AccountUiState(who = member, naming = firstName(session.firstName).takeIf { member.name == null })
            }
        }

        /** The ways in, in the order the board draws them: Google, then Apple. */
        fun waysOf(state: SessionState.SignedOut): List<SignInProvider> =
            SignInProvider.entries.filter { it in state.offered }

        fun memberOf(account: Account) = AccountWho.Member(
            name = account.name,
            picture = account.picture,
            role = account.role,
            number = account.number.digits,
            since = LocalDate.fromEpochDays(account.since.epochDay),
        )

        /** The sheet of A4b as it opens: its field starts with the first name the provider gave, if it gave one. */
        fun firstName(given: String?) = NameSheet(first = true, text = typedOf(given.orEmpty()))

        fun typedOf(text: String): String = text.take(AccountRules.LONGEST_NAME)
    }
}

/**
 * The row of the request to recite, as the seam says who is there and what they have (ADR 0054): a member with no
 * role is offered to ask; a person with a request, answered or not, is shown it; a visitor, a person who has not
 * chosen a name yet, a person who holds a role and has no request, and anyone in a build whose service keeps no
 * requests have no row.
 */
internal fun recitingRow(session: SessionState, state: RequestsState): RecitingRow? {
    val who = (session as? SessionState.SignedIn)?.account ?: return null
    if (!state.served || who.name == null) return null
    val mine = state.mine?.request?.state?.takeIf { it != RequestState.TakenBack }
    return when {
        mine != null -> RecitingRow.Mine(mine)
        who.role == Role.Member -> RecitingRow.Ask
        else -> null
    }
}
