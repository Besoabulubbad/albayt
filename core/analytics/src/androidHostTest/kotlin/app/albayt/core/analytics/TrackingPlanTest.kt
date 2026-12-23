package app.albayt.core.analytics

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The code and docs/analytics/tracking-plan.md say the same thing, in both directions (ADR 0008, ADR 0039): what the
 * code can send is in the plan, and what the plan lists the code can send. Runs on the JVM.
 */
class TrackingPlanTest {

    private val plan = generateSequence(File("").absoluteFile) { it.parentFile }
        .map { File(it, "docs/analytics/tracking-plan.md") }
        .first { it.exists() }
        .readText()

    /** One row of "Parameter values": a parameter, the events that carry it, and the codes in backticks. */
    private data class Row(val parameter: String, val events: List<String>, val values: Set<String>)

    private val rows: List<Row> = section("## Parameter values").lines().filter { it.startsWith("| `") }.map { row ->
        val cells = row.split("|").map(String::trim)
        Row(
            parameter = ticked(cells[PARAMETER]).single(),
            events = ticked(cells[EVENTS]),
            // `screen_name` in a values cell names the other row's codes; it is not a code itself.
            values = ticked(cells[VALUES]).toSet() - "screen_name",
        )
    }

    @Test
    fun `every event and parameter in code is in the plan's questions`() {
        val questions = questions()
        val missing = allEvents.flatMap { listOf(it.name) + it.params.keys }.distinct()
            .filterNot { "`$it`" in questions || (it == "query" && "`query`" in plan) }
        assertTrue(missing.isEmpty(), "Not in the plan's questions: $missing")
    }

    @Test
    fun `every event the plan's questions name exists in code`() {
        val known = allEvents.flatMap { listOf(it.name) + it.params.keys }.toSet() + ticked(section(FIREBASE_OWN))
        val unknown = ticked(questions()).distinct() - known
        assertTrue(unknown.isEmpty(), "The plan's questions name what the code cannot send: $unknown")
    }

    @Test
    fun `each coded parameter has the same values in code and in the plan, event by event`() {
        val problems = codedValues.mapNotNull { (event, parameter, codes) ->
            val row = rows.firstOrNull { it.parameter == parameter && event in it.events }
            when {
                row == null -> "$event.$parameter has no row in the plan"
                row.values != codes.toSet() -> "$event.$parameter: plan ${row.values}, code $codes"
                else -> null
            }
        }
        assertTrue(problems.isEmpty(), problems.joinToString("\n"))
    }

    @Test
    fun `each row of the plan's values is a parameter the code sends on that event`() {
        val sent = allEvents.groupBy({ it.name }, { it.params.keys }).mapValues { (_, keys) -> keys.flatten().toSet() }
        val coded = codedValues.map { (event, parameter, _) -> event to parameter }.toSet()
        val problems = rows.flatMap { row ->
            row.events.mapNotNull { event ->
                when {
                    row.parameter !in sent[event].orEmpty() -> "$event does not send ${row.parameter}"
                    (event to row.parameter) !in coded && row.parameter != "query" ->
                        "$event.${row.parameter} is in the plan but its codes are not checked"
                    else -> null
                }
            }
        }
        assertTrue(problems.isEmpty(), problems.joinToString("\n"))
    }

    @Test
    fun `the user properties are the same in code and in the plan`() {
        val listed = section("## User properties").lines().filter { it.startsWith("| `") }
            .map { ticked(it.split("|")[PARAMETER]).single() }
        assertEquals(UserProperty.keys, listed)
    }

    /** From [heading] to the next heading of the same level. */
    private fun section(heading: String): String {
        assertTrue(heading in plan, "The plan has no section $heading")
        return plan.substringAfter(heading).substringBefore("\n## ")
    }

    /** The rows of the questions table only: the notes under it name values, which are checked by their own rows. */
    private fun questions(): String =
        section("## Questions and the events that answer them").lines().filter { it.startsWith("| Q") }
            .joinToString("\n")

    private fun ticked(text: String): List<String> =
        Regex("`([a-z0-9_+-]+)`").findAll(text).map { it.groupValues[1] }.toList()

    private companion object {
        const val PARAMETER = 1
        const val EVENTS = 2
        const val VALUES = 3
        const val FIREBASE_OWN = "## What Firebase adds by itself"
    }
}
