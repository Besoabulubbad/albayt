package app.albayt.feature.account

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import app.albayt.core.designsystem.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/**
 * «مصادر النص والصوت» names the voice library only in a build that holds it (ADR 0058; THIRD_PARTY.md): "the app
 * says only what is true of its build". The store's build and the iPhone app do not hold it, and say nothing of it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class SourcesPageTest {

    @get:Rule
    val compose = createComposeRule()

    private fun saying(words: String): Int =
        compose.onAllNodes(hasText(words, substring = true), useUnmergedTree = true).fetchSemanticsNodes().size

    @Test
    fun a_build_that_holds_no_voice_library_says_nothing_of_one() {
        compose.setContent { AppTheme { SourcesScreen(onBack = {}) } }
        assertEquals(1, saying("نص القرآن"))
        assertEquals(0, saying("صوت البث المباشر"))
        assertEquals(0, saying("LiveKit"))
        assertEquals(0, saying("WebRTC"))
    }

    @Test
    fun a_build_that_holds_the_voice_library_names_it_and_its_terms() {
        compose.setContent { AppTheme { SourcesScreen(onBack = {}, voiceLibrary = true) } }
        assertEquals(1, saying("صوت البث المباشر"))
        // One line, with each name beside its own terms.
        assertEquals(1, saying("LiveKit"))
        assertEquals(1, saying("رخصة Apache 2.0"))
        assertEquals(1, saying("WebRTC"))
        assertEquals(1, saying("رخصة BSD"))
        // And everything every build names is still there.
        assertEquals(1, saying("نص القرآن"))
    }
}
