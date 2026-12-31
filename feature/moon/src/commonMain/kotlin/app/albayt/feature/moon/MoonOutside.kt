package app.albayt.feature.moon

import app.albayt.core.domain.MoonTonight
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.spokenLanguage
import app.albayt.feature.moon.resources.Res
import app.albayt.feature.moon.resources.moon_lit
import app.albayt.feature.moon.resources.moon_night
import app.albayt.feature.moon.resources.moon_night_number
import app.albayt.feature.moon.resources.moon_night_rises
import app.albayt.feature.moon.resources.moon_night_sets
import app.albayt.feature.moon.resources.moon_outside_choose_city
import app.albayt.feature.moon.resources.moon_outside_title
import org.jetbrains.compose.resources.getString
import kotlin.math.roundToLong

/**
 * Tonight's moon as the widgets of the home screen say it (design v10 G1, G2), in the words of the moon page.
 *
 * @property night «الليلة ١٥»; null with no city, or where a night has no beginning.
 * @property nightOfMonth «الليلة ١٥ من رجب»; null as [night] is.
 * @property phase «بدر».
 * @property phaseAndNext «بدر ، يشرق ٤:٤٩ م», or «يغرب» when it is already up; the phase alone where neither is known.
 * @property lit «مضيء ٩٩٫٧٪».
 * @property phaseAndLit «بدر ، مضيء ٩٩٫٧٪».
 * @property riseAndSet «يشرق ٤:٤٩ م ، يغرب ٧:٥٨ ص»; with no city, where to choose one.
 */
data class MoonOutside(
    val title: String,
    val night: String?,
    val nightOfMonth: String?,
    val phase: String,
    val phaseAndNext: String,
    val lit: String,
    val phaseAndLit: String,
    val riseAndSet: String?,
)

/** Says [moon] in the words above. */
suspend fun moonOutside(moon: MoonTonight): MoonOutside {
    val format = AppFormatter(spokenLanguage())
    val sky = moon.sky
    val number = sky?.night?.number?.let(format::digits)
    val phase = getString(phaseName(moon.phase))
    val rises = sky?.rise?.let { getString(Res.string.moon_night_rises, format.time(it.time, sky.zone)) }
    val sets = sky?.set?.let { getString(Res.string.moon_night_sets, format.time(it.time, sky.zone)) }
    val lit = getString(Res.string.moon_lit, format.tenths((moon.litFraction * PER_MILLE).roundToLong()))
    val next = if (sky?.up == true) sets else rises
    return MoonOutside(
        title = getString(Res.string.moon_outside_title),
        night = number?.let { getString(Res.string.moon_night_number, it) },
        nightOfMonth = number?.let { getString(Res.string.moon_night, it, getString(monthName(sky.night!!))) },
        phase = phase,
        phaseAndNext = format.parts(listOfNotNull(phase, next)),
        lit = lit,
        phaseAndLit = format.parts(phase, lit),
        riseAndSet = if (sky == null) {
            getString(Res.string.moon_outside_choose_city)
        } else {
            listOfNotNull(rises, sets).takeIf { it.isNotEmpty() }?.let(format::parts)
        },
    )
}

private const val PER_MILLE = 1_000
