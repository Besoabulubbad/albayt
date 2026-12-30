package app.albayt.core.live

/** What a person asks of a live. The service judges each one; an app only asks. */
sealed interface Ask

/** The reciter's own button, and the end. */
sealed interface StateAsk : Ask {
    /** Go live. It starts in تلاوة with the chat off. */
    data object Begin : StateAsk

    /** «أوقف للاستراحة». */
    data object StartBreak : StateAsk

    /** Play: back to تلاوة. */
    data object Resume : StateAsk

    /** End the live. [keepChat] is the reciter's choice of S7; a moderator's end keeps no chat. */
    data class End(val keepChat: Boolean = false) : StateAsk
}

/** Coming and going. */
sealed interface PresenceAsk : Ask {
    /** «ادخل البث» or «استمع»; also a phone returning, and a phone going from the card to the inside or back. */
    data class Enter(val way: Way = Way.Inside) : PresenceAsk

    data object Leave : PresenceAsk
}

/** The stage of nine and its microphones. */
sealed interface StageAsk : Ask {
    data object RaiseHand : StageAsk
    data object TakeBackHand : StageAsk
    data class Accept(val person: PersonId) : StageAsk
    data class Decline(val person: PersonId) : StageAsk

    /** «غادر المنصة». */
    data object ComeDown : StageAsk
    data object OpenMic : StageAsk
    data object CloseMic : StageAsk

    /** Close another person's microphone. They can open it again. */
    data class Mute(val person: PersonId) : StageAsk

    /** Take a person off the stage. */
    data class TakeDown(val person: PersonId) : StageAsk

    /** Remove a person from this live. They cannot return to it. */
    data class Remove(val person: PersonId) : StageAsk
}

/** What a report is about: a message, or a person with no message (L3c). */
sealed interface Reported {
    data class AMessage(val id: MessageId) : Reported
    data class APerson(val id: PersonId) : Reported
}

/** The chat: its switch, writing, and what is done about what was written. */
sealed interface ChatAsk : Ask {
    data object OpenChat : ChatAsk
    data object CloseChat : ChatAsk

    /**
     * [id] is made by the phone, so that a message that arrives twice is one message. [replyTo]: the message it
     * answers. [mentions]: the people it names, each where the name stands in [text].
     */
    data class Write(
        val id: MessageId,
        val text: String,
        val replyTo: MessageId? = null,
        val mentions: List<Mention> = emptyList(),
    ) : ChatAsk
    data class DeleteMessage(val id: MessageId) : ChatAsk

    /** «أوقف كتابته حتى نهاية البث». */
    data class StopWriting(val person: PersonId) : ChatAsk

    /** «بلّغ», one tap, no reason asked. */
    data class Report(val about: Reported) : ChatAsk

    /** «تراجع», for five seconds. */
    data class TakeBackReport(val about: Reported) : ChatAsk

    /** «أبقِها»: clears the reports, and a hidden message shows again. */
    data class Keep(val about: Reported) : ChatAsk

    /** «احجب». The list is the account's, kept by the service across lives; the live itself does not change. */
    data class Block(val person: PersonId) : ChatAsk

    /** «أعجبني» or «لم يعجبني» of a message: one of the two for a person, and with [reaction] null neither. */
    data class React(val id: MessageId, val reaction: Reaction?) : ChatAsk
}

/** What a person says of another's message with one press. */
enum class Reaction { Like, Dislike }

/** The place in the Quran, moved by hand, and what surrounds it. */
sealed interface PlaceAsk : Ask {
    /** The reciter's «أنا هنا», or a moderator moving the place: where the recitation is. */
    data class MovePlace(val ayah: Ayah) : PlaceAsk

    /** The reciter's «اعرضها»: the fixed ayah of the break. */
    data class ShowAyah(val ayah: Ayah) : PlaceAsk

    /** «اسأل عن الآية». */
    data class AskAbout(val ayah: Ayah, val subject: SubjectId) : PlaceAsk

    /** «تراجع», for five seconds. */
    data class TakeBackQuestion(val ayah: Ayah, val subject: SubjectId) : PlaceAsk

    /** «نكز القارئ», at an ayah and, when a word is known, at a word. */
    data class Nudge(val ayah: Ayah, val word: Int? = null) : PlaceAsk

    /** «تراجع», for five seconds. */
    data object TakeBackNudge : PlaceAsk
}

/** Everything that can reach a live. Each carries the service's moment (the map of stage 5, point 36). */
sealed interface Event {
    val at: Moment

    /** A person's request. */
    data class Asked(val by: Asker, val ask: Ask, override val at: Moment) : Event

    /** Time passed. The service raises it; the tests generate it like any other event. */
    data class TimePassed(override val at: Moment) : Event

    /**
     * The Mac that hears the reciter took [ayah] for his place, by the tracking's rules, standing on [count] places put
     * by a person ([LiveState.placeCount]).
     */
    data class PlaceHeard(val count: Int, val ayah: Ayah, override val at: Moment) : Event

    /** A phone's connection dropped, as the service saw it. */
    data class Dropped(val person: PersonId, val device: DeviceId, override val at: Moment) : Event

    /** A role was given or taken. "A change takes effect at once, also in the middle of a live" (ADR 0040). */
    data class RoleChanged(val person: PersonId, val role: Role, override val at: Moment) : Event
}
