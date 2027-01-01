package app.albayt.feature.study

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.written
import app.albayt.core.ui.inSections
import app.albayt.core.ui.keptDay
import app.albayt.feature.study.resources.Res
import app.albayt.feature.study.resources.study_finding_unwritten
import app.albayt.feature.study.resources.study_mine_empty
import app.albayt.feature.study.resources.study_mine_empty_title
import app.albayt.feature.study.resources.study_mine_findings
import app.albayt.feature.study.resources.study_mine_note
import app.albayt.feature.study.resources.study_mine_studies
import app.albayt.feature.study.resources.study_note
import app.albayt.feature.study.resources.study_study_named
import org.jetbrains.compose.resources.stringResource

/**
 * «في دراساتي» (design v10 Q8c): everything the person wrote or kept about the ayah, each row opening its own page: the
 * note on it, the studies that hold it with the sections it stands in, and the findings that rest on it. Under [over],
 * with nothing kept, what would stand here.
 */
@Composable
internal fun Mine(
    mine: AyahMine?,
    over: @Composable () -> Unit,
    format: AppFormatter,
    onIntent: (AyahStudyIntent) -> Unit,
) = Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = Space.s16)) {
    over()
    val kept = mine?.kept ?: return@Column
    if (kept.isEmpty) {
        EmptyState(
            title = stringResource(Res.string.study_mine_empty_title),
            body = stringResource(Res.string.study_mine_empty),
            action = null,
            onAction = {},
        )
    }
    kept.note?.let { note ->
        Heading(stringResource(Res.string.study_mine_note))
        RowList {
            ListRow(
                title = stringResource(Res.string.study_note),
                subtitle = format.written(note),
                icon = AppIcon.Note,
                trailing = RowTrailing.Chevron,
                onClick = { onIntent(AyahStudyIntent.OpenNote) },
            )
        }
    }
    if (kept.studies.isNotEmpty()) {
        Heading(stringResource(Res.string.study_mine_studies))
        RowList {
            kept.studies.forEachIndexed { index, study ->
                if (index > 0) Divider()
                ListRow(
                    title = format.written(study.name),
                    subtitle = inSections(study.sections.map(format::written), format),
                    icon = AppIcon.Collection,
                    trailing = RowTrailing.Chevron,
                    onClick = { onIntent(AyahStudyIntent.OpenStudy(study.id)) },
                )
            }
        }
    }
    if (kept.findings.isNotEmpty()) {
        Heading(stringResource(Res.string.study_mine_findings))
        RowList {
            kept.findings.forEachIndexed { index, finding ->
                if (index > 0) Divider()
                val study = stringResource(Res.string.study_study_named, format.written(finding.study))
                ListRow(
                    title = finding.words.ifEmpty { null }?.let(format::written)
                        ?: stringResource(Res.string.study_finding_unwritten),
                    subtitle = format.parts(
                        listOfNotNull(study, mine.days[finding.id]?.let { keptDay(it, format) }),
                    ),
                    icon = AppIcon.Finding,
                    trailing = RowTrailing.Chevron,
                    onClick = { onIntent(AyahStudyIntent.OpenFinding(finding.studyId, finding.id)) },
                )
            }
        }
    }
}

@Composable
private fun Heading(text: String) = SectionHeader(text, Modifier.padding(top = Space.s8, bottom = Space.s6))
