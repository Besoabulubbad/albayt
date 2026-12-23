package app.albayt.core.domain

import app.albayt.core.data.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlin.math.abs

/** «المظهر» in الإعدادات: as the phone, or always light or always dark. */
enum class Appearance { System, Light, Dark }

/** What الإعدادات changes in how the whole app looks (design v10 A3). */
data class Look(val appearance: Appearance = Appearance.System, val textScale: Float = TextSteps.first())

/**
 * The steps of «حجم الخط» (design v10 A3): 100, 115, 130, 150, 175 and 200%. The size in use is the phone's own scale
 * times the step, and the two together never pass 200%; the theme holds that limit.
 */
val TextSteps: List<Float> = listOf(1f, 1.15f, 1.3f, 1.5f, 1.75f, 2f)

/**
 * The app's own settings, kept on the device (design v10 A3): the appearance and the text size. They are never sent
 * anywhere.
 */
class AppSettings(private val preferences: PreferencesRepository) {

    val look: Flow<Look> = combine(preferences.observe(APPEARANCE), preferences.observe(TEXT_SCALE)) { mode, scale ->
        Look(
            appearance = Appearance.entries.firstOrNull { it.name == mode } ?: Appearance.System,
            textScale = step(scale?.toFloatOrNull()),
        )
    }

    suspend fun setAppearance(appearance: Appearance) = preferences.put(APPEARANCE, appearance.name)

    /** Keeps the step nearest to [scale], so a value that is not a step is never stored. */
    suspend fun setTextScale(scale: Float) = preferences.put(TEXT_SCALE, step(scale).toString())

    private fun step(scale: Float?): Float =
        if (scale == null) TextSteps.first() else TextSteps.minBy { abs(it - scale) }

    private companion object {
        const val APPEARANCE = "app.appearance"
        const val TEXT_SCALE = "app.textScale"
    }
}
