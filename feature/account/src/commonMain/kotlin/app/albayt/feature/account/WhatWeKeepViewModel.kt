package app.albayt.feature.account

import app.albayt.core.domain.UsageCounting
import app.albayt.core.platform.AppUpdates
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.Notices
import app.albayt.core.realtime.NoticesState
import app.albayt.core.realtime.OwnAccount
import app.albayt.core.realtime.Schedule
import app.albayt.core.realtime.ScheduleState
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionState
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.flow.combine

/**
 * «ما نحفظه عنك»: the switch of usage counts, and whom the page is for. A signed-in person is shown what the service
 * keeps of them, and a person who holds a role the line that stands in the switch's place; the session says both,
 * from the page's first frame ([Session]; docs/specs/realtime.md). Whether the service holds this phone's address
 * with the account is what the seam says of the account's notices ([Notices]): it holds one exactly while the phone
 * is told. Whether it keeps a reminder or a live of theirs is what the schedule says ([Schedule]).
 */
class WhatWeKeepViewModel(
    private val usage: UsageCounting,
    updates: AppUpdates,
    private val session: Session,
    notices: Notices = NoService.notices,
    schedule: Schedule = NoService.schedule,
    own: OwnAccount = NoService.account,
) : ScreenViewModel<WhatWeKeepUiState, WhatWeKeepIntent, WhatWeKeepEffect>(
    // The word of a new version reaches only the app that updates itself, in a build that has Firebase.
    WhatWeKeepUiState(counts = usage.available, told = updates.supported && usage.available)
        .of(session.state.value)
        .copy(addressKept = notices.state.value.kept()),
) {

    init {
        launch { usage.on.collect { setState { copy(counting = it) } } }
        launch { session.state.collect { state -> setState { of(state) } } }
        launch { own.state.collect { state -> setState { copy(blockedKept = state.blocked.isNotEmpty()) } } }
        launch { notices.state.collect { state -> setState { copy(addressKept = state.kept()) } } }
        // What the schedule says is kept for whoever is signed in: their reminders, and the lives they set.
        launch {
            schedule.state.combine(session.state) { lives, who -> lives to who }.collect { (lives, who) ->
                val coming = (lives as? ScheduleState.Known)?.lives.orEmpty()
                val me = (who as? SessionState.SignedIn)?.account?.id
                setState {
                    copy(
                        // "Tell me of every live" joins this row with its switch, which no page has yet.
                        remindersKept = me != null && coming.any { it.reminded },
                        livesKept = me != null && coming.any { it.reciter.id == me && !it.phase.running },
                    )
                }
            }
        }
    }

    override fun handle(intent: WhatWeKeepIntent) {
        when (intent) {
            WhatWeKeepIntent.Back -> sendEffect(WhatWeKeepEffect.Back)
            // Turning it off stops the counting at once and forgets what this phone sent before (ADR 0039).
            is WhatWeKeepIntent.Count -> write { usage.set(intent.on) }
            WhatWeKeepIntent.OpenPage -> sendEffect(WhatWeKeepEffect.OpenPage(PRIVACY_PAGE))
            WhatWeKeepIntent.PageUnopened -> setState { copy(pageUnopened = true) }
        }
    }
}

/** The service holds this phone's address exactly while the phone is told of its person's account. */
private fun NoticesState.kept(): Boolean = this is NoticesState.Here && arrive

/** The page as [session] says whom it is for. While a sign-in is under way nothing is known, and it stays as it was. */
private fun WhatWeKeepUiState.of(session: SessionState): WhatWeKeepUiState = when (session) {
    is SessionState.SignedOut -> copy(signedIn = false, holdsRole = false)
    is SessionState.SigningIn -> this
    is SessionState.SignedIn -> copy(signedIn = true, holdsRole = session.account.role.holdsARole)
}
