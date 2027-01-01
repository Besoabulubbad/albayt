package app.albayt.feature.study

import app.albayt.core.domain.FoundAyah
import app.albayt.core.domain.VerseListLook
import app.albayt.core.model.PageFont
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitAll

/**
 * The font of each page that what a page of «دراسة» shows is printed on, followed once for each: [follow] waits for
 * what each is now, its own font or the fallback, so a verse is drawn once, in the shape it has, and changes only
 * when its font arrives later. [arrived] is told of each font as it comes.
 */
internal class PageFonts(
    private val look: VerseListLook,
    private val work: PageWork,
    private val arrived: (Int, PageFont) -> Unit,
) {
    private val first = mutableMapOf<Int, CompletableDeferred<PageFont>>()
    private val followed = mutableListOf<Job>()

    suspend fun follow(verses: List<FoundAyah>) {
        verses.map { it.ayah.page }.distinct().map { page ->
            first.getOrPut(page) {
                CompletableDeferred<PageFont>().also { now ->
                    followed += work.read {
                        look.font(page).collect { font ->
                            arrived(page, font)
                            now.complete(font)
                        }
                    }
                }
            }
        }.awaitAll()
    }

    /** Lets go of every font: what failed while following is followed anew by the next [follow]. */
    fun forget() {
        followed.forEach(Job::cancel)
        followed.clear()
        first.clear()
    }
}
