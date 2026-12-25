# Plan

How **البيت** goes from what is built today to its final version (design v10, [ADR 0036](adr/0036-design-v10-final.md)). After this version only small changes are expected, so each stage ends in a finished, tested part, not a draft. A stage is done when its **exit** can be seen in the repository: a passing test, a measured number, a recorded check. The gates are in [testing/README.md](testing/README.md).

## What this product is

A calm, non-profit, source-available app built around the Quran. Arabic first, the Quran its only source. Android and iPhone from one codebase.

- **قُرآن:** the printed Mushaf as a place to read and research: index, search, the page, listening, study, and the person's own shelf.
- **ذِكر:** a Quran radio, and one live room where a reciter reads, listeners follow the verses, and breaks hold questions and talk.
- **القمر** and **حسابي**.
- **Not in it:** a feed, public posts, private messages, points, streaks.

## Decisions this plan rests on

| Area | Decision | ADR |
|---|---|---|
| Product and scope | Design v10 with the owner's rulings and the designer's answers: four places (two of them on the main page since 25 December 2026: قُرآن and ذِكر), no tab bar, listening stays, every verse in its printed shape | [0036](adr/0036-design-v10-final.md), [0038](adr/0038-design-v10-answers.md), [0042](adr/0042-design-v10-final-package.md) |
| Every size of screen and text | From 320 dp wide, a column of 560 at most, a short form under 480 dp of height, text from 100% to 200%, tap targets of 48 that never share | [0042](adr/0042-design-v10-final-package.md), [the designer's test report](../design/v10/TEST-REPORT.md) |
| How we build | The documents are the source of truth; built at its finest; accuracy and performance have measured bars. Small versions, often: each kind of check has its rhythm, by change, by version and by week | [CLAUDE.md](../CLAUDE.md), [testing/README.md](testing/README.md), [0043](adr/0043-the-working-rhythm.md), [the working rhythm](guides/working-rhythm.md) |
| Identity | «البيت», and `albayt` in code; a test keeps earlier names out | [0037](adr/0037-one-name-albayt.md) |
| The Mushaf | مصحف المدينة 1405H only; its page fonts downloaded once; Digital Khatt as the fallback | [0033](adr/0033-one-printing-1405.md), [0013](adr/0013-mushaf-fonts-download.md), [0004](adr/0004-quran-assets-in-repo.md) |
| Search and study | Search proven on the whole Quran; roots, forms, related verses, collections | [0012](adr/0012-study-engine.md), [0015](adr/0015-bundled-quran-database.md) |
| Listening | علي جابر through the Quran Foundation API, QUL timings, Media3 and AVPlayer, downloads, our own speed change | [0007](adr/0007-recitation-audio-quran-foundation.md), [0024](adr/0024-recitation-playback-media3.md), [0025](adr/0025-recitation-timings-from-qul.md), [0034](adr/0034-recitation-downloads.md), [0035](adr/0035-voice-at-other-speeds.md) |
| The radio | One station per reciter; what a station plays now is worked out on the phone, from a table in the app and the clock, and every phone joins that moment. Nothing is stored and no service runs | [0031](adr/0031-v9-main-page-radio-moon.md), [0052](adr/0052-the-radio-place-is-worked-out-from-a-schedule-and-the-clock.md) |
| The live | Voice only; the voice server on the owner's MacBook for now; accounts, roles, the schedule and the live's reminders in Firebase, sign-in by Google and Apple; a person can ask to become a reciter; tracking by hand first; the chat on the reciter's switch | [0036](adr/0036-design-v10-final.md), [0038](adr/0038-design-v10-answers.md), [0054](adr/0054-accounts-roles-and-live-reminders-on-firebase.md); one ADR to come for the voice server and one for tracking (stage 5) |
| Privacy and usage data | Usage counts and crash reports from an allow-list, on until the person turns one switch off, never for a person who holds a role; no recordings of lives; chat deleted when a live ends | [0039](adr/0039-usage-data-v10.md), [the tracking plan](analytics/tracking-plan.md) |
| Roles and access | Five levels, from the top owner to a member; owners are named on the server; a «مشرف أول» gives the moderator and reciter roles; a part of the app can be closed, open for chosen people, or open for everyone | [0040](adr/0040-roles-and-access.md), [0041](adr/0041-round-2-and-the-apps-own-update.md) |
| Handing the app out | A signed file with its whole update cycle (notice, download, check, install, required updates), published from GitHub, from right after the main page | [0010](adr/0010-self-updating-apk.md), [0041](adr/0041-round-2-and-the-apps-own-update.md) |
| Licence | PolyForm Strict 1.0.0: read and run for a non-commercial purpose; any other use with the project's word | [0053](adr/0053-the-work-serves-its-community-and-is-used-with-our-word.md) |
| Architecture | Layers and features, Arabic first and ready for English | [0011](adr/0011-architecture-from-sojourn.md), [0014](adr/0014-language-ready.md) |

## Where we are

| Part | State |
|---|---|
| The Quran engine: text, layout, search proven on all 6,236 ayahs, roots and forms, related verses, collections storage | Done |
| The reader: printed 1405H pages, selection and the ayah bar, reading settings, font downloads | Done in the old look |
| Search: simple and advanced, quick open | Done in the old look |
| Listening: play an ayah or a selection, the lit ayah, speed, repeat, offline downloads with a notification | Done |
| Astronomy: the moon, the sun, the city list | Done, without screens |
| The theme and components | On the v10 tokens in both themes; the shared pieces follow the board, the pieces only قُرآن uses are redrawn in stage 2 |
| Navigation | One history with the main page at its bottom, no tabs, and the dock for the recitation |
| The radio, the live, حسابي, widgets | Not started |
| One name and one toolchain | Done: `albayt` everywhere (ADR 0037); Kotlin 2.5.0, Compose Multiplatform 1.13.0, Gradle 9.9.4, AGP 9.5.3 |
| Checks on GitHub | Off while the app is built; restored in stage 7 |

## The stages

Android and iPhone move together: a stage is done on both. Inside a stage the work goes out in small versions, and the iPhone side is checked weekly (ADR 0043).

### 0. A clean start

1. **One identity.** Done. The app, the repository and the code are «البيت» and `albayt` (ADR 0037), and a test fails on an earlier name.
2. **One toolchain.** Done. The Gradle, Kotlin and Compose versions pass the full gate.
3. **One structure.** Done. The twelve empty modules are gone, the module list says what each remaining module owns ([architecture/modules.md](architecture/modules.md)), and a test keeps the build and the list in step. The dependency check is strict in every module.
4. **Test foundations.** Done for what can be built now: the speed tests' module with the cold start measured, and the scripted flows with their runner. The two-device setup for a reciter and a listener is built with the live's first trial (stage 5).
   - *Exit, met on 23 December 2026:* the build fails on a module the list does not name or that holds no code; the dependency check is strict for every module; the full gate passes.

### 1. The theme and the main page

- Tokens of v10 in both themes; the shared pieces (top bar, rows, sheets, buttons); the lit-door icon, splash and notification icon. Done.
- One history with the main page at its root; no tab bar; one dock for whichever sound is playing, at the bottom of the main page and of the sound's own place (ADR 0051, 25 December 2026; until then, of every screen). Done.
- The main page (H1, H1c). Done. H1b, the row that is on air, is drawn and waits for the live (stage 5). Since 25 December 2026 it has two places, قُرآن and ذِكر ([what was decided](specs/screens.md)).
- The theme follows the final package: every size by its name in the token file, the pressed and focused states, the corners (ADR 0042). Done.
- The Moon page, in full (H4 to H10, with the city H4b and the reminders H4c): tonight, the month night by night, the next crescent, where the moon is now, the moon with the sun, why it changes, notable moments. Always dark. The head of the main page names the month. Built after stage 1b, so the app to hand out comes right after the main page (owner, 2026-12-23).
   - The engine gains what these pages need: the paths of the sun and the moon through a day and a night, the star group each is in, the bright star nearest the moon, the nightly delay of moonrise, the week of the autumn full moon. Done on 24 December 2026, each number held to published tables; what each page takes from it, what is open, and a cut into eight versions are in [the map of the Moon pages](specs/moon-pages-map.md).
- The rules for sizes on what is built: the main page's short form (Z1), the 560 column, sheets at most nine tenths of the screen. The screenshot sizes gain a phone on its side and the column. Done on 24 December 2026 ([what was decided](specs/screens.md)); a top bar that scrolls away on a short screen is left.
- The files of the designs before v10 leave the tree, with the code of what v10 ended. Done on 24 December 2026.
   - The rules v10 keeps from them (the Quran's text among other words, direction, copy, accessibility, motion) are in [guides/copy-and-accessibility.md](guides/copy-and-accessibility.md), which also says what each of the old files' names means now.
   - What left of the code: the daily reading's saved place and the time with the Quran with their use cases, «مكية» and «مدنية», the doors line in the ayah's sheet, and the icons that no screen uses and v10 does not list (29 names of `AppIcon`, 30 drawings). The reader's own database keeps the column and the table they used.
   - What stays: `design/data`, the content that came with those designs and is still shipped. The Quran database build reads it there.
   - *Exit:* the generator reads `design/v10/tokens.json`; every component's screenshots are re-recorded and reviewed in both themes; a navigation test reaches every built screen and Back walks out the way it came in; the v8 design files leave the tree (they left on 24 December 2026).

### 1b. An app to hand out, with its whole update cycle

Right after the main page, so the owner and a tester follow every later stage on a real phone (owner, 2026-12-23; ADR 0041). Nothing of the cycle waits for a later version.

- **Publishing:** a signed build of the `direct` flavour, made by a release workflow on GitHub from a version tag, with a small file beside it that says the version, the app file's checksum and the lowest version still allowed. The signing key lives only in GitHub's secrets, and the owner keeps a copy offline.
- **Learning of an update:** when the app opens, by a check in the background about twice a day, and by hand from a row in الإعدادات.
- **Telling the person:** the line on the main page (U1); one notification that changes in place while the file downloads, when it is ready and when it stops (U6); and the row in الإعدادات with its six states (U7, U8).
- **Downloading and checking:** in the background with its progress (U2); the file's checksum and its signer are checked before anything is offered (U5).
- **Installing:** through Android's installer, with the sheet before its question the first time (U3).
- **A required update:** a full screen that locks the app until it is updated (U4), set when a version is published.
- **Usage counts,** on by default, with the switch that turns them off, the pages that lead to it (A3, A8, A9), the line that tells people, and the Firebase side ([the tracking plan](analytics/tracking-plan.md)). They come in the version after the first, so registering the app with Firebase does not hold the first file; nothing is counted in the first version (ADR 0042).
- A short page for a tester: how to install the first time.

Built so far: the cycle inside the app (learning of a version at open and in the background, the line on the main page, the notification's first state, the download that resumes, the checks, the install, the required update), with its tests. حسابي, الإعدادات with the update's row and its six states, «عن البيت» and the sources are built. The version from the tag, the signing key, the release workflow and the tester's page are built ([the release guide](guides/release.md)). Version 0.1.0 was published on 23 December 2026 through the workflow, after its trial on the emulator. The notification's other states (U6) came with 0.1.6 and 0.1.7. Usage counts came with 0.7.0, on Android (ADR 0048): the line, the page with its switch, and Firebase behind them; the function that deletes an install's counts is written and waits to be deployed. Left: the push.

Found on the owner's phone with the first update (23 December 2026), and planned with the same version or the one after:

- **A push when a version is published** (owner, 23 December). The release sends a push to every phone. A phone that gets it asks for the small file at once and tells the person with the notification; the line is on the main page when they open the app. Nobody has to open the app or wait for the check that runs twice a day, which stays as the net under it. It needs Firebase in the app, as usage counts do (ADR 0005, ADR 0010).
- **The notification has to be allowed before it can show.** From Android 13 an app's notifications are off until the person allows them, and nothing in the app asks yet, so the owner's phone showed none. The app asks once, with the sheet before Android's question (X1), at a moment that fits; where that is, is asked of the designer (requests, round 4).
- **After the install the app stayed closed** on the owner's phone (a Samsung), though the emulator's Android 17 opened it again. The person is told that the update is done, with a notification that opens the app.
   - *Exit:* on the emulator, an installed version finds the next one in each of the three ways and updates itself, end to end; a file with a wrong checksum or another signer is refused; a version below the lowest allowed shows only the update, also offline and after a restart; a cut download resumes; nothing is sent once the usage switch is off, and turning it off forgets the phone (tests for each); and once by hand on the owner's phone.

From then on the work goes out in versions, often, each holding what belongs together (ADR 0043 as amended by the owner on 24 December, [the working rhythm](guides/working-rhythm.md)).

- **Two paces of versions** (owner, 24 December 2026; ADR 0043). Every update costs a person a few taps, so not everyone gets every version. A switch in الإعدادات, «النسخ المبكرة», off unless turned on, makes the app ask a second, earlier place. Every tried version goes there; about once a week the newest of them becomes the newest for everyone. Version 0.1.2 brought it (24 December 2026).

### 2. قُرآن

What is built and what is left, frame by frame, with a proposed cut into small versions: [the map of stage 2](specs/stage-2-map.md) (a working paper; this plan wins where they differ).

- The index (Q1, Q1b) and search (Q6, Q6b, Q6c) as a compact flat list, each ayah in its printed shape at the sizes of the answers file.
- Advanced search as built, in the new look, with «طابق التشكيل» as its last row (Q7).
- The reader (Q2, Q3, Q3b, Q3c, Q3d, Q5): «قراءة» and «دراسة», the floating ayah bar and «المزيد», hiding the bars, the page's colour, reading settings.
- Listening (Q4, Q4b): the player bar as redrawn after the designer's tests (a caption line with close at its end, then five controls of 48 each around play; one row from 420 dp of width; ADR 0051), the lit ayah, «استمع حتى», the sleep timer, the dock outside the page.
- **The printed shape outside the page,** by the four rules measured with the real fonts (ADR 0042): the gap between words, the line height, page 1 at 4/3 (page 2 measured first), and the end-of-verse mark kept with its last word.
- **The player says that it is loading** (owner, 2026-12-23): from the tap on «استمع» until the first sound, the player bar and the dock show that the recitation is being fetched, so a slow connection never looks like a dead button. The same holds for the radio (stage 4) and the live (stage 5).
- «التنزيلات» (Q10, Q10b), reached from the index's menu and from reading settings.
   - *Exit:* the search proofs pass with 0 problems ([testing/search.md](testing/search.md)); results appear within 150 ms of the last key with the printed shapes; the page check passes on all 604 pages; the search and reader journeys pass; on a slow connection the player shows that it is loading until the sound starts (a test with a held connection); the screenshots of the answers file's point 2 are sent to the designer.

### 3. «دراسة» and المرجعيات

- Study of an ayah (Q8): its words with their roots, the verses like it, the person's notes.
- The shelf (Q1c, Q9): bookmarks, notes and collections, on the device.
- «الموضوعات» stays hidden until a source is named.
- «دراسة» sits behind the access list of ADR 0040: open for everyone until the owner closes it, and shown with a lock when closed (Q8L).
   - *Exit:* notes, bookmarks and collections survive an app update, a restart and a killed process (tests); every root shown is found by the search (proof).

### 4. ذِكر and the radio

- The ذِكر page (W2c) with the daily reading's card as a placeholder; the notification question before the first reminder (X1).
- The radio (R1, R2, R3): the dial, stations, the sleep timer, the notification and the lock screen. Its player shows that it is loading until the sound starts, as in قُرآن (owner, 2026-12-23).
- What is on air is worked out on the phone (ADR [0052](adr/0052-the-radio-place-is-worked-out-from-a-schedule-and-the-clock.md), which replaces "read from Firebase"): a table in the app, made at build time from the reciter's timings, the one moment the loop began, and the phone's clock, corrected by the time of the `recitation` function's answers. Nothing is stored and no service runs.
   - *Exit:* two phones with their clocks set apart play the same moment, within 2 seconds, measured; the radio keeps playing in the background, yields to a recitation or a live, plays with no connection from downloaded surahs, and says so when the surah on air is not on the phone and cannot be fetched.

### 5. The live

The heart of this version, built in this order so that each step works before the next depends on it.

1. **Three short trials,** each ending in a written result in `docs/research/` and an ADR:
   - Tilawa: its words against ours, its accuracy on real recitation, and where it should listen: on the reciter's phone (its cost on a real device) or on the server (its accuracy on the sound as listeners receive it).
   - The voice server on the MacBook with two phones, then nine speakers and simulated listeners.
   - The small service: accounts, roles, the schedule, questions, the way in to the voice server.
2. **The live's rules as shared code:** the state, the events and who may do what in each state, tested without a server.
3. **حسابي and sign-in** (A1 to A9): the account, the questions, settings, «رأيك» and its panel, «قواعد البيت», the blocked list.
   - **Profile pictures** (A1c, A1d): one of 36 drawn for the app, kept with the account by its id; the letter until a person chooses.
   - **The name people see** (A4b), chosen right after sign-in, and the account number.
   - **The owner's page** (O1 to O8; ADR 0040, ADR 0041): accounts and their search, giving and taking away roles on five levels, the record of changes, opening a part of the app for chosen people or for everyone, the question subjects, the radio's stations and the announcement line.
4. **The listener** (L screens), with tracking moved by hand: joining, or listening only from the card (W2d, W2e); the chat on the reciter's switch; reporting and blocking; every state of the answers file's point 13.
5. **The reciter on the phone** (S screens), with a live that can repeat.
6. **The moderator** (M screens), with «البلاغات» and the rules for a reciter who is away.
7. **Automatic tracking,** switched on only if it meets its bars.
   - *Exit:* the gates of [testing/live.md](testing/live.md) and [testing/verse-tracking.md](testing/verse-tracking.md): the rules hold under every sequence of events; a changed client cannot break them; a 60-minute live with 50 simulated listeners stays healthy; a rehearsal with real people is recorded.

### 6. Outside the app

- Widgets for قُرآن, the radio and the moon; the lock screen; shortcuts.
- Notifications: a live started, the reminder asked for, the reciter showing an ayah the person asked about, and the moon's three reminders (H4c). Each channel by its drawn name.
   - *Exit:* each widget and shortcut opens the right place; each notification has its own channel and can be turned off.

### 7. Release

- The server moves from the MacBook to real hosting; push messages; the load it must carry is decided and tested.
- The privacy policy and «مصادر النص والصوت», checked against what the app really does. A lawyer reads "What this choice risks" in ADR 0039 before the first store upload.
- Store accounts and listings; the `play` build; Google Play testing; TestFlight.
- Checks and branch protection restored on GitHub.
   - *Exit:* the release checklist below is complete.

## Later, not in this version

- The reciter's desktop console (D1, D2) for Mac and Windows, once its design is final.
- The daily reading (T1 to T4) and everything that hangs on it.
- ضِياء and فُرقان; the owner's admin page; first launch; TikTok.
  - The rows of ضِياء and فُرقان, which the main page showed closed with a lock, left it by the owner's word on 25 December 2026 ("remove فرقان و ضياء tabs please keep quran and ذكر"). Whether and where the two return is his to say.
- The English interface; giving and meals.

## Release checklist

- [ ] Reciters and moderators named and given their roles.
- [ ] Permission requests sent to the King Fahd Complex and Tarteel (ADR 0004).
- [ ] «مصادر النص والصوت» lists every source and licence, including the tracking library and its text.
- [ ] The privacy policy says what is kept (the name and the questions) and that lives are not recorded.
- [ ] No secret in the repository or the app; the server's keys come from build settings.
- [ ] Every screen meets the [quality bar](guides/quality-bar.md) on Android and iPhone.
- [ ] Every gate in [testing/README.md](testing/README.md) is met.
- [ ] The signing key is backed up offline by the owner.
- [ ] Checks and branch protection are restored.

## Owner actions

| When | Action |
|---|---|
| Now | Choose the domain, so the technical name can be set once |
| Now | Send the designer round 4 of the requests, five points ([design-requests.md](design-requests.md)) |
| At stage 1b | Keep a copy of the signing key offline when it is made |
| Before stage 5 | A mid-range Android phone and an iPhone for testing; reciters willing to record a hizb each for the tracking tests |
| Before stage 5 | The accounts of the other owners |
| Before stage 7 | Google Play and Apple developer accounts; where the server will live |

## How to change this plan

Edit this page in a PR. A change that alters a decision in the table above needs a superseding ADR first.
