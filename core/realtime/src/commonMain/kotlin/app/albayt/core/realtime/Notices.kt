package app.albayt.core.realtime

import app.albayt.core.common.Cause
import kotlinx.coroutines.flow.StateFlow

/**
 * Whether this phone is told, by a notification, of what happens to its person's account while the app is closed
 * (ADR 0054): their request to recite was answered, there is a new message in its conversation, a request arrived
 * for them to answer, or they were given a role.
 */
sealed interface NoticesState {
    /**
     * Nothing tells this phone: a build with no service, a service that tells no phone, or nobody signed in. A
     * screen then offers nothing of it and promises nothing: "the app says only what is true of its build"
     * (ADR 0048).
     */
    data object NotHere : NoticesState

    /**
     * Somebody is signed in, to a service that tells phones.
     *
     * - [wanted] is the person's own choice on this phone, on until they turn it off.
     * - [allowed] is whether the phone lets the app notify at all, which is the phone's to say and Android's to ask.
     * - [failed] is why the service could not be given this phone when it was last tried, though both are so; null
     *   when it was given, and when nothing was to be given. It is tried again each time the app returns.
     *
     * The phone is told only while both are so and the service has it ([arrive]); while either is not, the service
     * keeps nothing of this phone and sends it nothing.
     */
    data class Here(val wanted: Boolean, val allowed: Boolean, val failed: Cause? = null) : NoticesState {
        val arrive: Boolean get() = wanted && allowed && failed == null
    }
}

/**
 * The account's notices on this phone. They are this phone's, and its person's choice: a person with two phones
 * chooses on each.
 */
interface Notices {
    val state: StateFlow<NoticesState>

    /**
     * The person's choice. Off takes this phone off the list the service tells, at once, and it is off once the
     * service has said so; on puts it there. Like every request, it changes nothing by itself: an answer that did
     * not come leaves the choice as it was, and says why.
     */
    suspend fun want(on: Boolean): Answer<Unit, Nothing>

    /**
     * The phone's leave to notify may have changed: the person answered the phone's own question, or came back from
     * its settings. The state is read again, and the service is told what follows from it. A service that cannot be
     * asked now is asked again when the app next returns to the front.
     */
    suspend fun leaveAnswered()
}
