package app.albayt.feature.study

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.CompareRow
import app.albayt.core.designsystem.component.CompareTable
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.OptionBox
import app.albayt.core.designsystem.component.PageFontFamilies
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SearchField
import app.albayt.core.designsystem.component.SearchFieldLabels
import app.albayt.core.designsystem.component.SegmentedControl
import app.albayt.core.designsystem.component.SheetTitle
import app.albayt.core.designsystem.component.TextLink
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.component.VerseRowBlocks
import app.albayt.core.designsystem.component.WordCard
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.component.rememberPageFontFamilies
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.ComparedSide
import app.albayt.core.domain.ComparedWord
import app.albayt.core.domain.ComparedWords
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.WordWay
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.StudySheets
import app.albayt.core.ui.dataOrNull
import app.albayt.core.ui.title
import app.albayt.feature.study.resources.Res
import app.albayt.feature.study.resources.compare_ask
import app.albayt.feature.study.resources.compare_ayahs
import app.albayt.feature.study.resources.compare_first
import app.albayt.feature.study.resources.compare_first_alone
import app.albayt.feature.study.resources.compare_first_none
import app.albayt.feature.study.resources.compare_places
import app.albayt.feature.study.resources.compare_second
import app.albayt.feature.study.resources.compare_second_alone
import app.albayt.feature.study.resources.compare_second_none
import app.albayt.feature.study.resources.compare_surahs
import app.albayt.feature.study.resources.compare_title
import app.albayt.feature.study.resources.compare_together
import app.albayt.feature.study.resources.compare_together_none
import app.albayt.feature.study.resources.search_clear
import app.albayt.feature.study.resources.search_error
import app.albayt.feature.study.resources.search_hint
import app.albayt.feature.study.resources.search_way
import app.albayt.feature.study.resources.search_way_ask
import app.albayt.feature.study.resources.study_back
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** How many things stand over the open list: the card of the two words, their table, and the control. */
internal const val OVER_THE_LIST = 3

/**
 * «قارن كلمتين», stateless (design v10 Q7e): the two words with one «بأي صورة» for both; their places, ayahs and surahs
 * side by side; and the ayahs that hold both, or one without the other, each list looked at, kept and walked as the
 * result of a search is ([FoundScreen]). While a word is missing one line asks for it, and nothing else stands.
 *
 * [writes], the page opens with the keyboard up, in the first word's field.
 */
@Composable
fun CompareScreen(
    state: CompareUiState,
    onIntent: (CompareIntent) -> Unit,
    modifier: Modifier = Modifier,
    list: LazyListState = rememberLazyListState(),
    reducedMotion: Boolean = false,
    writes: Boolean = false,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val inList = { intent: FoundIntent -> onIntent(CompareIntent.InList(intent)) }
    Box(modifier.fillMaxSize()) {
        Column {
            TopBar(
                title = stringResource(Res.string.compare_title),
                back = TopBarBack(stringResource(Res.string.study_back)) { onIntent(CompareIntent.Back) },
            )
            if (state.problem != null) {
                Trouble(
                    stringResource(Res.string.search_error),
                    ScreenState.Loading,
                    state.problem,
                    onRetry = { onIntent(CompareIntent.Retry) },
                    onBack = { onIntent(CompareIntent.Back) },
                )
            } else {
                Compared(state, format, list, writes, onIntent, Modifier.weight(1f))
                val counts = state.found.counts.dataOrNull
                if (counts != null && state.compared != null) FoundFoot(counts, inList)
            }
        }
        StudySheets(state.found.pick, format, { inList(FoundIntent.Picked(it)) }, reducedMotion)
        WhatToKeep(state.found.keeping, inList, reducedMotion)
        WaysOfBoth(state, format, onIntent, reducedMotion)
    }
}

@Composable
private fun Compared(
    state: CompareUiState,
    format: AppFormatter,
    list: LazyListState,
    writes: Boolean,
    onIntent: (CompareIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fonts = rememberPageFontFamilies(state.found.fonts.values)
    val blocks = rememberLoadingBlocksShown(!state.isMissing && state.found.counts is ScreenState.Loading)
    LazyColumn(
        modifier.fillMaxWidth(),
        state = list,
        contentPadding = PaddingValues(top = Space.s4, bottom = Space.s16),
    ) {
        item(key = "words") { TwoWords(state, writes, onIntent) }
        val compared = state.compared
        if (state.isMissing) {
            item(key = "ask") { Line(stringResource(Res.string.compare_ask)) }
        } else if (compared != null) {
            item(key = "table") { Table(compared, format, onIntent) }
            item(key = "sides") { Sides(compared, state.side, format, onIntent) }
            open(state, blocks, format, fonts, onIntent)
        } else if (blocks) {
            item(key = "blocks") { VerseRowBlocks() }
        }
    }
}

/** The open list: its ayahs, one line where it has none, or why it cannot be shown. */
private fun LazyListScope.open(
    state: CompareUiState,
    blocks: Boolean,
    format: AppFormatter,
    fonts: PageFontFamilies,
    onIntent: (CompareIntent) -> Unit,
) {
    val inList = { intent: FoundIntent -> onIntent(CompareIntent.InList(intent)) }
    when (val counts = state.found.counts) {
        is ScreenState.Content -> result(state.found, counts.data, format, fonts, inList)
        ScreenState.Loading -> if (blocks) item(key = "blocks") { VerseRowBlocks() }
        ScreenState.Empty -> item(key = "none") {
            Line(
                stringResource(
                    when (state.side) {
                        ComparedSide.Together -> Res.string.compare_together_none
                        ComparedSide.First -> Res.string.compare_first_none
                        ComparedSide.Second -> Res.string.compare_second_none
                    },
                ),
            )
        }
        else -> item(key = "trouble") {
            Trouble(
                stringResource(Res.string.search_error),
                counts,
                state.found.problem,
                onRetry = { inList(FoundIntent.Retry) },
                onBack = { onIntent(CompareIntent.Back) },
            )
        }
    }
}

@Composable
private fun Line(text: String) = BasicText(
    text,
    style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
    modifier = Modifier.padding(horizontal = Space.s20, vertical = Space.s12),
)

/** The two fields in one card, and «بأي صورة» for both. */
@Composable
private fun TwoWords(state: CompareUiState, writes: Boolean, onIntent: (CompareIntent) -> Unit) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (writes) first.requestFocus() }
    WordCard(
        label = null,
        modifier = Modifier.padding(bottom = Space.s8),
        field = {
            Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
                Word(state.first.text, Res.string.compare_first, first) { onIntent(CompareIntent.TypeFirst(it)) }
                Word(state.second.text, Res.string.compare_second) { onIntent(CompareIntent.TypeSecond(it)) }
            }
        },
    ) {
        ListRow(
            stringResource(Res.string.search_way),
            trailing = RowTrailing.Choice(state.first.way.label()),
            onClick = { onIntent(CompareIntent.Choose(open = true)) },
        )
    }
}

@Composable
private fun Word(text: String, name: StringResource, focus: FocusRequester? = null, onType: (String) -> Unit) =
    SearchField(
        value = text,
        onValueChange = onType,
        placeholder = stringResource(Res.string.search_hint),
        labels = SearchFieldLabels(clear = stringResource(Res.string.search_clear), name = stringResource(name)),
        focusRequester = focus,
    )

/** What a word is called over its column: what it gathers, or as it was typed. */
@Composable
private fun ComparedWord.name(): String = gathers?.title() ?: sought.text.trim()

@Composable
private fun Table(compared: ComparedWords, format: AppFormatter, onIntent: (CompareIntent) -> Unit) {
    val names = listOf(compared.first.name(), compared.second.name())
    val row = @Composable { label: StringResource, count: (ComparedWord) -> Int ->
        val title = stringResource(label)
        val counts = listOf(compared.first, compared.second).map { format.digits(count(it)) }
        CompareRow(title, counts, format.heard(listOf(title) + names.zip(counts) { name, one -> "$name $one" }))
    }
    CompareTable(
        names = listOf(
            TextLink(names.first()) { onIntent(CompareIntent.OpenFirst) },
            TextLink(names.last()) { onIntent(CompareIntent.OpenSecond) },
        ),
        rows = listOf(
            row(Res.string.compare_places) { it.places },
            row(Res.string.compare_ayahs) { it.ayahs },
            row(Res.string.compare_surahs) { it.surahs },
        ),
        modifier = Modifier.padding(bottom = Space.s8),
    )
}

/** «معًا ٢٦ ، الأولى وحدها ٥٢ ، الثانية وحدها ٦». */
@Composable
private fun Sides(
    compared: ComparedWords,
    side: ComparedSide,
    format: AppFormatter,
    onIntent: (CompareIntent) -> Unit,
) = SegmentedControl(
    options = ComparedSide.entries.map {
        val label = when (it) {
            ComparedSide.Together -> Res.string.compare_together
            ComparedSide.First -> Res.string.compare_first_alone
            ComparedSide.Second -> Res.string.compare_second_alone
        }
        stringResource(label, format.digits(compared.ayahs.getValue(it)))
    },
    selected = side.ordinal,
    onSelect = { onIntent(CompareIntent.Show(ComparedSide.entries[it])) },
    modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).padding(bottom = Space.s8),
    stacks = true,
)

/** «بأي صورة» of both words at once: the five ways, each with how many places it finds of the first and the second. */
@Composable
private fun WaysOfBoth(
    state: CompareUiState,
    format: AppFormatter,
    onIntent: (CompareIntent) -> Unit,
    reducedMotion: Boolean,
) {
    val focus = LocalFocusManager.current
    LaunchedEffect(state.choosing) { if (state.choosing) focus.clearFocus() }
    ModalSheet(
        visible = state.choosing,
        onDismiss = { onIntent(CompareIntent.Choose(open = false)) },
        reducedMotion = reducedMotion,
    ) {
        SheetTitle(stringResource(Res.string.search_way_ask))
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
            WordWay.entries.forEach { way ->
                val places = state.ways?.map { it.places[way] }.orEmpty()
                OptionBox(
                    title = way.label(),
                    subtitle = way.line(),
                    selected = way == state.first.way,
                    onSelect = { onIntent(CompareIntent.Take(way)) },
                    end = places.filterNotNull().takeIf { it.size == places.size && it.isNotEmpty() }?.let { counts ->
                        {
                            CountsOfBoth(counts, format)
                        }
                    },
                )
            }
        }
    }
}

/** «٨٣ ، ٣٢», in the order of the two fields; «لا شيء» where neither is found. */
@Composable
private fun CountsOfBoth(counts: List<Int>, format: AppFormatter) = if (counts.all { it == 0 }) {
    Count(0, format)
} else {
    BasicText(
        format.parts(counts.map(format::digits)),
        style = AppTheme.text.count.copy(color = AppTheme.colors.text),
    )
}
