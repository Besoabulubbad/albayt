package app.albayt.app.shared

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.Appearance
import app.albayt.core.domain.PrepareQuran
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
    fun the_app_opens_on_the_main_page_and_has_no_tabs() {
        listOf(APP, QURAN, "ذِكر", "ضِياء", "فُرقان", ACCOUNT).forEach(::see)
        listOf("الإعدادات", "المجتمع", "الذكر").forEach(::gone)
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
        tap("الإعدادات")
        listOf("المظهر", "حجم الخط", "التحديث").forEach(::see)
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
    fun the_look_chosen_in_the_settings_is_kept_on_the_device() {
        tap(ACCOUNT)
        tap("الإعدادات")
        tap("داكن")
        val settings = GlobalContext.get().get<AppSettings>()
        compose.waitUntil(WAIT) { runBlocking { settings.look.first().appearance } == Appearance.Dark }
        tap("حسب الجهاز")
        compose.waitUntil(WAIT) { runBlocking { settings.look.first().appearance } == Appearance.System }
    }

    @Test
    fun a_closed_place_says_soon_and_stays_on_the_main_page() {
        gone(SOON)
        tap("ضِياء")
        see(SOON)
        see(QURAN)
    }

    @Test
    fun dhikr_opens_from_the_main_page_then_the_radios_own_page_and_back_walks_home_step_by_step() {
        // The main page's row is open: a tap opens the page, and nothing says «قريبًا» on the way.
        tap("ذِكر")
        see(DHIKR_PAGE)
        listOf("تلاوة اليوم", "القرآن", "علي جابر", "اضغط للاستماع").forEach(::see)
        gone(QURAN)
        // «قريبًا» is the word of «تلاوة اليوم» alone: once on the page, and no line of confirmation.
        compose.waitUntil(WAIT) { compose.onAllNodesWithText(SOON).fetchSemanticsNodes().size == 1 }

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

        /** The title of ذِكر's own page; the main page's row is «ذِكر». */
        const val DHIKR_PAGE = "الذكر"
        const val RADIO_PAGE = "إذاعة القرآن"
        const val WAIT = 10_000L
    }
}
