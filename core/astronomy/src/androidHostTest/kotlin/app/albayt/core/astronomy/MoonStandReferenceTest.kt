package app.albayt.core.astronomy

import app.albayt.core.model.Place
import app.albayt.core.model.SkyStar
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.tan
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * How the moon leans and where its light comes from (design v10, H4), against JPL Horizons: every five hours through
 * a whole month from three places, one of them south of the equator. Horizons gives both directions from the sky's
 * north; here they are turned to the zenith by the textbook formula of the parallactic angle, which the engine does
 * not use. A picture 150 across moves by half a dp at its edge for 0.4 of a degree.
 */
class MoonStandReferenceTest {

    private class Row(val place: Place, val time: Instant, val lit: Double, val north: Double, val light: Double)

    private val rows = Reference.rows("horizons/moon-lean.txt").map { row ->
        val place = Reference.SITES.getValue(row[0])
        val (declination, _, lit) = row.subList(2, 5).map(String::toDouble)
        val (pole, fromSun) = row.subList(5, 7).map(String::toDouble)
        val hour = Math.toRadians(row[7].toDouble() * 15)
        val north = Math.toRadians(declination)
        // The zenith's direction from the moon, from the sky's north towards the east.
        val zenith = Math.toDegrees(
            atan2(sin(hour), tan(Math.toRadians(place.latitude)) * cos(north) - sin(north) * cos(hour)),
        )
        Row(place, Reference.instant(row[1]), lit, zenith - pole, zenith - (fromSun + 180))
    }

    @Test
    fun the_moons_north_leans_as_horizons_has_it() {
        assertEquals(405, rows.size)
        val worst = rows.maxOf { abs(Reference.angleBetween(stand(it).north, it.north)) }
        assertTrue(worst < 0.1, "off by $worst degrees")
    }

    @Test
    fun the_light_comes_from_where_horizons_has_the_sun() {
        // Within a percent of new or full the light comes from behind or from in front, and no side is its own.
        val sided = rows.filter { it.lit in 1.0..99.0 }
        assertTrue(sided.size > 350)
        val worst = sided.maxOf { abs(Reference.angleBetween(stand(it).light, it.light)) }
        assertTrue(worst < 0.2, "off by $worst degrees")
    }

    private fun stand(row: Row) = MoonView(row.place.observer(), row.time.toTime()).stand()

    @Test
    fun a_moon_that_is_down_is_drawn_as_it_will_rise() {
        val sky = EngineSky()
        val mecca = Reference.SITES.getValue("MECCA")
        val down = Instant.parse("2027-01-01T15:00:00Z") // 68° under the horizon, by the table
        val rise = checkNotNull(sky.moonPath(mecca, down).rise).time
        assertTrue(rise > down)
        val now = sky.moonStand(mecca, down)
        val rising = MoonView(mecca.observer(), rise.toTime()).stand()
        assertTrue(abs(Reference.angleBetween(now.north, rising.north)) < 0.1)
        assertTrue(abs(Reference.angleBetween(now.light, rising.light)) < 0.1)
    }

    @Test
    fun with_no_place_the_skys_north_is_up() {
        // Horizons, for Mecca: the pole at 21.05° and the sun at 290.52° + 180°, both towards the east.
        val stand = EngineSky().moonStand(null, Instant.parse("2027-01-01T00:00:00Z"))
        assertTrue(abs(Reference.angleBetween(stand.north, -21.05)) < 1, "${stand.north}")
        assertTrue(abs(Reference.angleBetween(stand.light, -110.52)) < 1, "${stand.light}")
    }

    private val table = File("sources/stars/stars.tsv").readBytes()
    private val stars = BundledStars { path ->
        assertEquals("files/stars.tsv", path)
        table
    }

    @Test
    fun the_stars_named_on_the_moons_road_are_in_the_table_where_the_catalogue_has_them() {
        // From the Yale catalogue, as StarRoad has them: one file of stars is the judge of the other.
        val nine = listOf(
            56.871 to 24.105, 68.980 to 16.509, 81.573 to 28.608, 99.428 to 16.399, 113.650 to 31.888,
            116.329 to 28.026, 152.093 to 11.967, 201.298 to -11.161, 247.352 to -26.432,
        )
        val places = table.decodeToString().lines().filter { it.isNotBlank() && !it.startsWith("#") }
            .map { line -> line.split('\t').let { it[0].toDouble() to it[1].toDouble() } }
        assertEquals(2715, places.size)
        nine.forEach { (ascension, declination) ->
            val nearest = places.minOf { Reference.separation(ascension, declination, it.first, it.second) }
            assertTrue(nearest < 0.02, "$ascension $declination: the nearest is $nearest away")
        }
    }

    @Test
    fun spica_stands_from_the_moon_where_horizons_has_the_moon(): Unit = runBlocking {
        // 1 January 2027, 00:00 UT, over Mecca: the moon at 201.845, −14.256 (of date). Spica is then at 201.652,
        // −11.302: 2.96° from it, almost straight to the sky's north.
        val at = Instant.parse("2027-01-01T00:00:00Z")
        val mecca = Reference.SITES.getValue("MECCA")
        val spica = nearest(stars.around(mecca, at))
        assertTrue(abs(hypot(spica.across, spica.up) - 2.96) < 0.05, "${hypot(spica.across, spica.up)}")
        // North of the moon lies where its own north would be if its axis did not lean: 21.05° to the right of it.
        val turn = Math.toDegrees(atan2(spica.across, spica.up))
        val skysNorth = EngineSky().moonStand(mecca, at).north + 21.05
        assertTrue(abs(Reference.angleBetween(turn, skysNorth) - 3.7) < 1, "$turn against $skysNorth")
    }

    private fun nearest(around: List<SkyStar>): SkyStar =
        around.filter { it.magnitude < 1.5 }.minBy { hypot(it.across, it.up) }

    @Test
    fun only_what_is_near_the_moon_is_given_and_it_turns_with_the_sky(): Unit = runBlocking {
        val mecca = Reference.SITES.getValue("MECCA")
        val early = stars.around(mecca, Instant.parse("2027-01-01T01:00:00Z"))
        assertTrue(early.size in 500..1400, "${early.size}")
        assertTrue(early.all { hypot(it.across, it.up) <= StarsAroundMoon.REACH })
        val late = stars.around(mecca, Instant.parse("2027-01-01T01:00:00Z") + 7.hours)
        val (rising, setting) = nearest(early) to nearest(late)
        assertTrue(rising.across < 0 && setting.across > 0, "$rising then $setting")
    }

    @Test
    fun while_the_moon_is_down_the_stars_are_those_of_its_next_rise(): Unit = runBlocking {
        val mecca = Reference.SITES.getValue("MECCA")
        val down = Instant.parse("2027-01-01T15:00:00Z")
        val rise = checkNotNull(EngineSky().moonPath(mecca, down).rise).time
        val (now, rising) = nearest(stars.around(mecca, down)) to nearest(stars.around(mecca, rise + 1.minutes))
        assertTrue(hypot(now.across - rising.across, now.up - rising.up) < 0.1, "$now against $rising")
    }

    @Test
    fun there_are_stars_at_every_hour_of_a_month(): Unit = runBlocking {
        val sky = EngineSky()
        val from = Instant.parse("2027-01-01T00:00:00Z")
        Reference.SITES.forEach { (name, place) ->
            val times = List(30 * 24) { from + it.hours }
            assertTrue(times.any { sky.moonPosition(place, it).altitude < 0 }, "$name: the moon is never down")
            times.forEach { at ->
                val around = stars.around(place, at)
                assertTrue(around.size > 300, "$name at $at: ${around.size}")
            }
        }
    }
}
