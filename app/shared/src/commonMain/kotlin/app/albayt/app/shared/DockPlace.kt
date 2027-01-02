package app.albayt.app.shared

import app.albayt.core.model.Sound
import app.albayt.core.navigation.AboutKey
import app.albayt.core.navigation.AccountKey
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.navigation.BlockedKey
import app.albayt.core.navigation.ClipKey
import app.albayt.core.navigation.CollectionKey
import app.albayt.core.navigation.DailyHizbsKey
import app.albayt.core.navigation.DailyReadingKey
import app.albayt.core.navigation.DailyTimesKey
import app.albayt.core.navigation.DhikrKey
import app.albayt.core.navigation.DownloadsKey
import app.albayt.core.navigation.FindingAyahsKey
import app.albayt.core.navigation.FindingKey
import app.albayt.core.navigation.HomeKey
import app.albayt.core.navigation.HouseAccountsKey
import app.albayt.core.navigation.HouseAirKey
import app.albayt.core.navigation.HouseChosenKey
import app.albayt.core.navigation.HouseKey
import app.albayt.core.navigation.HousePartsKey
import app.albayt.core.navigation.HousePersonKey
import app.albayt.core.navigation.HouseRecordKey
import app.albayt.core.navigation.HouseRequestKey
import app.albayt.core.navigation.HouseRequestsKey
import app.albayt.core.navigation.HouseSubjectsKey
import app.albayt.core.navigation.LiveKey
import app.albayt.core.navigation.LivePlanKey
import app.albayt.core.navigation.LiveScheduleKey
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
import app.albayt.core.navigation.PictureKey
import app.albayt.core.navigation.QuranHubKey
import app.albayt.core.navigation.QuranHubTabKey
import app.albayt.core.navigation.RadioKey
import app.albayt.core.navigation.RadioSettingsKey
import app.albayt.core.navigation.ReciteKey
import app.albayt.core.navigation.RecitingRequestKey
import app.albayt.core.navigation.RootNoteKey
import app.albayt.core.navigation.RulesKey
import app.albayt.core.navigation.SettingsAccountNewsKey
import app.albayt.core.navigation.SettingsAppearanceKey
import app.albayt.core.navigation.SettingsKey
import app.albayt.core.navigation.SettingsMoonKey
import app.albayt.core.navigation.SettingsTextFormKey
import app.albayt.core.navigation.SignInKey
import app.albayt.core.navigation.SourcesKey
import app.albayt.core.navigation.StudyAlikeKey
import app.albayt.core.navigation.StudyAyahKey
import app.albayt.core.navigation.StudyBesideKey
import app.albayt.core.navigation.StudyCompareKey
import app.albayt.core.navigation.StudyFoundKey
import app.albayt.core.navigation.StudySearchKey
import app.albayt.core.navigation.StudySearchStartKey
import app.albayt.core.navigation.StudyWalkKey
import app.albayt.core.navigation.StudyWordKey
import app.albayt.core.navigation.WallpaperKey
import app.albayt.core.navigation.WallpapersKey
import app.albayt.core.navigation.WhatWeKeepKey

/**
 * Whether the dock of [sound] shows under the page of [key] (ADR 0051): on the main page and in the sound's own
 * place, and nowhere else. For the recitation that place is every page of قُرآن; for the radio it is ذِكر's pages.
 * Where a dock does not show, the sound goes on; the nearest control is on the main page, and on Android in the
 * phone's notification and on its lock screen.
 *
 * **A page that holds the sound's own control shows no dock** (ADR 0051): the reader for the recitation, which has
 * its player bar; ذِكر and the radio's own page for the radio, which have its dial; and the reader for the radio
 * too, which draws the radio's dock itself in its player bar's slot. Two controls for one sound on one page would
 * say the same thing twice. So the shell's dock for the radio shows on the main page and on the one page of ذِكر
 * that has no dial of its own: «مواعيد البث», the page of every live.
 *
 * This function alone decides it. Every page has its own line for each sound: a page added to the app without one
 * does not compile, so none gets a dock, or goes without it, by accident. Turning the decision back is a change to
 * this function alone.
 *
 * **A live's dock** (W2e; docs/specs/live-heard-beside.md) shows on the main page and on the pages of ذِكر that have
 * no control of its own: «مواعيد البث», and the radio's page with its settings, whose dial is another sound's. ذِكر
 * itself has the live's card, and the live's own page and the reciter's have its foot. The reader draws the live's
 * dock itself, in its player bar's slot, as it draws the radio's.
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
    Sound.Live -> livesDockShowsOn(key)
    // A clip is heard on the page it is set up on, and nowhere else.
    Sound.Clip -> false
}

@Suppress("CyclomaticComplexMethod") // one line for each page: the list is the point
private fun recitationsDockShowsOn(key: AppNavKey): Boolean = when (key) {
    // The main page.
    HomeKey -> true
    // قُرآن: the index (the shelf is its third tab), the search, «التنزيلات», a collection's own page, and the page
    // a note is written on.
    QuranHubKey, is QuranHubTabKey -> true
    is MushafSearchKey -> true
    DownloadsKey -> true
    is CollectionKey -> true
    is NoteKey -> true
    is StudyAyahKey, is StudyWordKey, is StudyWalkKey -> true
    StudySearchStartKey, is StudySearchKey, is StudyFoundKey -> true
    is StudyBesideKey, is StudyCompareKey, StudyAlikeKey -> true
    is FindingKey, is FindingAyahsKey, is RootNoteKey -> true
    // The reader has its own player bar in that slot, so the two never stack (Q4b).
    is MushafKey -> false
    // ذِكر's pages are the radio's place, not the recitation's.
    DhikrKey -> false
    RadioKey -> false
    DailyReadingKey -> false
    DailyTimesKey -> false
    DailyHizbsKey -> false
    RadioSettingsKey -> false
    LiveScheduleKey -> false
    is LivePlanKey -> false
    is LiveKey -> false
    is ReciteKey -> false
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
    SignInKey -> false
    PictureKey -> false
    RulesKey -> false
    // The owner's page («إدارة البيت», O2 to O8): pages of الإعدادات.
    HouseKey -> false
    HouseAccountsKey -> false
    is HousePersonKey -> false
    HouseRecordKey -> false
    HousePartsKey -> false
    is HouseChosenKey -> false
    HouseSubjectsKey -> false
    HouseAirKey -> false
    // The request to become a reciter, and its answering: pages of حسابي and of «إدارة البيت».
    RecitingRequestKey -> false
    HouseRequestsKey -> false
    is HouseRequestKey -> false
    SettingsKey -> false
    SettingsAppearanceKey -> false
    SettingsTextFormKey -> false
    is WallpapersKey, is WallpaperKey -> false
    // A clip is heard on its own page, by its own button.
    is ClipKey -> false
    SettingsMoonKey -> false
    SettingsAccountNewsKey -> false
    AboutKey -> false
    SourcesKey -> false
    WhatWeKeepKey -> false
    BlockedKey -> false
}

@Suppress("CyclomaticComplexMethod") // one line for each page: the list is the point
private fun radiosDockShowsOn(key: AppNavKey): Boolean = when (key) {
    // The main page.
    HomeKey -> true
    // ذِكر's pages are the radio's place, and each of the two there are holds the radio's own control: the dial of
    // its card, and the dial of its own page (R1). So neither has the dock, as the reader has none.
    DhikrKey -> false
    RadioKey -> false
    // «تلاوة اليوم» has no control of the radio or of a live: what is heard has its dock there.
    DailyReadingKey -> true
    DailyTimesKey -> true
    DailyHizbsKey -> true
    // The same page, with the sheet of its settings open over it.
    RadioSettingsKey -> false
    // «مواعيد البث» is a page of ذِكر with no dial of its own: the radio's dock shows there, as in its own place.
    LiveScheduleKey -> true
    // A page of ذِكر, but one that is written on: nothing stands over its field and its foot.
    is LivePlanKey -> false
    // A live's own page: its foot is the live's, and a live's sound will be the one that plays there (ADR 0051:
    // "a page that holds the sound's own control shows no dock").
    is LiveKey -> false
    // The reciter's own page of his live: whatever played is stopped as he begins it, and its foot is the live's.
    is ReciteKey -> false
    // قُرآن's pages are the recitation's place, not the radio's.
    QuranHubKey, is QuranHubTabKey -> false
    is MushafSearchKey -> false
    DownloadsKey -> false
    is CollectionKey -> false
    is NoteKey -> false
    is StudyAyahKey, is StudyWordKey, is StudyWalkKey -> false
    StudySearchStartKey, is StudySearchKey, is StudyFoundKey -> false
    is StudyBesideKey, is StudyCompareKey, StudyAlikeKey -> false
    is FindingKey, is FindingAyahsKey, is RootNoteKey -> false
    // The reader holds the radio's own control while the radio plays: its dock, in the slot of the reader's
    // player bar, drawn by the reader itself, on the page's side (design answers, "the radio's dock sits in that
    // same slot"; docs/specs/screens/reader.md, "The radio on the Mushaf page"). So the shell draws none under it.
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
    SignInKey -> false
    PictureKey -> false
    RulesKey -> false
    // The owner's page («إدارة البيت», O2 to O8): pages of الإعدادات.
    HouseKey -> false
    HouseAccountsKey -> false
    is HousePersonKey -> false
    HouseRecordKey -> false
    HousePartsKey -> false
    is HouseChosenKey -> false
    HouseSubjectsKey -> false
    HouseAirKey -> false
    // The request to become a reciter, and its answering: pages of حسابي and of «إدارة البيت».
    RecitingRequestKey -> false
    HouseRequestsKey -> false
    is HouseRequestKey -> false
    SettingsKey -> false
    SettingsAppearanceKey -> false
    SettingsTextFormKey -> false
    is WallpapersKey, is WallpaperKey -> false
    // A clip is heard on its own page, by its own button.
    is ClipKey -> false
    SettingsMoonKey -> false
    SettingsAccountNewsKey -> false
    AboutKey -> false
    SourcesKey -> false
    WhatWeKeepKey -> false
    BlockedKey -> false
}

@Suppress("CyclomaticComplexMethod") // one line for each page: the list is the point
private fun livesDockShowsOn(key: AppNavKey): Boolean = when (key) {
    // The main page.
    HomeKey -> true
    // ذِكر has the live's card, whose own button stops it.
    DhikrKey -> false
    // The radio's page and its settings: their dial is the radio's, and stops no live.
    RadioKey -> true
    // «تلاوة اليوم» has no control of the radio or of a live: what is heard has its dock there.
    DailyReadingKey -> true
    DailyTimesKey -> true
    DailyHizbsKey -> true
    RadioSettingsKey -> true
    // «مواعيد البث» lists the live and has no control of it.
    LiveScheduleKey -> true
    // Written on: nothing stands over its field and its foot.
    is LivePlanKey -> false
    // The live's own page and the reciter's: the sound is theirs, at their foot.
    is LiveKey -> false
    is ReciteKey -> false
    // قُرآن's pages are the recitation's place.
    QuranHubKey, is QuranHubTabKey -> false
    is MushafSearchKey -> false
    DownloadsKey -> false
    is CollectionKey -> false
    is NoteKey -> false
    is StudyAyahKey, is StudyWordKey, is StudyWalkKey -> false
    StudySearchStartKey, is StudySearchKey, is StudyFoundKey -> false
    is StudyBesideKey, is StudyCompareKey, StudyAlikeKey -> false
    is FindingKey, is FindingAyahsKey, is RootNoteKey -> false
    // The reader holds the live's dock itself, in the slot of its player bar: whoever follows the recitation in
    // their own Mushaf is who listening beside the live is for.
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
    SignInKey -> false
    PictureKey -> false
    RulesKey -> false
    // The owner's page («إدارة البيت», O2 to O8): pages of الإعدادات.
    HouseKey -> false
    HouseAccountsKey -> false
    is HousePersonKey -> false
    HouseRecordKey -> false
    HousePartsKey -> false
    is HouseChosenKey -> false
    HouseSubjectsKey -> false
    HouseAirKey -> false
    // The request to become a reciter, and its answering: pages of حسابي and of «إدارة البيت».
    RecitingRequestKey -> false
    HouseRequestsKey -> false
    is HouseRequestKey -> false
    SettingsKey -> false
    SettingsAppearanceKey -> false
    SettingsTextFormKey -> false
    is WallpapersKey, is WallpaperKey -> false
    // A clip is heard on its own page, by its own button.
    is ClipKey -> false
    SettingsMoonKey -> false
    SettingsAccountNewsKey -> false
    AboutKey -> false
    SourcesKey -> false
    WhatWeKeepKey -> false
    BlockedKey -> false
}
