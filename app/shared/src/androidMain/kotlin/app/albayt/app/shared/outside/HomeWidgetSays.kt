package app.albayt.app.shared.outside

import android.content.Context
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
import app.albayt.app.shared.resources.shell_dock_radio_on_air
import app.albayt.app.shared.resources.shell_dock_radio_station
import app.albayt.app.shared.resources.shell_dock_radio_stop
import app.albayt.core.designsystem.component.DialState
import app.albayt.core.designsystem.widget.MoonWidgetSays
import app.albayt.core.designsystem.widget.QuranWidgetPresses
import app.albayt.core.designsystem.widget.QuranWidgetRow
import app.albayt.core.designsystem.widget.QuranWidgetSays
import app.albayt.core.designsystem.widget.RadioWidgetSays
import app.albayt.core.designsystem.widget.WidgetForms
import app.albayt.core.designsystem.widget.WidgetMoon
import app.albayt.core.designsystem.widget.moonWidget
import app.albayt.core.designsystem.widget.quranWidget
import app.albayt.core.designsystem.widget.radioWidget
import app.albayt.core.domain.CityChoice
import app.albayt.core.domain.GetMoonChange
import app.albayt.core.domain.GetMoonTonight
import app.albayt.core.domain.GetOnAirNow
import app.albayt.core.domain.LastSearch
import app.albayt.core.domain.LastSearches
import app.albayt.core.domain.MonthCountChoice
import app.albayt.core.domain.Radio
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LanguageChoice
import app.albayt.core.model.RadioState
import app.albayt.feature.moon.moonOutside
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.getString
import kotlin.time.Instant

/** A widget as it is drawn now, true [until] then; null where only an event changes it. */
internal class DrawnWidget(val forms: WidgetForms, val until: Instant?)

/** What each widget says at this moment, in the app's words, and what changes it. */
internal class HomeWidgetSays(
    private val searches: LastSearches,
    private val radio: Radio,
    private val onAir: GetOnAirNow,
    private val moon: MoonOnTheHomeScreen,
    private val spoken: LanguageChoice,
) {
    private val format get() = AppFormatter(spoken.language.value)

    /** Tells each time what [widget] says may have changed, and once at first. */
    fun changes(widget: HomeWidget): Flow<Any?> = combine(
        when (widget) {
            HomeWidget.Quran -> searches(ROWS)
            HomeWidget.Radio -> radio.state
            HomeWidget.Moon -> moon.changes
        },
        spoken.language,
        ::Pair,
    )

    suspend fun draw(context: Context, widget: HomeWidget, presses: HomeWidgetPresses): DrawnWidget = when (widget) {
        HomeWidget.Quran -> quran(context, presses)
        HomeWidget.Radio -> radio(context, presses)
        HomeWidget.Moon -> moon.draw(context, presses)
    }

    private suspend fun quran(context: Context, presses: HomeWidgetPresses): DrawnWidget {
        val last = searches(ROWS).first()
        val rows = last.map { search ->
            QuranWidgetRow(search.text, search.day(), presses.open(WidgetDoor.Search(search.text)))
        }.ifEmpty {
            FirstSurahs.mapNotNull { surah ->
                radio.surahName(
                    surah,
                )?.let { QuranWidgetRow(format.surah(it), null, presses.open(WidgetDoor.Surah(surah))) }
            }
        }
        val says = QuranWidgetSays(
            title = getString(Res.string.outside_quran),
            search = getString(Res.string.outside_search),
            index = getString(Res.string.outside_index),
            juz = getString(Res.string.outside_juz),
            shelf = getString(Res.string.outside_shelf),
            rowsTitle = if (last.isEmpty()) null else getString(Res.string.outside_searched),
            rows = rows,
        )
        val opens = QuranWidgetPresses(
            search = presses.open(WidgetDoor.Search()),
            index = presses.open(WidgetDoor.Index),
            juz = presses.open(WidgetDoor.Juz),
            shelf = presses.open(WidgetDoor.Shelf),
        )
        return DrawnWidget(quranWidget(context, says, opens), if (last.isEmpty()) null else searches.changesAt())
    }

    private suspend fun radio(context: Context, presses: HomeWidgetPresses): DrawnWidget {
        val state = radio.state.value
        val now = onAir()
        val says = RadioWidgetSays(
            title = getString(Res.string.outside_radio),
            station = getString(Res.string.shell_dock_radio_station),
            now = now?.let { getString(Res.string.outside_radio_now, format.surah(it.surah)) },
            next = now?.let { getString(Res.string.outside_radio_next, format.surah(it.next)) },
            dial = getString(if (state.active) Res.string.shell_dock_radio_stop else Res.string.outside_radio_play),
            onAir = getString(Res.string.shell_dock_radio_on_air),
            state = when (state) {
                is RadioState.Loading -> DialState.Loading
                is RadioState.Playing -> DialState.Playing
                RadioState.Off, is RadioState.Failed, is RadioState.NoConnection -> DialState.Stopped
            },
            problem = when (state) {
                is RadioState.NoConnection -> getString(Res.string.outside_radio_needs_connection)
                is RadioState.Failed -> getString(Res.string.outside_radio_failed)
                else -> null
            },
        )
        val drawn = radioWidget(context, says, presses.dial(state.active), presses.open(WidgetDoor.Radio))
        return DrawnWidget(drawn, now?.changesAt)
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

/** The moon's widget: tonight's moon over the chosen city, or its phase alone. */
internal class MoonOnTheHomeScreen(
    private val cities: CityChoice,
    private val tonight: GetMoonTonight,
    private val change: GetMoonChange,
    count: MonthCountChoice,
) {
    val changes: Flow<Any?> = combine(cities.city, count.count) { city, by -> city?.id to by }

    suspend fun draw(context: Context, presses: HomeWidgetPresses): DrawnWidget {
        val city = cities.city.first()
        val moon = tonight(city)
        val words = moonOutside(moon)
        val says = MoonWidgetSays(
            title = words.title,
            night = words.night ?: words.phase,
            line = words.phaseAndNext.takeIf { words.night != null || it != words.phase },
            nightOfMonth = words.nightOfMonth ?: words.phase,
            lit = if (words.night == null) words.lit else words.phaseAndLit,
            riseAndSet = words.riseAndSet,
        )
        val drawn = moonWidget(
            context,
            WidgetMoon(moon.litFraction.toFloat(), moon.waxing, moon.sky?.southernSky == true),
            says,
            presses.open(WidgetDoor.Moon),
        )
        return DrawnWidget(drawn, change(city))
    }
}
