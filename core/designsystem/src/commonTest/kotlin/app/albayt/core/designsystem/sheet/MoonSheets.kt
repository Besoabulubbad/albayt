package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.CrescentHorizon
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.Fact
import app.albayt.core.designsystem.component.FactCard
import app.albayt.core.designsystem.component.FactColumns
import app.albayt.core.designsystem.component.FactRow
import app.albayt.core.designsystem.component.HorizonWords
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.MonthCell
import app.albayt.core.designsystem.component.MonthGrid
import app.albayt.core.designsystem.component.MoonHead
import app.albayt.core.designsystem.component.NightCard
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarAction
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.testing.SnapshotCase

/**
 * The pieces of the moon pages (design v10 H4, H5, H6, H10), each in its states. Sample copy only. The pages
 * themselves are always dark; here each piece is shown in both themes, at 100, 130 and 200 %, also at 320 dp.
 */
internal val moonSnapshots = listOf(
    SnapshotCase("moonTonight") { MoonTonightSheet() },
    SnapshotCase("moonMonth", fullMatrix = true) { MoonMonthSheet() },
    SnapshotCase("moonCrescent", fullMatrix = true) { MoonCrescentSheet() },
)

/** The moon's head, the fact with its icon, the facts side by side, and a row with three lines. */
@Composable
private fun MoonTonightSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
    MoonHead(lit = 0.31f, waxing = false, title = "الليلة ٢٥ من رجب", line = "هلال متناقص ، مضيء ٣١٫٠٪")
    FactCard(AppIcon.Here, "القمر الآن في الشرق", line = "ارتفاعه ٥٥° فوق الأفق")
    FactColumns(
        listOf(
            Fact("يشرق", "٤:٤٩ م", "الشمال الشرقي ، ٥٧°"),
            Fact("أعلاه", "١٢:٢٤ ص", "٨٥°"),
            Fact("يغرب", "لا يغرب"),
        ),
    )
    RowList {
        ListRow("بدر الشتاء", subtitle = "الليلة ، يكتمل ٤:٢٨ ص", note = "أقرب بدر إلى أقصر نهار")
        Divider()
        ListRow("الشهر", subtitle = "رجب ، ٣٠ ليلة", icon = AppIcon.Calendar)
    }
}

/** The month's bar with its arrows, one of them leading nowhere; the grid with tonight and a chosen night; the card. */
@Composable
private fun MoonMonthSheet() = Column {
    TopBar(
        title = "رجب",
        subtitle = "٣٠ ليلة",
        back = TopBarBack("رجوع") {},
        actions = listOf(
            TopBarAction(AppIcon.Earlier, "الشهر السابق", {}, outlined = true),
            TopBarAction(AppIcon.Later, "الشهر التالي", {}, outlined = true, enabled = false),
        ),
    )
    MonthGrid(cells = nights, selected = 9, onSelect = {})
    NightCard(
        title = "الليلة ١٠",
        line = "بدأت مع غروب الجمعة ١٨ ديسمبر ، ٥:٣٤ م",
        facts = listOf("يشرق ١:٠٢ م", "يغرب ٢:١٢ ص", "مضيء ٦٤٪"),
        modifier = Modifier.padding(top = Space.s10),
    )
}

private val names = mapOf(1 to "الهلال", 4 to "التربيع", 8 to "البدر", 12 to "التربيع", 14 to "المحاق")

/** Fourteen nights of a short month, from the crescent round to the dark moon; the eighth is tonight. */
private val nights = (1..14).map { night ->
    val waxing = night <= 8
    val lit = if (waxing) (night - 1) / 7f else (14 - night) / 6f
    MonthCell("$night", lit, waxing, spoken = "الليلة $night", label = names[night], tonight = night == 8)
}

private val words = HorizonWords(
    title = "الأفق الغربي عند غروب الشمس ، ٥:٤٨ م",
    sunset = "مغرب الشمس ، ٢٤٤°",
    crescent = "الهلال",
    degrees = { "$it°" },
)

/**
 * The horizon with a low crescent to the left, as from the north, and a high one to the right, as from the south,
 * which makes the scale grow; then the rows of facts.
 */
@Composable
private fun MoonCrescentSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
    CrescentHorizon(altitude = 4.8f, beside = -5.7f, tilt = 134f, words = words)
    CrescentHorizon(altitude = 17.5f, beside = 9.2f, tilt = 220f, words = words)
    RowList {
        FactRow("تغرب الشمس", "٥:٤٨ م")
        Divider()
        FactRow("يبقى بعد الشمس", "٣١ دقيقة")
    }
}
