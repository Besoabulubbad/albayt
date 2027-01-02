package app.albayt.core.designsystem.clip

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.LayoutDirection
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.PageLetters
import app.albayt.core.designsystem.component.LocalFrameDrawing
import app.albayt.core.designsystem.rememberPageLetters
import app.albayt.core.model.ClipScore
import app.albayt.core.model.PageFont
import kotlinx.coroutines.withContext

/**
 * All that a clip is drawn from but its look: give it a [ClipChoice] and it is a [ClipStage]. Two with one content are
 * equal, so a page that is composed again sets nothing again.
 */
data class ClipStudio(
    private val verses: ClipVerses,
    private val score: ClipScore,
    private val captions: ClipCaptions,
    private val letters: Map<Int, PageLetters>,
    private val styles: Pair<TextStyle, TextStyle>,
    private val resolver: FontFamily.Resolver,
) {
    /** A stage of its own, set and drawn on one thread at a time, and not the page's: a long verse takes a moment. */
    fun stage(choice: ClipChoice): ClipStage = ClipStage(
        verses = verses,
        score = score,
        choice = choice,
        captions = captions,
        type = ClipType(
            TextMeasurer(resolver, PIXELS, LayoutDirection.Rtl),
            strong = styles.first,
            plain = styles.second,
        ),
        letters = letters,
    )
}

/**
 * The studio of a clip, or null until it is known with what each of its pages is drawn ([fonts], by the page's number;
 * a page missing from it has not been told yet).
 */
@Composable
fun rememberClipStudio(
    verses: ClipVerses,
    score: ClipScore,
    captions: ClipCaptions,
    fonts: Map<Int, PageFont>,
): ClipStudio? {
    val letters = verses.pages.associate { page ->
        page.number to key(page.number) { rememberPageLetters(fonts[page.number]) }
    }
    val styles = AppTheme.text.subhead to AppTheme.text.label
    val resolver = LocalFontFamilyResolver.current
    val known = letters.mapNotNull { (page, own) -> own?.let { page to it } }.toMap()
    return if (known.size < letters.size) {
        null
    } else {
        remember(verses, score, captions, known, styles, resolver) {
            ClipStudio(verses, score, captions, known, styles, resolver)
        }
    }
}

/** The stage of [choice], set off the page's thread. While another is set, the last one stands. */
@Composable
fun rememberClipStage(studio: ClipStudio?, choice: ClipChoice): State<ClipStage?> {
    val drawing = LocalFrameDrawing.current
    return produceState<ClipStage?>(null, studio, choice) {
        if (studio != null) value = withContext(drawing) { studio.stage(choice) }
    }
}
