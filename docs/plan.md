# Plan

How **البيت** grows from what is built today to four releases. Each release opens only when the gate before it is met (ADR 0026), and each workstream has an **exit criterion** that can be seen in the repository (a green check, a passing test, a measured number), not a feeling of done.

Everything that works offline came first and is largely built: the Quran engine, the study engine, the design system, the reader and the player. What remains is the new design (v9), the backend for the community, and then the releases that need a live server, a desktop app and a legal organization.

## What this product is

A non-profit, source-available, Arabic-first, Quran-only app: a virtual house built around the Quran (البقرة ١٢٥).
- **Users** read and study the Quran, keep a daily hizb, and ask in a respected, moderated community.
- **From release 2,** they listen to live recitation in حلقات hosted by communities from anywhere.
- **Later,** they give and help feed people.
- **The design:** the landing page is a courtyard with wings (ADR 0026). The brief for design v9 is [design/BRIEF-v9.md](../design/BRIEF-v9.md). Until v9 lands, v8 (`design/`) stays binding for every component it keeps. The quality bar in [guides/quality-bar.md](guides/quality-bar.md) applies to every screen.

## Decisions this plan rests on

Each has an ADR. Per-screen decisions are in [specs/screens.md](specs/screens.md).

| Area | Decision | ADR |
|---|---|---|
| Product and scope | «البيت»: a main page of doors, built in four releases with gates; the moon and «إذاعة القرآن» on the main page in R1 | [0026](adr/0026-albayt-courtyard-releases.md), [0031](adr/0031-v9-main-page-radio-moon.md), [0032](adr/0032-design-v9-r1.md) |
| Design | v9 for R1 delivered and adopted (`design/v9/`): yellow accent, two hizbs a day, Digital Khatt on cards; v8 tokens drive the theme until the migration; decided product behaviour stands | [0001](adr/0001-design-handoff-and-enforcement.md), [0018](adr/0018-design-v7.md), [0022](adr/0022-design-v8.md), [0026](adr/0026-albayt-courtyard-releases.md) |
| Quran assets | مصحف المدينة 1405H only: its QUL layout and glyph codes committed, credited; its page fonts downloaded | [0004](adr/0004-quran-assets-in-repo.md), [0013](adr/0013-mushaf-fonts-download.md), [0016](adr/0016-mushaf-fonts-woff.md), [0033](adr/0033-one-printing-1405.md) |
| Backend | Firebase on Blaze with Cloud Functions; every call behind our own interfaces so desktop can use Firebase's web API | [0005](adr/0005-firebase-blaze-push-notifications.md), [0028](adr/0028-desktop-app.md) |
| Community | Review first, roles as data, trust levels without public points; text and verses only; block; no private messages; no age limit | [0006](adr/0006-community-users-and-permissions.md), [0022](adr/0022-design-v8.md), [0026](adr/0026-albayt-courtyard-releases.md) |
| Live | The house hosts حلقات under a charter; voice only in the app on our own LiveKit server; the page synced as data; TikTok video drawn by our server to each حلقة's account | [0027](adr/0027-halaqat-live-rooms.md) |
| Audio | Quran Foundation API through our backend; علي جابر with QUL timings; Media3 and AVPlayer | [0007](adr/0007-recitation-audio-quran-foundation.md), [0024](adr/0024-recitation-playback-media3.md), [0025](adr/0025-recitation-timings-from-qul.md) |
| Analytics | Opt-in, purpose-limited Firebase Analytics and Crashlytics; remote settings; no A/B tests | [0008](adr/0008-analytics-and-crash-reporting.md), [0020](adr/0020-analytics-v7.md) |
| Identity | Shown as «البيت»; application id set from the chosen domain before the first store upload (`app.qurancommunity` until then) | [0021](adr/0021-rename-to-qurancommunity.md), [0026](adr/0026-albayt-courtyard-releases.md) |
| Licence | PolyForm Noncommercial 1.0.0: non-profit use only | [0030](adr/0030-licence-polyform-noncommercial.md) |
| Platforms | R1: Android (direct APK and Google Play), then iPhone; R2: Windows and Mac from the shared code | [0010](adr/0010-self-updating-apk.md), [0026](adr/0026-albayt-courtyard-releases.md), [0028](adr/0028-desktop-app.md) |
| Giving and meals | After the organization exists; giving outside and inside the app; meals by area, checked by coordinators | [0029](adr/0029-giving-and-meals.md) |
| Architecture | Sojourn's setup, adapted; Arabic first, ready for English | [0011](adr/0011-architecture-from-sojourn.md), [0014](adr/0014-language-ready.md) |
| Study engine | Collections, advanced search, word study, related verses, study panel, surah overview | [0012](adr/0012-study-engine.md) |

## Done so far

| Area | State |
|---|---|
| Repository, build, quality checks, ADR workflow | Done. The CI checks are paused while the app is built and are restored before R1 ships. The docs website is not set up. |
| Spike A (the Mushaf) and Spike B (recitation timings) | Done. Spike B: production credentials serve all 114 surahs of علي جابر with word segments. Quran Foundation's ayah timings do not match the audio, so QUL's are used (ADR 0025). The `recitation` function runs on production. |
| Core foundations: theme, Arabic formatting, navigation, platform adapters, analytics wrapper | Done |
| The Quran engine and content: the bundled database, quote placement, doors, الضياء, search proven on the whole Quran | Done |
| The study engine: morphology, word study, related verses, surah overview, collections, advanced search | Done, without screens |
| Astronomy: the moon, the sun, notable moments, the city list | Done, without screens (the Moon page comes in R1) |
| Design-system components of v8 | Done; restyled when v9 lands |
| Screens | The reader (printed pages of the 1405H Mushaf, selection and the ayah bar, listening, reading settings, font downloads), «التنزيلات» (surahs to listen to offline), the Quran index and smart search, the v8 الذكر tab |
| Audio | Streaming, following the ayah, playing a selection, speed, repeat, background controls |

## Release 1: the opening

Everything that works without live rooms. The workstreams can run side by side; screens follow design v9.

1. **Design v9 and the theme migration.** v9 for R1 is merged in `design/v9/` (ADR 0032).
   - The theme and the components move to the v9 tokens: 17 colour roles, the yellow accent, the new type scale and shapes.
   - *Exit:* the generator reads `design/v9/tokens.json`; every component's screenshots are re-recorded and reviewed in both themes.
2. **The backend for the community.**
   - Sign-in with Google and Apple.
   - The Firestore schema and security rules, with emulator tests.
   - Cloud Functions: review and automatic trust, reports, one-tap moderation with the audit log, announcements, account deletion, and pushes for answers and TikTok lives.
   - The owner-bootstrap script.
   - All of it behind interfaces in `core:firebase` (ADR 0028).
   - *Exit:* rules and function tests pass locally; a member cannot publish unreviewed, edit others' content or set roles (tests).
3. **The main page** (ADR 0031): the moon row, تلاوة اليوم, إذاعة القرآن, the arched doors. One history with the main page at its root; the global mini player.
   - *Exit:* a navigation test reaches every R1 destination in at most three steps.
4. **إذاعة القرآن and the Moon page.** The radio plays the whole Quran on a loop, the same moment for everyone, computed from the clock (no server); one station per licensed reciter. The Moon page is built on the existing engine.
   - *Exit:* two players started at different times report the same position; the Moon page shows the engine's tested values.
5. **المصحف.**
   - Full-screen reading.
   - Search simple by default, advanced options under it, faster (the whole-Quran proofs run with 0 problems).
   - The first-open speed fix.
   - Ayah and word study, surah overview and related-verse screens; collections.
   - The full player with sleep timer. (Offline surah downloads: done, ADR 0034.)
   - *Exit:* Macrobenchmark budgets met (cold start, first open of the Quran, search results within 150 ms, page turn within 100 ms); downloads play offline.
6. **الذكر.**
   - تلاوة الأحزاب: two hizbs a day, shown one at a time, with its own place and the two reminders by the sun.
   - البثوث: the TikTok schedule, «ذكّرني», «مباشر الآن».
   - *Exit:* the hizb flow and live reminders pass their Maestro flows.
7. **المجتمع and الإشراف.**
   - Questions with full threads, «مفيد» and best answer.
   - «اسأل المشرفين», report and block, the house rules, «رأيك».
   - The moderator suite.
   - *Exit:* Maestro flows for asking, review, report and block pass on the emulator.
8. **Outside the app** (assets in `design/v9/`).
   - The تلاوة اليوم, إذاعة القرآن and المصحف widgets (Android and iOS), and the iOS lock-screen circles.
   - App-icon shortcuts, including «شغّل الإذاعة».
   - The notification player for the radio and the recitation.
   - The new app icon, splash and notification icon.
   - *Exit:* widgets update after reading; shortcuts open the right place.
9. **Analytics and privacy.** The consent screen; tracking plan v3 for the courtyard, reviewed by the analytics agent; Crashlytics.
   - *Exit:* the analytics wrapper drops anything outside the plan (tests).
10. **Identity and release.**
   - The domain, then the application id.
   - The privacy policy and «مصادر النص والصوت» (with the licence).
   - Store accounts and listings; Google Play testing (12 testers for 14 days on a personal account); TestFlight.
   - The signed release pipeline.
   - CI checks restored.
   - *Exit:* the R1 checklist below is complete.

## Release 2: the حلقات and desktop

1. **The desktop live-client spike:** LiveKit's web client in a browser view, or its Rust client.
   - *Exit:* a written result in `docs/research/`.
2. **Our LiveKit server** with LiveKit Cloud as the backup, and the runbook `docs/ops/live-server.md`.
   - *Exit:* a test session with 50 simulated listeners stays under the planned load.
3. **The charter,** written by the owner. Applications, حلقات, scoped roles, weekly TikTok hours (backend and rules tests).
4. **`core:realtime`:** join, speak, raise a hand, page sync, the two phases. A session plays in the background through the existing player.
5. **The screens:** الغرف, a session for listener, speaker, host and moderator, a حلقة's page, applying, «حلقتي», and the moderators' applications.
6. **The TikTok frame,** drawn by our server and sent to each حلقة's own account.
7. **The desktop app** (`app:desktop`) for Windows and Mac: the courtyard, the two-page Mushaf, the host console.
   - *Exit:* signed builds in the Microsoft Store and for Mac.
8. **The English interface.**

## Release 3: giving and meals

Needs the registered organization, a bank account, the lawyer's advice on a donation permit, and coordinators for one area.

1. **العطاء:** the website link, bank and CliQ details, the monthly report; giving inside the app after Apple's and Google's approvals.
2. **الإطعام:** requests by area, coordinators, volunteers, the match, delivery and deletion.
   - *Exit:* security-rule tests prove a request's place is visible only to its requester, the coordinator and the matched volunteer.

## Release 4: the study room and friends

1. **The study room** (name to come): الضياء, الفرقان, the topics, «أوقات التسبيح».
2. **Friends and open rooms:** public and moderated. There are no private messages.

## Release checklist for R1

- [ ] Moderators named and given their roles; the owner account bootstrapped.
- [ ] Permission requests sent to the King Fahd Complex and Tarteel (QUL) (ADR 0004).
- [ ] Budget alerts set on Firebase; Firestore rules deployed from `main`.
- [ ] «مصادر النص والصوت» lists every source and licence; privacy policy published.
- [ ] Signing key backed up offline by the owner.
- [ ] Every screen meets the quality bar.
- [ ] CI checks and branch protection restored.

## Owner actions

| When | Action |
|---|---|
| Now | Ask the designer to update T1 (two hizbs a day) and the verse font (Digital Khatt); R2 screens when R1 is under way |
| Now | Choose the domain; send the permission requests to the King Fahd Complex and Tarteel |
| R1 | Name the moderators; open the Google Play and Apple developer accounts; keep the signing-key backup |
| Before R2 | Write the charter; decide the study room's name |
| Before R3 | Register the organization in Jordan (a lawyer advises on the form and on a donation permit); open its bank account; find coordinators for a pilot area |

## Out of scope for now

الفرقان's content, «من نحن وكيف نفهم ديننا», «لماذا تقرأ القرآن», محمد أيوب's recitation, «استمع للكلمة» (unless a licensed source is found), the hidden doors, sharing as an image, recordings of sessions, the in-app YouTube videos. Planned after R1: a «قراءة متصلة» (flowing text) reading mode with adjustable text size, drawn with Digital Khatt (owner, 2026-11-27).

## How to change this plan

Edit this page in a PR. A change that alters a decision in the table above needs a superseding ADR first.
