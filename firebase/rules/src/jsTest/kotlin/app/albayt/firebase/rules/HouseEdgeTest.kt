package app.albayt.firebase.rules

import app.albayt.core.live.Holder
import app.albayt.core.live.Moment
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartAsk
import app.albayt.core.live.PartId
import app.albayt.core.live.PartOutcome
import app.albayt.core.live.PersonId
import app.albayt.core.live.Role
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import app.albayt.core.live.changePart as ruleOfParts

/** The edge says of a part, the subjects and the announcement line what the rules say, and nothing of its own. */
class HouseEdgeTest {

    private val accounts = arrayOf("a", "b")

    private fun said(access: PartAccess): String = when (access) {
        PartAccess.Closed -> """{"access":"Closed","people":[]}"""
        PartAccess.Everyone -> """{"access":"Everyone","people":[]}"""
        is PartAccess.Chosen -> """{"access":"Chosen","people":[${access.people.joinToString(
            ",",
        ) { "\"${it.value}\"" }}]}"""
    }

    private fun said(ask: PartAsk): String = when (ask) {
        is PartAsk.To -> """{"to":${said(ask.access)}}"""
        is PartAsk.ForOne -> """{"person":"${ask.person.value}","open":${ask.open}}"""
    }

    /** The edge's answer to [role]'s [ask] of a part that [was] so, held to the rule's own. */
    private fun saidAsRuled(role: Role, was: PartAccess?, ask: PartAsk) {
        val what = "$role asks $ask of $was"
        val answer = read(changePart("o", role.name, "study", was?.let(::said), said(ask), AT, accounts))
        val rule = ruleOfParts(
            Holder(PersonId("o"), role),
            PartId("study"),
            was,
            ask,
            Moment(AT.toLong()),
        ) {
            it.value in accounts
        }
        when (rule) {
            is PartOutcome.Refused -> assertEquals(
                rule.why.name,
                answer.refused.unsafeCast<String?>(),
                what,
            )
            PartOutcome.AsItWas -> assertEquals(true, answer.same.unsafeCast<Boolean?>(), what)
            is PartOutcome.Changed -> {
                assertNull(answer.refused.unsafeCast<String?>(), what)
                assertEquals(
                    JSON.stringify(JSON.parse<dynamic>(said(rule.access))),
                    text(answer.access),
                    what,
                )
                assertEquals("o", answer.line.by.unsafeCast<String>(), what)
                assertEquals("study", answer.line.part.unsafeCast<String>(), what)
                assertEquals(rule.change.step.name, answer.line.step.unsafeCast<String>(), what)
                assertEquals(rule.change.of?.value, answer.line.of.unsafeCast<String?>(), what)
                assertEquals(AT, answer.line.at.unsafeCast<Double>(), what)
            }
        }
    }

    @Test
    fun `a change of a part is said as the rule decides it for every role state and ask`() {
        val sets = listOf(emptySet(), setOf(PersonId("a")), setOf(PersonId("a"), PersonId("b")))
        val states = listOf(PartAccess.Closed, PartAccess.Everyone) + sets.map { PartAccess.Chosen(it) }
        val asks = states.map { PartAsk.To(it) } + PartAsk.To(PartAccess.Chosen(setOf(PersonId("ghost")))) +
            listOf("a", "b", "ghost").flatMap { who -> listOf(true, false).map { PartAsk.ForOne(PersonId(who), it) } }
        var asked = 0
        for (role in Role.entries) {
            for (was in states + null) {
                for (ask in asks) {
                    asked += 1
                    saidAsRuled(role, was, ask)
                }
            }
        }
        assertEquals(Role.entries.size * (states.size + 1) * asks.size, asked)
    }

    @Test
    fun `a word that is no state of a part is never read as another`() {
        assertFailsWith<IllegalArgumentException> {
            changePart(
                "o",
                "Owner",
                "study",
                """{"access":"Open","people":[]}""",
                """{"person":"a","open":true}""",
                AT,
                accounts,
            )
        }
        assertFailsWith<IllegalArgumentException> {
            changePart("o", "Owner", "study", null, """{"to":{"access":"closed"}}""", AT, accounts)
        }
    }

    @Test
    fun `the subjects are judged by their rule and kept as it keeps them`() {
        val kept = """[{"id":"w","name":"معنى كلمة","about":""},{"id":"r","name":"التلاوة","about":"نطق أو وقف"}]"""
        val added = """[{"id":"w","name":"معنى كلمة","about":""},{"id":"r","name":"التلاوة","about":"نطق أو وقف"},
            {"id":null,"name":"  موضوع جديد ","about":" في  المعنى "}]"""
        assertNull(subjectsRefusal("Owner", kept, kept, added))
        assertEquals("NotForYourRole", subjectsRefusal("SeniorModerator", kept, kept, added))
        assertEquals("NeedsAccount", subjectsRefusal("Visitor", kept, kept, added))
        assertEquals("TooFew", subjectsRefusal("Owner", kept, kept, """[{"id":"w","name":"معنى كلمة","about":""}]"""))
        val other = """[{"id":"r","name":"التلاوة","about":"نطق أو وقف"},{"id":"w","name":"معنى كلمة","about":""}]"""
        assertEquals("ChangedElsewhere", subjectsRefusal("Owner", kept, other, added))
        val made = read(subjectsAsKept(added)).unsafeCast<Array<dynamic>>()
        assertContentEquals(arrayOf<String?>("w", "r", null), made.map { it.id.unsafeCast<String?>() }.toTypedArray())
        assertEquals("موضوع جديد", made[2].name.unsafeCast<String>())
        assertEquals("في المعنى", made[2].about.unsafeCast<String>())
    }

    @Test
    fun `the announcement line is judged by its rule and kept as it keeps it`() {
        assertNull(announcementRefusal("Owner", "بث جديد غدا", true))
        assertEquals("NotForYourRole", announcementRefusal("Moderator", "بث جديد غدا", true))
        assertEquals("HasALink", announcementRefusal("TopOwner", "انظر albayt.app", false))
        assertEquals("TooLong", announcementRefusal("Owner", "س".repeat(81), false))
        assertEquals("NothingToShow", announcementRefusal("Owner", " ", true))
        assertEquals("بث جديد غدا", announcementAsKept("  بث جديد\n غدا "))
    }

    @Test
    fun `sending the line is judged by its rule with nothing sent before and with another line sent`() {
        assertNull(tellingRefusal("Owner", "سطر", true, "سطر", null, 0.0, AT))
        assertEquals("NotForYourRole", tellingRefusal("Member", "سطر", true, "سطر", null, 0.0, AT))
        assertEquals("ChangedElsewhere", tellingRefusal("Owner", "سطر", true, "غيره", null, 0.0, AT))
        assertEquals("NotShown", tellingRefusal("Owner", "سطر", false, "سطر", null, 0.0, AT))
        assertEquals("ToldAlready", tellingRefusal("Owner", "سطر", true, "سطر", "سطر", 0.0, AT))
        assertEquals("TooSoon", tellingRefusal("Owner", "سطر", true, "سطر", "غيره", AT, AT + 1))
        assertNull(tellingRefusal("Owner", "سطر", true, "سطر", "غيره", AT, AT + 86_400_000))
    }

    private companion object {
        const val AT = 1_798_000_000_000.0
    }
}
