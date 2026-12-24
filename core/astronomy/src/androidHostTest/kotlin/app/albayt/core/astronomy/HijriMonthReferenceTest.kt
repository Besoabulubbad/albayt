package app.albayt.core.astronomy

import app.albayt.core.model.HijriMonth
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * The month's known name (design v10, H4: «الليلة ١٥ من رجب») against the Umm al-Qura calendar as the Java runtime
 * carries it (`java.time.chrono.HijrahDate`, the KACST tables for 1300 to 1600 AH). The two are compared in the middle
 * of a month, fourteen days after its conjunction: at its edges the app counts by its own rule and may differ by a
 * day, as the page says, but the name of a month's middle is the same in every count. The name is a word, so the
 * match must be exact.
 */
class HijriMonthReferenceTest {

    private val sky = EngineSky()

    private fun ummAlQura(at: Instant): Int {
        val date = java.time.Instant.ofEpochMilli(at.toEpochMilliseconds()).atOffset(ZoneOffset.UTC).toLocalDate()
        return HijrahDate.from(LocalDate.of(date.year, date.month, date.dayOfMonth)).get(ChronoField.MONTH_OF_YEAR)
    }

    @Test
    fun every_new_moon_of_the_naval_observatory_since_1890_names_its_month_as_umm_al_qura_does() {
        val newMoons = Reference.rows("usno/moonphases.txt").filter { it[0] == "0" }.map { Instant.parse(it[1]) }
            .filter { it > Instant.parse("1890-01-01T00:00:00Z") }
        val wrong = newMoons.filter { HijriMonth.of(it).ordinal + 1 != ummAlQura(it + 14.days) }
        println("month names: ${newMoons.size} USNO new moons from 1890 to 2100 checked, ${wrong.size} differ")
        assertTrue(newMoons.size > 250, "new moons found: ${newMoons.size}")
        assertTrue(wrong.isEmpty(), wrong.take(SHOWN).joinToString())
    }

    @Test
    fun every_month_from_1900_to_2076_is_named_as_umm_al_qura_names_it() {
        var conjunction = sky.nextNewMoon(Instant.parse("1900-01-01T00:00:00Z"))
        val end = Instant.parse("2077-01-01T00:00:00Z")
        val wrong = mutableListOf<Instant>()
        var checked = 0
        var previous: HijriMonth? = null
        while (conjunction < end) {
            val month = HijriMonth.of(conjunction)
            if (month.ordinal + 1 != ummAlQura(conjunction + 14.days)) wrong += conjunction
            // The months follow one another without a skip or a repeat.
            previous?.let { assertEquals((it.ordinal + 1) % HijriMonth.entries.size, month.ordinal, "at $conjunction") }
            previous = month
            checked++
            conjunction = sky.nextNewMoon(conjunction + 1.days)
        }
        println("month names: $checked months from 1900 to 2076 checked, ${wrong.size} differ")
        assertTrue(checked > 2180, "months checked: $checked")
        assertTrue(wrong.isEmpty(), wrong.take(SHOWN).joinToString())
    }

    /**
     * The month of the Islamic calendar a night is in is still known, from the conjunction its month follows, and
     * is the published one at every place. It is no longer the name the app shows: by the owner's word of 24
     * December 2026 a month is named by its order in the year (`FullMoonCountTest`), and a night and its month
     * agree on that name.
     */
    @Test
    fun a_nights_conjunction_gives_the_published_month_at_every_place() {
        val wrong = mutableListOf<String>()
        var checked = 0
        (Reference.SITES - "TROMSO").forEach { (name, place) ->
            var at = Instant.parse("2024-01-01T12:00:00Z")
            repeat(MONTHS) {
                val month = checkNotNull(sky.lunarMonth(place, at))
                val middle = month.nights[14].began + 6.hours
                val night = checkNotNull(sky.lunarNight(place, middle))
                val published = ummAlQura(middle)
                // The same conjunction found twice can differ by a hair, so the two are compared by the month
                // each gives, not by their moments.
                val ofNight = HijriMonth.of(night.conjunction)
                val ofMonth = HijriMonth.of(month.conjunction)
                if (ofNight.ordinal + 1 != published || ofMonth != ofNight) wrong += "$name $middle"
                if (night.month != month.month) wrong += "$name $middle: the night and its month disagree"
                checked++
                at = month.ends + 12.hours
            }
        }
        println("month names: $checked months at four places from 2024 on, ${wrong.size} differ")
        assertTrue(wrong.isEmpty(), wrong.take(SHOWN).joinToString())
    }

    private companion object {
        const val MONTHS = 60
        const val SHOWN = 10
    }
}
