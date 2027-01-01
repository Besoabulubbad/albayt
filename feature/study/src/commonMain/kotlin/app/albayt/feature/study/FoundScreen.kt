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
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Chip
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.FootButton
import app.albayt.core.designsystem.component.FootButtons
import app.albayt.core.designsystem.component.GroupHead
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.PageFontFamilies
import app.albayt.core.designsystem.component.PlacesLine
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SheetTitle
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarAction
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.component.VerseRowBlocks
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.component.rememberPageFontFamilies
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.localization.written
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.StudySheets
import app.albayt.core.ui.dataOrNull
import app.albayt.core.ui.placesCounted
import app.albayt.core.ui.pluralString
import app.albayt.core.ui.title
import app.albayt.feature.study.resources.Res
import app.albayt.feature.study.resources.search_area_surah
import app.albayt.feature.study.resources.search_ayah_after
import app.albayt.feature.study.resources.search_ayah_before
import app.albayt.feature.study.resources.search_dropped
import app.albayt.feature.study.resources.search_error
import app.albayt.feature.study.resources.search_keep
import app.albayt.feature.study.resources.search_keep_ayahs
import app.albayt.feature.study.resources.search_keep_itself
import app.albayt.feature.study.resources.search_kept_in
import app.albayt.feature.study.resources.search_look_form
import app.albayt.feature.study.resources.search_look_order
import app.albayt.feature.study.resources.search_look_shape
import app.albayt.feature.study.resources.search_look_surah
import app.albayt.feature.study.resources.search_looser_none
import app.albayt.feature.study.resources.search_looser_ways
import app.albayt.feature.study.resources.search_show_zero
import app.albayt.feature.study.resources.search_title
import app.albayt.feature.study.resources.search_to_conditions
import app.albayt.feature.study.resources.study_back
import app.albayt.feature.study.resources.study_place_by_place
import app.albayt.feature.study.resources.study_places_in
import org.jetbrains.compose.resources.stringResource

/**
 * What an advanced search found, stateless (design v10 Q7c): the count over the search in words, the sliders that go
 * back to its conditions, four ways to look at the result, and its ayahs, drawn as every list of verses is, with the
 * matched words lit. By surah, by form and by writing, the result is headings with their counts, each closed until it
 * is pressed. At the foot, «احفظ في دراسة», which asks whether the search or its ayahs, and «موضعًا موضعًا».
 *
 * A search that finds nothing offers the nearest ones that do: each with one condition let go of, and its count.
 */
@Composable
fun FoundScreen(
    state: FoundUiState,
    onIntent: (FoundIntent) -> Unit,
    modifier: Modifier = Modifier,
    list: LazyListState = rememberLazyListState(),
    reducedMotion: Boolean = false,
) {
    val blocks = rememberLoadingBlocksShown(state.counts is ScreenState.Loading)
    FoundContent(state, blocks, onIntent, modifier, list, reducedMotion)
}

@Composable
internal fun FoundContent(
    state: FoundUiState,
    blocks: Boolean,
    onIntent: (FoundIntent) -> Unit,
    modifier: Modifier = Modifier,
    list: LazyListState = rememberLazyListState(),
    reducedMotion: Boolean = false,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val counts = state.counts.dataOrNull
    Box(modifier.fillMaxSize()) {
        Column {
            Head(state, format, onIntent)
            when {
                counts != null -> {
                    Found(state, counts, format, list, onIntent, Modifier.weight(1f))
                    FoundFoot(counts, onIntent, walks = !state.locked)
                }
                state.counts is ScreenState.Loading -> if (blocks) VerseRowBlocks()
                state.counts is ScreenState.Empty -> Nearest(state, format, onIntent)
                else -> Trouble(
                    stringResource(Res.string.search_error),
                    state.counts,
                    state.problem,
                    onRetry = { onIntent(FoundIntent.Retry) },
                    onBack = { onIntent(FoundIntent.Back) },
                )
            }
        }
        StudySheets(state.pick, format, { onIntent(FoundIntent.Picked(it)) }, reducedMotion)
        WhatToKeep(state.keeping, onIntent, reducedMotion)
    }
}

/** «٢٦ آية» over the search in words; «بحث متقدم» while there is no count to say. */
@Composable
private fun Head(state: FoundUiState, format: AppFormatter, onIntent: (FoundIntent) -> Unit) = TopBar(
    title = state.counts.dataOrNull?.let { ayahsCounted(it.ayahs, format) } ?: stringResource(Res.string.search_title),
    subtitle = state.search?.inWords(state.surahNames, format)?.takeIf { it.isNotEmpty() },
    back = TopBarBack(stringResource(Res.string.study_back)) { onIntent(FoundIntent.Back) },
    actions = listOfNotNull(
        TopBarAction(AppIcon.SearchOptions, stringResource(Res.string.search_to_conditions), {
            onIntent(FoundIntent.Conditions)
        }).takeUnless { state.locked },
    ),
)

@Composable
private fun Found(
    state: FoundUiState,
    counts: FoundCounts,
    format: AppFormatter,
    list: LazyListState,
    onIntent: (FoundIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fonts = rememberPageFontFamilies(state.fonts.values)
    Column(modifier) {
        PlacesLine(
            stringResource(
                Res.string.study_places_in,
                ayahsCounted(counts.ayahs, format),
                pluralString(InSurahs, counts.surahs, format.digits(counts.surahs)),
            ),
        )
        LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = Space.s16)) {
            result(state, counts, format, fonts, onIntent)
        }
    }
}

/** The four ways to look at a result, and its lines. */
internal fun LazyListScope.result(
    state: FoundUiState,
    counts: FoundCounts,
    format: AppFormatter,
    fonts: PageFontFamilies,
    onIntent: (FoundIntent) -> Unit,
) {
    item(key = "looks") { Looks(state, counts, format, onIntent) }
    itemsIndexed(
        state.lines,
        key = { _, line -> line.key(state.lines) },
        contentType = { _, line -> line::class },
    ) { index, line -> Line(index, line, state, format, fonts, onIntent) }
}

/** A line's own name in the list. An ayah may stand in it twice, as what was found and beside another. */
private fun FoundLine.key(lines: List<FoundLine>): String = when (this) {
    is FoundLine.Part -> "part:$name"
    is FoundLine.Verse -> "ayah:${hit.key}:${hit.ranges}:$beside:${if (beside == null) "" else lines.indexOf(this)}"
}

/** The four chips, and what there is to say of the whole result. */
@Composable
private fun Looks(
    state: FoundUiState,
    counts: FoundCounts,
    format: AppFormatter,
    onIntent: (FoundIntent) -> Unit,
) = Column(Modifier.padding(horizontal = Space.screenGutter)) {
    if (!state.locked) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s6)) {
            FoundLook.entries.forEach { look ->
                val label = when (look) {
                    FoundLook.InOrder -> Res.string.search_look_order
                    FoundLook.BySurah -> Res.string.search_look_surah
                    FoundLook.ByForm -> Res.string.search_look_form
                    FoundLook.ByShape -> Res.string.search_look_shape
                }
                Chip(stringResource(label), look == state.look, { onIntent(FoundIntent.Look(look)) })
            }
        }
    }
    if (state.keptIn.isNotEmpty()) {
        val names = state.keptIn.map { "«$it»" }
        Said(stringResource(Res.string.search_kept_in, names.joinToString(" ، ").let(format::written)))
    }
    if (counts.dropped) Said(stringResource(Res.string.search_dropped))
}

@Composable
private fun Said(text: String) = BasicText(
    text,
    style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
    modifier = Modifier.padding(vertical = Space.s4),
)

@Composable
private fun LazyItemScope.Line(
    index: Int,
    line: FoundLine,
    state: FoundUiState,
    format: AppFormatter,
    fonts: PageFontFamilies,
    onIntent: (FoundIntent) -> Unit,
) {
    when (line) {
        is FoundLine.Part -> GroupHead(
            title = line.name.title(state.surahNames, format),
            count = if (line.name is PartName.Surah) {
                ayahsCounted(line.count, format)
            } else {
                placesCounted(line.count, format)
            },
            open = line.open,
            onTurn = { onIntent(FoundIntent.Turn(line.name)) },
        )
        is FoundLine.Verse -> {
            LaunchedEffect(index, line) { onIntent(FoundIntent.Near(index)) }
            val found = state.shown[line.hit]
            if (found == null) {
                VerseRowBlocks(rows = 1)
            } else {
                val place = placeLine(found, format)
                VerseLine(
                    found,
                    state.form,
                    state.fonts,
                    fonts,
                    place = when (line.beside) {
                        null -> place
                        Beside.Before -> format.parts(stringResource(Res.string.search_ayah_before), place)
                        Beside.After -> format.parts(stringResource(Res.string.search_ayah_after), place)
                    },
                ) { onIntent(FoundIntent.OpenAyah(found.ayah.key)) }
            }
        }
    }
}

@Composable
private fun PartName.title(names: Map<Int, String>, format: AppFormatter): String = when (this) {
    is PartName.Surah -> stringResource(Res.string.search_area_surah, format.surah(names[number].orEmpty()))
    is PartName.Form -> words.map { it.title() }.joinToString(" ")
    is PartName.Shape -> letters
}

@Composable
internal fun FoundFoot(
    counts: FoundCounts,
    onIntent: (FoundIntent) -> Unit,
    walks: Boolean = true,
) = FootButtons(
    listOfNotNull(
        FootButton(
            stringResource(Res.string.search_keep),
            { onIntent(FoundIntent.Keep(asking = true)) },
            AppIcon.Collection,
        ),
        FootButton(
            stringResource(Res.string.study_place_by_place),
            { onIntent(FoundIntent.Walk) },
            AppIcon.PlaceByPlace,
            primary = true,
        ).takeIf { walks && counts.places > 1 },
    ),
)

/** «احفظ في دراسة»: the search, which is run again with one press, or the ayahs it finds today. */
@Composable
internal fun WhatToKeep(visible: Boolean, onIntent: (FoundIntent) -> Unit, reducedMotion: Boolean) = ModalSheet(
    visible = visible,
    onDismiss = { onIntent(FoundIntent.Keep(asking = false)) },
    reducedMotion = reducedMotion,
) {
    SheetTitle(stringResource(Res.string.search_keep))
    RowList(inSheet = true) {
        ListRow(
            stringResource(Res.string.search_keep_itself),
            icon = AppIcon.SearchOptions,
            trailing = RowTrailing.Chevron,
            onClick = { onIntent(FoundIntent.KeepSearch) },
        )
        Divider()
        ListRow(
            stringResource(Res.string.search_keep_ayahs),
            icon = AppIcon.Collection,
            trailing = RowTrailing.Chevron,
            onClick = { onIntent(FoundIntent.KeepAyahs) },
        )
    }
}

/** Never a dead end: the nearest searches that do find something, each one press away. */
@Composable
private fun Nearest(state: FoundUiState, format: AppFormatter, onIntent: (FoundIntent) -> Unit) =
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Space.s16)) {
        item(key = "none") {
            EmptyState(
                modifier = Modifier.padding(horizontal = Space.screenGutter),
                title = stringResource(Res.string.search_show_zero),
                body = stringResource(
                    if (state.looser.isEmpty()) Res.string.search_looser_none else Res.string.search_looser_ways,
                ),
                action = if (state.looser.isEmpty()) stringResource(Res.string.search_to_conditions) else null,
                onAction = { onIntent(FoundIntent.Conditions) },
            )
        }
        if (state.looser.isNotEmpty()) {
            item(key = "nearest") {
                RowList(Modifier.fillMaxWidth().padding(top = Space.s12)) {
                    state.looser.forEachIndexed { i, looser ->
                        if (i > 0) Divider()
                        ListRow(
                            looser.by.label(),
                            subtitle = ayahsCounted(looser.ayahs, format),
                            trailing = RowTrailing.Chevron,
                            onClick = { onIntent(FoundIntent.Take(looser)) },
                        )
                    }
                }
            }
        }
    }
