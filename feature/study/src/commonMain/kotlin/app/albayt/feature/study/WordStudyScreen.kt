package app.albayt.feature.study

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Chip
import app.albayt.core.designsystem.component.ChipChoice
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.FootButton
import app.albayt.core.designsystem.component.FootButtons
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.PlacesLine
import app.albayt.core.designsystem.component.RowListPart
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SheetTitle
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.component.VerseRowBlocks
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.component.rememberPageFontFamilies
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.StudiedWord
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.RootForms
import app.albayt.core.model.StudyWord
import app.albayt.core.model.rootLetters
import app.albayt.core.ui.Plural
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.StudySheets
import app.albayt.core.ui.dataOrNull
import app.albayt.core.ui.placesCounted
import app.albayt.core.ui.pluralString
import app.albayt.core.ui.rootName
import app.albayt.core.ui.title
import app.albayt.feature.study.resources.Res
import app.albayt.feature.study.resources.alike_first
import app.albayt.feature.study.resources.study_back
import app.albayt.feature.study.resources.study_formless
import app.albayt.feature.study.resources.study_forms_few
import app.albayt.feature.study.resources.study_forms_four
import app.albayt.feature.study.resources.study_forms_many
import app.albayt.feature.study.resources.study_forms_note
import app.albayt.feature.study.resources.study_forms_one
import app.albayt.feature.study.resources.study_forms_other
import app.albayt.feature.study.resources.study_forms_three
import app.albayt.feature.study.resources.study_forms_two
import app.albayt.feature.study.resources.study_forms_zero
import app.albayt.feature.study.resources.study_from_language
import app.albayt.feature.study.resources.study_in_ayahs_few
import app.albayt.feature.study.resources.study_in_ayahs_many
import app.albayt.feature.study.resources.study_in_ayahs_one
import app.albayt.feature.study.resources.study_in_ayahs_other
import app.albayt.feature.study.resources.study_in_ayahs_two
import app.albayt.feature.study.resources.study_in_ayahs_zero
import app.albayt.feature.study.resources.study_in_surahs
import app.albayt.feature.study.resources.study_in_surahs_count_few
import app.albayt.feature.study.resources.study_in_surahs_count_many
import app.albayt.feature.study.resources.study_in_surahs_count_one
import app.albayt.feature.study.resources.study_in_surahs_count_other
import app.albayt.feature.study.resources.study_in_surahs_count_two
import app.albayt.feature.study.resources.study_in_surahs_count_zero
import app.albayt.feature.study.resources.study_no_root
import app.albayt.feature.study.resources.study_place_by_place
import app.albayt.feature.study.resources.study_places_in
import app.albayt.feature.study.resources.study_surahs_few
import app.albayt.feature.study.resources.study_surahs_many
import app.albayt.feature.study.resources.study_surahs_one
import app.albayt.feature.study.resources.study_surahs_other
import app.albayt.feature.study.resources.study_surahs_two
import app.albayt.feature.study.resources.study_surahs_zero
import app.albayt.feature.study.resources.study_this_form
import app.albayt.feature.study.resources.study_to_study
import app.albayt.feature.study.resources.study_whole_root
import app.albayt.feature.study.resources.study_word_error
import app.albayt.feature.study.resources.study_word_gone
import org.jetbrains.compose.resources.stringResource

/**
 * One word studied, stateless (design v10 C1, C1b and C2; docs/specs/screens/study.md). The bar has the word's own name
 * and its root, with the level it stands on, «من اللغة». Two chips choose between this form and its whole root:
 *
 * - **«هذه الصيغة»:** how many places it has in how many ayahs, a chip that opens the list of its surahs, and every
 *   ayah whole, drawn as a result of the search is, with the word lit.
 * - **«الجذر كله»:** the root's forms, the most frequent first, each opening its own page. They are never one list.
 *
 * A form has more parts over those: «الرسم», the ways the Mushaf writes it ([Shapes]), «الجوار», the words that stand
 * beside it ([Beside]), and «اللغة», its root and what the person wrote on it ([Language]).
 *
 * A word with no root has no chips; a root opened by itself has only its forms. At the foot, «إلى دراسة» and
 * «موضعًا موضعًا», which a word of one place does not have.
 */
@Composable
fun WordStudyScreen(
    state: WordStudyUiState,
    onIntent: (WordStudyIntent) -> Unit,
    modifier: Modifier = Modifier,
    list: LazyListState = rememberLazyListState(),
    reducedMotion: Boolean = false,
) {
    val blocks = rememberLoadingBlocksShown(state.word is ScreenState.Loading)
    WordStudyContent(state, blocks, onIntent, modifier, list, reducedMotion)
}

@Composable
internal fun WordStudyContent(
    state: WordStudyUiState,
    blocks: Boolean,
    onIntent: (WordStudyIntent) -> Unit,
    modifier: Modifier = Modifier,
    list: LazyListState = rememberLazyListState(),
    reducedMotion: Boolean = false,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val studied = state.word.dataOrNull
    Box(modifier.fillMaxSize()) {
        Column {
            Head(studied, format, onIntent)
            if (studied != null && studied.shapes.isNotEmpty()) PartsOfAWord(state.part, onIntent)
            val neighbours = studied?.neighbours
            if (studied != null && state.part == WordPart.Shapes) {
                Shapes(studied.shapes, format, onIntent, Modifier.weight(1f))
            } else if (neighbours != null && state.part == WordPart.Beside) {
                Beside(neighbours, format, onIntent, Modifier.weight(1f))
            } else if (studied != null && state.part == WordPart.Language) {
                Language(studied, state.rootNote, format, onIntent, Modifier.weight(1f))
            } else if (studied != null) {
                Parts(studied, state.wholeRoot, format, onIntent)
                Box(Modifier.weight(1f)) {
                    val root = studied.root
                    if (state.wholeRoot && root != null) {
                        Forms(root, format, onIntent)
                    } else {
                        Places(state, studied, format, list, onIntent)
                    }
                }
                Foot(studied, state.wholeRoot, onIntent)
            } else {
                NotYet(state, blocks, onIntent)
            }
        }
        StudySheets(state.pick, format, { onIntent(WordStudyIntent.Picked(it)) }, reducedMotion)
        if (studied != null) SurahSheet(state.surahs, studied, format, onIntent, reducedMotion)
    }
}

/** What stands in the place of a word that is not here: the blocks of a wait, or why it cannot be shown. */
@Composable
private fun NotYet(state: WordStudyUiState, blocks: Boolean, onIntent: (WordStudyIntent) -> Unit) {
    when (state.word) {
        ScreenState.Loading -> if (blocks) VerseRowBlocks()
        ScreenState.Empty -> EmptyState(
            title = stringResource(Res.string.study_word_gone),
            body = null,
            action = stringResource(Res.string.study_back),
            onAction = { onIntent(WordStudyIntent.Back) },
        )
        else -> Trouble(
            stringResource(Res.string.study_word_error),
            state.word,
            state.problem,
            onRetry = { onIntent(WordStudyIntent.Retry) },
            onBack = { onIntent(WordStudyIntent.Back) },
        )
    }
}

/** «صَلَوٰة» over «الجذر ص ل و ، من اللغة»; a root over its level alone, since its own name says what it is. */
@Composable
private fun Head(studied: StudiedWord?, format: AppFormatter, onIntent: (WordStudyIntent) -> Unit) = TopBar(
    title = studied?.word?.title().orEmpty(),
    subtitle = studied?.word?.let {
        val root = it.rootLetters
        format.parts(
            listOfNotNull(
                // One of the ways a form is written says first which form that is.
                (it as? StudyWord.Shape)?.form?.name,
                when {
                    it is StudyWord.Root -> null
                    it is StudyWord.Run -> stringResource(Res.string.alike_first, firstOf(it, studied, format))
                    it is StudyWord.Formless -> stringResource(Res.string.study_formless)
                    root != null -> rootName(root)
                    else -> stringResource(Res.string.study_no_root)
                },
                stringResource(Res.string.study_from_language),
            ),
        )
    },
    back = TopBarBack(stringResource(Res.string.study_back)) { onIntent(WordStudyIntent.Back) },
)

private fun firstOf(run: StudyWord.Run, studied: StudiedWord, format: AppFormatter): String =
    format.reference(studied.surahNames[run.at.key.surah].orEmpty(), run.at.key.ayah)

/** The chips «هذه الصيغة ٨٣» and «الجذر كله ٩٩», for a word that has both. */
@Composable
private fun Parts(
    studied: StudiedWord,
    wholeRoot: Boolean,
    format: AppFormatter,
    onIntent: (WordStudyIntent) -> Unit,
) {
    val root = studied.root ?: return
    if (studied.word is StudyWord.Root) return
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter),
        horizontalArrangement = Arrangement.spacedBy(Space.s6),
    ) {
        Chip(
            stringResource(Res.string.study_this_form, format.digits(studied.places.places.size)),
            selected = !wholeRoot,
            onClick = { onIntent(WordStudyIntent.Part(wholeRoot = false)) },
        )
        Chip(
            stringResource(Res.string.study_whole_root, format.digits(root.places)),
            selected = wholeRoot,
            onClick = { onIntent(WordStudyIntent.Part(wholeRoot = true)) },
        )
    }
}

/** C1: the line that counts, and every ayah in the Mushaf's order, read as the list comes to it. */
@Composable
private fun Places(
    state: WordStudyUiState,
    studied: StudiedWord,
    format: AppFormatter,
    list: LazyListState,
    onIntent: (WordStudyIntent) -> Unit,
) {
    val fonts = rememberPageFontFamilies(state.fonts.values)
    val places = studied.places
    val surahs = places.surahs.size
    Column {
        PlacesLine(
            count = placesIn(places.places.size, places.ayahs.size, format),
            surahs = ChipChoice(pluralString(Surahs, surahs, format.digits(surahs)), selected = false) {
                onIntent(WordStudyIntent.Surahs(open = true))
            }.takeIf { surahs > 1 },
        )
        LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = Space.s16)) {
            val keyOf = { index: Int -> places.ayahs[index].first.toString() }
            items(places.ayahs.size, key = keyOf, contentType = { state.form }) { index ->
                LaunchedEffect(index) { onIntent(WordStudyIntent.Near(index)) }
                val found = state.shown[index]
                if (found == null) {
                    VerseRowBlocks(rows = 1)
                } else {
                    VerseLine(found, state.form, state.fonts, fonts, placeLine(found, format)) {
                        onIntent(WordStudyIntent.OpenAyah(found.ayah.key))
                    }
                }
            }
        }
    }
}

/** C1b: the line that counts the root, its forms as rows, and the line that says why they are apart. */
@Composable
private fun Forms(root: RootForms, format: AppFormatter, onIntent: (WordStudyIntent) -> Unit) = Column {
    PlacesLine(format.parts(placesIn(root.places, root.ayahs, format), formsCounted(root.forms.size, format)))
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = Space.s8, bottom = Space.s16)) {
        itemsIndexed(root.forms, { _, form -> form.word.code }) { index, form ->
            RowListPart(first = index == 0, last = index == root.forms.lastIndex) {
                ListRow(
                    title = if (form.word is StudyWord.Formless) {
                        stringResource(Res.string.study_formless)
                    } else {
                        form.word.title()
                    },
                    trailing = RowTrailing.Counted(format.digits(form.places)),
                    strongTitle = true,
                    onClick = { onIntent(WordStudyIntent.OpenWord(form.word)) },
                )
            }
        }
        item(key = "apart") {
            BasicText(
                stringResource(Res.string.study_forms_note),
                style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
                modifier = Modifier.padding(horizontal = Space.s20, vertical = Space.s8),
            )
        }
    }
}

/** «٨٣ موضعًا في ٧٨ آية». */
@Composable
private fun placesIn(places: Int, ayahs: Int, format: AppFormatter): String = stringResource(
    Res.string.study_places_in,
    placesCounted(places, format),
    pluralString(InAyahs, ayahs, format.digits(ayahs)),
)

/** «صيغة واحدة»، «صيغتان»، «ثلاث صيغ»، «أربع صيغ», as the board writes them, and the digits after that. */
@Composable
private fun formsCounted(count: Int, format: AppFormatter): String = when (count) {
    THREE -> stringResource(Res.string.study_forms_three)
    FOUR -> stringResource(Res.string.study_forms_four)
    else -> pluralString(FormsCounted, count, format.digits(count))
}

@Composable
private fun Foot(studied: StudiedWord, wholeRoot: Boolean, onIntent: (WordStudyIntent) -> Unit) {
    val places = studied.root?.places?.takeIf { wholeRoot } ?: studied.places.places.size
    FootButtons(
        listOfNotNull(
            FootButton(
                stringResource(Res.string.study_to_study),
                { onIntent(WordStudyIntent.ToStudy) },
                AppIcon.Collection,
            ),
            FootButton(
                stringResource(Res.string.study_place_by_place),
                { onIntent(WordStudyIntent.Walk) },
                AppIcon.PlaceByPlace,
                primary = true,
            ).takeIf { places > 1 },
        ),
    )
}

/** «في ٣١ سورة»: each surah the word is in with its places there, in the Mushaf's order; a press goes to it. */
@Composable
private fun SurahSheet(
    visible: Boolean,
    studied: StudiedWord,
    format: AppFormatter,
    onIntent: (WordStudyIntent) -> Unit,
    reducedMotion: Boolean,
) = ModalSheet(
    visible = visible,
    onDismiss = { onIntent(WordStudyIntent.Surahs(open = false)) },
    reducedMotion = reducedMotion,
    // The surahs are a list that scrolls by itself.
    scrolls = false,
) {
    val surahs = studied.places.surahs
    Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        val counted = pluralString(InSurahs, surahs.size, format.digits(surahs.size))
        SheetTitle(stringResource(Res.string.study_in_surahs, counted))
        LazyColumn {
            items(surahs, key = { it.first }) { (number, places) ->
                ListRow(
                    title = format.surah(studied.surahNames[number].orEmpty()),
                    trailing = RowTrailing.Value(placesCounted(places, format)),
                    onClick = { onIntent(WordStudyIntent.ToSurah(number)) },
                )
            }
        }
    }
}

internal val Surahs = Plural(
    Res.string.study_surahs_zero,
    Res.string.study_surahs_one,
    Res.string.study_surahs_two,
    Res.string.study_surahs_few,
    Res.string.study_surahs_many,
    Res.string.study_surahs_other,
)

/** The surahs after «في»: «سورتين»، «٣١ سورة». */
internal val InSurahs = Plural(
    Res.string.study_in_surahs_count_zero,
    Res.string.study_in_surahs_count_one,
    Res.string.study_in_surahs_count_two,
    Res.string.study_in_surahs_count_few,
    Res.string.study_in_surahs_count_many,
    Res.string.study_in_surahs_count_other,
)

/** The ayahs after «في»: «آيتين»، «٧٨ آية». */
internal val InAyahs = Plural(
    Res.string.study_in_ayahs_zero,
    Res.string.study_in_ayahs_one,
    Res.string.study_in_ayahs_two,
    Res.string.study_in_ayahs_few,
    Res.string.study_in_ayahs_many,
    Res.string.study_in_ayahs_other,
)

private val FormsCounted = Plural(
    Res.string.study_forms_zero,
    Res.string.study_forms_one,
    Res.string.study_forms_two,
    Res.string.study_forms_few,
    Res.string.study_forms_many,
    Res.string.study_forms_other,
)

private const val THREE = 3
private const val FOUR = 4
