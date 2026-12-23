package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.Card
import app.albayt.core.designsystem.component.Chip
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.FilterChips
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SearchField
import app.albayt.core.designsystem.component.SearchFieldLabels
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.SegmentedControl
import app.albayt.core.designsystem.component.Switch
import app.albayt.core.designsystem.component.Tag
import app.albayt.core.designsystem.component.TagKind
import app.albayt.core.designsystem.component.Toast
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarAction
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Layout
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.testing.SnapshotCase

/**
 * The basic components of design v8 §6, each in its states. Sample copy only: screens pass their own strings. Every
 * case runs in light and dark at 100, 130 and 200 % (the default states also at 320 dp).
 */
internal val componentSnapshots = listOf(
    SnapshotCase("buttons", fullMatrix = true) { ButtonsSheet() },
    SnapshotCase("chips") { ChipsSheet() },
    SnapshotCase("rows", fullMatrix = true) { RowsSheet() },
    SnapshotCase("bars") { BarsSheet() },
    SnapshotCase("feedback") { FeedbackSheet() },
)

private val noop: () -> Unit = {}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ButtonsSheet() = Column(
    Modifier.padding(Layout.screenPadding),
    verticalArrangement = Arrangement.spacedBy(Space.s8),
) {
    Button("أكمل من الصفحة ٢٢", noop)
    Button("المتابعة بحساب Google", noop, kind = ButtonKind.Secondary)
    Button("الكل", noop, kind = ButtonKind.Text)
    Button("استمع", noop, icon = AppIcon.Play)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s8)) {
        Tag("للجميع")
        Tag("تأمّل", kind = TagKind.Reflect)
        Tag("٣")
    }
}

@Composable
private fun ChipsSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s12)) {
    FilterChips(listOf("البثوث", "النقاش", "الفيديوهات", "المشرفون"), selected = 0, onSelect = {})
    Column(Modifier.padding(horizontal = Layout.screenPadding), verticalArrangement = Arrangement.spacedBy(Space.s12)) {
        Chip("كل الصيغ ٤٢", selected = false, onClick = noop, icon = AppIcon.Search)
        SegmentedControl(listOf("السور", "الأجزاء", "الأحزاب"), selected = 1, onSelect = {})
        Switch(checked = true, onCheckedChange = {}, label = "تذكير", onLabel = "مفعّل", offLabel = "متوقف")
        Switch(checked = false, onCheckedChange = {}, label = "تذكير", onLabel = "مفعّل", offLabel = "متوقف")
    }
}

@Composable
private fun RowsSheet() = Column(
    Modifier.padding(Layout.screenPadding),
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
    Column(Modifier.padding(horizontal = Layout.screenPadding), verticalArrangement = Arrangement.spacedBy(Space.s12)) {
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

@Composable
private fun FeedbackSheet() = Column(
    Modifier.padding(Layout.screenPadding),
    verticalArrangement = Arrangement.spacedBy(Space.s16),
) {
    Toast("حُفظت في «الصبر»", icon = AppIcon.Saved, action = "تراجع", onAction = noop)
    EmptyState(
        title = "ابدأ مجموعتك الأولى",
        body = "احفظ آية لتجدها هنا متى شئت.",
        action = "افتح المصحف",
        onAction = noop,
        icon = AppIcon.Collections,
    )
}
