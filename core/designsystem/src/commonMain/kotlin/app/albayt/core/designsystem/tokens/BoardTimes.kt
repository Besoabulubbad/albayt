package app.albayt.core.designsystem.tokens

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Times the design gives in its words and the token file does not name: `motion.durationMs` in
 * `design/v10/tokens.json` holds only how long a movement takes. Like [BoardMeasure], they stay inside the design
 * system: a screen composes components and never times one.
 */
internal object BoardTimes {
    /** Design answers, B.6, and the board's Q2: the reader's bars hide by themselves 4 seconds after the last touch. */
    val barsRest: Duration = 4.seconds

    /**
     * A stepper's button that is held (S1): how long the finger rests before the value moves by itself, the wait
     * after the first such move, and the shortest wait it comes down to. No frame gives them: they are ours
     * (docs/design-requests.md, "Decided, not asked"). The first is a little under the phone's own long press, so
     * that a plain press is never taken for a hold; the last is twenty-five moves a second, which the eye still
     * follows.
     */
    /**
     * How long a message of the chat stays marked after a press on what answers it brought its reader there. Ours
     * (docs/design-requests.md, "Decided, not asked"): long enough to find it among its neighbours, and gone before
     * it is taken for one whose menu is open.
     */
    val answeredShown: Duration = 1600.milliseconds

    val stepHoldWait: Duration = 400.milliseconds
    val stepRepeatFirst: Duration = 160.milliseconds
    val stepRepeatFastest: Duration = 40.milliseconds

    /** Each wait of a held stepper is this share of the one before it, down to [stepRepeatFastest]. */
    const val STEP_QUICKENS: Double = 0.85
}
