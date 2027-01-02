package app.albayt.core.model

/**
 * Where the Mushaf's parts end, read from its own data and nothing else: the surahs with their lengths, and the 60
 * hizbs with the ayahs where their quarters start. A part ends at the ayah before the next part starts.
 */
class MushafParts(surahs: List<Surah>, private val hizbs: List<Hizb>) {

    private val lengths: Map<Int, Int> = surahs.associate { it.number to it.ayahCount }
    private val quarters: List<AyahKey> = hizbs.flatMap { it.quarters }

    init {
        require(surahs.isNotEmpty() && hizbs.isNotEmpty()) { "The Mushaf's parts need its surahs and its hizbs" }
    }

    /** The Mushaf's last ayah. */
    val last: AyahKey = surahs.last().let { AyahKey(it.number, it.ayahCount) }

    /** Whether [key] is an ayah of the Mushaf. */
    operator fun contains(key: AyahKey): Boolean = lengths[key.surah]?.let { key.ayah <= it } == true

    /** The last ayah of [key]'s surah. */
    fun surahEnd(key: AyahKey): AyahKey = AyahKey(key.surah, lengths.getValue(key.surah))

    /** The last ayah of the hizb [key] is in. */
    fun hizbEnd(key: AyahKey): AyahKey = hizbs.last { it.start <= key }.end

    /** The last ayah of the quarter of a hizb [key] is in. */
    fun quarterEnd(key: AyahKey): AyahKey =
        quarters.getOrNull(quarters.indexOfLast { it <= key } + 1)?.let(::before) ?: last

    /** The last ayah a recitation at [from] recites under [until]. */
    fun end(until: ListenUntil, from: AyahKey): AyahKey = when (until) {
        ListenUntil.WholeQuran -> last
        ListenUntil.SurahEnd -> surahEnd(from)
        ListenUntil.HizbEnd -> hizbEnd(from)
        ListenUntil.QuarterEnd -> quarterEnd(from)
        is ListenUntil.Ayah -> until.key
    }

    /** The ayah before [key]: the one before it in its surah, or the last of the surah before. */
    private fun before(key: AyahKey): AyahKey =
        if (key.ayah > 1) AyahKey(key.surah, key.ayah - 1) else surahEnd(AyahKey(key.surah - 1, 1))
}
