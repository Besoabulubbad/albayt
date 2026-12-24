package app.albayt.feature.moon

import app.albayt.core.domain.MoonMonth
import app.albayt.core.model.CompassPoint
import app.albayt.core.model.HijriMonth
import app.albayt.core.model.LunarNight
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.model.RoadStar
import app.albayt.core.model.StarGroup
import app.albayt.feature.moon.resources.Res
import app.albayt.feature.moon.resources.moon_direction_e
import app.albayt.feature.moon.resources.moon_direction_n
import app.albayt.feature.moon.resources.moon_direction_ne
import app.albayt.feature.moon.resources.moon_direction_nw
import app.albayt.feature.moon.resources.moon_direction_s
import app.albayt.feature.moon.resources.moon_direction_se
import app.albayt.feature.moon.resources.moon_direction_sw
import app.albayt.feature.moon.resources.moon_direction_w
import app.albayt.feature.moon.resources.moon_group_aquarius
import app.albayt.feature.moon.resources.moon_group_aries
import app.albayt.feature.moon.resources.moon_group_cancer
import app.albayt.feature.moon.resources.moon_group_capricornus
import app.albayt.feature.moon.resources.moon_group_gemini
import app.albayt.feature.moon.resources.moon_group_leo
import app.albayt.feature.moon.resources.moon_group_libra
import app.albayt.feature.moon.resources.moon_group_ophiuchus
import app.albayt.feature.moon.resources.moon_group_pisces
import app.albayt.feature.moon.resources.moon_group_sagittarius
import app.albayt.feature.moon.resources.moon_group_scorpius
import app.albayt.feature.moon.resources.moon_group_taurus
import app.albayt.feature.moon.resources.moon_group_virgo
import app.albayt.feature.moon.resources.moon_month_dhu_al_hijjah
import app.albayt.feature.moon.resources.moon_month_dhu_al_qadah
import app.albayt.feature.moon.resources.moon_month_jumada_al_akhira
import app.albayt.feature.moon.resources.moon_month_jumada_al_ula
import app.albayt.feature.moon.resources.moon_month_muharram
import app.albayt.feature.moon.resources.moon_month_rabi_al_awwal
import app.albayt.feature.moon.resources.moon_month_rabi_al_thani
import app.albayt.feature.moon.resources.moon_month_rajab
import app.albayt.feature.moon.resources.moon_month_ramadan
import app.albayt.feature.moon.resources.moon_month_safar
import app.albayt.feature.moon.resources.moon_month_shaban
import app.albayt.feature.moon.resources.moon_month_shawwal
import app.albayt.feature.moon.resources.moon_phase_first_quarter
import app.albayt.feature.moon.resources.moon_phase_full
import app.albayt.feature.moon.resources.moon_phase_last_quarter
import app.albayt.feature.moon.resources.moon_phase_new
import app.albayt.feature.moon.resources.moon_phase_waning_crescent
import app.albayt.feature.moon.resources.moon_phase_waning_gibbous
import app.albayt.feature.moon.resources.moon_phase_waxing_crescent
import app.albayt.feature.moon.resources.moon_phase_waxing_gibbous
import app.albayt.feature.moon.resources.moon_star_alcyone
import app.albayt.feature.moon.resources.moon_star_aldebaran
import app.albayt.feature.moon.resources.moon_star_alhena
import app.albayt.feature.moon.resources.moon_star_antares
import app.albayt.feature.moon.resources.moon_star_castor
import app.albayt.feature.moon.resources.moon_star_elnath
import app.albayt.feature.moon.resources.moon_star_pollux
import app.albayt.feature.moon.resources.moon_star_regulus
import app.albayt.feature.moon.resources.moon_star_spica
import org.jetbrains.compose.resources.StringResource

/** The phase in a word: the eight the main page's head uses. */
internal fun phaseName(phase: MoonPhaseName): StringResource = when (phase) {
    MoonPhaseName.New -> Res.string.moon_phase_new
    MoonPhaseName.WaxingCrescent -> Res.string.moon_phase_waxing_crescent
    MoonPhaseName.FirstQuarter -> Res.string.moon_phase_first_quarter
    MoonPhaseName.WaxingGibbous -> Res.string.moon_phase_waxing_gibbous
    MoonPhaseName.Full -> Res.string.moon_phase_full
    MoonPhaseName.WaningGibbous -> Res.string.moon_phase_waning_gibbous
    MoonPhaseName.LastQuarter -> Res.string.moon_phase_last_quarter
    MoonPhaseName.WaningCrescent -> Res.string.moon_phase_waning_crescent
}

/** The month by its known name, with no year. */
internal fun monthName(month: HijriMonth): StringResource = when (month) {
    HijriMonth.Muharram -> Res.string.moon_month_muharram
    HijriMonth.Safar -> Res.string.moon_month_safar
    HijriMonth.RabiAlAwwal -> Res.string.moon_month_rabi_al_awwal
    HijriMonth.RabiAlThani -> Res.string.moon_month_rabi_al_thani
    HijriMonth.JumadaAlUla -> Res.string.moon_month_jumada_al_ula
    HijriMonth.JumadaAlAkhira -> Res.string.moon_month_jumada_al_akhira
    HijriMonth.Rajab -> Res.string.moon_month_rajab
    HijriMonth.Shaban -> Res.string.moon_month_shaban
    HijriMonth.Ramadan -> Res.string.moon_month_ramadan
    HijriMonth.Shawwal -> Res.string.moon_month_shawwal
    HijriMonth.DhuAlQadah -> Res.string.moon_month_dhu_al_qadah
    HijriMonth.DhuAlHijjah -> Res.string.moon_month_dhu_al_hijjah
}

/** A direction in one of the eight plain names (design v10: «الشمال الشرقي ، ٥٧°»). */
internal fun directionName(azimuth: Double): StringResource = when (CompassPoint.ofEight(azimuth)) {
    CompassPoint.N -> Res.string.moon_direction_n
    CompassPoint.NE -> Res.string.moon_direction_ne
    CompassPoint.E -> Res.string.moon_direction_e
    CompassPoint.SE -> Res.string.moon_direction_se
    CompassPoint.S -> Res.string.moon_direction_s
    CompassPoint.SW -> Res.string.moon_direction_sw
    CompassPoint.W -> Res.string.moon_direction_w
    CompassPoint.NW -> Res.string.moon_direction_nw
    // `ofEight` gives only the eight above.
    else -> error("not one of the eight plain directions")
}

/** A star group of the road by its common Arabic name. */
internal fun groupName(group: StarGroup): StringResource = when (group) {
    StarGroup.Aries -> Res.string.moon_group_aries
    StarGroup.Taurus -> Res.string.moon_group_taurus
    StarGroup.Gemini -> Res.string.moon_group_gemini
    StarGroup.Cancer -> Res.string.moon_group_cancer
    StarGroup.Leo -> Res.string.moon_group_leo
    StarGroup.Virgo -> Res.string.moon_group_virgo
    StarGroup.Libra -> Res.string.moon_group_libra
    StarGroup.Scorpius -> Res.string.moon_group_scorpius
    StarGroup.Ophiuchus -> Res.string.moon_group_ophiuchus
    StarGroup.Sagittarius -> Res.string.moon_group_sagittarius
    StarGroup.Capricornus -> Res.string.moon_group_capricornus
    StarGroup.Aquarius -> Res.string.moon_group_aquarius
    StarGroup.Pisces -> Res.string.moon_group_pisces
}

/** A bright star near the road by the name Arabic has long had for it. */
internal fun starName(star: RoadStar): StringResource = when (star) {
    RoadStar.Alcyone -> Res.string.moon_star_alcyone
    RoadStar.Aldebaran -> Res.string.moon_star_aldebaran
    RoadStar.Elnath -> Res.string.moon_star_elnath
    RoadStar.Alhena -> Res.string.moon_star_alhena
    RoadStar.Castor -> Res.string.moon_star_castor
    RoadStar.Pollux -> Res.string.moon_star_pollux
    RoadStar.Regulus -> Res.string.moon_star_regulus
    RoadStar.Spica -> Res.string.moon_star_spica
    RoadStar.Antares -> Res.string.moon_star_antares
}

/**
 * The name the month of [night] goes by: its name of the lunar year by the app's own count, the month of the common
 * calendar most of it falls in when it is counted from the full moon.
 */
internal fun monthName(night: LunarNight): StringResource =
    night.commonMonth?.let { monthOfYear(it - 1) } ?: monthName(night.month)

/** The name [month] goes by, as [monthName] of a night. */
internal fun monthName(month: MoonMonth): StringResource =
    month.commonMonth?.let { monthOfYear(it - 1) } ?: monthName(month.name)
