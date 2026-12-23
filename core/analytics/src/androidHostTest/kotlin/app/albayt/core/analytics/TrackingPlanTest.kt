package app.albayt.core.analytics

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** Every event and parameter in code is written in docs/analytics/tracking-plan.md (ADR 0008). Runs on the JVM. */
class TrackingPlanTest {

    private val plan = generateSequence(File("").absoluteFile) { it.parentFile }
        .map { File(it, "docs/analytics/tracking-plan.md") }
        .first { it.exists() }
        .readText()

    @Test
    fun `every event and parameter appears in the tracking plan`() {
        val missing = allEvents.flatMap { event ->
            listOf(event.name) + event.params.keys
        }.distinct().filterNot { "`$it`" in plan }
        assertTrue(missing.isEmpty(), "Not in docs/analytics/tracking-plan.md: $missing")
    }

    /**
     * Every value the code can send is listed for its parameter in the plan's "Parameter values" table, so a new
     * code (say a new search step) cannot ship without the plan. One entry per code enum: add new enums here.
     */
    @Test
    fun `every coded value appears in the plan's parameter values`() {
        val allowed = parameterValues()
        val codes: List<Pair<String, List<String>>> = listOf(
            "screen_name" to ScreenName.entries.map { it.code },
            "surface" to Surface.entries.map { it.code },
            "minutes_bucket" to MinutesBucket.entries.map { it.code },
            "mode" to PlayMode.entries.map { it.code } + ThemeMode.entries.map { it.code },
            "reciter" to Reciter.entries.map { it.code },
            "kind" to AudioErrorKind.entries.map { it.code } + SearchKind.entries.map { it.code } +
                SaveKind.entries.map { it.code } + ModeratorMessageKind.entries.map { it.code },
            "step" to SearchStepCode.entries.map { it.code } + ChipStep.entries.map { it.code } +
                ComposeStep.entries.map { it.code },
            "direction" to ChipDirection.entries.map { it.code },
            "match" to MatchCode.entries.map { it.code },
            "forms" to FormsCode.entries.map { it.code },
            "via" to PickerVia.entries.map { it.code },
            "target" to Target.entries.map { it.code } + ShareTarget.entries.map { it.code },
            "results_bucket" to ResultsBucket.entries.map { it.code },
            "terms" to TermsBucket.entries.map { it.code },
            "from" to SearchFrom.entries.map { it.code } + SaveFrom.entries.map { it.code } +
                ComposeFrom.entries.map { it.code } + LiveFrom.entries.map { it.code } +
                StudyFrom.entries.map { it.code } + AyahSheetFrom.entries.map { it.code },
            "rank" to RankBucket.entries.map { it.code },
            "count" to CountBucket.entries.map { it.code },
            "type" to PostType.entries.map { it.code },
            "category" to NotificationCategory.entries.map { it.code },
            "source" to LocationSource.entries.map { it.code } + MediaSource.entries.map { it.code },
            "which" to Reminder.entries.map { it.code },
            "tool" to StudyTool.entries.map { it.code },
            "tab" to Tab.entries.map { it.code },
            "card" to DhikrCard.entries.map { it.code },
            "action" to AyahAction.entries.map { it.code } + MediaAction.entries.map { it.code },
            "value" to PlayScope.entries.map { it.code } + SleepTimer.entries.map { it.code },
            "widget" to Widget.entries.map { it.code },
            "link" to WidgetLink.entries.map { it.code },
            "reason" to SignInReason.entries.map { it.code },
            "result" to SignInResult.entries.map { it.code },
            "task" to CoreTask.entries.map { it.code },
            "seconds" to SecondsBucket.entries.map { it.code },
            "taps" to TapsBucket.entries.map { it.code },
            "outcome" to TaskOutcome.entries.map { it.code },
            "score" to EaseScore.entries.map { it.code },
        )
        val missing = codes.flatMap { (parameter, values) ->
            val listed = allowed[parameter].orEmpty()
            values.filterNot { it in listed }.map { "$parameter = $it" }
        }
        assertTrue(missing.isEmpty(), "Values not in the plan's parameter table: $missing")
    }

    /** parameter → every word in the value cells of its rows in "## Parameter values". */
    private fun parameterValues(): Map<String, Set<String>> {
        val table = plan.substringAfter("## Parameter values").substringBefore("\n## ")
        val result = HashMap<String, MutableSet<String>>()
        table.lines().filter { it.startsWith("| `") }.forEach { row ->
            val cells = row.split("|").map(String::trim)
            val parameters = Regex("`([a-z_]+)`").findAll(cells[1]).map { it.groupValues[1] }
            val words = cells.drop(3).joinToString(" ").replace("`", " ")
                .split(Regex("[\\s,;:()«»]+")).filter { it.isNotEmpty() }
            parameters.forEach { result.getOrPut(it) { mutableSetOf() }.addAll(words) }
        }
        return result
    }

    @Test
    fun `every user property appears in the tracking plan`() {
        val missing = UserProperty.entries.map { it.key }.filterNot { "`$it`" in plan }
        assertTrue(missing.isEmpty(), "User properties not in the plan: $missing")
    }
}
