package app.albayt.core.live

/** The chat (the answers, points 11, 12 and 17). */
internal fun LiveState.chat(by: Asker, ask: ChatAsk): Verdict = when (ask) {
    ChatAsk.OpenChat -> switchChat(by, open = true)
    ChatAsk.CloseChat -> switchChat(by, open = false)
    is ChatAsk.Write -> write(by, ask)
    is ChatAsk.DeleteMessage -> deleteMessage(by, ask.id)
    is ChatAsk.StopWriting -> stopWriting(by, ask.person)
    is ChatAsk.Report -> report(by, ask.about)
    is ChatAsk.TakeBackReport -> takeBackReport(by, ask.about)
    is ChatAsk.Keep -> keep(by, ask.about)
    is ChatAsk.React -> react(by, ask.id, ask.reaction)
    is ChatAsk.Block -> block(by, ask.person)
}

/** The live does not change: the list is the account's. Nobody else is told ("nobody is shown who blocked"). */
private fun LiveState.block(by: Asker, person: PersonId): Verdict = when {
    person == by.id -> no(Refusal.NotYourOwn)
    isReciter(person) -> no(Refusal.NotTheReciterEver)
    moderates(person) -> no(Refusal.RunsTheLive)
    else -> yes(
        this,
        onlyTo(by.id, Notice.Blocked(person)),
        Tell(Audience.TheService, Notice.Blocked(person)),
    )
}

/**
 * Who holds the switch. It is the reciter's ("the chat is off until the reciter turns it on"); while he is away the
 * moderators hold it (point 13). PROPOSED (the map of stage 5, point 37): in the chat kept after a live, the reciter
 * and the moderators hold it, and closing it ends it.
 */
private fun LiveState.switchRefusal(by: Asker): Refusal? = when (phase) {
    Phase.ReciterAway -> Refusal.NotAModerator.takeIf { !by.role.moderates }
    Phase.AfterChat -> Refusal.NotAModerator.takeIf { !runs(by) }
    else -> when {
        isReciter(by.id) -> null
        by.role.moderates -> Refusal.ReciterIsHere
        else -> Refusal.NotTheReciter
    }
}

private fun LiveState.switchChat(by: Asker, open: Boolean): Verdict {
    val refusal = switchRefusal(by)
    return when {
        refusal != null -> no(refusal)
        chat.open == open -> no(Refusal.AlreadySo)
        phase == Phase.AfterChat -> Verdict.Yes(afterChatOver())
        else -> yes(copy(chat = chat.copy(open = open)), everyone(Notice.ChatIs(open)))
    }
}

/**
 * "Nobody can write while it is off. A message is at most 300 characters." Line breaks become spaces. And one person
 * who floods is told to slow down ([LiveNumbers.messagesAtOnce]); everybody else writes on. A message that arrived
 * already is said to be there, however many came after it: it is a phone that sends again, and no flood.
 */
private fun LiveState.write(by: Asker, ask: ChatAsk.Write): Verdict {
    val text = ask.text.replace(LINE_BREAK, " ")
    val lately = chat.lately
        .mapValues { (_, wrote) -> wrote.filter { asOf - it < numbers.messagesWithin } }
        .filterValues { it.isNotEmpty() }
    val mine = lately[by.id].orEmpty()
    return when {
        !chat.open -> no(Refusal.ChatClosed)
        by.id in chat.stopped -> no(Refusal.StoppedFromWriting)
        text.isBlank() -> no(Refusal.EmptyMessage)
        text.characters() > numbers.messageLength -> no(Refusal.TooLong)
        chat.messages.any { it.id == ask.id } -> no(Refusal.AlreadySo)
        mine.size >= numbers.messagesAtOnce -> no(Refusal.TooSoon)
        else -> yes(
            copy(
                chat = chat.copy(
                    messages = chat.messages + Message(
                        id = ask.id,
                        by = by.id,
                        text = text,
                        at = asOf,
                        replyTo = ask.replyTo,
                        mentions = ask.mentions.standingIn(text, numbers.mentionsInAMessage),
                    ),
                    lately = lately + (by.id to mine + asOf),
                ),
            ),
            everyone(Notice.Wrote(ask.id)),
        )
    }
}

private val LINE_BREAK = Regex("\r\n|\r|\n")

/**
 * The mentions that stand in [text]: each on places the words have, «@» first, one after another and none over
 * another; the first [most] of them. One that does not is let go and the message is written without it: a name that
 * is only words is no reason to refuse what a person wrote.
 *
 * Nothing is asked of who is named, nor of the message that is answered: a phone marks a name and quotes a message
 * only where it holds them, and what is not held (a person who is not there, a message that is gone) is plain words.
 */
internal fun List<Mention>.standingIn(text: String, most: Int): List<Mention> {
    var from = 0
    return sortedBy { it.start }.filter { mention ->
        val stands = mention.length > 1 && mention.start >= from &&
            mention.start <= text.length - mention.length && text[mention.start] == MENTION_SIGN
        if (stands) from = mention.start + mention.length
        stands
    }.take(most)
}

/** What a name in a message begins with. */
const val MENTION_SIGN = '@'

/** The length of a message, as the rules count it: characters as a person counts them, a pair of surrogates as one. */
fun String.characters(): Int = count { !it.isLowSurrogate() }

/**
 * One's own message («احذف»), or any message for a moderator. PROPOSED: the reciter holds, in his own live, what a
 * moderator holds over messages and people; the documents give it to him over people (L3c) and are silent on messages.
 */
private fun LiveState.deleteMessage(by: Asker, id: MessageId): Verdict {
    val message = chat.messages.firstOrNull { it.id == id }
    return when {
        message == null -> no(Refusal.NoSuchMessage)
        message.by != by.id && !runs(by) -> no(Refusal.NotAModerator)
        else -> yes(
            copy(chat = chat.copy(messages = chat.messages - message)),
            listOfNotNull(
                everyone(Notice.MessageGone(id)),
                thoseWhoRun(Notice.ReportsChanged).takeIf { message.reports.isNotEmpty() },
            ),
        )
    }
}

/**
 * «أعجبني» and «لم يعجبني» (30 December 2026). Of another's message, while the chat is on, by anyone who may write in
 * it: so one who was stopped from writing is silent here too. A person holds one of the two at most; the other goes
 * with the press. It hides nothing and tells nobody: the message is another, and each phone is sent its own cut of it.
 */
private fun LiveState.react(by: Asker, id: MessageId, reaction: Reaction?): Verdict {
    val message = chat.messages.firstOrNull { it.id == id }
    val now = message?.reactionOf(by.id)
    return when {
        !chat.open -> no(Refusal.ChatClosed)
        by.id in chat.stopped -> no(Refusal.StoppedFromWriting)
        message == null -> no(Refusal.NoSuchMessage)
        message.by == by.id -> no(Refusal.NotYourOwn)
        now == reaction -> no(Refusal.AlreadySo)
        else -> {
            val becomes = message.copy(
                likes = if (reaction == Reaction.Like) message.likes + by.id else message.likes - by.id,
                dislikes = if (reaction == Reaction.Dislike) message.dislikes + by.id else message.dislikes - by.id,
            )
            yes(copy(chat = chat.copy(messages = chat.messages.map { if (it.id == id) becomes else it })))
        }
    }
}

/** What [person] said of this message with a press, or null for nothing. */
internal fun Message.reactionOf(person: PersonId): Reaction? = when (person) {
    in likes -> Reaction.Like
    in dislikes -> Reaction.Dislike
    else -> null
}

/** "A person stopped from writing stays stopped until the live ends." */
private fun LiveState.stopWriting(by: Asker, person: PersonId): Verdict = when {
    !runs(by) -> no(Refusal.NotAModerator)
    person == by.id -> no(Refusal.NotYourOwn)
    isReciter(person) -> no(Refusal.NotTheReciterEver)
    person !in people && chat.messages.none { it.by == person } -> no(Refusal.NoSuchPerson)
    person in chat.stopped -> no(Refusal.AlreadySo)
    else -> yes(copy(chat = chat.copy(stopped = chat.stopped + person)), onlyTo(person, Notice.StoppedWriting))
}

// Reports. "One person's reports of a message count once. Nobody is shown who reported."

private fun LiveState.reportsOf(about: Reported): Map<PersonId, Moment>? = when (about) {
    is Reported.AMessage -> chat.messages.firstOrNull { it.id == about.id }?.reports
    is Reported.APerson -> chat.reportedPeople[about.id] ?: emptyMap<PersonId, Moment>().takeIf { about.id in people }
}

private fun LiveState.withReports(about: Reported, reports: Map<PersonId, Moment>): LiveState = when (about) {
    is Reported.AMessage -> {
        val messages = chat.messages.map { if (it.id == about.id) it.copy(reports = reports) else it }
        copy(chat = chat.copy(messages = messages))
    }
    is Reported.APerson -> {
        val others = chat.reportedPeople - about.id
        copy(chat = chat.copy(reportedPeople = if (reports.isEmpty()) others else others + (about.id to reports)))
    }
}

private fun LiveState.isOwn(by: Asker, about: Reported): Boolean = when (about) {
    is Reported.AMessage -> chat.messages.any { it.id == about.id && it.by == by.id }
    is Reported.APerson -> about.id == by.id
}

/** What everyone is told when the reports of [about] went from [before] to [after]: hidden at three, or shown again. */
private fun LiveState.hiding(about: Reported, before: Int, after: Int): Tell? {
    val limit = numbers.reportsThatHide
    return when {
        about !is Reported.AMessage -> null
        before < limit && after >= limit -> everyone(Notice.MessageHidden(about.id))
        before >= limit && after < limit -> everyone(Notice.MessageShownAgain(about.id))
        else -> null
    }
}

/**
 * «بلّغ». PROPOSED (the map of stage 5, point 12): a report of a person reaches those who moderate as a row with no
 * message, and hides nothing.
 */
private fun LiveState.report(by: Asker, about: Reported): Verdict {
    val reports = reportsOf(about)
    return when {
        reports == null -> no(if (about is Reported.AMessage) Refusal.NoSuchMessage else Refusal.NoSuchPerson)
        isOwn(by, about) -> no(Refusal.NotYourOwn)
        by.id in reports -> no(Refusal.AlreadySo)
        else -> yes(
            withReports(about, reports + (by.id to asOf)),
            listOfNotNull(
                onlyTo(by.id, Notice.ReportReceived),
                thoseWhoRun(Notice.ReportsChanged),
                hiding(about, reports.size, reports.size + 1),
            ),
        )
    }
}

private fun LiveState.takeBackReport(by: Asker, about: Reported): Verdict {
    val reports = reportsOf(about)
    val mine = reports?.get(by.id)
    return when {
        reports == null || mine == null -> no(Refusal.NothingThere)
        asOf - mine > numbers.takeBackWithin -> no(Refusal.TooLate)
        else -> yes(
            withReports(about, reports - by.id),
            listOfNotNull(thoseWhoRun(Notice.ReportsChanged), hiding(about, reports.size, reports.size - 1)),
        )
    }
}

/** «أبقِها»: "clears the reports and shows it again". */
private fun LiveState.keep(by: Asker, about: Reported): Verdict {
    val reports = reportsOf(about)
    return when {
        !runs(by) -> no(Refusal.NotAModerator)
        reports.isNullOrEmpty() -> no(Refusal.NothingThere)
        else -> yes(
            withReports(about, emptyMap()),
            listOfNotNull(thoseWhoRun(Notice.ReportsChanged), hiding(about, reports.size, 0)),
        )
    }
}
