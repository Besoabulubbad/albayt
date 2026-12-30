package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import app.albayt.core.designsystem.component.AlarmPage
import app.albayt.core.designsystem.component.AlarmPageWords
import app.albayt.core.designsystem.component.HizbRing
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.PageMarks
import app.albayt.core.designsystem.component.ReadingDock
import app.albayt.core.designsystem.component.ReadingProgress
import app.albayt.core.designsystem.component.ReadingTopBar
import app.albayt.core.designsystem.component.ReadingTopBarLabels
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SunAt
import app.albayt.core.designsystem.component.SunHorizon
import app.albayt.core.designsystem.component.WarningNote
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.testing.SnapshotCase

/**
 * The pieces of «تلاوة اليوم» (ADR 0062; the board's T0 to T7): a hizb's page marks and its ring, the bar of the
 * whole reading, the two bars the reader holds while a hizb is read, a recitation's rows with their ends, the note
 * of a leave that is missing, the sun at its places, and the alarm's page. Looks only: each is given what it says.
 */
internal val dailyReadingSnapshots = listOf(
    SnapshotCase("pageMarks", fullMatrix = true) { PageMarksSheet() },
    SnapshotCase("hizbRing", fullMatrix = true) { HizbRingSheet() },
    SnapshotCase("readingTopBar", fullMatrix = true) { ReadingTopBarSheet() },
    SnapshotCase("readingDock", fullMatrix = true) { ReadingDockSheet() },
    SnapshotCase("dailyRows", fullMatrix = true) { DailyRowsSheet() },
    SnapshotCase("warningNote", fullMatrix = true) { WarningNoteSheet() },
    SnapshotCase("sunHorizon") { SunSheet() },
    SnapshotCase("alarmPage", fullMatrix = true) { Alarm(SunAt.Under) },
    SnapshotCase("alarmPageMorning") { Alarm(SunAt.Over) },
    SnapshotCase("alarmPageEvening") { Alarm(SunAt.On) },
    SnapshotCase("alarmPageOwnTime") { Alarm(null, later = null) },
)

private val noop: () -> Unit = {}

/** None read, some, all; a hizb of nine pages, and the longest there is; then the bar of the sixty. */
@Composable
private fun PageMarksSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s16)) {
    PageMarks(read = 0, pages = 10)
    PageMarks(read = 3, pages = 10)
    PageMarks(read = 10, pages = 10)
    PageMarks(read = 4, pages = 9)
    PageMarks(read = 6, pages = 14)
    ReadingProgress(0f)
    ReadingProgress(2f / 60)
    ReadingProgress(1f)
}

/** Not begun, under way, and finished. */
@Composable
private fun HizbRingSheet() = Row(horizontalArrangement = Arrangement.spacedBy(Space.s8)) {
    HizbRing("الحزب ٣", "٣ من ١٠ صفحات", read = 3, pages = 10)
    HizbRing("الحزب ٦٠", "١٤ من ١٤ صفحة", read = 14, pages = 14)
}

@Composable
private fun ReadingTopBarSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s16)) {
    val labels = ReadingTopBarLabels("رجوع", "المصحف كاملًا")
    ReadingTopBar("تلاوة الصباح ، ٢ من ١٠", read = 1, pages = 10, labels = labels, onBack = noop, onMenu = noop)
    ReadingTopBar("تلاوة ١٠:٠٠ م ، ١٤ من ١٤", read = 13, pages = 14, labels = labels, onBack = noop, onMenu = noop)
}

/** In the middle of a hizb, and on its last page. */
@Composable
private fun ReadingDockSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s16)) {
    ReadingDock("الحزب ٣ ، بقي ٨ صفحات بعد هذه", "تُحسب الصفحة حين تقلبها", "توقّف هنا", noop)
    ReadingDock("الحزب ٣ ، الصفحة الأخيرة", "اضغط حين تتمّها ، أو اقلب الصفحة", "أتممت الحزب", noop)
}

/**
 * A recitation's row as each page ends it: the chip that changes how it calls (T0), the tick with the hizb read in
 * it and the two marks of a call (T1), and the switch that is its own press on a row that opens (T4).
 */
@Composable
private fun DailyRowsSheet() = RowList {
    ListRow(
        "الفجر",
        subtitle = "٦:٠٨ ص ، مع أول الضوء",
        icon = AppIcon.SunDawn,
        trailing = RowTrailing.Button("إشعار", noop, icon = AppIcon.Reminders, said = "تذكير الفجر: إشعار"),
        onClick = noop,
    )
    ListRow(
        "الصباح",
        subtitle = "٧:٤٨ ص",
        icon = AppIcon.SunMorning,
        trailing = RowTrailing.Mark(AppIcon.Done, "الحزب ٢"),
        onClick = noop,
    )
    ListRow(
        "المساء",
        subtitle = "٥:٣٧ م",
        icon = AppIcon.SunEvening,
        trailing = RowTrailing.Mark(AppIcon.Alarm),
        onClick = noop,
    )
    ListRow(
        "تلاوة ١٠:٠٠ م",
        subtitle = "إشعار",
        icon = AppIcon.Alarm,
        trailing = RowTrailing.Toggle(true, {}, "مفعّل", "مغلق"),
        onClick = noop,
    )
    ListRow(
        "صوت المنبّه",
        subtitle = "صوت منبّه الهاتف",
        icon = AppIcon.AlarmSound,
        trailing = RowTrailing.Chevron,
        onClick = noop,
    )
}

@Composable
private fun WarningNoteSheet() = WarningNote(
    title = "المنبّه يحتاج إذنًا من إعدادات الهاتف",
    text = "إذن «المنبّهات والتذكيرات» ، ليرنّ في وقته تمامًا. حتى ذلك يصلك إشعار.",
    action = "افتح الإعدادات",
    onAction = noop,
)

@Composable
private fun SunSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s16)) {
    SunAt.entries.forEach { SunHorizon(it) }
    SunHorizon(null)
}

@Composable
private fun Alarm(sun: SunAt?, later: String? = "بعد عشر دقائق") = AlarmPage(
    AlarmPageWords(
        over = "تلاوة اليوم",
        name = if (sun == null) "تلاوة ١٠:٠٠ م" else "الفجر",
        clock = if (sun == null) "١٠:٠٠" else "٦:٠٨",
        half = if (sun == null) "م" else "ص",
        hizb = "الحزب ٣",
        where = "البقرة ، من الصفحة ٢٢",
        said = "تلاوة اليوم ، الفجر ، ٦:٠٨ ص ، الحزب ٣ ، البقرة ، من الصفحة ٢٢",
        read = "اقرأ الآن",
        later = later,
        notNow = "ليس الآن",
    ),
    sun = sun,
    onRead = noop,
    onLater = noop,
    onNotNow = noop,
)
