# Where the work stands

**Updated 23 December 2026.** This page says what is being done now, what comes next, and what is left. It is changed in the same pull request as the work it describes, so it is never behind. Why and in what order is in [the plan](docs/plan.md).

البيت is being built to its final version, design v10: قُرآن as a place to read and research, ذِكر with a Quran radio and one live room, the moon and حسابي, for Android and iPhone together.

## Now

**Stage 1, the theme and the main page** ([#177](https://github.com/Besoabulubbad/albayt/issues/177)). The theme and the main page are in; the Moon page is next.

- [x] The v10 colours, type, spacing, motion and shadows, read from `design/v10/tokens.json`, in both themes; the shared components redrawn to the board; every screenshot re-recorded and looked at (#195)
- [x] The lit-door icon, the splash and the notification icon, on Android and iPhone, from the design's own files (#197)
- [x] One history with no tab bar, and the one dock, which shows the recitation outside the Mushaf page (#196)
- [x] The main page: H1 and H1c, as a visitor sees it (#196). The row that is on air (H1b) is drawn and waits for the live; the lines H1d to H1f come with what they tell (stages 1b and 5)
- [ ] The Moon page: H4, H4b
- [ ] The v8 design files leave the tree, with the rules v10 keeps moved to where they are read; and the code of what v10 ended leaves with them (the daily reading's saved progress and its use cases, «مكية» and «مدنية», the doors line in the reader's sheet, icons no screen uses)

**Stage 0, a clean start** ([#176](https://github.com/Besoabulubbad/albayt/issues/176)) is done.

- [x] One name: the app, the repository and the code are «البيت» and `albayt`
- [x] One toolchain: Kotlin 2.5.0, Compose Multiplatform 1.13.0, Gradle 9.9.4
- [x] The documents say what the app is: the plan, the decisions, the testing strategy, the design with all its answers
- [x] The tracking plan and its typed events (#190)
- [x] The twelve empty modules of ended or postponed parts are removed, and the build fails on a module the list does not name or that holds no code (#192)
- [x] The dependency check is strict in every module: each one declares what it uses and nothing else (#194)
- [x] Test foundations: the speed tests' module with the cold start measured, and the scripted flows with their runner (#193). The two-phone setup for a reciter and a listener moves to the live's first trial

## Next, in this order

1. **Stage 1: the theme and the main page** (the open lines above).
2. **Stage 1b: an app to hand out** ([#187](https://github.com/Besoabulubbad/albayt/issues/187)). A signed file with its whole update cycle: the notice in the app, the notification, the button in settings, the download, the checks, a required update that locks the app. From then on every finished piece is published as a new version.

## What is left, stage by stage

| Stage | What | State |
|---|---|---|
| 0 | A clean start | Done |
| 1 | The theme and the main page | The theme and the main page are in; the Moon page, the icon and the old design files are left |
| 1b | An app to hand out, with its whole update cycle | Not started |
| 2 | قُرآن: the index, search, the reader, listening, downloads, in the new look, every verse in its printed shape | Not started. The engine, the search and the reader work today in the old look. Found on 23 Dec, to fix here: with the page fonts on the device, a screen reader is given the fonts' codes instead of the words of the page. Asked by the owner on 23 Dec, to build here: the player shows that it is loading until the sound starts |
| 3 | «دراسة» and المرجعيات: words and roots, similar verses, notes, bookmarks, collections | Not started. The data behind them is built |
| 4 | ذِكر and the radio | Not started |
| 5 | The live: accounts and the owner's page, the listener, the reciter, the moderator, verse tracking | Not started. Three short trials come first |
| 6 | Widgets, shortcuts, notifications | Not started |
| 7 | Release: real hosting, the stores, a lawyer's reading of the usage-data decision, the checks on GitHub restored | Not started |

Later, not in this version: the reciter's desktop console, the daily reading, ضِياء and فُرقان's content, TikTok, English.

## Waiting on

**The owner**

- Send the designer round 3 of the requests, with the kit of page fonts ([design-requests.md](docs/design-requests.md))
- The accounts of the other owners, when the live's service is built
- Reciters for a test live (stage 5)
- A domain, before the first store upload, so the application id can be made final
- On GitHub: Settings → Emails → "Keep my email addresses private", so merges stop showing a real mailbox

**The designer** (round 3)

- The launcher icon's mark inside the safe circle, so a round mask does not touch it
- The words for usage data now that it is on by default
- The notification for an update, and the update's row in الإعدادات
- Later: the moon page's redesign, the desktop console

## Done

Newest first.

| When | What | Pull request |
|---|---|---|
| 23 Dec 2026 | The lit-door icon, the splash, and the mark on notifications | #197 |
| 23 Dec 2026 | The main page, one history with no tabs, and the dock | #196 |
| 23 Dec 2026 | The v10 theme: the tokens, the shared components, every screenshot | #195 |
| 23 Dec 2026 | The dependency check strict in every module | #194 |
| 23 Dec 2026 | Test foundations: the speed tests' module and the scripted flows | #193 |
| 23 Dec 2026 | The twelve empty modules removed; a test keeps the build and the module list in step | #192 |
| 23 Dec 2026 | Round 2 of the designer's answers; the app's own update decided from start to end; this page | #191 |
| 23 Dec 2026 | The tracking plan for design v10 and its events; usage counts on by default | #190 |
| 23 Dec 2026 | Roles, opened features, round 2 of the requests | #189 |
| 23 Dec 2026 | The fourth house rule's words | #188 |
| 23 Dec 2026 | The designer's answers to all 29 points; the strict testing of the search; how we build | #186 |
| 23 Dec 2026 | One name: `albayt` in the repository, the code and the app | #185 |
| 23 Dec 2026 | Kotlin 2.5.0, Compose Multiplatform 1.13.0, Gradle 9.9.4, AGP 9.5.3 | #184 |
| 23 Dec 2026 | Design v10 adopted; the plan, the module list and the testing strategy | #175 |
| 22 Dec 2026 | A voice that does not tremble at other speeds | #174 |
| 22 Dec 2026 | Downloads: a notification, going on after a restart | #173 |
| 22 Dec 2026 | Advanced search that works as a reader uses it; every root and every word proven | #172 |
| Before | The Quran engine, the search and its proofs, the reader of the 1405H Mushaf, listening, astronomy | #1 to #171 |

## What is true of the app today

- It runs on Android and builds for iPhone in the new look. It opens on the main page, with no tabs; قُرآن is open, and ذِكر, ضِياء and فُرقان are closed.
- Reading the Mushaf, searching it (simple and advanced), listening with the recited ayah lit, changing speed, and downloading surahs all work.
- Nothing is released, nothing is sent anywhere about its use, and the checks on GitHub are off until stage 7; every change is checked on the developer's machine before it is merged.
