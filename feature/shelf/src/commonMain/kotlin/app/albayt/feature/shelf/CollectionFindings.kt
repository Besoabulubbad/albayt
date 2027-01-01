package app.albayt.feature.shelf

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.FindingCard
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.OpenFinding
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.written
import app.albayt.core.ui.Plural
import app.albayt.core.ui.keptDay
import app.albayt.core.ui.pluralString
import app.albayt.feature.shelf.resources.Res
import app.albayt.feature.shelf.resources.shelf_empty_title
import app.albayt.feature.shelf.resources.shelf_finding_new
import app.albayt.feature.shelf.resources.shelf_finding_write
import app.albayt.feature.shelf.resources.shelf_rests_few
import app.albayt.feature.shelf.resources.shelf_rests_many
import app.albayt.feature.shelf.resources.shelf_rests_one
import app.albayt.feature.shelf.resources.shelf_rests_other
import app.albayt.feature.shelf.resources.shelf_rests_two
import app.albayt.feature.shelf.resources.shelf_rests_zero
import app.albayt.feature.shelf.resources.shelf_reworded_few
import app.albayt.feature.shelf.resources.shelf_reworded_many
import app.albayt.feature.shelf.resources.shelf_reworded_one
import app.albayt.feature.shelf.resources.shelf_reworded_other
import app.albayt.feature.shelf.resources.shelf_reworded_two
import app.albayt.feature.shelf.resources.shelf_reworded_zero
import org.jetbrains.compose.resources.stringResource

/**
 * «الخلاصات» (design v10 Q9c): what the person concluded, each on a card in their own words, the last changed first.
 * A finding with ayahs and no words yet shows what its field asks for.
 */
internal fun LazyListScope.findings(
    findings: List<FindingRow>,
    format: AppFormatter,
    onIntent: (CollectionIntent) -> Unit,
) {
    if (findings.isEmpty()) {
        item(key = "no-findings") {
            EmptyState(
                title = stringResource(Res.string.shelf_empty_title),
                body = stringResource(Res.string.shelf_finding_write),
                action = null,
                onAction = {},
            )
        }
    }
    items(findings, key = { "finding:${it.finding.id}" }, contentType = { "finding" }) { row ->
        val finding = row.finding
        FindingCard(
            words = finding.words.ifEmpty { null }?.let(format::written)
                ?: stringResource(Res.string.shelf_finding_write),
            about = format.parts(
                listOfNotNull(
                    restsOn(finding.ayahs, format),
                    keptDay(row.day, format),
                    reworded(finding.wordings, format).takeIf { finding.wordings > 0 },
                ),
            ),
            onClick = { onIntent(CollectionIntent.OpenFinding(finding.id)) },
            modifier = Modifier.padding(start = Space.screenGutter, end = Space.screenGutter, bottom = Space.cardGap),
        )
    }
}

/** «خلاصة جديدة», which stays at the page's foot however long the list is. */
@Composable
internal fun NewFinding(onIntent: (CollectionIntent) -> Unit) = Button(
    stringResource(Res.string.shelf_finding_new),
    { onIntent(CollectionIntent.NewFinding) },
    Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter, vertical = Space.s8),
    icon = AppIcon.Add,
)

/** «لم تُسند إلى آية بعد»، «تستند إلى آيتين»، «تستند إلى ٣ آيات». */
@Composable
private fun restsOn(ayahs: Int, format: AppFormatter): String = pluralString(RestsOn, ayahs, format.digits(ayahs))

/** «عُدّلت مرة»، «عُدّلت مرتين»، «عُدّلت ٣ مرات». */
@Composable
private fun reworded(times: Int, format: AppFormatter): String = pluralString(Reworded, times, format.digits(times))

private val RestsOn = Plural(
    Res.string.shelf_rests_zero,
    Res.string.shelf_rests_one,
    Res.string.shelf_rests_two,
    Res.string.shelf_rests_few,
    Res.string.shelf_rests_many,
    Res.string.shelf_rests_other,
)

private val Reworded = Plural(
    Res.string.shelf_reworded_zero,
    Res.string.shelf_reworded_one,
    Res.string.shelf_reworded_two,
    Res.string.shelf_reworded_few,
    Res.string.shelf_reworded_many,
    Res.string.shelf_reworded_other,
)
