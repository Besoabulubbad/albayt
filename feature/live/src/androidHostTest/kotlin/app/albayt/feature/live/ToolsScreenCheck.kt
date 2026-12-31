package app.albayt.feature.live

import android.graphics.Insets
import android.view.View
import android.view.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.DrawnVerse
import app.albayt.core.designsystem.component.KeyboardRoom
import app.albayt.core.designsystem.component.LocalVerseProbe
import app.albayt.core.designsystem.component.VerseProbe
import app.albayt.core.domain.SoundState
import app.albayt.core.live.Ayah
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import org.junit.Rule
import kotlin.math.roundToInt
import kotlin.test.assertTrue

/**
 * The page of whoever runs a live they do not recite (design v10 M1; docs/specs/screens/live.md, "The moderator's
 * tools"), laid out for real over a state a test gives it, and read and pressed as a finger and a screen reader do.
 */
abstract class ToolsScreenCheck {

    @get:Rule
    val compose = createComposeRule()

    private var shown by mutableStateOf(LiveUiState())
    protected var textScale by mutableStateOf(1f)
    protected val asked = mutableListOf<LiveIntent>()
    protected val drawn = mutableListOf<DrawnVerse>()
    private lateinit var view: View
    protected val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    protected fun show(
        tools: ToolsAre? = TOOLS,
        place: PlaceShown = LiveSamples.wheel(1),
        phase: Phase = Phase.Reciting,
        stage: List<OnStage> = STAGE,
        standing: Standing = Standing.Listens(HandIs.Down),
        said: LiveSaid? = null,
        returning: Boolean = false,
    ) = opens(
        LiveUiState(
            title = "تلاوة المساء",
            page = LivePage.OnAir(
                OnAirLive(phase, 1420, stage, seats = 9, chatOpen = false, place = place),
                returning,
            ),
            signedIn = true,
            sound = SoundState.On(),
            standing = standing,
            asks = true,
            tools = tools,
            said = said,
        ),
    )

    protected fun opens(state: LiveUiState) {
        val first = shown == LiveUiState()
        shown = state
        if (first) {
            compose.setContent {
                view = LocalView.current
                val density = LocalDensity.current
                // The text size is set before the page is opened, and each size opens it anew.
                key(textScale) {
                    CompositionLocalProvider(
                        LocalDensity provides Density(density.density, textScale),
                        LocalVerseProbe provides VerseProbe { drawn += it },
                    ) {
                        AppTheme {
                            // As the app's shell has it: a page that is written on ends above the keyboard.
                            KeyboardRoom(Modifier.fillMaxSize()) { LiveScreen(shown, ::pressed, still = true) }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    /** What they press: that a chat came in sight is no press. */
    private fun pressed(intent: LiveIntent) {
        if ((intent as? LiveIntent.InChat)?.does !is ChatIntent.InSight) asked += intent
    }

    /** The phone's keyboard, as high as this, or away. */
    protected fun keyboard(height: Float) {
        compose.runOnUiThread {
            val pixels = (height * view.resources.displayMetrics.density).roundToInt()
            val insets = WindowInsets.Builder()
                .setInsets(WindowInsets.Type.ime(), Insets.of(0, 0, 0, pixels))
                .setVisible(WindowInsets.Type.ime(), height > 0f)
                .build()
            view.rootView.findViewById<View>(android.R.id.content).dispatchApplyWindowInsets(insets)
        }
        compose.waitForIdle()
    }

    protected fun named(words: String) = compose.onNode((hasText(words) or hasContentDescription(words)) and button)

    protected fun press(it: SemanticsNodeInteraction): LiveIntent {
        asked.clear()
        it.performClick()
        compose.waitForIdle()
        return asked.single()
    }

    protected fun does(words: String): ToolIntent = (press(named(words)) as LiveIntent.Tool).does

    protected fun gone(words: String) = compose
        .onAllNodes(hasText(words, substring = true) or hasContentDescription(words, substring = true))
        .assertCountEquals(0)

    /** The ayah in the band as it was last drawn whole: the verses are laid out on a thread of their own. */
    protected fun ofBand(): DrawnVerse {
        fun isIt(it: DrawnVerse) = it.words.size == LiveSamples.ayah143.words.size
        compose.waitUntil(WAIT) {
            compose.waitForIdle()
            drawn.any(::isIt)
        }
        return drawn.last(::isIt)
    }

    protected fun tap(at: Offset): List<LiveIntent> {
        asked.clear()
        compose.onRoot().performTouchInput { click(at) }
        compose.waitForIdle()
        return asked.toList()
    }

    /** The band's own first line stands whole between the bar and the foot. */
    protected fun aWholeLineIsSeen() {
        val line = ofBand().words.first().box
        val room = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions))
            .fetchSemanticsNode().boundsInRoot
        assertTrue(line.top >= room.top - 1f && line.bottom <= room.bottom + 1f, "a line at $line, in $room")
    }

    protected companion object {
        private const val WAIT = 20_000L
        val HERE = Ayah(2, 143)
        val HUDA = PersonId("huda")
        val ZAYD = PersonId("zayd")
        val SARA = PersonId("sara")
        val SERVICE = Problem.of(Cause.Service)
        const val BACK = "انقل الموضع إلى الآية السابقة"
        const val ON = "انقل الموضع إلى الآية التالية"
        const val STAGE_NAME = "طلبات الانضمام والمنصة"

        /** One of an xxhdpi screen's, in dp. */
        const val PIXEL = 0.34f
        const val ASK = "اسأل عن الآية ١٤٣"

        /** The fourth word of the ayah as it is written, isolated from the line around it. */
        val MARKED = "الكلمة المعلّمة: \u2068${LiveSamples.ayah143.words[3].text}\u2069"

        fun mark(word: Int) = LiveIntent.Tool(ToolIntent.Mark(MarkedWord(HERE, word)))

        val TOOLS = ToolsAre(
            requests = listOf(JoinRequest(HUDA, "هدى", null, 4), JoinRequest(ZAYD, "زيد", 9, 0)),
            seats = 9,
            goesBack = true,
            goesOn = true,
            nudges = true,
        )
        val STAGE = listOf(
            OnStage(PersonId("ahmad"), "أحمد", 12, micOpen = true, isReciter = true),
            OnStage(SARA, "سارة", 25, micOpen = true, isReciter = false),
            OnStage(PersonId("omar"), "عمر", null, micOpen = false, isReciter = false),
        )
    }
}
