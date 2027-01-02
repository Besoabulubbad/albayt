package app.albayt.feature.mushaf

import app.albayt.core.common.Cause
import app.albayt.core.domain.CollectionNames
import app.albayt.core.domain.DailyKind
import app.albayt.core.domain.FontsProgress
import app.albayt.core.domain.MobileData
import app.albayt.core.domain.MushafOrder
import app.albayt.core.domain.PageMargins
import app.albayt.core.domain.PageTheme
import app.albayt.core.domain.Passage
import app.albayt.core.model.AyahKey
import app.albayt.core.model.HeardNow
import app.albayt.core.model.ListenUntil
import app.albayt.core.model.NotePlace
import app.albayt.core.model.PageFont
import app.albayt.core.model.PlaybackState
import app.albayt.core.model.ReaderPage
import app.albayt.core.model.Reciter
import app.albayt.core.model.SleepTimer
import app.albayt.core.model.StudySection
import app.albayt.core.model.SurahNameFont
import app.albayt.core.model.VerseCollection
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.SectionPressed
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * The reader (design v10 Q2). [opening] is where it opens (null until known); [pages] holds the pages loaded so far,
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
    /**
     * The selection's ayahs for copy and share; whether all of them have their bookmark («محفوظة», Q3c); and the
     * place a note on them is written at, with the note's first line once it has one ([note], Q3b). There is no
     * such place while the selection's ayahs are of two surahs: «المزيد» then has nothing in it, and is not drawn.
     */
    val passage: Passage? = null,
    val saved: Boolean = false,
    val note: SelectionNote? = null,
    val moreOpen: Boolean = false,
    /** Whether this phone makes clips (ADR 0074), and «شارك» while it asks which of the two is meant (V1). */
    val clips: Boolean = false,
    val sharing: Boolean = false,
    /** Whether this build has «دراسة»: «ادرس» in «المزيد», and «الدراسة مباشرة» in the settings. */
    val studyOpen: Boolean = false,
    /**
     * The house has closed «دراسة» for this person (Q8L): both stay where they are, with the lock, and open nothing.
     */
    val studyLocked: Boolean = false,
    val notice: Notice? = null,
    /** «أضف إلى دراسة» (Q3d) while it is open over the selection. */
    val collecting: Collecting? = null,
    val fonts: Map<Int, PageFont> = emptyMap(),
    val fontsProgress: FontsProgress? = null,
    val askMobileData: Boolean = false,
    /** The app's one choice of networks, made in «التنزيلات»: what a download that is not coming waits for. */
    val mobileData: MobileData = MobileData.NotAsked,
    val surahNames: SurahNameFont? = null,
    val settingsOpen: Boolean = false,
    /**
     * «استمع حتى» and «مؤقت النوم» as the player holds them (Q5); null until they are read, and their rows are not
     * drawn before. [choosing] is the row whose choices stand in the place of «إعدادات القراءة», which is still
     * open under them ([settingsOpen]); the reciter's stand over the page itself when they were asked for there.
     */
    val listening: ListeningRows? = null,
    val choosing: ListeningRow? = null,
    /**
     * The recitation, the playing surah's name for the mini player, and a page to turn to as it moves on, or as
     * the radio does.
     */
    val playback: PlaybackState = PlaybackState(),
    val playingSurah: String? = null,
    val follow: Int? = null,
    /**
     * The radio while the wish to hear it holds (docs/specs/screens/reader.md, "The radio on the Mushaf page"): its
     * dock stands in the player bar's slot. Null while it is off or has failed. [onAirAyah] is the ayah on air
     * while the radio is heard and its place is known, lit as a recited ayah is; null whenever it is not known.
     */
    val radio: RadioOnPage? = null,
    val onAirAyah: AyahKey? = null,
    /**
     * A live that is heard beside the app, or is on its way (docs/specs/live-heard-beside.md, "The dock"): its dock
     * stands in the player bar's slot. The page neither lights nor follows its ayah: that is the live's own page's.
     */
    val live: LiveOnPage? = null,
    /**
     * The daily reading, in the reader that was opened in its mode (ADR 0062): its bar stands in the player bar's
     * slot while no sound holds it. Null in a reader opened any other way.
     */
    val daily: DailyOnPage? = null,
    /**
     * The reading settings as kept on the device; null until they are read. The reader draws nothing before, so a
     * page never opens in one look and jumps to another.
     */
    val look: ReadingLook? = null,
    /**
     * The top bar (design answers, B.6): [barHidden] once a tap outside the words, the wait or a page turn hid it;
     * [screenReader] while TalkBack or VoiceOver is on. What the screen draws is [barShown].
     */
    val barHidden: Boolean = false,
    val screenReader: Boolean = false,
) : UiState {
    /**
     * The ayah that is lit on its page: the one being recited; while the radio plays, the one on air, or none when
     * its place is not known; and with no sound under way, the verse a jump landed on. While a sound is under way
     * the arrival verse is not lit: a still ayah beside a sound that moves reads as the ayah being heard.
     */
    val lit: AyahKey?
        get() = heard ?: highlight.takeIf { radio == null }

    /**
     * The lit ayah when it is one that is heard: the one being recited or the one on air. A screen reader is told
     * «تُتلى الآن» of it, and not of a verse a jump landed on.
     */
    val heard: AyahKey?
        get() = playback.current ?: onAirAyah.takeIf { radio != null }

    /** Whether the selection can be a clip: its ayahs are of one surah, on a phone that makes clips. */
    val canBeClip: Boolean
        get() = clips && selection?.let { it.from.surah == it.to.surah } == true

    val sheetOpen: Boolean
        get() = settingsOpen || choosing != null || askMobileData || moreOpen && note != null ||
            collecting != null || sharing

    /**
     * What keeps the top bar on screen, whatever hid it: a selection, an open sheet, a notice, a page that is not
     * there (loading or failed), a screen reader, or the daily reading's mode, whose bar is the reading's own and
     * shows the hizb's pages as they are turned (T2). The line over the page and the page bar never leave.
     */
    val barHeld: Boolean
        get() = selection != null || sheetOpen || notice != null || !pageThere || screenReader || daily != null

    val barShown: Boolean get() = !barHidden || barHeld

    /** The bar shows, nothing holds it and it hides by itself: the wait after the last touch runs. */
    val barRests: Boolean get() = !barHidden && !barHeld && look?.hideBars == true

    private val pageThere: Boolean get() = current?.let { pages[it] } is ScreenState.Content
}

/**
 * Where a note on the selected ayahs is written (docs/specs/screens.md, "Notes"): the [place], one ayah or a run of
 * ayahs of the surah [surahName], and the first line of the note that is kept there, null while there is none.
 */
data class SelectionNote(val place: NotePlace, val surahName: String, val firstLine: String? = null)

/**
 * «أضف إلى دراسة» (design v10 Q3d): the person's [collections] (null until they are read), the ones [holding] every
 * selected ayah, which carry the check, and «دراسة جديدة»: the [name] typed for it, and whether it is being asked
 * for ([naming]) in place of the list. With one [ayah] selected, each study's [sections], for it to be filed under.
 */
data class Collecting(
    val collections: List<VerseCollection>? = null,
    val holding: Set<String> = emptySet(),
    val name: NewName = NewName(),
    val naming: Boolean = false,
    val sections: Map<String, List<StudySection>> = emptyMap(),
    val ayah: AyahKey? = null,
)

/**
 * The name typed for a new collection, and whether one of the person's collections is [taken] by it already. [failed]
 * is why it could not be kept when it was last asked for; the next letter typed takes that away.
 */
data class NewName(val text: String = "", val taken: Boolean = false, val failed: Cause? = null) {
    /** Whether the collection can be made: something of the name shows, and no collection has it. */
    val usable: Boolean get() = !taken && CollectionNames.kept(text) != null
}

/**
 * The radio as its dock in the reader says it: [heard] once sound comes, and until then its sound is on its way;
 * [surah] is the name of the surah on air, null while it is not heard or its name cannot be read. Never an ayah.
 */
data class RadioOnPage(
    val heard: Boolean = false,
    val surah: String? = null,
    val station: Reciter = Reciter.Default,
)

/**
 * The daily reading as its bars in the reader say it (ADR 0062; the board's T2): the [hizb] in hand, the [page] the
 * person is on counted from its first, and how many [pages] it has; and the recitation the reading belongs to now,
 * by its [kind] and, for one the person added, the [minute] of the day it is at. With no [kind], every recitation
 * is turned off, and the bar says «تلاوة اليوم».
 */
data class DailyOnPage(
    val hizb: Int,
    val page: Int,
    val pages: Int,
    val kind: DailyKind? = null,
    val minute: Int = 0,
) {
    val last: Boolean get() = page >= pages

    /** Pages of the hizb still to turn after this one. */
    val left: Int get() = (pages - page).coerceAtLeast(0)
}

/** A live as its dock in the reader says it: its [title], null while it is not known, and what is heard [now]. */
data class LiveOnPage(val title: String?, val now: HeardNow)

/** A tap outside the words with nothing selected: it hides the bar if it shows, and shows it if hidden. */
internal fun MushafUiState.barTapped(): MushafUiState = if (barHeld) this else copy(barHidden = !barHidden)

/** The wait ran out, or a page was turned: the bar leaves, unless something holds it or it does not hide by itself. */
internal fun MushafUiState.barLeft(): MushafUiState = if (barRests) copy(barHidden = true) else this

/** The mini player's controls (design v8 §6). */
enum class PlayerControl { PlayPause, Previous, Next, Repeat, Speed, Stop }

/** A run of ayahs in Mushaf order, [from] to [to] inclusive. */
data class AyahSpan(val from: AyahKey, val to: AyahKey) {
    operator fun contains(key: AyahKey): Boolean =
        MushafOrder.compare(from, key) <= 0 && MushafOrder.compare(key, to) <= 0
}

/**
 * The reading settings as chosen in «إعدادات القراءة» (design v10 Q5; ADR 0023): the page's colour, its margins,
 * whether the screen stays on while the reader is in front («أبقِ الشاشة مضيئة»), whether the bars hide by themselves
 * («أخفِ الأشرطة وحدها»), and whether a tap on an ayah opens its study at once («الدراسة مباشرة»).
 */
data class ReadingLook(
    val margins: PageMargins = PageMargins.Narrow,
    val theme: PageTheme = PageTheme.System,
    val hideBars: Boolean = true,
    val keepScreenOn: Boolean = true,
    val tapOpensStudy: Boolean = false,
)

/** One reading setting as chosen in «إعدادات القراءة». Choosing what is chosen already changes nothing. */
sealed interface ReadingChoice {
    data class Margins(val margins: PageMargins) : ReadingChoice
    data class Theme(val theme: PageTheme) : ReadingChoice
    data class KeepScreenOn(val on: Boolean) : ReadingChoice
    data class HideBars(val on: Boolean) : ReadingChoice

    /** «الضغط على آية يفتح»: its study, or its tools. */
    data class TapOpens(val study: Boolean) : ReadingChoice

    /** A choice of one of the listening rows, made in the row's own sheet: the settings show again after it. */
    sealed interface Listening : ReadingChoice
    data class Until(val end: ListenEnd) : Listening

    /** Who is heard, now and from now on. */
    data class Who(val reciter: Reciter) : Listening

    /** A timer chosen again while it counts starts its time again; that is no change of the setting. */
    data class Sleep(val timer: SleepTimer) : Listening
}

/** The listening rows of «إعدادات القراءة» (design v10 Q5; «القارئ», ADR 0076): each opens its own choices. */
enum class ListeningRow { Reciter, Until, SleepTimer }

/**
 * The ends «استمع حتى» offers here: the ones that need no picking. The surah, the hizb or the quarter is the one the
 * ayah being recited is in. «آية أختارها» is not among them: an ayah is picked on the page, which is not built yet
 * (docs/specs/screens.md, «إعدادات القراءة»), so nothing here can ask the player for an ayah it would refuse.
 */
enum class ListenEnd(val until: ListenUntil) {
    Quran(ListenUntil.WholeQuran),
    Surah(ListenUntil.SurahEnd),
    Hizb(ListenUntil.HizbEnd),
    Quarter(ListenUntil.QuarterEnd),
}

/**
 * The listening rows as the player holds them: who is heard ([reciter]), where a recitation that runs on stops
 * ([until]) and the sleep timer ([sleepTimer]), all kept on the device.
 *
 * - [untilSurah] is the name of the surah of a chosen ayah, which the player may hold though no screen offers one
 *   yet: the row says which ayah it is.
 * - [sleepMinutesLeft] is the time left on a timer that is counting, in whole minutes with the minute under way
 *   counted, and 0 while the last ayah is heard out; null while none counts. It changes once a minute, so a screen
 *   reader is not told every second.
 */
data class ListeningRows(
    val until: ListenUntil = ListenUntil.Default,
    val untilSurah: String? = null,
    val sleepTimer: SleepTimer = SleepTimer.Off,
    val sleepMinutesLeft: Int? = null,
    val reciter: Reciter = Reciter.Default,
)

/**
 * The line of confirmation after an action (design v10 Q3c). [Saved] offers «أضف إلى دراسة» and stays five
 * seconds; the others say what happened and stay four. [RadioFailed] and [RadioNeedsConnection] say why the radio
 * that was playing under the page is over, in the words of its own page (R1).
 */
enum class Notice {
    Saved,
    Removed,
    Copied,
    CopiedMany,
    RadioFailed,
    RadioNeedsConnection,
    LiveNotHeard,
}

sealed interface MushafIntent : UiIntent {
    /** [page] is on screen; [turned] when the reader swiped to it (it then becomes the reading's place). */
    data class Shown(val page: Int, val turned: Boolean) : MushafIntent
    data class Retry(val page: Int) : MushafIntent
    data object Back : MushafIntent
    data object OpenSearch : MushafIntent

    /**
     * A word was tapped: its whole ayah is selected and the ayah bar shows; tapping inside the selection clears it.
     */
    data class TapWord(val page: Int, val line: Int, val word: Int) : Selecting

    /** A long press: the selection extends from the tapped ayah to this one (on any page), every ayah between. */
    data class LongPressWord(val page: Int, val line: Int, val word: Int) : Selecting

    /** Choosing ayahs on the page. */
    sealed interface Selecting : MushafIntent

    /** What hides and shows the top bar (design answers, B.6). A page turn hides it too ([Shown]). */
    sealed interface Bar : MushafIntent

    /**
     * A tap outside the words: the margins, between the lines, the line over the page, the page bar. With an ayah
     * selected it clears the selection; with none it hides the top bar if it shows, and shows it if hidden.
     */
    data object TapOutside : Bar

    /** Nothing on the screen was touched for as long as the bar waits: it leaves. */
    data object Rested : Bar

    /** The open sheet's actions on the chosen ayah or ayahs. */
    sealed interface SheetAction : MushafIntent
    data object CloseSheet : SheetAction

    /** «المزيد» (Q3b): the sheet of the selection's place, with «ملاحظة». */
    data class More(val open: Boolean) : SheetAction

    /** «ملاحظة»: the page the note of the selection's place is written on. */
    data object OpenNote : SheetAction

    /** «ادرس»: the study of the one ayah selected. */
    data object Study : SheetAction

    /** «علامة»: every selected ayah gets its bookmark; when they all have it («محفوظة»), it is taken off them. */
    data object ToggleSave : SheetAction

    /** The ayahs leave the app, by one of two ways. */
    sealed interface Sharing : SheetAction

    /**
     * «شارك» on the ayah bar. Of ayahs that can be a clip it opens the sheet of two rows (V1): [Share] is the first,
     * and [MakeClip] the second.
     */
    data class AskShare(val open: Boolean) : Sharing
    data object MakeClip : Sharing
    data class Share(val text: String) : Sharing
    data class Copy(val text: String) : SheetAction

    data object NoticeShown : SheetAction

    /**
     * Play on the ayah bar: one ayah selected plays from it onwards; several play exactly those. And the mini player's
     * controls.
     */
    sealed interface Listen : MushafIntent
    data object PlaySelection : Listen
    data class Player(val control: PlayerControl) : Listen

    /** The caption of the player bar, or «القارئ» in «المزيد»: the reciter's choices, straight over the page. */
    data object AskReciter : Listen

    /** The page turned to follow the recitation, or the radio. */
    data object Followed : Listen

    /** Stop on the radio's dock: the radio ends, and the dock goes. */
    data object StopRadio : Listen

    /** A tap on the words of the radio's dock: the radio's own page. */
    data object OpenRadio : Listen

    /** Stop on the live's dock: the live is left, and the dock goes. */
    data object StopLive : Listen

    /** A tap on the words of the live's dock: the live's own page. */
    data object OpenLive : Listen

    /** The daily reading's bars (ADR 0062). */
    sealed interface Daily : MushafIntent

    /** The ⋮ of the reading's top bar: the whole reader, at the same page. */
    data object WholeReader : Daily

    /** «توقّف هنا»: the reader closes; the place is kept as the pages were turned. */
    data object StopDaily : Daily

    /** «أتممت الحزب», on its last page: the hizb is finished, and the next is in hand. */
    data object FinishHizb : Daily

    /** «أضف إلى دراسة» (Q3d), which the line that says an ayah was saved opens. */
    sealed interface Collect : MushafIntent

    /** The sheet of the person's collections opens over the selection, or closes. */
    data class Collections(val open: Boolean) : Collect

    /** A tap on a collection's row: the selected ayahs go into it, or, when it holds them all, come out of it. */
    data class InCollection(val id: String) : Collect

    /** A chip of a study's sections: the selected ayah is filed under it, or taken out. */
    data class InSection(val studyId: String, val pressed: SectionPressed) : Collect

    /** «دراسة جديدة» asks for its name ([asking]), or the asking is closed and the list shows again. */
    data class NameCollection(val asking: Boolean) : Collect
    data class NameTyped(val text: String) : Collect

    /** «أضف», or the keyboard's done key: the collection is made and the selected ayahs go into it. */
    data object NameDone : Collect

    /** «إعدادات القراءة» opens, closes, or one of its settings changes. */
    sealed interface Reading : MushafIntent
    data class Settings(val open: Boolean) : Reading
    data class Choose(val choice: ReadingChoice) : Reading

    /**
     * A listening row was pressed: the choices of [row] take the place of «إعدادات القراءة». With null they close
     * without a choice, and the settings show again.
     */
    data class ListeningChoices(val row: ListeningRow?) : Reading

    /**
     * The reader's one question about downloading the Mushaf's pages on mobile data (ADR 0013) was answered. The
     * answer is the app's choice of networks, which is changed afterwards in «التنزيلات».
     */
    data class AnswerMobileData(val allow: Boolean) : Reading

    /** The question was closed without an answer: nothing is remembered, and it is asked again next time. */
    data object PostponeMobileData : Reading

    /** «التنزيلات», over the reader: back returns to the page. */
    data object OpenDownloads : Reading
}

sealed interface MushafEffect : UiEffect {
    data object Back : MushafEffect

    /** Open [key] on top of the reader; back returns to the page. */
    data class Open(val key: AppNavKey) : MushafEffect
    data object OpenDownloads : MushafEffect

    /** The radio's own page (R1), from the words of the radio's dock. */
    data object OpenRadio : MushafEffect
    data class Share(val text: String) : MushafEffect
    data class Copy(val text: String) : MushafEffect
}

/**
 * Where the Mushaf's pages are, for the one line under «التنزيلات» in «إعدادات القراءة»: how many are on the device
 * ([progress], null until it is read), and what the rest waits for when they are not coming ([mobileData]).
 */
internal data class PagesStatus(val progress: FontsProgress?, val mobileData: MobileData)

/** What the list of «إعدادات القراءة» says beside the look: the two listening rows, and where the pages are. */
internal data class SettingsRows(val listening: ListeningRows?, val pages: PagesStatus)
