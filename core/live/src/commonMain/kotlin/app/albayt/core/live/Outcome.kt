package app.albayt.core.live

/** Why a request was refused. Each is a reason the documents give (docs/specs/live-rules.md). */
enum class Refusal {
    /** The live has not begun. */
    NotBegun,

    /** The live has ended. */
    LiveEnded,

    /** A moderator removed this person from this live. */
    Removed,

    /** A visitor can listen and nothing else; the app opens the sign-in sheet (A4). */
    NeedsAccount,

    /** The request came from a phone that is not in the live. */
    NotInTheLive,

    /** The phone listens from the card: it counts as a listener and can do nothing else. */
    ListeningOnly,

    /** Only this live's reciter may. */
    NotTheReciter,

    /** The person holds no role that may recite (a «قارئ», an owner), or no longer does. */
    NotAReciter,

    /** Only a moderator may (or, where the rules say so, the reciter). */
    NotAModerator,

    /** A moderator may end the live, and holds the chat's switch, only while the reciter is away. */
    ReciterIsHere,

    /** During the recitation only the reciter is heard: no other microphone opens. */
    OnlyTheReciterIsHeard,

    /** Requests to join are answered in the break. */
    NotDuringRecitation,

    /** A nudge is for the recitation. */
    NotDuringBreak,

    /** In a break the place stays where the recitation left it. */
    PlaceHeldInBreak,

    /** Nine are on the stage. The request stays, and can be accepted once a seat is free. */
    StageFull,

    /** The person is on the stage already. */
    AlreadyOnTheStage,

    /** The person is not on the stage. */
    NotOnTheStage,

    /** The seat is on another of this person's phones. */
    SeatOnAnotherPhone,

    /** The reciter keeps his seat and his open microphone, and does not nudge himself. */
    NotForTheReciter,

    /** Nobody mutes, takes down, stops or removes the reciter. */
    NotTheReciterEver,

    /** Nobody blocks one who runs the live: their words say what is happening in it. */
    RunsTheLive,

    /** Nobody accepts their own request, or acts on themselves or their own message this way. */
    NotYourOwn,

    /** The chat is off. */
    ChatClosed,

    /** A moderator stopped this person writing until the live ends. */
    StoppedFromWriting,

    /** Longer than the longest message. */
    TooLong,

    /** Nothing but spaces. */
    EmptyMessage,

    /** One nudge in ten seconds for each moderator; and one person's messages, faster than anybody types. */
    TooSoon,

    /** The five seconds of «تراجع» have passed. */
    TooLate,

    NoSuchRequest,
    NoSuchMessage,
    NoSuchPerson,
    NoSuchSubject,

    /** No report, question or nudge of this person's to take back, or no report to answer. */
    NothingThere,

    /** The live has begun: it is ended, not changed or cancelled. */
    AlreadyBegun,

    /** The hour a live was set or moved to has passed. */
    HourPassed,

    /** The voice server has not been heard from, so nobody could be heard: no live begins (ADR 0059). */
    VoiceNotThere,

    /** It is so already: the request arrived twice, or after what it asks for was done. Nothing changes. */
    AlreadySo,
}

/** Who is told. */
sealed interface Audience {
    /** Everyone in the live, inside or listening from the card. */
    data object Everyone : Audience

    /** The reciter and the moderators in the live. */
    data object ThoseWhoRun : Audience

    /** The reciter alone. */
    data object TheReciter : Audience

    /** One person, on their own phones. */
    data class OnlyTo(val person: PersonId) : Audience

    /** The people who asked to be reminded of this live («ذكّرني»); who they are is the service's. */
    data object Reminded : Audience

    /** The service itself: something it must keep or do outside the live. */
    data object TheService : Audience
}

/** What is told. None of them carries who asked a question, who reported or who blocked. */
sealed interface Notice {
    data class PhaseIs(val phase: Phase) : Notice
    data object AboutToBegin : Notice
    data object Began : Notice

    /**
     * To those who asked to be reminded and were told that it is about to begin: it is not so any more. The live
     * was cancelled, moved to an hour that is not near, or never begun. Their phones take down what they showed.
     */
    data object CalledOff : Notice
    data class Ended(val reason: EndReason, val chatKept: Boolean) : Notice
    data object ReciterIsAway : Notice
    data object ReciterIsBack : Notice
    data object StageChanged : Notice
    data class HandRaised(val person: PersonId, val stageFull: Boolean) : Notice
    data class HandGone(val person: PersonId) : Notice

    /** To the person: accepted onto the stage; the app asks for the microphone (X2). */
    data object Accepted : Notice

    /** To the person: back to the plain hand, with no message (the brief, 7.5). */
    data object Declined : Notice

    /** «أُرسل طلبك ، المنصة ممتلئة الآن». */
    data object StageIsFullNow : Notice

    /** «كتم المشرف ميكروفونك». */
    data object MutedByAModerator : Notice

    /** «أنزلك المشرف من المنصة». */
    data object TakenDown : Notice

    /** «أوقف المشرف الكتابة لك حتى نهاية البث». */
    data object StoppedWriting : Notice

    /** «أخرجك المشرف من هذا البث». */
    data object RemovedFromTheLive : Notice
    data class ChatIs(val open: Boolean) : Notice
    data class Wrote(val message: MessageId) : Notice
    data class MessageGone(val message: MessageId) : Notice
    data class MessageHidden(val message: MessageId) : Notice
    data class MessageShownAgain(val message: MessageId) : Notice

    /** «وصل بلاغك للمشرفين», to the one who reported. */
    data object ReportReceived : Notice

    /** To those who run the live: the list of reports changed. */
    data object ReportsChanged : Notice

    /** To the one who blocked, and to the service, which keeps the list with their account. */
    data class Blocked(val person: PersonId) : Notice
    data class PlaceIs(val ayah: Ayah) : Notice
    data class ShownIs(val ayah: Ayah) : Notice

    /** To those who run the live: how many now ask about this ayah under this subject. */
    data class QuestionsAre(val ayah: Ayah, val subject: SubjectId, val count: Int) : Notice

    /**
     * To the reciter only, with who nudged: «one line says who nudged» (S3c). [by] is null where the service does not
     * say (one older than the app).
     */
    data class Nudged(val ayah: Ayah, val word: Int?, val by: PersonId?) : Notice

    /** To the reciter only: [by] took back the nudge they had just given, and whatever another gave stays. */
    data class NudgeTakenBack(val by: PersonId?) : Notice

    /** To the person whose role changed. */
    data class RoleIs(val role: Role) : Notice

    /** To the service: a live that repeats has its next time. */
    data class NextTimeIs(val next: NextTime) : Notice
}

/**
 * Whom a notice names to a phone that its cut may not name: a moderator who nudged, to the reciter alone. Their face
 * goes with the notice; one who only listens is given away to him by nothing else, and to nobody else by this.
 */
val Notice.names: PersonId?
    get() = when (this) {
        is Notice.Nudged -> by
        is Notice.NudgeTakenBack -> by
        else -> null
    }

data class Tell(val to: Audience, val what: Notice)

/** What a live answers to an event. */
sealed interface Outcome {
    /** The state as it is now, whatever was answered. */
    val state: LiveState

    /** What must be told, in order. */
    val tell: List<Tell>

    data class Done(override val state: LiveState, override val tell: List<Tell>) : Outcome

    /**
     * Refused, and why. The request changed nothing: [state] and [tell] hold only what the time the request arrived
     * at had already brought (a live that ended by itself, a phone that stopped trying).
     */
    data class Refused(val why: Refusal, override val state: LiveState, override val tell: List<Tell>) : Outcome
}

/** What is answered to a reciter who sets a live (S1). */
sealed interface Opening {
    data class Opened(val state: LiveState, val tell: List<Tell>) : Opening
    data class Refused(val why: Refusal) : Opening
}
