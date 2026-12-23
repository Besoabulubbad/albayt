package app.albayt.feature.home

import app.albayt.core.common.AppError
import app.albayt.core.domain.MoonToday
import app.albayt.core.domain.ReadingDay
import app.albayt.core.domain.ReadingWeek
import app.albayt.core.domain.TilawaToday
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.ui.ScreenState
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/**
 * الذكر (design v8 A1, as trimmed on 2026-12-03) in its states. Light and dark at 100, 130 and 200 %, also at
 * 320 dp.
 */
internal val homeSnapshots = listOf(
    SnapshotCase("home_reading", fullMatrix = true) { HomeScreen(reading, {}) },
    SnapshotCase("home_firstVisit", fullMatrix = true) { HomeScreen(firstVisit, {}) },
    SnapshotCase("home_finished") { HomeScreen(finished, {}) },
    SnapshotCase("home_error") { HomeScreen(failed, {}) },
)

private val moon = MoonToday(
    phase = MoonPhaseName.LastQuarter,
    litPercent = 46,
    waxing = false,
    litFraction = 0.46,
    ageDays = 22,
    nightsToNewMoon = 8,
    lunarNight = 23,
)

private fun week(vararg seconds: Long) = ReadingWeek(
    seconds.mapIndexed { i, s -> ReadingDay(LocalDate(2026, 11, 29).plus(DatePeriod(days = i)), s) },
)

private val reading = HomeUiState(
    moon = moon,
    tilawa = ScreenState.Content(TilawaToday(3, "البقرة", 22, 31, 25, finished = false)),
    week = week(1_800, 600, 0, 3_000, 0, 0, 0),
)

private val firstVisit = HomeUiState(
    moon = moon.copy(lunarNight = null),
    tilawa = ScreenState.Content(TilawaToday(1, "الفاتحة", 1, 11, null, finished = false)),
    week = week(0, 0, 0, 0, 0, 0, 0),
)

private val finished = reading.copy(
    tilawa = ScreenState.Content(TilawaToday(3, "البقرة", 22, 31, 31, finished = true)),
)

private val failed = reading.copy(
    tilawa = ScreenState.Error(AppError.Unexpected()),
)
