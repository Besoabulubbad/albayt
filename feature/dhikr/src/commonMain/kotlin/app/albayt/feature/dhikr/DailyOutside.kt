package app.albayt.feature.dhikr

import app.albayt.core.domain.DailyDay
import app.albayt.core.domain.DailyKind
import app.albayt.core.domain.DailyRules
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.spokenLanguage
import app.albayt.feature.dhikr.resources.Res
import app.albayt.feature.dhikr.resources.daily_card_first
import app.albayt.feature.dhikr.resources.daily_dawn
import app.albayt.feature.dhikr.resources.daily_evening
import app.albayt.feature.dhikr.resources.daily_hizb
import app.albayt.feature.dhikr.resources.daily_morning
import app.albayt.feature.dhikr.resources.daily_next
import app.albayt.feature.dhikr.resources.daily_next_hizb_alone
import app.albayt.feature.dhikr.resources.daily_next_tomorrow
import app.albayt.feature.dhikr.resources.daily_own_at
import app.albayt.feature.dhikr.resources.daily_title
import org.jetbrains.compose.resources.getString
import kotlin.time.Instant

/**
 * «تلاوة اليوم» as the widget of قُرآن says it, in the words of its own page.
 *
 * @property line «الحزب ٣ ، من الصفحة ٢٥»; before the person's first «ابدأ», what the reading is.
 * @property next «المساء ، ٥:٣٧ م»; null before the beginning, and with every recitation turned off.
 * @property kind which recitation [next] is, for its mark; the morning's where there is none.
 * @property page where the reading goes on from; null before the beginning.
 */
data class DailyOutside(
    val title: String,
    val line: String,
    val next: String?,
    val kind: DailyKind,
    val page: Int?,
)

/** Says [day] in the words above, as they are at [now]. */
suspend fun dailyOutside(day: DailyDay, now: Instant): DailyOutside {
    val format = AppFormatter(spokenLanguage())
    val title = getString(Res.string.daily_title)
    if (!day.begun) {
        return DailyOutside(title, getString(Res.string.daily_card_first), null, DailyKind.Morning, null)
    }
    val upcoming = day.upcoming(now)
    val next = upcoming?.let { (sitting, tomorrow) ->
        val clock = format.clock(
            sitting.minute / DailyRules.MINUTES_IN_AN_HOUR,
            sitting.minute % DailyRules.MINUTES_IN_AN_HOUR,
        )
        val name = when (sitting.time.kind) {
            DailyKind.Dawn -> getString(Res.string.daily_dawn)
            DailyKind.Morning -> getString(Res.string.daily_morning)
            DailyKind.Evening -> getString(Res.string.daily_evening)
            DailyKind.Own -> getString(Res.string.daily_own_at, clock)
        }
        getString(if (tomorrow) Res.string.daily_next_tomorrow else Res.string.daily_next, name, clock)
    }
    return DailyOutside(
        title = title,
        line = format.parts(
            getString(Res.string.daily_hizb, format.digits(day.hizb.number)),
            getString(Res.string.daily_next_hizb_alone, format.digits(day.page)),
        ),
        next = next,
        kind = upcoming?.sitting?.time?.kind ?: DailyKind.Morning,
        page = day.page,
    )
}
