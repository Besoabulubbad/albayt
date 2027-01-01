package app.albayt.app.shared.outside

import app.albayt.core.data.PreferencesRepository
import app.albayt.core.designsystem.widget.WidgetColour
import app.albayt.core.designsystem.widget.WidgetLook
import app.albayt.core.designsystem.widget.WidgetText

/**
 * How a person wants one widget of their home screen (ADR 0066): its [look], and whether it shows its [extra] part:
 * «تلاوة اليوم» on قُرآن's, and the stars on the moon's. The radio's has none.
 */
internal data class WidgetChoice(val look: WidgetLook = WidgetLook(), val extra: Boolean = true) {

    fun written(): String = listOf(look.colour.name, look.clear, look.text.name, extra).joinToString(PART)

    companion object {
        private const val PART = ","
        private const val PARTS = 4
        private const val WHOLE = 100

        /** What [written] wrote, each part that cannot be read being as it is at first. */
        fun read(kept: String?): WidgetChoice {
            val parts = kept.orEmpty().split(PART)
            if (parts.size != PARTS) return WidgetChoice()
            val (colour, clear, text) = parts
            return WidgetChoice(
                WidgetLook(
                    colour = WidgetColour.entries.firstOrNull { it.name == colour } ?: WidgetColour.Phone,
                    clear = clear.toIntOrNull()?.takeIf { it in 0..WHOLE } ?: 0,
                    text = WidgetText.entries.firstOrNull { it.name == text } ?: WidgetText.AsPhone,
                ),
                extra = parts.last() != false.toString(),
            )
        }
    }
}

/** Keeps each widget's [WidgetChoice] on this device, by the number Android knows the widget by. */
internal class WidgetChoices(private val preferences: PreferencesRepository) {

    suspend fun of(id: Int): WidgetChoice = WidgetChoice.read(preferences.get(key(id)))

    suspend fun keep(id: Int, choice: WidgetChoice) = preferences.put(key(id), choice.written())

    /** The widget left the home screen. */
    suspend fun forget(id: Int) = preferences.remove(key(id))

    /** After a move to another phone the same widget has another number. */
    suspend fun moved(from: List<Int>, to: List<Int>) {
        val choices = from.map { of(it) }
        from.forEach { forget(it) }
        to.zip(choices).forEach { (id, choice) -> keep(id, choice) }
    }

    private fun key(id: Int) = "widget.$id"
}
