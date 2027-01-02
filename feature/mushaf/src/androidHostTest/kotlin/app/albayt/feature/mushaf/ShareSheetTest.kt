package app.albayt.feature.mushaf

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.domain.Passage
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.ui.ScreenState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** «شارك» on the real screen (design v10 V1): its two rows, and where it asks nothing. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class ShareSheetTest {

    @get:Rule
    val compose = createComposeRule()

    private val intents = mutableListOf<MushafIntent>()
    private var state by mutableStateOf(reading(sampleAyah(50), sampleAyah(50)))

    @Test
    fun the_bar_asks_which_and_each_row_is_one_way() {
        state = state.copy(clips = true)
        show()
        compose.onNodeWithText("شارك").performClick()
        assertEquals(MushafIntent.AskShare(open = true), intents.last())

        state = state.copy(sharing = true)
        compose.waitForIdle()
        compose.onNodeWithText("شارك آل عمران ٥٠").assertExists()
        compose.onNode(hasText("نصًّا") and hasClickAction()).performClick()
        assertIs<MushafIntent.Share>(intents.last())
        compose.onNode(hasText("مقطع فيديو") and hasText("الآية بصوت القارئ ، تتبعها الكلمات")).performClick()
        assertEquals(MushafIntent.MakeClip, intents.last())
    }

    @Test
    fun several_ayahs_are_spoken_of_as_several() {
        state = reading(sampleAyah(50), AyahKey(3, 54)).copy(clips = true, sharing = true)
        show()
        compose.onNodeWithText("شارك آل عمران ٥٠–٥٤").assertExists()
        compose.onNodeWithText("الآيات كاملة ، ثم موضعها").assertExists()
        compose.onNodeWithText("الآيات بصوت القارئ ، تتبعها الكلمات").assertExists()
    }

    @Test
    fun where_there_is_one_way_it_is_taken_at_once() {
        show()
        compose.onNodeWithText("شارك").performClick()
        assertIs<MushafIntent.Share>(intents.last(), "a phone that makes no clips")

        // Ayahs of two surahs are no clip.
        state = reading(sampleAyah(50), AyahKey(4, 1)).copy(clips = true)
        compose.waitForIdle()
        compose.onNodeWithText("شارك").performClick()
        assertIs<MushafIntent.Share>(intents.last())
    }

    private fun show() = compose.setContent { AppTheme { MushafScreen(state, { intents += it }) } }

    private fun reading(from: AyahKey, to: AyahKey) = MushafUiState(
        opening = 50,
        look = ReadingLook(),
        current = 50,
        fonts = inDigitalKhatt,
        pages = mapOf(50 to ScreenState.Content(samplePage(50))),
        selection = AyahSpan(from, to),
        tapped = from,
        passage = Passage(
            from = from,
            to = to,
            ayahs = listOf(Ayah(from, 50, emptyList(), "")),
            names = mapOf(3 to "آل عمران", 4 to "النساء"),
        ),
    )
}
