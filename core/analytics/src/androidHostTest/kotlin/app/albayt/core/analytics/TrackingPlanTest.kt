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
            // A screen's `from` is also any screen_name; those codes are checked on the line above.
            "from" to Entry.entries.map { it.code } + SearchFrom.entries.map { it.code } +
                AudioFrom.entries.map { it.code } + RadioFrom.entries.map { it.code } +
                CollectionFrom.entries.map { it.code } + ShowFrom.entries.map { it.code },
            "tab" to IndexTabCode.entries.map { it.code } + StudyTabCode.entries.map { it.code },
            "kind" to SearchKind.entries.map { it.code } + ShelfItemKind.entries.map { it.code } +
                AudioErrorKind.entries.map { it.code } + FeedbackKind.entries.map { it.code },
            "step" to SearchStepCode.entries.map { it.code } + PermissionStep.entries.map { it.code },
            "results_bucket" to ResultsBucket.entries.map { it.code },
            "rank" to RankBucket.entries.map { it.code },
            "option" to SearchOptionCode.entries.map { it.code },
            "count" to SelectionCount.entries.map { it.code } + CountBucket.entries.map { it.code },
            "action" to AyahAction.entries.map { it.code } + MediaAction.entries.map { it.code } +
                LiveCardAction.entries.map { it.code } + HandAction.entries.map { it.code } +
                MessageAction.entries.map { it.code } + ModeratorAction.entries.map { it.code },
            "mode" to ReaderModeCode.entries.map { it.code } + PlayMode.entries.map { it.code } +
                LiveMode.entries.map { it.code },
            "target" to StudyTarget.entries.map { it.code },
            "filter" to ShelfFilterCode.entries.map { it.code },
            "minutes_bucket" to MinutesBucket.entries.map { it.code },
            "pages_bucket" to PagesBucket.entries.map { it.code },
            "reason" to StopReason.entries.map { it.code } + LeaveReason.entries.map { it.code } +
                SignInReason.entries.map { it.code },
            "source" to MediaSource.entries.map { it.code },
            "what" to DownloadWhat.entries.map { it.code },
            "result" to DownloadResult.entries.map { it.code } + CheckResult.entries.map { it.code } +
                SignInOutcome.entries.map { it.code },
            "provider" to Provider.entries.map { it.code },
            "role" to LiveRole.entries.map { it.code },
            "how" to ReturnHow.entries.map { it.code } + CityHow.entries.map { it.code },
            "portion" to Portion.entries.map { it.code },
            "timing" to Timing.entries.map { it.code },
            "repeat" to Repeat.entries.map { it.code },
            "line" to CheckLine.entries.map { it.code },
            "to" to LiveStateCode.entries.map { it.code },
            "setting" to Setting.entries.map { it.code },
            "value" to SettingValue.entries.map { it.code },
            "category" to NotificationCategory.entries.map { it.code },
            "widget" to WidgetCode.entries.map { it.code },
            "link" to WidgetLink.entries.map { it.code },
            "shortcut" to ShortcutCode.entries.map { it.code },
            "permission" to PermissionCode.entries.map { it.code },
            "answer" to PermissionAnswerCode.entries.map { it.code },
            "state" to ScreenStateCode.entries.map { it.code },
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
