package app.albayt.feature.account

import app.albayt.core.live.PersonId
import app.albayt.core.live.RequestRefusal
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.RecitingRequests
import app.albayt.core.realtime.RequestForm
import app.albayt.core.realtime.RequestPage
import app.albayt.core.realtime.RequestsState
import app.albayt.core.realtime.standin.CastMember
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

// What the tests of the request to recite share: a request as a person would write it, a member who has sent one,
// and a few services that are wrong on purpose, to hold the pages to what they must do then.

/** A request as a person would write it. Its time zone is the phone's, added as it is sent. */
internal val FORM = RequestForm(
    wouldRecite = "جزء عمّ ، لمن يبدأ الحفظ",
    lookingFor = "أن أتلو لمن يستمع ويتابع في مصحفه",
    riwayah = "حفص عن عاصم",
    recitedBefore = "في حلقة الحي ، كل أسبوع",
    suitableTimes = "مساء الجمعة والسبت ، بعد العشاء",
)

/** [member] on a phone of their own, with [form] sent as their request. */
internal suspend fun StandInHouse.asks(member: CastMember, form: RequestForm = FORM): StandInPhone =
    phoneOf(member, "${member.id.value}-asks").also {
        it.requests.begin()
        it.requests.write(form)
        it.requests.send()
    }

/** [requests], with a list of what was asked of it, in order. */
internal class AskedRequests(private val requests: RecitingRequests) : RecitingRequests by requests {
    val asks = ArrayList<String>()

    override suspend fun refresh(): Answer<Unit, RequestRefusal> {
        asks += "refresh"
        return requests.refresh()
    }

    override suspend fun begin(): Answer<RequestPage, RequestRefusal> {
        asks += "begin"
        return requests.begin()
    }

    override suspend fun write(form: RequestForm): Answer<RequestPage, RequestRefusal> {
        asks += "write:${form.wouldRecite}"
        return requests.write(form)
    }

    override suspend fun send(): Answer<RequestPage, RequestRefusal> {
        asks += "send"
        return requests.send()
    }

    override suspend fun takeBack(): Answer<Unit, RequestRefusal> {
        asks += "takeBack"
        return requests.takeBack()
    }

    override suspend fun say(of: PersonId, text: String): Answer<RequestPage, RequestRefusal> {
        asks += "say:${of.value}:$text"
        return requests.say(of, text)
    }

    override suspend fun accept(of: PersonId): Answer<RequestPage, RequestRefusal> {
        asks += "accept:${of.value}"
        return requests.accept(of)
    }

    override suspend fun decline(of: PersonId, with: String?): Answer<RequestPage, RequestRefusal> {
        asks += "decline:${of.value}:$with"
        return requests.decline(of, with)
    }
}

/**
 * A phone that still shows what it last knew ([state] does not move) while the service has moved on: every ask is
 * answered by the real rules. It is how a phone is until it asks again, since nothing tells it of a change.
 */
internal class NotYetTold(private val requests: RecitingRequests) : RecitingRequests by requests {
    override val state: StateFlow<RequestsState> = MutableStateFlow(requests.state.value)
}

/** A service that refuses every step of a request with [why], whatever the rules would say. */
internal class RefusingRequests(requests: RecitingRequests, private val why: RequestRefusal) :
    RecitingRequests by requests {
    private val no = Answer.Refused(why)
    override suspend fun begin() = no
    override suspend fun write(form: RequestForm) = no
    override suspend fun send() = no
    override suspend fun takeBack() = no
    override suspend fun say(of: PersonId, text: String) = no
    override suspend fun accept(of: PersonId) = no
    override suspend fun decline(of: PersonId, with: String?) = no
}
