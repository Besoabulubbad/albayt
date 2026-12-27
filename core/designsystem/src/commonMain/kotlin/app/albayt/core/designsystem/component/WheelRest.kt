package app.albayt.core.designsystem.component

import app.albayt.core.designsystem.tokens.Shares
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign

// Where the parts of the verse wheel stand while it rests on an ayah (design v10 L3a, L3d), in px and with nothing of
// Compose in it, so that it is tested by its numbers. The wheel rolls by going from one ayah's rest to the next's
// (WheelBook), so what stands still is the design's own, and what moves passes from one of its drawings to another.

/** The measures of a wheel that do not change while it rolls. */
@Suppress("LongParameterList") // each is one length of the board's
internal class WheelSizes(
    /** The room between the wheel's head and its foot that is always there, whatever the foot says. */
    val height: Int,
    /** A line at the size beside the band. */
    val line: Float,
    /** Over the band's box and under it. */
    val bandMargin: Int,
    /** Inside the band's box, over its words and under them. */
    val bandPad: Int,
    /** Over the words of an ayah beside the band and under them. */
    val besidePad: Int,
    /** «القارئ هنا» with the room under it. */
    val mark: Int,
    /** Whether the wheel draws the ayah before the band, and the second after it (Z3, Z7). */
    val showsBefore: Boolean = true,
    val showsFar: Boolean = true,
    /** The room under that one which the foot leaves free now: for an ayah that is taller than what is always there. */
    val more: Int = 0,
) {
    /** Between two ayahs that pass through the band: the room each would have under it and over it. */
    val gap: Int get() = bandPad * 2
}

/** What a rest needs to know of one ayah: how tall it is whole in the band, its lines beside it, its mark. */
internal class WheelAyah(val tall: Int, val lines: Int, val marked: Boolean = false)

/** An ayah beside the band at rest: where its block begins, how tall that is, and how many whole lines it shows. */
internal class BesideAt(val top: Int, val height: Int, val lines: Int)

/**
 * A wheel at rest on one ayah: the band's box ([bandTop], [bandHeight]), how much of the ayah it shows at once
 * ([shows]) and how far a longer one scrolls inside it ([inside], 0 for one that is whole), and the ayahs beside it.
 */
@Suppress("LongParameterList") // the parts of one drawing
internal class WheelRest(
    val bandTop: Int,
    val bandHeight: Int,
    val shows: Int,
    val inside: Int,
    val before: BesideAt?,
    val after: BesideAt?,
    val far: BesideAt?,
) {
    /** Where the last thing it draws ends: what comes next comes from here. */
    val end: Int get() = listOfNotNull(far, after).firstOrNull()?.let { it.top + it.height } ?: (bandTop + bandHeight)

    companion object {
        /**
         * The rest on [at] with the ayahs around it. The band takes the room its ayah needs, as much as there is;
         * the ayahs beside it share what is left in equal parts, and each shows as many of its lines, two at most, as
         * its part holds whole. All of it stands in the middle of the room.
         *
         * An ayah taller than the room begins at its top and goes on into what the foot leaves free under it
         * ([WheelSizes.more]). What the foot says and stops saying moves the band's lower edge, and no word of it.
         */
        fun on(sizes: WheelSizes, at: WheelAyah, before: WheelAyah?, after: WheelAyah?, far: WheelAyah?): WheelRest {
            val around = 2 * (sizes.bandMargin + sizes.bandPad)
            val isTall = at.tall + around > sizes.height
            val room = if (isTall) sizes.height + sizes.more else sizes.height
            val shows = min(at.tall, max(0, room - around))
            val band = min(room, shows + around)
            val beside = listOf(before.takeIf { sizes.showsBefore }, after, far.takeIf { sizes.showsFar })
            val parts = equalParts(max(0, sizes.height - band), beside.count { it != null }).iterator()
            val blocks = beside.map { ayah -> ayah?.let { block(sizes, it, parts.next()) } }

            var top = if (isTall) 0f else (sizes.height - band - blocks.sumOf { it?.first ?: 0 }) / 2f
            fun placed(block: Pair<Int, Int>?): BesideAt? = block?.let { (height, lines) ->
                BesideAt(top.roundToInt(), height, lines).also { top += height }
            }
            val over = placed(blocks[0])
            val bandTop = top.roundToInt() + sizes.bandMargin
            top += band
            return WheelRest(
                bandTop = bandTop,
                bandHeight = max(0, band - 2 * sizes.bandMargin),
                shows = shows,
                inside = at.tall - shows,
                before = over,
                after = placed(blocks[1]),
                far = placed(blocks[2]),
            )
        }

        /** The height of a block of [lines] of an ayah beside the band, with its mark where it has one. */
        fun blockHeight(sizes: WheelSizes, lines: Int, marked: Boolean): Int {
            val words = if (lines > 0) ceil(lines * sizes.line).toInt() + (if (marked) sizes.mark else 0) else 0
            return words + 2 * sizes.besidePad
        }

        /** The height and the lines of the block of [ayah] in [part] of the room. */
        private fun block(sizes: WheelSizes, ayah: WheelAyah, part: Int): Pair<Int, Int> {
            val room = max(0, part - 2 * sizes.besidePad - (if (ayah.marked) sizes.mark else 0))
            val lines = min(min(ayah.lines, BESIDE_LINES), (room / sizes.line).toInt())
            return min(part, blockHeight(sizes, lines, ayah.marked)) to lines
        }

        /** [whole] in [count] equal parts of whole px, the odd ones to the first. */
        private fun equalParts(whole: Int, count: Int): List<Int> {
            if (count == 0) return emptyList()
            val part = (whole / count.toFloat()).roundToInt()
            var odd = whole - part * count
            return List(count) {
                val one = odd.sign
                odd -= one
                max(0, part + one)
            }
        }
    }
}

/** What is drawn of an ayah beside the band while the wheel is between two rests ([WheelNow.beside]). */
internal class BesideNow(
    val top: Float,
    val alpha: Float,
    /** The lines it is drawn with, and where its rests have not as many, the part of them that shows now. */
    val lines: Int,
    val cut: Float? = null,
)

/**
 * The wheel on its way [over] from its rest on the ayah at [place], [from], to its rest on the next, [to]: 0 at rest,
 * 1 when the next is in the band. Everything that is drawn at both goes from one place to the other. What enters the
 * band goes behind it, and is drawn in it at the band's size ([inBand]) where the finger has it.
 */
internal class WheelNow(
    private val sizes: WheelSizes,
    private val place: Int,
    private val from: WheelRest,
    private val to: WheelRest,
    private val over: Float,
) {
    private fun between(a: Float, b: Float) = a + (b - a) * over
    private fun between(a: Int, b: Int) = between(a.toFloat(), b.toFloat())

    val isAtRest: Boolean get() = over == 0f
    val bandTop: Float = between(from.bandTop, to.bandTop)
    val bandHeight: Float = between(from.bandHeight, to.bandHeight)

    /** Where the ayah at [at] begins when it is in the band or passes through it, [scrolled] so far inside it. */
    fun inBand(at: Int, scrolled: Int): Float? {
        val way = from.shows + sizes.gap
        val top = bandTop + sizes.bandPad
        return when (at) {
            place -> top - scrolled - way * over
            place + 1 -> (top + way * (1 - over)).takeIf { over > 0f }
            else -> null
        }
    }

    /** The ayah at [at] beside the band, [before] it or after it; null where it is not drawn now. */
    fun beside(at: Int, before: Boolean): BesideNow? {
        val away = at - place
        return if (before) {
            when (away) {
                -1 -> from.before?.let { BesideNow(between(it.top, it.top - it.height), 1 - over, it.lines) }
                // It comes from behind the band, faintly at first: its words are still going out of it there.
                0 -> to.before.takeIf { over > 0f }?.let { BesideNow(between(from.bandTop, it.top), over, it.lines) }
                else -> null
            }
        } else {
            when (away) {
                1 -> from.after?.let {
                    // It goes behind the band, and fades as its words come into it: they are not read twice.
                    BesideNow(between(it.top, to.bandTop + to.bandHeight - it.height), 1 - over, it.lines)
                }
                2 -> comes(from.far, to.after, Shares.faded, 1f)
                AFTER_THE_FAR -> comes(null, to.far, 0f, Shares.faded)
                else -> null
            }
        }
    }

    /** From its rest [a], [faint] there, to its rest [b]: an ayah with no place at one of them comes up from under. */
    @Suppress("ReturnCount") // at rest, nowhere to go, on its way
    private fun comes(a: BesideAt?, b: BesideAt?, faint: Float, full: Float): BesideNow? {
        if (over == 0f) return a?.let { BesideNow(it.top.toFloat(), faint, it.lines) }
        if (b == null) return null
        val top = between(a?.top ?: from.end, b.top)
        val alpha = between(if (a == null) 0f else faint, full)
        val most = max(a?.lines ?: 0, b.lines)
        // The lines it has at only one of the two rests are drawn out or in.
        val cut = if (a == null || a.lines == b.lines) null else between(a.lines, b.lines) / most
        return BesideNow(top, alpha, most, cut)
    }
}

/** How many ayahs after the band the one is that comes in as the far one goes to its place: drawn on the way alone. */
internal const val AFTER_THE_FAR = 3

/** `.ia.p`, `.ia.nx`: an ayah beside the band shows two of its lines. */
internal const val BESIDE_LINES = 2
