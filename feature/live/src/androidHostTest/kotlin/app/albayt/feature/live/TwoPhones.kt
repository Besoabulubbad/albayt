package app.albayt.feature.live

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.albayt.core.common.AppResult
import app.albayt.core.common.DefaultDispatcherProvider
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.designsystem.ThemeMode
import app.albayt.core.designsystem.preview.AppPreview
import app.albayt.core.designsystem.preview.PreviewVariant
import app.albayt.core.domain.LiveVerse
import app.albayt.core.domain.LiveVerses
import app.albayt.core.domain.PlaceInMushaf
import app.albayt.core.domain.PortionInMushaf
import app.albayt.core.domain.ReadMushaf
import app.albayt.core.domain.SoundState
import app.albayt.core.live.MessageId
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.Portion
import app.albayt.core.localization.AppLanguage
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PageFont
import app.albayt.core.model.ReaderPage
import app.albayt.core.quran.font.AndroidPageFontCache
import app.albayt.core.quran.font.PageFontStore
import app.albayt.core.quran.quranModule
import app.albayt.core.testing.ScreenshotSuite
import app.albayt.core.testing.film.Caption
import app.albayt.core.testing.film.FingerNow
import app.albayt.core.testing.film.Frames
import app.albayt.core.testing.film.OnStage
import app.albayt.core.testing.film.PhoneOnStage
import app.albayt.core.testing.film.Stage
import app.albayt.core.testing.film.wordsAt
import app.albayt.core.ui.ScreenState
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.sin
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Draws the repository's moving picture of a live (`docs/face/live.webp`): two phones side by side, the reciter's and
 * a listener's, taken through one live. Both screens are the app's own pages, laid out and moved by the app's own
 * code, and the Mushaf's page and the ayahs are the app's own data in the printed page's letters: nothing of them is
 * drawn or typed here. What is made up is the live: its title, its two people and how loud they are.
 *
 * It runs only for `tooling/face/film.sh`, which names the folder its frames go to in FILMS, this picture among those
 * in FILM, and the page fonts, which are never in the repository, in QPC_WOFF_DIR. Every other run of the tests leaves
 * it out.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [ScreenshotSuite.SDK], qualifiers = Stage.WINDOW)
class TwoPhones(private val theme: ThemeMode) {

    @get:Rule
    val compose = createComposeRule()

    private val book by lazy { Book.read() }

    private var recites by mutableStateOf(ReciteUiState())
    private var listens by mutableStateOf(LiveUiState())
    private var finger by mutableStateOf<Finger?>(null)
    private var now by mutableIntStateOf(0)
    private var own by mutableFloatStateOf(0f)
    private val heard = mutableStateOf(VoicesHeard())

    @Test
    fun frames() {
        val folder = System.getenv("FILMS")?.takeIf { it.isNotBlank() }?.let(::File)
        val asked = System.getenv("FILM").let { it.isNullOrBlank() || "live" in it.split(' ') }
        assumeTrue("FILMS names no folder, or FILM another picture", folder != null && asked)
        val frames = Frames(File(folder, "live/${theme.name.lowercase()}/stage"), LENGTH, STILL)
        compose.mainClock.autoAdvance = false
        begin()
        compose.setContent { Picture() }
        repeat(WARM_UP) { compose.mainClock.advanceTimeBy(FRAME) }
        val script = script().sortedBy { it.at }.toMutableList()
        var moves = 0
        while (now < LENGTH) {
            while (script.isNotEmpty() && script.first().at <= now) {
                script.removeAt(0).does()
                moves = now + MOVES
            }
            speak()
            Snapshot.sendApplyNotifications()
            compose.mainClock.advanceTimeBy(FRAME)
            // Where nothing but a voice moves, every second frame is enough; the one before it stands as long.
            val calm = now > moves
            val view = (compose.onRoot().fetchSemanticsNode().root as RootForTest as ViewRootForTest).view
            frames.take(view, now, what = if (calm) now / (2 * Frames.FRAME) to CAPTIONS.wordsAt(now) else now)
            now += Frames.FRAME
        }
        frames.close()
    }

    // ---- The live, step by step

    private class Act(val at: Int, val does: () -> Unit)

    private fun begin() {
        recites = ReciteUiState(
            title = TITLE,
            portion = PortionInMushaf(Portion.Surah(book.surah), book.place(200), book.place(206)),
            page = RecitePage.OnAir(reciting(203)),
            mushaf = LiveMushaf(book.page, book.pages, book.fonts),
        )
        listens = LiveUiState(
            title = TITLE,
            page = LivePage.OnAir(onAir(203)),
            signedIn = true,
            sound = SoundState.On(),
            fonts = book.fonts,
            standing = Standing.Listens(HandIs.Down),
            asks = true,
        )
    }

    private fun script(): List<Act> = buildList {
        // The reciter goes on, and the ayah goes on for whoever listens.
        at(2400) { recitesAt(204) }
        at(2700) { listensAt(204) }
        // A hand is raised.
        press(5600) { button("اطلب الانضمام") }
        at(6000) { listens = listens.copy(standing = Standing.Listens(HandIs.Up), said = LiveSaid.HandSent(false)) }
        at(6300) { asked() }
        at(8000) { recitesAt(205) }
        at(8300) { listensAt(205) }
        // The break, in which it is answered.
        press(10_200) { button("أوقف للاستراحة") }
        at(10_500) { reciterPauses() }
        at(10_800) { listenerSeesTheBreak() }
        press(11_900) { part("الغرفة") }
        at(12_150) { recites = recites.copy(place = BreakPlace.Room) }
        press(13_300) { part("اقبل الطلب") }
        at(13_600) { accepted() }
        // Everyone hears them, and writes.
        press(15_200) { compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)) }
        at(15_450) { chatOpens() }
        at(16_600) { isWritten(1) }
        at(17_000) { listens = listens.copy(said = null) }
        at(18_300) { isWritten(2) }
        // The recitation goes on, and only the reciter is heard.
        press(20_600) { button("أكمل التلاوة") }
        at(20_900) { reciterGoesOn() }
        at(21_200) { listenerIsSilent() }
    }

    private fun MutableList<Act>.at(moment: Int, does: () -> Unit) {
        add(Act(moment, does))
    }

    /** A finger comes down on [what], and the app answers it as it answers any press. */
    private fun MutableList<Act>.press(moment: Int, what: () -> SemanticsNodeInteraction) {
        lateinit var pressed: SemanticsNodeInteraction
        at(moment - Finger.COMES) {
            pressed = what()
            finger = Finger(pressed.fetchSemanticsNode().boundsInRoot.center, moment)
        }
        at(moment) { pressed.performTouchInput { down(center) } }
        at(moment + Finger.HOLDS) { runCatching { pressed.performTouchInput { up() } } }
        at(moment + Finger.HOLDS + Finger.GOES) { finger = null }
    }

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private fun button(words: String) =
        compose.onNode((hasText(words) or hasContentDescription(words)) and button)
    private fun part(words: String) =
        compose.onNode(hasText(words, substring = true) or hasContentDescription(words, substring = true))

    private fun recitesAt(ayah: Int) = onReciters { it.copy(place = book.place(ayah)) }

    private fun listensAt(ayah: Int) = onListeners {
        it.copy(place = book.wheel(ayah))
    }

    private fun asked() = onReciters { it.copy(requests = listOf(JoinRequest(asks.id, asks.name, asks.picture, 0))) }

    private fun reciterPauses() = onReciters {
        it.copy(
            phase = Phase.Break,
            heard = Heard.InBreak,
            shown = it.place,
            stage = listOf(reciter.copy(micOpen = false)),
        )
    }

    private fun listenerSeesTheBreak() {
        onListeners {
            it.copy(
                phase = Phase.Break,
                stage = listOf(reciter.copy(micOpen = false)),
                place = book.wheel(205, FixedWhy.LastRecited),
            )
        }
        listens = listens.copy(said = null)
    }

    private fun accepted() {
        onReciters { it.copy(requests = emptyList(), stage = listOf(reciter.copy(micOpen = false), asks)) }
        onListeners { it.copy(stage = listOf(reciter.copy(micOpen = false), asks.copy(isMe = true))) }
        listens = listens.copy(
            sound = SoundState.On(maySpeak = true, microphoneOpen = true),
            standing = Standing.Seated(OwnMicrophoneIs.Open),
            said = LiveSaid.AcceptedOpen,
        )
    }

    private fun chatOpens() {
        val open = ChatIs(isOpen = true, writing = Writing.Open)
        recites = recites.copy(chat = open)
        onListeners { it.copy(chatOpen = true) }
        listens = listens.copy(chat = open)
    }

    private fun isWritten(count: Int) {
        recites = recites.copy(chat = recites.chat.copy(lines = CHAT.take(count)))
        listens = listens.copy(chat = listens.chat.copy(lines = CHAT.take(count)))
    }

    private fun reciterGoesOn() {
        recites = recites.copy(place = BreakPlace.Page, chat = ChatIs())
        onReciters {
            it.copy(
                phase = Phase.Reciting,
                heard = Heard.Yes,
                shown = null,
                stage = listOf(reciter, asks.copy(micOpen = false)),
            )
        }
    }

    private fun listenerIsSilent() {
        onListeners {
            it.copy(
                phase = Phase.Reciting,
                stage = listOf(reciter, asks.copy(micOpen = false, isMe = true)),
                place = book.wheel(205),
                chatOpen = false,
            )
        }
        listens = listens.copy(
            chat = ChatIs(),
            sound = SoundState.On(),
            standing = Standing.Seated(OwnMicrophoneIs.HeldClosed),
            said = LiveSaid.ClosedForRecitation,
        )
    }

    private fun reciting(ayah: Int) = RecitedLive(
        phase = Phase.Reciting,
        listeners = LISTEN,
        onAirFor = SINCE,
        heard = Heard.Yes,
        place = book.place(ayah),
        someoneCame = true,
        stage = listOf(reciter),
    )

    private fun onAir(ayah: Int) = OnAirLive(
        phase = Phase.Reciting,
        listeners = LISTEN,
        stage = listOf(reciter),
        seats = SEATS,
        chatOpen = false,
        place = book.wheel(ayah),
    )

    private fun onReciters(change: (RecitedLive) -> RecitedLive) {
        val live = (recites.page as RecitePage.OnAir).live
        recites = recites.copy(page = RecitePage.OnAir(change(live)))
    }

    private fun onListeners(change: (OnAirLive) -> OnAirLive) {
        val page = listens.page as LivePage.OnAir
        listens = listens.copy(page = page.copy(live = change(page.live)))
    }

    /** How loud each is now: a voice made of a few waves, silent for a breath where the ayah changes. */
    private fun speak() {
        onReciters { it.copy(onAirFor = SINCE + (now / SECOND).seconds) }
        if (now % LEVELS_EVERY >= FRAME) return
        val phase = (recites.page as RecitePage.OnAir).live.phase
        val breath = BREATHS.any { now in it }
        val voice = if (phase == Phase.Reciting && !breath) wave(now, 1f) else 0f
        own = voice
        val seated = (listens.standing as? Standing.Seated)?.microphone == OwnMicrophoneIs.Open
        val theirs = if (seated && now in SPEAKS) wave(now, OTHER_VOICE) else 0f
        heard.value = when {
            voice > 0f -> VoicesHeard(mapOf(reciter.id to voice))
            theirs > 0f -> VoicesHeard(mapOf(asks.id to theirs), speaking = setOf(asks.id), first = asks.id)
            else -> VoicesHeard()
        }
    }

    private fun wave(at: Int, pitch: Float): Float {
        val t = at / SECOND.toFloat() * pitch
        val loud = 0.56f + 0.22f * sin(7.1f * t) + 0.16f * sin(12.7f * t + 1f) + 0.12f * sin(3.3f * t + 2f)
        return loud.coerceIn(0.15f, 1f)
    }

    // ---- The picture

    @Composable
    private fun Picture() = CompositionLocalProvider(LocalDensity provides Density(Stage.DENSITY)) {
        val dark = theme == ThemeMode.Dark
        Box(
            Modifier.drawWithContent {
                drawContent()
                finger?.at(now)?.draw(this)
            },
        ) {
            OnStage(dark, CAPTIONS, now) {
                PhoneOnStage("القارئ", "The reciter", dark) {
                    AppsScreen {
                        ReciteScreen(
                            recites,
                            PhoneLeaves(PhoneLeave.Allowed),
                            PhoneAsks({}, {}),
                            {},
                            level = { own },
                            voices = RoomVoices(heard.value.speaking) { heard.value.levels[it] ?: 0f },
                        )
                    }
                }
                PhoneOnStage("من يستمع", "A listener", dark) {
                    AppsScreen { LiveScreen(listens, {}, heard = heard) }
                }
            }
        }
    }

    /** One of the app's screens, between the strip of the phone's clock and the strip of its line. */
    @Composable
    private fun AppsScreen(screen: @Composable () -> Unit) = Box(
        Modifier.padding(top = Stage.TOP_BAR.dp).size(Stage.SCREEN_WIDE.dp, SCREEN_HIGH.dp),
    ) {
        CompositionLocalProvider(LocalWindowInfo provides ScreenOfAPhone) {
            AppPreview(PreviewVariant(AppLanguage.Arabic, theme, 1f, Stage.SCREEN_WIDE, SCREEN_HIGH)) { screen() }
        }
    }

    /** The app takes its verse's letter from the window's width: each screen here is a phone's own window. */
    private object ScreenOfAPhone : WindowInfo {
        override val isWindowFocused: Boolean = true
        override val containerSize: IntSize =
            IntSize((Stage.SCREEN_WIDE * Stage.DENSITY).toInt(), (SCREEN_HIGH * Stage.DENSITY).toInt())
    }

    /** Where a finger comes down, and when: it comes, holds and goes. */
    private class Finger(val place: Offset, val downAt: Int) {
        fun at(now: Int): FingerNow {
            val since = now - downAt
            val there = when {
                since < 0 -> 1f + since / COMES.toFloat()
                since < HOLDS -> 1f
                else -> 1f - (since - HOLDS) / GOES.toFloat()
            }.coerceIn(0f, 1f)
            return FingerNow(place, there, down = since in 0 until HOLDS)
        }

        companion object {
            const val COMES = 288
            const val HOLDS = 144
            const val GOES = 336
        }
    }

    /** What the two phones show of the Quran, from the app's own data, in the printed page's own letters. */
    private class Book(
        val surah: Int,
        val page: Int,
        val pages: Map<Int, ScreenState<ReaderPage>>,
        val fonts: Map<Int, PageFont>,
        private val name: String,
        private val verses: Map<Int, LiveVerse>,
        private val last: Int,
    ) {
        fun place(ayah: Int) = PlaceInMushaf(AyahKey(surah, ayah), name, page)

        fun wheel(ayah: Int, fixed: FixedWhy? = null): PlaceShown.At {
            val verse = verses.values.first { it.key == AyahKey(surah, ayah) }
            return PlaceShown.At(verse, verse, VersesOnHand(last, verses), fixed = fixed)
        }

        companion object {
            fun read(): Book = runBlocking {
                val koin = koinApplication {
                    modules(
                        quranModule,
                        module {
                            single<Context> { RuntimeEnvironment.getApplication() }
                            single<DispatcherProvider> { DefaultDispatcherProvider() }
                        },
                    )
                }.koin
                val store = koin.get<PageFontStore>()
                val cache = koin.get<AndroidPageFontCache>()
                val woffs = File(checkNotNull(System.getenv("QPC_WOFF_DIR")) { "QPC_WOFF_DIR names no page fonts" })
                val fonts = (listOf(1) + AROUND).associateWith { page ->
                    check(store.save(page, File(woffs, "p$page.woff").readBytes()) is AppResult.Success)
                    PageFont.Exact(page, checkNotNull(cache.ttf(page)).path)
                }
                val mushaf = ReadMushaf(koin.get(), StillReading())
                val pages = AROUND.associateWith { ScreenState.Content(mushaf.page(it).known()) }
                val verses = LiveVerses(koin.get(), { flowOf(PageFont.Fallback) }, DefaultDispatcherProvider())
                val first = checkNotNull(verses.placeOf(SURAH, FIRST).known())
                val read = verses.at(first..first + 8).known()
                val end = verses.last().known()
                Book(SURAH, PAGE, pages, fonts, read.first().surahName, read.associateBy { it.place }, end)
            }

            private fun <T> AppResult<T>.known(): T = (this as AppResult.Success).value

            /** الأعراف 203 to 206, on page 176: the ayahs the picture goes through. */
            private const val SURAH = 7
            private const val FIRST = 200
            private const val PAGE = 176
            private val AROUND = listOf(175, 176, 177)
        }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes(): List<Array<Any>> = listOf(arrayOf(ThemeMode.Light), arrayOf(ThemeMode.Dark))

        private const val TITLE = "تلاوة المساء"
        private val reciter = OnStage(PersonId("reciter"), "أحمد", 28, micOpen = true, isReciter = true)
        private val asks = OnStage(PersonId("asks"), "يوسف", 33, micOpen = true, isReciter = false)
        private val WRITTEN = listOf("مريم" to "أسمعكم بوضوح.", "عمر" to "جزاكم الله خيرًا.")
        private val CHAT = WRITTEN.mapIndexed { i, (name, words) ->
            val writer = Writer(PersonId("writes-$i"), name, picture = if (i == 0) 26 else null)
            ChatLine.Message(MessageId("$i"), writer, words, Moment(WRITTEN_AT + i * MINUTE))
        }
        private const val WRITTEN_AT = 73_440_000L
        private const val MINUTE = 60_000L
        private const val LISTEN = 3
        private const val SEATS = 9
        private val SINCE = 12.minutes + 40.seconds

        private val CAPTIONS = listOf(
            Caption(
                0,
                "يتلو القارئ ، والآية أمام كل من يستمع",
                "One recites, and the same ayah is before everyone who listens",
            ),
            Caption(5200, "ومن أراد الكلام رفع يده", "Whoever would speak raises a hand"),
            Caption(9800, "فيقبله القارئ في الاستراحة", "The reciter lets them in at the break"),
            Caption(14_400, "ويسمعه الجميع ، ومن شاء كتب", "Everyone hears them, and whoever wishes writes"),
            Caption(
                21_000,
                "ثم تعود التلاوة ، ولا يُسمع إلا القارئ",
                "Then the recitation goes on, and only the reciter is heard",
            ),
        )

        private const val FRAME = Frames.FRAME.toLong()
        private const val MOVES = 800

        /** The moment shown to whoever wants no movement: the same ayah on both phones. */
        private const val STILL = 4080
        private const val WARM_UP = 40
        private const val LENGTH = 25_248
        private const val SECOND = 1000
        private const val LEVELS_EVERY = 96
        private const val OTHER_VOICE = 1.23f
        private val BREATHS = listOf(2100..2700, 7700..8300, 10_000..21_600)
        private val SPEAKS = 14_300..20_300

        private const val SCREEN_HIGH = Stage.SCREEN_HIGH - Stage.TOP_BAR - Stage.FOOT_BAR
    }
}
