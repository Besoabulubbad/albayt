# Testing the live

A live is a reciter reading by voice to many listeners, with breaks for questions and talk (brief, section 7). People trust it with their voice, their name and their attention, so its rules must hold even against a changed app or a bad connection. This page says how that is tested.

It applies to the live's shared rules, the small service, the voice server's settings, and the listener's, moderator's and reciter's screens. It adds to [the testing strategy](README.md). Verse tracking has its own page: [verse-tracking.md](verse-tracking.md).

## The promises we test

1. **During the recitation only the reciter is heard.** No other microphone can open, whatever an app sends.
2. **A role is granted, never claimed.** Nobody becomes a speaker, a moderator or a reciter by asking the server nicely.
3. **Nothing is recorded,** and chat text is gone when the live ends.
4. **A question shows no name.** The reciter and moderators see counts by ayah and subject only.
5. **Everyone sees the same live.** The state on every screen is the reciter's state, within moments.

## Where the rules live

- The live's state, its events and who may do what in each state are one piece of shared code, with no network in it. The service runs it to decide; the apps run it to show or hide controls.
- **The service decides.** An app only asks. The voice server lets a person speak only when the service says so.

So the rules are tested once, in the open, and then tested again from outside.

## The layers

| # | Layer | What it proves | Where | When |
|---|---|---|---|---|
| 1 | Rules | The promises hold under every sequence of events | Unit, property and small exhaustive tests of the shared rules | Every PR |
| 2 | The service from outside | A changed client cannot break a rule | A test client that tries every forbidden request against a running service | Every PR touching the service or the rules |
| 3 | The voice | Who is actually heard | Simulated speakers and a listener that records what it receives, on the test server | Every change to the voice settings; before release |
| 4 | Staying in step | Every screen ends in the same state after joins, drops and delays | Many simulated clients with a network that delays, repeats and drops | Every change to the sync |
| 5 | Screens by role | A listener, a moderator and a reciter can each do their whole task | Journeys on two or three devices at once; screenshots | Every screen change |
| 6 | Load and time | A long, full live stays healthy | 9 speakers and 50 simulated listeners for 60 minutes on the MacBook | Before each rehearsal; before release |
| 7 | Rehearsals | It works with real people | Test lives with a checklist | Before stage 5 is called done; before release |

### 1. Rules

Built in `:core:live`, with the rules themselves written out in [live-rules.md](../specs/live-rules.md). Its tests are a table of every request in every state by every kind of person (`LiveTableTest`: a request, a state or a kind with no row fails it), each rule below on its own (`LiveRulesTest`), the promises as properties (`LivePromisesTest`: after every sequence of two requests from each of six states of a small live, and through generated sequences of two hundred events with time, drops and changes of role), the roles (`RolesTest`) and the request to become a reciter (`ReciterRequestsTest`).

Checked for every sequence of events a small live can produce (a reciter, two moderators, a few members, a visitor), and by generated sequences for larger ones:

- **State:** only the reciter changes between تلاوة and استراحة, and ends the live. The reciter is whoever set the live: a «قارئ», or an owner, who needs no other role for it (the owner, 26 December 2026); every rule here is tested for both.
- **Microphones:** in تلاوة every microphone but the reciter's is closed, and an open request is refused. Moving to تلاوة closes them all in the same step, and opens the reciter's. His own he closes and opens himself in both states; a break closes it.
- **The stage:** never more than nine with the reciter. A person joins it only after an accepted request. A moderator cannot mute or remove the reciter.
- **Chat:** off until the reciter turns it on, in a break or while reciting. Pressing play turns it off. Nobody can write while it is off. A message is at most 300 characters. A person stopped from writing stays stopped until the live ends.
- **Reports:** a message reported by three different people is hidden until a moderator keeps or deletes it. One person's reports of a message count once. Nobody is shown who reported or who blocked.
- **The reciter away:** ten seconds after his connection drops, the live is in a break. It stays open while a moderator is in it, and a moderator may end it only while the reciter is away. With no moderator it ends after ten minutes, however many listen.
- **Listening only:** a person who listens from the card counts as a listener and can do nothing else.
- **Questions:** one for each person, ayah and subject. «تراجع» removes it within five seconds. Counts never go below zero.
- **Nudges:** from moderators only, at most one in ten seconds each, delivered to the reciter only.
- **Removal:** a removed person's later requests are all refused.
- **Roles:** a visitor can listen and nothing else. A role is given only by an owner or by a moderator who holds the right to choose people; that right is given by an owner only; nobody changes their own role (ADR 0040).
- **The list of accounts** is answered only to the roles allowed to see it.

**What a phone is sent** is a rule too, and is tested here (`SeenTest`; who runs the live, `WhoRunsTheLiveTest`; «أعجبني» and «لم يعجبني», `ReactionsTest`: nobody's cut names who said either, and only the cut of one who runs the live says how many did not like a message; an answer and a name, `RepliesTest`: both are sent with the message to whoever is sent it, a name that does not stand is let go, and a deleted account is named no more): for every kind of person in every state, the cut carries no name of who asked, who reported or who set a place; a nudge names its moderator to the reciter alone, and with the notice alone; only a phone inside is sent the chat; only those who run the live are sent what running it needs; and the pass into the voice is for a phone that a running live holds. The account's rules and the owner's page are in `AccountsTest`, every role against every ask.

**The seam to the service** ([realtime.md](../specs/realtime.md)) stands on these rules. Its contract (`RealtimeContract`, 36 promises) is asked of the stand-in on every PR, and a walk of ten phones holds every value of every state flow to the promises above. Neither is a test of the service: that is layer 2.

### 2. The service from outside

The real service is first held to the seam's own contract, the same 37 promises the stand-in keeps, over its test house; then to what follows.

**The schedule's part of it is built** (26 December 2026; [realtime.md](../specs/realtime.md), "The schedule, on Firebase"), and tried in the Firebase emulator suite before any live exists: from outside over plain HTTP (`firebase/functions/emulator/lives.test.ts`, 13: who sets a live, its hour where its reciter is across a change of clocks, a plan that is refused, who changes and cancels, «ذكّرني» as its person's alone, exactly one word for each phone of each person who asked ten minutes before the hour and again at the beginning, a live nobody began, a live that repeats, a cancelled live that tells nobody, and that no word can carry a verse, a name or a text); and through the app's own side of the seam (`EmulatorContractTest`, the contract's 26; `EmulatorScheduleTest`, the whole flow from a live set to its reminder and to nothing of it left). **When every phone that listens is told that the schedule moved, and when it is not,** is held the same way (`moved.test.ts`, 6): each thing that sends the word once, each that must not, that the word holds its kind and no other field, that what moved is there for whoever asks at it, that one not taken fails nothing, and what it adds to a press.

**A live that runs is built** (27 December 2026; [realtime.md](../specs/realtime.md), "A live, on Firebase"), and tried the same way (`firebase/functions/emulator/onair.test.ts`), the program beside the voice server standing in for itself: a live from its beginning to its end with what each phone is sent and what the voice server is ordered; every request the rules refuse, refused by the function with the same reason, for eight kinds of phone in three states and after the end, with the live's number unchanged; a drop and a return; a removed person; two asks at once; an old number; what the clock does when nobody asks; a live whose voice server is gone; an account deleted in the middle; and nothing left of it afterwards. The app's own side keeps the contract's 37 promises there (`EmulatorContractTest`), and a live between phones with nothing but the room's word between them (`EmulatorLivesTest`). With the real voice server and the real program under it, the whole live is walked once with its sound (`tooling/voice-trial/live.test.ts`). *Not tried:* the real project, a network between the phones and the servers, and more than a dozen phones at once through the functions.

**Its chat stands in nobody's way** (28 December 2026; [live-chat-apart.md](../specs/live-chat-apart.md)). Held in four places:

- `firebase/functions/test/chat.test.ts`, over a database in memory that says what each ask read and what it held: that a message holds nothing of the live and a press reads nothing of the chat; that a deleted message's words are gone from its record; the guard; that «أعجبني» and «لم يعجبني» are the message's own record, counted for every phone and never named; that an answer and its names are kept with the message, sent to every phone, written with nothing of the chat read, and gone with the message and with the account that was named; what the end and a deleted account leave; and, over random walks, that a phone sent the chat a part at a time shows exactly what one that is sent all of it shows.
- `firebase/functions/emulator/chat.test.ts`, from outside over the real database's emulator: many writing at one moment while the place moves, one order for every phone, no phone reading a message's record, and messages written in the very moment of the end.
- `HeldChatTest` (`:core:accounts`), the app's own side over a service in memory of either kind: that five phones whose answers pass one another on the way show, over random walks, what the rules send each of them; that a part that arrives late brings nothing back; that asking for the chat alone does not put off the phone's own time; and that a service of before is never asked for what it does not know.
- **The load, which anybody can run again** (`firebase/functions/emulator/load/chat.ts`; its head says how): a live with ten listeners whose place moves every 1.2 seconds, quiet and beside four messages a second, on an empty chat and on a full one, and with one server or three. It prints the reciter's longest wait, how late a message is on every phone, and who was let go. The bar is in that page, "Held by". Run it when anything of how a live or its chat is kept changes.

*Seen and not explained:* twice, both times on this Mac's emulators, «ابدأ» of a test's own setup was answered with a 500 (`house`, "Unexpected"). The second time, on 27 December 2026, the service logged `kind: 2`, which is "unknown" from the database's client, so the database's emulator is the likely cause. That is not proven: the same commit then passed `onair.test.ts` six times in a row, and the database's log of the moment was not kept. It was never seen on the real service. If it shows again, keep `firestore-debug.log` before the suite ends, since it is deleted with the suite.

*Seen twice, and not mended* (28 December 2026, this Mac's emulators): one listener wrote four messages a second while the reciter's place moved every 1.2 seconds. Within seconds the functions hung, each request died after its 60 seconds, and every phone was out of the live, the reciter's too. It did not recover while it was watched. It is not the number of messages: 400 written one after another took 8 seconds, and one a second beside the moving place was carried. A likely cause, not proven: messages and place moves meet on the live's one record, and the emulator runs a server for each request, which makes them lose it to each other ([realtime.md](../specs/realtime.md), "What it costs, and how late"). Nobody has measured the real project. The limit of asks for each person is off in the emulator.

A test client plays each role in each state and sends what that role may not send: open a microphone during the recitation, write while the chat is off, write more than 300 characters, report one message many times, accept its own request, nudge as a member, end the live while the reciter is present, act after being removed, ask who sent a question or a report, use an expired or borrowed pass.

- Every such request is refused, and the live's state does not change.
- No answer from the service carries a questioner's identity, or another person's account details beyond the name and initials they chose.

### 3. The voice

Simulated speakers send a known tone; a listener records what reaches it.

First built in the second trial (`tooling/voice-trial`, [its result](../research/voice-server.md)): the speakers and the listener are LiveKit's client for Node, and a changed app is a bare socket. From it: when the reciter presses play, the service takes the microphone back by removing each person who held it, with the server's revocation, since a token saved while holding the microphone would otherwise still publish.

- In تلاوة the listener hears the reciter's tone only, even when a stage member's app is made to send sound.
- A muted or removed speaker's tone stops within a second.
- In the break, exactly the open microphones are heard.
- A speaker's microphone closes when their app goes to the background; the reciter's stays open. (Built and tried with the hand, 27 December 2026: layer 5.)
- A person listening from the card hears exactly what a person inside the live hears.
- The server holds no recording afterwards, and recording features are off in its settings (a test reads them).

**The same promises when every act goes by an order** (since 27 December 2026; [ADR 0059](../adr/0059-on-the-houses-wifi-first-and-the-services-orders-fetched-by-the-mac.md)). The service cannot call the voice server, so it orders and a program beside the server carries out. `server/try.sh` runs the functions, the program and the voice server together (`tooling/voice-trial/orders.test.ts`): who is heard, leave given and taken with every saved token closed, a mute, a removal, an order carried out once and never late, and a program that is gone never said to have done anything. It is run on every change to the orders, the program or the server's settings.

**And when the voice server is stopped and started in the middle of a live** (since 28 December 2026; [realtime.md](../specs/realtime.md), "The room made again" and "What a changed app could do"). The same command runs `again.test.ts`, which ends a real voice server and the program without a word and starts both again:

- The room is made again by the pass of the live's reciter, and by nobody else's; the others find it by themselves. A room that is there stays as it is, with everybody in it and their leave untouched, however often he asks. A live that is over has none made.
- A removed person's saved pass and a leave that was taken are refused as they were before, also while he recites; a pass of their own to listen is good. The same when he was away and enters again.
- The program takes no order until the voice server has taken every refusal again (`orders.test.ts`).

**The app's own voice, on a device** (since 26 December 2026; [realtime.md](../specs/realtime.md), "The voice"). The same room is entered by the app's module, `:core:voice`, through the interface the app asks (`tooling/voice-trial/module.ts`, with the module's own test on a device): it hears the reciter's tone and no other, is refused the microphone without leave with no microphone of the phone open, is heard once the service gives it leave and cut when the leave is taken, with the phone's microphone let go; and the service that holds its sound is read from Android's own list, as playback for a listener and as playback and microphone for a speaker. It needs a voice server and an emulator, so it is run by hand with a version, not on every change.

### 4. Staying in step

- Every client reaches the same state whatever the order of arrival, with messages delayed, repeated or lost.
- A listener who joins late, or returns after a lost connection, shows the current state and place at once, never an old one.
- A change of state reaches 9 in 10 listeners within one second on a local network.
- If the reciter's app stops, the live is in a break within ten seconds, everyone is told it is waiting, and nobody else can become the reciter by accident.

**The wheel that follows the reciter** (28 December 2026; [realtime.md](../specs/realtime.md#the-wheel-that-follows-him), and what follows him in [verse-tracking.md](verse-tracking.md)). `tooling/voice-trial/wheel.test.ts` (10 tests, by `server/try.sh`): the functions, the voice server, the program of the orders and the program that hears him are all four real. The phones show what the page's table says, written there a second time, so that the app does not check itself. In the engine's place stands the trial's own, which knows an ayah by its tone.

- **Every phone goes from ayah to ayah with him** though nobody presses, and none asks the service for it. The service learns each ayah all the same.
- **A person's word is on every wheel at once** and is never undone by an older ayah: also when its order reaches the Mac late or never, in a break, and when his phone goes and comes back with an old word on it.
- **The program killed, the ear frozen, the engine too slow:** the voice goes on, no phone shows another ayah, and the head says so in time. Ended by its own hand, the wheel is by hand at once.
- **An app of today beside a new one** learns of every press as fast as before, and of nothing else.

It is run on every change to the place, the orders or either program. `tooling/voice-trial/recited.ts` is the same path with the real engine and a real recitation, by hand: `tooling/tracking-check` scores what each phone showed.

### 5. Screens by role

- **Listener:** join, or listen only from the card and then open the live without a gap in the sound; follow, scroll away and return, ask, undo, raise a hand, speak in a break, write when the chat is on, report and block, see the end.
- **Moderator:** correct the place, change the range, nudge at the recited word or a chosen one, accept and decline, mute, remove, delete a message, answer the reports, hold the live while the reciter is away.
- **Reciter:** start now or on a repeating schedule, check, recite, turn the chat on and off, show an ayah, break, answer from the questions list, resume, lose the connection and return, end.
- Each journey is also done with large text (200%), a small screen, a screen reader, and with every permission refused once (microphone, notifications).
- No action exists only as a long press.
- **Before a live is entered: ذِكر and the main page.** Built over the stand-in for the service, with its one scripted live stepped (`LiveScheduleJourneyTest`, in the real shell): nothing on air, with the next live and «ذكّرني» for a member, notifications refused and then allowed; a visitor, who is offered no reminder; a reciter who sets a live from his line, changes it and takes it off (the first of the reciter's journey: nothing begins a live yet); the live going on air and ending, on ذِكر and on the main page's row; a schedule that cannot be known; a person who holds a role; and a build with no service, which shows none of it. The pages are also laid out at 200% on the narrowest phone and read as a screen reader reads them (`LiveSectionTest`). One device is enough for these: nobody is inside a live yet.
- **A listener inside a live, with no sound.** Built over the stand-in, with its scripted live stepped (`LiveListenerJourneyTest`, in the real shell over the app's own Quran): join from the card, follow the place a person set, scroll away and return, a break, the reciter away and back, the phone's own connection lost and returned, see the end, and leave, which the service is told of. The page is also laid out at 200% on the narrowest phone, on a short screen, and read as a screen reader reads it (`LiveScreenTest`); every state the seam can give a listener, a failure by each of the nine causes and each refusal are in `LiveViewModelTest`. Left of the listener's journey: "without a gap in the sound"; and all of it on two phones.
- **A listener in the chat** (28 December 2026; [screens/live.md](../specs/screens/live.md), "The listener's chat"). In the real shell over the stand-in (`LiveChatJourneyTest`): he turns it on while he recites, and its button says what is new; it is read and written in under the ayah, which goes on; his play closes it for everyone and what was typed is kept; in his break a message is reported, that is taken back, and its writer is blocked; and they are let go in الإعدادات. With his side and hers over the real functions: `tooling/flows/live-chat-listen.yaml`.
- **A listener raises a hand and speaks** (since 27 December 2026; [screens/live.md](../specs/screens/live.md), "The hand, and speaking"). In the real shell over the stand-in (`LiveSeatJourneyTest`), and as a drive with two sides: the app on an emulator over the real functions, and on the Mac the reciter, the voice server, the program between them and a second listener who measures what is heard (`tooling/voice-trial/reciter.ts`; [how](../specs/realtime.md#the-real-functions-in-a-developers-build); `tooling/flows/live-hand.yaml` is the app's side). **Three promises have a test of their own, and are measured there:** during the recitation nobody but the reciter is heard, whatever a phone does; a microphone opens by itself as its person is accepted and as the recitation pauses, told of first and as they left it, and never because a call, a cut or the time away from the app is over; and closing one is shown at once, never after its sound has stopped. The drive is run with every change to the seat, the voice or the orders.
- **The wheel follows him** (28 December 2026; [realtime.md](../specs/realtime.md#the-wheel-that-follows-him)). A drive with two sides, as with the hand, the program that hears him beside the two (`WHEEL=yes`): the app on an emulator shows ayah after ayah with nobody pressing, holds the ayah he said he is at, keeps it in his break, says that the tracking stopped when that program is killed, goes on when it is there again, and says the same ayah on ذِكر's card (`tooling/flows/live-wheel.yaml` is the app's side). And the other way round: the app recites, by a recording put into the emulator's microphone, and what three people on the Mac are shown is written down (`listeners.ts`).
- **A moderator runs the live** (28 December 2026; [screens/live.md](../specs/screens/live.md), "The moderator's tools", "A moderator's nudge"). In the real shell over the stand-in (`LiveModeratorJourneyTest`), and as a drive with three sides: the app on an emulator over the real functions, and on the Mac the reciter and another listener (`tooling/voice-trial/reciter.ts`; [how](../specs/realtime.md#the-real-functions-in-a-developers-build); `tooling/flows/live-moderator.yaml` is the app's side). What they did is held by what the two others are told, are sent and hear, and never by the page alone: **a nudge is told to the reciter, with the name of who gave it, and to nobody else**; the place moves for the other listener; whoever was accepted is heard by the reciter, and no more once muted, though his phone goes on sending; one who was stopped or removed is refused by the rules. The role is given and taken while the live runs. A second drive, `tooling/flows/live-moderator-holds.yaml` with four who listen: the place goes for everyone to an ayah that was typed, and not before the press; a message that three reported is gone from everyone, and there again once a moderator kept it; and while the reciter's phone is cut off the moderator closes the chat, loses both switches when he is back, and ends the live when he is cut off again. The other direction, `tooling/flows/live-nudged.yaml` with `listeners.ts`: the app recites, three moderators nudge it, and the word stands under its line on the printed page. *The three drives passed on 31 December 2026, on an emulator of Android 17. By hand besides: a word was marked, the recitation went on two ayahs, the marked word stayed in front of the moderator, the nudge reached him at it, and the wheel was with him again twenty seconds later. Not tried on a real phone.*
- **A reciter opens his chat** (since 27 December 2026; [screens/live.md](../specs/screens/live.md), "His chat"). In the real shell over the stand-in (`LiveReciterJourneyTest`), and as a drive with two sides: the app recites on an emulator over the real functions, and on the Mac three people enter its live and write (`tooling/voice-trial/listeners.ts`; [how](../specs/realtime.md#the-real-functions-in-a-developers-build); `tooling/flows/live-chat.yaml` is the app's side). What the app did is held by what each of the others is sent, and by what the rules answer them: nobody writes before it is opened, nor after the play; who was stopped is refused, and so is who was removed; a message taken away is gone for everyone; what was typed and not sent is in the field after a recitation; and when the live is over no document of the service holds a word of it. **The recitation comes first,** and that was measured there on 28 December 2026, over the service with each message a record of its own (#418, #419), with 400 messages and one more a second: in ten seconds 498 to 503 packets of his sound came to a listener with the chat busy, its sheet open or closed, and 500 and 504 with it off. None was lost, and something of him had come at every look, ten times a second. The listener was a program on the same Mac as the voice server, and no phone. *The figure that stood here until then was no proof:* it counted the frames that the listening library hands out, and it hands out silence where nothing comes.

#### Coming and going

The owner, 27 December 2026, after a live on his two phones: "more testing needed, network reciter left the room and come back. closed the app and come back. and much more on both users." Each row is one thing that happens to one person in a live that runs, tried on two sides over the real functions and a real voice server. What must be so is by [the rules](../specs/live-rules.md) and [the listener's page](../specs/screens/live.md#what-closes-a-microphone).

**An emulator is not his phones.** It shows what the rules and the app do. It does not show a real Wi-Fi left and found again, or a phone maker's own battery saver closing an app. The same list is run on the owner's two phones when he says so, in a column of its own.

A result says how long after the network was back, or after a press, the person heard the reciter again, by what the phone itself played. "Not run yet" is what it says.

**What it found, 28 December 2026** (the listener's side: Pixel 10, Android 17, over the functions as #411 has them):

- **A listener was not told of a cut,** but by luck: for eight seconds of silence the page said «يقرأ الآن». The phone asked about its live every thirty seconds, and only a phone that spoke looked at whether the voice server still answered. Now the phone's own word that it has no network is asked about after a second, and the way it hears by is looked at too ([realtime.md](../specs/realtime.md), "The Android side").
- **Whoever spoke was not told on the way back that their microphone is closed:** the live's own line had covered it a second after the cut.
- **A hand or a seat could be lost to a cut of eleven seconds** (#406), found in the code before the drive.

**And on the reciter's side,** the same night (an emulator with Android 13, over the same functions; a voice counts in his microphone, and what came of it is known by that voice at another phone's ear), with somebody on the stage, two questions asked and the chat on:

- **He was heard for twenty seconds under a page that said that he was not,** after any cut in which his microphone was open; then he was silenced, and no press of his healed it. What a person is told of their microphone and what leaves their phone are one thing now, whatever the voice library does, and that is held by a test ([realtime.md](../specs/realtime.md#a-microphone-is-what-it-is-said-to-be)).
- **The app could end as his network came back,** in the voice library's own native code (its makers' issue 1090): once, on this walk, with the screen off. The same build then came through a row of forty cuts without it. The way back is the app's own now, for whoever recites and whoever listens, and does not choose that moment to close a connection. One of the three moments that it does choose was not tried by itself yet. The fault is the library's still, and can be met by a person who leaves the page just then ([what was tried, and what to do when the library is mended](../specs/realtime.md#the-way-back)).
- **In a break his microphone opened by itself after any cut.** After more than ten seconds it is closed now, as the owner ruled.
- **A live he had lost and returned to had his Mushaf at its first page,** and not where he was.
- **What was said to a dark screen was gone when he looked at it.** It waits for him now.
- **A voice server that is stopped and started again has forgotten the room, and nothing brought it back:** the service made one only for a reciter who begins or returns. Now his pass has it made ([the room made again](../specs/realtime.md#the-room-made-again)). Not walked on a phone since.

**Fifty cuts in one row,** on the build with all of this in it, the screen off while he recites, one, two and five seconds in turn: the app never ended, and he was heard again by himself after every one.

| Cut | How many | Heard after the network was switched on again | In the middle |
|---|---|---|---|
| 1 second | 17 | 0.4 to 0.9 s | 0.7 s |
| 2 seconds | 17 | 0.1 to 4.7 s | 4.1 s |
| 5 seconds | 16 | 0.4 to 1.4 s | 0.8 s |

- **What fifty can carry, and what they cannot.** The row shows that he comes back. It does not show that the end of the app is mended: with none in fifty the true rate can still be as high as one in seventeen (19 times in 20), and the build that had ended on the walk came through a row of forty as well.
- **Ten of the seventeen cuts of two seconds took about four seconds,** and no other did. The voice server had seen nothing of the phone for 3.6 to 4.5 seconds, and he was heard within a second of its joining. What the phone waited for is not known: its own network, the pass, or its way to the voice server. The logs of this row do not tell them apart. Nothing was changed for it.

| Side | What happens | Who | What must be so | On an emulator | On the owner's phones |
|---|---|---|---|---|---|
| Listener | The network gone for 5 seconds | Listens | In the live still, and counted. Told, and hears again by itself | As it must. Told within two seconds: «انقطع الاتصال ، نعيد المحاولة.», then «عدت إلى البث». Heard again 1.4 s after the network was back. *Before the mend (below): eight seconds of silence, and nothing said* | Not run yet |
| Listener | | Hand up | The same, and the hand is still up | As it must. Heard again after 1.7 s | Not run yet |
| Listener | | On the stage, microphone open | The same, and the seat is kept. The microphone closes at once and stays closed when the network is back; his next pause opens it | As it must: no sound left the phone after the cut, and at his next pause it was heard after 0.4 s. Told on the way back: «عدت إلى البث ، وميكروفونك مغلق.» | Not run yet |
| Listener | The network gone for 20 seconds | Listens | In the live still, and counted. Told, and hears again by itself | As it must. Told within a second, heard again 6 s after the network was back | Not run yet |
| Listener | | Hand up | The same, and the hand is still up | As it must. Heard again after 3.4 s. *Before #406 the hand could be gone after eleven* | Not run yet |
| Listener | | On the stage, microphone open | As for 5 seconds | As it must. Heard again after 4.7 s; at his next pause it was open after 0.4 s | Not run yet |
| Listener | The network gone for 2 minutes | Listens | After thirty seconds «تعذّر الاتصال», with «أعد المحاولة». A press once the network is back enters again | As it must, after 31 s. It waits for the press also once the network is back; heard about 3 s after the press | Not run yet |
| Listener | | Hand up | The same, and the hand is gone, which they are told | As it must: «عدت إلى البث ، ولم يعد طلبك قائمًا.» (75 seconds away). After 45 seconds the hand was still up when they pressed: the service lets go between thirty and sixty | Not run yet |
| Listener | | On the stage, microphone open | The same, and the seat is gone, which they are told. The microphone closed at once | As it must: «عدت إلى البث ، ولم يعد مقعدك محفوظًا.», heard 2.5 s after the press, and his next pause opened nothing | Not run yet |
| Listener | The app swiped away, and opened again | Listens | Out at once, as by the arrow. The app opens on its main page, and «ادخل البث» enters again | As it must: out within a second, with no service of the app left running. Heard three to five seconds after the press | Not run yet |
| Listener | | Hand up | The same, and the hand is gone | As it must | Not run yet |
| Listener | | On the stage, microphone open | The same, and the seat is gone | As it must; his next pause opened nothing | Not run yet |
| Listener | Left with the arrow, and entered again | Listens | Out at once. Enters as anybody does, and hears | As it must. Heard about 3 s after the press | Not run yet |
| Listener | | Hand up | The same, and the hand is gone | As it must | Not run yet |
| Listener | | On the stage, microphone open | The same, and the seat is gone | As it must | Not run yet |
| Listener | The screen off for a minute | Listens | Goes on hearing | As it must: 70 s of sound without a gap | Not run yet |
| Listener | | Hand up | The same, and the hand is still up | As it must | Not run yet |
| Listener | | On the stage, microphone open | The same, and the seat is kept. The microphone closes with the screen, and they are told when it is on again; his next pause opens it | As it must: «أُغلق ميكروفونك حين غادرت التطبيق.»; at his next pause heard after 0.5 s | Not run yet |
| Listener | The reciter gone for 20 seconds | Listens | After ten, a break and «انقطع اتصال القارئ ، ننتظر عودته». Then «عاد القارئ», and a break until he presses play | As it must. The page said so 13 s after he was gone, and he was heard within a second of his play | Not run yet |
| Listener | | Hand up | The same, and the hand is still up | As it must | Not run yet |
| Listener | | On the stage, microphone open | The same, and the seat is kept, with a microphone that was open | As it must | Not run yet |
| Listener | The reciter gone for longer than the live waits, with one listening | Listens | After ten seconds, a break that waits for him. It ends ten minutes after he dropped, however many listen (the owner, 27 December 2026): «انتهى البث ، انقطع اتصال القارئ» | As it must: it ended ten minutes and three seconds after he dropped, with one listening | Not run yet |
| Listener | | On the stage, microphone open | The same, and the seat is kept while he is waited for | As it must, and the microphone that was open stayed open while he was waited for. For the last two seconds the page said «توقّف صوت البث.» before it said that the live is over | Not run yet |
| Listener | The voice server silent for 12 seconds, the network there | Listens | Told, and hears again by itself | As it must: «جارٍ وصل الصوت» after 6 s, gone and heard again as soon as the server answered. A break of a minute in which nobody spoke said nothing of the kind | Not run yet |
| Beside the app | The network gone for 5 seconds, and for 20 | Reads in the Mushaf | The dock says «انقطع الاتصال ، نعيد المحاولة.» within two seconds, and is as before once the live is heard again, by itself. The page of the Mushaf does not move | Not run yet | Not run yet |
| Beside the app | The network gone for 2 minutes | Reads in the Mushaf | After thirty seconds the dock goes, and the line at the page's foot says «توقّف صوت البث.» The card on ذِكر says why, and «استمع» hears it again once the network is back | Not run yet | Not run yet |
| Beside the app | The screen off for ten minutes | On the main page | Heard all the while, and counted once | Not run yet | Not run yet |
| Beside the app | Another app in front for a minute | On the main page | Heard all the while. The dock is there on the way back | Not run yet | Not run yet |
| Beside the app | The app swiped away | On the main page | Silent within a second, no longer counted, and no service of the app left running. The app opens with no dock | As it must (28 December 2026). The app gave the phone's sound back 0.5 s after the swipe, as soon as the phone had closed it. It was out of the live's sound after 0.9 s, and after 2.8 s when the home screen was opened first. The voice's service and its notification are gone, and the app opens with no dock | Not run yet |
| Beside the app | The app swiped away | The live's page open | The same | As it must: the phone's sound given back after 0.4 s, and out of the live's after 1.9 s, by way of the home screen. «ادخل البث» entered again | Not run yet |
| Beside the app | The reciter gone for 20 seconds, and back | On the main page | After ten the dock says «انقطع اتصال القارئ», without its dot; then «مباشر ، استراحة», until he presses play | Not run yet | Not run yet |
| Beside the app | The live ends, another app in front | On the main page | Silent. On the way back no dock, no card of it, and nothing said | Not run yet | Not run yet |
| Reciter | The network gone for a second | Recites | The live goes on. He is told if it lasts, and heard again by himself | As it must. Heard 0.4 to 0.9 s after the network was back, 17 times of 17 with the screen off | Not run yet |
| Reciter | | In a break, his microphone open | The same | As it must. They missed two seconds | Not run yet |
| Reciter | The network gone for 5 seconds | Recites | The live goes on as a recitation. He is told that nobody hears him; then heard again by himself, with his page, his place, the stage and the questions as they were | As it must. Told after two and a half seconds: «انقطع الاتصال ، فلا يسمعك أحد. نعيد المحاولة.»; then «عدت إلى البث» and «يسمعك المستمعون الآن.», heard 0.9 s after the network was back. After a cut of two seconds it can take four (above) | Not run yet |
| Reciter | | In a break, his microphone open | The same, and the ayah shown, what he had typed and the chat too | As it must. Heard again after 1.2 s | Not run yet |
| Reciter | | The screen off, in both | The same | As it must: after 0.7 s while he recited, and 0.8 s in a break. *Before the mend the app ended here once* | Not run yet |
| Reciter | The network gone for 20 seconds | Recites | After ten seconds a break that waits for him, and whoever listens is told that he is away. When he is back he is told that it is one; his microphone is closed, and his play goes on from where he was | As it must. Whoever listens was told after 13 s; he was back 0.7 s after his network: «عدت إلى البث ، وهو في استراحة. اضغط التشغيل لتكمل.» | Not run yet |
| Reciter | | In a break, his microphone open | The same, and his microphone is closed when he is back | As it must; back after 0.8 s | Not run yet |
| Reciter | | The screen off, in both | The same, and what he is told waits until he looks | As it must; back after 1.0 and 0.9 s. *That it waits is held by a test and not walked* | Not run yet |
| Reciter | The network gone for 2 minutes | Recites | After thirty seconds «تعذّر الاتصال». A press once the network is back returns him to a break, at the page he was at | As it must. It waits for the press also once the network is back | Not run yet |
| Reciter | The app swiped away, and opened again | Recites | Nobody hears him, at once; after ten seconds a break that waits for him. The app opens on its main page, and «عُد إلى بثك» returns him | As it must: silent within a second. His Mushaf opens at the live's place | Not run yet |
| Reciter | The way back pressed | Recites, or in a break | It asks whether to end the live, and leaves nothing by itself; with no connection it asks whether to go out | Held by tests, not walked | Not run yet |
| Reciter | The screen off for a minute, or another app in front for half of one | Recites, or in a break with his microphone open | He is heard without a gap | As it must, in all four | Not run yet |
| Reciter | The voice server silent for 10 seconds, the network there | Recites | Told that nobody hears him, and heard again by himself. The live goes on | As it must. Told after four seconds; heard 1.1 s after the server answered | Not run yet |
| Reciter | | In a break, his microphone open | The same | As it must; after 2.4 s | Not run yet |
| Reciter | The voice server stopped for 10 seconds, and started again | Recites, or in a break | The same as silent | Not run since the mend. *Before it he was told, and nobody heard anybody again in that live* | Not run yet |

### 6. Load and time

- Joining takes under three seconds; the sound has no gaps a person can hear; a state change stays within the bar of layer 4.
- The server's memory and the phones' battery cost per hour are written down, and neither grows through the hour.
- The MacBook serves tens of listeners. The number it was tested with is written on the live's settings page for testers.

### 7. Rehearsals

A real reciter, a moderator and listeners on real phones, following a checklist: start on time from a reminder, a break with three speakers, a question shown, a person removed, a dropped connection, the end with and without the two hours of chat.

- Each rehearsal is written up in the stage's PR: what failed, and the test that now covers it.

## Privacy checks

- After a live ends (and after its two hours, if kept), the service holds no chat text.
- Logs hold no message text, no names and no sound.
- The app's and the service's keys come from build settings; a test searches the built app for the server's secret.
- Usage events from the live are only those in the tracking plan, none once the person has turned the switch off, and none for a moderator, a reciter or an owner.

## Done means

The live is done when layers 1 to 6 pass, two rehearsals in a row end with nothing new to fix, and the verse tracking gate has been decided either way.
