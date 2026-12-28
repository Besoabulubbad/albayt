package app.albayt.firebase.rules

import app.albayt.core.live.PersonId
import app.albayt.core.live.Role
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import app.albayt.core.live.voiceRefusal as ruleOfTheVoice

/** A live that runs crosses the edge whole, is moved by the rules alone, and says what the voice server is owed. */
class OnAirEdgeTest {

    /** A live, with who holds the voice server's leave to speak in it. */
    private class Kept(val live: dynamic, val holders: Array<String>)

    private fun set(repeat: String = "Once"): Kept {
        val plan = json(
            "title" to "تلاوة",
            "portion" to json("kind" to "Hizb", "number" to 3),
            "day" to DAY,
            "minute" to 0,
            "repeat" to repeat,
            "days" to emptyArray<String>(),
        )
        val live = read(setLive("live-1", "reciter", Role.Reciter.name, text(plan), null, NOW)).live
        return Kept(read(wholeLive(text(live), arrayOf("words", "recitation"))), emptyArray())
    }

    private fun Kept.ask(by: String, role: Role, ask: dynamic, at: Double = NOW, silent: String = "[]"): dynamic =
        read(onAirAsk(text(live), holders, silent, by, role.name, "phone-of-$by", text(ask), at))

    private fun Kept.did(by: String, role: Role, ask: dynamic, at: Double = NOW): Kept {
        val said = ask(by, role, ask, at)
        assertNull(said.refused.unsafeCast<String?>(), text(ask))
        return Kept(said.live, said.holders.unsafeCast<Array<String>>())
    }

    private fun asked(name: String, vararg fields: Pair<String, Any?>): dynamic = json("ask" to name, *fields)

    private val enter: dynamic = asked("Enter", "way" to "Inside")

    /** A live in a break, with a speaker whose microphone is open and a moderator. */
    private fun onBreak(): Kept = set()
        .did("reciter", Role.Reciter, asked("Begin"))
        .did("speaker", Role.Member, enter)
        .did("moderator", Role.Moderator, enter)
        .did("reciter", Role.Reciter, asked("StartBreak"))
        .did("speaker", Role.Member, asked("RaiseHand"))
        .did("moderator", Role.Moderator, asked("Accept", "person" to "speaker"))
        .did("speaker", Role.Member, asked("OpenMic"))

    private fun orders(said: dynamic, which: String): List<String> =
        said[which].unsafeCast<Array<dynamic>>().map { "${it.kind} ${it.person}" }

    @Test
    fun `a live begins with the question subjects it is handed and keeps them`() {
        val begun = set().did("reciter", Role.Reciter, asked("Begin"))
        assertContentEquals(arrayOf("words", "recitation"), begun.live.subjects.unsafeCast<Array<String>>())
        val rested = begun.did("reciter", Role.Reciter, asked("StartBreak"))
        assertContentEquals(arrayOf("words", "recitation"), rested.live.subjects.unsafeCast<Array<String>>())
    }

    @Test
    fun `a live begins from its place in the schedule and ends to its next time`() {
        val daily = set(repeat = "Daily")
        assertEquals("NotTheReciter", daily.ask("other", Role.Reciter, asked("Begin")).refused)
        assertEquals("NotAReciter", daily.ask("reciter", Role.Member, asked("Begin")).refused)
        assertEquals("NotBegun", daily.ask("other", Role.Member, enter).refused)
        val begun = daily.ask("reciter", Role.Reciter, asked("Begin"))
        assertEquals("MakeRoom", begun.room)
        // His leave comes with his pass: it is noted, and nothing is ordered.
        assertEquals(emptyList(), orders(begun, "needs"))
        assertContentEquals(arrayOf("reciter"), begun.holders.unsafeCast<Array<String>>())
        val live = Kept(begun.live, begun.holders.unsafeCast<Array<String>>())
        assertEquals("Reciting", read(planOfLive(text(live.live))).phase)
        val ended = live.ask("reciter", Role.Reciter, asked("End", "keepChat" to false), NOW + 1)
        assertEquals("CloseRoom", ended.room)
        val next = ended.tell.unsafeCast<Array<dynamic>>().single { it.what == "NextTimeIs" }
        assertEquals("TheService", next.to)
        assertEquals(DAY + 1, next.day.unsafeCast<Int>())
        assertEquals(4, next.portion.number.unsafeCast<Int>())
    }

    @Test
    fun `the reciter closes and opens his own microphone with nothing ordered and his leave kept`() {
        fun Kept.isOpen() = live.stage.unsafeCast<Array<dynamic>>().single { it.person == "reciter" }.micOpen
        val begun = set().did("reciter", Role.Reciter, asked("Begin"))
        assertEquals(true, begun.isOpen())
        val closing = begun.ask("reciter", Role.Reciter, asked("CloseMic"))
        assertNull(closing.refused.unsafeCast<String?>())
        assertEquals(emptyList(), orders(closing, "needs") + orders(closing, "owed"))
        val closed = begun.did("reciter", Role.Reciter, asked("CloseMic"))
        assertEquals(false, closed.isOpen())
        assertContentEquals(arrayOf("reciter"), closed.holders)
        assertEquals(true, closed.did("reciter", Role.Reciter, asked("OpenMic")).isOpen())
        // A break finds it closed, and there too it is his.
        val rested = begun.did("reciter", Role.Reciter, asked("StartBreak"))
        assertEquals(false, rested.isOpen())
        assertEquals(true, rested.did("reciter", Role.Reciter, asked("OpenMic")).isOpen())
    }

    @Test
    fun `what the voice server must do is said before a request is granted and is empty for one refused`() {
        val live = onBreak()
        assertContentEquals(arrayOf("reciter", "speaker"), live.holders)
        val muted = live.ask("moderator", Role.Moderator, asked("Mute", "person" to "speaker"))
        assertEquals(listOf("Mute speaker"), orders(muted, "needs"))
        val removed = live.ask("moderator", Role.Moderator, asked("Remove", "person" to "speaker"))
        assertEquals(listOf("Remove speaker"), orders(removed, "needs"))
        assertEquals(listOf("TakeLeave speaker"), orders(live.ask("reciter", Role.Reciter, asked("Resume")), "needs"))
        val refused = live.ask("speaker", Role.Member, asked("Resume"))
        assertEquals("NotTheReciter", refused.refused)
        assertEquals(emptyList(), orders(refused, "needs"))
        assertContentEquals(live.holders, refused.holders.unsafeCast<Array<String>>())
    }

    @Test
    fun `a silent phone dropped when it was last heard and a reciter who returns has his room made again`() {
        val live = onBreak()
        val silent = text(arrayOf(json("person" to "reciter", "phone" to "phone-of-reciter", "at" to NOW)))
        val away = read(onAirAt(text(live.live), live.holders, silent, NOW + 10_000))
        assertEquals("ReciterAway", away.live.phase)
        assertEquals(listOf("TakeLeave reciter"), orders(away, "owed"))
        assertNull(away.room.unsafeCast<String?>())
        // What was not done is owed again, though nothing more happened.
        val still = read(onAirAt(text(away.live), live.holders, "[]", NOW + 11_000))
        assertEquals(away.live.number.unsafeCast<Double>(), still.live.number.unsafeCast<Double>())
        assertEquals(listOf("TakeLeave reciter"), orders(still, "owed"))
        val back = Kept(
            away.live,
            away.held.unsafeCast<Array<String>>(),
        ).ask("reciter", Role.Reciter, enter, NOW + 12_000)
        assertEquals("Break", back.live.phase)
        assertEquals("MakeRoom", back.room)
    }

    @Test
    fun `a phone is sent its own cut and hears what is for it alone`() {
        val live = onBreak()
        val said = text(
            arrayOf(
                json("to" to "Everyone", "what" to "StageChanged"),
                json("to" to "ThoseWhoRun", "what" to "HandGone", "person" to "speaker"),
                json("to" to "OnlyTo", "who" to "speaker", "what" to "Accepted"),
            ),
        )
        fun seen(by: String, role: Role) =
            read(onAirSeen(text(live.live), by, role.name, "phone-of-$by", emptyArray(), said, NOW))
        fun heard(of: dynamic) = of.told.unsafeCast<Array<dynamic>>().map { it.what.unsafeCast<String>() }
        val speaker = seen("speaker", Role.Member)
        assertEquals(listOf("StageChanged", "Accepted"), heard(speaker))
        assertNull(speaker.view.running.unsafeCast<Any?>())
        val moderator = seen("moderator", Role.Moderator)
        assertEquals(listOf("StageChanged", "HandGone"), heard(moderator))
        assertTrue(moderator.view.running != null)
        assertEquals(setOf("reciter", "speaker"), moderator.named.unsafeCast<Array<String>>().toSet())
    }

    @Test
    fun `a nudge gives the reciter the moderator's name and nobody else anything`() {
        val live = onBreak().did("reciter", Role.Reciter, asked("Resume"))
        val nudge = asked("Nudge", "ayah" to json("surah" to 1, "ayah" to 2), "word" to 1)
        val nudged = live.ask("moderator", Role.Moderator, nudge)
        assertNull(nudged.refused.unsafeCast<String?>())
        fun seen(by: String, role: Role, said: String = text(nudged.tell)) =
            read(onAirSeen(text(nudged.live), by, role.name, "phone-of-$by", emptyArray(), said, NOW))
        fun named(of: dynamic) = of.named.unsafeCast<Array<String>>().toSet()
        val reciter = seen("reciter", Role.Reciter)
        val told = reciter.told.unsafeCast<Array<dynamic>>().single()
        assertEquals("Nudged", told.what)
        assertEquals("moderator", told.person)
        assertEquals(setOf("reciter", "speaker", "moderator"), named(reciter))
        for ((by, role) in listOf("speaker" to Role.Member, "moderator" to Role.Moderator)) {
            val other = seen(by, role)
            assertEquals(0, other.told.unsafeCast<Array<dynamic>>().size, by)
            assertEquals(setOf("reciter", "speaker"), named(other), by)
        }
        // Once it was told, a moderator who only listens is named to nobody.
        assertEquals(setOf("reciter", "speaker"), named(seen("reciter", Role.Reciter, said = "[]")))
    }

    @Test
    fun `blocking is counted as a change and a role and a deleted account take effect at once`() {
        val live = onBreak()
        val number = live.live.number.unsafeCast<Double>()
        val blocked = live.ask("speaker", Role.Member, asked("Block", "person" to "somebody"))
        assertEquals(number + 1, blocked.live.number.unsafeCast<Double>())
        val run = live.ask("speaker", Role.Member, asked("Block", "person" to "moderator"))
        assertEquals("RunsTheLive", run.refused, "one who runs the live is not blocked, and nothing is counted")
        val member = read(onAirRole(text(live.live), live.holders, "[]", "reciter", "Member", NOW + 1))
        assertEquals("ReciterAway", member.live.phase)
        assertEquals(listOf("TakeLeave reciter"), orders(member, "owed"))
        val left = read(onAirForget(text(live.live), live.holders, "[]", "speaker", NOW + 1))
        assertFalse("\"speaker\"" in text(left.live))
        assertEquals(listOf("TakeLeave speaker"), orders(left, "owed"))
    }

    @Test
    fun `the ayah that was heard moves the place with no number and only from the count it stands on`() {
        val live = set().did("reciter", Role.Reciter, asked("Begin"))
        fun Kept.heard(count: Int, ayah: String?, at: Double = NOW) =
            read(onAirHeard(text(this.live), holders, "[]", count, ayah, at))
        val number = live.live.number.unsafeCast<Double>()
        assertEquals("{\"portion\":\"Hizb 3\",\"set\":\"0 - reciting ${number.toInt()}\"}", placeWords(text(live.live)))
        val moved = live.heard(0, "2:255", NOW + 1000)
        assertNull(moved.refused.unsafeCast<String?>())
        assertEquals(number, moved.live.number.unsafeCast<Double>())
        assertEquals("{\"place\":{\"surah\":2,\"ayah\":255},\"placeCount\":0}", placeShown(text(moved.live)))

        val there = Kept(moved.live, live.holders)
        val put = asked("MovePlace", "ayah" to json("surah" to 2, "ayah" to 257))
        val corrected = there.did("reciter", Role.Reciter, put, NOW + 2000)
        assertEquals("1 2:257 reciting ${number.toInt() + 1}", read(placeWords(text(corrected.live))).set)
        val late = corrected.heard(0, "2:256", NOW + 3000)
        assertTrue(late.refused.unsafeCast<String?>() != null, "it was heard before a person spoke")
        assertEquals("{\"place\":{\"surah\":2,\"ayah\":257},\"placeCount\":1}", placeShown(text(late.live)))
        // With no ayah it is asked only how the live stands.
        assertEquals(text(corrected.live.place), text(corrected.heard(0, null, NOW + 3000).live.place))
        assertFailsWith<IllegalArgumentException> { corrected.heard(1, "2-256") }
    }

    @Test
    fun `the words the service wrote into the room are read as the rules wrote them`() {
        val set = "{\"count\":8,\"ayah\":\"67:5\",\"reciting\":true,\"number\":214}"
        assertEquals(set, readPlaceSet("8 67:5 reciting 214"))
        assertEquals("{\"count\":8,\"ayah\":\"67:6\"}", readPlaceHeard("8 67:6 Following 41"))
        assertEquals("{\"count\":0,\"ayah\":null}", readPlaceHeard("0 - Finding 1"))
        for (word in listOf(null, "", "8", "8 67:5 reciting", "x 67:5 reciting 2", "8 115:1 reciting 2")) {
            assertNull(readPlaceSet(word), word)
            assertNull(readPlaceHeard(word), word)
        }
    }

    @Test
    fun `the pass into the voice reads a live in every state as it is read whole`() {
        fun moved(said: dynamic) = Kept(said.live, said.held.unsafeCast<Array<String>>())
        fun Kept.role(role: Role, at: Double) =
            moved(read(onAirRole(text(live), holders, "[]", "reciter", role.name, at)))
        val silent = text(arrayOf(json("person" to "reciter", "phone" to "phone-of-reciter", "at" to NOW)))
        val rested = onBreak()
        val taken = rested.role(Role.Member, NOW + 1)
        val lives = mapOf(
            "not begun" to set(),
            "a break" to rested,
            "he recites" to rested.did("reciter", Role.Reciter, asked("Resume")),
            "he dropped" to moved(read(onAirAt(text(rested.live), rested.holders, silent, NOW + 10_000))),
            "one is removed" to rested.did("moderator", Role.Moderator, asked("Remove", "person" to "speaker")),
            "his role was taken" to taken,
            "his role came back" to taken.role(Role.Reciter, NOW + 2),
            "its chat stays" to rested.did("reciter", Role.Reciter, asked("End", "keepChat" to true)),
        )
        for ((name, kept) in lives) {
            val live = text(kept.live)
            for (who in listOf("reciter", "speaker", "moderator", "nobody")) {
                for (role in Role.entries) {
                    val his = role.recites && whole(live).isReciter(PersonId(who))
                    assertEquals(his, isReciter(live, who, role.name), "$name: $who, $role")
                }
                for (phone in listOf("phone-of-$who", "another")) {
                    val read = whole(live).ruleOfTheVoice(asker(who, "Member", phone))?.name
                    assertEquals(read, voiceRefusal(live, who, "Member", phone), "$name: $who, $phone")
                }
            }
        }
        // Whom a pass lets speak from its first moment: the reciter of any live as it is kept, and never one whose
        // role was taken while it ran, though it came back. He may still listen.
        val his = lives.filterValues { isReciter(text(it.live), "reciter", "Reciter") }.keys
        assertEquals(lives.keys - "his role was taken" - "his role came back", his)
        assertNull(voiceRefusal(text(taken.live), "reciter", "Member", "phone-of-reciter"))
    }

    @Test
    fun `what is no request and no live is not read`() {
        for (ask in listOf("null", "3", "\"Begin\"", "[]", "{}", "{\"ask\":\"Enter\"}")) assertFalse(isAsk(ask), ask)
        assertTrue(isAsk(text(enter)))
        val live = onBreak()
        assertFailsWith<IllegalArgumentException> { live.ask("reciter", Role.Reciter, asked("Dance")) }
        assertFailsWith<IllegalArgumentException> { onAirAt("{}", emptyArray(), "[]", NOW) }
        assertEquals(10_000.0, read(onAirNumbers()).reciterAwayAfter.unsafeCast<Double>())
    }

    private companion object {
        const val NOW = 1_798_826_400_000.0
        const val DAY = 20_820
    }
}
