package app.albayt.feature.account

import app.albayt.core.domain.UsageCounting
import app.albayt.core.platform.AppUpdates
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionState
import app.albayt.core.ui.ScreenViewModel

/**
 * «ما نحفظه عنك»: the switch of usage counts, and whom the page is for. A signed-in person is shown what the service
 * keeps of them, and a person who holds a role the line that stands in the switch's place; the session says both,
 * from the page's first frame ([Session]; docs/specs/realtime.md).
 */
class WhatWeKeepViewModel(private val usage: UsageCounting, updates: AppUpdates, session: Session) :
    ScreenViewModel<WhatWeKeepUiState, WhatWeKeepIntent, WhatWeKeepEffect>(
        // The word of a new version reaches only the app that updates itself, in a build that has Firebase.
        WhatWeKeepUiState(counts = usage.available, told = updates.supported && usage.available)
            .of(session.state.value),
    ) {

    init {
        launch { usage.on.collect { setState { copy(counting = it) } } }
        launch { session.state.collect { state -> setState { of(state) } } }
    }

    override fun handle(intent: WhatWeKeepIntent) {
        when (intent) {
            WhatWeKeepIntent.Back -> sendEffect(WhatWeKeepEffect.Back)
            // Turning it off stops the counting at once and forgets what this phone sent before (ADR 0039).
            is WhatWeKeepIntent.Count -> launch { usage.set(intent.on) }
        }
    }
}

/** The page as [session] says whom it is for. While a sign-in is under way nothing is known, and it stays as it was. */
private fun WhatWeKeepUiState.of(session: SessionState): WhatWeKeepUiState = when (session) {
    is SessionState.SignedOut -> copy(signedIn = false, holdsRole = false)
    is SessionState.SigningIn -> this
    is SessionState.SignedIn -> copy(signedIn = true, holdsRole = session.account.role.holdsARole)
}
