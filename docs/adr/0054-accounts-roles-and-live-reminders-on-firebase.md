# 0054 — Accounts, roles and the live's reminders live in Firebase; the voice server stays on the owner's Mac

- **Status:** accepted
- **Date:** 2026-12-26
- **Deciders:** the owner
- **Tags:** live, accounts, privacy, firebase
- **Amends:** [0036](0036-design-v10-final.md) and [0040](0040-roles-and-access.md) (where accounts and roles live), [0045](0045-reminders-are-kept-on-the-phone-and-set-by-its-alarm.md) (the live's reminders)

## Context and problem statement

ADR 0036 and ADR 0040 put accounts and roles in "our own small service", on the owner's MacBook while the live is built, and refused Firebase for roles. The map of stage 5 ([stage-5-map.md](../specs/stage-5-map.md)) put what that means to the owner: an account could be made or read only while the laptop is awake, the names and emails of real people would sit in a file on it, and in stage 5 nobody would be told that a live began until they opened the app. On 26 December 2026 he answered:

> "let's think of a way. An easy way for user and easy to get back their account. Whatever Google or other own approach."
> "accounts can sit in firebase no problem i think."
> "voice server run on my mac"
> "real-time reminders on firebase maybe? With push notification. We need something nice."

## Decision drivers

- Signing in is one press, and an account is never lost with a forgotten password.
- Accounts answer at any hour, not only while one laptop is awake.
- People learn that a live began when it begins.
- The app's privacy promise holds: nothing about what is read or heard, no usage count tied to a person, and the service, not the app, decides who may do what (CLAUDE.md).
- No bill worth the name while the app is small.

## Options considered

1. **Our own service on the MacBook** (ADR 0036, ADR 0040): no cloud; asleep when the laptop is; data on a personal machine.
2. **Firebase for accounts, roles, the schedule and push; the voice server on the Mac.**
3. **Rented hosting for our own service now:** always on, a monthly bill and a server to keep, before anything is proven.

## Decision outcome

**Chosen: option 2.**

- **Sign-in is Google's and Apple's, through Firebase Authentication,** and nothing else: no password of ours, no phone number. A person presses one button and is in; getting the account back on a new phone is signing in again with the same Google or Apple account. Google is built first, on Android; Apple with the iPhone app. This choice was left to engineering by the owner, who may turn it back.
- **An account is a small record in Firestore,** keyed by the sign-in's id: the name the person chose, the number of their picture (one of 36, or none), the eight-digit account number, and the day it was made. The email stays inside Firebase Authentication and is read only by an owner, through a function. Nothing else about a person is kept that the screens do not show them («ما نحفظه عنك» lists it).
- **The service enforces every permission.** The list of owners is a record only the administrator's tools can write; it is never in the repository. Roles (ADR 0040's five levels) are set only by a function that checks who asks, and are carried as claims on the sign-in. Firestore's rules refuse every write a role does not allow, and are tested from outside for each refusal ADR 0040 lists. The app only shows or hides controls.
- **Deleting an account deletes it:** the record, its questions, its device addresses and the sign-in itself, by a function, at once.
- **The live's reminders are pushed** (Firebase Cloud Messaging, which the app already uses to learn of a new version, ADR 0049):
  - «ذكّرني» on a scheduled live subscribes the phone to that live alone; it is told a little before the hour, and again when the live really begins, early or late.
  - A person may ask to be told of every live as it begins. Off until they ask.
  - A person who was given or lost a role is told on their own phones.
  - A message names the reciter and what was announced. It never names a verse being recited: "listeners never see a guessed verse" holds outside the app too.
  - The moon's reminders stay on the phone, as ADR 0045 decided.
- **A person can ask to become a reciter, with a full request and a conversation** (the owner, the same day: "we want to add a way for users to request to be reciter. And owner can see them and accept them", and then: "it will be like a full request, because we need to speak with them maybe in app chat. And the request have good information about the reciter what he's looking for"). No frame of the design draws it, and ADR 0040 has roles given only from above. So:
  - **The request.** A signed-in member finds «اطلب أن تكون قارئًا» in حسابي. It is a page, not a line: what they would like to recite and for whom; what they are looking for in reciting here; ~~the reading they recite in (the riwayah);~~ what they have recited for others before; the days and hours that suit them, with their time zone taken from the phone. Every answer is the person's own words; nothing is asked that the page does not say why it asks. No phone number, no address, no document. **The question about the reading is struck** (the owner, 26 December 2026, in Arabic; in substance: "the matter of the riwayah in the recitation: drop it, and take it out of the radio; we do not want to speak of it in the app"): the page asks four questions, the service takes and gives no such answer, and the app names no riwayah anywhere.
  - **The conversation.** Each request has one conversation between the person and whoever may give the reciter's role (ADR 0040: an owner or a «مشرف أول»). Text only. Either side can write while the request is open; each is told of a new message by a push that says only that there is one. It is how a time to listen to the person is agreed.
  - **Hearing them.** A reciter is judged by ear. The way to hear a person is the app's own live: a room that only the person and those who answer the request can enter, opened from the request. Nothing is recorded there either. Proposed by engineering and taken by the owner the same day ("good idea for live room with reciter"); a recorded sample attached to the request was the other way, and was not taken because the app records no voice anywhere.
  - **Its states:** being written, sent, in conversation, accepted, declined, taken back. One request at a time. The person sees its state and can take it back at any moment.
  - **Answering.** Those who may answer see the requests in «إدارة البيت», newest first: the person's name and picture, how long they have been a member, and the whole request with its conversation. Accepting gives the role through the same function that gives any role, so it is written in the record of changes (O5). Declining can carry a sentence; asking again is possible after a week.
  - **What is kept, and until when.** The request and its conversation are kept while it is open and for thirty days after its answer, so that a person can read why; then both are deleted. Taking a request back deletes them at once. The record of changes keeps only who was made a reciter and by whom, as for every role. Only the person and those who may answer can read any of it; the rules refuse everyone else, and that refusal is tested.
  - **Its look** is engineering's, from the pieces that exist (the form's fields, the chat's bubbles of L4, M5's request row, O2's rows), logged in `design-requests.md` when it is built. It is a version of its own in the map's cut, after حسابي signed in and the owner's page.
- **The voice server stays on the owner's Mac** through the trials and the first rehearsals (ADR 0036). The way into it is a pass that a function makes after checking the person's role; the server's own key lives in Firebase's secret store with the Quran Foundation's (ADR 0007).
- **Usage counts are never tied to an account.** The counting library is given no user id, and counting stays off for a person who holds a role (ADR 0039).
- **The iPhone app gets Firebase** for these same uses. It is the one new SDK this decision adds, and it is added by this ADR.

### Amended, 26 December 2026: what a phone is told of an account, and what is kept for it

Built the same day as the request to recite ([realtime.md](../specs/realtime.md), "A phone is told"). It carries out three sentences of this page ("A person who was given or lost a role is told on their own phones"; "each is told of a new message by a push that says only that there is one"; "The person is told of the answer by a push") and says what they left open. Proposed by engineering; **its one open point was decided by the owner on 26 December 2026** ("The install's number beside an account", below), and with that the amendment is accepted.

- **What is sent.** A data message with the kind of what happened, and for a role given, which role: `role-given`, `role-taken`, `request-accepted`, `request-declined`, `request-message`, `requests-new`, `requests-message`, `requests-taken-back`. Nothing else: no name, no id of an account, no word of a request, a message or a decline. The words a person reads are the app's own, on the phone. It goes to the phones of the person it is for and to no other, through Firebase Cloud Messaging, by the functions as the project itself, with no key anywhere (as ADR 0049's word).
- **A role lost is told quietly.** The phone learns of it at once and shows nothing: "Losing a role is one quiet line and no notification" (the design's answers, round 2, H1e). An accepted request is one message, the answer's, and not a second for the role.
- **A phone is addressed by its install's own id,** the random number Firebase gives an install (ADR 0048, ADR 0049), which is how Cloud Messaging addresses one phone now ("the `token` field is deprecated", [Firebase: send with the Admin SDK](https://firebase.google.com/docs/cloud-messaging/send/admin-sdk)). The handed-out app registers by it (`firebase_messaging_installation_id_enabled`).
- **What is kept, and until when.** With the account: that id, and the moment it was last given; beside it, a note of whose the id is, so that an id is one account's at a time. Nothing else of a phone. Only for a signed-in person who lets the app notify, on that phone. It is deleted when the person turns «أخبار حسابك» off, at once; when the phone no longer lets the app notify, at the next return to the app; at a sign-out; with the account; when the sender says the id is no longer registered; and after two months unseen.
- **This amends ADR 0049,** which says of that number "The app never reads it and no account is tied to it." For a person who never signs in, and for one who does not let the app notify of their account, both still hold. For a signed-in person who does, the app reads the number and our service keeps it with their account, for sending and nothing else.
- **The install's number beside an account: decided, answer 1** (the owner, 26 December 2026: "1, and do push notification for those and for newer updates for non store version app"). The install's number is kept with the account of a signed-in person who lets the app notify; it is said plainly, in the app and on the public pages; nothing else changes in what is counted. `design-requests.md` had left it for the owner when the sign-in was built: "That address is the install's own number, which the counting's library also knows the install by; whether an account may be tied to it is not decided anywhere, so it was not sent." This change sends it, for a signed-in person who lets the app notify, because nothing else addresses one phone. What that means, as far as it was established:
  - **We give the counting library nothing of who is signed in,** as before: no user id, and the sign-in's module and the counting modules still do not know each other (`ArchitectureTest`). We match nothing, and the tracking plan's rule 7 holds as written.
  - **The counts carry two numbers, and one of them is the number we now keep.** The counting library's own number for an install (32 digits in base 16; the one the tracking plan's rule 2 speaks of, read only to ask for an install's counts to be deleted) is not the address. But the same library also carries the install's Firebase number, the address, with what it sends: read in the pinned library (`play-services-measurement-impl` 24.0.0 names `firebase_instance_id` beside `app_instance_id`). Crash reports are held under that number too (ADR 0048). So Google holds an install's counts and crash reports beside the very number our service now holds beside an account.
  - **Nothing we use today shows us that number with a count or a report,** so we cannot make the join; whether any export Google offers would show it was not established. The promise «والأعداد لا تُربط بحساب أبدًا ، ولو دخلت» is then kept by what we do and by what we are shown, and no longer by there being no key at all.
  - **People who hold a role are not touched by this:** they are never counted (ADR 0039), so no count exists under their install's number. It concerns a member who asks to recite and lets the app notify.
  - **The three ways it could be answered, and the one taken.** (1) **Taken:** accept it as written here, and say it on the public pages and in «ما نحفظه عنك». (2) Not taken: count nothing on a phone that is told of an account, as for a person who holds a role, and forget the install first (ADR 0048 gives it a new number), so that the number kept with an account never carried a count; the promise would then hold with no key anywhere, at the cost of the counts of signed-in members who are told. Not built. (3) Not taken: publish no version with this until one of the two is chosen.
  - **Where it is said.** In the app, «ما نحفظه عنك»: the row «عنوان هذا الهاتف للتنبيه» with «ليصله تنبيه بأخبار حسابك. وهو الرقم الذي تعرف به Google هذا التثبيت», shown while the address is kept; under «ما نعدّه», «لا نربط الأعداد بحسابك … عنوان هاتفك المحفوظ مع حسابك هو الرقم الذي تعرف به Google هذا التثبيت ، وأداة العدّ تحمله مع الأعداد: لا نربطها به ، ولا يُعرض علينا ما يربطها.»; and the update's row, «وهو نفسه عنوان هاتفك المحفوظ مع حسابك.» On the public pages, in both languages: Privacy, "Your phone's address for notices".
  - **"And for newer updates for non store version app":** the word of a published version is ADR 0049's, sent to a subject, and is unchanged. That it still arrives now that the phone registers by its install's number is read in Firebase's documentation and held by a test of what the app asks for; arrival is seen on a phone or an emulator with Google Play ([realtime.md](../specs/realtime.md), "The update's word, with the phone registered by its install's number").
  - A person who turns usage counts off is given a new install's number (ADR 0048); the app then gives the service the new one, and the old one goes.
- **A sign-out with no connection cannot take the number back.** It stays with the account until someone signs in on that phone, or two months pass; nothing sent to it is shown, since the phone shows a word only when the service was given its number for the very person signed in.
- **Not carried out by this:** ~~the live's reminders;~~ (carried out the same day: the second amendment, below) the iPhone's side; the room's word.

### Amended a second time, 26 December 2026: the live's reminders, as kept and sent

Built with the lives' schedule ([realtime.md](../specs/realtime.md), "The schedule, on Firebase"). It carries out the sentences of this page about the live's reminders, and changes one of them. *Proposed by engineering with that change; the owner's to strike.*

- **A reminder is a person's, not a phone's.** This page says «ذكّرني» "subscribes the phone to that live alone". It is kept instead with the account: under the live, by whose it is, with the moment it was asked. The first amendment decided that a phone's address is kept only with an account, for a signed-in person who lets the app notify; a subscription a phone makes by itself would be a second way to reach a phone, kept nowhere a person can see it and outside what «ما نحفظه عنك» lists. So the service sends a live's word to each phone of each person who asked, by the address it already keeps, exactly as it sends an account's.
- **A visitor is offered no reminder.** A reminder needs a phone's address, which is kept with an account. The rules refuse it ("needs an account"), and the page offers the way in where the build has one. No second way to keep an address is built.
- **What is sent.** Three words more to one phone, each with the live's id and nothing else: `live-soon`, ten minutes before the hour (the rules' number); `live-began`, when its reciter begins it, early or late, to those who asked for that live and to those who asked for every live, and never to its reciter; and `live-off`, quiet, to those who were told a live is near when it is cancelled, moved to an hour that is not near, or over without having begun, so that the phone takes down what it showed. **A word names nothing:** the phone asks the schedule and writes the notice itself, with the live's title, which is what was announced, and its reciter's name. **It never names a verse being recited,** and no word has a field that could carry one.
- **What is kept, and until when.** For a live that was set: its title, what is recited, its day and hour, its repeat, who set it, and the name of their time zone, so that a live that repeats keeps its reciter's own hour when clocks change; the zone is read by no phone. For a reminder: under the live, the account and the moment. For "every live": one mark on the account's own record, only while it is asked for. A reminder goes when its person takes it back; a live and every reminder of it go when it is cancelled, when it ends, and an hour after its hour if nobody began it; all of a person's go with their account, with the lives they set and never began.
- **A live is kept once, where no phone reads it.** The database's rules still let anyone read `lives/`, from the plan in which every phone read the lives' cards. The functions write nothing there: a card that anyone could read without an account would make "the schedule is seen by a person who is signed in" untrue. The schedule is what the function answers a signed-in person, and nothing else. The rule closes when the rules are next deployed; they are not deployed with this.
- **Where it is said.** In the app, «ما نحفظه عنك», under «عندنا»: the row «تذكيراتك بالبث», shown while a reminder is kept, and for whoever set a live «ما حدّدته من بث», shown while one is. On the public pages, in both languages: Privacy, "The lives' schedule and its reminders" ([public-pages.md](../specs/public-pages.md)).
- **"A person may ask to be told of every live as it begins. Off until they ask."** Kept and sent by the service, and in the seam. **It has no switch yet:** no live can be begun from the app until its sound is built, and a switch is drawn only when it does something.
- **A live is not begun from the app in this piece.** The service keeps a live's beginning and end as its state; no screen asks them. A live with no sound is not on air, and saying so on a card or in a notice would not be true ([screens/dhikr.md](../specs/screens/dhikr.md), "«بث جديد»").
- **Who has a schedule.** A person who is signed in. A phone nobody is signed in on asks the service nothing (ADR 0057), so it has none; whether such a phone may read what everyone may read is the owner's to decide ([the map](../specs/stage-5-map.md), point 57).
- **Not carried out by this:** the iPhone's side; «كل مرة» for a live that repeats (a reminder is for one time).

### Amended a third time, 27 December 2026: an empty word may go to a subject

*Proposed by engineering, and accepted by the owner on 28 December 2026.* Asked: "May ذِكر show a new live at once? Phones would get an empty signal that something changed. A stranger could learn only that the schedule changed, and when." The answer: "Yes firebase, yes." The owner found the fault on his two phones: "app update is not instant for example created a live now and the user already inside the thekher screen, he don't see unless leave screen and come back. how can we fix this". A page that stands open asked for the schedule each minute, so a live another person began was on it within a minute and not before. He gave no word on the way; the way below is engineering's ([realtime.md](../specs/realtime.md), "A page that shows the lives follows them").

- **What changes.** The second amendment sends every word of a live to the phones of those who asked, one by one, and none to a subject any phone could join, "because a person with no account must not learn the schedule". That stays, for every word that says anything. **One word that says nothing may go to a subject:** that the schedule moved. It has its kind (`lives-moved`) and no other field: no live, no title, no person, no time, and not whether something was set, begun or ended. A phone that hears it asks the service for the schedule as whoever is signed in on it, and the service answers a signed-in person alone, as before.
- **What somebody learns who joins the subject without an account.** Anyone who takes the project's settings out of the app can register a phone and listen. They learn that something in the schedule moved, at that moment, and nothing of what. Listened to for weeks, the moments can be guessed from: a word at ten to six each evening, and another at six, looks like a live at six. They never learn whose it is, what is recited, that it was recited, or how many listened. The word is therefore sent for what a card draws and for nothing that happens inside a live: not a pause, not a reciter who drops, not a listener who comes, though the card counts them.
- **What Google's notification service learns.** That this install listens to the subject, which means that somebody is signed in on it. It is given no account and no name with it. It carries out the listening already for the word of a new version (ADR 0049), under the same number.
- **Who listens.** A phone, while somebody is signed in on it: from the sign-in to the sign-out, the account's deletion, or the day the service no longer knows them. It does not follow «أخبار حسابك» or the phone's leave to notify, because nothing is shown for it and no address is given to us for it.
- **It is a help, and nothing leans on it.** It is not urgent, it is dropped after a minute, it may be lost, and one that could not be sent fails no request. The page goes on asking each minute.
- **What was weighed.**
  - *Phone by phone, to the addresses we keep.* No subject, so nothing to join. It leaves out everyone who did not let the app notify, which the page has no reason to ask for; and each change would read every account's phones and send to each, while the reciter's press waits, longer as the house grows.
  - *Asking every few seconds.* Nothing new to decide, and still late. A page asking each five seconds is 720 askings an hour for each open phone, nearly all of them for nothing, and close to nothing learned by it.
  - *A listener on the database.* The quickest, and the largest change: the database's library in the app, and a place in it that phones may read (ADR 0057 has neither).
  - *A function of its own, set going by the database's own write.* No press would wait at all. It is one more function and one more of Google's services switched on in the project, and it is later by the time that service takes.
- **Where it is said.** In the app, «ما نحفظه عنك», in the row of the install's number, for a person who is signed in. On the public pages, in both languages: Privacy, "The lives' schedule and its reminders" and "Who the app contacts" ([public-pages.md](../specs/public-pages.md)).
- **Not carried out by this:** the iPhone's side. **Not proven:** that the word reaches a real phone, and how soon.

### Amended a fourth time, 1 January 2027: the announcement line may be sent as a notification

*The owner chose the piece ("do 1", of four offered on 31 December 2026, the first being an announcement that arrives on people's phones). The way is engineering's, and the service's part went to the real project the same day, on the owner's word for that step.*

- **What changes.** The third amendment lets one empty word go to a subject. **A second one may:** that an owner sent the announcement line to the phones. It has its kind (`line-told`) and no other field: not the line, not who sent it. It goes to the same subject, `lives`, which a phone listens to while somebody is signed in on it, so no phone is subscribed to anything new. A phone that hears it asks the service for the line as whoever is signed in, and shows it as a notification, «إعلان من البيت», on a channel of its own, «إعلانات البيت».
- **Sending is a press of its own,** asked once before it is done. Writing the line, correcting it, showing it and hiding it tell nobody. The same words are sent once, and one line a day at the most: the service judges it (`tellingRefusal`), for every owner together.
- **What somebody learns who joins the subject without an account.** That an announcement was sent, and when. Not its words: the line is answered to a signed-in person alone, as before.
- **Who is shown it.** A person who is signed in, who has not turned «أخبار حسابك» off on that phone, and whose phone lets the app notify and has not silenced the channel. Each phone shows a line once. A line that was hidden or changed before the phone asked is not shown.
- **It wakes no phone.** It is not urgent; a phone that is off or at rest has it within the day, or not at all. Whoever misses it reads the line in ذِكر.
- **A version of the app from before it** does not know the word and does nothing.
- **What was weighed.** *The line itself in the message:* nothing to ask and nothing to fail, but anyone who joins the subject would read it, and a line corrected or hidden a minute later would still arrive as it was. *Phone by phone, to the addresses we keep:* it reads every account's phones and sends to each while the owner's press waits; the third amendment turned it down for the same reason. *A subject of its own:* one more thing for Google to know of an install, and nothing gained.
- **Where it is said.** «ما نحفظه عنك», in the row of the install's number; the public pages' Privacy, in both languages.
- **Not carried out by this:** the iPhone's side. **Not proven:** that the word reaches a real phone, and how soon.

### Consequences

- Good: one press to sign in, nothing to remember, the account back by signing in again.
- Good: accounts, roles and the schedule answer at any hour; people hear of a live when it begins.
- Good: nothing of a person's sits on a personal laptop.
- Bad: every account is held by Google's service. «ما نحفظه عنك» and the sign-in sheet say where it is kept, in plain words.
- Bad: a person without a Google or an Apple account cannot sign in. Reading, listening, the radio and listening to a live need no account, so they lose asking, speaking and roles only. A sign-in by a link sent to an email can be added if this is felt.
- Bad: the live's rules run in two places, the phone and the functions; they are the same shared code, tested once, and the functions are the ones that are believed.
- Neutral: the cost was not measured. As far as engineering knows the free allowances cover an app of this size; the accounts' trial reads Firebase's own prices and writes down what a month of a thousand people would cost.
- Neutral: the third trial of the plan becomes "accounts and roles on Firebase": a sign-in from its first press to its end, a role given and refused, the rules tried from outside, the pass into the voice server, an account deleted.
- **Owed:** each change to the owner's Google project (switching on Authentication and Firestore, deploying rules and functions) is made on his word for that step. The privacy review of accounts ([the map](../specs/stage-5-map.md), decision 6) is written by engineering at his request; it does not replace a lawyer's reading before the stores.

### Confirmation

- A test from outside, for each role and each refusal of ADR 0040, against the rules and the functions.
- A test that an account's deletion leaves nothing behind.
- A check that no file in the repository holds an owner's email or a key.
- The trial's written result in `docs/research/`.

## Links

- [stage-5-map.md](../specs/stage-5-map.md), "What is the owner's to decide or do"; ADR [0005](0005-firebase-blaze-push-notifications.md), [0039](0039-usage-data-v10.md), [0048](0048-firebase-on-android-usage-counts-and-crash-reports.md), [0049](0049-the-word-that-a-version-is-published.md)
