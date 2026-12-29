package app.albayt.feature.account

import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/** The public privacy page, as the site serves it (docs/specs/public-pages.md). `tooling/check/site.sh` reads it. */
internal const val PRIVACY_PAGE = "https://besoabulubbad.github.io/albayt/privacy/"

/**
 * «ما نحفظه عنك» (design v10 A9). [counting] is the switch «ساعدنا بتحسين البيت»: null until it is read from the
 * device, and on until the person turns it off. [counts] is false in a build that counts nothing (a developer's
 * build, the iPhone app for now): the page then says nothing about counting, since nothing is counted. [told] is
 * true in the app that updates itself and is told at once when a version is published (ADR 0049): to be told, the
 * install has a random number with Firebase's messaging, and the page says so.
 *
 * [signedIn] is whether a person is signed in on this phone: the page then lists what is kept with the service
 * («عندنا»). [holdsRole], the person holds a role, and is never counted whatever the switch says (ADR 0039): the
 * page says so in the switch's place. Both are false in a build with no service, whose page is as it has been.
 *
 * [addressKept]: the service holds this phone's address with the person's account, so that a notice reaches it
 * (ADR 0054, its amendment). The page then has its row, and says that it is the number Google knows the install by.
 * A row is shown only for what is kept today.
 *
 * [remindersKept]: the person asked to be reminded of a live, or to be told of every live, and the service keeps
 * that with their account (ADR 0054, amended). [livesKept]: they set a live that has not begun, and the service keeps
 * its plan with their time zone. [blockedKept]: they blocked somebody in a live, and the account keeps whom. Each has
 * its row while it is so.
 *
 * [pageUnopened]: the public privacy page was asked for and nothing on this phone opens a page, so its row says the
 * page's address instead.
 */
data class WhatWeKeepUiState(
    val counts: Boolean,
    val counting: Boolean? = null,
    val told: Boolean = false,
    val signedIn: Boolean = false,
    val holdsRole: Boolean = false,
    val addressKept: Boolean = false,
    val remindersKept: Boolean = false,
    val livesKept: Boolean = false,
    val blockedKept: Boolean = false,
    val pageUnopened: Boolean = false,
) : UiState

sealed interface WhatWeKeepIntent : UiIntent {
    data object Back : WhatWeKeepIntent

    /** The switch «ساعدنا بتحسين البيت». */
    data class Count(val on: Boolean) : WhatWeKeepIntent

    /** The row «صفحة الخصوصية». */
    data object OpenPage : WhatWeKeepIntent

    /** Nothing on this phone opens a page. */
    data object PageUnopened : WhatWeKeepIntent
}

sealed interface WhatWeKeepEffect : UiEffect {
    data object Back : WhatWeKeepEffect

    /** Open [address] in the phone's browser. */
    data class OpenPage(val address: String) : WhatWeKeepEffect
}
