package app.albayt.feature.quran

import app.albayt.core.common.AppError
import app.albayt.core.common.Problem
import app.albayt.core.domain.FontsProgress
import app.albayt.core.domain.MobileData
import app.albayt.core.domain.MushafFonts
import app.albayt.core.model.MushafPage
import app.albayt.core.model.RecitationDownloads
import app.albayt.core.model.Reciter
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Surah
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen
import app.albayt.core.ui.ScreenState

/**
 * «التنزيلات» (design v10 Q10, Q10b) in every state the page can be in. The first case is the board's own picture,
 * and is also drawn at 320 dp, on a phone on its side and on a tablet; the others are light and dark at 100, 130
 * and 200 %.
 */
internal val downloadsSnapshots = listOf(
    SnapshotCase("downloads", fullMatrix = true, screen = SnapshotScreen.Page) { DownloadsScreen(downloading, {}) },
    // The ring stands still, so the picture is the same every time it is drawn.
    SnapshotCase("downloads_loading") { DownloadsScreen(DownloadsUiState(), {}, reducedMotion = true) },
    SnapshotCase("downloads_error") {
        val error = AppError.Unexpected()
        DownloadsScreen(nothing.copy(surahs = ScreenState.Error(error), problem = Problem.of(error)), {})
    },
    SnapshotCase("downloads_nothing") { DownloadsScreen(nothing, {}) },
    SnapshotCase("downloads_waiting") { DownloadsScreen(waiting, {}, onNotify = {}) },
    SnapshotCase("downloads_no_connection") { DownloadsScreen(noConnection, {}) },
    SnapshotCase("downloads_no_space") { DownloadsScreen(noSpace, {}) },
    SnapshotCase("downloads_damaged") {
        DownloadsScreen(downloading.copy(recitation = downloading.recitation.copy(damaged = setOf(1))), {})
    },
    SnapshotCase("downloads_done") { DownloadsScreen(done, {}) },
    SnapshotCase("downloads_reciter") { DownloadsScreen(downloading.copy(choosingReciter = true), {}) },
    SnapshotCase("downloads_another_reciter") {
        val theirs = RecitationDownloads(queue = listOf(2), reciter = Reciter.MuhammadAyyub, behind = true)
        DownloadsScreen(done.copy(recitation = theirs), {})
    },
    SnapshotCase("downloads_question") {
        DownloadsScreen(waiting.copy(question = NetworkQuestion(listOf(2), pages = false, bytes = 125_817_041)), {})
    },
    SnapshotCase("downloads_question_pages") {
        val question = NetworkQuestion(emptyList(), pages = true, bytes = MushafFonts.TOTAL_BYTES)
        DownloadsScreen(nothing.copy(pages = FontsProgress(0, running = false), question = question), {})
    },
    SnapshotCase("downloads_delete") { DownloadsScreen(downloading.copy(deleting = surahs[0]), {}) },
)

/** The five surahs of the board's picture. */
private val surahs = listOf(
    Surah(1, "الفاتحة", 7, RevelationPlace.Meccan, 5, 1),
    Surah(2, "البقرة", 286, RevelationPlace.Medinan, 87, 2),
    Surah(3, "آل عمران", 200, RevelationPlace.Medinan, 89, 50),
    Surah(4, "النساء", 176, RevelationPlace.Medinan, 92, 77),
    Surah(5, "المائدة", 120, RevelationPlace.Medinan, 112, 106),
)

private val allPages = FontsProgress(present = MushafPage.COUNT, running = false)

/**
 * The board's picture: every page here; الفاتحة here, البقرة coming, آل عمران waiting its turn, النساء not asked
 * for, and المائدة failed, where the board has one waiting for Wi-Fi (nothing waits for Wi-Fi while another comes).
 */
private val downloading = DownloadsUiState(
    surahs = ScreenState.Content(surahs),
    recitation = RecitationDownloads(
        present = mapOf(1 to 1_437_907L),
        queue = listOf(2, 3),
        running = true,
        fraction = 0.6f,
        failed = setOf(5),
    ),
    pages = allPages,
    network = MobileData.WifiOnly,
)

/** A phone that has just met the app on Wi-Fi: the pages are coming by themselves, and no recitation is here. */
private val nothing = DownloadsUiState(
    surahs = ScreenState.Content(surahs),
    pages = FontsProgress(present = 120, running = true),
)

/** Stopped until Wi-Fi: the pages and البقرة wait for it, and الفاتحة failed. Notifications are off. */
private val waiting = DownloadsUiState(
    surahs = ScreenState.Content(surahs),
    recitation = RecitationDownloads(queue = listOf(2), failed = setOf(1)),
    pages = FontsProgress(present = 120, running = false),
    network = MobileData.WifiOnly,
)

/** Any network may be used and none is there: what was asked for waits for a connection. */
private val noConnection = DownloadsUiState(
    surahs = ScreenState.Content(surahs),
    recitation = RecitationDownloads(present = mapOf(1 to 1_437_907L), queue = listOf(2, 3)),
    pages = FontsProgress(present = 120, running = false),
    network = MobileData.Allowed,
)

/** The phone is full: what was asked for waits for room. */
private val noSpace = DownloadsUiState(
    surahs = ScreenState.Content(surahs),
    recitation = RecitationDownloads(present = mapOf(1 to 1_437_907L), queue = listOf(2, 3), noSpace = true),
    pages = allPages,
    network = MobileData.Allowed,
)

/** Everything is on the phone. */
private val done = DownloadsUiState(
    surahs = ScreenState.Content(surahs),
    recitation = RecitationDownloads(
        present = mapOf(1 to 1_437_907L, 2 to 125_817_041L, 3 to 71_918_035L, 4 to 75_466_189L, 5 to 53_320_915L),
    ),
    pages = allPages,
    network = MobileData.Allowed,
)
