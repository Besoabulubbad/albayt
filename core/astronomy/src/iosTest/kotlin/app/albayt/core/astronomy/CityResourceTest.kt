package app.albayt.core.astronomy

import app.albayt.core.astronomy.resources.Res
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/** The bundled city list read through Compose Resources on iOS, as the app reads it. */
class CityResourceTest {
    @Test
    fun amman_is_found_from_the_bundled_list() = runBlocking {
        val cities = BundledCities { path -> Res.readBytes(path) }
        val amman = cities.search("عمان").first()
        assertEquals(250_441L, amman.id)
        assertEquals("الأردن", amman.country.name)
    }
}
