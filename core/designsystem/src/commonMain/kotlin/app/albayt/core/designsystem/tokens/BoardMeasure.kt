package app.albayt.core.designsystem.tokens

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Sizes the board draws that the token file does not name. The brief (§10) says where a size is read: `measure` in
 * `design/v10/tokens.json` first, which the build turns into [Measure]; then the styles of the board for what that
 * does not name. These are the second kind. They stay inside the design system: a screen composes components and
 * never sizes one.
 */
internal object BoardMeasure {
    /**
     * How far a page moves as it arrives or leaves ([app.albayt.core.designsystem.component.PageChange]). The board
     * is still and names no distance; this one is ours (docs/design-requests.md, "Decided, not asked"): enough to
     * say which way the page lies, too little to be a slide.
     */
    val pageStep: Dp = 16.dp

    /** `.plt`: the least height of the caption line of the player bar. */
    val playerCaption: Dp = 18.dp

    /** `.hmoon`: the moon in the main page's head. */
    val headMoon: Dp = 36.dp

    /** Z1: the main page's square where it stands beside the rows, on a short screen. It is as tall as they are. */
    val mainSquareBeside: Dp = 190.dp

    /** H4: the moon at the head of its own page. */
    val pageMoon: Dp = 150.dp

    /** `.mcell`: a night of the month is at least this tall, and its moon is 30 across. */
    val monthCell: Dp = 64.dp
    val monthMoon: Dp = 30.dp

    /** `.row.fct`: a row of one fact on the crescent's page. */
    val factRow: Dp = 44.dp

    /** `.row.cmp`: each of the two columns set side by side on H8. */
    val compareColumn: Dp = 74.dp

    /** `.dbars`: a bar of the nightly delay is at most this wide, and this tall for each minute (28 for 43). */
    val delayBar: Dp = 26.dp
    val delayPerMinute: Dp = 0.65.dp

    /** The compass ring of H7, and the dial of how high to look. */
    val compass = 232.dp
    val heightDial = 130.dp

    /** U2: the most room the bar takes at the end of a line under the main page's head. */
    val lineBar: Dp = 56.dp

    /** `.lvl`: how tall a bar that says how far something is. */
    val levelBar: Dp = 8.dp

    /** Q10: the room an icon button takes at a row's end; its target is the whole 48. */
    val rowButton: Dp = 36.dp

    /** Q10: the most room the bar takes at the end of a download's row. */
    val rowBar: Dp = 64.dp

    /** Q5, Q10: the least width of a choice at the end of a row («التنزيل عبر»). */
    val rowChoice: Dp = 170.dp

    /** U4: the tile of accent that carries the mark, and the mark on it. */
    val markTile: Dp = 72.dp
    val markOnTile: Dp = 56.dp

    /** U8: a chip that is a row's one action is 36 tall, in its 48 target. */
    val rowChip: Dp = 36.dp

    /** `.sld`: a slider's track and its round thumb. */
    val sliderTrack: Dp = 4.dp
    val sliderThumb: Dp = 20.dp

    /** `.spin`: the turning ring, and the width of its line (2.5 of the drawing's 24). */
    val ring: Dp = 20.dp
    val ringLine: Dp = 2.dp

    /** `.srow`: a row of the index is at least this tall. `.snum`: the circle its number stands in. */
    val indexRow: Dp = 64.dp
    val indexNumber: Dp = 34.dp

    /** `.sname`: a surah's name in a row of the index, and its line as a part of that size. */
    val indexName: TextUnit = 21.sp
    const val INDEX_NAME_LINE: Float = 1.5f

    /** `.sk`: how tall a grey block of a loading state is. */
    val block: Dp = 14.dp

    /** Q1b: the pie that says which quarter of its hizb a row begins. */
    val hizbPie: Dp = 40.dp
}
