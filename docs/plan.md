# Plan

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="face/ayah-018-023-dark.webp">
  <img src="face/ayah-018-023.webp" alt="سورة الكهف ، الآيتان ٢٣ و٢٤">
</picture>

What **البيت** is in its final version (design v10, [ADR 0036](adr/0036-design-v10-final.md)), the decisions it rests on, and what each stage must prove. After this version only small changes are expected, so each stage ends in a finished, tested part, not a draft. A stage is done when its **exit** can be seen in the repository: a passing test, a measured number, a recorded check. The gates are in [testing/README.md](testing/README.md).

**Where the work stands, and the order of what is left, is one page: [STATUS.md](../STATUS.md).** This page does not repeat it.

## What this product is

A calm, non-profit, source-available app for the Quran. Arabic first. Android and iPhone from one codebase.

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
| The live | Voice only; the voice server on the owner's MacBook, for phones on his Wi-Fi first and reached from outside later; accounts, roles, the schedule and the live's reminders in Firebase, sign-in by Google and Apple; a person can ask to become a reciter; tracking by hand first; the chat on the reciter's switch | [0036](adr/0036-design-v10-final.md), [0038](adr/0038-design-v10-answers.md), [0054](adr/0054-accounts-roles-and-live-reminders-on-firebase.md); [0055](adr/0055-the-lives-rules-run-inside-the-functions-as-javascript.md), [0058](adr/0058-the-voice-server-and-its-library.md), [0059](adr/0059-on-the-houses-wifi-first-and-the-services-orders-fetched-by-the-mac.md); one ADR to come for tracking |
| Privacy and usage data | Usage counts and crash reports from an allow-list, on until the person turns one switch off, never for a person who holds a role; no recordings of lives; chat deleted when a live ends | [0039](adr/0039-usage-data-v10.md), [the tracking plan](analytics/tracking-plan.md) |
| Roles and access | Five levels, from the top owner to a member; owners are named on the server; a «مشرف أول» gives the moderator and reciter roles; a part of the app can be closed, open for chosen people, or open for everyone | [0040](adr/0040-roles-and-access.md), [0041](adr/0041-round-2-and-the-apps-own-update.md) |
| Handing the app out | A signed file with its whole update cycle (notice, download, check, install, required updates), published from GitHub, from right after the main page | [0010](adr/0010-self-updating-apk.md), [0041](adr/0041-round-2-and-the-apps-own-update.md) |
| Licence | PolyForm Strict 1.0.0: read and run for a non-commercial purpose; any other use with the project's word | [0053](adr/0053-the-work-serves-its-community-and-is-used-with-our-word.md) |
| Architecture | Layers and features, Arabic first and ready for English | [0011](adr/0011-architecture-from-sojourn.md), [0014](adr/0014-language-ready.md) |

## The stages

A stage is done on Android and on the iPhone. Inside a stage the work goes out in versions, often, each holding what belongs together, and the iPhone side is checked weekly (ADR 0043). The stages say what is built and what proves it; since they overlap, [STATUS.md](../STATUS.md) gives the order in which their pieces are taken up.

### 0. A clean start (done)

One name, `albayt`, everywhere (ADR 0037); one toolchain; a module list that a test keeps in step with the build ([architecture/modules.md](architecture/modules.md)); a strict dependency check; the speed tests' module and the scripted flows.

### 1. The theme and the main page (done on Android)

- The theme of v10 generated from its tokens, in both themes; the icon and the splash; one history with the main page at its root, no tab bar, and one dock for whichever sound is playing (ADR 0051).
- The main page with its two places, قُرآن and ذِكر.
- The Moon, in seven pages with its reminders, each number held to published tables ([the pages](specs/screens/moon.md), [the engine and its proofs](../core/astronomy/README.md)).
- Every size of screen: from 320 wide, a column of 560, the short form, text to 200% (ADR 0042). *Left:* a top bar that scrolls away on a short screen.
- The rules v10 keeps from the designs before it are in [guides/copy-and-accessibility.md](guides/copy-and-accessibility.md). `design/data`, the content that came with those designs, is still shipped and stays.
   - *Exit, met on Android:* the generator reads `design/v10/tokens.json`; every component is pictured in both themes; a navigation test reaches every built screen, and Back walks out the way it came in.

### 1b. An app to hand out, with its whole update cycle (done)

- **Published** by a workflow from a version's tag, signed, with a small file beside it that says the version, the checksum and the lowest version still allowed ([the release guide](guides/release.md)).
- **Learned of** by a word sent to every phone (ADR 0049), by a check twice a day, when the app opens, and by hand. **Told** by a line on the main page and one notification that changes in place. **Checked** by checksum and signer before it is offered. **Installed** by Android, after which the app comes back or says how. **Required** when it must be, also offline.
- **Two paces** (ADR 0043): early versions for whoever turns them on; everyone, about once a week, on the owner's word.
- **Usage counts** on by default, with one switch, and nothing for a person who holds a role ([the tracking plan](analytics/tracking-plan.md)).
   - *Exit, met:* an installed version finds the next one in each way and updates itself; a file with a wrong checksum or another signer is refused; a version below the lowest allowed shows only the update; a cut download resumes; nothing is sent once the switch is off; and it was done by hand on the owner's phones.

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

- The ذِكر page (W2c); the notification question before the first reminder (X1).
- «تلاوة اليوم», by the owner's word of 30 December 2026 ([ADR 0062](adr/0062-the-daily-reading-three-times-a-day-with-an-alarm.md), [its page](specs/screens/daily-reading.md)): three recitations a day by hizbs at the sun's times, the place kept, a mode of its own in the Mushaf, and a notification or an alarm for each. Built on Android with the board's own pieces; the designer's round 5 may draw it again. The iPhone has its notifications, not its alarm.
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

- Widgets for قُرآن, the radio and the moon, and the icon's shortcuts: built on Android on 31 December 2026 ([the page](specs/screens/outside.md), [ADR 0065](adr/0065-widgets-in-the-apps-own-letters.md)); made one's own, with the daily reading and the real moon, on 1 January 2027 ([ADR 0066](adr/0066-each-widget-is-as-its-person-wants-it.md)). Wallpapers of the app's own that go with them, on the same day ([ADR 0068](adr/0068-the-app-sets-the-phones-wallpaper.md)). The iPhone's, and its lock screen, come with the iPhone's turn.
- Notifications: a live started, the reminder asked for, the reciter showing an ayah the person asked about, and the moon's three reminders (H4c). Each channel by its drawn name.
   - *Exit:* each widget and shortcut opens the right place; each notification has its own channel and can be turned off.

### 7. Release

- The server moves from the MacBook to real hosting; push messages; the load it must carry is decided and tested.
- The privacy policy and «مصادر النص والصوت», checked against what the app really does. A lawyer reads "What this choice risks" in ADR 0039 before the app is open to everyone in a store.
- Store accounts and listings; the `play` build; Google Play testing; TestFlight. **Google Play's closed test comes first and runs beside the other work** (the owner, 29 December 2026; [ADR 0061](adr/0061-google-play-first-as-a-closed-test-without-the-live.md)): Google opens an app of a new personal account to everyone only after twelve people used it for fourteen days in a row. How it is made and sent is in [its guide](guides/google-play.md).
- GitHub's checks on every pull request, and `main` protected by them ([what GitHub runs](guides/working-rhythm.md#what-github-runs)).
   - *Exit:* the release checklist below is complete.

## Later, not in this version

- The reciter's desktop console (D1, D2) for Mac and Windows, once its design is final.
- What hangs on the daily reading and is not built: «بث اليوم يقرأ هذا الحزب» (T1's line to a live), the iPhone's alarm, and T1 to T4 as the designer draws them again (round 5).
- ضِياء and فُرقان; first launch; TikTok.
  - The rows of ضِياء and فُرقان, which the main page showed closed with a lock, left it by the owner's word on 25 December 2026 ("remove فرقان و ضياء tabs please keep quran and ذكر"). Whether and where the two return is his to say.
- The English interface: the owner asked for it on 28 December 2026, the app's own pages alone ([ADR 0014](adr/0014-language-ready.md), [the study](research/english.md)). Proposed after the live and before the stores; the owner has not said when.
- Giving and meals.
- Agreed with the owner in November 2026, before design v10, and not in it. Their pages left the tree on 28 December 2026 and are in the history at commit `212fe3aa` (`docs/specs/screens/before-v10.md`); whether one returns is the owner's to say.
  - **«أوقات التسبيح»:** the times the Quran names for tasbih, worked out from the sun and the stars for the person's city, each with its whole verse; a sky over the main page that follows the sun; and reminders at those times.
  - **«تذكرة»:** a new verse on the main page at each visit. Its picking stays in the code, tested (`PickTadhkira`).
  - **الأبواب,** the pages of a word of the Quran and its places. Their content is still shipped.
  - **A section of videos** chosen by the moderators.

## Release checklist

- [ ] Reciters and moderators named and given their roles.
- [ ] Permission requests sent to the King Fahd Complex and Tarteel (ADR 0004).
- [ ] «مصادر النص والصوت» lists every source and licence, including the tracking library and its text.
- [ ] The privacy policy says what is kept (the name and the questions) and that lives are not recorded.
- [ ] No secret in the repository or the app; the server's keys come from build settings and the secret store.
- [ ] Every screen meets the [quality bar](guides/quality-bar.md) on Android and iPhone.
- [ ] Every gate in [testing/README.md](testing/README.md) is met.
- [ ] The signing key is backed up offline by the owner.
- [ ] Checks and branch protection are restored.

## How to change this plan

Edit this page in a PR. A change that alters a decision in the table above needs a superseding ADR first.
