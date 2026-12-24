package app.albayt.buildlogic.cities

import java.io.File
import java.util.Locale
import java.util.zip.ZipFile

/**
 * Builds the app's offline city list from the GeoNames files in `core/astronomy/sources/geonames` (see SOURCES.md
 * there): every place of 15,000 people or more, with its Arabic name where GeoNames has one, its country and region
 * in Arabic where they have one, coordinates and time zone. Deterministic: the same sources give the same bytes.
 */
object CityListBuilder {

    data class Output(
        val cities: String,
        val countries: String,
        val regions: String,
        val zones: String,
        val cityCount: Int,
    )

    fun build(sources: File): Output {
        val arabic = arabicNames(File(sources, "alternate-names-ar.tsv"))
        val countries = File(sources, "countryInfo.txt").readLines().filter { it.isNotBlank() && !it.startsWith("#") }
            .map { it.split('\t') }
            .sortedBy { it[0] }
            .joinToString("") { f ->
                val own = OWN_COUNTRIES[f[0]]
                row(f[0], own?.arabic ?: arabic.pick(f[16], preferShort = true) ?: f[4], own?.latin ?: f[4])
            }
        val regions = File(sources, "admin1CodesASCII.txt").readLines().filter { it.isNotBlank() }
            .map { it.split('\t') }
            .sortedBy { it[0] }
            .joinToString("") { f ->
                val own = OWN_REGIONS[f[0]]
                row(f[0], own?.arabic ?: arabic.pick(f[3], preferShort = false) ?: f[1], own?.latin ?: f[1])
            }
        val places = ZipFile(File(sources, "cities15000.zip")).use { zip ->
            zip.getInputStream(zip.getEntry("cities15000.txt")).bufferedReader().readLines()
        }.filter { it.isNotBlank() }.map { it.split('\t') }
            .sortedWith(compareByDescending<List<String>> { it[POPULATION].toLong() }.thenBy { it[ID].toLong() })
        // Time zones as a short table; each city points to its line (half a megabyte less than repeating them).
        val zones = places.map { it[TIME_ZONE] }.distinct().sorted()
        val zoneIndex = zones.withIndex().associate { (i, zone) -> zone to i }
        val cities = places.joinToString("") { f ->
            row(
                f[ID],
                arabic.pick(f[ID], preferShort = false).orEmpty(),
                f[NAME],
                f[ASCII].takeIf { it != f[NAME] }.orEmpty(), // only when it differs (São Paulo / Sao Paulo)
                f[COUNTRY],
                f[ADMIN1],
                coordinate(f[LATITUDE]),
                coordinate(f[LONGITUDE]),
                zoneIndex.getValue(f[TIME_ZONE]).toString(),
            )
        }
        return Output(
            cities = HEADER_CITIES + cities,
            countries = HEADER_COUNTRIES + countries,
            regions = HEADER_REGIONS + regions,
            zones = HEADER_ZONES + zones.joinToString("") { "$it\n" },
            cityCount = places.size,
        )
    }

    /** A name the app gives itself, in place of the one GeoNames has. */
    private class OwnName(val arabic: String, val latin: String)

    /**
     * The list names no «إسرائيل» (owner, 24 December 2026): the cities GeoNames files under it are listed under
     * «فلسطين», as the cities it files under the Palestinian Territory are.
     */
    private val OWN_COUNTRIES = mapOf(
        "IL" to OwnName("فلسطين", "Palestine"),
        "PS" to OwnName("فلسطين", "Palestine"),
    )

    /** For the same reason the region GeoNames calls "Judea and Samaria Area" is the West Bank. */
    private val OWN_REGIONS = mapOf("IL.WE" to OwnName("الضفة الغربية", "West Bank"))

    /** GeoNames' Arabic names per id: its preferred name first, never a colloquial or historic one. */
    private class ArabicNames(private val byId: Map<String, List<List<String>>>) {
        fun pick(id: String, preferShort: Boolean): String? = byId[id].orEmpty()
            .filter { it[COLLOQUIAL] != "1" && it[HISTORIC] != "1" && it[ALT_NAME].isNotBlank() }
            .sortedWith(
                compareByDescending<List<String>> { it[PREFERRED] == "1" }
                    .thenBy { if (preferShort) it[SHORT] != "1" else it[SHORT] == "1" }
                    .thenBy { it[ALT_ID].toLong() },
            )
            .firstOrNull()?.get(ALT_NAME)?.trim()
    }

    private fun arabicNames(file: File) = ArabicNames(
        file.readLines().filter { it.isNotBlank() }.map { it.split('\t') }.groupBy { it[ALT_GEONAME] },
    )

    /** Three decimals, about 100 m: far finer than sun and moon times need (about a second per kilometre). */
    private fun coordinate(value: String) = String.format(Locale.ROOT, "%.3f", value.toDouble())

    private fun row(vararg fields: String) = fields.joinToString("\t") { it.replace('\t', ' ') } + "\n"

    private const val HEADER_CITIES =
        "# GeoNames (CC BY 4.0). id, Arabic name or empty, name, ASCII name if different, country, region, lat, lon, " +
            "time zone (line of zones.tsv); largest first\n"
    private const val HEADER_COUNTRIES =
        "# GeoNames (CC BY 4.0), with the app's own names for IL and PS. code, Arabic name (or Latin), Latin name\n"
    private const val HEADER_ZONES = "# IANA time zones of the city list, one per line; cities.tsv gives the line\n"
    private const val HEADER_REGIONS = "# GeoNames (CC BY 4.0). country.region, Arabic name (or Latin), Latin name\n"

    // cities15000.txt columns.
    private const val ID = 0
    private const val NAME = 1
    private const val ASCII = 2
    private const val LATITUDE = 4
    private const val LONGITUDE = 5
    private const val COUNTRY = 8
    private const val ADMIN1 = 10
    private const val POPULATION = 14
    private const val TIME_ZONE = 17

    // alternateNamesV2 columns.
    private const val ALT_ID = 0
    private const val ALT_GEONAME = 1
    private const val ALT_NAME = 3
    private const val PREFERRED = 4
    private const val SHORT = 5
    private const val COLLOQUIAL = 6
    private const val HISTORIC = 7
}
