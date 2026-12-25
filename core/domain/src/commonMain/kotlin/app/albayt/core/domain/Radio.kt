package app.albayt.core.domain

import app.albayt.core.audio.SurahNames
import app.albayt.core.audio.radio.RadioPlayer
import app.albayt.core.model.RadioState
import kotlinx.coroutines.flow.StateFlow

/**
 * The radio for the screens (design v10 R1, W2c, the dock), as [Listening] is for the recitation: one station, joined
 * where it is on air, or stopped. There is no pause, no seeking and no speed (brief §6.2).
 *
 * Starting it stops a recitation that plays, and a recitation that starts stops it (ADR 0038, "One sound"); what
 * was stopped does not come back by itself.
 *
 * It is in no Koin module yet: nothing gives a station its table and the start of its loop (the stage's map,
 * version 6), so no screen can reach it.
 */
class Radio(private val player: RadioPlayer, private val names: SurahNames) {

    /** Off, loading, playing with the surah on air and the one after it, failed, or without a connection. */
    val state: StateFlow<RadioState> = player.state

    /** Joins [station], named by its own code, at the present. Asked for while it plays, it joins the present again. */
    fun play(station: String) = player.start(station)

    fun stop() = player.stop()

    /** «الكهف» for the line that says what is on air. */
    suspend fun surahName(surah: Int): String? = names.of(surah)
}
