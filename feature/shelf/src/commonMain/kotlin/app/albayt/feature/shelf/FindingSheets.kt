package app.albayt.feature.shelf

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.MenuItem
import app.albayt.core.designsystem.component.MenuSheet
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.OpenFinding
import app.albayt.core.domain.RestingVerse
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.written
import app.albayt.core.model.AyahKey
import app.albayt.core.ui.keptDay
import app.albayt.feature.shelf.resources.Res
import app.albayt.feature.shelf.resources.shelf_delete_yes
import app.albayt.feature.shelf.resources.shelf_finding_copy
import app.albayt.feature.shelf.resources.shelf_finding_delete
import app.albayt.feature.shelf.resources.shelf_finding_delete_body
import app.albayt.feature.shelf.resources.shelf_finding_delete_title
import app.albayt.feature.shelf.resources.shelf_finding_lift
import app.albayt.feature.shelf.resources.shelf_finding_mean
import app.albayt.feature.shelf.resources.shelf_wording_back
import app.albayt.feature.shelf.resources.shelf_wordings
import org.jetbrains.compose.resources.stringResource

/** What opens over a finding's page ([FindingSheet]). */
@Composable
internal fun FindingSheets(
    state: FindingUiState,
    finding: OpenFinding,
    format: AppFormatter,
    onIntent: (FindingIntent) -> Unit,
    reducedMotion: Boolean,
) {
    val close = { onIntent(FindingIntent.Close) }
    val over = state.over
    val items = when (over) {
        FindingSheet.Menu -> findingMenu(onIntent)
        is FindingSheet.Ayah -> ayahMenu(over.key, onIntent)
        else -> null
    }
    MenuSheet(
        visible = items != null,
        // What the menu showed stays in it while it leaves.
        items = lastOf(items).orEmpty(),
        onDismiss = close,
        reducedMotion = reducedMotion,
    )
    Question(
        visible = over == FindingSheet.Delete,
        title = stringResource(Res.string.shelf_finding_delete_title),
        text = stringResource(Res.string.shelf_finding_delete_body),
        yes = stringResource(Res.string.shelf_delete_yes),
        onAnswer = { onIntent(if (it) FindingIntent.Delete else FindingIntent.Close) },
        reducedMotion = reducedMotion,
    )
    val wordings = lastOf(over as? FindingSheet.Wordings)
    ModalSheet(visible = over is FindingSheet.Wordings, onDismiss = close, reducedMotion = reducedMotion) {
        if (wordings != null) Wordings(wordings, finding, format, onIntent)
    }
    val words = lastOf(over as? FindingSheet.Words)
    ModalSheet(visible = over is FindingSheet.Words, onDismiss = close, reducedMotion = reducedMotion) {
        finding.ayahs.firstOrNull { it.verse.ayah.key == words?.key }?.let { MeantWord(it, onIntent) }
    }
}

@Composable
private fun findingMenu(onIntent: (FindingIntent) -> Unit): List<MenuItem> = listOf(
    MenuItem(null, stringResource(Res.string.shelf_finding_copy)) { onIntent(FindingIntent.Copy) },
    MenuItem(null, stringResource(Res.string.shelf_finding_delete)) {
        onIntent(FindingIntent.Open(FindingSheet.Delete))
    },
)

@Composable
private fun ayahMenu(key: AyahKey, onIntent: (FindingIntent) -> Unit): List<MenuItem> = listOf(
    MenuItem(null, stringResource(Res.string.shelf_finding_mean)) {
        onIntent(FindingIntent.Open(FindingSheet.Words(key)))
    },
    MenuItem(null, stringResource(Res.string.shelf_finding_lift)) { onIntent(FindingIntent.Lift(key)) },
)

/** The wordings the finding had, the last replaced first, each whole, with its day and the way to bring it back. */
@Composable
private fun Wordings(
    sheet: FindingSheet.Wordings,
    finding: OpenFinding,
    format: AppFormatter,
    onIntent: (FindingIntent) -> Unit,
) = Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
    SheetHead(stringResource(Res.string.shelf_wordings))
    finding.earlier.forEachIndexed { index, wording ->
        if (index > 0) Divider()
        Column {
            BasicText(
                format.written(wording.words),
                style = AppTheme.text.body.copy(color = AppTheme.colors.text),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    sheet.days[wording.id]?.let { keptDay(it, format) }.orEmpty(),
                    style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    stringResource(Res.string.shelf_wording_back),
                    { onIntent(FindingIntent.BringBack(wording)) },
                    kind = ButtonKind.Text,
                )
            }
        }
    }
}

/** The words of an ayah, one under another, and the one that is meant with its check: for whoever cannot press one. */
@Composable
private fun MeantWord(resting: RestingVerse, onIntent: (FindingIntent) -> Unit) =
    Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        SheetHead(stringResource(Res.string.shelf_finding_mean))
        RowList(inSheet = true) {
            val verse = resting.verse
            val words = verse.ayah.words.withIndex().filterNot { it.value.isAyahEnd }
            words.forEachIndexed { at, (place, word) ->
                if (at > 0) Divider()
                val meant = place in verse.highlighted
                ListRow(
                    title = word.text,
                    modifier = Modifier.semantics { selected = meant },
                    trailing = if (meant) RowTrailing.Check else RowTrailing.None,
                    onClick = { onIntent(FindingIntent.Mean(verse.ayah.key, place)) },
                )
            }
        }
    }
