package app.albayt.app.shared

import app.albayt.core.navigation.AboutKey
import app.albayt.core.navigation.AccountKey
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.navigation.CollectionKey
import app.albayt.core.navigation.DhikrKey
import app.albayt.core.navigation.DownloadsKey
import app.albayt.core.navigation.HomeKey
import app.albayt.core.navigation.MoonCrescentKey
import app.albayt.core.navigation.MoonKey
import app.albayt.core.navigation.MoonMomentsKey
import app.albayt.core.navigation.MoonMonthKey
import app.albayt.core.navigation.MoonNowKey
import app.albayt.core.navigation.MoonRemindersKey
import app.albayt.core.navigation.MoonSunKey
import app.albayt.core.navigation.MoonWhyKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.MushafSearchKey
import app.albayt.core.navigation.NoteKey
import app.albayt.core.navigation.QuranHubKey
import app.albayt.core.navigation.SettingsKey
import app.albayt.core.navigation.SourcesKey
import app.albayt.core.navigation.WhatWeKeepKey

/**
 * Whether the recitation's dock shows under the page of [key] (ADR 0051): on the main page and in the sound's own
 * place, which for the recitation is every page of قُرآن, and nowhere else. Where it does not show, the sound goes
 * on; the nearest control is on the main page, and on Android in the phone's notification and on its lock screen.
 *
 * This function alone decides it. Every page has its own line: a page added to the app without one here does not
 * compile, so none gets the dock, or goes without it, by accident. Turning the decision back is a change to this
 * function alone. The radio and the live will have their own places when their stages build them: ذِكر's pages and
 * the main page.
 *
 * The page of a required update (U4) is not a place in the history: while it holds the app nothing else is drawn,
 * the dock included (`AppScaffold`).
 */
@Suppress("CyclomaticComplexMethod") // one line for each page: the list is the point
internal fun dockShowsOn(key: AppNavKey): Boolean = when (key) {
    // The main page.
    HomeKey -> true
    // قُرآن: the index (the shelf is its third tab), the search, «التنزيلات», a collection's own page, and the page
    // a note is written on.
    QuranHubKey -> true
    is MushafSearchKey -> true
    DownloadsKey -> true
    is CollectionKey -> true
    is NoteKey -> true
    // The reader has its own player bar in that slot, so the two never stack (Q4b).
    is MushafKey -> false
    // ذِكر is the radio's place, not the recitation's: this dock, which is the recitation's, does not show there.
    // The radio's own dock shows there when it is built (the map of stage 4, version 8).
    DhikrKey -> false
    // The Moon's pages.
    MoonKey -> false
    MoonMonthKey -> false
    MoonCrescentKey -> false
    MoonMomentsKey -> false
    MoonSunKey -> false
    MoonWhyKey -> false
    MoonNowKey -> false
    MoonRemindersKey -> false
    // حسابي, الإعدادات and the pages under them.
    AccountKey -> false
    SettingsKey -> false
    AboutKey -> false
    SourcesKey -> false
    WhatWeKeepKey -> false
}
