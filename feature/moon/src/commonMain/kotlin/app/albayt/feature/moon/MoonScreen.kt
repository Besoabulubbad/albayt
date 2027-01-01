package app.albayt.feature.moon

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.ThemeMode
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.Fact
import app.albayt.core.designsystem.component.FactCard
import app.albayt.core.designsystem.component.FactColumns
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.MoonHead
import app.albayt.core.designsystem.component.MoonPageFrame
import app.albayt.core.designsystem.component.PageMoon
import app.albayt.core.designsystem.component.PageStar
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarAction
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.MoonDoors
import app.albayt.core.domain.MoonOverCity
import app.albayt.core.domain.MoonTonight
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.NightRise
import app.albayt.core.model.SkyStar
import app.albayt.core.ui.NamedLine
import app.albayt.core.ui.turn
import app.albayt.core.ui.words
import app.albayt.feature.moon.resources.Res
import app.albayt.feature.moon.resources.moon_back
import app.albayt.feature.moon.resources.moon_city_change
import app.albayt.feature.moon.resources.moon_city_choose
import app.albayt.feature.moon.resources.moon_door_crescent
import app.albayt.feature.moon.resources.moon_door_moments
import app.albayt.feature.moon.resources.moon_door_month
import app.albayt.feature.moon.resources.moon_door_rises_after
import app.albayt.feature.moon.resources.moon_door_rises_before
import app.albayt.feature.moon.resources.moon_door_rose_after
import app.albayt.feature.moon.resources.moon_door_rose_before
import app.albayt.feature.moon.resources.moon_door_sun
import app.albayt.feature.moon.resources.moon_door_why
import app.albayt.feature.moon.resources.moon_door_why_line
import app.albayt.feature.moon.resources.moon_guide
import app.albayt.feature.moon.resources.moon_highest
import app.albayt.feature.moon.resources.moon_lit
import app.albayt.feature.moon.resources.moon_night
import app.albayt.feature.moon.resources.moon_no_rise_heard
import app.albayt.feature.moon.resources.moon_no_set
import app.albayt.feature.moon.resources.moon_no_time
import app.albayt.feature.moon.resources.moon_now_down
import app.albayt.feature.moon.resources.moon_now_height
import app.albayt.feature.moon.resources.moon_now_in
import app.albayt.feature.moon.resources.moon_now_no_rise
import app.albayt.feature.moon.resources.moon_now_rises
import app.albayt.feature.moon.resources.moon_remind
import app.albayt.feature.moon.resources.moon_rises
import app.albayt.feature.moon.resources.moon_sets
import app.albayt.feature.moon.resources.moon_title
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlin.time.Instant

/**
 * The Moon page, tonight, stateless (design v10 H4): the moon at its exact phase with the night of the month, the
 * phase, how much is lit and how far it is; where it is at this moment; when it rises, is highest and sets; and the
 * city all of that is computed for, which opens the sheet «مدينتك» (H4b).
 *
 * - **Always dark,** whatever the app's look.
 * - **The moon leans as the one outside does,** and the stars around it are those that are around it now.
 * - **Without a city** everything that needs a place, the night of the month included, is replaced by the one row
 *   «اختر مدينتك لترى الشروق والغروب».
 * - **The doors** to the moon's other pages: the month, the next crescent and the notable moments, each with one
 *   line of what it holds. The doors to the pages not built yet, the bell and «دلّني» join as those are built: a row
 *   that leads nowhere is not shown.
 */
@Composable
fun MoonScreen(
    state: MoonUiState,
    onIntent: (MoonIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
    leave: NotifyLeave = NotifyLeave(),
    scroll: ScrollState = rememberScrollState(),
) {
    AppTheme(mode = ThemeMode.Dark) {
        val language = LocalAppLanguage.current
        val format = remember(language) { AppFormatter(language) }
        // While the sheet leaves, it keeps the words it had.
        var last by remember { mutableStateOf(CitySheet()) }
        SideEffect { state.cities?.let { last = it } }
        val stars = remember(state.stars) { state.stars.map(SkyStar::onPage) }
        Box(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
            MoonPageFrame(
                scroll = scroll,
                moon = state.moon?.let { PageMoon(it.litFraction.toFloat(), it.waxing, it.stand.turn(), stars) },
                bar = {
                    TopBar(
                        title = stringResource(Res.string.moon_title),
                        back = TopBarBack(stringResource(Res.string.moon_back)) { onIntent(MoonIntent.Back) },
                        // The bell opens the reminders; it is not drawn where the app cannot remind.
                        actions = listOfNotNull(
                            state.reminding?.let {
                                TopBarAction(
                                    icon = AppIcon.Reminders,
                                    label = stringResource(Res.string.moon_remind),
                                    onClick = { onIntent(MoonIntent.OpenReminders) },
                                )
                            },
                        ),
                        overSky = true,
                    )
                },
                modifier = Modifier.fillMaxSize(),
            ) {
                // Nothing is drawn before the first values: they are computed on the phone, at once.
                state.moon?.let { Tonight(it, state.doors, state.cityGone, format, scroll, onIntent) }
            }
            ModalSheet(
                visible = state.cities != null,
                onDismiss = { onIntent(MoonIntent.CloseCities) },
                reducedMotion = reducedMotion,
                // The cities scroll in their own room, under the search.
                scrolls = false,
            ) {
                CitySheetContent(state.cities ?: last, onIntent, reducedMotion)
            }
            ModalSheet(
                visible = state.reminding?.open == true,
                onDismiss = { onIntent(MoonIntent.CloseReminders) },
                reducedMotion = reducedMotion,
            ) {
                RemindersSheetContent(
                    kinds = state.reminding?.kinds.orEmpty(),
                    hasCity = state.moon?.sky != null,
                    leave = leave,
                ) { kind, on -> onIntent(MoonIntent.Remind(kind, on)) }
            }
        }
    }
}

private fun SkyStar.onPage() = PageStar(across.toFloat(), up.toFloat(), magnitude.toFloat(), warmth.toFloat())

@Composable
private fun Tonight(
    moon: MoonTonight,
    doors: MoonDoors?,
    cityGone: Boolean,
    format: AppFormatter,
    scroll: ScrollState,
    onIntent: (MoonIntent) -> Unit,
) {
    val sky = moon.sky
    val night = sky?.night
    val phase = stringResource(phaseName(moon.phase))
    val lit = stringResource(Res.string.moon_lit, format.tenths((moon.litFraction * PER_MILLE).roundToLong()))
    val distance = distance(moon.distanceKm, format)
    val onOpenCities = { onIntent(MoonIntent.OpenCities) }
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(bottom = Space.s14)) {
        MoonHead(
            lit = moon.litFraction.toFloat(),
            waxing = moon.waxing,
            // A night starts at sunset, so it cannot be counted without a place: then the phase's name is the title.
            title = if (night != null) {
                stringResource(
                    Res.string.moon_night,
                    format.digits(night.number),
                    stringResource(monthName(night)),
                )
            } else {
                phase
            },
            line = if (night != null) format.parts(phase, lit, distance) else format.parts(lit, distance),
            // The page's frame draws the moon, so that the bar does not cut it.
            moonInFrame = true,
        )
        Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
            if (sky == null) {
                RowList {
                    ListRow(
                        // A city that an update of the list no longer has is said, not dropped without a word.
                        title = if (cityGone) {
                            NamedLine.CityGone.lines.words().line
                        } else {
                            stringResource(Res.string.moon_city_choose)
                        },
                        icon = AppIcon.Location,
                        trailing = RowTrailing.Chevron,
                        onClick = onOpenCities,
                    )
                }
            } else {
                Now(sky, format) { onIntent(MoonIntent.Guide) }
                Passage(sky, format)
                // The doors are for the city the page shows; while another's are on their way, none is drawn.
                doors?.takeIf { it.cityId == sky.city.id }?.let { Doors(it, format, onIntent) }
                RowList {
                    ListRow(
                        title = sky.city.named(format),
                        subtitle = stringResource(Res.string.moon_city_change),
                        icon = AppIcon.Location,
                        trailing = RowTrailing.Chevron,
                        onClick = onOpenCities,
                    )
                }
            }
        }
    }
}

/**
 * «القمر الآن»: its direction and its height at this moment; below the horizon, that it is, and its next rise.
 * «دلّني» opens the page that points at it.
 */
@Composable
private fun Now(sky: MoonOverCity, format: AppFormatter, onGuide: () -> Unit) {
    val guide = stringResource(Res.string.moon_guide)
    if (sky.up) {
        FactCard(
            icon = AppIcon.Here,
            title = stringResource(Res.string.moon_now_in, stringResource(directionName(sky.now.azimuth))),
            line = stringResource(Res.string.moon_now_height, degrees(sky.now.altitude.coerceAtLeast(0.0), format)),
            action = guide,
            onAction = onGuide,
        )
    } else {
        val rise = sky.rise
        FactCard(
            icon = AppIcon.Here,
            title = stringResource(Res.string.moon_now_down),
            line = if (rise != null) {
                stringResource(
                    Res.string.moon_now_rises,
                    format.time(rise.time, sky.zone),
                    stringResource(directionName(rise.azimuth)),
                )
            } else {
                stringResource(Res.string.moon_now_no_rise)
            },
            action = guide,
            onAction = onGuide,
        )
    }
}

/**
 * When the moon rises, is highest and sets, each with its direction or its height: the passage it is on, or the next
 * one while it is down. Near the poles a part can be missing; where the moon does not come up at all there is no
 * passage to tell, and the card is not drawn.
 */
@Composable
private fun Passage(sky: MoonOverCity, format: AppFormatter) {
    val rise = sky.rise
    val highest = sky.highest
    val set = sky.set
    if (rise == null && highest == null && set == null) return
    FactColumns(
        listOf(
            timed(
                name = stringResource(Res.string.moon_rises),
                at = rise?.time,
                zone = sky.zone,
                format = format,
                note = rise?.let { towards(it.azimuth, format) },
            ),
            timed(
                name = stringResource(Res.string.moon_highest),
                at = highest?.time,
                zone = sky.zone,
                format = format,
                note = highest?.let { degrees(it.altitude, format) },
            ),
            Fact(
                name = stringResource(Res.string.moon_sets),
                value = set?.let { format.time(it.time, sky.zone) } ?: stringResource(Res.string.moon_no_set),
                note = set?.let { towards(it.azimuth, format) },
            ),
        ),
    )
}

/**
 * A fact of the card of three with its time, or with a dash where that time does not come today. The dash is a mark
 * for the eye: a screen reader hears the fact's name and «لا شروق اليوم» (the answers, round 4, point 10).
 */
@Composable
private fun timed(name: String, at: Instant?, zone: TimeZone, format: AppFormatter, note: String?): Fact =
    if (at != null) {
        Fact(name, format.time(at, zone), note)
    } else {
        Fact(
            name = name,
            value = stringResource(Res.string.moon_no_time),
            says = format.parts(name, stringResource(Res.string.moon_no_rise_heard)),
        )
    }

/** One door on tonight's page: where it leads, its name, the line of what it holds, and its icon. */
private class DoorRow(val door: MoonDoor, val title: String, val line: String?, val icon: AppIcon)

/**
 * The doors to the moon's other pages, in the board's order, each with one line of what it holds: «القمر والشمس»
 * with tonight's moonrise against the sunset, «الشهر» with the month and its length, «الهلال القادم» with its month
 * and its evening, «لماذا يتغيّر», and «لحظات مميزة» with the nearest of them. A door whose page has nothing for
 * the city is not drawn.
 */
@Composable
private fun Doors(doors: MoonDoors, format: AppFormatter, onIntent: (MoonIntent) -> Unit) {
    val month = doors.month
    val crescent = doors.crescent
    val moments = doors.moments
    val rows = listOfNotNull(
        // The moon is read against the sun wherever nights can be counted.
        month?.let {
            val line = doors.rise?.let { rise -> riseLine(rise, it.asOf, format) }
            DoorRow(MoonDoor.WithSun, stringResource(Res.string.moon_door_sun), line, AppIcon.WithSun)
        },
        month?.let {
            val line = format.parts(stringResource(monthName(it)), nights(it.nights.size, format))
            DoorRow(MoonDoor.Month, stringResource(Res.string.moon_door_month), line, AppIcon.Calendar)
        },
        crescent?.let {
            val line = format.parts(
                stringResource(monthName(it.month)),
                evening(it.first.sunset.time, it.zone, format, it.asOf),
            )
            DoorRow(MoonDoor.Crescent, stringResource(Res.string.moon_door_crescent), line, AppIcon.Watch)
        },
        DoorRow(
            MoonDoor.Why,
            stringResource(Res.string.moon_door_why),
            stringResource(Res.string.moon_door_why_line),
            AppIcon.Why,
        ),
        moments?.let {
            val line = momentRows(it.moments).firstOrNull()?.let { row -> momentTitle(row, it, onDoor = true) }
            DoorRow(MoonDoor.Moments, stringResource(Res.string.moon_door_moments), line, AppIcon.Moments)
        },
    )
    RowList {
        rows.forEachIndexed { index, row ->
            if (index > 0) Divider()
            ListRow(
                title = row.title,
                subtitle = row.line,
                icon = row.icon,
                trailing = RowTrailing.Chevron,
                onClick = { onIntent(MoonIntent.Open(row.door)) },
            )
        }
    }
}

/** «أشرق قبل غروب الشمس بـ ٤٨ دقيقة»; a moon still to rise «يشرق». Null on a night with no moonrise to tell. */
@Composable
private fun riseLine(rise: NightRise, asOf: Instant, format: AppFormatter): String? {
    val after = rise.afterSunsetMinutes ?: return null
    val risen = rise.rise?.let { it.time <= asOf } ?: return null
    return stringResource(
        when {
            after < 0 && risen -> Res.string.moon_door_rose_before
            after < 0 -> Res.string.moon_door_rises_before
            risen -> Res.string.moon_door_rose_after
            else -> Res.string.moon_door_rises_after
        },
        bySpan(abs(after), format),
    )
}

private const val PER_MILLE = 1000
