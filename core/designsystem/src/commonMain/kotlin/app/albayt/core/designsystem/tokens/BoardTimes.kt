package app.albayt.core.designsystem.tokens

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Times the design gives in its words and the token file does not name: `motion.durationMs` in
 * `design/v10/tokens.json` holds only how long a movement takes. Like [BoardMeasure], they stay inside the design
 * system: a screen composes components and never times one.
 */
internal object BoardTimes {
    /** Design answers, B.6, and the board's Q2: the reader's bars hide by themselves 4 seconds after the last touch. */
    val barsRest: Duration = 4.seconds
}
