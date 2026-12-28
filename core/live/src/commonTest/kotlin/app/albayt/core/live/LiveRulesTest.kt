package app.albayt.core.live

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** The rules of docs/testing/live.md, layer 1, one by one, where the table of [LiveTableTest] cannot say them. */
@Suppress("LargeClass") // one test for each rule
class LiveRulesTest {

    private val reciter = Kind.Reciter.asker
    private val moderator = Kind.Moderator.asker
    private val listener = Kind.Listener.asker
    private val speaker = Kind.Speaker.asker

    private fun member(name: String) = Asker(PersonId(name), Role.Member, DeviceId("$name-phone"))

    private fun LiveState.with(vararg who: Asker): LiveState = who.fold(
        this,
    ) { live, one -> live.go(one, PresenceAsk.Enter()) }

    // The state.

    @Test
    fun `a live begins reciting with the chat off and its reciter alone on the stage`() {
        val live = begun()
        assertEquals(Phase.Reciting, live.phase)
        assertFalse(live.chat.open)
        assertEquals(listOf(Seat(reciter.id, reciter.device, micOpen = true)), live.stage)
        assertNull(live.shownToListeners)
    }

    @Test
    fun `a reciter sets a live and so does an owner and nobody else`() {
        for (role in Role.entries) {
            val opening = openLive(LiveId("x"), Asker(PersonId("p"), role, DeviceId("d")), PLAN, null, START, SUBJECTS)
            when (role) {
                Role.Reciter, Role.Owner, Role.TopOwner -> assertIs<Opening.Opened>(opening)
                Role.Visitor -> assertEquals(Opening.Refused(Refusal.NeedsAccount), opening)
                // Whether a «مشرف أول» or a «مشرف» may recite was not asked: they may not.
                Role.Member, Role.Moderator, Role.SeniorModerator ->
                    assertEquals(Opening.Refused(Refusal.NotAReciter), opening)
            }
        }
    }

    @Test
    fun `pressing play closes the chat and every microphone but the reciter's in the same step`() {
        val live = Worlds.onBreak.go(speaker, StageAsk.OpenMic).go(reciter, StageAsk.OpenMic)
        assertEquals(3, live.stage.count { it.micOpen })
        val outcome = live.ask(reciter, StateAsk.Resume)
        val reciting = outcome.done()
        assertEquals(listOf(reciter.id), reciting.stage.filter { it.micOpen }.map { it.person })
        assertFalse(reciting.chat.open)
        assertEquals(live.revision + 1, reciting.revision)
        assertTrue(everyone(Notice.ChatIs(false)) in outcome.tell)
        // The messages are still there for when he turns it on again; they go when the live ends.
        assertEquals(2, reciting.chat.messages.size)
    }

    // The stage.

    @Test
    fun `the stage never holds more than nine with the reciter and a hand waits for a seat`() {
        val members = (1..9).map { member("m$it") }
        var live = begun().with(moderator, *members.toTypedArray()).go(reciter, StateAsk.StartBreak)
        members.forEach { live = live.go(it, StageAsk.RaiseHand) }
        members.take(8).forEach { live = live.go(moderator, StageAsk.Accept(it.id)) }
        assertEquals(9, live.stage.size)
        assertEquals(Refusal.StageFull, live.ask(moderator, StageAsk.Accept(members[8].id)).refusal())
        // "The hand still sends the request" on a full stage, and the person is told.
        val late = member("late")
        val raised = live.with(late).ask(late, StageAsk.RaiseHand)
        assertTrue(onlyTo(late.id, Notice.StageIsFullNow) in raised.tell)
        assertTrue(thoseWhoRun(Notice.HandRaised(late.id, stageFull = true)) in raised.tell)
        // Once a seat is free it can be accepted.
        val freed = raised.done().go(members[0], StageAsk.ComeDown).go(moderator, StageAsk.Accept(members[8].id))
        assertEquals(9, freed.stage.size)
    }

    @Test
    fun `nobody accepts their own request and a moderator needs another to accept theirs`() {
        val live = begun().with(moderator).go(reciter, StateAsk.StartBreak).go(moderator, StageAsk.RaiseHand)
        assertEquals(Refusal.NotYourOwn, live.ask(moderator, StageAsk.Accept(moderator.id)).refusal())
        assertEquals(Refusal.NotYourOwn, live.ask(moderator, StageAsk.Decline(moderator.id)).refusal())
        assertTrue(live.go(reciter, StageAsk.Accept(moderator.id)).seatOf(moderator.id) != null)
    }

    @Test
    fun `an accepted person sits with the microphone closed and opens it from the phone that asked`() {
        val other = listener.copy(device = DeviceId("tablet"))
        val live = begun().with(moderator, listener, other).go(reciter, StateAsk.StartBreak)
            .go(listener, StageAsk.RaiseHand).go(moderator, StageAsk.Accept(listener.id))
        assertEquals(Seat(listener.id, listener.device, micOpen = false), live.seatOf(listener.id))
        assertEquals(Refusal.SeatOnAnotherPhone, live.ask(other, StageAsk.OpenMic).refusal())
        assertTrue(live.go(listener, StageAsk.OpenMic).seatOf(listener.id)!!.micOpen)
    }

    @Test
    fun `a moderator cannot mute take down stop or remove the reciter`() {
        val live = Worlds.onBreak
        for (ask in listOf(
            StageAsk.Mute(reciter.id),
            StageAsk.TakeDown(reciter.id),
            StageAsk.Remove(reciter.id),
            ChatAsk.StopWriting(reciter.id),
        )) {
            assertEquals(Refusal.NotTheReciterEver, live.ask(moderator, ask).refusal(), "$ask")
        }
    }

    @Test
    fun `a muted person is told and can open the microphone again and one taken down has the hand back`() {
        val live = Worlds.onBreak
        val muted = live.ask(moderator, StageAsk.Mute(Others.speaker.id))
        assertTrue(onlyTo(Others.speaker.id, Notice.MutedByAModerator) in muted.tell)
        assertTrue(muted.done().go(Others.speaker, StageAsk.OpenMic).seatOf(Others.speaker.id)!!.micOpen)
        val down = live.ask(moderator, StageAsk.TakeDown(Others.speaker.id))
        assertTrue(onlyTo(Others.speaker.id, Notice.TakenDown) in down.tell)
        assertNull(down.done().seatOf(Others.speaker.id))
        assertNull(down.done().ask(Others.speaker, StageAsk.RaiseHand).refusal())
    }

    @Test
    fun `a removed person is told once and every later request of theirs is refused until the live ends`() {
        val outcome = Worlds.onBreak.ask(moderator, StageAsk.Remove(Others.speaker.id))
        assertTrue(onlyTo(Others.speaker.id, Notice.RemovedFromTheLive) in outcome.tell)
        val live = outcome.done()
        assertNull(live.seatOf(Others.speaker.id))
        assertTrue(Others.speaker.id !in live.people)
        for (way in Way.entries) assertEquals(
            Refusal.Removed,
            live.ask(Others.speaker, PresenceAsk.Enter(way)).refusal(),
        )
        // As a visitor they can still listen: nothing tells one visitor from another (the map, point 41).
        val visitor = Asker(PersonId("a-pass"), Role.Visitor, Others.speaker.device)
        assertNull(live.ask(visitor, PresenceAsk.Enter(Way.Card)).refusal())
    }

    // The chat.

    @Test
    fun `the chat is off until the reciter turns it on and nobody writes while it is off`() {
        val live = begun().with(moderator, listener)
        for (who in listOf(reciter, moderator, listener)) {
            assertEquals(Refusal.ChatClosed, live.ask(who, ChatAsk.Write(MessageId("a"), "x")).refusal())
        }
        // He can turn it on while he recites, and off again.
        val open = live.go(reciter, ChatAsk.OpenChat)
        assertNull(open.ask(listener, ChatAsk.Write(MessageId("a"), "x")).refusal())
        assertEquals(
            Refusal.ChatClosed,
            open.go(reciter, ChatAsk.CloseChat).ask(listener, ChatAsk.Write(MessageId("a"), "x")).refusal(),
        )
    }

    @Test
    fun `a message is at most three hundred characters and its line breaks become spaces`() {
        val live = begun().with(listener).go(reciter, ChatAsk.OpenChat)
        assertNull(live.ask(listener, ChatAsk.Write(MessageId("a"), "ب".repeat(300))).refusal())
        assertEquals(Refusal.TooLong, live.ask(listener, ChatAsk.Write(MessageId("a"), "ب".repeat(301))).refusal())
        assertEquals(Refusal.EmptyMessage, live.ask(listener, ChatAsk.Write(MessageId("a"), " \n ")).refusal())
        val written = live.go(listener, ChatAsk.Write(MessageId("a"), "one\ntwo\r\nthree"))
        assertEquals("one two three", written.chat.messages.single().text)
        // A character outside the first plane is one character, as a person counts.
        val wide = "🕋"
        assertEquals(1, wide.characters())
        assertNull(live.ask(listener, ChatAsk.Write(MessageId("a"), wide.repeat(300))).refusal())
        assertEquals(Refusal.TooLong, live.ask(listener, ChatAsk.Write(MessageId("a"), wide.repeat(301))).refusal())
    }

    @Test
    fun `a person stopped from writing stays stopped until the live ends`() {
        val live = Worlds.onBreak
        val stopped = Kind.Stopped.asker
        val later = live.go(reciter, StateAsk.Resume).go(reciter, StateAsk.StartBreak).go(reciter, ChatAsk.OpenChat)
        assertEquals(Refusal.StoppedFromWriting, later.ask(stopped, ChatAsk.Write(MessageId("a"), "x")).refusal())
        assertEquals(
            Refusal.StoppedFromWriting,
            Worlds.afterChat.ask(stopped, ChatAsk.Write(MessageId("a"), "x")).refusal(),
        )
        assertTrue(Worlds.ended.chat.stopped.isEmpty())
    }

    @Test
    fun `a person deletes their own message and not another's`() {
        val live = Worlds.onBreak
        assertEquals(Refusal.NotAModerator, live.ask(listener, ChatAsk.DeleteMessage(Others.plain)).refusal())
        val deleted = live.go(Others.writer, ChatAsk.DeleteMessage(Others.plain))
        assertEquals(listOf(Others.reported), deleted.chat.messages.map { it.id })
        assertEquals(Refusal.NoSuchMessage, deleted.ask(moderator, ChatAsk.DeleteMessage(Others.plain)).refusal())
    }

    // Reports.

    @Test
    fun `three different people hide a message until a moderator keeps or deletes it`() {
        val about = Reported.AMessage(Others.reported)
        val second = Worlds.onBreak.go(listener, ChatAsk.Report(about))
        assertEquals(2, second.chatFor(listener.id).size)
        // One person's reports count once.
        assertEquals(Refusal.AlreadySo, second.ask(listener, ChatAsk.Report(about)).refusal())
        assertEquals(Refusal.NotYourOwn, second.ask(Others.writer, ChatAsk.Report(about)).refusal())
        val third = second.ask(speaker, ChatAsk.Report(about))
        assertTrue(everyone(Notice.MessageHidden(Others.reported)) in third.tell)
        val hidden = third.done()
        for (viewer in listOf(listener, speaker, Others.writer, moderator, reciter)) {
            assertEquals(listOf(Others.plain), hidden.chatFor(viewer.id).map { it.id }, "${viewer.id}")
        }
        assertEquals(listOf(Others.reported), hidden.reportedMessages.map { it.id })
        val kept = hidden.ask(moderator, ChatAsk.Keep(about))
        assertTrue(everyone(Notice.MessageShownAgain(Others.reported)) in kept.tell)
        assertEquals(2, kept.done().chatFor(listener.id).size)
        assertTrue(kept.done().reportedMessages.isEmpty())
        assertTrue(hidden.go(moderator, ChatAsk.DeleteMessage(Others.reported)).reportedMessages.isEmpty())
    }

    @Test
    fun `a report is taken back for five seconds and nobody but the reporter is told who reported`() {
        val about = Reported.AMessage(Others.plain)
        val outcome = Worlds.onBreak.ask(listener, ChatAsk.Report(about))
        assertEquals(
            listOf(onlyTo(listener.id, Notice.ReportReceived), thoseWhoRun(Notice.ReportsChanged)),
            outcome.tell,
        )
        val live = outcome.done()
        assertNull(live.ask(listener, ChatAsk.TakeBackReport(about), after = 5.seconds).refusal())
        assertEquals(Refusal.TooLate, live.ask(listener, ChatAsk.TakeBackReport(about), after = 6.seconds).refusal())
        assertEquals(Refusal.NothingThere, live.ask(speaker, ChatAsk.TakeBackReport(about)).refusal())
    }

    @Test
    fun `a report of a person reaches those who moderate and hides nothing`() {
        val about = Reported.APerson(Others.writer.id)
        val live = Worlds.onBreak.go(listener, ChatAsk.Report(about)).go(speaker, ChatAsk.Report(about))
        assertEquals(3, live.chat.reportedPeople.getValue(Others.writer.id).size)
        assertEquals(2, live.chatFor(listener.id).size)
        assertEquals(Refusal.NotYourOwn, live.ask(Others.writer, ChatAsk.Report(about)).refusal())
        assertEquals(
            Refusal.NoSuchPerson,
            live.ask(listener, ChatAsk.Report(Reported.APerson(PersonId("nobody")))).refusal(),
        )
        assertTrue(live.go(moderator, ChatAsk.Keep(about)).chat.reportedPeople.isEmpty())
    }

    @Test
    fun `blocking changes nothing in the live and is told to the one who blocked alone`() {
        val live = Worlds.onBreak
        val outcome = live.ask(listener, ChatAsk.Block(Others.writer.id))
        assertEquals(live, outcome.done())
        assertEquals(
            listOf(
                onlyTo(listener.id, Notice.Blocked(Others.writer.id)),
                Tell(Audience.TheService, Notice.Blocked(Others.writer.id)),
            ),
            outcome.tell,
        )
        assertTrue(live.chatFor(listener.id, blocked = setOf(Others.writer.id)).isEmpty())
        assertEquals(2, live.chatFor(Others.writer.id, blocked = setOf(Others.writer.id)).size)
        assertEquals(Refusal.NotYourOwn, live.ask(listener, ChatAsk.Block(listener.id)).refusal())
    }

    // The reciter away.

    @Test
    fun `ten seconds after the reciter's connection drops the live is in a break and waits`() {
        val live = begun().with(moderator, listener).go(reciter, PlaceAsk.MovePlace(FIRST_AYAH)).drop(reciter)
        assertEquals(Phase.Reciting, live.wait(9.seconds).phase)
        val outcome = live.decide(Event.TimePassed(live.asOf + 10.seconds))
        assertEquals(Phase.ReciterAway, outcome.state.phase)
        assertTrue(everyone(Notice.ReciterIsAway) in outcome.tell)
        // "The fixed ayah is the last one recited", and he is not heard.
        assertEquals(FIRST_AYAH, outcome.state.shownToListeners)
        assertTrue(outcome.state.stage.none { it.micOpen })
        // With a moderator in it there is no time limit.
        assertEquals(Phase.ReciterAway, outcome.state.wait(24.hours).phase)
    }

    @Test
    fun `a reciter who returns within ten seconds changes nothing and one who returns later finds a break`() {
        val live = begun().with(moderator).drop(reciter)
        val soon = live.go(reciter, PresenceAsk.Enter(), after = 9.seconds).wait(1.hours)
        assertEquals(Phase.Reciting, soon.phase)
        val back = live.wait(11.seconds).ask(reciter, PresenceAsk.Enter())
        assertEquals(Phase.Break, back.done().phase)
        assertTrue(everyone(Notice.ReciterIsBack) in back.tell)
        // "The live stays in استراحة until he presses play", and his microphone is a break's.
        assertEquals(Phase.Break, back.done().wait(1.hours).phase)
        assertFalse(back.done().seatOf(reciter.id)!!.micOpen, "a break's: closed until he opens it")
        assertEquals(Phase.Reciting, back.done().go(reciter, StateAsk.Resume).phase)
    }

    @Test
    fun `while he is away moderators hold the chat's switch and may end the live and nobody becomes the reciter`() {
        val live = Worlds.reciterAway
        assertFalse(live.go(moderator, ChatAsk.CloseChat).chat.open)
        for (who in Kind.entries.filter { it != Kind.Reciter }) {
            assertTrue(live.ask(who.asker, StateAsk.Resume).refusal() != null, "$who")
            assertTrue(live.ask(who.asker, StateAsk.StartBreak).refusal() != null, "$who")
        }
        val ended = live.ask(moderator, StateAsk.End(keepChat = true))
        // The choice to keep the chat is the reciter's: a moderator's end keeps none.
        assertEquals(Phase.Ended, ended.done().phase)
        assertEquals(EndReason.ByAModerator, ended.done().endReason)
    }

    @Test
    fun `with no moderator a live whose reciter is away ends after ten minutes`() {
        val members = (1..3).map { member("m$it") }
        val live = begun().with(*members.toTypedArray()).drop(reciter)
        assertEquals(Phase.ReciterAway, live.wait(10.minutes - 1.seconds).phase)
        val outcome = live.decide(Event.TimePassed(live.asOf + 10.minutes))
        assertEquals(Phase.Ended, outcome.state.phase)
        assertEquals(EndReason.ReciterAway, outcome.state.endReason)
        assertTrue(everyone(Notice.Ended(EndReason.ReciterAway, chatKept = false)) in outcome.tell)
    }

    @Test
    fun `the ten minutes are counted from the last moderator's leaving when that was later`() {
        val members = (1..3).map { member("m$it") }
        val live = begun().with(moderator, *members.toTypedArray()).drop(reciter).wait(30.minutes)
        assertEquals(Phase.ReciterAway, live.phase)
        val left = live.go(moderator, PresenceAsk.Leave)
        assertEquals(Phase.ReciterAway, left.wait(10.minutes - 1.seconds).phase)
        assertEquals(Phase.Ended, left.wait(10.minutes).phase)
        // A moderator who comes back in time holds it open again.
        assertEquals(Phase.ReciterAway, left.wait(5.minutes).with(moderator).wait(24.hours).phase)
    }

    /** The owner, 27 December 2026. The design ended it at once below three listeners. */
    @Test
    fun `it waits its ten minutes for the reciter however few listen`() {
        val members = (1..3).map { member("m$it") }
        for (few in 0..3) {
            val away = begun().with(*members.take(few).toTypedArray()).drop(reciter)
            assertEquals(Phase.Reciting, away.wait(9.seconds).phase, "$few listen")
            assertEquals(Phase.ReciterAway, away.wait(10.seconds).phase, "$few listen")
            assertEquals(Phase.ReciterAway, away.wait(10.minutes - 1.seconds).phase, "$few listen")
            assertEquals(Phase.Ended, away.wait(10.minutes).phase, "$few listen")
            // Back within them, he has his live: in a break, until he presses play.
            assertEquals(Phase.Break, away.wait(9.minutes).with(reciter).phase, "$few listen")
        }
        // And whoever leaves meanwhile ends nothing.
        val one = begun().with(members[0]).drop(reciter).wait(1.minutes)
        assertEquals(Phase.ReciterAway, one.go(members[0], PresenceAsk.Leave).phase)
        // The numbers are settings: the service may change them.
        val short = begun(LiveNumbers(unattendedEndsAfter = 1.minutes)).with(members[0]).drop(reciter)
        assertEquals(Phase.Ended, short.wait(1.minutes).phase)
    }

    @Test
    fun `a reciter who loses the role while his live runs is away from that second`() {
        val live = begun().with(moderator, listener)
        val outcome = live.decide(Event.RoleChanged(reciter.id, Role.Member, live.asOf))
        assertEquals(Phase.ReciterAway, outcome.state.phase)
        val member = reciter.copy(role = Role.Member)
        assertEquals(Refusal.NotTheReciter, outcome.state.ask(member, StateAsk.Resume).refusal())
        assertEquals(Refusal.NotTheReciter, outcome.state.ask(member, StateAsk.End()).refusal())
        // Given back, the role does not make him this live's reciter again.
        val again = outcome.state.decide(Event.RoleChanged(reciter.id, Role.Reciter, live.asOf)).state
        assertEquals(Refusal.NotTheReciter, again.ask(reciter, StateAsk.Resume).refusal())
        assertNull(again.ask(moderator, StateAsk.End()).refusal())
    }

    // An owner who recites (the owner, 26 December 2026: "Owner can").

    private val owner = Kind.RecitingOwner.asker

    @Test
    fun `an owner begins a live he set and is its reciter without the reciter's role`() {
        for (host in listOf(owner, Kind.TopOwner.asker)) {
            val live = begun(by = host).with(moderator, listener)
            assertEquals(Phase.Reciting, live.phase)
            assertTrue(live.isReciter(host.id))
            assertEquals(host.role, live.people.getValue(host.id).role)
            assertEquals(listOf(Seat(host.id, host.device, micOpen = true)), live.stage)
            // He is not among its listeners, and he alone has its button.
            assertEquals(2, live.listeners)
            val onBreak = live.go(host, StateAsk.StartBreak).go(host, ChatAsk.OpenChat)
            assertEquals(
                Phase.Reciting,
                onBreak.go(host, PlaceAsk.ShowAyah(FIRST_AYAH)).go(host, StateAsk.Resume).phase,
            )
            assertEquals(Phase.AfterChat, onBreak.go(host, StateAsk.End(keepChat = true)).phase)
        }
        // Another owner in his live is a moderator there, and not its reciter.
        val another = Kind.Owner.asker
        val live = begun(by = owner).with(another)
        assertEquals(Refusal.NotTheReciter, live.ask(another, StateAsk.StartBreak).refusal())
        assertEquals(Refusal.ReciterIsHere, live.ask(another, StateAsk.End()).refusal())
        assertEquals(Refusal.NotTheReciter, opened(by = owner).ask(another, StateAsk.Begin).refusal())
    }

    @Test
    fun `an owner who recites keeps a moderator's acts and is nudged but does not nudge`() {
        val live = Worlds.ofAnOwner.onBreak
        val acts = listOf(
            StageAsk.Accept(Kind.HandUp.id),
            StageAsk.Mute(Others.speaker.id),
            StageAsk.TakeDown(Others.speaker.id),
            StageAsk.Remove(Others.writer.id),
            ChatAsk.DeleteMessage(Others.plain),
            ChatAsk.StopWriting(Others.writer.id),
            ChatAsk.Keep(Reported.AMessage(Others.reported)),
        )
        for (ask in acts) assertNull(live.ask(owner, ask).refusal(), "$ask")
        // The nudge is to him: the moderators' reaches him alone, and he has none to give.
        val reciting = Worlds.ofAnOwner.reciting
        assertEquals(Refusal.NotForTheReciter, reciting.ask(owner, PlaceAsk.Nudge(FIRST_AYAH)).refusal())
        assertEquals(Refusal.NotForTheReciter, reciting.ask(owner, PlaceAsk.TakeBackNudge).refusal())
        val nudged = reciting.ask(moderator, PlaceAsk.Nudge(FIRST_AYAH))
        assertEquals(listOf(Tell(Audience.TheReciter, Notice.Nudged(FIRST_AYAH, null, moderator.id))), nudged.tell)
        // Nobody mutes, takes down, stops or removes him, another owner neither.
        for (ask in listOf(
            StageAsk.Mute(owner.id),
            StageAsk.TakeDown(owner.id),
            StageAsk.Remove(owner.id),
            ChatAsk.StopWriting(owner.id),
        )) {
            for (who in listOf(moderator, Kind.Owner.asker, Kind.TopOwner.asker)) {
                assertEquals(Refusal.NotTheReciterEver, live.ask(who, ask).refusal(), "$ask by ${who.role}")
            }
        }
        // His microphone is his to open and to close, and his seat is his, as any reciter's.
        val speaking = live.go(owner, StageAsk.OpenMic)
        assertFalse(speaking.go(owner, StageAsk.CloseMic).seatOf(owner.id)!!.micOpen)
        assertEquals(Refusal.NotForTheReciter, live.ask(owner, StageAsk.ComeDown).refusal())
    }

    @Test
    fun `an owner who recites and goes away is a reciter who is away`() {
        val members = (1..3).map { member("m$it") }
        val live = begun(by = owner).with(moderator, *members.toTypedArray()).drop(owner)
        assertEquals(Phase.Reciting, live.wait(9.seconds).phase)
        val away = live.wait(10.seconds)
        assertEquals(Phase.ReciterAway, away.phase)
        // A moderator holds it open, holds the chat's switch and may end it; when he returns it is a break.
        assertEquals(Phase.ReciterAway, away.wait(24.hours).phase)
        assertTrue(away.go(moderator, ChatAsk.OpenChat).chat.open)
        assertEquals(EndReason.ByAModerator, away.go(moderator, StateAsk.End()).endReason)
        val back = away.ask(owner, PresenceAsk.Enter())
        assertEquals(Phase.Break, back.done().phase)
        assertTrue(everyone(Notice.ReciterIsBack) in back.tell)
        // He does not count as the moderator who keeps his own live open: with no other, it ends by itself.
        val alone = begun(by = owner).with(*members.toTypedArray()).drop(owner)
        assertEquals(Phase.ReciterAway, alone.wait(10.minutes - 1.seconds).phase)
        assertEquals(EndReason.ReciterAway, alone.wait(10.minutes).endReason)
    }

    @Test
    fun `an owner who is made a member while he recites is away from that second`() {
        val live = begun(by = owner).with(moderator, listener)
        val outcome = live.decide(Event.RoleChanged(owner.id, Role.Member, live.asOf))
        assertEquals(Phase.ReciterAway, outcome.state.phase)
        val member = owner.copy(role = Role.Member)
        assertEquals(Refusal.NotTheReciter, outcome.state.ask(member, StateAsk.Resume).refusal())
        // He has lost the owner's tools with the role, and his seat stays a seat.
        assertEquals(Refusal.NotAModerator, outcome.state.ask(member, StageAsk.Remove(listener.id)).refusal())
        assertTrue(outcome.state.seatOf(owner.id) != null)
        // Before it began, the same change leaves a live he cannot begin.
        val unbegun = opened(by = owner).decide(Event.RoleChanged(owner.id, Role.Member, START)).state
        assertEquals(Refusal.NotAReciter, unbegun.ask(member, StateAsk.Begin).refusal())
    }

    @Test
    fun `a reciter the server makes an owner stays his live's reciter and one made a moderator does not`() {
        val live = begun().with(moderator, listener)
        val promoted = live.decide(Event.RoleChanged(reciter.id, Role.Owner, live.asOf)).state
        assertEquals(Phase.Reciting, promoted.phase)
        val asOwner = reciter.copy(role = Role.Owner)
        assertTrue(promoted.isReciter(reciter.id))
        assertEquals(Phase.Break, promoted.go(asOwner, StateAsk.StartBreak).phase)
        // Whether a «مشرف أول» may recite was not asked: a reciter made one is a reciter no longer.
        val moved = live.decide(Event.RoleChanged(reciter.id, Role.SeniorModerator, live.asOf)).state
        assertEquals(Phase.ReciterAway, moved.phase)
        assertEquals(
            Refusal.NotTheReciter,
            moved.ask(reciter.copy(role = Role.SeniorModerator), StateAsk.Resume).refusal(),
        )
    }

    // Roles inside a live.

    @Test
    fun `a role taken in the middle of a live takes its tools at once and a seat stays a seat`() {
        val onStage = Kind.ModeratorOnStage.asker
        val live = Worlds.onBreak
        assertNull(live.ask(onStage, StageAsk.Mute(Others.speaker.id)).refusal())
        val outcome = live.decide(Event.RoleChanged(onStage.id, Role.Member, live.asOf))
        assertTrue(onlyTo(onStage.id, Notice.RoleIs(Role.Member)) in outcome.tell)
        val member = onStage.copy(role = Role.Member)
        assertEquals(Refusal.NotAModerator, outcome.state.ask(member, StageAsk.Mute(Others.speaker.id)).refusal())
        assertTrue(outcome.state.seatOf(onStage.id) != null)
    }

    @Test
    fun `the role the service read with a request is the truth of that request`() {
        // The live had not heard that the listener is a moderator now, or that the moderator is one no longer.
        val live = Worlds.onBreak
        assertNull(live.ask(listener.copy(role = Role.Moderator), StageAsk.Mute(Others.speaker.id)).refusal())
        val demoted = live.ask(moderator.copy(role = Role.Member), StageAsk.Mute(Others.speaker.id))
        assertEquals(Refusal.NotAModerator, demoted.refusal())
        assertEquals(Role.Member, demoted.state.people.getValue(moderator.id).role)
    }

    // Listening only, and who is a listener.

    @Test
    fun `everyone in the live but its reciter is a listener once whatever their phones`() {
        val visitor = Kind.Visitor.asker
        val live = begun().with(moderator, listener, visitor)
            .go(listener.copy(device = DeviceId("tablet")), PresenceAsk.Enter(Way.Card))
            .go(Kind.CardListener.asker, PresenceAsk.Enter(Way.Card))
        assertEquals(4, live.listeners)
        // A phone that lost its connection is counted while it tries, thirty seconds, and then no longer.
        val lost = live.drop(visitor)
        assertEquals(4, lost.wait(29.seconds).listeners)
        assertEquals(3, lost.wait(30.seconds).listeners)
        assertEquals(4, lost.wait(29.seconds).go(visitor, PresenceAsk.Enter()).wait(1.hours).listeners)
    }

    @Test
    fun `a phone goes from the card to the inside without leaving and gives up its seat when it goes back`() {
        val card = Kind.CardListener.asker
        val inside = Worlds.onBreak.go(card, PresenceAsk.Enter(Way.Inside))
        assertEquals(Worlds.onBreak.listeners, inside.listeners)
        assertNull(inside.ask(card, StageAsk.RaiseHand).refusal())
        val back = Worlds.onBreak.go(speaker, PresenceAsk.Enter(Way.Card))
        assertNull(back.seatOf(speaker.id))
        assertEquals(Refusal.ListeningOnly, back.ask(speaker, StageAsk.RaiseHand).refusal())
    }

    @Test
    fun `a speaker whose phone drops is not heard and loses the seat when the phone stops trying`() {
        val dropped = Worlds.onBreak.drop(Others.speaker)
        assertFalse(dropped.seatOf(Others.speaker.id)!!.micOpen)
        assertNull(dropped.wait(30.seconds).seatOf(Others.speaker.id))
        val back = dropped.wait(20.seconds).go(Others.speaker, PresenceAsk.Enter())
        assertTrue(back.wait(1.hours).seatOf(Others.speaker.id) != null)
    }

    // Questions and nudges.

    @Test
    fun `one question for each person ayah and subject and it is taken back within five seconds`() {
        val live = Worlds.onBreak
        val outcome = live.ask(listener, PlaceAsk.AskAbout(FIRST_AYAH, SUBJECT))
        // The reciter and the moderators are told a count, never who asked.
        assertEquals(listOf(thoseWhoRun(Notice.QuestionsAre(FIRST_AYAH, SUBJECT, 2))), outcome.tell)
        val asked = outcome.done()
        assertEquals(mapOf(FIRST_AYAH to mapOf(SUBJECT to 2)), asked.questionCounts())
        assertEquals(Refusal.AlreadySo, asked.ask(listener, PlaceAsk.AskAbout(FIRST_AYAH, SUBJECT)).refusal())
        assertNull(asked.ask(listener, PlaceAsk.AskAbout(FIRST_AYAH, SUBJECTS.last())).refusal())
        assertEquals(
            Refusal.NoSuchSubject,
            asked.ask(listener, PlaceAsk.AskAbout(FIRST_AYAH, SubjectId("none"))).refusal(),
        )
        val takeBack = PlaceAsk.TakeBackQuestion(FIRST_AYAH, SUBJECT)
        assertEquals(
            mapOf(FIRST_AYAH to mapOf(SUBJECT to 1)),
            asked.go(listener, takeBack, after = 5.seconds).questionCounts(),
        )
        assertEquals(Refusal.TooLate, asked.ask(listener, takeBack, after = 6.seconds).refusal())
        // Counts never go below zero: a second taking back finds nothing.
        assertEquals(Refusal.NothingThere, asked.go(listener, takeBack).ask(listener, takeBack).refusal())
    }

    @Test
    fun `a moderator nudges once in ten seconds and only the reciter is told`() {
        val senior = Kind.SeniorModerator.asker
        val outcome = Worlds.reciting.ask(moderator, PlaceAsk.Nudge(FIRST_AYAH, word = 3))
        assertEquals(listOf(Tell(Audience.TheReciter, Notice.Nudged(FIRST_AYAH, 3, moderator.id))), outcome.tell)
        val live = outcome.done()
        assertEquals(Refusal.TooSoon, live.ask(moderator, PlaceAsk.Nudge(FIRST_AYAH), after = 9.seconds).refusal())
        assertNull(live.ask(moderator, PlaceAsk.Nudge(FIRST_AYAH), after = 10.seconds).refusal())
        // Each moderator has their own ten seconds.
        assertNull(live.ask(senior, PlaceAsk.Nudge(FIRST_AYAH)).refusal())
        // Taking it back tells the reciter, and does not allow another sooner.
        val back = live.ask(moderator, PlaceAsk.TakeBackNudge, after = 2.seconds)
        assertEquals(listOf(Tell(Audience.TheReciter, Notice.NudgeTakenBack(moderator.id))), back.tell)
        assertEquals(
            Refusal.TooSoon,
            back.done().ask(moderator, PlaceAsk.Nudge(FIRST_AYAH), after = 1.seconds).refusal(),
        )
        assertEquals(Refusal.TooLate, live.ask(moderator, PlaceAsk.TakeBackNudge, after = 6.seconds).refusal())
    }

    // The place.

    @Test
    fun `listeners are shown no ayah until the reciter or a moderator has set one`() {
        val live = begun().with(moderator, listener)
        assertNull(live.shownToListeners)
        assertNull(live.go(reciter, StateAsk.StartBreak).shownToListeners)
        assertEquals(Refusal.NotAModerator, live.ask(listener, PlaceAsk.MovePlace(FIRST_AYAH)).refusal())
        val outcome = live.ask(moderator, PlaceAsk.MovePlace(FIRST_AYAH))
        assertEquals(listOf(everyone(Notice.PlaceIs(FIRST_AYAH))), outcome.tell)
        assertEquals(FIRST_AYAH, outcome.done().shownToListeners)
        assertEquals(SetPlace(FIRST_AYAH, moderator.id, live.asOf), outcome.done().place)
    }

    @Test
    fun `the fixed ayah of a break is the one the reciter chose or the last one recited`() {
        val live = begun().go(reciter, PlaceAsk.MovePlace(FIRST_AYAH))
        assertEquals(FIRST_AYAH, live.go(reciter, StateAsk.StartBreak).shownToListeners)
        // «اعرضها» while reciting tells nobody yet, and is the fixed ayah of the break.
        val chosen = live.ask(reciter, PlaceAsk.ShowAyah(OTHER_AYAH))
        assertTrue(chosen.tell.isEmpty())
        assertEquals(FIRST_AYAH, chosen.done().shownToListeners)
        val onBreak = chosen.done().go(reciter, StateAsk.StartBreak)
        assertEquals(OTHER_AYAH, onBreak.shownToListeners)
        // In the break another ayah is shown at once; back in the recitation the place is where it was left.
        val third = Ayah(2, 160)
        val shown = onBreak.go(reciter, PlaceAsk.ShowAyah(third))
        assertEquals(third, shown.shownToListeners)
        assertEquals(setOf(OTHER_AYAH, third), shown.everShown)
        val resumed = shown.go(reciter, StateAsk.Resume)
        assertEquals(FIRST_AYAH, resumed.shownToListeners)
        // A choice does not outlive its break: the next break shows the last ayah recited.
        assertEquals(FIRST_AYAH, resumed.go(reciter, StateAsk.StartBreak).shownToListeners)
    }

    @Test
    fun `an ayah that was heard moves the place and neither the live's number nor anybody else`() {
        val live = begun().with(moderator).go(moderator, PlaceAsk.MovePlace(FIRST_AYAH))
        val heard = live.decide(Event.PlaceHeard(live.placeCount, OTHER_AYAH, live.asOf + 3.seconds))
        assertTrue(heard.tell.isEmpty())
        assertEquals(OTHER_AYAH, heard.done().shownToListeners)
        assertEquals(live.revision, heard.done().revision)
        assertEquals(SetPlace(OTHER_AYAH, by = null, at = live.asOf + 3.seconds), heard.done().place)
        // The break rests on it, as on any last ayah.
        assertEquals(OTHER_AYAH, heard.done().go(reciter, StateAsk.StartBreak).shownToListeners)
    }

    @Test
    fun `an ayah heard before a person's word does not undo it however late it arrives`() {
        val live = begun().with(moderator).go(reciter, PlaceAsk.MovePlace(FIRST_AYAH))
        val before = live.placeCount
        val corrected = live.go(moderator, PlaceAsk.MovePlace(OTHER_AYAH))
        val late = corrected.decide(Event.PlaceHeard(before, Ayah(2, 160), corrected.asOf + 1.seconds))
        assertEquals(Refusal.TooLate, late.refusal())
        assertEquals(OTHER_AYAH, late.state.shownToListeners)
    }

    @Test
    fun `the same ayah put again counts and the same request twice does not`() {
        val live = begun().go(reciter, PlaceAsk.MovePlace(FIRST_AYAH))
        assertEquals(Refusal.AlreadySo, live.ask(reciter, PlaceAsk.MovePlace(FIRST_AYAH)).refusal())
        val again = live.go(reciter, PlaceAsk.MovePlace(FIRST_AYAH), after = 1.seconds)
        assertEquals(live.placeCount + 1, again.placeCount)
        assertEquals(live.revision + 1, again.revision)
    }

    @Test
    fun `a last ayah heard late is the break's unless he chose another`() {
        val live = begun().go(reciter, PlaceAsk.MovePlace(FIRST_AYAH))
        val onBreak = live.go(reciter, StateAsk.StartBreak)
        val late = onBreak.decide(Event.PlaceHeard(live.placeCount, OTHER_AYAH, onBreak.asOf + 1.seconds))
        assertEquals(listOf(everyone(Notice.ShownIs(OTHER_AYAH))), late.tell)
        assertEquals(OTHER_AYAH, late.done().shownToListeners)
        assertEquals(onBreak.revision + 1, late.done().revision)
        assertEquals(OTHER_AYAH, late.done().go(reciter, StateAsk.Resume).shownToListeners)

        val chosen = live.go(reciter, PlaceAsk.ShowAyah(Ayah(2, 160))).go(reciter, StateAsk.StartBreak)
        val refused = chosen.decide(Event.PlaceHeard(live.placeCount, OTHER_AYAH, chosen.asOf + 1.seconds))
        assertEquals(Refusal.PlaceHeldInBreak, refused.refusal())
        assertEquals(Ayah(2, 160), refused.state.shownToListeners)
    }

    @Test
    fun `nothing is heard in a live that has not begun or has ended`() {
        for ((live, why) in listOf(opened() to Refusal.NotBegun, Worlds.ended to Refusal.LiveEnded)) {
            assertEquals(why, live.decide(Event.PlaceHeard(live.placeCount, OTHER_AYAH, live.asOf)).refusal())
        }
    }

    // The end.

    @Test
    fun `when a live ends its chat text and its reports are gone`() {
        val ended = Worlds.ended
        assertEquals(Chat(), ended.chat)
        assertTrue(ended.people.isEmpty() && ended.stage.isEmpty() && ended.hands.isEmpty())
        assertEquals(EndReason.ByTheReciter, ended.endReason)
    }

    @Test
    fun `the kept chat has no sound and no stage and is gone at two hours`() {
        val kept = Worlds.afterChat
        assertTrue(kept.chat.open && kept.stage.isEmpty() && kept.hands.isEmpty())
        assertEquals(2, kept.chat.messages.size)
        assertEquals(2, kept.wait(2.hours - 1.seconds).chat.messages.size)
        val over = kept.decide(Event.TimePassed(kept.asOf + 2.hours))
        assertEquals(Phase.Ended, over.state.phase)
        assertEquals(Chat(), over.state.chat)
        assertEquals(Chat(), kept.go(moderator, ChatAsk.CloseChat).chat)
    }

    @Test
    fun `the kept chat closes when nobody who holds its switch is in it`() {
        val holders = Kind.entries.filter { it.role.moderates && it != Kind.RecitingOwner || it == Kind.Reciter }
            .map { it.asker }
        val last = holders.dropLast(1).fold(Worlds.afterChat) { live, who -> live.go(who, PresenceAsk.Leave) }
        assertEquals(Phase.AfterChat, last.phase)
        assertEquals(Phase.Ended, last.go(holders.last(), PresenceAsk.Leave).phase)
        // A reciter who ends alone has nobody to keep it with.
        assertEquals(Phase.AfterChat, begun().go(reciter, StateAsk.End(keepChat = true)).phase)
        assertEquals(
            Phase.Ended,
            begun().go(reciter, StateAsk.End(keepChat = true)).go(reciter, PresenceAsk.Leave).phase,
        )
    }

    // Before it begins, and a live that repeats.

    @Test
    fun `a scheduled live is about to begin ten minutes before its hour and those who asked are reminded`() {
        val live = opened(at = START + 1.hours)
        assertEquals(Phase.Scheduled, live.wait(50.minutes - 1.seconds).phase)
        val outcome = live.decide(Event.TimePassed(START + 50.minutes))
        assertEquals(Phase.AboutToBegin, outcome.state.phase)
        assertTrue(Tell(Audience.Reminded, Notice.AboutToBegin) in outcome.tell)
        // Those who asked are told again when it really begins, early or late.
        for (wait in listOf(0.minutes, 55.minutes, 90.minutes)) {
            val begun = live.wait(wait).ask(reciter, StateAsk.Begin)
            assertTrue(Tell(Audience.Reminded, Notice.Began) in begun.tell, "$wait")
            assertEquals(Phase.Reciting, begun.done().phase)
        }
    }

    @Test
    fun `a live that nobody began ends an hour after its hour`() {
        val live = opened(at = START + 1.hours)
        assertEquals(Phase.AboutToBegin, live.wait(2.hours - 1.seconds).phase)
        val over = live.wait(2.hours)
        assertEquals(Phase.Ended, over.phase)
        assertEquals(EndReason.NotBegun, over.endReason)
        assertEquals(Refusal.LiveEnded, over.ask(reciter, StateAsk.Begin).refusal())
        assertEquals(Phase.Ended, opened().wait(1.hours).phase)
    }

    @Test
    fun `a reciter who lost the role cannot begin`() {
        val live = opened()
        val lost = live.decide(Event.RoleChanged(reciter.id, Role.Member, START)).state
        assertEquals(Refusal.NotAReciter, lost.ask(reciter.copy(role = Role.Member), StateAsk.Begin).refusal())
        assertEquals(Refusal.NotAReciter, live.ask(reciter.copy(role = Role.Member), StateAsk.Begin).refusal())
        val again = lost.decide(Event.RoleChanged(reciter.id, Role.Reciter, START)).state
        assertNull(again.ask(reciter, StateAsk.Begin).refusal())
    }

    @Test
    fun `a live that repeats tells the service its next time when it ends`() {
        val daily = PLAN.copy(repeat = Repeat.Daily)
        val live = opened(plan = daily).go(reciter, StateAsk.Begin)
        val next = Notice.NextTimeIs(NextTime(daily.day + 1, daily.minute, Portion.Hizb(4)))
        assertTrue(Tell(Audience.TheService, next) in live.ask(reciter, StateAsk.End()).tell)
        // With the chat kept it is told at the end, once, not again when the chat closes.
        val kept = live.ask(reciter, StateAsk.End(keepChat = true))
        assertTrue(Tell(Audience.TheService, next) in kept.tell)
        assertTrue(
            kept.done().decide(Event.TimePassed(kept.state.asOf + 2.hours)).tell.none { it.to == Audience.TheService },
        )
        // One that was never begun keeps its portion for the next day.
        val missed = opened(plan = daily).decide(Event.TimePassed(START + 1.hours))
        val same = Notice.NextTimeIs(NextTime(daily.day + 1, daily.minute, Portion.Hizb(3)))
        assertTrue(Tell(Audience.TheService, same) in missed.tell)
        assertTrue(Worlds.onBreak.ask(reciter, StateAsk.End()).tell.none { it.to == Audience.TheService })
    }
}
