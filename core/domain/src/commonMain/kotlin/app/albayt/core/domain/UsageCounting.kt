package app.albayt.core.domain

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsConsent
import app.albayt.core.data.UsageStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * Usage counts as the person meets them (ADR 0039, design v10 A9 and H1f): the switch «ساعدنا بتحسين البيت», on
 * until they turn it off, and the line on the main page that says counting is on.
 */
class UsageCounting(
    private val analytics: Analytics,
    private val store: UsageStore,
    private val asks: DownloadAsks? = null,
) {

    private var openCounted = false

    /** False in a build that counts nothing: then there is no switch to show and nothing to tell. */
    val available: Boolean get() = analytics.counts

    /** The switch. Turning it off stops counting at once and forgets what this phone sent before. */
    val on: Flow<Boolean> = analytics.consent.map { it != AnalyticsConsent.Denied }

    /**
     * Turning it off stops the counting first, whether or not the choice can then be kept: a phone too full to
     * write it must not go on counting a person who said no (errors.md, row K2). Nothing is sent about the switch
     * itself, not even that keeping it failed. Turning it on keeps the choice first, and counts only once it is
     * kept.
     */
    suspend fun set(on: Boolean) {
        if (on) {
            store.setTurnedOff(false)
            analytics.setConsent(AnalyticsConsent.Granted)
        } else {
            analytics.setConsent(AnalyticsConsent.Denied)
            try {
                store.setTurnedOff(true)
            } finally {
                // What was kept only in order to count something later goes with the counting.
                asks?.forget()
            }
        }
    }

    /**
     * Whether the line that says counting is on is due: never the first time the app is opened, from the second
     * time on, until one of its two buttons is pressed. It tells of something that is happening, so it is not shown
     * to a person who turned counting off.
     */
    val lineDue: Flow<Boolean> = combine(store.opens, store.told, on) { opens, told, on ->
        available && on && !told && opens >= UsageStore.ENOUGH
    }

    /** The app was opened. Counted once each time the app starts, however often its first page is drawn. */
    suspend fun opened() {
        if (openCounted) return
        openCounted = true
        // A problem met behind the pages since the app was last opened is said now, once (tracking plan, "When a
        // problem is counted"): it waited apart from the database, so this comes before the database is written.
        analytics.opened()
        store.opened()
    }

    /** One of the line's two buttons was pressed: it never returns. Neither button changes the switch. */
    suspend fun lineAnswered() = store.setTold()
}
