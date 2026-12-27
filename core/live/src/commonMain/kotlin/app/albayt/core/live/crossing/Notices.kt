package app.albayt.core.live.crossing

import app.albayt.core.live.Audience
import app.albayt.core.live.EndReason
import app.albayt.core.live.LocalDay
import app.albayt.core.live.MessageId
import app.albayt.core.live.NextTime
import app.albayt.core.live.Notice
import app.albayt.core.live.Phase
import app.albayt.core.live.Role
import app.albayt.core.live.SubjectId

/** The notices that say everything by their name. */
private val PLAIN: Map<String, Notice> = mapOf(
    "AboutToBegin" to Notice.AboutToBegin,
    "Began" to Notice.Began,
    "CalledOff" to Notice.CalledOff,
    "ReciterIsAway" to Notice.ReciterIsAway,
    "ReciterIsBack" to Notice.ReciterIsBack,
    "StageChanged" to Notice.StageChanged,
    "Accepted" to Notice.Accepted,
    "Declined" to Notice.Declined,
    "StageIsFullNow" to Notice.StageIsFullNow,
    "MutedByAModerator" to Notice.MutedByAModerator,
    "TakenDown" to Notice.TakenDown,
    "StoppedWriting" to Notice.StoppedWriting,
    "RemovedFromTheLive" to Notice.RemovedFromTheLive,
    "ReportReceived" to Notice.ReportReceived,
    "ReportsChanged" to Notice.ReportsChanged,
)

private fun of(what: String, vararg fields: Pair<String, Any?>): Tree = mapOf("what" to what, *fields)

/** A notice as it leaves the service: its name in the rules under "what", and what it says beside it. */
@Suppress("CyclomaticComplexMethod") // the rules' own notices, one line each
fun Notice.asTree(): Tree = when (this) {
    Notice.AboutToBegin, Notice.Began, Notice.CalledOff, Notice.ReciterIsAway, Notice.ReciterIsBack,
    Notice.StageChanged, Notice.Accepted, Notice.Declined, Notice.StageIsFullNow, Notice.MutedByAModerator,
    Notice.TakenDown, Notice.StoppedWriting, Notice.RemovedFromTheLive, Notice.ReportReceived,
    Notice.ReportsChanged,
    -> of(PLAIN.entries.first { it.value == this }.key)
    is Notice.PhaseIs -> of("PhaseIs", "phase" to phase.name)
    is Notice.Ended -> of("Ended", "reason" to reason.name, "chatKept" to chatKept)
    is Notice.HandRaised -> of("HandRaised", "person" to person.value, "stageFull" to stageFull)
    is Notice.HandGone -> of("HandGone", "person" to person.value)
    is Notice.ChatIs -> of("ChatIs", "open" to open)
    is Notice.Wrote -> of("Wrote", "message" to message.value)
    is Notice.MessageGone -> of("MessageGone", "message" to message.value)
    is Notice.MessageHidden -> of("MessageHidden", "message" to message.value)
    is Notice.MessageShownAgain -> of("MessageShownAgain", "message" to message.value)
    is Notice.Blocked -> of("Blocked", "person" to person.value)
    is Notice.PlaceIs -> of("PlaceIs", "ayah" to ayah.asTree())
    is Notice.ShownIs -> of("ShownIs", "ayah" to ayah.asTree())
    is Notice.QuestionsAre ->
        of("QuestionsAre", "ayah" to ayah.asTree(), "subject" to subject.value, "count" to count)
    // Who did it is under "person", as in every notice that names one: the service reads it there.
    is Notice.Nudged -> of("Nudged", "ayah" to ayah.asTree(), "word" to word, "person" to by?.value)
    is Notice.NudgeTakenBack -> of("NudgeTakenBack", "person" to by?.value)
    is Notice.RoleIs -> of("RoleIs", "role" to role.name)
    is Notice.NextTimeIs -> of(
        "NextTimeIs",
        "day" to next.day.epochDay,
        "minute" to next.minute,
        "portion" to next.portion?.asTree(),
    )
}

/** A notice as it arrived, or null for one that is none of the rules' or lacks what it must say. */
fun noticeFrom(said: Tree): Notice? = readOrNull {
    val name = said.text("what")
    PLAIN[name] ?: said.anotherNotice(name)
}

@Suppress("CyclomaticComplexMethod") // the rules' own notices, one line each
private fun Tree.anotherNotice(name: String): Notice = when (name) {
    "PhaseIs" -> Notice.PhaseIs(oneOf<Phase>("phase"))
    "Ended" -> Notice.Ended(oneOf<EndReason>("reason"), yes("chatKept"))
    "HandRaised" -> Notice.HandRaised(person("person"), yes("stageFull"))
    "HandGone" -> Notice.HandGone(person("person"))
    "ChatIs" -> Notice.ChatIs(yes("open"))
    "Wrote" -> Notice.Wrote(MessageId(id("message")))
    "MessageGone" -> Notice.MessageGone(MessageId(id("message")))
    "MessageHidden" -> Notice.MessageHidden(MessageId(id("message")))
    "MessageShownAgain" -> Notice.MessageShownAgain(MessageId(id("message")))
    "Blocked" -> Notice.Blocked(person("person"))
    "PlaceIs" -> Notice.PlaceIs(ayah("ayah"))
    "ShownIs" -> Notice.ShownIs(ayah("ayah"))
    "QuestionsAre" -> Notice.QuestionsAre(ayah("ayah"), SubjectId(id("subject")), whole("count"))
    "Nudged" -> Notice.Nudged(ayah("ayah"), maybe("word") { whole(it) }, maybe("person") { person(it) })
    "NudgeTakenBack" -> Notice.NudgeTakenBack(maybe("person") { person(it) })
    "RoleIs" -> Notice.RoleIs(oneOf<Role>("role"))
    "NextTimeIs" -> Notice.NextTimeIs(
        NextTime(LocalDay(whole("day")), whole("minute"), maybe("portion") { portion(it) }),
    )
    else -> throw NotThat("what")
}

/** Whom a notice is for: the audience's name under "to", and for one person, who. */
fun Audience.asTree(): Tree = when (this) {
    Audience.Everyone -> mapOf("to" to "Everyone")
    Audience.ThoseWhoRun -> mapOf("to" to "ThoseWhoRun")
    Audience.TheReciter -> mapOf("to" to "TheReciter")
    is Audience.OnlyTo -> mapOf("to" to "OnlyTo", "who" to person.value)
    Audience.Reminded -> mapOf("to" to "Reminded")
    Audience.TheService -> mapOf("to" to "TheService")
}

/** The audience as it was kept, or null for one that is none of the rules'. */
fun audienceFrom(said: Tree): Audience? = readOrNull {
    when (said.text("to")) {
        "Everyone" -> Audience.Everyone
        "ThoseWhoRun" -> Audience.ThoseWhoRun
        "TheReciter" -> Audience.TheReciter
        "OnlyTo" -> Audience.OnlyTo(said.person("who"))
        "Reminded" -> Audience.Reminded
        "TheService" -> Audience.TheService
        else -> throw NotThat("to")
    }
}
