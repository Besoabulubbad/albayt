package app.albayt.feature.moon

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.ThemeMode
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.MomentsAhead
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.feature.moon.resources.Res
import app.albayt.feature.moon.resources.moon_back
import app.albayt.feature.moon.resources.moon_door_moments
import app.albayt.feature.moon.resources.moon_moments_about
import app.albayt.feature.moon.resources.moon_remind_off
import app.albayt.feature.moon.resources.moon_remind_on
import org.jetbrains.compose.resources.stringResource

/**
 * The moon's notable moments, stateless (design v10 H10): the coming ones in time order. The full moons that have a
 * name, the year's closest and farthest full moon, the moon near a bright planet, and eclipses; only what can be
 * seen from the person's city. They cover the coming twelve months, and always the next eclipse of each kind even
 * when it is later. Always dark, like every moon page.
 *
 * Each row's bell, a reminder of that one moment, joins the page with the reminders (H4c).
 */
@Composable
fun MoonMomentsScreen(
    state: MoonMomentsUiState,
    onIntent: (MoonMomentsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppTheme(mode = ThemeMode.Dark) {
        val language = LocalAppLanguage.current
        val format = remember(language) { AppFormatter(language) }
        Column(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
            TopBar(
                title = stringResource(Res.string.moon_door_moments),
                subtitle = stringResource(Res.string.moon_moments_about),
                back = TopBarBack(stringResource(Res.string.moon_back)) { onIntent(MoonMomentsIntent.Back) },
            )
            state.moments?.let { Moments(it, state, format, onIntent) }
            if (state.unavailable) NoCity({ onIntent(MoonMomentsIntent.Back) })
        }
    }
}

@Composable
private fun Moments(
    ahead: MomentsAhead,
    state: MoonMomentsUiState,
    format: AppFormatter,
    onIntent: (MoonMomentsIntent) -> Unit,
) {
    val rows = remember(ahead) { momentRows(ahead.moments) }
    val on = stringResource(Res.string.moon_remind_on)
    val off = stringResource(Res.string.moon_remind_off)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = Space.s14)) {
        RowList {
            rows.forEachIndexed { index, row ->
                if (index > 0) Divider()
                val title = momentTitle(row, ahead)
                val whenIs = momentWhen(row, ahead, format)
                val note = momentNote(row, ahead, format)
                // The bell is drawn while the row's reminder is still ahead. Its reminder says the row's own words.
                val bell = if (row.key in state.bells) {
                    val said = format.parts(listOf(whenIs, note).filter { it.isNotEmpty() })
                    RowTrailing.Bell(
                        on = row.key in state.rung,
                        onChange = { onIntent(MoonMomentsIntent.Bell(row.key, it, title, said)) },
                        onLabel = on,
                        offLabel = off,
                    )
                } else {
                    RowTrailing.None
                }
                ListRow(title = title, subtitle = whenIs, note = note, trailing = bell)
            }
        }
    }
}
