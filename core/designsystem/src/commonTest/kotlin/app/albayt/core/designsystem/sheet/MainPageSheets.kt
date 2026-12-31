package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.Dock
import app.albayt.core.designsystem.component.DockLabels
import app.albayt.core.designsystem.component.HeadAccount
import app.albayt.core.designsystem.component.HeadLine
import app.albayt.core.designsystem.component.HeadMoon
import app.albayt.core.designsystem.component.LevelBar
import app.albayt.core.designsystem.component.LineAction
import app.albayt.core.designsystem.component.MainHead
import app.albayt.core.designsystem.component.MainRow
import app.albayt.core.designsystem.component.MainSquare
import app.albayt.core.designsystem.component.MarkMessage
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
    SnapshotCase("dockLoading") { DockLoadingSheet() },
    SnapshotCase("dockFailed", fullMatrix = true) { DockFailedSheet() },
    SnapshotCase("moon") { MoonSheet() },
    SnapshotCase("headLine", fullMatrix = true) { HeadLineSheet() },
    // From «ثبّت» until Android's installer is done: the ring where the button was (drawn still), and what becomes
    // of the app then, in the longest of its three sentences and in the shortest.
    SnapshotCase("headLineWorking", fullMatrix = true) {
        Column {
            HeadLineInstalling("يُغلق البيت ويفتح من جديد.")
            HeadLineInstalling("يُغلق البيت ويبقى مغلقًا ، ويُفتح من أيقونته.")
        }
    },
    SnapshotCase("markMessage", fullMatrix = true) { MarkMessageSheet() },
)

private val noop: () -> Unit = {}

@Composable
private fun HeadLineInstalling(after: String) = HeadLine(
    title = "يُثبَّت التحديث",
    icon = AppIcon.Download,
    text = after,
    action = LineAction("ثبّت", noop),
    working = true,
    still = true,
)

private val moon = HeadMoon(lit = 0.31f, waxing = false, label = "القمر: هلال متناقص", onClick = noop)

/** H1b with a signed-in head: the square, and the row as it is on air and as it is on any other day. */
@Composable
private fun MainPageSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s12)) {
    MainHead("البيت", moon, HeadAccount.Initials("س", "حسابي", onClick = noop), line = "الليلة ٢٥ من الشهر")
    MainSquare("قُرآن", AppIcon.Quran, noop)
    MainRow("ذِكر", AppIcon.OnAir, noop, mark = PlaceMark.OnAir("مباشر"))
    MainRow("ذِكر", AppIcon.OnAir, noop)
}

/** The head for a visitor (H1c), without a place, and before the moon is known. */
@Composable
private fun MainHeadSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s12)) {
    MainHead("البيت", moon, HeadAccount.SignIn("دخول", noop), line = "هلال متناقص")
    MainHead("البيت", null, HeadAccount.SignIn("دخول", noop))
    OnAirPill("مباشر", Modifier.padding(horizontal = Space.screenGutter), still = true)
}

/** The line under the head as the app's update draws it: ready (U1), on its way (U2), here, and stopped (U5). */
@Composable
private fun HeadLineSheet() = Column {
    HeadLine("تحديث متوفر", AppIcon.Download, text = "الإصدار ١٫١", action = LineAction("حدّث", noop))
    HeadLine("يُنزَّل التحديث ، ٤٠٪", AppIcon.Download, text = "أكمل ما تفعل ، ونخبرك حين يجهز.", progress = 0.4f)
    HeadLine("التحديث جاهز", AppIcon.Download, text = "الإصدار ١٫١", action = LineAction("ثبّت", noop))
    HeadLine("تعذّر التحديث", AppIcon.Warning, text = "لا اتصال الآن.", action = LineAction("أعد المحاولة", noop))
    HeadLine("تحديث متوفر", AppIcon.Download)
}

/** The page of a required update (U4): with its button, and while the version is on its way. */
@Composable
private fun MarkMessageSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s32)) {
    MarkMessage("حدّث البيت لتكمل", "هذه النسخة لم تعد تعمل. التحديث يأخذ دقيقة.", caption = "الإصدار ١٫١ ، ٢٤ م.ب") {
        Button("حدّث", noop, Modifier.fillMaxWidth())
    }
    MarkMessage("حدّث البيت لتكمل", "هذه النسخة لم تعد تعمل. التحديث يأخذ دقيقة.") {
        LevelBar(0.4f, Modifier.fillMaxWidth())
    }
}

private val dockLabels =
    DockLabels(play = "شغّل", pause = "أوقف", close = "أغلق المشغّل", loading = "يُحمَّل الصوت")

/** The dock (Q4b, ADR 0051) playing, and paused with no second line: play or pause, the words, and close. */
@Composable
private fun DockSheet() = Column {
    Dock(
        title = "البقرة ، الآية ١٥٢",
        playing = true,
        labels = dockLabels,
        onPlayPause = noop,
        onOpen = noop,
        onClose = noop,
        line = "علي جابر ، تلاوة",
    )
    Dock(
        title = "آل عمران ، الآية ٢٠٠",
        playing = false,
        labels = dockLabels,
        onPlayPause = noop,
        onOpen = noop,
        onClose = noop,
    )
}

/**
 * A sound that failed (the design's answers of 30 December 2026): why stands in the second line's place, and the
 * button is play. The second is the longest sentence a cause has, to show that it is not cut.
 */
@Composable
private fun DockFailedSheet() = Column {
    listOf("انقطع الاتصال ، فتوقفت التلاوة.", "ملف التلاوة على هاتفك تالف ، احذفه ونزّله من جديد.").forEach { why ->
        Dock(
            title = "البقرة ، الآية ١٥٢",
            playing = false,
            labels = dockLabels,
            onPlayPause = noop,
            onOpen = noop,
            onClose = noop,
            line = "علي جابر ، تلاوة",
            problem = why,
        )
    }
}

/** The sound is being fetched: the ring around the play button, held still so the picture is the same every time. */
@Composable
private fun DockLoadingSheet() = Column {
    Dock(
        title = "البقرة ، الآية ١٥٢",
        playing = true,
        labels = dockLabels,
        onPlayPause = noop,
        onOpen = noop,
        onClose = noop,
        line = "علي جابر ، تلاوة",
        loading = true,
        reducedMotion = true,
    )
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

/**
 * Waxing from new to full, then waning: the lit side moves from the right to the left. Spaced widely enough that
 * each moon's light is seen whole.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoonSheet() = FlowRow(
    Modifier.padding(Space.screenGutter),
    horizontalArrangement = Arrangement.spacedBy(Space.s32),
    verticalArrangement = Arrangement.spacedBy(Space.s32),
) {
    phases.forEach { (lit, waxing) -> MoonPhase(lit, waxing, Size.tapTarget) }
}
