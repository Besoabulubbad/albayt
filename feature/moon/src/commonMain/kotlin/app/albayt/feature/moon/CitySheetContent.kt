package app.albayt.feature.moon

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.albayt.core.common.Cause
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.LocalShortScreen
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SearchField
import app.albayt.core.designsystem.component.SearchFieldLabels
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.localization.place
import app.albayt.core.localization.placeWithin
import app.albayt.core.model.City
import app.albayt.core.ui.lines
import app.albayt.core.ui.words
import app.albayt.feature.moon.resources.Res
import app.albayt.feature.moon.resources.moon_cities_clear
import app.albayt.feature.moon.resources.moon_cities_location
import app.albayt.feature.moon.resources.moon_cities_location_about
import app.albayt.feature.moon.resources.moon_cities_location_blocked
import app.albayt.feature.moon.resources.moon_cities_location_none
import app.albayt.feature.moon.resources.moon_cities_location_off
import app.albayt.feature.moon.resources.moon_cities_none
import app.albayt.feature.moon.resources.moon_cities_search
import app.albayt.feature.moon.resources.moon_cities_title
import app.albayt.feature.moon.resources.moon_remind_open_settings
import org.jetbrains.compose.resources.stringResource

/**
 * What the sheet «مدينتك» holds (design v10 H4b): «استخدم موقعي التقريبي», the search, and the cities to choose
 * from, which scroll inside the sheet. The city stays on the phone.
 *
 * - While the phone finds its place a ring turns at the row's end. If it cannot, or leave is refused, the row says
 *   «الموقع غير متاح ، اختر مدينتك من القائمة», and the list is still there.
 * - A search that finds nothing says so in one line.
 * - On a short screen (a phone on its side) nothing is kept in place: the row, the search and the cities scroll
 *   together under the title, so the cities are not left a sliver (design answers, "Sizes").
 */
@Composable
internal fun ColumnScope.CitySheetContent(sheet: CitySheet, onIntent: (MoonIntent) -> Unit, reducedMotion: Boolean) {
    BasicText(
        stringResource(Res.string.moon_cities_title),
        style = AppTheme.text.subhead.copy(color = AppTheme.colors.text),
        modifier = Modifier.semantics { heading() },
    )
    // The keyboard makes an upright phone short too, the moment the search is pressed. So the search stands in the
    // same place of the same column in both forms, and only what is around it changes: were it composed anew when
    // the screen turns short, it would lose the cursor, the keyboard would close, the screen would be tall again,
    // and a name could never be typed (the owner's phone, 25 December 2026).
    val short = LocalShortScreen.current
    // A new list starts from its top.
    val together = remember(sheet.cities) { ScrollState(0) }
    Column(
        modifier = Modifier.weight(1f).then(if (short) Modifier.verticalScroll(together) else Modifier),
        verticalArrangement = Arrangement.spacedBy(Space.s12),
    ) {
        Ways(sheet, onIntent, reducedMotion)
        if (short) {
            Cities(sheet, scrolls = false, onIntent)
        } else {
            // The list keeps its room whatever it holds, so the sheet does not jump while a name is typed.
            Box(Modifier.weight(1f)) { Cities(sheet, scrolls = true, onIntent) }
        }
    }
}

/** The two ways to a city: the phone's rough place, and a name to search for. */
@Composable
private fun Ways(sheet: CitySheet, onIntent: (MoonIntent) -> Unit, reducedMotion: Boolean) {
    RowList(inSheet = true) {
        ListRow(
            title = stringResource(Res.string.moon_cities_location),
            subtitle = stringResource(
                when (sheet.trouble) {
                    null -> Res.string.moon_cities_location_about
                    LocationTrouble.NotAllowed -> Res.string.moon_cities_location_blocked
                    LocationTrouble.TurnedOff -> Res.string.moon_cities_location_off
                    LocationTrouble.NoPlace -> Res.string.moon_cities_location_none
                },
            ),
            icon = AppIcon.Location,
            trailing = if (sheet.locating) RowTrailing.Busy(still = reducedMotion) else RowTrailing.None,
            onClick = { onIntent(MoonIntent.UseLocation) },
        )
    }
    if (sheet.trouble == LocationTrouble.NotAllowed) {
        // The same press as the row's: what it opens is the phone's question while it still asks, then its settings.
        Button(
            stringResource(Res.string.moon_remind_open_settings),
            { onIntent(MoonIntent.UseLocation) },
            Modifier.fillMaxWidth(),
            ButtonKind.Secondary,
        )
    }
    SearchField(
        value = sheet.query,
        onValueChange = { onIntent(MoonIntent.Search(it)) },
        placeholder = stringResource(Res.string.moon_cities_search),
        labels = SearchFieldLabels(clear = stringResource(Res.string.moon_cities_clear)),
    )
}

/** The cities found, or the line that says none was. With [scrolls] the list moves in its own room. */
@Composable
private fun Cities(sheet: CitySheet, scrolls: Boolean, onIntent: (MoonIntent) -> Unit) {
    if (sheet.cities.isNotEmpty()) {
        CityList(sheet.cities, scrolls, onChoose = { onIntent(MoonIntent.Choose(it)) })
    } else if (!sheet.searching) {
        BasicText(
            if (sheet.unread) {
                Cause.Unexpected.lines().words().line
            } else {
                stringResource(Res.string.moon_cities_none)
            },
            style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun CityList(cities: List<City>, scrolls: Boolean, onChoose: (City) -> Unit) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    // Two cities of one name are told apart by their region.
    val shared = remember(cities) { cities.groupingBy { it.name }.eachCount().filterValues { it > 1 }.keys }
    // A new list starts from its top.
    RowList(inSheet = true, scroll = if (scrolls) remember(cities) { ScrollState(0) } else null) {
        cities.forEachIndexed { index, city ->
            if (index > 0) Divider()
            ListRow(
                title = city.named(format),
                subtitle = where(city, format, withRegion = city.name in shared),
                onClick = { onChoose(city) },
            )
        }
    }
}

/** A city's country, and before it its region when another city in the list has the same name. */
private fun where(city: City, format: AppFormatter, withRegion: Boolean): String {
    val country = city.country
    val region = city.region?.takeIf {
        withRegion && it != city.name
    } ?: return format.place(country.name, country.latinName)
    return format.parts(
        format.place(region, city.latinRegion ?: region),
        format.placeWithin(country.name, country.latinName),
    )
}
