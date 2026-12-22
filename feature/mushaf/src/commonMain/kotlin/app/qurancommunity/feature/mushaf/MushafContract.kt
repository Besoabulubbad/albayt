package app.qurancommunity.feature.mushaf

import app.qurancommunity.core.domain.AyahAbout
import app.qurancommunity.core.domain.FontsProgress
import app.qurancommunity.core.domain.MobileData
import app.qurancommunity.core.domain.MushafOrder
import app.qurancommunity.core.domain.PageMargins
import app.qurancommunity.core.domain.PageTheme
import app.qurancommunity.core.domain.Passage
import app.qurancommunity.core.domain.ReaderPage
import app.qurancommunity.core.model.AyahKey
import app.qurancommunity.core.model.PageFont
import app.qurancommunity.core.model.PlaybackState
import app.qurancommunity.core.model.RecitationDownloads
import app.qurancommunity.core.model.SurahNameFont
import app.qurancommunity.core.navigation.AppNavKey
import app.qurancommunity.core.ui.ScreenState
import app.qurancommunity.core.ui.UiEffect
import app.qurancommunity.core.ui.UiIntent
import app.qurancommunity.core.ui.UiState

/**
 * The reader (design v8 C2). [opening] is where it opens (null until known); [pages] holds the pages loaded so far,
 * each with its own state; [highlight] is the verse a jump landed on, shown in `accent` on its page.
 */
data class MushafUiState(
    val opening: Int? = null,
    val current: Int? = null,
    val pages: Map<Int, ScreenState<ReaderPage>> = emptyMap(),
    val highlight: AyahKey? = null,
    val failed: Boolean = false,
    /**
     * The selected ayahs, first to last in Mushaf order: a tap selects one ([tapped]); a long press on another extends
     * the selection from [tapped] to it. The ayah bar acts on all of them.
     */
    val selection: AyahSpan? = null,
    val tapped: AyahKey? = null,
    /** The tapped ayah's details for «المزيد»; the selection's ayahs for copy and share; whether all are saved. */
    val about: AyahAbout? = null,
    val passage: Passage? = null,
    val saved: Boolean = false,
    val moreOpen: Boolean = false,
    val notice: Notice? = null,
    val fonts: Map<Int, PageFont> = emptyMap(),
    val fontsProgress: FontsProgress? = null,
    val askMobileData: Boolean = false,
    /** The answer on downloading the fonts over mobile data, shown and changed in «إعدادات القراءة». */
    val mobileData: MobileData = MobileData.NotAsked,
    val surahNames: SurahNameFont? = null,
    val settingsOpen: Boolean = false,
    /** The recitation, the playing surah's name for the mini player, and a page to turn to as it moves on. */
    val playback: PlaybackState = PlaybackState(),
    val playingSurah: String? = null,
    val follow: Int? = null,
    val look: ReadingLook = ReadingLook(),
    /** The recitation on the device, for «نزّل تلاوة …» in «المزيد». */
    val recitation: RecitationDownloads = RecitationDownloads(),
) : UiState {
    val sheetOpen: Boolean get() = settingsOpen || askMobileData || moreOpen && passage != null
}

/** The mini player's controls (design v8 §6). */
enum class PlayerControl { PlayPause, Previous, Next, Repeat, Speed, Stop }

/** A run of ayahs in Mushaf order, [from] to [to] inclusive. */
data class AyahSpan(val from: AyahKey, val to: AyahKey) {
    operator fun contains(key: AyahKey): Boolean =
        MushafOrder.compare(from, key) <= 0 && MushafOrder.compare(key, to) <= 0

    /** The surahs it is in. */
    val surahs: List<Int> get() = (from.surah..to.surah).toList()
}

/** The reading settings as chosen (ADR 0023): the margins and the page's theme. */
data class ReadingLook(
    val margins: PageMargins = PageMargins.Narrow,
    val theme: PageTheme = PageTheme.System,
)

/** One reading setting changed in «إعدادات القراءة». */
sealed interface ReadingChoice {
    data class Margins(val margins: PageMargins) : ReadingChoice
    data class Theme(val theme: PageTheme) : ReadingChoice
}

/** The short confirmation after an action (design v8 §6 Toast). */
enum class Notice { Saved, Removed, Copied, CopiedMany, ListeningUnavailable, Downloading, DownloadWaitsForWifi }

sealed interface MushafIntent : UiIntent {
    /** [page] is on screen; [turned] when the reader swiped to it (it then becomes the reading's place). */
    data class Shown(val page: Int, val turned: Boolean) : MushafIntent
    data class Retry(val page: Int) : MushafIntent
    data object Back : MushafIntent
    data object OpenIndex : MushafIntent
    data object OpenSearch : MushafIntent

    /**
     * A word was tapped: its whole ayah is selected and the ayah bar shows; tapping inside the selection clears it.
     */
    data class TapWord(val page: Int, val line: Int, val word: Int) : Selecting

    /** A long press: the selection extends from the tapped ayah to this one (on any page), every ayah between. */
    data class LongPressWord(val page: Int, val line: Int, val word: Int) : Selecting

    /** Choosing ayahs on the page. */
    sealed interface Selecting : MushafIntent

    /** The open sheet's actions on the chosen ayah or ayahs. */
    sealed interface SheetAction : MushafIntent
    data object CloseSheet : SheetAction

    /** «المزيد»: the selection's details (its doors, ask in the community) in a sheet. */
    data class More(val open: Boolean) : SheetAction
    data object ToggleSave : SheetAction
    data class Share(val text: String) : SheetAction
    data class Copy(val text: String) : SheetAction
    data object Ask : SheetAction

    /** «نزّل تلاوة …»: the recitation of the selection's surahs, to listen without a connection. */
    data object DownloadRecitation : SheetAction
    data object NoticeShown : SheetAction

    /**
     * Play on the ayah bar: one ayah selected plays from it onwards; several play exactly those. And the mini player's
     * controls.
     */
    sealed interface Listen : MushafIntent
    data object PlaySelection : Listen
    data class Player(val control: PlayerControl) : Listen

    /** The page turned to follow the recitation. */
    data object Followed : Listen

    /** «إعدادات القراءة» opens, closes, or one of its settings changes. */
    sealed interface Reading : MushafIntent
    data class Settings(val open: Boolean) : Reading
    data class Choose(val choice: ReadingChoice) : Reading

    /**
     * The question about downloading the Mushaf's fonts on mobile data (ADR 0013) was answered, or the network choice
     * changed in «إعدادات القراءة».
     */
    data class AnswerMobileData(val allow: Boolean) : Reading

    /** The question was closed without an answer: nothing is remembered, and it is asked again next time. */
    data object PostponeMobileData : Reading

    /** «التنزيلات», over the reader: back returns to the page. */
    data object OpenDownloads : Reading
}

sealed interface MushafEffect : UiEffect {
    data object Back : MushafEffect
    data class OpenElsewhere(val path: List<AppNavKey>) : MushafEffect
    data object OpenDownloads : MushafEffect
    data class Share(val text: String) : MushafEffect
    data class Copy(val text: String) : MushafEffect
}

/** How far the page fonts are, and on which networks they download («تنزيل الخط»). */
internal data class FontDownload(val progress: FontsProgress?, val mobileData: MobileData)
