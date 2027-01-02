package app.albayt.core.domain

import app.albayt.core.audio.OneSound
import app.albayt.core.clip.ClipMaker
import app.albayt.core.clip.ClipOut
import app.albayt.core.clip.ClipPiece
import app.albayt.core.clip.ClipSounds
import app.albayt.core.clip.ClipVoice
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.ClipFrames
import app.albayt.core.model.ClipRun
import app.albayt.core.model.ClipScore
import app.albayt.core.model.MadeClip
import app.albayt.core.model.MushafPage
import app.albayt.core.model.QuranWord
import app.albayt.core.model.SaidWord
import app.albayt.core.model.Sound
import app.albayt.core.quran.QuranReader
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What a clip holds, and whose turn it is to be heard (docs/specs/screens/clip.md). */
@OptIn(ExperimentalCoroutinesApi::class)
class ClipsTest {
    private val sounds = Sounds()
    private val maker = Maker()
    private val out = Out()
    private val voice = Voice()
    private val sound = OneSound()
    private val engine = PlacedEngine()
    private val run = ClipRun(2, 1, 2)

    private fun clips(dispatchers: app.albayt.core.common.DispatcherProvider) =
        DeviceClips(Mushaf, sounds, maker, out, voice, sound, engine, dispatchers)

    private suspend fun content(clips: Clips, run: ClipRun) =
        assertIs<AppResult.Success<ClipContent>>(clips.content(run)).value

    @Test
    fun it_holds_its_ayahs_their_pages_and_when_each_word_is_said() = runAppTest { dispatchers ->
        val content = content(clips(dispatchers), ClipRun(2, 1, 3))
        assertEquals(listOf(key(2, 1), key(2, 2), key(2, 3)), content.ayahs.map { it.key })
        assertEquals(listOf(21, 22), content.pages.map { it.number }, "each page once")
        assertEquals(content.ayahs.map { it.key }.toSet(), content.places.keys)
        assertEquals(30_000, content.lengthMs)
        assertEquals(content.lengthMs, content.score.lengthMs)
        assertEquals(3_000, content.bytes)
    }

    @Test
    fun a_run_longer_than_a_clip_says_its_length_and_shows_its_first_ayah_alone() = runAppTest { dispatchers ->
        sounds.ayahMs = 70_000
        val content = content(clips(dispatchers), ClipRun(2, 1, 3))
        assertEquals(210_000, content.lengthMs)
        assertEquals(listOf(key(2, 1)), content.ayahs.map { it.key })
        assertEquals(70_000, content.score.lengthMs)
    }

    @Test
    fun a_run_past_its_surah_s_end_is_not_found() = runAppTest { dispatchers ->
        val failed = assertIs<AppResult.Failure>(clips(dispatchers).content(ClipRun(2, 2, 4)))
        assertIs<AppError.NotFound>(failed.error)
    }

    @Test
    fun a_clip_that_plays_stops_what_played_and_another_sound_stops_it() = runAppTest { dispatchers ->
        val clips = clips(dispatchers)
        sounds.fetched += run
        engine.playing = true
        var recitation = true
        sound.seat(Sound.Recitation) { recitation = false }
        sound.take(Sound.Recitation)

        assertIs<AppResult.Success<Unit>>(clips.play(run, fromMs = 400))
        assertEquals(400, voice.from)
        assertEquals(Sound.Clip, sound.playing.value)
        assertTrue(!recitation && !engine.playing, "the recitation gave way, and its engine is stopped")

        sound.take(Sound.Radio)
        assertEquals(false, voice.playing.value, "and the clip gives way to the radio")
    }

    @Test
    fun what_is_not_on_the_phone_is_neither_played_nor_made_and_stops_nothing() = runAppTest { dispatchers ->
        val clips = clips(dispatchers)
        sound.take(Sound.Radio)
        assertIs<AppError.NotFound>(assertIs<AppResult.Failure>(clips.play(run, 0)).error)
        assertEquals(Sound.Radio, sound.playing.value)
        assertIs<AppResult.Failure>(clips.make(run, Frames, flowOf(true)) {})
        assertNull(maker.made)
    }

    @Test
    fun a_film_that_plays_takes_its_turn_and_gives_it_up() = runAppTest { dispatchers ->
        val clips = clips(dispatchers)
        var asked = 0
        clips.beginFilm { asked++ }
        assertEquals(Sound.Clip, sound.playing.value)
        sound.take(Sound.Live)
        assertEquals(1, asked, "a live is heard instead")
        clips.beginFilm { asked++ }
        clips.endFilm()
        assertNull(sound.playing.value)
    }

    @Test
    fun the_app_keeps_no_clip_once_its_page_is_left() = runAppTest { dispatchers ->
        val clips = clips(dispatchers)
        sounds.fetched += run
        val made = assertIs<AppResult.Success<MadeClip>>(clips.make(run, Frames, flowOf(true)) {}).value
        assertEquals("albayt-2-1-2", maker.made, "its name says which ayahs it holds")
        assertEquals(1, maker.forgotten, "the clip before it went")
        clips.save(made)
        clips.leave()
        testScheduler.advanceUntilIdle()
        assertEquals(2, maker.forgotten)
        assertTrue(voice.released)
    }

    @Test
    fun one_that_was_sent_stays_for_the_app_it_was_sent_to_until_the_next_is_begun() = runAppTest { dispatchers ->
        sounds.fetched += run
        val first = clips(dispatchers)
        val made = assertIs<AppResult.Success<MadeClip>>(first.make(run, Frames, flowOf(true)) {}).value
        first.share(made)
        first.leave()
        testScheduler.advanceUntilIdle()
        assertEquals(1, maker.forgotten, "nothing was thrown away after it was sent")
        clips(dispatchers).make(run, Frames, flowOf(true)) {}
        assertEquals(2, maker.forgotten)
    }

    /** Each ayah is as long as [ayahMs], of one word. */
    private class Sounds : ClipSounds {
        var ayahMs = 10_000L
        val fetched = mutableSetOf<ClipRun>()

        override suspend fun score(run: ClipRun) = ClipScore(
            run,
            lengthMs = (run.to - run.from + 1) * ayahMs,
            words = (run.from..run.to).map { SaidWord(it, 1, (it - run.from) * ayahMs) },
        )

        override suspend fun bytes(run: ClipRun) = (run.to - run.from + 1) * 1_000L

        override suspend fun here(run: ClipRun) = ClipPiece("sound", 500, 20_000).takeIf { run in fetched }

        override suspend fun fetch(run: ClipRun, onPart: (Float) -> Unit): AppResult<ClipPiece> = error("unused")
    }

    private class Maker : ClipMaker {
        override val can = true
        var made: String? = null
        var forgotten = 0

        override suspend fun make(
            frames: ClipFrames,
            piece: ClipPiece,
            name: String,
            going: Flow<Boolean>,
            onPart: (Float) -> Unit,
        ): AppResult<MadeClip> {
            made = name
            return AppResult.Success(MadeClip("$name.mp4", 1))
        }

        override suspend fun forget() {
            forgotten++
        }
    }

    private class Out : ClipOut {
        override val saves = true
        override suspend fun save(clip: MadeClip) = AppResult.Success(Unit)
        override fun share(clip: MadeClip) = Unit
    }

    private class Voice : ClipVoice {
        override val playing = MutableStateFlow(false)
        var from: Long? = null
        var released = false

        override fun positionMs() = from ?: 0

        override fun play(piece: ClipPiece, fromMs: Long) {
            from = fromMs
            playing.value = true
        }

        override fun pause() {
            playing.value = false
        }

        override fun release() {
            released = true
        }
    }

    private object Frames : ClipFrames {
        override val width = 1
        override val height = 1
        override val lengthMs = 1_000L
        override fun look(ms: Long): Any = Unit
        override fun draw(ms: Long, into: IntArray) = Unit
    }

    /** The small Mushaf, with its ayahs: the first two of a surah are on one page and the third on the next. */
    private object Mushaf : QuranReader by SmallMushaf() {
        override suspend fun ayah(key: AyahKey) = AppResult.Success(
            Ayah(key, key.surah * 10 + 1 + key.ayah / 3, listOf(QuranWord(0, key, 1, "", "", isAyahEnd = false)), ""),
        )

        override suspend fun page(number: Int) = AppResult.Success(MushafPage(number, emptyList()))

        override suspend fun position(key: AyahKey): AppResult<AyahPosition> =
            AppResult.Success(AyahPosition(key, page = 21, juz = 1, hizb = 1, quarter = 1, sajda = false))
    }
}
