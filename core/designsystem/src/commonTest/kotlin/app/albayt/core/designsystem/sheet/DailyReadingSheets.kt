package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import app.albayt.core.designsystem.component.AlarmPage
import app.albayt.core.designsystem.component.AlarmPageWords
import app.albayt.core.designsystem.component.HizbInHand
import app.albayt.core.designsystem.component.PageMarks
import app.albayt.core.designsystem.component.ReadingDock
import app.albayt.core.designsystem.component.SunAt
import app.albayt.core.designsystem.component.SunHorizon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.testing.SnapshotCase

/**
 * The pieces of «تلاوة اليوم» (ADR 0062): a hizb's page marks, the hizb in hand, the bar the reader holds while a
 * hizb is read, the sun at its three places, and the alarm's page. Looks only: each is given what it says.
 */
internal val dailyReadingSnapshots = listOf(
    SnapshotCase("pageMarks", fullMatrix = true) { PageMarksSheet() },
    SnapshotCase("hizbInHand", fullMatrix = true) { HizbInHandSheet() },
    SnapshotCase("readingDock", fullMatrix = true) { ReadingDockSheet() },
    SnapshotCase("sunHorizon") { SunSheet() },
    SnapshotCase("alarmPage", fullMatrix = true) { Alarm(SunAt.Under) },
    SnapshotCase("alarmPageNoSun") { Alarm(null) },
)

private val noop: () -> Unit = {}

/** None read, some, all; a hizb of nine pages, and the longest there is. */
@Composable
private fun PageMarksSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s16)) {
    PageMarks(read = 0, pages = 10)
    PageMarks(read = 3, pages = 10)
    PageMarks(read = 10, pages = 10)
    PageMarks(read = 4, pages = 9)
    PageMarks(read = 6, pages = 12)
}

@Composable
private fun HizbInHandSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s16)) {
    HizbInHand("الحزب ١", "الصفحة ١ من ١١", "الفاتحة ، من الصفحة ١ إلى ١١", read = 0, pages = 11, "ابدأ", noop)
    HizbInHand(
        "الحزب ٣",
        "الصفحة ٤ من ١٠",
        "البقرة ، من الصفحة ٢٢ إلى ٣١",
        read = 3,
        pages = 10,
        action = "تابع من الصفحة ٢٥",
        onAction = noop,
    )
}

/** In the middle of a hizb, on its last page, and the line that says one is finished. */
@Composable
private fun ReadingDockSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s16)) {
    ReadingDock("الحزب ٣ ، الصفحة ٤ من ١٠", "تُحسب الصفحة حين تقلبها", "توقّف هنا", noop)
    ReadingDock("الحزب ٣ ، الصفحة الأخيرة", "اضغط حين تتمّها ، أو اقلب الصفحة", "أتممت الحزب", noop)
    ReadingDock("أتممت الحزب ٣", "التالي: الحزب ٤", "توقّف هنا", noop)
}

@Composable
private fun SunSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s16)) {
    SunAt.entries.forEach { SunHorizon(it) }
}

@Composable
private fun Alarm(sun: SunAt?) = AlarmPage(
    AlarmPageWords(
        title = "تلاوة الفجر",
        time = "٦:١٠ ص",
        line = "الحزب ٣ ، البقرة ، من الصفحة ٢٥",
        read = "اقرأ الآن",
        later = "بعد عشر دقائق",
        notNow = "ليس الآن",
    ),
    sun = sun,
    onRead = noop,
    onLater = noop,
    onNotNow = noop,
)
