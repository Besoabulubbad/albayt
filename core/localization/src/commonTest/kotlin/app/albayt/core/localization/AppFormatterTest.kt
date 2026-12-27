package app.albayt.core.localization

import kotlin.test.Test
import kotlin.test.assertEquals

/** The formats docs/guides/copy-and-accessibility.md §2 names, in Arabic, and their English counterparts (ADR 0014). */
class AppFormatterTest {

    private val ar = AppFormatter(AppLanguage.Arabic)
    private val en = AppFormatter(AppLanguage.English)

    @Test
    fun `digits_are_Arabic_Indic_in_Arabic_and_Western_in_English`() {
        assertEquals("١٧٢", ar.digits(172))
        assertEquals("٠", ar.digits(0))
        assertEquals("172", en.digits(172))
    }

    @Test
    fun `numbers_group_thousands`() {
        assertEquals("١٢٬٣٤٥", ar.number(12_345))
        assertEquals("٣٥٦٬٧٣٨", ar.number(356_738))
        assertEquals("999", en.number(999))
        assertEquals("1,000,000", en.number(1_000_000))
        assertEquals("-1,200", en.number(-1_200))
    }

    @Test
    fun `ranges_use_an_en_dash_with_no_spaces`() {
        assertEquals("١٤٣–١٤٤", ar.range(143, 144))
        assertEquals("143–144", en.range(143, 144))
    }

    @Test
    fun `parts_are_separated_by_the_Arabic_comma_and_never_a_middle_dot`() {
        assertEquals("تلاوة ، يوتيوب", ar.parts("تلاوة", "يوتيوب"))
        assertEquals("Recitation, YouTube", en.parts("Recitation", "YouTube"))
    }

    @Test
    fun `verse_references`() {
        assertEquals("البقرة ١٧٢", ar.reference("البقرة", 172))
        assertEquals("البقرة ١٤٣–١٤٤", ar.reference("البقرة", 143, 144))
        assertEquals("البقرة ١٧٢", ar.reference("البقرة", 172, 172))
        assertEquals("سورة البقرة ١٧٢", ar.fullReference("البقرة", 172))
        assertEquals("Al-Baqarah 172", en.fullReference("Al-Baqarah", 172))
    }

    @Test
    fun `percent_uses_the_Arabic_percent_sign_in_Arabic`() {
        assertEquals("٩٥٪", ar.percent(95))
        assertEquals("95%", en.percent(95))
    }

    @Test
    fun `a_version_reads_in_the_languages_digits_and_decimal_mark`() {
        assertEquals("٠٫١٫١", ar.version("0.1.1"))
        assertEquals("١٫١", ar.version("1.1"))
        assertEquals("0.1.1", en.version("0.1.1"))
    }

    @Test
    fun `megabytes_have_one_decimal_below_ten_and_none_from_ten_up`() {
        assertEquals("٨٫٤", ar.megabytes(8_812_345))
        assertEquals("٠٫١", ar.megabytes(100_000))
        assertEquals("٢٤", ar.megabytes(25_165_824))
        assertEquals("١٠", ar.megabytes(10_460_000))
        assertEquals("8.4", en.megabytes(8_812_345))
    }

    @Test
    fun `an_hour_of_the_day_is_said_on_twelve_hours_with_its_half`() {
        assertEquals("٩:٤١ ص", ar.clock(9, 41))
        assertEquals("٤:٤٩ م", ar.clock(16, 49))
        assertEquals("١٢:٠٥ ص", ar.clock(0, 5))
        assertEquals("١٢:٠٠ م", ar.clock(12, 0))
        assertEquals(listOf("٨:٢٤", "١٢:٠٥"), listOf(ar.hour(20, 24), ar.hour(0, 5)))
        assertEquals("١١:٥٩ م", ar.clock(23, 59))
        assertEquals("9:41 am", en.clock(9, 41))
    }

    @Test
    fun `isolate_wraps_text_in_first_strong_isolates`() {
        assertEquals("⁨Quran Foundation⁩", ar.isolate("Quran Foundation"))
    }
}
