package app.albayt.core.designsystem.component

import app.albayt.core.designsystem.icon.AppIcon

/**
 * One of the two answers to a request, or one thing done about a person of the stage: what its button says ([label],
 * «اقبل»), with an [icon] before it where the board draws one («اكتم»), what a screen reader hears of it ([said], which
 * names whom it is about), and what a press asks. Null where it cannot be given now: the button then stands faded and
 * says that it is off.
 */
class RequestAnswer(val label: String, val said: String, val onClick: (() -> Unit)?, val icon: AppIcon? = null)
