package app.albayt.core.data

import app.albayt.core.astronomy.CityDirectory
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.model.City
import kotlinx.coroutines.withContext

/**
 * The city list kept in the app (GeoNames, every place of 15,000 people or more), for the use cases. It is read from
 * the app's own files: nothing here uses the network, and what a person types is not sent anywhere.
 */
interface CityRepository {
    /** Cities whose Arabic or Latin name matches [query], best first. */
    suspend fun search(query: String, limit: Int): List<City>

    /** The largest cities of the time zone [timeZone] (an IANA id), or of the whole list where it has none there. */
    suspend fun largest(timeZone: String?, limit: Int): List<City>

    /** The city of the list nearest a position. */
    suspend fun nearest(latitude: Double, longitude: Double): City

    /** A city by the id it was kept under, or null if the list no longer has it. */
    suspend fun byId(id: Long): City?
}

/** The list is read and searched off the main thread: its first reading parses the whole file. */
internal class BundledCityRepository(
    private val cities: CityDirectory,
    private val dispatchers: DispatcherProvider,
) : CityRepository {
    override suspend fun search(query: String, limit: Int): List<City> =
        withContext(dispatchers.default) { cities.search(query, limit) }

    override suspend fun largest(timeZone: String?, limit: Int): List<City> =
        withContext(dispatchers.default) { cities.largest(timeZone, limit) }

    override suspend fun nearest(latitude: Double, longitude: Double): City =
        withContext(dispatchers.default) { cities.nearest(latitude, longitude) }

    override suspend fun byId(id: Long): City? = withContext(dispatchers.default) { cities.byId(id) }
}
