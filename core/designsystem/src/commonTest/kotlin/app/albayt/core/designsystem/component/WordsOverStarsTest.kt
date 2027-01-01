package app.albayt.core.designsystem.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.test.Test
import kotlin.test.assertEquals

/** No star stands behind a word, and none is cut beside one ([WordsOverStars]). */
class WordsOverStarsTest {
    private val words = WordsOverStars()

    private fun shown(x: Float, y: Float) = words.shown(Offset(x, y), near = 4f, fade = 10f)

    @Test
    fun a_star_is_whole_away_from_the_words_and_gone_behind_them() {
        assertEquals(1f, shown(50f, 50f), "with no words every star is whole")
        words.put("title", Rect(40f, 40f, 80f, 60f))
        assertEquals(0f, shown(50f, 50f))
        assertEquals(0f, shown(84f, 50f), "nor right beside one")
        assertEquals(0.5f, shown(89f, 50f), absoluteTolerance = 0.001f)
        assertEquals(1f, shown(94f, 50f))
        words.remove("title")
        assertEquals(1f, shown(50f, 50f))
    }

    @Test
    fun the_words_are_met_where_the_sky_has_moved_to() {
        words.put("title", Rect(40f, 40f, 80f, 60f))
        // The page pushed up by 100: the star that was 100 lower is behind the bar's title now.
        words.skyAt(Offset(0f, -100f))
        assertEquals(0f, shown(50f, 150f))
        assertEquals(1f, shown(50f, 50f))
    }
}
