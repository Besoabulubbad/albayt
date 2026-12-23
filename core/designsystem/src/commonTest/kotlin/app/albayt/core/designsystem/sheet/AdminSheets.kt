package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.ActionMenu
import app.albayt.core.designsystem.component.AdminRow
import app.albayt.core.designsystem.component.Author
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.Card
import app.albayt.core.designsystem.component.Chip
import app.albayt.core.designsystem.component.ChipChoice
import app.albayt.core.designsystem.component.Day
import app.albayt.core.designsystem.component.DayPicker
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.FormField
import app.albayt.core.designsystem.component.FormSection
import app.albayt.core.designsystem.component.Grade
import app.albayt.core.designsystem.component.IndexRow
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.MenuAction
import app.albayt.core.designsystem.component.MultiChips
import app.albayt.core.designsystem.component.QueueActions
import app.albayt.core.designsystem.component.QueueCard
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.RuleBox
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.SegmentedControl
import app.albayt.core.designsystem.component.SheetSurface
import app.albayt.core.designsystem.component.StepNav
import app.albayt.core.designsystem.component.Stepper
import app.albayt.core.designsystem.component.StepperLabels
import app.albayt.core.designsystem.component.TextLink
import app.albayt.core.designsystem.component.VerseCard
import app.albayt.core.designsystem.component.VerseSize
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Layout
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.testing.SnapshotCase

/**
 * The moderator, form, menu, advanced-search and الضياء pieces of design v8 §6 (H1, H2, H4, H5, H8, C7, A5, A6).
 * Sample copy only. Light and dark at 100, 130 and 200 %, the main ones also at 320 dp.
 */
internal val adminSnapshots = listOf(
    SnapshotCase("adminHub") { AdminHubSheet() },
    SnapshotCase("reviewQueue", fullMatrix = true) { ReviewQueueSheet() },
    SnapshotCase("forms", fullMatrix = true) { FormsSheet() },
    SnapshotCase("menus") { MenusSheet() },
    SnapshotCase("manualSearch", fullMatrix = true) { ManualSearchSheet() },
    SnapshotCase("diyaa", fullMatrix = true) { DiyaaSheet() },
)

private val noop: () -> Unit = {}

@Composable
private fun Screen(content: @Composable () -> Unit) = Column(
    Modifier.padding(Layout.screenPadding),
    verticalArrangement = Arrangement.spacedBy(Space.s12),
) { content() }

private val week = listOf(
    Day("س", "السبت"),
    Day("ح", "الأحد"),
    Day("ن", "الاثنين"),
    Day("ث", "الثلاثاء"),
    Day("ر", "الأربعاء"),
    Day("خ", "الخميس"),
    Day("ج", "الجمعة"),
)

@Composable
private fun AdminHubSheet() = Screen {
    SectionHeader("ينتظرك")
    Card {
        AdminRow("المراجعة", "منشورات تنتظر القبول", "review", noop, count = "٣")
        Divider()
        AdminRow("البلاغات", "منشورات وتعليقات أبلغ عنها الأعضاء", "reports", noop)
    }
}

@Composable
private fun ReviewQueueSheet() = Screen {
    QueueCard(
        author = Author("أحمد", "أ", Grade(1, "جديد")),
        meta = "تأمّل ، قبل ساعة ، ثقة: لا",
        actions = QueueActions(TextLink("اقبل", noop), TextLink("ارفض", noop), TextLink("افتح سجل الكاتب", noop)),
    ) {
        VerseCard(ref = "الفاتحة ٢", words = fatiha2, size = VerseSize.Attached)
    }
}

@Composable
private fun FormsSheet() = Screen {
    FormField("عنوان البث", "تدبّر سورة الكهف", {})
    FormField("عن ماذا", "", {}, multiLine = true, placeholder = "آيات، باب، أو نص حر")
    Stepper("منشور مقبول", "٥", StepperLabels("أنقص", "زد"), noop, noop)
    DayPicker(
        days = week,
        selected = setOf(0, 2),
        onToggle = {},
    )
}

@Composable
private fun MenusSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s16)) {
    SheetSurface {
        ActionMenu(
            title = "تعليق سارة",
            actions = listOf(
                MenuAction(AppIcon.ShareVerse, "ثبّت", noop),
                MenuAction(AppIcon.Ask, "علّم كسؤال", noop),
                MenuAction(AppIcon.Delete, "احذف", noop, danger = true),
                MenuAction(AppIcon.SleepTimer, "اكتم ١٠ د", noop, danger = true),
            ),
        )
    }
    SheetSurface {
        FormSection("سبب الرفض") {
            MultiChips(
                listOf(
                    ChipChoice("بلا آية", true, noop),
                    ChipChoice("تأمّل يُقدَّم كأنه نص", false, noop),
                    ChipChoice("إساءة", true, noop),
                    ChipChoice("خارج الموضوع", false, noop),
                ),
            )
        }
        Button("ارفض وأرسل السبب", noop)
    }
}

@Composable
private fun ManualSearchSheet() = SheetSurface {
    ListRow("بحث ذكي", trailing = RowTrailing.Toggle(false, {}, "مفعّل", "متوقف"))
    FormSection("الكلمات") {
        SegmentedControl(listOf("العبارة", "كل الكلمات", "أي كلمة"), selected = 1, onSelect = {})
    }
    FormSection("صيغ الكلمة") {
        SegmentedControl(listOf("كما كتبتها", "كل الصيغ", "الجذر"), selected = 0, onSelect = {})
    }
    FormSection("أين") {
        Chip("سورة البقرة", selected = false, onClick = noop, trailing = AppIcon.Expand, action = true)
    }
    FormField("استبعد", "", {}, placeholder = "كلمة لا تريدها")
    ListRow("طابق التشكيل", trailing = RowTrailing.Toggle(true, {}, "مفعّل", "متوقف"))
    Row(horizontalArrangement = Arrangement.spacedBy(Space.s8)) {
        Button("إعادة ضبط", noop, kind = ButtonKind.Text)
        Button("اعرض ٤٢ آية", noop, Modifier.weight(1f))
    }
}

@Composable
private fun DiyaaSheet() = Screen {
    Card {
        IndexRow("١", "ماذا أُحلّ لنا؟", null, noop)
        Divider()
        IndexRow("٢", "كُلوا من الطيبات", null, noop)
    }
    VerseCard(ref = "الفاتحة ٢", words = fatiha2, highlighted = setOf(0))
    RuleBox("القاعدة", "يُحلّ الطيبات، ويُحرّم الخبائث.")
    StepNav(TextLink("السابقة", noop), TextLink("التالية", noop), hasPrevious = false)
}
