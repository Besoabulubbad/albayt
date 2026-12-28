# CLAUDE.md: working in البيت

This file is the contract between the codebase and any AI agent (Claude Code, the PR-review action, or a contributor's assistant). Read it fully before changing anything. Humans: it is also the shortest accurate summary of how this repo works.

## What this is

«البيت» (`albayt` in code, ADR 0037; design v10, ADR 0036) is a non-profit, source-available (PolyForm Strict, ADR 0053: it may be read and run, and any other use of it is with the owner's word; `USING.md`), **Arabic-first, Quran-only** Kotlin Multiplatform app with one shared Compose Multiplatform UI, built for Android and iPhone together. Design v10 is its final version (ADR 0036). It opens on a main page with no tab bar: قُرآن (the printed-page Mushaf as a place to read and research: index, search, listening, study, and the person's own shelf), ذِكر (a Quran radio and one live recitation room), the moon and حسابي. The main page has those two places; ضِياء and فُرقان were taken off the main page by the owner on 25 December 2026 and are not in the app. The order of work and its gates are in docs/plan.md. It is a production app used by real people: the bar is [docs/guides/quality-bar.md](docs/guides/quality-bar.md), and the parts where a mistake is not acceptable are in [docs/testing/README.md](docs/testing/README.md).

## Before you change anything

1. Read [docs/plan.md](docs/plan.md) and the ADR index [docs/adr/README.md](docs/adr/README.md). Accepted ADRs are binding; if a change contradicts one, stop and propose a superseding ADR.
2. Read the design: v10 in `design/v10/` (`BRIEF-v10.md`, `DESIGN-ANSWERS-v10.md`, the board `board/index.html`, `COPY.md`, `ICONS.md`, `tokens.json`) and the decisions around it (ADR 0036, ADR 0038, ADR 0042). The theme is generated from `design/v10/tokens.json`, the components' own sizes included (`measure`); a size that file does not name is read from the board's styles and lives inside `core:designsystem`. The rules for every size of screen and text are in the answers file, "Sizes", with the designer's `TEST-REPORT.md`. The rules of copy and accessibility that v10 keeps from the designs before it are in [docs/guides/copy-and-accessibility.md](docs/guides/copy-and-accessibility.md). Our per-screen decisions are in the pages [docs/specs/screens.md](docs/specs/screens.md) lists, one per place; what the design leaves open is in [docs/design-requests.md](docs/design-requests.md). The design is the UI; product decisions in the ADRs win over it. The design wins over screenshots; data wins over both.
3. For any library, follow its **official documentation for the version pinned** in `gradle/libs.versions.toml`. Use Context7 (`.mcp.json`) for version-exact docs. Do not rely on memory for APIs.

## How we build (owner, 2026-12-23)

- **The documents are the source of truth.** The plan, the ADRs, the specs, the design and the testing pages say what the app is and does; the code follows them. A change of behaviour starts in its document, in the same PR. Code and a document that disagree is a defect in one of them, and it is fixed before anything else.
- **At its finest.** The cost of building something is not a reason to do it a lesser way. Choose the design that is right for the person using the app and for the Quran's text, then build all of it: every state, every size, both platforms.
- **Accuracy and performance are the product.** Each has bars that are numbers, measured before a stage is called done ([docs/testing/README.md](docs/testing/README.md)). A result that cannot be measured is not claimed.
- **Search is held to the strictest standard.** Its results are proven over the whole Quran, not sampled ([docs/testing/search.md](docs/testing/search.md)).
- **Versions often, each with what belongs together** (owner, 2026-12-24; ADR 0043 as amended that day: "give me more with each release"). A version holds the screens of one place that are ready together; work is cut by screen, never by quality. Each kind of check has its rhythm, by change, by version and by week: [docs/guides/working-rhythm.md](docs/guides/working-rhythm.md).

## Non-negotiable rules

- **Search is proven, not sampled.** Any change to the search, `docs/specs/search-rules.md`, the Quran sources or the database build runs the whole-Quran proofs locally (`-PsearchProof=true`) with 0 problems, and the PR says so. They do not run on GitHub (owner, 2026-12-02).
- **Quran text only from the verse data.** Never type, paraphrase or truncate a verse. A quote appears only with its full verse. Every quote and highlight is placed by its word range and checked by a build-time test; a broken quote fails the build.
- **A verse keeps its printed shape.** Wherever a verse appears it is drawn with the 1405H page fonts; Digital Khatt draws it only while those fonts are not on the device (ADR 0036). One choice, the owner's (ADR 0050): in a list of verses to look through (search results, a collection, a root's places, similar verses) the person may change the printed shape (the default) for plain text with its vowel marks or without them, and surah names outside the Mushaf's page follow the same setting; the plain forms are the verse's own text, whole, with nothing but marks hidden.
- **The Quran is the only source.** No hadith, tafsir, or people cited as authorities. Three labelled levels: the text, «من اللغة», «تأمّل» ([copy and accessibility](docs/guides/copy-and-accessibility.md) §1).
- **Tokens by name only.** No raw `dp`/`sp`, `Color(0x…)`, `TextStyle(` or durations outside `core:designsystem`. A value missing from the design's tokens is a question for the designer, never an invented token.
- **Material stays inside `core:designsystem`.** Screens compose the design system's components and never restyle them.
- **Arabic, right to left.** Start/end, never left/right. Arabic-Indic digits. «،» separates meta parts, never «·». Copy follows `design/v10/COPY.md` and [copy and accessibility](docs/guides/copy-and-accessibility.md) §3: no exclamation marks, no emoji, no guilt, no streaks.
- **Every screen models every state** (content, loading, empty, error, offline, no-location, signed-out, each permission) exhaustively.
- **Privacy.** Analytics only through the allow-listed wrapper and only events in [docs/analytics/tracking-plan.md](docs/analytics/tracking-plan.md). Collection is on until the person turns the switch off, and never for a person who holds a role (owner, 2026-12-23; ADR 0039). Nothing about what is read, no place, no identity. No personal data in events or logs. Never add an SDK that sends data without an ADR.
- **The live keeps its promises.** During the recitation only the reciter is heard; nothing is recorded; chat text is deleted when a live ends; listeners never see a guessed verse. Any change to the live or to verse tracking follows [docs/testing/live.md](docs/testing/live.md) and [docs/testing/verse-tracking.md](docs/testing/verse-tracking.md).
- **Security.** The service enforces permissions; the app only shows or hides controls (ADR 0036). No secret in the repo or the APK: the Quran Foundation secret lives only in Firebase Secret Manager (ADR 0007); the signing key only in GitHub Actions secrets; the live server's address and keys come from build settings.

## Commands

```bash
./gradlew :app:android:assembleDirectDebug            # the APK handed out (flavour `direct`, ADR 0010)
./gradlew :app:android:assemblePlayDebug              # the future Play build (no self-update)
./gradlew detekt                                      # static analysis
./gradlew :app:shared:linkDebugFrameworkIosSimulatorArm64   # iOS framework (needs Xcode)
tooling/check/change.sh                               # what every change passes before it is merged: format, then every check but the iPhone tests
tooling/check/weekly.sh                               # the weekly look at the iPhone app: its tests, screenshots and build
tooling/check/reach.sh                                # a change, checked as far as it reaches (docs/guides/working-rhythm.md); --plan says what it would run
tooling/check/change.sh --no-format -PpageCheck=true   # the whole check, on the commit a version is tagged on
gh workflow run checks.yml                            # the same check on GitHub, which also runs it every Sunday; iphone.yml is the iPhone's
./gradlew :core:quran:testAndroidHostTest -PsearchProof=true   # the whole-Quran search proofs (not run on GitHub)
QPC_WOFF_DIR=<fonts> ./gradlew :app:shared:testAndroidHostTest -PpageCheck=true --tests "app.albayt.app.shared.pagecheck.*"   # the page check on all 604 pages (docs/testing/quran.md)
./gradlew :tooling:benchmark:connectedBenchmarkAndroidTest    # the speed tests, on a connected phone (docs/testing/README.md)
tooling/flows/run.sh                                          # the scripted flows, on a connected phone or emulator
tooling/release/kept.sh v0.14.0                               # an update from the published version keeps a person's data (emulator)
tooling/release/trial.sh v0.1.1                               # tries a published candidate on the emulator (docs/guides/release.md)
```

Convention plugins live in `build-logic/` (`albayt.*`); versions in `gradle/libs.versions.toml`.

## Conventions

- Kotlin official style; detekt is the single linter (from Phase 1).
- Package root `app.albayt` (ADR 0037). Modules per ADR 0011.
- Conventional Commits (`feat(mushaf): …`); scope = module name without `feature:`/`core:`. Agent-authored commits carry a `Co-Authored-By` trailer.
- Every PR that adds or changes a screen meets the quality bar and states which design screen it implements.

## Documentation duties

- Each version → [STATUS.md](STATUS.md): what it brought and what is owed; the block of the version before it moves, unchanged, to [CHANGELOG.md](CHANGELOG.md). It is the one page that says what is being done now and what is left (ADR 0043: with every version, not every change).
- New library, pattern or reversal of a decision → an ADR (`docs/adr/`, copy `0000-template.md`).
- Per-screen behaviour agreed with the owner → its place's page under `docs/specs/screens/` (`docs/specs/screens.md` is the index: which section is where).
- Anything the design does not cover → `docs/design-requests.md`, never an invented answer.
- New third-party asset → `THIRD_PARTY.md` and the in-app «مصادر النص والصوت».
- New analytics event → the tracking plan, reviewed by the `analytics-analyst` agent.

## Do not

- Do not reuse code from quran_android (GPL-3.0); behaviour reference only.
- Do not commit secrets, `local.properties`, keystores or service-account files.
- Do not record new screenshot baselines to make CI pass without a reviewed visual change.
