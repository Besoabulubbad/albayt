package app.albayt.feature.shelf

import app.albayt.core.common.Cause
import app.albayt.core.common.Problems
import app.albayt.core.domain.CollectionNames
import app.albayt.core.domain.OpenCollection
import app.albayt.core.domain.Shelf
import app.albayt.core.domain.StudyParts
import app.albayt.core.domain.StudyQuestion
import app.albayt.core.model.AyahKey
import app.albayt.core.model.StudySection
import app.albayt.core.model.StudyWord
import app.albayt.core.model.VerseCollection
import app.albayt.core.ui.SectionNaming
import app.albayt.core.ui.SectionPressed
import app.albayt.core.ui.StudyName
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** What is asked over a study's page while it is arranged (design v10 Q9 to Q9b), one thing at a time. */
sealed interface StudyAsked {
    /** The ⋮ of a word's row, and the question before the word is taken out. */
    data class WordMenu(val word: StudyWord) : StudyAsked
    data class TakeOut(val word: StudyWord) : StudyAsked

    /** The ⋮ of a section's heading, and the question before the section is deleted. */
    data class SectionMenu(val section: StudySection) : StudyAsked
    data class DeleteSection(val section: StudySection) : StudyAsked

    /** The name of a new section, in which [key] is to stand if it was asked for an ayah; or of [section], renamed. */
    data class NameSection(val section: StudySection?, val key: AyahKey?, val name: StudyName) : StudyAsked

    /** «انقل إلى قسم»: the study's sections as chips, for the ayah [key]. */
    data class File(val key: AyahKey) : StudyAsked

    /** «سؤال الدراسة», being written; [failed] is why it could not be kept. */
    data class Question(val text: String, val failed: Cause? = null) : StudyAsked

    /** «اربط بدراسة»: the person's other studies, each with whether it is tied to this one. */
    data class Tie(val others: List<Pair<VerseCollection, Boolean>>?) : StudyAsked
}

/** What a person does to arrange a study. */
sealed interface StudyArranging {
    /** What was asked is left without an answer. */
    data object Leave : StudyArranging

    data class OpenWordMenu(val word: StudyWord) : StudyArranging
    data class MoveWord(val word: StudyWord, val down: Boolean) : StudyArranging
    data class AskTakeOut(val word: StudyWord) : StudyArranging
    data object TakeOut : StudyArranging

    data class OpenSectionMenu(val section: StudySection) : StudyArranging
    data object NewSection : StudyArranging
    data class Rename(val section: StudySection) : StudyArranging
    data class Naming(val did: SectionNaming) : StudyArranging
    data class AskDelete(val section: StudySection) : StudyArranging
    data object Delete : StudyArranging

    data class AskFile(val key: AyahKey) : StudyArranging
    data class File(val pressed: SectionPressed) : StudyArranging

    data object AskQuestion : StudyArranging
    data class QuestionTyped(val text: String) : StudyArranging
    data object QuestionDone : StudyArranging

    data object AskTie : StudyArranging
    data class Tie(val otherId: String, val tied: Boolean) : StudyArranging
}

/** How the page's ViewModel starts what it reads, and what the person asked to be kept (`ScreenViewModel`). */
internal class Work(
    val read: (suspend () -> Unit) -> Job,
    val write: ((Cause) -> Unit, suspend () -> Unit) -> Job,
)

/**
 * Arranging the study [id] on its page: the order of its words, its sections and what stands in them, its question and
 * its ties. What could not be kept: a name or a question stays in its sheet with why; the rest is said by the app's
 * shell, over the page.
 */
internal class StudyArranger(
    private val id: String,
    private val shelf: Shelf,
    private val parts: StudyParts,
    private val work: Work,
) {
    private val open = MutableStateFlow<StudyAsked?>(null)
    private var following: Job? = null

    /** What is asked over the page; null while nothing is. */
    val asked: StateFlow<StudyAsked?> = open.asStateFlow()

    @Suppress("CyclomaticComplexMethod") // one line for each thing the page can be asked: the list is the point
    fun arrange(what: StudyArranging, study: OpenCollection) {
        when (what) {
            StudyArranging.Leave -> ask(null)
            is StudyArranging.OpenWordMenu -> ask(StudyAsked.WordMenu(what.word))
            is StudyArranging.MoveWord -> keep { shelf.moveWord(id, what.word, what.down) }
            is StudyArranging.AskTakeOut -> ask(StudyAsked.TakeOut(what.word))
            StudyArranging.TakeOut -> answered<StudyAsked.TakeOut> { shelf.removeWord(id, it.word) }
            is StudyArranging.OpenSectionMenu -> ask(StudyAsked.SectionMenu(what.section))
            StudyArranging.NewSection -> ask(StudyAsked.NameSection(null, null, named("")))
            is StudyArranging.Rename ->
                ask(StudyAsked.NameSection(what.section, null, named(what.section.name, usable = true)))
            is StudyArranging.Naming -> naming(what.did, study)
            is StudyArranging.AskDelete -> ask(StudyAsked.DeleteSection(what.section))
            StudyArranging.Delete -> answered<StudyAsked.DeleteSection> { parts.deleteSection(it.section.id) }
            is StudyArranging.AskFile -> ask(
                // With no section yet, the way into one is to name it.
                if (study.sections.isEmpty()) {
                    StudyAsked.NameSection(null, what.key, named(""))
                } else {
                    StudyAsked.File(what.key)
                },
            )
            is StudyArranging.File -> file(what.pressed)
            StudyArranging.AskQuestion -> ask(StudyAsked.Question(study.question.orEmpty()))
            is StudyArranging.QuestionTyped ->
                change<StudyAsked.Question> { StudyAsked.Question(StudyQuestion.LIMIT.typed(what.text)) }
            StudyArranging.QuestionDone -> keepQuestion()
            StudyArranging.AskTie -> tie()
            is StudyArranging.Tie -> work.write(Problems::unanswered) { parts.tie(id, what.otherId, what.tied) }
        }
    }

    private fun ask(what: StudyAsked?) {
        following?.cancel()
        open.value = what
    }

    private fun named(text: String, usable: Boolean = false) =
        StudyName(text, CollectionNames.MAX_LENGTH, usable = usable)

    /** What is asked, changed, while it is still [A]. */
    private inline fun <reified A : StudyAsked> change(crossinline to: (A) -> StudyAsked) =
        open.update { if (it is A) to(it) else it }

    /** The page is left as it was while this is kept; a failure is said over it. */
    private fun keep(what: suspend () -> Unit) {
        ask(null)
        work.write(Problems::unanswered, what)
    }

    /** The question was answered with yes. */
    private inline fun <reified A : StudyAsked> answered(crossinline what: suspend (A) -> Unit) {
        val asked = open.value as? A ?: return
        keep { what(asked) }
    }

    private fun naming(did: SectionNaming, study: OpenCollection) {
        val asked = open.value as? StudyAsked.NameSection ?: return
        when (did) {
            SectionNaming.Closed -> ask(after(asked, study))
            is SectionNaming.Typed -> change<StudyAsked.NameSection> {
                val name = CollectionNames.typed(did.text)
                val others = study.sections.filterNot { one -> one.id == it.section?.id }
                val taken = others.any { one -> CollectionNames.same(one.name, name) }
                it.copy(
                    name = it.name.copy(
                        name,
                        usable = !taken && CollectionNames.kept(name) != null,
                        taken = taken,
                        failed = null,
                    ),
                )
            }
            SectionNaming.Done -> if (asked.name.usable) keepName(asked)
        }
    }

    /** A section asked for from an ayah's own sheet comes back to that sheet. */
    private fun after(asked: StudyAsked.NameSection, study: OpenCollection): StudyAsked? =
        asked.key?.takeIf { study.sections.isNotEmpty() }?.let(StudyAsked::File)

    private fun keepName(asked: StudyAsked.NameSection) {
        work.write({ cause -> change<StudyAsked.NameSection> { it.copy(name = it.name.copy(failed = cause)) } }) {
            val could = if (asked.section == null) {
                parts.newSection(id, asked.name.text, asked.key)
            } else {
                parts.renameSection(asked.section, asked.name.text)
            }
            if (could) {
                open.update { now -> now.takeIf { it !is StudyAsked.NameSection } }
            } else {
                change<StudyAsked.NameSection> { it.copy(name = it.name.copy(usable = false, taken = true)) }
            }
        }
    }

    private fun file(pressed: SectionPressed) {
        val key = (open.value as? StudyAsked.File)?.key ?: return
        when (pressed) {
            SectionPressed.New -> ask(StudyAsked.NameSection(null, key, named("")))
            SectionPressed.None -> work.write(Problems::unanswered) { parts.unfile(id, key) }
            is SectionPressed.In -> work.write(
                Problems::unanswered,
            ) { parts.file(pressed.sectionId, key, pressed.filed) }
        }
    }

    private fun keepQuestion() {
        val asked = open.value as? StudyAsked.Question ?: return
        work.write({ cause -> change<StudyAsked.Question> { it.copy(failed = cause) } }) {
            parts.ask(id, asked.text)
            open.update { now -> now.takeIf { it !is StudyAsked.Question } }
        }
    }

    private fun tie() {
        ask(StudyAsked.Tie(others = null))
        following = work.read {
            parts.others(id).collect { others -> change<StudyAsked.Tie> { StudyAsked.Tie(others) } }
        }
    }
}
