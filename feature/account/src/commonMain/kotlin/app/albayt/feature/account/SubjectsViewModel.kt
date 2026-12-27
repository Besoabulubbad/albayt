package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.QuestionSubject
import app.albayt.core.live.SubjectDraft
import app.albayt.core.live.SubjectId
import app.albayt.core.live.SubjectRules
import app.albayt.core.live.SubjectsRefusal
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.House
import app.albayt.core.realtime.HouseState
import app.albayt.core.realtime.Session

/**
 * «مواضيع الأسئلة» (design v10 O7; ADR 0041), over the seam's [House]: the subjects a listener picks from when
 * asking about an ayah, two at least and six at most, each with a name and one line.
 *
 * - **Each act is one ask:** adding, renaming, moving and removing are each a list that differs from the one before
 *   in one thing. What the page shows is the list the service last gave.
 * - **Nothing is written over another owner's change.** A sheet holds the list as it was when it opened, and asks
 *   with it. If the subjects changed since, nothing is written: what was typed stays in its sheet, which says so and
 *   then holds the list as it is now, so that a second press keeps it; a place chosen in a list that is no more is
 *   let go, and so is a sheet about a subject that is gone.
 * - **The rules are the service's** and the sheet asks them too, so that «احفظ» is there only for what would be kept.
 */
class SubjectsViewModel(session: Session, house: House) :
    OwnerSetsViewModel<SubjectsUiState, SubjectsIntent, SubjectsEffect>(
        SubjectsUiState(
            closed = closedFor(session.state.value, house.state.value.subjects != null),
            subjects = house.state.value.subjects.orEmpty(),
        ),
        session,
        house,
    ) {

    /** The place asked for on the sheet of places, for «أعد المحاولة». */
    private var place: Int? = null

    init {
        follow()
    }

    override fun reads(state: HouseState) = state.subjects != null

    override fun knows(state: HouseState) = !state.subjects.isNullOrEmpty()

    override fun fetching(now: Fetching) = setState { copy(fetching = now) }

    override fun show(state: HouseState, closed: HouseRefusal?) = setState {
        if (closed != null) {
            SubjectsUiState(
                closed = closed,
            )
        } else {
            copy(closed = null, subjects = state.subjects.orEmpty())
        }
    }

    override fun handle(intent: SubjectsIntent) {
        when (intent) {
            SubjectsIntent.Back -> sendEffect(SubjectsEffect.Back)
            SubjectsIntent.Shown -> cameToTheFront()
            SubjectsIntent.Retry -> ask()
            SubjectsIntent.Add -> if (currentState.mayAdd) open { SubjectSheet.Write(it, id = null) }
            is SubjectsIntent.Edit -> about(
                intent.id,
            ) { SubjectSheet.Write(currentState.subjects, it.id, it.name, it.about) }
            is SubjectsIntent.Move -> about(intent.id) { SubjectSheet.Move(currentState.subjects, it) }
            is SubjectsIntent.InTheSheet -> inTheSheet(intent)
        }
    }

    private fun inTheSheet(intent: SubjectsIntent.InTheSheet) {
        when (intent) {
            is SubjectsIntent.Name -> typed { copy(name = oneLine(intent.text, SubjectRules.LONGEST_NAME)) }
            is SubjectsIntent.About -> typed { copy(about = oneLine(intent.text, SubjectRules.LONGEST_ABOUT)) }
            SubjectsIntent.AskRemove -> askRemove()
            is SubjectsIntent.To -> to(intent.place)
            SubjectsIntent.Confirm -> confirm()
            SubjectsIntent.Close -> if (currentState.sheet?.saving != true) setState { copy(sheet = null) }
        }
    }

    // The sheets.

    private fun open(sheet: (List<QuestionSubject>) -> SubjectSheet) {
        if (currentState.sheet != null || currentState.closed != null) return
        changeAnswered()
        place = null
        setState { copy(sheet = sheet(subjects), note = null) }
    }

    private fun about(id: SubjectId, sheet: (QuestionSubject) -> SubjectSheet) {
        val subject = currentState.subjects.firstOrNull { it.id == id } ?: return
        open { sheet(subject) }
    }

    /** What is typed changes the sheet, and takes away what was said of the words before. */
    private fun typed(change: SubjectSheet.Write.() -> SubjectSheet.Write) = setState {
        val sheet = sheet as? SubjectSheet.Write ?: return@setState this
        if (sheet.saving) this else copy(sheet = sheet.change().copy(failed = null, refused = null))
    }

    private fun askRemove() = setState {
        val sheet = (sheet as? SubjectSheet.Write)?.takeIf { it.mayRemove && !it.saving } ?: return@setState this
        val subject = sheet.read.firstOrNull { it.id == sheet.id } ?: return@setState this
        copy(sheet = SubjectSheet.Remove(sheet.read, subject))
    }

    // The asks.

    private fun to(place: Int) {
        val sheet = currentState.sheet as? SubjectSheet.Move ?: return
        if (sheet.saving || place !in sheet.read.indices) return
        // Where it stands already: the sheet has nothing left to do.
        if (place == sheet.place) return setState { copy(sheet = null) }
        this.place = place
        val rest = sheet.read.filter { it.id != sheet.subject.id }
        set(sheet, (rest.take(place) + sheet.subject + rest.drop(place)).map { it.draft() })
    }

    private fun confirm() {
        when (val sheet = currentState.sheet?.takeUnless { it.saving }) {
            is SubjectSheet.Write -> if (sheet.maySave) {
                val drafts = sheet.read.map { if (it.id == sheet.id) sheet.draft else it.draft() }
                set(sheet, if (sheet.id == null) drafts + sheet.draft else drafts)
            }
            is SubjectSheet.Remove -> set(sheet, sheet.read.filter { it.id != sheet.subject.id }.map { it.draft() })
            is SubjectSheet.Move -> place?.let(::to)
            null -> Unit
        }
    }

    private fun set(sheet: SubjectSheet, to: List<SubjectDraft>) {
        setState { copy(sheet = sheet.asking(), note = null) }
        write {
            when (val answer = house.setSubjects(sheet.read, to)) {
                is Answer.Done -> {
                    changeAnswered()
                    setState { copy(sheet = null) }
                }
                is Answer.Refused -> notSet(answer.why)
                is Answer.Failed -> changeLost(answer.cause)
            }
        }
    }

    private fun notSet(why: SubjectsRefusal) {
        changeAnswered()
        when (why) {
            SubjectsRefusal.NeedsAccount -> refuse(HouseRefusal.NeedsAccount)
            SubjectsRefusal.NotForYourRole -> refuse(HouseRefusal.NotForYourRole)
            SubjectsRefusal.ChangedElsewhere -> changedElsewhere()
            else -> setState { copy(sheet = sheet?.refused(why)) }
        }
    }

    /** The seam has the subjects as they are now: words that were typed go on over them, anything else is let go. */
    private fun changedElsewhere() = setState {
        val now = house.state.value.subjects.orEmpty()
        val sheet = sheet as? SubjectSheet.Write
        val there = sheet?.id == null || now.any { it.id == sheet.id }
        when {
            sheet == null -> copy(subjects = now, sheet = null, note = SubjectsNote.ChangedElsewhere)
            !there -> copy(subjects = now, sheet = null, note = SubjectsNote.RemovedElsewhere)
            else -> copy(
                subjects = now,
                sheet = sheet.copy(read = now, saving = false, refused = SubjectsRefusal.ChangedElsewhere),
            )
        }
    }

    override val changing: Boolean get() = currentState.sheet?.saving == true

    override fun changeLost(cause: Cause) {
        val problem = changeFailed(cause)
        setState {
            val now = when (val sheet = sheet) {
                is SubjectSheet.Write -> sheet.copy(saving = false, failed = problem)
                is SubjectSheet.Move -> sheet.copy(saving = false, failed = problem)
                is SubjectSheet.Remove -> sheet.copy(saving = false, failed = problem)
                null -> null
            }
            copy(sheet = now)
        }
    }
}

private fun QuestionSubject.draft() = SubjectDraft(id, name, about)

private fun SubjectSheet.asking(): SubjectSheet = when (this) {
    is SubjectSheet.Write -> copy(saving = true, failed = null, refused = null)
    is SubjectSheet.Move -> copy(saving = true, failed = null, refused = null)
    is SubjectSheet.Remove -> copy(saving = true, failed = null, refused = null)
}

private fun SubjectSheet.refused(why: SubjectsRefusal): SubjectSheet = when (this) {
    is SubjectSheet.Write -> copy(saving = false, refused = why)
    is SubjectSheet.Move -> copy(saving = false, refused = why)
    is SubjectSheet.Remove -> copy(saving = false, refused = why)
}

/** What a field of one line takes of [text]: no line break, and no more than [longest] letters. */
internal fun oneLine(text: String, longest: Int): String = text.replace('\n', ' ').take(longest)
