package app.albayt.core.domain

import app.albayt.core.audio.RecitationPlayer
import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PlaybackState
import app.albayt.core.quran.QuranReader
import kotlinx.coroutines.flow.StateFlow

/**
 * Listening for the screens (design v8 MushafPlay, ADR 0007, 0024): the one recitation playing in the app, and where
 * the ayah being recited is in the Mushaf, so the reader can turn to it.
 */
class Listening(private val player: RecitationPlayer, private val quran: QuranReader) {

    val state: StateFlow<PlaybackState> = player.state

    /** «استمع»: this ayah. */
    fun listen(key: AyahKey) = player.playAyah(key)

    /** From this ayah onwards (play with one ayah selected), as far as «استمع حتى» says ([ListeningSettings]). */
    fun listenFrom(key: AyahKey) = player.playFrom(key)

    /** Exactly the selected ayahs, [from] to [to], then stop. */
    fun listenRange(from: AyahKey, to: AyahKey) = player.playRange(from, to)

    fun playPause() = if (player.state.value.playing) player.pause() else player.resume()

    fun skip(forward: Boolean) = player.skip(forward)

    fun cycleRepeat() = player.cycleRepeat()

    /** The next speed in [SPEEDS]: 1 → 1.25 → 1.5 → 0.75 → 1. */
    fun nextSpeed() {
        val now = SPEEDS.indexOf(player.state.value.speed).coerceAtLeast(0)
        player.setSpeed(SPEEDS[(now + 1) % SPEEDS.size])
    }

    fun stop() = player.stop()

    /** The Mushaf page [key] is on, to follow the recitation. */
    suspend fun pageOf(key: AyahKey): Int? = (quran.position(key) as? AppResult.Success)?.value?.page

    /** «البقرة» for the mini player's title. */
    suspend fun surahName(surah: Int): String? =
        (quran.surahs() as? AppResult.Success)?.value?.firstOrNull { it.number == surah }?.name

    companion object {
        val SPEEDS: List<Float> = listOf(1f, 1.25f, 1.5f, 0.75f)
    }
}
