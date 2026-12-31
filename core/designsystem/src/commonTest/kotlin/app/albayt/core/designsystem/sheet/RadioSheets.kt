package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.CardPair
import app.albayt.core.designsystem.component.DailyCard
import app.albayt.core.designsystem.component.DailyCardFirst
import app.albayt.core.designsystem.component.DailyCardNext
import app.albayt.core.designsystem.component.Dial
import app.albayt.core.designsystem.component.DialLabels
import app.albayt.core.designsystem.component.DialSize
import app.albayt.core.designsystem.component.DialState
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.NoticeCard
import app.albayt.core.designsystem.component.OnAirBars
import app.albayt.core.designsystem.component.OnAirDock
import app.albayt.core.designsystem.component.OnAirDockLabels
import app.albayt.core.designsystem.component.OptionBox
import app.albayt.core.designsystem.component.RadioHead
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SegmentedControl
import app.albayt.core.designsystem.component.SheetLabel
import app.albayt.core.designsystem.component.StationCard
import app.albayt.core.designsystem.component.SystemLine
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarAction
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.testing.SnapshotCase

/**
 * The pieces of the radio and of the ذِكر page (design v10 R1, R2, R3, W2c, W2b, E3), each in its states. Sample
 * copy only: the words are the board's, and a surah is named by the names the other sheets already use. Whatever
 * turns or pulses is held still, so a picture is the same every time. Light and dark at 100, 130 and 200 %, also at
 * 320 dp. The line shown while the sound is fetched is the player's own word for it, not the board's: the board
 * has no words for that state.
 */
internal val radioSnapshots = listOf(
    SnapshotCase("dial", fullMatrix = true) { DialSheet() },
    SnapshotCase("radioPage", fullMatrix = true) { RadioPageSheet() },
    SnapshotCase("radioHeadWaiting") { RadioHeadWaitingSheet() },
    SnapshotCase("radioHeadOff") { RadioHeadOffSheet() },
    SnapshotCase("dhikrCards", fullMatrix = true) { DhikrCardsSheet() },
    SnapshotCase("dailyCardStates", fullMatrix = true) { DailyCardStatesSheet() },
    SnapshotCase("dhikrCardStates") { DhikrCardStatesSheet() },
    SnapshotCase("dhikrCardsOffline", fullMatrix = true) { DhikrCardsOfflineSheet() },
    SnapshotCase("stationOptions", fullMatrix = true) { StationOptionsSheet() },
    // R3's sheet needs nothing new; it is drawn here to see its four segments at 320 dp and at 200 %.
    SnapshotCase("radioSettings", fullMatrix = true) { RadioSettingsSheet() },
    SnapshotCase("sheetLabel", fullMatrix = true) { SheetLabelSheet() },
    SnapshotCase("onAirDock", fullMatrix = true) { OnAirDockSheet() },
    // The same frame for a live (W2e): the square in the place of the two bars.
    SnapshotCase("liveDock", fullMatrix = true) { LiveDockSheet() },
)

private val noop: () -> Unit = {}
private const val LOADING = "يُحمَّل الصوت"
private val dialLabels =
    DialLabels(play = "شغّل الإذاعة", stop = "أوقف الإذاعة", loading = LOADING, off = "تحتاج اتصالًا")

private const val STATION = "علي جابر"
private const val NOW = "الآن: سورة البقرة"
private const val ON_AIR = "على الهواء ، الآن: سورة البقرة"
private const val NEXT = "بعدها: سورة آل عمران"

/**
 * The dial at the card's size and at the widget's, each stopped, playing, loading (its ring held still) and off;
 * then at the page's size, playing. The page's dial in its other states is in the pictures of the radio's head.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DialSheet() = Column(
    Modifier.padding(Space.screenGutter),
    verticalArrangement = Arrangement.spacedBy(Space.s16),
) {
    listOf(DialSize.Card, DialSize.Widget).forEach { size ->
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Space.s16),
            verticalArrangement = Arrangement.spacedBy(Space.s16),
        ) {
            DialState.entries.forEach { state -> Dial(state, dialLabels, noop, size = size, still = true) }
        }
    }
    Dial(DialState.Playing, dialLabels, noop, size = DialSize.Page, still = true)
}

/** R1 as the board draws it: the head on air, the three rows, and the line under them. */
@Composable
private fun RadioPageSheet() = Column {
    TopBar(
        title = "إذاعة القرآن",
        back = TopBarBack("رجوع", noop),
        actions = listOf(TopBarAction(AppIcon.Settings, "إعدادات الإذاعة", noop)),
    )
    RadioHead(STATION, DialState.Playing, dialLabels, noop, line = ON_AIR, next = NEXT, still = true)
    RowList {
        ListRow(
            "المحطة",
            subtitle = STATION,
            icon = AppIcon.OnAir,
            trailing = RowTrailing.Chevron,
            onClick = noop,
        )
        Divider()
        ListRow(
            "مؤقت النوم",
            subtitle = "مطفأ",
            icon = AppIcon.SleepTimer,
            trailing = RowTrailing.Chevron,
            onClick = noop,
        )
        Divider()
        ListRow(
            "افتح السورة التي تُتلى",
            subtitle = "في المصحف ، لتتابع بعينك",
            icon = AppIcon.Quran,
            trailing = RowTrailing.Chevron,
            onClick = noop,
        )
    }
    BasicText(
        "كل محطة تقرأ القرآن من أوله إلى آخره ، والجميع يسمع اللحظة نفسها. لا تقديم ولا ترجيع.",
        style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
        modifier = Modifier.padding(horizontal = Space.s20, vertical = Space.s4),
    )
}

/** The head when nothing plays, and while the sound is fetched (the ring held still). */
@Composable
private fun RadioHeadWaitingSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s16)) {
    RadioHead(STATION, DialState.Stopped, dialLabels, noop)
    RadioHead(STATION, DialState.Loading, dialLabels, noop, line = LOADING, still = true)
}

/** The head with no connection: the dial off, the answers' words, and the way to try again. */
@Composable
private fun RadioHeadOffSheet() = RadioHead(
    station = STATION,
    state = DialState.Off,
    labels = dialLabels,
    onDial = noop,
    line = "الإذاعة تحتاج اتصالًا",
    action = "أعد المحاولة",
    onAction = noop,
)

@Composable
private fun RadioCard(state: DialState, line: String) =
    StationCard("القرآن", STATION, line, state, dialLabels, onDial = noop, onOpen = noop, still = true)

/** The daily reading's card (ADR 0062; W2c) with three of its hizb's ten pages read, and the evening to come. */
@Composable
private fun Daily() = DailyCard(
    "تلاوة اليوم",
    "الحزب ٣",
    "٣ من ١٠ صفحات",
    read = 3,
    pages = 10,
    onOpen = noop,
    next = DailyCardNext(AppIcon.SunEvening, "المساء ، ٥:٣٧ م"),
)

/**
 * The card's five states (W2c): before the reading is begun; a hizb not opened yet; under way (in the pair above);
 * the next recitation tomorrow; every recitation turned off, where the foot is empty and the card keeps its size.
 */
@Composable
private fun DailyCardStatesSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
    val first = DailyCardFirst("ثلاث تلاوات في اليوم ، حزب في كل تلاوة.", "ابدأ")
    CardPair(
        first = { DailyCard("تلاوة اليوم", "", "", read = 0, pages = 0, onOpen = noop, first = first) },
        second = {
            val next = DailyCardNext(AppIcon.SunDawn, "الفجر ، ٦:٠٨ ص")
            DailyCard("تلاوة اليوم", "الحزب ٣", "١٠ صفحات", read = 0, pages = 10, onOpen = noop, next = next)
        },
    )
    CardPair(
        first = {
            val next = DailyCardNext(AppIcon.SunDawn, "الفجر ، غدًا ٦:٠٨ ص")
            DailyCard("تلاوة اليوم", "الحزب ٤", "٢ من ١٠ صفحات", read = 2, pages = 10, onOpen = noop, next = next)
        },
        second = { DailyCard("تلاوة اليوم", "الحزب ٤", "٢ من ١٠ صفحات", read = 2, pages = 10, onOpen = noop) },
    )
}

/** The two cards of the ذِكر page as W2c draws them: the radio playing. */
@Composable
private fun DhikrCardsSheet() = CardPair(first = { Daily() }, second = { RadioCard(DialState.Playing, NOW) })

/** The radio's card stopped (W2b), and while its sound is fetched. */
@Composable
private fun DhikrCardStatesSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
    CardPair(first = { Daily() }, second = { RadioCard(DialState.Stopped, "اضغط للاستماع") })
    CardPair(first = { Daily() }, second = { RadioCard(DialState.Loading, LOADING) })
}

/** The page with no connection (E3): its line, the radio's card off, and the card that stands in the live's place. */
@Composable
private fun DhikrCardsOfflineSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
    SystemLine("لا اتصال الآن")
    CardPair(first = { Daily() }, second = { RadioCard(DialState.Off, "تحتاج اتصالًا") })
    NoticeCard(
        title = "لا نعرف مواعيد البث دون اتصال",
        text = "نعرضها حين يعود الاتصال.",
        action = "أعد المحاولة",
        onAction = noop,
        modifier = Modifier.padding(horizontal = Space.screenGutter),
    )
}

/** R2's boxes: the station that is on, with its bars; two that are not to be had yet; and one plain choice (K2). */
@Composable
private fun StationOptionsSheet() = Column(
    Modifier.padding(Space.sheetPadding).selectableGroup(),
    verticalArrangement = Arrangement.spacedBy(Space.s8),
) {
    OptionBox(STATION, selected = true, onSelect = noop, subtitle = NOW) { OnAirBars() }
    OptionBox("محطة ثانية", selected = false, onSelect = noop, subtitle = "تُضاف لاحقًا", enabled = false)
    OptionBox("محطة ثالثة", selected = false, onSelect = noop, subtitle = "تُضاف لاحقًا", enabled = false)
    OptionBox("نهاية السورة", selected = false, onSelect = noop, subtitle = "يتوقف عند آخر آية")
    BasicText(
        "محطة لكل قارئ. تغيير المحطة يدخلك في الموضع الذي بلغته.",
        style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
        modifier = Modifier.padding(top = Space.s4),
    )
}

/**
 * A sheet's label with its note (the design's answers of 30 December 2026): alone; with the time left at the end of
 * its line; and in a narrow place, where the two no longer share a line and the note is under the label.
 */
@Composable
private fun SheetLabelSheet() = Column(
    Modifier.padding(Space.sheetPadding),
    verticalArrangement = Arrangement.spacedBy(Space.s16),
) {
    SheetLabel("مؤقت النوم")
    SheetLabel("مؤقت النوم", note = "بقيت ١٢ دقيقة")
    SheetLabel("مؤقت النوم", note = "حتى نهاية الآية")
    Box(Modifier.width(Size.tapTarget * NARROW_TARGETS)) { SheetLabel("مؤقت النوم", note = "حتى نهاية الآية") }
}

/** The narrow place's width, in touch targets: under what the label and its longest note need side by side. */
private const val NARROW_TARGETS = 3

/** R3's sheet, from pieces that exist: the sleep timer's four segments, and four rows that are switches. */
@Composable
private fun RadioSettingsSheet() = Column(Modifier.padding(Space.sheetPadding)) {
    SheetLabel("مؤقت النوم", Modifier.padding(start = Space.s2, end = Space.s2, bottom = Space.s6))
    SegmentedControl(listOf("مطفأ", "١٥ د", "٣٠ د", "ساعة"), selected = 0, onSelect = {})
    RowList(Modifier.padding(top = Space.s12), inSheet = true) {
        SwitchRow("أوقفها عند بدء البث", "إذا دخلت البث المباشر", on = true)
        Divider()
        SwitchRow("توفير البيانات", "جودة أقل على شبكة الجوال", on = false)
        Divider()
        SwitchRow("شغّلها عند فتح ذِكر", "تكمل آخر محطة", on = false)
        Divider()
        SwitchRow("أظهرها على شاشة القفل", "مع زر الإيقاف", on = true)
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, on: Boolean) = ListRow(
    title,
    subtitle = subtitle,
    trailing = RowTrailing.Toggle(checked = on, onCheckedChange = {}, onLabel = "مفعّل", offLabel = "متوقف"),
)

private val onAirDockLabels = OnAirDockLabels(stop = "أوقف الإذاعة", loading = LOADING)

/**
 * The radio's dock: on air, with the dot before its line; while its sound is fetched, the ring held still; and
 * with the longest surah's name there is beside a long one, to see the line end before the button.
 */
@Composable
private fun OnAirDockSheet() = Column {
    OnAirDock(STATION, ON_AIR, onAirDockLabels, onOpen = noop, onStop = noop, reducedMotion = true)
    OnAirDock(
        title = STATION,
        line = LOADING,
        labels = onAirDockLabels,
        onOpen = noop,
        onStop = noop,
        loading = true,
        reducedMotion = true,
    )
    OnAirDock(
        title = STATION,
        line = "على الهواء ، الآن: سورة المؤمنون",
        labels = onAirDockLabels,
        onOpen = noop,
        onStop = noop,
        reducedMotion = true,
    )
}

/**
 * A live's dock: heard, with the longest surah's name there is and a long title, to see both end before the square; and
 * with nothing sounding, so without the dot: the reciter away, and the sound on its way.
 */
@Composable
private fun LiveDockSheet() = Column {
    val labels = OnAirDockLabels(stop = "أوقف البث", loading = "جارٍ وصل الصوت")

    @Composable
    fun Live(title: String, line: String, onAir: Boolean = false, loading: Boolean = false) = OnAirDock(
        title = title,
        line = line,
        labels = labels,
        onOpen = noop,
        onStop = noop,
        onAir = onAir,
        loading = loading,
        reducedMotion = true,
        stopIcon = AppIcon.Stop,
    )
    Live("تلاوة المساء", "مباشر ، تلاوة ، البقرة ١٥٢", onAir = true)
    Live("ختمة العشر الأواخر بعد صلاة الفجر", "مباشر ، تلاوة ، المؤمنون ١١٨", onAir = true)
    Live("تلاوة المساء", "انقطع اتصال القارئ")
    Live("تلاوة المساء", "جارٍ وصل الصوت", loading = true)
}
