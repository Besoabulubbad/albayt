package app.albayt.feature.live

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.albayt.core.common.AppResult
import app.albayt.core.common.DefaultDispatcherProvider
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.designsystem.AppTheme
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
import java.util.concurrent.Executors
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import kotlin.math.sin
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Draws the repository's moving picture of a live (`docs/face/live.webp`): two phones side by side, the reciter's and
 * a listener's, taken through one live. Both screens are the app's own pages, laid out and moved by the app's own
 * code, and the Mushaf's page and the ayahs are the app's own data in the printed page's letters: nothing of them is
 * drawn or typed here. What is made up is the live: its title, its two people and how loud they are.
 *
 * It runs only for `tooling/face/film.sh`, which names the folder its frames go to in TWO_PHONES and the page fonts,
 * which are never in the repository, in QPC_WOFF_DIR. Every other run of the tests leaves it out.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [ScreenshotSuite.SDK], qualifiers = "w1500dp-h2000dp-port-mdpi")
class TwoPhones(private val theme: ThemeMode) {

    @get:Rule
    val compose = createComposeRule()

    private val book by lazy { Book.read() }

    private var recites by mutableStateOf(ReciteUiState())
    private var listens by mutableStateOf(LiveUiState())
    private var scene by mutableIntStateOf(0)
    private var finger by mutableStateOf<Finger?>(null)
    private var now by mutableIntStateOf(0)
    private var own by mutableFloatStateOf(0f)
    private val heard = mutableStateOf(VoicesHeard())

    private val writers = Executors.newFixedThreadPool(WRITERS)
    private val waiting = Semaphore(WRITERS * 2)
    private var opening: Bitmap? = null

    @Test
    fun frames() {
        val folder = System.getenv("TWO_PHONES")?.takeIf { it.isNotBlank() }?.let(::File)
        assumeTrue("TWO_PHONES names no folder", folder != null)
        val to = File(folder, theme.name.lowercase()).apply { mkdirs() }
        compose.mainClock.autoAdvance = false
        begin()
        compose.setContent { Picture() }
        repeat(WARM_UP) { compose.mainClock.advanceTimeBy(FRAME) }
        val onlyAt = System.getenv("TWO_PHONES_AT")?.split(',')?.mapNotNull { it.trim().toIntOrNull() }
        val script = script().sortedBy { it.at }.toMutableList()
        val lengths = mutableListOf<Long>()
        var moves = 0
        while (now < LENGTH) {
            while (script.isNotEmpty() && script.first().at <= now) {
                script.removeAt(0).does()
                moves = now + MOVES
            }
            speak()
            Snapshot.sendApplyNotifications()
            compose.mainClock.advanceTimeBy(FRAME)
            if (STILL in now until now + FRAME.toInt()) write(File(to, "still.png"))
            // Where nothing but a voice moves, every second frame is enough; the one before it stands as long.
            val calm = now > moves && now < LENGTH - GOES_OVER && now % (2 * FRAME) != 0L
            when {
                onlyAt != null -> if (onlyAt.any { now <= it && it < now + FRAME }) {
                    write(File(to, NAME.format(lengths.size)))
                    lengths += FRAME
                }
                calm && lengths.isNotEmpty() -> lengths[lengths.lastIndex] += FRAME
                else -> {
                    write(File(to, NAME.format(lengths.size)))
                    lengths += FRAME
                }
            }
            now += FRAME.toInt()
        }
        val list = lengths.mapIndexed { i, length -> "-d $length ${NAME.format(i)}" }
        File(to, "frames.txt").writeText(list.joinToString("\n", postfix = "\n"))
        writers.shutdown()
        check(writers.awaitTermination(2, TimeUnit.MINUTES)) { "the frames were not all written" }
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
        at(5200) { scene = 1 }
        press(5600) { button("اطلب الانضمام") }
        at(6000) { listens = listens.copy(standing = Standing.Listens(HandIs.Up), said = LiveSaid.HandSent(false)) }
        at(6300) { asked() }
        at(8000) { recitesAt(205) }
        at(8300) { listensAt(205) }
        // The break, in which it is answered.
        at(9800) { scene = 2 }
        press(10_200) { button("أوقف للاستراحة") }
        at(10_500) { reciterPauses() }
        at(10_800) { listenerSeesTheBreak() }
        press(11_900) { part("الغرفة") }
        at(12_150) { recites = recites.copy(place = BreakPlace.Room) }
        press(13_300) { part("اقبل الطلب") }
        at(13_600) { accepted() }
        // Everyone hears them, and writes.
        at(14_400) { scene = 3 }
        press(15_200) { compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)) }
        at(15_450) { chatOpens() }
        at(16_600) { isWritten(1) }
        at(17_000) { listens = listens.copy(said = null) }
        at(18_300) { isWritten(2) }
        // The recitation goes on, and only the reciter is heard.
        press(20_600) { button("أكمل التلاوة") }
        at(20_900) { reciterGoesOn() }
        at(21_000) { scene = 4 }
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
    private fun Picture() {
        CompositionLocalProvider(LocalDensity provides Density(PIXELS_WIDE / WIDE)) {
            AppTheme(mode = theme, language = AppLanguage.Arabic) {
                Column(
                    Modifier.width(WIDE.dp).height(HIGH.dp).drawWithContent {
                        drawContent()
                        finger?.draw(this, now, theme == ThemeMode.Dark)
                    }.padding(horizontal = EDGE.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Phone("القارئ", "The reciter") {
                            ReciteScreen(
                                recites,
                                PhoneLeaves(PhoneLeave.Allowed),
                                PhoneAsks({}, {}),
                                {},
                                level = { own },
                                voices = RoomVoices(heard.value.speaking) { heard.value.levels[it] ?: 0f },
                            )
                        }
                        Phone("من يستمع", "A listener") { LiveScreen(listens, {}, heard = heard) }
                    }
                    Crossfade(scene, Modifier.padding(top = 26.dp), tween(CAPTION_FADES)) { Caption(CAPTIONS[it]) }
                }
            }
        }
    }

    @Composable
    private fun Caption(words: Pair<String, String>) = Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        BasicText(
            words.first,
            style = AppTheme.text.title.copy(color = AppTheme.colors.text, textAlign = TextAlign.Center),
        )
        BasicText(
            words.second,
            style = AppTheme.text.body.copy(color = AppTheme.colors.textMuted, textAlign = TextAlign.Center),
        )
    }

    /** A phone's thin edge around one of the app's screens, with who holds it under it. */
    @Composable
    private fun Phone(who: String, inEnglish: String, screen: @Composable () -> Unit) = Column(
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val edge = if (theme == ThemeMode.Dark) AppTheme.colors.surface2 else AppTheme.colors.text
        Column(
            Modifier.clip(RoundedCornerShape(46.dp)).background(edge).padding(BEZEL.dp)
                .clip(RoundedCornerShape((46 - BEZEL).dp)).background(AppTheme.colors.bg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.width(SCREEN_WIDE.dp).height(30.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(edge))
            }
            Box(Modifier.size(SCREEN_WIDE.dp, SCREEN_HIGH.dp)) {
                CompositionLocalProvider(LocalWindowInfo provides ScreenOfAPhone) {
                    AppPreview(PreviewVariant(AppLanguage.Arabic, theme, 1f, SCREEN_WIDE, SCREEN_HIGH)) { screen() }
                }
            }
            Box(Modifier.width(SCREEN_WIDE.dp).height(20.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(112.dp, 4.dp).clip(CircleShape).background(AppTheme.colors.line))
            }
        }
        BasicText(
            who,
            Modifier.padding(top = 14.dp),
            style = AppTheme.text.label.copy(color = AppTheme.colors.text),
        )
        BasicText(inEnglish, style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted))
    }

    private fun write(to: File) {
        val view = (compose.onRoot().fetchSemanticsNode().root as RootForTest as ViewRootForTest).view
        val wide = PIXELS_WIDE.toInt()
        val high = (HIGH * PIXELS_WIDE / WIDE).toInt()
        val picture = Bitmap.createBitmap(wide, high, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(picture))
        // The picture begins again where it ended: its last moments go over into its first.
        val first = opening ?: picture.copy(Bitmap.Config.ARGB_8888, false).also { opening = it }
        val over = (now - (LENGTH - GOES_OVER)) / GOES_OVER.toFloat()
        if (over > 0f) mix(picture, first, over.coerceAtMost(1f))
        waiting.acquire()
        writers.execute {
            to.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
            picture.recycle()
            waiting.release()
        }
    }

    /** [share] of [other] in [picture]'s place, the clear ground of both kept clear. */
    private fun mix(picture: Bitmap, other: Bitmap, share: Float) {
        val canvas = Canvas(picture)
        val all = (0xFF * share).toInt()
        val paint = Paint().apply {
            alpha = all
            blendMode = BlendMode.SRC_ATOP
        }
        canvas.drawBitmap(other, 0f, 0f, paint)
    }

    /** The app takes its verse's letter from the window's width: each screen here is a phone's own window. */
    private object ScreenOfAPhone : WindowInfo {
        override val isWindowFocused: Boolean = true
        override val containerSize: IntSize = (PIXELS_WIDE / WIDE).let { density ->
            IntSize((SCREEN_WIDE * density).toInt(), (SCREEN_HIGH * density).toInt())
        }
    }

    /** Where a finger comes down, and when: it comes, holds and goes. */
    private class Finger(val at: Offset, val downAt: Int) {
        fun draw(on: androidx.compose.ui.graphics.drawscope.DrawScope, now: Int, dark: Boolean) = with(on) {
            val since = now - downAt
            val there = when {
                since < 0 -> 1f + since / COMES.toFloat()
                since < HOLDS -> 1f
                else -> 1f - (since - HOLDS) / GOES.toFloat()
            }.coerceIn(0f, 1f)
            val size = if (since in 0 until HOLDS) 0.86f else 1f + 0.25f * (1f - there)
            val ink = if (dark) Color.White else Color.Black
            drawCircle(ink.copy(alpha = 0.16f * there), 25.dp.toPx() * size, at)
            drawCircle(ink.copy(alpha = 0.34f * there), 25.dp.toPx() * size, at, style = Stroke(1.5.dp.toPx()))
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
            "يتلو القارئ ، والآية أمام كل من يستمع" to "One recites, and the same ayah is before everyone who listens",
            "ومن أراد الكلام رفع يده" to "Whoever would speak raises a hand",
            "فيقبله القارئ في الاستراحة" to "The reciter lets them in at the break",
            "ويسمعه الجميع ، ومن شاء كتب" to "Everyone hears them, and whoever wishes writes",
            "ثم تعود التلاوة ، ولا يُسمع إلا القارئ" to "Then the recitation goes on, and only the reciter is heard",
        )

        private const val NAME = "%04d.png"
        private const val FRAME = 48L
        private const val MOVES = 800

        /** The moment shown to whoever wants no movement: the same ayah on both phones. */
        private const val STILL = 4080
        private const val WARM_UP = 40
        private const val WRITERS = 4
        private const val GOES_OVER = 480
        private const val LENGTH = 25_248
        private const val SECOND = 1000
        private const val LEVELS_EVERY = 96
        private const val OTHER_VOICE = 1.23f
        private const val CAPTION_FADES = 96
        private val BREATHS = listOf(2100..2700, 7700..8300, 10_000..21_600)
        private val SPEAKS = 14_300..20_300

        private const val SCREEN_WIDE = 360
        private const val SCREEN_HIGH = 830
        private const val BEZEL = 6
        private const val EDGE = 8
        private const val WIDE = 816f
        private const val HIGH = 1064f
        private const val PIXELS_WIDE = 1200f
    }
}
