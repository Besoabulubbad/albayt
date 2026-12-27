package app.albayt.feature.account

import app.albayt.core.common.Problem
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.QuestionSubject
import app.albayt.core.live.SubjectDraft
import app.albayt.core.live.SubjectId
import app.albayt.core.live.SubjectRules
import app.albayt.core.live.SubjectsRefusal
import app.albayt.core.live.subjectRefusal
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * A sheet of «مواضيع الأسئلة» (O7's caption: "add, rename, reorder and remove them"). [read] is the list as it was
 * when the sheet opened: nothing is written over a change made since. [saving] while it is asked for; [failed] is
 * why it could not be, and [refused] the rules' reason.
 */
sealed interface SubjectSheet {
    val read: List<QuestionSubject>
    val saving: Boolean
    val failed: Problem?
    val refused: SubjectsRefusal?

    /** A subject's name and its one line: a new one ([id] null), or one that is there. */
    data class Write(
        override val read: List<QuestionSubject>,
        val id: SubjectId?,
        val name: String = "",
        val about: String = "",
        override val saving: Boolean = false,
        override val failed: Problem? = null,
        override val refused: SubjectsRefusal? = null,
    ) : SubjectSheet {
        val draft: SubjectDraft get() = SubjectDraft(id, name, about)

        /** It says something else than what is kept, and the rules would take it. */
        val maySave: Boolean
            get() = !saving && subjectRefusal(draft) == null &&
                read.firstOrNull { it.id == id }.let { it == null || it.name != name || it.about != about }

        /** There are more subjects than the fewest there may be, so this one may go. */
        val mayRemove: Boolean get() = id != null && read.size > SubjectRules.FEWEST
    }

    /** Where [subject] stands in the list. */
    data class Move(
        override val read: List<QuestionSubject>,
        val subject: QuestionSubject,
        override val saving: Boolean = false,
        override val failed: Problem? = null,
        override val refused: SubjectsRefusal? = null,
    ) : SubjectSheet {
        val place: Int get() = read.indexOfFirst { it.id == subject.id }
    }

    /** The one question before [subject] is removed. */
    data class Remove(
        override val read: List<QuestionSubject>,
        val subject: QuestionSubject,
        override val saving: Boolean = false,
        override val failed: Problem? = null,
        override val refused: SubjectsRefusal? = null,
    ) : SubjectSheet
}

/** What the page says under the list when a change of someone else's reached it. */
enum class SubjectsNote {
    /** The subjects were changed from another account: the list is as it is now. */
    ChangedElsewhere,

    /** The subject the sheet was about was removed from another account. */
    RemovedElsewhere,
}

/**
 * «مواضيع الأسئلة» (design v10 O7).
 *
 * - [closed]: the page is not this person's to see, in the rules' own reason. Nothing else of it is drawn.
 * - [subjects] as the phone last knew them; empty while the service has not said, since there are two at least.
 * - [sheet] is the sheet over the page.
 */
data class SubjectsUiState(
    val closed: HouseRefusal? = null,
    val fetching: Fetching = Fetching.Under,
    val subjects: List<QuestionSubject> = emptyList(),
    val sheet: SubjectSheet? = null,
    val note: SubjectsNote? = null,
) : UiState {
    /** Fewer than the most there may be: the plus is there. */
    val mayAdd: Boolean get() = subjects.isNotEmpty() && subjects.size < SubjectRules.MOST
}

sealed interface SubjectsIntent : UiIntent {
    data object Back : SubjectsIntent

    /** The page came to the front. */
    data object Shown : SubjectsIntent
    data object Retry : SubjectsIntent

    /** The plus in the bar. */
    data object Add : SubjectsIntent

    /** The pen at a row's end. */
    data class Edit(val id: SubjectId) : SubjectsIntent

    /** The mark at a row's start. */
    data class Move(val id: SubjectId) : SubjectsIntent

    /** What is done in the sheet that is open. */
    sealed interface InTheSheet : SubjectsIntent

    /** What is typed on the writing sheet. */
    data class Name(val text: String) : InTheSheet
    data class About(val text: String) : InTheSheet

    /** «احذف الموضوع» on the writing sheet: the question. */
    data object AskRemove : InTheSheet

    /** A place on the sheet of places, from 0: asked for at once. */
    data class To(val place: Int) : InTheSheet

    /** What the sheet is for: «احفظ», or «احذف» of the question. After a failure, again. */
    data object Confirm : InTheSheet

    /** The sheet is left: nothing is changed. */
    data object Close : InTheSheet
}

sealed interface SubjectsEffect : UiEffect {
    data object Back : SubjectsEffect
}
