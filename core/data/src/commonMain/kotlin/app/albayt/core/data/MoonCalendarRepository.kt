package app.albayt.core.data

import app.albayt.core.astronomy.NotableMoments
import app.albayt.core.astronomy.Sky
import app.albayt.core.model.LunarMonth
import app.albayt.core.model.MonthCount
import app.albayt.core.model.NextCrescent
import app.albayt.core.model.NextEclipses
import app.albayt.core.model.NightMoon
import app.albayt.core.model.NotableMoment
import app.albayt.core.model.Place
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/**
 * The moon's calendar at a place, computed on the device (ADR 0017), for the use cases: the nights of a lunar month,
 * the moon of one night, the evening of the next crescent, and the notable moments ahead. Nothing here uses the
 * network.
 */
interface MoonCalendarRepository {
    /**
     * The way the months here are counted: the app's own, from the crescent, unless the person chose the count
     * from the full moon. The pages say which, in the line that tells how the count is made.
     */
    fun monthCount(): MonthCount = MonthCount.Crescent

    /** Every night of the lunar month [at] falls in; null where the sun does not set, so nights cannot be counted. */
    fun lunarMonth(place: Place, at: Instant): LunarMonth?

    /** The moon seen in the dark hours of the night that begins at the sunset [began]. */
    fun nightMoon(place: Place, began: Instant): NightMoon

    /** The first night 1 that begins after [after], with the evening before it and the evening after. */
    fun nextCrescent(place: Place, after: Instant): NextCrescent?

    /** Every notable moment seen from [place] between [from] and [to], in time order. */
    fun moments(place: Place, from: Instant, to: Instant, zone: TimeZone): List<NotableMoment>

    /** The next eclipse of the moon and the next of the sun seen from [place], however far ahead. */
    fun nextEclipses(place: Place, after: Instant): NextEclipses
}

internal class EngineMoonCalendar(
    private val sky: Sky,
    private val notable: NotableMoments,
    private val count: MonthCountStore,
) : MoonCalendarRepository {
    override fun monthCount(): MonthCount = count.current()

    override fun lunarMonth(place: Place, at: Instant): LunarMonth? = sky.lunarMonth(place, at)

    override fun nightMoon(place: Place, began: Instant): NightMoon = sky.nightMoon(place, began)

    override fun nextCrescent(place: Place, after: Instant): NextCrescent? = sky.nextCrescent(place, after)

    override fun moments(place: Place, from: Instant, to: Instant, zone: TimeZone): List<NotableMoment> =
        notable.between(place, from, to, zone)

    override fun nextEclipses(place: Place, after: Instant): NextEclipses = notable.nextEclipses(place, after)
}
