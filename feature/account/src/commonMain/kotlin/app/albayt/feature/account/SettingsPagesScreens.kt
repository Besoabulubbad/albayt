package app.albayt.feature.account

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.SegmentedControl
import app.albayt.core.designsystem.component.StepSlider
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import app.albayt.core.domain.Appearance
import app.albayt.core.domain.Look
import app.albayt.core.domain.TextSteps
import app.albayt.core.model.MonthCount
import app.albayt.core.model.TextForm
import app.albayt.feature.account.resources.Res
import app.albayt.feature.account.resources.settings_appearance
import app.albayt.feature.account.resources.settings_appearance_dark
import app.albayt.feature.account.resources.settings_appearance_light
import app.albayt.feature.account.resources.settings_appearance_system
import app.albayt.feature.account.resources.settings_form
import app.albayt.feature.account.resources.settings_form_about
import app.albayt.feature.account.resources.settings_form_bare
import app.albayt.feature.account.resources.settings_form_marked
import app.albayt.feature.account.resources.settings_form_printed
import app.albayt.feature.account.resources.settings_month
import app.albayt.feature.account.resources.settings_month_crescent
import app.albayt.feature.account.resources.settings_month_crescent_about
import app.albayt.feature.account.resources.settings_month_full
import app.albayt.feature.account.resources.settings_month_full_about
import app.albayt.feature.account.resources.settings_month_names
import app.albayt.feature.account.resources.settings_moon
import app.albayt.feature.account.resources.settings_reminders
import app.albayt.feature.account.resources.settings_reminders_moon
import app.albayt.feature.account.resources.settings_reminders_moon_about
import app.albayt.feature.account.resources.settings_text_size
import app.albayt.feature.account.resources.settings_text_size_note
import app.albayt.feature.account.resources.settings_text_size_phone_large
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// The pages of الإعدادات (owner, 26 December 2026). Each is the one page of its settings: الإعدادات opens it by its
// row, and the place it belongs to opens the same page. The controls and their explanations are the ones الإعدادات
// held on its one long page until then, with the same words.

/**
 * «المظهر»: the appearance, then «حجم الخط» with its note.
 *
 * - **The appearance** has no heading of its own: the page's title names it.
 * - **The text size** adds on top of the phone's own, and the two together never pass 200%. When the phone is
 *   already there, the slider stays at its first step and says so.
 * - Nothing is drawn before the look is read from the device, so no control is seen changing its place.
 */
@Composable
fun AppearanceSettingsScreen(
    state: AppearanceSettingsUiState,
    onIntent: (AppearanceSettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Page(stringResource(Res.string.settings_appearance), { onIntent(AppearanceSettingsIntent.Back) }, modifier) {
        val look = state.look ?: return@Page
        val choices = Appearance.entries
        SegmentedControl(
            options = choices.map { stringResource(it.words()) },
            selected = choices.indexOf(look.appearance),
            onSelect = { onIntent(AppearanceSettingsIntent.ChooseAppearance(choices[it])) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).padding(top = Space.s4),
        )
        TextSizeGroup(look, onIntent)
    }
}

@Composable
private fun TextSizeGroup(look: Look, onIntent: (AppearanceSettingsIntent) -> Unit) {
    val step = textStep(look)
    val percent = formatter().percent(step.percent)
    val title = stringResource(Res.string.settings_text_size)
    SectionHeader(title, Modifier.sectionSpace(), value = percent)
    StepSlider(
        steps = TextSteps.size,
        selected = step.index,
        onSelect = { if (!step.phoneIsLarge) onIntent(AppearanceSettingsIntent.ChooseTextStep(it)) },
        label = title,
        valueText = percent,
        modifier = Modifier.padding(horizontal = Space.screenGutter),
    )
    Note(
        if (step.phoneIsLarge) Res.string.settings_text_size_phone_large else Res.string.settings_text_size_note,
        Modifier.padding(bottom = Space.s4),
    )
}

/**
 * Where «حجم الخط» stands: the [index] of its step and that step in [percent]. When the phone's own text is already
 * as large as the app lets text be ([phoneIsLarge]), it stands at its first step, whatever was chosen.
 */
internal class TextStep(val index: Int, val phoneIsLarge: Boolean) {
    val percent: Int get() = (TextSteps[index] * PERCENT).toInt()
}

/** The step of «حجم الخط» as its page shows it, and as the row of الإعدادات says it. */
@Composable
internal fun textStep(look: Look): TextStep {
    // The phone's own text size, before the app's step is added to it.
    val phone = LocalDensity.current.fontScale / look.textScale
    val phoneIsLarge = phone >= TextScales.max
    return TextStep(if (phoneIsLarge) 0 else TextSteps.indexOf(look.textScale).coerceAtLeast(0), phoneIsLarge)
}

/**
 * «عرض الآيات وأسماء السور» (owner, 24 December 2026; ADR 0050): the form Quran text has outside the Mushaf's
 * page, in the search's results, in every other list of verses, and wherever a surah is named. Three choices, the
 * first the one the app starts with, and one line that says what they change and what they leave as it is.
 *
 * - They are rows of a list, the chosen one checked, not the segments of one control: their words are too long to
 *   stand three abreast on a narrow phone or at large text, where a segment would break a word in two.
 * - Nothing is drawn before the form is read from the device.
 */
@Composable
fun TextFormSettingsScreen(
    state: TextFormSettingsUiState,
    onIntent: (TextFormSettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Page(stringResource(Res.string.settings_form), { onIntent(TextFormSettingsIntent.Back) }, modifier) {
        val form = state.form ?: return@Page
        RowList(Modifier.padding(top = Space.s4)) {
            TextForm.entries.forEachIndexed { i, choice ->
                if (i > 0) Divider()
                ListRow(
                    title = stringResource(choice.words()),
                    modifier = Modifier.semantics { selected = choice == form },
                    trailing = if (choice == form) RowTrailing.Check else RowTrailing.None,
                    onClick = { onIntent(TextFormSettingsIntent.Choose(choice)) },
                )
            }
        }
        Note(Res.string.settings_form_about, Modifier.padding(top = Space.s8))
    }
}

/**
 * «القمر»: «بداية الشهر» (owner, 24 December 2026), how the nights of the moon's month are counted, and the way to
 * the moon's reminders.
 *
 * - **«بداية الشهر»** has two choices, with one line that says what night 1 is by the one chosen and that the
 *   moon's own times do not change with it, and one that says how a month is named.
 * - **«التنبيهات»** has the row «القمر», which opens the moon's reminders (H4c), in a build that can remind
 *   (the iPhone app cannot, for now).
 * - Nothing is drawn before the count is read from the device.
 */
@Composable
fun MoonSettingsScreen(
    state: MoonSettingsUiState,
    onIntent: (MoonSettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Page(stringResource(Res.string.settings_moon), { onIntent(MoonSettingsIntent.Back) }, modifier) {
        val count = state.count ?: return@Page
        MonthCountGroup(count, onIntent)
        if (state.reminders) {
            SectionHeader(stringResource(Res.string.settings_reminders), Modifier.sectionSpace())
            RowList {
                ListRow(
                    title = stringResource(Res.string.settings_reminders_moon),
                    subtitle = stringResource(Res.string.settings_reminders_moon_about),
                    icon = AppIcon.Reminders,
                    trailing = RowTrailing.Chevron,
                    onClick = { onIntent(MoonSettingsIntent.OpenReminders) },
                )
            }
        }
    }
}

@Composable
private fun MonthCountGroup(count: MonthCount, onIntent: (MoonSettingsIntent) -> Unit) {
    SectionHeader(stringResource(Res.string.settings_month), Modifier.sectionSpace())
    val choices = MonthCount.entries
    SegmentedControl(
        options = choices.map { stringResource(it.words()) },
        selected = choices.indexOf(count),
        onSelect = { onIntent(MoonSettingsIntent.ChooseMonthCount(choices[it])) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter),
    )
    val about = when (count) {
        MonthCount.Crescent -> Res.string.settings_month_crescent_about
        MonthCount.FullMoon -> Res.string.settings_month_full_about
    }
    Note(about, Modifier.padding(top = Space.s8))
    // The names are the owner's (24 December 2026): by their order in the year. One line says it is not the calendar.
    Note(Res.string.settings_month_names, Modifier.padding(top = Space.s4))
}

/** A line of plain words under a control: what it changes, and what it leaves as it is. */
@Composable
private fun Note(words: StringResource, modifier: Modifier = Modifier) {
    BasicText(
        stringResource(words),
        style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
        modifier = modifier.padding(horizontal = Space.s20),
    )
}

// ---- The words of each choice: on its own page, and in the line of its row in الإعدادات.

internal fun Appearance.words(): StringResource = when (this) {
    Appearance.System -> Res.string.settings_appearance_system
    Appearance.Light -> Res.string.settings_appearance_light
    Appearance.Dark -> Res.string.settings_appearance_dark
}

internal fun TextForm.words(): StringResource = when (this) {
    TextForm.Printed -> Res.string.settings_form_printed
    TextForm.Marked -> Res.string.settings_form_marked
    TextForm.Bare -> Res.string.settings_form_bare
}

internal fun MonthCount.words(): StringResource = when (this) {
    MonthCount.Crescent -> Res.string.settings_month_crescent
    MonthCount.FullMoon -> Res.string.settings_month_full
}
