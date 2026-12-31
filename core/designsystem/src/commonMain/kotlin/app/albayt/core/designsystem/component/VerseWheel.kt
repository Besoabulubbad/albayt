package app.albayt.core.designsystem.component

import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.MultiContentMeasurePolicy
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import app.albayt.core.designsystem.tokens.VerseSizes
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.PageFont
import app.albayt.core.model.QuranWord
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.ui.geometry.Size as DrawnSize

// The verse wheel of a live (design v10 L3a, L3d, L3h, L6a): how it looks, and what a finger and a screen reader do to
// it. Where each part stands at rest is WheelRest's, what it rolls through is WheelBook's, and how it moves is
// VerseWheelState's.

/**
 * A verse as the wheel and the fixed ayah draw it: the ayah's Mushaf [words], the last being its end mark, with the
 * [page] it is printed on and that page's [font]; and [spoken], what a screen reader hears of it: where it is, then
 * the verse's own words with their marks, never a font's codes.
 */
@Immutable
class WheelVerse(val words: List<QuranWord>, val page: Int, val font: PageFont, val spoken: String)

/** How the wheel stands to the recitation, as its head draws it. */
enum class WheelLook {
    /** The wheel rolls with the recitation: the four bars of a sound stand before the words (L3a). */
    Following,

    /** The person moved it to another ayah: the eye stands before the words (L3d). */
    Browsing,

    /** It holds where it was, or shows no place: a still grey dot stands before the words (L3h, L6a). */
    Held,
}

/**
 * The wheel's head (the board's `.lvh`): the ayah in the band as a chip ([place], «البقرة ١٥٢»), its [part] («الجزء
 * ٢»), and at the end the [state] in the wheel's own words («يتبع القارئ», «تتصفّح», «نتأكد من الموضع», «متوقف») with
 * the mark of its [look]. With no ayah in the band the chip and the part are not drawn.
 */
@Immutable
class WheelHead(val state: String, val look: WheelLook, val place: String? = null, val part: String? = null)

/**
 * What a screen reader is offered on the band, in the screen's words: to move it to the ayah after ([next]) and to
 * the one before ([previous]); and what a press on an ayah beside the band does ([pick]: «اختر هذه الآية»).
 */
@Immutable
class WheelWords(val next: String, val previous: String, val pick: String)

/**
 * A word of the ayah the wheel holds, for whoever may nudge the reciter at one (M2, M2b): [marked] is its place in the
 * ayah, from the first, and has the wavy line under it. While that ayah rests in the band a press on a word of it is
 * [onPress] with the word's place, and a press beside every word is [onPress] with none.
 *
 * A screen reader has no word to press: it is offered the mark on the word after by name ([next]), and no mark
 * ([none]); and it hears [state] of the band, which says the word that is marked.
 */
@Immutable
class WheelWord(
    val marked: Int?,
    val onPress: ((Int?) -> Unit)?,
    val next: String,
    val none: String,
    val state: String? = null,
)

/**
 * The verse wheel (the board's `.lv`; L3a, L3d, L6a): one `surface` card of radius `card` that rolls through the
 * ayahs of [run]. [reciter] is the place of the reciter's ayah, and [browsed] that of the ayah the person holds, or
 * null while the wheel is the recitation's.
 *
 * - **Its head** says which ayah the band holds and how the wheel stands to the recitation: [head] is asked for it
 *   with the ayah in the band, and whether the person browses.
 * - **The band** holds its ayah at the wheel's large size (`verseSize.wheelCurrent`), on `bg` at radius `inner`. It
 *   is never cut: a verse taller than the room takes what the foot leaves free under it too, and scrolls inside the
 *   band, whose edges say where there is more of it. While the person browses it has an `accentInk` outline
 *   (`.ia.c.usr`).
 * - **Around it,** at the smaller size (`verseSize.wheelNeighbour`) in `textMuted`: the last two lines of the ayah
 *   before over it, the first two of the one after under it, and under that the one after, faded. They take the
 *   room the band leaves, and from large text (150%) the far one is not drawn; [short] draws neither the one before
 *   nor the far one (Z3).
 * - **The reciter's ayah keeps its mark** while the person browses, [here] («القارئ هنا») with the four bars, on `bg`.
 * - **[word]:** a word of the ayah the wheel holds, the reciter's or the one it was rolled to, may be pressed, and is
 *   marked, for whoever runs the live (M2b).
 * - **[back]:** the dark pill over the wheel's foot («عُد مع القارئ ، الآية ١٥٢»), while the person browses.
 * - **[loudness]:** how loud the reciter's voice is as it is heard (0 to 1): the bars of the head and of his mark
 *   live with it. Without it they stand as the board draws them.
 * - **[foot]:** what stands at the card's foot under the verses: the line of help ([WheelHelp]), or what a screen has
 *   to say there in its place. Its height is the verses' loss, so one that changes keeps one height ([SteadyRoom]),
 *   and what of it stands empty is lent to an ayah taller than its room.
 *
 * **It rolls with the finger.** The band is a lens: the ayahs pass through it at its size, under the finger that
 * moves them, and leave and enter from behind it at the smaller one, as a wheel's do. A throw goes on as any list's
 * on the phone, and ends with an ayah in the band. A press on an ayah beside the band rolls it in; so do the two
 * moves a screen reader is offered on the band by name ([words]). Where the wheel is in the person's hand is told by
 * [onHeld]: the ayah in the band, and whether it is still moving, four times a second while it does and once when it
 * rests. Without [onHeld] the wheel holds still.
 *
 * **It rolls with the recitation:** when [reciter] changes and the person holds nothing, and when they let go
 * ([browsed] is null again), in the design's time for it (`motion.slow`). With reduced motion it is there at once,
 * and a finger still moves it.
 *
 * What it draws is laid out ahead of it, away from the screen's thread, in the fonts [run] gives; until the first
 * ayahs are, its room is empty. [still] is for a picture: they are laid out where they stand, and nothing moves.
 *
 * A screen reader hears each ayah as one thing, by [WheelVerse.spoken], and an ayah beside the band is a button.
 */
// The ayahs, where the reciter and the person are, the words, and what a movement tells: each is one thing.
@Suppress("LongParameterList")
@Composable
fun VerseWheel(
    run: WheelRun,
    reciter: Int,
    head: @Composable (at: Int, browses: Boolean) -> WheelHead,
    modifier: Modifier = Modifier,
    browsed: Int? = null,
    onHeld: ((at: Int, moving: Boolean) -> Unit)? = null,
    words: WheelWords? = null,
    here: String? = null,
    word: WheelWord? = null,
    back: LiveAct? = null,
    loudness: (() -> Float)? = null,
    short: Boolean = false,
    still: Boolean = false,
    foot: (@Composable () -> Unit)? = null,
) {
    val wheel = remember { VerseWheelState(browsed ?: reciter) }
    val stands = still || LocalReducedMotion.current
    WheelFollows(wheel, reciter, held = browsed != null, holdsStill = onHeld == null, still = stands)
    WheelTells(wheel, reciter, onHeld)
    // Whose the wheel is. It is the person's from their first touch, before anybody was told of it.
    val theirs = browsed != null || wheel.isTheirs
    WheelCard(
        modifier = modifier,
        // The verses are what a finger rolls. On the head and the foot it moves the page, where that is the taller.
        rolls = Modifier.thrownBy(wheel, enabled = onHeld != null, still = stands),
        head = { HeadNow(wheel, reciter, theirs, loudness, head) },
        foot = foot,
    ) {
        BoxWithConstraints(Modifier.clipToBounds()) {
            val book = rememberWheelBook(
                wheel = wheel,
                run = run,
                reciter = reciter,
                marked = here.takeIf { theirs || wheel.returns },
                room = constraints,
                short = short,
                ahead = !still,
            )
            wheel.takes(book)
            if (still || rememberStands(wheel, book)) {
                val press = onHeld?.let { rememberChoosing(wheel, words, stands) }
                WheelBeside(wheel, book.sizes, here?.let { ReciterMark(it, loudness) }, press)
                WheelBand(
                    wheel,
                    press,
                    word?.let { BandWord(browsed ?: reciter, it) },
                ) { theirs && wheel.at != reciter }
                BandGoesOn(wheel)
            }
        }
        if (back != null && theirs) {
            Box(Modifier.inTheRoomThatStays(), contentAlignment = Alignment.BottomCenter) {
                BackNow(wheel, reciter, back, Modifier.padding(bottom = Space.s4))
            }
        }
    }
}

/** As tall as the verses' room always is: what an ayah has besides is lent, and is the foot's. */
private fun Modifier.inTheRoomThatStays() = layout { inside, room ->
    val stays = inside.measure(Constraints.fixed(room.maxWidth, room.minHeight))
    layout(stays.width, stays.height) { stays.placeRelative(0, 0) }
}

// The two parts that change with every ayah a rolling wheel passes, each drawn anew by itself.

@Composable
private fun HeadNow(
    wheel: VerseWheelState,
    reciter: Int,
    theirs: Boolean,
    loudness: (() -> Float)?,
    head: @Composable (at: Int, browses: Boolean) -> WheelHead,
) = WheelHeadRow(head(wheel.at, theirs && wheel.at != reciter), loudness)

@Composable
private fun BackNow(wheel: VerseWheelState, reciter: Int, back: LiveAct, modifier: Modifier) {
    if (wheel.at != reciter) BackPill(back, modifier)
}

/**
 * The verse wheel with no verse in it (L3h): its [head], [empty] in the band's place in `textMuted`, and the same
 * [foot] as with one. The wheel shows no verse it was not given.
 */
@Composable
fun VerseWheel(
    head: WheelHead,
    modifier: Modifier = Modifier,
    empty: String? = null,
    foot: (@Composable () -> Unit)? = null,
) {
    val colors = AppTheme.colors
    WheelCard(head = { WheelHeadRow(head) }, foot = foot, modifier = modifier) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = Space.s6)
                    .background(colors.bg, RoundedCornerShape(Radius.inner))
                    .padding(horizontal = Space.s10, vertical = Space.s8),
            ) {
                if (empty != null) {
                    BasicText(
                        empty,
                        style = AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center),
                        modifier = Modifier.fillMaxWidth().padding(vertical = Space.s16),
                    )
                }
            }
        }
    }
}

/** The line of help at the wheel's foot (the board's `.lvf`), in `meta`: «اسحب لتقرأ ما قبلها وما بعدها …». */
@Composable
fun WheelHelp(text: String) {
    BasicText(
        text,
        style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted, textAlign = TextAlign.Center),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Space.s12, end = Space.s12, top = Space.s6, bottom = Space.s10),
    )
}

/**
 * The pill that returns the wheel to the reciter, at the wheel's foot in place of its help and not over its verses:
 * from large text on it would cover what little of the ayah the wheel has room for.
 */
@Composable
fun WheelBack(act: LiveAct) = Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { BackPill(act) }

/**
 * The wheel's card: its [head], the room its verses stand in, which is what the other two leave and which a finger
 * [rolls], and its [foot]. The least it can be given and still show a verse is its least height
 * ([WheelCardPolicy]): [LiveMiddle] gives it no less.
 */
@Composable
private fun WheelCard(
    head: @Composable () -> Unit,
    foot: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    rolls: Modifier = Modifier,
    verses: @Composable BoxScope.() -> Unit,
) {
    val colors = AppTheme.colors
    val under: @Composable () -> Unit = { if (foot != null) foot() else Spacer(Modifier.height(Space.s10)) }
    Layout(
        contents = listOf(
            head,
            {
                Box(
                    rolls.fillMaxWidth().padding(horizontal = Space.s10),
                    propagateMinConstraints = true,
                    content = verses,
                )
            },
            under,
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Space.screenGutter, end = Space.screenGutter, bottom = Space.s8)
            .background(colors.surface, RoundedCornerShape(Radius.card)),
        measurePolicy = LocalWheelSight.current.let { sight -> remember(sight) { WheelCardPolicy(sight) } },
    )
}

/**
 * The head over the verses over the foot. The verses are given what the two leave of the card's height for good, as
 * their least, and with it what stands empty at the foot's top now ([SaidFrom]), as their most: so far as either is in
 * [sight].
 */
private class WheelCardPolicy(private val sight: WheelSight?) : MultiContentMeasurePolicy {
    override fun MeasureScope.measure(measurables: List<List<Measurable>>, constraints: Constraints): MeasureResult {
        val loose = constraints.copy(minHeight = 0)
        val (heads, verses, feet) = measurables
        val over = heads.map { it.measure(loose) }
        val under = feet.map { it.measure(loose) }
        val room = (constraints.maxHeight - over.sumOf { it.height } - under.sumOf { it.height }).coerceAtLeast(0)
        val empty = under.minOfOrNull { it[SaidFrom] }?.takeIf { it != AlignmentLine.Unspecified } ?: 0
        val inSight = (sight?.fold ?: Int.MAX_VALUE) - over.sumOf { it.height } - room - GOES_OUT.roundToPx()
        val free = min(empty, inSight).coerceAtLeast(0)
        val width = constraints.maxWidth
        val wheel = verses.map { it.measure(Constraints(width, width, minHeight = room, maxHeight = room + free)) }
        val head = over.sumOf { it.height }
        return layout(width, constraints.maxHeight, mapOf(VersesFrom to head, VersesEnd to head + room)) {
            stack(over, from = 0)
            stack(wheel, from = head)
            stack(under, from = head + room)
        }
    }

    private fun Placeable.PlacementScope.stack(parts: List<Placeable>, from: Int) {
        var y = from
        parts.forEach { part ->
            part.placeRelative(0, y)
            y += part.height
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(
        measurables: List<List<IntrinsicMeasurable>>,
        width: Int,
    ): Int {
        // The verses are not asked: they take whatever they are given.
        val (heads, _, feet) = measurables
        val least = min(VERSES_LEAST.roundToPx(), sight?.room ?: Int.MAX_VALUE)
        return (heads + feet).sumOf { it.minIntrinsicHeight(width) } + least
    }
}

// What moves it.

/** The finger moves the [wheel], and throws it. */
@Composable
private fun Modifier.thrownBy(wheel: VerseWheelState, enabled: Boolean, still: Boolean): Modifier {
    val decay = rememberSplineBasedDecay<Float>()
    val push = with(LocalDensity.current) { PUSH.toPx() }
    val stands = rememberUpdatedState(still)
    val fling = remember(wheel, decay, push) { wheel.thrown(decay, push) { stands.value } }
    // A drag up brings the next ayah into the band, as a list's does.
    return scrollable(wheel.scroll, Orientation.Vertical, enabled, reverseDirection = true, flingBehavior = fling)
}

/** The wheel goes with the recitation for as long as the person does not hold it, or may not. */
@Composable
private fun WheelFollows(
    wheel: VerseWheelState,
    reciter: Int,
    held: Boolean,
    holdsStill: Boolean,
    still: Boolean,
) {
    val stands = rememberUpdatedState(still)
    LaunchedEffect(wheel, reciter, held, holdsStill) {
        if (!held || holdsStill) wheel.follow(reciter, stands.value)
    }
}

/** What the person does with the wheel is told, as [VerseWheel] says. */
@Composable
private fun WheelTells(wheel: VerseWheelState, reciter: Int, onHeld: ((Int, Boolean) -> Unit)?) {
    val told = rememberUpdatedState(onHeld)
    val with = rememberUpdatedState(reciter)
    LaunchedEffect(wheel) {
        snapshotFlow { if (wheel.isTheirs) wheel.at to wheel.isMoving else null }.collect { held ->
            val (at, moving) = held ?: return@collect
            told.value?.invoke(at, moving)
            when {
                moving -> withTimeoutOrNull(TOLD_EVERY) { snapshotFlow { wheel.isMoving }.first { !it } }
                // Rolled back to where the reciter is: it goes with him again.
                at == with.value -> wheel.letGo()
            }
        }
    }
}

/** What a press on an ayah beside the band does, and what a screen reader is told of it and offered on the band. */
private class Choosing(val words: WheelWords?, val choose: (Int) -> Unit)

@Composable
private fun rememberChoosing(wheel: VerseWheelState, words: WheelWords?, still: Boolean): Choosing {
    val scope = rememberCoroutineScope()
    return remember(wheel, words, still, scope) {
        Choosing(words) { place -> scope.launch { wheel.choose(place, still) } }
    }
}

// What it draws.

/** The ayahs as the wheel reads them in its [room], laid out [ahead] of it for as long as it stands. */
@Suppress("LongParameterList") // where it is, what it holds, and the room it has
@Composable
private fun rememberWheelBook(
    wheel: VerseWheelState,
    run: WheelRun,
    reciter: Int,
    marked: String?,
    room: Constraints,
    short: Boolean,
    ahead: Boolean,
): WheelBook {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val band = AppTheme.verse(VerseSizes.wheelCurrent)
    val beside = AppTheme.verse(VerseSizes.wheelNeighbour)
    val markStyle = AppTheme.text.captionStrong
    val shelf = remember(wheel, room.maxWidth, band, beside, density) {
        with(density) {
            val setting = WheelSetting(
                band = VerseSetting(band, measurer, density),
                bandWidth = room.maxWidth - 2 * Space.s10.roundToPx(),
                beside = VerseSetting(beside, measurer, density),
                besideWidth = room.maxWidth - 2 * Space.s8.roundToPx(),
            )
            WheelShelf(setting, wheel)
        }
    }
    val far = !short && density.fontScale < TextScales.large
    val sizes = remember(shelf, room.minHeight, room.maxHeight, marked, markStyle, short, far) {
        with(density) {
            val words = marked?.let { measurer.measure(it, markStyle, maxLines = 1).size.height } ?: 0
            WheelSizes(
                height = room.minHeight,
                more = room.maxHeight - room.minHeight,
                line = beside.fontSize.toPx() * VerseSizes.lineHeight,
                bandMargin = Space.s6.roundToPx(),
                bandPad = Space.s8.roundToPx(),
                besidePad = Space.s4.roundToPx(),
                mark = max(words, BARS_HEIGHT.roundToPx()) + 3 * Space.s2.roundToPx(),
                showsBefore = !short,
                showsFar = far,
            )
        }
    }
    val book = remember(run, shelf, sizes, reciter, marked != null) {
        WheelBook(run, shelf, sizes, reciter, marked != null)
    }
    val latest = rememberUpdatedState(book)
    if (ahead) LaunchedEffect(shelf) { shelf.keepReady { latest.value } }
    return book
}

/** Whether the first ayahs of the wheel were laid out, for it to be drawn. Once they were, it stays drawn. */
@Composable
private fun rememberStands(wheel: VerseWheelState, book: WheelBook): Boolean {
    val stood = remember(book.shelf) { BooleanArray(1) }
    // What is ready is read only until then: nothing here is composed anew for an ayah laid out later.
    if (!stood[0]) stood[0] = book.shelf.near >= 0 && book.stands(wheel.place)
    return stood[0]
}

/** «القارئ هنا» in the screen's [words], with how loud his voice is where that is known. */
private data class ReciterMark(val words: String, val loudness: (() -> Float)?)

/**
 * One of the places beside the band where a verse is drawn: the ayah [away] from the one the wheel stands on, gone past
 * the band ([over]) or still to come. The places stay as the wheel rolls, and each draws whichever ayah is there: an
 * ayah that passes composes nothing.
 */
private enum class Side(val away: Int, val over: Boolean, val atRest: Boolean) {
    Before(-1, over = true, atRest = true),

    /** The band's own ayah on its way out of it, and the one that follows the far one in: on the way alone. */
    Leaving(0, over = true, atRest = false),
    After(1, over = false, atRest = true),
    Far(2, over = false, atRest = true),
    Coming(AFTER_THE_FAR, over = false, atRest = false),
}

/** The ayah [away] from the one the wheel stands on, laid out; read anew wherever the wheel has moved on. */
private fun VerseWheelState.verse(away: Int): ReadyVerse? = book?.run {
    shelf.near
    shelf.ready(place + away, run)
}

/** The ayahs beside the band: they go behind it, and come from behind it. */
@Composable
private fun WheelBeside(wheel: VerseWheelState, sizes: WheelSizes, here: ReciterMark?, press: Choosing?) {
    val sides = remember(sizes.showsBefore) { Side.entries.filter { !it.over || sizes.showsBefore } }
    Layout(
        content = { sides.forEach { side -> Beside(side, wheel, sizes.showsFar, here, press) } },
        modifier = Modifier.fillMaxSize(),
    ) { measurables, room ->
        val blocks = measurables.map { it.measure(Constraints.fixedWidth(room.maxWidth)) }
        layout(room.maxWidth, room.maxHeight) {
            val now = wheel.now()
            blocks.forEachIndexed { index, block ->
                val side = sides[index]
                val at = now?.beside(wheel.place + side.away, side.over) ?: return@forEachIndexed
                block.placeWithLayer(0, at.top.roundToInt()) {
                    alpha = at.alpha
                    // On its way each stroke is drawn fainter by itself, which costs the phone least. Where two letters
                    // join they lie over each other, and would show darker there: so a verse that stands is drawn
                    // whole, and faded as one.
                    compositingStrategy =
                        if (now.isAtRest) CompositingStrategy.Auto else CompositingStrategy.ModulateAlpha
                }
            }
        }
    }
}

/** An ayah beside the band: some of its lines, muted, with the reciter's mark over it where he is there. */
@Composable
private fun Beside(side: Side, wheel: VerseWheelState, showsFar: Boolean, here: ReciterMark?, press: Choosing?) {
    val colors = AppTheme.colors
    val look = remember(colors.textMuted) { VerseLook(colors.textMuted) }
    val trail = remember(colors.surface) { Trail(colors.surface) }
    val beside = { wheel.now()?.beside(wheel.place + side.away, side.over) }
    val there by remember(side, wheel) { derivedStateOf { wheel.verse(side.away) != null } }
    val hisAyah by remember(side, wheel) {
        derivedStateOf { wheel.book?.run { marked && reciter == wheel.place + side.away } == true }
    }
    val mark = here.takeIf { hisAyah }
    // It is there to be heard and pressed where a wheel at rest draws an ayah.
    val seen = there && side.atRest && (side != Side.Far || showsFar)
    val format = AppFormatter(LocalAppLanguage.current)
    val does = if (press != null && seen) {
        val shape = RoundedCornerShape(Radius.inner)
        val choose = { press.choose(wheel.place + side.away) }
        Modifier.tappable(shape, Role.Button, choose, ringInside = true, does = press.words?.pick)
    } else {
        Modifier
    }
    Layout(
        content = {
            val shown = { beside()?.lines?.takeIf { it > 0 }?.let { wheel.verse(side.away)?.cut(it, side.over) } }
            VerseLinesOf(look, trail, seen, shown) { beside()?.cut }
            if (mark != null) HereMark(mark)
        },
        modifier = does
            .clearAndSetSemantics {
                val said = listOfNotNull(mark?.words, wheel.spoken(side.away))
                if (seen) contentDescription = format.heard(said)
            }
            .padding(horizontal = Space.s8, vertical = Space.s4),
    ) { measurables, limits ->
        val words = measurables.first().measure(Constraints.fixedWidth(limits.maxWidth))
        val over = measurables.getOrNull(1)?.measure(Constraints())
        // With no room for a line of the verse, nothing of it is drawn: its mark never stands alone.
        val isShown = words.height > 0
        val height = over?.height ?: 0
        layout(limits.maxWidth, if (isShown) height + words.height else 0) {
            if (isShown) {
                over?.placeRelative(0, 0)
                words.place(0, height)
            }
        }
    }
}

/** What a screen reader hears of the ayah [away] from the one the wheel stands on. */
private fun VerseWheelState.spoken(away: Int): String? = book?.run { run.at(place + away) }?.spoken

/**
 * The lines of a verse that are [shown], drawn as they were laid out, and [cut] of them while the wheel rolls between
 * two rests that do not show as many. Where it has more lines than are shown, it [trail]s off toward them.
 */
@Composable
private fun VerseLinesOf(
    look: VerseLook,
    trail: Trail,
    seen: Boolean,
    shown: () -> PlacedVerse?,
    cut: () -> Float?,
) {
    Layout(
        modifier = Modifier
            .drawBehind {
                val verse = shown() ?: return@drawBehind
                clipRect(bottom = size.height * (cut() ?: 1f)) {
                    draw(verse, look)
                    with(trail) { over(verse) }
                }
            }
            .then(if (seen) toldToProbe(shown) else Modifier),
        measurePolicy = MeasurePolicy { _, limits -> layout(limits.maxWidth, shown()?.height ?: 0) {} },
    )
}

/**
 * How an ayah beside the band says that it goes on: the line at the edge where its other lines are left out fades
 * into the [card] it stands on, from nothing a quarter into the line ([TRAIL_BEGINS]) to [TRAILS_TO] at the cut.
 * An ayah whose first lines stand under the band would else read on into the first lines of the next as one
 * passage, which is not the Quran's text; one that is shown whole ends in its own mark and is not touched. The veil
 * is the card's own colour drawn over the words, so it costs a rectangle and no layer, and rolls with its ayah.
 */
private class Trail(private val card: Color) {
    private var line = 0f
    private var toTheCut: Brush? = null
    private var fromTheCut: Brush? = null

    fun DrawScope.over(verse: PlacedVerse) {
        val lifted = verse.lifted ?: return
        if (verse.line != line) {
            line = verse.line
            val clear = card.copy(alpha = 0f)
            val veiled = card.copy(alpha = TRAILS_TO)
            val begins = line * TRAIL_BEGINS
            toTheCut = Brush.verticalGradient(listOf(clear, veiled), startY = begins, endY = line)
            fromTheCut = Brush.verticalGradient(listOf(veiled, clear), startY = 0f, endY = line - begins)
        }
        // Its last lines are shown: the cut is over them. Its first: under them.
        val over = lifted > 0f
        val brush = (if (over) fromTheCut else toTheCut) ?: return
        translate(top = if (over) 0f else size.height - line) { drawRect(brush, size = DrawnSize(size.width, line)) }
    }
}

/** How much of the card's colour stands over the words at the edge where an ayah beside the band is cut. */
private const val TRAILS_TO = 0.8f

/** How far into the edge line the fade begins, from its near side: the heads of its letters stay as they are. */
private const val TRAIL_BEGINS = 0.25f

/**
 * The band: the ayah the wheel holds, whole, or two on their way through it. The box grows and shrinks from the one's
 * size to the other's as they pass.
 */
@Composable
private fun WheelBand(wheel: VerseWheelState, press: Choosing?, word: BandWord?, browses: () -> Boolean) {
    val colors = AppTheme.colors
    val look = remember(colors.text) { VerseLook(colors.text) }
    Layout(
        content = {
            BandVerse(wheel, 0, look, word)
            BandVerse(wheel, 1, look, word)
            BandSaid(wheel, press, word)
        },
        modifier = Modifier.fillMaxSize().drawWithContent {
            val now = wheel.now() ?: return@drawWithContent
            val corner = CornerRadius(Radius.inner.toPx())
            drawRoundRect(colors.bg, Offset(0f, now.bandTop), DrawnSize(size.width, now.bandHeight), corner)
            // A verse that passes, or one taller than the band, goes on to the band's own edge.
            clipRect(top = now.bandTop, bottom = now.bandTop + now.bandHeight) {
                this@drawWithContent.drawContent()
            }
            if (browses()) bandOutline(now, colors.accentInk)
        },
    ) { (stands, comes, said), room ->
        val pad = Space.s10.roundToPx()
        val words = listOf(stands, comes).map { it.measure(Constraints.fixedWidth(room.maxWidth - 2 * pad)) }
        val rest = wheel.book?.rest(wheel.at)
        val heard = said.measure(Constraints.fixed(room.maxWidth, rest?.bandHeight ?: 0))
        layout(room.maxWidth, room.maxHeight) {
            val now = wheel.now() ?: return@layout
            words.forEachIndexed { away, verse ->
                val top = now.inBand(wheel.place + away, wheel.scrolled) ?: return@forEachIndexed
                verse.placeWithLayer(pad, top.roundToInt())
            }
            heard.place(0, rest?.bandTop ?: 0)
        }
    }
}

/**
 * On the edge of a band that its ayah goes on past: a small arrow under it while there is more below, and over it once
 * something has gone out above. It says no more than that and takes no touch: the whole band is what a finger moves.
 */
@Composable
private fun BandGoesOn(wheel: VerseWheelState) = Layout(
    content = {
        GoesOnMark(Modifier)
        GoesOnMark(Modifier.rotate(HALF_TURN))
    },
    modifier = Modifier.fillMaxSize().clearAndSetSemantics { },
) { marks, room ->
    val (down, up) = marks.map { it.measure(Constraints()) }
    layout(room.maxWidth, room.maxHeight) {
        val now = wheel.now() ?: return@layout
        val x = (room.maxWidth - down.width) / 2
        val over = GOES_OUT.roundToPx()
        if (wheel.hasMore(below = true)) {
            down.place(x, (now.bandTop + now.bandHeight).roundToInt() - down.height + over)
        }
        if (wheel.hasMore(below = false)) up.place(x, now.bandTop.roundToInt() - over)
    }
}

/** The arrow of an edge that something goes on past: the wheel's band, and a page whose chat is out of sight. */
@Composable
internal fun GoesOnMark(modifier: Modifier = Modifier) = Box(
    modifier.size(GOES_ON).background(AppTheme.colors.accentTint, CircleShape),
    contentAlignment = Alignment.Center,
) {
    Icon(AppIcon.Expand, contentDescription = null, tint = AppTheme.colors.text, size = Size.iconMini)
}

/** The band's outline while the person browses, just inside its edge. */
private fun DrawScope.bandOutline(now: WheelNow, color: Color) {
    val width = Border.strong.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(width / 2, now.bandTop + width / 2),
        size = DrawnSize(size.width - width, now.bandHeight - width),
        cornerRadius = CornerRadius(Radius.inner.toPx() - width / 2),
        style = Stroke(width),
    )
}

/** The ayah [away] from the one the wheel stands on, whole, at the band's size, drawn as it was laid out. */
@Composable
private fun BandVerse(wheel: VerseWheelState, away: Int, look: VerseLook, word: BandWord?) {
    val verse = { wheel.verse(away)?.band }
    val accent = AppTheme.colors.accentInk
    // The words around the marked one: its own line's, and the next one's.
    val measurer = rememberTextMeasurer(cacheSize = WORDS_AROUND)
    Layout(
        modifier = Modifier
            .drawBehind {
                val placed = verse() ?: return@drawBehind
                draw(placed, look)
                word?.markedIn(wheel, wheel.place + away)?.let { underWord(placed, it, accent, measurer) }
            }
            .then(toldToProbe(verse)),
        measurePolicy = MeasurePolicy { _, limits -> layout(limits.maxWidth, verse()?.height ?: 0) {} },
    )
}

/** What a screen reader hears of the band, in its place: the ayah in it, and the two moves by name. */
@Composable
private fun BandSaid(wheel: VerseWheelState, press: Choosing?, word: BandWord?) {
    val words = press?.words
    val pad = with(LocalDensity.current) { Space.s10.toPx() }
    val now by rememberUpdatedState(word)
    val pressed = if (word?.of?.onPress == null) {
        Modifier
    } else {
        Modifier.pointerInput(wheel) { detectTapGestures { at -> now?.pressed(wheel, at - Offset(pad, 0f)) } }
    }
    Box(
        pressed.semantics {
            contentDescription = wheel.spoken(wheel.at - wheel.place).orEmpty()
            word?.of?.state?.takeIf { wheel.at == word.held }?.let { stateDescription = it }
            val moves = if (press == null || words == null) {
                emptyList()
            } else {
                listOf(
                    CustomAccessibilityAction(words.next) {
                        press.choose(wheel.at + 1)
                        true
                    },
                    CustomAccessibilityAction(words.previous) {
                        press.choose(wheel.at - 1)
                        true
                    },
                )
            }
            val marks = word?.offered(wheel).orEmpty()
            if (moves.isNotEmpty() || marks.isNotEmpty()) customActions = moves + marks
        },
    )
}

/** The word that is marked or pressed of the ayah at [held], which is the one the wheel was last told to hold. */
private class BandWord(val held: Int, val of: WheelWord) {
    private fun words(wheel: VerseWheelState): List<QuranWord> =
        wheel.book?.run?.at(held)?.words.orEmpty().filter { !it.isAyahEnd }

    /** Which of the drawn words of the ayah at [at] is marked: none of any ayah but the held one. */
    fun markedIn(wheel: VerseWheelState, at: Int): Int? = of.marked?.takeIf { at == held }
        ?.let { marked -> words(wheel).indexOfFirst { it.position == marked } }?.takeIf { it >= 0 }

    /** A press [at] a place in the band, from the verse's own right to left edge and the band's top. */
    fun pressed(wheel: VerseWheelState, at: Offset) {
        val now = wheel.now()
        val onPress = of.onPress ?: return
        if (now == null || !now.isAtRest || wheel.place != held) return
        val top = now.inBand(held, wheel.scrolled) ?: return
        val drawn = wheel.verse(0)?.band?.wordAt(Offset(at.x, at.y - (top - now.bandTop)))
        onPress(drawn?.let { words(wheel).getOrNull(it) }?.position)
    }

    /** What a screen reader is offered on the band while the held ayah is in it: the next word, and none. */
    fun offered(wheel: VerseWheelState): List<CustomAccessibilityAction> {
        val onPress = of.onPress?.takeIf { wheel.at == held } ?: return emptyList()
        val places = words(wheel).map { it.position }
        val next = places.getOrNull(places.indexOf(of.marked) + 1)
        return listOfNotNull(
            next?.let {
                CustomAccessibilityAction(of.next) {
                    onPress(it)
                    true
                }
            },
            of.marked?.let {
                CustomAccessibilityAction(of.none) {
                    onPress(null)
                    true
                }
            },
        )
    }
}

@Composable
private fun WheelHeadRow(head: WheelHead, loudness: (() -> Float)? = null) {
    val colors = AppTheme.colors
    val meta = AppTheme.text.meta.copy(color = colors.textMuted)
    // From large text the head takes two lines: where the band is, then how the wheel stands (Z7).
    val wraps = LocalDensity.current.fontScale >= TextScales.large
    val state: @Composable () -> Unit = {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Space.s6),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (head.look) {
                WheelLook.Following -> OnAirBars(loudness = loudness)
                WheelLook.Browsing ->
                    Icon(AppIcon.Watch, contentDescription = null, tint = colors.textMuted, size = Size.iconMini)
                WheelLook.Held -> Box(Modifier.size(Measure.dot).background(colors.line, CircleShape))
            }
            BasicText(head.state, style = meta)
        }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = Space.s14, end = Space.s14, top = Space.s10, bottom = Space.s6)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(Space.s4),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s8), verticalAlignment = Alignment.CenterVertically) {
            if (head.place != null) VerseChip(head.place)
            if (head.part != null) BasicText(head.part, style = meta)
            Spacer(Modifier.weight(1f))
            if (!wraps) state()
        }
        if (wraps) state()
    }
}

/** The chip that names an ayah (the board's `.vchip`): `accentTint` at radius `pill`, its words in `meta`. */
@Composable
internal fun VerseChip(text: String) {
    val colors = AppTheme.colors
    BasicText(
        text,
        style = AppTheme.text.meta.copy(color = colors.onAccentTint),
        maxLines = 1,
        modifier = Modifier
            .background(colors.accentTint, RoundedCornerShape(Radius.pill))
            .padding(horizontal = Space.s8, vertical = Space.s2),
    )
}

/** «القارئ هنا» (the board's `.here`): the four bars and the words in `captionStrong`, in a pill of `bg`. */
@Composable
private fun HereMark(mark: ReciterMark) {
    val colors = AppTheme.colors
    Row(
        Modifier
            .padding(bottom = Space.s2)
            .background(colors.bg, RoundedCornerShape(Radius.pill))
            .padding(horizontal = Space.s8, vertical = Space.s2),
        horizontalArrangement = Arrangement.spacedBy(Space.s6),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OnAirBars(loudness = mark.loudness)
        BasicText(mark.words, style = AppTheme.text.captionStrong.copy(color = colors.text), maxLines = 1)
    }
}

/**
 * The pill that returns the wheel to the reciter (the board's `.backpill`): `text` behind words in `label` in `bg`,
 * the arrow before them. Its body is as the board draws it, inside a whole target to touch.
 */
@Composable
private fun BackPill(act: LiveAct, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    TouchTarget(modifier.tappable(shape, Role.Button, act.onClick, ink = colors.bg)) {
        Row(
            Modifier.background(colors.text, shape).padding(horizontal = Space.s14, vertical = Space.s8),
            horizontalArrangement = Arrangement.spacedBy(Space.s6),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(AppIcon.Expand, contentDescription = null, tint = colors.bg, size = Size.iconSmall)
            BasicText(act.label, style = AppTheme.text.label.copy(color = colors.bg))
        }
    }
}

/** How many words may stand around a marked one: kept laid out while the wheel moves. */
private const val WORDS_AROUND = 16

/** The least room of the verses: a line and a half of them at the largest text, with the band's own edges. */
private val VERSES_LEAST: Dp = 140.dp

/** The mark of a band whose ayah goes on: how wide, and how far of it stands outside the band's edge. */
private val GOES_ON: Dp = 22.dp
private val GOES_OUT: Dp = 6.dp
private const val HALF_TURN = 180f

/** The least speed of a throw, in dp a second: slower than this a finger has only let go. */
private val PUSH: Dp = 400.dp

/** While the person moves the wheel, how often it is told where they are. */
private val TOLD_EVERY = 250.milliseconds
