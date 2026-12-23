package app.albayt.core.astronomy

import app.albayt.core.model.CompassPoint
import app.albayt.core.model.NotableMoment
import app.albayt.core.model.Place
import kotlinx.datetime.TimeZone
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * The Moon page on Android and iOS: the same answers on both, checked against NASA for one eclipse (the full
 * reference suites run on the JVM, MoonPageReferenceTest).
 */
class MoonPageSpotCheckTest {

    private val sky = EngineSky()
    private val amman = Place(31.95, 35.93)

    @Test
    fun the_total_lunar_eclipse_of_7_september_2025_is_seen_from_amman() {
        val peak = Instant.parse("2025-09-07T18:12:00Z") // NASA: greatest eclipse 18:12 UT, total, 41 min semi-duration
        val eclipse = EngineMoments(sky).between(amman, peak - 1.days, peak + 1.days, TimeZone.UTC)
            .filterIsInstance<NotableMoment.LunarEclipse>().single()
        assertTrue(eclipse.total)
        assertTrue(abs((eclipse.at - peak).inWholeSeconds) <= 90)
        val totality = (eclipse.totalEnds!! - eclipse.totalBegins!!).inWholeMinutes
        assertTrue(totality in 80..84, "totality $totality min")
    }

    @Test
    fun the_path_rises_climbs_and_sets() {
        val path = sky.moonPath(amman, Instant.parse("2025-03-14T20:00:00Z"))
        val rise = path.rise!!
        val set = path.set!!
        assertTrue(rise.time < set.time)
        assertEquals(rise.time, path.points.first().time)
        assertEquals(set.time, path.points.last().time)
        assertTrue(path.highest!!.altitude > 20.0)
        assertTrue(path.riseAngle!! in 45.0..70.0, "rise angle ${path.riseAngle}") // 90° − 32° ± the moon's declination
        assertEquals(CompassPoint.E, CompassPoint.of(90.0))
    }
}
