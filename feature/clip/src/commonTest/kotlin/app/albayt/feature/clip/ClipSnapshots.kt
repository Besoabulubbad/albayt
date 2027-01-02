package app.albayt.feature.clip

import androidx.compose.runtime.Composable
import app.albayt.core.common.AppError
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.clip.ClipChoice
import app.albayt.core.domain.ClipContent
import app.albayt.core.model.ClipDesign
import app.albayt.core.model.ClipRun
import app.albayt.core.model.ClipShape
import app.albayt.core.model.MadeClip
import app.albayt.core.model.PageFont
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen
import app.albayt.core.ui.ScreenState

/**
 * «مقطع فيديو» from its setting to its film (design v10 V2 to V6), with each sheet over it. The verse in the clip is
 * in Digital Khatt here: the pages' own fonts are never in the repository (ADR 0013).
 */
internal val clipSnapshots = listOf(
    SnapshotCase("clip", fullMatrix = true, screen = SnapshotScreen.WidePage) { Page(clip()) },
    SnapshotCase("clip_lamp_square", fullMatrix = true) {
        Page(clip().copy(choice = ClipChoice(ClipDesign.Lamp, ClipShape.Square)))
    },
    SnapshotCase("clip_page_wide") { Page(clip().copy(choice = ClipChoice(ClipDesign.Page, ClipShape.Wide))) },
    SnapshotCase("clip_joined", fullMatrix = true) {
        Page(clip(ClipSamples.content(joinedBefore = true, joinedAfter = true)))
    },
    SnapshotCase("clip_too_long", fullMatrix = true) { Page(clip(long)) },
    SnapshotCase("clip_loading") { Page(ClipUiState(ClipRun(1, 6, 6))) },
    SnapshotCase("clip_error", fullMatrix = true) {
        Page(ClipUiState(ClipRun(1, 6, 6), content = ScreenState.Error(AppError.NotFound("quran.db"))))
    },
    // The choices' sheets.
    SnapshotCase("clip_ayahs", fullMatrix = true) { Page(clip(two).copy(sheet = ClipSheet.Ayahs)) },
    SnapshotCase("clip_ayahs_too_long", fullMatrix = true) { Page(clip(long).copy(sheet = ClipSheet.Ayahs)) },
    SnapshotCase("clip_shape", fullMatrix = true) { Page(clip().copy(sheet = ClipSheet.Shape)) },
    SnapshotCase("clip_follow", fullMatrix = true) { Page(clip().copy(sheet = ClipSheet.Follow)) },
    // V6: the recitation that is brought first.
    SnapshotCase("clip_fetch", fullMatrix = true) { Page(clip().copy(sheet = ClipSheet.Fetch(SIZE))) },
    SnapshotCase("clip_fetch_many", fullMatrix = true) { Page(clip(two).copy(sheet = ClipSheet.Fetch(SIZE))) },
    SnapshotCase("clip_fetching", fullMatrix = true) { Page(clip().copy(sheet = ClipSheet.Fetch(SIZE, percent = 42))) },
    SnapshotCase("clip_fetch_offline", fullMatrix = true) {
        Page(clip().copy(sheet = ClipSheet.Fetch(SIZE, problem = Problem.of(Cause.Offline))))
    },
    SnapshotCase("clip_fetch_failed", fullMatrix = true) {
        Page(clip().copy(sheet = ClipSheet.Fetch(SIZE, problem = Problem.of(Cause.Service))))
    },
    SnapshotCase("clip_network", fullMatrix = true) { Page(clip().copy(sheet = ClipSheet.Network(SIZE))) },
    // V4.
    SnapshotCase("clip_making", fullMatrix = true, screen = SnapshotScreen.WidePage) {
        Page(clip().copy(making = Making(percent = 42)))
    },
    SnapshotCase("clip_making_waits", fullMatrix = true) { Page(clip().copy(making = Making(42, waits = true))) },
    SnapshotCase("clip_making_failed", fullMatrix = true) {
        Page(clip().copy(making = Making(problem = Problem.of(Cause.Storage))))
    },
    // V5.
    SnapshotCase("clip_ready", fullMatrix = true, screen = SnapshotScreen.WidePage) { Page(clip().copy(film = film)) },
    SnapshotCase("clip_saved", fullMatrix = true) { Page(clip().copy(film = film.copy(said = Saved.Done))) },
    SnapshotCase("clip_save_failed", fullMatrix = true) {
        Page(clip().copy(film = film.copy(said = Saved.Failed(Problem.of(Cause.Storage)))))
    },
    SnapshotCase("clip_ready_old_phone") { Page(clip().copy(film = film, saves = false)) },
)

private const val SIZE = 1_900_000L
private val two = ClipSamples.content(5, 6)
private val long = ClipSamples.content(5, 7, lengthMs = 196_000)
private val film = Film(MadeClip("albayt-1-6-6.mp4", SIZE))

internal fun clip(content: ClipContent = ClipSamples.content()) =
    ClipUiState(content.run, content = ScreenState.Content(content), fonts = mapOf(1 to PageFont.Fallback))

@Composable
private fun Page(state: ClipUiState) = ClipScreen(state, {}, { 0 }, reducedMotion = true)
