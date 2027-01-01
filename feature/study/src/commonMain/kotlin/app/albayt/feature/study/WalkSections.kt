package app.albayt.feature.study

import app.albayt.core.common.Cause
import app.albayt.core.common.Problems
import app.albayt.core.domain.CollectionNames
import app.albayt.core.domain.StudyParts
import app.albayt.core.domain.Studying
import app.albayt.core.model.AyahKey
import app.albayt.core.model.StudySection
import app.albayt.core.ui.SectionNaming
import app.albayt.core.ui.SectionPressed
import app.albayt.core.ui.StudyName
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update

/** The study a walk began from, by its name, with its [sections]; [naming] is a new one's name while it is asked. */
data class WalkStudy(val name: String, val sections: List<StudySection>, val naming: StudyName? = null)

/** «في دراسة «…»» of a walk (design v10 C5): each ayah is filed under the study's sections as it is met. */
internal class WalkSections(
    private val studyId: String,
    private val studying: Studying,
    private val parts: StudyParts,
    private val work: PageWork,
) {
    private val kept = MutableStateFlow<WalkStudy?>(null)

    /** The ayah a new section is asked for: the walk may have gone on since. */
    private var asking: AyahKey? = null

    /** Null while the study is not read, and once the person has no such study. */
    val study: StateFlow<WalkStudy?> = kept.asStateFlow()

    fun follow() = work.read {
        combine(studying.studies(), parts.sections(studyId), ::Pair).collect { (studies, sections) ->
            val name = studies.firstOrNull { it.id == studyId }?.name
            kept.update { now -> name?.let { WalkStudy(it, sections, now?.naming) } }
        }
    }

    fun pressed(pressed: SectionPressed, key: AyahKey) {
        when (pressed) {
            is SectionPressed.In ->
                work.write(Problems::unanswered) { parts.file(pressed.sectionId, key, pressed.filed) }
            SectionPressed.None -> work.write(Problems::unanswered) { parts.unfile(studyId, key) }
            SectionPressed.New -> {
                asking = key
                named(StudyName("", CollectionNames.MAX_LENGTH))
            }
        }
    }

    fun naming(did: SectionNaming) {
        when (did) {
            SectionNaming.Closed -> named(null)
            is SectionNaming.Typed -> {
                val text = CollectionNames.typed(did.text)
                val taken = kept.value?.sections.orEmpty().any { CollectionNames.same(it.name, text) }
                val usable = !taken && CollectionNames.kept(text) != null
                named(StudyName(text, CollectionNames.MAX_LENGTH, usable, taken))
            }
            SectionNaming.Done -> keep()
        }
    }

    private fun named(name: StudyName?) = kept.update { it?.copy(naming = name) }

    /** What could not be kept stays in its sheet, with why. */
    private fun keep() {
        val name = kept.value?.naming?.takeIf { it.usable } ?: return
        val failed = { cause: Cause -> named(name.copy(failed = cause)) }
        work.write(failed) {
            val made = parts.newSection(studyId, name.text, asking)
            named(if (made) null else name.copy(usable = false, taken = true))
        }
    }
}
