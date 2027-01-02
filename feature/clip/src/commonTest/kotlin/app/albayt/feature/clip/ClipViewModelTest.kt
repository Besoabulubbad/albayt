package app.albayt.feature.clip

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.clip.ClipChoice
import app.albayt.core.domain.MobileData
import app.albayt.core.domain.VerseFonts
import app.albayt.core.model.ClipDesign
import app.albayt.core.model.ClipFollow
import app.albayt.core.model.ClipRun
import app.albayt.core.model.ClipShape
import app.albayt.core.model.MadeClip
import app.albayt.core.model.PageFont
import app.albayt.core.testing.FakeNetworkInfo
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.expectingFailure
import app.albayt.core.testing.runAppTest
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.dataOrNull
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The page of a clip, from its setting to its film (design v10 V2 to V6; docs/specs/screens/clip.md). */
@OptIn(ExperimentalCoroutinesApi::class)
class ClipViewModelTest {
    private val clips = FakeClips()
    private val network = FakeNetworkInfo()
    private val fonts = mutableMapOf<Int, MutableStateFlow<PageFont>>()
    private val run = ClipRun(1, 6, 6)
    private val film = MadeClip("albayt-1-6-6.mp4", 1_800_000)

    private fun TestScope.model(chosen: MobileData = MobileData.NotAsked) = ClipViewModel(
        run,
        clips,
        VerseFonts { page -> fonts.getOrPut(page) { MutableStateFlow(PageFont.Fallback) } },
        ChosenNetworks(chosen),
        network,
        TestDispatcherProvider(),
    ).also { runCurrent() }

    private fun TestScope.press(model: ClipViewModel, intent: ClipIntent) {
        model.onIntent(intent)
        runCurrent()
    }

    private val ClipViewModel.now get() = state.value

    @Test
    fun it_opens_with_the_ayahs_it_was_asked_for_and_the_app_s_own_choices() = runAppTest {
        val model = model()
        assertEquals(run, model.now.settled?.run)
        assertEquals(5_500, model.now.lengthMs, "three seconds and a half, and the two at its end")
        val choice = model.now.choice
        assertEquals(ClipDesign.Night to ClipShape.Tall, choice.design to choice.shape)
        assertEquals(ClipFollow.Words to true, choice.follow to choice.named)
        assertEquals(mapOf(1 to PageFont.Fallback), model.now.fonts)
    }

    @Test
    fun what_cannot_be_read_says_so_and_is_read_again() = runAppTest {
        clips.contentFails = AppError.NotFound("quran.db")
        val model = model()
        assertIs<ScreenState.Error>(model.now.content)
        clips.contentFails = null
        press(model, ClipIntent.Retry)
        assertNotNull(model.now.settled)
    }

    @Test
    fun a_choice_is_kept_and_closes_its_sheet() = runAppTest {
        val model = model()
        press(model, ClipIntent.Open(ClipSheet.Shape))
        press(model, ClipIntent.Shape(ClipShape.Wide))
        assertNull(model.now.sheet)
        press(model, ClipIntent.Design(ClipDesign.Lamp))
        press(model, ClipIntent.Follow(ClipFollow.Ayahs))
        press(model, ClipIntent.Named(false))
        assertEquals(ClipChoice(ClipDesign.Lamp, ClipShape.Wide, ClipFollow.Ayahs, named = false), model.now.choice)
        assertEquals(3_500, model.now.lengthMs, "without the house's name it ends with its last ayah")
    }

    @Test
    fun the_run_stays_inside_its_surah_and_a_long_one_is_not_made() = runAppTest {
        val model = model()
        press(model, ClipIntent.Open(ClipSheet.Ayahs))
        press(model, ClipIntent.Run(5, 6))
        assertEquals(ClipRun(1, 5, 6), model.now.settled?.run)
        assertEquals(ClipSheet.Ayahs, model.now.sheet, "there is another step to take")
        press(model, ClipIntent.Run(5, 8))
        press(model, ClipIntent.Run(0, 6))
        press(model, ClipIntent.Run(7, 6))
        assertEquals(ClipRun(1, 5, 6), model.now.run)

        clips.joined = { ClipSamples.content(5, it.to, lengthMs = 179_000) }
        press(model, ClipIntent.Run(5, 7))
        assertTrue(model.now.tooLong, "with the two seconds after it")
        clips.onPhone += ClipRun(1, 5, 7)
        press(model, ClipIntent.Make { NoFrames })
        press(model, ClipIntent.PressPicture)
        assertNull(model.now.making)
        assertEquals(emptyList(), clips.played)
        press(model, ClipIntent.Named(false))
        assertEquals(false, model.now.tooLong)
    }

    @Test
    fun it_plays_stops_where_it_is_and_goes_on_from_there() = runAppTest {
        clips.onPhone += run
        val model = model()
        press(model, ClipIntent.PressPicture)
        assertEquals(Playback.Playing, model.now.playback)
        clips.at = 1_200
        press(model, ClipIntent.PressPicture)
        assertEquals(Playback.Still(1_200), model.now.playback)
        press(model, ClipIntent.PressPicture)
        assertEquals(listOf(0L, 1_200L), clips.played)
    }

    @Test
    fun at_its_end_the_house_s_name_stands_two_seconds_and_then_the_first_picture() = runAppTest {
        clips.onPhone += run
        val model = model()
        press(model, ClipIntent.PressPicture)
        clips.at = 3_480
        clips.playing.value = false
        runCurrent()
        assertEquals(Playback.Closing, model.now.playback)
        advanceTimeBy(1_999)
        assertEquals(Playback.Closing, model.now.playback)
        advanceTimeBy(2)
        assertEquals(Playback.Still(), model.now.playback)

        press(model, ClipIntent.Named(false))
        press(model, ClipIntent.PressPicture)
        clips.at = 3_500
        clips.playing.value = false
        runCurrent()
        assertEquals(Playback.Still(), model.now.playback, "with no name there is nothing after it")
    }

    @Test
    fun away_from_the_front_nothing_of_it_is_heard() = runAppTest {
        clips.onPhone += run
        val model = model()
        press(model, ClipIntent.PressPicture)
        press(model, ClipIntent.Front(here = false))
        assertEquals(false, clips.playing.value)
        assertIs<Playback.Still>(model.now.playback)
    }

    @Test
    fun the_recitation_is_asked_for_first_and_then_the_press_is_done() = runAppTest {
        val model = model()
        press(model, ClipIntent.Make { NoFrames })
        assertEquals(ClipSheet.Fetch(1_800_000), model.now.sheet)
        assertEquals(emptyList(), clips.fetches, "nothing is fetched before the person says so")

        press(model, ClipIntent.Fetch)
        clips.part(0.423f)
        assertEquals(42, assertIs<ClipSheet.Fetch>(model.now.sheet).percent)
        press(model, ClipIntent.Fetch)
        assertEquals(1, clips.fetches.size, "a second press asks for nothing more")
        clips.fetched.complete(AppResult.Success(Unit))
        runCurrent()
        assertNull(model.now.sheet)
        assertEquals(Making(), model.now.making, "the clip is made, as was pressed")
    }

    @Test
    fun a_sheet_that_is_closed_forgets_the_press() = runAppTest {
        val model = model()
        press(model, ClipIntent.PressPicture)
        press(model, ClipIntent.Fetch)
        press(model, ClipIntent.CloseSheet)
        clips.fetched.complete(AppResult.Success(Unit))
        runCurrent()
        assertNull(model.now.sheet)
        assertEquals(emptyList(), clips.played)
    }

    @Test
    fun with_no_connection_it_says_so_and_is_tried_again() = runAppTest {
        val model = model()
        press(model, ClipIntent.PressPicture)
        press(model, ClipIntent.Fetch)
        clips.fetched.complete(AppResult.Failure(AppError.Offline))
        runCurrent()
        val sheet = assertIs<ClipSheet.Fetch>(model.now.sheet)
        assertEquals(Problem.of(Cause.Offline), sheet.problem)
        assertNull(sheet.percent)

        clips.fetched = CompletableDeferred(AppResult.Success(Unit))
        press(model, ClipIntent.Fetch)
        assertEquals(Playback.Playing, model.now.playback)
    }

    @Test
    fun on_mobile_data_a_person_who_keeps_to_wifi_is_asked_for_this_part_alone() = runAppTest {
        network.metered = true
        val model = model(MobileData.WifiOnly)
        press(model, ClipIntent.PressPicture)
        press(model, ClipIntent.Fetch)
        assertEquals(ClipSheet.Network(1_800_000), model.now.sheet)
        assertEquals(emptyList(), clips.fetches)
        press(model, ClipIntent.FetchAnyway)
        assertEquals(listOf(run), clips.fetches)
    }

    @Test
    fun whoever_allowed_mobile_data_or_was_never_asked_is_not_asked_here() = runAppTest {
        network.metered = true
        listOf(MobileData.Allowed, MobileData.NotAsked).forEach { chosen ->
            val model = model(chosen)
            press(model, ClipIntent.PressPicture)
            press(model, ClipIntent.Fetch)
            assertIs<ClipSheet.Fetch>(model.now.sheet)
        }
        assertEquals(2, clips.fetches.size)
    }

    @Test
    fun it_is_made_with_how_much_is_done_waits_when_the_app_is_left_and_goes_on() = runAppTest {
        clips.onPhone += run
        val model = model()
        press(model, ClipIntent.PressPicture)
        press(model, ClipIntent.Make { NoFrames })
        assertEquals(false, clips.playing.value, "what was heard stops")
        clips.part(0.5f)
        assertEquals(Making(percent = 50), model.now.making)
        press(model, ClipIntent.Front(here = false))
        assertEquals(Making(percent = 50, waits = true), model.now.making)
        press(model, ClipIntent.Front(here = true))
        clips.made.complete(AppResult.Success(film))
        runCurrent()
        assertNull(model.now.making)
        assertEquals(Film(film), model.now.film)
    }

    @Test
    fun stopped_it_leaves_nothing_and_every_choice_is_as_it_was() = runAppTest {
        clips.onPhone += run
        val model = model()
        press(model, ClipIntent.Design(ClipDesign.Door))
        press(model, ClipIntent.Make { NoFrames })
        press(model, ClipIntent.Back)
        assertEquals(0, clips.making, "the making was cancelled")
        assertNull(model.now.making)
        assertEquals(ClipDesign.Door, model.now.choice.design)
    }

    @Test
    fun what_could_not_be_made_says_why_and_is_tried_again() = runAppTest {
        clips.onPhone += run
        val model = model()
        press(model, ClipIntent.Make { NoFrames })
        clips.made.complete(AppResult.Failure(AppError.NoRoom))
        runCurrent()
        assertEquals(Problem.of(Cause.Storage), model.now.making?.problem)
        clips.made = CompletableDeferred(AppResult.Success(film))
        press(model, ClipIntent.Make { NoFrames })
        assertEquals(film, model.now.film?.clip)
    }

    @Test
    fun pictures_that_cannot_be_set_are_a_clip_that_cannot_be_made() = runAppTest {
        clips.onPhone += run
        val model = model()
        expectingFailure { failures ->
            press(model, ClipIntent.Make { error("no letters") })
            assertEquals(listOf<String?>("no letters"), failures.seen.map { it.message })
        }
        assertEquals(Problem.of(Cause.Unexpected), model.now.making?.problem)
        assertEquals(0, clips.making)
    }

    private suspend fun TestScope.ready(): ClipViewModel {
        clips.onPhone += run
        clips.made.complete(AppResult.Success(film))
        return model().also { press(it, ClipIntent.Make { NoFrames }) }
    }

    @Test
    fun the_film_plays_and_gives_way_to_another_sound() = runAppTest {
        val model = ready()
        press(model, ClipIntent.PressPicture)
        assertEquals(true, model.now.film?.playing)
        assertNotNull(clips.givesWay).invoke()
        runCurrent()
        assertEquals(false, model.now.film?.playing)
        press(model, ClipIntent.PressPicture)
        press(model, ClipIntent.FilmEnded)
        assertEquals(false, model.now.film?.playing)
        press(model, ClipIntent.PressPicture)
        press(model, ClipIntent.Front(here = false))
        assertEquals(false, model.now.film?.playing)
    }

    @Test
    fun it_is_sent_and_saved_at_a_press_and_only_then() = runAppTest {
        val model = ready()
        assertEquals(emptyList(), clips.sent)
        press(model, ClipIntent.Share)
        assertEquals(listOf(film), clips.sent)
        press(model, ClipIntent.Save)
        assertEquals(Saved.Done, model.now.film?.said)
        assertEquals(false, model.now.film?.saving)
    }

    @Test
    fun a_clip_that_was_not_saved_says_why() = runAppTest {
        val model = ready()
        clips.saving = AppResult.Failure(AppError.NoRoom)
        press(model, ClipIntent.Save)
        assertEquals(Saved.Failed(Problem.of(Cause.Storage)), model.now.film?.said)
        clips.saving = AppResult.Success(Unit)
        press(model, ClipIntent.Save)
        assertEquals(Saved.Done, model.now.film?.said)
    }

    @Test
    fun back_goes_to_the_setting_first_and_then_out() = runAppTest {
        val model = ready()
        press(model, ClipIntent.PressPicture)
        press(model, ClipIntent.Back)
        assertNull(model.now.film)
        assertNull(clips.givesWay, "a film that is left is not heard")
        assertNotNull(model.now.content.dataOrNull)
        press(model, ClipIntent.Back)
        assertEquals(ClipEffect.Back, model.effects.first())
    }
}
