package app.albayt.feature.home

import app.albayt.core.common.DispatcherProvider
import app.albayt.core.domain.CityChoice
import app.albayt.core.domain.GetMoonToday
import app.albayt.core.model.Place
import app.albayt.core.navigation.AccountKey
import app.albayt.core.navigation.DhikrKey
import app.albayt.core.navigation.MoonKey
import app.albayt.core.navigation.QuranHubKey
import app.albayt.core.navigation.SignInKey
import app.albayt.core.realtime.Schedule
import app.albayt.core.realtime.ScheduleState
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionState
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.withContext

/**
 * The main page: tonight's moon, whose way to the account its head draws, and whether a live is on air. The head
 * follows the session and ذِكر's row the schedule (docs/specs/realtime.md): a build with no service has a visitor
 * with no way in and no schedule, so its page is the one it has had since it was built.
 */
class HomeViewModel(
    private val getMoon: GetMoonToday,
    private val choice: CityChoice,
    private val dispatchers: DispatcherProvider,
    session: Session,
    schedule: Schedule,
) : ScreenViewModel<HomeUiState, HomeIntent, HomeEffect>(
    HomeUiState(account = headOf(session.state.value), liveOnAir = onAir(schedule.state.value)),
) {

    /** The chosen city's place, once the device has said whether there is one. */
    private var place: Place? = null
    private var placeRead = false

    init {
        // The moon is read as soon as the city is known, and again whenever another is chosen on the Moon page.
        launch {
            choice.city.collect { city ->
                place = city?.place
                placeRead = true
                readMoon()
            }
        }
        launch { session.state.collect { state -> setState { copy(account = headOf(state)) } } }
        // ذِكر's row follows the schedule by itself: the page is told when a live goes on air and when it ends.
        launch { schedule.state.collect { state -> setState { copy(liveOnAir = onAir(state)) } } }
    }

    override fun handle(intent: HomeIntent) = when (intent) {
        HomeIntent.Shown -> if (placeRead) readMoon() else Unit
        HomeIntent.OpenQuran -> sendEffect(HomeEffect.Navigate(QuranHubKey))
        HomeIntent.OpenDhikr -> sendEffect(HomeEffect.Navigate(DhikrKey))
        HomeIntent.OpenMoon -> sendEffect(HomeEffect.Navigate(MoonKey))
        // «دخول» opens حسابي under the sign-in sheet (A4); «حسابي» and a person's circle open حسابي.
        HomeIntent.OpenAccount -> {
            val signIn = currentState.account == HomeAccount.MaySignIn
            sendEffect(HomeEffect.Navigate(if (signIn) SignInKey else AccountKey))
        }
    }

    /**
     * The phase and the lit part are the same everywhere, so they need no place. The night of the month and its name
     * do (a night starts at sunset), and join the head once a city is chosen on the Moon page.
     */
    private fun readMoon() {
        launch {
            val at = place
            val moon = withContext(dispatchers.default) { getMoon(at) }
            setState { copy(moon = moon) }
        }
    }
}

/**
 * A live is on air, as the schedule says it now: reciting, in a break, or waiting for a reciter who dropped. What
 * was last known is not said once the schedule cannot be known: the row never says «مباشر» by a guess.
 */
private fun onAir(schedule: ScheduleState): Boolean =
    schedule is ScheduleState.Known && schedule.lives.any { it.phase.running }

/** A sign-in under way is a visitor's still, in a build that has a way in. */
private fun headOf(session: SessionState): HomeAccount = when (session) {
    is SessionState.SignedOut -> if (session.offered.isEmpty()) HomeAccount.Visitor else HomeAccount.MaySignIn
    is SessionState.SigningIn -> HomeAccount.MaySignIn
    is SessionState.SignedIn -> HomeAccount.Person(session.account.name, session.account.picture)
}
