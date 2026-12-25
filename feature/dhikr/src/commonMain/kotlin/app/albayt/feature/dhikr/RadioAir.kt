package app.albayt.feature.dhikr

import app.albayt.core.domain.Radio
import app.albayt.core.model.RadioState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * The radio as the ذِكر page's card and the radio's own page show it (design v10 W2c, W2b, E3, R1): stopped, on its
 * way, on air with the surah's name and the next one's, without a connection, or failed. Never an ayah: the radio's
 * screens show nothing finer than the surah.
 */
sealed interface RadioAir {
    /** Nothing plays. */
    data object Stopped : RadioAir

    /** The wish to hear it holds and no sound comes yet: from the tap to the first sound, and whenever it waits. */
    data object Loading : RadioAir

    /**
     * It is heard. [surah] is the name of the surah on air («الكهف») and [next] of the one after it; either is null
     * when the bundled text cannot be read, and the line then says only that the radio is on air.
     */
    data class Playing(val surah: String?, val next: String?) : RadioAir

    /** The surah on air is not on the phone and could not be fetched for lack of a connection. Nothing plays. */
    data object NoConnection : RadioAir

    /** The radio's sound could not be had, and not for lack of a connection. Nothing plays. */
    data object Failed : RadioAir

    /** Whether the wish to hear it holds: the dial's button then stops it. */
    val active: Boolean get() = this is Loading || this is Playing
}

/** The radio's state for the screens, with the surahs named from the bundled text. */
internal fun Radio.air(): Flow<RadioAir> = state.map { state ->
    when (state) {
        RadioState.Off -> RadioAir.Stopped
        is RadioState.Loading -> RadioAir.Loading
        is RadioState.Playing -> RadioAir.Playing(surahName(state.onAir.surah), surahName(state.onAir.next))
        is RadioState.NoConnection -> RadioAir.NoConnection
        is RadioState.Failed -> RadioAir.Failed
    }
}.distinctUntilChanged()
