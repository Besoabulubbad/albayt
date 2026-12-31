package app.albayt.app.shared

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.Appearance
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.model.TextForm
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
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
import kotlin.test.assertEquals

/**
 * The app as a person walks it (design v10, brief §4): it opens on the main page with no tab bar, every built place
 * is reached from there, and Back walks out the way it came in. The real shell over the real Quran.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // the frame of the Mushaf's first page is drawn into a picture
class NavigationJourneyTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun open() {
        val app = RuntimeEnvironment.getApplication()
        startKoin { modules(appModules + module { single<Context> { app } }) }
        // The shell asks for the page fonts at its start. The work is taken, with the app's own workers, and held:
        // nothing is fetched while the journey walks.
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        compose.setContent { App() }
        // The app prepares القرآن behind its first screen; here it is waited for, however slow the machine.
        runBlocking { GlobalContext.get().get<PrepareQuran>()() }
    }

    @After
    fun close() = stopKoin()

    @Test
    fun the_app_opens_on_the_main_page_with_its_two_places_and_has_no_tabs() {
        listOf(APP, QURAN, "ذِكر", ACCOUNT).forEach(::see)
        // ضِياء and فُرقان left the main page (the owner, 25 December 2026), and nothing on it is closed.
        listOf("ضِياء", "فُرقان", SOON, "الإعدادات", "المجتمع", "الذكر").forEach(::gone)
    }

    @Test
    fun every_built_place_is_reached_and_back_walks_out_the_way_it_came_in() {
        tap(QURAN)
        see(FIRST_SURAH)

        // «التنزيلات» is a row of the index's ⋮ menu.
        compose.onNodeWithContentDescription(MENU).performClick()
        tap(DOWNLOADS)
        see("صفحات المصحف")
        back()
        see(FIRST_SURAH)
        gone(DOWNLOADS)

        tap(SEARCH)
        see("بحث متقدم")
        back()
        see(FIRST_SURAH)

        tap(FIRST_SURAH)
        // The test phone is on mobile data, so the reader asks once about the Mushaf's own fonts. This answer
        // fetches nothing.
        tap("على Wi-Fi فقط")
        gone("على Wi-Fi فقط")
        see("الصفحة ١")
        // From the reader the search opens on top of it, and back returns to the page. The reader's top bar leaves 4
        // seconds after the last touch (ReaderJourneyTest): the search is pressed before that.
        compose.onNodeWithContentDescription("ابحث").performClick()
        see("بحث متقدم")
        back()
        see("الصفحة ١")
        // The reader's bar has no way to the index of its own (Q2): Back leaves the reader the way it was entered.
        back()
        see(FIRST_SURAH)
        // The index says «الصفحة ١» too, of its first surah; the end of the page bar is the reader's alone.
        gone("من ٦٠٤")

        back()
        see(ACCOUNT)
        gone(FIRST_SURAH)
    }

    @Test
    fun حسابي_leads_to_the_settings_and_to_the_sources_and_back_walks_out() {
        tap(ACCOUNT)
        see("عن البيت")
        tap(SETTINGS)
        // الإعدادات is a short list: a row for each place's settings, then the privacy and the update.
        listOf(LOOK, TEXT_FORM, "القمر", RADIO, "الخصوصية", "ما نحفظه عنك", "التحديث").forEach(::see)
        back()

        tap("عن البيت")
        see("بيت هادئ للقرآن والذكر. غير ربحي ، بلا إعلانات.")
        tap("مصادر النص والصوت")
        see("نص القرآن ، وبيانات السور والأجزاء")
        back()
        see("مصادر النص والصوت")
        back()
        see("الإعدادات")
        back()
        see(QURAN)
    }

    @Test
    fun each_row_of_the_settings_opens_its_own_page_and_then_says_what_was_chosen_there() {
        tap(ACCOUNT)
        tap(SETTINGS)
        // Each row says where its settings stand, in words: here, as the app starts.
        listOf("حسب الجهاز ، حجم الخط ١٠٠٪", "رسم المصحف", "بداية الشهر من الهلال ، التنبيهات متوقفة").forEach(::see)

        tap(LOOK)
        see("يُضاف إلى حجم الخط في هاتفك ، حتى ٢٠٠٪. صفحة المصحف تبقى كما طُبعت.")
        tap("داكن")
        back()
        see("داكن ، حجم الخط ١٠٠٪")

        tap(TEXT_FORM)
        see(TEXT_FORM_NOTE)
        tap("نص مشكول")
        back()
        gone(TEXT_FORM_NOTE)
        see("نص مشكول")

        tap("القمر")
        see("اسم الشهر بترتيبه في السنة: الشهر الثاني عشر ذو الحجة. وليس هذا التقويم الهجري.")
        tap("من البدر")
        back()
        see("بداية الشهر من البدر ، التنبيهات متوقفة")

        // Back walks out the way it came in: الإعدادات, then حسابي, then the main page.
        back()
        see("عن البيت")
        back()
        see(QURAN)
    }

    @Test
    fun the_radios_row_of_the_settings_opens_the_radios_page_with_its_settings_over_it_and_says_what_was_chosen() {
        tap(ACCOUNT)
        tap(SETTINGS)
        // As the app starts: no timer, and the radio does not start by itself.
        see(RADIO)
        see("مؤقت النوم مطفأ ، لا تبدأ عند فتح ذِكر")

        // The row opens the radio's own page with the sheet of its settings open over it: the same sheet its gear
        // opens, with the same controls.
        tap(RADIO)
        see(RADIO_SETTINGS)
        listOf("مطفأ", "١٥ د", "٣٠ د", "ساعة", AUTOPLAY, "تكمل آخر محطة").forEach(::see)
        // The page under the sheet is the radio's.
        listOf("إذاعة القرآن", "المحطة", "اضغط للاستماع").forEach(::see)
        tap("٣٠ د")
        tap(AUTOPLAY)

        // Back closes the sheet and leaves the person on the radio's page, where the timer's row says the choice.
        back()
        gone(AUTOPLAY)
        see("إذاعة القرآن")
        see("افتح السورة التي تُتلى")
        see("٣٠ د")

        // Back again returns to الإعدادات, whose row says what was chosen there. Nothing was started.
        back()
        see("الخصوصية")
        see("مؤقت النوم ٣٠ دقيقة ، تبدأ عند فتح ذِكر")
        gone("إذاعة القرآن")

        // Opened once more, the sheet is over the page again, with what was chosen; and Back walks all the way out.
        tap(RADIO)
        see(AUTOPLAY)
        back()
        back()
        see("الخصوصية")
        back()
        see("عن البيت")
        back()
        see(QURAN)
    }

    @Test
    fun the_index_menu_opens_the_same_page_of_how_verses_and_surah_names_are_shown() {
        tap(QURAN)
        see(FIRST_SURAH)
        compose.onNodeWithContentDescription(MENU).performClick()
        tap(TEXT_FORM)
        see(TEXT_FORM_NOTE)
        tap("نص بلا تشكيل")
        val settings = GlobalContext.get().get<AppSettings>()
        compose.until(WAIT) { runBlocking { settings.textForm.first() } == TextForm.Bare }
        // Back returns to the index, where it was opened from, with the menu closed behind it.
        back()
        see(FIRST_SURAH)
        gone(TEXT_FORM)
        back()

        // It is the one page of that setting: the row of الإعدادات says what was chosen from the index.
        tap(ACCOUNT)
        tap(SETTINGS)
        see("نص بلا تشكيل")
        tap(TEXT_FORM)
        see(TEXT_FORM_NOTE)
        back()
        see("الخصوصية")
    }

    @Test
    fun the_look_chosen_in_the_settings_is_kept_on_the_device() {
        tap(ACCOUNT)
        tap(SETTINGS)
        tap(LOOK)
        tap("داكن")
        val settings = GlobalContext.get().get<AppSettings>()
        compose.until(WAIT) { runBlocking { settings.look.first().appearance } == Appearance.Dark }
        tap("حسب الجهاز")
        compose.until(WAIT) { runBlocking { settings.look.first().appearance } == Appearance.System }
    }

    @Test
    fun dhikr_opens_from_the_main_page_then_the_radios_own_page_and_back_walks_home_step_by_step() {
        // The main page's row is open: a tap opens the page, and nothing says «قريبًا» on the way.
        tap("ذِكر")
        see(DHIKR_PAGE)
        listOf("تلاوة اليوم", "القرآن", "علي جابر", "اضغط للاستماع").forEach(::see)
        gone(QURAN)
        // «تلاوة اليوم» is built (ADR 0062): before the reading is begun its card says what it is, and nothing
        // on the page says «قريبًا».
        see("ثلاث تلاوات في اليوم ، حزب في كل تلاوة.")
        gone(SOON)

        // The words of the radio's card open the radio's own page. The card holds its dial in its middle, so it is
        // pressed as a screen reader presses it, by its own action.
        compose.onNode(hasText("القرآن") and hasText("علي جابر")).performSemanticsAction(SemanticsActions.OnClick)
        see(RADIO_PAGE)
        listOf("المحطة", "مؤقت النوم", "افتح السورة التي تُتلى").forEach(::see)
        gone(DHIKR_PAGE)

        back()
        see(DHIKR_PAGE)
        gone(RADIO_PAGE)
        back()
        see(QURAN)
        gone(DHIKR_PAGE)
    }

    /**
     * "The app says only what is true of its build" (ADR 0048). The app's own modules bind no service
     * (`AppModulesTest`), so nothing of an account shows anywhere: حسابي, «عن البيت», الإعدادات and «ما نحفظه عنك» are
     * the pages they were before accounts were built. `AccountJourneyTest` walks the same pages with the stand-in
     * bound, and finds on each what is held here to be absent.
     */
    @Test
    fun a_published_build_shows_nothing_of_an_account_on_any_page() {
        // The main page: the chip «حسابي», never the board's «دخول», and nobody's circle.
        see(ACCOUNT)
        compose.onNodeWithText(ACCOUNT).assertExists()
        absent("دخول")

        tap(ACCOUNT)
        // حسابي: the two rows it has had, and no way in, no head, no rules and no way out.
        see("المظهر ، حجم الخط ، التحديث")
        see("عن البيت")
        listOf("دخول", "قواعد البيت", "خروج", "عدّل", "صورتك", "ادخل لتسأل وتشارك").forEach(::absent)
        assertEquals(0, saying("رقم الحساب"), "no account's number")
        assertEquals(0, saying("في البيت منذ"), "no day of joining")

        tap("عن البيت")
        listOf("مصادر النص والصوت", "ما نحفظه عنك").forEach(::see)
        absent("قواعد البيت")
        back()

        tap(SETTINGS)
        // The privacy row's line names what is on the phone and what is counted, and no name or question.
        see("ما على هاتفك ، وما نعدّه")
        absent("اسمك ، ودورك ، وما نعدّه")
        // No row on top: «إدارة البيت» is an owner's and «الأدوار» a «مشرف أول»'s, and a build with no service has
        // neither (`OwnersPageJourneyTest` walks the pages behind them with the stand-in bound).
        listOf(
            "إدارة البيت",
            "الأدوار",
            "الأدوار ، ما هو مفتوح ، الإذاعة",
            "دور المشرف ، ودور القارئ",
        ).forEach(::absent)
        compose.onNodeWithText("ما نحفظه عنك").performScrollTo().performClick()
        see("على هاتفك")
        listOf("عندنا", "الاسم الذي يراه الناس", "رقم حسابك", "لا نعدّ استخدامك ، لأن لك دورًا في البيت.")
            .forEach(::absent)
    }

    /** Nothing on the page says [label], to an eye or to a screen reader. */
    private fun absent(label: String) {
        compose.waitForIdle()
        assertEquals(0, saying(label, whole = true), "«$label» is on the page")
    }

    /** How many things on the page say [words]: as their whole words, or [whole] false, anywhere in them. */
    private fun saying(words: String, whole: Boolean = false): Int = compose.onAllNodes(
        hasText(words, substring = !whole) or hasContentDescription(words, substring = !whole),
    ).fetchSemanticsNodes().size

    @Test
    fun the_moon_in_the_head_opens_the_moon_page_and_back_returns() {
        // The moon joins the head once it is computed.
        val moon = hasContentDescription("القمر", substring = true)
        compose.waitUntil(WAIT) { compose.onAllNodes(moon).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(moon).performClick()
        see("اختر مدينتك لترى الشروق والغروب")
        back()
        see(QURAN)
    }

    private fun tap(text: String) {
        see(text)
        compose.onNodeWithText(text).performClick()
    }

    private fun see(text: String) {
        compose.waitUntil(WAIT) {
            compose.onAllNodes(hasText(text) or hasContentDescription(text)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun gone(text: String) {
        compose.waitUntil(WAIT) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty() }
    }

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private companion object {
        const val APP = "البيت"
        const val ACCOUNT = "حسابي"
        const val QURAN = "قُرآن"
        const val FIRST_SURAH = "الفاتحة"
        const val MENU = "خيارات أخرى"
        const val DOWNLOADS = "التنزيلات"
        const val SEARCH = "ابحث ، أو اكتب سورة وآية"
        const val SOON = "قريبًا"
        const val SETTINGS = "الإعدادات"
        const val RADIO = "الإذاعة"
        const val RADIO_SETTINGS = "إعدادات الإذاعة"
        const val AUTOPLAY = "شغّلها عند فتح ذِكر"

        /** Two of the rows of الإعدادات, and the line that is on the second one's page alone. */
        const val LOOK = "المظهر"
        const val TEXT_FORM = "عرض الآيات وأسماء السور"
        const val TEXT_FORM_NOTE =
            "كيف تُعرض أسماء السور، والآيات في نتائج البحث وفي القوائم. صفحة المصحف تبقى كما طُبعت."

        /** The title of ذِكر's own page; the main page's row is «ذِكر». */
        const val DHIKR_PAGE = "الذكر"
        const val RADIO_PAGE = "إذاعة القرآن"
        const val WAIT = 10_000L
    }
}
