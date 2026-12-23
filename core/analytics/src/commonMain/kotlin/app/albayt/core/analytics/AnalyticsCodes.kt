package app.albayt.core.analytics

// The short codes the tracking plan allows ("Parameter values"), so a value can never be free text.

/** Every screen the navigation can open (design v10's codes are in the plan's table). */
enum class ScreenName(val code: String) {
    Main("main"), Moon("moon"), Index("index"), Search("search"), AdvancedSearch("advanced_search"),
    Reader("reader"), Study("study"), ReadingSettings("reading_settings"), Downloads("downloads"),
    Collections("collections"), Collection("collection"), Dhikr("dhikr"), Radio("radio"), Stations("stations"),
    RadioSettings("radio_settings"), Live("live"), LivePeople("live_people"), LiveEnded("live_ended"),
    LiveReports("live_reports"), TrackingControl("tracking_control"), TrackingRange("tracking_range"),
    Stage("stage"), NewLive("new_live"), LiveCheck("live_check"), ReciterRoom("reciter_room"),
    ReciterQuestions("reciter_questions"), EndLive("end_live"), Account("account"), MyQuestions("my_questions"),
    Settings("settings"), SignIn("sign_in"), Feedback("feedback"), FeedbackPanel("feedback_panel"), Rules("rules"),
    About("about"), Sources("sources"), WhatWeKeep("what_we_keep"), Blocked("blocked"),
}

/** A way into the app from outside it, when no screen came before. */
enum class Entry(val code: String) {
    Launch("launch"), Notification("notification"), Widget("widget"), Shortcut("shortcut"), Link("link"),
    Dock("dock"),
}

enum class ScreenStateCode(val code: String) { Error("error"), Offline("offline"), Empty("empty") }

enum class IndexTabCode(val code: String) { Surah("surah"), Juz("juz"), Shelf("shelf") }
enum class StudyTabCode(val code: String) { Words("words"), Similar("similar"), Notes("notes") }

/** How the search was asked (tracking plan, "When a search is counted"). */
enum class SearchKind(val code: String) {
    Text("text"), Reference("reference"), Surah("surah"), Advanced("advanced"),
}

/** The ladder step that answered (docs/specs/search-rules.md §5); [None]: nothing found. */
enum class SearchStepCode(val code: String) {
    AsWritten("as_written"), AllWords("all_words"), AllForms("all_forms"), Root("root"), Near("near"), None("none"),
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
enum class ReaderModeCode(val code: String) { Read("read"), Study("study") }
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

/** How many pages were turned in one sitting. Never which pages. */
enum class PagesBucket(val code: String) {
    One("1"), TwoToFive("2-5"), SixToTwenty("6-20"), More("21+");

    companion object {
        private const val FIVE = 5
        private const val TWENTY = 20

        fun of(pages: Int): PagesBucket = when {
            pages <= 1 -> One
            pages <= FIVE -> TwoToFive
            pages <= TWENTY -> SixToTwenty
            else -> More
        }
    }
}

enum class PlayMode(val code: String) { Ayah("ayah"), Selection("selection") }
enum class AudioFrom(val code: String) { AyahBar("ayah_bar"), Dock("dock"), Notification("notification") }
enum class StopReason(val code: String) {
    User("user"), Finished("finished"), SleepTimer("sleep_timer"), OtherSound("other_sound"), Error("error"),
}
enum class AudioErrorKind(val code: String) {
    Network("network"), Source("source"), Timing("timing"), Storage("storage"), Other("other"),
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

enum class LiveCardAction(val code: String) {
    Join("join"), Listen("listen"), Stop("stop"), Open("open"), Remind("remind"),
}

/** The kind of person in a live. Never who (tracking plan, rule 2). */
enum class LiveRole(val code: String) {
    Visitor("visitor"), Member("member"), Moderator("moderator"), Reciter("reciter"),
}
enum class LiveMode(val code: String) { Inside("inside"), ListenOnly("listen_only") }
enum class LeaveReason(val code: String) { User("user"), Ended("ended"), Removed("removed"), Lost("lost") }
enum class ReturnHow(val code: String) { Tap("tap"), Auto("auto") }
enum class HandAction(val code: String) {
    Raise("raise"), Cancel("cancel"), Accepted("accepted"), Declined("declined"), LeaveStage("leave_stage"),
}
enum class MessageAction(val code: String) { Report("report"), Block("block"), DeleteOwn("delete_own") }

/** What a moderator did. Never to whom (tracking plan, rule 6). */
enum class ModeratorAction(val code: String) {
    Previous("previous"), Next("next"), SetPlace("set_place"), ModeLocked("mode_locked"), ModeOpen("mode_open"),
    ModeManual("mode_manual"), Range("range"), Nudge("nudge"), NudgeWord("nudge_word"), Accept("accept"),
    Decline("decline"), Mute("mute"), TakeDown("take_down"), DeleteMessage("delete_message"),
    StopWriting("stop_writing"), Remove("remove"), KeepMessage("keep_message"), EndLive("end_live"),
}

enum class Portion(val code: String) { Hizb("hizb"), Juz("juz"), Surah("surah"), Range("range") }
enum class Timing(val code: String) { Now("now"), Scheduled("scheduled") }
enum class Repeat(val code: String) { None("none"), Daily("daily"), Weekdays("weekdays") }
enum class CheckLine(val code: String) {
    Microphone("microphone"), Tracking("tracking"), TrackingFile("tracking_file"), TestAyah("test_ayah"),
    Moderators("moderators"),
}
enum class CheckResult(val code: String) { Ready("ready"), Failed("failed") }
enum class LiveStateCode(val code: String) { Break("break"), Reciting("reciting") }
enum class ShowFrom(val code: String) { Page("page"), Questions("questions") }

enum class SignInReason(val code: String) { Ask("ask"), Chat("chat"), Hand("hand"), Account("account") }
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
    RadioLockScreen("radio_lock_screen"),
}

/** The choice made in a setting, as a code. Never a number or a word the person typed. */
enum class SettingValue(val code: String) {
    On("on"), Off("off"),
    Tools("tools"), Study("study"),
    App("app"), Light("light"), Dark("dark"), System("system"),
    SurahEnd("surah_end"), HizbEnd("hizb_end"), QuarterEnd("quarter_end"), ChosenAyah("chosen_ayah"),
    Minutes15("15"), Minutes30("30"), Minutes60("60"),
    Size100("100"), Size115("115"), Size130("130"), Size150("150"), Size175("175"), Size200("200"),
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

enum class FeedbackKind(val code: String) { Bug("bug"), Idea("idea"), Other("other") }
