package app.albayt.core.analytics

// The short codes the tracking plan allows ("Parameter values"), so a value can never be free text.

/**
 * Every screen a reader, a listener or a member can open (design v10's codes are in the plan's table). The screens
 * only a moderator, a reciter or an owner sees have no name here: people who hold a role are never counted.
 */
enum class ScreenName(val code: String) {
    Main("main"), Moon("moon"), MoonMonth("moon_month"), MoonCrescent("moon_crescent"),
    MoonMoments(
        "moon_moments",
    ), MoonSun(
        "moon_sun",
    ), MoonWhy("moon_why"), MoonNow("moon_now"), Index("index"), Search("search"), AdvancedSearch("advanced_search"),
    Reader("reader"), Study("study"), SimilarVerses("similar_verses"), ReadingSettings("reading_settings"),
    Downloads("downloads"), Collections("collections"), Collection("collection"), Note("note"), Dhikr("dhikr"),
    Radio("radio"),
    Stations("stations"), RadioSettings("radio_settings"), Live("live"), LivePeople("live_people"),
    LiveEnded("live_ended"), Account("account"), MyQuestions("my_questions"), Settings("settings"),
    AppearanceSettings("appearance_settings"), TextFormSettings("text_form_settings"), MoonSettings("moon_settings"),
    SignIn("sign_in"), Feedback("feedback"), Rules("rules"), About("about"), Sources("sources"),
    WhatWeKeep("what_we_keep"), Blocked("blocked"), Picture("picture"),
    RecitingRequest("reciting_request"),
    LiveSchedule("live_schedule"),
}

/**
 * A part of a screen that can be a dead end of its own and is not a screen: it is named in `screen_state` only, never
 * as a screen that was opened and never as a door (tracking plan, "Parameter values"). The shelf is the third tab
 * of the index.
 */
enum class ScreenPart(val code: String) {
    Shelf("shelf"),
}

/** How a screen was reached when it was not opened from the screen before it. */
enum class Entry(val code: String) {
    Launch("launch"), Notification("notification"), Widget("widget"), Shortcut("shortcut"), Link("link"),
    Dock("dock"), Back("back"),
}

/**
 * A part that can be closed (ADR 0040): its code names the user property that says whether it is open on this phone
 * (`open_…`). A tap on a closed one was counted (`locked_tap`) until the tracking plan's v3.11: no part is drawn
 * closed.
 */
enum class LockedPlace(val code: String) { Diyaa("diyaa"), Furqan("furqan"), Study("study") }

enum class ScreenStateCode(val code: String) { Error("error"), Offline("offline"), Empty("empty") }

/**
 * Whose work failed, for a `problem` (tracking plan, "When a problem is counted"): the part of the app, never the
 * screen in front. [App] is the start and the shell, and the person's own database as a whole.
 */
enum class ProblemPart(val code: String) {
    App("app"), Listen("listen"), RecitationDownload("recitation_download"), Pages("pages"),
    QuranData("quran_data"), Search("search"), Shelf("shelf"), Settings("settings"), Moon("moon"),
    Update("update"),
}

/**
 * How a service answered, for a `problem` whose cause is the service, and only when it answered: [TooMany] for too
 * many requests, [Refused] for any other refusal, [Unwell] for its own trouble.
 */
enum class ProblemStatus(val code: String) {
    Refused("4xx"), TooMany("429"), Unwell("5xx");

    companion object {
        private const val TOO_MANY = 429
        private val REFUSALS = 400..499
        private val TROUBLE = 500..599

        /** The status for an HTTP [code], or null for one that says neither a refusal nor trouble. */
        fun of(code: Int): ProblemStatus? = when (code) {
            TOO_MANY -> TooMany
            in REFUSALS -> Refused
            in TROUBLE -> Unwell
            else -> null
        }
    }
}

enum class IndexTabCode(val code: String) { Surah("surah"), Juz("juz"), Shelf("shelf") }
enum class StudyTabCode(val code: String) { Words("words"), Similar("similar"), Notes("notes") }

/** How the search was asked (tracking plan, "When a search is counted"). */
enum class SearchKind(val code: String) {
    Text("text"), Reference("reference"), Surah("surah"), Advanced("advanced"),
}

/** The ladder step that answered (docs/specs/search-rules.md §5); [None]: nothing found. */
enum class SearchStepCode(val code: String) {
    AsWritten("as_written"),
    Attached("attached"),
    Nearest("nearest"),
    AllWords("all_words"),
    AllForms("all_forms"),
    Root("root"),
    Near("near"),
    None("none"),
}

enum class ResultsBucket(val code: String) {
    None("0"), Few("1-10"), Some("11-100"), Many("100+");

    companion object {
        private const val FEW = 10
        private const val SOME = 100

        fun of(count: Int): ResultsBucket = when {
            count <= 0 -> None
            count <= FEW -> Few
            count <= SOME -> Some
            else -> Many
        }
    }
}

enum class RankBucket(val code: String) { First("1"), TwoToFive("2-5"), SixOrMore("6+") }
enum class CountBucket(val code: String) { One("1"), TwoToFive("2-5"), SixOrMore("6+") }
enum class SearchFrom(val code: String) {
    Index("index"), Reader("reader"), Shelf("shelf"), Widget("widget"), Shortcut("shortcut"),
}
enum class SearchOptionCode(val code: String) {
    Forms("forms"), Words("words"), Place("place"), Exclude("exclude"), Marks("marks"),
}

enum class SelectionCount(val code: String) { One("one"), Several("several") }
enum class AyahAction(val code: String) {
    Listen("listen"), Copy("copy"), Share("share"), Bookmark("bookmark"), More("more"), Note("note"), Study("study"),
}
enum class StudyTarget(val code: String) { RootPlaces("root_places"), SimilarAyah("similar_ayah"), Reader("reader") }

enum class CollectionFrom(val code: String) { SavedLine("saved_line"), Shelf("shelf") }
enum class ShelfFilterCode(val code: String) {
    All("all"), Bookmarks("bookmarks"), Collections("collections"), Notes("notes"),
}
enum class ShelfItemKind(val code: String) { Bookmark("bookmark"), Note("note"), Collection("collection") }

/** How long something lasted. Never where in the Quran it was (tracking plan, rule 3). */
enum class MinutesBucket(val code: String) {
    UnderOne("0-1"), OneToFive("1-5"), FiveToFifteen("5-15"), FifteenToFortyFive("15-45"), More("45+");

    companion object {
        private const val ONE = 1
        private const val FIVE = 5
        private const val FIFTEEN = 15
        private const val FORTY_FIVE = 45

        fun of(minutes: Int): MinutesBucket = when {
            minutes < ONE -> UnderOne
            minutes < FIVE -> OneToFive
            minutes < FIFTEEN -> FiveToFifteen
            minutes < FORTY_FIVE -> FifteenToFortyFive
            else -> More
        }
    }
}

enum class PlayMode(val code: String) { Ayah("ayah"), Selection("selection") }
enum class StopReason(val code: String) {
    User("user"), Finished("finished"), SleepTimer("sleep_timer"), OtherSound("other_sound"), Error("error"),
}
enum class MediaAction(val code: String) {
    Play("play"), Pause("pause"), Next("next"), Previous("previous"), Repeat("repeat"), Speed("speed"), Stop("stop"),
}
enum class MediaSource(val code: String) {
    App("app"), Notification("notification"), LockScreen("lock_screen"), Headset("headset"),
}
enum class DownloadWhat(val code: String) { Pages("pages"), Surah("surah"), AllSurahs("all_surahs") }
enum class DownloadResult(val code: String) { Started("started"), Done("done"), Failed("failed"), Stopped("stopped") }

enum class RadioFrom(val code: String) {
    Dhikr("dhikr"), Radio("radio"), Dock("dock"), Widget("widget"), Shortcut("shortcut"),
    Notification("notification"),
}

enum class LiveMode(val code: String) { Inside("inside"), ListenOnly("listen_only") }
enum class LeaveReason(val code: String) { User("user"), Ended("ended"), Removed("removed"), Lost("lost") }
enum class ReturnHow(val code: String) { Tap("tap"), Auto("auto") }
enum class HandAction(val code: String) {
    Raise("raise"), Cancel("cancel"), Accepted("accepted"), Declined("declined"), LeaveStage("leave_stage"),
}
enum class MessageAction(val code: String) { Report("report"), Block("block"), DeleteOwn("delete_own") }

enum class SignInReason(val code: String) {
    Ask("ask"), Chat("chat"), Hand("hand"), Report("report"), Account("account"),
}
enum class SignInOutcome(val code: String) { Done("done"), Cancel("cancel"), Error("error") }
enum class Provider(val code: String) { Google("google"), Apple("apple") }

enum class PermissionCode(val code: String) { Notifications("notifications"), Microphone("microphone") }
enum class PermissionStep(val code: String) { Sheet("sheet"), System("system") }
enum class PermissionAnswerCode(val code: String) { Allow("allow"), NotNow("not_now"), Denied("denied") }

enum class Setting(val code: String) {
    TapOpens("tap_opens"), PageColour("page_colour"), ListenUntil("listen_until"), SleepTimer("sleep_timer"),
    KeepScreenOn("keep_screen_on"), HideBars("hide_bars"), Theme("theme"), TextSize("text_size"),
    NotifyLive("notify_live"), NotifyQuestion("notify_question"), NotifyNews("notify_news"),
    RadioStopOnLive("radio_stop_on_live"), RadioDataSaver("radio_data_saver"), RadioAutoplay("radio_autoplay"),
    RadioLockScreen("radio_lock_screen"), MonthStart("month_start"), EarlyVersions("early_versions"),
    TextForm("text_form"),
}

/** The choice made in a setting, as a code. Never a number or a word the person typed. */
enum class SettingValue(val code: String) {
    On("on"), Off("off"),
    Tools("tools"), Study("study"),
    App("app"), Light("light"), Dark("dark"), System("system"),
    WholeQuran("whole_quran"),
    SurahEnd("surah_end"), HizbEnd("hizb_end"), QuarterEnd("quarter_end"), ChosenAyah("chosen_ayah"),
    Minutes15("15"), Minutes30("30"), Minutes60("60"),
    Size100("100"), Size115("115"), Size130("130"), Size150("150"), Size175("175"), Size200("200"),
    Crescent("crescent"), FullMoon("full_moon"),
    Printed("printed"), WithMarks("with_marks"), Plain("plain"),
}

/** How a city was given for the moon. Never which city (tracking plan, rule 4). */
enum class CityHow(val code: String) { Approximate("approximate"), List("list") }

enum class NotificationCategory(val code: String) {
    LiveNow("live_now"), LiveReminder("live_reminder"), QuestionShown("question_shown"), News("news"),
}
enum class WidgetCode(val code: String) { Quran("quran"), Radio("radio"), Moon("moon") }
enum class WidgetLink(val code: String) {
    Search("search"), Index("index"), Juz("juz"), Shelf("shelf"), Surah("surah"), Play("play"), Moon("moon"),
}
enum class ShortcutCode(val code: String) { Search("search"), Index("index"), Radio("radio") }

/** The values of the user properties: coded, like every other value. */
enum class ThemeCode(val code: String) { Light("light"), Dark("dark"), System("system") }
enum class TextScaleCode(val code: String) { Normal("normal"), Large("large"), Largest("largest") }

/** The form of Quran text outside the Mushaf's page (ADR 0050), as it stands now: the codes of the setting's values. */
enum class TextFormCode(val code: String) { Printed("printed"), WithMarks("with_marks"), Plain("plain") }
