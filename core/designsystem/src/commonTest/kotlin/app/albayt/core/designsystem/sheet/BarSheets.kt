package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.AyahBar
import app.albayt.core.designsystem.component.AyahBarAction
import app.albayt.core.designsystem.component.PageBar
import app.albayt.core.designsystem.component.PageHeadLine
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
import app.albayt.core.testing.SnapshotScreen

/**
 * The bars: the player in its three repeat states and at each speed, the ayah bar (Q3, and saved as in Q3c), and the
 * reader's top bar, the line over its page, its page bar and the surah band. Sample copy only. Light and dark at 100,
 * 130 and 200 %, also at 320 dp; the player also on a phone on its side and on a tablet, where its caption sits
 * beside its controls on one row (Z2).
 */
internal val barSnapshots = listOf(
    SnapshotCase("playerBar", fullMatrix = true, screen = SnapshotScreen.Page) { PlayerBarSheet() },
    SnapshotCase("playerBarLoading") { PlayerBarLoadingSheet() },
    SnapshotCase("playerBarFailed", fullMatrix = true, screen = SnapshotScreen.Page) { PlayerBarFailedSheet() },
    SnapshotCase("reader", fullMatrix = true) { ReaderSheet() },
    SnapshotCase("ayahBar", fullMatrix = true) { AyahBarSheet() },
) + keepSnapshots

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
    close = "أغلق المشغّل",
    reciter = "غيّر القارئ",
)

private val playerActions = PlayerBarActions(noop, noop, noop, noop, noop, noop, noop)

private fun player(title: String, playing: Boolean, repeat: RepeatMode, speed: String, loading: Boolean = false) =
    PlayerBarState(title, reciter = "علي جابر", playing, repeat, speed, loading)

/**
 * The player bar (Q4, ADR 0051) playing, paused with the ayah repeated at its longest speed, repeating the surah,
 * and with one of the widest captions the app has. The last has a caption longer than any of them, to show what the bar
 * does with words its line cannot hold: they end in an ellipsis before the close.
 */
@Composable
private fun PlayerBarSheet() = Column {
    // The longest name of a reciter, beside a long title.
    val longest = player("المؤمنون ١١٨", playing = false, RepeatMode.Off, "١٫٥×").copy(reciter = "محمود خليل الحصري")
    PlayerBar(player("البقرة ١٥٢", playing = true, RepeatMode.Off, "١×"), playerActions, playerLabels)
    PlayerBar(player("البقرة ١٥٢", playing = false, RepeatMode.Ayah, "١٫٢٥×"), playerActions, playerLabels)
    PlayerBar(player("آل عمران ٢٠٠", playing = true, RepeatMode.Surah, "٠٫٧٥×"), playerActions, playerLabels)
    PlayerBar(longest, playerActions, playerLabels)
    PlayerBar(
        player("البقرة ١٥٢ ، آل عمران ٢٠٠ ، المؤمنون ١١٨", playing = true, RepeatMode.Off, "١×"),
        playerActions,
        playerLabels,
    )
}

/** The sound is being fetched: the ring around the play button, held still so the picture is the same every time. */
@Composable
private fun PlayerBarLoadingSheet() = Column {
    val loading = player("البقرة ١٥٢", playing = true, RepeatMode.Off, "١×", loading = true)
    PlayerBar(loading, playerActions, playerLabels, reducedMotion = true)
}

/**
 * A sound that failed (the design's answers of 30 December 2026): why stands under the title, in the reciter's
 * place, and the button is play. The second is the longest sentence a cause has, to show that it is not cut.
 */
@Composable
private fun PlayerBarFailedSheet() = Column {
    val failed = player("البقرة ١٥٢", playing = false, RepeatMode.Off, "١×")
    PlayerBar(failed.copy(problem = "انقطع الاتصال ، فتوقفت التلاوة."), playerActions, playerLabels)
    PlayerBar(
        failed.copy(problem = "ملف التلاوة على هاتفك تالف ، احذفه ونزّله من جديد."),
        playerActions,
        playerLabels,
    )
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
            AyahBarAction(AppIcon.Save, "علامة", noop),
            AyahBarAction(AppIcon.More, "المزيد", noop),
        ),
    )
    // Saved (Q3c): the mark is filled and the word changes.
    AyahBar(
        play = AyahBarAction(AppIcon.Play, "استمع", noop),
        actions = listOf(
            AyahBarAction(AppIcon.Copy, "انسخ", noop),
            AyahBarAction(AppIcon.Share, "شارك", noop),
            AyahBarAction(AppIcon.Saved, "محفوظة", noop),
            AyahBarAction(AppIcon.More, "المزيد", noop),
        ),
    )
}

@Composable
private fun ReaderSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s16)) {
    // The reader's bars are on the page's paper, whatever is behind them.
    Column(Modifier.background(AppTheme.page.paper)) {
        ReaderTopBar(
            labels = ReaderTopBarLabels(back = "رجوع", search = "ابحث", menu = "إعدادات القراءة"),
            onBack = noop,
            onSearch = noop,
            onMenu = noop,
        )
        PageHeadLine("سورة البقرة", "الجزء ٢ ، الحزب ٣")
        // Among the longest pairs there are: on the narrowest phone at the largest text the place goes under.
        PageHeadLine("سورة المنافقون", "الجزء ٢٨ ، الحزب ٥٦")
        // The page's narrow margin.
        PageHeadLine("سورة المنافقون", "الجزء ٢٨ ، الحزب ٥٦", margin = Space.s8)
        PageBar("الصفحة ٢٣", "من ٦٠٤")
        // Nothing to open: the bar has no ⋮.
        ReaderTopBar(ReaderTopBarLabels(back = "رجوع", search = "ابحث"), onBack = noop, onSearch = noop)
    }
    SurahBand("سورة التوبة", "١٢٩ آية ، ترتيبها في المصحف ٩")
}
