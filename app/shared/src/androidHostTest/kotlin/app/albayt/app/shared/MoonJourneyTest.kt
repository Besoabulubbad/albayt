package app.albayt.app.shared

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.common.AppClock
import app.albayt.core.domain.CityChoice
import app.albayt.core.domain.PrepareQuran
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

    @Before
    fun open() {
        val app = RuntimeEnvironment.getApplication()
        startKoin {
            modules(
                appModules + module {
                    single<Context> { app }
                    single<AppClock> { evening }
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
        see("الليلة ١٥ من رجب")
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
        listOf("الشهر", "رجب ، ٣٠ ليلة").forEach(::see)
        listOf("الهلال القادم", "شعبان ، مساء الجمعة ٨ يناير").forEach(::see)
        listOf("لحظات مميزة", "بدر الشتاء الليلة ، وأقرب بدر في السنة").forEach(::see)
        see("غيّر المدينة")
        gone(CHOOSE)

        back()
        see(QURAN)
        see("الليلة ١٥ من رجب")
    }

    @Test
    fun the_month_is_the_boards_month_night_by_night() {
        chooseAmman()
        tap("الشهر")
        // H5: رجب, thirty nights, opened on tonight.
        see("رجب")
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
                "وقد يختلف يومًا عن التقويم الرسمي.",
        )
        // The last night: the moon is never up in its dark hours.
        compose.onNode(hasContentDescription("الليلة ٣٠ ، المحاق")).performClick()
        see("لا يُرى القمر هذه الليلة")
        see("تبدأ مع غروب الخميس ٧ يناير ، ٥:٤٧ م")
        // The arrows: the month after is شعبان, and the month before brings رجب back with tonight chosen.
        compose.onNode(hasContentDescription("الشهر التالي")).performClick()
        see("شعبان")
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
        see("هلال شعبان")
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
        see("بالدقائق ، في ليالي رجب ١٣ إلى ١٩")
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
        see("الليلة ١٥ من رجب")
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
        const val QURAN = "قُرآن"
        const val CHOOSE = "اختر مدينتك لترى الشروق والغروب"
        const val WAIT = 10_000L
    }
}
