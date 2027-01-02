package app.albayt.app.shared.outside

import android.app.Activity
import android.app.AlarmManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import app.albayt.app.shared.appModules
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.common.AppClock
import app.albayt.core.data.CityRepository
import app.albayt.core.designsystem.wallpaper.Wallpaper
import app.albayt.core.designsystem.wallpaper.WallpaperDesign
import app.albayt.core.designsystem.wallpaper.WallpaperGround
import app.albayt.core.designsystem.widget.WidgetColour
import app.albayt.core.designsystem.widget.WidgetLook
import app.albayt.core.designsystem.widget.WidgetText
import app.albayt.core.domain.CityChoice
import app.albayt.core.domain.DailyReading
import app.albayt.core.domain.GetOnAirNow
import app.albayt.core.domain.Radio
import app.albayt.core.domain.SearchQuranText
import app.albayt.core.localization.AppLanguage
import app.albayt.core.localization.speak
import app.albayt.core.model.RadioState
import app.albayt.core.model.Reciter
import app.albayt.core.testing.RecordingSink
import app.albayt.feature.account.WidgetsOutside
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * The widgets as the home screen has them, with the app's own graph, its Quran and its sky (docs/specs/screens/
 * outside.md): what each says, what it says again when that changes, and the one moment each waits for. The phone is
 * one before Android 12, which is given the one drawing for its room.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeWidgetsTest {

    class Quran : AppWidgetProvider()
    class Station : AppWidgetProvider()
    class Moon : AppWidgetProvider()

    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val home get() = shadowOf(AppWidgetManager.getInstance(context))
    private val alarms get() = shadowOf(context.getSystemService(AlarmManager::class.java)).scheduledAlarms
    private val sent = RecordingSink()
    private var now = Instant.parse("2026-12-31T12:00:00Z")
    private val parts = HomeWidgetParts(
        mapOf(
            HomeWidget.Quran to Quran::class.java,
            HomeWidget.Radio to Station::class.java,
            HomeWidget.Moon to Moon::class.java,
        ),
        window = Activity::class.java,
        settings = Activity::class.java,
    )

    private inline fun <reified T : Any> of(): T = GlobalContext.get().get()

    @Before
    fun aPhone() {
        speak(AppLanguage.Arabic) // as the app does before its first word
        context.applicationInfo.flags = context.applicationInfo.flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        startKoin {
            modules(
                appModules + homeWidgetsModule + module {
                    single<Context> { RuntimeEnvironment.getApplication() }
                    single<AnalyticsSink> { sent }
                    single<AppClock> {
                        object : AppClock {
                            override val timeZone = TimeZone.of("Asia/Amman")
                            override fun now() = now
                        }
                    }
                },
            )
        }
        HomeWidgets.started(context, parts)
    }

    @After
    fun away() {
        HomeWidget.entries.forEach { HomeWidgets.removed(context, it) }
        stopKoin()
    }

    /** Puts [widget] on the home screen with a room of [width] by [height]. */
    private fun place(widget: HomeWidget, width: Int, height: Int): Int {
        val id = home.createWidget(parts.providers.getValue(widget), android.R.layout.simple_list_item_1)
        AppWidgetManager.getInstance(context).updateAppWidgetOptions(
            id,
            Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, width)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, height)
            },
        )
        draw(widget)
        return id
    }

    private fun draw(widget: HomeWidget) = runBlocking { HomeWidgets.refresh(context, widget) }

    /** What a screen reader finds on the widget [id], in order. */
    private fun said(id: Int): List<String> = buildList {
        fun read(view: View) {
            if (view.visibility != View.VISIBLE) return
            view.contentDescription?.let { add(it.toString()) }
            if (view is ViewGroup) repeat(view.childCount) { read(view.getChildAt(it)) }
        }
        read(home.getViewFor(id))
    }

    /**
     * Waits until [widget], drawn as [id], says [words] by itself: what it follows is told of on another thread. That
     * drawing is then let to its end, since the next one waits for it.
     */
    private fun saysInTime(widget: HomeWidget, id: Int, words: String) {
        val until = System.nanoTime() + WAIT
        while (said(id).none { words in it }) check(System.nanoTime() < until) { "«$words» is not in ${said(id)}" }
        draw(widget)
    }

    @Test
    fun a_widget_that_is_not_on_the_home_screen_costs_nothing() {
        HomeWidget.entries.forEach(::draw)
        assertEquals(emptyList(), alarms)
    }

    @Test
    fun quran_offers_three_surahs_until_there_is_a_search_and_then_the_last_searches() {
        val id = place(HomeWidget.Quran, width = 372, height = 340)
        val doors = listOf("ابحث في القرآن", "الفهرس", "الأجزاء", "المرجعيات")
        assertTrue(said(id).containsAll(doors + listOf("الكهف", "يس", "الملك")))
        assertTrue(said(id).none { "بحثت" in it })

        runBlocking { of<SearchQuranText>().remember("الصبر والصلاة") }
        saysInTime(HomeWidget.Quran, id, "الصبر والصلاة، اليوم")
        assertTrue("آخر ما بحثت عنه" in said(id))
        assertTrue("الكهف" !in said(id))
        // «اليوم» is another day's after midnight.
        now = Instant.parse("2026-12-31T20:59:00Z")
        draw(HomeWidget.Quran)
        assertEquals("2026-12-31T21:00:00Z", moment())
        now = Instant.parse("2026-12-31T21:00:00Z")
        draw(HomeWidget.Quran)
        assertTrue("الصبر والصلاة، أمس" in said(id))
    }

    @Test
    fun quran_has_the_day_s_reading_from_where_the_person_is() {
        val id = place(HomeWidget.Quran, width = 372, height = 200)
        assertTrue(said(id).any { it.startsWith("تلاوة اليوم، ثلاث تلاوات في اليوم") }, "${said(id)}")

        runBlocking { of<DailyReading>().shown(page = 5) }
        saysInTime(HomeWidget.Quran, id, "الحزب ١ ، من الصفحة ٥")
        // With no city the evening's time is the one that is given until there is one; once it has come, the next is
        // tomorrow's, and the widget waits for that moment.
        val before = said(id).filter { "تلاوة اليوم" in it }
        now = Instant.parse(moment())
        draw(HomeWidget.Quran)
        assertNotEquals(before, said(id).filter { "تلاوة اليوم" in it })
    }

    @Test
    fun each_widget_is_as_the_person_wants_that_one() {
        val (one, other) = List(2) { place(HomeWidget.Quran, width = 372, height = 200) }
        val choice = WidgetChoice(WidgetLook(WidgetColour.Paper, clear = 40, text = WidgetText.Large), extra = false)
        HomeWidgets.choose(context, HomeWidget.Quran, one, choice)
        val until = System.nanoTime() + WAIT
        while (said(one).any { "تلاوة اليوم" in it }) check(System.nanoTime() < until) { "${said(one)}" }
        draw(HomeWidget.Quran)
        assertTrue(said(other).any { "تلاوة اليوم" in it }, "the other is as it was")
        assertEquals(choice, runBlocking { HomeWidgets.chosen(one) })

        runBlocking { HomeWidgets.moved(intArrayOf(one), intArrayOf(77)) }
        assertEquals(choice, runBlocking { HomeWidgets.chosen(77) }, "on another phone it has another number")
        assertEquals(WidgetChoice(), runBlocking { HomeWidgets.chosen(one) })
        runBlocking { HomeWidgets.forget(intArrayOf(77)) }
        assertEquals(WidgetChoice(), runBlocking { HomeWidgets.chosen(77) }, "nothing is kept of one that left")
    }

    @Test
    fun what_cannot_be_read_of_a_choice_is_as_it_is_at_first() {
        assertEquals(WidgetChoice(), WidgetChoice.read("Purple,140,Huge,maybe"))
        assertEquals(WidgetChoice(), WidgetChoice.read("Paper"))
    }

    @Test
    fun the_radio_names_the_surah_on_air_until_the_next_begins() {
        val id = place(HomeWidget.Radio, width = 372, height = 200)
        val first = assertNotNull(runBlocking { of<GetOnAirNow>()(Reciter.Default) })
        assertTrue(said(id).containsAll(listOf("علي جابر", "شغّل الإذاعة", "خيارات الإذاعة")))
        assertTrue(said(id).containsAll(listOf("الآن: سورة ${first.surah}", "بعدها: سورة ${first.next}")))
        assertEquals(first.changesAt.toString(), moment())
        now = first.changesAt
        draw(HomeWidget.Radio)
        assertTrue("الآن: سورة ${first.next}" in said(id), "${said(id)}")
    }

    @Test
    fun a_press_on_a_widget_left_showing_the_sound_of_an_ended_process_begins_none() {
        place(HomeWidget.Radio, width = 180, height = 200)
        runBlocking { HomeWidgets.dial(context, playing = true) }
        assertEquals(RadioState.Off, of<Radio>().state.value)
        assertTrue(sent.events.none { "radio_play" in it || "widget_open" in it }, "${sent.events}")
    }

    @Test
    fun a_wallpaper_gives_its_colour_to_the_widgets_that_have_one_and_leaves_their_words_and_the_moon() {
        val outside = of<WidgetsOutside>()
        val (paper, stars) = Wallpaper.all.first { it.ground == WallpaperGround.Paper } to
            Wallpaper.all.first { it.design == WallpaperDesign.Stars }
        runBlocking {
            assertEquals(false, outside.anyToColour())
            assertEquals(false, outside.match(paper))
        }
        val moon = place(HomeWidget.Moon, width = 154, height = 154)
        runBlocking { assertEquals(false, outside.anyToColour(), "the moon's sky is always dark") }

        val radio = place(HomeWidget.Radio, width = 154, height = 154)
        val quran = place(HomeWidget.Quran, width = 372, height = 200)
        val own = WidgetChoice(WidgetLook(WidgetColour.Lamp, clear = 40, text = WidgetText.Large), extra = false)
        runBlocking {
            of<WidgetChoices>().keep(quran, own)
            assertEquals(true, outside.match(paper))
            val papered = WidgetLook(WidgetColour.Paper, clear = 0, text = WidgetText.Large)
            assertEquals(papered, HomeWidgets.chosen(quran).look)
            assertEquals(false, HomeWidgets.chosen(quran).extra)
            assertEquals(WidgetLook(WidgetColour.Paper), HomeWidgets.chosen(radio).look)
            assertEquals(true, outside.match(stars))
            assertEquals(WidgetLook(WidgetColour.Dark, clear = 100), HomeWidgets.chosen(radio).look)
            assertEquals(WidgetChoice(), HomeWidgets.chosen(moon))
        }
    }

    @Test
    fun the_moon_says_its_phase_until_a_city_is_chosen_and_then_its_night_and_when_it_rises() {
        val id = place(HomeWidget.Moon, width = 372, height = 200)
        assertTrue(said(id).containsAll(listOf("القمر", "تربيع أخير", "اختر مدينتك في البيت")), "${said(id)}")
        assertEquals("2026-12-31T21:00:00Z", moment(), "the phase is looked at again at midnight")

        runBlocking {
            val amman = of<CityRepository>().search("عمّان", limit = 1).first()
            of<CityChoice>().choose(amman)
        }
        saysInTime(HomeWidget.Moon, id, "الليلة ٢٢ من")
        assertTrue(said(id).any { it.startsWith("يشرق ") && " ، يغرب " in it }, "${said(id)}")
        // At two in the afternoon the next event is the sunset, when another night begins.
        now = Instant.parse(moment())
        draw(HomeWidget.Moon)
        assertTrue(said(id).any { it.startsWith("الليلة ٢٣ من") }, "${said(id)}")
    }

    @Test
    fun a_moon_that_is_up_is_drawn_again_each_half_hour_since_it_turns_with_the_sky() {
        runBlocking { of<CityChoice>().choose(of<CityRepository>().search("عمّان", limit = 1).first()) }
        now = Instant.parse("2027-01-01T05:00:00Z")
        val id = place(HomeWidget.Moon, width = 372, height = 200)
        assertEquals("2027-01-01T05:30:00Z", moment())
    }

    private fun moment(): String = Instant.fromEpochMilliseconds(alarms.single().triggerAtMs).toString()

    private companion object {
        const val WAIT = 10_000_000_000L
    }
}
