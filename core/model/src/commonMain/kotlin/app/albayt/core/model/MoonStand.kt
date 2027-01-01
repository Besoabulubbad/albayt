package app.albayt.core.model

/**
 * How the moon leans in the sky of whoever looks at it, in degrees clockwise from straight up (0 to 360): [north] is
 * where the moon's own north points, and [light] where the sunlight on it comes from. Without a place "up" is the
 * sky's north.
 */
data class MoonStand(val north: Double, val light: Double)

/**
 * A star or a planet near the moon, as far from the moon's middle as it is in the sky: [across] degrees to the right
 * and [up] degrees upwards, for whoever faces the moon. [magnitude] is its brightness as astronomers count it, a
 * smaller number for a brighter one; [warmth] is its colour, from 0 (white or bluish) to 1 (orange).
 */
data class SkyStar(val across: Double, val up: Double, val magnitude: Double, val warmth: Double)
