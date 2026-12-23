package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Layout
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space

/** Which Quran text size a [VerseCard] uses (design v8 §3). */
enum class VerseSize {
    /** `quranCard`: search results, topics, collections, stations. */
    Card,

    /** `quranHero`: تذكرة. */
    Hero,

    /** `quranAttach`: a verse attached to a post, on `surfaceSunk`, radius `m`. */
    Attached,
}

/** The play button of a [VerseCard], with its spoken label. */
data class VersePlay(val label: String, val onClick: () -> Unit)

/**
 * The single way to show a verse outside the Mushaf (design v8 §6). [ref] in `meta` («إبراهيم ٧»), an optional
 * [play] button (`iconS`, `accent`) and drag handle, then the whole verse: [words] in order, never cut, with the words
 * at [highlighted] (0-based) in `accent` colour only, and the end [marker] («﴿٧﴾») in `verseNumber`.
 *
 * The caller gives the words of the text it draws (Digital Khatt, ADR 0013) and maps content word ranges onto them;
 * this component only draws. Screen readers read the reference and the verse as one block (design v8 §9).
 */
@Composable
fun VerseCard(
    ref: String?,
    words: List<String>,
    modifier: Modifier = Modifier,
    highlighted: Set<Int> = emptySet(),
    marker: String? = null,
    size: VerseSize = VerseSize.Card,
    play: VersePlay? = null,
    draggable: Boolean = false,
    overline: String? = null,
    link: VerseLink? = null,
    check: VerseCheck? = null,
    details: String? = null,
    footer: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) = VerseCard(
    ref = ref,
    ayahs = listOf(VerseAyah(words, marker, highlighted)),
    modifier = modifier,
    details = details,
    size = size,
    play = play,
    draggable = draggable,
    overline = overline,
    link = link,
    check = check,
    footer = footer,
    onClick = onClick,
)

/**
 * One ayah in a [VerseCard]: its [words], its end [marker] (the Mushaf's own «۝٢١» from the text, drawn in the Quran
 * font as on the printed page), and the words at [highlighted] (0-based).
 */
data class VerseAyah(val words: List<String>, val marker: String?, val highlighted: Set<Int> = emptySet())

/**
 * A [VerseCard] for a passage of several ayahs («الرعد ٢١–٢٢»): every ayah in full, in order, each followed by its
 * own end marker. A quote is never shown without its full verses (DESIGN §1).
 */
@Composable
fun VerseCard(
    ref: String?,
    ayahs: List<VerseAyah>,
    modifier: Modifier = Modifier,
    details: String? = null,
    size: VerseSize = VerseSize.Card,
    play: VersePlay? = null,
    draggable: Boolean = false,
    overline: String? = null,
    link: VerseLink? = null,
    check: VerseCheck? = null,
    footer: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = AppTheme.colors
    val attached = size == VerseSize.Attached
    val shape = RoundedCornerShape(if (attached) Radius.m else Radius.l)
    val style = when (size) {
        VerseSize.Card -> AppTheme.text.quranCard
        VerseSize.Hero -> AppTheme.text.quranHero
        VerseSize.Attached -> AppTheme.text.quranAttach
    }
    val verse = verseText(ayahs, colors.accent)
    val spoken = listOfNotNull(ref, details, ayahs.joinToString(" ") { it.words.joinToString(" ") }).joinToString("، ")
    val click = if (onClick != null) Modifier.tappable(shape, Role.Button, onClick) else Modifier
    val ground = if (attached) {
        Modifier.background(colors.surfaceSunk, shape)
    } else {
        Modifier.background(colors.surface, shape).border(Border.hairline, colors.line, shape)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(ground)
            .then(click)
            .semantics(mergeDescendants = true) { contentDescription = spoken }
            .padding(Layout.cardPadding),
        verticalArrangement = Arrangement.spacedBy(Space.s4),
    ) {
        VerseHeader(ref, overline, play, draggable, link, check)
        QuranText(verse, style.copy(color = colors.text))
        if (details != null) BasicText(details, style = AppTheme.text.meta.copy(color = colors.textMuted))
        if (footer != null) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { footer() }
    }
}

/**
 * Quran text: always Arabic and right to left, whatever the interface language (ADR 0014), so it starts on the right
 * even inside an English, left-to-right screen. Every component that shows Quran text draws it through this.
 */
@Composable
internal fun QuranText(text: AnnotatedString, style: TextStyle, modifier: Modifier = Modifier) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BasicText(text, modifier = modifier.fillMaxWidth(), style = style.copy(textDirection = TextDirection.Rtl))
    }
}

/** The ayahs in order, each word highlighted or not, each ayah closed by its own mark. */
private fun verseText(ayahs: List<VerseAyah>, accent: Color) = buildAnnotatedString {
    ayahs.forEachIndexed { index, ayah ->
        if (index > 0) append(WORD_SPACE)
        ayah.words.forEachIndexed { i, word ->
            if (i > 0) append(WORD_SPACE)
            if (i in ayah.highlighted) withStyle(SpanStyle(color = accent)) { append(word) } else append(word)
        }
        if (ayah.marker != null) {
            append(WORD_SPACE)
            append(ayah.marker)
        }
    }
}

/**
 * The space between the words of a verse. The Quran font's own space is drawn for a justified page and is very narrow
 * in running text, so the words would seem to touch; an en space keeps them apart as in a printed line.
 */
private const val WORD_SPACE = "\u2002"

/** The line above a verse: the overline (تذكرة) and the ref, or the ref alone; then play and the drag handle. */
@Composable
private fun VerseHeader(
    ref: String?,
    overline: String?,
    play: VersePlay?,
    draggable: Boolean,
    link: VerseLink?,
    check: VerseCheck?,
) {
    val empty = ref == null && overline == null && play == null && link == null && check == null
    if (empty && !draggable) return
    val colors = AppTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        val metaStyle = AppTheme.text.meta.copy(color = colors.textMuted)
        if (overline != null) BasicText(overline, style = metaStyle, modifier = Modifier.weight(1f))
        BasicText(ref.orEmpty(), style = metaStyle, modifier = if (overline == null) Modifier.weight(1f) else Modifier)
        if (play != null) IconButton(AppIcon.Play, play.label, play.onClick, tint = colors.accent, size = Size.iconS)
        if (draggable) Icon(AppIcon.Reorder, contentDescription = null, tint = colors.iconQuiet, size = Size.iconM)
        if (link != null) {
            TouchTarget(Modifier.tappable(RoundedCornerShape(Radius.pill), Role.Button, link.onClick)) {
                BasicText(link.label, style = AppTheme.text.label.copy(color = colors.accent))
            }
        }
        if (check != null) Checkbox(check.checked, check.onCheckedChange, check.label)
    }
}

/** A checkbox on a verse in the verse picker (B8): [label] says which verse («اختر البقرة ١٥٣»). */
data class VerseCheck(val checked: Boolean, val label: String, val onCheckedChange: (Boolean) -> Unit)

/** A link in a verse card's header: «اعرض ٣ آيات» on a range that shows its first verse (design v8 §6 Thread). */
data class VerseLink(val label: String, val onClick: () -> Unit)

/**
 * A verse reference as a chip (design v8 §6): an `accentTint` pill with a small quote icon and the ref («البقرة
 * ١٥٥»). Tapping opens the verse.
 */
@Composable
fun VerseChip(ref: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    TouchTarget(modifier) {
        Row(
            modifier = Modifier
                .heightIn(min = Size.chip)
                .background(colors.accentTint, shape)
                .tappable(shape, Role.Button, onClick)
                .padding(horizontal = Space.s12),
            horizontalArrangement = Arrangement.spacedBy(Space.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(AppIcon.ShareVerse, contentDescription = null, tint = colors.accent, size = Size.iconS)
            BasicText(ref, style = AppTheme.text.label.copy(color = colors.accent))
        }
    }
}

/** A private note (design v8 §6): [title] («تأمّلي (خاص بي)») and the text on `noteBg`, radius `m`. Never shared. */
@Composable
fun NoteBox(title: String, text: String, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.noteBg, RoundedCornerShape(Radius.m))
            .padding(Layout.cardPadding),
        verticalArrangement = Arrangement.spacedBy(Space.s4),
    ) {
        BasicText(title, style = AppTheme.text.label.copy(color = colors.noteText))
        BasicText(text, style = AppTheme.text.bodyS.copy(color = colors.noteText))
    }
}

/**
 * A rule box of الضياء (design v8 §6): `surface`, an `accent` line on the start side, no rounded corners, the
 * [overline] in `accent`. The line is 3 dp; the tokens' only 3 dp size is `progress`, used here
 * (docs/design-requests.md §9).
 */
@Composable
fun RuleBox(overline: String, text: String, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Row(modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min).background(colors.surface)) {
        Box(Modifier.width(Size.progress).fillMaxHeight().background(colors.accent))
        Column(Modifier.padding(Layout.cardPadding), verticalArrangement = Arrangement.spacedBy(Space.s4)) {
            BasicText(overline, style = AppTheme.text.label.copy(color = colors.accent))
            BasicText(text, style = AppTheme.text.body.copy(color = colors.text))
        }
    }
}
