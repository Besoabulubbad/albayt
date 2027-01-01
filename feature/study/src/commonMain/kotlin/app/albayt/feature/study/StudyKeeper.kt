package app.albayt.feature.study

import app.albayt.core.common.Cause
import app.albayt.core.common.Problems
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.CollectionNames
import app.albayt.core.domain.StudyParts
import app.albayt.core.domain.Studying
import app.albayt.core.model.AyahKey
import app.albayt.core.model.StudySection
import app.albayt.core.model.StudyWord
import app.albayt.core.ui.SectionPressed
import app.albayt.core.ui.StudyName
import app.albayt.core.ui.StudyPick
import app.albayt.core.ui.StudyPicked
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update

/** What «إلى دراسة» puts in a study: an ayah, a word or a search, or every ayah a search found. */
internal sealed interface ToKeep {
    data class Verse(val key: AyahKey) : ToKeep
    data class Word(val word: StudyWord) : ToKeep
    data class Verses(val keys: List<AyahKey>) : ToKeep
}

/**
 * How a page's ViewModel starts work: what it reads, and what the person asked to be kept (`ScreenViewModel`).
 * [readAgain] is for a read that is tried once more by itself when it fails.
 */
internal class PageWork(
    val read: (suspend () -> Unit) -> Job,
    val write: ((Cause) -> Unit, suspend () -> Unit) -> Job,
    val readAgain: (suspend () -> Unit) -> Job = read,
)

/**
 * «إلى دراسة» of the three pages (design v10 Q3d): the sheet's state while it is open, and what is done in it. What
 * could not be kept: a new name stays in its sheet with why; the rest is said by the app's shell, over the page.
 */
internal class StudyKeeper(
    private val studying: Studying,
    private val actions: AyahActions,
    private val work: PageWork,
    private val parts: StudyParts? = null,
) {
    private val open = MutableStateFlow<StudyPick?>(null)
    private var keeping: ToKeep? = null
    private var following: Job? = null

    /** The ayahs of [ToKeep.Verses] that each study did not have before they were put in it from this sheet. */
    private val added = mutableMapOf<String, List<AyahKey>>()

    /** The sheet; null while it is closed. */
    val pick: StateFlow<StudyPick?> = open.asStateFlow()

    fun open(what: ToKeep) {
        keeping = what
        added.clear()
        open.value = StudyPick(
            null,
            emptySet(),
            StudyName("", CollectionNames.MAX_LENGTH),
            naming = false,
            ayah = (what as? ToKeep.Verse)?.key,
        )
        following?.cancel()
        following = work.read {
            combine(studying.studies(), holding(what), sections(what), ::Triple)
                .collect { (studies, holding, sections) ->
                    open.update { it?.copy(studies = studies, holding = holding, sections = sections) }
                }
        }
    }

    /** One ayah is filed under the sections of a study from the same sheet; nothing else is. */
    private fun sections(what: ToKeep): Flow<Map<String, List<StudySection>>> =
        parts?.takeIf { what is ToKeep.Verse }?.sections() ?: flowOf(emptyMap())

    private fun holding(what: ToKeep): Flow<Set<String>> = when (what) {
        is ToKeep.Verse -> actions.holding(listOf(what.key))
        is ToKeep.Word -> studying.studiesWith(what.word)
        is ToKeep.Verses -> actions.holdingAll(what.keys)
    }

    fun picked(picked: StudyPicked) = when (picked) {
        StudyPicked.Closed -> close()
        is StudyPicked.In -> turn(picked.studyId)
        is StudyPicked.Section -> file(picked.studyId, picked.pressed)
        is StudyPicked.Naming -> open.update { it?.copy(naming = picked.asking) }
        is StudyPicked.Typed -> open.update { it?.copy(name = typed(picked.text, it)) }
        StudyPicked.Named -> named()
    }

    fun close() {
        following?.cancel()
        open.value = null
    }

    private fun file(studyId: String, pressed: SectionPressed) {
        val (parts, key) = (parts ?: return) to ((keeping as? ToKeep.Verse)?.key ?: return)
        work.write(Problems::unanswered) {
            when (pressed) {
                is SectionPressed.In -> parts.file(pressed.sectionId, key, pressed.filed)
                SectionPressed.None -> parts.unfile(studyId, key)
                // The sheet has no way to a new section: a study's own page and a walk in it have.
                SectionPressed.New -> Unit
            }
        }
    }

    /** A study's row: what is being added goes in, or comes out when it is in it. */
    private fun turn(studyId: String) {
        val what = keeping ?: return
        val adding = studyId !in (open.value ?: return).holding
        work.write(Problems::unanswered) {
            when (what) {
                is ToKeep.Verse -> actions.setCollected(listOf(what.key), studyId, adding)
                is ToKeep.Word -> studying.setKept(studyId, what.word, adding)
                is ToKeep.Verses -> turn(studyId, what.keys, adding)
            }
        }
    }

    /**
     * Many ayahs go in together, and only what went in from this sheet comes out again: an ayah the person had put in
     * the study before, with its place and its note, is never taken out by a press on a row.
     */
    private suspend fun turn(studyId: String, keys: List<AyahKey>, adding: Boolean) {
        if (adding) {
            added[studyId] = added[studyId].orEmpty() + actions.addAll(studyId, keys)
        } else {
            actions.removeAll(studyId, added.remove(studyId).orEmpty())
        }
    }

    /** The name as the field keeps it: no longer than a name may be, and said to be taken when a study has it. */
    private fun typed(text: String, pick: StudyPick): StudyName {
        val name = CollectionNames.typed(text)
        val taken = pick.studies.orEmpty().any { CollectionNames.same(it.name.orEmpty(), name) }
        return pick.name.copy(
            text = name,
            usable = !taken && CollectionNames.kept(name) != null,
            taken = taken,
            failed = null,
        )
    }

    /** «أضف»: the study is made with this in it. The list comes back at once, and the new study shows in it. */
    private fun named() {
        val what = keeping ?: return
        val asked = open.value?.takeIf { it.naming && it.name.usable } ?: return
        open.update { it?.copy(naming = false) }
        val again = { change: StudyName.() -> StudyName ->
            open.update { it?.copy(naming = true, name = asked.name.change()) }
        }
        work.write({ cause -> again { copy(failed = cause) } }) {
            val made = when (what) {
                is ToKeep.Verse -> actions.newCollection(asked.name.text, listOf(what.key))
                is ToKeep.Word -> studying.newStudy(asked.name.text, what.word)
                is ToKeep.Verses -> actions.newCollection(asked.name.text, what.keys)
            }
            if (made == null) {
                again { copy(taken = true, usable = false) }
            } else {
                open.update { it?.copy(name = StudyName("", CollectionNames.MAX_LENGTH)) }
            }
        }
    }
}
