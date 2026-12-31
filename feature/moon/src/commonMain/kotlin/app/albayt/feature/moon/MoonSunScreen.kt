package app.albayt.feature.moon

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.ThemeMode
import app.albayt.core.designsystem.component.CompareHead
import app.albayt.core.designsystem.component.CompareRow
import app.albayt.core.designsystem.component.DayMark
import app.albayt.core.designsystem.component.DaySpan
import app.albayt.core.designsystem.component.DayUpLine
import app.albayt.core.designsystem.component.DelayBar
import app.albayt.core.designsystem.component.DelayBars
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.DrawingCard
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.SkyFromAbove
import app.albayt.core.designsystem.component.SkyPoint
import app.albayt.core.designsystem.component.SkyTrack
import app.albayt.core.designsystem.component.SkyWords
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.DayLine
import app.albayt.core.domain.MoonWithSun
import app.albayt.core.domain.RiseWeek
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.NightRise
import app.albayt.core.model.SkyPath
import app.albayt.core.model.UpSpan
import app.albayt.feature.moon.resources.Res
import app.albayt.feature.moon.resources.moon_autumn_delay
import app.albayt.feature.moon.resources.moon_autumn_near_few
import app.albayt.feature.moon.resources.moon_autumn_near_many
import app.albayt.feature.moon.resources.moon_autumn_near_two
import app.albayt.feature.moon.resources.moon_autumn_nearest_after
import app.albayt.feature.moon.resources.moon_autumn_nearest_before
import app.albayt.feature.moon.resources.moon_back
import app.albayt.feature.moon.resources.moon_delay_autumn
import app.albayt.feature.moon.resources.moon_delay_bar
import app.albayt.feature.moon.resources.moon_delay_title
import app.albayt.feature.moon.resources.moon_delay_week
import app.albayt.feature.moon.resources.moon_delay_week_two
import app.albayt.feature.moon.resources.moon_direction_e
import app.albayt.feature.moon.resources.moon_direction_n
import app.albayt.feature.moon.resources.moon_direction_s
import app.albayt.feature.moon.resources.moon_direction_w
import app.albayt.feature.moon.resources.moon_door_sun
import app.albayt.feature.moon.resources.moon_night
import app.albayt.feature.moon.resources.moon_no_time
import app.albayt.feature.moon.resources.moon_sun_all_night
import app.albayt.feature.moon.resources.moon_sun_climbs
import app.albayt.feature.moon.resources.moon_sun_heights
import app.albayt.feature.moon.resources.moon_sun_highest
import app.albayt.feature.moon.resources.moon_sun_midnight
import app.albayt.feature.moon.resources.moon_sun_moon
import app.albayt.feature.moon.resources.moon_sun_moonrise
import app.albayt.feature.moon.resources.moon_sun_moonset
import app.albayt.feature.moon.resources.moon_sun_paths_note
import app.albayt.feature.moon.resources.moon_sun_paths_title
import app.albayt.feature.moon.resources.moon_sun_rises_after
import app.albayt.feature.moon.resources.moon_sun_rises_before
import app.albayt.feature.moon.resources.moon_sun_rises_from
import app.albayt.feature.moon.resources.moon_sun_rose_after
import app.albayt.feature.moon.resources.moon_sun_rose_before
import app.albayt.feature.moon.resources.moon_sun_sets_in
import app.albayt.feature.moon.resources.moon_sun_summer
import app.albayt.feature.moon.resources.moon_sun_sun
import app.albayt.feature.moon.resources.moon_sun_sunrise
import app.albayt.feature.moon.resources.moon_sun_sunset
import app.albayt.feature.moon.resources.moon_sun_tomorrow_after
import app.albayt.feature.moon.resources.moon_sun_tomorrow_before
import app.albayt.feature.moon.resources.moon_sun_top
import app.albayt.feature.moon.resources.moon_sun_up_title
import app.albayt.feature.moon.resources.moon_sun_winter
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Instant

/**
 * The moon read against the sun, stateless (design v10 H8). Three drawings, each with one sentence under it: when
 * each is up across the day that holds tonight; the sky from above with both paths and the summer sun's; and how many
 * minutes later the moon rises each night, this week and in the week of the autumn full moon. Between them, the
 * numbers side by side. Always dark, like every moon page.
 */
@Composable
fun MoonSunScreen(state: MoonSunUiState, onIntent: (MoonPageIntent) -> Unit, modifier: Modifier = Modifier) {
    AppTheme(mode = ThemeMode.Dark) {
        val language = LocalAppLanguage.current
        val format = remember(language) { AppFormatter(language) }
        val sun = state.sun
        Column(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
            TopBar(
                title = stringResource(Res.string.moon_door_sun),
                subtitle = sun?.let {
                    stringResource(
                        Res.string.moon_night,
                        format.digits(it.night.number),
                        stringResource(monthName(it.night)),
                    )
                },
                back = TopBarBack(stringResource(Res.string.moon_back)) { onIntent(MoonPageIntent.Back) },
            )
            if (sun != null) {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = Space.s14),
                    verticalArrangement = Arrangement.spacedBy(Space.s8),
                ) {
                    WhenUp(sun, format)
                    Paths(sun, format)
                    SideBySide(sun, format)
                    Delays(sun, format)
                }
            }
            if (state.noNights) NoNights()
            if (state.unavailable && !state.noNights) NoCity({ onIntent(MoonPageIntent.Back) })
        }
    }
}

/** «متى يظهر كلٌّ منهما»: the day's line, and tonight's moonrise against the sunset, with tomorrow's. */
@Composable
private fun WhenUp(sun: MoonWithSun, format: AppFormatter) {
    val day = sun.day
    DrawingCard(title = stringResource(Res.string.moon_sun_up_title), text = riseSentence(sun, format)) {
        DayUpLine(
            sun = day.sunUp.map { day.span(it) },
            moon = day.moonUp.map { day.span(it) },
            moonMarks = day.moonUp.flatMap { up ->
                listOfNotNull(
                    up.rise?.let { DayMark(day.part(it.time), stringResource(Res.string.moon_sun_moonrise)) },
                    up.set?.let { DayMark(day.part(it.time), stringResource(Res.string.moon_sun_moonset)) },
                )
            },
            sunMarks = day.sunUp.flatMap { up ->
                listOfNotNull(
                    up.set?.let { DayMark(day.part(it.time), stringResource(Res.string.moon_sun_sunset)) },
                    up.rise?.let { DayMark(day.part(it.time), stringResource(Res.string.moon_sun_sunrise)) },
                )
            },
            middle = stringResource(Res.string.moon_sun_midnight),
        )
    }
}

private fun DayLine.part(at: Instant): Float = ((at - from) / (until - from)).toFloat()

private fun DayLine.span(up: UpSpan): DaySpan = DaySpan(part(up.from), part(up.until))

/**
 * «أشرق القمر قبل غروب الشمس بـ ٤٨ دقيقة ، ويبقى الليل كله. ليلة الغد يشرق بعد الغروب بـ ٢٤ دقيقة.» A moon that
 * has not risen yet «يشرق». Null on a night with no moonrise to tell.
 */
@Composable
private fun riseSentence(sun: MoonWithSun, format: AppFormatter): String? {
    val tonight = sun.tonight
    val after = tonight?.afterSunsetMinutes
    val rise = tonight?.rise
    if (after == null || rise == null) return null
    val risen = rise.time <= sun.asOf
    val first = stringResource(
        when {
            after < 0 && risen -> Res.string.moon_sun_rose_before
            after < 0 -> Res.string.moon_sun_rises_before
            risen -> Res.string.moon_sun_rose_after
            else -> Res.string.moon_sun_rises_after
        },
        bySpan(abs(after), format),
    )
    val whole = if (sun.allNight) format.parts(first, stringResource(Res.string.moon_sun_all_night)) else first
    val next = sun.tomorrow?.afterSunsetMinutes?.let { tomorrow ->
        stringResource(
            if (tomorrow >= 0) Res.string.moon_sun_tomorrow_after else Res.string.moon_sun_tomorrow_before,
            bySpan(abs(tomorrow), format),
        )
    }
    return listOfNotNull(whole, next).joinToString(" ") { "$it." }
}

/** «من أين يأتيان وإلى أين»: the sky from above with the three paths, and what tonight's heights say. */
@Composable
private fun Paths(sun: MoonWithSun, format: AppFormatter) {
    val moonTop = sun.moon.highest?.let { degrees(it.altitude, format) }
    val sunTop = sun.sun.highest?.let { degrees(it.altitude, format) }
    val moonName = stringResource(Res.string.moon_sun_moon)
    val sunName = stringResource(Res.string.moon_sun_sun)
    // The winter full moon's sentence names northern directions and a moon overhead: said only where both hold.
    val overhead = (sun.moon.highest?.altitude ?: 0.0) >= OVERHEAD
    val sentence = when {
        sun.winterFullMoon && sun.city.place.latitude > 0 && overhead -> stringResource(Res.string.moon_sun_winter)
        moonTop != null && sunTop != null -> stringResource(Res.string.moon_sun_heights, moonTop, sunTop)
        else -> null
    }
    DrawingCard(
        title = stringResource(Res.string.moon_sun_paths_title),
        note = stringResource(Res.string.moon_sun_paths_note),
        text = sentence,
    ) {
        SkyFromAbove(
            moon = sun.moon.track(moonTop?.let { stringResource(Res.string.moon_sun_top, moonName, it) }),
            sun = sun.sun.track(sunTop?.let { stringResource(Res.string.moon_sun_top, sunName, it) }),
            summerSun = sun.summerSun.track(null),
            words = SkyWords(
                north = stringResource(Res.string.moon_direction_n),
                south = stringResource(Res.string.moon_direction_s),
                east = stringResource(Res.string.moon_direction_e),
                west = stringResource(Res.string.moon_direction_w),
                moon = moonName,
                sun = sunName,
                summerSun = stringResource(Res.string.moon_sun_summer),
            ),
        )
    }
}

private fun SkyPath.track(top: String?): SkyTrack =
    SkyTrack(points.map { SkyPoint(it.azimuth.toFloat(), it.altitude.toFloat()) }, top)

/** The numbers side by side: where each rises and sets, how high each gets, and how steeply each climbs. */
@Composable
private fun SideBySide(sun: MoonWithSun, format: AppFormatter) {
    val moonName = stringResource(Res.string.moon_sun_moon)
    val sunName = stringResource(Res.string.moon_sun_sun)

    @Composable
    fun Measure(name: StringResource, ofMoon: Double?, ofSun: Double?) {
        val none = stringResource(Res.string.moon_no_time)
        val first = ofMoon?.let { degrees(it, format) } ?: none
        val second = ofSun?.let { degrees(it, format) } ?: none
        val title = stringResource(name)
        val says = format.parts(
            title,
            stringResource(Res.string.moon_sun_top, moonName, first),
            stringResource(Res.string.moon_sun_top, sunName, second),
        )
        Divider()
        CompareRow(title, first, second, says)
    }
    RowList {
        CompareHead(moonName, sunName)
        Measure(Res.string.moon_sun_rises_from, sun.moon.rise?.azimuth, sun.sun.rise?.azimuth)
        Measure(Res.string.moon_sun_highest, sun.moon.highest?.altitude, sun.sun.highest?.altitude)
        Measure(Res.string.moon_sun_sets_in, sun.moon.set?.azimuth, sun.sun.set?.azimuth)
        Measure(Res.string.moon_sun_climbs, sun.moon.riseAngle, sun.sun.riseAngle)
    }
}

/** «كل ليلة يتأخر شروقه»: this week's bars, the autumn week's under them on the same scale, and what autumn does. */
@Composable
private fun Delays(sun: MoonWithSun, format: AppFormatter) {
    val colors = AppTheme.colors
    val quiet = AppTheme.text.caption.copy(color = colors.textMuted)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.screenGutter)
            .background(colors.surface, RoundedCornerShape(Radius.card))
            .padding(horizontal = Space.s14, vertical = Space.s12),
    ) {
        BasicText(
            stringResource(Res.string.moon_delay_title),
            style = AppTheme.text.subhead.copy(color = colors.text),
            modifier = Modifier.semantics { heading() },
        )
        BasicText(weekCaption(sun.week, format), style = quiet)
        DelayBars(bars(sun.week, format))
        val autumn = sun.autumnWeek ?: return@Column
        val date = sun.autumnFullMoon.toLocalDateTime(sun.zone).date
        BasicText(
            stringResource(
                Res.string.moon_delay_autumn,
                stringResource(monthOfYear(date.month.ordinal)),
                format.digits(date.year),
            ),
            style = quiet,
            modifier = Modifier.padding(top = Space.s12),
        )
        DelayBars(bars(autumn.copy(tonight = NO_NIGHT), format))
        autumnSentence(autumn, sun, format)?.let {
            BasicText(
                it,
                style = AppTheme.text.meta.copy(color = colors.textMuted),
                modifier = Modifier.padding(top = Space.s8),
            )
        }
    }
}

@Composable
private fun bars(week: RiseWeek, format: AppFormatter): List<DelayBar> = week.nights.map { night ->
    val delay = night.delayMinutes?.roundToInt()
    val number = format.digits(night.night.number)
    val none = stringResource(Res.string.moon_no_time)
    DelayBar(
        minutes = (delay ?: 0).toFloat(),
        value = delay?.let { format.digits(it) } ?: none,
        label = number,
        says = stringResource(Res.string.moon_delay_bar, number, delay?.let { minutes(it, format) } ?: none),
        tonight = night.night.number == week.tonight,
    )
}

/** «بالدقائق ، في ليالي رجب ١٣ إلى ١٩»; a week that crosses two months names both. */
@Composable
private fun weekCaption(week: RiseWeek, format: AppFormatter): String {
    val first = week.nights.firstOrNull()?.night ?: return ""
    val last = week.nights.last().night
    return if (first.month == last.month && first.conjunction == last.conjunction) {
        stringResource(
            Res.string.moon_delay_week,
            stringResource(monthName(first)),
            format.digits(first.number),
            format.digits(last.number),
        )
    } else {
        stringResource(
            Res.string.moon_delay_week_two,
            stringResource(monthName(first)),
            format.digits(first.number),
            stringResource(monthName(last)),
            format.digits(last.number),
        )
    }
}

/**
 * «في الخريف يتأخر ٢٦ دقيقة فقط ، فيشرق القمر قريبًا من غروب الشمس ٣ ليالٍ متتالية. مساء الخميس ١٦ سبتمبر ٢٠٢٧ يشرق
 * ٦:٤٣ م ، بعد الغروب بدقيقتين.»
 */
@Composable
private fun autumnSentence(week: RiseWeek, sun: MoonWithSun, format: AppFormatter): String? {
    val least = week.leastDelay ?: return null
    val delay = stringResource(Res.string.moon_autumn_delay, minutes(least.roundToInt(), format))
    val near = week.nightsNearSunset
    val run = when {
        near < 2 -> null
        near == 2 -> stringResource(Res.string.moon_autumn_near_two)
        near <= FEW -> stringResource(Res.string.moon_autumn_near_few, format.digits(near))
        else -> stringResource(Res.string.moon_autumn_near_many, format.digits(near))
    }
    val first = (if (run != null) format.parts(delay, run) else delay) + "."
    val nearest = week.nearestSunset?.let { nearestSentence(it, sun, format) }
    return listOfNotNull(first, nearest).joinToString(" ")
}

@Composable
private fun nearestSentence(night: NightRise, sun: MoonWithSun, format: AppFormatter): String? {
    val rise = night.rise ?: return null
    val after = night.afterSunsetMinutes ?: return null
    return stringResource(
        if (after >= 0) Res.string.moon_autumn_nearest_after else Res.string.moon_autumn_nearest_before,
        evening(night.night.began, sun.zone, format, sun.asOf),
        format.time(rise.time, sun.zone),
        byMinutes(abs(after).roundToInt().coerceAtLeast(1), format),
    )
}

/** From this height the moon "passes overhead". */
private const val OVERHEAD = 75.0

/** No night of a week that is not this week is tonight. */
private const val NO_NIGHT = -1

/** Up to ten of a thing take the plural of few. */
private const val FEW = 10
