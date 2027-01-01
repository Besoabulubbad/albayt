package app.albayt.feature.study

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.CardOverAList
import app.albayt.core.designsystem.component.FootButton
import app.albayt.core.designsystem.component.FootButtons
import app.albayt.core.designsystem.component.PageColumn
import app.albayt.core.designsystem.component.PageFontFamilies
import app.albayt.core.designsystem.component.PlacesLine
import app.albayt.core.designsystem.component.RowListPart
import app.albayt.core.designsystem.component.SegmentedControl
import app.albayt.core.designsystem.component.StudyCard
import app.albayt.core.designsystem.component.StudyWordRow
import app.albayt.core.designsystem.component.Tag
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarAction
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.component.VerseRowBlocks
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.component.rememberPageFontFamilies
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.StudiedAyah
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahWord
import app.albayt.core.model.PageFont
import app.albayt.core.ui.Plural
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.StudySheets
import app.albayt.core.ui.dataOrNull
import app.albayt.core.ui.placesCounted
import app.albayt.core.ui.pluralString
import app.albayt.core.ui.rootName
import app.albayt.feature.study.resources.Res
import app.albayt.feature.study.resources.study_alike_few
import app.albayt.feature.study.resources.study_alike_many
import app.albayt.feature.study.resources.study_alike_one
import app.albayt.feature.study.resources.study_alike_other
import app.albayt.feature.study.resources.study_alike_two
import app.albayt.feature.study.resources.study_alike_zero
import app.albayt.feature.study.resources.study_ayah_after
import app.albayt.feature.study.resources.study_ayah_before
import app.albayt.feature.study.resources.study_ayah_error
import app.albayt.feature.study.resources.study_back
import app.albayt.feature.study.resources.study_bookmark
import app.albayt.feature.study.resources.study_bookmarked
import app.albayt.feature.study.resources.study_from_language
import app.albayt.feature.study.resources.study_hizb
import app.albayt.feature.study.resources.study_no_root
import app.albayt.feature.study.resources.study_note
import app.albayt.feature.study.resources.study_page
import app.albayt.feature.study.resources.study_part_alike
import app.albayt.feature.study.resources.study_part_mine
import app.albayt.feature.study.resources.study_part_words
import app.albayt.feature.study.resources.study_to_study
import org.jetbrains.compose.resources.stringResource

/**
 * One ayah studied, stateless (design v10 Q8; docs/specs/screens/study.md): its place with the two arrows; the ayah
 * whole in its card, with the ayahs around it once «السياق» is pressed; its three parts, «الكلمات», with «من اللغة» and
 * a row for every word, «المتشابهة», the ayahs like it (Q8b), and «في دراساتي», what is kept of it (Q8c); and at the
 * foot a note, a bookmark and «إلى دراسة».
 *
 * On a phone upright the card stays over the words while they scroll, as long as it leaves them half of the height.
 * On a screen wider than the page's column the card has the start half and the parts the end half.
 */
@Composable
fun AyahStudyScreen(
    state: AyahStudyUiState,
    onIntent: (AyahStudyIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    val blocks = rememberLoadingBlocksShown(state.ayah is ScreenState.Loading)
    AyahStudyContent(state, blocks, onIntent, modifier, reducedMotion)
}

@Composable
internal fun AyahStudyContent(
    state: AyahStudyUiState,
    blocks: Boolean,
    onIntent: (AyahStudyIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val fonts = rememberPageFontFamilies(state.fonts.values)
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val halves = maxWidth > Size.columnMaxWidth
        Column(Modifier.widthIn(max = Size.columnMaxWidth * if (halves) 2 else 1).fillMaxSize()) {
            val studied = state.ayah.dataOrNull
            Head(studied, format, onIntent)
            if (studied != null) {
                Box(Modifier.weight(1f)) { Studied(state, studied, halves, format, fonts, onIntent) }
                Foot(state.saved, onIntent)
            } else {
                PageColumn(Modifier.weight(1f)) { NotYet(state, blocks, onIntent) }
            }
        }
        StudySheets(state.pick, format, { onIntent(AyahStudyIntent.Picked(it)) }, reducedMotion)
    }
}

/** What stands in the place of an ayah that is not here: the blocks of a wait, or why it cannot be shown. */
@Composable
private fun NotYet(state: AyahStudyUiState, blocks: Boolean, onIntent: (AyahStudyIntent) -> Unit) {
    if (state.ayah is ScreenState.Loading) {
        if (blocks) VerseRowBlocks()
    } else {
        Trouble(
            stringResource(Res.string.study_ayah_error),
            state.ayah,
            state.problem,
            onRetry = { onIntent(AyahStudyIntent.Retry) },
            onBack = { onIntent(AyahStudyIntent.Back) },
        )
    }
}

/** The ayah's place over its page and hizb, and the arrows to the ones around it, each off at the Quran's end. */
@Composable
private fun Head(studied: StudiedAyah?, format: AppFormatter, onIntent: (AyahStudyIntent) -> Unit) {
    val turn = { key: AyahKey? -> if (key != null) onIntent(AyahStudyIntent.Turn(key)) }
    val before = studied?.before
    val after = studied?.after
    TopBar(
        title = studied?.verse?.let { format.reference(it.surahName, it.ayah.key.ayah) }.orEmpty(),
        subtitle = studied?.let {
            format.parts(
                stringResource(Res.string.study_page, format.digits(it.verse.ayah.page)),
                stringResource(Res.string.study_hizb, format.digits(it.hizb)),
            )
        },
        back = TopBarBack(stringResource(Res.string.study_back)) { onIntent(AyahStudyIntent.Back) },
        actions = if (studied == null) {
            emptyList()
        } else {
            listOf(
                TopBarAction(
                    AppIcon.Earlier,
                    stringResource(Res.string.study_ayah_before),
                    { turn(before) },
                    outlined = true,
                    enabled = before != null,
                ),
                TopBarAction(
                    AppIcon.Later,
                    stringResource(Res.string.study_ayah_after),
                    { turn(after) },
                    outlined = true,
                    enabled = after != null,
                ),
            )
        },
    )
}

@Composable
private fun Studied(
    state: AyahStudyUiState,
    studied: StudiedAyah,
    halves: Boolean,
    format: AppFormatter,
    fonts: PageFontFamilies,
    onIntent: (AyahStudyIntent) -> Unit,
) {
    val card = @Composable { AyahCard(state, studied, format, fonts) { onIntent(AyahStudyIntent.Around) } }
    val words = @Composable { first: (@Composable () -> Unit)? ->
        val over = @Composable {
            first?.invoke()
            Parts(state.part, onIntent)
        }
        when (state.part) {
            AyahPart.Words -> Words(state, studied, over, format, fonts, onIntent)
            AyahPart.Alike -> Alike(state, studied.verse.ayah.key, over, format, fonts, onIntent)
            AyahPart.Mine -> Mine(state.mine, over, format, onIntent)
        }
    }
    if (halves) {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).verticalScroll(rememberScrollState())) { card() }
            Box(Modifier.weight(1f)) { words(null) }
        }
    } else {
        CardOverAList(card, Modifier.fillMaxSize(), words)
    }
}

/** The card: the ayah, the ayahs around it where they are asked for, and the chip that asks. */
@Composable
private fun AyahCard(
    state: AyahStudyUiState,
    studied: StudiedAyah,
    format: AppFormatter,
    fonts: PageFontFamilies,
    onAround: () -> Unit,
) {
    val context = state.context.takeIf { state.around > 0 }
    StudyCard(
        // With its like under it, what they share is lit in it as in them.
        ayah = studyAyah(
            state.alike?.card?.takeIf { state.part == AyahPart.Alike } ?: studied.verse,
            state.fonts,
            format,
        ),
        fonts = fonts,
        modifier = Modifier.padding(bottom = Space.s8),
        before = context?.before.orEmpty().takeLast(state.around).map { studyAyah(it, state.fonts, format) },
        after = context?.after.orEmpty().take(state.around).map { studyAyah(it, state.fonts, format) },
        around = aroundChoice(state.around, saysNone = false, onAround),
    )
}

/** «الكلمات ، المتشابهة ، في دراساتي». */
@Composable
private fun Parts(part: AyahPart, onIntent: (AyahStudyIntent) -> Unit) = SegmentedControl(
    options = listOf(
        stringResource(Res.string.study_part_words),
        stringResource(Res.string.study_part_alike),
        stringResource(Res.string.study_part_mine),
    ),
    selected = part.ordinal,
    onSelect = { onIntent(AyahStudyIntent.Part(AyahPart.entries[it])) },
    modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).padding(bottom = Space.s8),
    stacks = true,
)

/**
 * «المتشابهة» (Q8b): how many ayahs share four words in a row or more with this one, then each, whole, with what it
 * shares lit. A row opens that ayah's own page, at the ayahs like it.
 */
@Composable
private fun Alike(
    state: AyahStudyUiState,
    key: AyahKey,
    over: @Composable () -> Unit,
    format: AppFormatter,
    fonts: PageFontFamilies,
    onIntent: (AyahStudyIntent) -> Unit,
) {
    val alike = state.alike
    val blocks = rememberLoadingBlocksShown(alike == null)
    val list = rememberLazyListState()
    var shown by rememberSaveable { mutableStateOf(key.toString()) }
    LaunchedEffect(key) {
        if (shown != key.toString()) list.scrollToItem(0)
        shown = key.toString()
    }
    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = Space.s16)) {
        item(key = "over") { Column { over() } }
        if (alike == null) {
            if (blocks) item(key = "blocks") { VerseRowBlocks() }
            return@LazyColumn
        }
        item(key = "count") {
            PlacesLine(pluralString(AlikeAyahs, alike.ayahs.size, format.digits(alike.ayahs.size)))
        }
        itemsIndexed(alike.ayahs, { _, one -> one.key.toString() }, { _, _ -> AYAH }) { index, one ->
            LaunchedEffect(key, index) { onIntent(AyahStudyIntent.Near(index)) }
            val found = state.shown[index]?.takeIf { it.ayah.key == one.key }
            if (found == null) {
                VerseRowBlocks(rows = 1)
            } else {
                VerseLine(found, state.form, state.fonts, fonts, placeLine(found, format)) {
                    onIntent(AyahStudyIntent.OpenAlike(one.key))
                }
            }
        }
    }
}

/** «لا آية تشاركها أربع كلمات متتابعة.»، «٥ آيات تشاركها أربع كلمات متتابعة أو أكثر». */
private val AlikeAyahs = Plural(
    Res.string.study_alike_zero,
    Res.string.study_alike_one,
    Res.string.study_alike_two,
    Res.string.study_alike_few,
    Res.string.study_alike_many,
    Res.string.study_alike_other,
)

/** «من اللغة», once, then every word of the ayah in its order. */
@Composable
private fun Words(
    state: AyahStudyUiState,
    studied: StudiedAyah,
    over: @Composable () -> Unit,
    format: AppFormatter,
    fonts: PageFontFamilies,
    onIntent: (AyahStudyIntent) -> Unit,
) {
    val ayah = studied.verse.ayah
    val list = rememberLazyListState()
    // The next ayah is read from its first word. (Not on coming back from a word: the place is kept.)
    var shown by rememberSaveable { mutableStateOf(ayah.key.toString()) }
    LaunchedEffect(ayah.key) {
        if (shown != ayah.key.toString()) list.scrollToItem(0)
        shown = ayah.key.toString()
    }
    LazyColumn(Modifier.fillMaxSize(), state = list) {
        item(key = "over") { Column { over() } }
        item(key = "level") {
            Box(Modifier.padding(start = Space.screenGutter, end = Space.screenGutter, bottom = Space.s6)) {
                Tag(stringResource(Res.string.study_from_language))
            }
        }
        itemsIndexed(studied.words, { _, word -> "${ayah.key}:${word.position}" }, { _, _ -> WORD }) { index, word ->
            RowListPart(first = index == 0, last = index == studied.words.lastIndex) {
                StudyWordRow(
                    word = ayah.words.first { it.position == word.position },
                    page = ayah.page,
                    font = state.fonts[ayah.page] ?: PageFont.Fallback,
                    fonts = fonts,
                    about = about(word, format),
                    onClick = { onIntent(AyahStudyIntent.OpenWord(word.word)) },
                )
            }
        }
    }
}

/** «الجذر ق و م ، ٦٦٠ موضعًا», or «بلا جذر ، ١٦٤ موضعًا», which counts the places of the word's own form. */
@Composable
private fun about(word: AyahWord, format: AppFormatter): String = format.parts(
    word.root?.let { rootName(it) } ?: stringResource(Res.string.study_no_root),
    placesCounted(word.places, format),
)

@Composable
private fun Foot(saved: Boolean, onIntent: (AyahStudyIntent) -> Unit) = PageColumn {
    FootButtons(
        listOf(
            FootButton(stringResource(Res.string.study_note), { onIntent(AyahStudyIntent.OpenNote) }, AppIcon.Note),
            FootButton(
                stringResource(Res.string.study_bookmark),
                { onIntent(AyahStudyIntent.Bookmark) },
                if (saved) AppIcon.Saved else AppIcon.Save,
                said = if (saved) stringResource(Res.string.study_bookmarked) else null,
            ),
            FootButton(
                stringResource(Res.string.study_to_study),
                { onIntent(AyahStudyIntent.ToStudy) },
                AppIcon.Collection,
            ),
        ),
    )
}

private const val WORD = "word"
private const val AYAH = "ayah"
