package app.albayt.feature.shelf

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.ProblemPart
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.common.Problems
import app.albayt.core.common.causeOf
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.component.VerseRowBlocks
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.component.rememberPageFontFamilies
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.Findings
import app.albayt.core.domain.FoundAyah
import app.albayt.core.domain.OpenFinding
import app.albayt.core.domain.Shelf
import app.albayt.core.domain.VerseListLook
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PageFont
import app.albayt.core.model.TextForm
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ScreenViewModel
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState
import app.albayt.core.ui.ayahsCounted
import app.albayt.feature.shelf.resources.Res
import app.albayt.feature.shelf.resources.shelf_ayahs_empty_body
import app.albayt.feature.shelf.resources.shelf_back
import app.albayt.feature.shelf.resources.shelf_collection_error
import app.albayt.feature.shelf.resources.shelf_empty_title
import app.albayt.feature.shelf.resources.shelf_finding_add_ayah
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import org.jetbrains.compose.resources.stringResource

/**
 * «أضف آية من الدراسة» (design v10 Q9d; the board draws the way to it and not the page): the ayahs of the study, as its
 * own page shows them, each with whether the finding rests on it. A press puts one in or takes it out.
 */
data class FindingAyahsUiState(
    val ayahs: ScreenState<List<FoundAyah>> = ScreenState.Loading,
    val chosen: Set<AyahKey> = emptySet(),
    val form: TextForm = TextForm.Printed,
    val fonts: Map<Int, PageFont> = emptyMap(),
    val problem: Problem? = null,
) : UiState

sealed interface FindingAyahsIntent : UiIntent {
    data object Back : FindingAyahsIntent
    data object Retry : FindingAyahsIntent
    data class Press(val key: AyahKey) : FindingAyahsIntent
}

sealed interface FindingAyahsEffect : UiEffect {
    data object Back : FindingAyahsEffect
}

class FindingAyahsViewModel(
    private val studyId: String,
    private val findingId: String,
    private val shelf: Shelf,
    private val findings: Findings,
    private val look: VerseListLook,
    private val analytics: Analytics,
) : ScreenViewModel<FindingAyahsUiState, FindingAyahsIntent, FindingAyahsEffect>(FindingAyahsUiState()) {

    private val fonts = ShownFonts(look, { launch(work = it) }) { page, font ->
        setState { copy(fonts = fonts + (page to font)) }
    }
    private var reading: Job? = null
    private var failures = 0

    init {
        read()
    }

    override fun handle(intent: FindingAyahsIntent) {
        when (intent) {
            FindingAyahsIntent.Back -> sendEffect(FindingAyahsEffect.Back)
            FindingAyahsIntent.Retry -> read()
            is FindingAyahsIntent.Press -> press(intent.key)
        }
    }

    private fun read() {
        reading?.cancel()
        setState { copy(ayahs = ScreenState.Loading, problem = null) }
        reading = launch(twiceIsSafe = true) {
            combine(shelf.collection(studyId), findings.open(findingId, studyId), look.form, ::Triple)
                .collect { (study, finding, form) ->
                    when {
                        study is AppResult.Failure -> unread(study.error)
                        finding is AppResult.Failure -> unread(finding.error)
                        study is AppResult.Success && finding is AppResult.Success ->
                            show(study.value?.verses, finding.value, form)
                    }
                }
        }
    }

    private suspend fun show(ayahs: List<FoundAyah>?, finding: OpenFinding?, form: TextForm) {
        // The study is gone: so is what its ayahs were chosen for.
        if (ayahs == null || finding == null) {
            reading?.cancel()
            sendEffect(FindingAyahsEffect.Back)
            return
        }
        if (form == TextForm.Printed) fonts.follow(ayahs)
        failures = 0
        setState {
            copy(
                ayahs = if (ayahs.isEmpty()) ScreenState.Empty else ScreenState.Content(ayahs),
                chosen = finding.ayahs.mapTo(mutableSetOf()) { it.verse.ayah.key },
                form = form,
                problem = null,
            )
        }
    }

    private fun unread(error: AppError) {
        setState { copy(ayahs = ScreenState.fromError(error), problem = Problem.of(error, failures > 0)) }
        failures++
        analytics.problem(error, ProblemPart.Shelf)
    }

    override fun failed(cause: Cause) {
        if (currentState.problem != null) return
        setState {
            copy(ayahs = ScreenState.Error(AppError.Unexpected()), problem = Problem.of(cause, failures > 0))
        }
        failures++
        analytics.problem(cause, ProblemPart.Shelf)
    }

    /** What could not be kept leaves the row as it was, and the app's shell says so over the page. */
    private fun press(key: AyahKey) {
        val out = key in currentState.chosen
        write {
            val done = if (out) findings.lift(findingId, key) else findings.restOn(findingId, studyId, listOf(key))
            if (done is AppResult.Failure) Problems.unanswered(causeOf(done.error))
        }
    }
}

@Composable
fun FindingAyahsScreen(
    state: FindingAyahsUiState,
    onIntent: (FindingAyahsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val blocks = rememberLoadingBlocksShown(state.ayahs is ScreenState.Loading)
    FindingAyahsContent(state, blocks, onIntent, modifier)
}

/** The page with its loading [blocks] shown or not: the wait before them is [FindingAyahsScreen]'s. */
@Composable
internal fun FindingAyahsContent(
    state: FindingAyahsUiState,
    blocks: Boolean,
    onIntent: (FindingAyahsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val families = rememberPageFontFamilies(state.fonts.values)
    val look = remember(state.form, state.fonts, families) { VerseLook(state.form, state.fonts, families) }
    Column(modifier.fillMaxSize()) {
        TopBar(
            title = stringResource(Res.string.shelf_finding_add_ayah),
            back = TopBarBack(stringResource(Res.string.shelf_back)) { onIntent(FindingAyahsIntent.Back) },
            subtitle = ayahsCounted(state.chosen.size, format).takeIf { state.chosen.isNotEmpty() },
        )
        when (val ayahs = state.ayahs) {
            ScreenState.Loading -> if (blocks) VerseRowBlocks()
            ScreenState.Empty -> EmptyState(
                title = stringResource(Res.string.shelf_empty_title),
                body = stringResource(Res.string.shelf_ayahs_empty_body),
                action = null,
                onAction = {},
            )
            is ScreenState.Content ->
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Space.s16)) {
                    items(ayahs.data, key = { it.ayah.key.toString() }) { verse ->
                        val key = verse.ayah.key
                        ListVerse(
                            verse,
                            look,
                            format,
                            onClick = { onIntent(FindingAyahsIntent.Press(key)) },
                            chosen = key in state.chosen,
                        )
                    }
                }
            is ScreenState.Error, is ScreenState.Offline -> Unread(
                stringResource(Res.string.shelf_collection_error),
                state.problem,
                onRetry = { onIntent(FindingAyahsIntent.Retry) },
                onBack = { onIntent(FindingAyahsIntent.Back) },
            )
        }
    }
}
