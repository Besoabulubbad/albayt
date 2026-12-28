package app.albayt.core.accounts

import com.google.firebase.messaging.FirebaseMessaging

/**
 * The subject the service says on that the lives' schedule moved, at Firebase Cloud Messaging
 * (https://firebase.google.com/docs/cloud-messaging/android/topic-messaging; read for firebase-messaging 26.0.3).
 * What is asked is kept by the library in a file of its own and done in its order (`TopicsStore`), and what failed
 * because the messaging service did not answer is tried again later (`TopicsSyncTask`): so a sign-out with no
 * connection is followed when there is one. A few failures it gives up on; a phone then asks again at its next start,
 * and one that still hears a word with nobody signed in asks to stop again ([ScheduleWord]).
 *
 * It is asked for as the update's subject is (`UpdatePush`): under the install's own registration, with nothing of
 * who is signed in. What is wrong with the library or the phone keeps nobody from signing in or out: it is said by
 * its kind, and the pages then follow the lives by their own asking.
 */
internal class MessagingSubject(
    private val messaging: () -> FirebaseMessaging,
    private val said: (String) -> Unit = {},
) : LivesSubject {

    override fun listen() = asked("listen") { subscribeToTopic(LIVES) }

    override fun stop() = asked("stop") { unsubscribeFromTopic(LIVES) }

    @Suppress("TooGenericExceptionCaught") // Firebase's own call may throw before it gives a task
    private fun asked(what: String, ask: FirebaseMessaging.() -> Unit) {
        try {
            messaging().ask()
        } catch (e: RuntimeException) {
            said("subject, $what: ${e.javaClass.simpleName}")
        }
    }

    private companion object {
        /** The subject's name (`firebase/functions/src/accounts/house.ts`, `LIVES`). */
        const val LIVES = "lives"
    }
}
