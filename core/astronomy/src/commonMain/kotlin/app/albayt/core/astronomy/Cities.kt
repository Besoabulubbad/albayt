package app.albayt.core.astronomy

import app.albayt.core.model.City
import app.albayt.core.model.Country
import app.albayt.core.model.Place
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The offline city list for readers who do not share their location (docs/specs/screens.md §12; owner, 2026-12-02):
 * every GeoNames place of 15,000 people or more, read from the bundled `files/cities.tsv`.
 */
interface CityDirectory {
    /**
     * Cities whose Arabic or Latin name matches [query], best first: the whole name, then its start, then the start of
     * a word in it, then anywhere in it; larger cities first within each. Arabic is matched without marks and with
     * أ إ آ ٱ ى ة ؤ ئ unified, with or without «ال»; Latin without case or accents.
     */
    suspend fun search(query: String, limit: Int = DEFAULT_LIMIT): List<City>

    /**
     * The largest cities whose time zone is [timeZone] (an IANA id), largest first; the largest of the whole list
     * where it has none in that zone or [timeZone] is null. It is what a person is offered before typing: the phone's
     * own time zone says roughly where they are, and asks for nothing.
     */
    suspend fun largest(timeZone: String? = null, limit: Int = DEFAULT_LIMIT): List<City>

    /** The city nearest a position (great-circle distance). */
    suspend fun nearest(latitude: Double, longitude: Double): City

    /** A city by its GeoNames id, as stored when the reader chose it. */
    suspend fun byId(id: Long): City?

    companion object {
        const val DEFAULT_LIMIT = 50
    }
}

/** [CityDirectory] on the bundled files; [read] returns a Compose Resources file's bytes. */
class BundledCities(private val read: suspend (String) -> ByteArray) : CityDirectory {

    private class Entry(val city: City, val keys: List<String>)

    private val mutex = Mutex()
    private var entries: List<Entry>? = null

    override suspend fun search(query: String, limit: Int): List<City> {
        val wanted = CityText.searchForm(query)
        if (wanted.isEmpty()) return emptyList()
        return all().mapNotNull { entry -> rank(entry.keys, wanted)?.let { it to entry.city } }
            .sortedBy { it.first } // stable: larger cities first within a rank, as the file is ordered
            .take(limit)
            .map { it.second }
    }

    override suspend fun largest(timeZone: String?, limit: Int): List<City> {
        // The file is ordered by people, largest first.
        val all = all()
        val near = if (timeZone == null) emptyList() else all.filter { it.city.timeZone == timeZone }
        return near.ifEmpty { all }.take(limit).map { it.city }
    }

    override suspend fun nearest(latitude: Double, longitude: Double): City =
        all().minBy { distance(latitude, longitude, it.city.place.latitude, it.city.place.longitude) }.city

    override suspend fun byId(id: Long): City? = all().firstOrNull { it.city.id == id }?.city

    private fun rank(keys: List<String>, wanted: String): Int? = keys.mapNotNull { key ->
        when {
            key == wanted -> EXACT
            key.startsWith(wanted) -> PREFIX
            key.split(' ', '-').any { it.startsWith(wanted) } -> WORD_PREFIX
            wanted in key -> ANYWHERE
            else -> null
        }
    }.minOrNull()

    private suspend fun all(): List<Entry> = mutex.withLock { entries ?: load().also { entries = it } }

    private suspend fun load(): List<Entry> {
        val countries = rows("files/countries.tsv").associate { f -> f[0] to Country(f[0], f[1], f[2]) }
        val regions = rows("files/regions.tsv").associateBy { it[0] }
        val zones = rows("files/zones.tsv").map { it[0] }
        return rows("files/cities.tsv").map { f ->
            val arabic = f[ARABIC].takeIf { it.isNotEmpty() }
            val country = countries[f[COUNTRY]] ?: Country(f[COUNTRY], f[COUNTRY], f[COUNTRY])
            val region = regions["${f[COUNTRY]}.${f[REGION]}"]
            val city = City(
                id = f[ID].toLong(),
                name = arabic ?: f[NAME],
                latinName = f[NAME],
                hasArabicName = arabic != null,
                country = country,
                region = region?.get(1),
                place = Place(f[LATITUDE].toDouble(), f[LONGITUDE].toDouble()),
                timeZone = zones[f[TIME_ZONE].toInt()],
                latinRegion = region?.get(2),
            )
            val ascii = f[ASCII].ifEmpty { f[NAME] }
            val keys = listOfNotNull(arabic, f[NAME], ascii).map(CityText::searchForm)
                .flatMap { key -> listOfNotNull(key, withoutArticle(key)) }.distinct()
            Entry(city, keys)
        }
    }

    /** The name without «ال», so «قاهرة» finds «القاهرة». */
    private fun withoutArticle(key: String): String? =
        key.removePrefix(ARTICLE).takeIf { key.startsWith(ARTICLE) && key.length > ARTICLE.length }

    private suspend fun rows(path: String): List<List<String>> =
        read(path).decodeToString().lineSequence().filter { it.isNotEmpty() && !it.startsWith("#") }
            .map { it.split('\t') }.toList()

    /** Great-circle distance in radians (haversine). */
    private fun distance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val p1 = lat1 * RADIANS
        val p2 = lat2 * RADIANS
        val dp = (lat2 - lat1) * RADIANS
        val dl = (lon2 - lon1) * RADIANS
        val h = sin(dp / 2) * sin(dp / 2) + cos(p1) * cos(p2) * sin(dl / 2) * sin(dl / 2)
        return 2 * asin(sqrt(h.coerceIn(0.0, 1.0)))
    }

    private companion object {
        const val ID = 0
        const val ARABIC = 1
        const val NAME = 2
        const val ASCII = 3
        const val COUNTRY = 4
        const val REGION = 5
        const val LATITUDE = 6
        const val LONGITUDE = 7
        const val TIME_ZONE = 8
        const val EXACT = 0
        const val PREFIX = 1
        const val WORD_PREFIX = 2
        const val ANYWHERE = 3
        const val ARTICLE = "ال"
        const val RADIANS = PI / 180
    }
}

/** How city names and queries are compared. */
internal object CityText {
    private const val TATWEEL = 'ـ'

    /** Lower case; Arabic marks and tatweel removed; أ إ آ ٱ → ا، ى → ي، ة → ه، ؤ → و، ئ → ي; spaces collapsed. */
    fun searchForm(text: String): String = buildString {
        text.trim().lowercase().forEach { c ->
            when {
                c.category == CharCategory.NON_SPACING_MARK || c == TATWEEL -> Unit
                c in "أإآٱ" -> append('ا')
                c == 'ى' || c == 'ئ' -> append('ي')
                c == 'ة' -> append('ه')
                c == 'ؤ' -> append('و')
                else -> append(c)
            }
        }
    }.split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")
}
