package app.albayt.core.astronomy

import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The generated city list (GeoNames; owner, 2026-12-02: all 34,256 cities, Latin where no Arabic name). */
class CityDirectoryTest {

    private val dir = File("build/generated/cities/composeResources").absoluteFile
    private val cities = BundledCities { path -> File(dir, path).readBytes() }
    private fun rows(name: String) = File(dir, "files/$name").readLines().filter { !it.startsWith("#") }

    @Test
    fun every_city_is_there_with_a_real_time_zone_and_an_arabic_country() = runBlocking {
        val lines = rows("cities.tsv")
        assertEquals(CITIES, lines.size)
        // Every time zone exists in the platform's database, so times can be shown in the city's own time.
        val zones = rows("zones.tsv")
        zones.forEach { TimeZone.of(it) }
        assertTrue(lines.all { it.split('\t')[TIME_ZONE].toInt() in zones.indices })
        // Every country is named in Arabic.
        val latinOnly = rows("countries.tsv").map { it.split('\t') }.filter { it[1] == it[2] }.map { it[0] }
        assertEquals(emptyList(), latinOnly)
        val withArabic = lines.count { it.split('\t')[1].isNotEmpty() }
        assertEquals(WITH_ARABIC, withArabic)
    }

    @Test
    fun cities_are_found_by_arabic_and_latin_names() = runBlocking {
        val amman = cities.search("عمان").first()
        assertEquals(AMMAN, amman.id)
        assertEquals("عمّان", amman.name)
        assertEquals("الأردن", amman.country.name)
        assertEquals("Asia/Amman", amman.timeZone)
        assertEquals(AMMAN, cities.search("amman").first().id)
        assertEquals(CAIRO, cities.search("القاهرة").first().id)
        assertEquals(CAIRO, cities.search("قاهرة").first().id) // with or without «ال»
        assertEquals("São Paulo", cities.search("sao paulo").first().latinName) // without accents
        assertTrue(cities.search("   ").isEmpty())
    }

    @Test
    fun a_city_without_an_arabic_name_shows_its_latin_name_and_an_arabic_country() = runBlocking {
        val leicester = cities.search("leicester").first()
        assertEquals("Leicester", leicester.latinName)
        assertEquals("المملكة المتحدة", leicester.country.name)
        if (!leicester.hasArabicName) assertEquals("Leicester", leicester.name)
    }

    @Test
    fun the_list_names_no_israel_and_its_cities_are_under_palestine() = runBlocking {
        // Owner, 24 December 2026.
        val names = (rows("countries.tsv") + rows("regions.tsv")).joinToString("\n")
        listOf("إسرائيل", "اسرائيل", "Israel", "يهودا", "Judea").forEach { word ->
            assertTrue(word !in names, "«$word» is in the list's countries or regions")
        }
        listOf("القدس", "حيفا", "يافا", "غزة", "نابلس", "الخليل").forEach { name ->
            val found = cities.search(name)
            assertTrue(found.isNotEmpty(), "$name is not in the list")
            found.filter { it.name == name }.forEach { assertEquals("فلسطين", it.country.name, name) }
        }
        assertEquals("فلسطين", cities.search("Tel Aviv").first().country.name)
        assertEquals("Palestine", cities.search("Tel Aviv").first().country.latinName)
    }

    @Test
    fun before_typing_the_largest_cities_of_the_phones_time_zone_are_offered() = runBlocking {
        val jordan = cities.largest("Asia/Amman", limit = 4)
        assertEquals(AMMAN, jordan.first().id)
        assertTrue(jordan.all { it.timeZone == "Asia/Amman" }, "only cities of that time zone")
        assertEquals(4, jordan.size)
        // A time zone the list does not have, or none at all, gives the largest cities of the whole list.
        val world = cities.largest(null, limit = 3)
        assertEquals(world, cities.largest("Nowhere/Unknown", limit = 3))
        assertEquals("Shanghai", world.first().latinName)
    }

    @Test
    fun the_nearest_city_and_a_stored_choice_come_back() = runBlocking {
        assertEquals(AMMAN, cities.nearest(31.95, 35.93).id)
        assertEquals(MECCA, cities.nearest(21.42, 39.83).id)
        assertEquals(AMMAN, cities.byId(AMMAN)?.id)
        assertEquals(null, cities.byId(-1))
    }

    private companion object {
        const val CITIES = 34_256
        const val WITH_ARABIC = 8_930 // 8,935 have Arabic rows; 5 of them only colloquial or historic ones
        const val TIME_ZONE = 8
        const val AMMAN = 250_441L
        const val CAIRO = 360_630L
        const val MECCA = 104_515L
    }
}
