package app.qurancommunity.feature.quranhub

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.qurancommunity.core.designsystem.AppTheme
import app.qurancommunity.core.designsystem.component.Button
import app.qurancommunity.core.designsystem.component.ButtonKind
import app.qurancommunity.core.designsystem.component.Card
import app.qurancommunity.core.designsystem.component.Chip
import app.qurancommunity.core.designsystem.component.Divider
import app.qurancommunity.core.designsystem.component.EmptyState
import app.qurancommunity.core.designsystem.component.ListRow
import app.qurancommunity.core.designsystem.component.ResultsHeader
import app.qurancommunity.core.designsystem.component.RowTrailing
import app.qurancommunity.core.designsystem.component.SearchField
import app.qurancommunity.core.designsystem.component.SearchFieldLabels
import app.qurancommunity.core.designsystem.component.SegmentedControl
import app.qurancommunity.core.designsystem.icon.AppIcon
import app.qurancommunity.core.designsystem.tokens.Layout
import app.qurancommunity.core.designsystem.tokens.Space
import app.qurancommunity.core.domain.AdvancedAnswer
import app.qurancommunity.core.domain.AdvancedSearch
import app.qurancommunity.core.domain.Change
import app.qurancommunity.core.domain.FormsRule
import app.qurancommunity.core.domain.SearchPlace
import app.qurancommunity.core.domain.WayOn
import app.qurancommunity.core.domain.WordsRule
import app.qurancommunity.core.localization.AppFormatter
import app.qurancommunity.feature.quranhub.resources.Res
import app.qurancommunity.feature.quranhub.resources.advanced_exact
import app.qurancommunity.feature.quranhub.resources.advanced_exact_details
import app.qurancommunity.feature.quranhub.resources.advanced_exclude
import app.qurancommunity.feature.quranhub.resources.advanced_exclude_hint
import app.qurancommunity.feature.quranhub.resources.advanced_forms
import app.qurancommunity.feature.quranhub.resources.advanced_forms_all
import app.qurancommunity.feature.quranhub.resources.advanced_forms_root
import app.qurancommunity.feature.quranhub.resources.advanced_forms_typed
import app.qurancommunity.feature.quranhub.resources.advanced_leave
import app.qurancommunity.feature.quranhub.resources.advanced_none
import app.qurancommunity.feature.quranhub.resources.advanced_none_ways
import app.qurancommunity.feature.quranhub.resources.advanced_off
import app.qurancommunity.feature.quranhub.resources.advanced_on
import app.qurancommunity.feature.quranhub.resources.advanced_place
import app.qurancommunity.feature.quranhub.resources.advanced_place_all
import app.qurancommunity.feature.quranhub.resources.advanced_place_hizb
import app.qurancommunity.feature.quranhub.resources.advanced_place_juz
import app.qurancommunity.feature.quranhub.resources.advanced_place_surah
import app.qurancommunity.feature.quranhub.resources.advanced_reset
import app.qurancommunity.feature.quranhub.resources.advanced_root_used
import app.qurancommunity.feature.quranhub.resources.advanced_roots_used
import app.qurancommunity.feature.quranhub.resources.advanced_show
import app.qurancommunity.feature.quranhub.resources.advanced_show_none
import app.qurancommunity.feature.quranhub.resources.advanced_surah_named
import app.qurancommunity.feature.quranhub.resources.advanced_title
import app.qurancommunity.feature.quranhub.resources.advanced_type_first
import app.qurancommunity.feature.quranhub.resources.advanced_way_all_words
import app.qurancommunity.feature.quranhub.resources.advanced_way_any_word
import app.qurancommunity.feature.quranhub.resources.advanced_way_everything
import app.qurancommunity.feature.quranhub.resources.advanced_way_exclude
import app.qurancommunity.feature.quranhub.resources.advanced_way_forms
import app.qurancommunity.feature.quranhub.resources.advanced_way_marks
import app.qurancommunity.feature.quranhub.resources.advanced_way_place
import app.qurancommunity.feature.quranhub.resources.advanced_way_root
import app.qurancommunity.feature.quranhub.resources.advanced_without
import app.qurancommunity.feature.quranhub.resources.advanced_words
import app.qurancommunity.feature.quranhub.resources.advanced_words_all
import app.qurancommunity.feature.quranhub.resources.advanced_words_any
import app.qurancommunity.feature.quranhub.resources.advanced_words_phrase
import app.qurancommunity.feature.quranhub.resources.quran_hizb
import app.qurancommunity.feature.quranhub.resources.quran_juz
import app.qurancommunity.feature.quranhub.resources.search_clear
import app.qurancommunity.feature.quranhub.resources.search_did_you_mean
import app.qurancommunity.feature.quranhub.resources.search_dropped
import app.qurancommunity.feature.quranhub.resources.search_nothing_hint
import org.jetbrains.compose.resources.stringResource

/** «بحث متقدم»: opens the choices; while they are in use it is lit, with what was chosen and the way back. */
@Composable
internal fun AdvancedEntry(state: SearchUiState, format: AppFormatter, onIntent: (SearchIntent) -> Unit) {
    val focus = LocalFocusManager.current
    val inUse = state.advanced?.takeIf { !state.panelOpen }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s4)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Chip(
                stringResource(Res.string.advanced_title),
                selected = state.advanced != null,
                onClick = {
                    focus.clearFocus() // the keyboard makes room for the choices
                    onIntent(SearchIntent.ToggleAdvanced)
                },
                icon = AppIcon.SearchOptions,
                action = true,
            )
            if (inUse != null) {
                Button(
                    stringResource(Res.string.advanced_leave),
                    { onIntent(SearchIntent.LeaveAdvanced) },
                    kind = ButtonKind.Text,
                )
            }
        }
        if (inUse != null) Note(chosen(state, inUse, format))
    }
}

/** Every condition in force, so none is forgotten: «الجذر ، سورة البقرة ، دون: الناس». */
@Composable
private fun chosen(state: SearchUiState, choices: AdvancedSearch, format: AppFormatter): String {
    val parts = listOfNotNull(
        if (choices.exactMarks) stringResource(Res.string.advanced_exact) else formsLabel(choices.forms),
        wordsLabel(choices.words).takeIf { choices.words != WordsRule.All },
        placeLabel(choices.place, state, format).takeIf { choices.place != SearchPlace.WholeQuran },
        choices.exclude.trim().takeIf { it.isNotEmpty() }?.let { stringResource(Res.string.advanced_without, it) },
    )
    return format.parts(parts)
}

/** The choices (design v9 Q7, search-rules §6): each change searches at once, and the button says how many it finds. */
@Composable
internal fun AdvancedPanel(
    state: SearchUiState,
    choices: AdvancedSearch,
    format: AppFormatter,
    onIntent: (SearchIntent) -> Unit,
) {
    val choose = { changed: AdvancedSearch -> onIntent(SearchIntent.Choose(changed)) }
    Card(Modifier.fillMaxWidth()) {
        Label(stringResource(Res.string.advanced_forms))
        SegmentedControl(
            options = FormsRule.entries.map { formsLabel(it) },
            selected = choices.forms.ordinal,
            // The marks are checked on the word as it is written, so asking for its forms lets go of them.
            onSelect = { choose(choices.copy(forms = FormsRule.entries[it], exactMarks = false)) },
            modifier = Modifier.fillMaxWidth(),
        )
        Label(stringResource(Res.string.advanced_words))
        SegmentedControl(
            options = WordsRule.entries.map { wordsLabel(it) },
            selected = choices.words.ordinal,
            onSelect = { choose(choices.copy(words = WordsRule.entries[it])) },
            modifier = Modifier.fillMaxWidth(),
        )
        Label(stringResource(Res.string.advanced_place))
        Places(state, choices.place, format, onIntent)
        Label(stringResource(Res.string.advanced_exclude))
        SearchField(
            value = choices.exclude,
            onValueChange = { choose(choices.copy(exclude = it)) },
            placeholder = stringResource(Res.string.advanced_exclude_hint),
            labels = SearchFieldLabels(clear = stringResource(Res.string.search_clear)),
            onSearch = { onIntent(SearchIntent.Submit) },
        )
        ListRow(
            stringResource(Res.string.advanced_exact),
            subtitle = stringResource(Res.string.advanced_exact_details),
            trailing = RowTrailing.Toggle(
                checked = choices.exactMarks,
                onCheckedChange = { on ->
                    choose(choices.copy(exactMarks = on, forms = if (on) FormsRule.AsTyped else choices.forms))
                },
                onLabel = stringResource(Res.string.advanced_on),
                offLabel = stringResource(Res.string.advanced_off),
            ),
        )
        Actions(choices, onIntent)
    }
}

/** «إعادة ضبط» puts the choices back as they were; «البحث البسيط» leaves them. */
@Composable
private fun Actions(choices: AdvancedSearch, onIntent: (SearchIntent) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.s8)) {
        Button(
            stringResource(Res.string.advanced_reset),
            { onIntent(SearchIntent.Choose(AdvancedSearch())) },
            Modifier.weight(1f),
            kind = ButtonKind.Secondary,
            enabled = choices != AdvancedSearch(),
        )
        Button(
            stringResource(Res.string.advanced_leave),
            { onIntent(SearchIntent.LeaveAdvanced) },
            Modifier.weight(1f),
            kind = ButtonKind.Secondary,
        )
    }
}

/**
 * «اعرض ٤٢ آية», always in sight under the choices: it closes them over their results. Before anything is typed it
 * goes to the field ([onType]).
 */
@Composable
internal fun ShowResults(
    state: SearchUiState,
    format: AppFormatter,
    onIntent: (SearchIntent) -> Unit,
    onType: () -> Unit,
) {
    val focus = LocalFocusManager.current
    val label = when {
        state.query.isBlank() -> stringResource(Res.string.advanced_type_first)
        state.hits.isEmpty() -> stringResource(Res.string.advanced_show_none)
        else -> stringResource(Res.string.advanced_show, ayahCount(state.hits.size, format))
    }
    Column(Modifier.fillMaxWidth().background(AppTheme.colors.bg)) {
        Divider()
        Button(
            label,
            {
                if (state.query.isBlank()) {
                    onType()
                } else {
                    focus.clearFocus()
                    onIntent(SearchIntent.Submit)
                }
            },
            Modifier.fillMaxWidth().padding(horizontal = Layout.screenPadding, vertical = Space.s8),
        )
    }
}

/** What the reader's own choices found: the count, the root searched, and the verses, with nothing widened. */
internal fun LazyListScope.advancedResults(
    state: SearchUiState,
    answer: AdvancedAnswer,
    format: AppFormatter,
    onIntent: (SearchIntent) -> Unit,
) {
    if (state.hits.isEmpty()) {
        if (!state.searching) nothingChosen(answer.ways, format, onIntent)
        return
    }
    item(key = "count") {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s4)) {
            ResultsHeader(countLine(answer.places, state.hits.size, format))
            if (answer.roots.isNotEmpty()) Note(rootsLine(answer.roots, format))
            if (answer.dropped.isNotEmpty()) Note(stringResource(Res.string.search_dropped))
        }
    }
    found(state, format, onIntent)
}

/** Never a dead end: the nearest searches that do find something, each one tap away. */
private fun LazyListScope.nothingChosen(ways: List<WayOn>, format: AppFormatter, onIntent: (SearchIntent) -> Unit) {
    item(key = "none") {
        EmptyState(
            title = stringResource(Res.string.advanced_none),
            body = stringResource(
                if (ways.isEmpty()) Res.string.search_nothing_hint else Res.string.advanced_none_ways,
            ),
            action = null,
            onAction = {},
        )
    }
    if (ways.isEmpty()) return
    item(key = "ways") {
        Card(Modifier.fillMaxWidth()) {
            ways.forEachIndexed { i, way ->
                if (i > 0) Divider()
                ListRow(
                    wayLabel(way),
                    subtitle = ayahCount(way.ayahs, format),
                    trailing = RowTrailing.Chevron,
                    onClick = { onIntent(SearchIntent.Take(way)) },
                )
            }
        }
    }
}

@Composable
private fun wayLabel(way: WayOn): String = when (way.change) {
    Change.Spelling -> stringResource(Res.string.search_did_you_mean, way.text)
    Change.Marks -> stringResource(Res.string.advanced_way_marks)
    Change.Exclude -> stringResource(Res.string.advanced_way_exclude)
    Change.Place -> stringResource(Res.string.advanced_way_place)
    Change.AllWords -> stringResource(Res.string.advanced_way_all_words)
    Change.AnyWord -> stringResource(Res.string.advanced_way_any_word)
    Change.AllForms -> stringResource(Res.string.advanced_way_forms)
    Change.Root -> stringResource(Res.string.advanced_way_root)
    Change.Everything -> stringResource(Res.string.advanced_way_everything)
}

/** «الجذر: ص ب ر»: what «الجذر» searched, so a word of two roots is no surprise. */
@Composable
private fun rootsLine(roots: List<String>, format: AppFormatter): String {
    // The data writes every hamza of a root as ا, and no root has an ا of its own.
    val spelled = roots.map { root -> root.replace('ا', 'أ').toList().joinToString(" ") }
    return if (spelled.size == 1) {
        stringResource(Res.string.advanced_root_used, spelled.single())
    } else {
        stringResource(Res.string.advanced_roots_used, format.parts(spelled))
    }
}

@Composable
private fun Note(text: String) =
    BasicText(text, style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted))

/** «أين»: the whole Quran, or one surah, juz or hizb from a list; the chosen one shows its name. */
@Composable
private fun Places(
    state: SearchUiState,
    place: SearchPlace,
    format: AppFormatter,
    onIntent: (SearchIntent) -> Unit,
) {
    val chosen = placeLabel(place, state, format)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s8)) {
        Chip(
            stringResource(Res.string.advanced_place_all),
            selected = place == SearchPlace.WholeQuran,
            onClick = { onIntent(SearchIntent.ChoosePlace(SearchPlace.WholeQuran)) },
        )
        PlaceKind.entries.forEach { kind ->
            val selected = place.kind == kind
            Chip(
                if (selected) chosen else stringResource(kind.label),
                selected = selected,
                onClick = { onIntent(SearchIntent.ListPlaces(kind)) },
                trailing = AppIcon.Expand,
            )
        }
    }
}

/** The surahs, the thirty juz or the sixty hizbs, in a sheet; a tap chooses. */
@Composable
internal fun PlaceList(
    kind: PlaceKind,
    state: SearchUiState,
    format: AppFormatter,
    onIntent: (SearchIntent) -> Unit,
) {
    Label(stringResource(kind.label))
    val places = when (kind) {
        PlaceKind.Surah -> state.surahs.map { SearchPlace.Chapter(it.number) }
        PlaceKind.Juz -> (1..JUZ).map(SearchPlace::Juz)
        PlaceKind.Hizb -> (1..HIZBS).map(SearchPlace::Hizb)
    }
    LazyColumn(Modifier.fillMaxHeight(LIST_SHARE)) {
        items(places) { place ->
            ListRow(
                placeLabel(place, state, format),
                trailing = if (place == state.advanced?.place) Chosen else RowTrailing.None,
                onClick = { onIntent(SearchIntent.ChoosePlace(place)) },
            )
        }
    }
}

private val Chosen = RowTrailing.Value("✓")

@Composable
private fun Label(text: String) {
    BasicText(
        text,
        style = AppTheme.text.subhead.copy(color = AppTheme.colors.text),
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun formsLabel(forms: FormsRule): String = stringResource(
    when (forms) {
        FormsRule.AsTyped -> Res.string.advanced_forms_typed
        FormsRule.AllForms -> Res.string.advanced_forms_all
        FormsRule.Root -> Res.string.advanced_forms_root
    },
)

@Composable
private fun wordsLabel(words: WordsRule): String = stringResource(
    when (words) {
        WordsRule.Phrase -> Res.string.advanced_words_phrase
        WordsRule.All -> Res.string.advanced_words_all
        WordsRule.Any -> Res.string.advanced_words_any
    },
)

/** «كل القرآن», «سورة البقرة», «الجزء ٣» or «الحزب ٥». */
@Composable
private fun placeLabel(place: SearchPlace, state: SearchUiState, format: AppFormatter): String = when (place) {
    SearchPlace.WholeQuran -> stringResource(Res.string.advanced_place_all)
    is SearchPlace.Chapter -> stringResource(
        Res.string.advanced_surah_named,
        state.surahs.firstOrNull { it.number == place.number }?.name.orEmpty(),
    )
    is SearchPlace.Juz -> stringResource(Res.string.quran_juz, format.digits(place.number))
    is SearchPlace.Hizb -> stringResource(Res.string.quran_hizb, format.digits(place.number))
}

private val SearchPlace.kind: PlaceKind?
    get() = when (this) {
        SearchPlace.WholeQuran -> null
        is SearchPlace.Chapter -> PlaceKind.Surah
        is SearchPlace.Juz -> PlaceKind.Juz
        is SearchPlace.Hizb -> PlaceKind.Hizb
    }

private val PlaceKind.label
    get() = when (this) {
        PlaceKind.Surah -> Res.string.advanced_place_surah
        PlaceKind.Juz -> Res.string.advanced_place_juz
        PlaceKind.Hizb -> Res.string.advanced_place_hizb
    }

private const val JUZ = 30
private const val HIZBS = 60

/** How much of the screen the list of places may take. */
private const val LIST_SHARE = 0.7f
