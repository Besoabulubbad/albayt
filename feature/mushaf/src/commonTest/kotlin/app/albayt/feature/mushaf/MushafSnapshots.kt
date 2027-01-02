package app.albayt.feature.mushaf

import androidx.compose.runtime.Composable
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.PageColor
import app.albayt.core.designsystem.ThemeMode
import app.albayt.core.domain.DailyKind
import app.albayt.core.domain.FontsProgress
import app.albayt.core.domain.PageMargins
import app.albayt.core.domain.PageTheme
import app.albayt.core.domain.Passage
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.HeardNow
import app.albayt.core.model.HeardPlace
import app.albayt.core.model.ListenUntil
import app.albayt.core.model.MushafLine
import app.albayt.core.model.MushafPage
import app.albayt.core.model.NotePlace
import app.albayt.core.model.PlayScope
import app.albayt.core.model.PlaybackState
import app.albayt.core.model.QuranWord
import app.albayt.core.model.ReaderPage
import app.albayt.core.model.Reciter
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.SleepTimer
import app.albayt.core.model.Surah
import app.albayt.core.model.VerseCollection
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.ui.ScreenState
import kotlin.time.Instant

/**
 * The reader (design v10 Q2): its bar, then a page opening a surah (its line, band, basmala, lines) with the
 * arrival verse lit, and the page bar; a page that failed to open; and the page with its top bar hidden. The words
 * are الفاتحة ٢, the sample used across the screenshot suites; the real reader draws the bundled text line by line.
 * Light and dark at 100, 130 and 200 %, also at 320 dp.
 *
 * Then keeping an ayah (Q3c, Q3d), over the selected ayah: the line that says it was saved, with «أضف إلى دراسة»;
 * a line with nothing to press; the sheet of collections, with a check on the one that holds the ayah, and before the
 * person has any; and «دراسة جديدة» asking for its name, with a name typed and with one that is taken. The ayah bar
 * stands over the selected ayah while no sheet is open, saying «محفوظة».
 *
 * Then «المزيد» (Q3b) over the selected ayah: its head and its one row, «ملاحظة», before a note is written, with a
 * note's first line, and for a run of ayahs; and with «ادرس», where «دراسة» is open.
 *
 * Then «إعدادات القراءة» (Q5) over the page, as it opens the first time, and its two listening rows: with the longest
 * values they can hold (a chosen ayah by its name, a timer that counts), the ends «استمع حتى» offers in the sheet's
 * place, those ends when the player holds a chosen ayah, and the timer's four choices.
 *
 * Then «لون الصفحة» setting the page apart from the app, a dark page in a light app and a light page in a dark one:
 * the page alone, the sheet over it with every control in its other state and the pages still coming, the player
 * bar over it, and a page that failed to open. What is on the paper takes the page's side, the player bar too; the
 * sheet keeps the app's.
 *
 * Then the radio on the Mushaf page: its dock under the page with the ayah on air lit, at every size; its sound on
 * its way; the ayah on air not known; the dock on a page set apart from the app; and the line of a radio that
 * failed.
 *
 * Then a live heard beside the app: its dock in the same slot, at every size; on its way; and the line of a sound that
 * stopped.
 */
internal val mushafSnapshots = listOf(
    SnapshotCase("reader_page", fullMatrix = true) { MushafScreen(reading, {}) },
    SnapshotCase("reader_error") { MushafScreen(MushafUiState(failed = true, look = ReadingLook()), {}) },
    // The top bar hidden (design answers, B.6): its room stays, and the page stands where it stood.
    SnapshotCase("reader_bar_hidden") { MushafScreen(reading.copy(barHidden = true), {}) },
    SnapshotCase("reader_saved", fullMatrix = true) { MushafScreen(selected.copy(notice = Notice.Saved), {}) },
    SnapshotCase("reader_copied") { MushafScreen(selected.copy(notice = Notice.Copied), {}) },
    SnapshotCase("reader_collections", fullMatrix = true) {
        MushafScreen(selected.copy(collecting = Collecting(collections, holding = setOf("1"))), {})
    },
    SnapshotCase("reader_collections_none") {
        MushafScreen(selected.copy(collecting = Collecting(collections = emptyList())), {})
    },
    SnapshotCase("reader_collection_name", fullMatrix = true) {
        MushafScreen(selected.copy(collecting = naming(NewName("آيات الدعاء"))), {})
    },
    SnapshotCase("reader_collection_name_taken") {
        MushafScreen(selected.copy(collecting = naming(NewName("الصبر", taken = true))), {})
    },
    // «المزيد» (Q3b): before a note is written; with a note's first line, longer than its row; and over ayahs that
    // follow each other, whose place is a run.
    SnapshotCase("reader_more", fullMatrix = true) { MushafScreen(selected.copy(moreOpen = true), {}) },
    SnapshotCase("reader_more_note", fullMatrix = true) {
        MushafScreen(selected.copy(moreOpen = true, note = SelectionNote(NotePlace(1, 2, 2), surah.name, LONG)), {})
    },
    SnapshotCase("reader_more_run") {
        MushafScreen(selected.copy(moreOpen = true, note = SelectionNote(NotePlace(1, 2, 4), surah.name)), {})
    },
    SnapshotCase("reader_more_study", fullMatrix = true) {
        MushafScreen(selected.copy(moreOpen = true, studyOpen = true), {})
    },
    // «شارك» where the phone makes clips (V1): of one ayah, and of several.
    SnapshotCase("reader_share", fullMatrix = true) { MushafScreen(selected.copy(clips = true, sharing = true), {}) },
    // «دراسة» closed for this person (Q8L): its two ways in stay, with the lock.
    SnapshotCase("reader_more_study_locked", fullMatrix = true) {
        MushafScreen(selected.copy(moreOpen = true, studyOpen = true, studyLocked = true), {})
    },
    SnapshotCase("reader_settings_study_locked", fullMatrix = true) {
        MushafScreen(settings.copy(studyOpen = true, studyLocked = true), {})
    },
    SnapshotCase("reader_settings", fullMatrix = true) { MushafScreen(settings, {}) },
    SnapshotCase("reader_settings_study", fullMatrix = true) { MushafScreen(settings.copy(studyOpen = true), {}) },
    SnapshotCase("reader_settings_listening", fullMatrix = true) {
        MushafScreen(settings.copy(listening = ListeningRows(chosenAyah, "آل عمران", SleepTimer.Sixty, 12)), {})
    },
    SnapshotCase("reader_listen_until", fullMatrix = true) {
        MushafScreen(settings.copy(choosing = ListeningRow.Until), {})
    },
    SnapshotCase("reader_listen_until_ayah") {
        val held = ListeningRows(chosenAyah, "آل عمران")
        MushafScreen(settings.copy(choosing = ListeningRow.Until, listening = held), {})
    },
    SnapshotCase("reader_reciter") {
        MushafScreen(settings.copy(choosing = ListeningRow.Reciter, listening = ListeningRows()), {})
    },
    // Asked for on the page itself: by the player bar's caption, or by «المزيد», whose last row says who is heard.
    SnapshotCase("reader_reciter_on_page", fullMatrix = true) {
        MushafScreen(selected.copy(choosing = ListeningRow.Reciter, listening = ListeningRows()), {})
    },
    SnapshotCase("reader_more_reciter", fullMatrix = true) {
        val held = ListeningRows(reciter = Reciter.MuhammadAyyub)
        MushafScreen(selected.copy(moreOpen = true, studyOpen = true, listening = held), {})
    },
    SnapshotCase("reader_sleep_timer") {
        val thirty = ListeningRows(sleepTimer = SleepTimer.Thirty)
        MushafScreen(settings.copy(choosing = ListeningRow.SleepTimer, listening = thirty), {})
    },
    SnapshotCase("reader_page_apart") { PageApart { MushafScreen(reading, {}) } },
    SnapshotCase("reader_settings_apart") {
        val page = if (AppTheme.dark) PageTheme.Light else PageTheme.Dark
        PageApart {
            MushafScreen(
                reading.copy(
                    settingsOpen = true,
                    look = ReadingLook(PageMargins.Normal, page, hideBars = false, keepScreenOn = false),
                    listening = ListeningRows(ListenUntil.HizbEnd, sleepTimer = SleepTimer.Thirty),
                    fontsProgress = FontsProgress(120, running = true),
                ),
                {},
            )
        }
    },
    SnapshotCase("reader_playing_apart") {
        val ayah = AyahKey(1, 2)
        val playing = PlaybackState(PlayScope.FromHere(ayah), ayah, playing = true)
        PageApart { MushafScreen(reading.copy(highlight = null, playback = playing, playingSurah = surah.name), {}) }
    },
    SnapshotCase("reader_saved_apart") { PageApart { MushafScreen(selected.copy(notice = Notice.Saved), {}) } },
    // The radio on the Mushaf page: its dock in the player bar's slot and the ayah on air lit, not the verse the
    // page was opened at; the dock while the sound is on its way and while the ayah on air is not known, with
    // nothing lit; on a page set apart from the app, where the dock takes the page's side; and the line that says
    // the radio could not go on. The dot and the ring are held still, so a picture is the same every time.
    SnapshotCase("reader_on_air", fullMatrix = true) { MushafScreen(onAir, {}, reducedMotion = true) },
    SnapshotCase("reader_on_air_loading") {
        MushafScreen(onAir.copy(radio = RadioOnPage(heard = false), onAirAyah = null), {}, reducedMotion = true)
    },
    SnapshotCase("reader_on_air_unknown") { MushafScreen(onAir.copy(onAirAyah = null), {}, reducedMotion = true) },
    SnapshotCase("reader_on_air_apart") { PageApart { MushafScreen(onAir, {}, reducedMotion = true) } },
    SnapshotCase("reader_radio_failed") { MushafScreen(reading.copy(notice = Notice.RadioFailed), {}) },
    // A live heard beside the app: the page is the person's own, with nothing of the live on it but the dock.
    SnapshotCase("reader_live", fullMatrix = true) {
        val now = HeardNow.Reciting(HeardPlace("البقرة", 152))
        MushafScreen(reading.copy(live = evening(now)), {}, reducedMotion = true)
    },
    SnapshotCase("reader_live_joining") {
        MushafScreen(reading.copy(live = evening(HeardNow.Joining)), {}, reducedMotion = true)
    },
    SnapshotCase("reader_live_stopped") { MushafScreen(reading.copy(notice = Notice.LiveNotHeard), {}) },
    // The daily reading's mode (ADR 0062; the board's T2): the reading's own bar on top and its foot in the player
    // bar's slot, in the middle of a hizb at every size; on the hizb's last page, with the line that says its end;
    // and for a recitation the person added, in a hizb of fourteen pages.
    SnapshotCase("reader_daily", fullMatrix = true) {
        MushafScreen(reading.copy(daily = DailyOnPage(hizb = 3, page = 2, pages = 10, kind = DailyKind.Morning)), {})
    },
    SnapshotCase("reader_daily_last", fullMatrix = true) {
        MushafScreen(reading.copy(daily = DailyOnPage(hizb = 3, page = 10, pages = 10, kind = DailyKind.Evening)), {})
    },
    SnapshotCase("reader_daily_own") {
        val own = DailyOnPage(hizb = 60, page = 13, pages = 14, kind = DailyKind.Own, minute = 22 * 60)
        MushafScreen(reading.copy(daily = own), {})
    },
    SnapshotCase("reader_daily_unnamed") {
        MushafScreen(reading.copy(daily = DailyOnPage(hizb = 3, page = 9, pages = 10)), {})
    },
    SnapshotCase("reader_error_apart") {
        PageApart { MushafScreen(MushafUiState(failed = true, look = ReadingLook()), {}) }
    },
)

/**
 * The Mushaf page on the other side than the app's, as the app's root draws it once «لون الصفحة» says so: a dark page
 * in a light app, and a light one in a dark app. Everything else of the theme stays.
 */
@Composable
private fun PageApart(content: @Composable () -> Unit) {
    val dark = AppTheme.dark
    AppTheme(
        mode = if (dark) ThemeMode.Dark else ThemeMode.Light,
        pageColor = if (dark) PageColor.Light else PageColor.Dark,
        content = content,
    )
}

private val words = listOf("ٱلْحَمْدُ", "لِلَّهِ", "رَبِّ", "ٱلْعَٰلَمِينَ", "۝٢")

private fun line(number: Int, key: AyahKey, centered: Boolean = false) = MushafLine.Words(
    number,
    centered,
    words.mapIndexed { i, text -> QuranWord(i, key, i + 1, "", text, isAyahEnd = i == words.lastIndex) },
)

private val surah = Surah(1, "الفاتحة", 7, RevelationPlace.Meccan, 5, 1)

private val page = ReaderPage(
    page = MushafPage(
        1,
        listOf(MushafLine.SurahTitle(1, 1), MushafLine.Basmala(2)) +
            (3..7).map { line(it, if (it == 4) AyahKey(1, 2) else AyahKey(1, 3)) } +
            line(8, AyahKey(1, 3), centered = true),
    ),
    surah = surah,
    juz = 1,
    hizb = 1,
    quarter = 1,
    bands = mapOf(1 to surah),
    basmala = line(0, AyahKey(1, 1)).words.dropLast(1),
)

private val reading = MushafUiState(
    opening = 1,
    look = ReadingLook(),
    current = 1,
    fonts = inDigitalKhatt,
    pages = mapOf(1 to ScreenState.Content(page)),
    highlight = AyahKey(1, 2),
)

/**
 * The radio heard under the page, in الفاتحة: the ayah on air is the third, the one after the verse the page was
 * opened at, so the pictures show that the one on air is lit and the arrival verse is not.
 */
private val onAir = reading.copy(radio = RadioOnPage(heard = true, surah = surah.name), onAirAyah = AyahKey(1, 3))

/** A live heard beside the reader. */
private fun evening(now: HeardNow) = LiveOnPage("تلاوة المساء", now)

/** «إعدادات القراءة» as it opens the first time: every page here, nothing chosen for listening. */
private val settings = reading.copy(
    settingsOpen = true,
    fontsProgress = FontsProgress(604, running = false),
    listening = ListeningRows(),
)

/** An ayah the player may hold for «استمع حتى», though no screen offers one yet: آل عمران's last. */
private val chosenAyah = ListenUntil.Ayah(AyahKey(3, 200))

/** The second ayah selected, its words read, and saved. */
private val selected = reading.copy(
    highlight = null,
    selection = AyahSpan(AyahKey(1, 2), AyahKey(1, 2)),
    tapped = AyahKey(1, 2),
    passage = Passage(
        from = AyahKey(1, 2),
        to = AyahKey(1, 2),
        ayahs = listOf(Ayah(AyahKey(1, 2), 1, line(4, AyahKey(1, 2)).words, "")),
        names = mapOf(1 to surah.name),
    ),
    saved = true,
    note = SelectionNote(NotePlace(1, 2, 2), surah.name),
)

/** A note's first line, longer than the row it is shown in. */
private const val LONG = "هذه الآية أعود إليها كلما ضاق صدري ، وأكتب هنا ما فهمته منها وما أريد أن أتذكره"

/** The board's three collections (Q3d); the first holds the selected ayah. */
private val collections = listOf("الصبر" to 4, "الشكر" to 3, "آيات الدعاء" to 12).mapIndexed { index, (name, verses) ->
    VerseCollection("${index + 1}", name, isDefault = false, verses, Instant.fromEpochMilliseconds(0))
}

private fun naming(name: NewName) = Collecting(collections.take(2), holding = setOf("1"), name = name, naming = true)
