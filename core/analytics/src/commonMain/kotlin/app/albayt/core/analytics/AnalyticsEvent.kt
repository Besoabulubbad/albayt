package app.albayt.core.analytics

/**
 * Every event the app may send: exactly the tracking plan v3 (docs/analytics/tracking-plan.md, ADR 0008, ADR 0039).
 * Anything not here cannot be logged, because [Analytics.log] only takes these types. Values are buckets or short
 * codes; never text a person typed (except [SearchZero]), never where in the Quran they are, never who they are.
 *
 * [unlinked] events never reach Firebase Analytics, which attaches an app-instance id to everything; they go to the
 * separate [UnlinkedSink] (tracking plan, "Searches that find nothing").
 */
sealed class AnalyticsEvent(
    val name: String,
    val params: Map<String, Any> = emptyMap(),
    val unlinked: Boolean = false,
) {

    // Q1, Q2: which screens are opened, and through which door
    /** [from] is the screen before this one, or the way in from outside the app. Never the screen's arguments. */
    class ScreenView private constructor(screen: ScreenName, from: String) :
        AnalyticsEvent("screen_view", mapOf("screen_name" to screen.code, "from" to from)) {
        constructor(screen: ScreenName, from: ScreenName) : this(screen, from.code)
        constructor(screen: ScreenName, from: Entry) : this(screen, from.code)
    }
    class IndexTab(tab: IndexTabCode) : AnalyticsEvent("index_tab", mapOf("tab" to tab.code))
    class WidgetOpen(widget: WidgetCode, link: WidgetLink) :
        AnalyticsEvent("widget_open", mapOf("widget" to widget.code, "link" to link.code))
    class ShortcutOpen(shortcut: ShortcutCode) : AnalyticsEvent("shortcut_open", mapOf("shortcut" to shortcut.code))
    class NotificationOpen(category: NotificationCategory) :
        AnalyticsEvent("notification_open", mapOf("category" to category.code))

    // Q3: do people find what they search for
    /** A search that settled (tracking plan, "When a search is counted"). Only a text search has a [step]. */
    class Search(kind: SearchKind, results: ResultsBucket, from: SearchFrom, step: SearchStepCode? = null) :
        AnalyticsEvent(
            "search",
            buildMap {
                put("kind", kind.code)
                put("results_bucket", results.code)
                put("from", from.code)
                if (step != null) put("step", step.code)
            },
        ) {
        init {
            require((kind == SearchKind.Text) == (step != null)) { "Only a text search says which step answered" }
        }
    }
    class SearchOpenResult(kind: SearchKind, rank: RankBucket) :
        AnalyticsEvent("search_open_result", mapOf("kind" to kind.code, "rank" to rank.code))
    class SearchOption(option: SearchOptionCode) : AnalyticsEvent("search_option", mapOf("option" to option.code))

    /**
     * The normalised words of a search that found nothing (ADR 0020 §3). Built only through [of], which applies every
     * condition in the plan; the once-per-day limit is kept by the caller that owns the device's storage.
     */
    class SearchZero private constructor(query: String) :
        AnalyticsEvent("search_zero", mapOf("query" to query), unlinked = true) {

        companion object {
            private const val MIN_LENGTH = 2
            private const val MAX_LENGTH = 50

            /**
             * [raw] is what the person typed, [normalised] the search's forgiving form of it. Returns null (send
             * nothing) unless it was a text search, the raw text has no digit, Latin letter or `@`, and the normalised
             * text is 2–50 Arabic letters and spaces. The caller has run the finished query on every step first.
             */
            fun of(raw: String, normalised: String, kind: SearchKind): SearchZero? {
                val query = normalised.trim().split(' ').filter { it.isNotEmpty() }.joinToString(" ")
                val allowed = kind == SearchKind.Text &&
                    raw.none(::mayIdentify) &&
                    query.length in MIN_LENGTH..MAX_LENGTH &&
                    query.all { it == ' ' || it in ARABIC_LETTERS }
                return if (allowed) SearchZero(query) else null
            }

            /** A digit (any script), a Latin letter or `@`: a phone number, email or handle may be in the query. */
            private fun mayIdentify(char: Char): Boolean =
                char.isDigit() || char.lowercaseChar() in 'a'..'z' || char == '@'

            /** ء to ي: the letters left after the search's normalisation. */
            private val ARABIC_LETTERS = 'ء'..'ي'
        }
    }

    // Q4: is the ayah bar understood
    class AyahSelect(count: SelectionCount) : AnalyticsEvent("ayah_select", mapOf("count" to count.code))
    class AyahActionTap(action: AyahAction) : AnalyticsEvent("ayah_action", mapOf("action" to action.code))

    // Q5: is «دراسة» found, and which of its parts are used
    class ReaderMode(mode: ReaderModeCode) : AnalyticsEvent("reader_mode", mapOf("mode" to mode.code))
    class StudyTab(tab: StudyTabCode) : AnalyticsEvent("study_tab", mapOf("tab" to tab.code))
    class StudyFollow(target: StudyTarget) : AnalyticsEvent("study_follow", mapOf("target" to target.code))

    // Q6: do people keep things, and come back to them
    class BookmarkSet(on: Boolean) : AnalyticsEvent("bookmark_set", mapOf("on" to yesNo(on)))
    class NoteSave(new: Boolean) : AnalyticsEvent("note_save", mapOf("new" to yesNo(new)))
    class CollectionCreate(count: CountBucket) : AnalyticsEvent("collection_create", mapOf("count" to count.code))
    class CollectionAdd(from: CollectionFrom) : AnalyticsEvent("collection_add", mapOf("from" to from.code))
    class ShelfFilter(filter: ShelfFilterCode) : AnalyticsEvent("shelf_filter", mapOf("filter" to filter.code))
    class ShelfOpenItem(kind: ShelfItemKind) : AnalyticsEvent("shelf_open_item", mapOf("kind" to kind.code))

    // Q7: is listening in the Mushaf used, how is it controlled, and does it fail
    class AudioPlay(mode: PlayMode, from: AudioFrom) :
        AnalyticsEvent("audio_play", mapOf("mode" to mode.code, "from" to from.code))
    class AudioStop(minutes: MinutesBucket, reason: StopReason) :
        AnalyticsEvent("audio_stop", mapOf("minutes_bucket" to minutes.code, "reason" to reason.code))
    class MediaControl(action: MediaAction, source: MediaSource) :
        AnalyticsEvent("media_control", mapOf("action" to action.code, "source" to source.code))
    class AudioError(kind: AudioErrorKind) : AnalyticsEvent("audio_error", mapOf("kind" to kind.code))
    class Download(what: DownloadWhat, result: DownloadResult) :
        AnalyticsEvent("download", mapOf("what" to what.code, "result" to result.code))

    // Q8: how long do people read in one sitting
    class ReadingEnd(minutes: MinutesBucket, pages: PagesBucket) :
        AnalyticsEvent("reading_end", mapOf("minutes_bucket" to minutes.code, "pages_bucket" to pages.code))

    // Q9: is the radio used, from where, and for how long
    class RadioPlay(from: RadioFrom) : AnalyticsEvent("radio_play", mapOf("from" to from.code))
    class RadioStop(minutes: MinutesBucket, reason: StopReason) :
        AnalyticsEvent("radio_stop", mapOf("minutes_bucket" to minutes.code, "reason" to reason.code))
    class StationChange : AnalyticsEvent("station_change")
    class RadioOpenSurah : AnalyticsEvent("radio_open_surah")

    // Q10: do people enter lives, and how long do they stay
    class LiveCard(action: LiveCardAction) : AnalyticsEvent("live_card", mapOf("action" to action.code))
    class LiveJoin(role: LiveRole, mode: LiveMode) :
        AnalyticsEvent("live_join", mapOf("role" to role.code, "mode" to mode.code))
    class LiveLeave(minutes: MinutesBucket, reason: LeaveReason) :
        AnalyticsEvent("live_leave", mapOf("minutes_bucket" to minutes.code, "reason" to reason.code))

    // Q11: do listeners take part
    class WheelBrowse : AnalyticsEvent("wheel_browse")
    class WheelReturn(how: ReturnHow) : AnalyticsEvent("wheel_return", mapOf("how" to how.code))

    /** [subject] is the subject's place in the list of four, never its words, and never the ayah. */
    class QuestionSend(subject: Int) : AnalyticsEvent("question_send", mapOf("subject" to subject)) {
        init {
            require(subject in 1..SUBJECTS) { "subject $subject is outside 1–$SUBJECTS" }
        }
    }
    class QuestionUndo : AnalyticsEvent("question_undo")
    class Hand(action: HandAction) : AnalyticsEvent("hand", mapOf("action" to action.code))
    class ChatOpen : AnalyticsEvent("chat_open")
    class ChatSend : AnalyticsEvent("chat_send")
    class MessageMenu(action: MessageAction) : AnalyticsEvent("message_menu", mapOf("action" to action.code))

    // Q12: can a reciter start and run a live without trouble
    class LiveStart(portion: Portion, timing: Timing, repeat: Repeat) : AnalyticsEvent(
        "live_start",
        mapOf("portion" to portion.code, "timing" to timing.code, "repeat" to repeat.code),
    )
    class LiveCheck(line: CheckLine, result: CheckResult) :
        AnalyticsEvent("live_check", mapOf("line" to line.code, "result" to result.code))
    class LiveStateChange(to: LiveStateCode) : AnalyticsEvent("live_state_change", mapOf("to" to to.code))
    class AyahShow(from: ShowFrom) : AnalyticsEvent("ayah_show", mapOf("from" to from.code))
    class TrackingHere : AnalyticsEvent("tracking_here")
    class ChatSwitch(on: Boolean) : AnalyticsEvent("chat_switch", mapOf("on" to yesNo(on)))
    class LiveEnd(minutes: MinutesBucket) : AnalyticsEvent("live_end", mapOf("minutes_bucket" to minutes.code))

    // Q13: how often must moderators correct the place or act on people
    class ModAction(action: ModeratorAction) : AnalyticsEvent("mod_action", mapOf("action" to action.code))

    // Q14: does asking for an account or a permission lose people
    class SignInPrompt(reason: SignInReason) : AnalyticsEvent("sign_in_prompt", mapOf("reason" to reason.code))
    class SignInResult(result: SignInOutcome, provider: Provider) :
        AnalyticsEvent("sign_in_result", mapOf("result" to result.code, "provider" to provider.code))
    class PermissionAnswer(permission: PermissionCode, step: PermissionStep, answer: PermissionAnswerCode) :
        AnalyticsEvent(
            "permission_answer",
            mapOf("permission" to permission.code, "step" to step.code, "answer" to answer.code),
        )

    // Q15: which settings do people change
    class SettingChange(setting: Setting, value: SettingValue) :
        AnalyticsEvent("setting_change", mapOf("setting" to setting.code, "value" to value.code))
    class MoonCity(how: CityHow) : AnalyticsEvent("moon_city", mapOf("how" to how.code))

    // Q16: where do people meet a dead end
    class ScreenState(screen: ScreenName, state: ScreenStateCode) :
        AnalyticsEvent("screen_state", mapOf("screen_name" to screen.code, "state" to state.code))

    // Q17: is «رأيك» used, and for what. The text is never sent here.
    class FeedbackSend(kind: FeedbackKind) : AnalyticsEvent("feedback_send", mapOf("kind" to kind.code))

    override fun toString(): String = "$name$params"
}

private fun yesNo(value: Boolean) = if (value) "yes" else "no"

private const val SUBJECTS = 4
