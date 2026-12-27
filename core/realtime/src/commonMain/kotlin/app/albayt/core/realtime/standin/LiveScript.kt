package app.albayt.core.realtime.standin

import app.albayt.core.live.Ask
import app.albayt.core.live.Asker
import app.albayt.core.live.Ayah
import app.albayt.core.live.ChatAsk
import app.albayt.core.live.DeviceId
import app.albayt.core.live.Event
import app.albayt.core.live.LiveId
import app.albayt.core.live.MessageId
import app.albayt.core.live.Outcome
import app.albayt.core.live.PersonId
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.Refusal
import app.albayt.core.live.Role
import app.albayt.core.live.StageAsk
import app.albayt.core.live.StateAsk
import app.albayt.core.live.Way
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** A step of the script that was taken: its name, and what the rules refused of it, if anything. */
data class Stepped(val name: String, val refused: List<Refusal>)

/**
 * The one scripted live: a whole live from its announcement to the end of its kept chat, walked a step at a time
 * by people of the cast, so that a screen can be looked at in every state of a live without a second phone.
 *
 * Its people ask as anyone does: each step is a request to the rules, or time passing. A step the rules refuse
 * (because someone at a real phone did something first) is not forced; it is named in what [step] answers, and the
 * script goes on.
 */
class LiveScript internal constructor(private val house: StandInHouse, val live: LiveId) {

    private val reciter = Cast.reciter.asScripted()
    private val moderator = Cast.moderator.asScripted()
    private val sara = Cast.sara.asScripted()
    private val nour = Cast.nour.asScripted()
    private val omar = Cast.omar.asScripted()
    private val layla = Cast.layla.asScripted()
    private val visitor = Asker(PersonId("visitor:script"), Role.Visitor, DeviceId("script:visitor"))

    private val refused = ArrayList<Refusal>()

    private val steps: List<Pair<String, suspend () -> Unit>> = listOf(
        ABOUT_TO_BEGIN to {
            val state = house.ledger.lives[live]
            val hour = state?.at
            if (state != null && hour != null) wait(hour - state.numbers.remindBefore - house.now)
        },
        BEGINS to { reciter.asks(StateAsk.Begin) },
        PEOPLE_ENTER to {
            listOf(moderator, sara, nour, omar, visitor).forEach { it.asks(PresenceAsk.Enter()) }
            layla.asks(PresenceAsk.Enter(Way.Card))
        },
        PLACE_SET to { reciter.asks(PlaceAsk.MovePlace(FIRST)) },
        PLACE_MOVES to {
            wait(AYAH_LASTS)
            moderator.asks(PlaceAsk.MovePlace(SECOND))
        },
        AYAH_CHOSEN to { reciter.asks(PlaceAsk.ShowAyah(SECOND)) },
        BREAK to {
            reciter.asks(StateAsk.StartBreak)
            reciter.asks(ChatAsk.OpenChat)
        },
        HANDS to {
            sara.asks(StageAsk.RaiseHand)
            nour.asks(StageAsk.RaiseHand)
            moderator.asks(StageAsk.Accept(sara.id))
            // The reciter speaks with the room, as he may in a break: his microphone starts closed there.
            reciter.asks(StageAsk.OpenMic)
            sara.asks(StageAsk.OpenMic)
        },
        CHAT to {
            nour.asks(ChatAsk.Write(MessageId("script-1"), "السلام عليكم"))
            omar.asks(ChatAsk.Write(MessageId("script-2"), "الصوت واضح"))
            house.ledger.subjects.firstOrNull()?.let { omar.asks(PlaceAsk.AskAbout(SECOND, it.id)) }
        },
        RECITING_AGAIN to { reciter.asks(StateAsk.Resume) },
        RECITER_DROPS to {
            house.served { raise(live, Event.Dropped(reciter.id, reciter.device, now)) }
            wait(house.ledger.numbers.reciterAwayAfter)
        },
        RECITER_RETURNS to { reciter.asks(PresenceAsk.Enter()) },
        ENDS to { reciter.asks(StateAsk.End(keepChat = true)) },
        CHAT_CLOSES to { wait(house.ledger.numbers.chatKeptFor) },
    )

    /** The names of the steps, in their order. */
    val names: List<String> = steps.map { it.first }

    /** How many steps were taken. */
    var taken: Int = 0
        private set

    /** The step that comes next, or null when the script is over. */
    val next: String? get() = names.getOrNull(taken)

    /** Takes the next step and names it, or answers null when there is none left. */
    suspend fun step(): Stepped? {
        val (name, act) = steps.getOrNull(taken) ?: return null
        refused.clear()
        act()
        taken += 1
        return Stepped(name, refused.toList())
    }

    /** Takes every step up to and with the one named [name]. */
    suspend fun stepTo(name: String): List<Stepped> {
        require(name in names) { "the script has no step named $name" }
        return buildList { while (taken <= names.indexOf(name)) add(checkNotNull(step())) }
    }

    private suspend fun Asker.asks(ask: Ask) {
        val outcome = house.served { raise(live, Event.Asked(this@asks.asOfNow(this), ask, now)) }
        if (outcome is Outcome.Refused) refused += outcome.why
    }

    /** The scripted person with the role they hold at this moment, which someone may have changed. */
    private fun Asker.asOfNow(
        ledger: Ledger,
    ): Asker = if (role == Role.Visitor) this else copy(role = ledger.holder(id).role)

    private suspend fun wait(time: Duration) {
        if (time > Duration.ZERO) house.pass(time)
    }

    private fun CastMember.asScripted() = Asker(id, role, DeviceId("script:${id.value}"))

    companion object {
        const val ABOUT_TO_BEGIN = "about to begin"
        const val BEGINS = "the reciter begins"
        const val PEOPLE_ENTER = "people enter"
        const val PLACE_SET = "the reciter says where he is"
        const val PLACE_MOVES = "a moderator moves the place"
        const val AYAH_CHOSEN = "the reciter chooses an ayah to show"
        const val BREAK = "a break, and the chat opens"
        const val HANDS = "two hands, and one is accepted"
        const val CHAT = "the chat, and a question"
        const val RECITING_AGAIN = "the reciter presses play"
        const val RECITER_DROPS = "the reciter's connection drops"
        const val RECITER_RETURNS = "the reciter returns"
        const val ENDS = "the reciter ends it and keeps the chat"
        const val CHAT_CLOSES = "the kept chat closes"

        /** Addresses in the hizb the scripted live recites. An address is not a verse: no text is here. */
        private val FIRST = Ayah(2, 142)
        private val SECOND = Ayah(2, 143)
        private val AYAH_LASTS = 30.seconds
    }
}
