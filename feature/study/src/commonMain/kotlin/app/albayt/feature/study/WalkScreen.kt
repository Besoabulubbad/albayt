package app.albayt.feature.study

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.AroundLine
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.FadedAyah
import app.albayt.core.designsystem.component.FootButton
import app.albayt.core.designsystem.component.FootButtons
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.MenuItem
import app.albayt.core.designsystem.component.MenuSheet
import app.albayt.core.designsystem.component.PageFontFamilies
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.StudyCard
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarAction
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.component.VerseRowBlocks
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.component.rememberPageFontFamilies
import app.albayt.core.designsystem.component.turnedByAFinger
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.FoundAyah
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.localization.written
import app.albayt.core.model.AyahKey
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.SectionChips
import app.albayt.core.ui.SectionNameSheet
import app.albayt.core.ui.StudySheets
import app.albayt.core.ui.dataOrNull
import app.albayt.core.ui.title
import app.albayt.feature.study.resources.Res
import app.albayt.feature.study.resources.study_all_places
import app.albayt.feature.study.resources.study_back
import app.albayt.feature.study.resources.study_earlier
import app.albayt.feature.study.resources.study_in_study
import app.albayt.feature.study.resources.study_last_place
import app.albayt.feature.study.resources.study_later
import app.albayt.feature.study.resources.study_note
import app.albayt.feature.study.resources.study_note_write
import app.albayt.feature.study.resources.study_open_mushaf
import app.albayt.feature.study.resources.study_place_of
import app.albayt.feature.study.resources.study_to_study
import app.albayt.feature.study.resources.study_walk_menu
import app.albayt.feature.study.resources.study_word_error
import app.albayt.feature.study.resources.study_word_gone
import org.jetbrains.compose.resources.stringResource

/**
 * «موضعًا موضعًا», stateless (design v10 C5; docs/specs/screens/study.md): the word and which of its places this is;
 * the ayah whole in a card with that one place lit and where it is; the ayahs around it, faded, with the chip
 * «السياق» that turns through one on each side, two, and none; the ayah's note; «إلى دراسة»; in a walk that began from
 * a study, that study's sections as chips; and at the foot «السابق» and «التالي», which a finger across the page does
 * too. At the last place one line says so.
 */
@Composable
fun WalkScreen(
    state: WalkUiState,
    onIntent: (WalkIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    val blocks = rememberLoadingBlocksShown(state.place is ScreenState.Loading)
    WalkContent(state, blocks, onIntent, modifier, reducedMotion)
}

@Composable
internal fun WalkContent(
    state: WalkUiState,
    blocks: Boolean,
    onIntent: (WalkIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val fonts = rememberPageFontFamilies(state.fonts.values)
    val place = state.place.dataOrNull
    Box(modifier.fillMaxSize()) {
        Column {
            Head(state, place, format, onIntent)
            if (place != null) {
                Box(
                    Modifier.weight(1f).turnedByAFinger(
                        onEarlier = { onIntent(WalkIntent.Earlier) },
                        onLater = { onIntent(WalkIntent.Later) },
                    ),
                ) { InHand(state, place, format, fonts, onIntent) }
                Foot(place.number, state.places, onIntent)
            } else {
                NotYet(state, blocks, onIntent)
            }
        }
        MenuSheet(
            visible = state.menu,
            items = listOf(
                MenuItem(null, stringResource(Res.string.study_all_places)) { onIntent(WalkIntent.AllPlaces) },
                MenuItem(null, stringResource(Res.string.study_open_mushaf)) { onIntent(WalkIntent.OpenMushaf) },
            ),
            onDismiss = { onIntent(WalkIntent.Menu(open = false)) },
            reducedMotion = reducedMotion,
        )
        StudySheets(state.pick, format, { onIntent(WalkIntent.Picked(it)) }, reducedMotion)
        SectionNameSheet(state.study?.naming, format, { onIntent(WalkIntent.Naming(it)) }, reducedMotion)
    }
}

/** What stands in the place of a walk that is not here: the blocks of a wait, or why it cannot be shown. */
@Composable
private fun NotYet(state: WalkUiState, blocks: Boolean, onIntent: (WalkIntent) -> Unit) {
    when (state.place) {
        ScreenState.Loading -> if (blocks) VerseRowBlocks()
        ScreenState.Empty -> EmptyState(
            title = stringResource(Res.string.study_word_gone),
            body = null,
            action = stringResource(Res.string.study_back),
            onAction = { onIntent(WalkIntent.Back) },
        )
        else -> Trouble(
            stringResource(Res.string.study_word_error),
            state.place,
            state.problem,
            onRetry = { onIntent(WalkIntent.Retry) },
            onBack = { onIntent(WalkIntent.Back) },
        )
    }
}

@Composable
private fun Head(state: WalkUiState, place: WalkPlace?, format: AppFormatter, onIntent: (WalkIntent) -> Unit) {
    val menu = TopBarAction(
        icon = AppIcon.Menu,
        label = stringResource(Res.string.study_walk_menu),
        onClick = { onIntent(WalkIntent.Menu(open = true)) },
    )
    TopBar(
        title = state.word?.title().orEmpty(),
        subtitle = place?.let {
            stringResource(Res.string.study_place_of, format.digits(it.number), format.digits(state.places))
        },
        back = TopBarBack(stringResource(Res.string.study_back)) { onIntent(WalkIntent.Back) },
        actions = if (place != null) listOf(menu) else emptyList(),
    )
}

/**
 * The place with what stands around it, over what is kept of it. A new place is shown with its card in sight: where
 * the ayahs before it are long, the page opens scrolled, so that the card begins within the upper third.
 */
@Composable
private fun InHand(
    state: WalkUiState,
    place: WalkPlace,
    format: AppFormatter,
    fonts: PageFontFamilies,
    onIntent: (WalkIntent) -> Unit,
) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val scroll = remember(place.number) { ScrollState(0) }
    var above by remember(place.number) { mutableIntStateOf(0) }
    val room = constraints.maxHeight
    LaunchedEffect(place.number, state.around, above) {
        scroll.scrollTo((above - room / UPPER_PART).coerceAtLeast(0))
    }
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(bottom = Space.s16)) {
        Column(Modifier.onSizeChanged { above = it.height }) {
            Around(place.context.before.takeLast(state.around), state, format, fonts)
        }
        StudyCard(
            ayah = studyAyah(place.verse, state.fonts, format),
            fonts = fonts,
            modifier = Modifier.padding(vertical = Space.s4),
            place = placeLine(place.verse, format),
        )
        Around(place.context.after.take(state.around), state, format, fonts)
        AroundLine(
            aroundChoice(state.around, saysNone = true) { onIntent(WalkIntent.Around) },
            Modifier.padding(horizontal = Space.s20),
        )
        Kept(state, format, onIntent)
        state.study?.let { InStudy(it, place.verse.ayah.key, format, onIntent) }
        if (place.number == state.places) {
            BasicText(
                stringResource(Res.string.study_last_place),
                style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
                modifier = Modifier.padding(horizontal = Space.s20, vertical = Space.s12),
            )
        }
    }
}

@Composable
private fun Around(ayahs: List<FoundAyah>, state: WalkUiState, format: AppFormatter, fonts: PageFontFamilies) =
    ayahs.forEach { FadedAyah(studyAyah(it, state.fonts, format), fonts, Modifier.padding(horizontal = Space.s20)) }

/** The ayah's own note, and «إلى دراسة» with the names of the studies that hold it. */
@Composable
private fun Kept(state: WalkUiState, format: AppFormatter, onIntent: (WalkIntent) -> Unit) = RowList(
    Modifier.padding(top = Space.s4),
) {
    ListRow(
        title = stringResource(Res.string.study_note),
        subtitle = state.note?.let(format::written) ?: stringResource(Res.string.study_note_write),
        icon = AppIcon.Note,
        trailing = RowTrailing.Chevron,
        // The person's own words are kept to one line; the app's own sentence wraps like any other.
        subtitleOnOneLine = state.note != null,
        onClick = { onIntent(WalkIntent.OpenNote) },
    )
    Divider()
    ListRow(
        title = stringResource(Res.string.study_to_study),
        subtitle = state.studies.takeIf { it.isNotEmpty() }?.let { names -> format.parts(names.map(format::written)) },
        icon = AppIcon.Collection,
        trailing = RowTrailing.Chevron,
        onClick = { onIntent(WalkIntent.ToStudy) },
    )
}

/** «في دراسة «…»»: the sections of the study the walk began from, those the ayah stands in filled, and a new one. */
@Composable
private fun InStudy(study: WalkStudy, key: AyahKey, format: AppFormatter, onIntent: (WalkIntent) -> Unit) {
    SectionHeader(
        stringResource(Res.string.study_in_study, format.written(study.name)),
        Modifier.padding(top = Space.s8, bottom = Space.s6),
    )
    SectionChips(
        study.sections,
        key,
        { onIntent(WalkIntent.Section(it)) },
        Modifier.padding(horizontal = Space.screenGutter),
        adds = true,
    )
}

@Composable
private fun Foot(number: Int, places: Int, onIntent: (WalkIntent) -> Unit) = FootButtons(
    listOf(
        FootButton(
            stringResource(Res.string.study_earlier),
            { onIntent(WalkIntent.Earlier) },
            icon = AppIcon.Earlier,
            enabled = number > 1,
        ),
        FootButton(
            stringResource(Res.string.study_later),
            { onIntent(WalkIntent.Later) },
            trailing = AppIcon.Later,
            primary = true,
            enabled = number < places,
        ),
    ),
)

/** The card of a place begins within this part of the page's height. */
private const val UPPER_PART = 3
