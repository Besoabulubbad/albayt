package app.albayt.app.shared.outside

import android.content.Context
import android.widget.RemoteViews
import androidx.compose.ui.unit.LayoutDirection
import app.albayt.app.shared.WidgetDoor
import app.albayt.app.shared.resources.Res
import app.albayt.app.shared.resources.outside_friday
import app.albayt.app.shared.resources.outside_index
import app.albayt.app.shared.resources.outside_juz
import app.albayt.app.shared.resources.outside_monday
import app.albayt.app.shared.resources.outside_quran
import app.albayt.app.shared.resources.outside_radio
import app.albayt.app.shared.resources.outside_radio_failed
import app.albayt.app.shared.resources.outside_radio_needs_connection
import app.albayt.app.shared.resources.outside_radio_next
import app.albayt.app.shared.resources.outside_radio_now
import app.albayt.app.shared.resources.outside_radio_play
import app.albayt.app.shared.resources.outside_radio_settings
import app.albayt.app.shared.resources.outside_saturday
import app.albayt.app.shared.resources.outside_search
import app.albayt.app.shared.resources.outside_searched
import app.albayt.app.shared.resources.outside_shelf
import app.albayt.app.shared.resources.outside_sunday
import app.albayt.app.shared.resources.outside_thursday
import app.albayt.app.shared.resources.outside_today
import app.albayt.app.shared.resources.outside_tuesday
import app.albayt.app.shared.resources.outside_wednesday
import app.albayt.app.shared.resources.outside_yesterday
import app.albayt.app.shared.resources.shell_dock_radio_stop
import app.albayt.core.common.AppClock
import app.albayt.core.common.AppResult
import app.albayt.core.common.getOrNull
import app.albayt.core.common.runCatchingApp
import app.albayt.core.designsystem.component.DialState
import app.albayt.core.designsystem.component.PageStar
import app.albayt.core.designsystem.widget.MoonWidgetSays
import app.albayt.core.designsystem.widget.QuranWidgetDay
import app.albayt.core.designsystem.widget.QuranWidgetPresses
import app.albayt.core.designsystem.widget.QuranWidgetRow
import app.albayt.core.designsystem.widget.QuranWidgetSays
import app.albayt.core.designsystem.widget.RadioWidgetPresses
import app.albayt.core.designsystem.widget.RadioWidgetSays
import app.albayt.core.designsystem.widget.WidgetDrawing
import app.albayt.core.designsystem.widget.WidgetMoon
import app.albayt.core.designsystem.widget.WidgetRoom
import app.albayt.core.designsystem.widget.WidgetSun
import app.albayt.core.designsystem.widget.moonWidget
import app.albayt.core.designsystem.widget.quranWidget
import app.albayt.core.designsystem.widget.radioWidget
import app.albayt.core.domain.CityChoice
import app.albayt.core.domain.DailyKind
import app.albayt.core.domain.DailyReading
import app.albayt.core.domain.GetMoonChange
import app.albayt.core.domain.GetMoonTonight
import app.albayt.core.domain.GetOnAirNow
import app.albayt.core.domain.GetStarsAroundMoon
import app.albayt.core.domain.LastSearch
import app.albayt.core.domain.LastSearches
import app.albayt.core.domain.MonthCountChoice
import app.albayt.core.domain.Radio
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LanguageChoice
import app.albayt.core.model.RadioState
import app.albayt.core.platform.MotionSettings
import app.albayt.core.ui.label
import app.albayt.core.ui.turn
import app.albayt.feature.dhikr.dailyOutside
import app.albayt.feature.moon.moonOutside
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.getString
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * A widget as it is now, true [until] then; null where only an event changes it. [views] draws it for the widget of a
 * number, as the person wants that one, in a room.
 */
internal class DrawnWidget(
    val until: Instant?,
    val views: suspend (id: Int, choice: WidgetChoice, room: WidgetRoom) -> RemoteViews,
)

/** What each widget says at this moment, in the app's words, and what changes it. */
internal class HomeWidgetSays(
    private val searches: LastSearches,
    private val radio: Radio,
    private val onAir: GetOnAirNow,
    private val daily: DailyReading,
    private val moon: MoonOnTheHomeScreen,
    private val spoken: LanguageChoice,
    private val motion: MotionSettings,
) {
    private val format get() = AppFormatter(spoken.language.value)
    private val rtl get() = spoken.language.value.direction == LayoutDirection.Rtl

    /** Tells each time what [widget] says may have changed, and once at first. */
    fun changes(widget: HomeWidget): Flow<Any?> = combine(
        when (widget) {
            HomeWidget.Quran -> combine(searches(ROWS), daily.day, ::Pair)
            HomeWidget.Radio -> combine(radio.state, radio.station, ::Pair)
            HomeWidget.Moon -> moon.changes
        },
        spoken.language,
        ::Pair,
    )

    /** [widget] now; [bright] says whether the wallpaper behind it is one the phone writes on in black. */
    suspend fun draw(
        context: Context,
        widget: HomeWidget,
        presses: HomeWidgetPresses,
        bright: () -> Boolean = context::brightWallpaper,
    ): DrawnWidget = when (widget) {
        HomeWidget.Quran -> quran(context, presses, bright)
        HomeWidget.Radio -> radio(context, presses, bright)
        HomeWidget.Moon -> moon.draw(context, presses, rtl, bright)
    }

    private suspend fun quran(context: Context, presses: HomeWidgetPresses, bright: () -> Boolean): DrawnWidget {
        val last = searches(ROWS).first()
        val rows = last.map { search ->
            QuranWidgetRow(search.text, search.day(), presses.open(WidgetDoor.Search(search.text)))
        }.ifEmpty {
            FirstSurahs.mapNotNull { surah ->
                val name = radio.surahName(surah) ?: return@mapNotNull null
                QuranWidgetRow(format.surah(name), null, presses.open(WidgetDoor.Surah(surah)))
            }
        }
        val day = (daily.day.first() as? AppResult.Success)?.value
        val now = daily.now()
        val reading = day?.let { dailyOutside(it, now) }?.let { said ->
            QuranWidgetDay(said.title, said.line, said.next, said.kind.sun(), presses.open(WidgetDoor.Daily(said.page)))
        }
        val says = QuranWidgetSays(
            title = getString(Res.string.outside_quran),
            search = getString(Res.string.outside_search),
            index = getString(Res.string.outside_index),
            juz = getString(Res.string.outside_juz),
            shelf = getString(Res.string.outside_shelf),
            day = reading,
            rowsTitle = if (last.isEmpty()) null else getString(Res.string.outside_searched),
            rows = rows,
        )
        val opens = QuranWidgetPresses(
            search = presses.open(WidgetDoor.Search()),
            index = presses.open(WidgetDoor.Index),
            juz = presses.open(WidgetDoor.Juz),
            shelf = presses.open(WidgetDoor.Shelf),
        )
        // «اليوم» ends at midnight, and the recitation that comes next is another once its time has come.
        val until = day?.sittings.orEmpty().map { it.at }.filter { it > now }.plus(searches.changesAt()).min()
        return DrawnWidget(until) { _, choice, room ->
            val drawing = WidgetDrawing(context, room, choice.look, rtl, bright())
            quranWidget(drawing, says, opens, withDay = choice.extra)
        }
    }

    private suspend fun radio(context: Context, presses: HomeWidgetPresses, bright: () -> Boolean): DrawnWidget {
        val state = radio.state.value
        val station = radio.station.first()
        val now = onAir(station)
        val says = RadioWidgetSays(
            title = getString(Res.string.outside_radio),
            station = getString(station.label),
            now = now?.let { getString(Res.string.outside_radio_now, format.surah(it.surah)) },
            next = now?.let { getString(Res.string.outside_radio_next, format.surah(it.next)) },
            settings = getString(Res.string.outside_radio_settings),
            play = getString(if (state.active) Res.string.shell_dock_radio_stop else Res.string.outside_radio_play),
            still = motion.reduceMotion,
            state = when (state) {
                is RadioState.Loading -> DialState.Loading
                is RadioState.Playing -> DialState.Playing
                RadioState.Off, is RadioState.Failed -> DialState.Stopped
                is RadioState.NoConnection -> DialState.Off
            },
            problem = when (state) {
                is RadioState.NoConnection -> getString(Res.string.outside_radio_needs_connection)
                is RadioState.Failed -> getString(Res.string.outside_radio_failed)
                else -> null
            },
        )
        return DrawnWidget(now?.changesAt) { id, choice, room ->
            radioWidget(
                WidgetDrawing(context, room, choice.look, rtl, bright()),
                says,
                RadioWidgetPresses(presses.dial(state.active), presses.settings(id), presses.open(WidgetDoor.Radio)),
            )
        }
    }

    private companion object {
        const val ROWS = 3

        /** الكهف، يس، الملك: what the large widget opens quickly before anything was searched for (§28). */
        val FirstSurahs = listOf(18, 36, 67)
    }
}

/** «اليوم», «أمس», or the day of the week; nothing from a week on, when a day's name would say another day. */
private suspend fun LastSearch.day(): String? = when {
    daysAgo == 0 -> getString(Res.string.outside_today)
    daysAgo == 1 -> getString(Res.string.outside_yesterday)
    daysAgo < DAYS_OF_THE_WEEK -> getString(
        when (on.dayOfWeek) {
            DayOfWeek.SATURDAY -> Res.string.outside_saturday
            DayOfWeek.SUNDAY -> Res.string.outside_sunday
            DayOfWeek.MONDAY -> Res.string.outside_monday
            DayOfWeek.TUESDAY -> Res.string.outside_tuesday
            DayOfWeek.WEDNESDAY -> Res.string.outside_wednesday
            DayOfWeek.THURSDAY -> Res.string.outside_thursday
            DayOfWeek.FRIDAY -> Res.string.outside_friday
        },
    )
    else -> null
}

private const val DAYS_OF_THE_WEEK = 7

private fun DailyKind.sun(): WidgetSun = when (this) {
    DailyKind.Dawn -> WidgetSun.Dawn
    DailyKind.Morning -> WidgetSun.Morning
    DailyKind.Evening -> WidgetSun.Evening
    DailyKind.Own -> WidgetSun.Own
}

/**
 * The moon's widget: tonight's moon over the chosen city, or its phase alone. While the moon is up it turns with the
 * sky, and the widget is drawn again each [TURNS_IN], in which it has turned by a few degrees.
 */
internal class MoonOnTheHomeScreen(
    private val cities: CityChoice,
    private val tonight: GetMoonTonight,
    private val change: GetMoonChange,
    private val around: GetStarsAroundMoon,
    private val clock: AppClock,
    count: MonthCountChoice,
) {
    val changes: Flow<Any?> = combine(cities.city, count.count) { city, by -> city?.id to by }

    suspend fun draw(
        context: Context,
        presses: HomeWidgetPresses,
        rtl: Boolean,
        bright: () -> Boolean,
    ): DrawnWidget {
        val city = cities.city.first()
        val moon = tonight(city)
        val words = moonOutside(moon)
        val says = MoonWidgetSays(
            title = words.title,
            night = words.night ?: words.phase,
            line = words.phaseAndNext.takeIf { words.night != null || it != words.phase },
            phase = words.phase,
            nightOfMonth = words.nightOfMonth ?: words.phase,
            lit = if (words.night == null) words.lit else words.phaseAndLit,
            riseAndSet = words.riseAndSet,
        )
        // A sky whose stars cannot be read is a sky with none: the moon is there all the same.
        val stars = runCatchingApp { around(city) }.getOrNull().orEmpty().map {
            PageStar(it.across.toFloat(), it.up.toFloat(), it.magnitude.toFloat(), it.warmth.toFloat())
        }
        fun drawn(withStars: Boolean) = WidgetMoon(
            lit = moon.litFraction.toFloat(),
            waxing = moon.waxing,
            turn = moon.stand.turn(),
            stars = if (withStars) stars else emptyList(),
        )
        val opens = presses.open(WidgetDoor.Moon)
        val changes = change(city)
        val until = if (moon.sky?.up == true) minOf(changes, clock.now() + TURNS_IN) else changes
        return DrawnWidget(until) { _, choice, room ->
            val drawing = WidgetDrawing(context, room, choice.look, rtl, bright())
            moonWidget(drawing, drawn(withStars = choice.extra), says, opens)
        }
    }

    private companion object {
        val TURNS_IN = 30.minutes
    }
}
