# The live's rules

What a live is in, who is in it, and what each of them may ask of it in each state: the rules as `:core:live` builds them, in the form a person can read. The code is the same on the phone, which shows or hides a control, and where it is believed, which refuses ([ADR 0054](../adr/0054-accounts-roles-and-live-reminders-on-firebase.md)). It has no network, no clock of its own and no library.

**Where this comes from.** The brief, sections 3 and 7.1 to 7.8 and 7.11; the answers, points 11 to 17 and round 2; [ADR 0038](../adr/0038-design-v10-answers.md), [ADR 0040](../adr/0040-roles-and-access.md), [ADR 0041](../adr/0041-round-2-and-the-apps-own-update.md) and [ADR 0054](../adr/0054-accounts-roles-and-live-reminders-on-firebase.md); [testing/live.md](../testing/live.md), whose layer 1 is this page's test plan. Where those are silent the code takes a proposal, and every one of them is marked **proposed** here and gathered in [the last part](#proposed). A proposal is engineering's reading, built so that the rules are whole; it is the owner's to change, and what he has ruled since is under [Ruled](#ruled).

**Not here.** Any screen, any server, the voice. The rules of verse tracking (its modes, its range, what an unsure engine shows) are `:core:tracking`'s; this page has only the place moved by hand.

## How the rules are asked

One function: a live and an event give either the live as it is next with what must be told to whom, or a refusal that says why (`LiveState.decide(event)`).

- **An event** is a person's request, or one of three things the service raises itself: time passed, a phone's connection dropped, a role changed.
- **Every event carries the service's moment.** The rules have no clock, and the passing of time is an event like any other, so a test makes it as it makes a request (the map of stage 5, point 36: proposed there, taken here). A moment earlier than the live's own is read as the live's own: time never goes back.
- **Who asks is what the service knows:** the account, its role and the phone, read from the checked sign-in and never from the request. "A role is granted, never claimed."
- **A refused request changes nothing.** The answer carries only what the time of the request had already brought.
- **Arriving twice, late or out of order.** A request that arrives twice finds its work done and is refused as "already so"; a message has an id its phone made, so it is one message. A request is judged on the live as it is when it arrives, whatever its phone saw when it was sent. A drop that arrives after its phone came back is ignored. The live at a moment does not depend on how often the service said that time passed.
- **What is told** goes to everyone in the live, to those who run it (the reciter and the moderators), to the reciter alone, to one person, to the people who asked to be reminded, or to the service itself. No notice carries who asked a question, who reported or who blocked.

## The states

The design names two, تلاوة and استراحة (the brief, 7.1). Around them:

| State | What it is | How it is left |
|---|---|---|
| Scheduled | Announced for a later hour | Ten minutes before its hour (**proposed**, the map's point 42) it is about to begin; or its reciter begins it early |
| About to begin | A little before its hour, and those who asked are reminded; or a live set for "now", whose reciter is in his check (S2) | Its reciter begins it, early or late, and those who asked are told again. An hour after its hour with nobody beginning it, it ends as not begun (**proposed**) |
| تلاوة | Only the reciter is heard | The reciter stops for a break, or ends it; or his connection is gone for ten seconds |
| استراحة | The open microphones of the stage are heard, the reciter's among them once he opens it | The reciter presses play, or ends it; or his connection is gone for ten seconds |
| استراحة, the reciter away | The live waits for him. He is not heard. The fixed ayah is the last one recited | He returns, and it is a break until he presses play; a moderator ends it; with no moderator in it, it ends by itself |
| Ended, the chat kept | No sound and no stage: the chat alone, for two hours, when the reciter chose so (S7) | The two hours pass; whoever holds its switch closes it; or none of them is left in it (**proposed**, the map's point 37) |
| Ended | The live holds no chat text, no report and nobody | Never |

A live starts in تلاوة with the chat off and its reciter alone on the stage, his microphone open. His microphone is his to close and to open from there, in both states; a break closes it, and going on opens it ([Ruled](#ruled), 2).

## The people

| Who | In the rules |
|---|---|
| A visitor | Not signed in. Listens, inside the live or from its card, and is counted. Everything else is refused with "needs an account" |
| A phone listening from the card | «استمع». Whoever its person is, that phone counts as a listener and can do nothing else. Opening the live from the card, or going back to it, is the same connection changing its way |
| A member | Signed in, inside. Raises a hand, writes, asks, reports, blocks |
| On the stage | Holds one of the nine seats, on the phone the request came from |
| A moderator | A «مشرف» or a «مشرف أول» inside the live, and an owner (**proposed**). One who only listens from the card is not moderating |
| The reciter | The person who set this live: a «قارئ», or an owner (**ruled**, 26 December 2026), while he holds a role that may recite. Another reciter in his live is a member, and another owner a moderator |
| A removed person | Every request of theirs is refused until the live ends |

A person may be in a live from any number of phones and is one person in it (**proposed**, the map's point 9). The rules know a person's role as the service gave it with the request; a change of role reaches a live at once, also for a person who asks nothing.

## The order a request is judged in

The first that applies is the answer.

1. The live has ended: refused, "ended".
2. The person was removed from it: refused, "removed".
3. It has not begun: refused, "not begun" (only beginning it is possible). In the kept chat, anything but coming, going and the chat's own requests: refused, "ended".
4. The person: a visitor, "needs an account"; a phone that is not in the live, "not in the live"; a phone listening from the card, "listening only". Entering needs none of this, and leaving needs only a phone that is in.
5. Their part: "not the reciter", "not a moderator".
6. The state of the live and of what is asked about.

## What each state allows whom

"Those who run it" are the reciter and the moderators. "Anyone inside" is signed in and inside. Where a cell names a reason, the request is refused with it.

### The state and the end

| Request | Who | When |
|---|---|---|
| Set a live | A «قارئ»; an owner (**ruled**) | At any time, for an hour that has not passed ("the hour has passed", **proposed**). Anyone else: "not a reciter". Whoever sets it is its reciter |
| Change a live's plan and hour | Whoever set it, while he may still recite; an owner (**proposed**) | Before it begins, to an hour that has not passed. Begun: "already begun". Over: "ended". Anyone else: "not the reciter"; its setter with no role that recites: "not a reciter" |
| Cancel a live | Whoever set it, whatever role he now holds; an owner (**proposed**) | Before it begins. Begun: "already begun" (it is ended, not cancelled). Over: "ended" |
| Begin | The live's reciter, still a «قارئ» or an owner | Scheduled, or about to begin. Anyone else: "not the reciter"; with neither role any more: "not a reciter" |
| Stop for a break | The reciter | تلاوة |
| Play | The reciter | استراحة. In the same step the chat closes and every microphone but his closes |
| End | The reciter | At any time. With the chat kept for two hours, or not |
| End | A moderator | Only while the reciter is away; otherwise "the reciter is here". A moderator's end keeps no chat (**proposed**: the choice is drawn for the reciter alone) |

### Coming and going

| Request | Who | When |
|---|---|---|
| Enter, inside or from the card | Anyone, a visitor too | While the live runs. Inside only, in the kept chat. A removed person: "removed" |
| Leave | Anyone whose phone is in | The phone's seat and raised hand go with it. A reciter who leaves is a reciter whose connection dropped (**proposed**) |

### The stage of nine

| Request | Who | When |
|---|---|---|
| Raise the hand | Anyone inside who is not on the stage | In both states. A full stage does not refuse it: the request waits, and the person is told the stage is full now |
| Take the hand back | Whoever raised it | While it is raised |
| Accept, decline | Those who run it | In a break ("answered in the break"); while reciting: "not during the recitation". Never one's own request, a moderator's neither. Accepting on a full stage: "the stage is full", and the request stays |
| Leave the stage | Whoever is on it | The reciter: "not for the reciter" |
| Open the microphone | Whoever is on the stage, from the phone the seat is on; the reciter from any of his | In a break. While reciting: the reciter alone; for anyone else "only the reciter is heard", whatever an app sends |
| Close the microphone | Whoever is on the stage | In both states |
| Mute a person, take them off the stage | Those who run it | Never the reciter. The person is told, and a muted person can open the microphone again |
| Remove a person from the live | Those who run it | Never the reciter. Also in the kept chat. The person is told, loses seat and hand, and cannot return to this live |

- An accepted person sits with the microphone closed: the app asks the phone for it first (X2). **The app then opens it by itself, and again at each pause** (the owner, 27 December 2026: "When the reciter pause the mic for them open"), by the same request as a press, "Open the microphone": these rules did not change for it. When, and when not, is [the page's](screens/live.md#when-it-opens).
- Never more than nine on the stage with the reciter, and nobody on it whom somebody else did not accept.
- A moderator may mute, take down, stop or remove another moderator: the documents protect the reciter only, and the rules add nothing.

### The chat

| Request | Who | When |
|---|---|---|
| Turn the chat on or off | The reciter | In both states. Pressing play turns it off |
| Turn the chat on or off | A moderator | Only while the reciter is away; otherwise "the reciter is here". In the kept chat the reciter and the moderators hold it, and turning it off ends it (**proposed**, point 37) |
| Write | Anyone inside | While the chat is on, unless stopped. At most 300 characters; line breaks become spaces; nothing but spaces is refused. An eleventh message within fifteen seconds is "too soon". It may answer one message and name up to five people (below) |
| Delete a message | Its writer; those who run it | At any time |
| Stop a person writing | Those who run it | Never the reciter. Until the live ends, its kept chat included |
| Report a message | Anyone inside, but its writer | Once for each person. The third different person hides it from everyone |
| Report a person | Anyone inside, about someone in the live | Once for each person. It reaches those who run the live as a row with no message, and hides nothing (**proposed**, the map's point 12) |
| Take a report back | Whoever made it | For five seconds |
| Keep («أبقِها») | Those who run it | Clears the reports; a hidden message shows again |
| Say «أعجبني» or «لم يعجبني» of a message, or take it back | Anyone inside with an account, but its writer | While the chat is on, the kept chat too, unless stopped from writing. One of the two for each person: the one takes the other's place. The same again is "already so" |
| Block a person | Anyone inside | Never the reciter, nor one who runs the live and is in it: their words say what is happening in it. The live does not change: the list is the account's, kept across lives. Only the one who blocked, and the service, are told |

- The messages stay in the live while the chat is off, and go when the live ends: at the end itself, or at the end of the kept chat.
- **«أعجبني» and «لم يعجبني»** (30 December 2026; ours, the design draws neither). They hide nothing, tell nobody and move no message: a message is hidden by reports alone. They are kept with the message, as who reported it is, and go with it, with the live, and with the account of whoever said them. Nobody is ever sent who said either. Everybody is sent how many liked a message; **how many did not like it is sent only to those who run the live,** and not to its writer: a count against a person, before everybody, is the guilt the app does not deal in, and for whoever runs the live it is one more sign of a message to look at, lighter than a report. There is no guard of their own against pressing often: a press changes one message's record, and the room is told of the chat twice a second at most, whatever is pressed.
- **An answer, and a name** (30 December 2026; ours, the design draws neither, after the owner asked for them: "reply to a message in the chat with mentions"). A message may say which one message it answers (`replyTo`) and where in its words people are named (`mentions`: whose name, where it begins, how long it is, counted as the words' own places, with «@» first). Both are part of the message and go with it: with the message, with the live, and a name with the account of whoever was named, whose name then stays in the words as words. They tell nobody: no notice is sent, and nothing of it is known outside the live.
  - **The rules ask nothing of the other message and nothing of the person named.** A write is judged with that one message alone ([live-chat-apart.md](live-chat-apart.md)), so it is not asked whether the answered message is still there nor whether the person named is in the live. An answer to a message that is gone is written all the same; a phone shows what a message answers only while it holds it, and «رسالة لم تعد هنا» otherwise. Being named gives nobody anything: no leave, no place, no sound.
  - **A name that does not stand is let go, and the message is written:** one that does not begin at «@», runs past the words, is no longer than its sign, or lies over the name before it. At most five stand, in the order of the words. An ask in which a name is not a name at all (no person, no number) is malformed, as any other.
- **No waiting between messages, and a guard against one person who floods** (28 December 2026): ten messages within any fifteen seconds, for whoever writes, and the next is refused as "too soon" until the first of the ten is fifteen seconds old. It is a message every second and a half, kept up for fifteen seconds: short answers come in bursts of three to five, and nobody who types reaches ten. A message that was deleted since counts, whoever deleted it. One that is sent again because its answer was lost is "there already", and never "too soon". The design leaves the number to engineering and asks that it be "far above normal use" and say only «تمهّل قليلًا». **On the phone** (since 31 December 2026; the answers, A5, and K6): the refused words are in the field again, «تمهّل قليلًا» stands under it, and the field sends nothing for the guard's fifteen seconds, after which the live is sure to take a message. Nothing counts down. Where the person had typed on meanwhile, the refused message stays in the list as one that was not sent.
- The reciter holds, in his own live, what a moderator holds over people and messages (**proposed**; the documents give it to him over people, L3c, and are silent on messages). The nudge is the one thing he does not hold.
- An owner who recites loses nothing an owner may do in a live: he holds a moderator's acts as an owner does anywhere, and they are the ones the reciter holds. Nobody mutes, takes down, stops or removes him, another owner neither.

### The place, the questions and the nudge

| Request | Who | When |
|---|---|---|
| Move the place | Those who run it: the reciter's press on an ayah, or «أنا هنا»; a moderator by hand | While reciting. In a break: "the place is held" (**proposed**). The ayah that is set already is set again (**decided**, 28 December 2026): the Mac that hears him may have gone on in that second |
| Hear an ayah | Nobody: the program on the Mac that hears the reciter ([realtime.md](realtime.md#the-wheel-that-follows-him)), by the tracking's rules | While reciting, and only on the count of places a person has put as it is now. In a break only where it rests on the last place: it is then the ayah he ended with, a moment late |
| Show an ayah («اعرضها») | The reciter | While reciting it is the fixed ayah of the next break, and nobody is told yet; in a break it is shown at once |
| Ask about an ayah | Anyone inside | In both states. One for each person, ayah and subject; the subject must be one of the live's |
| Take a question back | Whoever asked | For five seconds |
| Nudge | A moderator | While reciting; one in ten seconds for each moderator; told to the reciter alone, with who nudged. An owner who recites: "not for the reciter" (a nudge is to him, and he does not nudge himself) |
| Take a nudge back | The moderator | For five seconds; it does not allow another sooner. The reciter is told whose is gone: another's stays |

- **Listeners never see a guessed verse.** While reciting they are shown the place; in a break, the fixed ayah. Either was set by the reciter or a moderator, or was heard and taken by the tracking's rules ([tracking-rules.md](tracking-rules.md)), or it is nothing.
- **A person's word is never undone by an ayah that was heard before it** (28 December 2026). The live counts the places a person has put (`placeCount`), and an ayah that was heard says which count it stands on. On another count it is "too late".
- **A heard ayah does not raise the live's number while he recites,** so no phone asks for it: each has it from the live's own room. One that settles a break's ayah does raise it.
- **A live that begins may begin with its place,** and that is no guess (27 December 2026). The rules set none by themselves. The reciter's page asks for the first ayah of the portion he announced, by «ابدأ البث», where the check had named that ayah to him beside the button: he said what he recites, was shown where it begins, and pressed. Refused or lost, the live has no place, as before.
- **The fixed ayah of a break** is the one the reciter chose while reciting, or else the last place set. A choice does not outlive its break.
- **A question shows no name.** Those who run the live are told a count for the ayah and the subject. Who asked stays with the service.
- **A nudge shows the reciter whose it is** (S3c; 27 December 2026). His phone alone is sent that moderator's name, with the notice and not after it. So a moderator who only listens is known to him by nudging and by nothing else, and to everybody else not at all.

## What happens by itself

| When | What |
|---|---|
| Ten minutes before a scheduled live's hour | It is about to begin, and those who asked are reminded |
| An hour after the hour of a live nobody began | It ends as not begun (**proposed**). Those who were told it is about to begin are told that it is not so (**proposed**) |
| A live that is about to begin is cancelled, or moved to an hour that is not near | Those who were told it is about to begin are told that it is not so. Moved, they are reminded again ten minutes before its new hour; one that stays near is told of once |
| A phone's connection drops | Its microphone closes at once. Its person stays in the live, and counted, for thirty seconds (the time the phone keeps trying; **proposed**, point 34); then the phone is out, with its seat and its hand. *When it dropped* is below |
| The reciter is in the live from no phone for ten seconds | استراحة, the reciter away. Everyone is told. Nobody else can become the reciter |
| The reciter returns | Within the ten seconds, nothing happened. Later: «عاد القارئ», and a break until he presses play |
| The reciter is away and a moderator is in the live | It stays open, with no limit |
| The reciter is away and no moderator is in it | It ends ten minutes after he dropped, or after the last moderator left if that was later, however many listen ([Ruled](#ruled), 3) |
| Two hours after a live that kept its chat | The chat's text and its reports are gone |
| A live that repeats ends, or is not begun | The service is told its next time: the next day of the repeat, the same minute of the reciter's own day, and the hizb after the last one recited (the same portion, when nothing was recited) |

**When a phone dropped** (engineering's, 27 December 2026). Nobody sees a cut begin: the service knows only when it last heard a phone, and a cut may have begun at any moment after that. So the thirty seconds and the ten are counted from when the phone was next due to be heard, which is thirty seconds after its last word for a listener's and three for the reciter's ([realtime.md](realtime.md), "What it costs, and how late"). Nobody then loses a hand, a seat or a live to a cut shorter than the rules promise, and somebody who is really gone is counted a little longer. The ten minutes go with it: a live nobody attends ends ten minutes and three seconds after its reciter's last word.

**Who is a listener** (**proposed**; the map's point 34 found no definition): every person in the live other than its reciter, inside or from the card, signed in or not, on the stage or not, each counted once whatever the number of their phones.

**A role that changes in the middle of a live** takes effect at once. A moderator who becomes a member loses the tools and keeps the seat. A reciter who loses the role while his live runs is a reciter who is away, from that second, and does not become this live's reciter again if the role returns (**proposed**, the map's point 18). "The role" is either that may recite: an owner who is made a member while he recites is away from that second, and a «قارئ» whom the server makes an owner goes on reciting.

**A live that repeats.** The hour is the reciter's local hour, so the rules keep his own day and the minute of it; which moment that is belongs to whoever knows his time zone. After a hizb comes the next, after a juz the hizb after its second, after the sixtieth the first (**proposed**). After a surah or a range the next hizb cannot be said without the Quran's data, and the service fills it.

## A live's place in the schedule

Added with the schedule's own service ([realtime.md](realtime.md), "The schedule, on Firebase"), so that the stand-in and the service refuse with one reason.

| Rule | What it says |
|---|---|
| A plan (`planFault`) | A title of 1 to 60 characters once the spaces around it are gone (**proposed**); a hizb of the sixty, a juz of the thirty, a surah of the 114, or a range whose first ayah is not after its last; a minute of the day; a day chosen when it repeats on chosen days; and, when it does, **its own day among them** (the main session's ruling, 26 December 2026: the repeat only says which day follows a time, so "on Monday, repeating: Friday" would be one Monday and then every Friday, which no reciter means. The weekday is the plan's own day's, on the reciter's calendar. A repeat's next time is always one of its days, so only a plan that is sent can have this fault). A plan with a fault is never said to a person as a refusal: the page that writes it holds itself to this, and one that reaches the service is a request the app should never have sent |
| The hour (`openLive`, `replan`) | Not one that has passed: "the hour has passed" (**proposed**) |
| Changing and cancelling (`mayReplan`, `replan`) | As the table of "The state and the end" has it. A change gives the live its new plan and hour, and it is about to begin again only from ten minutes before the new hour. The same function says it on a phone, which shows or hides the two controls |
| «ذكّرني», and "tell me of every live" (`reminderRefusal`) | A signed-in person's, for a live that has not begun. A visitor: "needs an account" (a reminder is sent to a phone, and a phone's address is kept only with an account; ADR 0054, amended). A live that has begun: "already begun"; one that is over or was never there: "no such live". Taking one back is refused only for a live that is gone |
| Called off (`Notice.CalledOff`) | To those who asked and were told that a live is about to begin: it is not so any more. Their phones take down what they showed |

## The numbers

Each is a field of one value (`LiveNumbers`), with the design's number as its start, so that a test can change any of them (the map's point 35: proposed there, taken here). The service may change the two that end an unattended live (ADR 0038).

| Number | Start |
|---|---|
| Seats on the stage, with the reciter | 9 |
| The reciter is away after | 10 seconds |
| An unattended live ends after | 10 minutes |
| The longest message; its counter shows from | 300 characters; 250 |
| One person's messages within fifteen seconds | 10 |
| Reports that hide a message | 3 |
| One nudge in | 10 seconds |
| «تراجع» | 5 seconds |
| The wheel returns after | 20 seconds |
| Joining gives up after; a lost connection gives up after | 10 seconds; 30 seconds |
| The chat kept after a live | 2 hours |
| Subjects of a question | 2 to 6 |
| Reminded before the hour (**proposed**) | 10 minutes |
| The longest title of a live (**proposed**) | 60 characters |
| Not begun after its hour (**proposed**) | 1 hour |
| Asking to recite again after a decline | 7 days |

## Roles: who gives and takes which

One pure function too (`changeRole`): who asks, whose role, which role. A person holds one role (the answers, round 2). Taking a role away is making the person a member.

| Who | Can give and take away |
|---|---|
| The top owner | What an owner can; and takes ownership from an owner, who becomes a member |
| An owner | «قارئ», «مشرف», «مشرف أول» |
| «مشرف أول» | «قارئ» and «مشرف» |
| «مشرف», «قارئ», a member, a visitor | Nothing |

Refused, each with its own reason:

- Changing one's own role, whoever one is.
- Anything, by a person who gives nothing.
- Giving a role to a visitor; making anyone a visitor.
- Anything about the top owner: nobody removes him.
- Making an owner: the server only, never the app.
- Taking ownership from an owner by anyone but the top owner; and making an owner anything but a member.
- Making or unmaking a «مشرف أول» by a «مشرف أول».
- Giving a person the role they hold.

Every change that is given comes with its line for the record (who, to whom, from what, to what, when), and says whether it is quiet: a role lost is one quiet line, a role given is a line and a notification.

**An owner needs no role to recite** (**ruled**): he sets and begins a live as an owner, and this table gives him nothing more for it. A person still holds one role.

**The list of everyone** is the owners'. A «مشرف أول» has no list and finds one person at a time; he sees full names, and only owners see an email.

## The request to become a reciter

ADR 0054. Its states: being written, sent, in conversation, accepted, declined, taken back. Its texts, and how long they are kept, are the service's; the rules hold whose request it is, where it stands, since when, and whether its room is open.

| Request | Who | When |
|---|---|---|
| Begin writing | A member, for themselves | With no request open; a week after a decline; at once after taking one back. A person who holds a role: refused (**proposed**: a person has one role, and theirs is taken; an owner has no need to ask) |
| Send | The person | While it is being written |
| Read | The person; those who may give the reciter's role (an owner, a «مشرف أول») | The person at any time; the others once it is sent. A request still being written is its person's alone (**proposed**) |
| Write in the conversation | Either side | While it is open (sent, or in conversation). The first message makes it "in conversation". The other side is told only that there is a message |
| Open or close the room | Those who answer | While it is open |
| Enter the room | The person; those who answer | While the room is open. It closes with the request |
| Accept | Those who answer | While it is open. The role is given through the rule that gives any role, with its line for the record; if that rule refuses, the request is not accepted and says why |
| Decline | Those who answer | While it is open |
| Take back | The person | At any moment before an answer. It ends at once, and nothing of it can be read |

Everyone else is refused everything, whatever the state. Nobody answers their own request.

## An account, and the owner's page

Added with the seam to the service ([realtime.md](realtime.md)), so that the stand-in and the service refuse with one reason.

| Rule | What it says |
|---|---|
| The name people see (`nameRefusal`) | 2 to 30 characters (the answers, round 2), counted once the spaces around it are gone and every run of spaces inside it is one. It need not be unique. Nothing else is refused: what else a name may hold is not decided (the map's point 12) |
| The picture (`pictureRefusal`) | None, or one of the 36 by its number |
| The account number (`AccountNumber`) | Eight digits, the first not a zero (**proposed**, the map's point 6). Drawing it, at random and never twice, is the service's |
| Deleting one's own account (`deleteRefusal`) | Anyone signed in but an owner, whose ownership is given up first (**proposed**, the map's point 7). So nobody removes the top owner this way either |
| Holding a role (`holdsARole`) | A reciter, a moderator, a «مشرف أول», an owner, the top owner: the people who are never counted (ADR 0039) |

**The owner's page** (`houseRefusal`): who may ask what of «إدارة البيت». Giving and taking a role is `changeRole`'s, above.

| Ask | Who |
|---|---|
| The list of everyone | Owners |
| Finding one person | Owners, and a «مشرف أول» |
| The record of changes | Owners |
| What is open, and opening or closing a part | Owners ("only owners see «مفتوح له»", O4) |

| The question subjects, and setting them; the announcement line as it is kept, and writing it | Owners |

Anyone else is refused: "needs an account" for someone signed out, "not for your role" otherwise.

**What an owner sets** (since 27 December 2026; `HouseRules.kt`). Each is one pure function, compiled into the service's functions, so that the stand-in, the service and the page that writes refuse with one reason.

| Rule | What it says |
|---|---|
| A part's own state (`changePart`, `To`) | Closed, for the people named, or for everyone. The people named must have accounts (ADR 0040). Closing it or opening it for everyone lets go of the names it held. "For people" with nobody named asks for the state and not for an empty list: whoever is named already stays (**proposed**) |
| One person's switch (`changePart`, `ForOne`) | Adds a name or takes it off, and leaves everyone else as they were. On a closed part it opens the part for that person alone (**proposed**). On a part open for everyone it is refused: there is nothing to choose |
| The record's line | One for each change: who, which part, what was done, for whom where it was one person's switch, when. What is so already changes nothing and writes nothing |
| Asking before (`takesFromPeople`) | A page asks first when a change takes the part from people who have it, or lets go of those named for it |
| The question subjects (`subjectsRefusal`) | Two at least and six at most (ADR 0041); each with a name of 1 to 24 letters and a line of 0 to 48 (**proposed**: the board's longest are ten and nineteen), counted as a name people see is; no name twice. The list is asked for whole, with the list the page was showing: if the kept one is another by then, nothing is written ("changed elsewhere") |
| A subject's id | The service's, and kept through a change of name or place. A live has the subjects as they are when it begins, whenever it was set, and keeps them (`offering`): "a change shows from the next live; a live that is running keeps its subjects" |
| The announcement line (`announcementRefusal`) | One line of up to 80 letters with no link (ADR 0041), shown or not. A link is a scheme, a «www.», or a name with a dot and an ending in Latin letters (**proposed**). It is not shown with no words; hidden, it keeps them |
| Sending it to the phones (`tellingRefusal`) | An owner's press of its own (ADR 0054, amended a fourth time). The line must be shown and be the words the page read; the same words are sent once; another line a day after the last at the soonest (**proposed**) |
| Its place in the record | None: a subject or the line changed is not a line of the record of changes (**proposed**) |

**A part of the app** is closed, open for the people named, or open for everyone (ADR 0040; `PartAccess`). "The people named ... must be signed in", so for someone signed out a part is open only when it is open for everyone. The parts are the service's data.

## What a phone is sent

The service holds the whole live. A phone is sent its cut for one person on one phone (`LiveState.seenBy`), and the cut is a rule like any other, made by the same function where it is believed.

- **It cannot carry** who asked a question, who reported, or who set a place: none of its types has a field for them.
- **Everyone is sent** the state, the count of listeners, the stage, the place as listeners are shown it, the ayat shown in the breaks, and how they themselves are in the live (their way in, their seat and whether it is on this phone, their raised hand, a stop on their writing, their removal, their own questions).
- **Who runs the live** (`moderators`, 27 December 2026) is said to everyone, of the people their cut names and of nobody else: one who sits on the stage or whose words are read. So a moderator who only listens is not given away. It says that they run it now, and not which role they hold. Whoever leaves runs it no more. An app older than this passes over it; from a service older than this an app reads that nobody is named.
- **The chat** is sent to a phone that is inside, a visitor's too (**proposed**, the map's point 10): without the hidden messages, and without those of the people this account blocked. A person's own report of a message is theirs to see. A phone listening from the card is sent none.
- **Of a message's «أعجبني» and «لم يعجبني»** (30 December 2026) everybody is sent how many liked it (`likes`) and which of the two is their own (`mine`); those who run the live are also sent how many did not (`dislikes`), which nobody else's cut carries. The cut says that the service knows them at all (`reactions`): an app offers neither to a service that does not say so, and an app older than this passes over all four.
- **Of a message's answer and its names** (30 December 2026) everybody who is sent the message is sent which message it answers (`replyTo`) and whom it names and where (`mentions`). The cut says that the service knows them at all (`replies`): an app offers neither to a service that does not say so, and an app older than this passes over all three.
- **Those who run the live** (the reciter and the moderators, inside and connected) are also sent the raised hands, the questions as counts by ayah and subject, the reported messages with how many reported each, the people reported and by how many, who was stopped from writing and who was removed.
- **The ayah the reciter chose** for the next break is his alone until the break.

**Who hears what is told** (`hears`): everyone in the live; those who run it; the reciter alone; one person. What is for the people who asked to be reminded, or for the service itself, is told outside the live.

## The pass into the voice

Who is given the pass into a live's sound (`voiceRefusal`): a phone the live holds, while it runs. Refused before it begins ("not begun"), for a removed person ("removed"), for a phone that is not in it or has dropped ("not in the live"), and once it ended, its kept chat included, which has no sound ("ended"). The pass into the room of a request to recite is the request's own rule, "enter the room".

## The service's orders to the voice server

ADR 0059: the service writes an order down and a program beside the voice server carries it out ([realtime.md](realtime.md), "The service's orders to the voice server", with the numbers). What is the rules' own (`VoiceRules.kt`):

- **The kinds** (`VoiceOrderKind`): make a room, close it, give one person leave to speak, take it, mute one, remove one, set the room's word. Each names one person, or carries the state's number, or neither.
- **What undoes one that got no answer:** a room made is closed, a leave given is taken. What closes something is not undone.
- **When an order is too old** to be carried out, and **whether the program counts as there** (`VoiceNumbers`).
- **No live begins while the program is not there:** refused, "the voice is not there" (`VoiceNotThere`). It is asked after the rules' other reasons, which come first.

## Who may speak in the live's room

The voice server lets a person speak by a leave it holds, and it follows the live (`voiceFollows`; [ADR 0058](../adr/0058-the-voice-server-and-its-library.md)). The rule says, from the live as it was, the live as it is, and who holds leave, what has to be ordered:

- **Given** to a person of the stage each time they open their microphone, in a break, and to nobody else. The reciter's comes with his pass, and he holds it for as long as he is in his live, whether or not his microphone is open.
- **Taken** from everyone but the reciter when he presses play, one whose microphone is closed at that moment included, since the leave is what a changed app would use; from a person who left the stage or the live; and from the reciter who is away, who speaks again by a new pass.
- **A removed person** is put out of the room.
- It is said from who holds leave and not from the change alone, so what was not done is owed again.

## An account deleted while a live runs

(`forget`.) Nothing of its person stays in the live: they are out of it with their seat and hand, and their words in the chat, their questions, their reports and their nudge are gone, with what was reported or decided of them. A place they set stays. No notice names them. **A live whose reciter deleted his account ends** (**proposed**): he cannot return, and nobody else can become its reciter.

## Ruled

What the owner has answered since the rules were first built. Each replaced a proposal, and the rules and their tests follow it.

1. **An owner can recite** (26 December 2026: "Owner can"). Proposal 11 said that only a «قارئ» sets and begins a live, so that an owner, holding one role, could not recite. Now:
   - An owner, the top owner among them, sets and begins a live without holding «قارئ», and is then that live's reciter, with everything the reciter may do: the button between تلاوة and استراحة, the end with its choice of the kept chat, the chat's switch, «اعرضها», the seat nobody takes and the microphone that stays open.
   - He loses nothing an owner may do. In his own live that is a moderator's acts over people and messages, which the reciter holds too; the one thing left is the nudge, which is to the reciter and which he does not give himself.
   - When his connection drops he is a reciter who is away: a break after ten seconds, the moderators hold his switch and may end the live, and with no other moderator in it the live ends by itself as any does. He is not the moderator who keeps his own live open.
   - If he is made a member while he recites, he is away from that second and does not become that live's reciter again (the map's point 18, as for a «قارئ»).
   - **Not asked, and so not given:** a «مشرف أول» and a «مشرف» cannot set or begin a live. A «قارئ» who is made one of them while he recites is a reciter no longer.

2. **The reciter's microphone is his to close and to open** (27 December 2026, after his first live: "stop microfon option even when live is playing", "also allowin microhone in pause"). The brief has it open throughout (7.8, "his microphone stays open"), and no frame gave him a way to close it. Now:
   - While he recites he closes it and opens it, with no break and nothing ended. Nobody else can: the reciter is still never muted.
   - It starts closed at every break, and he opens it there when he wants to speak. This part is engineering's: a person who presses the pause at home must not be heard by surprise. It is about the reciter alone: for whoever sits with him the owner has said otherwise ([the stage](#the-stage-of-nine)).
   - Going on after a break opens it, whatever it was before.
   - Everyone in the live is shown it, as every seat's microphone is.
   - Back within ten seconds of a cut he finds it as he left it. Later the live is in a break, and it is closed.

3. **A live waits ten minutes for its reciter, however many listen** (27 December 2026: "yes 10 minuets.", asked with the case in front of him). The design's answers (point 13) also ended it as soon as fewer than three listened, at the tenth second if they were fewer already. In a house of two phones there is one listener, so a reciter whose network was gone for eleven seconds, or who closed the app and opened it again, had lost his live. Now nobody's leaving ends it either: the ten minutes do, a moderator, or he himself.

## Proposed

Where the documents were silent and the rules had to answer. Each is built and tested as written, and is the owner's to change.

From the map of stage 5:

1. **Point 9.** One account on any number of phones; one seat, on the phone the request came from; counted once.
2. **Point 12,** in part. A report of a person is a row with no message for those who run the live, and hides nothing.
3. **Point 18.** A reciter who loses the role while his live runs is away from that second; a seat stays a seat.
4. **Point 34.** Who is a listener, and that a dropped phone's person is counted for the thirty seconds it keeps trying. The map gave no proposal; this one is this page's.
5. **Point 35.** Every number is a field of one value.
6. **Point 36.** Every event carries the service's moment, and the passing of time is an event.
7. **Point 37,** in part. The kept chat has no stage and no sound; the reciter and the moderators hold its switch; it ends at two hours, when one of them closes it, or when none of them is left in it.
8. **Point 42,** in part. A scheduled live is about to begin, and reminded, ten minutes before its hour.
9. **Point 43,** in part. The next portion of a repeating live is the hizb after the last one recited, the first when there is none.
10. **Point 6,** in part. An account number is eight digits, the first not a zero.
11. **Point 7,** in part. An owner's account is not deleted from the app.
12. **Point 10,** in part. A visitor who is inside a live is sent its chat.

This page's own:

13. **An owner moderates a live he is in,** as a «مشرف أول» does by the brief's words.
14. ~~**Only a «قارئ» sets and begins a live.** A person holds one role, so an owner cannot recite: whether he should is a question for him.~~ Ruled on 26 December 2026: an owner can ([Ruled](#ruled), 1). A «قارئ» and an owner set and begin a live, and nobody else.
15. **The reciter holds a moderator's acts** over people and messages in his own live, but not the nudge.
16. **A moderator's end keeps no chat.**
17. **A reciter who leaves** without ending is a reciter whose connection dropped.
18. **A reciter whose role was taken** does not become this live's reciter again if it returns.
19. **In a break the place is not moved;** it is where the recitation left it.
20. **A live nobody began** ends an hour after its hour, so that one that repeats goes on to its next time.
21. **After the sixtieth hizb** comes the first.
22. **The moderators a reciter names** in S1 are the people he asked to attend; the list gives nobody a tool.
23. **Only a member asks to become a reciter,** and a request still being written is read by its person alone.
24. **The record of changes and the parts are the owners' to read;** a «مشرف أول» finds a person and reads neither. Since 27 December 2026 the subjects and the announcement line as they are kept too.
25. **No pass into the voice before a live begins,** its reciter's check before going live included: what S2 needs of the microphone is the phone's own.
26. **A live's place in the schedule** ("A live's place in the schedule", above): a title of 1 to 60 characters; no hour that has passed; changed by its setter while he may recite, cancelled by its setter whatever he holds, and both by an owner; never once it has begun; and "called off" for those who were told it is near.
27. **A reminder is a signed-in person's.** The seam had it as a phone's, a visitor's too; ADR 0054's amendment of 26 December 2026 keeps a phone's address only with an account, so a visitor is refused and offered the way in.
28. **What an owner sets** ("An account, and the owner's page", above): "for people" keeps those named; a switch on a closed part opens it for one person alone; how long a subject's name and line may be; what a link is; and that the record holds roles and parts and not the subjects or the line.
29. **A live whose reciter deleted his account ends** ("An account deleted while a live runs", above).

## Left for the pieces that follow

- The modes and the range of the listening engine, for those who run the live: `:core:tracking`, and request 3 of [the plan](../research/verse-tracking.md#in-five-requests).
- Whether an ayah exists in the Quran: the rules hold none of the Quran's data, and a place is checked where the text is.
- That the service sends a phone only its cut, proven from outside (layer 2 of [testing/live.md](../testing/live.md)). The cut itself is above, and the seam that carries it is [realtime.md](realtime.md).
- What a name may be (the map's point 12), a visitor's pass (point 10), and what a blocked person's voice does (point 40): not decided, not built.
