package app.albayt.feature.shelf

import app.albayt.core.domain.FoundAyah
import app.albayt.core.domain.VerseListLook
import app.albayt.core.model.PageFont
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitAll

/**
 * The font of each page the printed verses of one of the shelf's pages stand on, followed once for each: [follow]
 * waits for what each is now, its own font or the fallback, so a verse is drawn once, in the shape it has, and changes
 * only when its font arrives later. [arrived] is told of each font as it comes, and [start] begins work that ends with
 * the page.
 */
internal class ShownFonts(
    private val look: VerseListLook,
    private val start: (suspend () -> Unit) -> Job,
    private val arrived: (Int, PageFont) -> Unit,
) {
    private val first = mutableMapOf<Int, CompletableDeferred<PageFont>>()

    suspend fun follow(verses: List<FoundAyah>) {
        verses.map { it.ayah.page }.distinct().map { page ->
            first.getOrPut(page) {
                CompletableDeferred<PageFont>().also { now ->
                    start {
                        try {
                            look.font(page).collect { font ->
                                arrived(page, font)
                                now.complete(font)
                            }
                        } finally {
                            // A following that ended before its first font is begun anew by the next reading.
                            if (!now.isCompleted) first.remove(page)
                        }
                    }
                }
            }
        }.awaitAll()
    }
}
