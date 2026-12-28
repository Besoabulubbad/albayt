package app.albayt.core.live

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * The promises of docs/testing/live.md as properties: they hold after every event of every sequence a small live can
 * produce (a reciter, two moderators, a few members, a visitor), walked in full to a depth, and of long generated
 * sequences with time, drops and changes of role in them. Each is held twice: over a live a «قارئ» recites in, and
 * over one an owner set and recites in (the owner, 26 December 2026).
 */
class LivePromisesTest {

    private val casts = listOf(Cast(Kind.Reciter.asker), Cast(Kind.RecitingOwner.asker))

    /** What the test itself has seen happen, to hold the state against. */
    private class Seen {
        /** Accepted onto the stage by someone else who runs the live. */
        val accepted = mutableSetOf<PersonId>()

        /** Ayahs set by the reciter or a moderator, or heard and standing on the last of theirs. */
        val set = mutableSetOf<Ayah>()
        val removed = mutableSetOf<PersonId>()
        val roles = mutableMapOf<PersonId, Role>()
    }

    private fun Seen.roleOf(who: Asker): Role = roles[who.id] ?: who.role

    private inline fun hold(holds: Boolean, what: () -> String) {
        if (!holds) fail(what())
    }

    /** A small live and its people, with [reciter] reciting in it. */
    private inner class Cast(val reciter: Asker) {
        val moderators = listOf(
            "moderator-1",
            "moderator-2",
        ).map { Asker(PersonId(it), Role.Moderator, DeviceId("$it-phone")) }
        val members = listOf(
            "member-1",
            "member-2",
            "member-3",
        ).map { Asker(PersonId(it), Role.Member, DeviceId("$it-phone")) }
        val visitor = Asker(PersonId("visitor"), Role.Visitor, DeviceId("visitor-phone"))
        val people = listOf(reciter) + moderators + members + visitor
        val ayahs = listOf(FIRST_AYAH, OTHER_AYAH)
        val heard = listOf(Ayah(2, 153), Ayah(2, 154), OTHER_AYAH)

        /**
         * Every request a person of the small live can make of it: about the reciter, a moderator and a member, and
         * about a member's message and a moderator's.
         */
        fun asksOf(who: Asker): List<Ask> {
            val named = listOf(reciter, moderators[0], members[0]).map { it.id }
            val messages = listOf(members[0], moderators[0]).map { MessageId("by-${it.id.value}") }
            val reported = listOf(Reported.APerson(members[0].id), Reported.AMessage(messages[0]))
            return listOf<Ask>(
                StateAsk.Begin, StateAsk.StartBreak, StateAsk.Resume, StateAsk.End(), StateAsk.End(keepChat = true),
                PresenceAsk.Enter(Way.Inside), PresenceAsk.Enter(Way.Card), PresenceAsk.Leave,
                StageAsk.RaiseHand, StageAsk.TakeBackHand, StageAsk.ComeDown, StageAsk.OpenMic, StageAsk.CloseMic,
                ChatAsk.OpenChat, ChatAsk.CloseChat, ChatAsk.Write(MessageId("by-${who.id.value}"), "كلمة"),
                PlaceAsk.TakeBackNudge,
            ) + named.flatMap {
                listOf(
                    StageAsk.Accept(it), StageAsk.Decline(it), StageAsk.Mute(it), StageAsk.TakeDown(it),
                    StageAsk.Remove(it), ChatAsk.StopWriting(it), ChatAsk.Block(it),
                )
            } + messages.map { ChatAsk.DeleteMessage(it) } +
                reported.flatMap { listOf(ChatAsk.Report(it), ChatAsk.TakeBackReport(it), ChatAsk.Keep(it)) } +
                ayahs.flatMap {
                    listOf(
                        PlaceAsk.MovePlace(it), PlaceAsk.ShowAyah(it), PlaceAsk.AskAbout(it, SUBJECT),
                        PlaceAsk.TakeBackQuestion(it, SUBJECT), PlaceAsk.Nudge(it),
                    )
                }
        }

        val allAsks: List<Pair<Asker, Ask>> = people.flatMap { who -> asksOf(who).map { who to it } }

        /** One event, with every promise checked on what it leaves. Returns the next state. */
        fun step(live: LiveState, event: Event, seen: Seen): LiveState {
            val outcome = live.decide(event)
            val next = outcome.state
            if (event is Event.Asked) checkTheRequest(live, event, outcome, seen)
            if (event is Event.PlaceHeard) checkTheHeard(live, event, outcome, seen)
            if (event is Event.RoleChanged) seen.roles[event.person] = event.role

            // During the recitation only the reciter is heard.
            val open = next.stage.filter { it.micOpen }.map { it.person }
            hold(
                next.phase != Phase.Reciting || open.all { next.isReciter(it) },
            ) { "an open microphone in the recitation after $event" }
            hold(next.phase.running || open.isEmpty()) { "an open microphone outside a live after $event" }
            // The stage: never more than nine, one seat a person, and nobody on it who was not accepted by another.
            hold(next.stage.size <= next.numbers.stageSeats) { "more than nine after $event" }
            hold(
                next.stage.size == next.stage.map { it.person }.toSet().size,
            ) { "two seats for one person after $event" }
            hold(
                next.stage.all { it.person == next.reciter || it.person in seen.accepted },
            ) { "a seat nobody gave after $event" }
            // A role is granted, never claimed: the reciter is who he was, and roles are what the service said.
            hold(live.reciter == next.reciter) { "the reciter changed after $event" }
            hold(
                next.people.all { (id, person) -> seen.roleOf(people.first { it.id == id }) == person.role },
            ) { "a role nobody gave after $event" }
            // When a live has ended, its chat text and its reports are gone.
            hold(next.phase != Phase.Ended || next.chat == Chat()) { "chat text after the end after $event" }
            // Listeners are shown only a place that the reciter or a moderator set, or that was heard since.
            hold(
                next.shownToListeners.let { it == null || it in seen.set },
            ) { "listeners were shown a place nobody set after $event" }
            // A hidden message is shown to nobody, and a removed person is not in the live.
            val hidden = next.chat.messages.filter { it.reports.size >= next.numbers.reportsThatHide }.map { it.id }
            hold(
                hidden.isEmpty() || people.all { who -> next.chatFor(who.id).none { it.id in hidden } },
            ) { "a hidden message was shown after $event" }
            hold(
                next.removed.none { it in next.people || next.seatOf(it) != null },
            ) { "a removed person is in the live after $event" }
            // Questions: one for each person, ayah and subject, so no count is ever below one or counted twice.
            hold(
                next.questions.size == next.questions.map { Triple(it.by, it.ayah, it.subject) }.toSet().size,
            ) { "a question counted twice after $event" }
            // The state never goes back.
            hold(next.asOf >= live.asOf && next.revision >= live.revision) { "the state went back after $event" }
            // An event that arrives twice leaves the state as the first left it.
            hold(next == next.decide(event).state) { "the same event twice changed the live after $event" }
            checkWhoIsTold(event, outcome)
            return next
        }

        fun checkTheRequest(live: LiveState, event: Event.Asked, outcome: Outcome, seen: Seen) {
            val granted = outcome is Outcome.Done
            val runs = live.isReciter(event.by.id) || event.by.role.moderates
            val ask = event.ask
            // A removed person's later requests are all refused.
            hold(!granted || event.by.id !in seen.removed) { "a removed person was answered after $event" }
            // A refused request changes nothing: the state is what the passing of time alone would leave.
            hold(
                granted || live.decide(Event.TimePassed(event.at)).state == outcome.state,
            ) { "a refused request changed the live after $event" }
            if (!granted) return
            if (ask is StageAsk.Accept) {
                hold(runs && ask.person != event.by.id) { "accepted by one who may not after $event" }
                seen.accepted += ask.person
            }
            if (ask is StageAsk.Remove) seen.removed += ask.person
            if (ask is PlaceAsk.MovePlace || ask is PlaceAsk.ShowAyah) {
                hold(runs) { "a place was set by one who may not after $event" }
                seen.set += if (ask is PlaceAsk.MovePlace) ask.ayah else (ask as PlaceAsk.ShowAyah).ayah
            }
            // Only the reciter changes between the recitation and a break he is in.
            val reciterActs = setOf(Phase.Reciting to Phase.Break, Phase.Break to Phase.Reciting)
            hold(
                (live.phase to outcome.state.phase) !in reciterActs || live.isReciter(event.by.id),
            ) { "the state was changed by another after $event" }
        }

        /** What was heard never undoes a person's word, and never makes the live's number grow while he recites. */
        fun checkTheHeard(live: LiveState, event: Event.PlaceHeard, outcome: Outcome, seen: Seen) {
            val alone = live.decide(Event.TimePassed(event.at)).state
            val next = outcome.state
            hold(next.placeCount == live.placeCount) { "the count moved after $event" }
            if (outcome is Outcome.Refused) return hold(alone == next) { "a refused place changed the live, $event" }
            hold(event.count == live.placeCount) { "a place from before a person's word was taken, $event" }
            hold(alone.phase != Phase.Reciting || alone.revision == next.revision) { "the number grew after $event" }
            seen.set += event.ayah
        }

        /**
         * A question shows no name; a nudge reaches the reciter only, with whose it is; nobody is shown who reported or
         * who blocked.
         */
        fun checkWhoIsTold(event: Event, outcome: Outcome) {
            for (tell in outcome.tell) {
                when (tell.what) {
                    is Notice.Nudged, is Notice.NudgeTakenBack -> {
                        assertEquals(Audience.TheReciter, tell.to)
                        assertEquals((event as Event.Asked).by.id, tell.what.names, "whose it is, and nobody else's")
                    }
                    is Notice.QuestionsAre, Notice.ReportsChanged, is Notice.HandRaised, is Notice.HandGone ->
                        assertEquals(Audience.ThoseWhoRun, tell.to)
                    Notice.ReportReceived -> assertEquals(Audience.OnlyTo((event as Event.Asked).by.id), tell.to)
                    is Notice.Blocked ->
                        assertTrue(
                            tell.to == Audience.TheService || tell.to == Audience.OnlyTo((event as Event.Asked).by.id),
                        )
                    else -> Unit
                }
                if (tell.what !is Notice.Nudged && tell.what !is Notice.NudgeTakenBack) assertNull(tell.what.names)
            }
        }

        /**
         * A live with everyone in it, in a break with the chat on, a member and a moderator speaking and a third hand
         * raised, where every kind of request can follow. Its stage is three seats, so that it is full.
         */
        fun small(seen: Seen): LiveState {
            var live = opened(numbers = LiveNumbers(stageSeats = SEATS), by = reciter)
            val speakers = listOf(members[0], moderators[1])
            val start = listOf(reciter to StateAsk.Begin) +
                (moderators + members + visitor).map { it to PresenceAsk.Enter() } +
                listOf(reciter to StateAsk.StartBreak, reciter to ChatAsk.OpenChat) +
                (speakers + members[1]).map { it to StageAsk.RaiseHand } +
                speakers.map { moderators[0] to StageAsk.Accept(it.id) } +
                (speakers + reciter).map { it to StageAsk.OpenMic }
            for ((who, ask) in start) live = step(live, Event.Asked(who, ask, live.asOf), seen)
            assertEquals(SEATS, live.stage.count { it.micOpen })
            return live
        }

        /** Every phase a small live can be asked in, each reached through the rules. */
        fun starts(seen: Seen): List<LiveState> {
            val onBreak = small(seen)
            val dropped = step(onBreak, Event.Dropped(reciter.id, reciter.device, onBreak.asOf), seen)
            return listOf(
                opened(),
                opened(at = START + 1.hours),
                onBreak,
                step(onBreak, Event.Asked(reciter, StateAsk.Resume, onBreak.asOf), seen),
                step(dropped, Event.TimePassed(onBreak.asOf + 10.seconds), seen),
                step(onBreak, Event.Asked(reciter, StateAsk.End(keepChat = true), onBreak.asOf), seen),
            )
        }

        /** Every request after [start], and after each one that changed it every request again. */
        fun walkTwo(start: LiveState, seen: Seen): Int {
            var walked = 0
            for ((who, ask) in allAsks) {
                val first = Seen().also { it.accepted += seen.accepted }
                val one = step(start, Event.Asked(who, ask, start.asOf), first)
                walked++
                if (one == start) continue
                for ((next, then) in allAsks) {
                    val second = Seen().also {
                        it.accepted += first.accepted
                        it.set += first.set
                        it.removed += first.removed
                    }
                    step(one, Event.Asked(next, then, one.asOf), second)
                    walked++
                }
            }
            return walked
        }

        val jumps = listOf(1.seconds, 4.seconds, 11.seconds, 31.seconds, 11.minutes, 2.hours)

        fun Random.event(live: LiveState, seen: Seen): Event {
            val at = live.asOf + if (nextInt(JUMP_ONE_IN) == 0) jumps.random(this) else Duration.ZERO
            val who = people.random(this)
            val asked = who.copy(role = seen.roleOf(who))
            return when (nextInt(KINDS_OF_EVENT)) {
                0 -> Event.TimePassed(at)
                1 -> Event.Dropped(who.id, who.device, at)
                2 -> {
                    // The service gives and takes roles; the reciter's own is taken rarely, or no live would last.
                    val target = if (nextInt(RECITER_ONE_IN) == 0) reciter else (moderators + members).random(this)
                    Event.RoleChanged(target.id, listOf(Role.Member, Role.Moderator, target.role).random(this), at)
                }
                // An event the service stamped earlier arrives late: time does not go back for it.
                3 -> Event.Asked(asked, asksOf(who).random(this), live.asOf - 3.seconds)
                4 -> Event.PlaceHeard((live.placeCount - nextInt(2)).coerceAtLeast(0), heard.random(this), at)
                else -> Event.Asked(asked, asksOf(who).random(this), at)
            }
        }
    }

    @Test
    fun `the promises hold after every sequence of two requests from every phase of a small live`() {
        for (cast in casts) {
            val seen = Seen()
            val starts = cast.starts(seen)
            assertEquals(
                listOf(
                    Phase.AboutToBegin,
                    Phase.Scheduled,
                    Phase.Break,
                    Phase.Reciting,
                    Phase.ReciterAway,
                    Phase.AfterChat,
                ),
                starts.map { it.phase },
            )
            val walked = starts.sumOf { cast.walkTwo(it, seen) }
            assertTrue(walked > WALKED_AT_LEAST, "only $walked sequences were walked with ${cast.reciter.role}")
        }
    }

    @Test
    fun `the promises hold through long generated sequences with time drops and changes of role`() {
        for (cast in casts) {
            val phases = mutableSetOf<Phase>()
            repeat(SEQUENCES) { seed ->
                val random = Random(seed)
                val seen = Seen()
                var live = cast.small(seen)
                repeat(LENGTH) {
                    live = cast.step(live, with(cast) { random.event(live, seen) }, seen)
                    phases += live.phase
                }
            }
            // The sequences did reach every phase a begun live can be in.
            assertEquals(setOf(Phase.Reciting, Phase.Break, Phase.ReciterAway, Phase.AfterChat, Phase.Ended), phases)
        }
    }

    @Test
    fun `the state at a moment does not depend on how often time was said to pass`() {
        for (cast in casts) {
            repeat(SEQUENCES) { seed ->
                val random = Random(seed)
                val seen = Seen()
                var live = cast.small(seen)
                repeat(LENGTH / 4) {
                    live = cast.step(live, with(cast) { random.event(live, seen) }, seen)
                    val near = live.asOf + listOf(5.seconds, 10.seconds, 30.seconds, 10.minutes).random(random)
                    val far = near + listOf(1.seconds, 45.seconds, 15.minutes, 3.hours).random(random)
                    val once = live.decide(Event.TimePassed(far))
                    val first = live.decide(Event.TimePassed(near))
                    val second = first.state.decide(Event.TimePassed(far))
                    hold(once.state == second.state && once.tell == first.tell + second.tell) {
                        "from ${live.phase} at seed $seed: $near, then $far"
                    }
                }
            }
        }
    }

    @Test
    fun `a drop that arrives after its phone returned changes nothing`() {
        for (cast in casts) {
            val member = cast.members[2]
            val live = cast.small(Seen())
            val lostAt = live.asOf + 1.seconds
            val returned = live.decide(Event.Dropped(member.id, member.device, lostAt)).state
                .decide(Event.Asked(member, PresenceAsk.Enter(), lostAt + 2.seconds)).done()
            // The first drop arrives again, and a drop stamped before the return arrives late.
            assertEquals(returned, returned.decide(Event.Dropped(member.id, member.device, lostAt)).state)
            assertEquals(returned, returned.decide(Event.Dropped(member.id, member.device, lostAt + 1.seconds)).state)
            assertEquals(returned.listeners, returned.decide(Event.TimePassed(lostAt + 1.hours)).state.listeners)
            // A request to open a microphone that was sent in the break and arrives in the recitation is refused.
            val late = Event.Asked(cast.members[0], StageAsk.OpenMic, live.asOf)
            assertEquals(Refusal.OnlyTheReciterIsHeard, live.go(cast.reciter, StateAsk.Resume).decide(late).refusal())
        }
    }

    private companion object {
        const val SEQUENCES = 300
        const val SEATS = 3
        const val JUMP_ONE_IN = 8
        const val RECITER_ONE_IN = 6
        const val KINDS_OF_EVENT = 40
        const val WALKED_AT_LEAST = 80_000
        const val LENGTH = 200
    }
}
