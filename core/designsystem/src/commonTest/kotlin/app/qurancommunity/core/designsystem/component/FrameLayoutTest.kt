package app.qurancommunity.core.designsystem.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The frame of pages 1 and 2 on screens of every shape, from a phone on its side to a tall phone. */
class FrameLayoutTest {

    /** Pages 1000 wide, from half as tall (a phone on its side) to more than twice as tall. */
    private val frames = (500..2300 step 50).associateWith { height -> FrameLayout.of(Size(1000f, height.toFloat())) }

    @Test
    fun the_frame_stays_on_the_page_and_in_its_middle() {
        frames.forEach { (height, frame) ->
            val onPage = frame.onPage(Rect(0f, 0f, FrameLayout.WIDTH, frame.height))
            assertTrue(onPage.left >= -0.5f && onPage.top >= -0.5f, "$height: $onPage")
            assertEquals(500f, onPage.center.x, absoluteTolerance = 0.5f)
            assertEquals(height / 2f, onPage.center.y, absoluteTolerance = 0.5f)
        }
    }

    @Test
    fun every_line_of_both_pages_is_inside_the_oval() {
        // Each line's width as a share of the widest, page 1 line 4 (tooling/mushaf-check).
        val pages = listOf(
            listOf(0.581f, 0.822f, 1f, 0.965f, 0.978f, 0.708f, 0.415f),
            listOf(0.515f, 0.903f, 0.967f, 0.986f, 0.989f, 0.745f, 0.464f),
        )
        frames.forEach { (height, frame) ->
            val edge = frame.oval.inset(6.4f)
            val slot = frame.text.height / FrameLayout.LINES
            pages.forEach { widths ->
                widths.forEachIndexed { i, width ->
                    // The letters take about the middle half of their line's height.
                    val x = frame.text.center.x + frame.text.width * width / 2
                    val middle = frame.text.top + slot * (i + 0.5f)
                    listOf(middle - slot / 4, middle + slot / 4).forEach { y ->
                        assertTrue(edge.contains(x, y), "page height $height, line ${i + 1}")
                    }
                }
            }
        }
    }

    @Test
    fun the_scrolls_overlap_nothing_and_fill_every_corner() {
        frames.forEach { (height, frame) ->
            check(height, frame, frame.topScrolls()) { Offset(frame.panel.left + it.x, frame.panel.top + it.y) }
            check(height, frame, frame.bottomScrolls()) { Offset(frame.panel.left + it.x, frame.panel.bottom - it.y) }
        }
    }

    private fun check(height: Int, frame: FrameLayout, scrolls: List<Scroll>, place: (Scroll) -> Offset) {
        assertTrue(scrolls.size >= 5, "page height $height: ${scrolls.size} scrolls")
        scrolls.forEachIndexed { i, scroll ->
            val at = place(scroll)
            val circle = Rect(at, scroll.radius)
            assertTrue(circle.left > frame.panel.left && circle.right < frame.panel.center.x, "$height: $scroll")
            assertTrue(circle.top > frame.panel.top && circle.bottom < frame.panel.bottom, "$height: $scroll")
            assertTrue(frame.oval.distance(at.x, at.y) > scroll.radius, "$height: $scroll is on the oval")
            scrolls.drop(i + 1).forEach { other ->
                val apart = hypot(scroll.x - other.x, scroll.y - other.y)
                assertTrue(apart > scroll.radius + other.radius, "$height: $scroll and $other overlap")
            }
        }
    }
}
