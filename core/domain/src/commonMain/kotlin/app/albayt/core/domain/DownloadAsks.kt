package app.albayt.core.domain

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.DownloadResult
import app.albayt.core.analytics.DownloadWhat
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.model.RecitationDownloads

/**
 * Counts what a person asks to download, and how each ask ends (tracking plan, "When a download is counted"; Q7).
 *
 * - An ask is one press: a surah's row, «نزّل تلاوة …» in the reader, «نزّل كل القرآن», or the row of the Mushaf's
 *   pages. `started` is sent at the ask, wherever it is made.
 * - It ends once: `done` when all it asked for is on the phone, `failed` when the app gave up on any of it,
 *   `stopped` when the person stopped it while part of it was still to come. `stopped` carries the `what` of the
 *   ask it ends, not of the button pressed.
 * - `done` and `failed` are sent when the app is next started, never at the moment they happen, so the time between
 *   an ask and its end says nothing of a file's size. Never one event for each surah of an ask.
 * - What the app fetches by itself is not an ask and is not counted.
 *
 * To say how an ask ended, the open asks are kept on the phone, as the downloader's own queue already is. They are
 * kept only while counting is on, and dropped when the switch is turned off ([forget]). They are never sent.
 */
class DownloadAsks(private val preferences: PreferencesRepository, private val analytics: Analytics) {

    /** One press asked for [surahs]' recitation ([all]: «نزّل كل القرآن»), or for the Mushaf's pages ([pages]). */
    suspend fun asked(surahs: Collection<Int>, all: Boolean = false, pages: Boolean = false) {
        if (!analytics.collecting) return
        val what = when {
            pages -> DownloadWhat.Pages
            all -> DownloadWhat.AllSurahs
            else -> DownloadWhat.Surah
        }
        analytics.log(AnalyticsEvent.Download(what, DownloadResult.Started))
        write(open() + Ask(what, surahs.toSet()))
    }

    /**
     * The person stopped [stopped]; [present] is on the phone already. An ask all of whose remaining surahs were
     * stopped ends here; one that still has others to come goes on without them.
     */
    suspend fun stopped(stopped: Collection<Int>, present: Set<Int>) {
        val asks = open()
        if (asks.isEmpty()) return
        val gone = stopped.toSet()
        val left = asks.mapNotNull { ask ->
            val toCome = ask.surahs - present
            when {
                ask.what == DownloadWhat.Pages || toCome.none { it in gone } -> ask
                gone.containsAll(toCome) -> {
                    analytics.log(AnalyticsEvent.Download(ask.what, DownloadResult.Stopped))
                    null
                }
                else -> ask.copy(surahs = ask.surahs - gone)
            }
        }
        write(left)
    }

    /** At the app's start: each ask that has ended since is said, once. One still on its way is kept. */
    suspend fun settle(recitation: RecitationDownloads, pagesHere: Boolean) {
        val asks = open()
        if (asks.isEmpty()) return
        val left = asks.filter { ask ->
            val end = when {
                ask.what == DownloadWhat.Pages -> DownloadResult.Done.takeIf { pagesHere }
                recitation.present.keys.containsAll(ask.surahs) -> DownloadResult.Done
                ask.surahs.any { it in recitation.failed } -> DownloadResult.Failed
                else -> null
            }
            end?.let { analytics.log(AnalyticsEvent.Download(ask.what, it)) }
            end == null
        }
        write(left)
    }

    /** The switch was turned off: nothing kept for counting stays. */
    suspend fun forget() = preferences.remove(KEY)

    private data class Ask(val what: DownloadWhat, val surahs: Set<Int>)

    private suspend fun open(): List<Ask> = preferences.get(KEY).orEmpty().split(BETWEEN_ASKS).mapNotNull { kept ->
        val (code, surahs) = kept.split(WITHIN).takeIf { it.size == 2 } ?: return@mapNotNull null
        val what = DownloadWhat.entries.firstOrNull { it.code == code } ?: return@mapNotNull null
        Ask(what, surahs.split(BETWEEN_SURAHS).mapNotNull(String::toIntOrNull).toSet())
    }

    private suspend fun write(asks: List<Ask>) {
        if (asks.isEmpty() || !analytics.collecting) {
            preferences.remove(KEY)
        } else {
            val kept = asks.takeLast(MOST).joinToString(BETWEEN_ASKS) { ask ->
                ask.what.code + WITHIN + ask.surahs.sorted().joinToString(BETWEEN_SURAHS)
            }
            preferences.put(KEY, kept)
        }
    }

    private companion object {
        const val KEY = "downloads.asks"
        const val BETWEEN_ASKS = ";"
        const val WITHIN = ":"
        const val BETWEEN_SURAHS = ","

        /** More open asks than this are not kept: the oldest go uncounted rather than the record growing. */
        const val MOST = 40
    }
}
