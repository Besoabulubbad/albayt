# 0036 — Design v10 is the final design: four places, the Quran as a research place, a radio and one live room

- **Status:** accepted, amended by [0038](0038-design-v10-answers.md), [0040](0040-roles-and-access.md) and [0054](0054-accounts-roles-and-live-reminders-on-firebase.md)
- **Date:** 2026-12-23
- **Deciders:** Mohammad Abu Lubad (owner), the designer, Claude
- **Tags:** product, design, live, structure
- **Supersedes:** [0006](0006-community-users-and-permissions.md), [0026](0026-albayt-courtyard-releases.md), [0027](0027-halaqat-live-rooms.md)
- **Amends:** [0005](0005-firebase-blaze-push-notifications.md), [0013](0013-mushaf-fonts-download.md), [0028](0028-desktop-app.md), [0029](0029-giving-and-meals.md), [0031](0031-v9-main-page-radio-moon.md), [0032](0032-design-v9-r1.md)

## Context and problem statement

On 23 December 2026 the owner delivered design v10 (`design/v10/`) as the final version of the app: after it, only small changes are expected. It replaces the courtyard of wings, the community and the four releases of ADR 0026 with a smaller, calmer app. The owner then answered the points where v10 differed from earlier decisions or left the server side open. This record says what is adopted, where the owner's rulings differ from the brief, and which earlier decisions end.

## Decision drivers

- This is the final version: the repository, the plan and the code must describe one app, not the history of five designs.
- The Quran's text and drawing come first: a verse is whole, in its printed shape, and never guessed.
- The live is the heart of this version and its riskiest part (voice, shared state, automatic verse tracking).
- No cloud bill while the live is being built.

## Options considered

1. **Adopt v10 exactly as written.**
2. **Adopt v10 with the owner's rulings of 23 December** where it differs from decided behaviour.
3. **Keep the v9 plan** (courtyard, community, four releases) and take only v10's look.

## Decision outcome

**Chosen: option 2.** Design v10 is the UI and the scope of the app. The brief (`design/v10/BRIEF-v10.md`) and the board win over older design files; the rulings below win over the brief (the rule of ADR 0018: the design is the UI, decided product behaviour stands).

### What the app is

No tab bar. The main page (H1) holds four places, the moon and حسابي:

| Place | What it is | State |
|---|---|---|
| قُرآن | The printed Mushaf as a place to read and research: index, search, the page, study, the person's own shelf (المرجعيات) | Built now |
| ذِكر | The Quran radio and one live recitation room | Built now, without the daily reading |
| ضِياء، فُرقان | Study rooms | Locked rows, «قريبًا» |

**Amended (25 December 2026, by the owner): the main page has two places.** "Also remove فرقان و ضياء tabs please keep quran and ذكر." The main page holds قُرآن and ذِكر, the moon and حسابي. The rows of ضِياء and فُرقان are not drawn, closed or otherwise, and the two are not in the app; whether and where they return is his to say. What the page is now is in [screens.md](../specs/screens.md) ("The main page"); the design's own files still show four places and are not edited.

What is built now, what is later and what is removed is the brief's section 0, and the order of work is [the plan](../plan.md).

### The owner's rulings that differ from the brief

| Point | The brief says | Ruling |
|---|---|---|
| Listening in the Mushaf | Removed: no «استمع», no player | **It stays.** Playing an ayah or a selection, the lit ayah, speed, repeat, offline downloads and their notification stay as built (ADR 0024, 0025, 0034, 0035). Their place in the v10 screens is a question for the designer; until answered they stay where they are |
| A verse outside the page | "The Mushaf font", drawn with a stand-in on the board | **Every verse is drawn in its printed shape,** with the 1405H page fonts, wherever it appears: search results, the live's wheel, study, collections. Digital Khatt draws it only while the page fonts are not on the device. The speed budgets still hold (search results within 150 ms) |
| Advanced search (Q7) | A «بحث ذكي» switch and no «طابق التشكيل» | **It stays as built,** in v10's look. «بحث ذكي» is not built until its meaning is decided |
| «الموضوعات» | A row in المرجعيات and a tab in «دراسة» | **Hidden** until a source with a clear licence is named. A topic list is a classification, not the Quran itself |
| «شكل المصحف» | "The three styles of the current build" | **Dropped.** There is one printing (ADR 0033) |
| TikTok | A switch for the reciter and a link in ذِكر | **Hidden** for now |
| The reciter on desktop (D1, D2) | Build now | **After mobile,** for Mac and Windows. Its design is not final |
| iPhone | Drawn beside Android | **Android and iPhone are built together** |

### The server side, for now

- **The voice and the live's shared state** run on the owner's MacBook (brief 7.12). LiveKit, self-hosted, is the candidate (as in ADR 0027); its choice is confirmed by a spike and a follow-up ADR.
- **Accounts, roles, the schedule, «أسئلتي» and the radio's stations** live in one small service of ours on the same MacBook. The voice server needs it in any case, to let people in.
- **Firebase** keeps only what it serves today: the recitation function (ADR 0007). Push messages (a live started) are decided when the server moves to real hosting.
- **Verse tracking** uses the Tilawa library, listening once for each live and never on listeners' devices. Whether it listens on the reciter's device (as the brief says) or on the server is decided by the stage-5 trial, with numbers. Tracking by hand («يدوي») is built first, and the automatic mode ships only when it meets the bars in [testing/verse-tracking.md](../testing/verse-tracking.md). Its adoption gets its own ADR after the trial.

### Decided by Claude where the design leaves a gap

Logged in [design-requests.md](../design-requests.md), section v10:

- **The radio needs no stream.** Each phone works out the same moment from the clock (ADR 0031 stands).
- **The moon's rise and set** need a place: the existing city choice, asked once on the Moon page.
- **Reporting in the chat:** a member can report a message, because both stores require it of apps where people write to each other.
- **Values the tokens lack** (spacing, motion) are read from the board's CSS and named.

### What ends

- **0026** (the courtyard, four releases) and **0027** (الحلقات of many communities): replaced by four places and one live room of the house itself. The name «البيت», non-profit use and voice-only stand.
- **0006** (the community): there is no feed, no posts and no review queue. Roles as data stand: مشرف, قارئ and the owner.
- **0031, 0032** (design v9): the yellow accent and the radio's clock stand. The main page, the two hizbs a day and Digital Khatt on cards are replaced by this record.
- **0013:** the page fonts now also draw verses outside the page.
- **0005:** Firebase is no longer the home of accounts and roles for now.
- **0028:** the desktop app is the reciter's console, after mobile.
- **0029** (giving and meals): outside this version.
- The daily reading (T1 to T4) is designed but not final. Nothing of it is built, and reading progress is not stored.

### Consequences

- **Good:** one clear app. The plan, the README and the module list can say the same thing.
- **Good:** the offline core that is already proven (the Quran engine, search, the reader, listening) carries over whole.
- **Bad:** work already designed or planned is dropped: the community, the moderation suite, the doors' screens, the courtyard. Their empty modules are removed; the proven content engines stay for ضِياء.
- **Bad:** keeping listening leaves the design without a place for it until the designer answers. Mitigated by leaving it where it is.
- **Bad:** verses in their printed shape need one font file per page, so lists must load fonts without slowing. Mitigated by a measured budget, and Digital Khatt until a font is ready.
- **Bad:** the live depends on two young pieces: an experimental tracking library and a server on a laptop. Mitigated by building manual tracking first and keeping every server call behind one interface.
- **Neutral:** a laptop serves tens of listeners. Hosting for more is a later, separate decision.

### Confirmation

- The token generator reads `design/v10/tokens.json`; a test fails on any role the code uses that v10 does not define.
- A navigation test reaches every built screen from the main page, and Back walks out the way it came in.
- Konsist fails on a module that the module list ([architecture/modules.md](../architecture/modules.md)) does not name.
- The search proofs run with 0 problems after the result list changes its drawing.
- The gates of [testing/README.md](../testing/README.md) hold before each stage of the plan is called done.

## Pros and cons of the options

### 1. Adopt v10 exactly as written

- Good: nothing to reconcile; the board is the whole truth.
- Bad: removes listening that works and that the owner uses, and offers a Mushaf style choice that no longer exists.
- Bad: leaves accounts, roles and the schedule without a home.

### 2. Adopt v10 with the owner's rulings

- Good: keeps what is proven and decided; settles the server side for the build stage.
- Bad: the design and the app differ in a few named places until the designer answers.

### 3. Keep the v9 plan

- Good: no decisions to end.
- Bad: builds a community and a moderation suite the owner no longer wants, and delays the live.

## Links

- `design/v10/README.md`, `design/v10/BRIEF-v10.md`, `design/v10/board/index.html`
- [The plan](../plan.md), [the module list](../architecture/modules.md), [the testing strategy](../testing/README.md)
- Tilawa: <https://github.com/yazinsai/tilawa>; LiveKit: <https://docs.livekit.io/home/self-hosting/local/>
