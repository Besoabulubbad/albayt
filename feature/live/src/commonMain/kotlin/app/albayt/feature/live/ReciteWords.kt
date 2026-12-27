package app.albayt.feature.live

import androidx.compose.runtime.Composable
import app.albayt.core.domain.PlaceInMushaf
import app.albayt.core.domain.PortionInMushaf
import app.albayt.core.live.Portion
import app.albayt.core.localization.AppFormatter
import app.albayt.core.ui.Plural
import app.albayt.core.ui.pluralString
import app.albayt.feature.live.resources.Res
import app.albayt.feature.live.resources.recite_ayahs_few
import app.albayt.feature.live.resources.recite_ayahs_many
import app.albayt.feature.live.resources.recite_ayahs_one
import app.albayt.feature.live.resources.recite_ayahs_two
import app.albayt.feature.live.resources.recite_ayahs_zero
import app.albayt.feature.live.resources.recite_from_to
import app.albayt.feature.live.resources.recite_hizb
import app.albayt.feature.live.resources.recite_juz
import app.albayt.feature.live.resources.recite_minutes_few
import app.albayt.feature.live.resources.recite_minutes_many
import app.albayt.feature.live.resources.recite_minutes_one
import app.albayt.feature.live.resources.recite_minutes_two
import app.albayt.feature.live.resources.recite_minutes_zero
import app.albayt.feature.live.resources.recite_surah
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration

// The lines of the reciter's page that are put together from parts. Every number goes through the app's formatter,
// and no line follows a person's gender.

/** «البقرة ١٥٢». */
internal fun placeWords(place: PlaceInMushaf, format: AppFormatter): String =
    format.reference(place.surahName, place.key.ayah)

/**
 * What is recited, as S2 and S7 write it: «الحزب ٣ ، البقرة ١٤٢ إلى ٢٠٢». The second surah is named only where it is
 * another; a surah whole is its name alone, and a range its two ends alone.
 */
@Composable
internal fun portionWords(portion: PortionInMushaf, format: AppFormatter): String {
    val to = if (portion.to.key.surah == portion.from.key.surah) {
        format.digits(portion.to.key.ayah)
    } else {
        placeWords(portion.to, format)
    }
    val ends = stringResource(Res.string.recite_from_to, placeWords(portion.from, format), to)
    return when (val announced = portion.portion) {
        is Portion.Hizb -> format.parts(stringResource(Res.string.recite_hizb, format.digits(announced.number)), ends)
        is Portion.Juz -> format.parts(stringResource(Res.string.recite_juz, format.digits(announced.number)), ends)
        is Portion.Surah -> stringResource(Res.string.recite_surah, portion.from.surahName)
        is Portion.Range -> ends
    }
}

/** «٠٠:١٢:٤٠»: how long the live has been on air. */
internal fun clockWords(onAirFor: Duration, format: AppFormatter): String =
    onAirFor.toComponents { hours, minutes, seconds, _ ->
        listOf(hours, minutes.toLong(), seconds.toLong()).joinToString(":") { part ->
            if (part < TWO_DIGITS) "${format.digits(0)}${format.digits(part)}" else format.digits(part)
        }
    }

/** «٤٢ دقيقة»: how long the live lasted, in whole minutes. */
@Composable
internal fun lastedWords(lasted: Duration, format: AppFormatter): String {
    val minutes = lasted.inWholeMinutes.toInt()
    return pluralString(MINUTES, minutes, format.digits(minutes))
}

private const val TWO_DIGITS = 10

private val MINUTES = Plural(
    zero = Res.string.recite_minutes_zero,
    one = Res.string.recite_minutes_one,
    two = Res.string.recite_minutes_two,
    few = Res.string.recite_minutes_few,
    many = Res.string.recite_minutes_many,
    other = Res.string.recite_minutes_many,
)

/** «آية واحدة»، «آيتان»، «٧ آيات»، «٣٠ آية», as the reader says how many ayahs a surah has. */
internal val AYAHS = Plural(
    zero = Res.string.recite_ayahs_zero,
    one = Res.string.recite_ayahs_one,
    two = Res.string.recite_ayahs_two,
    few = Res.string.recite_ayahs_few,
    many = Res.string.recite_ayahs_many,
    other = Res.string.recite_ayahs_many,
)
