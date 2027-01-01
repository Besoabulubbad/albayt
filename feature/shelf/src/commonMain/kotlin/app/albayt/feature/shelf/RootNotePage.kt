package app.albayt.feature.shelf

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.ProblemPart
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.common.causeOf
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarAction
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.NoteKept
import app.albayt.core.domain.NoteWords
import app.albayt.core.domain.RootNotes
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.navigation.Navigator
import app.albayt.core.platform.MotionSettings
import app.albayt.core.ui.CollectEffects
import app.albayt.core.ui.ScreenViewModel
import app.albayt.core.ui.UiState
import app.albayt.feature.shelf.resources.Res
import app.albayt.feature.shelf.resources.shelf_back
import app.albayt.feature.shelf.resources.shelf_note_error
import app.albayt.feature.shelf.resources.shelf_note_menu
import app.albayt.feature.shelf.resources.shelf_root_note
import app.albayt.feature.shelf.resources.shelf_root_note_kept
import app.albayt.feature.shelf.resources.shelf_root_note_write
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The page a note on a root is written on (design v10 C4: «اكتب ما وجدته عن هذا الجذر في كلام العرب»): one note for a
 * root, kept as it is typed, by the rules of a note on an ayah ([NoteUiState], whose words these fields share).
 */
data class RootNoteUiState(
    val open: Boolean = false,
    val text: String = "",
    val kept: Boolean = false,
    val failed: NoteFailure? = null,
    val failedBy: Cause? = null,
    val menu: Boolean = false,
    val deleting: Boolean = false,
    val problem: Problem? = null,
) : UiState

class RootNoteViewModel(
    private val root: String,
    private val notes: RootNotes,
    private val analytics: Analytics,
) : ScreenViewModel<RootNoteUiState, NoteIntent, NoteEffect>(RootNoteUiState()) {

    private val words = AsTyped({ launch(work = it) }, ::keep)
    private var failures = 0

    init {
        read()
    }

    @Suppress("CyclomaticComplexMethod") // one line for each thing the page can be asked: the list is the point
    override fun handle(intent: NoteIntent) = when (intent) {
        NoteIntent.Back -> sendEffect(NoteEffect.Back)
        NoteIntent.Retry -> read()
        is NoteIntent.Typed -> typed(intent.text)
        NoteIntent.Left -> words.atOnce()
        NoteIntent.TryAgain -> if (currentState.failed == NoteFailure.Delete) delete() else words.atOnce()
        is NoteIntent.Menu -> setState { copy(menu = intent.open) }
        NoteIntent.AskDelete -> setState { copy(menu = false, deleting = true) }
        is NoteIntent.AnswerDelete -> {
            setState { copy(deleting = false) }
            if (intent.delete) delete() else Unit
        }
    }

    override fun onCleared() {
        if (words.typed) notes.keepAfterLeaving(root, currentState.text)
        super.onCleared()
    }

    private fun read() {
        setState { copy(problem = null) }
        launch(twiceIsSafe = true) {
            when (val read = notes.open(root)) {
                is AppResult.Success -> setState {
                    copy(open = true, text = read.value.orEmpty(), kept = read.value != null)
                }
                is AppResult.Failure -> {
                    unread(Problem.of(read.error, failures > 0))
                    analytics.problem(read.error, ProblemPart.Shelf)
                }
            }
        }
    }

    private fun unread(problem: Problem) {
        setState { copy(problem = problem) }
        failures++
    }

    override fun failed(cause: Cause) {
        if (currentState.open || currentState.problem != null) return
        unread(Problem.of(cause, failures > 0))
        analytics.problem(cause, ProblemPart.Shelf)
    }

    private fun typed(text: String) {
        val now = NoteWords.typed(text)
        if (!currentState.open || now == currentState.text) return
        setState { copy(text = now) }
        words.typed()
    }

    private suspend fun keep() {
        when (val result = notes.keep(root, currentState.text)) {
            is AppResult.Success -> setState {
                val there = result.value != NoteKept.Removed && result.value != NoteKept.Nothing
                copy(kept = there, failed = null)
            }
            is AppResult.Failure -> setState { copy(failed = NoteFailure.Keep, failedBy = causeOf(result.error)) }
        }
    }

    private fun delete() {
        words.drop()
        launch {
            when (val result = notes.delete(root)) {
                is AppResult.Success -> {
                    // The field is emptied with the note, so closing the page keeps nothing in its place.
                    words.forget()
                    setState { copy(text = "", kept = false, failed = null) }
                    sendEffect(NoteEffect.Back)
                }
                is AppResult.Failure ->
                    setState { copy(failed = NoteFailure.Delete, failedBy = causeOf(result.error)) }
            }
        }
    }
}

/** The page with its ViewModel and navigation; [RootNoteScreen] is the stateless part. */
@Composable
fun RootNoteRoute(root: String, navigator: Navigator) {
    val viewModel: RootNoteViewModel = koinViewModel { parametersOf(root) }
    val motion = koinInject<MotionSettings>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            NoteEffect.Back -> navigator.back()
        }
    }
    LifecycleResumeEffect(viewModel) {
        onPauseOrDispose { viewModel.onIntent(NoteIntent.Left) }
    }
    RootNoteScreen(root, state, viewModel::onIntent, reducedMotion = motion.reduceMotion)
}

@Composable
fun RootNoteScreen(
    root: String,
    state: RootNoteUiState,
    onIntent: (NoteIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val menu = TopBarAction(
        icon = AppIcon.Menu,
        label = stringResource(Res.string.shelf_note_menu),
        onClick = { onIntent(NoteIntent.Menu(open = true)) },
    )
    Box(modifier.fillMaxSize()) {
        Column {
            TopBar(
                title = stringResource(Res.string.shelf_root_note, root.toList().joinToString(" ")),
                back = TopBarBack(stringResource(Res.string.shelf_back)) { onIntent(NoteIntent.Back) },
                actions = listOfNotNull(menu.takeIf { state.kept }),
            )
            if (state.problem != null) {
                Unread(
                    stringResource(Res.string.shelf_note_error),
                    state.problem,
                    onRetry = { onIntent(NoteIntent.Retry) },
                    onBack = { onIntent(NoteIntent.Back) },
                )
            } else if (state.open) {
                RootNoteField(state, format, onIntent)
            }
        }
        NoteSheets(state.menu, state.deleting, onIntent, reducedMotion)
    }
}

@Composable
private fun RootNoteField(state: RootNoteUiState, format: AppFormatter, onIntent: (NoteIntent) -> Unit) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var asked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!asked && !state.kept) {
            focus.requestFocus()
            keyboard?.show()
        }
        asked = true
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = Space.s16)) {
        WordsField(
            text = state.text,
            limit = NoteWords.LIMIT,
            placeholder = stringResource(Res.string.shelf_root_note_write),
            format = format,
            onTyped = { onIntent(NoteIntent.Typed(it)) },
            modifier = Modifier.padding(horizontal = Space.screenGutter).padding(top = Space.s12),
            focusRequester = focus,
        )
        state.failed?.let { failed ->
            NotDone(failed.ofANote(), state.failedBy) { onIntent(NoteIntent.TryAgain) }
        }
        BasicText(
            stringResource(Res.string.shelf_root_note_kept),
            style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
            modifier = Modifier.padding(horizontal = Space.s20, vertical = Space.s8),
        )
    }
}
