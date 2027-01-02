package app.albayt.feature.clip

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.albayt.core.designsystem.clip.ClipCaptions
import app.albayt.core.domain.ClipContent
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.AppLanguage
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.ClipDesign
import app.albayt.core.model.ClipFollow
import app.albayt.core.model.ClipShape
import app.albayt.core.ui.Plural
import app.albayt.core.ui.pluralString
import app.albayt.feature.clip.resources.Res
import app.albayt.feature.clip.resources.clip_door
import app.albayt.feature.clip.resources.clip_follow_ayahs
import app.albayt.feature.clip.resources.clip_follow_words
import app.albayt.feature.clip.resources.clip_lamp
import app.albayt.feature.clip.resources.clip_light
import app.albayt.feature.clip.resources.clip_minute
import app.albayt.feature.clip.resources.clip_minutes_and_seconds
import app.albayt.feature.clip.resources.clip_minutes_few
import app.albayt.feature.clip.resources.clip_minutes_many
import app.albayt.feature.clip.resources.clip_minutes_two
import app.albayt.feature.clip.resources.clip_night
import app.albayt.feature.clip.resources.clip_on_it_house
import app.albayt.feature.clip.resources.clip_on_it_part
import app.albayt.feature.clip.resources.clip_on_it_surah
import app.albayt.feature.clip.resources.clip_on_it_voice
import app.albayt.feature.clip.resources.clip_page
import app.albayt.feature.clip.resources.clip_paper
import app.albayt.feature.clip.resources.clip_second
import app.albayt.feature.clip.resources.clip_seconds_few
import app.albayt.feature.clip.resources.clip_seconds_many
import app.albayt.feature.clip.resources.clip_seconds_two
import app.albayt.feature.clip.resources.clip_size
import app.albayt.feature.clip.resources.clip_square
import app.albayt.feature.clip.resources.clip_tall
import app.albayt.feature.clip.resources.clip_wide
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The app's formatter, in the app's language. */
@Composable
internal fun formatter(): AppFormatter {
    val language = LocalAppLanguage.current
    return remember(language) { AppFormatter(language) }
}

/** What is on the picture itself is in Arabic in every language of the app, as what is printed on a page is. */
private val OnIt = AppFormatter(AppLanguage.Arabic)

@Composable
internal fun ClipContent.captions(): ClipCaptions {
    val run = score.run
    return ClipCaptions(
        place = OnIt.reference(surah.name, run.from, run.to),
        voice = stringResource(Res.string.clip_on_it_voice),
        house = stringResource(Res.string.clip_on_it_house),
        surah = stringResource(Res.string.clip_on_it_surah, surah.name),
        parts = places.mapValues { (_, place) ->
            stringResource(Res.string.clip_on_it_part, OnIt.digits(place.juz), OnIt.digits(place.hizb))
        },
    )
}

/** «٩ ثوانٍ», «دقيقة و١٢ ثانية»: to the nearest second, and never none. */
@Composable
internal fun lengthOf(ms: Long, format: AppFormatter): String {
    val all = ((ms + HALF_A_SECOND) / SECOND).toInt().coerceAtLeast(1)
    val minutes = all / MINUTE
    val seconds = all % MINUTE
    return when {
        minutes == 0 -> pluralString(Seconds, seconds, format.digits(seconds))
        seconds == 0 -> pluralString(Minutes, minutes, format.digits(minutes))
        else -> stringResource(
            Res.string.clip_minutes_and_seconds,
            pluralString(Minutes, minutes, format.digits(minutes)),
            pluralString(Seconds, seconds, format.digits(seconds)),
        )
    }
}

/** «١٫٨ م.ب». What is less than a tenth of one is a tenth: a file is never nothing. */
@Composable
internal fun sizeOf(bytes: Long, format: AppFormatter): String =
    stringResource(Res.string.clip_size, format.megabytes(bytes.coerceAtLeast(LEAST)))

internal fun ClipDesign.words(): StringResource = when (this) {
    ClipDesign.Night -> Res.string.clip_night
    ClipDesign.Paper -> Res.string.clip_paper
    ClipDesign.Light -> Res.string.clip_light
    ClipDesign.Lamp -> Res.string.clip_lamp
    ClipDesign.Door -> Res.string.clip_door
    ClipDesign.Page -> Res.string.clip_page
}

internal fun ClipShape.words(): StringResource = when (this) {
    ClipShape.Tall -> Res.string.clip_tall
    ClipShape.Square -> Res.string.clip_square
    ClipShape.Wide -> Res.string.clip_wide
}

internal fun ClipFollow.words(): StringResource = when (this) {
    ClipFollow.Words -> Res.string.clip_follow_words
    ClipFollow.Ayahs -> Res.string.clip_follow_ayahs
}

private val Seconds = Plural(
    zero = Res.string.clip_seconds_many,
    one = Res.string.clip_second,
    two = Res.string.clip_seconds_two,
    few = Res.string.clip_seconds_few,
    many = Res.string.clip_seconds_many,
    other = Res.string.clip_seconds_many,
)

private val Minutes = Plural(
    zero = Res.string.clip_minutes_many,
    one = Res.string.clip_minute,
    two = Res.string.clip_minutes_two,
    few = Res.string.clip_minutes_few,
    many = Res.string.clip_minutes_many,
    other = Res.string.clip_minutes_many,
)

private const val SECOND = 1000
private const val HALF_A_SECOND = 500
private const val MINUTE = 60
private const val LEAST = 105_000L
