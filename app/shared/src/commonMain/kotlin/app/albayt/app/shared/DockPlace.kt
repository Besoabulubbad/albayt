package app.albayt.app.shared

import app.albayt.core.model.Sound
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
import app.albayt.core.navigation.QuranHubKey
import app.albayt.core.navigation.RadioKey
import app.albayt.core.navigation.SettingsKey
import app.albayt.core.navigation.SourcesKey
import app.albayt.core.navigation.WhatWeKeepKey

/**
 * Whether the dock of [sound] shows under the page of [key] (ADR 0051): on the main page and in the sound's own
 * place, and nowhere else. For the recitation that place is every page of قُرآن; for the radio it is ذِكر's pages.
 * Where a dock does not show, the sound goes on; the nearest control is on the main page, and on Android in the
 * phone's notification and on its lock screen.
 *
 * This function alone decides it. Every page has its own line for each sound: a page added to the app without one
 * does not compile, so none gets a dock, or goes without it, by accident. Turning the decision back is a change to
 * this function alone. A live will have its own lines when its stage builds it.
 *
 * Only one sound plays at a time (ADR 0038, "One sound"), so the shell asks this for the one that plays, and the two
 * docks never show together.
 *
 * The page of a required update (U4) is not a place in the history: while it holds the app nothing else is drawn,
 * the dock included (`AppScaffold`).
 */
internal fun dockShowsOn(sound: Sound, key: AppNavKey): Boolean = when (sound) {
    Sound.Recitation -> recitationsDockShowsOn(key)
    Sound.Radio -> radiosDockShowsOn(key)
}

@Suppress("CyclomaticComplexMethod") // one line for each page: the list is the point
private fun recitationsDockShowsOn(key: AppNavKey): Boolean = when (key) {
    // The main page.
    HomeKey -> true
    // قُرآن: the index (the shelf is its third tab), the search, «التنزيلات», and a collection's own page.
    QuranHubKey -> true
    is MushafSearchKey -> true
    DownloadsKey -> true
    is CollectionKey -> true
    // The reader has its own player bar in that slot, so the two never stack (Q4b).
    is MushafKey -> false
    // ذِكر's pages are the radio's place, not the recitation's.
    DhikrKey -> false
    RadioKey -> false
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

@Suppress("CyclomaticComplexMethod") // one line for each page: the list is the point
private fun radiosDockShowsOn(key: AppNavKey): Boolean = when (key) {
    // The main page.
    HomeKey -> true
    // ذِكر's pages: the page itself and the radio's own page (R1).
    DhikrKey -> true
    RadioKey -> true
    // قُرآن's pages are the recitation's place, not the radio's.
    QuranHubKey -> false
    is MushafSearchKey -> false
    DownloadsKey -> false
    is CollectionKey -> false
    // The reader: the radio plays on there with no bar of its own in this version. Whether the radio's dock takes
    // the reader's slot, as the design answers say, is still open (the map of stage 4, point 20).
    is MushafKey -> false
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
