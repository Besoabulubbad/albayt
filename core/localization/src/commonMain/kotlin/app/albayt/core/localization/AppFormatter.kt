package app.albayt.core.localization

/**
 * Every number, range, list and verse reference shown in the UI goes through here, in the UI [language]
 * (docs/guides/copy-and-accessibility.md §2; ADR 0014). Arabic: Arabic-Indic digits, «٬» thousands, «،» between parts,
 * «سورة البقرة ١٧٢». English (later): Western digits, ",", "Al-Baqara 172".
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
    fun clock(hour: Int, minute: Int): String =
        "${hour(hour, minute)}$beforeHalfOfDay${if (hour < HALF_DAY) morning else evening}"

    /** The same with no half of the day, where nobody can mistake it: when a message of a live was written, «٨:٢٤». */
    fun hour(hour: Int, minute: Int): String {
        val twelve = (hour % HALF_DAY).let { if (it == 0) HALF_DAY else it }
        return "${digits(twelve)}:${digits(minute).padStart(2, digits(0).single())}"
    }

    /** A range with an en dash and no spaces: «١٤٣–١٤٤» / "143–144". */
    fun range(from: Int, to: Int): String = "${digits(from)}$EN_DASH${digits(to)}"

    /**
     * Parts of one meta line: «تلاوة ، يوتيوب» / "Recitation, video" (design v8: « ، », never «·»). In English
     * every part after the first is said [within] the line; a name among them (a person's, a city's) is [isolate]d.
     */
    fun parts(vararg parts: String): String = parts(parts.asList())

    /** [parts] for a list («في بابين: الصبر ، الشكر»). */
    fun parts(parts: List<String>): String =
        parts.mapIndexed { index, part -> if (index == 0) part else within(part) }.joinToString(listSeparator)

    /** What is read out in one breath, each piece just as it is written: people's own words may be among them. */
    fun heard(pieces: List<String>): String = pieces.joinToString(listSeparator)

    /**
     * A surah by its [name], which is the Arabic one wherever the app carries it: «البقرة» / "Al-Baqara". It is asked
     * for where a name is shown, never where it is read, so that the data stays one and a choice of language is
     * followed at once. What is printed on the Mushaf's page keeps the Arabic name.
     */
    fun surah(name: String): String = if (language == AppLanguage.Arabic) name else SurahsInLatin[name] ?: name

    /** A question subject's name, or its line, where it is shown to be chosen or counted; as it is kept in Arabic. */
    fun subject(words: String): String =
        if (language == AppLanguage.Arabic) words else SubjectsInEnglish[words] ?: words

    /** «البقرة ١٧٢» / "Al-Baqara 172": the short reference (cards, chips). */
    fun reference(surahName: String, ayah: Int): String = "${surah(surahName)} ${digits(ayah)}"

    /** «البقرة ١٤٣–١٤٤»: a reference to consecutive ayahs. */
    fun reference(surahName: String, fromAyah: Int, toAyah: Int): String =
        if (fromAyah == toAyah) reference(surahName, fromAyah) else "${surah(surahName)} ${range(fromAyah, toAyah)}"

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

    /** The half of the day never falls to a line of its own in English. Arabic keeps the space it was drawn with. */
    private val beforeHalfOfDay: Char
        get() = if (language == AppLanguage.Arabic) ' ' else NO_BREAK_SPACE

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
        const val ARABIC_MORNING = "ص"
        const val ARABIC_EVENING = "م"
        const val HALF_DAY = 12
        const val NO_BREAK_SPACE = '\u00A0'
        const val FSI = '⁨'
        const val PDI = '⁩'
    }
}
