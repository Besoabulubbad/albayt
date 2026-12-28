package app.albayt.core.testing.film

import android.graphics.RectF
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.ThemeMode
import app.albayt.core.localization.AppLanguage
import kotlin.math.abs

/**
 * The stage of the main page's moving pictures (`tooling/face/film.sh`): two phones side by side, each in a thin edge
 * and named under it, and a line of words below them. What a phone shows is the caller's, and is always the app's own.
 *
 * The page shows it small, so its names and its words are drawn larger than an app's own ([LARGER]).
 */
object Stage {
    /** Its sizes in dp, and the pixels of a dp: a picture a thousand pixels wide. */
    const val WIDE = 816
    const val HIGH = 1104
    const val DENSITY = 1.225f

    /** The window it is drawn in, for a test's qualifiers. */
    const val WINDOW = "w${WIDE}dp-h${HIGH}dp-port-notnight-196dpi"

    /** A phone's whole screen, with the strip of its clock and the strip of its line among it. */
    const val SCREEN_WIDE = 360
    const val SCREEN_HIGH = 880
    const val TOP_BAR = 30
    const val FOOT_BAR = 20

    /** How far down the words under the phones begin. */
    internal const val WORDS = 1004
    internal const val LARGER = 2f
    internal const val EDGE = 8
    internal const val BEZEL = 6
    internal const val CORNER = 46

    /** In the picture's own pixels: where the two screens are, how round, and how high the strips at their two ends. */
    internal const val ROUND = (CORNER - BEZEL) * DENSITY
    internal const val CLOCK = TOP_BAR * DENSITY
    internal const val LINE = FOOT_BAR * DENSITY
    internal val screens = listOf(EDGE + BEZEL, WIDE - EDGE - BEZEL - SCREEN_WIDE).map { left ->
        RectF(left * DENSITY, BEZEL * DENSITY, (left + SCREEN_WIDE) * DENSITY, (BEZEL + SCREEN_HIGH) * DENSITY)
    }
}

/** A line of words under the phones, in Arabic and in English, and from which moment on it is said. */
class Caption(val from: Int, val arabic: String, val english: String)

/** Which words are said at [now], and how far they have come while they change: frames that differ in it differ. */
fun List<Caption>.wordsAt(now: Int): Int {
    val said = last { it.from <= now }
    return if (said == first()) 0 else said.from + (now - said.from).coerceAtMost(WORDS_CHANGE)
}

/** What stands on the stage at one moment: the two phones, the first of them on the right, and the words. */
@Composable
fun OnStage(dark: Boolean, captions: List<Caption>, now: Int, phones: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDensity provides Density(Stage.DENSITY)) {
        AppTheme(mode = if (dark) ThemeMode.Dark else ThemeMode.Light, language = AppLanguage.Arabic) {
            Column(
                Modifier.width(Stage.WIDE.dp).height(Stage.HIGH.dp).padding(horizontal = Stage.EDGE.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    Modifier.fillMaxWidth().height(Stage.WORDS.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) { phones() }
                // The words that were said go, and then the next ones come.
                val said = captions.indexOfLast { it.from <= now }
                val since = if (said == 0) WORDS_CHANGE else (now - captions[said].from).coerceAtMost(WORDS_CHANGE)
                val share = since / WORDS_CHANGE.toFloat()
                Words(captions[if (share < HALF) said - 1 else said], abs(2 * share - 1))
            }
        }
    }
}

@Composable
private fun Words(caption: Caption, share: Float) = Larger {
    Column(
        Modifier.fillMaxWidth().alpha(share),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        BasicText(
            caption.arabic,
            style = AppTheme.text.body.copy(color = AppTheme.colors.text, textAlign = TextAlign.Center),
        )
        BasicText(
            caption.english,
            style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted, textAlign = TextAlign.Center),
        )
    }
}

/**
 * One phone: [screen] fills its whole screen, and the camera and the line at the foot are drawn over it, light on a
 * page that is dark there ([darkAtTop], [darkAtFoot]). A [finger] is drawn on it where one is.
 */
@Composable
@Suppress("LongParameterList") // what differs from one phone to the next
fun PhoneOnStage(
    name: String,
    inEnglish: String,
    dark: Boolean,
    darkAtTop: Boolean = dark,
    darkAtFoot: Boolean = dark,
    finger: FingerNow? = null,
    screen: @Composable () -> Unit,
) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    val edge = if (dark) AppTheme.colors.surface2 else AppTheme.colors.text
    Box(
        Modifier.clip(RoundedCornerShape(Stage.CORNER.dp)).background(edge).padding(Stage.BEZEL.dp)
            .clip(RoundedCornerShape((Stage.CORNER - Stage.BEZEL).dp)).background(AppTheme.colors.bg)
            .size(Stage.SCREEN_WIDE.dp, Stage.SCREEN_HIGH.dp)
            .drawWithContent {
                drawContent()
                finger?.draw(this)
            },
    ) {
        screen()
        Box(
            Modifier.align(Alignment.TopCenter).padding(top = 10.dp).size(10.dp).clip(CircleShape)
                .background(if (darkAtTop) CAMERA_ON_DARK else CAMERA_ON_LIGHT),
        )
        Box(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp).size(112.dp, 4.dp).clip(CircleShape)
                .background(if (darkAtFoot) LINE_ON_DARK else LINE_ON_LIGHT),
        )
    }
    Larger {
        BasicText(
            name,
            Modifier.padding(top = 12.dp),
            style = AppTheme.text.label.copy(color = AppTheme.colors.text),
        )
        BasicText(inEnglish, style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted))
    }
}

/** Text at the size the page needs, by the phone's own way of asking for larger text. */
@Composable
private fun Larger(content: @Composable () -> Unit) = CompositionLocalProvider(
    LocalDensity provides Density(LocalDensity.current.density, Stage.LARGER),
    content = content,
)

/** A finger at one moment: where it is on the phone's screen in pixels, how much of it is there, and if it is down. */
class FingerNow(val at: Offset, val there: Float, val down: Boolean) {
    fun draw(on: DrawScope) = with(on) {
        val dark = Color.Black
        val size = 25.dp.toPx() * if (down) PRESSED else 1f + COMING * (1f - there)
        // Dark within a light ring, so that it is seen on a light page and on a dark one.
        drawCircle(dark.copy(alpha = FILLED * there), size, at)
        drawCircle(Color.White.copy(alpha = RINGED * there), size + 1.dp.toPx(), at, style = Stroke(1.5.dp.toPx()))
        drawCircle(dark.copy(alpha = RINGED * there), size, at, style = Stroke(1.dp.toPx()))
    }

    private companion object {
        const val PRESSED = 0.86f
        const val COMING = 0.25f
        const val FILLED = 0.22f
        const val RINGED = 0.5f
    }
}

private const val HALF = 0.5f
private const val WORDS_CHANGE = 192
private val CAMERA_ON_LIGHT = Color(0xFF1C1C1E)
private val CAMERA_ON_DARK = Color(0xFF3A3A3C)
private val LINE_ON_LIGHT = Color(0x66000000)
private val LINE_ON_DARK = Color(0x66FFFFFF)
