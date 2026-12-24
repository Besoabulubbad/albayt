package app.albayt.feature.home

import app.albayt.core.designsystem.component.HeadLine
import app.albayt.core.designsystem.component.LineAction
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.domain.MoonToday
import app.albayt.core.model.HijriMonth
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.testing.SnapshotCase

/**
 * The main page (design v10 H1, as a visitor sees it: H1c) in its states. Light and dark at 100, 130 and 200 %, also
 * at 320 dp.
 */
internal val homeSnapshots = listOf(
    SnapshotCase("home", fullMatrix = true) { HomeScreen(HomeUiState(moon), {}) },
    SnapshotCase("home_withPlace") {
        HomeScreen(HomeUiState(moon.copy(lunarNight = 25, lunarMonth = HijriMonth.Rajab)), {})
    },
    SnapshotCase("home_soon") { HomeScreen(HomeUiState(moon, soon = true), {}) },
    // A line under the head, as an update draws it (U1); the app's shell gives the real one.
    SnapshotCase("home_withLine") {
        HomeScreen(HomeUiState(moon), {}) {
            HeadLine("تحديث متوفر", AppIcon.Download, text = "الإصدار ١٫١", action = LineAction("حدّث") {})
        }
    },
    SnapshotCase("home_beforeTheMoon") { HomeScreen(HomeUiState(), {}) },
)

private val moon = MoonToday(
    phase = MoonPhaseName.WaningCrescent,
    litPercent = 31,
    waxing = false,
    litFraction = 0.31,
    ageDays = 24,
    nightsToNewMoon = 5,
    lunarNight = null,
)
