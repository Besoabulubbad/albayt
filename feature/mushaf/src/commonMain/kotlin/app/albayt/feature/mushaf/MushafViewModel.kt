package app.albayt.feature.mushaf

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.AyahAction
import app.albayt.core.analytics.CollectionFrom
import app.albayt.core.analytics.CountBucket
import app.albayt.core.analytics.SelectionCount
import app.albayt.core.analytics.Setting
import app.albayt.core.analytics.SettingValue
import app.albayt.core.common.AppResult
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.ClipsOffered
import app.albayt.core.domain.CollectionNames
import app.albayt.core.domain.DailyDay
import app.albayt.core.domain.DailyReading
import app.albayt.core.domain.Downloads
import app.albayt.core.domain.Listening
import app.albayt.core.domain.ListeningSettings
import app.albayt.core.domain.LiveBeside
import app.albayt.core.domain.LiveHeard
import app.albayt.core.domain.MobileData
import app.albayt.core.domain.MushafOrder
import app.albayt.core.domain.Notes
import app.albayt.core.domain.PageTheme
import app.albayt.core.domain.Radio
import app.albayt.core.domain.ReadMushaf
import app.albayt.core.domain.ReaderSettings
import app.albayt.core.domain.StudyDoor
import app.albayt.core.domain.StudyParts
import app.albayt.core.domain.UntilAnswer
import app.albayt.core.domain.settingValue
import app.albayt.core.model.AyahKey
import app.albayt.core.model.ListenUntil
import app.albayt.core.model.MushafLine
import app.albayt.core.model.MushafPage
import app.albayt.core.model.NotePlace
import app.albayt.core.model.PlaybackState
import app.albayt.core.model.RadioState
import app.albayt.core.model.ReaderPage
import app.albayt.core.model.Reciter
import app.albayt.core.model.SleepTimer
import app.albayt.core.model.VerseCollection
import app.albayt.core.navigation.ClipKey
import app.albayt.core.navigation.LiveKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.MushafSearchKey
import app.albayt.core.navigation.NoteKey
import app.albayt.core.navigation.SearchDoor
import app.albayt.core.navigation.StudyAyahKey
import app.albayt.core.platform.NetworkInfo
import app.albayt.core.platform.ScreenReader
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ScreenViewModel
import app.albayt.core.ui.SectionPressed
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlin.time.Duration

/**
 * Opens at the key's verse or page, or where the Mushaf reading was left (docs/specs/screens.md §4). Pages load around
 * the one on screen. A page the reader turned to becomes the reading's place; the opening page of a jump does not.
 *
 * What is done with the selected ayahs is counted (tracking plan, Q4 and Q6): that an ayah was selected, which action
 * of the bar was used, a bookmark set or taken off, a collection made and an ayah put in one, and «ملاحظة» pressed in
 * «المزيد». Never which ayah, which surah, a collection's name or a note's words. So is a reading setting that
 * changed (Q12): which one, and the choice's code.
 *
 * «المزيد» (Q3b) holds «ملاحظة»: the note of the selection's place, which is written on a page of its own
 * ([NoteKey]). The reader follows that note's first line while the selection lasts, to show it under the row.
 *
 * «استمع حتى» and «مؤقت النوم» are the player's ([ListeningSettings]): the reader shows what the player holds and
 * hands it each choice.
 *
 * While the radio plays ([Radio]) the reader holds its dock, lights the ayah on air and turns with it, by the rule
 * it follows a recitation with ([turnWith]); it lights nothing while that ayah is not known
 * (docs/specs/screens/reader.md, "The radio on the Mushaf page").
 *
 * While a live is heard beside the app ([LiveBeside]) the reader holds its dock in the same slot, and nothing else of
 * it (docs/specs/live-heard-beside.md, "The dock").
 */
@Suppress("LongParameterList") // where it opens, and one for each thing the reader asks of the app
class MushafViewModel(
    private val key: MushafKey,
    private val reader: ReadMushaf,
    private val actions: AyahActions,
    private val network: NetworkInfo,
    private val settings: ReaderSettings,
    private val listening: Listening,
    private val listeningSettings: ListeningSettings,
    private val downloads: Downloads,
    private val screenReader: ScreenReader,
    private val notes: Notes,
    private val analytics: Analytics,
    private val radio: Radio,
    private val beside: LiveBeside,
    private val daily: DailyReading? = null,
    private val door: StudyDoor? = null,
    private val parts: StudyParts? = null,
    clips: ClipsOffered? = null,
) : ScreenViewModel<MushafUiState, MushafIntent, MushafEffect>(
    MushafUiState(studyOpen = door?.open == true, clips = clips?.offered == true),
) {

    private val mushafFonts = downloads.fonts
    private var savedJob: Job? = null

    /** The following of the selection's note, which ends with the selection. */
    private var noteJob: Job? = null

    /** Whether this selection was already counted as more than one ayah. */
    private var severalCounted = false
    private var collectingJob: Job? = null
    private val fontJobs = mutableMapOf<Int, Job>()

    /**
     * The ayah last lit for the radio in this listening: where the reader was following from. It is kept while the
     * sound is on its way, so that the page still turns when the air comes back on the next page or in the next
     * surah; it goes when the radio is over.
     */
    private var airWas: AyahKey? = null

    init {
        open()
        launch { mushafFonts.progress.collect { setState { copy(fontsProgress = it) } } }
        launch { askAboutMobileData() }
        launch { mushafFonts.network.collect { setState { copy(mobileData = it) } } }
        // Every surah's basmala is drawn in page 1's font (the printed basmala), so page 1 is followed from the start.
        followFont(BASMALA_PAGE)
        launch { mushafFonts.surahNames().collect { setState { copy(surahNames = it) } } }
        launch { listening.state.collect(::played) }
        launch { radio.state.collect { onRadio(it) } }
        launch { radio.ayahOnAir.collect(::airMoved) }
        door?.let { study -> launch { study.locked.collect { setState { copy(studyLocked = it) } } } }
        launch { beside.state.collect(::onLive) }
        // Only the reader the daily reading opened counts pages and has its bar (ADR 0062).
        dailyMode?.let { reading -> launch(twiceIsSafe = true) { reading.day.collect(::onDaily) } }
        launch {
            combine(
                settings.margins,
                settings.theme,
                settings.hideBars,
                settings.keepScreenOn,
                settings.tapOpensStudy,
                ::ReadingLook,
            ).collect { setState { copy(look = it) } }
        }
        launch { listeningRows().collect { setState { copy(listening = it) } } }
        launch { screenReader.on.collect { on -> setState { copy(screenReader = on) } } }
        // What holds the top bar on screen also brings it back: when it lets go, the bar is there and waits again.
        launch {
            state.map { it.barHeld }.distinctUntilChanged().collect { held ->
                if (held) setState { copy(barHidden = false) }
            }
        }
    }

    override fun handle(intent: MushafIntent) = when (intent) {
        is MushafIntent.Shown -> shown(intent.page, intent.turned)
        is MushafIntent.Retry -> load(intent.page, force = true)
        MushafIntent.Back -> sendEffect(MushafEffect.Back)
        MushafIntent.OpenSearch -> sendEffect(MushafEffect.Open(MushafSearchKey(from = SearchDoor.Reader)))
        is MushafIntent.Selecting -> selecting(intent)
        is MushafIntent.Bar -> bar(intent)
        is MushafIntent.SheetAction -> sheet(intent)
        is MushafIntent.Reading -> reading(intent)
        is MushafIntent.Listen -> listen(intent)
        is MushafIntent.Collect -> collect(intent)
        is MushafIntent.Daily -> daily(intent)
    }

    /** The daily reading, in the reader it opened; null in a reader opened any other way. */
    private val dailyMode: DailyReading? get() = daily?.takeIf { key.daily }

    private fun daily(intent: MushafIntent.Daily) {
        when (intent) {
            MushafIntent.StopDaily -> sendEffect(MushafEffect.Back)
            MushafIntent.FinishHizb -> write { finishedHizb(dailyMode?.finish()) }
            MushafIntent.WholeReader -> sendEffect(MushafEffect.Open(MushafKey(page = currentState.current)))
        }
    }

    /**
     * The day as the rules give it: the bars say the recitation the reading belongs to now, the hizb in hand and the
     * page the person is on.
     */
    private fun onDaily(read: AppResult<DailyDay>) {
        val day = (read as? AppResult.Success)?.value
        val sitting = day?.current(daily?.now() ?: return)
        setState {
            copy(
                daily = day?.let {
                    DailyOnPage(it.hizb.number, it.read + 1, it.hizb.pages, sitting?.time?.kind, sitting?.minute ?: 0)
                },
            )
        }
    }

    /** A hizb was finished: the reader closes, and the reading's page says «أتممت الحزب» (T3). */
    private fun finishedHizb(hizb: Int?) {
        hizb ?: return
        sendEffect(MushafEffect.Back)
    }

    private fun listen(intent: MushafIntent.Listen) = when (intent) {
        MushafIntent.PlaySelection -> playSelection()
        is MushafIntent.Player -> player(intent.control)
        MushafIntent.Followed -> setState { copy(follow = null) }
        // «المزيد» closes under it; what is selected stays, so that «استمع» is there when the voice is chosen.
        MushafIntent.AskReciter ->
            setState { if (listening == null) this else copy(moreOpen = false, choosing = ListeningRow.Reciter) }
        MushafIntent.StopRadio -> radio.stop()
        MushafIntent.OpenRadio -> sendEffect(MushafEffect.OpenRadio)
        MushafIntent.StopLive -> beside.stop()
        MushafIntent.OpenLive -> (beside.state.value as? LiveHeard.On)?.let { heard ->
            sendEffect(MushafEffect.Open(LiveKey(heard.live.value)))
        } ?: Unit
    }

    private fun player(control: PlayerControl) = when (control) {
        PlayerControl.PlayPause -> listening.playPause()
        PlayerControl.Previous -> listening.skip(forward = false)
        PlayerControl.Next -> listening.skip(forward = true)
        PlayerControl.Repeat -> listening.cycleRepeat()
        PlayerControl.Speed -> listening.nextSpeed()
        PlayerControl.Stop -> listening.stop()
    }

    /**
     * The recitation moved: the mini player shows it and its ayah is lit, and the reader turns with it by the
     * following rule ([turnWith]). A recitation whose sound failed stays where it stopped: the player bar says why
     * for as long as it stays, and its play goes on from that ayah (docs/specs/screens/listening.md, "A sound that
     * fails").
     */
    private fun played(playback: PlaybackState) {
        val before = currentState.playback
        setState { copy(playback = playback) }
        val current = playback.current ?: return
        if (current == before.current) return
        launch {
            if (current.surah != before.current?.surah) {
                listening.surahName(current.surah)?.let { name -> setState { copy(playingSurah = name) } }
            }
            turnWith(before.current, current)
        }
    }

    /**
     * The following rule, the one there is, for a recitation and for the radio: the ayah that is heard moved from
     * [before] to [now]. The reader turns with it only while it is on the page of [before] (following along); a
     * reader opened elsewhere, or turned away by hand, stays where it is. Following is taken up again by turning
     * back to the page of the ayah that is heard: the next ayah on another page then turns the reader.
     */
    private suspend fun turnWith(before: AyahKey?, now: AyahKey) {
        val page = listening.pageOf(now)
        val following = before?.let { listening.pageOf(it) } == currentState.current
        if (page != null && following && page != currentState.current) setState { copy(follow = page) }
    }

    /**
     * The radio said what it does. While the wish to hear it holds, its dock stands in the player bar's slot: its
     * sound on its way, or the surah on air once it is heard. A radio that is off has no dock; one that failed while
     * this page had its dock says so in the line at the page's foot, in the words of the radio's own page, since
     * nothing else on this page would.
     */
    private suspend fun onRadio(now: RadioState) {
        val had = currentState.radio != null
        val dock = when (now) {
            is RadioState.Loading -> RadioOnPage(station = Reciter.of(now.station))
            is RadioState.Playing ->
                RadioOnPage(heard = true, radio.surahName(now.onAir.surah), Reciter.of(now.station))
            RadioState.Off, is RadioState.Failed, is RadioState.NoConnection -> null
        }
        val said = when (now) {
            is RadioState.Failed -> Notice.RadioFailed
            is RadioState.NoConnection -> Notice.RadioNeedsConnection
            RadioState.Off, is RadioState.Loading, is RadioState.Playing -> null
        }
        if (dock == null) airWas = null
        setState { copy(radio = dock, notice = said.takeIf { had } ?: notice) }
    }

    /**
     * What this phone hears of a live, beside the app: its dock stands in the player bar's slot while there is
     * something to hear or on its way. One that is not heard any more while this page had its dock is said in the
     * line at the page's foot, since the dock just goes; its card on ذِكر says why. One that ended is not: the
     * reciter's own last words said so.
     */
    private fun onLive(now: LiveHeard) {
        val had = currentState.live != null
        val dock = (now as? LiveHeard.On)?.let { LiveOnPage(it.title, it.now) }
        setState { copy(live = dock, notice = if (had && now is LiveHeard.Over) Notice.LiveNotHeard else notice) }
    }

    /**
     * The ayah on air moved, or is no longer known (null): it is lit, or nothing is. The reader turns with it by
     * the following rule, from the ayah that was last lit: a gap in the sound, or the next surah, does not end
     * the following.
     */
    private fun airMoved(ayah: AyahKey?) {
        setState { copy(onAirAyah = ayah) }
        val now = ayah ?: return
        val before = airWas
        airWas = now
        if (before != null && before != now) launch { turnWith(before, now) }
    }

    private fun selecting(intent: MushafIntent.Selecting) = when (intent) {
        is MushafIntent.TapWord -> keyAt(intent.page, intent.line, intent.word)?.let(::tapped) ?: Unit
        is MushafIntent.LongPressWord -> keyAt(intent.page, intent.line, intent.word)?.let(::mark) ?: Unit
    }

    private fun bar(intent: MushafIntent.Bar) = when (intent) {
        MushafIntent.TapOutside -> if (currentState.selection != null) close() else setState { barTapped() }
        MushafIntent.Rested -> setState { barLeft() }
    }

    private fun sheet(intent: MushafIntent.SheetAction) = when (intent) {
        MushafIntent.CloseSheet -> close()
        is MushafIntent.More -> {
            // It opens only over a selection that has a place for a note: the sheet holds nothing else.
            val open = intent.open && currentState.note != null
            if (open) used(AyahAction.More)
            setState { copy(moreOpen = open) }
        }
        MushafIntent.OpenNote -> openNote()
        MushafIntent.Study -> currentState.selection?.from?.let(::study) ?: Unit
        MushafIntent.ToggleSave -> toggleSave()
        is MushafIntent.Sharing -> sharing(intent)
        is MushafIntent.Copy -> {
            used(AyahAction.Copy)
            sendEffect(MushafEffect.Copy(intent.text))
            val many = currentState.selection?.let { it.from != it.to } == true
            // The line is on the page, under any sheet: «المزيد» closes so that it is seen.
            setState { copy(notice = if (many) Notice.CopiedMany else Notice.Copied, moreOpen = false) }
        }
        MushafIntent.NoticeShown -> setState { copy(notice = null) }
    }

    private fun sharing(intent: MushafIntent.Sharing) = when (intent) {
        is MushafIntent.AskShare -> setState { copy(sharing = intent.open) }
        MushafIntent.MakeClip -> makeClip()
        is MushafIntent.Share -> {
            used(AyahAction.Share)
            setState { copy(sharing = false) }
            sendEffect(MushafEffect.Share(intent.text))
        }
    }

    /** «مقطع فيديو»: the clip's own page, over the selection, which is there when it is left. */
    private fun makeClip() {
        val ayahs = currentState.selection ?: return
        setState { copy(sharing = false) }
        sendEffect(MushafEffect.Open(ClipKey(ayahs.from.surah, ayahs.from.ayah, ayahs.to.ayah)))
    }

    /** One of the ayah bar's actions was used (tracking plan, Q4). */
    private fun used(action: AyahAction) = analytics.log(AnalyticsEvent.AyahActionTap(action))

    private fun reading(intent: MushafIntent.Reading) = when (intent) {
        is MushafIntent.Settings -> setState { copy(settingsOpen = intent.open, choosing = null) }
        is MushafIntent.Choose -> choose(intent.choice)
        is MushafIntent.ListeningChoices -> setState { copy(choosing = intent.row.takeIf { settingsOpen }) }
        is MushafIntent.AnswerMobileData -> {
            setState { copy(askMobileData = false) }
            write { downloads.allowMobileData(intent.allow) }
            Unit
        }
        MushafIntent.PostponeMobileData -> setState { copy(askMobileData = false) }
        MushafIntent.OpenDownloads -> {
            setState { copy(settingsOpen = false) }
            close()
            sendEffect(MushafEffect.OpenDownloads)
        }
    }

    /**
     * A reading setting was chosen in «إعدادات القراءة»: it is kept on the device, and the reader follows what is
     * kept. One that changed is counted (tracking plan, `setting_change`); a choice made again is no change, and
     * «الهوامش» is not in the plan.
     */
    private fun choose(choice: ReadingChoice) {
        val look = currentState.look ?: return
        when (choice) {
            is ReadingChoice.Listening -> return chooseListening(choice)
            // Not in the tracking plan.
            is ReadingChoice.Margins, is ReadingChoice.TapOpens -> Unit
            is ReadingChoice.Theme -> counted(Setting.PageColour, choice.theme.code(), choice.theme != look.theme)
            is ReadingChoice.KeepScreenOn ->
                counted(Setting.KeepScreenOn, onOff(choice.on), choice.on != look.keepScreenOn)
            is ReadingChoice.HideBars -> counted(Setting.HideBars, onOff(choice.on), choice.on != look.hideBars)
        }
        write {
            when (choice) {
                is ReadingChoice.Margins -> settings.setMargins(choice.margins)
                is ReadingChoice.Theme -> settings.setTheme(choice.theme)
                is ReadingChoice.KeepScreenOn -> settings.setKeepScreenOn(choice.on)
                is ReadingChoice.HideBars -> settings.setHideBars(choice.on)
                is ReadingChoice.TapOpens -> settings.setTapOpensStudy(choice.study)
                is ReadingChoice.Listening -> Unit
            }
        }
    }

    /**
     * The listening rows as the player holds them. The time left on a counting timer is given in whole minutes,
     * so the row changes once a minute and not every second; a timer that was just turned off has none.
     */
    private fun listeningRows() = combine(
        listeningSettings.until,
        listeningSettings.sleepTimer,
        listeningSettings.sleepLeft.map { it?.wholeMinutesLeft() }.distinctUntilChanged(),
        listeningSettings.reciter,
    ) { until, timer, left, reciter ->
        ListeningRows(
            until = until,
            untilSurah = (until as? ListenUntil.Ayah)?.let { listening.surahName(it.key.surah) },
            sleepTimer = timer,
            sleepMinutesLeft = left.takeIf { timer != SleepTimer.Off },
            reciter = reciter,
        )
    }

    /**
     * «القارئ», «استمع حتى» or «مؤقت النوم» was chosen in its row's sheet: the player keeps it, a recitation under way
     * takes it, and «إعدادات القراءة» shows again, or the page when the choice was asked for on it.
     * The rows then say what the player holds, not what was pressed.
     *
     * One that the player kept and that differs from what it held is counted (tracking plan, `setting_change`). A
     * timer chosen again still goes to the player, which starts the time of one that is counting again.
     */
    private fun chooseListening(choice: ReadingChoice.Listening) {
        val held = currentState.listening ?: return
        setState { copy(choosing = null) }
        write {
            when (choice) {
                is ReadingChoice.Until -> {
                    val until = choice.end.until
                    val kept = listeningSettings.setUntil(until) == UntilAnswer.Kept
                    counted(Setting.ListenUntil, until.settingValue, kept && until != held.until)
                }
                // Not counted: the tracking plan does not name it.
                is ReadingChoice.Who -> listeningSettings.setReciter(choice.reciter)
                is ReadingChoice.Sleep -> {
                    listeningSettings.setSleepTimer(choice.timer)
                    counted(Setting.SleepTimer, choice.timer.settingValue, choice.timer != held.sleepTimer)
                }
            }
        }
    }

    private fun counted(setting: Setting, value: SettingValue, changed: Boolean) {
        if (changed) analytics.log(AnalyticsEvent.SettingChange(setting, value))
    }

    private fun onOff(on: Boolean): SettingValue = if (on) SettingValue.On else SettingValue.Off

    private fun PageTheme.code(): SettingValue = when (this) {
        PageTheme.System -> SettingValue.App
        PageTheme.Light -> SettingValue.Light
        PageTheme.Dark -> SettingValue.Dark
    }

    /** On mobile data, with the question never answered, ask once (ADR 0013); on Wi-Fi the download just runs. */
    private suspend fun askAboutMobileData() {
        // Nothing to ask once every page is on the device.
        if (mushafFonts.progress.first().complete) return
        if (network.metered() && mushafFonts.mobileData() == MobileData.NotAsked) {
            setState { copy(askMobileData = true) }
        }
    }

    /**
     * Each loaded page follows its font: the fallback, then the exact font the moment it is on the device.
     *
     * A page that is [arriving] is shown together with the first word about its font, so it is laid out once, in
     * the font it will keep: shown before that word, it was laid out in the fallback and then again in its own.
     */
    private fun followFont(page: Int, arriving: ScreenState.Content<ReaderPage>? = null) {
        if (fontJobs.containsKey(page)) {
            // Its font is followed already (the first page's, or a page read again): it is shown at once.
            if (arriving != null) setState { copy(pages = pages + (page to arriving)) }
            return
        }
        fontJobs[page] = launch {
            var waiting = arriving
            mushafFonts.font(page).collect { font ->
                val shown = waiting
                waiting = null
                setState {
                    copy(pages = if (shown == null) pages else pages + (page to shown), fonts = fonts + (page to font))
                }
            }
        }
    }

    /** The ayah of the word at [line] and [word] on [page], if that page is loaded. */
    private fun keyAt(page: Int, line: Int, word: Int): AyahKey? {
        val loaded = (currentState.pages[page] as? ScreenState.Content)?.data ?: return null
        val words = loaded.page.lines.getOrNull(line) as? MushafLine.Words ?: return null
        return words.words.getOrNull(word)?.ayah
    }

    /**
     * A tap on an ayah. With «الدراسة مباشرة» chosen it opens the ayah's study, over the ayah selected: Back from the
     * study arrives at it with its bar. A long press still only selects.
     */
    private fun tapped(key: AyahKey) {
        select(key)
        val chosen = currentState.studyOpen && !currentState.studyLocked && currentState.look?.tapOpensStudy == true
        if (chosen && currentState.selection?.contains(key) == true) study(key)
    }

    private fun study(key: AyahKey) {
        setState { copy(moreOpen = false) }
        sendEffect(MushafEffect.Open(StudyAyahKey(key.surah, key.ayah)))
    }

    /** A tap: inside the selection it clears it; elsewhere it selects that one ayah (moving any selection there). */
    private fun select(key: AyahKey) {
        if (currentState.selection?.contains(key) == true) {
            close()
            return
        }
        setState { copy(tapped = key, moreOpen = false) }
        // Counted once, when a selection begins. Moving it to another ayah is the same selection: a count for each
        // ayah touched would be a count of what is read.
        if (currentState.selection == null) analytics.log(AnalyticsEvent.AyahSelect(SelectionCount.One))
        selectSpan(AyahSpan(key, key))
    }

    /** A long press extends the selection from the tapped ayah to this one; with nothing selected, it selects it. */
    private fun mark(key: AyahKey) {
        val tapped = currentState.tapped
        if (tapped == null) {
            select(key)
            return
        }
        val span = if (MushafOrder.compare(tapped, key) <= 0) AyahSpan(tapped, key) else AyahSpan(key, tapped)
        // Counted once in a selection, the first time it becomes more than one ayah; making the range longer or
        // shorter, or back to one and out again, is the same selection.
        if (!severalCounted && span.from != span.to) {
            severalCounted = true
            analytics.log(AnalyticsEvent.AyahSelect(SelectionCount.Several))
        }
        selectSpan(span)
    }

    /**
     * Selects [span]: its ayahs' words for copy and share; whether they all have their bookmark, live; and, when
     * they are of one surah, the place a note on them is written at, with that note's first line, live.
     */
    private fun selectSpan(span: AyahSpan) {
        setState { copy(selection = span, passage = null, note = null, notice = notice.ofThisSelection()) }
        savedJob?.cancel()
        noteJob?.cancel()
        savedJob = launch {
            val passage = (actions.passage(span.from, span.to) as? AppResult.Success)?.value ?: return@launch
            if (currentState.selection != span) return@launch
            // The place comes with the words, in one change, so the bar takes its full shape at once.
            val place = NotePlace.of(span.from, span.to)?.let { SelectionNote(it, passage.names.getValue(it.surah)) }
            setState { copy(passage = passage, note = place) }
            if (place != null) {
                // A piece of work of its own (the base class's `launch` does not end with the work it is started
                // in), so it is held and ended with the selection it follows.
                noteJob = launch {
                    notes.firstLine(place.place).collect { line ->
                        setState { copy(note = place.copy(firstLine = line)) }
                    }
                }
            }
            val keys = passage.ayahs.map { it.key }.take(MAX_SAVED_WATCHED)
            combine(keys.map(actions::saved)) { all -> all.all { it } }
                .collect { saved -> setState { copy(saved = saved) } }
        }
    }

    /** One ayah selected: from it onwards. Several: exactly those, then stop. The bar closes. */
    private fun playSelection() {
        val span = currentState.selection ?: return
        used(AyahAction.Listen)
        close()
        if (span.from == span.to) listening.listenFrom(span.from) else listening.listenRange(span.from, span.to)
    }

    private fun close() {
        severalCounted = false
        savedJob?.cancel()
        noteJob?.cancel()
        collectingJob?.cancel()
        setState {
            copy(
                selection = null,
                tapped = null,
                passage = null,
                saved = false,
                note = null,
                moreOpen = false,
                sharing = false,
                collecting = null,
                notice = notice.ofThisSelection(),
            )
        }
    }

    /**
     * The line that says the selection was saved offers «أضف إلى دراسة» for that selection, so it goes when the
     * selection changes or is cleared; any other line stays its time.
     */
    private fun Notice?.ofThisSelection(): Notice? = takeUnless { it == Notice.Saved }

    /** The selected ayahs, once their words are read. */
    private fun selected(): List<AyahKey>? = currentState.passage?.ayahs?.map { it.key }

    /**
     * «علامة» (Q3c): every selected ayah gets its bookmark, or, when they all have it already, loses it. The line
     * says which, on the page: «المزيد» closes so that it is seen.
     */
    private fun toggleSave() {
        val keys = selected() ?: return
        val removing = currentState.saved
        used(AyahAction.Bookmark)
        write {
            keys.forEach { key -> if (actions.saved(key).first() == removing) actions.toggleSaved(key) }
            analytics.log(AnalyticsEvent.BookmarkSet(on = !removing))
            setState { copy(notice = if (removing) Notice.Removed else Notice.Saved, moreOpen = false) }
        }
    }

    private fun collect(intent: MushafIntent.Collect) = when (intent) {
        is MushafIntent.Collections -> if (intent.open) openCollections() else closeCollections()
        is MushafIntent.InCollection -> inCollection(intent.id)
        is MushafIntent.InSection -> inSection(intent.studyId, intent.pressed)
        is MushafIntent.NameCollection -> setState { copy(collecting = collecting?.copy(naming = intent.asking)) }
        is MushafIntent.NameTyped -> typed(intent.text)
        MushafIntent.NameDone -> nameDone()
    }

    /**
     * «أضف إلى دراسة» (Q3d) opens over the selection: the person's collections, and which of them hold every
     * selected ayah, both live. The line that led here goes.
     */
    private fun openCollections() {
        val keys = selected() ?: return
        // One ayah can be filed under a study's sections too, where the study is open.
        val ayah = keys.singleOrNull().takeIf { door?.open == true }
        val sections = parts?.takeIf { ayah != null }?.sections() ?: flowOf(emptyMap())
        setState { copy(collecting = Collecting(ayah = ayah), notice = null, moreOpen = false) }
        collectingJob?.cancel()
        collectingJob = launch {
            combine(actions.collections(), actions.holding(keys.take(MAX_SAVED_WATCHED)), sections, ::Triple)
                .collect { (all, holding, sections) ->
                    setState {
                        copy(
                            collecting = collecting?.copy(
                                collections = all,
                                holding = holding,
                                sections = sections,
                                name = collecting.name.among(all),
                            ),
                        )
                    }
                }
        }
    }

    private fun closeCollections() {
        collectingJob?.cancel()
        setState { copy(collecting = null) }
    }

    /** A collection's row: the selected ayahs go into it, or come out of it when it holds them all. */
    private fun inCollection(id: String) {
        val keys = selected() ?: return
        val adding = id !in (currentState.collecting ?: return).holding
        write {
            val changed = actions.setCollected(keys, id, adding)
            if (changed && adding) analytics.log(AnalyticsEvent.CollectionAdd(CollectionFrom.SavedLine))
        }
    }

    private fun inSection(studyId: String, pressed: SectionPressed) {
        val (parts, key) = (parts ?: return) to (currentState.collecting?.ayah ?: return)
        write {
            when (pressed) {
                is SectionPressed.In -> parts.file(pressed.sectionId, key, pressed.filed)
                SectionPressed.None -> parts.unfile(studyId, key)
                // The sheet has no way to a new section: a study's own page has.
                SectionPressed.New -> Unit
            }
        }
    }

    /** The name as the field keeps it: no longer than a name may be, and said to be taken when a collection has it. */
    private fun typed(text: String) {
        setState {
            val name = NewName(CollectionNames.typed(text)).among(collecting?.collections.orEmpty())
            copy(collecting = collecting?.copy(name = name))
        }
    }

    /**
     * «أضف»: the collection is made and the selected ayahs go into it. The list comes back at once, so a second
     * press finds nothing to make; the new collection shows in it with its check.
     */
    private fun nameDone() {
        val asked = currentState.collecting ?: return
        val keys = selected() ?: return
        if (!asked.naming || !asked.name.usable) return
        setState { copy(collecting = asked.copy(naming = false)) }
        write(
            // The asking comes back with what was typed, and says why it could not be kept.
            onFailed = { cause ->
                setState {
                    copy(collecting = this.collecting?.copy(naming = true, name = asked.name.copy(failed = cause)))
                }
            },
        ) {
            val count = actions.newCollection(asked.name.text, keys)
            if (count == null) {
                // The name was taken meanwhile: the asking comes back with what was typed.
                setState { copy(collecting = this.collecting?.copy(naming = true)) }
                return@write
            }
            analytics.log(AnalyticsEvent.CollectionCreate(bucket(count)))
            analytics.log(AnalyticsEvent.CollectionAdd(CollectionFrom.SavedLine))
            setState { copy(collecting = this.collecting?.copy(name = NewName())) }
        }
    }

    private fun NewName.among(collections: List<VerseCollection>): NewName =
        copy(taken = collections.any { CollectionNames.same(it.name.orEmpty(), text) })

    /** How many collections the person has, as the tracking plan counts them. */
    private fun bucket(count: Int): CountBucket = when {
        count <= 1 -> CountBucket.One
        count <= FEW_COLLECTIONS -> CountBucket.TwoToFive
        else -> CountBucket.SixOrMore
    }

    /**
     * «ملاحظة» in «المزيد»: the page of the note of the selection's place opens over the reader, and the sheet
     * closes. The selection stays, so Back from the note returns to the ayahs it is on.
     */
    private fun openNote() {
        val place = currentState.note?.place ?: return
        used(AyahAction.Note)
        setState { copy(moreOpen = false) }
        sendEffect(MushafEffect.Open(NoteKey(place.surah, place.fromAyah, place.toAyah)))
    }

    private fun open() {
        launch {
            val verse = key.verseKey?.let(::parseVerse)
            when (val start = reader.start(key.page, verse)) {
                is AppResult.Success -> {
                    val (page, verse) = start.value
                    setState { copy(opening = page, current = page, highlight = verse) }
                    around(start.value.page)
                }
                is AppResult.Failure -> setState { copy(failed = true) }
            }
        }
    }

    private fun shown(page: Int, turned: Boolean) {
        setState { copy(current = page) }
        around(page)
        if (!turned) return
        // A page turn hides the top bar, as the wait does (design answers, B.6).
        setState { barLeft() }
        // The place read is the person's own: it is kept though the reader closes at once.
        write {
            val loaded = (currentState.pages[page] as? ScreenState.Content)?.data ?: return@write
            reader.read(loaded)
        }
        // In the daily reading's mode a page is counted when it is turned to, forward only (the rules' own).
        dailyMode?.let { reading -> write { finishedHizb(reading.shown(page)) } }
    }

    /** The page on screen and its neighbours, so a swipe never shows an empty page. */
    private fun around(page: Int) {
        for (near in page - 1..page + 1) if (near in 1..MushafPage.COUNT) load(near)
    }

    private fun load(page: Int, force: Boolean = false) {
        val known = currentState.pages[page]
        if (!force && (known is ScreenState.Content || known is ScreenState.Loading)) return
        setState { copy(pages = pages + (page to ScreenState.Loading)) }
        launch {
            val state = when (val result = reader.page(page)) {
                is AppResult.Success -> ScreenState.Content(result.value)
                is AppResult.Failure -> ScreenState.fromError(result.error)
            }
            if (state is ScreenState.Content) {
                followFont(page, arriving = state)
            } else {
                setState { copy(pages = pages + (page to state)) }
            }
        }
    }

    companion object {
        /** The page whose font draws 1:1, the basmala every surah's start shows. */
        const val BASMALA_PAGE = 1

        /** Saving watches at most this many ayahs (a long range saves them all, but shows the first ones' state). */
        private const val MAX_SAVED_WATCHED = 50

        /** The tracking plan's middle count of collections ends here: `2-5`. */
        private const val FEW_COLLECTIONS = 5
    }

    private fun parseVerse(text: String): AyahKey? =
        text.split(':').mapNotNull { it.toIntOrNull() }.takeIf { it.size == 2 }?.let { AyahKey(it[0], it[1]) }
}

/**
 * The time left on a timer in whole minutes, the minute under way counted: 61 seconds are 2 minutes, 60 are 1, and
 * only no time at all is 0.
 */
internal fun Duration.wholeMinutesLeft(): Int = ((inWholeSeconds + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE).toInt()

private const val SECONDS_PER_MINUTE = 60L
