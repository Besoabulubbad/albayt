package app.albayt.feature.study

import app.albayt.core.analytics.Analytics
import app.albayt.core.common.AppError
import app.albayt.core.common.Cause
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.StudyDoor
import app.albayt.core.domain.StudySearching
import app.albayt.core.domain.Studying
import app.albayt.core.domain.VerseListLook
import app.albayt.core.model.StudySearch
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.flow.first

/**
 * What an advanced search found (design v10 Q7c; docs/specs/screens/study.md): a [FoundPart] that is the whole page.
 * [code] is the search (`StudySearch.code`).
 *
 * Nothing is counted but a page that cannot be read, and never what was searched for.
 */
class FoundViewModel(
    code: String,
    searching: StudySearching,
    studying: Studying,
    actions: AyahActions,
    look: VerseListLook,
    analytics: Analytics,
    door: StudyDoor? = null,
) : ScreenViewModel<FoundUiState, FoundIntent, FoundEffect>(FoundUiState(search = StudySearch.of(code))) {

    private val part = FoundPart(
        FoundSources(searching, studying, actions, look, analytics),
        PageWork(
            { launch(work = it) },
            { failed, kept -> write(failed, kept) },
            { launch(twiceIsSafe = true, work = it) },
        ),
        FoundPlace({ currentState }, { setState(it) }, { sendEffect(it) }),
    )

    init {
        // As it is when the page opens: a person inside it when the study closes finishes it.
        door?.let { study ->
            launch {
                val closed = study.locked.first()
                setState { copy(locked = closed) }
            }
        }
        val search = currentState.search
        if (search != null) part.begin(search) else part.fail(AppError.NotFound("search"))
    }

    override fun handle(intent: FoundIntent) = part.handle(intent)

    override fun failed(cause: Cause) = part.failed(cause)
}
