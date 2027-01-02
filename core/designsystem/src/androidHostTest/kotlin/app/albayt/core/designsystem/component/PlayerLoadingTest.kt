package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performClick
import app.albayt.core.designsystem.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

/**
 * The play button while the sound is being fetched (owner, 2026-12-23), in the player bar and in the dock, read
 * from the semantics tree: it is the pause, it says that it is loading, and it stops saying so with the first sound.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class PlayerLoadingTest {

    @get:Rule
    val compose = createComposeRule()

    private val quiet = SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription)
    private val noop: () -> Unit = {}

    @Test
    fun the_player_bars_button_is_the_pause_and_says_it_is_loading_until_the_first_sound() {
        var state by mutableStateOf(
            PlayerBarState(TITLE, RECITER, playing = true, RepeatMode.Off, SPEED, loading = true),
        )
        var pressed = 0
        val actions = PlayerBarActions({ pressed++ }, noop, noop, noop, noop, noop, noop)
        compose.setContent { AppTheme { PlayerBar(state, actions, playerLabels, reducedMotion = true) } }

        compose.onNode(hasContentDescription(PAUSE) and hasStateDescription(LOADING)).assertExists().performClick()
        assertEquals(1, pressed, "a press while it loads is a press on pause")
        compose.onAllNodesWithContentDescription(PLAY).assertCountEquals(0)

        // The first sound.
        state = state.copy(loading = false)
        compose.onNode(hasContentDescription(PAUSE) and quiet).assertExists()

        // Paused while it was loading: it is the play again, and says nothing more.
        state = state.copy(playing = false)
        compose.onNode(hasContentDescription(PLAY) and quiet).assertExists()
    }

    @Test
    fun the_docks_button_is_the_pause_and_says_it_is_loading_until_the_first_sound() {
        var loading by mutableStateOf(true)
        var pressed = 0
        compose.setContent {
            AppTheme {
                Column {
                    Dock(
                        title = TITLE,
                        playing = true,
                        labels = dockLabels,
                        onPlayPause = { pressed++ },
                        onOpen = noop,
                        onClose = noop,
                        loading = loading,
                        reducedMotion = true,
                    )
                }
            }
        }
        compose.onNode(hasContentDescription(PAUSE) and hasStateDescription(LOADING)).assertExists().performClick()
        assertEquals(1, pressed)

        loading = false
        compose.onNode(hasContentDescription(PAUSE) and quiet).assertExists()
    }

    @Test
    fun the_ring_turns_without_holding_the_screen_from_settling() {
        // With motion allowed the ring turns for as long as the sound is fetched: the rest of the screen still answers.
        var pressed = 0
        compose.setContent {
            AppTheme {
                Dock(
                    title = TITLE,
                    playing = true,
                    labels = dockLabels,
                    onPlayPause = { pressed++ },
                    onOpen = noop,
                    onClose = noop,
                    loading = true,
                )
            }
        }
        compose.onNode(hasContentDescription(PAUSE) and hasStateDescription(LOADING)).performClick()
        assertEquals(1, pressed)
    }

    private val playerLabels = PlayerBarLabels(
        play = PLAY,
        pause = PAUSE,
        loading = LOADING,
        previous = "الآية السابقة",
        next = "الآية التالية",
        repeat = "التكرار",
        repeatOff = "بلا تكرار",
        repeatAyah = "تكرار الآية",
        repeatSurah = "تكرار السورة",
        speed = "السرعة",
        close = "أغلق المشغّل",
        reciter = "غيّر القارئ",
    )

    private val dockLabels = DockLabels(play = PLAY, pause = PAUSE, close = "أغلق المشغّل", loading = LOADING)

    private companion object {
        const val TITLE = "البقرة ٢٥٥"
        const val RECITER = "علي جابر"
        const val SPEED = "١×"
        const val PLAY = "شغّل"
        const val PAUSE = "أوقف"
        const val LOADING = "يُحمَّل الصوت"
    }
}
