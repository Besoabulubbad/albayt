package app.albayt.app.shared.outside

import android.app.Activity
import android.appwidget.AppWidgetProvider
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import app.albayt.app.shared.appModules
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.widget.WidgetColour
import app.albayt.core.designsystem.widget.WidgetLook
import app.albayt.core.designsystem.widget.WidgetText
import app.albayt.core.testing.HeardRules
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The settings of one widget (docs/specs/screens/outside.md): what each offers, and what is chosen by a press. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetSettingsTest {

    @get:Rule
    val compose = createComposeRule()

    private var choice by mutableStateOf(WidgetChoice())
    private var done = 0

    private class Any : AppWidgetProvider()

    @Before
    fun aPhone() {
        startKoin {
            modules(appModules + homeWidgetsModule + module { single<Context> { RuntimeEnvironment.getApplication() } })
        }
        val parts = HomeWidgetParts(
            HomeWidget.entries.associateWith { Any::class.java },
            window = Activity::class.java,
            settings = Activity::class.java,
        )
        HomeWidgets.started(RuntimeEnvironment.getApplication(), parts)
    }

    @After
    fun away() = stopKoin()

    private fun open(widget: HomeWidget) {
        compose.setContent {
            AppTheme { WidgetSettings(widget, id = 1, choice, onChoose = { choice = it }, onDone = { done++ }) }
        }
        assertEquals(emptyList(), HeardRules.broken(compose), "as a screen reader meets it")
    }

    private fun press(words: String) = compose.onNodeWithText(words).performScrollTo().performClick()

    private fun clear(step: Int) {
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { set -> assertTrue(set(step.toFloat())) }
    }

    @Test
    fun the_radio_s_reciter_colour_ground_and_text() {
        open(HomeWidget.Radio)
        compose.onNodeWithText("علي جابر").assertIsDisplayed()
        press("ورقي")
        press("أكبر")
        clear(step = 2)
        compose.runOnIdle {
            assertEquals(WidgetLook(WidgetColour.Paper, clear = 40, text = WidgetText.Largest), choice.look)
        }
        compose.onNodeWithText("٤٠٪").assertExists()
        assertEquals(0, done, "nothing is kept before «تم»")
        compose.onNodeWithText("تم").performClick()
        compose.runOnIdle { assertEquals(1, done) }
    }

    @Test
    fun the_moon_s_stars_and_no_colour() {
        open(HomeWidget.Moon)
        compose.onNodeWithText("اللون").assertDoesNotExist()
        press("النجوم حول القمر")
        compose.runOnIdle { assertEquals(false, choice.extra) }
    }

    @Test
    fun quran_s_day_can_be_hidden() {
        open(HomeWidget.Quran)
        press("تلاوة اليوم")
        compose.runOnIdle { assertEquals(false, choice.extra) }
        compose.onNodeWithText("القارئ").assertDoesNotExist()
    }

    /** The choices scroll under the button that ends them, which stays in sight. */
    @Test
    @Config(qualifiers = "w320dp-h480dp-xhdpi", fontScale = 2f)
    fun the_least_phone_at_the_largest_text_reaches_everything() {
        open(HomeWidget.Radio)
        press("من خلفيتك")
        press("كبير")
        compose.onNodeWithText("تم").assertIsDisplayed().performClick()
        compose.runOnIdle {
            assertEquals(WidgetLook(WidgetColour.Wallpaper, text = WidgetText.Large), choice.look)
            assertEquals(1, done)
        }
    }
}
