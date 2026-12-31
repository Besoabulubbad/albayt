# Where the work stands

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/face/ayah-009-105-dark.webp">
  <img src="docs/face/ayah-009-105.webp" alt="سورة التوبة ، الآية ١٠٥">
</picture>

**Updated 31 December 2026.** What is being done now, the path from here to the finish in order, and what is waited on. It changes with every version ([the working rhythm](docs/guides/working-rhythm.md)), so it is never more than one version behind. What each stage must prove is in [the plan](docs/plan.md).

## At a glance

A piece is one version of a stage's map, whole and checked. "Under way" is built in part.

| Part | Pieces done | Left |
|---|---|---|
| The main page, the theme, every size of screen, the app's own update | all | Small things, under "Owed" |
| القمر | 8 of 8 | Nothing |
| The Mushaf, search and listening ([map](docs/specs/stage-2-map.md)) | 12 of 15 | The advanced search's own page; what the search offers when nothing is found; choosing the ayah for «استمع حتى» |
| المرجعيات and «دراسة» ([map](docs/specs/stage-3-map.md)) | 3 of 11, 1 under way | The list of the collections, and all of «دراسة»: words and roots, a root's places, «المتشابهة», notes inside it, «الدراسة مباشرة», its lock |
| ذِكر and the radio ([map](docs/specs/stage-4-map.md)) | 11 of 14 | More stations, the iPhone's player, and the proof of two phones side by side |
| The live, accounts and roles ([map](docs/specs/stage-5-map.md)) | 11 of 18, 3 under way | The moderators, the rest of an account, the iPhone's side, what the tracking still owes, the proof |
| Outside the app: widgets, shortcuts, notifications | not started | All of it |
| The stores and real hosting | begun | Google Play's closed test, then the list under "Waiting on"; the server; the iPhone's store |

## Now

| | |
|---|---|
| Published for everyone | 0.19.1, on 27 December 2026 |
| Published to early versions | 0.25.1, on 31 December 2026 |
| Being prepared | What the designer's answers still ask: the switch for the update's notification, what a screen reader is told on the Mushaf page, the reader's bars at large text, and the Moon's words. What the trial of «تلاوة اليوم» left owed: its alarm on a phone that restarted and was not unlocked. Then the live's moderators. The closed test on Google Play, below, waits for the general supervisor's word since 29 December 2026 |

**What 0.25.1 brings** (for early versions; 0.25.0 is left free for a version for everyone)

The designer's answers to round 5 came on 30 December 2026 ([ADR 0063](docs/adr/0063-design-v10-rounds-4-and-5.md)): everything built that month without a drawing was drawn, and this version is those drawings built.

- **«تلاوة اليوم» as drawn** ([its page](docs/specs/screens/daily-reading.md)). The card on ذِكر says the hizb in hand and the next recitation. The first opening shows the three recitations with their times and one «ابدأ». The day has a ring of page marks around the hizb. The Mushaf has the reading's own two bars and closes when a hizb is finished, with «أتممت الحزب ٣» and «اقرأ من الحزب ٤ الآن». The times are a page of their own, «أوقات التلاوة», also reached from الإعدادات; a recitation's time is set on the phone's own clock. The alarm's page is always dark, with the sun against the horizon.
- **The chat of a live as drawn** ([the live's page](docs/specs/screens/live.md), "The chat"). A long press on a message opens its menu, one sheet with the message at its head and «ردّ» first and alone; the ⋮ opens the same. What a message answers is one box inside it, with the answered person's picture, and the same box stands over the field while a person answers. A press on it leads to the answered message, which is marked for a moment. A name is chosen from a short list over the field. The chat says once how a message is answered, and tells one who writes too fast to slow down, with their words back in the field.
- **The live's page as drawn.** «في البث» says what is recited as a row, then who is on the stage, three by three, and how many listen at its foot. A connection that is cut is said on the tint for as long as it lasts, and no longer covers the hand and the question; the return is the dark line over the foot, for the reciter too, whose bar keeps its state and its clock in sight. The ring and the bars of a voice rise at once and fall gently.
- **The recited verse keeps its place through a cut** (the general supervisor's rule of 30 December 2026). The drawing puts the cut's line under the bar and moves the page down; while the live is recited the line has the stage's strip's room instead, and nothing moves.
- **The main page** has its two doors a little above the middle, in the thumb's reach.
- **The app's icon and the opening mark** are redrawn inside Android's safe circle.
- **Left to the general supervisor, and built as the designer chose until they say otherwise:** the ⋮ kept beside the long press; «لم يعجبني» counted only for those who run the live; one hizb to a recitation, with «اقرأ من الحزب ٤ الآن»; no line tying the hizb to the live; the page named «أوقات التلاوة»; all three recitations beginning as a notification; the alarm's page always dark; the main page's doors above the middle.
- **Where the app keeps its own:** «الصباح» is twenty minutes after sunrise, the Mushaf's light page is the cream chosen on 30 December 2026, and a notification is heard.
- **Not tried on a real phone yet,** and the iPhone's pictures wait for the weekly run.

**In early versions, for phones in one house:** a live from its beginning to its end, between phones on one network.

- **The reciter** has a level before the live, a microphone that fills with the voice and closes with a press, and a word when no sound goes out. In a break up to eight others are let on to speak, what was asked about each ayah is answered, and a chat is opened and closed.
- **Whoever listens** sees the voice, follows ayah by ayah, raises a hand, asks about an ayah, writes in the chat, reports and blocks, and is told who runs the live. They may listen while they use the rest of the app.
- **When a network, an app or a person goes and comes back,** the live goes on. The phone finds its own way back within a second or so of its network, the live waits ten minutes for its reciter, and a person is told that they are heard exactly while they are.

The first was held on 27 December 2026 ([what it showed](docs/research/voice-server.md#the-first-real-live-27-december-2026)).

**Earlier versions:** [CHANGELOG.md](CHANGELOG.md) holds what each brought, back to the first, and the dated list of what was done.

## The path to the finish

In order, as it was set on 27 December 2026. A step is done when what stands at its end can be seen. Two steps overlap only where different hands can work without waiting for each other.

### Beside the steps: the closed test on Google Play

**Set aside the same day, by the same word** ("I'll postpone store for sometime. I want to do more things is the app"): what was prepared stays ready, and nothing is sent to the store until the general supervisor says so. Begun 29 December 2026, by the owner's word ([ADR 0061](docs/adr/0061-google-play-first-as-a-closed-test-without-the-live.md), [how it is done](docs/guides/google-play.md)). Google opens the app to everyone only after at least twelve people used it for fourteen days in a row. So the test runs while the work below goes on, with what everyone has today: no live, and no sign-in.

| | What | State |
|---|---|---|
| a | The store's version, its page in Arabic and in English, its pictures, the answers to Google's forms | Ready to be sent |
| b | The app made in the store, with its id for good and a copy of the key that signs it | The id is settled: `app.albayt`. Making the app there is next, by the general supervisor's own hand |
| c | Twelve people or more, for fourteen days | To be asked, once the link is ready |
| d | What they report is mended, and 4.1 below with it | With the test |
| e | A lawyer's reading, and the answers to the two letters | Before it opens to everyone |

### 1. The live, whole, inside one house (now)

| | What a person gets | State |
|---|---|---|
| 1.1 | Before a live: a level that shows the microphone is heard, a word when no sound goes out, how many listen | Done, in early versions |
| 1.2 | The voice that is seen, as pieces every later page uses | Done, in early versions |
| 1.3 | Raise a hand and speak in the break, one of nine with the reciter; accepted or declined; everyone silenced the moment the recitation goes on, and heard again at the next pause | Done, in early versions; used on two phones |
| 1.4 | Questions about an ayah, which the reciter sees by ayah, with no name | Done, in early versions |
| 1.5 | The chat, which the reciter opens and closes, with «بلّغ» and «احجب», and «المحجوبون» in الإعدادات; an answer to a message, a person named, «أعجبني» and «لم يعجبني» | Done, in early versions; the last four wait for the service to be deployed |
| 1.6 | **Coming and going:** a network lost and back, the app closed and opened, a page left and returned to, on both sides; a live that begins shows on an open page at once | Built, and walked on an emulator ([what was tried](docs/testing/live.md#coming-and-going)); two real phones are next |
| 1.7 | The moderators: who joins, who is muted or taken down, the messages and the reports, a nudge to the reciter, the ayah moved by hand | Being built |
| 1.8 | **The recitation followed by itself.** The program beside the voice server hears the reciter and moves the ayah on every phone. Over a whole recitation of the Quran and hours of six other reciters it never jumped to an ayah that was not being recited, and was never wrong for longer than 2.8 seconds ([its result](docs/research/verse-tracking.md)). With a teacher who recites quickly, in a speaking voice, and stops to explain, it showed no wrong ayah, and only 27 of the 67 in the longer passages: there it stands still often, and a press moves it on | In early versions, for the owner's own lives. *Next:* the quick, spoken recitation, by what those lives show. For everyone it *waits for* two answers of ADR 0060, and for our own reciters: ten to fifteen minutes from one of them first |
| 1.9 | Listening from ذِكر without entering, a live that goes on while the rest of the app is used; its control outside the app; a call, a headset pulled, on real phones | The first two done, in early versions. The rest after 1.7 |

*Done when* a live of an hour, each role taken by somebody, ends with nothing to mend. No version for everyone has a live until then.

### 2. What was kept for after it

- **The private room,** where a person who asked to recite is heard before they are answered.
- **The iPhone, level with Android:** sign-in with Apple, a live with its voice, the radio in the background, the moon's reminders, the usage counts, the pictures of the two newer shapes of screen, then TestFlight. The shared code builds for it today and is checked weekly. *Waits for* an Apple developer account and an iPhone to hold.

### 3. Outside the app, and the stores

Widgets, shortcuts and the last notifications (stage 6); more radio stations; Google Play for everyone, after its test; GitHub's checks on every pull request; the release checklist of [the plan](docs/plan.md). *Waits for* the list below.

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
- **«تلاوة اليوم»:** after a restart of the phone its alarms are set again only when the phone is first unlocked, so a phone that restarted in the night and stayed locked does not ring at dawn; the alarm heard and seen on a real phone, by hand; the alarm and the notification on the iPhone; the alarm's sound rising over twenty seconds; «ابدأ من حزب آخر» through the index of أحزاب.
- **From the designer's answers** ([design-requests.md](docs/design-requests.md), the list at its top): round 4's points 6 to 10, and the small answers under "Decided, not asked".
- **The iPhone:** everything step 2 lists.
- **The causes of a failure** in the Moon, the update and حسابي ([errors.md](docs/specs/errors.md), versions 7 to 9).
- **What was paid** is in [CHANGELOG.md](CHANGELOG.md), "Owed and paid".

## Waiting on

What engineering cannot do alone. The most pressing first.

| What | What is recommended | What waits for it |
|---|---|---|
| **Written leave for the word data** (roots, forms), the page's layout and its fonts, from those who keep them | One letter to each, now: the search by root rests on it | The study of an ayah (4.4), and the stores |
| **A recitation to test on:** ten to fifteen minutes from one of our own reciters, on the phone, as it is held in a live | It stays on one machine and is never uploaded. What to recite is written ([verse-tracking.md](docs/research/verse-tracking.md), part 6) | 1.8 |
| **Where the voice server stands** for people outside the house | After step 1, with its cost laid out | The live for people outside the house |
| **Testers for Google Play:** at least twelve, for fourteen days in a row | Fifteen to twenty people with an Android phone and a Google account, since some leave | The app open to everyone there |
| **The app made in Google's console,** with a sealed copy of the key that signs it, and the file sent | In the [guide's](docs/guides/google-play.md) order; only the account's owner can | The closed test |
| **Whether the store's account is a trader's,** answered in Google's console by 1 February 2027 | A legal answer, so the account owner's alone. Google's page says a non-commercial activity is unlikely to be one | The app staying in the store |
| **A lawyer's reading** of ADR 0039's risks, ADR 0053's contributor terms, `USING.md` and the privacy pages | One reading for all of them, while the test runs | The app open to everyone in a store |
| **An Apple developer account,** and an iPhone to test on | When step 1 is near its end | The iPhone (step 2) |

What the design leaves open is decided by engineering and written in [design-requests.md](docs/design-requests.md), "Decided, not asked".

## What is true of the app today

- **Handed out** as a file for Android from [the releases](https://github.com/Besoabulubbad/albayt/releases): 0.19.1 for everyone, 0.22.1 for early versions. It updates itself. The iPhone app is built and not handed out.
- **With no account:** the Mushaf, the search, listening, downloads, the shelf, the radio and the moon. **With one,** in early versions while Google's sign-in is on trial: a name and a picture, the lives' schedule and its reminders, asking to become a reciter; and «إدارة البيت» for those who run it.
- **Only the early versions have a live in them,** since 0.21.2. It is heard between phones in one house, by a voice server on a machine in it (ADR 0059). No version for everyone has one.
- **What is sent:** anonymous counts of what is used, on until the person turns them off, and never for a person who holds a role ([the tracking plan](docs/analytics/tracking-plan.md)).
- **Every change is checked on the developer's machine** before it is merged, and every version is tried on an emulator before it is offered. GitHub runs the same check by itself every Sunday; at each pull request it does so from the stores on.
