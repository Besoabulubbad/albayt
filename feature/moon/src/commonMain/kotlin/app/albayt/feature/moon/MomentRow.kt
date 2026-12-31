package app.albayt.feature.moon

import androidx.compose.runtime.Composable
import app.albayt.core.domain.MomentsAhead
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.localization.within
import app.albayt.core.model.NotableMoment
import app.albayt.core.model.Planet
import app.albayt.core.model.SolarEclipseKind
import app.albayt.feature.moon.resources.Res
import app.albayt.feature.moon.resources.moon_eclipse_annular
import app.albayt.feature.moon.resources.moon_eclipse_covered
import app.albayt.feature.moon.resources.moon_eclipse_from_city
import app.albayt.feature.moon.resources.moon_eclipse_partial
import app.albayt.feature.moon.resources.moon_eclipse_rising
import app.albayt.feature.moon.resources.moon_eclipse_setting
import app.albayt.feature.moon.resources.moon_eclipse_span
import app.albayt.feature.moon.resources.moon_eclipse_total
import app.albayt.feature.moon.resources.moon_moment_and
import app.albayt.feature.moon.resources.moon_moment_between
import app.albayt.feature.moon.resources.moon_moment_closest
import app.albayt.feature.moon.resources.moon_moment_closest_of_year
import app.albayt.feature.moon.resources.moon_moment_farthest
import app.albayt.feature.moon.resources.moon_moment_farthest_of_year
import app.albayt.feature.moon.resources.moon_moment_full_tonight
import app.albayt.feature.moon.resources.moon_moment_harvest
import app.albayt.feature.moon.resources.moon_moment_harvest_note
import app.albayt.feature.moon.resources.moon_moment_moon_eclipse
import app.albayt.feature.moon.resources.moon_moment_near
import app.albayt.feature.moon.resources.moon_moment_peak
import app.albayt.feature.moon.resources.moon_moment_sun_eclipse
import app.albayt.feature.moon.resources.moon_moment_tonight
import app.albayt.feature.moon.resources.moon_moment_tonight_at
import app.albayt.feature.moon.resources.moon_moment_winter
import app.albayt.feature.moon.resources.moon_moment_winter_note
import app.albayt.feature.moon.resources.moon_planet_jupiter
import app.albayt.feature.moon.resources.moon_planet_mars
import app.albayt.feature.moon.resources.moon_planet_mercury
import app.albayt.feature.moon.resources.moon_planet_saturn
import app.albayt.feature.moon.resources.moon_planet_venus
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * One row of the notable moments (design v10 H10): a moment, or the names one full moon has at once («بدر الشتاء ،
 * وأقرب بدر في السنة»). [moments] of a full moon are in the order they are said: the season's name, then the
 * distance.
 */
internal data class MomentRow(val at: Instant, val moments: List<NotableMoment>) {
    /** Which moment this is, for its bell: what it is and when, which no two rows share. */
    val key: String get() = moments.joinToString("+") { it::class.simpleName.orEmpty() } + "@" + at.epochSeconds
}

/** The rows of [moments], which are in time order: full moons that are the same moon become one row. */
internal fun momentRows(moments: List<NotableMoment>): List<MomentRow> {
    val rows = mutableListOf<MomentRow>()
    moments.forEach { moment ->
        val last = rows.lastOrNull()
        val sameMoon = last != null && moment.isFullMoon() && last.moments.all { it.isFullMoon() } &&
            moment.at - last.at < SAME_MOON
        if (sameMoon) {
            // The season's name is said first, then the distance.
            val together = (last.moments + moment).sortedBy { it is NotableMoment.FullMoonDistance }
            rows[rows.lastIndex] = last.copy(moments = together)
        } else {
            rows += MomentRow(moment.at, listOf(moment))
        }
    }
    return rows
}

private fun NotableMoment.isFullMoon(): Boolean = this is NotableMoment.WinterFullMoon ||
    this is NotableMoment.HarvestFullMoon || this is NotableMoment.FullMoonDistance

/** Whether [row] falls in the night now, so it is said to be «الليلة». */
internal fun MomentsAhead.isTonight(row: MomentRow): Boolean = tonight?.let { row.at in it } == true

/**
 * The row's name: «بدر الشتاء ، وأقرب بدر في السنة», «القمر قرب المشتري», «كسوف الشمس». On the door to the page
 * ([onDoor]) a moment of tonight says so in its name: «بدر الشتاء الليلة ، وأقرب بدر في السنة».
 */
@Composable
internal fun momentTitle(row: MomentRow, ahead: MomentsAhead, onDoor: Boolean = false): String {
    val format = AppFormatter(LocalAppLanguage.current)
    val names = row.moments.mapIndexed { index, moment -> momentName(moment, first = index == 0) }
    val first = if (onDoor && ahead.isTonight(row)) {
        stringResource(Res.string.moon_moment_tonight, names.first())
    } else {
        names.first()
    }
    return names.drop(
        1,
    ).fold(first) { said, next -> stringResource(Res.string.moon_moment_and, said, format.within(next)) }
}

/** One moment's name. A distance name said after another name is the year's: «وأقرب بدر في السنة». */
@Composable
private fun momentName(moment: NotableMoment, first: Boolean): String = when (moment) {
    is NotableMoment.WinterFullMoon -> stringResource(Res.string.moon_moment_winter)
    is NotableMoment.HarvestFullMoon -> stringResource(Res.string.moon_moment_harvest)
    is NotableMoment.FullMoonDistance -> stringResource(
        when {
            moment.closest && first -> Res.string.moon_moment_closest
            moment.closest -> Res.string.moon_moment_closest_of_year
            first -> Res.string.moon_moment_farthest
            else -> Res.string.moon_moment_farthest_of_year
        },
    )
    is NotableMoment.MoonNearPlanet ->
        stringResource(Res.string.moon_moment_near, stringResource(planetName(moment.planet)))
    is NotableMoment.SolarEclipse -> stringResource(Res.string.moon_moment_sun_eclipse)
    is NotableMoment.LunarEclipse -> stringResource(Res.string.moon_moment_moon_eclipse)
    // Each month's dark moon and crescent are not in the list (GetNotableMoments): they have their own pages.
    is NotableMoment.NewMoon, is NotableMoment.Crescent -> error("not a row of the notable moments")
}

private fun planetName(planet: Planet): StringResource = when (planet) {
    Planet.Mercury -> Res.string.moon_planet_mercury
    Planet.Venus -> Res.string.moon_planet_venus
    Planet.Mars -> Res.string.moon_planet_mars
    Planet.Jupiter -> Res.string.moon_planet_jupiter
    Planet.Saturn -> Res.string.moon_planet_saturn
}

/**
 * When the row is: a full moon of tonight «الليلة ، يكتمل ٤:٢٨ ص», any other full moon by its day; a meeting with a
 * planet by its day and hour; an eclipse by its day and the hour of its peak.
 */
@Composable
internal fun momentWhen(row: MomentRow, ahead: MomentsAhead, format: AppFormatter): String {
    val time = format.time(row.at, ahead.zone)
    val day = day(row.at, ahead.zone, format, ahead.asOf)
    return when (row.moments.first()) {
        is NotableMoment.MoonNearPlanet ->
            if (ahead.isTonight(
                    row,
                )
            ) {
                stringResource(Res.string.moon_moment_tonight_at, time)
            } else {
                format.parts(day, time)
            }
        is NotableMoment.SolarEclipse, is NotableMoment.LunarEclipse ->
            format.parts(day, stringResource(Res.string.moon_moment_peak, time))
        else -> if (ahead.isTonight(row)) stringResource(Res.string.moon_moment_full_tonight, time) else day
    }
}

/** What makes the row notable, in numbers: the third line. */
@Composable
internal fun momentNote(row: MomentRow, ahead: MomentsAhead, format: AppFormatter): String =
    format.parts(row.moments.flatMap { notes(it, ahead, format) })

@Composable
private fun notes(moment: NotableMoment, ahead: MomentsAhead, format: AppFormatter): List<String> = when (moment) {
    is NotableMoment.WinterFullMoon -> listOf(stringResource(Res.string.moon_moment_winter_note))
    is NotableMoment.HarvestFullMoon -> listOf(stringResource(Res.string.moon_moment_harvest_note))
    is NotableMoment.FullMoonDistance -> listOf(distance(moment.distanceKm, format))
    is NotableMoment.MoonNearPlanet ->
        listOf(stringResource(Res.string.moon_moment_between, fineDegrees(moment.separation, format)))
    is NotableMoment.SolarEclipse -> listOf(
        stringResource(
            Res.string.moon_eclipse_from_city,
            stringResource(kindName(moment.kind)),
            ahead.city.namedWithin(format),
        ),
        stringResource(Res.string.moon_eclipse_covered, format.percent((moment.obscuration * PERCENT).roundToInt())),
        between(moment.begins, moment.ends, ahead, format),
    )
    is NotableMoment.LunarEclipse -> listOfNotNull(
        stringResource(if (moment.total) Res.string.moon_eclipse_total else Res.string.moon_eclipse_partial),
        between(moment.partialBegins, moment.partialEnds, ahead, format),
        // A moon near the horizon as the eclipse ends is setting through it; near it as it begins, rising.
        when {
            moment.moonAtEnd < NEAR_HORIZON && moment.moonAtEnd < moment.moonAtBegin ->
                stringResource(Res.string.moon_eclipse_setting)
            moment.moonAtBegin < NEAR_HORIZON && moment.moonAtBegin < moment.moonAtEnd ->
                stringResource(Res.string.moon_eclipse_rising)
            else -> null
        },
    )
    is NotableMoment.NewMoon, is NotableMoment.Crescent -> emptyList()
}

@Composable
private fun between(from: Instant, to: Instant, ahead: MomentsAhead, format: AppFormatter): String =
    stringResource(Res.string.moon_eclipse_span, format.time(from, ahead.zone), format.time(to, ahead.zone))

private fun kindName(kind: SolarEclipseKind): StringResource = when (kind) {
    SolarEclipseKind.Partial -> Res.string.moon_eclipse_partial
    SolarEclipseKind.Annular -> Res.string.moon_eclipse_annular
    SolarEclipseKind.Total -> Res.string.moon_eclipse_total
}

/** Two names of one full moon come from the engine at the same moment; a minute is far more than they differ by. */
private val SAME_MOON = 1.minutes
private const val PERCENT = 100

/** Under this many degrees of height the moon is at the horizon, for «والقمر يغرب». */
private const val NEAR_HORIZON = 2.0
