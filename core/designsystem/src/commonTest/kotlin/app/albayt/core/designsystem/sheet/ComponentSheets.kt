package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.Badge
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.Card
import app.albayt.core.designsystem.component.Chip
import app.albayt.core.designsystem.component.ColourDisc
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.MarkHead
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.NumberedRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SearchField
import app.albayt.core.designsystem.component.SearchFieldLabels
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.SegmentedControl
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.component.StepSlider
import app.albayt.core.designsystem.component.Switch
import app.albayt.core.designsystem.component.Toast
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarAction
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.component.TurningRing
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.DarkPalette
import app.albayt.core.designsystem.tokens.LightPalette
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen

/**
 * The shared components of design v10, each in its states. Sample copy only: screens pass their own strings. Every
 * case runs in light and dark at 100, 130 and 200 % (the default states also at 320 dp).
 */
internal val componentSnapshots = listOf(
    SnapshotCase("buttons", fullMatrix = true) { ButtonsSheet() },
    SnapshotCase("chips") { ChipsSheet() },
    SnapshotCase("rows", fullMatrix = true) { RowsSheet() },
    SnapshotCase("rowList", fullMatrix = true) { RowListSheet() },
    // The rows of numbered sentences (the board's `.anum`, A7): a short one, and one that takes several lines.
    SnapshotCase("numberedRows", fullMatrix = true) { NumberedRowsSheet() },
    SnapshotCase("settingsPieces") { SettingsPiecesSheet() },
    SnapshotCase("bars") { BarsSheet() },
    SnapshotCase("feedback") { FeedbackSheet() },
    // The shape of a failure (docs/specs/errors.md, version 1): a failed page with its second line, and a line over
    // a page with «أعد المحاولة».
    SnapshotCase("failure", fullMatrix = true) { FailureSheet() },
    // A sheet on its page (U3's words): on a phone on its side and on a tablet it is 560 wide at most, in the middle,
    // never taller than nine tenths of the screen; its words scroll and its two answers stay at its bottom (Z5).
    SnapshotCase("sheetWithAnswers", screen = SnapshotScreen.Page) { SheetWithAnswersSheet() },
)

private val noop: () -> Unit = {}

/** A page with a sheet open over it: the page's rows under the scrim, the sheet's words, and its two answers. */
@Composable
private fun SheetWithAnswersSheet() = Box(Modifier.fillMaxSize()) {
    Column {
        TopBar("الإعدادات", back = TopBarBack("رجوع", noop))
        RowListSheet()
    }
    ModalSheet(
        visible = true,
        onDismiss = noop,
        actions = {
            Column(verticalArrangement = Arrangement.spacedBy(Space.s8), modifier = Modifier.padding(top = Space.s4)) {
                Button("تابع", noop, Modifier.fillMaxWidth())
                Button("ليس الآن", noop, Modifier.fillMaxWidth(), ButtonKind.Secondary)
            }
        },
    ) {
        SheetText(
            title = "اسمح للبيت بتثبيت التحديث",
            text = "سيسألك أندرويد مرة واحدة أن تسمح للبيت بتثبيت التطبيقات. نستعمل ذلك لتحديث البيت نفسه فقط.",
        )
    }
}

/** Numbered sentences in a list (A7): the number stays level with its sentence's first line. */
@Composable
private fun NumberedRowsSheet() = RowList {
    NumberedRow("١", "البيت للقرآن وذكر الله.")
    Divider()
    NumberedRow("٥", "المشرفون يحذفون ما يخالف ، وقد يوقفون الكتابة أو يُخرجون من البث.")
    Divider()
    NumberedRow("١٢", "بلّغ عمّا يسيء ، واحجب من لا تريد أن ترى رسائله.")
}

/** A list of rows as the board draws it (A1, U8): each kind of end a row can have. */
@Composable
private fun RowListSheet() = RowList {
    ListRow(
        "الإعدادات",
        subtitle = "المظهر ، حجم الخط ، التحديث",
        icon = AppIcon.Settings,
        trailing = RowTrailing.Chevron,
    )
    Divider()
    ListRow(
        "البيت محدَّث",
        subtitle = "الإصدار ١٫٠",
        icon = AppIcon.Done,
        trailing = RowTrailing.Button("افحص الآن", noop),
    )
    Divider()
    ListRow(
        "تحديث متوفر",
        subtitle = "الإصدار ١٫١ ، ٢٤ م.ب",
        icon = AppIcon.Download,
        trailing = RowTrailing.Button("حدّث", noop, filled = true),
    )
    Divider()
    ListRow(
        "يُنزَّل التحديث ، ٤٠٪",
        subtitle = "أكمل ما تفعل ، ونخبرك حين يجهز.",
        icon = AppIcon.Download,
        trailing = RowTrailing.Level(0.4f),
    )
    Divider()
    ListRow(
        "نبحث عن تحديث",
        subtitle = "الإصدار ١٫٠",
        icon = AppIcon.Download,
        trailing = RowTrailing.Busy(still = true),
    )
    Divider()
    ListRow("صفحة الخصوصية", subtitle = "تُفتح في متصفحك.", trailing = RowTrailing.Leaves)
}

/** The slider at its first, a middle and its last step; the ring, still; the head of «عن البيت». */
@Composable
private fun SettingsPiecesSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s12)) {
    SectionHeader("حجم الخط", value = "١٣٠٪")
    listOf(0, 2, 5).forEach { step ->
        StepSlider(6, step, {}, "حجم الخط", "١٣٠٪", Modifier.padding(horizontal = Space.screenGutter))
    }
    // The same with its places marked (G8).
    StepSlider(6, 2, {}, "الشفافية", "٤٠٪", Modifier.padding(horizontal = Space.screenGutter), stops = true)
    Box(Modifier.padding(horizontal = Space.screenGutter)) { TurningRing(still = true) }
    MarkHead("البيت", "الإصدار ١٫٠")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ButtonsSheet() = Column(
    Modifier.padding(Space.screenGutter),
    verticalArrangement = Arrangement.spacedBy(Space.s8),
) {
    Button("أكمل من الصفحة ٢٢", noop)
    Button("المتابعة بحساب Google", noop, kind = ButtonKind.Secondary)
    Button("الكل", noop, kind = ButtonKind.Text)
    Button("استمع", noop, icon = AppIcon.Play)
    Button("احذف", noop, kind = ButtonKind.Danger)
    Button("أرسل", noop, enabled = false)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s8)) {
        Badge("٣")
        Badge("١٢٨")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipsSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s12)) {
    Column(Modifier.padding(horizontal = Space.screenGutter), verticalArrangement = Arrangement.spacedBy(Space.s12)) {
        Chip("كل الصيغ ٤٢", selected = false, onClick = noop, icon = AppIcon.Search)
        Chip("كما كتبتها ٦", selected = true, onClick = noop)
        // A colour that is chosen by its disc (G8): one, and of two halves.
        val (light, dark) = LightPalette.bg to DarkPalette.bg
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s8)) {
            Chip("مثل الهاتف", selected = true, onClick = noop, disc = ColourDisc(light, dark))
            Chip("فاتح", selected = false, onClick = noop, disc = ColourDisc(light))
            Chip("داكن", selected = false, onClick = noop, disc = ColourDisc(dark))
        }
        Chip("كل القرآن", selected = false, onClick = noop, trailing = AppIcon.Expand, action = true)
        SegmentedControl(listOf("السور", "الأجزاء", "الأحزاب"), selected = 1, onSelect = {})
        Switch(checked = true, onCheckedChange = {}, label = "تذكير", onLabel = "مفعّل", offLabel = "متوقف")
        Switch(checked = false, onCheckedChange = {}, label = "تذكير", onLabel = "مفعّل", offLabel = "متوقف")
    }
}

@Composable
private fun RowsSheet() = Column(
    Modifier.padding(Space.screenGutter),
    verticalArrangement = Arrangement.spacedBy(Space.s16),
) {
    SectionHeader("مجموعاتي", link = "الكل", onLink = noop)
    Card {
        ListRow(
            "التلاوة اليومية",
            subtitle = "الحزب ٣",
            icon = AppIcon.Reminders,
            trailing = RowTrailing.Chevron,
            onClick = noop,
        )
        Divider()
        ListRow(
            "القارئ",
            icon = AppIcon.Reciter,
            trailing = RowTrailing.Value("علي جابر"),
            settings = true,
            onClick = noop,
        )
        Divider()
        ListRow("المراجعة", trailing = RowTrailing.Badge("١٢"), onClick = noop)
        Divider()
        ListRow(
            "تذكير الصباح",
            subtitle = "قبل طلوع الشمس",
            trailing = RowTrailing.Toggle(checked = true, onCheckedChange = {}, onLabel = "مفعّل", offLabel = "متوقف"),
        )
        Divider()
        ListRow("البقرة ١٥٥", trailing = RowTrailing.Action(AppIcon.Play, "استمع", noop))
    }
}

@Composable
private fun BarsSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s16)) {
    TopBar(
        title = "مجموعاتي",
        back = TopBarBack("رجوع", noop),
        actions = listOf(TopBarAction(AppIcon.Search, "ابحث", noop), TopBarAction(AppIcon.More, "المزيد", noop)),
    )
    TopBar(title = "الإعدادات")
    Column(Modifier.padding(horizontal = Space.screenGutter), verticalArrangement = Arrangement.spacedBy(Space.s12)) {
        SearchField("", {}, placeholder = "ابحث في القرآن", labels = SearchFieldLabels(clear = "امسح"))
        SearchField(
            "الصبر والصلاة",
            {},
            placeholder = "آية، عبارة، كلمة، سورة، ٢:٢١٩",
            labels = SearchFieldLabels(clear = "امسح", options = "خيارات البحث"),
            onOptions = noop,
        )
    }
}

/**
 * A failure as the components draw it, unchanged: `EmptyState` with what could not be done, why with what the person
 * can do, and the one button; and `Toast` with the cause's line: with the same button, alone while the app goes on by
 * itself, and alone as the app's shell says a failure no page answers. The words are the shared ones of `core:ui`,
 * typed here as a screen hands them over.
 */
@Composable
private fun FailureSheet() = Column(
    Modifier.padding(Space.screenGutter),
    verticalArrangement = Arrangement.spacedBy(Space.s16),
) {
    EmptyState(
        title = "تعذّر فتح الفهرس.",
        body = "لا مساحة كافية على هاتفك. أفرغ مساحة ، ثم أعد المحاولة.",
        action = "أعد المحاولة",
        onAction = noop,
    )
    Toast("حدث خلل لم نتوقعه.", action = "أعد المحاولة", onAction = noop)
    Toast("انقطع الاتصال ، نعيد المحاولة.")
    // The shell's own line for a failure no page answers: the cause's line and nothing else.
    Toast("حدث خلل لم نتوقعه.")
}

@Composable
private fun FeedbackSheet() = Column(
    Modifier.padding(Space.screenGutter),
    verticalArrangement = Arrangement.spacedBy(Space.s16),
) {
    Toast("حُفظت في «الصبر»", icon = AppIcon.Saved, action = "تراجع", onAction = noop)
    EmptyState(
        title = "ابدأ مجموعتك الأولى",
        body = "احفظ آية لتجدها هنا متى شئت.",
        action = "افتح المصحف",
        onAction = noop,
        icon = AppIcon.Save,
    )
}
