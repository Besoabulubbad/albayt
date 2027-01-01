package app.albayt.core.domain

import app.albayt.core.data.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** A wallpaper of the app's that was put up: its [id], the [place] it was put at, and the phone's [number] for it. */
data class PutWallpaper(val id: String, val place: String, val number: Int)

/**
 * The last of the app's wallpapers that was put up, kept on this device so that the shelf can mark it (P1). Whether it
 * is still up is the phone's to say, by its number: a person changes a wallpaper in other ways too.
 */
class ChosenWallpaper(private val preferences: PreferencesRepository) {

    val last: Flow<PutWallpaper?> = preferences.observe(KEY).map { kept ->
        val parts = kept.orEmpty().split(PART)
        val number = parts.last().toIntOrNull()
        if (parts.size == PARTS && number != null) PutWallpaper(parts[0], parts[1], number) else null
    }

    suspend fun keep(put: PutWallpaper) =
        preferences.put(KEY, listOf(put.id, put.place, put.number).joinToString(PART))

    private companion object {
        const val KEY = "wallpaper.put"
        const val PART = ","
        const val PARTS = 3
    }
}
