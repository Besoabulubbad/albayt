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

    /** `.drow` (T1): a mark for one page of a hizb is this tall. */
    val pageMark: Dp = 8.dp

    /** `.rtop` of T2: the marks of a hizb in the reading's top bar are no wider than this. */
    val readingMarks: Dp = 150.dp

    /**
     * T1's ring of dots, read from the board's drawing: the ring is 196 across; a page that was read is a dot of
     * radius 8.2, one that was not an outline of radius 7.1 with a line of 1.4.
     */
    val hizbRing: Dp = 196.dp
    val ringDot: Dp = 8.2.dp
    val ringDotOpen: Dp = 7.1.dp
    val ringDotLine: Dp = 1.4.dp

    /**
     * T5's sun against the horizon, read from the board's drawing: the sky is 160 high with the horizon across its
     * middle, 24 in from each side; the sun's centre is 34 from the horizon where it is wholly under or over it.
     * The disc itself is the token's (`measure.sunDisc`).
     */
    val alarmSky: Dp = 160.dp
    val alarmHorizonInset: Dp = 24.dp
    val alarmSunAway: Dp = 34.dp

    /** G8: a place the slider stops at. */
    val sliderStop: Dp = 4.dp

    /** `.hmoon`: the moon in the main page's head. */
    val headMoon: Dp = 36.dp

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

    /** The bar a voice fills in a row (S2). */
    val voiceBar: Dp = 90.dp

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

    /** A5: a field of several lines is at least this tall. */
    val tallField: Dp = 132.dp

    /** Q9d: the field of a finding, over the ayahs it rests on, is at least this tall. */
    val findingField: Dp = 96.dp

    /** O8: the field of the announcement line, one line that may wrap, is at least this tall. */
    val lineField: Dp = 84.dp

    /** `.sk`: how tall a grey block of a loading state is. */
    val block: Dp = 14.dp

    /** Q1b: the pie that says which quarter of its hizb a row begins. */
    val hizbPie: Dp = 40.dp

    /**
     * `.mc`: the mark on a person's circle that says how their microphone stands (L3c, S5): a disc of 20 with an
     * icon of 12. It stands 4 below the circle, and beside it by 6 on a circle of 52 and by 7 on one of 40.
     */
    val micMark: Dp = 20.dp
    val micMarkIcon: Dp = 12.dp
    val micMarkBelow: Dp = 4.dp
    val micMarkBeside: Dp = 6.dp
    val micMarkBesideSmall: Dp = 7.dp

    /** `.acc`: a row of the list of accounts (O3) is at least this tall, with 8 above and below. */
    val accountRow: Dp = 56.dp

    /** A1: the copy mark after the account's number. */
    val copyMark: Dp = 14.dp

    /** `.anum`: the small box a numbered row's number stands in (A7), at least this wide and this tall. */
    val numberBoxWidth: Dp = 36.dp
    val numberBoxHeight: Dp = 28.dp

    /** `.clp` of V2: a clip's picture is this tall on its page, and a design of the strip this wide. */
    val clipHeight: Dp = 356.dp
    val clipDesign: Dp = 46.dp

    /** Ours, for a phone on its side: the picture leaves room for what is said under it. */
    val clipHeightOnShort: Dp = 140.dp

    /** `.cpl`: the round button in the middle of it. */
    val clipPlay: Dp = 56.dp

    /** `.cwrap.dim`: a clip's picture while the clip is being made. */
    const val clipWaits: Float = 0.55f
}
