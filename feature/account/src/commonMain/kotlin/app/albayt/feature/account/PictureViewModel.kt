package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.AccountRefusal
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.OwnAccount
import app.albayt.core.realtime.OwnAccountState
import app.albayt.core.ui.ScreenViewModel

/**
 * «صورتك» (design v10 A1c), over the person's own account ([OwnAccount]; docs/specs/realtime.md).
 *
 * - **A press chooses and saves at once** (the board's caption). The ring moves to the pressed picture at once, so
 *   a slow service is not a press that did nothing; the account's picture is the service's to change, and the ring
 *   returns to what the account keeps if the choice could not be kept.
 * - **One choice at a time:** a press while one is on its way changes nothing.
 * - **A failure** is said in its cause's line with «أعد المحاولة», which asks for the same picture again
 *   (docs/specs/errors.md, row K7). A press on the picture the account already keeps asks nothing.
 * - **Nobody to choose for** (signed out here or elsewhere, or no name chosen yet): the page leaves.
 *
 * Nothing is counted of a choice: which picture a person has is theirs (tracking plan, rule 2).
 */
class PictureViewModel(private val account: OwnAccount) :
    ScreenViewModel<PictureUiState, PictureIntent, PictureEffect>(shown(account.state.value)) {

    /** The picture the account keeps, as the service last said it. */
    private var kept: Int? = account.state.value.account?.picture

    /** The last picture asked for: what «أعد المحاولة» asks again. */
    private var asked: Int? = null
    private var failures = 0
    private var left = false

    init {
        launch {
            account.state.collect { own ->
                kept = own.account?.picture
                setState { copy(name = own.account?.name, chosen = if (saving) chosen else kept) }
                if (own.account?.name == null) leave()
            }
        }
    }

    override fun handle(intent: PictureIntent) {
        when (intent) {
            PictureIntent.Back -> leave()
            is PictureIntent.Choose -> choose(intent.picture)
            PictureIntent.Retry -> if (currentState.failed != null) choose(asked)
        }
    }

    private fun leave() {
        if (left) return
        left = true
        sendEffect(PictureEffect.Back)
    }

    private fun choose(picture: Int?) {
        if (currentState.saving || currentState.name == null) return
        if (picture == kept) {
            setState { copy(chosen = kept, failed = null) }
            return
        }
        asked = picture
        setState { copy(chosen = picture, saving = true, failed = null) }
        launch {
            when (val answer = account.setPicture(picture)) {
                is Answer.Done -> {
                    failures = 0
                    kept = answer.value.picture
                    setState { copy(chosen = kept, saving = false) }
                }
                is Answer.Refused -> when (answer.why) {
                    // It is so already, or nobody is signed in any more: the account says which, and the page follows.
                    AccountRefusal.AlreadySo,
                    AccountRefusal.NeedsAccount,
                    -> setState { copy(chosen = kept, saving = false) }
                    // The page drew a picture the service does not have, or a refusal that is not a picture's: a
                    // fault of the app, not of the person.
                    AccountRefusal.NoSuchPicture,
                    AccountRefusal.NameTooShort,
                    AccountRefusal.NameTooLong,
                    AccountRefusal.AnOwnerStays,
                    -> failed(Cause.Unexpected)
                }
                is Answer.Failed -> failed(answer.cause)
            }
        }
    }

    /** The choice was not kept: the ring returns to what the account keeps, and the page says why. */
    override fun failed(cause: Cause) {
        if (!currentState.saving) return super.failed(cause)
        val again = failures > 0
        failures++
        setState { copy(chosen = kept, saving = false, failed = Problem.of(cause, again)) }
    }

    private companion object {
        fun shown(own: OwnAccountState) = PictureUiState(name = own.account?.name, chosen = own.account?.picture)
    }
}
