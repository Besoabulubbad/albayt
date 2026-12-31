package app.albayt.feature.live

import app.albayt.core.common.AppClock
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.Ask
import app.albayt.core.live.ChatAsk
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveView
import app.albayt.core.live.MENTION_SIGN
import app.albayt.core.live.Mention
import app.albayt.core.live.MessageId
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.Reaction
import app.albayt.core.live.Refusal
import app.albayt.core.live.Reported
import app.albayt.core.live.SeenMessage
import app.albayt.core.live.StageAsk
import app.albayt.core.live.Way
import app.albayt.core.live.characters
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.Lives
import app.albayt.core.realtime.SeenLive
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * The chat of a live for the person of this phone, whichever page shows it (design v10 L4a, L3j, L4e, S3d, S5, M6;
 * docs/specs/screens/live.md, "The chat"): what is read, what they write, and what they may do with a message.
 *
 * The live decides ([Lives.ask]): whether the chat is on, who may write in it, what is hidden and from whom. What is
 * this phone's own is what was typed on it, and that is never lost ([ChatMemory]):
 *
 * - **Typed and not sent,** it stays in the field, whatever happens around it: the chat closed, the connection gone,
 *   the page left.
 * - **Sent, it leaves the field at once** and stands in the list as on its way, in the order it was sent. What does not
 *   arrive says why, and can be tried again. While the phone is cut off it waits, and goes when the phone is back; one
 *   that was on its way when the page was left waits for its person instead, who may not want it said any more.
 * - **It is one message however often it is tried:** its id is made here, once.
 *
 * It is told of the live by [seen], as its page is, and answers with [chat].
 */
@Suppress("TooManyFunctions") // one small step for each thing the person does or the live says
internal class LiveChat(
    private val live: LiveId,
    private val lives: Lives,
    private val memory: ChatMemory,
    private val page: Page,
    private val clock: AppClock,
    private val newId: () -> MessageId = ::someId,
) {
    /** What this needs of the page it is part of. */
    interface Page {
        fun launch(work: suspend () -> Unit): Job

        /** [chat] is another. */
        fun changed()
        fun say(said: ChatSaid)
        fun signIn()
    }

    private var last: SeenLive? = null
    private var returning = false
    private var typed = ChatMemory.Typed()

    /** The chat was opened while this phone was there: by whom, and after which messages. */
    private class Opening(val line: ChatLine.Opened, val after: Set<MessageId>)

    private var openings: List<Opening> = emptyList()

    /** Those this person has just blocked: the service keeps their messages back from the next word on. */
    private var hidden: Set<PersonId> = emptySet()

    /**
     * What this person has just said of a message with a press (null: taken back): it shows at once, and stands
     * until the live is seen again after its answer, so that nothing blinks between the two. While the live has not
     * answered ([asking]) a second press on the same message waits.
     */
    private var pressed: Map<MessageId, Reaction?> = emptyMap()
    private var asking: Set<MessageId> = emptySet()

    /** Everything up to here was in sight, or was there before this person came. */
    private var read: Set<MessageId>? = null
    private var isInSight = false
    private var menu: MessageId? = null
    private var removing = false
    private var sending: Job? = null

    /** The live would take no more of this person's for now: nothing is sent until this has run out. */
    private var slowed: Job? = null

    /** The line that says how a message is answered: after which messages it stands, once it is shown here. */
    private var hintAfter: Set<MessageId>? = null
    private var hintAsked = false

    /** What the switch was turned to, until the live has answered. */
    private var turning: Boolean? = null
    private var lines: List<ChatLine> = emptyList()

    private val view: LiveView? get() = last?.view

    val chat: ChatIs
        get() {
            val now = view ?: return ChatIs(draft = typed.draft, zone = clock.timeZone)
            return ChatIs(
                isOpen = now.chatOpen,
                isTurnedOn = turning ?: now.chatOpen,
                lines = lines,
                draft = typed.draft,
                typed = typed.draft.characters(),
                longest = now.numbers.messageLength,
                countedFrom = now.numbers.messageCounterFrom,
                writing = writing(now),
                unread = if (now.chatOpen) lines.count { it.isNew } else 0,
                menu = menu?.let(::menuOf),
                zone = clock.timeZone,
                isComing = now.chatOpen && !isInside,
                replyingTo = last?.let { seen -> typed.replyTo?.let { quoted(it, seen) } },
                names = last?.let(::namesFor).orEmpty(),
                tooSoon = slowed?.isActive == true,
            )
        }

    /** A phone beside the live is sent no message: what was said is not here yet, and nothing goes from here. */
    private val isInside: Boolean get() = view?.me?.way == Way.Inside

    private val ChatLine.isNew: Boolean get() = this is ChatLine.Message && !mine && id !in read.orEmpty()

    private fun writing(now: LiveView): Writing = when {
        now.chatOpen -> when {
            !now.me.role.signedIn -> Writing.NeedsAccount
            now.me.stoppedWriting -> Writing.Stopped
            else -> Writing.Open
        }
        typed.draft.isBlank() || now.me.stoppedWriting -> Writing.Closed
        else -> Writing.ClosedOnWords
    }

    // What the live says.

    /** The live as it now is for this person; with [returning] as it was last seen, by a phone that lost it. */
    fun seen(now: SeenLive, returning: Boolean) {
        val was = view
        last = now
        this.returning = returning
        typed = memory.of(live, now.view.me.person)
        if (was != null && !was.chatOpen && now.view.chatOpen) opened(was, now.view)
        // What the live has answered is in what it sends from then on: the press has nothing more to say.
        pressed = pressed.filterKeys { it in asking }
        val there = now.view.messages.mapTo(HashSet()) { it.id }
        // A message that is gone is answered no more: what was written for it stays, as words to everybody.
        if (isInside && typed.replyTo != null && typed.replyTo !in there) typed.replyTo = null
        typed.unsent = typed.unsent.filter { it.id !in there }.map { if (was == null) it.left() else it }
        read = when {
            !isInside -> null
            isInSight -> there
            else -> read ?: there
        }
        draw()
        send()
        hints()
        page.changed()
    }

    /**
     * How a message is answered is said once on a phone, the first time an open chat with something in it is in
     * sight: after what was said until then, where it stays for as long as this page lives.
     */
    private fun hints() {
        val now = view ?: return
        val seenOpen = isInSight && isInside && now.chatOpen
        if (hintAsked || !seenOpen || now.messages.isEmpty()) return
        hintAsked = true
        page.launch {
            if (!memory.mayHint()) return@launch
            memory.hinted()
            hintAfter = view?.messages?.mapTo(HashSet()) { it.id }.orEmpty()
            draw()
            page.changed()
        }
    }

    /**
     * It stands after what this phone had seen, and not by the clock: a phone may hear of it together with what was
     * written since. Whoever opened it needs no line to say so.
     */
    private fun opened(was: LiveView, now: LiveView) {
        if (now.me.isReciter) return
        val line = ChatLine.Opened(openings.size + 1, byTheReciter = now.phase != Phase.ReciterAway)
        openings = openings + Opening(line, after = was.messages.mapTo(HashSet()) { it.id })
    }

    /** This phone is in the live no more. [over]: nobody is, and what was typed in it goes with it. */
    fun gone(over: Boolean) {
        if (over) {
            memory.forget(live)
            typed = ChatMemory.Typed()
        }
        last = null
        openings = emptyList()
        hintAfter = null
        read = null
        menu = null
        draw()
        page.changed()
    }

    private fun draw() {
        val drawn = last?.let(::linesOf).orEmpty()
        // The same words stay the same list, so that a page draws nothing anew for what else the live says.
        if (drawn != lines) lines = drawn
        if (menu?.let(::message) == null) closeMenu()
    }

    /** The messages of those not blocked, where the chat was opened between them, and last what is on its way. */
    private fun linesOf(now: SeenLive): List<ChatLine> {
        val me = now.view.me.person
        val mayWrite = now.view.chatOpen && !now.view.me.stoppedWriting && isInside
        val mayReact = now.view.reactions && mayWrite
        // A visitor answers nothing: their menu has no «ردّ» (L4e).
        val mayReply = now.view.replies && mayWrite && now.view.me.role.signedIn
        val said: List<ChatLine> = now.view.messages.filter { it.by !in hidden }.map {
            val quote = it.replyTo?.let { answered -> quoted(answered, now) }
            // What was just pressed shows before the live has answered, counted as the live will count it.
            val mine = if (it.id in pressed) pressed[it.id] else it.mine
            ChatLine.Message(
                id = it.id,
                by = writer(it.by, now),
                text = it.text,
                at = it.at,
                mine = it.by == me,
                reported = it.reportedByMe,
                likes = it.likes + one(mine == Reaction.Like) - one(it.mine == Reaction.Like),
                reaction = mine,
                dislikes = it.dislikes?.plus(one(mine == Reaction.Dislike) - one(it.mine == Reaction.Dislike)),
                mayReact = mayReact && it.by != me,
                quote = quote,
                names = it.mentions.places(),
                toMe = toMe(it, quote, me),
                mayReply = mayReply,
            ).withItsActs()
        }
        val own = typed.unsent.map {
            ChatLine.Message(
                id = it.id,
                by = writer(me, now),
                text = it.text,
                at = it.at,
                mine = true,
                sending = it.sending,
                quote = it.replyTo?.let { answered -> quoted(answered, now) },
                names = it.mentions.places(),
            ).withItsActs()
        }
        val woven = openings.fold(said) { all, opened ->
            val at = all.indexOfLast { it is ChatLine.Message && it.id in opened.after } + 1
            // One that nothing was written after says nothing beside the next.
            all.take(at) + opened.line + all.drop(at).dropWhile { it is ChatLine.Opened }
        }
        return hinted(woven) + own
    }

    /** How [message] is said to [me]: it answers one of theirs, or it names them. Never one's own. */
    private fun toMe(message: SeenMessage, quote: Quoted?, me: PersonId): ToMe? = when {
        message.by == me -> null
        quote?.by?.id == me -> ToMe.Answers
        message.mentions.any { named -> named.person == me } -> ToMe.Names
        else -> null
    }

    /** [lines] with the line that says how a message is answered, after what it was first shown after. */
    private fun hinted(lines: List<ChatLine>): List<ChatLine> {
        val after = hintAfter ?: return lines
        var at = lines.indexOfLast { it is ChatLine.Message && it.id in after } + 1
        // «فتح القارئ المحادثة» of the same place stands first.
        while (lines.getOrNull(at) is ChatLine.Opened) at += 1
        return lines.take(at) + ChatLine.Hint + lines.drop(at)
    }

    /** With what its menu holds; one that is on its way has no menu yet. */
    private fun ChatLine.Message.withItsActs(): ChatLine.Message =
        if (sending == Sending.OnItsWay) this else copy(acts = acts(this))

    private fun writer(person: PersonId, now: SeenLive): Writer {
        val face = now.faces[person]
        val part = when (person) {
            now.view.reciter -> LivePart.Reciter
            in now.view.moderators -> LivePart.Moderator
            else -> null
        }
        return Writer(person, face?.name, face?.picture, part)
    }

    /** The message [id] as one that is answered: with nothing of it where this phone does not show it. */
    private fun quoted(id: MessageId, now: SeenLive): Quoted {
        val answered = now.view.messages.firstOrNull { it.id == id && it.by !in hidden }
        return Quoted(id, answered?.let { writer(it.by, now) }, answered?.text)
    }

    private fun message(id: MessageId): ChatLine.Message? =
        lines.firstOrNull { it is ChatLine.Message && it.id == id } as? ChatLine.Message

    // What the person does.

    fun does(intent: ChatIntent) {
        when (intent) {
            is ChatIntent.Typed -> typed(intent.text)
            ChatIntent.Send -> sendTheDraft()
            is ChatIntent.Again -> again(intent.id)
            is ChatIntent.OpenMenu -> {
                menu = intent.id
                removing = false
            }
            is ChatIntent.Like -> like(intent.id)
            ChatIntent.CancelReply -> typed.replyTo = null
            is ChatIntent.Name -> name(intent.person)
            ChatIntent.CloseMenu -> closeMenu()
            is ChatIntent.Do -> act(intent.act)
            is ChatIntent.DoWith -> doWith(intent.id, intent.act)
            is ChatIntent.Turn -> turn(intent.open)
            is ChatIntent.InSight -> inSight(intent.now)
            ChatIntent.SignIn -> page.signIn()
        }
        page.changed()
    }

    /** [act] by the message's own action: only what its menu holds, and then done as from that menu. */
    private fun doWith(id: MessageId, act: ChatAct) {
        if (message(id)?.acts?.contains(act) != true) return
        menu = id
        removing = false
        act(act)
    }

    /** The switch is turned: a second press waits for the answer to the first. */
    private fun turn(open: Boolean) {
        if (turning != null) return
        turning = open
        ask(if (open) ChatAsk.OpenChat else ChatAsk.CloseChat, answered = { turning = null })
    }

    private fun inSight(now: Boolean) {
        isInSight = now
        if (now && isInside) read = view?.messages?.mapTo(HashSet()) { it.id } ?: read
        hints()
    }

    // Writing.

    /** What the field holds now: one paragraph, and no longer than a message may be. */
    private fun typed(text: String) {
        val longest = view?.numbers?.messageLength ?: return
        typed.draft = text.replace(LINE_BREAK, " ").first(longest)
        // A name that was written over is words again.
        typed.picked = typed.picked.filter { it.token in typed.draft }
    }

    private fun sendTheDraft() {
        val text = typed.draft.trim()
        if (view?.let(::writing) != Writing.Open || text.isEmpty() || slowed?.isActive == true) return
        typed.unsent += ChatMemory.Unsent(
            id = newId(),
            text = text,
            at = Moment(clock.now().toEpochMilliseconds()),
            sending = Sending.OnItsWay,
            replyTo = typed.replyTo,
            mentions = typed.picked.standingIn(text),
        )
        typed.draft = ""
        typed.replyTo = null
        typed.picked = emptyList()
        draw()
        send()
    }

    // An answer, and a name.

    /** «ردّ»: what is written next answers the message [id]. */
    fun reply(id: MessageId) {
        if (message(id)?.mayReply == true) typed.replyTo = id
        page.changed()
    }

    /**
     * Whose name the letters after «@» begin, of those this phone can name: who wrote in the chat, the newest first,
     * and who is on the stage. Nobody while nothing can be sent, or once a message names as many as it may.
     */
    private fun namesFor(now: SeenLive): List<Writer> {
        val letters = typed.draft.nameAsked() ?: return emptyList()
        val may = now.view.replies && writing(now.view) == Writing.Open && isInside &&
            typed.picked.size < now.view.numbers.mentionsInAMessage
        if (!may) return emptyList()
        val known = now.view.messages.asReversed().map { it.by } + now.view.reciter + now.view.stage.map { it.person }
        return known.asSequence().distinct()
            .filter { it != now.view.me.person && it !in hidden }
            .map { writer(it, now) }
            .filter { it.name?.startsWith(letters, ignoreCase = true) == true }
            .take(NAMES_OFFERED)
            .toList()
    }

    /** [person]'s name takes the place of the letters after «@», with a space after it to go on from. */
    private fun name(person: PersonId) {
        val now = last ?: return
        val name = namesFor(now).firstOrNull { it.id == person }?.name ?: return
        val token = "$MENTION_SIGN$name"
        val words = typed.draft.substring(0, typed.draft.lastIndexOf(MENTION_SIGN)) + token + " "
        if (words.characters() > now.view.numbers.messageLength) return
        typed.draft = words
        typed.picked = typed.picked + ChatMemory.Picked(person, token)
    }

    private fun again(id: MessageId) {
        becomes(id, Sending.OnItsWay)
        send()
    }

    /** Sends what waits, one message after another, so that they arrive in the order they were written. */
    private fun send() {
        if (sending?.isActive == true || waits() == null) return
        sending = page.launch {
            while (true) {
                val next = waits() ?: break
                answered(next, lives.ask(live, ChatAsk.Write(next.id, next.text, next.replyTo, next.mentions)))
                page.changed()
            }
        }
    }

    /** The first message that waits to be sent. Nothing is sent by a phone that is cut off: it waits for the phone. */
    private fun waits(): ChatMemory.Unsent? =
        typed.unsent.firstOrNull { it.sending == Sending.OnItsWay }.takeIf { isInside && !returning }

    private fun answered(message: ChatMemory.Unsent, answer: Answer<Unit, Refusal>) {
        when (answer) {
            is Answer.Done -> arrived(message.id)
            is Answer.Failed -> if (!returning) notSent(message.id, Problem.of(answer.cause))
            is Answer.Refused -> when (answer.why) {
                // It arrived the first time, and the word of it was lost.
                Refusal.AlreadySo -> arrived(message.id)
                Refusal.ChatClosed -> backToTheField(message)
                Refusal.TooSoon -> tooSoon(message)
                Refusal.NeedsAccount -> {
                    backToTheField(message)
                    page.signIn()
                }
                Refusal.StoppedFromWriting, Refusal.LiveEnded, Refusal.Removed, Refusal.NotInTheLive ->
                    notSent(message.id, why = null, mayAgain = false)
                else -> notSent(message.id, Problem.of(Cause.Unexpected))
            }
        }
    }

    /**
     * One who floods is told to slow down («تمهّل قليلًا», K6): the words are in the field again, and the field sends
     * nothing until the guard's own time has passed, after which the live is sure to take a message. Nothing counts
     * down.
     */
    private fun tooSoon(message: ChatMemory.Unsent) {
        backToTheField(message)
        val wait = view?.numbers?.messagesWithin ?: return
        slowed?.cancel()
        slowed = page.launch {
            delay(wait)
            slowed = null
            page.changed()
        }
    }

    /** A message that is not in the live that came with its answer was taken away as it arrived, and is not shown. */
    private fun arrived(id: MessageId) {
        typed.unsent = typed.unsent.filter { it.id != id }
        look()
    }

    /** The live as the seam now has it is read: the service's answer brings it. */
    private fun look() {
        val now = (lives.state.value as? LiveLink.In)?.seen?.takeIf { it.view.id == live }
        if (now != null) seen(now, returning = false) else draw()
    }

    /** One that was on its way when the page was left. */
    private fun ChatMemory.Unsent.left(): ChatMemory.Unsent =
        if (sending == Sending.OnItsWay) copy(sending = Sending.NotSent(why = null, mayAgain = true)) else this

    private fun notSent(id: MessageId, why: Problem?, mayAgain: Boolean = true) =
        becomes(id, Sending.NotSent(why, mayAgain))

    private fun becomes(id: MessageId, sending: Sending) {
        typed.unsent = typed.unsent.map { if (it.id == id) it.copy(sending = sending) else it }
        draw()
    }

    /** The chat closed as it was sent: its words are in the field again, unless others are being typed there. */
    private fun backToTheField(message: ChatMemory.Unsent) {
        if (typed.draft.isNotBlank()) return notSent(message.id, why = null)
        typed.draft = message.text
        typed.replyTo = message.replyTo
        typed.picked = message.mentions.map {
            ChatMemory.Picked(it.person, message.text.substring(it.start, it.start + it.length))
        }
        typed.unsent -= message
        draw()
    }

    // A message's menu.

    private fun menuOf(id: MessageId): ChatMenu? = message(id)?.let { ChatMenu(it, it.acts, removing) }

    /**
     * What this person may do with [message]: with their own, take it away; with another's, what those who run a live
     * may, and what anybody may. Nobody stops, removes or blocks the reciter, nor blocks one who runs the live: their
     * words say what is happening in it.
     */
    private fun acts(message: ChatLine.Message): List<ChatAct> {
        val me = view?.me ?: return emptyList()
        val part = message.by.part
        val reply = ChatAct.Reply.takeIf { message.mayReply }
        return when {
            message.mine -> listOfNotNull(reply, ChatAct.Delete)
            me.isReciter || me.moderates -> listOfNotNull(
                reply,
                ChatAct.Delete,
                ChatAct.StopWriting.takeIf {
                    part != LivePart.Reciter && message.by.id !in view?.running?.stoppedWriting.orEmpty()
                },
                ChatAct.Remove.takeIf { part != LivePart.Reciter },
            )
            else -> listOfNotNull(
                reply,
                dislikeOf(message),
                ChatAct.Report.takeIf { !message.reported },
                ChatAct.Block.takeIf { part == null },
            )
        }
    }

    private fun closeMenu() {
        menu = null
        removing = false
    }

    private fun act(act: ChatAct) {
        val open = menu?.let(::menuOf)?.takeIf { act in it.acts } ?: return
        // Removing a person cannot be undone: the same menu asks it once more.
        if (act == ChatAct.Remove && !removing) {
            removing = true
            return
        }
        closeMenu()
        val message = open.message
        when (act) {
            ChatAct.Reply -> reply(message.id)
            ChatAct.Delete -> delete(message)
            ChatAct.StopWriting ->
                ask(ChatAsk.StopWriting(message.by.id)) { page.say(ChatSaid.Done(act, message.by)) }
            ChatAct.Remove -> ask(StageAsk.Remove(message.by.id)) { page.say(ChatSaid.Done(act, message.by)) }
            ChatAct.Report -> report(Reported.AMessage(message.id))
            ChatAct.Block -> block(message.by)
            ChatAct.Dislike -> react(message.id, Reaction.Dislike)
            ChatAct.UndoDislike -> react(message.id, null)
        }
    }

    // «أعجبني» and «لم يعجبني».

    private fun dislikeOf(message: ChatLine.Message): ChatAct? = when {
        !message.mayReact -> null
        message.reaction == Reaction.Dislike -> ChatAct.UndoDislike
        else -> ChatAct.Dislike
    }

    /** The hand at a message's end: said, or taken back where it was this person's already. */
    private fun like(id: MessageId) {
        val message = message(id)?.takeIf { it.mayReact } ?: return
        react(id, Reaction.Like.takeIf { message.reaction != Reaction.Like })
    }

    /**
     * [reaction] of the message [id], or with null neither: it shows at once, and goes back if the live did not take
     * it. One press at a time for a message: the next waits for the answer, so that two never arrive out of order.
     */
    fun react(id: MessageId, reaction: Reaction?) {
        if (id in asking || message(id)?.mayReact != true) return
        asking = asking + id
        pressed = pressed + (id to reaction)
        draw()
        val undone = {
            pressed = pressed - id
            draw()
        }
        ask(ChatAsk.React(id, reaction), answered = { asking = asking - id }, undone = undone) {
            if (reaction == Reaction.Dislike) page.say(ChatSaid.Disliked)
        }
    }

    private fun delete(message: ChatLine.Message) {
        if (message.sending == Sending.Arrived) return ask(ChatAsk.DeleteMessage(message.id))
        typed.unsent = typed.unsent.filter { it.id != message.id }
        draw()
    }

    /** «بلّغ», of a message or of a person in the live. */
    fun report(about: Reported) = ask(ChatAsk.Report(about)) { page.say(ChatSaid.ReportSent(about)) }

    /** «تراجع». */
    fun takeBack(about: Reported) = ask(ChatAsk.TakeBackReport(about))

    /** «احجب»: their messages go from this phone at once, and come back if the service did not take it. */
    fun block(person: Writer) {
        hidden = hidden + person.id
        draw()
        val shown = {
            hidden = hidden - person.id
            look()
        }
        // Once it is done the service sends nothing of theirs: so whoever takes the block back sees them again.
        ask(ChatAsk.Block(person.id), undone = shown) {
            shown()
            page.say(ChatSaid.Done(ChatAct.Block, person))
        }
    }

    private fun ask(ask: Ask, answered: () -> Unit = {}, undone: () -> Unit = {}, done: () -> Unit = {}) {
        page.launch {
            val answer = lives.ask(live, ask)
            answered()
            when (answer) {
                is Answer.Done -> done()
                is Answer.Failed -> {
                    undone()
                    page.say(ChatSaid.NotDone(Problem.of(answer.cause)))
                }
                is Answer.Refused -> when (answer.why) {
                    // It is so already: the press arrived twice, or somebody else did it first.
                    Refusal.AlreadySo, Refusal.NoSuchMessage, Refusal.NothingThere -> Unit
                    Refusal.NeedsAccount -> {
                        undone()
                        page.signIn()
                    }
                    else -> {
                        undone()
                        page.say(ChatSaid.NotDone(null))
                    }
                }
            }
            page.changed()
        }
    }

    private companion object {
        val LINE_BREAK = Regex("\r\n|\r|\n")

        fun one(so: Boolean): Int = if (so) 1 else 0

        /** How many people are offered at once after «@»: what a row shows without being a list to search. */
        const val NAMES_OFFERED = 8

        /** The longest run of letters after «@» that is still taken for the beginning of a name. */
        const val NAME_ASKED = 30

        fun List<Mention>.places(): List<IntRange> = map { it.start until it.start + it.length }

        /**
         * The letters after the last «@», while it begins a word and nothing but letters of one word follows it: a
         * name is being asked for. Null otherwise.
         */
        fun String.nameAsked(): String? {
            val at = lastIndexOf(MENTION_SIGN)
            val begins = at == 0 || at > 0 && this[at - 1].isWhitespace()
            return substring(at + 1).takeIf { begins && it.length <= NAME_ASKED && it.none(Char::isWhitespace) }
        }

        /**
         * Where each chosen name stands in [text], in the order of the words: the first place its letters stand
         * whole, with no letter after them, that no other name has taken. One that stands nowhere names nobody.
         */
        fun List<ChatMemory.Picked>.standingIn(text: String): List<Mention> =
            fold(emptyList<Mention>()) { taken, pick ->
                val length = pick.token.length
                val at = generateSequence(text.indexOf(pick.token)) { text.indexOf(pick.token, it + 1) }
                    .takeWhile { it >= 0 }
                    .firstOrNull { at ->
                        val whole = at + length == text.length || !text[at + length].isLetterOrDigit()
                        whole && taken.none { at < it.start + it.length && it.start < at + length }
                    }
                if (at == null) taken else taken + Mention(pick.person, at, length)
            }.sortedBy { it.start }

        /** The first [longest] characters, as the rules count them, and no half of one. */
        fun String.first(longest: Int): String {
            // No character is more than two of what a string is made of.
            val enough = take(longest * 2 + 1)
            val starts = enough.indices.filter { !enough[it].isLowSurrogate() }
            return if (starts.size <= longest) enough else enough.substring(0, starts[longest])
        }

        @OptIn(ExperimentalUuidApi::class)
        fun someId() = MessageId(Uuid.random().toString())
    }
}
