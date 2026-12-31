package app.albayt.feature.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.Density
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.model.AyahKey
import app.albayt.core.ui.ScreenState
import org.junit.Rule
import kotlin.test.assertTrue

/** The reciter's page laid out for real over a state a test gives it, and read from what a screen reader is told. */
abstract class ReciteScreenCheck {

    @get:Rule
    val compose = createComposeRule()

    protected val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    protected val asked = mutableListOf<ReciteIntent>()
    protected var phoneAsked = mutableListOf<String>()

    protected var state by mutableStateOf(ReciteUiState())
    protected var leaves by mutableStateOf(PhoneLeaves(PhoneLeave.Allowed))
    protected var before by mutableStateOf<Float?>(null)

    protected fun show(first: ReciteUiState, textScale: Float = 1f, still: Boolean = true) {
        state = first
        compose.setContent {
            AppTheme(reducedMotion = still) {
                Scaled(textScale) {
                    ReciteScreen(
                        state,
                        leaves,
                        PhoneAsks({ phoneAsked += "microphone" }, { phoneAsked += "network" }),
                        // What he presses: that a chat came in sight is no press.
                        { if ((it as? ReciteIntent.InChat)?.does !is ChatIntent.InSight) asked += it },
                        before = { before },
                        still = still,
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    @Composable
    protected fun Scaled(textScale: Float, content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, textScale), content = content)
    }

    protected fun live(live: RecitedLive, sheet: LeavingSheet? = null, pressed: AyahKey? = null) = ReciteUiState(
        title = TITLE,
        portion = hizb3,
        page = RecitePage.OnAir(live),
        mushaf = mushafOf(ScreenState.Content(LiveSamples.page22)).copy(pressed = pressed),
        sheet = sheet,
    )

    protected fun shows(words: String): Boolean =
        compose.onAllNodes(hasText(words) or hasContentDescription(words)).fetchSemanticsNodes().isNotEmpty()

    protected fun see(vararg words: String) = words.forEach { assertTrue(shows(it), "«$it» is not on the page") }

    protected fun gone(vararg words: String) = words.forEach { assertTrue(!shows(it), "«$it» is on the page") }

    protected fun press(words: String) =
        compose.onNode((hasText(words) or hasContentDescription(words)) and button).performClick()

    /** A button that is off stands there with its words, and cannot be pressed. */
    protected fun isOff(words: String) {
        see(words)
        compose.onAllNodes(hasText(words) and button and hasClickAction()).assertCountEquals(0)
    }

    /** A finger draws the page up, by less than the smallest screen's room for it. */
    protected fun drawThePageUp() {
        compose.onRoot().performTouchInput { swipe(Offset(centerX, height * LOW), Offset(centerX, height * HIGH)) }
        compose.waitForIdle()
    }

    /** Where the first words of البقرة's [ayah] stand, in pixels from the top. */
    protected fun top(ayah: String): Float =
        compose.onAllNodes(hasContentDescription("البقرة ، الآية $ayah", substring = true)).fetchSemanticsNodes()
            .minOf { it.positionInRoot.y }

    protected fun ayah(number: Int): Boolean = compose.onAllNodes(
        hasContentDescription("البقرة ، الآية ${number.toString().map { '٠' + (it - '0') }.joinToString("")}", true),
    ).fetchSemanticsNodes().isNotEmpty()

    protected companion object {
        const val TITLE = "تلاوة المساء"
        private const val LOW = 0.4f
        private const val HIGH = 0.15f
    }
}
