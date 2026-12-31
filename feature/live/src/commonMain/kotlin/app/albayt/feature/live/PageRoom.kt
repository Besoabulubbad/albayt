package app.albayt.feature.live

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import app.albayt.core.designsystem.component.hasRoomToWriteIn
import app.albayt.core.designsystem.component.isWrittenOnNow
import app.albayt.core.designsystem.tokens.Size

/**
 * The room a live's page has, asked once where the page is laid out and handed to every part of it, so that all of them
 * give way to the keyboard in one step. A part that asked by itself would hear it a frame after the page: for that
 * frame the bars would be gone and what stands over the chat still there, and the page would lose the place it was
 * scrolled to.
 *
 * - [short]: under the design's 480.
 * - [written]: a person writes on it now, with the keyboard up.
 * - [tight]: they write, and the keyboard leaves so little that the chat and its field have all of it.
 */
internal data class PageRoom(val short: Boolean, val written: Boolean, val tight: Boolean)

/** The room of a page of this [height]. */
@Composable
internal fun pageRoom(height: Dp): PageRoom {
    val written = isWrittenOnNow()
    return PageRoom(
        short = height < Size.shortHeightBelow,
        written = written,
        tight = written && !hasRoomToWriteIn(height),
    )
}
