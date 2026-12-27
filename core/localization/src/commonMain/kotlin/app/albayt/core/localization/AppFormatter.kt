package app.albayt.core.localization

/**
 * Every number, range, list and verse reference shown in the UI goes through here, in the UI [language]
 * (docs/guides/copy-and-accessibility.md §2; ADR 0014). Arabic: Arabic-Indic digits, «٬» thousands, «،» between parts,
 * «سورة البقرة ١٧٢». English (later): Western digits, ",", "Al-Baqarah 172". Surah names come from the content data in
 * the right language; this class only formats.
 */
class AppFormatter(val language: AppLanguage) {

    /** Digits only, no grouping: page numbers, ayah numbers, years. */
    fun digits(value: Long): String = localiseDigits(value.toString())

    fun digits(value: Int): String = digits(value.toLong())

    /** A count or amount with thousands grouping: «١٢٬٣٤٥» / "12,345". */
    fun number(value: Long): String {
        val negative = value < 0
        val grouped = kotlin.math.abs(value).toString().reversed().chunked(GROUP).joinToString(thousands).reversed()
        return (if (negative) "-" else "") + localiseDigits(grouped)
    }

    fun number(value: Int): String = number(value.toLong())

    /** A number with one decimal, given in tenths: 14 is «١٫٤» / "1.4". */
    fun tenths(value: Long): String =
        digits(value / TENTHS) + (if (language == AppLanguage.Arabic) ARABIC_DECIMAL else ".") + digits(value % TENTHS)

    /** A version's name, as people read it: «١٫١٫٠» / "1.1.0" (design v10 U1, «الإصدار ١٫١»). */
    fun version(name: String): String = when (language) {
        AppLanguage.Arabic -> localiseDigits(name).replace(".", ARABIC_DECIMAL)
        AppLanguage.English -> name
    }

    /** A file's size in megabytes, to one decimal below ten: «٨٫٤» / "8.4", «٢٤» / "24" (design v10 U4, «٢٤ م.ب»). */
    fun megabytes(bytes: Long): String {
        val tenths = (bytes * TENTHS + MEGABYTE / 2) / MEGABYTE
        return if (tenths < TENTHS * TENTHS) tenths(tenths) else digits((tenths + TENTHS / 2) / TENTHS)
    }

    /** An hour of the day as people say it, on twelve hours: «٩:٤١ ص», «٤:٤٩ م». */
    fun clock(hour: Int, minute: Int): String = "${hour(hour, minute)} ${if (hour < HALF_DAY) morning else evening}"

    /** The same with no half of the day, where nobody can mistake it: when a message of a live was written, «٨:٢٤». */
    fun hour(hour: Int, minute: Int): String {
        val twelve = (hour % HALF_DAY).let { if (it == 0) HALF_DAY else it }
        return "${digits(twelve)}:${digits(minute).padStart(2, digits(0).single())}"
    }

    /** A range with an en dash and no spaces: «١٤٣–١٤٤» / "143–144". */
    fun range(from: Int, to: Int): String = "${digits(from)}$EN_DASH${digits(to)}"

    /** Parts of one meta line: «تلاوة ، يوتيوب» / "Recitation, YouTube" (design v8: « ، », never «·»). */
    fun parts(vararg parts: String): String = parts.joinToString(listSeparator)

    /** [parts] for a list («في بابين: الصبر ، الشكر»). */
    fun parts(parts: List<String>): String = parts.joinToString(listSeparator)

    /** «البقرة ١٧٢» / "Al-Baqarah 172": the short reference (cards, chips). */
    fun reference(surahName: String, ayah: Int): String = "$surahName ${digits(ayah)}"

    /** «البقرة ١٤٣–١٤٤»: a reference to consecutive ayahs. */
    fun reference(surahName: String, fromAyah: Int, toAyah: Int): String =
        if (fromAyah == toAyah) reference(surahName, fromAyah) else "$surahName ${range(fromAyah, toAyah)}"

    /** «سورة البقرة ١٧٢»: the full reference under a verse card. */
    fun fullReference(surahName: String, ayah: Int): String = "$surahPrefix $surahName ${digits(ayah)}".trimStart()

    /** A whole percentage: «٩٥٪» / "95%". */
    fun percent(value: Int): String = when (language) {
        AppLanguage.Arabic -> "${digits(value)}$ARABIC_PERCENT"
        AppLanguage.English -> "${digits(value)}%"
    }

    /**
     * Wraps text of the other direction in Unicode isolates (FSI … PDI), so an inserted value never reorders the
     * sentence around it, e.g. an English name inside Arabic copy.
     */
    fun isolate(text: String): String = "$FSI$text$PDI"

    private val thousands: String
        get() = if (language == AppLanguage.Arabic) ARABIC_THOUSANDS else ","

    private val listSeparator: String
        get() = if (language == AppLanguage.Arabic) " ${ARABIC_COMMA} " else ", "

    private val surahPrefix: String
        get() = if (language == AppLanguage.Arabic) ARABIC_SURAH else ""

    private val morning: String
        get() = if (language == AppLanguage.Arabic) ARABIC_MORNING else "am"

    private val evening: String
        get() = if (language == AppLanguage.Arabic) ARABIC_EVENING else "pm"

    private fun localiseDigits(text: String): String = when (language) {
        AppLanguage.Arabic -> buildString(text.length) {
            text.forEach { c -> append(if (c in '0'..'9') ARABIC_INDIC_ZERO + (c - '0') else c) }
        }
        AppLanguage.English -> text
    }

    private companion object {
        const val GROUP = 3
        const val TENTHS = 10
        const val ARABIC_DECIMAL = "٫"
        private const val MEGABYTE = 1024L * 1024
        const val EN_DASH = '–'
        const val ARABIC_INDIC_ZERO = '٠'
        const val ARABIC_THOUSANDS = "٬"
        const val ARABIC_COMMA = '،'
        const val ARABIC_PERCENT = '٪'
        const val ARABIC_SURAH = "سورة"
        const val ARABIC_MORNING = "ص"
        const val ARABIC_EVENING = "م"
        const val HALF_DAY = 12
        const val FSI = '⁨'
        const val PDI = '⁩'
    }
}
