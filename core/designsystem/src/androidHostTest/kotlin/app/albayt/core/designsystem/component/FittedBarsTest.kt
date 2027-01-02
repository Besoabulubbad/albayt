package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The bars around a page that is fitted to its height (the answers, round 4, point 9): each is as tall at every
 * text size as it is at 100%, its words grow to 130% at most, and its buttons keep their whole targets.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class FittedBarsTest {

    @get:Rule
    val compose = createComposeRule()

    private var text by mutableFloatStateOf(1f)
    private var fitted by mutableStateOf(true)
    private var width by mutableStateOf(390.dp)

    private val bars: Map<String, @Composable () -> Unit> = mapOf(
        "the line over the page" to { PageHeadLine("سورة البقرة", "الجزء ٣ ، الحزب ٥") },
        "the page bar" to { PageBar("الصفحة ٤٢", "من ٦٠٤") },
        "the line under the top bar" to { SystemLine("نهاية الحزب ٣") },
        "the dock of a sound on the air" to {
            OnAirDock("إذاعة القرآن", "على الهواء ، الآن: سورة البقرة", OnAirDockLabels("أوقف", "يُحمَّل"), {}, {})
        },
        "the daily reading's foot" to {
            ReadingDock("الحزب ٣ ، بقي صفحتان", "تُحسب الصفحة حين تقلبها", "توقّف هنا", {})
        },
        "the daily reading's top bar" to {
            val labels = ReadingTopBarLabels("رجوع", "القارئ كله")
            ReadingTopBar("تلاوة الصباح ، ٢ من ١٠", read = 1, pages = 10, labels, {}, {})
        },
        "the reader's top bar" to { ReaderTopBar(ReaderTopBarLabels("رجوع", "ابحث", "إعدادات القراءة"), {}, {}) { } },
        "the player bar" to { PlayerBar(PLAYING, ACTIONS, LABELS) },
    )

    private fun show() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, text)) {
                AppTheme {
                    Column(Modifier.width(width)) {
                        bars.forEach { (name, bar) ->
                            Box(Modifier.testTag(name)) { BarsOfAFittedPage(fitted, bar) }
                        }
                    }
                }
            }
        }
    }

    private fun heights(): Map<String, Dp> = bars.keys.associateWith { name ->
        compose.onNodeWithTag(name).getBoundsInRoot().let { it.bottom - it.top }
    }

    private fun wordsScale(words: String): Float {
        val results = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(words).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        return results.single().layoutInput.density.fontScale
    }

    @Test
    fun around_a_fitted_page_every_bar_is_as_tall_at_every_text_size_as_at_100() {
        show()
        val at100 = heights()
        listOf(1.15f, 1.3f, 1.5f, 2f).forEach { scale ->
            text = scale
            assertEquals(at100, heights(), "at $scale")
        }
    }

    @Test
    fun their_words_grow_with_the_text_size_as_far_as_130_and_no_further() {
        show()
        val words =
            listOf("سورة البقرة", "من ٦٠٤", "نهاية الحزب ٣", "إذاعة القرآن", "توقّف هنا", "تلاوة الصباح ، ٢ من ١٠")
        text = 1.15f
        words.forEach { assertEquals(1.15f, wordsScale(it), it) }
        text = 2f
        words.forEach { assertEquals(1.3f, wordsScale(it), it) }
    }

    @Test
    fun their_buttons_keep_their_whole_targets_at_the_largest_text() {
        show()
        fun foot() = compose.onNodeWithText("توقّف هنا").getBoundsInRoot().let { it.bottom - it.top }
        val drawn = foot()
        text = 2f
        val target = with(compose.density) { 48.dp.roundToPx() }
        listOf("رجوع", "ابحث", "إعدادات القراءة", "القارئ كله", "أوقف", "أغلق المشغّل").forEach { label ->
            val found = compose.onAllNodes(hasContentDescription(label)).fetchSemanticsNodes()
            assertTrue(found.isNotEmpty(), label)
            found.forEach { node ->
                assertTrue(node.size.width >= target && node.size.height >= target, "$label is ${node.size}")
            }
        }
        assertEquals(drawn, foot(), "the foot's button is as tall as at 100%")
    }

    @Test
    fun around_a_page_that_is_scrolled_the_bars_follow_the_text_size_as_everywhere() {
        fitted = false
        show()
        val at100 = heights()
        text = 2f
        val at200 = heights()
        listOf("the line over the page", "the page bar", "the dock of a sound on the air").forEach { name ->
            assertTrue(at200.getValue(name) > at100.getValue(name), "$name grows: ${at100[name]} to ${at200[name]}")
        }
        assertEquals(2f, wordsScale("سورة البقرة"))
    }

    @Test
    fun words_that_need_a_line_more_are_not_cut_and_the_bar_is_as_tall_as_they_make_it_at_100() {
        // Too narrow for the two ends of the line over the page side by side.
        width = 150.dp
        show()
        val line = "the line over the page"
        val at100 = heights().getValue(line)
        val oneLine = compose.onNodeWithText("من ٦٠٤").getBoundsInRoot().let { it.bottom - it.top }
        assertTrue(at100 > oneLine * 2, "the place went under the surah: $at100")
        text = 2f
        assertEquals(at100, heights().getValue(line), "the line is as tall as at 100%")
        // Each is drawn once, whole, however many sizes were tried.
        listOf("سورة البقرة", "الجزء ٣ ، الحزب ٥").forEach { compose.onAllNodes(hasText(it)).assertCountEquals(1) }
        // Two lines take more of the room around them: the words grow as far as it holds, which is less than 130%.
        val size = wordsScale("سورة البقرة")
        assertTrue(size > 1f && size < 1.3f, "the line's words are at $size")
        assertEquals(1.3f, wordsScale("من ٦٠٤"), "and the bar under them, on one line, has them at 130%")
    }

    @Test
    fun on_the_narrowest_phone_every_bar_still_keeps_its_height_and_its_words_whole() {
        width = 320.dp
        show()
        val at100 = heights()
        listOf(1.3f, 2f).forEach { scale ->
            text = scale
            assertEquals(at100, heights(), "at $scale")
        }
        // The foot's title has less of a line here: it is drawn once, at the largest size its room holds.
        compose.onAllNodes(hasText("الحزب ٣ ، بقي صفحتان")).assertCountEquals(1)
        val size = wordsScale("الحزب ٣ ، بقي صفحتان")
        assertTrue(size >= 1f && size <= 1.3f, "the foot's title is at $size")
    }

    private companion object {
        val PLAYING = PlayerBarState("البقرة ١٥٢", "علي جابر", playing = true, repeat = RepeatMode.Off, speed = "١×")
        val ACTIONS = PlayerBarActions({}, {}, {}, {}, {}, {}, {})
        val LABELS = PlayerBarLabels(
            play = "شغّل",
            pause = "أوقف مؤقتًا",
            loading = "يُحمَّل",
            previous = "الآية السابقة",
            next = "الآية التالية",
            repeat = "التكرار",
            repeatOff = "متوقف",
            repeatAyah = "الآية",
            repeatSurah = "السورة",
            speed = "السرعة",
            close = "أغلق المشغّل",
            reciter = "غيّر القارئ",
        )
    }
}
