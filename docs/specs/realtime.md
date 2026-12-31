# The seam to the service

Everything in the app that talks to a server goes through one seam, `:core:realtime`. The brief asks that "everything that talks to the server" stay "behind one interface ... so the server can be swapped"; this page says what that interface is, what it promises to a screen, and what a real service must do behind it. Since 26 December 2026 one real thing is behind it, on Android, and since 27 December for the whole of it: the session, the person's own account, roles with the owner's page, the request to become a reciter, what the phone is told of the account, the lives' schedule, a live, and the pass into its sound, on Firebase ([The Android side](#the-android-side-the-session-the-account-and-the-owners-page-on-firebase)). Every other build is bound to nothing, and tests and a developer's build that asks for it are bound to a stand-in that keeps a whole house in memory.

**Where this comes from.** The map of stage 5 ([stage-5-map.md](stage-5-map.md)), version 4 of its cut; [ADR 0054](../adr/0054-accounts-roles-and-live-reminders-on-firebase.md) (accounts, roles, the schedule and reminders in Firebase; the voice server apart, entered with a pass; the request to become a reciter); [ADR 0040](../adr/0040-roles-and-access.md) and [ADR 0041](../adr/0041-round-2-and-the-apps-own-update.md) (roles and the owner's page); [live-rules.md](live-rules.md), whose rules the seam speaks; [errors.md](errors.md), whose nine causes a failure is one of. Where those are silent this page takes a proposal and marks it **proposed**; they are gathered in [the last part](#proposed).

**Not here.** Any screen. Any network library, and anything of Firebase: no type of the seam names it, and none assumes a service of our own that is asked over HTTP. The voice library: the seam has the pass into the voice and, since 26 December 2026, the shape of the voice itself ([The voice](#the-voice)), and names no library for either.

## Its shape

The seam is eight small interfaces, one for each area, gathered in `Realtime`. A screen is handed the one it needs and never learns what is behind it.

Every area is the same two things:

- **A flow of state** (`StateFlow`): what is so now, whole. A screen draws from it and from nothing else. It always has a value, and it is never one the rules do not allow.
- **Requests** that suspend and come back as one of three answers (`Answer`), with no fourth. Nothing throws, and nothing is a string.

| Answer | When | What a screen does |
|---|---|---|
| Done | It was asked and granted | Nothing: the state has already changed |
| Refused, with why | It was asked and the rules said no. The reason is the rules' own, of the type the area names (`Refusal`, `RoleRefusal`, `RequestRefusal`, `AccountRefusal`, `HouseRefusal` of `:core:live`; `SessionRefusal`, `PassRefusal` of the seam; `ScheduleRefusal` is the rules' `ReminderRefusal` by the seam's name) | Says exactly why, in that reason's words |
| Failed, with a cause | It could not be asked, or no answer came. The cause is one of the app's nine (`Cause`) | Says the cause's one line with its button (errors.md, part 2) |

- **A refusal is not a failure.** "The stage is full" is the live working as it should; "no connection" is not. They are different types so that a screen cannot say one in the words of the other.
- **A request a screen should never have sent** (words with nothing in them, a request to a build that has no service) is answered as the cause `unexpected`: it is a fault of the app, not of the person.
- **A request changes nothing on the phone by itself.** The service decides (ADR 0036, ADR 0054); the state changes when the service says so, and the answer arrives after the state has.

## What is bound

| Binding | Where | What it is |
|---|---|---|
| Nothing (`NoService`) | Every build, by default (`realtimeModule`, among the app's own modules) | No session at all: signed out, with no way to sign in offered; no schedule, not even an empty one; no part of the app said to be open or closed; out of every live. "The app says only what is true of its build" (ADR 0048; the map's point 29, **proposed** there and taken) |
| The stand-in (`standInModule`) | Tests, and a developer's build that asks for it ([below](#the-stand-in-in-a-developers-build)) | A whole house in memory ([below](#the-stand-in)) |
| Every area on Firebase (`accountsModule`, `:core:accounts`) | The Android app that is handed out as a file, when its build was given the app's Firebase settings with the sign-in's client in them ([The Android side](#the-android-side-the-session-the-account-and-the-owners-page-on-firebase)) | The eight areas, real: `Session`, `OwnAccount`, `House`, `RecitingRequests`, `Notices`, `Schedule`, `Lives` and `VoiceDoor` |
| The sound of a room (`voiceModule`, `:core:voice`) | The Android app that is handed out as a file, when its build was given a voice server's address ([The voice](#the-voice)) | `Voice`, by LiveKit's library. Every other build is bound to `NoVoice` (`realtimeModule`). It is not an area of the service, and whatever is bound as the service leaves it as it is |

- A build's own modules come after the app's, so a later binding takes the place of `NoService` (`initKoin(extra = ...)`).
- **A build with no service has no session.** `AppModulesTest` holds the app's own modules to it; `NoServiceTest` holds every state and every answer of `NoService`. A published build that binds the session on Firebase offers its way in only to a person who chose the app's early versions; to everyone else its session is `NoService`'s, state for state (`AccountsOnFirebaseTest`).
- **The stand-in is never shipped as the service.** No file of the app names it but the seam's own module (`ArchitectureTest`). A developer's build binds it through that module's own function (`developerStandInModule`), which the debug build's source calls and no other source does.

### The stand-in in a developer's build

Bound since 26 December 2026, with the first screens over the seam ([screens/account.md](screens/account.md), "An account"). It is off unless it is asked for, and no build that is handed out can be given it.

- **To turn it on,** build the debug app with the setting `albayt.standIn`:
  ```bash
  ./gradlew :app:android:installDirectDebug -Palbayt.standIn=true
  ```
  Without the setting, or with it empty, the debug build is bound to nothing, like every other build. It can also be kept in `~/.gradle/gradle.properties` as `albayt.standIn=true`; never in the repository's own `gradle.properties`.
- **Who signs in.** «تابع بحساب Google» signs in a person who has no account yet, so the first sign-in asks for a name (A4b). «تابع بحساب Apple» signs in one of the house's people ([the cast](#the-stand-in)): the moderator with `true`, or the person the setting names by their name in the cast: `-Palbayt.standIn=fatima` for an owner, `abdullah` for the top owner, `yusuf` for a «مشرف أول», `ahmad` for a reciter, `sara` for a member with no role. A name that is nobody's is the moderator.
- **Two members have already asked to recite** (ADR 0054): نور, with one line in the conversation, and ليلى. So an owner's and a «مشرف أول»'s build has requests to answer. A build that signs in one of the two has only the other's.
- **Every request waits six tenths of a second,** so that what a screen shows while it is asked can be seen.
- **Its live is heard** when the build is also given a voice server on the house's Wi-Fi (since 27 December 2026). The stand-in's own pass opens nothing, so the developer's build asks a small program beside the voice server for one the server takes; the stand-in's rules still say who may enter, and the trial's key stays on the Mac. On the Mac, in two windows, and then the app:
  ```bash
  tooling/voice-trial/server.sh
  node --experimental-strip-types tooling/voice-trial/hear.ts      # once before: (cd tooling/voice-trial && npm ci)
  ./gradlew :app:android:installDirectDebug -Palbayt.standIn=true -Palbayt.voiceServer=ws://$(ipconfig getifaddr en0):7880
  ```
  About eighty seconds after the app starts, its scripted live is on air; what is heard in it is a steady tone, not a recitation. `hear.ts` hands a listener's pass to anybody on that Wi-Fi who asks while it runs. The door that asks (`DeveloperDoor.kt`) is of the debug build's own source, so no build that is handed out holds it.
- **Nothing is kept.** The house is in the app's memory: closing the app's process empties it, and the phone is signed out at the next start.
- **Time passes in it by itself,** a second at a time, from the phone's own moment at the app's start, so that a live's day and hour read as they would for real (since 26 December 2026, with ذِكر's live part; `DeveloperTime`).
- **Its one scripted live plays by itself** (`StandInHouse.play`), so that ذِكر and the main page can be seen in each state of a live with one phone: it is to come for the app's first minute (twenty minutes on, by its clock); then a step every twenty seconds: about to begin, on air, people in it, the place set and moved, a break with the chat, hands, the recitation again, the reciter away and back, and its end, about five minutes after the app started. The two lives that repeat stay to come. The script's last step, the two hours after which a kept chat closes, is not taken. The house's clock jumps where a step waits for it (ten minutes, at the first), so after that step it runs ahead of the phone's: «بعد ٢٠ دقيقة» on the next live's card is the phone's own reading, and gives way to «يبدأ بعد قليل».
- **Where it lives.** `app/android/src/debug/kotlin/app/albayt/DeveloperBuild.kt` reads the setting and binds `developerStandInModule` (`:core:realtime`); the builds that are handed out or measured (`release`, `benchmark`) compile `src/published/kotlin/app/albayt/DeveloperBuild.kt` in its place, which holds nothing. The setting reaches only the debug build, as a value of that build alone (`app/android/build.gradle.kts`). So a release build has no line that names the stand-in, whatever it is given.
- **The scripted drives** `tooling/flows/account.yaml`, `live-schedule.yaml` (ذِكر's live part, for a visitor: it waits through the scripted live, about six minutes), `owners-page.yaml` and `reciting-requests.yaml` (an owner's: `-Palbayt.standIn=fatima`), `owners-page-roles.yaml` (a «مشرف أول»'s: `yusuf`), and `reciting-request.yaml` and `account-news.yaml` (a member's: `sara`) need such a build, say so in their heads, and are left out of the run of every flow.
- **The iPhone app** has no such build yet.

### The real functions in a developer's build

Since 27 December 2026. The stand-in is one phone's own house: a person on another phone, or a program on the Mac, is not in it. So a drive with two sides ([testing/live.md](../testing/live.md), layer 5) is made against the real functions, in the Firebase emulator suite of the Mac, with the real voice server and the real program between the two. Nothing of Google's is reached: the project is the made-up `demo-albayt`.

```bash
./gradlew :firebase:rules:toFunctions && (cd firebase/functions && npm ci) && (cd server && npm ci) && (cd tooling/voice-trial && npm ci)   # once
VOICE_PORT=17880 server/try.sh "node --experimental-strip-types ../../tooling/voice-trial/reciter.ts 18556"                         # the reciter, on the Mac
./gradlew :app:android:installDirectDebug -Palbayt.emulators=layla -Palbayt.voiceServer=ws://10.0.2.2:17880                         # the app, on the emulator
```

- **`-Palbayt.emulators=<a name>`** binds the seam on Firebase as the handed-out app does ([The Android side](#the-android-side-the-session-the-account-and-the-owners-page-on-firebase)), at the emulator suite's addresses on the machine the voice server's setting names. «تابع بحساب Google» signs in a made-up person of that name, with no sheet of Google's: the one thing replaced. It is read by the debug build of the handed-out app alone (`src/directDebug`), and takes the stand-in's place where both are given.
- **`reciter.ts`** begins a live and recites one steady tone in it, answers on port 17891 for what he does (`/break`, `/accept`, `/play`, `/short`, `/mute`, `/down`, `/remove`, `/end`), and measures what reaches a second listener's ear. That listener, «عمر», does what he is asked to as well (`/write`, `/hand`, `/speak`), and with `LISTENERS=4` before the command three more listen beside him, who report what he wrote (`/report?by=3`). The emulator is started with `-no-audio`, as every one is ([the rule](../guides/helper-brief.md)), or `run.sh` refuses it: `injectAudio` opens the Mac's own microphone otherwise. With the port it was given for its controller (`emulator … -no-audio -grpc 18556`), `/voice` puts a voice that counts in the emulator's microphone (`injectAudio`), which otherwise sends silence. It waits for the app to have its microphone open, since the emulator ends otherwise (`emulator-microphone.ts`). A microphone is taken for closed only when no frame arrives at all (`frames`): an open one sends a hundred a second whatever is in them, and a phone's noise suppression can make it sound like silence. For a moderator's drive he gives the app's person the role in the middle of the live, as the owner of the trial's house (`/role?is=Moderator`), and says which nudges he was told of, and that the other listener was told of none (`/told`); that listener asks to join, speaks with a tone of his own, and says what he is sent of the live and of himself (`/hand`, `/speak`, `/sees`).
- **`listeners.ts`** is the other direction, for a drive in which the app recites: signed in as the owner of the trial's house (`-Palbayt.emulators=fatima`, and `listeners.ts fatima` in the place of `reciter.ts`), while three people on the Mac enter the live it begins, write in its chat, ask to join and ask about ayahs, each when it is asked for on the same port (`/in`, `/write`, `/many`, `/rate`, `/hand`, `/about`, `/state`), and nudge her, once `/role` has made them moderators before they enter (`/nudge`, `/unnudge`). It writes down, with the hour, each change of what one of them is told, and each second in which nothing of the app's sound came to them: so a reciter who loses his network or leaves his page is followed from outside. With `/voice?port=18556` a voice counts in the emulator's microphone, and what came is known by that voice; without it, by the packets that arrived, as `/sound` counts them. (Until 28 December 2026 it counted the frames the listening library hands out, which goes on handing out silence where nothing comes.) `/server` stops the voice server and starts it again, or has it say nothing for a while.
- **The wheel that follows** ([below](#the-wheel-that-follows-him)) is tried with the program that hears him beside the two. `WHEEL=yes` before `reciter.ts`: he recites الفاتحة, each ayah a tone of its own, which the trial's stand-in for the engine knows (`pitch-engine/`), and then also does `/tone?ayah=`, `/deaf` and `/hearing` (that program killed and started again). For `listeners.ts`, where the app recites: `ENGINE=<the engine's folder>`, `RECITES=<a recording>`, which `/voice` then puts into the emulator's microphone, and `RECORD=<a file>` for the record. What the first listener's wheel shows is written down with its moments. The recording and the engine stay outside the repository.
- **`VOICE_PORT`** gives the trial's voice server its own three ports, so that a server that runs already on the Mac is left alone. The emulator suite has one set of ports: two such drives cannot run at once.

## The areas

For each: what it promises a screen, then what a Firebase implementation must do behind it (ADR 0054). "Must" there is this page's reading of that ADR for the seam; the trial of accounts and its own ADR decide how.

### The session (`Session`)

Signed out, signing in, or signed in with an account.

- **Signed out says which ways in the build has** (`offered`: Google, Apple, both, or none). A screen draws a button for each and no other, and with none it draws no way in at all. It also says when those ways are on trial (`onTrial`): offered to this person because they asked for the app's early versions, which a screen that offers them says in one line.
- **Signing in** is one request by provider. It answers when everything is over: the provider's own sheet, its answer checked by the service, and the account made at a first sign-in. A sheet the person closed is its own answer (`Cancelled`), and nothing is said.
- **A first sign-in gives an account with no name yet,** and the first name the provider gave, if it gave one, for A4b's field to start with (the map's point 2: it may give none).
- **Signed in starts signed in.** An implementation that keeps a sign-in across starts begins in "signed in" with the account as the phone last had it, never in "signed out" first: a person who holds a role holds it from the app's first moment.
- **Signing out** forgets what came from the service. A live being heard goes on as a visitor's listening (the map's point 8, **proposed** there and taken).
- **Deleting the account** deletes it at once and signs the phone out. An owner's is refused (`AnOwnerStays`; the map's point 7, **proposed** there and taken).

Behind it, Firebase: Authentication with Google and Apple and nothing else; the provider's sheet is shown by the implementation, which is given what the platform needs for it (an activity on Android) where it is bound, never through this interface. `offered` is what that build was given the settings for. The account is the Firestore record keyed by the sign-in's id; the role is read from the sign-in's claims. Deleting is the function that deletes the record, what is kept under it, the device addresses and the sign-in itself. **As built on Android** ([below](#the-android-side-the-session-the-account-and-the-owners-page-on-firebase)): Google alone; the account and its role are what the function `account` answers from the record, with the claim kept in step.

### The account (`OwnAccount`)

The signed-in person's own: the name people see, the picture's number (one of 36, or none), the account number (eight digits, read and never changed), the role, the day it was made; and the list of people this account blocked.

- **The name and the picture are changed here.** What they may be is the rules' (`nameRefusal`, `pictureRefusal`): a name is kept without the spaces around it and is 2 to 30 characters.
- **A change of role by someone else arrives by itself,** in this state and in the session's.
- **Blocking is asked inside a live;** the list is kept with the account across lives, and a person is taken off it here.

Behind it, Firebase: writes to the person's own record that the rules of Firestore allow (the name, the picture) and refuse for everything else (the number, the role, the day); a listener on the record for changes made elsewhere. **As built on Android:** no phone writes or listens; a change is asked of the function `account`, and a change made elsewhere arrives when the service is asked again, at a start and at each return to the app.

### Roles and the owner's page (`House`)

- **What is open for this person** (`open`): the parts of the app open for them now; for someone signed out, those open for everyone (ADR 0040). The parts are data (`PartId`), so one joins without new code (the map's point 24, **proposed** there and taken).
- **What their role holds of the page** (`finds`, `browses`, the record of changes, the parts with their state): each is null or false for a person who may not have it. These say what to show; the service still decides each request.
- **The list of everyone** is the owners'. **Finding** is an owner's and a «مشرف أول»'s: by the name people see, the full name, the account number, or the whole email.
- **A person is shown as the asker's role may see them:** the full name only to an owner and a «مشرف أول», the email only to an owner. A null email before an owner's eyes is one its person hid.
- **Each person comes with the roles the asker may give them now** (`canBe`), by the rules, so a screen draws those choices and no others.
- **Giving and taking a role** is one request; taking is giving "member". It takes effect at once, also in the middle of a live, and its line is the first of the record. A line whose person deleted their account stays, without the name.
- **A line the service itself wrote** says so (`RecordLine.byService`): an owner is made by the service, from its own list, and nobody gave that role in the app. Such a line has nobody where the giver stands, and no account was deleted.
- **A part** is closed, open for the people named, or open for everyone (`setPart`), and one person's switch opens or closes it for them alone (`setPartFor`), whoever else is changing it at that moment. `chosen` gives the people named, as an owner sees a person. Each change is a line of the record (`opened`, beside the roles' `record`).
- **The question subjects** (`subjects`, `setSubjects`) are asked for whole, with the list the page was showing, so that nothing is written over another owner's change. A live has them as they are when it begins, whenever it was set, and keeps them by the names they had then (the rules' `offering`).
- **The announcement line** (`setAnnouncement`): how it is kept (`announcement`) is the owners' to read, and what is shown (`line`) is everyone's while it is on.
- **Not known yet is not "none".** For a person who may read them, an empty `parts` or `subjects` and a null `announcement` say that the service has not answered this phone yet, since it always has a part and two subjects at least.
- **Asking again** (`refresh`): what this person's role holds of the house, before the answer is given. A side whose state follows the service by itself has nothing to ask.

Behind it, Firebase: every request here is a function, which checks who asks with the same rules (`changeRole`, `houseRefusal`), writes the claim and the record's line, and tells the person's phones. The list of owners is a record only the administrator's tools write. The email is read from Authentication by the function, for an owner only. Offline, the app keeps the last answer it had for `open` (ADR 0040): the implementation keeps it, as it keeps the record. **As built on Android** ([below](#the-owners-page)): each request is asked of the function `house`; nothing is listened to, so what another phone changed arrives at this phone's next asking; and a phone nobody is signed in on asks nothing, so it is told of nothing that is open.

### The schedule (`Schedule`)

The lives on air and the ones to come, as cards: enough to draw ذِكر's card and the main page's line, with the count of listeners, without entering a live (the map's point 28).

- **Its state is one of four:** not here (this build has no service: nothing of a live is drawn), loading, known, or unknown with its cause and what was last known. "Unknown" is E3 with no connection and «الخدمة لا تستجيب الآن» for a service that does not answer (the map's point 31); the two are told apart by the cause, never guessed.
- **«ذكّرني» is a person's,** kept with their account for each live (ADR 0054, amended 26 December 2026; it was the phone's own until then). So is "tell me of every live", off until asked. A reminder is sent to each of the person's phones that is told of their account ([`Notices`](#what-this-phone-is-told-notices)): a little before the live's hour, and again when it really begins.
- **A visitor is refused a reminder** (`NeedsAccount`): a reminder is sent to a phone, and a phone's address is kept only with an account. No second way to keep an address is built.
- **A reminder for a live that has begun is refused,** and one for a live that is over or was never there. Who may be reminded is the rules' own (`reminderRefusal`), and the seam's `ScheduleRefusal` is their `ReminderRefusal`.
- **A live is set** here, for a moment or to begin now, by a «قارئ» or by an owner, who is then its reciter and an owner still (the owner, 26 December 2026; the rules' `openLive`). Nobody else may, and an hour that has passed is refused.
- **A live that has not begun is changed, and taken off the schedule,** by whoever set it or by an owner (`change`, `cancel`; the rules' `replan`, **proposed** in [live-rules.md](live-rules.md)). Cancelled, nothing of it is kept, the reminders neither.
- **The hour is the reciter's own.** A plan holds his day and the minute of it; the moment it is comes beside the plan, worked out where his time zone is known.

**Its screens** are ذِكر's live part, «مواعيد البث», the main page's row on air, the line of whoever may set a live (S0) and the page that sets one (S1) (since 26 December 2026; [screens/dhikr.md](screens/dhikr.md), [screens/main-page.md](screens/main-page.md)). They draw "not here" as nothing at all, and never show what was last known in place of a schedule that cannot be known. "Tell me of every live" has no screen yet: it joins with «ابدأ», since no live can be begun from the app until its sound is built.

**Real on Android** since 26 December 2026: [The schedule, on Firebase](#the-schedule-on-firebase).

Behind it, Firebase: every request is a function, the reading too; the schedule is kept in Firestore where no phone reads it; a reminder is a word to each of the person's phones (Cloud Messaging), which "names the reciter and what was announced" in the phone's own notification and "never names a verse being recited".

### The request to become a reciter (`RecitingRequests`)

ADR 0054. One request at a time for a person, so a request is named by whose it is.

- **Its state:** the person's own request with everything of it (what was written, its conversation, a decline's sentence), and, for those who may answer (an owner, a «مشرف أول»), the requests to answer, newest first. Null for anyone who answers none.
- **Whether it is served** (`served`): somebody is signed in, to a service that keeps requests. False for a visitor and in a build with no service, so that no screen offers a request there ("the app says only what is true of its build").
- **Asking again** (`refresh`): what is so now. A service that sends its state by itself answers at once; one that is asked, as the Android side is, asks now. A page asks it as it opens, whether or not its phone is told of an answer, a message or a new request ([`Notices`](#what-this-phone-is-told-notices)): what a page shows has then been seen by its person, and the phone's notice of it goes.
- **Written, sent, taken back.** What is written is kept while it is being written; what was sent is not rewritten (**proposed**). Taking it back deletes it and its conversation at once. Where what is being written is kept is the implementation's: the stand-in keeps it with the request, the Android side on the phone.
- **The conversation** is text, either side, while the request is open. A line says which side wrote it (`byThePerson`) and never who: nothing in a conversation names a person, so a deleted account leaves nothing of itself in another person's request.
- **Its answer:** accepting gives the reciter's role through the rule that gives any role, so it is in the record of changes; declining may carry a sentence, and asking again waits a week.
- **Its room** is opened and closed by those who answer. Entering is asked here; the sound is asked of the voice's door.
- **Kept for thirty days after its answer,** then nothing of it is.

Every step is the rules' `decideRequest`. Behind it, Firebase: the request and its conversation are documents that only its person and those who answer can read (the rules of Firestore, tested from outside); each step is a function; a new message is told by a push "that says only that there is one"; a scheduled function deletes what is thirty days past its answer. **As built on Android** ([below](#the-requests-to-recite-on-firebase)): every step and the reading itself are asks of the function `house`; no phone reads the database; an answer, a message and a new request are pushed to the phones of whoever they are for ([A phone is told](#a-phone-is-told)).

### What this phone is told (`Notices`)

Whether this phone is told, by a notification, of what happens to its person's account while the app is closed (ADR 0054): their request to recite was answered, there is a new message in its conversation, a request arrived for them to answer, or they were given a role.

- **Its state is one of two.** Not here: a build with no service, a service that tells no phone, or nobody signed in; a screen then offers nothing of it and promises no notice. Or here, with three facts: whether the person **wants** it on this phone (their own choice, on until they turn it off), whether the phone **allows** the app to notify (the phone's to say, and Android's to ask), and, when both are so, why the service could **not be given** this phone when it was last tried, or nothing.
- **A phone is told only while all three say so** (`arrive`). While one does not, the service keeps nothing of this phone and sends it nothing. A page says a notice comes only then.
- **The choice is asked like every request** (`want`): off is off once the service has taken this phone off its list, on once it has it. A service that could not be asked leaves the choice as it was and says why.
- **The phone's leave is told to the seam** (`leaveAnswered`) when the person answered the phone's own question or came back from its settings: nothing else tells it in the middle of a page. It is also read at each return to the app.
- **They are this phone's:** a person with two phones chooses on each.

Behind it, Firebase: the phone's address at Cloud Messaging is kept with the account, by a function, only while the person wants it and the phone allows it; the functions send the kind of what happened to that person's phones and to no other. **As built on Android:** [A phone is told](#a-phone-is-told).

### A live (`Lives`)

- **How this phone is in a live:** out, joining, in (with the live as this person is sent it), returning (the connection dropped and the phone tries; the live as last seen), or lost (it stopped trying; entering again is the way back).
- **What a phone is sent is the rules' own cut** for that person (`LiveState.seenBy`, live-rules.md): no type of it has a field for who asked a question, who reported or who set a place. With it come the faces of the people it names, the names of the question's subjects, and what each person on the stage is called in the live's voice room (`voices`), so that a page can show whose voice it hears. The cut itself says which of those people run the live (`moderators`), and nothing more of a role; a service deployed before 27 December 2026 does not say it, and nobody is then named.
- **Every request of the rules goes one way,** `ask(live, ask)`, entering and leaving too, as the person signed in on the phone or as a visitor. The rules' refusal comes back as it is.
- **One live at a time.** Entering another, or beginning one, leaves the first. Listening from the card and being inside are one connection with two ways, so going from one to the other is a request like any other and the sound has no gap (the map's point 33).
- **A phone goes on following a live that ended, or that it was removed from,** so a screen can say so. Leaving ends the following, whatever the rules answer.
- **What this person is told** (`told`) is the moments: a hand accepted, a message hidden, the reciter away. The state is what they add up to. A notice missed while the phone was away is not sent again; the state is always whole.
- **Whoever a notice names keeps their face for as long as the phone is in the live** (28 December 2026). A nudge names its moderator to the reciter, and one who only listens is in no other part of what he is sent: the one answer that brings the nudge brings the face. That answer may arrive after a newer one, and the page may read the notice after the next: the name was gone by then.

Behind it: the service holds the live and sends each phone its cut over the service's own connection; the voice server carries sound alone (the map's point 28, **proposed** there and taken for the seam's shape; the second trial measures it). Every request is judged by the same `decide` where it is believed. **As built on Android** ([A live, on Firebase](#a-live-on-firebase)): one ask for every request, and one reading; there is no listener, and the voice room's word says when to read. Whether that meets the bar "9 in 10 listeners within one second" is the real project's to show; if it does not, what carries the state changes behind this interface and no screen does.

### The pass into the voice (`VoiceDoor`)

Only its shape: a pass is asked for a room (a live, or the room of a request to recite), and is given, refused with the rules' reason, or failed with a cause. A pass is for one room, one person and a short time, and its word is never printed.

- **For a live:** to a phone the live holds, while it runs. Not before it begins, not to a removed person, not for the chat kept after it (`LiveState.voiceRefusal`).
- **For a request's room:** to its person and those who answer, while the room is open.
- **Who may speak by it:** a live's own reciter alone, while he holds a role that may recite: by his account as it is at that moment, and by the live. Everybody else's pass says outright that they may not, and a person of the stage is given leave by an order. One whose role was taken while he recited is given a listener's pass from then on, also when the role comes back (since 28 December 2026; [what a changed app could do](#what-a-changed-app-could-do)).
- **From when it is good:** a pass that can do nothing but listen is dated three seconds past the moment it was made (since 28 December 2026), so that whoever was let down from speaking is [back at once](#a-person-the-service-removed). The voice server takes that, since it allows a clock a minute's difference. A pass that may speak keeps its own moment: the taking of a leave refuses by it. And none ends later for this; each is good until ten minutes after it was made.
- **What the room is told of its person by it:** a name made for that room, which is not the account's id. Of a live's own reciter it is told one word more, that he is the reciter (since 28 December 2026), and the voice server hands that to everyone in the room, who know it already. Only his pass says it, and nobody can say it of themselves: no pass lets a phone change what is said of its person. The program that [hears the reciter](#the-program-that-hears-the-reciter) knows him by it. Beside that word he carries [where the live's place stands](#where-the-ayah-travels-on-the-reciter-beside-the-rooms-word), which everybody in the live is shown anyway. The voice never depends on that: if it cannot be said, he is given his pass without it, and the wheel is by hand.
- **A pass is taken back** when the rules would no longer give it: its phone left, the room closed, its time passed.

Behind it, Firebase: "a pass that a function makes after checking the person's role", with the voice server's key in the secret store. Whoever plays the sound hands the pass to the voice (`Voice.join`): [The voice](#the-voice).

**As built on Android** (`VoiceDoorOnFirebase`, `:core:accounts`, 27 December 2026): asked of the function `voicePass` as the account is of `account`. A refusal is the rules' own word; a live the service does not have is one that is over. The pass is kept in memory alone, and goes when it is handed back, when who is signed in changes, and, for a request's room, when the request as the service last gave it has the room closed. An answer that arrives after the room was left, or after another room was asked for, shows nothing. A phone nobody is signed in on asks nobody. The phone names itself to a live by a word drawn at each start of the app and kept nowhere: a live is entered with the same one. A live's pass goes when the live, as it was last sent, would no longer give it: the phone left it or was put out, or it is over. For a live that is set and not begun the function answers "not begun".

## The service's orders to the voice server

Built 27 December 2026 ([ADR 0059](../adr/0059-on-the-houses-wifi-first-and-the-services-orders-fetched-by-the-mac.md)). The voice server is on a Mac at home and the service cannot reach it. So where the service must act on it, it **writes an order down, and a program beside the voice server carries it out** and writes back what that server answered.

**An order** is one document, `voiceOrders/{its number}`: its kind, the room and the person by the names the pass uses, the number of the live's state where it has one, the moment it was written, and its answer, empty until there is one. Never an account, a name, or anything said in a live.

| Kind | What the program asks of the voice server |
|---|---|
| `MakeRoom`, with the state's number | The room, with that number as its word from the first moment |
| `CloseRoom` | The room goes and everyone in it is out. One that is not there is closed already |
| `GiveLeave`, a person | They may publish a microphone and nothing else. A person who is not in the room cannot be given it, so the order is not done |
| `TakeLeave`, a person | The removal with revocation of ADR 0058: put out, and every token of theirs until now refused. They come back with a fresh listener's pass |
| `Mute`, a person | Every open microphone of theirs is closed. They may open it again |
| `Remove`, a person | Put out, and what is made for them in the next fifty seconds is refused too, so that a pass asked for between the removal and the moment the service has kept it opens nothing. (The server takes no moment more than a minute ahead) |
| `SetWord`, with the state's number | The room's word ([the state's number](#the-states-number)) |

**To have one carried out,** a function calls `mustCarryOut` (`firebase/functions/src/accounts/orders.ts`): it returns only when the voice server did it, and otherwise throws the ordinary failure of a service that could not be asked, so that nothing after it is kept or told. The state's number is set after the state is kept, by `say`, which waits for nobody: it is itself the telling.

- **Answered within a stated time or failed.** What was asked then changes nothing. An order that opens something is also undone: a leave that nobody confirmed is taken back, a room that nobody confirmed is closed.
- **Carried out once.** By its number: the program writes on the Mac each number before it carries the order out, and the answer after. One fetched again, or after a restart, is answered from that; one it was stopped in the middle of is answered as not done.
- **Never late.** One older than its stated age is refused. Its age is told by the service's clock, whatever the Mac's says.
- **In order.** Those of one room are carried out one after another.
- **Nothing is kept.** An order is deleted as soon as its answer was read or given up; one left behind goes with a minute's `tick`. An order that could not be deleted fails nothing (27 December 2026): the voice server has done it, and until then such a failure was the reciter's whole press.
- **An "unknown" from the database is tried once more** (`once-more.ts`; 27 December 2026), since its library tries none again outside a transaction: the writing of the orders and their deletion; whether the program is there; and in a live's asks the asker's account, the live itself, the phones that fell silent, who asked to be told of it, and at its end the deletion of its phones and of its reminders. An order keeps the number it was given and is only ever made, so tried twice it is one order; the rest are readings, and deletions. `test/once-more.test.ts` makes each of them fail once. The setting of a repeat's next time is tried so too, and neither it nor the words to those who asked is lost when the other fails.

**Every number is a field of the rules** (`VoiceNumbers`, `:core:live`; all **proposed**):

| Number | Start |
|---|---|
| The service waits for an answer | 5 seconds |
| An order older than this is refused | 4 seconds |
| The program says that it is there | every 30 seconds |
| Not heard from for this long, it is not there | 75 seconds |
| The program's sign-in is good for | 30 minutes, renewed at half |
| An order nobody reads is deleted after | 1 minute |

**No live begins while the program is not there** (`voiceIsThere`): it is refused with a reason of its own, `VoiceNotThere`, which the reciter can be told.

### The program on the Mac

`server/`, in Node. One command starts it with the voice server and stops both together: `server/start.sh` ([how](../research/voice-server.md#what-is-on-the-mac-now)). It holds the Mac awake while it runs.

- **It only reaches out.** One connection to the database, over which it is told of each order as it is written, and the function `voiceProgram`. Nothing on the Mac listens for it.
- **What it holds:** the voice server's key, and one word of its own, both in a folder outside the repository. No key of Google's.
- **It keeps whom the voice server refuses** (since 28 December 2026), since the voice server has that in its memory alone and has forgotten it once it was stopped. Before a leave is taken or a person removed, the program writes three things in the same folder: the second up to which whatever they were given is refused, the room, and the person by the name the pass gives them there. No account and no name, and nothing of it is printed. The file is its user's alone to read, and a line is taken out as it runs out, some eleven minutes later, also at a start.
- **When it begins it tells the voice server all of them again, and takes no order until every one was taken.** Only an order makes a room, so there is no moment in which one is open to whom it should not be. A pass that a person was honestly given since then is as good as it was: they are told to the same second as the first time.
- **Its sign-in.** For its word, `voiceProgram` hands it a custom sign-in under one fixed name with two claims. The database's rules let that sign-in read the orders and write an order's answer, once, and nothing else; and they hold it to its own end, whatever Firebase's library would renew. **It is no person's:** `account`, `house` and `voicePass` refuse it, so it can make no account and be given no pass.
- **That it is there** is said to `voiceProgram`, with the word, and not written to the database, so that the sign-in's two things stay two. It is said only when the orders are heard and the voice server answers.
- **To shut a lost Mac out:** change the two secrets. The word is checked at every asking, so no new sign-in is given and it is no longer there; the sign-in it holds ends within the half hour.
- **It prints** the kind of each order, its answer and how long it took. Never a room, a person, a key or its word.

### The program that hears the reciter

*For a trial in the owner's house* (28 December 2026; [the plan](../research/verse-tracking.md#7-from-the-trial-to-a-live), request 1; [ADR 0060](../adr/0060-the-recitation-followed-by-tilawa-on-the-mac.md) is proposed for everyone). It says which ayah the reciter is at **in its own window and nowhere else.** The service, the phones and everybody in the live learn nothing of it. `server/start.sh` does not start it, and no live waits for it.

```bash
server/follow.sh --setup          # once: fetches the engine and the voice client by number and SHA-256 (about 160 MB)
server/follow.sh                  # beside server/start.sh, in a second window; then begin a live as always. Ctrl-C ends it
server/follow.sh --times <file>   # the same, and writes down the places it heard and their times, and nothing else
server/follow.sh --wheel          # the same, and the phones follow it too ("The wheel that follows him", below)
```

**To try it.** Setting it up fetches about 160 MB and builds two things; it took 77 seconds here. Then:

1. **Start** `server/start.sh` as always, and `server/follow.sh` in a second window of the Mac.
2. **Type the portion you will recite** in that second window and press Enter: `67` for the whole of الملك, or `67:1-15`.
3. **Begin a live as always and recite.** After a few words the window says «يتبع القارئ», the ayah, and how sure it is. A new ayah comes a second or two after you begin it, sometimes three. The phones follow it only with `--wheel`.
4. **Stop and talk for a minute,** quoting two or three words if you like. The ayah you stopped at must stay. (More than four words of your own portion, recited well, still move it.) The window may say «نتأكد من الموضع» or «التتبّع متوقف».
5. **Go back three ayahs:** it goes there after four words or a few more. **Then recite an ayah of another surah:** it says «سمعنا من خارج النطاق» with that ayah's name, and the place stays.
6. **To end it,** press Ctrl-C in the second window. The live goes on without it.

**What the window says,** in the wheel's own words: «يتبع القارئ ، البقرة ١٤٣ ، ثقة ٩٣٪»; when it is not sure, «نتأكد من الموضع ، نبقى على البقرة ١٤٣», with the places it cannot tell apart; «يستمع ليجد الموضع»; «التتبّع متوقف ، آخر آية». It names an ayah and never writes one: a window of the Mac has no printed page. What it says of itself is in English, as the program above.

**What is typed into it.** The portion he recites, and Enter: `67`, `الملك`, `67:1-15`, `juz 29`, `حزب ٥٧`; `all` for the whole Quran. It applies at once and stays for the next live. An ayah he quotes from outside it is then named in the window («سمعنا من خارج النطاق البقرة ٣٠») and moves nothing. The room does not say which portion he announced, so without this line whatever he quotes is followed.

**It is two processes.**

- **`follow.ts` has the voice server's key and hears nothing.** Once a second it looks at the rooms and at who holds the leave to speak, says whom the ear may take, and hands the ear's reports to `:core:tracking` (`:server:rules`).
- **The ear (`server/src/ear/ear.ts`) hears him and has nothing,** not even the key. It is given a pass for one room: hidden, for listening, and able to send neither sound nor data. What it may say back is a handful of words and numbers (`report.ts`); any other line is dropped.

**Whose voice.** The voice server's room tells it:

- **The reciter is known by his pass and by nothing else:** `voicePass` gives it to the live's own reciter alone, and it says that he is the one ([the pass](#the-pass-into-the-voice-voicedoor)). So he is known whenever the program was started, and after his phone was lost. Nobody is taken for him because they were first: in a room [made again](#the-room-made-again) in the middle of a break, a person of the stage can be back before him and hold the leave to speak alone. Nor is anybody heard in the room of a request to recite, where no pass says it.
- **While he recites he is the only one who holds that leave,** since his play takes it from everybody else. As soon as another holds it, it is a break, and nobody is heard, also not he.
- **A service that does not say it yet** leaves him unknown: nobody is heard, and the window says «استراحة ، لا نسمع أحدًا» for the whole live.
- **A break in which he gave nobody the microphone** is one by the word `set`, which the service writes on him ([below](#where-the-ayah-travels-on-the-reciter-beside-the-rooms-word)). A service older than that word does not say it: what he says then is heard, held to be talk and not kept, as when he stops to explain.
- **Of two lives at once it hears one:** the newer of those open when it looks, and it stays with that one until it ends or its reciter is gone. The other goes on by hand. To hear both comes before it is switched on ([the plan](../research/verse-tracking.md#in-five-requests), step 5).

**Nothing of a voice is written, and the system holds it to that.** Both processes run under a lock of macOS's own (`server/ear/lock.sb`), which refuses everything but what it names. **It has no line for writing a file.** It names two connections, both to the voice server on this Mac. The home folder and the voice server's key cannot be read through it, but for the program's own code. The ear tries the lock before it loads anything, and ends if a single write or connection is let through. The file of `--times` is opened by the script, before the lock, and handed to `follow.ts` alone.

- *What the lock does not cover:* the Mac's memory. macOS may move any program's memory to its swap file, which it encrypts.

**The voice comes first.** The program runs at a lower rank than the voice server. More than three seconds behind, it lets go of what waits and hears from now. When the ear dies, another is started, at once and then ever more seldom, up to every thirty seconds.

**It leaves the room as it found it.** To the voice server the ear is one more person, who would keep an abandoned room open or, gone again before the reciter came, have it closed on him. So it goes in only when he is there, and out when the last person is.

### The wheel that follows him

*Built 28 December 2026, engineering's, behind a switch, and out since that day for the owner's own lives, in early versions.* It is request 2 of [the plan](../research/verse-tracking.md#in-five-requests). [ADR 0060](../adr/0060-the-recitation-followed-by-tilawa-on-the-mac.md) is accepted for those lives alone, so it stays behind a switch on the Mac.

```bash
server/follow.sh           # as above: says the ayah in its own window, and nowhere else
server/follow.sh --wheel   # the same, and the wheel of every phone in the live follows it. Ctrl-C ends both
server/follow.sh --wheel --times <file>   # and the record of it, which server/record.sh <file> reads (below)
server/follow.sh --wheel --run   # with the rule of a run of words, which did not pass its trial. Off unless given
```

What it is started with is in the program's first line, and in the head of the record.

**What a person gets.** The wheel moves by itself from ayah to ayah, held to the portion he announced, and its head says how sure that is. When the reciter or a moderator puts the place somewhere, it is there, and the Mac goes on from there. With the switch off, with the program not there, or with an app older than this, the live is as it is today.

#### Where the ayah travels: on the reciter, beside the room's word

The voice server holds a few words of each person in a room (LiveKit's *participant attributes*) and tells everybody in it when one changes. The place is three such words on **the reciter**. **The room's word stays what it is,** one number that only rises.

| Word | Who writes it | What it holds | For example |
|---|---|---|---|
| `portion` | The service, in his pass | The portion he announced, as he announced it: a surah, a juz, a hizb, or from ayah to ayah | `Surah 67`, `Range 67:1 67:15` |
| `set` | The service: in his pass, and by an order whenever it changes | **The count** of times a person put the place; the ayah they put it on, or none; whether he recites or it is a break; and the live's own number, by which the later of two is told | `8 67:5 reciting 214` |
| `heard` | The program on the Mac | The count it stands on; the ayah, or none; what the wheel's head says; and a number that rises each time it is said | `8 67:6 Following 41` |

*Tried on the voice server of the trial, 28 December 2026, two phones on one Mac:* a word set was on both phones 1 to 3 ms later, of ten in a row all ten arrived and the last one last, one who joined later was handed the present ones, the room's word and his leave to speak were untouched, and what a phone tried to write on itself did not take. *Not tried yet:* fifty phones. With the Android library in a real room: [below](#what-was-seen). The app reads the words by their value there and not by the library's event, which it drops until it is connected ([the leave to speak](#the-android-side-corevoice) taught that).

**Why not in the room's word,** as the plan had it. Two programs would write one word, and each would have to know what the other wrote last. And an app of today drops a word that is not a number, so it would learn of nothing for up to thirty seconds until every phone was updated. This way an old app sees nothing new and misses nothing.

- **A phone cannot write any of the three.** Only the voice server's key can, which the service and the Mac hold.
- **They name nobody.** Not who put the place, as in the live's rules, and not the ayah he chose for the next break, which is his alone until then.
- **`:core:live` writes and reads them,** one piece of code for the functions, the Mac and the app. A word it cannot read is none.

#### The count: a person's word is never undone by an older ayah

The live's state gains one number, which rises by one with every place a person puts. An ayah the Mac heard says which count it stands on.

| A phone, while he recites | Shows |
|---|---|
| Was never told a `heard` in this live | The service's place, by hand, as today |
| Has a `heard` with the service's count, or a higher one | Its ayah, and its head |
| Has a `heard` with a lower count | The service's place. A person moved it, and the Mac has not said so yet |
| Has a `heard`, and was told none for 25 seconds of the recitation | Its last ayah, «التتبّع متوقف ، آخر آية» |
| Was told that the program was ended by its own hand | The last ayah, by hand |

- **In a break** `heard` is not read: the fixed ayah is the service's, as today.
- **The 25 seconds are counted only while he recites,** from the last `heard` or from his play, whichever is later. So after a break of ten minutes the wheel does not say at its first second that the tracking stopped.
- **When the reciter's phone comes back** it joins the room anew: everybody sees him go and come, with the words of his new pass and no `heard`. A phone that had one goes on showing it, by the same table, until it is told another; the Mac says one as soon as it sees him. A phone that never had one shows the service's place. `heard` is forgotten when this phone leaves the live, and not when he does. Held by `LivesOnFirebaseTest`, `RoomVoiceTest` and the trial.
- **An old `heard` can come back with him.** After each change of what he carries the voice server hands his phone a new pass with all of it, `heard` too, and he comes back with that one. So a word whose rising number is not higher than the last this phone was told is nothing.
- **A higher count than the service's** is a phone that was told by the room before its own asking was answered: a moderator's press is on the wheels before the service's cut is.
- **The seam does it** (`Lives`), by one rule of `:core:live`. The pages are given a place and a head and do not know where either came from. So the listener's wheel, the reciter's page, the card on ذِكر and the dock ([live-heard-beside.md](live-heard-beside.md)) say the same ayah.
- **Pressing the ayah that is set sets it again.** Today it is refused as already so. The Mac may have moved on in that second, and the service cannot know it; a reciter who says «أنا هنا» would not be heard.

How long a person's word holds against the engine is the tracking's rule: [tracking-rules.md](tracking-rules.md#a-persons-word-holds-until-the-engine-has-agreed-once).

#### The Mac tells the service, and no phone moves for it

The service must know the ayah for three things: the fixed ayah of a break, a phone that is in no room, and the place a live that is entered again goes on from.

- **The program of the orders tells it,** not the one that follows. That one is locked in and reaches nothing but the voice server, and it stays so. The program of the orders looks at the reciter's `heard` in the room once a second and hands a new ayah to `voiceProgram`, with its count. What leaves the Mac is what everybody in the room was told already.
- **The live's number does not rise for it,** so nobody asks. A phone in no room, which asks every ten seconds, is given the ayah with the answer that nothing is newer.
- **The service takes it when** he recites and its count is the live's. It is then the live's place, set by nobody.
- **One that arrives just after his break began is still taken,** if the break rests on the last place and not on an ayah he chose: the fixed ayah is the one he ended with. This one raises the number, since phones show it. The program sends none that is older than five seconds in a break, so the ayah on the phones does not change in the middle of one.
- **It is answered with the live's `set`.** Where the room has an older one (a pass made in the second before a press, an order that came too late) the program puts it right. So a lost order costs at most an ayah.

**What it costs,** *on paper:* at an ayah every eight seconds, 450 calls, 450 readings and 450 writings an hour, whoever listens. The same ayahs set by hand are 22,500 calls with fifty listeners ([above](#a-live-on-firebase)).

#### One order more

`SetPlace`, the reciter's name in the room, and his `set`. It is written with each place a person puts, and when the break begins and ends. Nobody waits for its answer, as for `SetWord`, and nothing undoes it: he is in the room or his next pass brings it.

**An order holds an ayah then,** which it did not before; still no account, no name and nothing said in a live. Only the program's sign-in can read it, and no phone. It is refused when it is older than 4 seconds. Since nobody waits for its answer, it is deleted by the clock, as a `SetWord` is: at the first minute's `tick` after it is a minute old, so within about two minutes.

#### What the program does with the switch on

- **It knows him by his pass,** as above, and reads `set` on him alone: whether he recites, and where a person put the place.
- **The range is his `portion`.** The Mac works out its ayahs from the verse data, which the service does not hold. What is typed in the window still wins, for that live.
- **At a new count** the ear begins a new session and the rules are told the ayah. The Mac then says `heard` with that count at once.
- **It says `heard`** when the ayah or the head changes, and every ten seconds though nothing did, so that a phone can tell a long ayah from a program that died. After the ear died, it says that the tracking stopped while it starts another.
- **It never says more than the listeners may know:** the ayah that `ListenerSees` gives, never a candidate and never what was heard outside the range. Those stay in the window until request 3 brings M3b.

#### The numbers

All **proposed**, each a field of the rules:

| Number | Start |
|---|---|
| `heard` is said again though nothing changed | every 10 seconds |
| With none for this long while he recites, a phone says that the tracking stopped | 25 seconds |
| The program of the orders looks at the room for a new ayah | every second |

#### How it is proven before he tries it

1. **The words and the count** by the rules' tests: every order of arrival of a press, its order, an ayah of the count before and one of the count after gives the same wheel.
2. **Through the real functions:** the emulator suite, the voice server, the two programs and simulated phones. A trial's recording is played as the reciter; each phone writes down what it is shown and when, and `tooling/tracking-check` scores it against the same sound given to the engine.
3. **A person's word in the middle of it:** the place put right and put wrong, at drawn moments; the press and the service's answer lost, late and twice; a break with the last ayah still on its way.
4. **The program killed, frozen and starved** in the middle of an ayah: the voice goes on, no phone shows another ayah, and the head says so within 25 seconds.
5. **An app of today beside a new one** in the same live: it learns of every change as fast as before.
6. **Fifty phones,** and what it costs the Mac and the voice.

#### What was seen

*28 December 2026, on the owner's Mac, with recordings from mp3quran.net and made tones. No voice of the house's, no real phone and no real project was in it.*

| Of the list above | What came of it |
|---|---|
| 1 | `HeardPlaceTest`: the service's word of a press, an ayah of before it, the press as the Mac heard of it and the next ayah, in all their orders and with any of them twice, end in the same wheel, and no phone that knows of the press shows an ayah from before it. The service's side of it: `LiveRulesTest` |
| 2 | `tooling/voice-trial/recited.ts`, with the real engine and three phones. **Thirty ayahs of a slow recitation** (سورة الملك, 6 minutes): all three showed all thirty, none wrong; half within 1.5 seconds of the ayah's first sound and nine in ten within 3.3. Each phone asked the service for the place twice in it |
| 3 | The same with **83 ayahs and twelve presses** (12 minutes), eight of them put one or two ayahs wrong on purpose. Every press stood on all three phones, and after each the wheel came back to him: at once where the press was right, after 4 to 24 seconds where it was not ([the known number](../testing/verse-tracking.md#4-where-it-runs)). With no hand on it the engine alone shows 80 of these 83, none wrong. The order that is late or lost, and the break with an ayah on its way: `wheel.test.ts` |
| 4 | `wheel.test.ts`: the voice goes on, no phone shows another ayah, and the head says so 25 seconds after the last word |
| 5 | `wheel.test.ts` |
| 6 | Not measured |
| **The app itself** | Both drives of [testing/live.md](../testing/live.md), layer 5, on an emulator. **He recites from the app:** his own page went with him from ayah to ayah and over to the next page with nobody pressing; an ayah he pressed stood at once, on his page and at a listener, and he was followed on from it. **The app listens:** it follows, keeps his word and the last ayah of a break, says that the tracking stopped, goes on, and says the same ayah on ذِكر's card |

**What is owed.** His own voice in his own room, on his own phone: the record below is for that. Fifty phones. Ninety minutes. Two lives at once, of which the Mac hears one. And the reciter's page draws no head: he sees the lit ayah move, and is not told when he is no longer followed.

#### What is deployed, and in which order

`account`, `house`, `tick`, `voicePass` and `voiceProgram`; then the two programs on the Mac, together; then the app. Each works with the older ones beside it. Nothing of this is deployed with its request. The functions go together, by name, with no live running and the owner told.

**What the code says of itself changed with the code:** the words of `LiveView.place` said that a person set it. The promise stays as it is, that listeners never see a guessed verse: a place is one that a person set, or one that the rules took.

#### The record of a live

`--times <file>` writes it down while the live runs, for whoever tries it to read afterwards. **Places and times, and never a sound, a room or a person.** It is a file of the Mac's, and nothing sends it anywhere.

| Row, after its moment | What it holds |
|---|---|
| `heard` | What the ear reported: how much of the sound it had, how far behind it was, the engine's state, and each place it named with how sure it was |
| `said` | What the wheels were told, once the voice server had it: the count, the ayah, the head |
| `set` | What the service said: the count, the ayah, reciting or a break. **A higher count is a person's hand on the wheel** |
| `held`, `recites`, `began`, `put` | The portion it is held to, his play and his breaks, the ear's beginnings, and the ayah the rules were told |

```bash
server/record.sh <file>   # reads it, and writes nothing
```

It says of every time a person put the wheel what it had shown and for how long, and which it was: **there already; behind** by so many ayahs; **wrong,** an ayah he cannot have been at; **ahead,** which is wrong too unless he went back himself, and the record cannot tell; or **his own jump,** to where nobody reads on to. It says how many ayahs were shown, and how late, where somebody pressed as each began.

- **By both rules, whichever was on.** The record holds all that the rules were told, so the script follows the same live again with the other one.
- **A hand is the only truth in it.** Where nobody moved the wheel nothing is known, and that is counted as not known and never as right.
- **Presses within the same second may be one,** the last: the program of the orders sends the newest.

#### Not in it

M1's chip, M3 with its three modes, M3b's cards and M4's range (request 3); the word lit in the ayah and «جرّب: اقرأ أي آية» (request 4); an iPhone.

### What a changed app could do

The service never believes an app: who hears and who is heard is held by the pass and the voice server. Two ways past that were found on 28 December 2026, while the room made again was built. Each was tried, with the real functions in the emulator and, for the first, a real voice server. Both are closed by the change that brought this section: on the real project, from the moment the program on the Mac was started again with it and `voicePass` deployed.

**Who could have used them:** somebody signed in, on the Wi-Fi of the house the voice server is in, since it is reached from nowhere else, with an app changed for it; ours does neither of the two. Only builds made for that house carried the voice until 28 December 2026. Since that day the early versions do, from 0.21.2 on, and no version for everyone (ADR 0059, amended).

| What was so, since a live first had its sound (27 December 2026) | What a changed app could do | What holds now |
|---|---|---|
| **A voice server that was stopped and started had forgotten whom it refuses,** and nobody told it again. The live's room was made again when its reciter, who had been away, entered | It had to have saved what it was given, and to use it within the eleven minutes that is good. A person who had been removed was in and heard the live. One whose leave to speak had been taken was in and could speak, also while the reciter recited. Whoever is in stays in after the pass has run out, so until the live ended | The program tells the voice server again before any room is made (above). `again.test.ts` ends and starts a real one in the middle of a live, for both ways in which its room is made again |
| **A reciter whose role was taken in the middle of his live was given his next pass as its reciter.** The live said rightly that he was away, and his leave was taken; but the pass was judged on a reading of the live that left out whether he still held the role | He could speak on in that live, until it ended or he was removed from it | The pass asks his account and the live, both. `onair.test.ts` takes a role in the middle of a live and asks for the pass; and in every state of a live, what the pass reads of it is compared with the live read whole (`OnAirEdgeTest`) |

### Proven, and what is not

`server/try.sh` runs `tooling/voice-trial/orders.test.ts` (10 tests): the Firebase emulator suite, the voice server on this Mac, and the program between them as a process of its own; and `again.test.ts` (5), in which a voice server and the program are ended without a word and started again in the middle of a live. The program's own tests are `server/test`, with neither: twelve of the orders and of whom it refuses, and twenty-eight of the part that hears the reciter, the wheels it tells and the record it leaves ([how a recitation is followed](../testing/verse-tracking.md)). `firebase/functions/emulator/voice-orders.test.ts` (6) holds the program's sign-in from outside. [ADR 0059's Confirmation](../adr/0059-on-the-houses-wifi-first-and-the-services-orders-fetched-by-the-mac.md#confirmation) names the test of each line, and [the times](../research/voice-server.md#the-services-orders-27-december-2026).

*Not measured:* any time on the real project. Which change of a live needs which order is said in [A live, on Firebase](#a-live-on-firebase). *Not wired here:* **the room of a request to recite** is made by no order yet, so its pass opens nothing, and its name holds the account's id, which no order may: both come with that room's screen.

## The Android side: the session, the account and the owner's page on Firebase

Built 26 December 2026: the first real thing behind the seam, in `:core:accounts` ([ADR 0054](../adr/0054-accounts-roles-and-live-reminders-on-firebase.md), [ADR 0057](../adr/0057-the-sign-ins-libraries-on-android.md)). It answers every area: `Session` and `OwnAccount`, and, since later the same day, `House` ([The owner's page](#the-owners-page)), `RecitingRequests` ([The requests to recite](#the-requests-to-recite-on-firebase)), `Notices` ([A phone is told](#a-phone-is-told)) and `Schedule` ([The schedule](#the-schedule-on-firebase)); and since 27 December `VoiceDoor` ([The pass into the voice](#the-pass-into-the-voice-voicedoor)) and `Lives` ([A live, on Firebase](#a-live-on-firebase)).

**Where it is bound.** In the Android app that is handed out as a file (the `direct` flavour), by `accountsModule`, after the app's own modules. It binds nothing, and the app is then a build with no service as before, when:

- the build was not given the app's Firebase settings (`app/android/google-services.json`, which is not in the repository); or
- the settings hold no web client for Google's sheet to answer to. The build reads the client's id from the settings file (the Google services plugin's `default_web_client_id`); it is typed nowhere. It is read by its name, so a release's shrinker is told to keep it (`app/android/src/direct/res/raw/sign_in_keep.xml`): without that file a release has no sign-in at all, which was found on the shrunk app and is held by a test.

The store's build (`play`) and the iPhone app bind nothing: the store's build has no switch «النسخ المبكرة» (below), and nothing of Firebase's account is in the iPhone app yet.

**Who is offered the way in.** The session offers Google only while the person has «النسخ المبكرة» on in الإعدادات, and says that the way in is on trial (`SignedOut.onTrial`), which حسابي says in one line ([screens/account.md](screens/account.md), "Who is offered the way in"). For everyone else the session is `NoService`'s, state for state, and no library of the sign-in runs. The last answer is kept on the phone, so the first frame of a start is right before the setting is read. A person who is signed in stays so whatever the switch says. Apple is not offered: it comes with the iPhone app.

**The flow of a sign-in.**

1. The press on «تابع بحساب Google» is `Session.signIn(Google)`. A phone that says it has no connection is answered at once, `offline`, and no sheet is shown.
2. The state is "signing in". Google's own sheet is shown through Android's Credential Manager, as the button's flow (`GetSignInWithGoogleOption`), with the project's web client id and a random word made for that request ([Android: Sign in with Google](https://developer.android.com/identity/sign-in/credential-manager-siwg-implementation)). The activity it is shown over is handed in where the module is bound, never through the seam.
3. Google's signed word is handed to Firebase Authentication, which checks it with Google (`GoogleAuthProvider.getCredential`, `signInWithCredential`; [Firebase: Google sign-in on Android](https://firebase.google.com/docs/auth/android/google-signin)).
4. The function `account` is asked to `enter`, with the sign-in's pass. It makes the account at a first sign-in, with its eight digits, the provider's lasting id and the full name (ADR 0056); names an owner from the owners' list; and answers the account. When it says the claim was changed, the pass is renewed at once.
5. The account is kept on the phone and the state is "signed in", with the first name Google's sheet gave for A4b's field. The first name is kept nowhere: after a restart the field of an account with no name yet starts empty.

A sign-in that ends anywhere before step 5 leaves the phone signed out, with no sign-in kept by Firebase's library and nothing kept by the app.

**What each ending is.**

| What happened | The answer |
|---|---|
| The person closed Google's sheet; or Google did not let it finish ("can also signal that the request was not authorized", [Android: troubleshooting](https://developer.android.com/identity/sign-in/credential-manager-troubleshooting-guide)) | Refused, `Cancelled`. Nothing is said: Google's own page said what it had to |
| The phone has no Google Play services, or they are off or too old ("no provider dependencies found") | Refused, `NotOffered`, and the session offers no way in for the rest of that run of the app, saying why (`SignedOut.noneHere`). The sheet «الدخول» stays and says so in its sentence ([account.md](screens/account.md)); the page under it is a visitor's with no way in |
| No connection as the press is made | Failed, `offline` |
| Firebase or the function could not be reached | Failed: `offline` when the phone says it has no connection, else `lost` |
| Firebase refused (too many tries, the provider not switched on, a word it does not take); the function answered an error, did not answer in thirty seconds, or is not there | Failed, `service` |
| The account could not be written on the phone | Failed, `storage`, and the phone is signed out again |
| Anything else: a sheet that failed in a way the code cannot name, an answer that cannot be read, a request the function calls wrong | Failed, `unexpected` |

The kind of each failure, never its words, is written in the phone's log under the app's tag, so that a trial can see which it was.

**The account's requests.** `setName` and `setPicture` are asked of `account`; its answer is the rules' own, and the state changes when it has answered. Nothing is judged on the phone and no phone writes to the database. The list of the people an account blocked comes with `account`'s `enter`, each by the name and the picture they hold now, and `unblock` takes one off it; no screen of this build asks either.

**The role.** It is the one `account` answers, read from the account's record at that moment, which is where a role's truth is; the pass is renewed whenever the answer says its claim changed, and whenever the pass the phone holds says another role than the record's (one given or taken by someone else since: a pass with no role says "member"), so the claim on the phone is that role too. The service is asked again at each start and each time the app returns to the front, quietly: a role given or taken elsewhere, a name or a picture changed on another phone, arrive that way, and a service that cannot be asked changes nothing and says nothing. There is no listener on the database: a change made elsewhere arrives at the next return to the app, not within a second.

**Kept across starts.** Firebase's library keeps the sign-in. The app keeps the account as the service last gave it, in a small file of its own (`session`) that the phone's backup leaves out; an owner's phone keeps the record of changes beside it ([below](#the-owners-page)). A start begins "signed in" with that account, before anything is asked, so a person who holds a role holds it from the first moment and with no connection.

**Lost cleanly.** When the function does not know the pass's person (the account was deleted from another phone, the sign-in was deleted), or a pass is refused even after being renewed once, or Firebase's library says the sign-in can no longer be renewed, the phone is signed out: Firebase's sign-in, the kept account and Google's remembered choice are forgotten, the state is "signed out", and the request that learned it answers `NeedsAccount`. A kept sign-in with no kept account beside it, which is what a backup carries to another phone, is dropped at the start.

**Signing out** asks the service one thing first, where the phone was told of the account: to take the phone's address back ([A phone is told](#a-phone-is-told)). It waits five seconds for that at most, and never fails for it or for want of a connection. **Deleting the account** is `account`'s deletion: done, the phone is signed out; an owner's is refused by the service (`AnOwnerStays`); signing in again afterwards makes a new account with a new number.

**The phone's messaging address** is given to the service for a signed-in person who lets the app notify, and a role, an answer and a message are then told to their phones: [A phone is told](#a-phone-is-told). A live's reminders ride on it: [The schedule, on Firebase](#the-schedule-on-firebase).

### The owner's page

Built 26 December 2026, after the owner's first real sign-in: `House` on Firebase (`HouseOnFirebase`, in `:core:accounts`), behind the interface the owner's pages were built over ([screens/account.md](screens/account.md), "«إدارة البيت»"). No screen changed for it but one line of the record (below).

**Who is offered it.** The session's role says: an owner has the list, the search and the record; a «مشرف أول» has the search; nobody else has anything of it, and nothing of it is drawn for them. The role is the record's, as `account` answers it, with the claim on the pass kept in step (above). It is known from a start's first moment, from what the phone kept, and is asked again at each start and each return to the app.

**Each request is asked of the function `house`,** as the account's are of `account`: the callable protocol over the app's own HTTP client, with the sign-in's pass, and no library of Firebase's. The function reads who asks from the checked sign-in and their role from their record at that moment, and judges with the shared rules; nothing is judged on the phone for a person who is signed in.

| The seam's request | What is asked | What comes back |
|---|---|---|
| `everyone()` | `browse` | Everyone, newest account first, at most 500. With it the record is asked for again |
| `find(words)` | `find`, by one thing at a time, which the words say: eight digits are an account's `number`; words with an @ are a whole `email`; anything else is a name, asked for both as the `name` people see and as the `fullName`, at once | The people found. Words with nothing in them find nobody and ask nobody |
| `setRole(of, to)` | `give` | The line as the record has it. The record is then asked for again, so the state has its first line before the answer |
| `setPart(part, access)`, `setPartFor(part, person, open)` | `setPart`, `partFor` | Done. The parts and the record are then asked for again. A no that says the part or the person is not as this phone believed has them asked for again too |
| `chosen(part)` | `chosen` | The people the part is open for by name, as an owner is shown a person |
| `setSubjects(read, to)` | `setSubjects` | The subjects as they are kept. Refused as changed elsewhere, they are asked for again before the answer |
| `setAnnouncement(text, shown)` | `setAnnouncement` | The line as it is kept |
| `tellLine(read)` | `tellLine` | The line as it is kept. Refused as changed, hidden or sent already, it is asked for again before the answer |
| The state, and `refresh()` | `record`, `parts` and `settings` for an owner; `open` for everyone else who is signed in | The record's newest 200 lines, the roles' in `lines` and the parts' in `parts`; each part with its state; the subjects and the line as it is kept; the parts open for whoever asks, with the line while it is shown |

- **A name is found whole.** The function finds the name people see exactly as it is kept, and the full name whole, whatever its letters' case ([ADR 0056](../adr/0056-the-providers-full-name-is-kept-with-the-account.md)): a part of a name finds nobody, as a part of an email finds nobody. The stand-in finds a name by a part of it; the real service does not, and a «مشرف أول», who "has no list", cannot make one by typing a letter.
- **A person is shown as the service sent them.** The full name is in an answer only for an owner and a «مشرف أول», and the email only for an owner (ADR 0041, ADR 0056), by the function. The phone takes nothing out and adds nothing: a test reads the function's own answer to a «مشرف أول» and finds no address in it, by any way of finding.
- **A refusal is the service's own word,** passed on as the rules' reason; a word this app does not know is a fault of the app (`unexpected`). A request the function calls wrong, and an answer that is not what it must be, are that too. Every other failure is its cause, as the account's requests have them ([What each ending is](#the-android-side-the-session-the-account-and-the-owners-page-on-firebase)).
- **A phone nobody is signed in on asks nothing** ([ADR 0057](../adr/0057-the-sign-ins-libraries-on-android.md): "nothing at all for a person who does not sign in"). The function takes no request without a sign-in, and the rules' answer to a visitor needs nothing the phone lacks, so it is given from the same shared rules: "needs an account", and for a role, "gives nothing". Such a phone's house is a build's with no service, state for state: it is told of nothing that is open, also of what is open for everyone. Whether a visitor's phone may ask that is the owner's to decide, with the first screen that reads `open`.

**A role given or taken reaches its person when their phone is told, and at their phone's next asking:** a phone that lets the app notify is sent a word at once and asks the service who its person is now ([A phone is told](#a-phone-is-told)); every phone asks at its next start, its next return to the app, and its person's next press on a page of the house. There is no listener.

- **What the person sees meanwhile,** on a phone that is not told, is what it last knew. Someone just made a «مشرف أول» has no row «الأدوار» until they leave the app and come back, or open it again; then the tag and the row are there, with no sign-out. A phone that is told has both within the moment the word takes to arrive, with the app open or closed.
- **Someone whose role was taken** still sees the row. Their next press is refused by the service, in the rules' reason; because that no shows the phone's role is out of date, the service is asked who the person is now before the answer is given, so the role, the tag and the row change with it and the page closes.
- **An owner named by the service's list** (the server only makes an owner) is raised at their next start or return: the tag «مشرف عام», «إدارة البيت» and the record arrive together, with no sign-out, and the record's line for it says the service wrote it.
- **The service itself never waits:** a person whose role was taken is refused at their very next request, whatever their phone or their pass still says.

**The record** is an owner's, asked for at a sign-in, at each start and return, with the list of everyone (so each time «إدارة البيت» opens or comes back to the front), and after every role this phone gave or took. A change someone else made is its first line at the owner's next asking, not within a second.

- **It is kept on the owner's phone,** in the session's own file, as the service last gave it (at most 200 lines: for each, the two accounts' ids, the names they chose, their pictures' numbers, the roles and the moment). So «سجل التغييرات» and the line «آخر تغيير» say what was last known from a start's first moment and with no connection. It is kept from its first reading on: on the one start that brings this version to a phone whose owner was signed in before it, the record is empty for the moment the first answer takes, and until there is a connection. It leaves the phone at a sign-out, with a deleted account, and when the person is no longer an owner. A name in it of an account deleted since leaves at the phone's next asking.
- **A record that could not be asked again** after a role was given stays as it was until the next asking: the answer still says the role was given.

**What is open** (`open`) is asked of `house` for a signed-in person, and for an owner it is read from the parts, which the function gives an owner whole.

- **It is kept on the phone** since 27 December 2026 (ADR 0040), in the session's own file, with the announcement line and, for an owner, the parts, their lines of the record, the subjects and the line as it is kept: in the service's own words, for whoever is signed in. It is there from a start's first moment and with no connection, is not read for another person, and goes with a sign-out and with the role.
- **The access list, on the phone's side:** closed by default; open for one person and for no other; open for all; the last answer kept offline and over a start; closed at the phone's next answer and not before (`HouseSetOnFirebaseTest`).
- **What the database holds:** `house/parts` and `private/parts` as before; `house/subjects` and `house/announcement`, new, which no phone may read (the rules of Firestore already refuse every document of `house` but `house/parts`, and did not change); and lines of the part's in `record`, beside the roles'. An app from before them reads the record it knows, since they come in a field of their own.
- **A deleted account** leaves nothing here: its id goes from every part's list, and the record's lines about its switch stay without it.

**What it asks of the function.** A role given is about ten requests with the pages' own asking again (the role, the record, the person, the list and the record on the way back). «إدارة البيت» opening is five (the list, the record twice, the parts, the settings), each page of what an owner sets three, and a change of a part three. The function allows one person 60 requests a minute; past that it refuses, which a page says as «الخدمة لا تستجيب الآن ، حاول بعد قليل.» An owner who gives six roles inside one minute would meet it; nobody has yet, and the limit is the service's to change.

**Not in it:** a list in pages (the function gives the newest 500; [the map](stage-5-map.md), point 54); anything that tells an open page of a change made elsewhere (points 55 and 21).

### The requests to recite, on Firebase

`RequestsOnFirebase` (`:core:accounts`), asked as the account is: every request is one call of the function `house` with the sign-in's pass, renewed once if it is not taken, and its answer is the rules' own word passed on.

- **Reading is an ask too.** `house` `requests` answers what whoever asks may read, by the rules' "Read": their own request whole, and for an owner and a «مشرف أول» every request that was sent, newest first, each with its conversation; `toAnswer` is null for anyone else. A person is given with the name they chose, their picture's number and the day their account was made, and nothing else of them. No phone reads the database, and no library of Firestore is in the app (ADR 0057).
- **When it is asked:** when a person signs in; at each start and each time the app returns to the front, after the account, quietly; by every page of a request as it comes to the front (`refresh`); and when the phone is told that something happened ([A phone is told](#a-phone-is-told)). So on a phone that is told, an answer, a message or a new request is on an open page within the moment its word takes to arrive; on one that is not, it arrives when the app or the page is opened.
- **A step's answer carries the request as it now is** (`page`), so the state changes with the answer and nothing is asked twice. For one who answers, the request takes its place in their list.
- **What is being written stays on the phone.** `begin` asks the service, which judges it (a role held, a request already open, a week since a decline) and keeps that one was begun, with no word of it. `write` leaves the phone nothing: it is kept in the session's own small file, by whose it is, and whether it may still be written is the rules' own word, asked on the phone over what the service last said. `send` sends the kept words with the step. A phone too full to keep them answers `storage`.
- **No riwayah is asked, sent or given** (the owner, 26 December 2026). The form has four answers and the time zone. A phone that has not updated may still send the old field: the function takes the request and does not keep the field. A request kept before that day may hold it in the database: the function gives only the fields the page asks today, to its person and to those who answer alike, and the field goes with its request (sent again, taken back, or swept). A draft an earlier version kept on the phone is read without it.
- **A line that got no answer is sent again under the same name.** The phone names each line of the conversation; the function writes a line under its name, so the same words sent twice because the first answer was lost are one line, and nobody is told twice.
- **Accepting writes a line of the record,** so an owner's record of changes is asked for again before the answer is given: the line is on «سجل التغييرات» when the owner goes there.
- **A new request begins with nothing of the last:** beginning again after an answer deletes the old conversation's lines, in the same transaction.
- **A sign-in that is no more** is lost as the account's requests lose it: the phone is signed out, and the request answers `NeedsAccount`.
- **The room's three steps** are passed on as they are; no screen asks them.
- **Not in it:** a listener, and the list in pages. The push is [below](#a-phone-is-told).

### The schedule, on Firebase

Built 26 December 2026: `ScheduleOnFirebase` (`:core:accounts`), asked as the account, the owner's page and the requests are: every request is one call of the function `house` with the sign-in's pass, and its answer is the rules' own word passed on. With it the owner, who can recite, sets a live on his own phone, everyone who is signed in sees it in ذِكر, and whoever asked is reminded. **No voice is in it,** and no live: those are [A live, on Firebase](#a-live-on-firebase).

**Who has a schedule.** Whoever is signed in. **A phone nobody is signed in on asks the service nothing** ([ADR 0057](../adr/0057-the-sign-ins-libraries-on-android.md)), so it has no schedule at all, as a build with no service has none: its ذِكر is as it was. The function takes no request without a sign-in, and what the rules answer a visitor («ذكّرني», setting a live) is given from the same shared rules without asking. Sign-in is on trial and offered only with «النسخ المبكرة», so today the lives' schedule is seen by the people who turned that on and signed in. What the other ways would be is in [the map](stage-5-map.md), point 57, and is the owner's to decide.

| The seam's request | What is asked of `house` | What comes back |
|---|---|---|
| The state, and `refresh()` | `schedule` | The lives on air first, then those to come by their hour: each with its title, what is recited, its reciter by the name and picture they hold now, its hour, its repeat, its state, and whether whoever asks asked to be reminded of it; whether they asked for every live; the service's moment |
| `set(plan, at)` | `setLive`, with the plan, the phone's time zone by its name, and whether it is to begin now | The live's id. The schedule is then asked again, so the state has the live before the answer |
| `change(live, plan, at)` | `changeLive` | Done; the schedule is asked again |
| `cancel(live)` | `cancelLive` | Done; the schedule is asked again |
| `remind(live, on)` | `remind` | Done; the card says so at once, without another asking |
| `tellOfEveryLive(on)` | `everyLive` | Done |

- **The service decides, by the shared rules.** Who may set a live is `openLive`'s; who may change or cancel one, `replan`'s; who may be reminded, `reminderRefusal`'s; what a plan may be, `planFault`'s; what the clock moves, `decide`'s with the passing of time. The function asks them through `:firebase:rules` and decides nothing itself ([ADR 0055](../adr/0055-the-lives-rules-run-inside-the-functions-as-javascript.md)). A plan with a fault is a request the app should never have sent, and is answered as one.
- **The hour is worked out by the service,** from the plan's day and minute and the phone's time zone, so that what a phone sends cannot name another moment than its plan does. The zone is kept with the live, where no phone reads it: a live that repeats keeps its reciter's own hour when clocks change.
- **What is kept.** A live is kept once: `plans/{id}`, the live as the rules need it, with its reciter's time zone; under it `reminded/{account}`, who asked to be reminded and when; and `everyLive` on the account's own record, only while it is asked for. No rule of the database names `plans`, so nobody reads it. A live that is over, cancelled or never begun leaves none of these.
- **Nothing is written to `lives/`.** The database's rules let anyone read that collection, signed out too (they were written when the plan had every phone read the lives' cards). A card there, with a live's title, its hour and its reciter's id, name and picture, could be read by anybody who holds the project's settings, with no account, while the app and the public pages say the schedule is seen by a person who is signed in. Nothing reads such a card, so the functions keep none: the collection is empty, and a test holds it so after a live is set, changed, near its hour, begun and set again (`emulator/lives.test.ts`; `EmulatorScheduleTest`). **The rule for `lives/` closed with [ADR 0059](../adr/0059-on-the-houses-wifi-first-and-the-services-orders-fetched-by-the-mac.md)'s,** the first change after this one to put rules on the database: nobody reads that collection. If the owner chooses that a visitor reads the schedule ([the map](stage-5-map.md), point 57), what a card may hold is decided then and said on the public pages first.
- **Reading is an ask.** No phone reads the database, and no library of Firestore is in the app (ADR 0057). The schedule is asked for at a sign-in, at each start and each return to the app, by ذِكر and «مواعيد البث» as they come on screen and then with each minute while they stand, when a word of a live arrives, and at once, while the app is in front, at the service's word that the schedule moved ([below](#a-page-that-shows-the-lives-follows-them)). The minute's asking stays as the net under that word: with it lost, a live another person set is on an open page within a minute, as before.
- **What the clock moves** is `tick`'s, each minute: a live ten minutes from its hour is about to begin, and those who asked are reminded; a live nobody began an hour after its hour is over; a live that repeats is then set again for its next time, by the rule that sets any live, so a reciter who no longer may recite has no next time. A reminder is its live's: the next time of a live that repeats begins with nobody's.
- **A live that runs is kept apart** ([below](#a-live-on-firebase)). Its line here is written with it whenever what its card shows has changed, and goes when it is over. Its beginning tells those who asked for it, and those who asked for every live. The screen that begins a live and ends it is the reciter's page ([screens/live.md](screens/live.md)), only in a build that has a sound for a live: a live with no sound is not on air, and a card that said «مباشر الآن» over silence would not be true ([screens/dhikr.md](screens/dhikr.md), "«بث جديد»").
- **A refusal is the service's own word,** passed on as the rules' reason; one that shows this phone's schedule is out of date (a live that is gone, or begun) has the schedule asked for again before the answer. A word this app does not know is a fault of the app (`unexpected`).
- **A sign-in that is no more** is lost as the account's requests lose it.

**Not in it:** "tell me of every live" as a switch; an owner changing another person's live from a page (the service takes it); «كل مرة» for a live that repeats; the iPhone's side; a schedule for a phone nobody is signed in on.

### A page that shows the lives follows them

Built 27 December 2026, after the owner's own trial on two phones: "app update is not instant for example created a live now and the user already inside the thekher screen, he don't see unless leave screen and come back. how can we fix this". The way is engineering's: [ADR 0054](../adr/0054-accounts-roles-and-live-reminders-on-firebase.md), its third amendment, accepted by the owner on 28 December 2026.

**The service says that the schedule moved, and nothing else.** One data message to one subject, `lives`: `{"kind":"lives-moved"}`, with no live, no title, no person and no time, not urgent, dropped after a minute, one taking the place of another that has not arrived (`house.ts`, `Moved` and `tellMoved`; `sender.ts`). It leaves once what moved is kept, so whoever asks at it is given it; for a live that repeats, once its next time is kept too.

| It is sent, once, when | By |
|---|---|
| a live is set; its title, portion, hour or repeat is changed; it is cancelled | The press (`house`) |
| a live is about to begin, ten minutes before its hour | The clock (`tick`) |
| its reciter begins it, early or late | The press (`house`) |
| it ends, whatever ended it: his press, his being gone for the rules' ten minutes (one whose role is taken while he recites is gone from that second), his account deleted | `house`, `tick` or `account` |
| it is over because nobody began it, an hour after its hour, and one that repeats is set again | The clock (`tick`) |
| an account is deleted that had set lives not begun yet | The press (`account`): one word for all of them |

| It is not sent for | Because |
|---|---|
| anything refused, a change to what the live already is, a reading, a reminder | Nothing moved |
| a break and a play; a reciter whose connection drops, or returns | The card says «مباشر الآن» through all three |
| a listener who comes or goes | **The card counts them, and the word is not sent all the same:** anyone may join a subject, so it would tell the hours of what happens inside a live, and in a full one every phone would ask all the while. The count follows with the minute's asking, as before |
| a seat, a hand, a place, a question, a message, a kept chat that closes | They are on no card |
| a reciter's new name or picture | It is his account's; it is on the card at the next asking |

What is compared is what a page of the schedule draws of a live, before and after (`lives.ts`, `scheduleMoved`), so a new thing on a card is added in one place.

- **A press does not wait for it.** The word leaves beside the reminders and the voice server's orders, and is waited for half a second at most (`MOVED_WAITS_MS`): by then it has most often left, and what is not waited for is Cloud Messaging's answer, which changes nothing. It is waited for at all because a function may do no work once it has answered. One that could not be sent fails nothing and is not sent again.
- **The phone listens while somebody is signed in on it, and only then** (`ScheduleWord`, `MessagingSubject`, in `:core:accounts`): asked for at a sign-in, at each start with somebody signed in, and again when the messaging service gives the phone a new number, of either kind; given up at a sign-out, with a deleted account, and when the service no longer knows the person. A phone nobody ever signed in on asks the messaging service nothing for it. The library keeps what it is asked and tries again what a missing connection failed; a word that reaches a phone nobody is signed in on all the same is given up again there, and nothing is asked for it.
- **It is no notice.** Nothing is shown for it, so «أخبار حسابك» and the phone's leave to notify have no part in it, and the service is given no address for it.
- **At the word an app that is in front asks for the schedule,** and for nothing else: not the account, its role or the requests. An app that is behind does nothing: its return asks. Words that come together ask twice at most, one after the other: once at the first, and once more when that answer came, since it may not have what the later word told of.
- **What follows it:** ذِكر, «مواعيد البث», the main page's row on air, and a live's page that waits for the live to begin. All of them read the one state.
- **What it costs.** One message for each thing in the first table, whatever the number of phones, and one asking of the schedule from each phone that has the app in front at that moment. A small house asks a handful of times; a house of a thousand open phones would ask a thousand times in the same second, and would need them spread over a few: **not built.**
- **What it adds to a press is the time Cloud Messaging takes to answer it, up to half a second.** Measured in the emulator on this Mac, the middle of nine (`moved.test.ts`, 27 December 2026), where Cloud Messaging is the test itself:

  | It answers | A live is set | It begins | It ends | It is cancelled |
  |---|---|---|---|---|
  | at once | 6 ms | 56 ms | 24 ms | 14 ms |
  | after 150 ms | 160 ms | 214 ms | 177 ms | 166 ms |
  | never | 513 ms | 568 ms | 520 ms | 523 ms |

  How long the real one takes to answer from Belgium was **not measured**: nothing of this has asked it.
- **From the reciter's press to the card on another phone,** in the emulator, with the word brought at once: 30 to 109 ms (`EmulatorScheduleTest`, six presses over two runs). On real phones the way of the word through Google comes on top.

**Not in it:** the iPhone's side. **Not proven:** that the word arrives at a real phone, and how soon; Cloud Messaging has no emulator ([Only a real phone shows](#only-a-real-phone-shows)).

### The announcement line, as a notification

Built 1 January 2027 ([ADR 0054](../adr/0054-accounts-roles-and-live-reminders-on-firebase.md), its fourth amendment). On the real project since that day, on the owner's word: `account`, `house` and `tick`, by name.

- **`tellLine(read)`** is an owner's ask. The service judges it with `tellingRefusal` ([live-rules.md](live-rules.md)), against the line as it is at that moment and what was last sent, in one transaction: two owners who press together send one. It is kept as sent (`last`, beside the line in `house/announcement`, with its words and the hour), and then the word leaves. **A word Cloud Messaging did not take was not sent:** what was kept before is put back, and the press fails and can be made again. The press waits for that answer, since here it matters. A function that ends between the two leaves a line kept as sent that was not: that is let be, since the other order would send twice.
- **The word** is `{"kind":"line-told"}` to the subject `lives`: not urgent, kept a day for a phone that is off, a later one taking its place.
- **`open` answers when the line that is shown was sent** (`told`), or null: also when the words were changed since. `settings` and `setAnnouncement` answer an owner whether the very words were sent.
- **On the phone** (`LineWord`, in `:core:accounts`): with nobody signed in, or with the notices off, nothing is asked. Otherwise `open` is asked, ذِكر has the line from then on, and it is shown as a notification if it was sent later than the last one this phone showed (`lineShown`, a time and nothing else, kept through a sign-out). A sign-out takes it down.
- **Lost is lost:** a word that does not arrive, or arrives where the service cannot be asked, shows nothing. The line stands in ذِكر all the same.

**Checked by** `HouseRulesTest` and `HouseEdgeTest` (the rule, and at the functions' edge); a promise of the seam's contract, kept by the stand-in and the real side; `owners-page.test.ts` from outside (every role, the word held whole to its two fields, two owners at once, a message that was not taken); `sender.test.ts`; `LineWordTest` and `HouseSetOnFirebaseTest`; `AccountNoticeBoardTest` (the channel, the words, the tap); `AirViewModelTest` and `OwnerSetsPagesTest`. **Not proven:** that it arrives at a real phone.

### A live, on Firebase

Built 27 December 2026: `LivesOnFirebase` (`:core:accounts`) over two asks of the function `house` (`firebase/functions/src/accounts/onair.ts`), on the rules of [live-rules.md](live-rules.md). A reciter begins the live he set, or one set for now; whoever is signed in enters it; each is sent it as the rules cut it for them; the reciter moves the place, stops for a break, goes on and ends it; everyone leaves; and a phone that drops returns or is let go, as the rules say. The listener's page stands on it ([screens/live.md](screens/live.md)); *the reciter's page is not built, so no live is begun from the app yet.*

| Asked of `house` | With | What comes back |
|---|---|---|
| `live` | The live, this phone's name in it (`phone`, the one the pass is asked with), the request by its name in the rules (`what`), and the number the phone holds (`newer`) | The rules' refusal; or the live as it now is for whoever asked: its number, their cut (`LiveView`), the faces of the people it names, what they were told since `newer`, and how often the service wants to hear from this phone |
| `seeLive` | The live, the phone, `newer` | The same cut, when there is something newer; that there is not; that the live is over, how and when; or that this phone is not in it, and then it enters again. With it the service knows that the phone is still there |
| `seeChat` | The live, the phone, `newer`, and the room's word (`word`) | What came into the chat since this phone last read; or, where more than the chat moved, what `seeLive` answers. It is no word that the phone is still there |

An app that holds the chat by itself also says how far it has read (`chat`) and whether its person blocked anybody (`blocked`), and is then sent only what came after. One that names neither is sent the whole chat in each cut, as before 28 December 2026 ([the chat never stands in the live's way](live-chat-apart.md)).

- **One writing of both sides.** A request, a cut and a notice are written and read by `:core:live` itself (`crossing`), on the phone and, compiled to JavaScript, in the function. `CrossingTest` holds every request, every notice, every cut of every kind of person in every phase, and the whole live, to be read as they were written.
- **Every state has a number:** the rules' own count of the live's changes (`revision`) times a million, and the count of its chat's changes added, so that a change of the live is higher than every message before it. It is set as the voice room's word after each change ([The service's orders](#the-services-orders-to-the-voice-server)). A phone takes a state only when its number is higher than the one it holds, and of two with one number the one it asked for later; so the order answers arrive in means nothing.
- **How a phone learns of a change.** In the voice room, by the room's word: a higher number than it holds, and it asks at once, and when changes come faster, twice a second for all of them; and when the room lets the phone go, which it does to everyone as the live ends. In no room, only by asking. There is no listener on the database.
- **What is told** (`told`) comes with the state it belongs to, and each phone says it once. The service keeps it for a minute: a notice missed for longer is not said, and the state is whole without it.
- **A phone that knows it has no network** asks about its live once it has had none for a second, and not when it was next due (28 December 2026; `lookNow`): in the live's sound it asks every thirty seconds, so whether its person was told of a cut in one second or in thirty was luck. **The moment it has a network again it asks at once,** and not when the next of its tries was due; one that does not carry yet is asked again half a second later. Each second of it is one in which nobody hears the reciter.
- **A connection that is missed** is tried again at once and nothing is said; missed again, the phone says that it is returning, with the live as it was last seen, tries every two seconds, and after the rules' thirty seconds has lost it. A phone the service let go meanwhile is entered again by itself, the way it was in, and what its person had just asked is asked again.
- **A phone nobody is signed in on is in no live** and asks nothing ([ADR 0057](../adr/0057-the-sign-ins-libraries-on-android.md)), though the rules let a visitor listen: every request is answered "needs an account". Whoever signs out in a live has left it. Whether such a phone may listen is the owner's to decide with the schedule's question ([the map](stage-5-map.md), point 57).

**What the voice server is told,** and when (`voiceFollows`, `:core:live`; [the orders](#the-services-orders-to-the-voice-server)):

| When | The order | If it is not done |
|---|---|---|
| A live begins; its reciter returns to it | Its room is made | It does not begin, or he does not return: "the voice server is not there" when the program was not heard from, else the ordinary failure |
| Its reciter asks for his pass into the sound | Its room is made, where it is not there any more ([the room made again](#the-room-made-again)) | Nothing: he has his pass all the same, and his phone tries again |
| A person of the stage opens their microphone | Leave is given | It is not open |
| The reciter plays, and somebody holds leave | It is taken from each, a muted person too, before the recitation is said to go on; and again from one who was given it meanwhile | It is a break still |
| A person leaves the stage or the live | Leave is taken | They have not left the stage |
| A moderator mutes a person, or removes one | Muted; put out of the room | It is not done, and not said to be |
| Time does it: a speaker's phone that stopped trying, a reciter who is away | Leave is taken, after the state is kept | It is owed, and asked for again with the next change |
| Every change | The state's number is the room's word | The phones learn of it when they next ask |
| The live is over | Its room is closed | It is asked again ten minutes later |

The reciter's own leave is in his pass, so none is ordered: when his live begins he is in no room yet.

#### The room made again

Since 28 December 2026. The voice server forgets a live's room when it is stopped and started, and closes one by itself twenty seconds after the last phone left it (`departure_timeout`). The live goes on all the while. Until then only a reciter who began it or returned to it had its room made, so after either nobody heard anybody in that live again. Now `voicePass` has it made whenever the live's own reciter asks for his pass:

- **For him alone,** by the rules' own word on who recites, and only where they give him the pass. No other pass makes a room: whoever listens, stands on the stage or moderates finds it there once he has asked.
- **Never for a live that is over.** The order is written in the same transaction that reads the live as running. An end that comes a moment later orders the closing after it, and one that came a moment before leaves nothing to order.
- **A room that is there stays as it is:** the voice server answers with the one it has. Everybody stays in it, nobody's leave is touched, and its word is not set back. Two passes asked for at once make one room.
- **It is not waited for.** Nearly always the room is there, and waiting for the Mac's answer would make every return of his later. Where it was gone, his phone finds none with the pass that had it made, and is in it with its next, two seconds after. *Tried,* with a voice server really stopped and started: he was in with his second try, 2.2 seconds after both were there again, and two others with their first after he had asked.
- **It is never undone,** as the room of a beginning is when nobody answered: that would put everybody out of a live that runs. And an order that could not be written keeps no pass from him.
- **What the others' phones do.** Each asks for a pass every two seconds for thirty seconds ([the way back](#the-way-back)), so it finds the room by itself at most two seconds after it was made. After the thirty seconds a phone tries no more by itself, until its person looks at the live's page again or presses «أعد المحاولة», there or on the live's card ([live-heard-beside.md](live-heard-beside.md)).

**With its sound, whole:** `tooling/voice-trial/live.test.ts` runs the functions in the emulator suite, the voice server on this Mac and the program between them, every pass `voicePass`'s and every order written by the live's own asks. The reciter is heard by those who entered; a place moved is the room's word on a listener's phone 35 to 62 ms after his press; a person of the stage is heard once the live says that their microphone is open, and not before; when the reciter is told that he recites again they had been silent for 31 and 45 ms; a removed person's kept pass opens nothing; and the end puts everyone out. **A new pass asked for right after leave was taken may be refused by the voice server for up to about two seconds,** since passes and what takes them back are dated by the second: whoever plays asks for another until one is taken (`JoinRefusal.PassNotTaken`).

**When the voice server is gone** (the program was not heard from for 75 seconds; the clock looks each minute), nobody hears the reciter, so to the rules he has dropped (ADR 0059): the live is in a break that waits for him; with nobody to attend it it ends after ten minutes; with a moderator in it, it waits, and they may end it. His own phone says that it lost the live, with the cause `service`, and he enters again once the server is there.

**What is kept, and for how long.**

- **While a live runs,** one record that no phone reads (`liveStates/{id}`; no rule of the database names it): the live as the rules need it. That is who is in it, from which phone (a word the phone drew at its start, never the install's number) and since when; the stage, the hands and who was removed; whether the chat is open and who was stopped from writing; the questions with who asked them; the place; the names and pictures of those people; and what was told in the last minute. Beside it, for each phone, when it was last heard from; each message of the chat as a record of its own, with who wrote it, their name and picture then, and who reported it; and for each person who wrote, when they did within the last fifteen seconds. A message that is deleted keeps its record until the live is over, with no words and no writer, so that every phone learns that it is gone.
- **When it is over,** all of that is deleted at once, its end kept first and then every message: the chat's words, the questions, who was in it. For ten minutes what is kept is that it ended, how, when, and its last number, with no title and no person, so that a phone that was in it can say so. Then nothing. A chat the reciter kept stays with its words for the two hours, and goes the same way.
- **Nothing of a live's sound** is here or anywhere (ADR 0058).
- **The people an account blocked** in a live are kept with the account (`accounts/{id}/blocked/{person}`, with when) until it takes them off, or either account is deleted.
- **An account deleted in the middle of a live** leaves nothing in it: not its words, its questions, its reports or its seat (the rules' `forget`). A live whose reciter deleted his is over.

**What it costs, and how late.** The service says how often it wants to hear from a phone, so the numbers can be changed without an update of the app (`WAITS`, `onair.ts`). *All **proposed**.*

| A phone | Says it is there every | Calls in an hour | Has dropped after |
|---|---|---|---|
| A listener's, in the voice room | 30 seconds | 120, and one for each change | 40 seconds of silence, taken as dropped when it was next due: thirty seconds after its last word. The rules wait thirty more, so it is out a minute after its last word, and between thirty and sixty seconds after its cut began. *Mended 27 December 2026: taken as dropped at its last word, it was out at once, and a cut of eleven seconds could cost a person their hand or their seat* |
| A listener's, in no room | 10 seconds | 360 | The same |
| The reciter's | 3 seconds | 1,200 | 13 seconds of silence: the rules' ten from when he was next due. He is away between ten and thirteen seconds after his cut began. *Until 27 December 2026 the ten were counted from his last word, so a cut of eight could be enough* |

- **Every change has every phone ask,** and that is what a live costs; the renewals are little beside it. In an hour with fifty listeners in the voice room and an ayah every eight seconds, 450 changes are 22,500 calls: 49,000 readings of the database, and until 28 December 2026 25,500 writings, 22,500 of them "this phone was heard". What Google gives free, on the plan we have, is two million calls a month, and 50,000 readings and 20,000 writings a day ([Firebase's prices](https://firebase.google.com/pricing), read 28 December 2026). *On paper, not measured. This page said until then that three such hours fit in a day: it had counted the renewals alone.*
- **That a listener's phone was heard is not written again within twenty seconds** (28 December 2026; `stillHere`). It is told instead to be back when the last writing says it is due, so the moment from which it counts as dropped is still the moment it was told, to the second. Such an hour is then 10,500 writings when one server answers, and 14,000 when two share the phones: inside a day's free part. The reciter's phone is written of every time, and so is an answer that nothing is newer, since today's app takes no timing from that one.
- **A lively chat** beside it, 600 messages in that hour: on paper 57,000 readings and 14,000 to 17,000 writings with an app that holds the chat by itself. The table, and what it was before, are in [the chat's page](live-chat-apart.md#what-it-costs).
- **Any asking tells the live the time first,** so with the reciter there nothing is later than three seconds. When he drops, the first phone that asks after his ten seconds brings the break: within thirty seconds with one listener, and sooner with each more. When no phone asks at all, the clock's own minute does it (`tick`): **a minute late at most,** and as late as Google runs it.
- **A change on another phone** is one order to the voice server and one asking after the press. In the emulator on this Mac, from the reciter's press to the listener's phone showing it: 30 to 45 ms, with the room's word standing in for itself (`EmulatorLivesTest`). On the real project it is not measured.
- One live is one record, so its changes are made one after another; a message is no change of it. In the emulator, fifty phones that entered at the same moment through one server were all in after 1.2 seconds, and a hundred after 1.7. Through a server for each, as the emulator runs them by itself, they lose the record to each other and twelve took from 3 to 12 seconds: that is what a crowd would meet if Google spread it over many servers, which it does only past some tens of asks at once for each. *Neither is measured on the real project.*

**A question's subjects** are the owner's since 27 December 2026 ([What an owner sets](#roles-and-the-owners-page-house)), read in the transaction that begins a live and kept with it. They are sent by their names and the line under each (`subjects`: `id`, `name` and, where the owner wrote one, `about`: «معنى كلمة في الآية»), kept as they were when the live began. A live that began under a service which kept no lines sends the names alone, and so does one that such a service has written back since: `house`, `tick` and `account` each write a running live, so the three are deployed together. An app that does not know `about` passes over it, and one that does draws the sheet of a question (L3e) with it or without.

**Not in it:** who is speaking now by their face (the voice names people its own way, and the live does not say whose each name is); a visitor's listening; the iPhone's side.

### A phone is told

Built 26 December 2026: `Notices` on Firebase (`NoticesOnFirebase`, in `:core:accounts`; ADR 0054 and its amendment), after the owner's "real-time reminders on firebase maybe? With push notification. We need something nice." The functions already decided whom to tell and kept `phone` and `leave`; no phone had ever given its address. Now a phone does, and a word that arrives becomes the phone's own notification.

**What a person is told, and what their phone does with it.** The function sends a data message with the kind of what happened and nothing else (`firebase/functions/src/accounts/house.ts`, `PhoneWord`); the words are the app's, from its own resources, so they are in the app's language and no service ever holds them.

| The word | To whom | What the phone does |
|---|---|---|
| `role-given`, with the role | The person | Asks the service who they are now; shows «صار لك دور القارئ في البيت», which opens حسابي |
| `role-taken` | The person | Asks the service; shows nothing, and takes away what it showed of a role given. "Losing a role is one quiet line and no notification" (the design's answers, round 2; the rules' `quiet`) |
| `request-accepted` | The request's person | Asks; shows «قُبل طلبك أن تتلو», which opens «طلبك أن تتلو». One message: the role it gave is not told a second time |
| `request-declined` | The request's person | Asks; shows «اعتُذر عن طلبك أن تتلو» |
| `request-message` | The request's person, when the house wrote | Asks; shows «رسالة جديدة في طلبك أن تتلو» |
| `requests-new` | Those who answer: every owner and «مشرف أول» | Asks; shows «طلب تلاوة جديد», which opens «طلبات التلاوة» |
| `requests-message` | Those who answer, but the one who wrote | Asks; shows «رسالة جديدة في طلب تلاوة» |
| `requests-taken-back` | Those who answer | Asks; shows nothing, and takes away the notice of a new request once none waits |
| `live-soon`, with the live's id | Whoever asked to be reminded of that live, ten minutes before its hour | Asks, the schedule too; shows the live's title over «القارئ: أحمد ، موعده بعد قليل. اضغط لتفتح ذِكر.», which opens ذِكر. A live the schedule no longer has is told of no more |
| `live-began`, with the live's id | Whoever asked for that live, or for every live, when its reciter begins it; never its reciter | Asks; shows the title over «القارئ: أحمد ، بدأ الآن. اضغط لتفتح ذِكر.». |
| `live-off`, with the live's id | Whoever was told that live is near, when it is cancelled, moved to an hour that is not near, or over without having begun | Asks; shows nothing, and takes down what it showed of the live |

- **No word names a person or quotes anything.** A word has its kind, for a role given the role, and for a live its id; a test of the functions reads every message for a name, an id and the text of a request, a line and a decline's sentence. A request's notice to those who answer does not say whose it is: its tap opens the list.
- **One word more goes to no phone by name:** that the lives' schedule moved, to a subject ([above](#a-page-that-shows-the-lives-follows-them)). It says nothing of a live, and nothing is shown for it.
- **And a second one:** that the announcement line was sent ([above](#the-announcement-line-as-a-notification)). It does not hold the line.
- **A word the app does not know shows nothing;** a word that is not the account's (the word of a published version, ADR 0049) is left to the update, as before. The app has one messaging service, the shell's, which asks the account's side first.
- **A word waits a day** for a phone that cannot be reached, and is then dropped; what happened is in the app when it is next opened. A word a phone shows is sent as urgent, so that a phone at rest is woken for it; the two quiet ones are not.
- **"Asks" is the quiet asking of every return to the app:** the account, what its role holds of the house, the requests. So a role, an answer and a message are in the app when it is opened, and on a page that is open.
- **A live's notice says who recites and what was announced, and never a verse** (ADR 0054). The word holds neither: the phone asks the schedule and writes them itself, in the app's words. Where the schedule cannot be asked at that moment the reminder is still shown, with what the phone last knew of the live, or with the plain «بث طلبت التذكير به». It is one notification, in a place of its own, on the same channel.
- **One notification for each page** (حسابي, the person's request, the requests to answer): a newer one takes the place of the one before. A tap opens its page over the main page and takes the notice away; a notice of a request also goes when any page of a request is opened and answered by the service. They are on a channel of their own, «أخبار حسابك», with the phone's ordinary sound, which the person can turn off in the phone's settings.
- **A notice is shown also while the app is open,** since no line in the app says a role or an answer yet (H1e is not built). A message that arrives while its own page is open is therefore shown twice, on the page and as a notice, until the page is next opened.

**The phone's address.** A phone is reached by its install's own id at Firebase Cloud Messaging: "App instances are targeted using the Firebase Installation ID (FID) once they are registered with FCM" ([Firebase: get started on Android](https://firebase.google.com/docs/cloud-messaging/android/get-started), read for firebase-messaging 26.0.3, the version the pinned list gives). The handed-out app's manifest turns that registration on (`firebase_messaging_installation_id_enabled`), and the messaging service is then told the id each time the phone is registered (`onRegistered`).

- **It is given** by the function `account`, ask `phone`, with the address and nothing else, only for a signed-in person who wants the notices and whose phone allows them: at a sign-in, at the phone's own question being answered, when the switch is turned on, and whenever the messaging service gives the phone a new id (the old one is taken off first). It is given again once a day at a start or a return, so that the service knows the phone is still there.
- **It is taken back** (`leave`) at once when the person turns the notices off; at the next return to the app when the phone no longer lets the app notify, or the account's channel was turned off; and at a sign-out, before the sign-in is forgotten. A deleted account takes the addresses of all its phones with it, in the function.
- **What the service keeps:** `accounts/{id}/phones/{address}` with the moment it was last given, and `addresses/{address}` with whose it is. No phone reads either. An address is one account's at a time: given by another person, who signed in on the same phone, it is taken off the account before. The service forgets a phone it has not seen for two months, and one the sender says is no longer registered (the app was removed, or Firebase gave the install a new id), at the first word sent to it.
- **What the phone keeps,** in the session's own file, outside the backup: the address the messaging service last gave it; the address the service was given, for whom and when; and that the notices were turned off, if they were. The second goes at a sign-out. The other two are the phone's own and stay: a phone that was told to stay quiet stays quiet for whoever signs in on it next.
- **A sign-out with no connection cannot take the address back.** It does not wait and does not fail. The address then stays with the account until someone signs in on that phone (it becomes theirs, or goes if they do not want notices: *not built for the second case, see below*), or two months pass. Meanwhile a word sent to it is shown to nobody: the phone shows a word only when the service was given its address for the very person who is signed in.
- **A phone that cannot be registered** (no Google Play services, or ones older than March 2026, which cannot register by the install's id) is told of nothing. The seam says so (`failed`), and no page of that phone promises a notice.

**Where the leave is asked.** The app never asks for the phone's leave at a sign-in. It asks once, with a sheet that says why, after the first request to recite was sent, which is the first thing an answer comes to; and wherever the person presses «اسمح» ([screens/account.md](screens/account.md), "What a phone is told").

**Decided by the owner, 26 December 2026** ("1, and do push notification for those and for newer updates for non store version app"): the install's number is kept with the account of a signed-in person who lets the app notify, and it is said plainly, in «ما نحفظه عنك» and on the public pages, which changed with this ([public-pages.md](public-pages.md)). What was established about that number and the counts, and the two answers not taken, are in ADR 0054's amendment.

**The update's word, with the phone registered by its install's number** (ADR 0049; the owner asked for it by name). The handed-out app's manifest now registers by the install's id, and the word of a published version is sent to a subject. What was read, and what holds it:

- **Firebase's pages do not say.** "App instances are targeted using the Firebase Installation ID (FID) once they are registered with FCM" ([get started on Android](https://firebase.google.com/docs/cloud-messaging/android/get-started)); the page on [topic messaging](https://firebase.google.com/docs/cloud-messaging/android/topic-messaging) speaks of subscribing "app instances" and names neither a token nor an install's id.
- **The pinned library does** (read in `firebase-messaging` 26.0.3, the list's version): a subscription is made under the install's own registration. `TopicSubscriptionClient.subscribe` registers the phone, reads the install's id from Firebase's installations, and asks `fcmregistrations.googleapis.com/v1/projects/{project}/registrations/{install's id}/topicSubscriptions/{topic}:subscribe`. It has one path, and no other for a phone registered the older way. So a subject is listened to by the install's id whether or not the manifest's flag is there.
- **The sending side is unchanged:** `announce.ts` sends to the subject `updates` or `updates-early`, and the pinned `firebase-admin` 14.5.1 deprecates sending to a token only, not to a subject.
- **The app asks for its subjects at each start and at a registration of either kind** (`onRegistered`, which the library says for a registration by the install's id, and `onNewToken`, for the older kind), and its one messaging service hands every word that is not the account's to the update's check. `ArchitectureTest` holds all of it, with the manifest's flag and that there is one such service; `NoticesOnFirebaseTest` holds that the update's word is not taken for the account's; `UpdateModuleTest` and `UpdateCheckWorkerTest` hold what the app does with the word, as before.
- **Only a phone, or an emulator with Google Play, shows** that a message to the subject arrives at a phone registered this way, and that a phone which had the version before this one still hears it after updating. The check twice a day is the net under it, as before.

**Not in it.**
- ~~**The live's reminders.**~~ Built: [The schedule, on Firebase](#the-schedule-on-firebase). "Tell me of every live" is kept and sent by the service, and has no switch yet.
- **An address left by a sign-out with no connection is not taken off by the next person who signs in and wants no notices:** they give no address, so the service is not asked about it. It goes after two months unseen. Nothing sent to it is shown.
- **The request's room** tells no phone when it is opened or closed: its word joins with the room.
- **The iPhone's side.**
- **A notice that is not shown while its own page is open.**

### Proven against the emulator suite

`:core:accounts` has six test classes that run Firebase's own Android library (under Robolectric, with the main thread running by itself) and the app's own requests against the Firebase emulator suite, under the made-up project `demo-albayt`. The only thing replaced is Google's sheet, by the Authentication emulator's made-up sign-in, which takes plain JSON in place of Google's signed word. They run only when asked for, since they need the emulators:

```bash
./gradlew :firebase:rules:toFunctions && (cd firebase/functions && npm ci)   # once
firebase/emulator.sh "cd ../.. && ./gradlew :core:accounts:testAndroidHostTest -PaccountsEmulator=true"
```

- **`EmulatorContractTest`:** the 43 promises of the contract ([below](#the-contract)), all kept. What one phone changed reaches another at its next return to the app, so the test's house has every other phone return after each change; nothing else stands between the contract and the real requests.
- **`EmulatorHouseTest`** (7), the owner's pages' own steps through the seam: an owner finds a person (in the list, and by number, by both names, by the whole email; by no part of any), gives the reciter's role, reads its line first in the record with both faces, sees the person's phone learn of it at its next asking with the role on its renewed pass, takes it back, and has the record from the first moment of a start with no connection; a «مشرف أول» finds people with the full name and no email, where the function's own answer is read and holds no address, is refused an owner's and a «مشرف أول»'s role in the rules' reasons, gives a moderator's, and has no list, no record and no parts; a member, a «مشرف» and a «قارئ» have nothing offered and are refused by the service all the same, and a visitor asks the service nothing; a role taken elsewhere is learned at the next press, which closes what was the person's; a person the service's list names the top owner is one after the next start, with no sign-out, the record's line the service's own; every request of the page fails with each of four causes by a real exchange and changes nothing; an account deleted from another phone signs this one out at the page's next request, and the record keeps its lines with nobody's face.
- **`EmulatorRequestFlowTest`** (4): a request from its first word to the role: begun, with no word of it in the database; written, closed and found again; sent, read whole by an owner, talked over both ways, accepted, the role in the account's record and on the person's phone at its next asking; declined with its sentence, refused a second short of a week and begun anew a week later with nothing of the old in the database; taken back and in no document; swept thirty days after its answer; and an account deleted from another phone, lost cleanly by the request that learns it. Time passes in the emulator alone: every request there carries the house's moment. In this test a role below an owner's is written in the account's record as the administrator.
- **`EmulatorFlowTest`** (8): the whole flow from the first press to signing in again and finding the same account and number, with what the service keeps read from outside; the way in offered only with early versions on; a role given elsewhere arriving at the next start, kept, and on the renewed pass; an owner's account refused; an account deleted, gone from the database and from Authentication, and the same Google account signing in to a new account with a new number; an account deleted from another phone; a sign-in ended by the service; a sign-in with no kept account dropped; a service that does not answer, by four causes, each by a real exchange.
- **`EmulatorNoticesTest`** (6), a phone told of its account, with the real functions deciding who is told of what: the address under the account after a sign-in, read from outside with nothing else of the phone, and nothing of it left after signing out; a deleted account leaving no address of either of its phones; turned off on one phone, the address taken back at once and only the other phone sent a role given, then a role taken quietly; a request sent, talked over and accepted, with exactly one message for each of the asker's phones at the answer and none for a bystander; an address the sender calls dead taken off the account; and a phone signed out of with no connection, shown nothing of the word still sent to it, then taken by the next person who signs in. **Nothing is sent in it and nothing can be:** Cloud Messaging has no emulator, so the functions hand each message to the test's own listener, which keeps it; the phone's address is made up, and Android's notifications are a board that keeps what would be shown. Its phones alone can be told: the other three classes' phones cannot, so that what they count of a phone's requests stays what they ask.
- **`EmulatorLivesTest`** (4), a live with nothing between its phones but the functions and the room's word, the program beside the voice server standing in for itself: set and begun by a reciter, entered by a listener, each given the pass by the name it entered with; five places moved, a break, a hand, a seat, a microphone and its leave taken as he goes on, and the end, each on the other phone by itself; a whole house cut off for longer than the rules' ten seconds, whose phones say that they are returning, and return, the reciter to a break; no beginning without the program, with its own reason; an account deleted from another phone in the middle of a live, with nothing of it left there.
- **`EmulatorScheduleTest`** (5), the schedule from its first press to a reminder, with the real functions deciding: an owner sets a live for the next day and the service works out the same hour; a member sees it at their phone's next asking and asks to be reminded, which is kept under the live with the moment and nothing else, and shows on their other phone and on nobody else's; the clock is moved, and at ten minutes before the hour exactly one word leaves for each of that person's phones and no other, the phone asks the schedule and shows the title over the reciter's name; the minutes pass and nobody is told twice; an hour past its hour the live nobody began is over, exactly one quiet word leaves for each of those phones, the notice is taken down, the row is gone from every schedule and no document of it is left. A cancelled live: the row goes, nothing of it is kept, and its hour comes and goes with no word to anyone. A live changed by its setter and by an owner, refused to a member, with the reciter's zone kept where no phone reads it and "every live" kept with the account only while it is asked for. A live set, begun and ended on one phone, with the functions' own word brought to the other as the messaging service would bring it: its card comes, goes on air and goes there, with nothing else asking, and no word is sent for a break and a play between. And a phone nobody is signed in on: no schedule, and nothing reaches the functions. *Time passes in the emulator alone, and the moments a test waits for stand minutes clear of the rules' own, since this Mac's clock goes on meanwhile.*
- **What a fake shows instead** (`AccountsOnFirebaseTest`, 32; `HouseOnFirebaseTest`, 17; `RequestsOnFirebaseTest`, 10; `ScheduleOnFirebaseTest`, 10, for whom the schedule is for, each request as it leaves the phone, every refusal, each of the nine causes, an answer that is not what it must be, and nothing of one person's schedule shown to the next; `LivesOnFirebaseTest`, 20, for how a phone learns of a change, how often it asks, an older answer that arrives last, a connection missed, lost and returned to, a phone the service let go, and a live that is over; `NoticesOnFirebaseTest`, 20, for when an address is given, given again and taken back, each cause for the choice, a sign-out that does not wait, each word as its notice, and nothing shown that was meant for another; `ScheduleWordTest`, 10, for the word that the schedule moved: when the phone listens and when it stops, a new number, the notices off, in front and behind, words that come together, and a word with nobody signed in; `AccountNoticeBoardTest`, 6, for the channel, the words, the tap and what the phone keeps; `PhoneKeptSessionTest`, 2, for the draft and a file an earlier version wrote; `HttpFunctionsTest`, 9): what no emulator can be made to give: a phone too full, a sheet that fails or is not there, a page left in the middle, a pass that ran out, every one of the nine causes at every step and every request, an answer that is not what it must be, a refusal this app does not know, and each request as it leaves the phone.
- **The function's own tests** (`firebase/functions/emulator`, 112, from outside over plain HTTP, 14 of them the schedule's in `lives.test.ts`, 24 a live's in `onair.test.ts`, 3 its chat's in `chat.test.ts` and 6 the word's that the schedule moved in `moved.test.ts`; and `test/sender.test.ts`, 5, and `test/once-more.test.ts`, 5, with no emulator) hold who is told of what by kind, that a word names nobody and quotes nothing, that an address is one account's and goes at a sign-out, a deletion, a sweep and when the sender calls it dead, and that a message is a data message with no part Android would show by itself. They also hold what the earlier pieces added to `house`: that no riwayah is kept or given; the reading of the requests as an ask, a line's name, and a request begun anew with nothing of the last; each line of the record carries the two people's pictures beside their names, and nobody's for the service itself; and `open`, which any signed-in person asks of themselves.
- **Found by trying:** Firebase Authentication 25.0.0 runs under Robolectric. It cannot be ended and made again inside one process, so "the app closed and opened" is the app's side made anew over the sign-in the library holds; that the library reads its sign-in back from the phone after the process has ended is its own promise and is seen on a real phone. The emulator does not give Firebase's documented error for a deleted sign-in (it gives "an internal error" that names the server's code in its words), so the server's four codes for a sign-in that is over are read there too.

### Only a real phone shows

- Google's own sheet, and that Google lets this app's signature in.
- That the sign-in is still there after the app's process has ended and after the phone restarts.
- What Google's sheet answers on a phone with no Google account, and without Google Play services.
- That a pass an hour old is renewed by itself, and that the real service refuses one it should (the emulator does not: [the emulator's half](../research/accounts-on-firebase-emulator.md)).
- The time a first answer takes from Google's servers.
- The owner's pages over the real service: how long the list, a search and a role take; and that the deployed `house` is the tested one.
- **That a word arrives at all, and how soon:** that the phone is registered by its install's id, that the function may send to it, that a phone at rest is woken, that the notification is seen and heard, and that its tap opens the page. And that the word of a published version (ADR 0049) still arrives now that the phone is registered this way: it is sent to a subject, as before, and nothing here shows that a phone registered by its id still hears a subject. The word that the lives' schedule moved goes to a subject too, not urgent: that it reaches a phone whose screen is on, within a second or two, is seen only there.

### What to try on your phone

For the owner, with the early version that carries this. Each line is one thing to do and what should happen.

1. **Turn on «النسخ المبكرة»** in الإعدادات, and go back to the main page. The chip at the top says «دخول» where it said «حسابي».
2. **Press «دخول», then «تابع بحساب Google».** Google's own sheet appears with your Google accounts. Choose one.
3. **Choose the name people see.** The field starts with your first name from Google. Change it if you like and press «تابع». حسابي now shows your name, the month you joined and an account number of eight digits. Write the number down.
4. **Press «عدّل»** and change the name; then press the circle and choose a picture. Each is kept at once.
5. **Close the app completely** (swipe it away from the recent apps) **and open it again.** You are still signed in: the main page shows your circle, not «دخول».
6. **Restart the phone and open the app.** The same.
7. **Turn off Wi-Fi and mobile data and open حسابي.** Your name and number are still there. Try to change the name: it says «تعذّر الحفظ ، لا اتصال الآن.» Turn the connection back on and press «أعد المحاولة».
8. **Press خروج, then «خروج» in the question.** حسابي is a visitor's again, with the row «دخول».
9. **Sign in again with the same Google account.** No name is asked for: the same name, the same picture and the same number are there.
10. **If your address is on the owners' list:** the tag «مشرف عام» is beside your name, «ما نحفظه عنك» says «لا نعدّ استخدامك ، لأن لك دورًا في البيت.», and «احذف حسابي» is not shown under خروج. If the tag is not there, close the app and open it once more.
11. **«احذف حسابي»,** with a Google account that is not an owner's: sign in, note the number, press «احذف حسابي» under خروج, read the question, press «احذف حسابي». حسابي is a visitor's. Sign in again with the same Google account: a name is asked for again, and the number is a new one.
12. **Turn «النسخ المبكرة» off while signed out.** The chip says «حسابي» again and nothing offers a sign-in.

**As the top owner** (your address is first on the owners' list), with the early version that carries the owner's page. The function `house` as it is deployed today is enough for every step; deployed again with this change it also sends the pictures of the record's people and what is open, neither of which a page draws yet.

13. **Open the app.** If you were signed in before the list named you, you need not sign out: close the app completely and open it, or leave it and come back. حسابي shows the tag «مشرف عام» beside your name.
14. **Open الإعدادات.** A row stands on top, with a shield: «إدارة البيت», «الأدوار ، سجل التغييرات». Press it.
15. **«إدارة البيت»** has two rows. «الحسابات والأدوار» says how many accounts there are («حساب واحد» while you are alone). «سجل التغييرات» says «آخر تغيير اليوم», or the day you first signed in.
16. **Press «سجل التغييرات».** Its first line is yours: «صار المشرف العام الأول: » and your name, with «من قِبل: الخادم» and the day under it. Nobody gave you that role in the app: the service did, from your list.
17. **Press «الحسابات والأدوار».** You are listed, with «مشرف عام», your full name from Google and your address. Press your own row: the page shows your role in a card, with nothing to choose and no «أزل الإشراف العام».

**A role, with a second Google account.** It needs a second phone, or the same phone signed out and in again. The second address must be on Google's list of test users (the step "Keep it in testing" of [the real project](../research/accounts-on-firebase-emulator.md#the-owners-steps)), or Google refuses it.

18. **Sign in with the second account** (steps 1 to 3), choose a name, and write its account number down. It has no tag, and its الإعدادات has no row on top.
19. **On your phone,** open «إدارة البيت», then «الحسابات والأدوار». If the second account is not listed yet, go back and in again: the count says «حسابان» and both are listed.
20. **Type the second account's number** in the field, in either kind of digits: it alone is listed. Clear the field and type its name **whole**, as it was chosen: it is found. Type a part of the name: «لم نجد أحدًا». Type its Google address whole: found; a part of it: nobody.
21. **Press its row, then «قارئ».** A line at the foot says «أُعطي دور القارئ إلى: » and the name, with «تراجع», for five seconds. Let it pass.
22. **Go back to «سجل التغييرات».** The first line is «أُعطي دور القارئ إلى: » and the name, «من قِبل: » and your name, «اليوم» and the hour.
23. **On the second phone,** if it was never asked for notifications nothing has changed yet (the steps for a phone that is told are 34 to 45). Leave the app and come back to it (or close and open it): حسابي shows the tag «قارئ», and «ما نحفظه عنك» says «لا نعدّ استخدامك ، لأن لك دورًا في البيت.» It still has no row on top of الإعدادات: a reciter has no way into «إدارة البيت».
24. **On your phone, press «مشرف أول» on its page.** A question asks first, since the reciter's role goes: «تزيل دور القارئ عن: » and the name; press «أزل دور القارئ». On the second phone, leave and come back: الإعدادات has the row «الأدوار» on top. Press it: a search, with no list. Type your own account number: you are found, with your full name and **no address**, and your row does not open.
25. **On your phone, press «عضو»** on the second account's page. A question asks first: «تزيل دور المشرف الأول عن: » and the name. Press «أزل دور المشرف الأول».
26. **On the second phone, without leaving the app,** search again. The page closes with «ليس لك دور يفتح هذه الصفحة.», and on the way back the row «الأدوار» is gone and so is the tag.
27. **The record on your phone** now has three lines over your own, the newest first. Turn off Wi-Fi and mobile data, close the app completely and open it: «سجل التغييرات» still shows them.

**The request to recite,** once `house` is deployed with it, with the second account of the steps above while it holds no role:

28. **With an account that holds no role, open حسابي.** A row «اطلب أن تتلو» is under your name. Open it, read the page, press «ابدأ الطلب».
29. **Answer two questions, press Back, close the app completely, open it and return to the row.** It says «طلبك أن تتلو», «لم يُرسل بعد», and your two answers are in their fields.
30. **Turn the connection off and type in a field.** Nothing complains: what you write is kept on the phone. Press «أرسل الطلب» once all four are answered: it says «تعذّر إرسال الطلب ، لا اتصال الآن.» Turn the connection on and press «أعد المحاولة»: «أُرسل طلبك».
31. **On the owner's phone, open الإعدادات.** Press «إدارة البيت»: a row «طلبات التلاوة» stands between the accounts and the record, with «طلب واحد ينتظر ردًّا». Open it, then the request: your four answers are there, with the phone's time zone.
32. **Write a line in the conversation from each phone,** then leave the page and return on the other: the line is there. A phone that allows notifications is also told (steps 34 to 45).
33. **«اسحب الطلب»,** then its question: the page is the first one again, and the row says «اطلب أن تتلو».

**A phone is told,** once `account`, `house` and `tick` are deployed with this, with two Google accounts on two phones: yours, an owner's, on the first, and a second account that holds no role on the second. Both phones need Google Play services updated this year. *An emulator will not do for the second phone unless its image has Google Play and a signed-in Google account; and nothing here was seen to arrive anywhere yet.*

34. **On both phones, install this version and open it once.** Nothing asks for notifications.
35. **On the second phone, sign in, open «اطلب أن تتلو», answer the four questions and press «أرسل الطلب».** If the phone does not yet allow the app's notifications, a sheet rises once it is sent: «نخبرك بالرد», «نحتاج إذن التنبيهات لنخبرك حين يُردّ على طلبك ، أو تصلك رسالة فيه.» Press «اسمح», then allow in Android's own question. The page's line now says «يصلك تنبيه بالرد وبكل رسالة جديدة ، وتجدهما هنا.»
36. **On your phone,** if it allows the app's notifications (it does if you allowed them for updates), a notification arrives within a few seconds, with the app open or closed: «طلب تلاوة جديد», «ينتظر ردًّا. اضغط لتفتح طلبات التلاوة.» It names nobody. Press it: «طلبات التلاوة» opens, and Back leads to «إدارة البيت».
37. **If your phone does not allow them,** open الإعدادات: a fifth row, «أخبار حسابك», says «هاتفك لا يسمح بالتنبيه بها». Open it and press «اسمح».
38. **Write a line in the request's conversation on your phone.** On the second phone: «رسالة جديدة في طلبك أن تتلو», «من البيت. اضغط لتقرأها.», with no word of the line. Press it: the request opens with the line in it.
39. **Leave the second phone on the request's page and write another line from yours.** The line appears on the page by itself, and a notification comes too.
40. **Write a line from the second phone.** Your phone: «رسالة جديدة في طلب تلاوة».
41. **Close the app on the second phone completely, then press «اقبل» on yours.** The second phone gets one notification, «قُبل طلبك أن تتلو», «صار لك دور القارئ في البيت. اضغط لتفتح طلبك.», and not a second one for the role. Open the app: the tag «قارئ» is on حسابي without leaving and coming back.
42. **On your phone, give the second account «مشرف» from «الحسابات والأدوار».** The second phone: «صار لك دور المشرف في البيت». Press it: حسابي. **Take the role away:** no notification comes, the one about the role goes, and the tag is gone from حسابي if it is open.
43. **On the second phone, open الإعدادات, «أخبار حسابك», and turn «نبّهني على هذا الهاتف» off.** Its line says «متوقف الآن ، وتشغّله من هنا متى شئت.», and the row of الإعدادات says «التنبيه بها متوقف». Give it a role from your phone: nothing arrives. Turn it on again and give another: it arrives.
44. **Turn the second phone's connection off and press خروج.** It signs out at once. Turn the connection on and give that account a role from your phone: nothing is shown on the second phone.
45. **In Android's own settings, under the app's notifications,** «أخبار حسابك» is a category beside «تحديثات البيت»; turned off there, the page «أخبار حسابك» says the phone does not allow it at the next return to the app.

**A live set and a reminder,** once `account`, `house` and `tick` are deployed with the schedule, with the two accounts of the steps above on two phones: yours, an owner's, on the first; a second account on the second. Both phones allow the app's notifications (steps 35 to 37). *Nothing here was seen on a phone yet.*

46. **On your phone, open ذِكر.** Under the two cards a line stands with a microphone: «لك أن تتلو في البيت», «لم تحدّد بثًا بعد», and the button «بث جديد». Under it, «البث المباشر» with «لا بث الآن».
47. **Press «بث جديد».** A page opens: «ماذا ستقرأ؟» with حزب, جزء, سورة and a value between a minus and a plus; «العنوان»; «الموعد» with three such boxes for the day, the hour and the minute; «يتكرر». A line near the foot says that beginning a live comes with its sound. «حدّد الموعد» cannot be pressed yet.
48. **Type a title** («تلاوة تجربة»), choose سورة and **hold** plus: after a moment the surahs run by themselves, faster the longer you hold, and stop when you lift your finger; go past «سورة الكهف» and press minus, once each, to come back to it. Set the hour **fifteen minutes from now** (the hour's plus and minus move by an hour, the minute's by five), and press «حدّد الموعد». The page closes. ذِكر now says «بثك القادم: اليوم » and the hour, lists the live under «ما حدّدته من بث», and shows it under «البث القادم».
49. **On the second phone, open ذِكر** (if it was open, leave it and come back, or wait a minute). «البث القادم» shows «تلاوة تجربة», «اليوم » with the hour, «بعد ١٥ دقيقة ، القارئ: » and your name. Press «ذكّرني»: the button fills and says «طُلب التذكير», and a card says «نذكّرك بهذا البث», «يصلك تنبيه قبل موعده بقليل ، وآخر حين يبدأ. الاستماع من التطبيق يأتي في إصدار قادم.»
50. **Close the app on the second phone and wait.** Ten minutes before the hour (within a minute after) a notification arrives: its title «تلاوة تجربة», under it «القارئ: » and your name, «موعده بعد قليل. اضغط لتفتح ذِكر.» It names no ayah. Press it: ذِكر opens, and the card says «يبدأ بعد قليل».
51. **Leave it.** No live can be begun yet, so nothing more arrives. An hour after its hour the live is gone from ذِكر on both phones, and the notification, if it was still there, is taken away.
52. **Set another live for tomorrow,** and under «يتكرر» press «أيام محددة»: tomorrow's weekday is chosen already, and pressing its chip does not let it go. Press another weekday, then move the day on by one: the first chip moves with the day, and the one you pressed stays. On the second phone, press «ذكّرني». **On your phone, press the live under «ما حدّدته من بث»:** its page opens as «بثك», with «احفظ التغيير» and «ألغِ هذا البث». Move its hour and press «احفظ التغيير»: both phones show the new hour (the second within a minute, or on returning to the app). Open it again and press «ألغِ هذا البث», then «ألغِ البث» in the question: the live is gone from both phones, and no notification ever comes for it.
53. **Repeat:** set a live with «كل يوم» for a time twelve minutes from now and leave it. The reminder arrives; an hour past its hour the live is gone, and tomorrow's is in its place, at the same hour, with no reminder asked (a reminder is for one time).
54. **Sign out on the second phone and open ذِكر:** nothing of a live is there. A phone nobody is signed in on asks the service nothing.
55. **In «ما نحفظه عنك»** on the second phone, while a reminder is asked for, «عندنا» has the row «تذكيراتك بالبث»; on yours, while a live is set, «ما حدّدته من بث».

**What an owner sets,** once `house` is deployed with it, with the two accounts of the steps above on two phones: yours, an owner's, on the first; a second account on the second. *Nothing here was seen on a phone over the real service yet.*

56. **On your phone, open «إدارة البيت».** It has six rows and «طلبات التلاوة»: «ما هو مفتوح» says «دراسة للجميع», «مواضيع الأسئلة» «٣ مواضيع», «محطات الإذاعة» «محطة واحدة», «سطر الإعلان» «متوقف».
57. **«ما هو مفتوح»:** press «مغلق», read the question, press «تراجع»: nothing changed. Press it again and «أغلق القسم»; then «لأشخاص», which asks nothing. «لا أحد بعد ، اخترهم» opens an empty list; «اختر من الحسابات», find the second account, and turn on «دراسة» under «مفتوح لهذا الحساب». Back on «ما هو مفتوح» it says «شخص واحد ، غيّره». *Nothing shows on the second phone: «دراسة» itself is not built, and the page says so.*
58. **«مواضيع الأسئلة»:** add one with the plus, move it to the first place with the mark at its start, rename it with the pen, and remove it from there after its question.
59. **«سطر الإعلان»:** write a line, turn on «أظهر السطر». On the second phone, leave the app and come back, then open ذِكر: the line stands under the top bar. Turn it off: it goes from the second phone the same way.
60. **«سجل التغييرات»** has a line for each change of «دراسة», with your name, and none for the subjects or the line.
61. **Give the second account a role.** When its app is next opened, a line under the main page's head says «لك الآن دور … في البيت» until «تمّ». Take the role back: «لم يعد لك دور … في البيت». The second account must have been signed in on that phone in this version at least once before: a first sight is told nothing.

If any step does otherwise, the phone's log says which kind of failure it was, with no word of yours in it: `adb logcat -s albayt`.

## The voice

Built 26 December 2026, on Android: the sound of a room, behind an interface of the seam's own, by LiveKit's library in one module, `:core:voice` ([ADR 0058](../adr/0058-the-voice-server-and-its-library.md), [ADR 0059](../adr/0059-on-the-houses-wifi-first-and-the-services-orders-fetched-by-the-mac.md); [the trial](../research/voice-server.md)). Since 27 December 2026 a live's own page joins its room, as the app's third sound ([screens/live.md](screens/live.md), "The sound of a live"). Nothing a published build shows or holds has changed: only a build that is given the voice server's address carries the library ([below](#where-it-is-bound-and-what-each-build-carries)).

### What a caller is given (`Voice`, `:core:realtime`)

Not an area of the service: the voice server is another server, entered with the pass that `VoiceDoor` gives. `Voice` names no library and no address.

| | |
|---|---|
| `state` | Whole, always: **left** (in no room), **joining**, **in**, **reconnecting** (the connection dropped and the phone is on its way back; the room as it last was), **out** (the voice server let the phone go, and why: removed, the room closed, the same person entered elsewhere), **failed** with one of the nine causes |
| `levels` | How loud each voice is now, while somebody looks ([below](#how-loud-each-voice-is)) |
| In a room | This phone's own name there; **who is speaking now**, by the room's own names; **whether this phone has leave to speak**; **whether its microphone is open**; **the state's number**; **the place the Mac hears** (`heard`), as it is written on the reciter ([the wheel](#the-wheel-that-follows-him)) |
| `join(pass)` | Leaves any other room first. Done, refused, or failed with its cause |
| `openMicrophone()`, `closeMicrophone()` | This phone's own microphone |
| `microphoneBeforeARoom` | How loud this phone's microphone is before any room, while somebody looks ([below](#the-microphone-before-a-room)) |
| `onThisNetwork` | Whether the voice server is on the phone's own network, so that the person's leave to reach its devices is needed: a page that joins later asks for it before (the reciter's check) |
| `leave()` | |

- **A person is named as the room names them** (`VoiceName`): the name the pass was made with, from the room and the account (`firebase/functions/src/accounts/token.ts`, `identity`), never the account's id and not the same in two rooms. Who that is to the app is the service's to say with the live's state; the voice does not know.
- **A refusal is not a failure,** as everywhere in the seam. A joining is refused when the voice server does not take the pass (its time passed, or it was taken back: another is asked for), when the phone left before it was done, and when the voice server is on the phone's own network and the person has not let the app reach it ([below](#the-address-and-the-houses-wi-fi)). A microphone is refused when the voice server does not let this phone speak.
- **The causes, never guessed:** no connection is `offline`; a voice server that does not answer is `service`; a room the server does not know is `gone`; a room lost after the phone stopped trying is `lost`; a phone that does not let the sound be held, or a person who does not let the app use the microphone, is `permission`; anything the library says that the code does not know is `unexpected`.
- **It decides nothing about who may enter or speak.** It asks, and the voice server answers (ADR 0058). A phone without leave is refused by the module before the library is asked, so its microphone is never touched; what the server answers to an app that asks anyway is tried from outside (`tooling/voice-trial/voice.test.ts`).
- **A build with no voice** is bound to `NoVoice`: in no room, and every request answered as the app's own fault (`unexpected`), like `NoService`.

### Whose a voice is

The voice names a person as the room does, and the service says who that is: every cut of a live carries, for each person **on its stage**, their name in the live's room (`voices`; `voicesOf` in `firebase/functions/src/accounts/onair.ts`, by the same `identity` the pass is made with). Since 27 December 2026.

- **It says nothing that was not known.** The name is made from the room and the account by a digest, is not the account's id, and is another one in every live. Everyone in the room is told it by the voice server the moment that person enters, with one word more of the reciter, that he is the one, and the live's place, which he carries; and the stage's people, with their faces, are in the same cut already. What is new is only which of the two belong together, and that is what a listener hears: who is speaking.
- **Only the stage's.** Nobody who only listens is named, and nobody whom the cut does not name.
- **A service older than the app says none,** and an app older than the service reads past it. The page then knows what the rules say: while the live is recited, whoever is heard is its reciter.

### How loud each voice is

Since 27 December 2026 (the owner, after the first real live: a listener should see "the voice from who coming from", and a reciter that "his voice is going"). `Voice.levels` gives how loud each voice in the room is now, by the room's own names, from 0 to 1.

- **It is not part of `state`,** and it is measured only while a page collects it: a room nobody looks at costs nothing. Out of a room, and while the connection is dropped, it is empty. It says nothing of who may speak, and it is kept nowhere.
- **Whose.** Every other voice whose sound arrives, and this phone's own microphone **while it is sent**: nothing of it while it is closed, muted, without leave or not taken by the voice server.
- **Read from the sounds themselves,** on Android: each voice's samples as the phone is about to play them, and its own microphone's as the phone gives them, before the library's cleaning. Their root mean square over 40 ms, in decibels: 0 at 50 under the loudest a sample can be, 1 at 10 under it (**proposed**; `loudnessOf`). Nothing of the sound is kept, and nothing of it is changed. LiveKit's own `audioLevel` was not taken: it is the voice server's word of who speaks, which comes about every four tenths of a second, too seldom to follow a voice.
- **Its rate and its delay:** twenty-five times a second, each over the last 40 ms. What is seen is therefore at most 40 ms behind what is handed to the phone's speaker. Measured on an emulator, 27 December 2026: 24 a second, 41 ms apart in the middle and 43 in nineteen of twenty; a voice that began on the Mac was in the levels 70 to 160 ms later, the voice server and the library's own buffer among them.
- **It is given as it was measured, and what draws it smooths it** (`easedVoice` in the design system, inside each of its pieces): nine tenths of the way up in 120 ms, half of the way down in a quarter of a second, so that a long note holds and a breath does not flicker. A change too small to see (under a fortieth) is no change, so a page with no voice in it is not drawn again. What is *decided* from the levels (who speaks in a break) goes by the measured ones: smoothed, a cough lasts as long as a word.
- **A live's pages** read it as `LiveSound.levels`, with this phone's own apart (`own`).

### The microphone before a room

Since 27 December 2026, for the reciter's check (S2, «تكلّم لترى المستوى»). `Voice.microphoneBeforeARoom` gives how loud this phone's microphone is while the phone is in no room, on the same scale and as often as the levels.

- **It is the one time the microphone is open with nothing sent.** The sound is measured on the phone and dropped as it is measured: no library, no server and no hold on the sound is involved, and nothing is kept. The phone shows its person that the microphone is open, and the page says that nothing is sent.
- **Open only while it is collected.** The check collects it while it is in front (not behind another app, nor under the phone's own question) and until «ابدأ البث» is pressed.
- **The microphone is one thing's at a time.** A joining that begins ends it, whoever still looks; and the room's own microphone waits until it has been let go (`RoomVoice`, one lock for both).
- **Taken as the library takes it** on Android: the phone's source for a voice, one channel at 48,000 a second (`PhoneMicrophone`), so that the bar speaks of the microphone the live will have.
- **Null where there is nothing to draw:** no leave, or a microphone the phone does not give or takes away. It never fails, and it decides nothing.
- **Held by** `RoomVoiceTest` (nothing touched before somebody looks or without leave; let go before the room's opens, with a phone that takes 300 ms to let go), `PhoneMicrophoneTest` (its loudness in decibels, and let go when nobody looks and when it is taken away) and `VoiceLiveSoundTest`. **On an emulator with Android 13,** by the phone's own record of its microphone, 27 December 2026: open in the check, closed the moment another app is in front, open again on the way back, closed at «ابدأ البث», and the live's opened 1.9 seconds after that. *Only phones show:* a real voice in the bar, and how soon a real phone lets go.

### The state's number

The voice server carries sound, and one thing more ([the trial](../research/voice-server.md), "How the live's state should travel"): the number of the live's state, as the room's word, written by the service after each change. The module reads the room's word on joining and whenever it changes, and gives it as a number.

- **Only a number is read.** A word that is not a whole number of at most eighteen digits is nothing: whatever else a room's word may one day hold is not handed on.
- **It only rises** while the phone is in the room: a repeated or a late word changes nothing ("order of arrival means nothing").
- **What a phone does with it** is the live's (`Lives`): one that holds a lower number asks the service for its cut ([A live, on Firebase](#a-live-on-firebase)).

### A person the service removed

"At 'play', and whenever a person leaves the stage, [the service] removes each person who held the microphone ... and they come back in with a fresh listener's pass" (ADR 0058). The module says **out, removed** and joins nothing by itself: it has no door. Whoever plays asks the door for a new pass at once, and joins again.

- That may happen with the screen off, where Android lets no app start a foreground service. So **the hold on the sound is kept, as a listener's, for fifteen seconds** after a removal (**proposed**; `RoomVoice.REJOIN_WITHIN`), and a joining within them needs no new start. A person who is not let back in is held no longer than that; one who leaves is let go at once.
- **They are back at once** (28 December 2026). The taking of a leave refuses every pass dated before the next second, so until that day the app waited two seconds before it asked for a new one, and whoever had spoken missed the recitation's first words. Now a listener's pass is [dated past that second](#the-pass-into-the-voice-voicedoor), and nothing is waited for (`VoiceLiveSound`). *Tried* with a real voice server on this Mac, at every eighth of a second: the reciter was heard again 50 to 87 ms after the leave was taken, with the new pass there at once. A phone's asking for its pass comes on top of that.
- **They are back before the play is said,** since the leave is taken first and the live's word follows it. Two things hold for that moment:
  - **The phone opens nothing for being back.** It waits two seconds for the live's word (`OwnSeat`); the [recitation too short to be told of](screens/live.md#when-it-opens) is concluded only after them. *Found by* `LiveSeatJourneyTest` on the day the wait went: the phone took its return for that pause, and was opening the microphone as the recitation began.
  - **A leave given again is taken again.** A changed app could ask to speak between the taking and the play. So a live keeps the number at which each of its people was last given leave (`given`), and a play that finds a later one than it took takes that too, before it is kept and anyone is told. *Held by* `onair.test.ts`.
- **A pass that is refused all the same,** where two clocks are apart or the service is one from before that day, is followed by another a second later, and by one more. The sound stays held meanwhile, and no longer than the fifteen seconds in all.
- A person a moderator removed is refused a new pass by the rules (`voiceRefusal`), and stays out. One made in the moment of the removal, before the rules knew of it, is refused by the voice server for fifty seconds.

### A microphone is what it is said to be

Since 28 December 2026, after the worst fault the live has had. On the walk of everything that comes and goes ([testing/live.md](../testing/live.md), "Coming and going"), a reciter whose network had been gone for five seconds was heard again a second and a half after it was back, while his page said for twenty seconds «جارٍ وصل الصوت ، ولا يُسمع صوتك بعد». A person says other things when they believe that nobody hears them.

**The rule: what a person is told of their microphone and what leaves their phone are one thing, whatever the library does.** `RoomVoice` holds it, the same on every platform:

- **Silence until it is said.** The microphone is opened and sent with nothing of it let through. Once something leaves the phone, the state says that it is open, and only then is the person's voice let through.
- **Shut before it is said to be closed,** by the phone alone, whatever state the connection is in. So is one that is closed while it is still opening: it does not open afterwards.
- **A connection that drops closes it,** and coming back opens nothing. Whoever wants to go on asks again: the reciter's page does so by itself when he is back within the rules' ten seconds ([live-rules.md](live-rules.md#ruled), 2), and for a person of the stage it stays closed until the next pause or their press.
- **What leaves is counted,** and nobody's word is taken for it. Twice a second, from the first microphone a phone opens in a room until it leaves that room, it counts the packets of sound that have left it, on each way it sends by: one way while the microphone is open, and none while it is closed. Where that is not so twice in a row, or cannot be counted while the microphone is open, it is shut, that is said, and the connection is made anew as after a cut ([the way back](#the-way-back)). A phone that only listens counts nothing.

*What it does not see:* a packet that left the phone and never arrived. That the voice server no longer answers is noticed in four to five seconds ([below](#the-android-side-corevoice)), and in one to two where the phone itself says that it has no connection; so a network gone for a single second may be over before anybody is told of it.

**Held by** `RoomVoiceTest`: each fault by its own name, and three hundred stories of sixty steps, the same on every run, over a library that answers late or never, sends by itself, does not stop, drops, says what is not so and cannot be counted, under a person who presses at any moment. In every moment of them nothing of the person is let through unless they are told so, and two seconds after the last step what is said is what leaves. Five ways of breaking the rule in the code were each caught. The page's half, that it says "heard" exactly while the microphone is sent, is `ReciteViewModelTest`'s, for each thing the sound can say of itself, in both states, with a connection and without.

### The way back

Since 28 December 2026 one way for whoever recites and whoever listens, and it is the app's own.

- **A connection that is gone is let go of at once,** the moment it is noticed ([below](#the-android-side-corevoice)), and is never taken up again. The state is "reconnecting", and the sound is held as it was, so the way back needs no screen.
- **The live's sound comes back in by itself** (`VoiceLiveSound`): it asks for a fresh pass and joins, on a connection made anew. A pass of its own each time, since one is good for ten minutes, and is taken back from a reciter who was away.
- **Tried for thirty seconds,** the rules' own time for a phone that lost its live: twice a second while the service is not reached, which costs nobody anything, and every two seconds where it answers and the voice server is not there. One try is waited for five seconds. Nothing of a try is shown: the page says that the phone is returning, and after the thirty seconds why it is not back, with «أعد المحاولة».
- **What only the live can say ends it at once:** that it is over, that the person was removed.
- **A voice server that was stopped and started again is a cut like any other.** It has forgotten its rooms, so until the live's is there again each try finds none. The reciter's phone has it made by asking for its pass ([the room made again](#the-room-made-again)), and the others find it with their next try.

**Why not the library's own.** LiveKit's library takes a lost connection up again by itself (2.32.0). On the walk, what a phone sent on such a connection was heard after 5 seconds, after 12, or not at all, and a listener heard again after 1.4 to 6. And a connection that is closed while the library is agreeing on it with the server can end the app, in native code. That is the moment in which a network comes back.

**So the app does not choose that moment to close one.** It closes a connection in three moments:

- **The phone has no network at all, and nothing came for a second.** Nothing is being agreed then. A network that is back before that second is over is given the whole time, since the library is taking the connection up just then (`Reach`, held by `ReachTest`).
- **The voice server has said nothing for four or five seconds.**
- **The library says that it gives the connection up** and will make another (`RoomEvent.Reconnecting`; in 2.32.0 it says so before it closes its own, and says nothing of one that it takes up again). So this is the start of an agreement and not its middle. The microphone is taken back first and then the room is left, and an answer of the server's could fall between the two. *This moment was not tried by itself yet.*

And where [the count](#a-microphone-is-what-it-is-said-to-be) does not bear out what is said of the microphone, which is any moment.

**It can still happen, and nothing here says that it cannot:** a person may leave the page in that very moment, and a server that is silent for four seconds may answer in the fifth.

- **What was tried** (28 December 2026, an emulator with Android 13): a room closed 0 to 23 ms after the server's word had reached the library, 488 times in all. The app ended four times, in the library's `PeerConnection_nativeAddIceCandidate`, in its statistics, its sound encoder and its network thread. With a wait before the closing until the library's own thread was done, three of 244; with none, one of 244. The wait helped nothing that could be seen, so there is none.
- **The makers know the first of the four:** issue [1090](https://github.com/livekit/client-sdk-android/issues/1090) (`PeerConnectionTransport.setRemoteDescription` goes on after its connection was closed). It was open on that day, with a repair proposed ([1091](https://github.com/livekit/client-sdk-android/pull/1091)) that is in no release.
- **For whoever comes next:** a new release of the library with that repair is taken as soon as it is out, and this same trial is run on it, and the row of cuts of [testing/live.md](../testing/live.md#coming-and-going). The trial is run by hand and not with a change: `./gradlew :core:voice:assembleAndroidDeviceTest`, a voice server of its own (`VOICE_PORT=18880 tooling/voice-trial/server.sh --alone`), and `VOICE_PORT=18880 DEVICE=emulator-5554 TIMES=96 node --experimental-strip-types tooling/voice-trial/module.ts closing`.

### The Android side (`:core:voice`)

The rules (`RoomVoice`) are shared Kotlin over three narrow things, and name no library: one use of the voice library (`VoiceEngine`), what holds the sound with the screen off (`VoiceHold`), and the phone's own leaves. Android answers each; the iPhone will answer the same.

**What LiveKit's library is told, and nothing else** (`VoiceSettings`; each read by `VoiceSettingsTest`):

| Setting | Value | From |
|---|---|---|
| How a voice is sent | The library's `MUSIC_HIGH_QUALITY` bitrate for one channel (96 kbit/s); no silence detection (`dtx` off); redundancy (`red`) on | The owner's hour: with the defaults his voice "feels like old" |
| The library's own cleaning | All on: echo cancelling, noise suppression, automatic gain, the high-pass filter. No other filter | The owner: "let's ship it ass it is ... and we will improve later" |
| The sound's path | The media's, not the call's | The owner's hour |
| The microphone | In a room, opened only while it is sent (`disableAudioPrewarming`): the library would otherwise start it before the server takes it and keep it after | This page's own (**proposed**): a closed microphone is not the phone's to show as in use |
| On entering | Hears whatever the server lets through; sends nothing by itself | "A listener only plays" |
| Address servers | One, of the app's own: the voice server itself | Below |
| The library's log | Off, as it is by default | A pass is never written |
| Connections | Two, one to hear by and one to speak by (`singlePeerConnection` off; the library's default is one for both) | An offer that was never answered ([below](#the-android-side-corevoice)): hearing now hangs on nothing the phone sends |

**The phone asks nobody but the voice server for a way through.** ADR 0058 says the phone "is also handed an empty list of its own, since the library falls back to Google's when a server names none". Read in the library's source for 2.32.0 (`RTCEngine.makeRTCConfig`), **an empty list does not do that**: the library takes the server's list, or Google's two when the server names none, exactly when the app's own list is empty. So the module hands it a list of one, the voice server's own host at the address's port, and with a list of the app's the library reads no other. A phone reaches the voice server directly and needs no answer from an address server; none comes from there. *Read, and seen on the emulator as far as it can be:* the module's connection learned a way out from no address server, and carried its sound over UDP, in four of four runs. *Not measured:* the library, handed an empty list, asking Google's servers; that needs a server that names none and a network watched.

**The service that holds the sound** (`VoiceService`, a foreground service with a notification):

- **"Media playback" for a person who listens; "media playback" and "microphone" while this phone's microphone is open.** The second is asked before the microphone opens, while the app is on screen, and kept for fifteen seconds after it closed (`Held.SpeakerAway`; until 28 December 2026 it was dropped at once): a cut closes it, he goes on when his network is back, and with the screen off Android would not give the kind again. The notification says «تستمع الآن» meanwhile, since «ميكروفونك مفتوح» is said of an open one alone. The owner's phone cut his microphone when the screen went off because the trial's service named playback alone: `RoomVoiceTest` holds the order (the hold names the microphone, then the microphone opens), `VoiceServiceTest` the kinds asked of Android and what the manifest lets be asked, and the build reads the app's merged manifest for both kinds on every `check` (`check…VoiceRules`).
- **A microphone is closed by taking the track back, not by muting it,** so the phone's microphone is let go and the phone stops showing it as in use. A moderator's mute, and leave taken away, do the same from outside.
- **A voice server that no longer answers is noticed in about five seconds** (27 December 2026; `Reach`). The library tries to resume a lost connection for ten seconds and says nothing meanwhile (`RESUME_WINDOW_MS`, 2.32.0): on an emulator, with the voice server stopped for sixteen seconds, the page said «ميكروفونك مفتوح» throughout. So while the microphone is sent, the engine asks the library's own statistics each second whether anything came back on the way it sends by, and after four seconds of nothing says that the connection dropped; it says that it is back with the first answer. The reciter's page is told as soon, through the same state. **Since 28 December 2026 the way a phone hears by is looked at too** (`Ways`), for as long as it is in the room, and five seconds of nothing are said the same way: before, a listener heard silence for eight seconds under a page that said «يقرأ الآن». A minute's break in which nobody spoke was not taken for a lost one. In such a room the phone's own questions are answered every two seconds and a half, so one answer lost on the way would have been five seconds of nothing, and a cut that was none, for everyone who sits through a break. So what the server asks the phone counts too on this way (`ServerIsThere`), and not on the one a phone speaks by, where what matters is that its own sending is answered. Two minutes of a silent room on an emulator (`module.ts silence`): 2.7 seconds at the longest between two answers, 2.1 with the server's questions. **And with no network at all, one second of silence is enough** (`Connections.none`). Only that: a phone also says that it is not connected over a Wi-Fi that reaches no internet, on which the house's own voice server is still heard, and for a second or two after its network is back ([the way back](#the-way-back)).
- **A microphone is open once its sound leaves the phone,** and not when the library says so (27 December 2026). Once, coming back into the room after a play, the library's connection was half made: an offer of its own was never answered, the microphone published after it waited behind that answer, and the page said «ميكروفونك مفتوح» while the voice server had nothing of it, nor the phone anything of the room. It came again in 3 of 38 returns with the Mac busy, all on the library's one connection for both ways; with two there was none in 120 ([voice-server.md](../research/voice-server.md#a-listener-speaks-on-two-sides-27-december-2026)). **And the engine takes nothing on trust:** it looks in the library's statistics for the first packet, four seconds at most. Where none leaves, the microphone is not open, and the phone goes out of the room and comes back in with a fresh pass on a new connection, as after a removal: once, and again only on a later try. *Not known:* why the offer was not answered.
- **Each opening sends a track of its own** (28 December 2026). The library's own way (`setMicrophoneEnabled`) sends one and the same track each time, under one name. A voice server that has not seen the last one end holds a new request by that name until it does, and says nothing ("pending track queued" in its log). A cut swallows that word: so after one, each opening was answered only by the end of the one before it, and the reciter was heard for the twenty seconds that the library waits, and then silenced, however often he tried. Nothing of a former opening is left in the way of a new one now, and a server that does not answer in four seconds is taken for a dead connection.
- **A joining does not ask first whether the phone has a connection** (28 December 2026): Android calls a network good a second or two after it is, and whoever holds a pass has just been answered by the service.
- **The leave to speak is followed by its value,** and not by the library's event (27 December 2026). `Room.connect` answers before the room is connected, and until then the library drops the event (`Room.emitWhenConnected`; read in 2.32.0): a leave given in that moment, as to a person whose pause comes while they are on their way back in, was lost for good.
- **A microphone that was closed stays closed when the connection returns** (27 December 2026). A connection that is lost for longer than ten seconds is made anew by the library, which then publishes again what was published before (`LocalParticipant.prepareForFullReconnect`, `republishTracks`; read in 2.32.0): also a microphone that was closed in between, which it holds aside and which nothing of ours finds published. So the track itself is stopped as it is closed, and the library's word that the microphone is sent (`EngineEvent.MicrophoneSent`) is checked against what was asked: one that nobody asked for, or that was closed since, is taken back at once. Since 28 December 2026 the cut itself closes it, and the library makes no connection anew ([above](#the-way-back)).
- **The notification** is quiet, on the board's own category «التشغيل» (U6), and says «تستمع الآن» or «ميكروفونك مفتوح»; a tap opens the app. The live's own notification (L7: its title, its place, «اكتم الصوت» and «غادر») comes with the live's control outside the app. [design-requests.md](../design-requests.md), "Decided, not asked".
- **The app swiped away leaves the room** (28 December 2026). Until a live could be heard beside the app its page went with the app and left by itself. Now the sound belongs to no page, and Android keeps an app alive while its service stands: it would have played on with nothing in sight to stop it. The service hears that the app was swiped away (`onTaskRemoved`) and says it to the voice (`VoiceHold.swipedAway`), which leaves; whoever plays the live then leaves the live too. It is said also to somebody on their way back into the room, who then stays out of it. Going home, or to another app, is not this, and nor is Back from the main page.
- **Not here:** a speaker who is not the reciter has their microphone closed when the app leaves the front, when the phone is called and when it has no connection ([testing/live.md](../testing/live.md), layer 3). That needs to know who the reciter is, so it is the live's page that does it, since 27 December 2026 ([screens/live.md](screens/live.md), "What closes a microphone").

**What the library adds to the app, and what is taken out** (read on the merged manifest of the `direct` build, 26 December 2026):

| | |
|---|---|
| Added, in a build given a voice server | `RECORD_AUDIO` (the phone asks the person only when they open their microphone, or in the check before their own live); `FOREGROUND_SERVICE_MICROPHONE`; `MODIFY_AUDIO_SETTINGS`; `BLUETOOTH` on Android 11 and older (a headset, to listen); the service `VoiceService` |
| Already there | `INTERNET`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `POST_NOTIFICATIONS` |
| Taken out | `CAMERA`, `FOREGROUND_SERVICE_MEDIA_PROJECTION` and LiveKit's service for sharing the screen, in the module's own manifest. `check…VoiceRules` fails a `direct` build that holds any of the three |
| Only with a voice server on the house's Wi-Fi | `ACCESS_LOCAL_NETWORK`, and plain traffic to that one host ([below](#the-address-and-the-houses-wi-fi)) |

**What is said in the phone's log,** under the app's own tag: the kind of a joining that failed (the error's class and the server's status), the library's reason for a room that ended, that the server is not heard any more, that the library gives a connection up, that a microphone was not taken or nothing of it leaves, and what the count said where it did not bear out what was told of a microphone (`Doubt`): so a network that dropped can be told from a count that was not to be had. Never an error's own words, the address, a name of a room, or a pass.

### Where it is bound, and what each build carries

| Build | Carries | Why |
|---|---|---|
| `direct` (the app handed out as a file), **given `albayt.voiceServer`** | `:core:voice` with LiveKit's library, and the voice bound | It is the only build with a service behind the seam, so the only one that can be given a pass; and the setting is what a voice needs |
| `direct`, given no voice server: **every version for everyone**, and the early ones before 0.21.2 | Nothing of it: no module, no library, no native code, no microphone, no service. Its file holds what `main`'s holds, to within 84 bytes (the seam's own few lines). The voice is `NoVoice`, as before. `check…VoiceRules` fails such a build if it carries the module, LiveKit's library, WebRTC or the library from JitPack, or if its manifest holds the microphone's permission, its kind of service, the camera's, screen sharing's, or the service that holds the sound | The only voice server there is, is the owner's Mac on his own Wi-Fi, which is in no build other people get. And the owner accepted 16 MB, not the 22.8 the library weighs for the two kinds of processor |
| `play` (the store's build) | Nothing of it: no module, no library, no permission. `check…StoreRules` fails a `play` build that holds `:core:voice`, the microphone's two permissions, the camera's, screen sharing's, the local network's, a network configuration, or plain traffic | It has no way in and no service, so the library would be weight that nothing can reach, and the store asks an app to declare a microphone and a foreground service of that kind. It joins when the live opens to everyone |
| The iPhone | Nothing yet | LiveKit's Swift library behind a Swift class in `iosApp/` (ADR 0058): read, not built |

- **How the app carries it or not.** `app/android/build.gradle.kts` reads the setting when the build is made: with it, the `direct` flavour depends on `:core:voice` and compiles `src/voice`, the one file that names `voiceModule`; without it, neither, and `src/noVoice` stands in its place and names nothing of the module. The module itself is always built and tested.
- **The app's size** (the `direct` release, shrunk, unsigned): 10.8 MB with no voice server, 33.6 MB with one, which is 22.8 MB more, where ADR 0058 told the owner of 16 for one kind of processor. [The measurement](../research/voice-server.md#the-module-in-the-app-26-december-2026), and the way back to 16 that the owner agreed to on 27 December 2026: one file for each kind of phone ([ADR 0058](../adr/0058-the-voice-server-and-its-library.md)), built before any published version carries the library.
- **«مصادر النص والصوت» names the library only in a build that holds it** (`VoiceLibrary`, bound with the voice): «صوت البث المباشر», LiveKit and WebRTC with their terms, as the page's last line. The store's build, the iPhone app and every `direct` build with no voice server say nothing of it ([screens/account.md](screens/account.md)).
- **For which processors.** The library's native code is carried for the two kinds phones have (`arm64-v8a`, `armeabi-v7a`). Its code for the two Intel kinds, 31 MB that no phone the app runs on would load, is left out of the app, and on such a device the voice is not bound (**proposed**; `carries`).

### The address, and the house's Wi-Fi

- **The address is a setting of the build,** `albayt.voiceServer` (CLAUDE.md: "the live server's address and keys come from build settings"), given on the command line or in `~/.gradle/gradle.properties` and never in the repository:
  ```bash
  ./gradlew :app:android:installDirectDebug -Palbayt.voiceServer=ws://192.168.1.23:7880
  ```
  It is an address and never a key: one that carries a name and a secret, or a question, is refused, and the build fails on a setting that is no address.
- **Two kinds are taken** (`VoiceAddress`; the build reads it the same way, `VoiceSetting`): over TLS (`wss://`) to any host; plain (`ws://`) **only to a host of the local network**, which is the Mac on the house's Wi-Fi (ADR 0059). A host is of the local network by how it is written: a private, link-local or loopback number, or a name ending `.local` (**proposed**).
- **Plain traffic is allowed to that one host and no other.** For a plain address the build writes a network security configuration into the `direct` app that allows it for the setting's host alone, and names it in the manifest; for any other setting, or none, it writes nothing and the app allows no plain traffic at all, as before. `check…VoiceRules` reads the merged manifest and the configuration of every `direct` build against the setting it was given; `check…StoreRules` holds the `play` build to none of it. `VoiceBuildCheckTest` holds both readings.
- **A version with a plain address is for the earlier place alone** (28 December 2026; ADR 0059, amended). Its small file says `earlyOnly`, and `promote.sh` never makes such a version the newest for everyone. Until that day the task that makes a release's files refused a plain address.
- **It asks the published places for its next version, the earlier one among them,** where alone a version with the voice is. `check…VoiceRules` holds that, and `promote.sh` lets no version without the voice pass its number there ([release.md](../guides/release.md#a-version-with-the-live-of-one-house)).
- **The local network's leave** (Android 17 and later; until 27 December 2026 this said 16, which has no such leave: an app that asks after it there is always told no). It is in the manifest only of a build whose voice server is on the local network. The module asks nothing of the person itself, since it has no screen: a joining without that leave is **refused, with its own reason** (`LocalNetworkNotAllowed`), before anything is sent, because without it the phone drops every packet with no word of why. The screen that joins asks, with one line of why, and joins again. The live's page does, since 27 December 2026 ([screens/live.md](screens/live.md), "The sound of a live"); the question itself is one of the app's own (`rememberLocalNetworkPermission`, `:core:platform`, beside the microphone's), and both leaves are read there for the module too.

### Proven on the emulator, and what only phones show

*With a screen, 27 December 2026:* the live is heard in the app from its own page, through the screen going off and another app in front, until Back ([the numbers](../research/voice-server.md#a-live-heard-in-the-app-27-december-2026); [screens/live.md](screens/live.md), "The sound of a live").

`tooling/voice-trial/module.ts` with `:core:voice`'s own test on a device (`VoiceOnADeviceTest`): the module, asked through `Voice` as the app will ask it, against the voice server on this Mac. The numbers are in [the trial's page](../research/voice-server.md#the-module-in-the-app-26-december-2026). A number from an emulator shows that a thing works; it is never a bar.

- Joins, and hears the reciter's pitch in the sound it decoded, and no other.
- Is refused the microphone without leave, and no microphone of the phone opens.
- With leave given by the service, is heard on the Mac; held then as playback and microphone; cut when the leave is taken, and the phone's microphone let go.
- Removed by the service, says so; its old pass is refused and said as that; a fresh pass brings it back.
- A pass signed by another, a pass past its time, and a room nobody made are each said as what they are.
- Reads the state's number on joining, and a higher one when the service writes it.

*Only phones show:* the sound going on with the screen off through this service on a real phone; a real microphone and a real voice with these settings in the app; a call arriving, a headset pulled; the phone asking for the local network. *Not built:* the iPhone's side; the live's own notification (L7).

## The stand-in

`StandInHouse`: the service standing in for itself, in memory. Screens are built over it before any server exists.

- **It decides nothing.** Every request is handed to the rules of `:core:live` (`decide`, `openLive`, `changeRole`, `decideRequest`, and the account's and the owner's page's rules), so what it refuses is what the service will refuse, for the same reason. What it adds is the keeping the rules leave to the service: who exists, what was written, who asked to be reminded.
- **It is deterministic.** It has no clock and no chance of its own. Time passes when it is told (`pass`), and what is drawn (an account's number) is drawn from a seed. `keepTime` lets time pass by itself, for a developer's build.
- **It starts with people** (`Cast`): one top owner, an owner, two «مشرف أول», two moderators, two reciters and four members, one of whom joined today and hid their email; and two people with no account yet, one of whom the provider names and one it does not.
- **It starts with a schedule:** a live twenty minutes on, one every dawn, and one every Friday that an owner set and recites; and with «دراسة» open for everyone.
- **A reminder is a person's** (since 26 December 2026): kept for who asked, shown on each phone they are signed in on, refused to a visitor by the rules' own word, and sent to each of their phones that is told of their account. A live is changed and cancelled through the rules' `replan`, and a person told that a live is near is sent the quiet word that it is off (`Push.LiveOff`).
- **One live is scripted** (`script`): fourteen steps, from ten minutes before its hour to the end of its kept chat, taken one at a time by people of the cast. Each step is a request to the rules or time passing. A step the rules refuse, because someone at a real phone acted first, is named and not forced.
- **A phone** (`phone(name)`) is the whole seam as one phone has it. Any number of them share the house, so a test is a moderator and a listener at once. A phone can lose its connection and have it back.
- **It can be told to fail,** with each of the nine causes: every request then fails with it, and every schedule says it cannot be known. **It can be told to be slow:** every request waits, and the state under way (signing in, joining, asking for a pass) shows while it does.
- **What the service would send from outside the app** (a reminder, a role given, news of a request) is kept as a list a test reads. None of those types can carry a verse. A phone is sent nothing of an account while its person turned the notices off or the phone does not allow them (`StandInPhone.allowsNotices`, which a test sets as a person would in the phone's settings).

It does not: check that an ayah exists (the rules hold none of the Quran's data), fill the portion of a repeating live that recited a surah or a range, know a reciter's time zone (its reciters live on the service's clock), or guard against a flood of messages.

## The contract

`RealtimeContract` (`:core:testing`): what every implementation of the seam must do, as one suite of 43 named promises. It speaks only the seam's interfaces and the rules of `:core:live`, which are its oracle wherever a refusal is the rules' to give.

- It is a list of promises and not a class of tests, so the module of any implementation runs it in one test of its own, over a house that implementation gives (`ContractWorld`: a phone for each of ten kinds of person, time that can be made to pass, a service that can be made unreachable).
- **A service is built an area at a time,** so each promise names the areas it cannot be checked without (`Area`), and a house says which areas it has something real behind and which causes its service can be made to fail with. A house is held to every promise that needs nothing it does not have (`RealtimeContract.askedOf`); what such a promise says of another area it says only where the house has that area.
- **The stand-in passes all 41** (`StandInContractTest`).
- **Four are of what an owner sets** (since 27 December 2026): one person's switch opens a part for them and for no other, and each change is a line of the record; the question subjects are an owner's to set, two to six, and nothing is written over another's change; the announcement line is an owner's to write, and others are shown it only while it is on; and a live has the question subjects as they are when it begins, and keeps them whatever the owner sets.
- **The schedule's four** (since 26 December 2026, when it became real): a live a reciter sets is on the schedule of everyone who is told of it, and a reminder is its person's, refused to a visitor; a live is set by a reciter or an owner and by nobody else, and not for an hour that has passed; a live that has not begun is changed and cancelled by whoever set it or by an owner, and one nobody began is gone an hour after its hour; and the lives on air come first, which needs a live to be begun. The first three need the session, the account and the schedule; the fourth needs a live.
- **A house's reciters live on the world's own clock:** the contract's plans hold the day and the minute their hour has there, so that a service which works the hour out itself arrives at the same moment.
- **The seam on Firebase passes all 41** (`EmulatorContractTest`, `:core:accounts`), against the emulator suite, by the four causes a real exchange can be made to give (no connection, a connection cut, a service that refuses, a request it calls wrong). Where a promise has a visitor listen, its house says that it tells visitors nothing (below), and is held to that instead: a phone nobody is signed in on is refused, and whoever signs out has left the live.
- **Two things a house says of itself** besides its areas and its causes. Where the contract says a change is another person's "at once", a side of the seam with no listener keeps it at that person's next asking: its test house makes every other phone return to the app after each change, and says so (`EmulatorHouse.Returning`). And a house whose side of the seam asks the service nothing for a phone nobody is signed in on says so (`ContractWorld.tellsVisitors`): such a phone is then held to being told of nothing that is open, where the contract would have it told what is open for everyone.
- Each promise is checked over a house of its own. One that does not hold is named with why, and the others are still checked.
- **The contract has no promise of `Notices` yet.** That area is held by each side's own tests: `NoServiceTest`, `StandInTest` (a phone told only while its person wants it and the phone allows it), `NoticesOnFirebaseTest` and `EmulatorNoticesTest`. *Owed:* its promises as part of the one suite, which needs a house to say whom its service would tell.

Beside it, for the stand-in (`:core:realtime`'s own tests): every state and answer of `NoService`; the stand-in's people, schedule, script, clock, slowness and lost connections; and a walk in which ten phones of every kind ask whatever comes to them, a few hundred times from a seed and over six seeds, while the script runs, with every value every flow gave held to what the documents say can be (never more than nine on the stage, nobody but the reciter heard while reciting, no place outside a running live, no chat text after the end, no phase that cannot follow the one before).

## A role held is never counted

The one rule of this version that is the app's own and not the service's (`RoleHeld`, `:core:domain`): "people who hold a role are never counted" (tracking plan, rule 6). It follows the session. The last answer is kept on the phone, beside the usage switch's own kept "off" and apart from the person's database, and the counting starts from it, so a person who holds a role is not counted before the service has answered, with no connection, or after the app was closed (the map's point 22, **proposed** there and taken). A role lost starts the counting again only once that is kept, and only with the person's own switch on. One word is kept for it, that a role is held, and not which. Beside it, for the main page's line of a role given or taken (H1e; `RoleNews`, since 27 December 2026), the phone keeps the role its person was last told of, with the account's id: [screens/main-page.md](screens/main-page.md), "A role given or taken". Over the real side of the seam it reads the same session: a person the service's list names an owner, or whom an owner gives a role, is said to hold one from the moment their phone learns of it and from the first moment of every start after, with no connection too (`HouseOnFirebaseTest`, and against the emulator `EmulatorHouseTest`).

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
12. **A reminder is refused for a live that has begun.** *Since 26 December 2026 the rule is `:core:live`'s own (`reminderRefusal`), with: a reminder is a signed-in person's.*
13. **A phone follows one live at a time,** and beginning a live is entering it.
14. **Deleting an account in a live** leaves its phone listening as a visitor, as signing out does.
15. **A feature may depend on the seam** and on `:core:live`, and on nothing else of the service (`modules.md`).
16. **How often a phone in a live says that it is there,** and after what silence it has dropped ([What it costs, and how late](#a-live-on-firebase)); and that how a live ended is kept ten minutes after it.

## Left for the pieces that follow

- ~~The real service behind the seam, with the providers' own sign-in (the map's version 6).~~ Built for the session, the account, the owner's page and the request to recite, on Android, with Google's sign-in ([The Android side](#the-android-side-the-session-the-account-and-the-owners-page-on-firebase)). The live and the pass into its voice are built too (27 December 2026). Left: Apple; the iPhone's side; a listener, if a change must arrive within a second and the room's word does not do it; and what a phone nobody is signed in on may ask (what is open for everyone, the schedule), which ADR 0057 leaves at nothing. The schedule and the live's reminders are built ([The schedule, on Firebase](#the-schedule-on-firebase)).
- `signed_in` and the three `open_` properties as the session and the parts say them, which the tracking plan's owner reads first. ~~The last answer about what is open, kept for a phone with no connection.~~ Kept, by the Android side.
- ~~«ما نحفظه عنك»: the word kept on the phone that a role is held joins what that page lists.~~ Done with حسابي signed in (A9): a person who holds a role reads it under the line that stands in the switch's place ([screens/account.md](screens/account.md)). It is written from the first sign-in of a person who holds a role.
- أسئلتي and «رأيك»: no interface here names them yet; each joins with its page (version 7). ~~The announcement line.~~ Built with O8.
- ~~The request to recite over `RecitingRequests`.~~ Built (26 December 2026; [screens/account.md](screens/account.md), "The request to recite"), over the stand-in and over the real service on Android. It gave the seam three things: `served`, `refresh`, and a line that names its side and not its writer. Left: its room, with the voice; a listener. The push is built ([A phone is told](#a-phone-is-told)).
- ~~The owner's page over `House`.~~ Its first part is built (26 December 2026; [screens/account.md](screens/account.md), "«إدارة البيت»"): the accounts, a person's role and the record, and bound to the real service on Android the same day ([The owner's page](#the-owners-page)), which added one word to the seam: a line of the record that the service itself wrote. What it showed the seam lacks is in the map's points 54 to 56: the list of everyone comes whole, nothing tells a «مشرف أول» of a role changed elsewhere, and one person is asked for through the search. ~~Opening and closing a part (`setPart`) has no screen yet.~~ Built, 27 December 2026, with the subjects and the announcement line ([screens/account.md](screens/account.md), "What an owner sets").
- ~~The schedule's screens.~~ Built over the stand-in (26 December 2026): ذِكر's live part, «مواعيد البث» and the main page's row on air. ~~Left: the schedule for real, the push itself, setting a live from the app (S1).~~ Built the same day ([The schedule, on Firebase](#the-schedule-on-firebase); [screens/dhikr.md](screens/dhikr.md)). The reciter's own page, which begins a live and ends it, is built (27 December 2026; [screens/live.md](screens/live.md), "The reciter's page"). Left: "tell me of every live" as a switch; a schedule for a phone nobody is signed in on.
- ~~The voice.~~ Built behind `Voice`, on Android ([The voice](#the-voice)); a live's two pages join it, the reciter's asking for the microphone (27 December 2026). Left: which way a published build is to carry the library, which is the owner's to choose ([the sizes](../research/voice-server.md#the-module-in-the-app-26-december-2026)); the live's control outside the app (L7), with the one notification; the iPhone's side. ~~A speaker's microphone closed when the app leaves the screen.~~ Built with the hand (27 December 2026).
