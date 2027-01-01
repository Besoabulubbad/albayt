package app.albayt.core.designsystem.widget

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import app.albayt.core.designsystem.R
import app.albayt.core.designsystem.component.DialState
import app.albayt.core.designsystem.component.MoonTurn
import app.albayt.core.designsystem.component.PageStar
import app.albayt.core.designsystem.tokens.AppPalette
import app.albayt.core.designsystem.tokens.BrandColors
import app.albayt.core.designsystem.tokens.DarkPalette
import app.albayt.core.designsystem.tokens.LightPalette
import app.albayt.core.designsystem.tokens.MushafPapers
import app.albayt.core.testing.ScreenshotSuite
import app.albayt.core.testing.comparePicture
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The widgets as a home screen draws them (design v10 G1, G2): each drawing inflated from its `RemoteViews`, at the
 * board's sizes and at the least each is given, light and dark, with the text at its largest too.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [ScreenshotSuite.SDK], qualifiers = "w411dp-h891dp-xxhdpi")
class WidgetPicturesTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    /** As the app's manifest says (`supportsRtl`); a library's test has a manifest of its own. */
    @Before
    fun rightToLeft() {
        context.applicationInfo.flags = context.applicationInfo.flags or ApplicationInfo.FLAG_SUPPORTS_RTL
    }

    private fun press(name: String) =
        PendingIntent.getActivity(context, name.hashCode(), Intent(name), PendingIntent.FLAG_IMMUTABLE)

    private var bright = false

    private fun drawing(room: WidgetRoom, look: WidgetLook = WidgetLook(), rtl: Boolean = true) =
        WidgetDrawing(context, room, look, rtl, brightWallpaper = bright)

    private fun quran(
        room: WidgetRoom,
        look: WidgetLook = WidgetLook(),
        searched: Boolean = true,
        day: Boolean = true,
    ) = quranWidget(
        drawing(room, look),
        QuranWidgetSays(
            title = "قُرآن",
            search = "ابحث في القرآن",
            index = "الفهرس",
            juz = "الأجزاء",
            shelf = "المرجعيات",
            day = QuranWidgetDay(
                title = "تلاوة اليوم",
                line = "الحزب ٣ ، من الصفحة ٢٥",
                next = "المساء ، ٥:٣٧ م",
                sun = WidgetSun.Evening,
                press = press("day"),
            ).takeIf { day },
            rowsTitle = "آخر ما بحثت عنه".takeIf { searched },
            rows = if (searched) {
                listOf(
                    QuranWidgetRow("الصبر والصلاة", "اليوم", press("1")),
                    QuranWidgetRow("كلمة طويلة يتلوها كلام لا يتسع له السطر وإن اتسعت الشاشة", "أمس", press("2")),
                    QuranWidgetRow("البقرة ٢٥٥", "الجمعة", press("3")),
                )
            } else {
                listOf("الكهف", "يس", "الملك").map { QuranWidgetRow(it, null, press(it)) }
            },
        ),
        QuranWidgetPresses(press("search"), press("index"), press("juz"), press("shelf")),
    )

    private fun radio(
        room: WidgetRoom,
        state: DialState,
        look: WidgetLook = WidgetLook(),
        problem: String? = null,
    ) = radioWidget(
        drawing(room, look),
        RadioWidgetSays(
            title = "إذاعة القرآن",
            station = "علي جابر",
            now = "الآن: سورة المؤمنون",
            next = "بعدها: سورة النور",
            play = "شغّل",
            settings = "خيارات الإذاعة",
            state = state,
            problem = problem,
        ),
        RadioWidgetPresses(press("play"), press("settings"), press("radio")),
    )

    private fun moon(
        room: WidgetRoom,
        look: WidgetLook = WidgetLook(),
        city: Boolean = true,
        lit: Float = 0.42f,
        waxing: Boolean = false,
        rtl: Boolean = true,
    ) = runBlocking {
        moonWidget(
            drawing(room, look, rtl),
            WidgetMoon(lit, waxing, MoonTurn(north = 38f, light = if (waxing) 250f else 300f), Stars),
            if (city) {
                MoonWidgetSays(
                    title = "القمر",
                    night = "الليلة ٢٣",
                    line = "تربيع أخير ، يغرب ١٢:٥٤ م",
                    phase = "تربيع أخير",
                    nightOfMonth = "الليلة ٢٣ من جمادى الآخرة",
                    lit = "تربيع أخير ، مضيء ٤٢٪",
                    riseAndSet = "يشرق ١٢:٤٩ ص ، يغرب ١٢:٥٤ م",
                )
            } else {
                MoonWidgetSays(
                    title = "القمر",
                    night = "تربيع أخير",
                    line = null,
                    phase = "تربيع أخير",
                    nightOfMonth = "تربيع أخير",
                    lit = "مضيء ٤٢٪",
                    riseAndSet = "اختر مدينتك في البيت",
                )
            },
            press("moon"),
        )
    }

    /**
     * Gives each picture of this view a copy of its own. Android keeps a vector as it last drew it and draws a smaller
     * one from that for as long as its memory is not cleaned, so without this the same picture came out in two ways.
     */
    private fun View.drawnAfresh() {
        if (this is ImageView) drawable?.mutate()
        if (this is ViewGroup) repeat(childCount) { getChildAt(it).drawnAfresh() }
    }

    /** [this] as a home screen lays it out in [room]. */
    private fun RemoteViews.on(room: WidgetRoom): View {
        val density = context.resources.displayMetrics.density
        val home = Robolectric.buildActivity(Activity::class.java).setup().get()
        val cell = FrameLayout(home)
        cell.addView(apply(home, cell))
        cell.drawnAfresh()
        val (w, h) = (room.width * density).roundToInt() to (room.height * density).roundToInt()
        fun exactly(size: Int) = MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY)
        cell.measure(exactly(w), exactly(h))
        cell.layout(0, 0, w, h)
        return cell
    }

    private fun View.keep(name: String, wallpaper: Boolean = false) {
        val picture = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(picture)
        if (wallpaper) canvas.drawPaint(wallpaper(width, height))
        draw(canvas)
        comparePicture(picture, name)
    }

    /**
     * A made-up wallpaper, bright at one end and dark at the other, for a ground that lets it through; or a [bright]
     * one, on which a phone writes in black.
     */
    private fun wallpaper(width: Int, height: Int) = Paint().apply {
        val colours = if (bright) 0xFFDDE8F6 to 0xFFF6E6C8 else 0xFF12233F to 0xFFD98A4B
        val (one, other) = Color(colours.first).toArgb() to Color(colours.second).toArgb()
        shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), one, other, Shader.TileMode.CLAMP)
    }

    private fun all(look: String) {
        quran(Wide).on(Wide).keep("widget_quran_medium_$look")
        quran(PhoneWide).on(PhoneWide).keep("widget_quran_tall_$look")
        quran(PhoneWide, day = false).on(PhoneWide).keep("widget_quran_tall_no_day_$look")
        quran(Large).on(Large).keep("widget_quran_large_$look")
        quran(Large, searched = false).on(Large).keep("widget_quran_large_first_$look")
        DialState.entries.forEach { state ->
            radio(Small, state).on(Small).keep("widget_radio_small_${state.name.lowercase()}_$look")
        }
        radio(PhoneSmall, DialState.Playing).on(PhoneSmall).keep("widget_radio_phone_$look")
        radio(Wide, DialState.Playing).on(Wide).keep("widget_radio_medium_$look")
        radio(PhoneWide, DialState.Stopped).on(PhoneWide).keep("widget_radio_phone_medium_$look")
        radio(Small, DialState.Off, problem = NO_NET).on(Small).keep("widget_radio_small_no_connection_$look")
        radio(Wide, DialState.Off, problem = NO_NET).on(Wide).keep("widget_radio_medium_no_connection_$look")
        // The least room each is given.
        quran(LeastWide).on(LeastWide).keep("widget_quran_least_$look")
        radio(Least, DialState.Playing).on(Least).keep("widget_radio_least_$look")
        moon(Small).on(Small).keep("widget_moon_small_$look")
        moon(PhoneSmall).on(PhoneSmall).keep("widget_moon_phone_$look")
        moon(Wide).on(Wide).keep("widget_moon_medium_$look")
        moon(PhoneWide).on(PhoneWide).keep("widget_moon_phone_medium_$look")
        moon(Large).on(Large).keep("widget_moon_large_$look")
        moon(Small, city = false).on(Small).keep("widget_moon_small_no_city_$look")
        moon(Wide, city = false).on(Wide).keep("widget_moon_medium_no_city_$look")
        moon(Least).on(Least).keep("widget_moon_least_$look")
    }

    @Test
    fun every_ground_a_person_may_choose() = WidgetColour.entries.minus(WidgetColour.Phone).forEach { colour ->
        val look = WidgetLook(colour)
        val name = colour.name.lowercase()
        quran(PhoneWide, look).on(PhoneWide).keep("widget_quran_ground_$name")
        radio(PhoneSmall, DialState.Playing, look).on(PhoneSmall).keep("widget_radio_ground_$name")
    }

    @Test
    fun over_a_wallpaper() = listOf(40, 60, 100).forEach { clear ->
        val dark = WidgetLook(WidgetColour.Dark, clear)
        quran(PhoneWide, dark).on(PhoneWide).keep("widget_quran_clear_$clear", wallpaper = true)
        radio(PhoneSmall, DialState.Stopped, WidgetLook(WidgetColour.Light, clear)).on(PhoneSmall)
            .keep("widget_radio_clear_$clear", wallpaper = true)
        moon(PhoneSmall, dark).on(PhoneSmall).keep("widget_moon_clear_$clear", wallpaper = true)
    }

    /** From 60 in the hundred a word on the ground is read on the wallpaper, and is as the phone's own labels are. */
    @Test
    fun over_a_bright_wallpaper() {
        bright = true
        val clear = WidgetLook(WidgetColour.Dark, clear = 80)
        quran(Large, clear).on(Large).keep("widget_quran_clear_bright", wallpaper = true)
        radio(Wide, DialState.Playing, clear).on(Wide).keep("widget_radio_clear_bright", wallpaper = true)
        bright = false
        quran(Large, clear).on(Large).keep("widget_quran_clear_large", wallpaper = true)
        radio(Wide, DialState.Loading, clear).on(Wide).keep("widget_radio_clear_medium", wallpaper = true)
    }

    /** The design's answers, round 6, A1 and A2: what holds in every room a home screen may give. */
    @Test
    fun the_field_is_never_tall_and_the_button_is_always_found() {
        val density = context.resources.displayMetrics.density
        for (wide in 250..420 step 34) {
            for (high in 110..420 step 31) {
                val room = WidgetRoom(wide.toFloat(), high.toFloat())
                for (day in listOf(true, false)) {
                    val field = quran(room, WidgetLook(text = WidgetText.Largest), day = day).on(room)
                        .findViewById<View>(R.id.widget_search)
                    assertTrue(field.height / density <= 56.5f, "$room, day $day: ${field.height / density}")
                }
            }
        }
        for (room in listOf(Least, Small, PhoneSmall, Wide, PhoneWide, LeastWide)) {
            val play = radio(room, DialState.Stopped).on(room).findViewById<View>(R.id.widget_play)
            assertTrue(minOf(play.width, play.height) / density >= 47.9f, "$room: the button's target")
        }
    }

    /** The gear ends the title's line (A2): their middles are on one height. */
    @Test
    fun the_gear_stands_on_the_title_s_line() = listOf(Small, PhoneSmall, Wide, PhoneWide).forEach { room ->
        val widget = radio(room, DialState.Playing).on(room)
        fun middle(id: Int): Float {
            val part = widget.findViewById<View>(id)
            val at = IntArray(2).also(part::getLocationInWindow)
            return at[1] + part.height / 2f
        }
        val apart = abs(middle(R.id.widget_title) - middle(R.id.widget_gear_icon))
        assertTrue(apart <= 5 * context.resources.displayMetrics.density, "$room: $apart px apart")
    }

    @Test
    fun words_larger_than_the_phone_s() {
        val look = WidgetLook(text = WidgetText.Largest)
        quran(PhoneWide, look).on(PhoneWide).keep("widget_quran_largest_words")
        radio(PhoneSmall, DialState.Playing, look).on(PhoneSmall).keep("widget_radio_largest_words")
        moon(PhoneSmall, look).on(PhoneSmall).keep("widget_moon_largest_words")
    }

    @Test
    fun read_from_the_left_in_english() {
        moon(PhoneWide, rtl = false).on(PhoneWide).keep("widget_moon_from_the_left")
    }

    /** Android 11 and before: a part keeps the layout's size, and its colour is told another way. */
    @Test
    @Config(sdk = [30])
    fun on_an_older_phone() {
        quran(PhoneWide).on(PhoneWide).keep("widget_quran_older_phone")
        radio(PhoneSmall, DialState.Playing, WidgetLook(WidgetColour.Paper)).on(PhoneSmall)
            .keep("widget_radio_older_phone")
        moon(PhoneSmall).on(PhoneSmall).keep("widget_moon_older_phone")
    }

    @Test
    fun in_the_light() = all("light")

    @Test
    @Config(qualifiers = "+night")
    fun in_the_dark() = all("dark")

    @Test
    @Config(fontScale = 2f)
    fun with_the_largest_text() = all("large_text")

    @Test
    fun the_colours_are_the_light_theme_s() = colours(LightPalette)

    @Test
    @Config(qualifiers = "+night")
    fun the_colours_are_the_dark_theme_s() = colours(DarkPalette)

    private fun colours(palette: AppPalette) {
        fun same(expected: Color, colour: Int) = assertEquals(expected.toArgb(), context.getColor(colour))
        same(palette.bg, R.color.widget_ground)
        same(palette.surface, R.color.widget_surface)
        same(palette.line, R.color.widget_line)
        same(palette.lineSoft, R.color.widget_line_soft)
        same(palette.text, R.color.widget_text)
        same(palette.textMuted, R.color.widget_text_muted)
        same(palette.accent, R.color.widget_accent)
        grounds(WidgetColour.Light, LightPalette)
        // The moon's page is always dark, and so is its widget.
        grounds(WidgetColour.Dark, DarkPalette)
        // The page as the app draws it, which is not the designer's file's.
        val paper = MushafPapers.light
        mapOf(
            WidgetInk.Ground to paper.paper,
            WidgetInk.Surface to paper.neutral,
            WidgetInk.LineSoft to paper.line,
            WidgetInk.Text to paper.ink,
            WidgetInk.Muted to paper.muted,
        ).forEach { (ink, colour) -> same(colour, WidgetColour.Paper.of(ink)) }
        mapOf(
            WidgetInk.Ground to BrandColors.iconBackground,
            WidgetInk.Surface to LightPalette.searchHighlight,
            WidgetInk.Line to LightPalette.onAccentTint,
            WidgetInk.Text to LightPalette.onAccent,
            WidgetInk.Muted to LightPalette.onAccentTint,
        ).forEach { (ink, colour) -> same(colour, WidgetColour.Lamp.of(ink)) }
    }

    private fun grounds(colour: WidgetColour, palette: AppPalette) = mapOf(
        WidgetInk.Ground to palette.bg,
        WidgetInk.Surface to palette.surface,
        WidgetInk.Line to palette.line,
        WidgetInk.LineSoft to palette.lineSoft,
        WidgetInk.Text to palette.text,
        WidgetInk.Muted to palette.textMuted,
        WidgetInk.Accent to palette.accent,
    ).forEach { (ink, expected) -> assertEquals(expected.toArgb(), context.getColor(colour.of(ink)), "$colour $ink") }

    /** Each word is read on its ground: 4.5 to 1 at least (the design answers, "Accessibility"). */
    @Test
    fun every_word_is_read_on_its_ground() = WidgetColour.entries.forEach { colour ->
        listOf(WidgetInk.Ground, WidgetInk.Surface).forEach { under ->
            listOf(WidgetInk.Text, WidgetInk.Muted).forEach { ink ->
                val (one, other) = listOf(ink, under).map { Color(context.getColor(colour.of(it))).luminance() + GLARE }
                assertTrue(maxOf(one, other) / minOf(one, other) >= READ, "$colour: $ink on $under")
            }
        }
    }

    @Test
    fun it_reads_from_the_right() {
        val medium = quran(PhoneWide).on(PhoneWide)
        val index = medium.findViewById<View>(R.id.widget_index)
        val shelf = medium.findViewById<View>(R.id.widget_shelf)
        assertTrue(index.left > shelf.left, "«الفهرس» is at the right of «المرجعيات»")
    }

    @Test
    fun every_part_that_opens_something_says_what_it_is() {
        val large = quran(Large).on(Large)
        listOf(
            R.id.widget_search to "ابحث في القرآن",
            R.id.widget_index to "الفهرس",
            R.id.widget_juz to "الأجزاء",
            R.id.widget_shelf to "المرجعيات",
            R.id.widget_day to "تلاوة اليوم، الحزب ٣ ، من الصفحة ٢٥، المساء ، ٥:٣٧ م",
            R.id.widget_row_1 to "الصبر والصلاة، اليوم",
        ).forEach { (id, said) ->
            val part = large.findViewById<View>(id)
            assertEquals(said, part.contentDescription)
            assertTrue(part.hasOnClickListeners(), "$said answers a press")
        }
        val radio = radio(Small, DialState.Stopped).on(Small)
        mapOf(R.id.widget_play to "شغّل", R.id.widget_gear to "خيارات الإذاعة").forEach { (id, said) ->
            val part = radio.findViewById<View>(id)
            assertEquals(said, part.contentDescription)
            assertTrue(part.hasOnClickListeners(), "$said answers a press")
        }
    }

    private companion object {
        /** The board's: four cells by two, two by two, and four by three. */
        val Wide = WidgetRoom(324f, 154f)
        val Small = WidgetRoom(154f, 154f)
        val Large = WidgetRoom(324f, 338f)

        /** What the owner's Galaxy S25 gives the same cells; it then shows them at 78 in the hundred. */
        val PhoneWide = WidgetRoom(400f, 206f)
        val PhoneSmall = WidgetRoom(187f, 209f)
        val LeastWide = WidgetRoom(250f, 110f)
        val Least = WidgetRoom(110f, 110f)
        const val NO_NET = "الإذاعة تحتاج اتصالًا"

        /** Made up, the brightest near the words, which they must leave. */
        val Stars = List(70) { at ->
            val round = at * 2.39996f
            val away = 3f + at * 0.28f
            PageStar(cos(round) * away, sin(round) * away, magnitude = (at * 7 % 50) / 10f, warmth = (at % 5) / 5f)
        }
        const val GLARE = 0.05f
        const val READ = 4.5f
    }
}
