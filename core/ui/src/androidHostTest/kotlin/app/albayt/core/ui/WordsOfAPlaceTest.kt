package app.albayt.core.ui

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/**
 * The words by which a typed place is read (docs/specs/search-rules.md, section 8), from the app's resources as the app
 * reads them. The search over the whole Quran is proven with these forms, so none of them goes or changes unseen.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WordsOfAPlaceTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun a_page_a_juz_a_hizb_and_a_surah_are_each_named_by_their_own_words() {
        var words: List<Set<String>> = emptyList()
        compose.setContent { words = wordsOfAPlace { page, juz, hizb, surah -> listOf(page, juz, hizb, surah) } }
        compose.runOnIdle {
            assertEquals(
                listOf(setOf("ص", "صفحة", "الصفحة"), setOf("جزء", "الجزء"), setOf("حزب", "الحزب"), setOf("سورة")),
                words,
            )
        }
    }
}
