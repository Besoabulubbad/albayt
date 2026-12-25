package app.albayt.feature.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import app.albayt.core.common.Cause
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.SegmentedControl
import app.albayt.core.designsystem.component.StepSlider
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import app.albayt.core.domain.Appearance
import app.albayt.core.domain.Look
import app.albayt.core.domain.TextSteps
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.MonthCount
import app.albayt.core.model.TextForm
import app.albayt.core.platform.UpdateFailure
import app.albayt.core.platform.UpdateState
import app.albayt.core.ui.lines
import app.albayt.feature.account.resources.Res
import app.albayt.feature.account.resources.account_back
import app.albayt.feature.account.resources.early_versions
import app.albayt.feature.account.resources.early_versions_text
import app.albayt.feature.account.resources.keep_title
import app.albayt.feature.account.resources.settings_appearance
import app.albayt.feature.account.resources.settings_appearance_dark
import app.albayt.feature.account.resources.settings_appearance_light
import app.albayt.feature.account.resources.settings_appearance_system
import app.albayt.feature.account.resources.settings_form
import app.albayt.feature.account.resources.settings_form_about
import app.albayt.feature.account.resources.settings_form_bare
import app.albayt.feature.account.resources.settings_form_marked
import app.albayt.feature.account.resources.settings_form_printed
import app.albayt.feature.account.resources.settings_keep_about
import app.albayt.feature.account.resources.settings_month
import app.albayt.feature.account.resources.settings_month_crescent
import app.albayt.feature.account.resources.settings_month_crescent_about
import app.albayt.feature.account.resources.settings_month_full
import app.albayt.feature.account.resources.settings_month_full_about
import app.albayt.feature.account.resources.settings_month_names
import app.albayt.feature.account.resources.settings_off
import app.albayt.feature.account.resources.settings_on
import app.albayt.feature.account.resources.settings_privacy
import app.albayt.feature.account.resources.settings_reminders
import app.albayt.feature.account.resources.settings_reminders_moon
import app.albayt.feature.account.resources.settings_reminders_moon_about
import app.albayt.feature.account.resources.settings_text_size
import app.albayt.feature.account.resources.settings_text_size_note
import app.albayt.feature.account.resources.settings_text_size_phone_large
import app.albayt.feature.account.resources.settings_title
import app.albayt.feature.account.resources.settings_update
import app.albayt.feature.account.resources.update_available
import app.albayt.feature.account.resources.update_bad_file
import app.albayt.feature.account.resources.update_brings
import app.albayt.feature.account.resources.update_check_now
import app.albayt.feature.account.resources.update_checking
import app.albayt.feature.account.resources.update_current
import app.albayt.feature.account.resources.update_downloading
import app.albayt.feature.account.resources.update_downloading_text
import app.albayt.feature.account.resources.update_failed
import app.albayt.feature.account.resources.update_install
import app.albayt.feature.account.resources.update_installing
import app.albayt.feature.account.resources.update_last_check
import app.albayt.feature.account.resources.update_megabytes
import app.albayt.feature.account.resources.update_no_connection
import app.albayt.feature.account.resources.update_no_space
import app.albayt.feature.account.resources.update_now
import app.albayt.feature.account.resources.update_ready
import app.albayt.feature.account.resources.update_ready_text
import app.albayt.feature.account.resources.update_retry
import app.albayt.feature.account.resources.update_today
import app.albayt.feature.account.resources.update_unreachable
import app.albayt.feature.account.resources.update_version
import app.albayt.feature.account.resources.update_yesterday
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import org.jetbrains.compose.resources.stringResource

/**
 * الإعدادات (design v10 A3). Of its groups, the ones whose part of the app exists: the appearance, the text size,
 * the form of verses in lists and of surah names («عرض الآيات وأسماء السور», ADR 0050), the way to «ما نحفظه عنك»
 * under «الخصوصية», and, last, the update (U7, U8). The other notifications, the people blocked and «احذف حسابي»
 * join with what they switch.
 *
 * - **«النسخ المبكرة»** is a switch under the update's row, in the app that updates itself only (ADR 0043).
 *   It is drawn as the board's switch rows are: its words and the switch, no icon.
 * - **The text size** adds on top of the phone's own, and the two together never pass 200%. When the phone is
 *   already there, the slider stays at its first step and says so.
 * - [reducedMotion] holds the turning ring still.
 */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    Column(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
        TopBar(
            title = stringResource(Res.string.settings_title),
            back = TopBarBack(stringResource(Res.string.account_back)) { onIntent(SettingsIntent.Back) },
        )
        // Nothing is drawn before the settings are read, so no control is seen changing its place.
        val look = state.look ?: return@Column
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.s24)) {
            AppearanceGroup(look, onIntent)
            TextSizeGroup(look, onIntent)
            TextFormGroup(state.textForm, onIntent)
            MonthCountGroup(state.monthCount, onIntent)
            if (state.reminders) {
                SectionHeader(stringResource(Res.string.settings_reminders), Modifier.sectionSpace())
                RowList {
                    ListRow(
                        title = stringResource(Res.string.settings_reminders_moon),
                        subtitle = stringResource(Res.string.settings_reminders_moon_about),
                        icon = AppIcon.Reminders,
                        trailing = RowTrailing.Chevron,
                        onClick = { onIntent(SettingsIntent.OpenMoonReminders) },
                    )
                }
            }
            SectionHeader(stringResource(Res.string.settings_privacy), Modifier.sectionSpace())
            RowList {
                ListRow(
                    title = stringResource(Res.string.keep_title),
                    subtitle = stringResource(Res.string.settings_keep_about),
                    trailing = RowTrailing.Chevron,
                    onClick = { onIntent(SettingsIntent.OpenWhatWeKeep) },
                )
            }
            SectionHeader(stringResource(Res.string.settings_update), Modifier.sectionSpace())
            RowList {
                UpdateRowItem(state.update, onIntent, reducedMotion)
                WhatItBringsRow(state.update)
                if (state.update.selfUpdating) {
                    Divider()
                    EarlyVersionsRow(state.earlyVersions, onIntent)
                }
            }
        }
    }
}

/**
 * «بداية الشهر» (owner, 24 December 2026): how the nights of the moon's month are counted. Two choices, with one
 * line that says what night 1 is by the one chosen, and one that says the moon's own times do not change with it.
 */
@Composable
private fun MonthCountGroup(count: MonthCount, onIntent: (SettingsIntent) -> Unit) {
    SectionHeader(stringResource(Res.string.settings_month), Modifier.sectionSpace())
    val choices = listOf(
        MonthCount.Crescent to stringResource(Res.string.settings_month_crescent),
        MonthCount.FullMoon to stringResource(Res.string.settings_month_full),
    )
    SegmentedControl(
        options = choices.map { it.second },
        selected = choices.indexOfFirst { it.first == count },
        onSelect = { onIntent(SettingsIntent.ChooseMonthCount(choices[it].first)) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter),
    )
    val about = when (count) {
        MonthCount.Crescent -> Res.string.settings_month_crescent_about
        MonthCount.FullMoon -> Res.string.settings_month_full_about
    }
    BasicText(
        stringResource(about),
        style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
        modifier = Modifier.padding(start = Space.s20, end = Space.s20, top = Space.s8),
    )
    // The names are the owner's (24 December 2026): by their order in the year. One line says it is not the calendar.
    BasicText(
        stringResource(Res.string.settings_month_names),
        style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
        modifier = Modifier.padding(start = Space.s20, end = Space.s20, top = Space.s4),
    )
}

/**
 * «عرض الآيات وأسماء السور» (owner, 24 December 2026; ADR 0050): the form Quran text has outside the Mushaf's
 * page, in the search's results, in every other list of verses, and wherever a surah is named. Three choices, the
 * first the one the app starts with, and one line that says what they change and what they leave as it is.
 *
 * They are rows of a list, the chosen one checked, not the segments of one control: their words are too long to
 * stand three abreast on a narrow phone or at large text, where a segment would break a word in two.
 */
@Composable
private fun TextFormGroup(form: TextForm, onIntent: (SettingsIntent) -> Unit) {
    SectionHeader(stringResource(Res.string.settings_form), Modifier.sectionSpace())
    val choices = listOf(
        TextForm.Printed to stringResource(Res.string.settings_form_printed),
        TextForm.Marked to stringResource(Res.string.settings_form_marked),
        TextForm.Bare to stringResource(Res.string.settings_form_bare),
    )
    RowList {
        choices.forEachIndexed { i, (choice, words) ->
            if (i > 0) Divider()
            ListRow(
                title = words,
                modifier = Modifier.semantics { selected = choice == form },
                trailing = if (choice == form) RowTrailing.Check else RowTrailing.None,
                onClick = { onIntent(SettingsIntent.ChooseTextForm(choice)) },
            )
        }
    }
    BasicText(
        stringResource(Res.string.settings_form_about),
        style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
        modifier = Modifier.padding(start = Space.s20, end = Space.s20, top = Space.s8),
    )
}

@Composable
private fun AppearanceGroup(look: Look, onIntent: (SettingsIntent) -> Unit) {
    SectionHeader(stringResource(Res.string.settings_appearance), Modifier.sectionSpace())
    val choices = listOf(
        Appearance.System to stringResource(Res.string.settings_appearance_system),
        Appearance.Light to stringResource(Res.string.settings_appearance_light),
        Appearance.Dark to stringResource(Res.string.settings_appearance_dark),
    )
    SegmentedControl(
        options = choices.map { it.second },
        selected = choices.indexOfFirst { it.first == look.appearance },
        onSelect = { onIntent(SettingsIntent.ChooseAppearance(choices[it].first)) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter),
    )
}

@Composable
private fun TextSizeGroup(look: Look, onIntent: (SettingsIntent) -> Unit) {
    val format = formatter()
    // The phone's own text size, before the app's step is added to it.
    val phone = LocalDensity.current.fontScale / look.textScale
    val phoneIsLarge = phone >= TextScales.max
    val step = if (phoneIsLarge) 0 else TextSteps.indexOf(look.textScale).coerceAtLeast(0)
    val percent = format.percent((TextSteps[step] * PERCENT).toInt())
    val title = stringResource(Res.string.settings_text_size)
    SectionHeader(title, Modifier.sectionSpace(), value = percent)
    StepSlider(
        steps = TextSteps.size,
        selected = step,
        onSelect = { if (!phoneIsLarge) onIntent(SettingsIntent.ChooseTextStep(it)) },
        label = title,
        valueText = percent,
        modifier = Modifier.padding(horizontal = Space.screenGutter),
    )
    val note = if (phoneIsLarge) Res.string.settings_text_size_phone_large else Res.string.settings_text_size_note
    BasicText(
        stringResource(note),
        style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
        modifier = Modifier.padding(horizontal = Space.s20).padding(bottom = Space.s4),
    )
}

/** The update's row in the state it is in (U8). */
@Composable
private fun UpdateRowItem(row: UpdateRow, onIntent: (SettingsIntent) -> Unit, reducedMotion: Boolean) {
    val format = formatter()
    val running = stringResource(Res.string.update_version, format.version(row.running.name))
    val update = row.update
    when {
        // A copy that its store updates shows the version it is, and nothing to press.
        !row.selfUpdating -> ListRow(stringResource(Res.string.update_current), subtitle = running, icon = AppIcon.Done)
        update is UpdateState.Found -> FoundRow(update, row.installing, onIntent, reducedMotion)
        row.checking -> ListRow(
            title = stringResource(Res.string.update_checking),
            subtitle = running,
            icon = AppIcon.Download,
            trailing = RowTrailing.Busy(still = reducedMotion),
        )
        else -> ListRow(
            title = stringResource(Res.string.update_current),
            subtitle = row.checked?.let { format.parts(running, checked(it, format)) } ?: running,
            icon = AppIcon.Done,
            trailing = RowTrailing.Button(
                stringResource(Res.string.update_check_now),
                { onIntent(SettingsIntent.CheckNow) },
            ),
        )
    }
}

/** «في هذا الإصدار»: what a found version brings, as its release wrote it (owner, 24 December 2026). */
@Composable
private fun WhatItBringsRow(row: UpdateRow) {
    val notes = (row.update as? UpdateState.Found)?.release?.notes?.trim().orEmpty()
    if (!row.selfUpdating || notes.isEmpty()) return
    Divider()
    ListRow(title = stringResource(Res.string.update_brings), subtitle = notes)
}

@Composable
private fun EarlyVersionsRow(on: Boolean, onIntent: (SettingsIntent) -> Unit) {
    ListRow(
        title = stringResource(Res.string.early_versions),
        subtitle = stringResource(Res.string.early_versions_text),
        trailing = RowTrailing.Toggle(
            checked = on,
            onCheckedChange = { onIntent(SettingsIntent.ChooseEarlyVersions(it)) },
            onLabel = stringResource(Res.string.settings_on),
            offLabel = stringResource(Res.string.settings_off),
        ),
    )
}

@Composable
private fun FoundRow(
    found: UpdateState.Found,
    installing: Boolean,
    onIntent: (SettingsIntent) -> Unit,
    reducedMotion: Boolean,
) {
    val format = formatter()
    val version = format.version(found.release.version.name)
    when (found) {
        is UpdateState.Available -> ListRow(
            title = stringResource(Res.string.update_available),
            subtitle = format.parts(
                stringResource(Res.string.update_version, version),
                stringResource(Res.string.update_megabytes, format.megabytes(found.release.size)),
            ),
            icon = AppIcon.Download,
            trailing = RowTrailing.Button(
                stringResource(Res.string.update_now),
                { onIntent(SettingsIntent.Download) },
                filled = true,
            ),
        )
        is UpdateState.Downloading -> ListRow(
            title = stringResource(
                Res.string.update_downloading,
                format.percent((found.fraction * PERCENT).toInt().coerceIn(0, PERCENT)),
            ),
            subtitle = stringResource(Res.string.update_downloading_text),
            icon = AppIcon.Download,
            trailing = RowTrailing.Level(found.fraction),
        )
        // From «ثبّت» until Android's installer is done, the row says so, and the button is a turning ring.
        is UpdateState.Ready -> ListRow(
            title = stringResource(if (installing) Res.string.update_installing else Res.string.update_ready),
            subtitle = stringResource(Res.string.update_ready_text, version),
            icon = AppIcon.Download,
            trailing = if (installing) {
                RowTrailing.Busy(still = reducedMotion)
            } else {
                RowTrailing.Button(
                    stringResource(Res.string.update_install),
                    { onIntent(SettingsIntent.Install) },
                    filled = true,
                )
            },
        )
        is UpdateState.Failed -> ListRow(
            title = stringResource(Res.string.update_failed),
            subtitle = stringResource(
                when (found.failure) {
                    UpdateFailure.NoConnection -> Res.string.update_no_connection
                    UpdateFailure.NoSpace -> Res.string.update_no_space
                    UpdateFailure.BadFile -> Res.string.update_bad_file
                    // From the shared words of a failure; the three above join them with the update's own version.
                    UpdateFailure.Unexpected -> Cause.Unexpected.lines().line
                },
            ),
            icon = AppIcon.Warning,
            trailing = RowTrailing.Button(
                stringResource(Res.string.update_retry),
                { onIntent(SettingsIntent.Download) },
            ),
        )
    }
}

/** «آخر فحص اليوم ٩:٤١ ص», or that the place could not be reached. An older day than yesterday says the hour only. */
@Composable
private fun checked(at: CheckedAt, format: AppFormatter): String = when (at) {
    CheckedAt.Unreachable -> stringResource(Res.string.update_unreachable)
    is CheckedAt.At -> {
        val day = when (at.day) {
            at.today -> stringResource(Res.string.update_today)
            at.today.minus(1, DateTimeUnit.DAY) -> stringResource(Res.string.update_yesterday)
            else -> ""
        }
        stringResource(Res.string.update_last_check, day, format.clock(at.time.hour, at.time.minute))
            .replace("  ", " ")
    }
}

@Composable
private fun formatter(): AppFormatter {
    val language = LocalAppLanguage.current
    return remember(language) { AppFormatter(language) }
}

/** The room above and below a group's title (the board's `.sec`). */
private fun Modifier.sectionSpace(): Modifier = padding(top = Space.s8, bottom = Space.s6)

private const val PERCENT = 100
