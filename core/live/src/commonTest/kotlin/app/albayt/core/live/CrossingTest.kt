package app.albayt.core.live

import app.albayt.core.live.crossing.Tree
import app.albayt.core.live.crossing.asTree
import app.albayt.core.live.crossing.askFrom
import app.albayt.core.live.crossing.audienceFrom
import app.albayt.core.live.crossing.liveStateFrom
import app.albayt.core.live.crossing.liveViewFrom
import app.albayt.core.live.crossing.noticeFrom
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A live crosses between the phone and the service whole: what one side writes, the other reads as it was. */
class CrossingTest {

    private val person = PersonId("somebody")
    private val message = MessageId("m-1")
    private val reports = listOf(Reported.AMessage(message), Reported.APerson(person))

    /** Every request of the rules, and those with two forms in both. */
    private val asks: List<Ask> = listOf(
        StateAsk.Begin, StateAsk.StartBreak, StateAsk.Resume, StateAsk.End(), StateAsk.End(keepChat = true),
        PresenceAsk.Enter(Way.Inside), PresenceAsk.Enter(Way.Card), PresenceAsk.Leave,
        StageAsk.RaiseHand, StageAsk.TakeBackHand, StageAsk.Accept(person), StageAsk.Decline(person),
        StageAsk.ComeDown, StageAsk.OpenMic, StageAsk.CloseMic, StageAsk.Mute(person), StageAsk.TakeDown(person),
        StageAsk.Remove(person),
        ChatAsk.OpenChat, ChatAsk.CloseChat, ChatAsk.Write(message, "السلام عليكم"), ChatAsk.DeleteMessage(message),
        ChatAsk.Write(message, "@سارة نعم", replyTo = MessageId("asked"), mentions = listOf(Mention(person, 0, 5))),
        ChatAsk.StopWriting(person), ChatAsk.Block(person),
        PlaceAsk.MovePlace(FIRST_AYAH), PlaceAsk.ShowAyah(OTHER_AYAH), PlaceAsk.AskAbout(FIRST_AYAH, SUBJECT),
        PlaceAsk.TakeBackQuestion(FIRST_AYAH, SUBJECT), PlaceAsk.Nudge(FIRST_AYAH), PlaceAsk.Nudge(FIRST_AYAH, 3),
        PlaceAsk.TakeBackNudge,
    ) + reports.flatMap { listOf(ChatAsk.Report(it), ChatAsk.TakeBackReport(it), ChatAsk.Keep(it)) } +
        listOf(Reaction.Like, Reaction.Dislike, null).map { ChatAsk.React(message, it) }

    private val notices: List<Notice> = listOf(
        Notice.AboutToBegin, Notice.Began, Notice.CalledOff, Notice.ReciterIsAway, Notice.ReciterIsBack,
        Notice.StageChanged, Notice.Accepted, Notice.Declined, Notice.StageIsFullNow, Notice.MutedByAModerator,
        Notice.TakenDown, Notice.StoppedWriting, Notice.RemovedFromTheLive, Notice.ReportReceived,
        Notice.ReportsChanged, Notice.NudgeTakenBack(person), Notice.NudgeTakenBack(null),
        Notice.HandRaised(person, stageFull = true), Notice.HandGone(person), Notice.ChatIs(open = false),
        Notice.Wrote(message), Notice.MessageGone(message), Notice.MessageHidden(message),
        Notice.MessageShownAgain(message), Notice.Blocked(person), Notice.PlaceIs(FIRST_AYAH),
        Notice.ShownIs(OTHER_AYAH), Notice.QuestionsAre(FIRST_AYAH, SUBJECT, 4),
        Notice.Nudged(FIRST_AYAH, null, person), Notice.Nudged(FIRST_AYAH, 2, null),
        Notice.NextTimeIs(NextTime(LocalDay(20_001), 300, null)),
        Notice.NextTimeIs(NextTime(LocalDay(20_001), 300, Portion.Range(FIRST_AYAH, OTHER_AYAH))),
    ) + Phase.entries.map { Notice.PhaseIs(it) } + Role.entries.map { Notice.RoleIs(it) } +
        EndReason.entries.flatMap { listOf(Notice.Ended(it, chatKept = true), Notice.Ended(it, chatKept = false)) }

    /** What a tree becomes on the way: every number a double, as JavaScript has no other. */
    private fun sent(value: Any?): Any? = when (value) {
        is Map<*, *> -> value.mapValues { sent(it.value) }
        is Collection<*> -> value.map { sent(it) }
        is Number -> value.toDouble()
        null, is String, is Boolean -> value
        else -> error("a kind of value that does not cross: $value")
    }

    @Suppress("UNCHECKED_CAST")
    private fun Tree.sent(): Tree = sent(this as Any) as Tree

    @Test
    fun `every request of the rules crosses`() {
        for (ask in asks) assertEquals(ask, askFrom(ask.asTree().sent()), "$ask")
        // Each name is its own: two requests never cross as one.
        assertEquals(asks.size, asks.map { it.asTree() }.toSet().size)
    }

    @Test
    fun `a request that is none of the rules or lacks what it must say is no request`() {
        val none = listOf(
            emptyMap(),
            mapOf("ask" to 3),
            mapOf("ask" to "BeginAgain"),
            mapOf("ask" to "Accept"),
            mapOf("ask" to "Accept", "person" to ""),
            mapOf("ask" to "Accept", "person" to "a/b"),
            mapOf("ask" to "Accept", "person" to "x".repeat(129)),
            mapOf("ask" to "Enter", "way" to "Above"),
            mapOf("ask" to "End"),
            mapOf("ask" to "Report"),
            mapOf("ask" to "MovePlace"),
            mapOf("ask" to "MovePlace", "ayah" to mapOf("surah" to 115, "ayah" to 1)),
            mapOf("ask" to "MovePlace", "ayah" to mapOf("surah" to 2, "ayah" to 287)),
            mapOf("ask" to "MovePlace", "ayah" to mapOf("surah" to 2, "ayah" to 0)),
            mapOf("ask" to "MovePlace", "ayah" to mapOf("surah" to 2.5, "ayah" to 1)),
            mapOf("ask" to "Write", "message" to "m", "text" to null),
        )
        for (said in none) assertNull(askFrom(said), "$said")
    }

    @Test
    fun `every notice and every audience crosses`() {
        for (notice in notices) assertEquals(notice, noticeFrom(notice.asTree().sent()), "$notice")
        val audiences = listOf(
            Audience.Everyone,
            Audience.ThoseWhoRun,
            Audience.TheReciter,
            Audience.OnlyTo(person),
            Audience.Reminded,
            Audience.TheService,
        )
        for (to in audiences) assertEquals(to, audienceFrom(to.asTree().sent()), "$to")
        assertNull(noticeFrom(mapOf("what" to "SomethingElse")))
        assertNull(audienceFrom(mapOf("to" to "Nobody")))
    }

    @Test
    fun `a live is kept whole in every phase and read as it was`() {
        for (phase in Phase.entries) {
            val live = Worlds.of(phase)
            assertEquals(live, liveStateFrom(live.asTree().sent()), "$phase")
            val own = Worlds.ofAnOwner.of(phase)
            assertEquals(own, liveStateFrom(own.asTree().sent()), "$phase, an owner's")
        }
        // A plan with everything it can hold, and what the table's live has none of.
        val plan = PLAN.copy(
            portion = Portion.Range(FIRST_AYAH, OTHER_AYAH),
            repeat = Repeat.OnDays(setOf(Weekday.Friday, Weekday.Monday)),
            moderators = setOf(person),
        )
        val more = Worlds.reciting.copy(
            plan = plan,
            chosen = SetPlace(OTHER_AYAH, person, START),
            nudges = mapOf(person to Nudge(FIRST_AYAH, 2, START, takenBack = true)),
        )
        assertEquals(more, liveStateFrom(more.asTree().sent()))
        // A place that was heard has nobody's name, and a live from before the count has none.
        val heard = more.copy(place = SetPlace(OTHER_AYAH, by = null, at = START), placeCount = 3)
        assertEquals(heard, liveStateFrom(heard.asTree().sent()))
        assertEquals(heard.copy(placeCount = 0), liveStateFrom((heard.asTree() - "placeCount").sent()))
    }

    @Test
    fun `a live with a field that is not what it must be is not read at all`() {
        val kept = Worlds.onBreak.asTree()
        for (field in kept.keys) assertNull(liveStateFrom(kept + (field to 1.5)), field)
    }

    @Test
    fun `what a phone is sent crosses as it was cut for every kind of person in every phase`() {
        for (phase in Phase.entries) {
            for (kind in Kind.entries) {
                val view = Worlds.of(phase, kind).seenBy(kind.asker)
                assertEquals(view, liveViewFrom(view.asTree().sent()), "$kind in $phase")
            }
        }
        val view = Worlds.onBreak.seenBy(Kind.Moderator.asker).asTree()
        for (field in view.keys) assertNull(liveViewFrom(view + (field to 1.5)), field)
    }

    @Test
    fun `a nudge says who and is read from a service that does not and by an app that does not ask`() {
        val nudged = Notice.Nudged(FIRST_AYAH, 2, person)
        assertEquals(person, nudged.names)
        // An older service: the nudge is there, and whose it is is not known.
        val older = mapOf("what" to "Nudged", "ayah" to FIRST_AYAH.asTree(), "word" to 2)
        assertEquals(nudged.copy(by = null), noticeFrom(older.sent()))
        assertEquals(Notice.NudgeTakenBack(null), noticeFrom(mapOf("what" to "NudgeTakenBack")))
        // An older app reads these fields and no other: they are as they were, with one more beside them.
        assertEquals(older, nudged.asTree() - "person")
        assertEquals(mapOf("what" to "NudgeTakenBack"), Notice.NudgeTakenBack(person).asTree() - "person")
    }

    @Test
    fun `an app reads a service older or newer than itself`() {
        val view = Worlds.onBreak.seenBy(Kind.Listener.asker)
        assertTrue(view.moderators.isNotEmpty(), "the table's live has one on its stage")
        // From one that does not say who runs the live, all the rest is read, and nobody is said to.
        val older = view.asTree() - "moderators"
        assertEquals(view.copy(moderators = emptySet()), liveViewFrom(older.sent()))
        // An app that does not know a field passes over it, as today's passes over this one.
        assertEquals(view, liveViewFrom((view.asTree() + ("later" to listOf("anything"))).sent()))
    }

    @Test
    fun `an answer and a name cross whole and a side from before them is read as one that has neither`() {
        val named = Mention(Others.speaker.id, 0, 5)
        val answer = MessageId("answer")
        val live = Worlds.onBreak
            .go(Kind.Listener.asker, ChatAsk.Write(answer, "@سارة نعم", Others.plain, listOf(named)))
        val view = live.seenBy(Kind.Listener.asker)
        val read = assertNotNull(liveViewFrom(view.asTree().sent()))
        assertTrue(read.replies)
        assertEquals(
            Others.plain to listOf(named),
            read.messages.first { it.id == answer }.let { it.replyTo to it.mentions },
        )
        assertEquals(live, liveStateFrom(live.asTree().sent()))

        // A service older than the app says nothing of them, and an app older than the service does not ask.
        @Suppress("UNCHECKED_CAST")
        val messages = (view.asTree()["messages"] as List<Tree>).map { it - "replyTo" - "mentions" }
        val older = assertNotNull(liveViewFrom((view.asTree() - "replies" + ("messages" to messages)).sent()))
        assertFalse(older.replies)
        assertEquals(view.messages.map { it.copy(replyTo = null, mentions = emptyList()) }, older.messages)
        val ask = ChatAsk.Write(answer, "@سارة نعم", Others.plain, listOf(named))
        assertEquals(ChatAsk.Write(answer, "@سارة نعم"), askFrom((ask.asTree() - "replyTo" - "mentions").sent()))
        // A name that is no name is no ask at all.
        val broken = ask.asTree() + ("mentions" to listOf(mapOf("person" to "p", "start" to "0", "length" to 5)))
        assertNull(askFrom(broken.sent()))
    }

    @Test
    fun `a service from before the likes is read as one where nobody liked and that does not know them`() {
        val view = Worlds.onBreak.seenBy(Kind.Moderator.asker)
        assertTrue(view.reactions && view.messages.any { it.likes > 0 && it.dislikes != null })
        @Suppress("UNCHECKED_CAST")
        val messages = (view.asTree()["messages"] as List<Tree>).map { it - "likes" - "mine" - "dislikes" }
        val older = view.asTree() - "reactions" + ("messages" to messages)
        val read = assertNotNull(liveViewFrom(older.sent()))
        assertFalse(read.reactions)
        assertEquals(view.messages.map { it.copy(likes = 0, mine = null, dislikes = null) }, read.messages)
        // And a live it kept before them is read with nobody in either.
        @Suppress("UNCHECKED_CAST")
        val chat = Worlds.onBreak.asTree()["chat"] as Tree

        @Suppress("UNCHECKED_CAST")
        val kept = (chat["messages"] as List<Tree>).map { it - "likes" - "dislikes" }
        val live = assertNotNull(
            liveStateFrom((Worlds.onBreak.asTree() + ("chat" to chat + ("messages" to kept))).sent()),
        )
        assertTrue(live.chat.messages.all { it.likes.isEmpty() && it.dislikes.isEmpty() })
        assertEquals(Worlds.onBreak.chat.messages.map { it.text }, live.chat.messages.map { it.text })
    }

    @Test
    fun `what a phone is sent has no field for who reported who asked or who set a place`() {
        val reporter = Others.reporter.id.value
        for (kind in Kind.entries) {
            val sent = Worlds.onBreak.seenBy(kind.asker).asTree().toString()
            assertFalse(reporter in sent, "$kind is sent the one who reported and asked")
        }
        assertTrue(reporter in Worlds.onBreak.asTree().toString(), "the service holds it")
    }

    @Test
    fun `a phone that learns only that a live ended says what the rules would have sent it`() {
        val before = Worlds.onBreak
        val after = before.go(Kind.Reciter.asker, StateAsk.End())
        val at = assertNotNull(after.endedAt)
        for (kind in Kind.entries) {
            val held = before.seenBy(kind.asker)
            assertEquals(after.seenBy(kind.asker), held.ended(EndReason.ByTheReciter, at, after.revision), "$kind")
        }
    }
}
