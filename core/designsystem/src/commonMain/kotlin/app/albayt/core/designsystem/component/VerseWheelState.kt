package app.albayt.core.designsystem.component

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.calculateTargetValue
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.referentialEqualityPolicy
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.MotionDurationScale
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.designsystem.tokens.Easings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.max
import kotlin.time.Duration.Companion.milliseconds

/**
 * Where a verse wheel is, and what moves it: the person's finger, a press on an ayah, or the recitation.
 *
 * The wheel stands on the ayah at [place], and [past] it by so many px of the finger's travel: first through the
 * ayah itself where it is taller than the band (it scrolls inside it, and may be left anywhere), then on to the
 * next. It rests with an ayah in the band, never between two.
 */
@Stable
internal class VerseWheelState(at: Int) {
    var place by mutableIntStateOf(at)
        private set
    private var past by mutableFloatStateOf(0f)

    /** The ayahs it rolls through, as they are now. */
    var book: WheelBook? by mutableStateOf(null, referentialEqualityPolicy())
        private set

    /**
     * It rolls through [book] from now on. A long ayah left somewhere inside the band is left there: in a band that
     * grew taller, no further than its end.
     */
    fun takes(book: WheelBook) {
        val rests = past <= inside
        this.book = book
        val end = book.rest(place)?.inside
        if (rests && end != null && past > end) past = end.toFloat()
    }

    /** Whether the person moved it since it last stood with the reciter: where it is, is then theirs. */
    var isTheirs by mutableStateOf(false)
        private set

    /** The wheel is on its way back to the reciter: his ayah keeps its mark until it is in the band. */
    var returns by mutableStateOf(false)
        private set
    private var byItself = false

    val scroll = ScrollableState(::roll)

    /** The ayah in the band, or while the wheel is between two the nearer of them. */
    val at: Int by derivedStateOf { if (between > HALF) place + 1 else place }

    /** How far the wheel is from the ayah at [place] to the one after it: 0 at rest, 1 when that one is in the band. */
    val between: Float
        get() {
            val book = book ?: return 0f
            val travel = book.travel(place) ?: return 0f
            return ((past - inside) / travel).coerceIn(0f, 1f)
        }

    /** How far the ayah in the band has scrolled inside it. */
    val scrolled: Int get() = past.coerceAtMost(inside).toInt()

    /** The wheel as it stands now, between two rests or on one; null while it has no ayah to stand on. */
    fun now(): WheelNow? {
        val book = book ?: return null
        val from = book.rest(place) ?: return null
        val over = between
        val to = if (over > 0f) book.rest(place + 1) else null
        return WheelNow(book.sizes, place, from, to ?: from, if (to == null) 0f else over)
    }

    /** Whether there is more of the ayah in the band [below] what it shows, or above it: while it rests there. */
    fun hasMore(below: Boolean): Boolean = between == 0f && if (below) past + 1f < inside else past >= 1f

    private val inside: Float get() = (book?.rest(place)?.inside ?: 0).toFloat()

    /**
     * The person is moving it: from the first touch that moves it until it rests, a throw among it. It is told from
     * the wheel's own rests and not from whether anything scrolls: between a finger that leaves and the throw that
     * follows nothing does, and the wheel is not at rest.
     */
    var isMoving by mutableStateOf(false)
        private set

    /** Whether the ayah at [place] is on the wheel now, or was a moment ago. */
    fun sees(place: Int): Boolean = place - this.place in -1..AFTER_THE_FAR

    /** Moves the wheel by [by] px of a finger's travel, onwards when positive; answers how much there was room for. */
    private fun roll(by: Float): Float {
        val book = book ?: return 0f
        if (!byItself && by != 0f) {
            isTheirs = true
            isMoving = true
        }
        return by - if (by > 0f) rollOn(by, book) else rollBack(by, book)
    }

    /** Onwards by [by]; answers what there was no room for: after the last ayah on hand the wheel stops at its end. */
    private fun rollOn(by: Float, book: WheelBook): Float {
        var left = by
        while (left > 0f) {
            val room = max(book.span(place) - past, 0f)
            if (left < room) {
                past += left
                left = 0f
            } else if (book.travel(place) == null) {
                past = book.span(place)
                return left - room
            } else {
                left -= room
                place += 1
                past = 0f
            }
        }
        return left
    }

    /** Back by [by], which is negative; answers what there was no room for: before the first it stops at its start. */
    private fun rollBack(by: Float, book: WheelBook): Float {
        var left = by
        while (left < 0f) {
            if (-left <= past) {
                past += left
                left = 0f
            } else {
                left += past
                past = 0f
                if (book.travel(place - 1) == null) return left
                place -= 1
                past = book.span(place)
            }
        }
        return left
    }

    /** Back where the reciter is, the wheel is the recitation's again. */
    fun letGo() {
        isTheirs = false
    }

    /** The wheel stands on [place], at once. */
    private fun stand(place: Int) {
        this.place = place
        past = 0f
    }

    /**
     * Rolls to the ayah at [to] in the design's time for the wheel ("slow: the wheel rolling"), or is there at once
     * where nothing may move ([still]). From far away it rolls the last ayahs of the way and does not run through
     * them all. An ayah that is in the band already is left as it is read, however far it has scrolled there.
     */
    private suspend fun rollTo(to: Int, still: Boolean) = scroll.scroll {
        val book = book ?: return@scroll stand(to)
        if (to == at || book.run.at(to) == null) return@scroll settle(0f, still)
        if (still) return@scroll stand(to)
        val near = if (to > place) to - ROLLED_THROUGH else to + ROLLED_THROUGH
        if (abs(to - place) > ROLLED_THROUGH) stand(if (book.run.at(near) != null) near else to)
        glide(distanceTo(to), velocity = 0f)
        stand(to)
    }

    /** With the reciter again, on the ayah at [reciter]: the wheel is the recitation's. */
    suspend fun follow(reciter: Int, still: Boolean) {
        returns = isTheirs
        isTheirs = false
        isMoving = false
        byItself = true
        try {
            if (at != reciter) {
                // A place far from here may have to be laid out first: the wheel holds what it shows until it is.
                withTimeoutOrNull(LAID_OUT_IN) { snapshotFlow { book?.reciterIsReady != false }.first { it } }
                rollTo(reciter, still)
            }
        } finally {
            byItself = false
            returns = false
        }
    }

    /** The person chose the ayah at [to], by a press or by name. */
    suspend fun choose(to: Int, still: Boolean) {
        isTheirs = true
        isMoving = true
        rollTo(to, still)
        isMoving = false
    }

    /** From here to the start of the ayah at [to], in px of travel. */
    private fun distanceTo(to: Int): Float {
        val book = book ?: return 0f
        return if (to > place) {
            (place until to).sumOf { book.span(it).toDouble() }.toFloat() - past
        } else {
            -(to until place).sumOf { book.span(it).toDouble() }.toFloat() - past
        }
    }

    /**
     * Where a throw that would carry the wheel [by] px comes to rest: there where that is inside a long ayah, and
     * otherwise at the nearest ayah to it. Null where that cannot be told yet: an ayah on the way is not laid out
     * (it is not waited for, and never laid out for this), or the way ends before it.
     */
    private fun landing(by: Float): Float? {
        val book = book ?: return null
        var on = place
        var over = past + by
        while (book.stands(on) && book.stands(on + 1) && over > book.span(on)) {
            over -= book.span(on)
            on += 1
        }
        while (over < 0f && book.stands(on - 1) && book.stands(on)) {
            on -= 1
            over += book.span(on)
        }
        val told = over >= 0f && book.stands(on) && book.stands(on + 1) && over <= book.span(on)
        return if (told) by + rest(on, over) - over else null
    }

    /** The nearest rest to [over] past the ayah at [on]. */
    private fun rest(on: Int, over: Float): Float {
        val book = book ?: return over
        val end = (book.rest(on)?.inside ?: 0).toFloat()
        val span = book.span(on)
        return if (over <= end) over else if (over - end < (span - end) / 2) end else span
    }

    /** To the next rest in the direction of [velocity] where it is a push, and otherwise to the nearest. */
    private suspend fun ScrollScope.settle(velocity: Float, still: Boolean, push: Float = Float.MAX_VALUE) {
        val book = book ?: return
        val to = when {
            past <= inside && abs(velocity) < push -> past
            velocity >= push -> if (past < inside) inside else book.span(place)
            velocity <= -push && past > inside -> inside
            velocity <= -push && past > 0f -> 0f
            velocity <= -push -> -(book.travel(place - 1) ?: 0f)
            else -> rest(place, past)
        }
        val by = to - past
        if (still) scrollBy(by) else glide(by, velocity)
        land()
    }

    /** What rounding left between the wheel and the rest it came to. */
    private fun land() {
        val book = book ?: return
        val span = book.span(place)
        if (book.travel(place) != null && span - past < 1f) {
            stand(place + 1)
        } else if (past < 1f) {
            past = 0f
        } else if (abs(past - inside) < 1f) {
            past = inside
        }
    }

    /**
     * Moves by [by] in the design's time for the wheel. From standing it is the design's own easing; taken over
     * from a throw it goes on at the throw's [velocity] and comes to rest without passing its place.
     */
    private suspend fun ScrollScope.glide(by: Float, velocity: Float) {
        if (by == 0f) return
        val pace = max(PACE, abs(velocity / by))
        val spec = if (velocity == 0f || velocity * by < 0f) {
            tween<Float>(Durations.slow, easing = Easings.standard)
        } else {
            spring(stiffness = pace * pace, visibilityThreshold = END)
        }
        var gone = 0f
        animate(0f, by, initialVelocity = velocity, animationSpec = spec) { now, _ ->
            scrollBy(now - gone)
            gone = now
        }
    }

    /**
     * What the wheel does when a finger throws it: it slows as every list on the phone does ([decay]), and where it
     * would stop between two ayahs its way is drawn out or in a little, from its start, so that it ends with an
     * ayah in the band. A throw too short for that goes on to the next ayah; a finger that only lets go leaves it
     * at the nearest. [push] is the least speed of a throw. With [still] the settling itself is not drawn.
     */
    fun thrown(decay: DecayAnimationSpec<Float>, push: Float, still: () -> Boolean) = object : FlingBehavior {
        override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
            goOn(initialVelocity)
            // Only where nothing took it over: a finger that caught it is moving it still.
            isMoving = false
            return 0f
        }

        private suspend fun ScrollScope.goOn(initialVelocity: Float) {
            val reach = decay.calculateTargetValue(0f, initialVelocity)
            var stretch = if (abs(reach) < 1f) 0f else landing(reach)?.let { it / reach }
            if (abs(initialVelocity) < push || (stretch != null && stretch !in STRETCH)) {
                return settle(initialVelocity, still(), push)
            }
            // As the phone's other lists: a throw is the person's own movement, whatever the phone's animations are.
            withContext(FullMotion) {
                var gone = 0f
                AnimationState(0f, initialVelocity).animateDecay(decay) {
                    if (stretch == null) {
                        val left = decay.calculateTargetValue(value, velocity) - value
                        stretch = landing(left)?.let { it / left }?.takeIf { it in STRETCH }
                    }
                    val by = (value - gone) * (stretch ?: 1f)
                    gone = value
                    // The end of what there is: it stops there.
                    if (abs(by - scrollBy(by)) > END) cancelAnimation()
                }
            }
            settle(0f, still())
        }
    }

    private object FullMotion : MotionDurationScale {
        override val scaleFactor = 1f
    }

    private companion object {
        const val HALF = 0.5f

        /** Less than this, in px, is no movement. */
        const val END = 0.5f

        /** From farther than this the wheel rolls only the last of the way. */
        const val ROLLED_THROUGH = 2

        /** The most a roll waits for its ayahs to be laid out ahead of it. */
        val LAID_OUT_IN = 300.milliseconds

        /** The pace, in a second, at which a movement without a swing is over in the wheel's 320 ms. */
        const val PACE = 28f

        /** How much a throw is drawn in or out so that it ends on an ayah: more than this would be felt. */
        val STRETCH = 0.6f..1.6f
    }
}
