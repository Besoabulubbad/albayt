package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.AyahBar
import app.albayt.core.designsystem.component.AyahBarAction
import app.albayt.core.designsystem.component.PageBar
import app.albayt.core.designsystem.component.PlayerBar
import app.albayt.core.designsystem.component.PlayerBarActions
import app.albayt.core.designsystem.component.PlayerBarLabels
import app.albayt.core.designsystem.component.PlayerBarState
import app.albayt.core.designsystem.component.ReaderTopBar
import app.albayt.core.designsystem.component.ReaderTopBarLabels
import app.albayt.core.designsystem.component.RepeatMode
import app.albayt.core.designsystem.component.SurahBand
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.testing.SnapshotCase

/**
 * The bars: the player in its three repeat states, the ayah bar, and the reader's top bar, hizb line, page bar and
 * surah band. Sample copy only. Light and dark at 100, 130 and 200 %, also at 320 dp.
 */
internal val barSnapshots = listOf(
    SnapshotCase("playerBar", fullMatrix = true) { PlayerBarSheet() },
    SnapshotCase("playerBarLoading") { PlayerBarLoadingSheet() },
    SnapshotCase("reader", fullMatrix = true) { ReaderSheet() },
    SnapshotCase("ayahBar", fullMatrix = true) { AyahBarSheet() },
)

private val noop: () -> Unit = {}

private val playerLabels = PlayerBarLabels(
    play = "شغّل",
    pause = "أوقف",
    loading = "يُحمَّل الصوت",
    previous = "الآية السابقة",
    next = "الآية التالية",
    repeat = "التكرار",
    repeatOff = "بلا تكرار",
    repeatAyah = "تكرار الآية",
    repeatSurah = "تكرار السورة",
    speed = "السرعة",
    stop = "إيقاف التلاوة",
)

private val playerActions = PlayerBarActions(noop, noop, noop, noop, noop, noop)

private fun player(title: String, playing: Boolean, repeat: RepeatMode, speed: String, loading: Boolean = false) =
    PlayerBarState(title, reciter = "علي جابر", playing, repeat, speed, loading)

/** The player bar (Q4) playing, paused with the ayah repeated at its longest speed, and repeating the surah. */
@Composable
private fun PlayerBarSheet() = Column {
    PlayerBar(player("البقرة ١٥٢", playing = true, RepeatMode.Off, "١×"), playerActions, playerLabels)
    PlayerBar(player("البقرة ١٥٢", playing = false, RepeatMode.Ayah, "١٫٢٥×"), playerActions, playerLabels)
    PlayerBar(player("آل عمران ٢٠٠", playing = true, RepeatMode.Surah, "٠٫٧٥×"), playerActions, playerLabels)
}

/** The sound is being fetched: the ring around the play button, held still so the picture is the same every time. */
@Composable
private fun PlayerBarLoadingSheet() = Column {
    val loading = player("البقرة ١٥٢", playing = true, RepeatMode.Off, "١×", loading = true)
    PlayerBar(loading, playerActions, playerLabels, reducedMotion = true)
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
    }
    SurahBand("سورة التوبة", "مدنية ، ١٢٩ آية ، ترتيبها في المصحف ٩")
    PageBar("الصفحة ١٨٧", "من ٦٠٤")
}
