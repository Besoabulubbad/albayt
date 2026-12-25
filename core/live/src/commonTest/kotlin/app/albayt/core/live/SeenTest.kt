package app.albayt.core.live

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * What a phone is sent of a live ([seenBy]), over the live the table is walked on, for every kind of person in
 * every phase; who hears what is told; and who is given the pass into the voice.
 */
class SeenTest {

    private val everyView = Phase.entries.flatMap { phase -> Kind.entries.map { Triple(phase, it, view(phase, it)) } }

    /** Each kind in the live it is asked in: an owner who recites is seen in his own. */
    private fun view(phase: Phase, kind: Kind): LiveView = Worlds.of(phase, kind).seenBy(kind.asker)

    @Test
    fun `nothing a phone is sent names who asked who reported or who set a place`() {
        // The promise is held by the types: none of them has such a field. This holds the types to it, by the
        // words a view is printed with, over every view of the table's live.
        val reporter = Others.reporter.id.value
        for ((phase, kind, view) in everyView) {
            val printed = view.toString()
            assertFalse("reports=[" in printed || "reports={" in printed, "$kind in $phase is sent who reported")
            assertFalse(reporter in printed, "$kind in $phase is sent the one who reported and asked")
        }
        // The live itself does hold them: the cut is what keeps them back.
        val live = Worlds.onBreak
        assertTrue(live.questions.any { it.by == Others.reporter.id })
        assertTrue(live.chat.messages.any { Others.reporter.id in it.reports })
    }

    @Test
    fun `a view shows a place only while reciting or in a break and it is the one that was set`() {
        for ((phase, kind, view) in everyView) {
            val live = Worlds.of(phase, kind)
            assertEquals(live.shownToListeners, view.place, "$kind in $phase")
            if (!phase.running) assertNull(view.place, "$kind in $phase")
        }
        assertEquals(FIRST_AYAH, view(Phase.Break, Kind.Listener).place)
    }

    @Test
    fun `only a phone inside is sent the chat and never a hidden message`() {
        val inside = view(Phase.Break, Kind.Listener)
        assertEquals(listOf(Others.plain, Others.reported), inside.messages.map { it.id })
        assertTrue(view(Phase.Break, Kind.CardListener).messages.isEmpty())
        assertTrue(view(Phase.Break, Kind.Outsider).messages.isEmpty())
        // A visitor inside reads (the map of stage 5, point 10, proposed).
        assertEquals(2, view(Phase.Break, Kind.Visitor).messages.size)
        // Its own report is the reporter's to see; nobody else's view says a message was reported.
        val reporters = Worlds.onBreak.seenBy(Others.reporter)
        assertEquals(listOf(false, true), reporters.messages.map { it.reportedByMe })
        assertTrue(inside.messages.none { it.reportedByMe })
        // Hidden at the third report: gone from every view, and those who run it still have it in their list.
        val hidden = Worlds.onBreak
            .go(Kind.Listener.asker, ChatAsk.Report(Reported.AMessage(Others.reported)))
            .go(Kind.Speaker.asker, ChatAsk.Report(Reported.AMessage(Others.reported)))
        assertEquals(listOf(Others.plain), hidden.seenBy(Kind.Listener.asker).messages.map { it.id })
        val list = assertNotNull(hidden.seenBy(Kind.Moderator.asker).running).reportedMessages
        assertEquals(
            listOf(ReportedMessage(Others.reported, Others.writer.id, "سلام عليكم", list[0].at, 3, true)),
            list,
        )
        // After the live, no view holds a message.
        assertTrue(Kind.entries.all { view(Phase.Ended, it).messages.isEmpty() })
    }

    @Test
    fun `a blocked person's messages are kept from the one who blocked and from nobody else`() {
        val live = Worlds.onBreak
        assertTrue(live.seenBy(Kind.Listener.asker, blocked = setOf(Others.writer.id)).messages.isEmpty())
        assertEquals(2, live.seenBy(Kind.Speaker.asker).messages.size)
        // A person's own messages are theirs to see whatever the list says.
        assertEquals(2, live.seenBy(Others.writer, blocked = setOf(Others.writer.id)).messages.size)
    }

    @Test
    fun `only the reciter and the moderators inside are sent what running the live needs`() {
        val reciters = setOf(Kind.Reciter, Kind.RecitingOwner)
        val runners = setOf(
            Kind.Reciter,
            Kind.RecitingOwner,
            Kind.Moderator,
            Kind.ModeratorOnStage,
            Kind.SeniorModerator,
            Kind.Owner,
            Kind.TopOwner,
        )
        for (kind in Kind.entries) {
            val view = view(Phase.Break, kind)
            assertEquals(kind in runners, view.running != null, "$kind")
            // An owner who recites loses nothing an owner may do: he is the reciter and moderates too.
            assertEquals(kind in runners - Kind.Reciter, view.me.moderates, "$kind")
            assertEquals(kind in reciters, view.me.isReciter, "$kind")
        }
        val running = assertNotNull(view(Phase.Break, Kind.Moderator).running)
        assertEquals(listOf(Kind.HandUp.id), running.hands.map { it.person })
        // A question is a count for the ayah and the subject.
        assertEquals(mapOf(FIRST_AYAH to mapOf(SUBJECT to 1)), running.questions)
        assertEquals(mapOf(Others.writer.id to 1), running.reportedPeople)
        assertEquals(setOf(Kind.Stopped.id), running.stoppedWriting)
        assertEquals(setOf(Kind.Removed.id), running.removed)
        // While the reciter is away he runs nothing, and the moderators still do.
        assertNull(view(Phase.ReciterAway, Kind.Reciter).running)
        assertNull(view(Phase.ReciterAway, Kind.RecitingOwner).running, "an owner who is away keeps nothing open")
        assertNotNull(view(Phase.ReciterAway, Kind.Moderator).running)
    }

    @Test
    fun `a view says how its own person is in the live`() {
        val speaker = view(Phase.Break, Kind.Speaker).me
        assertEquals(Way.Inside, speaker.way)
        assertTrue(speaker.seatIsHere)
        assertNotNull(speaker.seat)
        // The seat is on the phone that asked for it: the person's other phone is told so.
        val otherPhone = Kind.Speaker.asker.copy(device = DeviceId("speaker-tablet"))
        val fromTheOther = Worlds.onBreak.go(otherPhone, PresenceAsk.Enter()).seenBy(otherPhone).me
        assertNotNull(fromTheOther.seat)
        assertFalse(fromTheOther.seatIsHere)

        assertTrue(view(Phase.Break, Kind.HandUp).me.handUp)
        assertTrue(view(Phase.Break, Kind.Stopped).me.stoppedWriting)
        assertTrue(view(Phase.Break, Kind.Removed).me.removed)
        assertEquals(Way.Card, view(Phase.Break, Kind.CardListener).me.way)
        assertNull(view(Phase.Break, Kind.Outsider).me.way)
        assertEquals(setOf(Asked(FIRST_AYAH, SUBJECT)), Worlds.onBreak.seenBy(Others.reporter).me.asked)
        assertTrue(view(Phase.Break, Kind.Listener).me.asked.isEmpty())
        // A phone that dropped is trying to return.
        assertTrue(Worlds.onBreak.drop(Kind.Listener.asker).seenBy(Kind.Listener.asker).me.returning)
    }

    @Test
    fun `the ayah the reciter chose for the next break is his alone until the break`() {
        val chosen = Worlds.reciting.go(Kind.Reciter.asker, PlaceAsk.ShowAyah(OTHER_AYAH))
        assertEquals(OTHER_AYAH, chosen.seenBy(Kind.Reciter.asker).me.chosen)
        for (kind in Kind.entries - Kind.Reciter) {
            val view = chosen.seenBy(kind.asker)
            assertNull(view.me.chosen, "$kind")
            assertEquals(chosen.place?.ayah, view.place, "$kind")
        }
    }

    @Test
    fun `each audience is heard by the people it names and by nobody else`() {
        val live = Worlds.onBreak
        val everyone = live.people.keys
        fun who(
            audience: Audience,
        ) = (Kind.entries.map { it.id } + everyone).filter { live.hears(audience, it) }.toSet()
        assertEquals(everyone, who(Audience.Everyone))
        assertFalse(live.hears(Audience.Everyone, Kind.Outsider.id))
        assertFalse(live.hears(Audience.Everyone, Kind.Removed.id))
        assertEquals(
            setOf(Kind.Reciter, Kind.Moderator, Kind.ModeratorOnStage, Kind.SeniorModerator, Kind.Owner, Kind.TopOwner)
                .map { it.id }.toSet(),
            who(Audience.ThoseWhoRun),
        )
        assertEquals(setOf(Kind.Reciter.id), who(Audience.TheReciter))
        assertEquals(setOf(Kind.Listener.id), who(Audience.OnlyTo(Kind.Listener.id)))
        assertEquals(emptySet(), who(Audience.Reminded))
        assertEquals(emptySet(), who(Audience.TheService))
    }

    /** Written here apart from the rule: every kind of person in every phase. */
    @Test
    fun `the pass into the voice is for a phone that a running live holds`() {
        val out = setOf(Kind.Outsider, Kind.Removed)
        for (phase in Phase.entries) {
            for (kind in Kind.entries) {
                val expected = when {
                    phase == Phase.Ended || phase == Phase.AfterChat -> Refusal.LiveEnded
                    kind == Kind.Removed && phase.running -> Refusal.Removed
                    !phase.running -> Refusal.NotBegun
                    kind in out -> Refusal.NotInTheLive
                    // The reciter who is away is in the live from no phone.
                    kind in setOf(Kind.Reciter, Kind.RecitingOwner) && phase == Phase.ReciterAway ->
                        Refusal.NotInTheLive
                    else -> null
                }
                assertEquals(expected, Worlds.of(phase, kind).voiceRefusal(kind.asker), "$kind in $phase")
            }
        }
    }
}
