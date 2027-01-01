package app.albayt.feature.study

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.FootButton
import app.albayt.core.designsystem.component.FootButtons
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SearchField
import app.albayt.core.designsystem.component.SearchFieldLabels
import app.albayt.core.designsystem.component.TextLink
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.component.WordCard
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.StudySearch
import app.albayt.core.ui.Plural
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.pluralString
import app.albayt.feature.study.resources.Res
import app.albayt.feature.study.resources.search_and
import app.albayt.feature.study.resources.search_another
import app.albayt.feature.study.resources.search_clear
import app.albayt.feature.study.resources.search_error
import app.albayt.feature.study.resources.search_hint
import app.albayt.feature.study.resources.search_remove
import app.albayt.feature.study.resources.search_show
import app.albayt.feature.study.resources.search_show_few
import app.albayt.feature.study.resources.search_show_many
import app.albayt.feature.study.resources.search_show_one
import app.albayt.feature.study.resources.search_show_other
import app.albayt.feature.study.resources.search_show_two
import app.albayt.feature.study.resources.search_show_zero
import app.albayt.feature.study.resources.search_simple
import app.albayt.feature.study.resources.search_standing
import app.albayt.feature.study.resources.search_tie
import app.albayt.feature.study.resources.search_title
import app.albayt.feature.study.resources.search_type_first
import app.albayt.feature.study.resources.search_way
import app.albayt.feature.study.resources.search_where
import app.albayt.feature.study.resources.search_without
import app.albayt.feature.study.resources.search_without_none
import app.albayt.feature.study.resources.search_word
import app.albayt.feature.study.resources.study_back
import org.jetbrains.compose.resources.stringResource

/**
 * «بحث متقدم», stateless (design v10 Q7, Q7b): a search built as it would be said. A card for the word and for each
 * one added, with how it is taken and how it stands to the first; then where, where in its ayah, and what is left out.
 * Each row opens a short sheet of choices. A line under them says the whole search in words, and the button counts.
 *
 * [writes], the page opens with the keyboard up, in the first word's field.
 */
@Composable
fun ConditionsScreen(
    state: ConditionsUiState,
    onIntent: (ConditionsIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
    writes: Boolean = false,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    Box(modifier.fillMaxSize()) {
        Column {
            TopBar(
                title = stringResource(Res.string.search_title),
                back = TopBarBack(stringResource(Res.string.study_back)) { onIntent(ConditionsIntent.Back) },
            )
            if (state.problem != null) {
                Trouble(
                    stringResource(Res.string.search_error),
                    ScreenState.Loading,
                    state.problem,
                    onRetry = { onIntent(ConditionsIntent.Retry) },
                    onBack = { onIntent(ConditionsIntent.Back) },
                )
            } else {
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(top = Space.s4, bottom = Space.s12),
                    verticalArrangement = Arrangement.spacedBy(Space.s8),
                ) { Conditions(state, format, onIntent, writes) }
                Foot(state, format, onIntent)
            }
        }
        ConditionSheets(state, format, onIntent, reducedMotion)
    }
}

@Composable
private fun Conditions(
    state: ConditionsUiState,
    format: AppFormatter,
    onIntent: (ConditionsIntent) -> Unit,
    writes: Boolean,
) {
    val search = state.search
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (writes) first.requestFocus() }
    WordCard(
        label = stringResource(Res.string.search_word),
        field = { Field(state, WordAt.First, stringResource(Res.string.search_word), onIntent, first) },
    ) { WayRow(state, WordAt.First, onIntent) }
    // «كلمة أخرى» puts the person in the new word's field at once.
    var asked by remember { mutableStateOf<Int?>(null) }
    search.added.forEachIndexed { index, added ->
        val field = remember { FocusRequester() }
        LaunchedEffect(asked) {
            if (asked == index) {
                field.requestFocus()
                asked = null
            }
        }
        val label = stringResource(Res.string.search_and)
        // Several added words say which of them each is.
        val name = if (search.added.size == 1) label else "$label ${format.digits(index + 1)}"
        WordCard(
            label = label,
            remove = TextLink(
                stringResource(Res.string.search_remove),
            ) { onIntent(ConditionsIntent.RemoveWord(index)) },
            field = { Field(state, WordAt.Added(index), name, onIntent, field) },
        ) {
            WayRow(state, WordAt.Added(index), onIntent)
            Divider(Modifier.padding(horizontal = Space.s12))
            Opens(stringResource(Res.string.search_tie), added.tie.label(), ConditionSheet.Tie(index), onIntent)
        }
    }
    if (search.added.size + 1 < StudySearch.MOST_WORDS) {
        Button(
            stringResource(Res.string.search_another),
            {
                asked = search.added.size
                onIntent(ConditionsIntent.AddWord)
            },
            Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter),
            kind = ButtonKind.Secondary,
            icon = AppIcon.Add,
        )
    }
    RowList {
        val area = search.area.label(state.surahNames, format)
        Opens(stringResource(Res.string.search_where), area, ConditionSheet.Area, onIntent)
        Divider()
        Opens(stringResource(Res.string.search_standing), search.standing.label(), ConditionSheet.Standing, onIntent)
        Divider()
        val without = search.without?.takeUnless { it.isBlank }?.said()
            ?: stringResource(Res.string.search_without_none)
        Opens(stringResource(Res.string.search_without), without, ConditionSheet.Without, onIntent)
    }
    val said = search.inWords(state.surahNames, format)
    if (said.isNotEmpty()) {
        BasicText(
            said,
            style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
            modifier = Modifier.padding(horizontal = Space.s20, vertical = Space.s4),
        )
    }
}

/**
 * The field of one word, which a screen reader hears by its [name]. It holds several words too: they are then
 * searched as they follow one another.
 */
@Composable
internal fun Field(
    state: ConditionsUiState,
    at: WordAt,
    name: String,
    onIntent: (ConditionsIntent) -> Unit,
    focus: FocusRequester? = null,
) = SearchField(
    value = state.word(at).text,
    onValueChange = { onIntent(ConditionsIntent.Type(at, it)) },
    placeholder = stringResource(Res.string.search_hint),
    labels = SearchFieldLabels(clear = stringResource(Res.string.search_clear), name = name),
    focusRequester = focus,
)

@Composable
private fun WayRow(state: ConditionsUiState, at: WordAt, onIntent: (ConditionsIntent) -> Unit) =
    Opens(stringResource(Res.string.search_way), state.word(at).way.label(), ConditionSheet.Ways(at), onIntent)

/** A row that says what is chosen now and opens the sheet of the other choices. */
@Composable
private fun Opens(title: String, value: String, sheet: ConditionSheet, onIntent: (ConditionsIntent) -> Unit) = ListRow(
    title,
    trailing = RowTrailing.Choice(value),
    onClick = { onIntent(ConditionsIntent.Sheet(sheet)) },
)

/** «البحث البسيط», and «اعرض ٢٦ آية», which counts as the person chooses. */
@Composable
private fun Foot(state: ConditionsUiState, format: AppFormatter, onIntent: (ConditionsIntent) -> Unit) {
    val found = state.found
    val typed = !state.search.first.isBlank
    FootButtons(
        listOf(
            FootButton(stringResource(Res.string.search_simple), { onIntent(ConditionsIntent.Simple) }),
            FootButton(
                when {
                    !typed -> stringResource(Res.string.search_type_first)
                    found == null -> stringResource(Res.string.search_show)
                    else -> pluralString(Show, found, format.digits(found))
                },
                { onIntent(ConditionsIntent.Show) },
                primary = true,
                enabled = typed,
            ),
        ),
    )
}

/** «لا آية بهذه الشروط»، «اعرض آية واحدة»، «اعرض آيتين»، «اعرض ٢٦ آية». */
private val Show = Plural(
    Res.string.search_show_zero,
    Res.string.search_show_one,
    Res.string.search_show_two,
    Res.string.search_show_few,
    Res.string.search_show_many,
    Res.string.search_show_other,
)
