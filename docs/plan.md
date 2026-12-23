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
| Product and scope | Design v10 with the owner's rulings: four places, no tab bar, listening stays, every verse in its printed shape | [0036](adr/0036-design-v10-final.md) |
| The Mushaf | مصحف المدينة 1405H only; its page fonts downloaded once; Digital Khatt as the fallback | [0033](adr/0033-one-printing-1405.md), [0013](adr/0013-mushaf-fonts-download.md), [0004](adr/0004-quran-assets-in-repo.md) |
| Search and study | Search proven on the whole Quran; roots, forms, related verses, collections | [0012](adr/0012-study-engine.md), [0015](adr/0015-bundled-quran-database.md) |
| Listening | علي جابر through the Quran Foundation API, QUL timings, Media3 and AVPlayer, downloads, our own speed change | [0007](adr/0007-recitation-audio-quran-foundation.md), [0024](adr/0024-recitation-playback-media3.md), [0025](adr/0025-recitation-timings-from-qul.md), [0034](adr/0034-recitation-downloads.md), [0035](adr/0035-voice-at-other-speeds.md) |
| The radio | One station per reciter; every phone works out the same moment from the clock | [0031](adr/0031-v9-main-page-radio-moon.md) |
| The live | Voice only; a self-hosted server on the owner's MacBook for now; our own small service for accounts and roles; tracking by hand first | [0036](adr/0036-design-v10-final.md); two ADRs to come (stage 5) |
| Privacy | Opt-in analytics from an allow-list; no recordings of lives; chat deleted when a live ends | [0008](adr/0008-analytics-and-crash-reporting.md), [0036](adr/0036-design-v10-final.md) |
| Licence | PolyForm Noncommercial 1.0.0: non-profit use only | [0030](adr/0030-licence-polyform-noncommercial.md) |
| Architecture | Layers and features, Arabic first and ready for English | [0011](adr/0011-architecture-from-sojourn.md), [0014](adr/0014-language-ready.md) |

## Where we are

| Part | State |
|---|---|
| The Quran engine: text, layout, search proven on all 6,236 ayahs, roots and forms, related verses, collections storage | Done |
| The reader: printed 1405H pages, selection and the ayah bar, reading settings, font downloads | Done in the old look |
| Search: simple and advanced, quick open | Done in the old look |
| Listening: play an ayah or a selection, the lit ayah, speed, repeat, offline downloads with a notification | Done |
| Astronomy: the moon, the sun, the city list | Done, without screens |
| The theme and components | Built on design v8 tokens; move to v10 in stage 1 |
| Navigation | Four tabs of design v8; replaced in stage 1 |
| The radio, the live, حسابي, widgets | Not started |
| Checks on GitHub | Off while the app is built; restored in stage 7 |

## The stages

Android and iPhone move together: a stage is done on both.

### 0. A clean start

1. **One identity.** The app is «البيت» everywhere a person or a visitor can see: the app's name, the README, the repository's description. The technical name (repository, package, application id) follows the owner's choice of a domain and changes once, before new code is written.
2. **One structure.** Empty modules of removed parts go; the module list says what each remaining module owns ([architecture/modules.md](architecture/modules.md)).
3. **One toolchain.** The Gradle, Kotlin and Compose versions are settled and pass the full gate.
4. **Test foundations.** The Macrobenchmark module, the Maestro flows and a two-device harness (a reciter and a listener) exist before the screens that need them.
   - *Exit:* a test finds no old name outside the ADRs and the design archive; Konsist passes on the new module list; the full gate passes.

### 1. The theme and the main page

- Tokens of v10 in both themes; the shared pieces (top bar, rows, sheets, buttons); the lit-door icon, splash and notification icon.
- One history with the main page at its root; no tab bar; the mini player docks on every screen.
- The main page (H1, H1b, H1c) and the Moon page (H4).
   - *Exit:* the generator reads `design/v10/tokens.json`; every component's screenshots are re-recorded and reviewed in both themes; a navigation test reaches every built screen and Back walks out the way it came in; the v8 design files leave the tree.

### 2. قُرآن

- The index (Q1, Q1b) and search (Q6, Q6b, Q6c) as a compact flat list, each ayah in its printed shape.
- Advanced search as built, in the new look.
- The reader (Q2, Q3, Q5): «قراءة» and «دراسة», the ayah bar, hiding the bars, reading settings.
- Listening stays, placed as the designer answers.
   - *Exit:* the search proofs pass with 0 problems; results appear within 150 ms of the last key with the printed shapes; the page check passes on all 604 pages; the search and reader journeys pass.

### 3. «دراسة» and المرجعيات

- Study of an ayah (Q8): its words with their roots, the verses like it, the person's notes.
- The shelf (Q1c, Q9): bookmarks, notes and collections, on the device.
- «الموضوعات» stays hidden until a source is named.
   - *Exit:* notes, bookmarks and collections survive an app update, a restart and a killed process (tests); every root shown is found by the search (proof).

### 4. ذِكر and the radio

- The ذِكر page (W2c) with the daily reading's card as a placeholder.
- The radio (R1, R2, R3): the dial, stations, the sleep timer, the notification and the lock screen.
   - *Exit:* two players started at different times report the same position; the radio keeps playing in the background and stops when a live is entered.

### 5. The live

The heart of this version, built in this order so that each step works before the next depends on it.

1. **Three short trials,** each ending in a written result in `docs/research/` and an ADR:
   - Tilawa: its words against ours, its accuracy on real recitation, and where it should listen: on the reciter's phone (its cost on a real device) or on the server (its accuracy on the sound as listeners receive it).
   - The voice server on the MacBook with two phones, then nine speakers and simulated listeners.
   - The small service: accounts, roles, the schedule, questions, the way in to the voice server.
2. **The live's rules as shared code:** the state, the events and who may do what in each state, tested without a server.
3. **حسابي and sign-in** (A1 to A4).
4. **The listener** (L screens), with tracking moved by hand.
5. **The reciter on the phone** (S screens).
6. **The moderator** (M screens).
7. **Automatic tracking,** switched on only if it meets its bars.
   - *Exit:* the gates of [testing/live.md](testing/live.md) and [testing/verse-tracking.md](testing/verse-tracking.md): the rules hold under every sequence of events; a changed client cannot break them; a 60-minute live with 50 simulated listeners stays healthy; a rehearsal with real people is recorded.

### 6. Outside the app

- Widgets for قُرآن, the radio and the moon; the lock screen; shortcuts.
- Notifications: a live started, the reminder asked for, the reciter showing an ayah the person asked about.
   - *Exit:* each widget and shortcut opens the right place; each notification has its own channel and can be turned off.

### 7. Release

- The server moves from the MacBook to real hosting; push messages; the load it must carry is decided and tested.
- The privacy policy, «مصادر النص والصوت», «قواعد البيت»; the consent for usage data.
- Store accounts and listings; Google Play testing; TestFlight; the signed release pipeline.
- Checks and branch protection restored on GitHub.
   - *Exit:* the release checklist below is complete.

## Later, not in this version

- The reciter's desktop console (D1, D2) for Mac and Windows, once its design is final.
- The daily reading (T1 to T4) and everything that hangs on it.
- ضِياء and فُرقان; the owner's admin page; first launch; TikTok.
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
| Now | Send the designer the open questions ([design-requests.md](design-requests.md), section v10) |
| Before stage 5 | A mid-range Android phone and an iPhone for testing; reciters willing to record a hizb each for the tracking tests |
| Before stage 5 | The four question subjects; the text of «قواعد البيت» |
| Before stage 7 | Google Play and Apple developer accounts; where the server will live |

## How to change this plan

Edit this page in a PR. A change that alters a decision in the table above needs a superseding ADR first.
