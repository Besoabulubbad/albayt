package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.Dock
import app.albayt.core.designsystem.component.DockLabels
import app.albayt.core.designsystem.component.HeadAccount
import app.albayt.core.designsystem.component.HeadMoon
import app.albayt.core.designsystem.component.MainHead
import app.albayt.core.designsystem.component.MainRow
import app.albayt.core.designsystem.component.MainSquare
import app.albayt.core.designsystem.component.MoonPhase
import app.albayt.core.designsystem.component.OnAirPill
import app.albayt.core.designsystem.component.PlaceMark
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.testing.SnapshotCase

/**
 * The pieces of the main page (design v10 H1 to H1c) and the dock (Q4b), each in its states. Sample copy only. Light
 * and dark at 100, 130 and 200 %, also at 320 dp.
 */
internal val homeSnapshots = listOf(
    SnapshotCase("mainPage", fullMatrix = true) { MainPageSheet() },
    SnapshotCase("mainHead") { MainHeadSheet() },
    SnapshotCase("dock", fullMatrix = true) { DockSheet() },
    SnapshotCase("moon") { MoonSheet() },
)

private val noop: () -> Unit = {}
private val moon = HeadMoon(lit = 0.31f, waxing = false, label = "القمر: هلال متناقص", onClick = noop)

/** H1b with a signed-in head: the square, a row that is on air, an open row and a closed one. */
@Composable
private fun MainPageSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s12)) {
    MainHead("البيت", moon, HeadAccount.Initials("س", "حسابي", noop), line = "الليلة ٢٥ من الشهر")
    MainSquare("قُرآن", AppIcon.Quran, noop)
    MainRow("ذِكر", AppIcon.OnAir, noop, mark = PlaceMark.OnAir("مباشر"))
    MainRow("ضِياء", AppIcon.Diyaa, noop)
    MainRow("فُرقان", AppIcon.Furqan, noop, mark = PlaceMark.Locked("مقفل"))
}

/** The head for a visitor (H1c), without a place, and before the moon is known. */
@Composable
private fun MainHeadSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s12)) {
    MainHead("البيت", moon, HeadAccount.SignIn("دخول", noop), line = "هلال متناقص")
    MainHead("البيت", null, HeadAccount.SignIn("دخول", noop))
    OnAirPill("مباشر", Modifier.padding(horizontal = Space.screenGutter), still = true)
}

private val dockLabels = DockLabels(play = "شغّل", pause = "أوقف", next = "الآية التالية")

@Composable
private fun DockSheet() = Column {
    Dock("البقرة ، الآية ١٥٢", playing = true, dockLabels, noop, noop, noop, line = "علي جابر ، تلاوة")
    Dock("آل عمران ، الآية ٢٠٠", playing = false, dockLabels, noop, noop, noop)
}

private val phases = listOf(
    0f to true,
    0.15f to true,
    0.5f to true,
    0.85f to true,
    1f to true,
    0.85f to false,
    0.5f to false,
    0.15f to false,
)

/** Waxing from new to full, then waning: the lit side moves from the right to the left. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoonSheet() = FlowRow(
    Modifier.padding(Space.screenGutter),
    horizontalArrangement = Arrangement.spacedBy(Space.s8),
    verticalArrangement = Arrangement.spacedBy(Space.s8),
) {
    phases.forEach { (lit, waxing) -> MoonPhase(lit, waxing, Size.tapTarget) }
}
