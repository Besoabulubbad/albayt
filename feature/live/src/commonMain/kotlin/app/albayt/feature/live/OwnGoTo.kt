package app.albayt.feature.live

import app.albayt.core.common.AppResult
import app.albayt.core.common.Problem
import app.albayt.core.common.fold
import app.albayt.core.domain.AyahByName
import app.albayt.core.domain.LiveVerse
import app.albayt.core.domain.LiveVerses
import app.albayt.core.live.Ayah
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.time.Duration.Companion.milliseconds

/**
 * «اذهب إلى آية» (design v10 M3, by hand; docs/specs/screens/live.md, "Going to an ayah"): a moderator types a place as
 * the search reads one, sees the ayah it names, and takes the live's place to it.
 *
 * - **It is read with every letter.** The ayah that was shown stays until the next one was read. That the words name no
 *   place is said once they rest, and not to a person in the middle of a name.
 * - **The place goes to the ayah that stood there as they pressed** ([GoToIntent.Go] says which), and never to one that
 *   came under the finger since.
 * - **It closes once the live is there.** What did not come through is said in it, over what was typed.
 */
internal class OwnGoTo(
    private val verses: LiveVerses,
    private val ayahs: AyahByName,
    private val tools: Tools,
) {
    /** What this needs of the tools it is one of. */
    interface Tools {
        /** The ayah the live is at. */
        val place: Ayah?
        fun launch(work: suspend () -> Unit): Job
        fun changed()

        /** The live's place is taken to this ayah. */
        fun movesTo(verse: LiveVerse)
    }

    private var open: GoToSheet? = null
    private var reading: Job? = null

    /** The sheet as it is now, or null while it is closed. */
    val sheet: GoToSheet?
        get() {
            val now = open ?: return null
            val named = now.names as? Named.An ?: return now
            return now.copy(names = named.copy(isThere = named.verse.address == tools.place))
        }

    fun does(intent: GoToIntent) {
        when (intent) {
            GoToIntent.Open -> open = GoToSheet()
            GoToIntent.Close -> close()
            is GoToIntent.Type -> types(intent.text)
            is GoToIntent.Go -> goesTo(intent.ayah)
        }
    }

    fun close() {
        reading?.cancel()
        open = null
    }

    /** The live is where it was taken to. */
    fun arrived() {
        if (open?.going == true) close()
    }

    /** It did not get there. False where this is not the place to say so: it was closed, or something else is typed. */
    fun failed(problem: Problem): Boolean {
        val now = open?.takeIf { it.going } ?: return false
        open = now.copy(going = false, problem = problem)
        return true
    }

    private fun types(text: String) {
        val now = open ?: return
        reading?.cancel()
        if (text.isBlank()) {
            open = GoToSheet(typed = text)
            return
        }
        open = now.copy(typed = text, going = false, problem = null)
        reading = tools.launch {
            val names = named(text)
            if (names == Named.Nothing) delay(RESTS)
            open = open?.copy(names = names)
            tools.changed()
        }
    }

    /** What [text] names. A number by itself is an ayah of the surah that is recited. */
    private suspend fun named(text: String): Named {
        val verse: AppResult<LiveVerse?> = ayahs(text, inSurah = tools.place?.surah).fold(
            onSuccess = { key -> if (key == null) AppResult.Success(null) else verses.verse(key) },
            onFailure = { AppResult.Failure(it) },
        )
        return verse.fold(
            // The font it is first drawn in is the one it keeps, as everywhere on this page.
            onSuccess = { if (it == null) Named.Nothing else Named.An(it, verses.font(it.ayah.page).first()) },
            onFailure = { Named.Unreadable(Problem.of(it)) },
        )
    }

    private fun goesTo(ayah: Ayah) {
        val now = open?.takeIf { !it.going } ?: return
        val verse = (now.names as? Named.An)?.verse?.takeIf { it.address == ayah && ayah != tools.place } ?: return
        open = now.copy(going = true, problem = null)
        tools.movesTo(verse)
    }

    private companion object {
        /** How long words that name no place rest before that is said: longer than from one letter to the next. */
        val RESTS = 300.milliseconds
    }
}

/** Where a verse is, as the live's rules say it. */
internal val LiveVerse.address: Ayah get() = Ayah(key.surah, key.ayah)
