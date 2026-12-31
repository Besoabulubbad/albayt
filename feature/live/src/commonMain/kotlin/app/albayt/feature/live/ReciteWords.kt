package app.albayt.feature.live

import androidx.compose.runtime.Composable
import app.albayt.core.domain.PlaceInMushaf
import app.albayt.core.domain.PortionInMushaf
import app.albayt.core.live.Portion
import app.albayt.core.localization.AppFormatter
import app.albayt.core.ui.Plural
import app.albayt.core.ui.pluralString
import app.albayt.feature.live.resources.Res
import app.albayt.feature.live.resources.live_person_unnamed
import app.albayt.feature.live.resources.recite_asking_few
import app.albayt.feature.live.resources.recite_asking_many
import app.albayt.feature.live.resources.recite_asking_one
import app.albayt.feature.live.resources.recite_asking_two
import app.albayt.feature.live.resources.recite_from_to
import app.albayt.feature.live.resources.recite_hizb
import app.albayt.feature.live.resources.recite_juz
import app.albayt.feature.live.resources.recite_minutes_few
import app.albayt.feature.live.resources.recite_minutes_many
import app.albayt.feature.live.resources.recite_minutes_one
import app.albayt.feature.live.resources.recite_minutes_two
import app.albayt.feature.live.resources.recite_minutes_zero
import app.albayt.feature.live.resources.recite_on_ayahs_few
import app.albayt.feature.live.resources.recite_on_ayahs_many
import app.albayt.feature.live.resources.recite_on_ayahs_one
import app.albayt.feature.live.resources.recite_on_ayahs_two
import app.albayt.feature.live.resources.recite_others_few
import app.albayt.feature.live.resources.recite_others_many
import app.albayt.feature.live.resources.recite_others_one
import app.albayt.feature.live.resources.recite_others_other
import app.albayt.feature.live.resources.recite_others_two
import app.albayt.feature.live.resources.recite_questions_few
import app.albayt.feature.live.resources.recite_questions_many
import app.albayt.feature.live.resources.recite_questions_one
import app.albayt.feature.live.resources.recite_questions_other
import app.albayt.feature.live.resources.recite_questions_two
import app.albayt.feature.live.resources.recite_surah
import app.albayt.feature.live.resources.recite_waited_few
import app.albayt.feature.live.resources.recite_waited_many
import app.albayt.feature.live.resources.recite_waited_one
import app.albayt.feature.live.resources.recite_waited_two
import app.albayt.feature.live.resources.recite_waited_zero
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
internal fun portionWords(portion: PortionInMushaf, format: AppFormatter): String =
    portionParts(portion, format).let { (what, ends) -> if (ends == null) what else format.parts(what, ends) }

/**
 * What is recited in two parts, as the row of «في البث» has them (L3c): «الحزب ٣» over «البقرة ١٤٢ إلى ٢٠٢». A surah
 * whole and a range are one part.
 */
@Composable
internal fun portionParts(portion: PortionInMushaf, format: AppFormatter): Pair<String, String?> {
    val to = if (portion.to.key.surah == portion.from.key.surah) {
        format.digits(portion.to.key.ayah)
    } else {
        placeWords(portion.to, format)
    }
    val ends = stringResource(Res.string.recite_from_to, placeWords(portion.from, format), to)
    return when (val announced = portion.portion) {
        is Portion.Hizb -> stringResource(Res.string.recite_hizb, format.digits(announced.number)) to ends
        is Portion.Juz -> stringResource(Res.string.recite_juz, format.digits(announced.number)) to ends
        is Portion.Surah -> stringResource(Res.string.recite_surah, format.surah(portion.from.surahName)) to null
        is Portion.Range -> ends to null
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

/** «منذ ٣ دقائق»: how long a request to join has waited. */
@Composable
internal fun waitedWords(minutes: Int, format: AppFormatter): String =
    pluralString(WAITED, minutes, format.number(minutes))

/** «٣ طلبات انضمام», as a screen reader hears the room's place. */
@Composable
internal fun requestsSaid(count: Int, format: AppFormatter): String = pluralString(ASKING, count, format.number(count))

/** A person who asks to join, by the name they chose. */
@Composable
internal fun nameOf(request: JoinRequest): String =
    request.name?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.live_person_unnamed)

/** «٣٤ سؤالًا», as a screen reader hears it. */
@Composable
internal fun questionsSaid(count: Int, format: AppFormatter): String =
    pluralString(QUESTIONS, count, format.number(count))

/** «وطلبان آخران»: how many wait beside the first (S5). */
@Composable
internal fun othersWait(count: Int, format: AppFormatter): String = pluralString(OTHERS, count, format.number(count))

/** «٣٤ على ٣ آيات» (S7). */
@Composable
internal fun onAyahsWords(questions: Questions, format: AppFormatter): String =
    pluralString(ON_AYAHS, questions.ayahs.size, format.number(questions.count), format.number(questions.ayahs.size))

private val WAITED = Plural(
    zero = Res.string.recite_waited_zero,
    one = Res.string.recite_waited_one,
    two = Res.string.recite_waited_two,
    few = Res.string.recite_waited_few,
    many = Res.string.recite_waited_many,
    other = Res.string.recite_waited_many,
)

private val ASKING = Plural(
    zero = Res.string.recite_asking_many,
    one = Res.string.recite_asking_one,
    two = Res.string.recite_asking_two,
    few = Res.string.recite_asking_few,
    many = Res.string.recite_asking_many,
    other = Res.string.recite_asking_many,
)

private val QUESTIONS = Plural(
    zero = Res.string.recite_questions_many,
    one = Res.string.recite_questions_one,
    two = Res.string.recite_questions_two,
    few = Res.string.recite_questions_few,
    many = Res.string.recite_questions_many,
    other = Res.string.recite_questions_other,
)

private val ON_AYAHS = Plural(
    zero = Res.string.recite_on_ayahs_many,
    one = Res.string.recite_on_ayahs_one,
    two = Res.string.recite_on_ayahs_two,
    few = Res.string.recite_on_ayahs_few,
    many = Res.string.recite_on_ayahs_many,
    other = Res.string.recite_on_ayahs_many,
)

private val OTHERS = Plural(
    zero = Res.string.recite_others_other,
    one = Res.string.recite_others_one,
    two = Res.string.recite_others_two,
    few = Res.string.recite_others_few,
    many = Res.string.recite_others_many,
    other = Res.string.recite_others_other,
)
