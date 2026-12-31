package app.albayt.core.live

import kotlin.test.fail
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Every kind of person a live can be asked by. The table of [LiveTableTest] has a row for each of them in each phase
 * for each request.
 */
internal enum class Kind(val role: Role) {
    /** Not signed in, in the live's screen. */
    Visitor(Role.Visitor),

    /** A member whose phone listens from the card. */
    CardListener(Role.Member),

    /** A member who is not in the live. */
    Outsider(Role.Member),
    Listener(Role.Member),

    /** A member whose hand is raised. */
    HandUp(Role.Member),

    /** A member a moderator stopped from writing. */
    Stopped(Role.Member),

    /** A member on the stage. */
    Speaker(Role.Member),

    /** Holds the reciter's role; this live is another reciter's. */
    OtherReciter(Role.Reciter),
    Moderator(Role.Moderator),
    ModeratorOnStage(Role.Moderator),
    SeniorModerator(Role.SeniorModerator),
    Owner(Role.Owner),
    TopOwner(Role.TopOwner),

    /** This live's reciter, a «قارئ». */
    Reciter(Role.Reciter),

    /** This live's reciter, an owner: he set it and recites in it with no other role (the owner, 26 December 2026). */
    RecitingOwner(Role.Owner),

    /** A member a moderator removed from this live. */
    Removed(Role.Member),
    ;

    val id: PersonId get() = PersonId(name)
    val asker: Asker get() = Asker(id, role, DeviceId("$name-phone"))
}

/** People the requests of the table are about. They are in the live, and are not among those who ask. */
internal object Others {
    /** A second speaker, whose microphone is open in a break. */
    val speaker = Asker(PersonId("speaker-2"), Role.Member, DeviceId("speaker-2-phone"))

    /** A member who wrote the two messages, and whom the requests about a person name. */
    val writer = Asker(PersonId("writer"), Role.Member, DeviceId("writer-phone"))

    /** A member who reported the second message and the writer, asked a question, and liked the first message. */
    val reporter = Asker(PersonId("reporter"), Role.Member, DeviceId("reporter-phone"))

    val plain = MessageId("plain")
    val reported = MessageId("reported")
}

internal val START = Moment(1_700_000_000_000)
internal val SUBJECT = SubjectId("words")
internal val SUBJECTS = setOf(SUBJECT, SubjectId("recitation"))
internal val FIRST_AYAH = Ayah(2, 151)
internal val OTHER_AYAH = Ayah(2, 152)
internal val PLAN = Plan("تلاوة", Portion.Hizb(3), LocalDay(20_000), minute = 20 * 60)

internal fun Outcome.done(): LiveState = when (this) {
    is Outcome.Done -> state
    is Outcome.Refused -> fail("refused: $why")
}

internal fun Outcome.refusal(): Refusal? = (this as? Outcome.Refused)?.why

internal fun LiveState.ask(by: Asker, ask: Ask, after: Duration = Duration.ZERO): Outcome =
    decide(Event.Asked(by, ask, asOf + after))

/** A request that must be granted. */
internal fun LiveState.go(by: Asker, ask: Ask, after: Duration = Duration.ZERO): LiveState = ask(by, ask, after).done()

internal fun LiveState.wait(time: Duration): LiveState = decide(Event.TimePassed(asOf + time)).state

internal fun LiveState.drop(who: Asker): LiveState = decide(Event.Dropped(who.id, who.device, asOf)).state

internal fun opened(
    at: Moment? = null,
    plan: Plan = PLAN,
    numbers: LiveNumbers = LiveNumbers(),
    by: Asker = Kind.Reciter.asker,
): LiveState = when (val opening = openLive(LiveId("live"), by, plan, at, START, SUBJECTS, numbers)) {
    is Opening.Opened -> opening.state
    is Opening.Refused -> fail("not opened: ${opening.why}")
}

/** A live just begun: the reciter alone, reciting. */
internal fun begun(numbers: LiveNumbers = LiveNumbers(), by: Asker = Kind.Reciter.asker): LiveState =
    opened(numbers = numbers, by = by).go(by, StateAsk.Begin)

/**
 * The live the table is walked over, in each phase: every kind of person is in it as their kind says, the chat is
 * on and holds two messages, one of them reported once, and a place is set. Each is reached through the rules
 * themselves, one granted request after another. Its [reciter] is a «قارئ» or an owner; the other of the two is not
 * in it.
 */
internal class World(private val reciter: Asker) {
    private val moderator = Kind.Moderator.asker

    val scheduled: LiveState = opened(at = START + 100_000.seconds, by = reciter)
    val aboutToBegin: LiveState = opened(by = reciter)

    val onBreak: LiveState = run {
        val away = setOf(Kind.Reciter, Kind.RecitingOwner, Kind.Outsider, Kind.CardListener)
        val inside = Kind.entries.filter { it !in away }.map { it.asker } +
            listOf(Others.speaker, Others.writer, Others.reporter)
        val entered = inside
            .fold(begun(by = reciter).go(reciter, PlaceAsk.MovePlace(FIRST_AYAH))) { live, who ->
                live.go(who, PresenceAsk.Enter())
            }
            .go(Kind.CardListener.asker, PresenceAsk.Enter(Way.Card))
            .go(reciter, StateAsk.StartBreak)
        val seated = listOf(
            Kind.Speaker.asker,
            Kind.ModeratorOnStage.asker,
            Others.speaker,
        ).fold(entered) { live, who ->
            live.go(who, StageAsk.RaiseHand).go(moderator, StageAsk.Accept(who.id))
        }
        seated.go(Others.speaker, StageAsk.OpenMic)
            .go(Kind.HandUp.asker, StageAsk.RaiseHand)
            .go(reciter, ChatAsk.OpenChat)
            .go(Others.writer, ChatAsk.Write(Others.plain, "سلام"))
            .go(Others.writer, ChatAsk.Write(Others.reported, "سلام عليكم", replyTo = Others.plain))
            .go(Others.reporter, ChatAsk.Report(Reported.AMessage(Others.reported)))
            .go(Others.reporter, ChatAsk.Report(Reported.APerson(Others.writer.id)))
            .go(Others.reporter, ChatAsk.React(Others.plain, Reaction.Like))
            .go(Others.speaker, ChatAsk.React(Others.plain, Reaction.Dislike))
            .go(Others.reporter, PlaceAsk.AskAbout(FIRST_AYAH, SUBJECT))
            .go(moderator, ChatAsk.StopWriting(Kind.Stopped.id))
            .go(moderator, StageAsk.Remove(Kind.Removed.id))
            .wait(60.seconds)
    }

    val reciting: LiveState = onBreak.go(reciter, StateAsk.Resume).go(reciter, ChatAsk.OpenChat)

    val reciterAway: LiveState = onBreak.drop(reciter).wait(10.seconds)

    val afterChat: LiveState = onBreak.go(reciter, StateAsk.End(keepChat = true))

    val ended: LiveState = onBreak.go(reciter, StateAsk.End())

    fun of(phase: Phase): LiveState = when (phase) {
        Phase.Scheduled -> scheduled
        Phase.AboutToBegin -> aboutToBegin
        Phase.Reciting -> reciting
        Phase.Break -> onBreak
        Phase.ReciterAway -> reciterAway
        Phase.AfterChat -> afterChat
        Phase.Ended -> ended
    }
}

/** The live of a «قارئ», which the rules are tested over one by one, and beside it the live an owner recites in. */
internal object Worlds {
    private val ofAReciter = World(Kind.Reciter.asker)

    /** The same live, set and recited by an owner. */
    val ofAnOwner = World(Kind.RecitingOwner.asker)

    val onBreak: LiveState get() = ofAReciter.onBreak
    val reciting: LiveState get() = ofAReciter.reciting
    val reciterAway: LiveState get() = ofAReciter.reciterAway
    val afterChat: LiveState get() = ofAReciter.afterChat
    val ended: LiveState get() = ofAReciter.ended

    fun of(phase: Phase): LiveState = ofAReciter.of(phase)

    /** The live [kind] is asked in: an owner who recites is asked in his own. */
    fun of(phase: Phase, kind: Kind): LiveState =
        if (kind == Kind.RecitingOwner) ofAnOwner.of(phase) else ofAReciter.of(phase)
}
