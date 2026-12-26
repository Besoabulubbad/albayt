# The seam to the service

Everything in the app that talks to a server goes through one seam, `:core:realtime`. The brief asks that "everything that talks to the server" stay "behind one interface ... so the server can be swapped"; this page says what that interface is, what it promises to a screen, and what a real service must do behind it. Today nothing real is behind it: a published build is bound to nothing, and tests and a developer's build that asks for it are bound to a stand-in that keeps a whole house in memory.

**Where this comes from.** The map of stage 5 ([stage-5-map.md](stage-5-map.md)), version 4 of its cut; [ADR 0054](../adr/0054-accounts-roles-and-live-reminders-on-firebase.md) (accounts, roles, the schedule and reminders in Firebase; the voice server apart, entered with a pass; the request to become a reciter); [ADR 0040](../adr/0040-roles-and-access.md) and [ADR 0041](../adr/0041-round-2-and-the-apps-own-update.md) (roles and the owner's page); [live-rules.md](live-rules.md), whose rules the seam speaks; [errors.md](errors.md), whose nine causes a failure is one of. Where those are silent this page takes a proposal and marks it **proposed**; they are gathered in [the last part](#proposed).

**Not here.** Any screen. Any network library, and anything of Firebase: no type of the seam names it, and none assumes a service of our own that is asked over HTTP. The voice itself: the seam has the pass into it and nothing more.

## Its shape

The seam is seven small interfaces, one for each area, gathered in `Realtime`. A screen is handed the one it needs and never learns what is behind it.

Every area is the same two things:

- **A flow of state** (`StateFlow`): what is so now, whole. A screen draws from it and from nothing else. It always has a value, and it is never one the rules do not allow.
- **Requests** that suspend and come back as one of three answers (`Answer`), with no fourth. Nothing throws, and nothing is a string.

| Answer | When | What a screen does |
|---|---|---|
| Done | It was asked and granted | Nothing: the state has already changed |
| Refused, with why | It was asked and the rules said no. The reason is the rules' own, of the type the area names (`Refusal`, `RoleRefusal`, `RequestRefusal`, `AccountRefusal`, `HouseRefusal` of `:core:live`; `SessionRefusal`, `ScheduleRefusal`, `PassRefusal` of the seam) | Says exactly why, in that reason's words |
| Failed, with a cause | It could not be asked, or no answer came. The cause is one of the app's nine (`Cause`) | Says the cause's one line with its button (errors.md, part 2) |

- **A refusal is not a failure.** "The stage is full" is the live working as it should; "no connection" is not. They are different types so that a screen cannot say one in the words of the other.
- **A request a screen should never have sent** (words with nothing in them, a request to a build that has no service) is answered as the cause `unexpected`: it is a fault of the app, not of the person.
- **A request changes nothing on the phone by itself.** The service decides (ADR 0036, ADR 0054); the state changes when the service says so, and the answer arrives after the state has.

## What is bound

| Binding | Where | What it is |
|---|---|---|
| Nothing (`NoService`) | Every build, by default (`realtimeModule`, among the app's own modules) | No session at all: signed out, with no way to sign in offered; no schedule, not even an empty one; no part of the app said to be open or closed; out of every live. "The app says only what is true of its build" (ADR 0048; the map's point 29, **proposed** there and taken) |
| The stand-in (`standInModule`) | Tests, and a developer's build that asks for it ([below](#the-stand-in-in-a-developers-build)) | A whole house in memory ([below](#the-stand-in)) |
| The real service | A build that has one, from the module that owns its library | Firebase, by ADR 0054. Not built |

- A build's own modules come after the app's, so a later binding takes the place of `NoService` (`initKoin(extra = ...)`).
- **A published build has no session.** `AppModulesTest` holds the app's own modules to it; `NoServiceTest` holds every state and every answer of `NoService`.
- **The stand-in is never shipped as the service.** No file of the app names it but the seam's own module (`ArchitectureTest`). A developer's build binds it through that module's own function (`developerStandInModule`), which the debug build's source calls and no other source does.

### The stand-in in a developer's build

Bound since 26 December 2026, with the first screens over the seam ([screens/account.md](screens/account.md), "An account"). It is off unless it is asked for, and no build that is handed out can be given it.

- **To turn it on,** build the debug app with the setting `albayt.standIn`:
  ```bash
  ./gradlew :app:android:installDirectDebug -Palbayt.standIn=true
  ```
  Without the setting, or with it empty, the debug build is bound to nothing, like every other build. It can also be kept in `~/.gradle/gradle.properties` as `albayt.standIn=true`; never in the repository's own `gradle.properties`.
- **Who signs in.** «تابع بحساب Google» signs in a person who has no account yet, so the first sign-in asks for a name (A4b). «تابع بحساب Apple» signs in one of the house's people ([the cast](#the-stand-in)): the moderator with `true`, or the person the setting names by their name in the cast: `-Palbayt.standIn=fatima` for an owner, `abdullah` for the top owner, `yusuf` for a «مشرف أول», `ahmad` for a reciter, `sara` for a member with no role. A name that is nobody's is the moderator.
- **Every request waits six tenths of a second,** so that what a screen shows while it is asked can be seen.
- **Nothing is kept.** The house is in the app's memory: closing the app's process empties it, and the phone is signed out at the next start. Time does not pass in it yet (`keepTime` joins with the schedule's screens).
- **Where it lives.** `app/android/src/debug/kotlin/app/albayt/DeveloperBuild.kt` reads the setting and binds `developerStandInModule` (`:core:realtime`); the builds that are handed out or measured (`release`, `benchmark`) compile `src/published/kotlin/app/albayt/DeveloperBuild.kt` in its place, which holds nothing. The setting reaches only the debug build, as a value of that build alone (`app/android/build.gradle.kts`). So a release build has no line that names the stand-in, whatever it is given.
- **The scripted drives** `tooling/flows/account.yaml`, `owners-page.yaml` (an owner's: `-Palbayt.standIn=fatima`) and `owners-page-roles.yaml` (a «مشرف أول»'s: `yusuf`) need such a build, say so in their heads, and are left out of the run of every flow.
- **The iPhone app** has no such build yet.

## The areas

For each: what it promises a screen, then what a Firebase implementation must do behind it (ADR 0054). "Must" there is this page's reading of that ADR for the seam; the trial of accounts and its own ADR decide how.

### The session (`Session`)

Signed out, signing in, or signed in with an account.

- **Signed out says which ways in the build has** (`offered`: Google, Apple, both, or none). A screen draws a button for each and no other, and with none it draws no way in at all.
- **Signing in** is one request by provider. It answers when everything is over: the provider's own sheet, its answer checked by the service, and the account made at a first sign-in. A sheet the person closed is its own answer (`Cancelled`), and nothing is said.
- **A first sign-in gives an account with no name yet,** and the first name the provider gave, if it gave one, for A4b's field to start with (the map's point 2: it may give none).
- **Signed in starts signed in.** An implementation that keeps a sign-in across starts begins in "signed in" with the account as the phone last had it, never in "signed out" first: a person who holds a role holds it from the app's first moment.
- **Signing out** forgets what came from the service. A live being heard goes on as a visitor's listening (the map's point 8, **proposed** there and taken).
- **Deleting the account** deletes it at once and signs the phone out. An owner's is refused (`AnOwnerStays`; the map's point 7, **proposed** there and taken).

Behind it, Firebase: Authentication with Google and Apple and nothing else; the provider's sheet is shown by the implementation, which is given what the platform needs for it (an activity on Android) where it is bound, never through this interface. `offered` is what that build was given the settings for. The account is the Firestore record keyed by the sign-in's id; the role is read from the sign-in's claims. Deleting is the function that deletes the record, what is kept under it, the device addresses and the sign-in itself.

### The account (`OwnAccount`)

The signed-in person's own: the name people see, the picture's number (one of 36, or none), the account number (eight digits, read and never changed), the role, the day it was made; and the list of people this account blocked.

- **The name and the picture are changed here.** What they may be is the rules' (`nameRefusal`, `pictureRefusal`): a name is kept without the spaces around it and is 2 to 30 characters.
- **A change of role by someone else arrives by itself,** in this state and in the session's.
- **Blocking is asked inside a live;** the list is kept with the account across lives, and a person is taken off it here.

Behind it, Firebase: writes to the person's own record that the rules of Firestore allow (the name, the picture) and refuse for everything else (the number, the role, the day); a listener on the record for changes made elsewhere.

### Roles and the owner's page (`House`)

- **What is open for this person** (`open`): the parts of the app open for them now; for someone signed out, those open for everyone (ADR 0040). The parts are data (`PartId`), so one joins without new code (the map's point 24, **proposed** there and taken).
- **What their role holds of the page** (`finds`, `browses`, the record of changes, the parts with their state): each is null or false for a person who may not have it. These say what to show; the service still decides each request.
- **The list of everyone** is the owners'. **Finding** is an owner's and a «مشرف أول»'s: by the name people see, the full name, the account number, or the whole email.
- **A person is shown as the asker's role may see them:** the full name only to an owner and a «مشرف أول», the email only to an owner. A null email before an owner's eyes is one its person hid.
- **Each person comes with the roles the asker may give them now** (`canBe`), by the rules, so a screen draws those choices and no others.
- **Giving and taking a role** is one request; taking is giving "member". It takes effect at once, also in the middle of a live, and its line is the first of the record. A line whose person deleted their account stays, without the name.
- **A part** is closed, open for the people named, or open for everyone.

Behind it, Firebase: every request here is a function, which checks who asks with the same rules (`changeRole`, `houseRefusal`), writes the claim and the record's line, and tells the person's phones. The list of owners is a record only the administrator's tools write. The email is read from Authentication by the function, for an owner only. Offline, the app keeps the last answer it had for `open` (ADR 0040): that keeping is a use case of `:core:domain` and is not built.

### The schedule (`Schedule`)

The lives on air and the ones to come, as cards: enough to draw ذِكر's card and the main page's line, with the count of listeners, without entering a live (the map's point 28).

- **Its state is one of four:** not here (this build has no service: nothing of a live is drawn), loading, known, or unknown with its cause and what was last known. "Unknown" is E3 with no connection and «الخدمة لا تستجيب الآن» for a service that does not answer (the map's point 31); the two are told apart by the cause, never guessed.
- **«ذكّرني» is this phone's,** not the account's: a visitor asks for it too. So is "tell me of every live", off until asked (ADR 0054). The leave to notify is the phone's own and is asked before either.
- **A reminder for a live that has begun is refused,** and one for a live that is over or was never there.
- **A live is set** here, for a moment or to begin now, by a «قارئ» or by an owner, who is then its reciter and an owner still (the owner, 26 December 2026; the rules' `openLive`). Nobody else may.

Behind it, Firebase: the schedule is read from Firestore, with its own offline copy as "what was last known". «ذكّرني» subscribes the phone to that live's messages, and "every live" to all of them (Cloud Messaging); a message "names the reciter and what was announced" and "never names a verse being recited". Setting a live is a function.

### The request to become a reciter (`RecitingRequests`)

ADR 0054. One request at a time for a person, so a request is named by whose it is.

- **Its state:** the person's own request with everything of it (what was written, its conversation, a decline's sentence), and, for those who may answer (an owner, a «مشرف أول»), the requests to answer, newest first. Null for anyone who answers none.
- **Written, sent, taken back.** What is written is kept while it is being written; what was sent is not rewritten (**proposed**). Taking it back deletes it and its conversation at once.
- **The conversation** is text, either side, while the request is open.
- **Its answer:** accepting gives the reciter's role through the rule that gives any role, so it is in the record of changes; declining may carry a sentence, and asking again waits a week.
- **Its room** is opened and closed by those who answer. Entering is asked here; the sound is asked of the voice's door.
- **Kept for thirty days after its answer,** then nothing of it is.

Every step is the rules' `decideRequest`. Behind it, Firebase: the request and its conversation are documents that only its person and those who answer can read (the rules of Firestore, tested from outside); each step is a function; a new message is told by a push "that says only that there is one"; a scheduled function deletes what is thirty days past its answer.

### A live (`Lives`)

- **How this phone is in a live:** out, joining, in (with the live as this person is sent it), returning (the connection dropped and the phone tries; the live as last seen), or lost (it stopped trying; entering again is the way back).
- **What a phone is sent is the rules' own cut** for that person (`LiveState.seenBy`, live-rules.md): no type of it has a field for who asked a question, who reported or who set a place. With it come the faces of the people it names and the names of the question's subjects.
- **Every request of the rules goes one way,** `ask(live, ask)`, entering and leaving too, as the person signed in on the phone or as a visitor. The rules' refusal comes back as it is.
- **One live at a time.** Entering another, or beginning one, leaves the first. Listening from the card and being inside are one connection with two ways, so going from one to the other is a request like any other and the sound has no gap (the map's point 33).
- **A phone goes on following a live that ended, or that it was removed from,** so a screen can say so. Leaving ends the following, whatever the rules answer.
- **What this person is told** (`told`) is the moments: a hand accepted, a message hidden, the reciter away. The state is what they add up to. A notice missed while the phone was away is not sent again; the state is always whole.

Behind it: the service holds the live and sends each phone its cut over the service's own connection; the voice server carries sound alone (the map's point 28, **proposed** there and taken for the seam's shape; the second trial measures it). Every request is judged by the same `decide` where it is believed. In Firebase that is a function for each request and a listener for the state; whether that meets the bar "9 in 10 listeners within one second" is the second trial's to measure, and if it does not, what carries the state changes behind this interface and no screen does.

### The pass into the voice (`VoiceDoor`)

Only its shape: a pass is asked for a room (a live, or the room of a request to recite), and is given, refused with the rules' reason, or failed with a cause. A pass is for one room, one person and a short time, and its word is never printed.

- **For a live:** to a phone the live holds, while it runs. Not before it begins, not to a removed person, not for the chat kept after it (`LiveState.voiceRefusal`).
- **For a request's room:** to its person and those who answer, while the room is open.
- **A pass is taken back** when the rules would no longer give it: its phone left, the room closed, its time passed.

Behind it, Firebase: "a pass that a function makes after checking the person's role", with the voice server's key in the secret store. Whoever plays the sound hands the pass to the voice library; none of that is here.

## The stand-in

`StandInHouse`: the service standing in for itself, in memory. Screens are built over it before any server exists.

- **It decides nothing.** Every request is handed to the rules of `:core:live` (`decide`, `openLive`, `changeRole`, `decideRequest`, and the account's and the owner's page's rules), so what it refuses is what the service will refuse, for the same reason. What it adds is the keeping the rules leave to the service: who exists, what was written, who asked to be reminded.
- **It is deterministic.** It has no clock and no chance of its own. Time passes when it is told (`pass`), and what is drawn (an account's number) is drawn from a seed. `keepTime` lets time pass by itself, for a developer's build.
- **It starts with people** (`Cast`): one top owner, an owner, two «مشرف أول», two moderators, two reciters and four members, one of whom joined today and hid their email; and two people with no account yet, one of whom the provider names and one it does not.
- **It starts with a schedule:** a live twenty minutes on, one every dawn, and one every Friday that an owner set and recites; and with «دراسة» open for everyone.
- **One live is scripted** (`script`): fourteen steps, from ten minutes before its hour to the end of its kept chat, taken one at a time by people of the cast. Each step is a request to the rules or time passing. A step the rules refuse, because someone at a real phone acted first, is named and not forced.
- **A phone** (`phone(name)`) is the whole seam as one phone has it. Any number of them share the house, so a test is a moderator and a listener at once. A phone can lose its connection and have it back.
- **It can be told to fail,** with each of the nine causes: every request then fails with it, and every schedule says it cannot be known. **It can be told to be slow:** every request waits, and the state under way (signing in, joining, asking for a pass) shows while it does.
- **What the service would send from outside the app** (a reminder, a role given, news of a request) is kept as a list a test reads. None of those types can carry a verse.

It does not: check that an ayah exists (the rules hold none of the Quran's data), fill the portion of a repeating live that recited a surah or a range, know a reciter's time zone (its reciters live on the service's clock), or guard against a flood of messages.

## The contract

`RealtimeContract` (`:core:testing`): what every implementation of the seam must do, as one suite of 36 named promises. It speaks only the seam's interfaces and the rules of `:core:live`, which are its oracle wherever a refusal is the rules' to give.

- It is a list of promises and not a class of tests, so the module of any implementation runs it in one test of its own, over a house that implementation gives (`ContractWorld`: a phone for each of ten kinds of person, time that can be made to pass, a service that can be made unreachable).
- **The stand-in passes it** (`StandInContractTest`). **The Firebase implementation will pass the same list,** over its test house on the emulator, before it is bound to any build.
- Each promise is checked over a house of its own. One that does not hold is named with why, and the others are still checked.

Beside it, for the stand-in (`:core:realtime`'s own tests): every state and answer of `NoService`; the stand-in's people, schedule, script, clock, slowness and lost connections; and a walk in which ten phones of every kind ask whatever comes to them, a few hundred times from a seed and over six seeds, while the script runs, with every value every flow gave held to what the documents say can be (never more than nine on the stage, nobody but the reciter heard while reciting, no place outside a running live, no chat text after the end, no phase that cannot follow the one before).

## A role held is never counted

The one rule of this version that is the app's own and not the service's (`RoleHeld`, `:core:domain`): "people who hold a role are never counted" (tracking plan, rule 6). It follows the session. The last answer is kept on the phone, beside the usage switch's own kept "off" and apart from the person's database, and the counting starts from it, so a person who holds a role is not counted before the service has answered, with no connection, or after the app was closed (the map's point 22, **proposed** there and taken). A role lost starts the counting again only once that is kept, and only with the person's own switch on. One word is kept, that a role is held, and not which.

## Proposed

Where the documents were silent and the seam had to answer. Each is built and tested as written, and is the owner's to change.

From the map of stage 5, each as it was proposed there:

1. **Point 6.** An account's number is eight digits, the first not a zero, drawn at random and never given twice.
2. **Point 7,** in part. Everything kept under an account goes at once; the record of changes keeps its line without the name; an owner's account is not deleted from the app. A live its person set and never began goes with it (this page's own).
3. **Point 8,** in part. Signing out forgets what came from the service, and a live being heard goes on as a visitor's listening. Whether it asks first is the screen's.
4. **Point 10,** in part. A visitor is in a live by a pass of its phone's own, and one who is inside reads the chat.
5. **Point 22.** The last answer about a role is kept on the phone, and either saying "holds a role" stops the counting.
6. **Point 24,** in part. The parts that can be opened are data, and the stand-in lists the one the app has.
7. **Point 28.** The service holds the live's state and sends it; the voice carries sound alone. Taken for the seam's shape; the measurement is the second trial's.
8. **Point 29.** A build with no service is a visitor's app with no way in and nothing of a live.
9. **Point 31,** in part. A service that does not answer is the cause `service`, in every answer and in the schedule's state; where its line stands on each page is the page's.

This page's own:

10. **A request the app should never have sent** is the cause `unexpected`, and a build with no service answers so.
11. **What was sent of a request to recite is not rewritten.**
12. **A reminder is refused for a live that has begun.**
13. **A phone follows one live at a time,** and beginning a live is entering it.
14. **Deleting an account in a live** leaves its phone listening as a visitor, as signing out does.
15. **A feature may depend on the seam** and on `:core:live`, and on nothing else of the service (`modules.md`).

## Left for the pieces that follow

- The real service behind the seam, with the providers' own sign-in (the map's version 6). The sheet of the sign-in is built over `Session` (version 5): with the stand-in, a press signs in one of its people.
- `signed_in` and the three `open_` properties as the session and the parts say them, which the tracking plan's owner reads first; and the last answer about what is open, kept for a phone with no connection.
- ~~«ما نحفظه عنك»: the word kept on the phone that a role is held joins what that page lists.~~ Done with حسابي signed in (A9): a person who holds a role reads it under the line that stands in the switch's place ([screens/account.md](screens/account.md)). No published build writes it today, since none has a session.
- أسئلتي, «رأيك» and the announcement line: no interface here names them yet; each joins with its page (version 7 and the owner's page).
- ~~The owner's page over `House`.~~ Its first part is built (26 December 2026; [screens/account.md](screens/account.md), "«إدارة البيت»"): the accounts, a person's role and the record, with nothing added to the seam. What it showed the seam lacks is in the map's points 54 to 56: the list of everyone comes whole, nothing tells a «مشرف أول» of a role changed elsewhere, and one person is asked for through the search. Opening and closing a part (`setPart`) has no screen yet.
- The voice, and the live as the third sound.
