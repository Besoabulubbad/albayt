package app.albayt.feature.study

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.Chip
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.OptionBox
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SearchField
import app.albayt.core.designsystem.component.SearchFieldLabels
import app.albayt.core.designsystem.component.SheetTitle
import app.albayt.core.designsystem.component.lastOf
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.WaysOfAWord
import app.albayt.core.localization.AppFormatter
import app.albayt.core.model.AyahKey
import app.albayt.core.model.SearchArea
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.WordStanding
import app.albayt.core.model.WordTie
import app.albayt.core.model.WordWay
import app.albayt.core.ui.title
import app.albayt.feature.study.resources.Res
import app.albayt.feature.study.resources.search_area_ayahs_row
import app.albayt.feature.study.resources.search_area_hizb
import app.albayt.feature.study.resources.search_area_hizb_row
import app.albayt.feature.study.resources.search_area_juz
import app.albayt.feature.study.resources.search_area_juz_row
import app.albayt.feature.study.resources.search_area_surahs_row
import app.albayt.feature.study.resources.search_area_whole
import app.albayt.feature.study.resources.search_ayahs_from
import app.albayt.feature.study.resources.search_ayahs_hint
import app.albayt.feature.study.resources.search_ayahs_none
import app.albayt.feature.study.resources.search_ayahs_to
import app.albayt.feature.study.resources.search_clear
import app.albayt.feature.study.resources.search_done
import app.albayt.feature.study.resources.search_drawn_line
import app.albayt.feature.study.resources.search_drawn_none
import app.albayt.feature.study.resources.search_drawn_so
import app.albayt.feature.study.resources.search_forms_line
import app.albayt.feature.study.resources.search_forms_of
import app.albayt.feature.study.resources.search_marked_line
import app.albayt.feature.study.resources.search_root_line
import app.albayt.feature.study.resources.search_root_of
import app.albayt.feature.study.resources.search_standing
import app.albayt.feature.study.resources.search_tie
import app.albayt.feature.study.resources.search_typed_line
import app.albayt.feature.study.resources.search_way_ask
import app.albayt.feature.study.resources.search_way_none
import app.albayt.feature.study.resources.search_way_of
import app.albayt.feature.study.resources.search_where
import app.albayt.feature.study.resources.search_without
import org.jetbrains.compose.resources.stringResource

/**
 * The sheets of choices of Q7. «بأي صورة» (Q7b) stays open after a choice, so that the count of the button under
 * it is seen with the ways beside one another; the others close with their choice.
 */
@Composable
internal fun ConditionSheets(
    state: ConditionsUiState,
    format: AppFormatter,
    onIntent: (ConditionsIntent) -> Unit,
    reducedMotion: Boolean,
) {
    val isList = state.sheet.isList()
    // What a sheet showed stays in it while it leaves.
    val list = lastOf(state.sheet?.takeIf { isList })
    val choices = lastOf(state.sheet?.takeIf { !isList })
    val close = { onIntent(ConditionsIntent.Sheet(null)) }
    PutsTheKeyboardAway(state)
    ModalSheet(
        visible = state.sheet != null && !isList,
        onDismiss = close,
        reducedMotion = reducedMotion,
        actions = if (choices == ConditionSheet.Ayahs) {
            { KeepAyahs(state.ayahs, onIntent) }
        } else {
            null
        },
    ) {
        when (choices) {
            is ConditionSheet.Ways -> {
                val word = state.word(choices.at)
                SheetTitle(
                    if (word.isBlank) {
                        stringResource(Res.string.search_way_ask)
                    } else {
                        stringResource(Res.string.search_way_of, word.text.trim())
                    },
                )
                Ways(word, state.ways, format, choices.at, onIntent)
            }
            is ConditionSheet.Tie -> Ties(state, choices.index, onIntent)
            ConditionSheet.Area -> Areas(state, format, onIntent)
            ConditionSheet.Ayahs -> AyahsTyped(state, format, onIntent)
            ConditionSheet.Standing -> Standings(state.search.standing, onIntent)
            ConditionSheet.Without -> {
                SheetTitle(stringResource(Res.string.search_without))
                Field(
                    state,
                    WordAt.Without,
                    stringResource(Res.string.search_without),
                    onIntent,
                    firstField(state.sheet.writes(state)),
                )
                Ways(state.word(WordAt.Without), state.ways, format, WordAt.Without, onIntent)
            }
            else -> Unit
        }
    }
    ModalSheet(
        visible = state.sheet != null && isList,
        onDismiss = close,
        reducedMotion = reducedMotion,
        // The surahs, the juz and the hizbs are lists that scroll by themselves.
        scrolls = false,
        actions = if (list == ConditionSheet.Surahs) {
            { Button(stringResource(Res.string.search_done), close, Modifier.fillMaxWidth()) }
        } else {
            null
        },
    ) { if (list != null) Places(list, state, format, onIntent) }
}

private fun ConditionSheet?.isList() =
    this == ConditionSheet.Surahs || this == ConditionSheet.Juz || this == ConditionSheet.Hizb

/**
 * The page's own field is not written on under a sheet: a sheet with a field takes the keyboard, and the others put it
 * away.
 */
@Composable
private fun PutsTheKeyboardAway(state: ConditionsUiState) {
    val focus = LocalFocusManager.current
    LaunchedEffect(state.sheet) { if (state.sheet != null && !state.sheet.writes(state)) focus.clearFocus() }
}

/** Whether the sheet opens with the keyboard up: one with a field, until that field holds something. */
private fun ConditionSheet?.writes(state: ConditionsUiState) = when (this) {
    ConditionSheet.Ayahs -> state.ayahs.from.isEmpty()
    ConditionSheet.Without -> state.word(WordAt.Without).text.isEmpty()
    else -> false
}

/** A sheet's first field, which is in use as the sheet opens when it [writes]. */
@Composable
private fun firstField(writes: Boolean): FocusRequester {
    val field = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (writes) field.requestFocus() }
    return field
}

/** Q7b: the five ways to take a word, each with how many places it finds before it is chosen. */
@Composable
private fun Ways(
    word: SoughtWord,
    ways: WaysOfAWord?,
    format: AppFormatter,
    at: WordAt,
    onIntent: (ConditionsIntent) -> Unit,
) = Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
    WordWay.entries.forEach { way ->
        val places = ways?.places?.get(way)
        OptionBox(
            title = way.label(),
            subtitle = way.line(word, ways),
            selected = way == word.way,
            onSelect = { onIntent(ConditionsIntent.Take(at, way)) },
            end = places?.let { count -> { Count(count, format) } },
        )
        val writings = ways?.writings.orEmpty()
        if (way == WordWay.AsDrawn && writings.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Space.s6),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    stringResource(Res.string.search_drawn_so),
                    style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
                )
                writings.forEach { (letters, count) ->
                    Chip(
                        "$letters ${format.digits(count)}",
                        selected = false,
                        onClick = { onIntent(ConditionsIntent.TakeDrawn(at, letters)) },
                        action = true,
                    )
                }
            }
        }
    }
}

@Composable
internal fun Count(count: Int, format: AppFormatter) = if (count == 0) {
    BasicText(
        stringResource(Res.string.search_way_none),
        style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
    )
} else {
    BasicText(format.digits(count), style = AppTheme.text.count.copy(color = AppTheme.colors.text))
}

/** What a way of taking a word is, whatever the word. */
@Composable
internal fun WordWay.line(): String = stringResource(
    when (this) {
        WordWay.AsTyped -> Res.string.search_typed_line
        WordWay.Marked -> Res.string.search_marked_line
        WordWay.AsDrawn -> Res.string.search_drawn_line
        WordWay.AllForms -> Res.string.search_forms_line
        WordWay.Root -> Res.string.search_root_line
    },
)

/** What a way does, said of this word where its data says it: «صَلَوٰة ، مع كل ما يتصل بها»، «ص ل و ، بكل صيغه». */
@Composable
private fun WordWay.line(word: SoughtWord, ways: WaysOfAWord?): String = when (this) {
    WordWay.AsTyped, WordWay.Marked -> line()
    WordWay.AsDrawn -> if (ways?.writings.isNullOrEmpty()) {
        line()
    } else {
        stringResource(Res.string.search_drawn_none, word.text.trim())
    }
    WordWay.AllForms -> {
        val names = ways?.forms.orEmpty().take(NAMES).map { it.title() }
        if (names.isEmpty()) {
            line()
        } else {
            stringResource(Res.string.search_forms_of, names.joinToString(" ، "))
        }
    }
    WordWay.Root -> {
        val roots = ways?.roots.orEmpty().take(NAMES).map { it.toList().joinToString(LETTERS_APART) }
        if (roots.isEmpty()) {
            line()
        } else {
            stringResource(Res.string.search_root_of, roots.joinToString(" ، "))
        }
    }
}

@Composable
private fun Ties(state: ConditionsUiState, index: Int, onIntent: (ConditionsIntent) -> Unit) {
    val now = state.search.added.getOrNull(index)?.tie
    SheetTitle(stringResource(Res.string.search_tie))
    Choices(WordTie.entries, now, { it.label() }) { onIntent(ConditionsIntent.Tie(index, it)) }
}

@Composable
private fun Standings(now: WordStanding, onIntent: (ConditionsIntent) -> Unit) {
    SheetTitle(stringResource(Res.string.search_standing))
    Choices(WordStanding.entries, now, { it.label() }) { onIntent(ConditionsIntent.Stand(it)) }
}

/** One choice among a few, each in its box. */
@Composable
private fun <T> Choices(all: List<T>, now: T?, label: @Composable (T) -> String, onChoose: (T) -> Unit) =
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        all.forEach { one -> OptionBox(label(one), selected = one == now, onSelect = { onChoose(one) }) }
    }

/** «أين»: the whole Quran at once, and the four that ask which. */
@Composable
private fun Areas(state: ConditionsUiState, format: AppFormatter, onIntent: (ConditionsIntent) -> Unit) {
    val now = state.search.area
    SheetTitle(stringResource(Res.string.search_where))
    val open = { sheet: ConditionSheet -> { onIntent(ConditionsIntent.Sheet(sheet)) } }
    val said = (now as? SearchArea.Ayahs)?.let { listOf(it.from, it.to) }.orEmpty()
        .map { named(it, state.surahNames, format) }
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        OptionBox(
            stringResource(Res.string.search_area_whole),
            selected = now == SearchArea.WholeQuran,
            onSelect = { onIntent(ConditionsIntent.In(SearchArea.WholeQuran)) },
        )
        OptionBox(
            stringResource(Res.string.search_area_surahs_row),
            selected = now is SearchArea.Surahs,
            onSelect = open(ConditionSheet.Surahs),
        )
        OptionBox(
            stringResource(Res.string.search_area_juz_row),
            selected = now is SearchArea.Juz,
            onSelect = open(ConditionSheet.Juz),
        )
        OptionBox(
            stringResource(Res.string.search_area_hizb_row),
            selected = now is SearchArea.Hizb,
            onSelect = open(ConditionSheet.Hizb),
        )
        OptionBox(
            stringResource(Res.string.search_area_ayahs_row),
            selected = now is SearchArea.Ayahs,
            onSelect = {
                onIntent(ConditionsIntent.Sheet(ConditionSheet.Ayahs))
                // The two fields open with the ayahs that are searched now, written as they are typed.
                if (now is SearchArea.Ayahs) onIntent(ConditionsIntent.TypeAyahs(from = said[0], to = said[1]))
            },
        )
    }
}

/** The surahs, of which several may be chosen; the thirty juz and the sixty hizbs, of which a press chooses one. */
@Composable
private fun Places(
    sheet: ConditionSheet,
    state: ConditionsUiState,
    format: AppFormatter,
    onIntent: (ConditionsIntent) -> Unit,
) = Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
    val area = state.search.area
    when (sheet) {
        ConditionSheet.Juz -> {
            SheetTitle(stringResource(Res.string.search_area_juz_row))
            LazyColumn {
                items(JUZ) { index ->
                    val juz = SearchArea.Juz(index + 1)
                    PlaceRow(stringResource(Res.string.search_area_juz, format.digits(juz.number)), juz == area) {
                        onIntent(ConditionsIntent.In(juz))
                    }
                }
            }
        }
        ConditionSheet.Hizb -> {
            SheetTitle(stringResource(Res.string.search_area_hizb_row))
            LazyColumn {
                items(HIZBS) { index ->
                    val hizb = SearchArea.Hizb(index + 1)
                    PlaceRow(stringResource(Res.string.search_area_hizb, format.digits(hizb.number)), hizb == area) {
                        onIntent(ConditionsIntent.In(hizb))
                    }
                }
            }
        }
        else -> {
            val chosen = (area as? SearchArea.Surahs)?.numbers.orEmpty()
            SheetTitle(
                stringResource(Res.string.search_area_surahs_row),
                value = if (chosen.isEmpty()) null else area.label(state.surahNames, format),
            )
            LazyColumn {
                items(state.surahs, key = { it.number }) { surah ->
                    PlaceRow(format.surah(surah.name), surah.number in chosen) {
                        onIntent(ConditionsIntent.TurnSurah(surah.number))
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceRow(name: String, chosen: Boolean, onClick: () -> Unit) = ListRow(
    title = name,
    modifier = Modifier.semantics { selected = chosen },
    trailing = if (chosen) RowTrailing.Check else RowTrailing.None,
    onClick = onClick,
)

/** «من آية إلى آية»: two places typed as the search reads one, and under each the ayah it names. */
@Composable
private fun AyahsTyped(state: ConditionsUiState, format: AppFormatter, onIntent: (ConditionsIntent) -> Unit) {
    val typed = state.ayahs
    SheetTitle(stringResource(Res.string.search_area_ayahs_row))
    AyahField(
        stringResource(Res.string.search_ayahs_from),
        typed.from,
        typed.fromKey,
        state,
        format,
        firstField(ConditionSheet.Ayahs.writes(state)),
    ) { onIntent(ConditionsIntent.TypeAyahs(it, typed.to)) }
    AyahField(stringResource(Res.string.search_ayahs_to), typed.to, typed.toKey, state, format) {
        onIntent(ConditionsIntent.TypeAyahs(typed.from, it))
    }
}

@Composable
private fun AyahField(
    label: String,
    text: String,
    key: AyahKey?,
    state: ConditionsUiState,
    format: AppFormatter,
    focus: FocusRequester? = null,
    onType: (String) -> Unit,
) = Column(verticalArrangement = Arrangement.spacedBy(Space.s6)) {
    val style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted)
    BasicText(label, style = style)
    SearchField(
        value = text,
        onValueChange = onType,
        placeholder = stringResource(Res.string.search_ayahs_hint),
        labels = SearchFieldLabels(clear = stringResource(Res.string.search_clear), name = label),
        focusRequester = focus,
    )
    if (text.isNotBlank()) {
        BasicText(
            key?.let { named(it, state.surahNames, format) } ?: stringResource(Res.string.search_ayahs_none),
            style = style,
        )
    }
}

@Composable
private fun KeepAyahs(typed: TypedAyahs, onIntent: (ConditionsIntent) -> Unit) = Button(
    stringResource(Res.string.search_done),
    { onIntent(ConditionsIntent.KeepAyahs) },
    Modifier.fillMaxWidth(),
    enabled = typed.fromKey != null && typed.toKey != null,
)

private const val JUZ = 30
private const val HIZBS = 60

/** How many forms or roots are named in the sheet of a word. */
private const val NAMES = 3

/** Between the letters of a root: a space that does not let a line break inside it. */
private const val LETTERS_APART = "\u00A0"
