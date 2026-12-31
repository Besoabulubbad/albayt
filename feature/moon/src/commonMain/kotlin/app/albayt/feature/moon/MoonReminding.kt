package app.albayt.feature.moon

import app.albayt.core.common.AppClock
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.domain.ChosenMoment
import app.albayt.core.domain.MoonReminder
import app.albayt.core.domain.MoonReminderChoices
import app.albayt.core.domain.MoonReminderKind
import app.albayt.core.domain.MoonReminderPlan
import app.albayt.core.domain.MoonReminderSettings
import app.albayt.core.domain.MoonRemindersAsked
import app.albayt.core.domain.PlanMoonReminders
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.pluralCategory
import app.albayt.core.localization.spokenLanguage
import app.albayt.core.model.MonthCount
import app.albayt.core.model.NotableMoment
import app.albayt.core.model.SolarEclipseKind
import app.albayt.core.platform.Reminder
import app.albayt.core.platform.ReminderChannel
import app.albayt.core.platform.Reminders
import app.albayt.feature.moon.resources.Res
import app.albayt.feature.moon.resources.moon_by_span
import app.albayt.feature.moon.resources.moon_eclipse_annular
import app.albayt.feature.moon.resources.moon_eclipse_from_city
import app.albayt.feature.moon.resources.moon_eclipse_partial
import app.albayt.feature.moon.resources.moon_eclipse_total
import app.albayt.feature.moon.resources.moon_night
import app.albayt.feature.moon.resources.moon_remind_channel
import app.albayt.feature.moon.resources.moon_remind_channel_about
import app.albayt.feature.moon.resources.moon_remind_crescent_plain
import app.albayt.feature.moon.resources.moon_remind_crescent_plain_full
import app.albayt.feature.moon.resources.moon_remind_crescent_text
import app.albayt.feature.moon.resources.moon_remind_crescent_title_full
import app.albayt.feature.moon.resources.moon_remind_eclipse_text
import app.albayt.feature.moon.resources.moon_remind_full_plain
import app.albayt.feature.moon.resources.moon_remind_full_rises
import app.albayt.feature.moon.resources.moon_remind_full_rose
import app.albayt.feature.moon.resources.moon_remind_full_title
import app.albayt.feature.moon.resources.moon_remind_lunar_title
import app.albayt.feature.moon.resources.moon_remind_solar_title
import app.albayt.feature.moon.resources.moon_span_hours
import app.albayt.feature.moon.resources.moon_span_hours_minutes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import kotlin.math.roundToInt

/**
 * The moon's reminders as the pages use them (design v10 H4c): what the person turned on, turning one on or off,
 * and whether this build can remind at all. Where it cannot, no page draws a bell or a switch.
 */
class MoonReminding(private val settings: MoonReminderSettings, private val reminders: Reminders) {
    val supported: Boolean get() = reminders.supported

    val choices: Flow<MoonReminderChoices> = settings.choices

    suspend fun set(kind: MoonReminderKind, on: Boolean) = settings.set(kind, on)

    suspend fun choose(moment: ChosenMoment) = settings.choose(moment)

    suspend fun drop(key: String) = settings.drop(key)

    /** Another city was chosen: the bells of the moments, which were that city's, are turned off. */
    suspend fun cityChanged() = settings.forgetMoments()
}

/**
 * Keeps the phone's alarms in step with what the person asked for. For as long as the app runs, every change of a
 * choice, of the city or of the way the month is counted works the coming year's reminders out again and sets them
 * in the place of the old ones; and since it also does so each time the app opens, the year moves on with the
 * person.
 */
class MoonReminderSync(
    private val asked: MoonRemindersAsked,
    private val plan: PlanMoonReminders,
    private val reminders: Reminders,
    private val clock: AppClock,
    private val dispatchers: DispatcherProvider,
) {
    private val words = MoonReminderWords()

    suspend fun keep() {
        if (!reminders.supported) return
        asked.prune(clock.now())
        asked.changes.collectLatest { (choices, city) ->
            val kinds = if (city != null && choices.kinds.isNotEmpty()) {
                words.of(withContext(dispatchers.default) { plan(city, choices.kinds) })
            } else {
                emptyList()
            }
            val moments = choices.moments.map { Reminder(MOMENT + it.key, it.at, it.title, it.text) }
            reminders.replace(words.channel(), kinds + moments)
        }
    }

    private companion object {
        const val MOMENT = "moment-"
    }
}

/** What each reminder says, by the designer's words (design v10, "What the reminders send"). */
internal class MoonReminderWords {
    private val format get() = AppFormatter(spokenLanguage())

    /** The kind, as the phone's settings list it: «القمر». */
    suspend fun channel(): ReminderChannel = ReminderChannel(
        id = CHANNEL,
        name = getString(Res.string.moon_remind_channel),
        about = getString(Res.string.moon_remind_channel_about),
    )

    suspend fun of(plan: MoonReminderPlan): List<Reminder> = plan.reminders.map { reminder ->
        when (reminder) {
            is MoonReminder.CrescentNight -> crescent(reminder, plan)
            is MoonReminder.FullMoonNight -> fullMoon(reminder, plan)
            is MoonReminder.Eclipse -> eclipse(reminder, plan)
        }
    }

    /** «الليلة ١ من شعبان» · «يغرب القمر ٦:١٩ م ، بعد الشمس بـ ٣١ دقيقة.» */
    private suspend fun crescent(reminder: MoonReminder.CrescentNight, plan: MoonReminderPlan): Reminder {
        val month = getString(monthName(reminder.month))
        // Counted from the full moon, the crescent's evening is not night 1: the title then names the crescent.
        val fromFull = plan.count == MonthCount.FullMoon
        val title = if (fromFull) {
            getString(Res.string.moon_remind_crescent_title_full, month)
        } else {
            getString(Res.string.moon_night, format.digits(1), month)
        }
        val moonset = reminder.evening.moonset
        val lag = reminder.evening.lagMinutes
        val text = if (moonset != null && lag != null) {
            getString(Res.string.moon_remind_crescent_text, format.time(moonset.time, plan.zone), bySpan(lag))
        } else if (fromFull) {
            getString(Res.string.moon_remind_crescent_plain_full)
        } else {
            getString(Res.string.moon_remind_crescent_plain)
        }
        return Reminder(CRESCENT + reminder.at.epochSeconds, reminder.at, title, text)
    }

    /** «الليلة بدر» · «أشرق القمر ٤:٤٩ م من الشمال الشرقي.»; a moon still to rise at that sunset «يشرق». */
    private suspend fun fullMoon(reminder: MoonReminder.FullMoonNight, plan: MoonReminderPlan): Reminder {
        val rise = reminder.rise
        val text = if (rise != null) {
            getString(
                if (rise.time <= reminder.at) Res.string.moon_remind_full_rose else Res.string.moon_remind_full_rises,
                format.time(rise.time, plan.zone),
                getString(directionName(rise.azimuth)),
            )
        } else {
            getString(Res.string.moon_remind_full_plain, format.time(reminder.fullMoon, plan.zone))
        }
        return Reminder(
            FULL + reminder.at.epochSeconds,
            reminder.at,
            getString(Res.string.moon_remind_full_title),
            text,
        )
    }

    /** «كسوف الشمس اليوم» · «جزئي من عمّان. يبدأ ١١:٤٢ ص ، وذروته ١:٠١ م.» */
    private suspend fun eclipse(reminder: MoonReminder.Eclipse, plan: MoonReminderPlan): Reminder {
        val eclipse = reminder.eclipse
        val peak = format.time(eclipse.at, plan.zone)
        val (title, text) = when (eclipse) {
            is NotableMoment.SolarEclipse -> {
                val kind = getString(
                    when (eclipse.kind) {
                        SolarEclipseKind.Partial -> Res.string.moon_eclipse_partial
                        SolarEclipseKind.Annular -> Res.string.moon_eclipse_annular
                        SolarEclipseKind.Total -> Res.string.moon_eclipse_total
                    },
                )
                val seen = getString(Res.string.moon_eclipse_from_city, kind, plan.city.namedWithin(format))
                val begins = format.time(eclipse.begins, plan.zone)
                Res.string.moon_remind_solar_title to getString(Res.string.moon_remind_eclipse_text, seen, begins, peak)
            }
            is NotableMoment.LunarEclipse -> {
                val kind = if (eclipse.total) Res.string.moon_eclipse_total else Res.string.moon_eclipse_partial
                val begins = format.time(eclipse.partialBegins, plan.zone)
                Res.string.moon_remind_lunar_title to
                    getString(Res.string.moon_remind_eclipse_text, getString(kind), begins, peak)
            }
            else -> error("Not an eclipse: $eclipse")
        }
        return Reminder(ECLIPSE + reminder.at.epochSeconds, reminder.at, getString(title), text)
    }

    /** «بـ ٣١ دقيقة» under an hour, «بـ ١ س و٥ د» from an hour on. */
    private suspend fun bySpan(minutes: Double): String {
        val whole = minutes.roundToInt().coerceAtLeast(1)
        val hours = whole / MINUTES_IN_HOUR
        val rest = whole % MINUTES_IN_HOUR
        return when {
            hours == 0 -> getString(ByMinutes.of(pluralCategory(format.language, whole)), format.digits(whole))
            rest == 0 -> getString(
                Res.string.moon_by_span,
                getString(Res.string.moon_span_hours, format.digits(hours)),
            )
            else -> getString(
                Res.string.moon_by_span,
                getString(Res.string.moon_span_hours_minutes, format.digits(hours), format.digits(rest)),
            )
        }
    }

    private companion object {
        const val CHANNEL = "moon"
        const val CRESCENT = "crescent-"
        const val FULL = "full-"
        const val ECLIPSE = "eclipse-"
        const val MINUTES_IN_HOUR = 60
    }
}
