# 0026 — «البيت»: one courtyard of wings, built in four releases

- **Status:** superseded by [0036](0036-design-v10-final.md)
- **Date:** 2026-12-06
- **Deciders:** Mohammad Abu Lubad (owner), Claude
- **Tags:** product, identity, navigation, scope, community
- **Supersedes:** [0002](0002-first-apk-scope.md) (first-APK scope), [0019](0019-app-name.md) (the name)
- **Amends:** [0018](0018-design-v7.md) and [0022](0022-design-v8.md) (the four tabs, grades, videos), [0006](0006-community-users-and-permissions.md) (public points)

## Context and problem statement

On 6 December 2026 the owner reimagined the app as «البيت», a virtual house built around the Quran (البقرة ١٢٥).
- **The house is simple.** One place to read and study the Quran, keep the daily hizb, ask in a respected community, and later listen to live recitation, give, and help feed people.
- **Its values come from the verse:** a place people return to, safety, and a house kept clean.
- **What it changes:** the name, the navigation (four tabs were too much for ordinary users), and the scope of the first release. That release was to ship every designed area at once (ADR 0002).

The owner settled 24 decisions in one review. This ADR records those about the product's shape. [0027](0027-halaqat-live-rooms.md) to [0030](0030-licence-polyform-noncommercial.md) record the rest.

## Decision drivers

- Ordinary users, including people who rarely use apps, must find their way without learning a tab bar.
- The product will grow (live rooms, giving, meals, a study room) without crowding the first screen.
- Release 1 must not wait for parts that need a server for live audio, a desktop app or a legal organization.
- Everything already built (the Mushaf, search, study engine, player, hizb data) moves in unchanged.

## Options considered

1. **Keep the four tabs** (v8).
2. **One flat screen of tiles**, no tab bar.
3. **A courtyard with wings:** one landing page with a centre for what matters now and a few wings around it, each with its own tools and rooms.

## Decision outcome

**Chosen: option 3, the courtyard**, because it is as simple as one screen and still has room for every later wing (owner, 2026-12-06).

**The name.** The app is «البيت», with a store subtitle such as «البيت: القرآن والتلاوة». Its copy never calls it «بيت الله». The display name changes with design v9. A domain is chosen first, then the application id is set from it before the first store upload. Until then `app.qurancommunity` (ADR 0021) stays.

**The courtyard (الصحن).**
- **The landing page:** search in the Quran at the top. The centre shows what matters now: a followed live session, today's hizb, or where reading stopped. The wings are around it. حسابي sits in a corner. The mini player is on every screen.
- **No tab bar.** Anything is at most three steps away (courtyard, wing, tool or room).
- **The wings:**
  - **المصحف:** the Mushaf and its tools, R1.
  - **الذكر:** التلاوات (the daily hizb and listening), البثوث (lives on TikTok), and from R2 الغرف (the حلقات, ADR 0027), R1.
  - **المجتمع:** R1.
  - **الإشراف:** staff only, R1.
  - **العطاء:** giving and meals, R3 (ADR 0029).
  - **A study room:** الضياء, الفرقان, the topics and the moon. R4; its name is chosen later.

**Four releases**, each opened by a gate:

| Release | Content | Gate before it |
|---|---|---|
| R1 | The Quran and its tools, the daily hizb, the player in the app and the notification, offline surah downloads, widgets and shortcuts, the moderated community and moderators' tools, lives announced on TikTok | The Firebase backend and its rules tested, moderators named, store accounts open |
| R2 | الحلقات: live voice rooms with the synced Mushaf (ADR 0027); the desktop app (ADR 0028) | R1 stable, the charter written, our LiveKit server running with its backup, the desktop spike done |
| R3 | Giving and meals (ADR 0029) | The organization registered, a bank account, a donation permit if required, area coordinators |
| R4 | The study room; friends and open rooms | The content of الفرقان ready, moderators for open rooms |

**Platforms in R1:** Android (the direct APK and Google Play), then iPhone through TestFlight and the App Store once its account is ready.

**The community in R1**, amending ADR 0006 and ADR 0022:
- **Content:** text and verses only. No photos, initials instead of profile pictures, links reviewed.
- **Points:** no public points or grade badges. Trust levels stay for moderation, shown as a quiet mark.
- **Block** sits beside report everywhere a member appears.
- **No private messages, now or later.** Friends and open rooms (R4) are public and moderated.
- **No age limit in the app.** The stores list it for a general audience of 13 and over.

**Also decided:** the moon and «أوقات التسبيح» move to the study room (the engine is kept), and v8's in-app YouTube videos are left out for now.

### Consequences

- **Good:** one simple entry point, and later releases add wings without redesigning it.
- **Good:** R1 depends only on Firebase, which we already run; live audio, desktop and the organization gate later releases.
- **Bad:** design v9 is needed before R1 screens are built. The brief is `design/BRIEF-v9.md` (it left the tree with the v9 design; the history holds it). Until it lands, work continues on parts no design change touches: the backend, downloads, speed.
- **Bad:** finished work on the tab shell is replaced. Navigation becomes one history with the courtyard at its root, and the reader-plan item "tabs in the reader" is dropped.
- **Neutral:** the tracking plan is reviewed for the new structure (ADR 0020) by the analytics agent before R1.

### Confirmation

- Design v9's `SCREENS.md` uses the ids and release tags of the brief.
- A navigation test asserts that every R1 destination is reachable from the courtyard in at most three steps.
- `docs/plan.md` is organised by these releases and gates.
