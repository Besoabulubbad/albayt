package app.albayt.core.designsystem.component

/**
 * One of the two answers to a request: what its button says ([label], «اقبل»), what a screen reader hears of it
 * ([said], which names whose request it answers), and what a press asks. Null where it cannot be given now: the
 * button then stands faded and says that it is off.
 */
class RequestAnswer(val label: String, val said: String, val onClick: (() -> Unit)?)
