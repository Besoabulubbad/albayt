package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.DayState
import app.albayt.core.designsystem.component.MoonPhase
import app.albayt.core.designsystem.component.MoonRow
import app.albayt.core.designsystem.component.MoonRowState
import app.albayt.core.designsystem.component.PagerDots
import app.albayt.core.designsystem.component.ScopeTileItem
import app.albayt.core.designsystem.component.ScreenTitle
import app.albayt.core.designsystem.component.SectionTiles
import app.albayt.core.designsystem.component.TilawaCard
import app.albayt.core.designsystem.component.TilawaCardState
import app.albayt.core.designsystem.component.VerseCard
import app.albayt.core.designsystem.component.VerseSize
import app.albayt.core.designsystem.component.WeekDay
import app.albayt.core.designsystem.component.WeekStrip
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Layout
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.testing.SnapshotCase

/**
 * The pieces of الذكر (A1, design v8 §6): the title, the moon row and the moon's phases, the تلاوة card, تذكرة, the
 * section tiles and the week strip. Sample copy only. Light and dark at 100, 130 and 200 %, also at 320 dp.
 */
internal val homeSnapshots = listOf(
    SnapshotCase("moon", fullMatrix = true) { MoonSheet() },
    SnapshotCase("tilawaCard", fullMatrix = true) { TilawaSheet() },
    SnapshotCase("dhikrBits", fullMatrix = true) { DhikrBitsSheet() },
)

private val noop: () -> Unit = {}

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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoonSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s16)) {
    ScreenTitle("الذكر", subtitle = "الأربعاء ، الليلة ٢٣ من الشهر")
    MoonRow(
        MoonRowState("القمر: تربيع أخير", "مضيء ٤٦٪ ، عمره ٢٢ يومًا ، المحاق بعد ٨ ليالٍ", lit = 0.46f, waxing = false),
        onClick = noop,
        modifier = Modifier.padding(horizontal = Layout.screenPadding),
    )
    // Waxing from new to full, then waning: the lit side moves from the right to the left.
    FlowRow(
        Modifier.padding(horizontal = Layout.screenPadding),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        verticalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        phases.forEach { (lit, waxing) -> MoonPhase(lit, waxing, Size.moonRow) }
    }
}

@Composable
private fun TilawaSheet() = Column(
    Modifier.padding(Layout.screenPadding),
    verticalArrangement = Arrangement.spacedBy(Space.s16),
) {
    val state = TilawaCardState(
        overline = "تلاوة اليوم",
        reminder = "٥:٣٠ ص",
        portion = "الحزب ٣",
        place = "البقرة ، الصفحات ٢٢–٣١",
        progress = "قرأت ٣ صفحات من ١٠",
        fraction = 0.3f,
        ringLabel = "٣/١٠",
        action = "أكمل من الصفحة ٢٥",
    )
    TilawaCard(state, onContinue = noop)
    TilawaCard(
        state.copy(reminder = null, progress = "لم تبدأ بعد", fraction = 0f, ringLabel = "٠/١٠", action = "ابدأ"),
        onContinue = noop,
    )
}

@Composable
private fun DhikrBitsSheet() = Column(
    Modifier.padding(Layout.screenPadding),
    verticalArrangement = Arrangement.spacedBy(Space.s16),
) {
    VerseCard(
        ref = "الفاتحة ٢",
        words = fatiha2,
        highlighted = setOf(2, 3),
        size = VerseSize.Hero,
        overline = "تذكرة",
        footer = { PagerDots(count = 3, current = 2) },
    )
    SectionTiles(
        listOf(
            ScopeTileItem(AppIcon.SectionStudy, "ادرس", onClick = noop),
            ScopeTileItem(AppIcon.SectionDiyaa, "الضياء", onClick = noop),
            ScopeTileItem(AppIcon.SectionFurqan, "الفرقان", soon = "قريبًا"),
        ),
    )
    WeekStrip(
        title = "وقتك مع القرآن هذا الأسبوع",
        total = "٢ س ١٠ د",
        days = listOf(
            WeekDay("ح", DayState.Finished),
            WeekDay("ن", DayState.Finished),
            WeekDay("ث", DayState.Started),
            WeekDay("ر", DayState.None),
            WeekDay("خ", DayState.Finished),
            WeekDay("ج", DayState.None),
            WeekDay("س", DayState.Started),
        ),
        spoken = "٣ أيام من ٧ ، ساعتان و١٠ دقائق",
    )
}
