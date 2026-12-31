package app.albayt.core.live

import app.albayt.core.live.Role.Member
import app.albayt.core.live.Role.Owner
import app.albayt.core.live.Role.SeniorModerator
import app.albayt.core.live.Role.TopOwner
import app.albayt.core.live.Role.Visitor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds

/**
 * What an owner sets of the house beyond roles (O6 to O8): a part of the app opened and closed, the question
 * subjects, and the announcement line. Each rule by itself, written here apart from it, and then every sequence a
 * small house can give.
 */
class HouseRulesTest {

    private val owner = Holder(PersonId("owner"), Owner)
    private val sara = PersonId("sara")
    private val nour = PersonId("nour")
    private val nobody = PersonId("nobody")
    private val study = PartId("study")
    private val accounts = setOf(owner.id, sara, nour)

    private fun asked(by: Holder, was: PartAccess?, ask: PartAsk): PartOutcome =
        changePart(by, study, was, ask, AT) { it in accounts }

    // A part.

    @Test
    fun `only an owner opens or closes a part`() {
        for (role in Role.entries) {
            val outcome = asked(Holder(PersonId("x"), role), PartAccess.Closed, PartAsk.To(PartAccess.Everyone))
            val expected = when (role) {
                Owner, TopOwner -> null
                Visitor -> HouseRefusal.NeedsAccount
                else -> HouseRefusal.NotForYourRole
            }
            assertEquals(expected, (outcome as? PartOutcome.Refused)?.why, "$role")
        }
    }

    @Test
    fun `a part that is not one and a person who has no account are refused`() {
        assertEquals(
            PartOutcome.Refused(HouseRefusal.NoSuchPart),
            asked(owner, was = null, PartAsk.To(PartAccess.Everyone)),
        )
        assertEquals(
            PartOutcome.Refused(HouseRefusal.NoSuchPerson),
            asked(owner, PartAccess.Closed, PartAsk.To(PartAccess.Chosen(setOf(sara, nobody)))),
        )
        assertEquals(
            PartOutcome.Refused(HouseRefusal.NoSuchPerson),
            asked(owner, PartAccess.Closed, PartAsk.ForOne(nobody, open = true)),
        )
        // Closing it for someone who is nobody names nobody: there is nothing to refuse, and nothing to do.
        assertEquals(PartOutcome.AsItWas, asked(owner, PartAccess.Closed, PartAsk.ForOne(nobody, open = false)))
    }

    @Test
    fun `the part's own state is set as asked and its line says which`() {
        val steps = mapOf(
            PartAccess.Closed to PartStep.Closed,
            PartAccess.Chosen(emptySet()) to PartStep.ForPeople,
            PartAccess.Chosen(setOf(sara)) to PartStep.ForPeople,
            PartAccess.Everyone to PartStep.ForEveryone,
        )
        for (was in steps.keys) {
            for ((to, step) in steps) {
                val outcome = asked(owner, was, PartAsk.To(to))
                // "For people", with nobody named, asks for the state: those already named keep the part.
                if (was == to || (was is PartAccess.Chosen && to == PartAccess.Chosen(emptySet()))) {
                    assertEquals(PartOutcome.AsItWas, outcome, "$was to $to")
                } else {
                    assertEquals(
                        PartOutcome.Changed(to, PartChange(owner.id, study, step, of = null, AT)),
                        outcome,
                        "$was to $to",
                    )
                }
            }
        }
    }

    @Test
    fun `one person's switch names them or takes their name off`() {
        // On a closed part the switch opens it for that person alone.
        assertEquals(
            PartOutcome.Changed(
                PartAccess.Chosen(setOf(sara)),
                PartChange(owner.id, study, PartStep.OpenedForOne, sara, AT),
            ),
            asked(owner, PartAccess.Closed, PartAsk.ForOne(sara, open = true)),
        )
        assertEquals(
            PartOutcome.Changed(
                PartAccess.Chosen(setOf(sara, nour)),
                PartChange(owner.id, study, PartStep.OpenedForOne, nour, AT),
            ),
            asked(owner, PartAccess.Chosen(setOf(sara)), PartAsk.ForOne(nour, open = true)),
        )
        // The last name taken off leaves a part for people with nobody named, not a closed one.
        assertEquals(
            PartOutcome.Changed(
                PartAccess.Chosen(emptySet()),
                PartChange(owner.id, study, PartStep.ClosedForOne, sara, AT),
            ),
            asked(owner, PartAccess.Chosen(setOf(sara)), PartAsk.ForOne(sara, open = false)),
        )
        assertEquals(PartOutcome.AsItWas, asked(owner, PartAccess.Chosen(setOf(sara)), PartAsk.ForOne(sara, true)))
        assertEquals(PartOutcome.AsItWas, asked(owner, PartAccess.Chosen(setOf(sara)), PartAsk.ForOne(nour, false)))
        assertEquals(PartOutcome.AsItWas, asked(owner, PartAccess.Closed, PartAsk.ForOne(sara, open = false)))
        // Open for everyone, there is nothing to choose.
        for (open in listOf(true, false)) {
            assertEquals(
                PartOutcome.Refused(HouseRefusal.OpenForEveryone),
                asked(owner, PartAccess.Everyone, PartAsk.ForOne(sara, open)),
            )
        }
    }

    @Test
    fun `a page asks first when a change takes a part from someone or forgets who was named`() {
        val states = listOf(
            PartAccess.Closed,
            PartAccess.Chosen(emptySet()),
            PartAccess.Chosen(setOf(sara)),
            PartAccess.Everyone,
        )
        val asks = states.flatMap { was -> states.filter { takesFromPeople(was, it) }.map { was to it } }.toSet()
        assertEquals(
            setOf(
                PartAccess.Chosen(setOf(sara)) to PartAccess.Closed,
                PartAccess.Chosen(setOf(sara)) to PartAccess.Everyone,
                PartAccess.Everyone to PartAccess.Closed,
                PartAccess.Everyone to PartAccess.Chosen(emptySet()),
                PartAccess.Everyone to PartAccess.Chosen(setOf(sara)),
            ),
            asks,
        )
    }

    /**
     * Every sequence of three asks a small house can give, by an owner and by people who are not, from every
     * state of a part: the access tests of ADR 0040, held after each ask.
     */
    @Test
    fun `no sequence of asks opens a part for someone it was not opened for`() {
        val people = listOf(sara, nour)
        val sets = listOf(emptySet(), setOf(sara), setOf(nour), setOf(sara, nour))
        val states = listOf(PartAccess.Closed, PartAccess.Everyone) + sets.map { PartAccess.Chosen(it) }
        val asks = states.map { PartAsk.To(it) } + PartAsk.To(PartAccess.Chosen(setOf(sara, nobody))) +
            (people + nobody).flatMap { who -> listOf(true, false).map { PartAsk.ForOne(who, it) } }
        val askers = listOf(owner, Holder(sara, Member), Holder(nour, SeniorModerator), Holder(nobody, Visitor))
        var walked = 0

        fun walk(was: PartAccess, left: Int) {
            if (left == 0) return
            for (by in askers) {
                for (ask in asks) {
                    walked += 1
                    val outcome = asked(by, was, ask)
                    val now = (outcome as? PartOutcome.Changed)?.access ?: was
                    holds(by, was, ask, outcome, now)
                    walk(now, left - 1)
                }
            }
        }
        for (start in states) walk(start, left = 3)
        assertEquals(states.size * (askers.size * asks.size).let { it + it * it + it * it * it }, walked)
    }

    private fun holds(by: Holder, was: PartAccess, ask: PartAsk, outcome: PartOutcome, now: PartAccess) {
        val said = "$by asks $ask of $was"
        // Nobody but an owner changes anything, and a refusal changes nothing.
        if (!by.role.isOwner) assertIs<PartOutcome.Refused>(outcome, said)
        // A line is written exactly when something changed, by who asked, at that moment.
        when (outcome) {
            is PartOutcome.Changed -> {
                assertFalse(outcome.access == was, said)
                assertEquals(by.id, outcome.change.by, said)
                assertEquals(AT, outcome.change.at, said)
            }
            PartOutcome.AsItWas -> assertTrue(was.sameAs(ask), said)
            is PartOutcome.Refused -> Unit
        }
        // "The people named ... must be signed in": nobody is ever named who has no account.
        assertTrue((now as? PartAccess.Chosen)?.people.orEmpty().all { it in accounts }, said)
        // Closed for nobody; open for one person and for no other; open for all.
        for (person in listOf(sara, nour, nobody, null)) {
            val expected = when (now) {
                PartAccess.Closed -> false
                PartAccess.Everyone -> true
                is PartAccess.Chosen -> person != null && person in now.people
            }
            assertEquals(expected, now.opensFor(person), "$said, for $person")
        }
        // One person's switch leaves everyone else as they were.
        if (ask is PartAsk.ForOne && outcome is PartOutcome.Changed) {
            for (other in listOf(sara, nour) - ask.person) {
                assertEquals(was.opensFor(other), now.opensFor(other), "$said, for $other")
            }
            assertEquals(ask.open, now.opensFor(ask.person), said)
        }
    }

    /** Whether [this] is already what [ask] asks for. */
    private fun PartAccess.sameAs(ask: PartAsk): Boolean = when (ask) {
        is PartAsk.To -> {
            val namesNobody = ask.access == PartAccess.Chosen(emptySet())
            this == ask.access || (this is PartAccess.Chosen && namesNobody)
        }
        is PartAsk.ForOne -> this != PartAccess.Everyone && ask.open == opensFor(ask.person)
    }

    // The question subjects.

    private val word = QuestionSubject(SubjectId("word"), "معنى كلمة", "معنى كلمة في الآية")
    private val recitation = QuestionSubject(SubjectId("recitation"), "التلاوة", "نطق أو وقف")
    private val two = listOf(word, recitation)

    private fun QuestionSubject.draft() = SubjectDraft(id, name, about)
    private fun new(name: String, about: String = "") = SubjectDraft(null, name, about)

    @Test
    fun `only an owner sets the subjects`() {
        val to = two.map { it.draft() } + new("آيات متصلة")
        for (role in Role.entries) {
            val expected = when (role) {
                Owner, TopOwner -> null
                Visitor -> SubjectsRefusal.NeedsAccount
                else -> SubjectsRefusal.NotForYourRole
            }
            assertEquals(expected, subjectsRefusal(role, two, two, to), "$role")
        }
    }

    @Test
    fun `two subjects at least and six at most`() {
        val six = two.map { it.draft() } + (1..4).map { new("موضوع $it") }
        assertNull(subjectsRefusal(Owner, two, two, six))
        assertEquals(SubjectsRefusal.TooMany, subjectsRefusal(Owner, two, two, six + new("سابع")))
        assertEquals(SubjectsRefusal.TooFew, subjectsRefusal(Owner, two, two, listOf(word.draft())))
        assertEquals(SubjectsRefusal.TooFew, subjectsRefusal(Owner, two, two, emptyList()))
        assertNull(subjectsRefusal(Owner, two, two, two.map { it.draft() }.reversed()))
    }

    @Test
    fun `a subject has a name and its line may be empty`() {
        fun with(draft: SubjectDraft) = subjectsRefusal(Owner, two, two, listOf(word.draft(), draft))
        assertEquals(SubjectsRefusal.NameMissing, with(new("   ")))
        assertNull(with(new("  تدبّر  ")))
        assertNull(with(new("س".repeat(SubjectRules.LONGEST_NAME))))
        assertEquals(SubjectsRefusal.NameTooLong, with(new("س".repeat(SubjectRules.LONGEST_NAME + 1))))
        assertNull(with(new("تدبّر", "س".repeat(SubjectRules.LONGEST_ABOUT))))
        assertEquals(SubjectsRefusal.AboutTooLong, with(new("تدبّر", "س".repeat(SubjectRules.LONGEST_ABOUT + 1))))
        // Two with one name, once each is as it would be kept.
        assertEquals(SubjectsRefusal.SameNameTwice, with(new("  معنى   كلمة ")))
        // The sheet that writes one subject says the same of it, before anything is asked.
        assertEquals(SubjectsRefusal.NameMissing, subjectRefusal(new("")))
        assertNull(subjectRefusal(new("تدبّر")))
    }

    @Test
    fun `a list that was not made from the kept one is refused`() {
        val stranger = SubjectDraft(SubjectId("stranger"), "غريب", "")
        assertEquals(
            SubjectsRefusal.NotTheSubjects,
            subjectsRefusal(Owner, two, two, two.map { it.draft() } + stranger),
        )
        assertEquals(
            SubjectsRefusal.NotTheSubjects,
            subjectsRefusal(Owner, two, two, listOf(word.draft(), word.draft().copy(name = "آخر"))),
        )
    }

    @Test
    fun `nothing is written over a change someone else made`() {
        val renamed = listOf(word.copy(name = "شرح كلمات"), recitation)
        assertEquals(
            SubjectsRefusal.ChangedElsewhere,
            subjectsRefusal(Owner, kept = renamed, read = two, to = two.map { it.draft() } + new("تدبّر")),
        )
        // The order is part of what was read.
        assertEquals(
            SubjectsRefusal.ChangedElsewhere,
            subjectsRefusal(Owner, kept = two.reversed(), read = two, to = two.map { it.draft() }),
        )
    }

    @Test
    fun `subjects are kept in the order asked and a new one is given an id`() {
        var drawn = 0
        val made = subjectsMade(listOf(new("  تدبّر ", " في   المعنى "), recitation.draft(), word.draft())) {
            SubjectId("new-${++drawn}")
        }
        assertEquals(
            listOf(QuestionSubject(SubjectId("new-1"), "تدبّر", "في المعنى"), recitation, word),
            made,
        )
    }

    /**
     * Every sequence of three changes a small set of subjects can take, by an owner who reads before each: the
     * kept list is always two to six subjects, each with its own id and its own name, and an id never moves to
     * another subject.
     */
    @Test
    fun `a live follows the subjects until it begins and keeps those it began with`() {
        val reciter = Asker(PersonId("reciter"), Role.Reciter, DeviceId("phone"))
        val plan = Plan("تلاوة", Portion.Hizb(1), LocalDay(0), minute = 0)
        val set = openLive(LiveId("live"), reciter, plan, at = null, now = AT, subjects = setOf(word.id))
        val waiting = assertIs<Opening.Opened>(set).state
        val later = waiting.offering(setOf(recitation.id, word.id))
        assertEquals(setOf(recitation.id, word.id), later.subjects, "set before the owner's change, and begun after it")
        val begun = assertIs<Outcome.Done>(later.decide(Event.Asked(reciter, StateAsk.Begin, AT))).state
        assertEquals(begun, begun.offering(setOf(word.id)), "a live that is running keeps its subjects")
    }

    @Test
    fun `no sequence of changes leaves the subjects fewer than two more than six or alike`() {
        var drawn = 0
        var walked = 0
        var allowed = 0

        fun changes(kept: List<QuestionSubject>): List<List<SubjectDraft>> {
            val drafts = kept.map { it.draft() }
            return buildList {
                add(drafts + new("جديد ${kept.size}"))
                add(drafts + new(kept.first().name))
                add(drafts + new(" "))
                add(drafts.drop(1))
                add(drafts.reversed())
                add(listOf(drafts.first().copy(name = "اسم آخر ${kept.size}")) + drafts.drop(1))
                add(listOf(drafts.first().copy(name = drafts.last().name)) + drafts.drop(1))
                add(drafts + drafts.first())
            }
        }

        fun walk(kept: List<QuestionSubject>, left: Int) {
            if (left == 0) return
            for (to in changes(kept)) {
                walked += 1
                val refusal = subjectsRefusal(Owner, kept, kept, to)
                val now = if (refusal == null) subjectsMade(to) { SubjectId("new-${++drawn}") } else kept
                if (refusal == null) allowed += 1
                assertTrue(now.size in SubjectRules.FEWEST..SubjectRules.MOST, "$to")
                assertEquals(now.size, now.map { it.id }.toSet().size, "$to")
                assertEquals(now.size, now.map { it.name }.toSet().size, "$to")
                assertTrue(now.all { it.name.isNotEmpty() && it.name == nameAsKept(it.name) }, "$to")
                // A subject that stays keeps its id, whatever its name and place are now.
                for (draft in to.filter { refusal == null && it.id != null }) {
                    assertNotNull(now.singleOrNull { it.id == draft.id }, "$to")
                }
                walk(now, left - 1)
            }
        }
        val six = two + (1..4).map { QuestionSubject(SubjectId("s$it"), "موضوع $it", "") }
        for (start in listOf(two, two + QuestionSubject(SubjectId("s"), "ثالث", ""), six)) walk(start, left = 3)
        assertEquals(3 * (8 + 8 * 8 + 8 * 8 * 8), walked)
        assertTrue(allowed > 0)
    }

    // The announcement line.

    @Test
    fun `only an owner writes the announcement line`() {
        for (role in Role.entries) {
            val expected = when (role) {
                Owner, TopOwner -> null
                Visitor -> AnnouncementRefusal.NeedsAccount
                else -> AnnouncementRefusal.NotForYourRole
            }
            assertEquals(expected, announcementRefusal(role, "بث جديد غدًا بعد الفجر", shown = true), "$role")
        }
    }

    @Test
    fun `the line is one line of eighty characters at most with no link`() {
        assertNull(announcementRefusal(Owner, "س".repeat(AnnouncementRules.LONGEST), shown = true))
        assertEquals(
            AnnouncementRefusal.TooLong,
            announcementRefusal(Owner, "س".repeat(AnnouncementRules.LONGEST + 1), shown = false),
        )
        // The spaces around it and the breaks inside it are not counted, and not kept.
        assertNull(announcementRefusal(Owner, "  " + "س".repeat(AnnouncementRules.LONGEST) + " \n ", shown = true))
        assertEquals("بث جديد غدًا", announcementAsKept("  بث جديد\n\n غدًا "))
        for (link in listOf("انظر https://albayt.app", "www.albayt.app", "albayt.app", "راسلنا: me@Example.COM")) {
            assertTrue(hasALink(link), link)
            assertEquals(AnnouncementRefusal.HasALink, announcementRefusal(Owner, link, shown = false), link)
        }
        for (plain in listOf("بث جديد غدًا. بعد الفجر.", "الساعة ٦.٣٠ ص", "v2", "البقرة ، ١٥٢")) {
            assertFalse(hasALink(plain), plain)
        }
    }

    @Test
    fun `a line is shown only when it has words and hidden it keeps them`() {
        assertEquals(AnnouncementRefusal.NothingToShow, announcementRefusal(Owner, "   ", shown = true))
        assertNull(announcementRefusal(Owner, "", shown = false))
        assertEquals("بث جديد", Announcement("بث جديد", shown = true).line)
        assertNull(Announcement("بث جديد", shown = false).line)
        assertNull(Announcement("", shown = true).line)
    }

    @Test
    fun `only an owner sends the line to the phones`() {
        for (role in Role.entries) {
            val expected = when (role) {
                Owner, TopOwner -> null
                Visitor -> TellingRefusal.NeedsAccount
                else -> TellingRefusal.NotForYourRole
            }
            assertEquals(expected, tellingRefusal(role, Announcement("سطر", shown = true), "سطر", null, AT), "$role")
        }
    }

    @Test
    fun `a line is sent as it was read while it is shown and once for the same words and one a day`() {
        val line = Announcement("سطر", shown = true)
        assertEquals(TellingRefusal.ChangedElsewhere, tellingRefusal(Owner, line, "غيره", null, AT))
        assertEquals(TellingRefusal.NotShown, tellingRefusal(Owner, line.copy(shown = false), "سطر", null, AT))
        assertEquals(TellingRefusal.NotShown, tellingRefusal(Owner, Announcement("", shown = true), "", null, AT))
        val same = ToldLine("سطر", AT)
        assertEquals(TellingRefusal.ToldAlready, tellingRefusal(Owner, line, "سطر", same, AT + 30.days))
        val other = ToldLine("غيره", AT)
        assertEquals(TellingRefusal.TooSoon, tellingRefusal(Owner, line, "سطر", other, AT))
        assertEquals(TellingRefusal.TooSoon, tellingRefusal(Owner, line, "سطر", other, AT + 1.days - 1.milliseconds))
        assertNull(tellingRefusal(Owner, line, "سطر", other, AT + 1.days))
    }

    private companion object {
        val AT = Moment(1_000)
    }
}
