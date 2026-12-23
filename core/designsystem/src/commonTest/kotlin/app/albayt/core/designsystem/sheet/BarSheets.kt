package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.AyahBar
import app.albayt.core.designsystem.component.AyahBarAction
import app.albayt.core.designsystem.component.HizbProgress
import app.albayt.core.designsystem.component.MiniPlayer
import app.albayt.core.designsystem.component.MiniPlayerActions
import app.albayt.core.designsystem.component.MiniPlayerLabels
import app.albayt.core.designsystem.component.MiniPlayerState
import app.albayt.core.designsystem.component.PageBar
import app.albayt.core.designsystem.component.ReaderTopBar
import app.albayt.core.designsystem.component.ReaderTopBarLabels
import app.albayt.core.designsystem.component.RepeatMode
import app.albayt.core.designsystem.component.SurahBand
import app.albayt.core.designsystem.component.TabBar
import app.albayt.core.designsystem.component.TabItem
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.testing.SnapshotCase

/**
 * The bars of design v8 §6: the tab bar, the mini player in its three repeat states, and the reader's top bar, hizb
 * line, page bar and surah band. Sample copy only. Light and dark at 100, 130 and 200 %, also at 320 dp.
 */
internal val barSnapshots = listOf(
    SnapshotCase("tabBar", fullMatrix = true) { TabBarSheet() },
    SnapshotCase("miniPlayer", fullMatrix = true) { MiniPlayerSheet() },
    SnapshotCase("reader", fullMatrix = true) { ReaderSheet() },
    SnapshotCase("ayahBar", fullMatrix = true) { AyahBarSheet() },
)

private val noop: () -> Unit = {}

private val tabs = listOf(
    TabItem(AppIcon.TabDhikr, "الذكر"),
    TabItem(AppIcon.TabCommunity, "المجتمع"),
    TabItem(AppIcon.TabQuran, "القرآن"),
    TabItem(AppIcon.TabSettings, "الإعدادات"),
)

@Composable
private fun TabBarSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s16)) {
    TabBar(tabs, selected = 0, onSelect = {})
    TabBar(tabs, selected = 2, onSelect = {})
}

private val playerLabels = MiniPlayerLabels(
    play = "شغّل",
    pause = "أوقف",
    previous = "الآية السابقة",
    next = "الآية التالية",
    repeat = "التكرار",
    repeatOff = "بلا تكرار",
    repeatAyah = "تكرار الآية",
    repeatSurah = "تكرار السورة",
    speed = "السرعة",
    options = "نطاق التشغيل والمؤقت",
)

private val playerActions = MiniPlayerActions(noop, noop, noop, noop, noop, noop)

@Composable
private fun MiniPlayerSheet() = Column {
    MiniPlayer(MiniPlayerState("البقرة ٢٥٥", playing = true, RepeatMode.Off, "١×"), playerActions, playerLabels)
    MiniPlayer(MiniPlayerState("البقرة ٢٥٥", playing = false, RepeatMode.Ayah, "١٫٢٥×"), playerActions, playerLabels)
    MiniPlayer(MiniPlayerState("آل عمران ٢٠٠", playing = true, RepeatMode.Surah, "١×"), playerActions, playerLabels)
}

@Composable
private fun AyahBarSheet() = Column(
    Modifier.padding(Space.screenGutter),
    verticalArrangement = Arrangement.spacedBy(Space.s16),
) {
    AyahBar(
        play = AyahBarAction(AppIcon.Play, "استمع", noop),
        actions = listOf(
            AyahBarAction(AppIcon.Copy, "انسخ", noop),
            AyahBarAction(AppIcon.Share, "شارك", noop),
            AyahBarAction(AppIcon.Save, "احفظ", noop),
            AyahBarAction(AppIcon.More, "المزيد", noop),
        ),
    )
    // Saved: the mark is filled and the word changes.
    AyahBar(
        play = AyahBarAction(AppIcon.Play, "استمع", noop),
        actions = listOf(AyahBarAction(AppIcon.Saved, "محفوظة", noop), AyahBarAction(AppIcon.More, "المزيد", noop)),
    )
}

@Composable
private fun ReaderSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s16)) {
    Column {
        ReaderTopBar(
            surah = "البقرة",
            place = "الجزء ٣ ، الحزب ٥ ، الربع ٢",
            labels = ReaderTopBarLabels(back = "رجوع", surahs = "السور", search = "ابحث", index = "الفهرس"),
            onBack = noop,
            onSurahs = noop,
            onSearch = noop,
            onIndex = noop,
        )
        HizbProgress(0.4f)
    }
    SurahBand("سورة التوبة", "مدنية ، ١٢٩ آية ، ترتيبها في المصحف ٩")
    PageBar("الصفحة ١٨٧", "من ٦٠٤")
}
