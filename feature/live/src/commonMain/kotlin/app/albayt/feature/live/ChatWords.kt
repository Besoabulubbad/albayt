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
    /** «ردّ على سارة», over a message that answers hers; and what stands there for one that is here no more. */
    val answers: (String) -> String,
    val answeredGone: String,
    /** The tag of a message that answers one of this person's, and of one that names them. */
    val answersMe: String,
    val namesMe: String,
    /** «اضغط مطولًا على رسالة لتردّ عليها.» */
    val hint: String,
    /** What a screen reader is offered of each thing a message's menu may hold; and of taking away one's own. */
    val acts: Map<ChatAct, String>,
    val deleteMine: String,
)
