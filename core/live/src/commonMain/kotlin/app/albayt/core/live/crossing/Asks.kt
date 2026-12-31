package app.albayt.core.live.crossing

import app.albayt.core.live.Ask
import app.albayt.core.live.ChatAsk
import app.albayt.core.live.MessageId
import app.albayt.core.live.PersonId
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.Reaction
import app.albayt.core.live.Reported
import app.albayt.core.live.StageAsk
import app.albayt.core.live.StateAsk
import app.albayt.core.live.SubjectId
import app.albayt.core.live.Way

/** The requests that say everything by their name. */
private val PLAIN: Map<String, Ask> = mapOf(
    "Begin" to StateAsk.Begin,
    "StartBreak" to StateAsk.StartBreak,
    "Resume" to StateAsk.Resume,
    "Leave" to PresenceAsk.Leave,
    "RaiseHand" to StageAsk.RaiseHand,
    "TakeBackHand" to StageAsk.TakeBackHand,
    "ComeDown" to StageAsk.ComeDown,
    "OpenMic" to StageAsk.OpenMic,
    "CloseMic" to StageAsk.CloseMic,
    "OpenChat" to ChatAsk.OpenChat,
    "CloseChat" to ChatAsk.CloseChat,
    "TakeBackNudge" to PlaceAsk.TakeBackNudge,
)

/** The requests about one person, by their name. */
private val ABOUT_A_PERSON: Map<String, (PersonId) -> Ask> = mapOf(
    "Accept" to { StageAsk.Accept(it) },
    "Decline" to { StageAsk.Decline(it) },
    "Mute" to { StageAsk.Mute(it) },
    "TakeDown" to { StageAsk.TakeDown(it) },
    "Remove" to { StageAsk.Remove(it) },
    "StopWriting" to { ChatAsk.StopWriting(it) },
    "Block" to { ChatAsk.Block(it) },
)

private fun named(ask: Ask): Tree = mapOf("ask" to PLAIN.entries.first { it.value == ask }.key)

private fun about(ask: String, person: PersonId): Tree = mapOf("ask" to ask, "person" to person.value)

private fun about(ask: String, reported: Reported): Tree = mapOf("ask" to ask) + when (reported) {
    is Reported.AMessage -> mapOf("message" to reported.id.value)
    is Reported.APerson -> mapOf("person" to reported.id.value)
}

/** A request of a live as it leaves the phone: its name in the rules under "ask", and what it says beside it. */
@Suppress("CyclomaticComplexMethod") // the rules' own requests, one line each
fun Ask.asTree(): Tree = when (this) {
    StateAsk.Begin, StateAsk.StartBreak, StateAsk.Resume, PresenceAsk.Leave,
    StageAsk.RaiseHand, StageAsk.TakeBackHand, StageAsk.ComeDown, StageAsk.OpenMic, StageAsk.CloseMic,
    ChatAsk.OpenChat, ChatAsk.CloseChat, PlaceAsk.TakeBackNudge,
    -> named(this)
    is StateAsk.End -> mapOf("ask" to "End", "keepChat" to keepChat)
    is PresenceAsk.Enter -> mapOf("ask" to "Enter", "way" to way.name)
    is StageAsk.Accept -> about("Accept", person)
    is StageAsk.Decline -> about("Decline", person)
    is StageAsk.Mute -> about("Mute", person)
    is StageAsk.TakeDown -> about("TakeDown", person)
    is StageAsk.Remove -> about("Remove", person)
    is ChatAsk.StopWriting -> about("StopWriting", person)
    is ChatAsk.Block -> about("Block", person)
    is ChatAsk.Write -> mapOf(
        "ask" to "Write",
        "message" to id.value,
        "text" to text,
        "replyTo" to replyTo?.value,
        "mentions" to mentions.map { it.asTree() },
    )
    is ChatAsk.DeleteMessage -> mapOf("ask" to "DeleteMessage", "message" to id.value)
    is ChatAsk.Report -> about("Report", about)
    is ChatAsk.TakeBackReport -> about("TakeBackReport", about)
    is ChatAsk.Keep -> about("Keep", about)
    is ChatAsk.React -> mapOf("ask" to "React", "message" to id.value, "reaction" to reaction?.name)
    is PlaceAsk.MovePlace -> mapOf("ask" to "MovePlace", "ayah" to ayah.asTree())
    is PlaceAsk.ShowAyah -> mapOf("ask" to "ShowAyah", "ayah" to ayah.asTree())
    is PlaceAsk.AskAbout -> mapOf("ask" to "AskAbout", "ayah" to ayah.asTree(), "subject" to subject.value)
    is PlaceAsk.TakeBackQuestion ->
        mapOf("ask" to "TakeBackQuestion", "ayah" to ayah.asTree(), "subject" to subject.value)
    is PlaceAsk.Nudge -> mapOf("ask" to "Nudge", "ayah" to ayah.asTree(), "word" to word)
}

/** A request as it arrived, or null for one that is none of the rules' or lacks what it must say. */
fun askFrom(said: Tree): Ask? = readOrNull {
    val name = said.text("ask")
    PLAIN[name] ?: ABOUT_A_PERSON[name]?.invoke(said.person("person")) ?: said.anotherAsk(name)
}

@Suppress("CyclomaticComplexMethod") // the rules' own requests, one line each
private fun Tree.anotherAsk(name: String): Ask = when (name) {
    "End" -> StateAsk.End(yes("keepChat"))
    "Enter" -> PresenceAsk.Enter(oneOf<Way>("way"))
    // An app older than replies and mentions says neither.
    "Write" -> ChatAsk.Write(message(), text("text"), maybe("replyTo") { MessageId(id(it)) }, mentions())
    "DeleteMessage" -> ChatAsk.DeleteMessage(message())
    "Report" -> ChatAsk.Report(reported())
    "TakeBackReport" -> ChatAsk.TakeBackReport(reported())
    "Keep" -> ChatAsk.Keep(reported())
    "React" -> ChatAsk.React(message(), maybe("reaction") { oneOf<Reaction>(it) })
    "MovePlace" -> PlaceAsk.MovePlace(ayah("ayah"))
    "ShowAyah" -> PlaceAsk.ShowAyah(ayah("ayah"))
    "AskAbout" -> PlaceAsk.AskAbout(ayah("ayah"), SubjectId(id("subject")))
    "TakeBackQuestion" -> PlaceAsk.TakeBackQuestion(ayah("ayah"), SubjectId(id("subject")))
    "Nudge" -> PlaceAsk.Nudge(ayah("ayah"), maybe("word") { whole(it) })
    else -> throw NotThat("ask")
}

private fun Tree.message(): MessageId = MessageId(id("message"))

private fun Tree.reported(): Reported =
    if (this["message"] != null) Reported.AMessage(message()) else Reported.APerson(person("person"))
