package app.albayt.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.common.Problems
import app.albayt.core.common.underNet
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Marker for a screen's immutable state (`XxxUiState`). */
interface UiState

/** Marker for what the user did (`XxxIntent`). */
interface UiIntent

/** Marker for one-off outputs: navigation, snackbars, haptics (`XxxEffect`). Never state. */
interface UiEffect

/**
 * The MVI base every screen ViewModel extends (ADR 0011; Konsist checks it). One [state] stream, one [onIntent]
 * entry point,
 * one-off [effects] delivered exactly once.
 *
 * ```
 * class DoorViewModel(getDoor: GetDoor) :
 *     ScreenViewModel<DoorUiState, DoorIntent, DoorEffect>(DoorUiState()) {
 *     override fun handle(intent: DoorIntent) = when (intent) { … }
 * }
 * ```
 */
abstract class ScreenViewModel<S : UiState, I : UiIntent, E : UiEffect>(initial: S) : ViewModel() {

    private val mutableState = MutableStateFlow(initial)
    private val effectChannel = Channel<E>(Channel.BUFFERED)

    /** The screen's state. Collected by `XxxRoute`, passed to the stateless `XxxScreen`. */
    val state: StateFlow<S> = mutableState.asStateFlow()

    /** One-off effects; each is received by one collector once. */
    val effects: Flow<E> = effectChannel.receiveAsFlow()

    /** The only way the UI talks to the ViewModel. */
    fun onIntent(intent: I) = handle(intent)

    /** Reduces an intent to state changes and effects. */
    protected abstract fun handle(intent: I)

    /** Atomically replaces the state with [reduce] applied to the current one. */
    protected fun setState(reduce: S.() -> S) = mutableState.update(reduce)

    /** The current state, for reducers that branch on it. */
    protected val currentState: S get() = mutableState.value

    /** Queues a one-off effect. */
    protected fun sendEffect(effect: E) {
        viewModelScope.launch { effectChannel.send(effect) }
    }

    /**
     * Starts [work] for this screen, under the net (docs/specs/errors.md, version 1). It is the only way a screen's
     * ViewModel starts work: `viewModelScope` is not used outside this class (Konsist checks it).
     *
     * An exception that nothing in [work] caught does not end the app: it is handed to the one place that writes
     * such failures down (`Problems` in `core:common`), and the screen is told through [failed]. A cancelled job
     * stays cancelled, and says nothing.
     *
     * Where doing the same work twice can do no harm (a read, never a write that would be made twice), the caller
     * says so with [twiceIsSafe]: the work is then tried once more by itself, in this same job, before anything is
     * said. The default is not to.
     *
     * Inside [work], `launch` is this function again: a second piece of work for the screen, with its own net, which
     * does not end with the first.
     */
    protected fun launch(twiceIsSafe: Boolean = false, work: suspend () -> Unit): Job = viewModelScope.launch {
        underNet(twiceIsSafe, work)?.let(::failed)
    }

    /**
     * Starts [work] that changes what the person keeps, under the same net: a mark, a collection, a note, a
     * setting, the place read, a reminder, something asked to be downloaded or deleted (docs/specs/errors.md, "A
     * write outlives its page"). It is the only way a screen's ViewModel starts such work (Konsist checks it).
     *
     * - **It outlives the page.** It begins at the press and is done to its end, also when the page closes before
     *   it has begun on its own thread: closing a page ends what the page reads, never what the person asked to be
     *   kept. With [launch] a press on Back straight after the choice took the write with the page, and the choice
     *   was lost with nothing said.
     * - **It is done once.** It is never tried a second time by itself: a write made twice is a second write.
     * - **Its failure is told to whoever is there to hear it:** to this screen ([onFailed], which is [failed] unless
     *   the press has an answer of its own, as a sheet that stays) while its page stands; and when the page is gone,
     *   by the app's shell over the page in front ([Problems.unanswered]).
     *
     * Never for a read or a search: those end with their page, as [launch] ends them. What [work] does to this
     * screen's state after its page has gone is seen by nobody, and harms nothing.
     */
    protected fun write(onFailed: (Cause) -> Unit = { failed(it) }, work: suspend () -> Unit): Job {
        val page = viewModelScope
        // Begun where the press is handled, before anything can close the page: not queued behind it.
        return page.launch(start = CoroutineStart.UNDISPATCHED) {
            withContext(NonCancellable) {
                val cause = underNet(work = work) ?: return@withContext
                // The page answers while it stands; when it is gone, the shell says it over the page in front.
                if (page.isActive) onFailed(cause) else Problems.unanswered(cause)
            }
        }
    }

    /**
     * Work started with [launch] failed, and nothing caught it. [cause] is [Cause.Unexpected], unless the code that
     * threw said more (`AppFailure`).
     *
     * A screen answers by putting what it shows in its own state, as a [Problem] with its words (`Problem.lines`):
     * what went wrong, and «أعد المحاولة» where trying again means something. Each screen gains its answer with its
     * own version of the specification's part 4.
     *
     * A screen that does not answer is answered for: the failure is handed to the app's shell
     * ([Problems.unanswered]), which says the cause's line over whatever page is in front. So a failure the net
     * takes is never silent, and a screen that says its own shows no second line.
     */
    protected open fun failed(cause: Cause) = Problems.unanswered(cause)
}

/**
 * Collects a ViewModel's [effects] for as long as the caller is composed. Used by every `XxxRoute`:
 * `CollectEffects(vm.effects) { effect -> when (effect) { … } }`.
 */
@Composable
fun <E : UiEffect> CollectEffects(effects: Flow<E>, onEffect: suspend (E) -> Unit) {
    val handler = rememberUpdatedState(onEffect)
    LaunchedEffect(effects) {
        effects.collect { handler.value(it) }
    }
}
