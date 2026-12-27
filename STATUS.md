# Where the work stands

**Updated 27 December 2026.** This page says what is being done now, the path from here to the finish in order, and what is waited on. It is changed with every version ([the working rhythm](docs/guides/working-rhythm.md)), so it is never more than one version behind. What each stage must prove is in [the plan](docs/plan.md).

البيت is being built to its final version, design v10: قُرآن as a place to read and research, ذِكر with a Quran radio and one live room, the moon and حسابي, for Android and iPhone together.

## At a glance

A piece is one version of a stage's map, whole and checked. "Under way" is built in part.

| Part | Pieces done | Left |
|---|---|---|
| The main page, the theme, every size of screen, the app's own update | all | Small things, under "Owed" |
| القمر | 8 of 8 | Nothing |
| The Mushaf, search and listening ([map](docs/specs/stage-2-map.md)) | 12 of 15 | The advanced search's own page; what the search offers when nothing is found; choosing the ayah for «استمع حتى» |
| المرجعيات and «دراسة» ([map](docs/specs/stage-3-map.md)) | 3 of 11, 1 under way | The list of the collections, and all of «دراسة»: words and roots, a root's places, «المتشابهة», notes inside it, «الدراسة مباشرة», its lock |
| ذِكر and the radio ([map](docs/specs/stage-4-map.md)) | 11 of 14 | More stations, the iPhone's player, and the proof of two phones side by side |
| The live, accounts and roles ([map](docs/specs/stage-5-map.md)) | 8 of 18, 3 under way | The hand, the chat, the moderator, the rest of an account, the iPhone's side, tracking, the proof |
| Outside the app: widgets, shortcuts, notifications | not started | All of it |
| The stores and real hosting | begun | The first upload waits for the list under "Waiting on" |

## Now

**Version 0.20.0 is the newest early version** (27 December 2026; the owner, of the day's fixes outside the live: "cool push them"). Four mends, three of them his own findings:

- **The keyboard never squeezes a page that is not written on** (the owner: "I found the shrinking poroblem whuiile moviong between screens in quran search. the keyboard squeeze it. if it's not open it's so msooth."). Every page ended above the keyboard, so a result pressed with the keyboard up opened the Mushaf small, and it jumped to its size when the keyboard was gone. Now a page has its whole room from its first frame, and only one that holds a field ends above the keyboard ([shell.md](docs/specs/screens/shell.md), "The keyboard").
- **The reader come back to is at the page that was left.** Going to another page of the app and back could show the page the reader was first opened at.
- **A published version is offered at once** (ADR 0049, amended). The word reached the owner's phone with 0.19.1 and the line came 92 seconds later, because GitHub's address of "the newest version" was still the old one where he is. The phone now asks for the version by its own name. Felt from the update after this one.
- **The page of a live** that a signed-in person can open rolls with the finger, keeps the screen lit while it is followed, and never moves the ayah for a notice. It has no sound in a published version.

**The live itself is in no published version, and it is what the day was for.** On the owner's two phones, with builds made for his house: his microphone is a quiet line that fills with his voice and closes with a press; who listens sees the voice move in the ring and the bars, and is told when the microphone is closed; the wheel rolls with the finger. He tried it as 0.19.4: "I love it". Next, by his word: the hand and speaking in the break, questions about an ayah, the chat, the moderator.

**Version 0.19.1 is the newest version for everyone** (27 December 2026; the owner: "yes let's send the new version when we are done"; 0.19.0 was tried and not offered, 0.19.1 holds it all). Before it was offered it updated itself on both of his phones: the one with Android 17 was open again by itself in three tenths of a second; the one with Android 16 stayed closed, its notice came 1.7 seconds later, and a press on it opened the app. One grave fault mended, an update that brings the app back, and what an owner sets:

- **A page of the Quran could be drawn in letters of no verse.** A person who read, searched from the page, and came back found the pages they had read in the phone's own font; so did one who read on for some thirty pages and turned back. The page fonts are kept ready for the newest pages only, and the file of an older page was deleted while a page still drew with it. It is in every version from 0.13.0 on. It was found on 27 December while the live's page was being mended, and the owner had met it: "I seen a page like that, in the app in other places, like searching and jumping to other verses." The steps are kept as a drive (`tooling/flows/long-sitting.yaml`): on 0.18.0 every page is wrong, on this version every page is right. Now a font that was given out stays for as long as the app runs, and a page whose font cannot be read is never drawn with its codes ([reader.md](docs/specs/screens/reader.md), "The page's letters"; [testing/quran.md](docs/testing/quran.md)).
- **After its update the app comes back, or says how** (the owner, of his two phones: "one of them close the app the other dose not. it's unpredictabhle"). Android ends every app it updates; Android 17 opens it again, and 10 to 16 leave it closed. There the notice that the update is done now comes up over the screen, without a sound, and the app says before it closes which of the two it will be. On Android 8 and 9 it opens itself. **A phone on Android 9 could never update itself** (every file was refused); from this version it can, after one update by hand.
- **What an owner sets** (0.18.0 had only the accounts and the record): what is open and for whom, with a switch for each person; the subjects a question is asked under; the announcement line, shown at the top of ذِكر to whoever is signed in; the stations; and the record's lines of parts. A role given or taken is said on the main page until «تمّ».
- **A disabled button says its words to a screen reader,** in every page: it did not.

**Behind it, in the project's Firebase** (27 December, with the owner's yes to the first four): the rule for the voice's program, its three secrets, the functions `voicePass` and `voiceProgram`, the leave to sign; and `account`, `house` and `tick` deployed again. No published version uses the voice's.

**Not verified, and only phones can:** the owner's new pages on the real service; and what 0.18.0 lists below.

**The first real live was held on 27 December,** between two of the owner's phones on his Wi-Fi, from «ابدأ البث» to its end, with a build made for his house: "voice was amazing, not late fast" ([what it showed](docs/research/voice-server.md#the-first-real-live-27-december-2026)). No published version has a live in it yet. What he asked for after it was built the same day (0.20.0, above).

Everyone was on 0.14.1 until 27 December 2026, so 0.19.1 brings them everything since, the live excepted: no published version has one.


**Earlier versions and stages:** [CHANGELOG.md](CHANGELOG.md) holds what each version brought, back to the first, and the dated list of what was done. This page keeps only the newest version.

## The path to the finish

In the owner's order (27 December 2026: "1 ,4 ,5 ,6 and 2 in the end. go on.", of the list engineering had proposed). A step is done when what stands at its end can be seen. Two steps overlap only where different hands can work without waiting for each other.

### 1. The live, whole, inside one house (now)

| | What a person gets | State |
|---|---|---|
| 1.1 | Before a live: a level that shows the microphone is heard, a word when no sound goes out, how many listen | Built, being checked |
| 1.2 | The voice that is seen, as pieces every later page uses | Being built |
| 1.3 | **Raise a hand and speak** in the break; the reciter accepts or declines; everyone is silenced the moment the recitation goes on | Next |
| 1.4 | Questions about an ayah, which the reciter sees by ayah, with no name | After 1.3 |
| 1.5 | The chat, with «بلّغ» and «احجب», and «المحجوبون» in حسابي | After 1.4 |
| 1.6 | The moderator; and the private room where a person who asked to recite is heard | After 1.5 |
| 1.7 | Listening from ذِكر without entering, a live that goes on while the rest of the app is used, its control outside the app; a call, a headset pulled, on real phones | After 1.6 |

*Done when* a live of an hour with the owner's people, each role taken by somebody, ends with nothing to mend. Until then the recitation is followed by hand, and no published version has a live.

### 2. The recitation followed by itself

The app hears the reciter and moves the ayah. Its trial has begun beside step 1: the engine may be used (an open licence, and nothing leaves the machine once its counts are off), and its words are ours in 6,235 of 6,236 ayahs. What is left is how often it is right, over recitations we are allowed to test on: the Quran Foundation's files are not among them, by its own terms. It is switched on only if it meets the bars of [verse-tracking.md](docs/testing/verse-tracking.md). Until then the place is moved by hand. *Waits for* our own reciters: first ten to fifteen minutes from one of them, later a hizb each.

### 3. The iPhone, level with Android

Sign-in with Apple, a live with its voice, the radio in the background, the moon's reminders, the usage counts, the pictures of the two newer shapes of screen, then TestFlight. The shared code builds for it today and is checked weekly. *Waits for* an Apple developer account and an iPhone to hold.

### 4. Outside the app, and the stores

Widgets, shortcuts and the last notifications (stage 6); more radio stations; the store build, its pages and its testers; the checks on GitHub on again; the release checklist of [the plan](docs/plan.md). *Waits for* the list below.

### 5. قُرآن and «دراسة», whole

| | What a person gets | Waits for |
|---|---|---|
| 5.1 | **What is kept cannot be lost in silence:** a full phone, a damaged file or a newer one is said plainly, and nothing kept is dropped ([errors.md](docs/specs/errors.md), version 6) | Nothing. Engineering would do this one earlier: until it is done, a phone with no room or a damaged file can lose notes without a word |
| 5.2 | Every sound that fails says why, and goes on by itself when the connection returns (the same page, version 3) | Nothing |
| 5.3 | The last three pieces of the Mushaf, search and listening, and the list of the collections, each of their pages saying the cause of its failure (versions 4 and 5) | Nothing |
| 5.4 | «دراسة»: an ayah's words and roots, a root's places, the ayahs close to it, notes in place | An answer on the licence of the roots' source |

*Done when* the exits of stages 2 and 3 in [the plan](docs/plan.md) are met.

### Where the owner has not said yet: the live, for everyone

He agreed that it comes, "later" (27 December). The stores (step 4) can go out without it, with everything else the app has.

| | What | Waits for |
|---|---|---|
| a | Reached from outside the house, over an encrypted address | The owner's choice of where the voice server stands |
| b | One app file for each kind of phone, so the voice does not make the download heavy (ADR 0058) | a |
| c | Proven: nine who speak and fifty who listen for an hour, then two rehearsals in a row with nothing new to mend | People for the rehearsals |
| d | Offered to early versions, then to everyone | The owner's word |

## Owed

Small things a version left behind. Each is taken up with the next change to its page, and all are paid before the stores.

- **By hand on a real phone:** the page change felt with the back gesture; a sleep timer run to its end with the screen off; a moon's reminder arriving days after it was set, and after a restart; the compass against a known direction; the owner's pages and «بث جديد» read through on the real service.
- **After an update** (in 0.19.1; [what it does](docs/specs/screens/shell.md)): the line that says, before the app closes, whether this phone opens it again, and whether the notice of the Samsung with Android 16 comes down over the screen by itself. To be seen on the owner's phones going to 0.20.0.
- **With a screen reader:** the Moon pages, the two pages with large drawings, «ما نحفظه عنك» and the line about counting.
- **Shapes of screen:** the app turned on its side on a device, with a camera cut-out and the keyboard; a real tablet; a top bar that scrolls away on a short screen; pictures on a phone on its side of the pages that have none.
- **Usage counts:** what leaves the phone read on the network; a crash report seen arriving with no words in it; `permission_answer` and `screen_state` on the pages that do not send them yet; the events of a live.
- **The iPhone:** its new pages looked at (two of them have no pictures there), and everything step 3 lists.
- **The causes of a failure** in the Moon, the update and حسابي ([errors.md](docs/specs/errors.md), versions 7 to 9).
- **What was paid** is in [CHANGELOG.md](CHANGELOG.md), "Owed and paid".

## Waiting on

**The owner.** The most pressing first. Each line has what engineering would do.

| What is yours | What engineering recommends | What waits for it |
|---|---|---|
| **Copy the folder `albayt-signing`** (in your Mac's home folder) to a place that survives the Mac | Today. Without it no installed app can ever be updated again | Nothing waits; everything is lost if the Mac is |
| **A recitation to test on:** your own, 10 to 15 minutes, recorded on your phone as you hold it in a live; later three or four reciters, a hizb each | Your own first. It stays on your Mac and is never uploaded | Step 2 |
| **Where the voice server stands for people outside your house** | After step 1, with what it costs laid out | The live for people outside your house |
| **The roots' licence:** ask the source, or accept another one | Ask first; the study of an ayah's words rests on it | 5.4 |
| **Google Play:** at least 12 testers once the account is verified | Friends with an Android phone and a Google account | The closed test, before a public release |
| **A domain, or none** | Decide before the first upload: the app's id `app.albayt` can never change after it | The first store upload |
| **A lawyer reads** ADR 0039's risks, ADR 0053's contributor terms and `USING.md`, and the privacy pages | One reading for all of them | The first store upload |
| **An Apple developer account,** and an iPhone to test on | When step 2 is near its end | Step 3 |
| **Which version goes to everyone, and when** | 0.19.1 went on 27 December by your word. The newest tried one, about once a week | The promotion only |
| On GitHub: Settings → Emails → "Keep my email addresses private" | So merges stop showing a real mailbox | Nothing |
| The key file made on 24 December can be deleted in the Firebase console (Project settings, Service accounts) | It is not needed any more | Nothing |

**The design.** What it leaves open is decided by engineering and written in [design-requests.md](docs/design-requests.md), "Decided, not asked".

## Done

[CHANGELOG.md](CHANGELOG.md) holds what each version brought, back to the first, and the dated list of what was done.

## What is true of the app today

- **Handed out:** version 0.19.1 for everyone and 0.20.0 for early versions, as a file for Android from [the releases](https://github.com/Besoabulubbad/albayt/releases). It updates itself. The iPhone app is built and not handed out.
- **With no account:** the Mushaf, the search, listening, downloads, the shelf, the radio and the moon. **With one,** on early versions while Google's sign-in is on trial: a name and a picture, the lives' schedule and its reminders, asking to become a reciter; and «إدارة البيت» for owners.
- **No published version has a live in it.** A live runs today between phones in one house, with builds made for that house and a voice server on the owner's Mac (ADR 0059).
- **What is sent:** anonymous counts of what is used, on until the person turns them off, and never for a person who holds a role ([the tracking plan](docs/analytics/tracking-plan.md)).
- **The checks on GitHub are off until the stores.** Every change is checked on the developer's machine before it is merged, and every version is tried on an emulator before it is offered.
