package app.albayt.core.model

/**
 * The sounds the app plays, of which only one plays at a time (ADR 0038, "One sound"): a recitation in the reader,
 * the radio, a live a person is in, or a clip that is being made ready (ADR 0074). The last is heard on its own page
 * alone.
 */
enum class Sound { Recitation, Radio, Live, Clip }
