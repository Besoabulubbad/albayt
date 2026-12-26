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
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionState
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.withContext

/**
 * The main page: tonight's moon, and whose way to the account its head draws. The head follows the session
 * (docs/specs/realtime.md): a build with no service has a visitor with no way in, so its head is the one it has had
 * since the page was built.
 */
class HomeViewModel(
    private val getMoon: GetMoonToday,
    private val choice: CityChoice,
    private val dispatchers: DispatcherProvider,
    session: Session,
) : ScreenViewModel<HomeUiState, HomeIntent, HomeEffect>(HomeUiState(account = headOf(session.state.value))) {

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

/** A sign-in under way is a visitor's still, in a build that has a way in. */
private fun headOf(session: SessionState): HomeAccount = when (session) {
    is SessionState.SignedOut -> if (session.offered.isEmpty()) HomeAccount.Visitor else HomeAccount.MaySignIn
    is SessionState.SigningIn -> HomeAccount.MaySignIn
    is SessionState.SignedIn -> HomeAccount.Person(session.account.name, session.account.picture)
}
