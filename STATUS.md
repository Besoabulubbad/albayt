# Where the work stands

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/face/ayah-009-105-dark.webp">
  <img src="docs/face/ayah-009-105.webp" alt="سورة التوبة ، الآية ١٠٥">
</picture>

**Updated 27 December 2026.** What is being done now, the path from here to the finish in order, and what is waited on. It changes with every version ([the working rhythm](docs/guides/working-rhythm.md)), so it is never more than one version behind. What each stage must prove is in [the plan](docs/plan.md).

## At a glance

A piece is one version of a stage's map, whole and checked. "Under way" is built in part.

| Part | Pieces done | Left |
|---|---|---|
| The main page, the theme, every size of screen, the app's own update | all | Small things, under "Owed" |
| القمر | 8 of 8 | Nothing |
| The Mushaf, search and listening ([map](docs/specs/stage-2-map.md)) | 12 of 15 | The advanced search's own page; what the search offers when nothing is found; choosing the ayah for «استمع حتى» |
| المرجعيات and «دراسة» ([map](docs/specs/stage-3-map.md)) | 3 of 11, 1 under way | The list of the collections, and all of «دراسة»: words and roots, a root's places, «المتشابهة», notes inside it, «الدراسة مباشرة», its lock |
| ذِكر and the radio ([map](docs/specs/stage-4-map.md)) | 11 of 14 | More stations, the iPhone's player, and the proof of two phones side by side |
| The live, accounts and roles ([map](docs/specs/stage-5-map.md)) | 9 of 18, 3 under way | The chat, the moderators, the rest of an account, the iPhone's side, tracking, the proof |
| Outside the app: widgets, shortcuts, notifications | not started | All of it |
| The stores and real hosting | begun | The first upload waits for the list under "Waiting on" |

## Now

| | |
|---|---|
| Published for everyone | 0.19.1, on 27 December 2026 |
| Published to early versions | 0.20.0, on 27 December 2026 |
| Being built | The live: its chat, from both sides; and what happens to it when a network, an app or a person comes and goes |
| Tried, and waiting for its place in the order | An engine that follows the reciter by itself ([ADR 0060](docs/adr/0060-the-recitation-followed-by-tilawa-on-the-mac.md), proposed) |

**What 0.20.0 brings**

- **A page has its whole room from its first frame.** Every page ended above the phone's keyboard, so a result opened from the search was drawn small and then jumped to its size. Only a page with a field in it ends there now ([shell.md](docs/specs/screens/shell.md), "The keyboard").
- **The reader come back to is at the page that was left.** Going to another page of the app and back could show the page it was first opened at.
- **A phone that is told of a version asks for it by its own name** (ADR 0049, amended). The word reached a phone at once, but GitHub's address of the newest version changes at different moments in different places. Going to 0.20.0, the line came two and three seconds after the word on two phones; going to 0.19.1, one of them had waited ninety-two.
- **The page of a live** rolls with the finger, keeps the screen lit while it is followed, and never moves its ayah for a notice. It has no sound in a published version.

**Found with it, and mended since.** On Android 17 the system may stop an app a second time as it replaces it. That throws away the screen it had just opened again, and also its word to the new version that it was updated. The app then stays closed and says nothing. The next version sees for itself that it was just updated, and brings up its notice.

**In builds for one house, and in no published version:** a live from its beginning to its end, between phones on one network. The reciter has a level before the live, a microphone that fills with the voice and closes with a press, and a word when no sound goes out. Whoever listens sees the voice, follows ayah by ayah, and is told when the microphone is closed. The first was held on 27 December 2026 ([what it showed](docs/research/voice-server.md#the-first-real-live-27-december-2026)).

**Next version:** nobody is called an owner: the role is «المشرف العام» (ADR 0040, as amended). An app that stayed closed after its update says so. On an unfolded phone the Mushaf's page keeps the shape it was printed in. A keyboard no longer turns the page by itself, and a search that worked is never said to have failed.

**Earlier versions:** [CHANGELOG.md](CHANGELOG.md) holds what each brought, back to the first, and the dated list of what was done.

## The path to the finish

In order, as it was set on 27 December 2026. A step is done when what stands at its end can be seen. Two steps overlap only where different hands can work without waiting for each other.

### 1. The live, whole, inside one house (now)

| | What a person gets | State |
|---|---|---|
| 1.1 | Before a live: a level that shows the microphone is heard, a word when no sound goes out, how many listen | Done, in the builds for one house |
| 1.2 | The voice that is seen, as pieces every later page uses | Done, in the builds for one house |
| 1.3 | Raise a hand and speak in the break, one of nine with the reciter; accepted or declined; everyone silenced the moment the recitation goes on, and heard again at the next pause | Done, in the builds for one house; used on two phones |
| 1.4 | Questions about an ayah, which the reciter sees by ayah, with no name | Done, in the builds for one house |
| 1.5 | **The chat,** which the reciter opens and closes, with «بلّغ» and «احجب», and «المحجوبون» in حسابي | Being built, for the reciter and for whoever listens |
| 1.6 | **Coming and going:** a network lost and back, the app closed and opened, a page left and returned to, on both sides; a live that begins shows on an open page at once | Being walked and mended |
| 1.7 | The moderators: who joins, who is muted or taken down, the messages and the reports, a nudge to the reciter, the ayah moved by hand | After 1.5 |
| 1.8 | **The recitation followed by itself.** The app hears the reciter and moves the ayah. Its trial is done: over a whole recitation of the Quran and hours of six other reciters it never jumped to an ayah that was not being recited, and was never wrong for longer than 2.8 seconds, for a mark that comes about a second later ([its result](docs/research/verse-tracking.md)). Until it is switched on the place is moved by hand | After 1.7. *Waits for* two answers of ADR 0060, and for our own reciters: ten to fifteen minutes from one of them first |
| 1.9 | Listening from ذِكر without entering, a live that goes on while the rest of the app is used, its control outside the app; a call, a headset pulled, on real phones | After 1.8 |

*Done when* a live of an hour, each role taken by somebody, ends with nothing to mend. No published version has a live until then.

### 2. What was kept for after it

- **The private room,** where a person who asked to recite is heard before they are answered.
- **The iPhone, level with Android:** sign-in with Apple, a live with its voice, the radio in the background, the moon's reminders, the usage counts, the pictures of the two newer shapes of screen, then TestFlight. The shared code builds for it today and is checked weekly. *Waits for* an Apple developer account and an iPhone to hold.

### 3. Outside the app, and the stores

Widgets, shortcuts and the last notifications (stage 6); more radio stations; the store build, its pages and its testers; the checks on GitHub on again; the release checklist of [the plan](docs/plan.md). *Waits for* the list below.

### 4. قُرآن and «دراسة», whole

| | What a person gets | Waits for |
|---|---|---|
| 4.1 | **What is kept cannot be lost in silence:** a full phone, a damaged file or a newer one is said plainly, and nothing kept is dropped ([errors.md](docs/specs/errors.md), version 6) | Nothing. Engineering would do this one earlier: until it is done, a phone with no room or a damaged file can lose notes without a word |
| 4.2 | Every sound that fails says why, and goes on by itself when the connection returns (the same page, version 3) | Nothing |
| 4.3 | The last three pieces of the Mushaf, search and listening, and the list of the collections, each of their pages saying the cause of its failure (versions 4 and 5) | Nothing |
| 4.4 | «دراسة»: an ayah's words and roots, a root's places, the ayahs close to it, notes in place | An answer on the licence of the roots' source |

*Done when* the exits of stages 2 and 3 in [the plan](docs/plan.md) are met.

### Agreed, and not placed yet: the live, for people outside the house

The stores (step 3) can go out without it, with everything else the app has.

| | What | Waits for |
|---|---|---|
| a | Reached from outside the house, over an encrypted address | The choice of where the voice server stands |
| b | One app file for each kind of phone, so the voice does not make the download heavy (ADR 0058) | a |
| c | Proven: nine who speak and fifty who listen for an hour, then two rehearsals in a row with nothing new to mend | People for the rehearsals |
| d | Offered to early versions, then to everyone | The word of the general supervisor |

## Owed

Small things a version left behind. Each is taken up with the next change to its page, and all are paid before the stores.

- **By hand on a real phone:** the page change felt with the back gesture; a sleep timer run to its end with the screen off; a moon's reminder arriving days after it was set, and after a restart; the compass against a known direction; «إدارة البيت» and «بث جديد» read through on the real service.
- **With a screen reader:** the Moon pages, the two pages with large drawings, «ما نحفظه عنك» and the line about counting.
- **Shapes of screen:** the app turned on its side on a device, with a camera cut-out and the keyboard; a real tablet; a top bar that scrolls away on a short screen; pictures on a phone on its side of the pages that have none.
- **Usage counts:** what leaves the phone read on the network; a crash report seen arriving with no words in it; `permission_answer` and `screen_state` on the pages that do not send them yet; the events of a live.
- **The iPhone:** its new pages looked at (two of them have no pictures there), and everything step 2 lists.
- **The causes of a failure** in the Moon, the update and حسابي ([errors.md](docs/specs/errors.md), versions 7 to 9).
- **What was paid** is in [CHANGELOG.md](CHANGELOG.md), "Owed and paid".

## Waiting on

What engineering cannot do alone. The most pressing first.

| What | What is recommended | What waits for it |
|---|---|---|
| **Written leave for the word data** (roots, forms), the page's layout and its fonts, from those who keep them | One letter to each, now: the search by root rests on it | The study of an ayah (4.4), and the stores |
| **A recitation to test on:** ten to fifteen minutes from one of our own reciters, on the phone, as it is held in a live | It stays on one machine and is never uploaded. What to recite is written ([verse-tracking.md](docs/research/verse-tracking.md), part 6) | 1.8 |
| **Where the voice server stands** for people outside the house | After step 1, with its cost laid out | The live for people outside the house |
| **Testers for Google Play:** at least twelve, once the account is verified | People with an Android phone and a Google account | The closed test, before a public release |
| **A domain, or none** | Before the first upload: the app's id can never change after it | The first store upload |
| **A lawyer's reading** of ADR 0039's risks, ADR 0053's contributor terms, `USING.md` and the privacy pages | One reading for all of them | The first store upload |
| **An Apple developer account,** and an iPhone to test on | When step 1 is near its end | The iPhone (step 2) |

What the design leaves open is decided by engineering and written in [design-requests.md](docs/design-requests.md), "Decided, not asked".

## What is true of the app today

- **Handed out** as a file for Android from [the releases](https://github.com/Besoabulubbad/albayt/releases): 0.19.1 for everyone, 0.20.0 for early versions. It updates itself. The iPhone app is built and not handed out.
- **With no account:** the Mushaf, the search, listening, downloads, the shelf, the radio and the moon. **With one,** in early versions while Google's sign-in is on trial: a name and a picture, the lives' schedule and its reminders, asking to become a reciter; and «إدارة البيت» for those who run it.
- **No published version has a live in it.** One runs today between phones in one house, with builds made for that house and a voice server on a machine in it (ADR 0059).
- **What is sent:** anonymous counts of what is used, on until the person turns them off, and never for a person who holds a role ([the tracking plan](docs/analytics/tracking-plan.md)).
- **The checks on GitHub are off until the stores.** Every change is checked on the developer's machine before it is merged, and every version is tried on an emulator before it is offered.
