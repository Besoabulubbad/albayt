package app.albayt.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Every place in the app that is built (design v10; docs/specs/screens.md). A key joins this list with its screen.
 * Keys carry only primitives (a page, a verse key as "surah:ayah"), so they survive process death and work as links
 * from a notification, a widget or a shortcut. Every key must be registered in [appNavSerializersModule] (a Konsist
 * test checks it).
 */
sealed interface AppNavKey : NavKey

/** The main page (H1): the bottom of the app's one history. */
@Serializable data object HomeKey : AppNavKey

/**
 * A page of the moon (H4 to H10). They are always dark, whatever look the person chose, and the app's shell makes
 * the ground behind the phone's own bars and those bars dark with them: a key that is a moon page says so by being
 * one of these.
 */
sealed interface MoonPageKey : AppNavKey

/** The Moon page, tonight (H4). */
@Serializable data object MoonKey : MoonPageKey

/** The moon's month, night by night (H5). */
@Serializable data object MoonMonthKey : MoonPageKey

/** The next crescent (H6). */
@Serializable data object MoonCrescentKey : MoonPageKey

/** The moon's notable moments (H10). */
@Serializable data object MoonMomentsKey : MoonPageKey

/** The moon read against the sun (H8). */
@Serializable data object MoonSunKey : MoonPageKey

/** Why the moon changes (H9). */
@Serializable data object MoonWhyKey : MoonPageKey

/** Where the moon is now, with the phone's compass (H7). */
@Serializable data object MoonNowKey : MoonPageKey

/** Tonight's page with the sheet of the moon's reminders open over it (H4c), as the Moon's settings open it. */
@Serializable data object MoonRemindersKey : MoonPageKey

/** حسابي (A1), also for a visitor. */
@Serializable data object AccountKey : AppNavKey

/**
 * حسابي as a visitor has it, with the sheet «الدخول» open over it (A4), as the main page's «دخول» opens it. Back from
 * the sheet leaves the person on حسابي, where الإعدادات and «عن البيت» are; Back again returns to the main page. A
 * person who signs in stays on the page, which is then their own.
 */
@Serializable data object SignInKey : AppNavKey

/** «صورتك» (A1c): where a signed-in person chooses their picture, opened from حسابي. */
@Serializable data object PictureKey : AppNavKey

/** «قواعد البيت» (A7): a page of fixed words, opened from حسابي, from «عن البيت» and from the sign-in sheet. */
@Serializable data object RulesKey : AppNavKey

/**
 * «إدارة البيت» (O2): the owners' page, opened from the row on top of الإعدادات that only an owner has. The service
 * says whom it is for; the page shows nothing to anyone else.
 */
@Serializable data object HouseKey : AppNavKey

/**
 * The accounts: «الحسابات» for an owner (O3), who has the list of everyone, and «الأدوار» for a «مشرف أول» (O3b), who
 * has no list and finds one person at a time. One page; the service says which of the two it is.
 */
@Serializable data object HouseAccountsKey : AppNavKey

/**
 * «حساب» (O4, O4c): one person's account as an owner or a «مشرف أول» may see it, with the role given and taken.
 * [number] is the account's own number, the eight digits its person can read and send; the key holds nothing else of
 * the person, and the page asks the service for the rest.
 */
@Serializable data class HousePersonKey(val number: String) : AppNavKey

/** «سجل التغييرات» (O5): who gave or took which role, newest first. The owners' alone. */
@Serializable data object HouseRecordKey : AppNavKey

/** «ما هو مفتوح» (O6): each part of the app that can be opened, for nobody, for people or for everyone. The owners'. */
@Serializable data object HousePartsKey : AppNavKey

/**
 * The people a part is open for by name, which «غيّرهم» opens from «ما هو مفتوح» (O6). [part] is the part's own id;
 * the key holds nothing of anyone, and the page asks the service who they are.
 */
@Serializable data class HouseChosenKey(val part: String) : AppNavKey

/** «مواضيع الأسئلة» (O7): the subjects a listener picks from when asking about an ayah. The owners' alone. */
@Serializable data object HouseSubjectsKey : AppNavKey

/** «الإذاعة والإعلان» (O8): the radio's stations, and the line everyone sees in ذِكر. The owners' alone. */
@Serializable data object HouseAirKey : AppNavKey

/**
 * «طلبك أن تتلو» (ADR 0054; no frame draws it): a member's own request to become a reciter, from the page that
 * says what is asked, through its writing and its conversation, to its answer. Opened from the row of حسابي.
 */
@Serializable data object RecitingRequestKey : AppNavKey

/**
 * «طلبات التلاوة»: the requests to become a reciter, for those who may give that role (an owner, a «مشرف أول»).
 * The service says whom it is for; the page shows nothing to anyone else.
 */
@Serializable data object HouseRequestsKey : AppNavKey

/**
 * One request to become a reciter, as those who answer see it. [person] is the service's own name for whose it is
 * (a person has one request at a time); the key holds nothing else, and the page asks the service for the rest.
 */
@Serializable data class HouseRequestKey(val person: String) : AppNavKey

/**
 * الإعدادات (A3): a short list of rows, each of which opens the page of one place's settings, with the update's row
 * (U7) under them (owner, 26 December 2026).
 */
@Serializable data object SettingsKey : AppNavKey

/** «المظهر»: the appearance and the text size. A page of الإعدادات. */
@Serializable data object SettingsAppearanceKey : AppNavKey

/**
 * «عرض الآيات وأسماء السور»: the form of Quran text outside the Mushaf's page (ADR 0050). One page, opened from
 * الإعدادات and from the ⋮ menu of قُرآن's index.
 */
@Serializable data object SettingsTextFormKey : AppNavKey

/**
 * «الخلفيات» (design v10 P1): the shelf of the app's wallpapers, opened from الإعدادات, and from a widget's settings
 * at the widget's colour: [ground] is the name of a ground, and null is all of them.
 */
@Serializable data class WallpapersKey(val ground: String? = null) : AppNavKey

/** One wallpaper whole, and putting it up (P2, P3). [dark] says that its ground is dark, for the phone's own bars. */
@Serializable data class WallpaperKey(val id: String, val dark: Boolean) : AppNavKey

/**
 * «القمر»: how the month is counted, and the way to the moon's reminders. One page, opened from الإعدادات and from
 * the month's page of the Moon. It is a page of الإعدادات, in the look the person chose: not one of the always-dark
 * moon pages.
 */
@Serializable data object SettingsMoonKey : AppNavKey

/**
 * «أخبار حسابك»: whether this phone is told, by a notification, of what happens to its person's account (ADR 0054).
 * A page of الإعدادات, for a signed-in person in a build whose service tells phones.
 */
@Serializable data object SettingsAccountNewsKey : AppNavKey

/** «عن البيت» (A8). */
@Serializable data object AboutKey : AppNavKey

/** «مصادر النص والصوت», from «عن البيت». */
@Serializable data object SourcesKey : AppNavKey

/** «ما نحفظه عنك» (A9), with the switch of usage counts. */
@Serializable data object WhatWeKeepKey : AppNavKey

/** «المحجوبون», from the row under it in الإعدادات. */
@Serializable data object BlockedKey : AppNavKey

/**
 * «مقطع فيديو» (design v10 V2, ADR 0074): a clip of the ayahs [from] to [to] of [surah], from the reader's «شارك» and
 * from an ayah's ⋮ in a study or a collection.
 */
@Serializable data class ClipKey(val surah: Int, val from: Int, val to: Int = from) : AppNavKey

/** قُرآن: the index (Q1). */
@Serializable data object QuranHubKey : AppNavKey

/**
 * قُرآن's index opened at one of its other tabs, asked for from outside the app: the doors «الأجزاء» and «المرجعيات» of
 * the widget (G1). It is the same page, and a person moves between its tabs as always.
 */
@Serializable data class QuranHubTabKey(val tab: IndexDoor) : AppNavKey

/** The tabs of the index that have a door of their own outside the app. */
@Serializable
enum class IndexDoor { Juz, Shelf }

/**
 * The Mushaf at [page], or at [verseKey], lit on arrival. With [daily] it is opened in the daily reading's mode
 * (ADR 0062): the reader, whole, which also counts the pages turned and shows the reading's bar.
 */
@Serializable
data class MushafKey(val page: Int? = null, val verseKey: String? = null, val daily: Boolean = false) : AppNavKey

/**
 * Search in the Quran (Q6), opened with [query] when one is given. [from] is the door it was opened through, given
 * by the page that opens it, for the count of searches alone (tracking plan, Q3). A key that names no door (one
 * saved before keys named theirs) opens the same search, and its searches are not counted by door.
 */
@Serializable
data class MushafSearchKey(val query: String? = null, val from: SearchDoor? = null) : AppNavKey

/** The doors the search is opened through: the pages that have a control for it, a widget and a shortcut. */
@Serializable
enum class SearchDoor { Index, Reader, Widget, Shortcut }

/** «التنزيلات» (Q10): the recitation and the Mushaf's pages on the device. */
@Serializable data object DownloadsKey : AppNavKey

/**
 * One of the person's collections, opened from the shelf (Q9): its ayahs in the person's own order. [id] is the
 * collection's own, as the device keeps it; a collection that has since been deleted closes its page.
 */
@Serializable data class CollectionKey(val id: String) : AppNavKey

/**
 * The page a note is written on (docs/specs/screens.md, "Notes"): the note of the ayahs [fromAyah] to [toAyah] of
 * [surah], which are one ayah when the two are equal. It is opened from «المزيد» in the reader, from the shelf and
 * from a collection's page. The key says where the note is and nothing of what it says.
 */
@Serializable data class NoteKey(val surah: Int, val fromAyah: Int, val toAyah: Int) : AppNavKey

/**
 * A finding of the study [studyId] (Q9d): what the person concluded, under its own [id]. A new one is given its id as
 * its page is opened, and is kept once something of it is written. The key says nothing of what it says.
 */
@Serializable data class FindingKey(val studyId: String, val id: String) : AppNavKey

/** «أضف آية من الدراسة» (Q9d): the ayahs of the study [studyId], for the finding [findingId] to rest on. */
@Serializable data class FindingAyahsKey(val studyId: String, val findingId: String) : AppNavKey

/** The page a note on a root is written on (C4): the root by its letters, and nothing of what the note says. */
@Serializable data class RootNoteKey(val root: String) : AppNavKey

/**
 * One ayah studied (Q8): its words with their roots. Opened from «ادرس» in the reader's «المزيد», or by a press on an
 * ayah where the person chose «الدراسة مباشرة». Going on to the next ayah stays on the same page. Opened from a list
 * of ayahs alike, it begins at its own list of them ([alike], Q8b).
 */
@Serializable data class StudyAyahKey(val surah: Int, val ayah: Int, val alike: Boolean = false) : AppNavKey

/** One word studied (C1, C1b): every place of the form or the root that [word] names (`StudyWord.code`). */
@Serializable data class StudyWordKey(val word: String) : AppNavKey

/**
 * «موضعًا موضعًا» (C5): the places of [word] one at a time. Opened from a study ([studyId]), it goes on where that
 * study stopped and remembers where it stops; opened from a word's own page it begins at the first.
 */
@Serializable data class StudyWalkKey(val word: String, val studyId: String? = null) : AppNavKey

/** Where «بحث متقدم» starts with nothing typed (Q7a): what to gather, and the searches kept in studies. */
@Serializable data object StudySearchStartKey : AppNavKey

/** «الكل» of «الجوار» (C3): all that stands on one [side] (`WordSide.code`) of the form [word] (`StudyWord.code`). */
@Serializable data class StudyBesideKey(val word: String, val side: String) : AppNavKey

/** «قارن كلمتين» (Q7e): the two words of [search] (`StudySearch.code`), or none yet. */
@Serializable data class StudyCompareKey(val search: String? = null) : AppNavKey

/** «الآيات المتشابهة» of the shelf's tools (Q1c): the runs of words that ayahs share. */
@Serializable data object StudyAlikeKey : AppNavKey

/** «بحث متقدم» (Q7): the conditions of [search] (`StudySearch.code`), or of an empty one. */
@Serializable data class StudySearchKey(val search: String? = null) : AppNavKey

/** What the advanced search [search] found (Q7c). */
@Serializable data class StudyFoundKey(val search: String) : AppNavKey

/** ذِكر (W2c): the page of the radio and, with its stage, of the live. The main page's row «ذِكر» opens it. */
@Serializable data object DhikrKey : AppNavKey

/**
 * «تلاوة اليوم» (ADR 0062): the hizb in hand, the day's recitations and their times. Its card on ذِكر opens it, and
 * so does a press on one of its notifications. With [read] it was opened by an alarm's «اقرأ الآن», and goes on to
 * the Mushaf by itself.
 */
@Serializable data object DailyReadingKey : AppNavKey

/**
 * «أوقات التلاوة» (the board's T4): the daily reading's recitations, its alarm, its place and its city. One press
 * from «تلاوة اليوم», and from the row «تلاوة اليوم» of الإعدادات.
 */
@Serializable data object DailyTimesKey : AppNavKey

/** «ابدأ من حزب آخر» (T4, Q1b): the Mushaf's sixty hizbs, one of which is put in hand. From «أوقات التلاوة». */
@Serializable data object DailyHizbsKey : AppNavKey

/** «إذاعة القرآن» (R1): the radio's own page, opened from its card on ذِكر and from its dock on the main page. */
@Serializable data object RadioKey : AppNavKey

/**
 * The radio's own page with the sheet «إعدادات الإذاعة» open over it (R3), as the row «الإذاعة» of الإعدادات opens it.
 * Back from the sheet leaves the person on the radio's page, and Back again returns to where it was opened from.
 */
@Serializable data object RadioSettingsKey : AppNavKey

/**
 * «مواعيد البث»: every live on air and to come, which «الكل» opens from the live's part of ذِكر (W2, W2b). Only a
 * build with the service has a way to it.
 */
@Serializable data object LiveScheduleKey : AppNavKey

/**
 * «بث جديد» (S1): the page where a «قارئ» or an owner sets a live, opened from their line on ذِكر (S0). With [live],
 * the id of a live they set that has not begun, it is that live's page: its plan to change, and the way to take it
 * off the schedule. The key holds nothing else of the live, and the page reads the rest from the schedule.
 */
@Serializable data class LivePlanKey(val live: String? = null) : AppNavKey

/**
 * A live as a listener is in it (L3a, with L6, L6a, L6b, L3c, L3d, L3h and its end, L5): the page «ادخل البث» opens
 * from the live's card on ذِكر, for the live with this id. The key holds nothing else of the live: the page enters it
 * through the seam and shows what it is sent. Only a build with the service has a live to enter.
 */
@Serializable data class LiveKey(val live: String) : AppNavKey

/**
 * A live as its reciter holds it (S2, S3, S3b, S4, S7): the check before it begins, then his Mushaf page while he
 * recites and through its breaks, and its end. «ابدأ» on his line of ذِكر opens it for the live with this id, and so
 * does «الآن» of «بث جديد». The key holds nothing else of the live: the page begins it, or returns to it, through the
 * seam. Only a build that holds a voice has a way to it.
 */
@Serializable data class ReciteKey(val live: String) : AppNavKey
