package app.albayt.feature.quran

import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.ChipChoice
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.IconButton
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.OpenPlaceRow
import app.albayt.core.designsystem.component.PageFontFamilies
import app.albayt.core.designsystem.component.RecentSearchRow
import app.albayt.core.designsystem.component.ResultRow
import app.albayt.core.designsystem.component.ResultVerse
import app.albayt.core.designsystem.component.ResultsEnd
import app.albayt.core.designsystem.component.ResultsLine
import app.albayt.core.designsystem.component.SearchField
import app.albayt.core.designsystem.component.SearchFieldLabels
import app.albayt.core.designsystem.component.SearchHead
import app.albayt.core.designsystem.component.SmartLine
import app.albayt.core.designsystem.component.StepChips
import app.albayt.core.designsystem.component.StudyWordLine
import app.albayt.core.designsystem.component.TextLink
import app.albayt.core.designsystem.component.rememberPageFontFamilies
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.FoundAyah
import app.albayt.core.domain.SearchAnswer
import app.albayt.core.domain.SearchLevel
import app.albayt.core.domain.TypedPlace
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.localization.within
import app.albayt.core.model.PageFont
import app.albayt.core.model.StudyWord
import app.albayt.core.model.TextForm
import app.albayt.core.model.rootLetters
import app.albayt.core.ui.Plural
import app.albayt.core.ui.ProblemButton
import app.albayt.core.ui.pluralString
import app.albayt.core.ui.rootName
import app.albayt.core.ui.title
import app.albayt.core.ui.words
import app.albayt.feature.quran.resources.Res
import app.albayt.feature.quran.resources.advanced_title
import app.albayt.feature.quran.resources.quran_search_placeholder
import app.albayt.feature.quran.resources.search_ayah_of
import app.albayt.feature.quran.resources.search_ayahs_of
import app.albayt.feature.quran.resources.search_back
import app.albayt.feature.quran.resources.search_chip_all_words
import app.albayt.feature.quran.resources.search_chip_as_written
import app.albayt.feature.quran.resources.search_chip_attached
import app.albayt.feature.quran.resources.search_chip_nearest
import app.albayt.feature.quran.resources.search_clear
import app.albayt.feature.quran.resources.search_clear_recent
import app.albayt.feature.quran.resources.search_did_you_mean
import app.albayt.feature.quran.resources.search_dropped
import app.albayt.feature.quran.resources.search_error
import app.albayt.feature.quran.resources.search_forget_one
import app.albayt.feature.quran.resources.search_nothing
import app.albayt.feature.quran.resources.search_nothing_hint
import app.albayt.feature.quran.resources.search_open_ayah
import app.albayt.feature.quran.resources.search_open_hizb
import app.albayt.feature.quran.resources.search_open_juz
import app.albayt.feature.quran.resources.search_open_page
import app.albayt.feature.quran.resources.search_open_surah
import app.albayt.feature.quran.resources.search_page
import app.albayt.feature.quran.resources.search_place_hint
import app.albayt.feature.quran.resources.search_places
import app.albayt.feature.quran.resources.search_places_few
import app.albayt.feature.quran.resources.search_places_many
import app.albayt.feature.quran.resources.search_places_one
import app.albayt.feature.quran.resources.search_places_other
import app.albayt.feature.quran.resources.search_places_two
import app.albayt.feature.quran.resources.search_places_zero
import app.albayt.feature.quran.resources.search_recent
import app.albayt.feature.quran.resources.search_results_end
import app.albayt.feature.quran.resources.search_step_all_forms
import app.albayt.feature.quran.resources.search_step_all_words
import app.albayt.feature.quran.resources.search_step_nearest
import app.albayt.feature.quran.resources.search_step_root
import app.albayt.feature.quran.resources.search_study_word
import app.albayt.feature.quran.resources.search_surah_number
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Search, stateless (design v10 Q6, Q6c and Q6b; the advanced search is still design v9's Q7): the field; under it
 * one line with what was found and «بحث متقدم»; before typing, the recent searches, each removable; then the row
 * that opens the place typed («22:21», «بقرة ٤٠»), and the results as flat rows, each the whole verse with every
 * match lit, in the form chosen in الإعدادات (ADR 0050).
 */
@Composable
fun SearchScreen(
    state: SearchUiState,
    onIntent: (SearchIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val field = remember { FocusRequester() }
    val list = rememberLazyListState()
    HideKeyboardOnDrag(list)
    StartAtTheTop(state.panelOpen, list)
    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Results(state, format, field, list, onIntent, Modifier.weight(1f))
            if (state.panelOpen) ShowResults(state, format, onIntent, onType = field::requestFocus)
        }
        ModalSheet(
            visible = state.picking != null,
            onDismiss = { onIntent(SearchIntent.ListPlaces(null)) },
            reducedMotion = reducedMotion,
            // The places are a list that scrolls by itself.
            scrolls = false,
        ) {
            state.picking?.let { PlaceList(it, state, format, onIntent) }
        }
    }
}

/** Reading the results puts the keyboard away. */
@Composable
private fun HideKeyboardOnDrag(list: LazyListState) {
    val focus = LocalFocusManager.current
    val dragged by list.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(dragged) { if (dragged) focus.clearFocus() }
}

/** The results of closed choices are read from the first one. (Not on coming back from a verse: the place is kept.) */
@Composable
private fun StartAtTheTop(panelOpen: Boolean, list: LazyListState) {
    var wasOpen by rememberSaveable { mutableStateOf(panelOpen) }
    LaunchedEffect(panelOpen) {
        if (wasOpen && !panelOpen) list.scrollToItem(0)
        wasOpen = panelOpen
    }
}

@Composable
private fun Results(
    state: SearchUiState,
    format: AppFormatter,
    field: FocusRequester,
    list: LazyListState,
    onIntent: (SearchIntent) -> Unit,
    modifier: Modifier,
) {
    // Each page's font is read once and held while the results are on screen, not once for each row.
    val fonts = rememberPageFontFamilies(state.fonts.values)
    // Flat, from one side of the screen to the other (the board's Q6): each part keeps its own 16 from the sides.
    LazyColumn(modifier = modifier.fillMaxWidth(), state = list, contentPadding = PaddingValues(bottom = Space.s16)) {
        item(key = "field") { Field(state, field, onIntent) }
        item(key = "first") { FirstLine(state, format, onIntent) }
        if (state.panelOpen && state.advanced != null) {
            item(key = "panel") { AdvancedPanel(state, state.advanced, format, onIntent) }
        }
        val answer = state.answer
        when {
            state.query.isBlank() -> if (!state.panelOpen) recent(state, onIntent)
            state.problem != null -> item { Failed(state.problem, onIntent) }
            answer != null -> results(state, answer, format, fonts, onIntent)
            // Under the open choices only their count is said, on the button.
            state.found != null -> if (!state.panelOpen) advancedResults(state, state.found, format, fonts, onIntent)
        }
    }
}

/** The field, focused with the keyboard up when search opens (once: not again on coming back from a result). */
@Composable
private fun Field(state: SearchUiState, focus: FocusRequester, onIntent: (SearchIntent) -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current
    var focusedOnce by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!focusedOnce) {
            focus.requestFocus()
            keyboard?.show()
            focusedOnce = true
        }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = Space.screenGutter, end = Space.screenGutter, top = Space.s8),
    ) {
        IconButton(AppIcon.Back, stringResource(Res.string.search_back), { onIntent(SearchIntent.Back) })
        SearchField(
            value = state.query,
            onValueChange = { onIntent(SearchIntent.Type(it)) },
            placeholder = stringResource(Res.string.quran_search_placeholder),
            labels = SearchFieldLabels(clear = stringResource(Res.string.search_clear)),
            onSearch = { onIntent(SearchIntent.Submit) },
            focusRequester = focus,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Before typing (Q6c): the recent searches as slim rows under their line. A row searches for its words again; its ×
 * takes it alone out of the list, and «امسح» takes them all. With none kept, nothing is drawn: the field's own
 * words invite.
 */
private fun LazyListScope.recent(
    state: SearchUiState,
    onIntent: (SearchIntent) -> Unit,
) {
    if (state.recent.isEmpty()) return
    item(key = "recent") {
        Column {
            SearchHead(
                stringResource(Res.string.search_recent),
                action = TextLink(stringResource(Res.string.search_clear_recent)) {
                    onIntent(SearchIntent.ForgetRecent)
                },
            )
            state.recent.forEach { text ->
                key(text) {
                    RecentSearchRow(
                        text = text,
                        onClick = { onIntent(SearchIntent.Pick(text)) },
                        removeLabel = stringResource(Res.string.search_forget_one, text),
                        onRemove = { onIntent(SearchIntent.Forget(text)) },
                    )
                }
            }
        }
    }
}

private fun LazyListScope.results(
    state: SearchUiState,
    answer: SearchAnswer,
    format: AppFormatter,
    fonts: PageFontFamilies,
    onIntent: (SearchIntent) -> Unit,
) {
    answer.place?.let { place -> item(key = "place") { Place(place, state, format, onIntent) } }
    if (answer.level == null) {
        if (answer.place == null && !state.searching) item { Nothing() }
        return
    }
    studies(state, format, onIntent)
    item(key = "explanation") { Explanation(state, answer, format, onIntent) }
    found(state, format, fonts, onIntent)
}

/** «ادرس هذه الكلمة» (Q6): a row for each word of the text behind the one typed, the most frequent first. */
private fun LazyListScope.studies(state: SearchUiState, format: AppFormatter, onIntent: (SearchIntent) -> Unit) {
    items(state.studies, key = { "study:${it.code}" }, contentType = { "study" }) { word ->
        val root = word.rootLetters?.takeIf { word is StudyWord.Form }
        StudyWordLine(
            text = stringResource(Res.string.search_study_word),
            word = format.parts(listOfNotNull(word.title(), root?.let { rootName(it) })),
            onClick = { onIntent(SearchIntent.Study(word)) },
        )
    }
}

/**
 * The verses loaded so far, each a flat row in the form the person chose; the next ones load as the last of these
 * comes near. Under the last verse of all, the line that says how they are ordered.
 */
internal fun LazyListScope.found(
    state: SearchUiState,
    format: AppFormatter,
    fonts: PageFontFamilies,
    onIntent: (SearchIntent) -> Unit,
) {
    items(state.shown, key = { it.ayah.key.toString() }, contentType = { state.form }) { found ->
        Result(found, state, format, fonts, onIntent)
    }
    if (state.hasMore && state.shown.size >= SearchViewModel.PAGE) {
        item(key = "more${state.shown.size}") { LaunchedEffect(Unit) { onIntent(SearchIntent.More) } }
    } else if (!state.hasMore && state.shown.size > 1) {
        item(key = "end") { ResultsEnd(stringResource(Res.string.search_results_end)) }
    }
}

/**
 * A place typed instead of words (search-rules §8; Q6b): one slim row that opens it, with where it is at its end.
 * While the place is all that was found, the line under it says what can be typed.
 */
@Composable
private fun Place(place: TypedPlace, state: SearchUiState, format: AppFormatter, onIntent: (SearchIntent) -> Unit) {
    val surah = state.answer?.placeSurah.orEmpty()
    val title = when (place) {
        is TypedPlace.Verse -> stringResource(Res.string.search_open_ayah, format.reference(surah, place.key.ayah))
        is TypedPlace.Verses -> stringResource(
            Res.string.search_open_ayah,
            format.reference(surah, place.from.ayah, place.to.ayah),
        )
        is TypedPlace.Page -> stringResource(Res.string.search_open_page, format.digits(place.number))
        is TypedPlace.Juz -> stringResource(Res.string.search_open_juz, format.digits(place.number))
        is TypedPlace.Hizb -> stringResource(Res.string.search_open_hizb, format.digits(place.number))
        is TypedPlace.Chapter -> stringResource(Res.string.search_open_surah, format.surah(surah))
    }
    Column {
        OpenPlaceRow(title, { onIntent(SearchIntent.OpenPlace) }, meta = placeMeta(place, state.placeFacts, format))
        if (state.answer?.level == null) {
            BasicText(
                stringResource(Res.string.search_place_hint),
                style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
                modifier = Modifier.padding(horizontal = Space.s20, vertical = Space.s10),
            )
        }
    }
}

/**
 * Where the place is: «الآية ٥٢ من ٧٨» for an ayah, «الآيات ٢١٩–٢٢٠ من ٢٨٦» for a run of them, and the page a
 * surah, a juz or a hizb opens at. A page has said its number already.
 */
@Composable
private fun placeMeta(place: TypedPlace, facts: PlaceFacts?, format: AppFormatter): String? = when (place) {
    is TypedPlace.Verse -> facts?.ayahs?.let { count ->
        stringResource(Res.string.search_ayah_of, format.digits(place.key.ayah), format.digits(count))
    }
    is TypedPlace.Verses -> facts?.ayahs?.let { count ->
        val run = format.range(place.from.ayah, place.to.ayah)
        stringResource(Res.string.search_ayahs_of, run, format.digits(count))
    }
    is TypedPlace.Chapter, is TypedPlace.Juz, is TypedPlace.Hizb ->
        facts?.page?.let { stringResource(Res.string.search_page, format.digits(it)) }
    is TypedPlace.Page -> null
}

/**
 * The screen's first line, under the field (the board's Q6): what was found, once, and «بحث متقدم» at its end, where
 * it stays whatever is typed. While the advanced search is in use the chip is lit, and under the line are its
 * conditions and the way back to the simple search.
 */
@Composable
private fun FirstLine(state: SearchUiState, format: AppFormatter, onIntent: (SearchIntent) -> Unit) {
    val focus = LocalFocusManager.current
    Column {
        ResultsLine(
            count = count(state, format),
            advanced = ChipChoice(stringResource(Res.string.advanced_title), selected = state.advanced != null) {
                focus.clearFocus() // the keyboard makes room for the choices
                onIntent(SearchIntent.ToggleAdvanced)
            },
        )
        AdvancedInUse(state, format, onIntent)
    }
}

/** «٤ آيات», or for one word «١٢ موضعًا في ١٢ آية»: said while there are results under the line, and only then. */
@Composable
private fun count(state: SearchUiState, format: AppFormatter): String? {
    if (state.query.isBlank() || state.panelOpen) return null
    if (state.failed || state.hits.isEmpty()) return null
    val answer = state.answer
    return when {
        state.found != null -> countLine(state.found.places, state.hits.size, format)
        // A place typed and nothing else is its row alone: there is no list to count.
        answer?.level == null -> null
        else -> countLine(answer.places?.takeIf { state.level == answer.level }, state.hits.size, format)
    }
}

/** How the search was widened, if it was; and for words found as typed, the wider reading beside it. */
@Composable
private fun Explanation(
    state: SearchUiState,
    answer: SearchAnswer,
    format: AppFormatter,
    onIntent: (SearchIntent) -> Unit,
) {
    val level = state.level ?: return
    val line = explanationLine(answer, level, oneWord = !state.query.trim().contains(' '))
    val chips = simpleChips(state, answer, level, format, onIntent)
    if (line == null && chips.isEmpty() && answer.dropped.isEmpty()) return
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter, vertical = Space.s8),
        verticalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        if (line != null) SmartLine(line, emptyList())
        if (chips.isNotEmpty()) StepChips(chips)
        if (answer.dropped.isNotEmpty()) Note(stringResource(Res.string.search_dropped))
    }
}

@Composable
internal fun countLine(places: Int?, count: Int, format: AppFormatter): String {
    val ayahs = ayahCount(count, format)
    if (places == null) return ayahs
    val found = pluralString(Places, places, format.digits(places))
    return stringResource(Res.string.search_places, found, format.within(ayahs))
}

@Composable
internal fun ayahCount(count: Int, format: AppFormatter): String = pluralString(Ayahs, count, format.digits(count))

/**
 * The simple search's two readings, each with its count: «كما كتبتها ٤» and «وما اتصل بها ٢٥» for one word; for
 * several, the words in a row («كما كتبتها», or «أقرب عبارة» where no ayah has them so) and «الكلمات معًا». Every form
 * of a word and its root are in «بحث متقدم» (owner, 2026-12-22).
 */
@Composable
private fun simpleChips(
    state: SearchUiState,
    answer: SearchAnswer,
    level: SearchLevel,
    format: AppFormatter,
    onIntent: (SearchIntent) -> Unit,
): List<ChipChoice> {
    val (first, second) = answer.readings() ?: return emptyList()
    if (level != first && level != second) return emptyList()
    val oneWord = !state.query.trim().contains(' ')
    return listOf(first, second).map { step ->
        val label = when (step) {
            SearchLevel.AsWritten -> Res.string.search_chip_as_written
            SearchLevel.Nearest -> Res.string.search_chip_nearest
            else -> if (oneWord) Res.string.search_chip_attached else Res.string.search_chip_all_words
        }
        val count = format.digits(answer.counts.getValue(step))
        ChipChoice(stringResource(label, count), step == level) { onIntent(SearchIntent.ShowLevel(step)) }
    }
}

/**
 * The two readings worth offering, the one shown first at the head; null where there is one. The words apart are
 * offered after the phrase when they are in more ayahs than it; the nearest phrase after them, whenever it was counted:
 * then it has an ayah they have not (search-rules §5).
 */
private fun SearchAnswer.readings(): Pair<SearchLevel, SearchLevel>? {
    val first = level?.takeIf { !quoted } ?: return null
    val together = counts[SearchLevel.AllWords] ?: 0
    return when {
        first == SearchLevel.AllWords && (counts[SearchLevel.Nearest] ?: 0) > 0 -> first to SearchLevel.Nearest
        first != SearchLevel.AsWritten && first != SearchLevel.Nearest -> null
        (counts[first] ?: 0) < together -> first to SearchLevel.AllWords
        else -> null
    }
}

/**
 * The line on `accentTint`: the step it widened to, or «هل تقصد: …؟» (docs/specs/search-rules.md §5). [oneWord] has no
 * «words together» to explain: the letters attached to it are what the chips say.
 */
@Composable
private fun explanationLine(answer: SearchAnswer, level: SearchLevel, oneWord: Boolean): String? = when {
    oneWord && level == SearchLevel.AllWords -> null
    level == SearchLevel.NearSpelling -> answer.corrections.values.mapNotNull { it.firstOrNull() }
        .joinToString(" ").takeIf { it.isNotEmpty() }?.let { stringResource(Res.string.search_did_you_mean, it) }
    level == answer.level -> stepLine(level)?.let { stringResource(it) }
    else -> null
}

private fun stepLine(level: SearchLevel): StringResource? = when (level) {
    SearchLevel.Nearest -> Res.string.search_step_nearest
    SearchLevel.AllWords -> Res.string.search_step_all_words
    SearchLevel.AllForms -> Res.string.search_step_all_forms
    SearchLevel.Root -> Res.string.search_step_root
    SearchLevel.AsWritten, SearchLevel.NearSpelling -> null
}

/**
 * A result: the whole verse in the form the person chose (ADR 0050), with every match lit, then where it is: «السورة
 * ٢ ، البقرة ١٥٣ ، الصفحة ٢٣». Tapping opens it in the Mushaf. A screen reader hears where it is and then the
 * verse's own words with their marks, whichever form is drawn.
 */
@Composable
private fun Result(
    found: FoundAyah,
    state: SearchUiState,
    format: AppFormatter,
    fonts: PageFontFamilies,
    onIntent: (SearchIntent) -> Unit,
) {
    val ayah = found.ayah
    val verse = when (state.form) {
        TextForm.Bare -> ResultVerse.Text(found.bare.words, found.bare.lit)
        TextForm.Marked -> ResultVerse.Text(found.marked.words, found.marked.lit)
        TextForm.Printed ->
            ResultVerse.Printed(ayah.words, found.highlighted, ayah.page, state.fonts[ayah.page] ?: PageFont.Fallback)
    }
    ResultRow(
        verse = verse,
        place = format.parts(
            stringResource(Res.string.search_surah_number, format.digits(ayah.key.surah)),
            format.reference(found.surahName, ayah.key.ayah),
            stringResource(Res.string.search_page, format.digits(ayah.page)),
        ),
        spoken = remember(found) { found.marked.words.joinToString(" ") },
        onClick = { onIntent(SearchIntent.OpenAyah(ayah.key.toString())) },
        fonts = fonts,
    )
}

@Composable
private fun Nothing() {
    Box(Modifier.fillMaxWidth().padding(start = Space.screenGutter, end = Space.screenGutter, top = Space.s24)) {
        EmptyState(
            title = stringResource(Res.string.search_nothing),
            body = stringResource(Res.string.search_nothing_hint),
            action = null,
            onAction = {},
        )
    }
}

/** What could not be done, then why and what the person can do, then the one button (the board's U5). */
@Composable
private fun Failed(problem: Problem, onIntent: (SearchIntent) -> Unit) {
    val words = problem.words()
    EmptyState(
        modifier = Modifier.padding(horizontal = Space.screenGutter),
        title = stringResource(Res.string.search_error),
        body = words?.body,
        action = words?.action(ProblemButton.Retry, ProblemButton.Back),
        onAction = { onIntent(if (words?.button == ProblemButton.Back) SearchIntent.Back else SearchIntent.Submit) },
    )
}

/** «موضع واحد»، «موضعان»، «٣ مواضع»، «١٢ موضعًا». */
private val Places = Plural(
    Res.string.search_places_zero,
    Res.string.search_places_one,
    Res.string.search_places_two,
    Res.string.search_places_few,
    Res.string.search_places_many,
    Res.string.search_places_other,
)
