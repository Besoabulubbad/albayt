package app.albayt.feature.live

import app.albayt.core.common.Problem

/** The words a chat's list is drawn with, in the app's language. [whyNotSent]: by its cause, why a message is not. */
internal data class ChatWords(
    val unnamed: String,
    val opened: String,
    val openedByAnother: String,
    val menu: String,
    val onItsWay: String,
    val notSent: String,
    val whyNotSent: Map<Problem, String?>,
    val again: String,
    /** «أعجبني», as a screen reader hears the hand; and «أعجبك», its state once it is this person's. */
    val like: String,
    val liked: String,
    /** How many said it, as it is written under the hand. */
    val likes: (Int) -> String,
    /** «لم يعجب ٣», for whoever runs the live. */
    val dislikes: (Int) -> String,
)
