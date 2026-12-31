package app.albayt.core.designsystem.widget

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import app.albayt.core.designsystem.R
import app.albayt.core.designsystem.component.DialState
import app.albayt.core.designsystem.tokens.AppPalette
import app.albayt.core.designsystem.tokens.DarkPalette
import app.albayt.core.designsystem.tokens.LightPalette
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
import kotlin.math.roundToInt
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

    private fun quran(searched: Boolean = true) = quranWidget(
        context,
        QuranWidgetSays(
            title = "قُرآن",
            search = "ابحث في القرآن",
            index = "الفهرس",
            juz = "الأجزاء",
            shelf = "المرجعيات",
            rowsTitle = "آخر ما بحثت عنه".takeIf { searched },
            rows = if (searched) {
                listOf(
                    QuranWidgetRow("الصبر والصلاة", "اليوم", press("1")),
                    QuranWidgetRow("كلمة طويلة يتلوها كلام لا يتسع له السطر", "أمس", press("2")),
                    QuranWidgetRow("البقرة ٢٥٥", "الجمعة", press("3")),
                )
            } else {
                listOf("الكهف", "يس", "الملك").map { QuranWidgetRow(it, null, press(it)) }
            },
        ),
        QuranWidgetPresses(press("search"), press("index"), press("juz"), press("shelf")),
    )

    private fun radio(state: DialState, problem: String? = null) = radioWidget(
        context,
        RadioWidgetSays(
            title = "إذاعة القرآن",
            station = "علي جابر",
            now = "الآن: سورة المؤمنون",
            next = "بعدها: سورة النور",
            dial = "شغّل",
            onAir = "على الهواء",
            state = state,
            problem = problem,
        ),
        press("dial"),
        press("radio"),
    )

    private fun moon(city: Boolean = true) = runBlocking {
        moonWidget(
            context,
            WidgetMoon(lit = 0.72f, waxing = true, southernSky = false),
            if (city) {
                MoonWidgetSays(
                    title = "القمر",
                    night = "الليلة ١٠",
                    line = "أحدب متزايد ، يشرق ١٢:٤٩ م",
                    nightOfMonth = "الليلة ١٠ من جمادى الآخرة",
                    lit = "أحدب متزايد ، مضيء ٧٢٪",
                    riseAndSet = "يشرق ١٢:٤٩ م ، يغرب ١٢:٥٨ ص",
                )
            } else {
                MoonWidgetSays("القمر", "أحدب متزايد", null, "أحدب متزايد", "مضيء ٧٢٪", "اختر مدينتك في البيت")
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

    private fun WidgetForms.at(width: Int, height: Int): View {
        val density = context.resources.displayMetrics.density
        val home = Robolectric.buildActivity(Activity::class.java).setup().get()
        val views: RemoteViews = fitting(width.toFloat(), height.toFloat())
        val room = FrameLayout(home)
        room.addView(views.apply(home, room))
        room.drawnAfresh()
        val (w, h) = (width * density).roundToInt() to (height * density).roundToInt()
        fun exactly(size: Int) = MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY)
        room.measure(exactly(w), exactly(h))
        room.layout(0, 0, w, h)
        return room
    }

    private fun View.keep(name: String) {
        val picture = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        draw(Canvas(picture))
        comparePicture(picture, name)
    }

    private fun all(look: String) {
        quran().at(324, 154).keep("widget_quran_medium_$look")
        quran().at(360, 200).keep("widget_quran_tall_$look")
        quran().at(324, 338).keep("widget_quran_large_$look")
        quran(searched = false).at(324, 338).keep("widget_quran_large_first_$look")
        DialState.entries.minus(DialState.Off).forEach { state ->
            radio(state).at(154, 154).keep("widget_radio_small_${state.name.lowercase()}_$look")
        }
        radio(DialState.Playing).at(324, 154).keep("widget_radio_medium_$look")
        radio(DialState.Stopped, "الإذاعة تحتاج اتصالًا").at(154, 154).keep("widget_radio_small_no_connection_$look")
        radio(DialState.Stopped, "الإذاعة تحتاج اتصالًا").at(324, 154).keep("widget_radio_medium_no_connection_$look")
        // The least room each is given.
        quran().at(250, 110).keep("widget_quran_least_$look")
        radio(DialState.Playing).at(130, 120).keep("widget_radio_least_$look")
        moon().at(154, 154).keep("widget_moon_small_$look")
        moon().at(324, 154).keep("widget_moon_medium_$look")
        moon(city = false).at(154, 154).keep("widget_moon_small_no_city_$look")
        moon(city = false).at(324, 154).keep("widget_moon_medium_no_city_$look")
        moon().at(130, 120).keep("widget_moon_least_$look")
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
        // The moon's page is always dark, and so is its widget.
        same(DarkPalette.bg, R.color.widget_moon_ground)
        same(DarkPalette.text, R.color.widget_moon_text)
        same(DarkPalette.textMuted, R.color.widget_moon_text_muted)
    }

    @Test
    fun it_reads_from_the_right() {
        val medium = quran().at(324, 154)
        val index = medium.findViewById<View>(R.id.widget_index)
        val shelf = medium.findViewById<View>(R.id.widget_shelf)
        assertTrue(index.left > shelf.left, "«الفهرس» is at the right of «المرجعيات»")
    }

    @Test
    fun every_part_that_opens_something_says_what_it_is() {
        val large = quran().at(324, 338)
        listOf(
            R.id.widget_search to "ابحث في القرآن",
            R.id.widget_index to "الفهرس",
            R.id.widget_juz to "الأجزاء",
            R.id.widget_shelf to "المرجعيات",
            R.id.widget_row_1 to "الصبر والصلاة، اليوم",
        ).forEach { (id, said) ->
            val part = large.findViewById<View>(id)
            assertEquals(said, part.contentDescription)
            assertTrue(part.hasOnClickListeners(), "$said answers a press")
        }
        val dial: View = radio(DialState.Stopped).at(154, 154).findViewById(R.id.widget_dial)
        assertEquals("شغّل", dial.contentDescription)
    }
}
