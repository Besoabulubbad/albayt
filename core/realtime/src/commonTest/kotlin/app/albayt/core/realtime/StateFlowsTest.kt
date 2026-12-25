package app.albayt.core.realtime

import app.albayt.core.live.Ask
import app.albayt.core.live.Ayah
import app.albayt.core.live.ChatAsk
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveView
import app.albayt.core.live.MessageId
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.Reported
import app.albayt.core.live.Role
import app.albayt.core.live.StageAsk
import app.albayt.core.live.StateAsk
import app.albayt.core.live.SubjectId
import app.albayt.core.live.Way
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.Duration.Companion.seconds

/**
 * No state flow of the seam ever gives a state the rules do not allow. Phones of every kind of person ask whatever
 * comes to them, a few hundred times and from a seed, while the scripted live is walked from its announcement to
 * its end; every value every phone's flows give is kept and held to what the documents say can be.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StateFlowsTest {

    private class Watched(val phone: StandInPhone) {
        val links = ArrayList<LiveLink>()
        val sessions = ArrayList<SessionState>()
        val schedules = ArrayList<ScheduleState>()
        val accounts = ArrayList<OwnAccountState>()
    }

    private fun TestScope.watch(phone: StandInPhone): Watched = Watched(phone).also { watched ->
        val unconfined = UnconfinedTestDispatcher(testScheduler)
        backgroundScope.launch(unconfined) { phone.lives.state.collect { watched.links += it } }
        backgroundScope.launch(unconfined) { phone.session.state.collect { watched.sessions += it } }
        backgroundScope.launch(unconfined) { phone.schedule.state.collect { watched.schedules += it } }
        backgroundScope.launch(unconfined) { phone.account.state.collect { watched.accounts += it } }
    }

    /** Every phase a live may go to from each, in one step or by the time one step lets pass. */
    private val mayFollow = mapOf(
        Phase.Scheduled to setOf(Phase.AboutToBegin, Phase.Reciting, Phase.Ended),
        Phase.AboutToBegin to setOf(Phase.Reciting, Phase.Ended),
        Phase.Reciting to setOf(Phase.Break, Phase.ReciterAway, Phase.AfterChat, Phase.Ended),
        Phase.Break to setOf(Phase.Reciting, Phase.ReciterAway, Phase.AfterChat, Phase.Ended),
        Phase.ReciterAway to setOf(Phase.Break, Phase.Ended),
        Phase.AfterChat to setOf(Phase.Ended),
        Phase.Ended to emptySet(),
    )

    private val people = Cast.everyone.map { it.id } + PersonId("nobody")
    private val ayat = listOf(Ayah(2, 142), Ayah(2, 143), Ayah(2, 144))

    /** Something a person might ask of a live: every request of the rules but the end, which is the script's. */
    private fun Random.anAsk(n: Int): Ask {
        val someone = people.random(this)
        val ayah = ayat.random(this)
        return listOf(
            PresenceAsk.Enter(Way.Inside),
            PresenceAsk.Enter(Way.Card),
            PresenceAsk.Leave,
            StateAsk.Begin,
            StateAsk.StartBreak,
            StateAsk.Resume,
            StageAsk.RaiseHand,
            StageAsk.TakeBackHand,
            StageAsk.Accept(someone),
            StageAsk.Decline(someone),
            StageAsk.ComeDown,
            StageAsk.OpenMic,
            StageAsk.CloseMic,
            StageAsk.Mute(someone),
            StageAsk.TakeDown(someone),
            StageAsk.Remove(someone),
            ChatAsk.OpenChat,
            ChatAsk.CloseChat,
            ChatAsk.Write(MessageId("m$n"), "سلام $n"),
            ChatAsk.DeleteMessage(MessageId("m${nextInt(n + 1)}")),
            ChatAsk.StopWriting(someone),
            ChatAsk.Report(Reported.AMessage(MessageId("m${nextInt(n + 1)}"))),
            ChatAsk.Report(Reported.APerson(someone)),
            ChatAsk.TakeBackReport(Reported.APerson(someone)),
            ChatAsk.Keep(Reported.AMessage(MessageId("m${nextInt(n + 1)}"))),
            ChatAsk.Block(someone),
            PlaceAsk.MovePlace(ayah),
            PlaceAsk.ShowAyah(ayah),
            PlaceAsk.AskAbout(ayah, SubjectId("word")),
            PlaceAsk.TakeBackQuestion(ayah, SubjectId("word")),
            PlaceAsk.Nudge(ayah),
            PlaceAsk.TakeBackNudge,
        ).random(this)
    }

    private suspend fun TestScope.walk(seed: Int): List<Watched> {
        val house = StandInHouse(seed = seed)
        val random = Random(seed)
        val cast = listOf(
            Cast.reciter,
            Cast.owner,
            Cast.seniorModerator,
            Cast.otherModerator,
            Cast.otherReciter,
            Cast.sara,
            Cast.nour,
            Cast.omar,
        )
        val watched = cast.map { member -> watch(house.phone(member.id.value)).also { it.phone.signInAs(member) } } +
            watch(house.phone("visitor")) + watch(house.phone("second-visitor"))
        var asked = 0
        while (true) {
            repeat(ASKS_BETWEEN_STEPS) {
                asked += 1
                val phone = watched.random(random).phone
                phone.lives.ask(house.scriptedLive, random.anAsk(asked))
                if (random.nextInt(TIME_PASSES_ONE_IN) == 0) house.pass(random.nextInt(1, LONGEST_WAIT).seconds)
            }
            house.script.step() ?: break
        }
        assertEquals(house.script.names.size * ASKS_BETWEEN_STEPS + ASKS_BETWEEN_STEPS, asked)
        return watched
    }

    @Test
    fun `every state a live is shown in is one the rules allow`() = runTest {
        var views = 0
        val phases = HashSet<Phase>()
        for (seed in 1..SEEDS) {
            for (watched in walk(seed)) {
                var last: LiveView? = null
                for (link in watched.links) {
                    val view = when (link) {
                        is LiveLink.In -> link.seen.view
                        is LiveLink.Returning -> link.seen.view
                        LiveLink.Out, is LiveLink.Joining, is LiveLink.Lost -> null
                    }
                    if (view == null) {
                        last = null
                        continue
                    }
                    views += 1
                    phases += view.phase
                    val where = "seed $seed, ${watched.phone.device.value}, revision ${view.revision}, ${view.phase}"
                    allowed(view, where)
                    val before = last
                    if (before != null && before.id == view.id) {
                        assertTrue(view.revision >= before.revision, "$where: a live never goes back")
                        assertTrue(view.asOf >= before.asOf, "$where: time never goes back")
                        if (before.phase != view.phase) {
                            assertTrue(view.phase in mayFollow.getValue(before.phase), "$where: after ${before.phase}")
                        }
                    }
                    last = view
                    faces(link, where)
                }
            }
        }
        assertTrue(views > MANY_VIEWS, "only $views views were looked at")
        // A phone is in a live only once it began, so these are all the phases a view can have.
        assertEquals(setOf(Phase.Reciting, Phase.Break, Phase.ReciterAway, Phase.AfterChat, Phase.Ended), phases)
    }

    /** What the documents say of a live at any moment, held on one view of it. */
    private fun allowed(view: LiveView, where: String) {
        stageAllowed(view, where)
        // "Listeners never see a guessed verse": a place is shown only while the live runs.
        if (!view.phase.running) assertEquals(null, view.place, "$where: a place with no live running")
        // "Chat text is deleted when a live ends."
        if (view.phase == Phase.Ended) assertTrue(view.messages.isEmpty(), "$where: chat text after the end")
        if (view.phase == Phase.Scheduled || view.phase == Phase.AboutToBegin) {
            assertTrue(view.messages.isEmpty() && view.listeners == 0, "$where: people before it began")
        }
        assertTrue(view.listeners >= 0, where)
        selfAllowed(view, where)
    }

    private fun stageAllowed(view: LiveView, where: String) {
        val open = view.stage.filter { it.micOpen }.map { it.person }
        assertTrue(view.stage.size <= view.numbers.stageSeats, "$where: more than nine on the stage")
        assertEquals(view.stage.size, view.stage.map { it.person }.toSet().size, "$where: a person holds one seat")
        when (view.phase) {
            // "During the recitation only the reciter is heard."
            Phase.Reciting -> assertTrue(open.all { it == view.reciter }, "$where: $open are heard while reciting")
            // "He is not heard" while the live waits for him.
            Phase.ReciterAway -> assertTrue(view.reciter !in open, "$where: a reciter who is away is heard")
            Phase.Scheduled, Phase.AboutToBegin, Phase.AfterChat, Phase.Ended ->
                assertTrue(view.stage.isEmpty(), "$where: a stage with no live running")
            Phase.Break -> Unit
        }
    }

    /** How a view says its own person is in the live. */
    private fun selfAllowed(view: LiveView, where: String) {
        val me = view.me
        val inside = me.way == Way.Inside
        if (!inside) assertTrue(view.messages.isEmpty(), "$where: a chat for a phone that is not inside")
        assertEquals(view.running != null, inside && !me.returning && (me.moderates || me.isReciter), where)
        if (me.removed) assertEquals(null, me.way, "$where: a removed person is in the live")
        if (me.role == Role.Visitor) {
            assertTrue(me.seat == null && !me.handUp && me.asked.isEmpty(), "$where: a visitor on the stage or asking")
        }
        if (me.moderates) assertTrue(me.role.moderates, "$where: tools without the role")
        // A seat is on a phone that is inside; the reciter's alone is his while the live runs, wherever he is.
        if (me.seatIsHere && !me.isReciter) assertTrue(inside, "$where: a seat on a phone outside")
        if (me.chosen != null) assertTrue(me.isReciter, "$where: the chosen ayah is the reciter's alone")
    }

    /** Everyone a view names has a face, or is a visitor, who has none. */
    private fun faces(link: LiveLink, where: String) {
        val seen = (link as? LiveLink.In)?.seen ?: return
        val named = seen.view.stage.map { it.person } + seen.view.messages.map { it.by } + seen.view.reciter
        assertTrue(named.all { it in seen.faces }, "$where: someone the view names has no face")
        assertTrue(seen.faces.values.all { it.name != null }, where)
    }

    @Test
    fun `every other flow stays within what can be`() = runTest {
        for (watched in walk(seed = 1)) {
            val phone = watched.phone.device.value
            // Signed in from the start of the walk, and nothing in it signs anyone out.
            val signedOut = watched.sessions.dropWhile { it !is SessionState.SignedIn }
                .filterNot { it is SessionState.SignedIn }
            assertTrue(signedOut.isEmpty(), "$phone was signed out by a live: $signedOut")
            for (state in watched.accounts) {
                val account = state.account ?: continue
                assertTrue(account.number.wellFormed, phone)
                assertTrue(state.blocked.none { it.id == account.id }, "$phone blocked themselves")
            }
            var asOf = Long.MIN_VALUE
            for (state in watched.schedules) {
                val known = state as? ScheduleState.Known ?: fail("$phone: the schedule was $state, and nothing failed")
                assertTrue(known.asOf.ms >= asOf, "$phone: the schedule went back in time")
                asOf = known.asOf.ms
                assertTrue(known.lives.none { it.phase == Phase.Ended }, "$phone: a card for a live that is over")
                val onAir = known.lives.map { it.phase.running }
                assertEquals(onAir.sortedDescending(), onAir, "$phone: the lives on air come first")
                assertEquals(known.lives.size, known.lives.map(LiveCard::id).toSet().size, phone)
                assertTrue(known.lives.all { it.listeners >= 0 }, phone)
                assertTrue(
                    known.lives.filter { !it.phase.running && it.phase != Phase.AfterChat }.all { it.listeners == 0 },
                    phone,
                )
            }
        }
    }

    @Test
    fun `the same seed walks the same walk`() = runTest {
        fun digest(walked: List<Watched>): List<Pair<String, List<Pair<LiveId?, Long?>>>> = walked.map { watched ->
            watched.phone.device.value to watched.links.map { link ->
                val view = (link as? LiveLink.In)?.seen?.view
                view?.id to view?.revision
            }
        }
        assertEquals(digest(walk(seed = 7)), digest(walk(seed = 7)))
    }

    private companion object {
        const val SEEDS = 6
        const val ASKS_BETWEEN_STEPS = 40
        const val TIME_PASSES_ONE_IN = 8
        const val LONGEST_WAIT = 20
        const val MANY_VIEWS = 3_000
    }
}
