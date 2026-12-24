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
        listOf("أعلاه", "١٢:٢٥ ص", "٨٥°").forEach(::see)
        // The moon sets at 7:58:50, which is ٧:٥٩ to the nearest minute; the board cuts it to ٧:٥٨.
        listOf("يغرب", "٧:٥٩ ص", "الشمال الغربي ، ٣٠٢°").forEach(::see)
        see("غيّر المدينة")
        gone(CHOOSE)

        back()
        see(QURAN)
        see("الليلة ١٥ من رجب")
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
