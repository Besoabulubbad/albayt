package app.albayt.feature.live

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.LocalReducedMotion
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.ReportRow
import app.albayt.core.designsystem.component.SheetListHead
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.component.SystemLine
import app.albayt.core.designsystem.component.ToolAct
import app.albayt.core.designsystem.component.lastOf
import app.albayt.core.localization.AppFormatter
import app.albayt.core.ui.Plural
import app.albayt.core.ui.pluralString
import app.albayt.feature.live.resources.Res
import app.albayt.feature.live.resources.live_person_unnamed
import app.albayt.feature.live.resources.live_report_act_said
import app.albayt.feature.live.resources.live_report_delete
import app.albayt.feature.live.resources.live_report_hidden
import app.albayt.feature.live.resources.live_report_keep
import app.albayt.feature.live.resources.live_report_nothing
import app.albayt.feature.live.resources.live_report_person
import app.albayt.feature.live.resources.live_report_remove
import app.albayt.feature.live.resources.live_report_stop
import app.albayt.feature.live.resources.live_reports
import app.albayt.feature.live.resources.live_reports_few
import app.albayt.feature.live.resources.live_reports_many
import app.albayt.feature.live.resources.live_reports_none
import app.albayt.feature.live.resources.live_reports_one
import app.albayt.feature.live.resources.live_reports_other
import app.albayt.feature.live.resources.live_reports_two
import app.albayt.feature.live.resources.recite_remove_no
import app.albayt.feature.live.resources.recite_remove_note
import app.albayt.feature.live.resources.recite_remove_title
import app.albayt.feature.live.resources.recite_remove_yes
import org.jetbrains.compose.resources.stringResource

/** The flag with how many wait (M1), which opens [ReportedSheet]; null while nothing was reported. */
@Composable
internal fun flagOf(tools: ToolsAre, enabled: Boolean, format: AppFormatter, does: (ToolIntent) -> Unit): ToolAct? {
    val waits = tools.reports.size.takeIf { it > 0 } ?: return null
    val count = format.digits(waits)
    val said = format.parts(stringResource(Res.string.live_reports), count)
    return ToolAct(count, said, { does(ReportsIntent.Open) }.takeIf { enabled })
}

/**
 * M7: what was reported, a row each, with what one press does about it. Who reported is nowhere in it: the service
 * sends how many. Removing somebody is asked once more in the same sheet, as it is wherever it is done; and what is
 * said of a press stands over the sheet, as over the stage's.
 */
@Composable
internal fun ReportedSheet(
    state: LiveUiState,
    format: AppFormatter,
    onIntent: (LiveIntent) -> Unit,
    still: Boolean,
) {
    val page = state.page as? LivePage.OnAir
    val isOpen = page != null && state.tools?.reportsSheet != null
    // What it showed stays in it while it leaves, each row in its place.
    val tools = lastOf(state.tools?.takeIf { isOpen })
    val removing = tools?.reportsSheet?.removing
    val enabled = page?.takesPresses == true
    val does = { act: ReportsIntent -> onIntent(LiveIntent.Tool(act)) }
    ModalSheet(
        visible = isOpen,
        onDismiss = { does(if (removing == null) ReportsIntent.Close else ReportsIntent.DoNotRemove) },
        reducedMotion = still || LocalReducedMotion.current,
        actions = {
            if (removing != null) {
                TwoAnswers(
                    stay = stringResource(Res.string.recite_remove_no),
                    go = stringResource(Res.string.recite_remove_yes),
                    enabled = enabled,
                    onStay = { does(ReportsIntent.DoNotRemove) },
                    onGo = { does(ReportsIntent.Judge(removing.about, ReportAct.Remove)) },
                )
            }
        },
    ) {
        if (tools == null) return@ModalSheet
        if (removing != null) {
            SheetText(
                title = stringResource(Res.string.recite_remove_title),
                text = format.parts(nameOf(removing.by), stringResource(Res.string.recite_remove_note)),
            )
            return@ModalSheet
        }
        Column {
            SheetListHead(stringResource(Res.string.live_reports))
            tools.reports.forEachIndexed { index, report ->
                if (index > 0) Divider()
                Reported(report, format, enabled) { act -> does(ReportsIntent.Judge(report.about, act)) }
            }
        }
        if (tools.reports.isEmpty()) SystemLine(stringResource(Res.string.live_reports_none))
    }
}

@Composable
private fun Reported(report: ReportIs, format: AppFormatter, enabled: Boolean, does: (ReportAct) -> Unit) {
    val name = nameOf(report.by)
    val ofAPerson = report.words == null
    val tag = listOfNotNull(
        pluralString(REPORTS, report.reports, format.digits(report.reports)),
        stringResource(Res.string.live_report_hidden).takeIf { report.hidden },
        stringResource(Res.string.live_report_person).takeIf { ofAPerson },
    )
    ReportRow(
        name = name,
        tag = format.parts(tag),
        acts = report.acts.map { act ->
            val label = act.words(ofAPerson)
            ToolAct(
                label,
                stringResource(Res.string.live_report_act_said, label, format.isolate(name)),
                { does(act) }.takeIf { enabled && !report.busy },
                danger = act == ReportAct.Remove,
            )
        },
        words = report.words,
        picture = report.by.picture,
        role = report.by.part.role(),
    )
}

/** What each button of a row says. Of a person nothing is hidden and nothing is kept: the first is «أغلق البلاغ». */
@Composable
private fun ReportAct.words(ofAPerson: Boolean): String = stringResource(
    when (this) {
        ReportAct.Keep -> if (ofAPerson) Res.string.live_report_nothing else Res.string.live_report_keep
        ReportAct.Delete -> Res.string.live_report_delete
        ReportAct.StopWriting -> Res.string.live_report_stop
        ReportAct.Remove -> Res.string.live_report_remove
    },
)

@Composable
private fun nameOf(writer: Writer): String =
    writer.name?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.live_person_unnamed)

/** «٣ بلاغات». */
private val REPORTS = Plural(
    zero = Res.string.live_reports_other,
    one = Res.string.live_reports_one,
    two = Res.string.live_reports_two,
    few = Res.string.live_reports_few,
    many = Res.string.live_reports_many,
    other = Res.string.live_reports_other,
)
