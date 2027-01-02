package app.albayt.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.LiveBlocks
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.NoteField
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.live.AnnouncementRefusal
import app.albayt.core.live.AnnouncementRules
import app.albayt.core.live.TellingRefusal
import app.albayt.core.localization.AppFormatter
import app.albayt.core.model.Reciter
import app.albayt.core.ui.said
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
import app.albayt.feature.account.resources.air_station_now
import app.albayt.feature.account.resources.air_stations
import app.albayt.feature.account.resources.air_stations_note
import app.albayt.feature.account.resources.air_tell
import app.albayt.feature.account.resources.air_tell_changed
import app.albayt.feature.account.resources.air_tell_failed
import app.albayt.feature.account.resources.air_tell_hidden
import app.albayt.feature.account.resources.air_tell_next
import app.albayt.feature.account.resources.air_tell_next_today
import app.albayt.feature.account.resources.air_tell_soon
import app.albayt.feature.account.resources.air_tell_text
import app.albayt.feature.account.resources.air_tell_title
import app.albayt.feature.account.resources.air_tell_yes
import app.albayt.feature.account.resources.air_telling
import app.albayt.feature.account.resources.air_title
import app.albayt.feature.account.resources.air_told
import app.albayt.feature.account.resources.air_told_at
import app.albayt.feature.account.resources.name_save
import app.albayt.feature.account.resources.name_saving
import app.albayt.feature.account.resources.settings_off
import app.albayt.feature.account.resources.settings_on
import app.albayt.feature.account.resources.take_no
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * «الإذاعة والإعلان», stateless (design v10 O8; docs/specs/screens/account.md).
 *
 * - **«محطات الإذاعة»** is the one station there is, with nothing to press: a station is a release (ADR 0052), so the
 *   board's «أضف» and its chevron wait for a second one, and a line says where stations come from.
 * - **«سطر الإعلان»:** the switch «أظهر السطر», the field, what the line may be with its count, and «احفظ» once the
 *   words differ from those kept. The switch takes the words in the field with it. A line under them says whom it
 *   reaches.
 * - **«أرسله إشعارًا»** is there while the line is shown and was not sent: one question, then it is on the phones of
 *   everyone signed in. A line that was sent says so in its place.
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
                Reciter.entries.forEachIndexed { index, reciter ->
                    if (index > 0) Divider()
                    ListRow(
                        title = reciter.said(),
                        subtitle = stringResource(Res.string.air_station_now),
                        icon = AppIcon.OnAir,
                    )
                }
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
    TellSheet(state.asking && state.closed == null, onIntent, reducedMotion)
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
    Telling(state, onIntent, reducedMotion)
}

/** The line as a notification: the act, what became of it, and that it was sent. */
@Composable
private fun Telling(state: AirUiState, onIntent: (AirIntent) -> Unit, reducedMotion: Boolean) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter)) {
        Working(Res.string.air_telling, state.telling, reducedMotion)
        Failure(Res.string.air_tell_failed, state.tellFailed) { onIntent(AirIntent.TellNow) }
        if (state.tellable) {
            Button(
                text = stringResource(Res.string.air_tell),
                onClick = { onIntent(AirIntent.Tell) },
                modifier = Modifier.fillMaxWidth().padding(top = Space.s8),
                kind = ButtonKind.Secondary,
                icon = AppIcon.Reminders,
                enabled = state.mayTell,
            )
        }
    }
    val format = formatter()
    val said = when {
        state.tellRefused != null -> stringResource(state.tellRefused.words())
        state.told && state.lastSent != null ->
            stringResource(Res.string.air_told_at, state.lastSent.inOneBreath(format))
        state.told -> stringResource(Res.string.air_told)
        state.tellable -> state.nextFrom?.let { next ->
            val today = next.day == next.today
            val words = if (today) Res.string.air_tell_next_today else Res.string.air_tell_next
            stringResource(words, format.clock(next.time.hour, next.time.minute))
        }
        else -> null
    }
    if (said != null) {
        Caption(
            said,
            Modifier.padding(top = Space.s4).semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

/** «اليوم ٩:٤١ ص», «أمس ٧:٠٥ م», and of an older day the day alone. */
@Composable
private fun ChangeTime.inOneBreath(format: AppFormatter): String =
    if (recent) "${dayWords(format)} ${format.clock(time.hour, time.minute)}" else dayWords(format)

/** The one question before the line is sent: whom it reaches, and that it is not taken back. */
@Composable
private fun TellSheet(visible: Boolean, onIntent: (AirIntent) -> Unit, reducedMotion: Boolean) = ModalSheet(
    visible = visible,
    onDismiss = { onIntent(AirIntent.CloseTelling) },
    reducedMotion = reducedMotion,
    actions = {
        Column(Modifier.padding(top = Space.s4), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
            Button(
                stringResource(Res.string.air_tell_yes),
                { onIntent(AirIntent.TellNow) },
                Modifier.fillMaxWidth(),
            )
            Button(
                stringResource(Res.string.take_no),
                { onIntent(AirIntent.CloseTelling) },
                Modifier.fillMaxWidth(),
                ButtonKind.Secondary,
            )
        }
    },
) {
    SheetText(
        title = stringResource(Res.string.air_tell_title),
        text = stringResource(Res.string.air_tell_text),
    )
}

/** Why the line was not sent, in one sentence; the two of a role close the page instead. */
private fun TellingRefusal.words(): StringResource = when (this) {
    TellingRefusal.TooSoon -> Res.string.air_tell_soon
    TellingRefusal.NotShown -> Res.string.air_tell_hidden
    TellingRefusal.ToldAlready -> Res.string.air_told
    TellingRefusal.ChangedElsewhere, TellingRefusal.NeedsAccount, TellingRefusal.NotForYourRole,
    -> Res.string.air_tell_changed
}

/** Why the line would not be kept, in one sentence; the two of a role close the page instead. */
private fun AnnouncementRefusal.words(): StringResource = when (this) {
    AnnouncementRefusal.HasALink -> Res.string.air_refused_link
    AnnouncementRefusal.TooLong -> Res.string.air_refused_long
    AnnouncementRefusal.NothingToShow -> Res.string.air_refused_empty
    AnnouncementRefusal.NeedsAccount, AnnouncementRefusal.NotForYourRole -> Res.string.air_refused_empty
}
