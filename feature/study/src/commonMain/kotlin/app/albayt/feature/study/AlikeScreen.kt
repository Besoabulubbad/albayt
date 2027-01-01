package app.albayt.feature.study

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.PlacesLine
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.component.VerseRowBlocks
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.component.rememberPageFontFamilies
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.FoundAyah
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.SharedRun
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.pluralString
import app.albayt.core.ui.title
import app.albayt.feature.study.resources.Res
import app.albayt.feature.study.resources.alike_error
import app.albayt.feature.study.resources.alike_first
import app.albayt.feature.study.resources.alike_in
import app.albayt.feature.study.resources.alike_said
import app.albayt.feature.study.resources.alike_title
import app.albayt.feature.study.resources.study_back
import org.jetbrains.compose.resources.stringResource

/**
 * «الآيات المتشابهة», stateless (design v10 Q1c): the runs of words that ayahs share, the longest first. A run is shown
 * where it first stands, lit in its ayah, which is whole as every verse is; under it how long it is, in how many
 * ayahs, and which this one is. A press opens all its places.
 */
@Composable
fun AlikeScreen(state: AlikeUiState, onIntent: (AlikeIntent) -> Unit, modifier: Modifier = Modifier) {
    val blocks = rememberLoadingBlocksShown(state.runs is ScreenState.Loading)
    AlikeContent(state, blocks, onIntent, modifier)
}

@Composable
internal fun AlikeContent(
    state: AlikeUiState,
    blocks: Boolean,
    onIntent: (AlikeIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val fonts = rememberPageFontFamilies(state.fonts.values)
    Column(modifier.fillMaxSize()) {
        TopBar(
            title = stringResource(Res.string.alike_title),
            back = TopBarBack(stringResource(Res.string.study_back)) { onIntent(AlikeIntent.Back) },
        )
        when (val runs = state.runs) {
            is ScreenState.Content -> {
                PlacesLine(stringResource(Res.string.alike_said))
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Space.s16)) {
                    itemsIndexed(runs.data, { _, run -> run.word.code }) { index, run ->
                        LaunchedEffect(index) { onIntent(AlikeIntent.Near(index)) }
                        val found = state.shown[index]
                        if (found == null) {
                            VerseRowBlocks(rows = 1)
                        } else {
                            VerseLine(found, state.form, state.fonts, fonts, about(run, found, format)) {
                                onIntent(AlikeIntent.Open(run.word))
                            }
                        }
                    }
                }
            }
            ScreenState.Loading -> if (blocks) VerseRowBlocks()
            else -> Trouble(
                stringResource(Res.string.alike_error),
                runs,
                state.problem,
                onRetry = { onIntent(AlikeIntent.Retry) },
                onBack = { onIntent(AlikeIntent.Back) },
            )
        }
    }
}

/** «٤ كلمات متتابعة ، في ٦ آيات ، أولها البقرة ٤٣». */
@Composable
private fun about(run: SharedRun, found: FoundAyah, format: AppFormatter): String = format.parts(
    run.word.title(),
    stringResource(Res.string.alike_in, pluralString(InAyahs, run.ayahs, format.digits(run.ayahs))),
    stringResource(Res.string.alike_first, format.reference(found.surahName, found.ayah.key.ayah)),
)
