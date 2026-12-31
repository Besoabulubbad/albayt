package app.albayt.core.live

import app.albayt.core.live.Kind.CardListener
import app.albayt.core.live.Kind.HandUp
import app.albayt.core.live.Kind.Listener
import app.albayt.core.live.Kind.Moderator
import app.albayt.core.live.Kind.ModeratorOnStage
import app.albayt.core.live.Kind.OtherReciter
import app.albayt.core.live.Kind.Outsider
import app.albayt.core.live.Kind.Owner
import app.albayt.core.live.Kind.Reciter
import app.albayt.core.live.Kind.RecitingOwner
import app.albayt.core.live.Kind.Removed
import app.albayt.core.live.Kind.SeniorModerator
import app.albayt.core.live.Kind.Speaker
import app.albayt.core.live.Kind.Stopped
import app.albayt.core.live.Kind.TopOwner
import app.albayt.core.live.Kind.Visitor
import app.albayt.core.live.Phase.AboutToBegin
import app.albayt.core.live.Phase.AfterChat
import app.albayt.core.live.Phase.Break
import app.albayt.core.live.Phase.Ended
import app.albayt.core.live.Phase.ReciterAway
import app.albayt.core.live.Phase.Reciting
import app.albayt.core.live.Phase.Scheduled
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Every request in every phase by every kind of person, allowed or refused for the reason the documents give
 * (docs/testing/live.md, layer 1; the table is docs/specs/live-rules.md in the form a test can walk).
 *
 * The table is written apart from the rules. A request the rules gain has no [Name] and does not compile; a name, a
 * phase or a kind with no row, or with two, fails [every request in every phase by every kind has one row].
 */
class LiveTableTest {

    /** Every request, by name. Two requests that are judged apart have two names. */
    private enum class Name {
        Begin, StartBreak, Resume, End,
        EnterInside, EnterCard, Leave,
        RaiseHand, TakeBackHand, Accept, Decline, ComeDown, OpenMic, CloseMic, Mute, TakeDown, Remove,
        OpenChat, CloseChat, Write, DeleteMessage, StopWriting,
        ReportMessage, ReportPerson, TakeBackMessageReport, TakeBackPersonReport, KeepMessage, KeepPerson, Block,
        React,
        MovePlace, ShowAyah, AskAbout, TakeBackQuestion, Nudge, TakeBackNudge,
    }

    /** The name of a request. Exhaustive: a new request must be named before this compiles. */
    private fun nameOf(ask: Ask): Name = when (ask) {
        is StateAsk -> nameOf(ask)
        is PresenceAsk -> nameOf(ask)
        is StageAsk -> nameOf(ask)
        is ChatAsk -> nameOf(ask)
        is PlaceAsk -> nameOf(ask)
    }

    private fun nameOf(ask: StateAsk): Name = when (ask) {
        StateAsk.Begin -> Name.Begin
        StateAsk.StartBreak -> Name.StartBreak
        StateAsk.Resume -> Name.Resume
        is StateAsk.End -> Name.End
    }

    private fun nameOf(ask: PresenceAsk): Name = when (ask) {
        is PresenceAsk.Enter -> if (ask.way == Way.Inside) Name.EnterInside else Name.EnterCard
        PresenceAsk.Leave -> Name.Leave
    }

    private fun nameOf(ask: StageAsk): Name = when (ask) {
        StageAsk.RaiseHand -> Name.RaiseHand
        StageAsk.TakeBackHand -> Name.TakeBackHand
        is StageAsk.Accept -> Name.Accept
        is StageAsk.Decline -> Name.Decline
        StageAsk.ComeDown -> Name.ComeDown
        StageAsk.OpenMic -> Name.OpenMic
        StageAsk.CloseMic -> Name.CloseMic
        is StageAsk.Mute -> Name.Mute
        is StageAsk.TakeDown -> Name.TakeDown
        is StageAsk.Remove -> Name.Remove
    }

    private fun nameOf(ask: ChatAsk): Name = when (ask) {
        ChatAsk.OpenChat -> Name.OpenChat
        ChatAsk.CloseChat -> Name.CloseChat
        is ChatAsk.Write -> Name.Write
        is ChatAsk.DeleteMessage -> Name.DeleteMessage
        is ChatAsk.StopWriting -> Name.StopWriting
        is ChatAsk.Report -> ask.about.name(Name.ReportMessage, Name.ReportPerson)
        is ChatAsk.TakeBackReport -> ask.about.name(Name.TakeBackMessageReport, Name.TakeBackPersonReport)
        is ChatAsk.Keep -> ask.about.name(Name.KeepMessage, Name.KeepPerson)
        is ChatAsk.Block -> Name.Block
        is ChatAsk.React -> Name.React
    }

    private fun Reported.name(aMessage: Name, aPerson: Name): Name = when (this) {
        is Reported.AMessage -> aMessage
        is Reported.APerson -> aPerson
    }

    private fun nameOf(ask: PlaceAsk): Name = when (ask) {
        is PlaceAsk.MovePlace -> Name.MovePlace
        is PlaceAsk.ShowAyah -> Name.ShowAyah
        is PlaceAsk.AskAbout -> Name.AskAbout
        is PlaceAsk.TakeBackQuestion -> Name.TakeBackQuestion
        is PlaceAsk.Nudge -> Name.Nudge
        PlaceAsk.TakeBackNudge -> Name.TakeBackNudge
    }

    /** One request of each name, about the people and the messages of [Worlds]. */
    private val asks: List<Ask> = listOf(
        StateAsk.Begin, StateAsk.StartBreak, StateAsk.Resume, StateAsk.End(keepChat = true),
        PresenceAsk.Enter(Way.Inside), PresenceAsk.Enter(Way.Card), PresenceAsk.Leave,
        StageAsk.RaiseHand, StageAsk.TakeBackHand, StageAsk.Accept(HandUp.id), StageAsk.Decline(HandUp.id),
        StageAsk.ComeDown, StageAsk.OpenMic, StageAsk.CloseMic,
        StageAsk.Mute(Others.speaker.id), StageAsk.TakeDown(Others.speaker.id), StageAsk.Remove(Others.writer.id),
        ChatAsk.OpenChat, ChatAsk.CloseChat, ChatAsk.Write(MessageId("new"), "سؤال"),
        ChatAsk.DeleteMessage(Others.plain), ChatAsk.StopWriting(Others.writer.id),
        ChatAsk.Report(Reported.AMessage(Others.plain)), ChatAsk.Report(Reported.APerson(Others.writer.id)),
        ChatAsk.TakeBackReport(Reported.AMessage(Others.reported)),
        ChatAsk.TakeBackReport(Reported.APerson(Others.writer.id)),
        ChatAsk.Keep(Reported.AMessage(Others.reported)), ChatAsk.Keep(Reported.APerson(Others.writer.id)),
        ChatAsk.Block(Others.writer.id), ChatAsk.React(Others.plain, Reaction.Like),
        PlaceAsk.MovePlace(OTHER_AYAH), PlaceAsk.ShowAyah(OTHER_AYAH), PlaceAsk.AskAbout(OTHER_AYAH, SUBJECT),
        PlaceAsk.TakeBackQuestion(OTHER_AYAH, SUBJECT), PlaceAsk.Nudge(OTHER_AYAH), PlaceAsk.TakeBackNudge,
    )

    /** A row: these requests, in these phases, by these kinds, are granted ([refused] null) or refused so. */
    private class Row(val names: Set<Name>, val phases: Set<Phase>, val kinds: Set<Kind>, val refused: Refusal?)

    private val everyone = Kind.entries.toSet()
    private val running = setOf(Reciting, Break, ReciterAway)
    private val breaks = setOf(Break, ReciterAway)
    private val withReciter = setOf(Reciting, Break)

    /** Those with a moderator's tools: a «مشرف», a «مشرف أول» and, proposed, an owner. */
    private val moderators = setOf(Moderator, ModeratorOnStage, SeniorModerator, Owner, TopOwner)

    /**
     * This live's reciter: a «قارئ», or an owner who set it (the owner, 26 December 2026: "Owner can"). Every row
     * is the same for the two but the nudge's.
     */
    private val reciters = setOf(Reciter, RecitingOwner)

    /** Signed in, inside, with no tool. */
    private val plain = setOf(Listener, HandUp, Stopped, Speaker, OtherReciter)
    private val onStage = setOf(Speaker, ModeratorOnStage)

    /** Requests that a phone must be signed in and inside the live to make. */
    private val insideAsks = Name.entries.toSet() - setOf(Name.Begin, Name.EnterInside, Name.EnterCard, Name.Leave)

    /** What still works in the chat kept after a live. */
    private val keptChatAsks = setOf(
        Name.OpenChat, Name.CloseChat, Name.Write, Name.DeleteMessage, Name.StopWriting, Name.ReportMessage,
        Name.ReportPerson, Name.TakeBackMessageReport, Name.TakeBackPersonReport, Name.KeepMessage, Name.KeepPerson,
        Name.Block, Name.Remove, Name.React,
    )

    /** What the reciter and a moderator may do to a person or a message, and nobody else. */
    private val actsOfThoseWhoRun = setOf(
        Name.Remove,
        Name.DeleteMessage,
        Name.StopWriting,
        Name.KeepMessage,
        Name.KeepPerson,
    )

    private val table: List<Row> = buildList {
        fun row(names: Set<Name>, phases: Set<Phase>, kinds: Set<Kind>, refused: Refusal? = null) =
            add(Row(names, phases, kinds, refused))
        fun row(name: Name, phases: Set<Phase>, kinds: Set<Kind>, refused: Refusal? = null) =
            row(setOf(name), phases, kinds, refused)

        // A live that ended answers nothing.
        row(Name.entries.toSet(), setOf(Ended), everyone, Refusal.LiveEnded)

        // Before it begins only its reciter can do anything: begin it.
        row(Name.Begin, setOf(Scheduled, AboutToBegin), reciters)
        row(Name.Begin, setOf(Scheduled, AboutToBegin), everyone - reciters, Refusal.NotTheReciter)
        row(Name.entries.toSet() - Name.Begin, setOf(Scheduled, AboutToBegin), everyone, Refusal.NotBegun)

        // "A removed person's later requests are all refused."
        row(Name.entries.toSet(), running + AfterChat, setOf(Removed), Refusal.Removed)

        row(Name.Begin, running, reciters, Refusal.AlreadySo)
        row(Name.Begin, running, everyone - reciters - Removed, Refusal.NotTheReciter)
        row(Name.Begin, setOf(AfterChat), everyone - Removed, Refusal.LiveEnded)

        // Coming and going. Anyone may enter, a visitor too; a phone that is in already changes nothing.
        val inside = plain + moderators + Visitor
        row(Name.EnterInside, running, inside, Refusal.AlreadySo)
        row(Name.EnterInside, running, setOf(CardListener, Outsider))
        row(Name.EnterInside, withReciter, reciters, Refusal.AlreadySo)
        row(Name.EnterInside, setOf(ReciterAway), reciters)
        row(Name.EnterCard, running, inside + Outsider + reciters)
        row(Name.EnterCard, running, setOf(CardListener), Refusal.AlreadySo)
        row(Name.Leave, running, everyone - Outsider - Removed)
        row(Name.Leave, running, setOf(Outsider), Refusal.NotInTheLive)

        // Everything else needs an account and a phone inside the live.
        row(insideAsks, running, setOf(Visitor), Refusal.NeedsAccount)
        row(insideAsks, running, setOf(CardListener), Refusal.ListeningOnly)
        row(insideAsks, running, setOf(Outsider), Refusal.NotInTheLive)
        row(insideAsks, setOf(ReciterAway), reciters, Refusal.NotInTheLive)

        // "Only the reciter changes between تلاوة and استراحة, and ends the live."
        row(Name.StartBreak, setOf(Reciting), reciters)
        row(Name.StartBreak, setOf(Break), reciters, Refusal.AlreadySo)
        row(Name.Resume, setOf(Break), reciters)
        row(Name.Resume, setOf(Reciting), reciters, Refusal.AlreadySo)
        row(setOf(Name.StartBreak, Name.Resume), running, plain + moderators, Refusal.NotTheReciter)
        row(Name.End, withReciter, reciters)
        row(Name.End, running, plain, Refusal.NotTheReciter)
        // "A moderator may end it only while the reciter is away."
        row(Name.End, withReciter, moderators, Refusal.ReciterIsHere)
        row(Name.End, setOf(ReciterAway), moderators)

        // The hand. Anyone inside may raise it; those on the stage have no need.
        row(Name.RaiseHand, running, plain + moderators - onStage - HandUp)
        row(Name.RaiseHand, running, setOf(HandUp), Refusal.AlreadySo)
        row(Name.RaiseHand, running, onStage, Refusal.AlreadyOnTheStage)
        row(Name.RaiseHand, withReciter, reciters, Refusal.AlreadyOnTheStage)
        row(Name.TakeBackHand, running, setOf(HandUp))
        row(Name.TakeBackHand, running, plain + moderators - HandUp, Refusal.NoSuchRequest)
        row(Name.TakeBackHand, withReciter, reciters, Refusal.NoSuchRequest)

        // "Join requests: can be sent; answered in the break", by the reciter and the moderators.
        row(setOf(Name.Accept, Name.Decline), running, plain, Refusal.NotAModerator)
        row(setOf(Name.Accept, Name.Decline), setOf(Reciting), moderators + reciters, Refusal.NotDuringRecitation)
        row(setOf(Name.Accept, Name.Decline), setOf(Break), moderators + reciters)
        row(setOf(Name.Accept, Name.Decline), setOf(ReciterAway), moderators)

        // The microphone. "In تلاوة every microphone but the reciter's is closed, and an open request is refused."
        val offStage = plain + moderators - onStage
        row(setOf(Name.ComeDown, Name.OpenMic, Name.CloseMic), running, offStage, Refusal.NotOnTheStage)
        row(Name.ComeDown, running, onStage)
        row(Name.OpenMic, setOf(Reciting), onStage, Refusal.OnlyTheReciterIsHeard)
        row(Name.OpenMic, breaks, onStage)
        row(Name.CloseMic, running, onStage, Refusal.AlreadySo)
        // The reciter's own is open while he recites and closed in a break, and his to change in both.
        row(Name.OpenMic, setOf(Reciting), reciters, Refusal.AlreadySo)
        row(Name.CloseMic, setOf(Reciting), reciters)
        row(Name.OpenMic, setOf(Break), reciters)
        row(Name.CloseMic, setOf(Break), reciters, Refusal.AlreadySo)
        row(Name.ComeDown, withReciter, reciters, Refusal.NotForTheReciter)

        // Muting: the other speaker's microphone is open in a break, and closed by the recitation itself.
        row(Name.Mute, running, plain, Refusal.NotAModerator)
        row(Name.Mute, setOf(Reciting), moderators + reciters, Refusal.AlreadySo)
        row(Name.Mute, setOf(Break), moderators + reciters)
        row(Name.Mute, setOf(ReciterAway), moderators)

        // What the reciter and the moderators do to a person or a message, in the live and in its kept chat.
        row(actsOfThoseWhoRun, running + AfterChat, plain, Refusal.NotAModerator)
        row(actsOfThoseWhoRun, running + AfterChat, moderators)
        row(actsOfThoseWhoRun, withReciter + AfterChat, reciters)
        row(Name.TakeDown, running, plain, Refusal.NotAModerator)
        row(Name.TakeDown, running, moderators)
        row(Name.TakeDown, withReciter, reciters)

        // The chat's switch is the reciter's; the moderators hold it while he is away, and in the kept chat.
        row(setOf(Name.OpenChat, Name.CloseChat), withReciter, plain, Refusal.NotTheReciter)
        row(setOf(Name.OpenChat, Name.CloseChat), withReciter, moderators, Refusal.ReciterIsHere)
        row(setOf(Name.OpenChat, Name.CloseChat), setOf(ReciterAway, AfterChat), plain, Refusal.NotAModerator)
        row(Name.OpenChat, withReciter + AfterChat, reciters, Refusal.AlreadySo)
        row(Name.OpenChat, setOf(ReciterAway, AfterChat), moderators, Refusal.AlreadySo)
        row(Name.CloseChat, withReciter + AfterChat, reciters)
        row(Name.CloseChat, setOf(ReciterAway, AfterChat), moderators)

        // Writing, reporting and blocking are anyone's who is signed in and inside.
        val anyoneInside = plain + moderators
        row(Name.Write, running + AfterChat, anyoneInside - Stopped)
        row(Name.Write, running + AfterChat, setOf(Stopped), Refusal.StoppedFromWriting)
        row(Name.Write, withReciter + AfterChat, reciters)
        // «أعجبني» and «لم يعجبني» are for whoever may write: one who was stopped is silent there too.
        row(Name.React, running + AfterChat, anyoneInside - Stopped)
        row(Name.React, running + AfterChat, setOf(Stopped), Refusal.StoppedFromWriting)
        row(Name.React, withReciter + AfterChat, reciters)
        val forAnyone = setOf(Name.ReportMessage, Name.ReportPerson, Name.Block)
        row(forAnyone, running + AfterChat, anyoneInside)
        row(forAnyone, withReciter + AfterChat, reciters)
        // Nobody among those who ask has reported anything, so there is nothing of theirs to take back.
        val takeBack = setOf(Name.TakeBackMessageReport, Name.TakeBackPersonReport)
        row(takeBack, running + AfterChat, anyoneInside, Refusal.NothingThere)
        row(takeBack, withReciter + AfterChat, reciters, Refusal.NothingThere)

        // The place is moved by the reciter or a moderator, while reciting; the shown ayah is the reciter's.
        row(Name.MovePlace, running, plain, Refusal.NotAModerator)
        row(Name.MovePlace, setOf(Reciting), moderators + reciters)
        row(Name.MovePlace, setOf(Break), moderators + reciters, Refusal.PlaceHeldInBreak)
        row(Name.MovePlace, setOf(ReciterAway), moderators, Refusal.PlaceHeldInBreak)
        row(Name.ShowAyah, running, anyoneInside, Refusal.NotTheReciter)
        row(Name.ShowAyah, withReciter, reciters)

        // Questions: "can be sent" in both states, by anyone signed in.
        row(Name.AskAbout, running, anyoneInside)
        row(Name.AskAbout, withReciter, reciters)
        row(Name.TakeBackQuestion, running, anyoneInside, Refusal.NothingThere)
        row(Name.TakeBackQuestion, withReciter, reciters, Refusal.NothingThere)

        // "Nudges: from moderators only", while he recites.
        row(setOf(Name.Nudge, Name.TakeBackNudge), running, plain, Refusal.NotAModerator)
        row(setOf(Name.Nudge, Name.TakeBackNudge), withReciter, setOf(Reciter), Refusal.NotAModerator)
        // An owner who recites has a moderator's tools, but a nudge is to the reciter: he does not nudge himself.
        row(setOf(Name.Nudge, Name.TakeBackNudge), withReciter, setOf(RecitingOwner), Refusal.NotForTheReciter)
        row(Name.Nudge, setOf(Reciting), moderators)
        row(Name.Nudge, breaks, moderators, Refusal.NotDuringBreak)
        row(Name.TakeBackNudge, running, moderators, Refusal.NothingThere)

        // The chat kept after a live: no sound, no stage, no place. Those who only listened are not in it.
        val live = everyone - Removed
        row(
            Name.entries.toSet() - keptChatAsks - setOf(Name.Begin, Name.EnterInside, Name.Leave),
            setOf(AfterChat),
            live,
            Refusal.LiveEnded,
        )
        row(Name.EnterInside, setOf(AfterChat), inside + reciters, Refusal.AlreadySo)
        row(Name.EnterInside, setOf(AfterChat), setOf(CardListener, Outsider))
        row(Name.Leave, setOf(AfterChat), inside + reciters)
        row(Name.Leave, setOf(AfterChat), setOf(CardListener, Outsider), Refusal.NotInTheLive)
        row(keptChatAsks, setOf(AfterChat), setOf(Visitor), Refusal.NeedsAccount)
        row(keptChatAsks, setOf(AfterChat), setOf(CardListener, Outsider), Refusal.NotInTheLive)
    }

    private fun rowsFor(name: Name, phase: Phase, kind: Kind) =
        table.filter { name in it.names && phase in it.phases && kind in it.kinds }

    @Test
    fun `every request has a name and a sample`() {
        assertEquals(Name.entries.toSet(), asks.map(::nameOf).toSet())
        assertEquals(Name.entries.size, asks.size)
    }

    private fun <T> everyCombination(of: List<T>): List<Triple<T, Phase, Kind>> =
        of.flatMap { one -> Phase.entries.flatMap { phase -> Kind.entries.map { Triple(one, phase, it) } } }

    @Test
    fun `every request in every phase by every kind has one row`() {
        val wrong = everyCombination(Name.entries).mapNotNull { (name, phase, kind) ->
            val rows = rowsFor(name, phase, kind).size
            "$name in $phase by $kind has $rows rows".takeIf { rows != 1 }
        }
        assertTrue(wrong.isEmpty(), wrong.joinToString("\n"))
    }

    /** What is wrong with the answer to [ask] by [kind] in [live], or nothing. */
    private fun wrongAnswer(ask: Ask, kind: Kind, live: LiveState): String? {
        val outcome = live.ask(kind.asker, ask)
        val expected = rowsFor(nameOf(ask), live.phase, kind).single().refused
        val what = "${nameOf(ask)} in ${live.phase} by $kind"
        return when {
            outcome.refusal() != expected ->
                "$what: expected ${expected ?: "granted"}, was ${outcome.refusal() ?: "granted"}"
            // A refused request changes nothing at all.
            outcome is Outcome.Refused && outcome.state != live -> "$what changed a refused live"
            else -> null
        }
    }

    @Test
    fun `the rules answer every request in every phase by every kind as the table says`() {
        val all = everyCombination(asks)
        assertEquals(Name.entries.size * Phase.entries.size * Kind.entries.size, all.size)
        val wrong = all.mapNotNull { (ask, phase, kind) -> wrongAnswer(ask, kind, Worlds.of(phase, kind)) }
        assertTrue(wrong.isEmpty(), "${wrong.size} of ${all.size}:\n" + wrong.joinToString("\n"))
    }

    @Test
    fun `in a live an owner recites everyone else is answered as in a reciter's`() {
        val others = everyCombination(asks).filter { (_, _, kind) -> kind !in reciters }
        assertEquals(Name.entries.size * Phase.entries.size * (Kind.entries.size - 2), others.size)
        val wrong = others.mapNotNull { (ask, phase, kind) -> wrongAnswer(ask, kind, Worlds.ofAnOwner.of(phase)) }
        assertTrue(wrong.isEmpty(), "${wrong.size} of ${others.size}:\n" + wrong.joinToString("\n"))
    }

    @Test
    fun `the worlds the table is walked over are what it says they are`() {
        for (phase in Phase.entries) for (kind in reciters) assertEquals(phase, Worlds.of(phase, kind).phase)
        for (reciter in reciters) {
            val live = Worlds.of(Break, reciter)
            assertEquals(reciter.id, live.reciter)
            assertTrue(live.chat.open)
            assertEquals(
                setOf(reciter.id, Speaker.id, ModeratorOnStage.id, Others.speaker.id),
                live.stage.map { it.person }.toSet(),
            )
            assertEquals(listOf(Others.speaker.id), live.stage.filter { it.micOpen }.map { it.person })
            assertEquals(listOf(HandUp.id), live.hands.map { it.person })
            assertEquals(setOf(Stopped.id), live.chat.stopped)
            assertEquals(setOf(Removed.id), live.removed)
            assertEquals(FIRST_AYAH, live.shownToListeners)
            val reciting = Worlds.of(Reciting, reciter)
            assertEquals(listOf(reciter.id), reciting.stage.filter { it.micOpen }.map { it.person })
            assertTrue(reciting.chat.open)
            assertTrue(Worlds.of(AfterChat, reciter).stage.isEmpty())
            assertTrue(CardListener.id !in Worlds.of(AfterChat, reciter).people)
            assertTrue((reciters - reciter).single().id !in live.people)
        }
    }
}
