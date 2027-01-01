package app.albayt.feature.study

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.domain.AyahHit
import app.albayt.core.domain.FoundAyah
import app.albayt.core.domain.Studying
import app.albayt.core.domain.VerseListLook
import app.albayt.core.model.TextForm
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job

/** What a list of ayahs tells the page it is on: the form they are drawn in, ayahs that were read, and a failure. */
internal class ListTold(
    val form: (TextForm) -> Unit,
    val shown: (Map<Int, FoundAyah>) -> Unit,
    val unread: (AppError) -> Unit,
)

/**
 * The ayahs of a list of «دراسة», each by its place in it: a list of a thousand is read in steps of [STEP] as it is
 * scrolled, and from wherever it is taken to. They are drawn in the form the person chose (ADR 0050), with the page
 * [fonts] of the printed one.
 */
internal class ListedVerses(
    private val studying: Studying,
    private val look: VerseListLook,
    private val fonts: PageFonts,
    private val work: PageWork,
    private val tell: ListTold,
) {
    private var hits: List<AyahHit> = emptyList()
    private var following: Job? = null

    /** The steps of the list that are read, or being read. */
    private val steps = mutableMapOf<Int, Job>()

    /** What was read and told, for the fonts of a form that changes. */
    private val read = mutableMapOf<Int, FoundAyah>()

    /** The form the person chose, once it is read: the ayahs wait for it, so they are drawn once. */
    private val formRead = CompletableDeferred<TextForm>()
    private var form = TextForm.Printed

    /** Follows the form the person chose. */
    fun followTheForm() {
        if (following?.isActive == true) return
        following = work.readAgain {
            look.form.collect { chosen ->
                // The fonts first, so the ayahs change their form once.
                if (chosen == TextForm.Printed) fonts.follow(read.values.toList())
                form = chosen
                tell.form(chosen)
                formRead.complete(chosen)
            }
        }
    }

    /** The list is [all] now. Gives the ayahs that fill a screen; null where they could not be read, which is told. */
    suspend fun begin(all: List<AyahHit>): Map<Int, FoundAyah>? {
        forget()
        hits = all
        formRead.await()
        // With whatever the list asked for meanwhile, which would not be asked for again.
        return ayahs(0 until SCREENFUL)?.let { read.toMap() }
    }

    fun forget() {
        steps.values.forEach(Job::cancel)
        steps.clear()
        read.clear()
        hits = emptyList()
    }

    /** The ayahs at [range] of the list, ready to draw. */
    private suspend fun ayahs(range: IntRange): Map<Int, FoundAyah>? {
        val wanted = range.filter { it in hits.indices }
        return when (val drawn = studying.drawn(wanted.map(hits::get))) {
            is AppResult.Success -> {
                if (form == TextForm.Printed) fonts.follow(drawn.value)
                wanted.zip(drawn.value).toMap().also { read += it }
            }
            is AppResult.Failure -> null.also { tell.unread(drawn.error) }
        }
    }

    /** Reads the step the ayah at [index] is in, and the ones on both sides of it, each once. */
    fun near(index: Int) {
        val at = index / STEP
        for (step in listOf(at, at + 1, at - 1)) if (step >= 0) step(step)
    }

    /** As [near], and waits for the ayah at [index] itself. */
    suspend fun reach(index: Int) {
        near(index)
        step(index / STEP)?.join()
    }

    private fun step(step: Int): Job? {
        val start = step * STEP
        if (start > hits.lastIndex) return null
        return steps.getOrPut(step) { work.readAgain { ayahs(start until start + STEP)?.let(tell.shown) } }
    }

    companion object {
        /** How many ayahs are read at a time, and how many of the first fill a screen. */
        const val STEP = 20
        const val SCREENFUL = 6
    }
}
