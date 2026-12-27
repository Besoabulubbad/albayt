package app.albayt.feature.account

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.LiveBlocks
import app.albayt.core.designsystem.component.NoteField
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.live.AnnouncementRefusal
import app.albayt.core.live.AnnouncementRules
import app.albayt.feature.account.resources.Res
import app.albayt.feature.account.resources.account_save_failed
import app.albayt.feature.account.resources.air_line
import app.albayt.feature.account.resources.air_note
import app.albayt.feature.account.resources.air_placeholder
import app.albayt.feature.account.resources.air_reaches
import app.albayt.feature.account.resources.air_refused_empty
import app.albayt.feature.account.resources.air_refused_link
import app.albayt.feature.account.resources.air_refused_long
import app.albayt.feature.account.resources.air_show
import app.albayt.feature.account.resources.air_station
import app.albayt.feature.account.resources.air_station_now
import app.albayt.feature.account.resources.air_stations
import app.albayt.feature.account.resources.air_stations_note
import app.albayt.feature.account.resources.air_title
import app.albayt.feature.account.resources.name_save
import app.albayt.feature.account.resources.name_saving
import app.albayt.feature.account.resources.settings_off
import app.albayt.feature.account.resources.settings_on
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * «الإذاعة والإعلان», stateless (design v10 O8; docs/specs/screens/account.md).
 *
 * - **«محطات الإذاعة»** is the one station there is, with nothing to press: a station is a release (ADR 0052), so the
 *   board's «أضف» and its chevron wait for a second one, and a line says where stations come from.
 * - **«سطر الإعلان»:** the switch «أظهر السطر», the field, what the line may be with its count, and «احفظ» once the
 *   words differ from those kept. The switch takes the words in the field with it. A line under them says whom it
 *   reaches today, and that no notification brings it.
 * - **While it is on its way** a line says so. A refusal is said under the field in the rules' own reason; a failure
 *   in its cause's line with «أعد المحاولة», and the words stay in the field.
 */
@Composable
fun AirScreen(
    state: AirUiState,
    onIntent: (AirIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    HousePage(stringResource(Res.string.air_title), state.closed, { onIntent(AirIntent.Back) }, modifier) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.s24)) {
            SectionHeader(stringResource(Res.string.air_stations), Modifier.sectionSpace())
            RowList {
                ListRow(
                    title = stringResource(Res.string.air_station),
                    subtitle = stringResource(Res.string.air_station_now),
                    icon = AppIcon.OnAir,
                )
            }
            Caption(stringResource(Res.string.air_stations_note), Modifier.padding(top = Space.s4))
            SectionHeader(stringResource(Res.string.air_line), Modifier.sectionSpace())
            KnownOrAsked(
                fetching = state.fetching,
                known = state.kept != null,
                onRetry = { onIntent(AirIntent.Retry) },
                blocks = { LiveBlocks() },
            ) { Line(state, onIntent, reducedMotion) }
        }
    }
}

@Composable
private fun Line(state: AirUiState, onIntent: (AirIntent) -> Unit, reducedMotion: Boolean) {
    val format = formatter()
    // A link is said as it is typed; words that are missing, once they are asked to be shown.
    val refused = state.refused ?: state.wouldRefuse.takeIf { it == AnnouncementRefusal.HasALink || state.changed }
    RowList(Modifier.padding(bottom = Space.s8)) {
        ListRow(
            title = stringResource(Res.string.air_show),
            trailing = RowTrailing.Toggle(
                checked = state.shown,
                onCheckedChange = { onIntent(AirIntent.Show(it)) },
                onLabel = stringResource(Res.string.settings_on),
                offLabel = stringResource(Res.string.settings_off),
            ),
        )
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter)) {
        NoteField(
            value = state.text,
            onValueChange = { onIntent(AirIntent.Typed(it)) },
            placeholder = stringResource(Res.string.air_placeholder),
            note = refused?.let { stringResource(it.words()) }
                ?: stringResource(Res.string.air_note, format.digits(AnnouncementRules.LONGEST)),
            refusing = refused != null,
            count = count(state.text.length, AnnouncementRules.LONGEST, format),
            oneLine = true,
            onDone = { onIntent(AirIntent.Save) },
        )
        Working(Res.string.name_saving, state.saving, reducedMotion)
        Failure(Res.string.account_save_failed, state.failed) { onIntent(AirIntent.RetryChange) }
        if (state.changed) {
            Button(
                text = stringResource(Res.string.name_save),
                onClick = { onIntent(AirIntent.Save) },
                modifier = Modifier.fillMaxWidth().padding(top = Space.s8),
                enabled = state.maySave,
            )
        }
    }
    Caption(stringResource(Res.string.air_reaches), Modifier.padding(top = Space.s8))
}

/** Why the line would not be kept, in one sentence; the two of a role close the page instead. */
private fun AnnouncementRefusal.words(): StringResource = when (this) {
    AnnouncementRefusal.HasALink -> Res.string.air_refused_link
    AnnouncementRefusal.TooLong -> Res.string.air_refused_long
    AnnouncementRefusal.NothingToShow -> Res.string.air_refused_empty
    AnnouncementRefusal.NeedsAccount, AnnouncementRefusal.NotForYourRole -> Res.string.air_refused_empty
}
