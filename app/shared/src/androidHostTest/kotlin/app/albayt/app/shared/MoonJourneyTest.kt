package app.albayt.app.shared

import android.app.NotificationManager
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.common.AppClock
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.CityChoice
import app.albayt.core.domain.MoonReminderKind
import app.albayt.core.domain.MoonReminderSettings
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.platform.Reminder
import app.albayt.core.platform.ReminderChannel
import app.albayt.core.platform.Reminders
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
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
import kotlin.time.Instant

/**
 * The Moon page as a person walks it (design v10 H4, H4b), on the board's own evening: Amman, Wednesday 23 December
 * 2026, at 9:41. The real shell, the real astronomy and the real city list; only the clock is held. What the page
 * says is read against the numbers the board draws.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MoonJourneyTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val evening = object : AppClock {
        override val timeZone: TimeZone = TimeZone.of("Asia/Amman")
        override fun now(): Instant = Instant.parse("2026-12-23T18:41:00Z")
    }

    /**
     * What the app last asked the phone to remind of for the moon: the phone's alarms are not part of this walk.
     * Each kind of reminder is replaced apart on a phone, so what the daily reading sets (nothing, before its
     * beginning) is not the moon's and is left out here.
     */
    private val set = object : Reminders {
        override val supported = true

        @Volatile var channel: ReminderChannel? = null

        @Volatile var all: List<Reminder> = emptyList()

        override fun replace(channel: ReminderChannel, reminders: List<Reminder>) {
            if (channel.id != MOON) return
            this.channel = channel
            all = reminders
        }
    }

    @Before
    fun open() {
        val app = RuntimeEnvironment.getApplication()
        startKoin {
            modules(
                appModules + module {
                    single<Context> { app }
                    single<AppClock> { evening }
                    single<Reminders> { set }
                },
            )
        }
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        compose.setContent { App() }
        runBlocking { GlobalContext.get().get<PrepareQuran>()() }
    }

    @After
    fun close() = stopKoin()

    @Test
    fun without_a_city_the_page_shows_the_moon_and_asks_for_the_city() {
        // The head has the phase's name alone: a night cannot be counted without a place.
        see("بدر")
        openTheMoon()
        see("مضيء ٩٩٫٧٪ ، يبعد ٣٥٧٬٠٠٠ كم")
        see(CHOOSE)
        listOf("يشرق", "أعلاه", "يغرب", "القمر الآن في الشرق").forEach(::gone)
        back()
        see(QURAN)
    }

    /** Notifications turned off after a reminder was set: until now only the sheet «نبّهني» said so. */
    @Test
    fun the_main_page_says_once_that_the_moons_reminders_do_not_arrive() {
        val phone = shadowOf(RuntimeEnvironment.getApplication().getSystemService(NotificationManager::class.java))
        phone.setNotificationsEnabled(false)
        backInFront()
        see(QURAN)
        gone(SILENT) // nothing was asked for, so nothing is missed
        runBlocking { GlobalContext.get().get<MoonReminderSettings>().set(MoonReminderKind.FullMoon, on = true) }
        see(SILENT)
        see("الإشعارات متوقفة في إعدادات الهاتف.")
        tap("حسنًا")
        gone(SILENT)
        backInFront()
        gone(SILENT)

        // The phone lets it again, and later refuses again: that is a new thing to say, once.
        phone.setNotificationsEnabled(true)
        backInFront()
        gone(SILENT)
        val settings = GlobalContext.get().get<AppSettings>()
        compose.waitUntil(WAIT) { !runBlocking { settings.silentRemindersSaid.first() } }
        phone.setNotificationsEnabled(false)
        backInFront()
        see(SILENT)
        phone.setNotificationsEnabled(true)
        backInFront()
        gone(SILENT)
    }

    /** The person went to the phone's settings and came back. */
    private fun backInFront() {
        compose.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()
    }

    /** Before the phone's own question about the place, a sheet says what it is for; «ليس الآن» asks nothing. */
    @Test
    fun a_sheet_comes_before_the_phones_question_about_the_place() {
        openTheMoon()
        tap(CHOOSE)
        tap("استخدم موقعي التقريبي")
        see("نختار أقرب مدينة إليك")
        tap("ليس الآن")
        gone("نختار أقرب مدينة إليك")
        see("نحسب الشروق والغروب على جهازك") // nothing was refused, so nothing is said
        see("عمّان")
    }

    /** The whole head opens the Moon page, not the moon alone (owner, 25 December 2026): here, the app's name. */
    @Test
    fun a_tap_on_the_apps_name_in_the_head_opens_the_moon_page() {
        see("بدر")
        compose.onNodeWithText("البيت", useUnmergedTree = true).performClick()
        see("مضيء ٩٩٫٧٪ ، يبعد ٣٥٧٬٠٠٠ كم")
        back()
        see(QURAN)
    }

    @Test
    fun choosing_amman_shows_the_boards_evening_and_the_head_names_the_night() {
        openTheMoon()
        tap(CHOOSE)
        // The sheet offers the cities of the phone's own time zone before anything is typed.
        see("مدينتك")
        see("استخدم موقعي التقريبي")
        tap("عمّان")
        gone("مدينتك")

        // The board's H4, number by number.
        see("الليلة ١٥ من ذو الحجة")
        see("بدر ، مضيء ٩٩٫٧٪ ، يبعد ٣٥٧٬٠٠٠ كم") // the board gives the distance to the kilometre: ٣٥٦٬٩٧٩
        see("القمر الآن في الشرق")
        see("ارتفاعه ٥٥° فوق الأفق")
        listOf("يشرق", "٤:٤٩ م", "الشمال الشرقي ، ٥٧°").forEach(::see)
        // A moment is told as a clock shows it, its seconds dropped. The moon is highest at 12:24:53: the board
        // says ١٢:٢٥ there, the one time on this page it rounds up.
        listOf("أعلاه", "١٢:٢٤ ص", "٨٥°").forEach(::see)
        listOf("يغرب", "٧:٥٨ ص", "الشمال الغربي ، ٣٠٢°").forEach(::see)
        // The doors, each with the line the board gives it.
        listOf("القمر والشمس", "أشرق قبل غروب الشمس بـ ٤٨ دقيقة").forEach(::see)
        listOf("لماذا يتغيّر", "القمر بين الشمس والنجوم").forEach(::see)
        listOf("الشهر", "ذو الحجة ، ٣٠ ليلة").forEach(::see)
        listOf("الهلال القادم", "محرم ، مساء الجمعة ٨ يناير").forEach(::see)
        listOf("لحظات مميزة", "بدر الشتاء الليلة ، وأقرب بدر في السنة").forEach(::see)
        see("غيّر المدينة")
        gone(CHOOSE)

        back()
        see(QURAN)
        see("الليلة ١٥ من ذو الحجة")
    }

    @Test
    fun the_month_is_the_boards_month_night_by_night() {
        chooseAmman()
        tap("الشهر")
        // H5: ذو الحجة, thirty nights, opened on tonight.
        see("ذو الحجة")
        see("٣٠ ليلة")
        // The five named nights, as a screen reader hears each: where the board puts them.
        listOf(
            "الليلة ١ ، الهلال",
            "الليلة ٨ ، التربيع",
            "الليلة ١٥ ، البدر",
            "الليلة ٢٢ ، التربيع",
            "الليلة ٣٠ ، المحاق",
        )
            .forEach(::see)
        see("الليلة ١٤")
        see("بدأت مع غروب الأربعاء ٢٣ ديسمبر ، ٥:٣٧ م")
        listOf("يشرق ٤:٤٩ م", "يغرب ٧:٥٨ ص", "مضيء ١٠٠٪").forEach(::see)
        see(
            "العدّ بحساب القمر في عمّان: الليلة ١ أول مساء يغرب فيه القمر بعد الشمس. " +
                "واسم الشهر بترتيبه في السنة ، لا بالتقويم الهجري.",
        )
        // The last night: the moon is never up in its dark hours.
        compose.onNode(hasContentDescription("الليلة ٣٠ ، المحاق")).performClick()
        see("لا يُرى القمر هذه الليلة")
        see("تبدأ مع غروب الخميس ٧ يناير ، ٥:٤٧ م")
        // The arrows: the month after is محرم, and the month before brings ذو الحجة back with tonight chosen.
        compose.onNode(hasContentDescription("الشهر التالي")).performClick()
        see("محرم")
        see("الليلة ١ ، الهلال")
        see("تبدأ مع غروب الجمعة ٨ يناير ، ٥:٤٨ م")
        compose.onNode(hasContentDescription("الشهر السابق")).performClick()
        see("الليلة ١٥ ، البدر")
        back()
        see("غيّر المدينة")
    }

    @Test
    fun the_next_crescent_is_the_boards_evening_fact_by_fact() {
        chooseAmman()
        tap("الهلال القادم")
        // H6.
        see("هلال محرم")
        see("مساء الجمعة ٨ يناير ، بعد ١٦ ليلة")
        see("الأفق الغربي عند غروب الشمس ، ٥:٤٨ م")
        listOf("تغرب الشمس", "٥:٤٨ م").forEach(::see)
        listOf("يغرب القمر", "٦:١٩ م").forEach(::see)
        listOf("يبقى بعد الشمس", "٣١ دقيقة").forEach(::see)
        listOf("ارتفاعه عند الغروب", "٤٫٨°").forEach(::see)
        listOf("على يسار مغرب الشمس", "٥٫٧°").forEach(::see)
        listOf("مضيء ، وعمره", "٠٫٦٪ ، ١٨ ساعة").forEach(::see)
        see("هلال رقيق ومنخفض ، قد لا تراه العين هذا المساء. مساء السبت ٩ يناير يبقى ١ س و٢٨ د وارتفاعه ١٥°.")
        see(
            "مساء الخميس ٧ يناير يغرب القمر قبل الشمس بـ ٢٦ دقيقة ، فلا هلال. " +
                "الليلة ١ عندنا أول مساء يغرب فيه القمر بعد الشمس.",
        )
        back()
        see("غيّر المدينة")
    }

    @Test
    fun the_moon_with_the_sun_is_the_boards_evening_sentence_by_sentence() {
        chooseAmman()
        tap("القمر والشمس")
        // H8.
        see("متى يظهر كلٌّ منهما")
        see("أشرق القمر قبل غروب الشمس بـ ٤٨ دقيقة ، ويبقى الليل كله. ليلة الغد يشرق بعد الغروب بـ ٢٤ دقيقة.")
        see("من أين يأتيان وإلى أين")
        see("السماء من فوق: الدائرة هي الأفق ، ووسطها ما فوق رأسك.")
        // Tonight is the winter full moon's night, and it passes 85° high over Amman: the designer's sentence.
        see(
            "بدر الشتاء يمشي في طريق شمس الصيف: يشرق من الشمال الشرقي ويمرّ فوق رأسك. " +
                "وشمس اليوم تبقى منخفضة في الجنوب.",
        )
        // The numbers side by side as the board has them, each row said whole.
        see("يشرق من ، القمر ٥٧° ، الشمس ١١٧°")
        see("أعلى ارتفاع ، القمر ٨٥° ، الشمس ٣٥°")
        see("يغرب في ، القمر ٣٠٢° ، الشمس ٢٤٣°")
        see("يصعد مائلًا عن الأفق ، القمر ٥٤° ، الشمس ٥٥°")
        // The week's delays, bar by bar, tonight's among them.
        see("كل ليلة يتأخر شروقه")
        see("بالدقائق ، في ليالي ذو الحجة ١٣ إلى ١٩")
        listOf(13 to 43, 14 to 53, 15 to 64, 16 to 72, 17 to 76, 18 to 74, 19 to 71).forEach { (night, minutes) ->
            see("الليلة ${eastern(night)} ، ${eastern(minutes)} دقيقة")
        }
        // The week of the autumn full moon, around the evening of its date.
        see("في أسبوع بدر الحصاد ، سبتمبر ٢٠٢٧")
        listOf(14 to 27, 15 to 26, 16 to 26, 17 to 28, 18 to 30, 19 to 35, 20 to 40).forEach { (night, minutes) ->
            see("الليلة ${eastern(night)} ، ${eastern(minutes)} دقيقة")
        }
        see(
            "في الخريف يتأخر ٢٦ دقيقة فقط ، فيشرق القمر قريبًا من غروب الشمس ٣ ليالٍ متتالية. " +
                "مساء الخميس ١٦ سبتمبر ٢٠٢٧ يشرق ٦:٤٣ م ، بعد الغروب بدقيقتين.",
        )
        back()
        see("غيّر المدينة")
    }

    @Test
    fun the_guide_points_at_the_moon_in_words_on_a_phone_with_no_compass() {
        chooseAmman()
        tap("دلّني")
        // H7, on the test's phone, which has no compass: the board's direction and height, and no arrow to follow.
        see("أين القمر الآن")
        see("٩:٤١ م ، عمّان")
        see("في الشرق ، ٨٧°")
        see("ارتفاعه ٥٥°")
        see("ارفع نظرك أكثر من نصف المسافة بين الأفق وما فوق رأسك.")
        see("السهم يتبع بوصلة هاتفك. إن لم تكن فيه بوصلة ، نكتفي بالاتجاه بالكلمات.")
        gone("استدر حتى يصير السهم أمامك")
        back()
        see("غيّر المدينة")
    }

    @Test
    fun why_it_changes_is_drawn_from_the_boards_evening() {
        chooseAmman()
        tap("لماذا يتغيّر")
        // H9.
        see("كما يُرى من فوق")
        see("نصف القمر مضيء دائمًا ، وهو الذي يواجه الشمس. الليلة القمر مقابل الشمس ، فنرى نصفه المضيء كله.")
        see("طريقه بين النجوم")
        see(
            "القمر الليلة في الثور ، قرب نجم قرن الثور (٦°). والشمس في القوس. " +
                "كلما ابتعد القمر عن الشمس على هذا الطريق رأينا منه أكثر.",
        )
        listOf("يقطع القمر كل يوم", "١٣° نحو الشرق").forEach(::see)
        listOf("فيتأخر شروقه كل ليلة", "١ س و٤ د الليلة").forEach(::see)
        listOf("ويعود إلى الشمس كل", "٢٩ أو ٣٠ ليلة").forEach(::see)
        listOf("والشمس تقطع الطريق في", "سنة").forEach(::see)
        see("النقط نجوم لامعة قرب الطريق. الأسماء كما يعرفها الناس ، والحدود حدود السماء المتفق عليها.")
        back()
        see("غيّر المدينة")
    }

    @Test
    fun the_notable_moments_are_the_boards_and_the_ones_it_had_no_room_for() {
        chooseAmman()
        tap("لحظات مميزة")
        // H10. The page's own name is on its bar and on the door under it; its line says what the list is.
        see("ما يُرى من مدينتك ، القادم منها")
        listOf("بدر الشتاء ، وأقرب بدر في السنة", "الليلة ، يكتمل ٤:٢٨ ص").forEach(::see)
        // The board gives distances to the kilometre (٣٥٦٬٧٢٩, ٤٠٥٬٩٦٨); the page to the nearest hundred.
        see("أقرب بدر إلى أقصر نهار ، يبعد ٣٥٦٬٧٠٠ كم")
        // The engine finds the meeting at 9:49; the board has 9:51.
        listOf("القمر قرب المشتري", "الأحد ٢٧ ديسمبر ، ٩:٤٩ م", "بينهما ٢٫٩°").forEach(::see)
        listOf("الأحد ٢٤ يناير ، ١:٢١ ص", "بينهما ١٫٦°").forEach(::see)
        listOf("أبعد بدر", "الأحد ١٨ يوليو ٢٠٢٧", "يبعد ٤٠٦٬٠٠٠ كم").forEach(::see)
        listOf("كسوف الشمس", "الاثنين ٢ أغسطس ٢٠٢٧ ، ذروته ١:٠١ م").forEach(::see)
        // The eclipse begins at 11:42:01 by the engine; the board has 11:41.
        see("جزئي من عمّان ، يُحجب ٧٨٪ من قرصها ، من ١١:٤٢ ص إلى ٢:١٨ م")
        listOf("بدر الحصاد", "الخميس ١٦ سبتمبر ٢٠٢٧").forEach(::see)
        see("أقرب بدر إلى أول الخريف ، يشرق قريبًا من الغروب ليالي متتالية")
        // More than twelve months ahead, and listed all the same: the next eclipse of the moon.
        listOf("خسوف القمر", "الأربعاء ١٢ يناير ٢٠٢٨ ، ذروته ٧:١٣ ص").forEach(::see)
        see("جزئي ، من ٦:٤٣ ص إلى ٧:٤٢ ص ، والقمر يغرب")
        // What the board had no room for: the closest full moon of the next year, and other meetings.
        listOf("أقرب بدر", "الجمعة ٢٢ يناير", "القمر قرب عطارد", "القمر قرب الزهرة").forEach(::see)
        back()
        see("غيّر المدينة")
    }

    @Test
    fun another_city_is_found_by_typing_and_is_the_one_kept() {
        openTheMoon()
        tap(CHOOSE)
        tap("عمّان")
        tap("غيّر المدينة")
        compose.onNode(hasSetTextAction()).performTextInput("مكة المكرمة")
        // The country is named as the city list names it.
        tap("المملكة العربية السعودية")
        gone("مدينتك")
        see("مكة المكرمة")
        // Mecca's own evening: the same night of the same month, and its own times.
        see("الليلة ١٥ من ذو الحجة")
        gone("٤:٤٩ م")
        val kept = runBlocking { GlobalContext.get().get<CityChoice>().city.first() }
        assertEquals("مكة المكرمة", kept?.name)
        assertEquals("Asia/Riyadh", kept?.timeZone)
    }

    @Test
    fun a_name_the_list_does_not_have_says_so_and_back_closes_the_sheet_first() {
        openTheMoon()
        tap(CHOOSE)
        compose.onNode(hasSetTextAction()).performTextInput("قققققق")
        see("لم نجد مدينة بهذا الاسم")
        back()
        gone("مدينتك")
        see(CHOOSE)
        back()
        see(QURAN)
    }

    // ---- The reminders

    @Test
    fun the_three_reminders_say_the_designers_words_with_the_engines_numbers() {
        chooseAmman()
        compose.onNode(hasContentDescription("نبّهني")).performClick()
        see("كلها متوقفة حتى تشغّلها.")
        assertEquals("nothing is set before something is turned on", emptyList<Reminder>(), set.all)

        tap("ليلة الهلال")
        waitFor { set.all.count { it.id.startsWith("crescent-") } == 12 }
        assertEquals("the kind, as the phone's settings list it", "القمر", set.channel?.name)
        // The board's own reminder of the first night: at the sunset of Friday 8 January, 5:48.
        val crescent = set.all.first()
        assertEquals("الليلة ١ من محرم", crescent.title)
        assertEquals("يغرب القمر ٦:١٩ م ، بعد الشمس بـ ٣١ دقيقة.", crescent.text)
        assertEquals("2027-01-08T14:48", crescent.at.toString().take(16))

        tap("البدر")
        waitFor { set.all.any { it.id.startsWith("full-") } }
        // Tonight's full moon began at a sunset that has passed: the first to come is the next month's. That moon
        // is full at midday on Friday 22 January, in the night that begins at Thursday's sunset, 5:59; it rose
        // before that sunset.
        val fullMoon = set.all.first { it.id.startsWith("full-") }
        assertEquals("الليلة بدر", fullMoon.title)
        assertEquals("أشرق القمر ٤:٤٦ م من الشمال الشرقي.", fullMoon.text)
        assertEquals("2027-01-21T14:59", fullMoon.at.toString().take(16))

        tap("الخسوف والكسوف")
        waitFor { set.all.any { it.id.startsWith("eclipse-") } }
        // The board's eclipse of the sun, an hour before it begins (the engine has it begin at 11:42; the board 11:41).
        val eclipse = set.all.first { it.id.startsWith("eclipse-") }
        assertEquals("كسوف الشمس اليوم", eclipse.title)
        assertEquals("جزئي من عمّان. يبدأ ١١:٤٢ ص ، وذروته ١:٠١ م.", eclipse.text)
        assertEquals("2027-08-02T07:42", eclipse.at.toString().take(16))
        assertEquals(set.all.sortedBy { it.at }.map { it.id }.toSet(), set.all.map { it.id }.toSet())

        // Turned off again, its reminders are taken back.
        tap("البدر")
        waitFor { set.all.none { it.id.startsWith("full-") } }
        assertEquals(12, set.all.count { it.id.startsWith("crescent-") })
    }

    @Test
    fun the_crescents_switch_and_a_moments_bell_set_their_reminders() {
        chooseAmman()
        tap("الهلال القادم")
        see("هلال محرم")
        compose.onNodeWithText("نبّهني ليلة الهلال").performScrollTo().performClick()
        waitFor { set.all.count { it.id.startsWith("crescent-") } == 12 }
        assertEquals("الليلة ١ من محرم", set.all.first().title)
        back()

        tap("لحظات مميزة")
        see("ما يُرى من مدينتك ، القادم منها")
        // Tonight's page has gone: while one page fades into another, a press can land on the one that is leaving.
        gone("غيّر المدينة")
        // The first of the two meetings with Jupiter: its bell sets a reminder that says the row's own words,
        // at the sunset that begins its night.
        see("القمر قرب المشتري")
        compose.onAllNodesWithText("القمر قرب المشتري")[0].performClick()
        waitFor { set.all.any { it.id.startsWith("moment-") } }
        val jupiter = set.all.first { it.id.startsWith("moment-") }
        assertEquals("القمر قرب المشتري", jupiter.title)
        assertEquals("الأحد ٢٧ ديسمبر ، ٩:٤٩ م ، بينهما ٢٫٩°", jupiter.text)
        assertEquals("2026-12-27T14:3", jupiter.at.toString().take(15))
        // Pressed again, the bell is off and its reminder is taken back. The reminder is in the phone's store a moment
        // before the row knows its bell is on, and a press in that moment sets it again instead of taking it back.
        // Letting the screen go idle was not enough (it failed three more times on 25 December 2026, on a loaded
        // machine): the journey waits, as a person would, until the row itself says its bell is on.
        val bellOn = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "مفعّل")
        compose.waitUntil(WAIT) { compose.onAllNodes(bellOn).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodesWithText("القمر قرب المشتري")[0].performClick()
        waitFor { set.all.none { it.id.startsWith("moment-") } }
    }

    @Test
    fun the_settings_open_the_moons_reminders_over_its_page() {
        tap("حسابي")
        tap("الإعدادات")
        // The moon's row says how the month is counted and that nothing reminds yet; it opens the Moon's settings.
        see("بداية الشهر من الهلال ، التنبيهات متوقفة")
        tap("القمر")
        see("التنبيهات")
        compose.onNode(hasText(REMINDERS_ROW)).performScrollTo().performClick()
        see("نبّهني")
        see("كلها متوقفة حتى تشغّلها.")
        // No city is chosen yet: the sheet says the reminders come once one is.
        see("تصلك بعد أن تختار مدينتك.")
        tap("البدر")
        waitFor {
            val settings = GlobalContext.get().get<MoonReminderSettings>()
            runBlocking { settings.choices.first() }.kinds.isNotEmpty()
        }
        assertEquals("nothing can be set without a city", emptyList<Reminder>(), set.all)

        // Back closes the sheet, then leaves tonight's page for the Moon's settings, then for الإعدادات, whose row
        // now says that the moon reminds.
        back()
        back()
        see(REMINDERS_ROW)
        back()
        see("بداية الشهر من الهلال ، التنبيهات مفعّلة")
    }

    // ---- The month counted from the full moon

    @Test
    fun counting_from_the_full_moon_renumbers_the_nights_and_leaves_the_sky_as_it_is() {
        chooseAmman()
        see("الليلة ١٥ من ذو الحجة")
        back()
        see(QURAN)

        tap("حسابي")
        tap("الإعدادات")
        tap("القمر")
        see("بداية الشهر")
        // The names are by their order in the year, and the page says they are not the calendar.
        see("اسم الشهر بترتيبه في السنة: الشهر الثاني عشر ذو الحجة. وليس هذا التقويم الهجري.")
        val same = "أوقات القمر نفسها لا تتغير ، العدّ وحده يتغير."
        see("الليلة ١ أول مساء يغرب فيه القمر بعد الشمس. $same")
        tap("من البدر")
        see("الليلة ١ أول ليلة بعد اكتمال القمر. $same")
        back()
        see("بداية الشهر من البدر", substring = true)
        back()
        back()

        // The moon was last fullest on 24 November, just after sunset: night 1 began on the evening of the 25th,
        // and tonight is the twenty-ninth, the last, of the month that full moon was in.
        see(QURAN)
        see("الليلة ٢٩ من ذو الحجة")
        openTheMoon()
        see("الليلة ٢٩ من ذو الحجة")
        // The sky is the same: the phase, the rise, the highest, the set.
        see("بدر ، مضيء ٩٩٫٧٪ ، يبعد ٣٥٧٬٠٠٠ كم")
        listOf("٤:٤٩ م", "١٢:٢٤ ص", "٧:٥٨ ص").forEach(::see)
        see("أشرق قبل غروب الشمس بـ ٤٨ دقيقة")
        see("ذو الحجة ، ٢٩ ليلة")
        see("محرم ، مساء الجمعة ٨ يناير")

        tap("الشهر")
        see("٢٩ ليلة")
        // The fullest moon is in the last night; the dark moon and the crescent are in the middle.
        see("الليلة ٢٩ ، البدر")
        see("الليلة ١٤ ، المحاق")
        see("الليلة ١٥ ، الهلال")
        see("العدّ من البدر في عمّان: الليلة ١ أول ليلة بعد اكتمال القمر.", substring = true)
        see("واسم الشهر بترتيبه في السنة ، لا بالتقويم الهجري.", substring = true)
        back()

        tap("الهلال القادم")
        see("هلال محرم")
        see("مساء الجمعة ٨ يناير ، بعد ١٦ ليلة")
        see("الهلال أول مساء يغرب فيه القمر بعد الشمس.", substring = true)
        back()

        // The crescent's reminder names the crescent, since its evening is no longer night 1.
        compose.onNode(hasContentDescription("نبّهني")).performClick()
        tap("ليلة الهلال")
        waitFor { set.all.count { it.id.startsWith("crescent-") } == 12 }
        assertEquals("هلال محرم الليلة", set.all.first().title)
        assertEquals("يغرب القمر ٦:١٩ م ، بعد الشمس بـ ٣١ دقيقة.", set.all.first().text)
        back()
        back()

        // Back to the app's own count, this time from the Moon itself. Everything is as it was, and the reminder
        // is worded as before.
        countFromTheCrescentByTheMonthsOwnRow()
        see("الليلة ١٥ من ذو الحجة")
        waitFor { set.all.firstOrNull()?.title == "الليلة ١ من محرم" }
    }

    /**
     * From the main page, with the month counted from the full moon: the month's page says how it is counted under
     * its line about the count, and that row opens the same page of settings الإعدادات opens. The crescent is chosen
     * there, and Back walks out to the main page the way it came in.
     */
    private fun countFromTheCrescentByTheMonthsOwnRow() {
        openTheMoon()
        tap("الشهر")
        see("الليلة ٢٩ ، البدر")
        compose.onNode(hasText(MONTH_START) and hasText("من البدر")).performScrollTo().performClick()
        see("اسم الشهر بترتيبه في السنة: الشهر الثاني عشر ذو الحجة. وليس هذا التقويم الهجري.")
        tap("من الهلال")
        // Back is the month's page, counted anew: tonight is the fifteenth again, and the row says the crescent.
        back()
        see("الليلة ١٥ ، البدر")
        compose.onNode(hasText(MONTH_START) and hasText("من الهلال")).assertExists()
        back()
        see("الليلة ١٥ من ذو الحجة")
        back()
    }

    private fun waitFor(condition: () -> Boolean) = compose.until(WAIT, condition)

    private fun chooseAmman() {
        openTheMoon()
        tap(CHOOSE)
        tap("عمّان")
        see("غيّر المدينة")
    }

    private fun openTheMoon() {
        compose.waitUntil(WAIT) {
            compose.onAllNodes(hasContentDescription("القمر", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNode(hasContentDescription("القمر", substring = true)).performClick()
        see("يبعد", substring = true)
    }

    private fun tap(text: String) {
        see(text)
        compose.onNodeWithText(text).performClick()
    }

    private fun see(text: String, substring: Boolean = false) {
        compose.waitUntil(WAIT) {
            compose.onAllNodes(
                hasText(text, substring) or hasContentDescription(text),
            ).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun gone(text: String) {
        compose.waitUntil(WAIT) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty() }
    }

    /** A number in the digits the app writes. */
    private fun eastern(number: Int): String = number.toString().map { '٠' + (it - '0') }.joinToString("")

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private companion object {
        const val MOON = "moon"
        const val SILENT = "تنبيهات القمر لا تصلك"
        const val QURAN = "قُرآن"
        const val CHOOSE = "اختر مدينتك لترى الشروق والغروب"

        /** The row of the moon's reminders on the Moon's page of settings, by its line: its name is the page's too. */
        const val REMINDERS_ROW = "ليلة الهلال ، والبدر ، والخسوف والكسوف"

        /** The row of the month's page that opens the Moon's settings. */
        const val MONTH_START = "بداية الشهر"
        const val WAIT = 10_000L
    }
}
