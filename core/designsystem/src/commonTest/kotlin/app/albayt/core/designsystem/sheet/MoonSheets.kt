package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.CompareHead
import app.albayt.core.designsystem.component.CompareRow
import app.albayt.core.designsystem.component.CompassRing
import app.albayt.core.designsystem.component.CompassWords
import app.albayt.core.designsystem.component.CrescentHorizon
import app.albayt.core.designsystem.component.DayMark
import app.albayt.core.designsystem.component.DaySpan
import app.albayt.core.designsystem.component.DayUpLine
import app.albayt.core.designsystem.component.DelayBar
import app.albayt.core.designsystem.component.DelayBars
import app.albayt.core.designsystem.component.DialWords
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.DrawingCard
import app.albayt.core.designsystem.component.Fact
import app.albayt.core.designsystem.component.FactCard
import app.albayt.core.designsystem.component.FactColumns
import app.albayt.core.designsystem.component.FactRow
import app.albayt.core.designsystem.component.HeightDial
import app.albayt.core.designsystem.component.HorizonWords
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.MonthCell
import app.albayt.core.designsystem.component.MonthGrid
import app.albayt.core.designsystem.component.MoonHead
import app.albayt.core.designsystem.component.NightCard
import app.albayt.core.designsystem.component.OrbitFromAbove
import app.albayt.core.designsystem.component.OrbitWords
import app.albayt.core.designsystem.component.RoadPart
import app.albayt.core.designsystem.component.RoadWords
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SkyFromAbove
import app.albayt.core.designsystem.component.SkyPoint
import app.albayt.core.designsystem.component.SkyTrack
import app.albayt.core.designsystem.component.SkyWords
import app.albayt.core.designsystem.component.StarRoad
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
    SnapshotCase("moonWithSun", fullMatrix = true) { MoonWithSunSheet() },
    SnapshotCase("moonOrbit") { MoonOrbitSheet() },
    SnapshotCase("moonRoad", fullMatrix = true) { MoonRoadSheet() },
    SnapshotCase("moonCompass", fullMatrix = true) { MoonCompassSheet() },
    SnapshotCase("moonPhases") { MoonPhasesSheet() },
    SnapshotCase("moonPhasesOnThePage") { MoonPhasesOnThePageSheet() },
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

/** The day's line, the two things side by side, and two weeks of delay bars on one scale. */
@Composable
private fun MoonWithSunSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
    DrawingCard("متى يظهر كلٌّ منهما", text = "أشرق القمر قبل غروب الشمس بـ ٤٨ دقيقة ، ويبقى الليل كله.") {
        DayUpLine(
            sun = listOf(DaySpan(0f, 0.234f), DaySpan(0.815f, 1f)),
            moon = listOf(DaySpan(0.2f, 0.832f)),
            moonMarks = listOf(DayMark(0.2f, "شروق القمر"), DayMark(0.832f, "غروب القمر")),
            sunMarks = listOf(DayMark(0.234f, "غروب الشمس"), DayMark(0.815f, "شروق الشمس")),
            middle = "منتصف الليل",
        )
    }
    RowList {
        CompareHead("القمر", "الشمس")
        Divider()
        CompareRow("يشرق من", "٥٧°", "١١٧°", says = "يشرق من ، القمر ٥٧° ، الشمس ١١٧°")
        Divider()
        CompareRow("يصعد مائلًا عن الأفق", "٥٤°", "٥٥°", says = "يصعد مائلًا عن الأفق ، القمر ٥٤° ، الشمس ٥٥°")
    }
    Column(Modifier.padding(horizontal = Space.screenGutter)) {
        DelayBars(listOf(43, 53, 64, 72, 76, 74, 71).mapIndexed { i, m -> bar(m, FIRST_NIGHT + i, tonight = i == 2) })
        DelayBars(listOf(27, 26, 26, 28, 30, 35, 40).mapIndexed { i, m -> bar(m, FIRST_NIGHT + 1 + i) })
    }
}

/** The moon on its circle at four angles from the sun: new, a quarter, full, and the last quarter. */
@Composable
private fun MoonOrbitSheet() = Column {
    listOf(8f, 90f, 176f, 270f).forEach { angle ->
        OrbitFromAbove(angle, OrbitWords("ضوء الشمس", "الأرض", "القمر"))
    }
}

private val groups = listOf(
    "الحمل" to 29.07f, "الثور" to 53.8f, "الجوزاء" to 90.52f, "السرطان" to 118.37f, "الأسد" to 138.42f,
    "العذراء" to 174.23f, "الميزان" to 218.19f, "العقرب" to 241.43f, "الحوّاء" to 248.02f, "القوس" to 266.62f,
    "الجدي" to 300.04f, "الدلو" to 327.87f, "الحوت" to 352.03f,
)

/** The sky from above with three paths, and the road with the moon opposite the sun and then beside it. */
@Composable
private fun MoonRoadSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
    val parts = groups.mapIndexed { index, (name, from) ->
        RoadPart(name, from, groups[(index + 1) % groups.size].second, held = name == "الثور" || name == "القوس")
    }
    val stars = listOf(60.37f, 70.17f, 82.95f, 99.48f, 110.62f, 113.59f, 150.21f, 204.22f, 250.14f)
    StarRoad(parts, stars, sun = 271.94f, moon = 87.9f, words = RoadWords("الشمس", "القمر", "بينهما ١٧٦°"))
    StarRoad(parts, stars, sun = 271.94f, moon = 300.5f, words = RoadWords("الشمس", "القمر", "بينهما ٢٩°"))
    SkyFromAbove(
        moon = SkyTrack(arc(57f, 302f, 85f), "القمر ٨٥°"),
        sun = SkyTrack(arc(117f, 243f, 35f), "الشمس ٣٥°"),
        summerSun = SkyTrack(arc(61f, 299f, 81f)),
        words = SkyWords("الشمال", "الجنوب", "الشرق", "الغرب", "القمر", "الشمس", "شمس الصيف"),
    )
}

/** A rough path from where a body rises to where it sets, through its highest in the south. */
private fun arc(rise: Float, set: Float, top: Float): List<SkyPoint> = (0..STEPS).map { step ->
    val part = step / STEPS.toFloat()
    val height = top * kotlin.math.sin(part * kotlin.math.PI).toFloat()
    SkyPoint(rise + (set - rise) * part, height)
}

private const val STEPS = 24
private const val FIRST_NIGHT = 13

private fun bar(minutes: Int, night: Int, tonight: Boolean = false) = DelayBar(
    minutes = minutes.toFloat(),
    value = eastern(minutes),
    label = eastern(night),
    says = "الليلة ${eastern(night)} ، ${eastern(minutes)} دقيقة",
    tonight = tonight,
)

/** A number in the digits the app writes. */
private fun eastern(number: Int): String = number.toString().map { '٠' + (it - '0') }.joinToString("")

/** The compass facing north and turned to the south-east, the dial at three heights, and a fact with its chip. */
@Composable
private fun MoonCompassSheet() = Column(
    verticalArrangement = Arrangement.spacedBy(Space.s8),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    val words = CompassWords("شمال", "شرق", "جنوب", "غرب")
    CompassRing(heading = 0f, target = 87f, words = words)
    CompassRing(heading = 135f, target = 87f, words = words)
    Row(horizontalArrangement = Arrangement.spacedBy(Space.s8)) {
        listOf(6f, 55f, 84f).forEach { HeightDial(it, DialWords("٠°", "٩٠°"), Modifier.weight(1f)) }
    }
    FactCard(AppIcon.Here, "القمر الآن في الشرق", line = "ارتفاعه ٥٥° فوق الأفق", action = "دلّني")
    // A row that can remind of what it tells: its bell on, and off.
    RowList {
        ListRow(
            "القمر قرب المشتري",
            subtitle = "الأحد ٢٧ ديسمبر ، ٩:٤٩ م",
            note = "بينهما ٢٫٩°",
            trailing = RowTrailing.Bell(on = true, onChange = {}, onLabel = "مفعّل", offLabel = "متوقف"),
        )
        Divider()
        ListRow(
            "أبعد بدر",
            subtitle = "الأحد ١٨ يوليو ٢٠٢٧",
            trailing = RowTrailing.Bell(on = false, onChange = {}, onLabel = "مفعّل", offLabel = "متوقف"),
        )
    }
}
