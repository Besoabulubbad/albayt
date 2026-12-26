package app.albayt.feature.home

import app.albayt.core.domain.MoonToday
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/** Whose way to the account the head draws (design v10 H1, H1c). */
sealed interface HomeAccount {
    /**
     * Nobody is signed in and this build has no way to sign in, which is every published build until the service
     * exists: the chip says «حسابي» and opens حسابي, since a chip that said «دخول» would not be true.
     */
    data object Visitor : HomeAccount

    /** Nobody is signed in and the build has a way in: the board's chip «دخول» (H1c), which opens the sign-in. */
    data object MaySignIn : HomeAccount

    /**
     * A person is signed in (H1): their circle, with their picture or the letter of the name they chose. [name] is
     * null until it is chosen (A4b): the circle is then empty.
     */
    data class Person(val name: String?, val picture: Int?) : HomeAccount
}

/**
 * The main page (design v10 H1): the head with tonight's moon, and its two places, قُرآن and ذِكر. [moon] is computed
 * on the device, and is null only until that is done. [account] is who the head's way to the account is drawn for,
 * as the session says it from the page's first frame. [liveOnAir]: the schedule says a live is on air now, and
 * ذِكر's row carries «مباشر» (H1b); it is never so in a build with no service, nor while the schedule is not known.
 */
data class HomeUiState(
    val moon: MoonToday? = null,
    val account: HomeAccount = HomeAccount.Visitor,
    val liveOnAir: Boolean = false,
) : UiState

sealed interface HomeIntent : UiIntent {
    /** The page is on screen again: the moon is read anew, since a night may have passed. */
    data object Shown : HomeIntent
    data object OpenQuran : HomeIntent

    /** ذِكر: the page of the radio (W2c). */
    data object OpenDhikr : HomeIntent
    data object OpenMoon : HomeIntent
    data object OpenAccount : HomeIntent
}

sealed interface HomeEffect : UiEffect {
    /** Open [key] on top of the main page. */
    data class Navigate(val key: AppNavKey) : HomeEffect
}
