# 0039 — Usage data for design v10: what we measure, and how it becomes decisions

- **Status:** accepted, its screens' words amended by [0042](0042-design-v10-final-package.md), and when the lawyer reads by [0061](0061-google-play-first-as-a-closed-test-without-the-live.md)
- **Date:** 2026-12-23
- **Deciders:** Mohammad Abu Lubad (owner), the designer, Claude
- **Tags:** analytics, privacy
- **Amends:** [0008](0008-analytics-and-crash-reporting.md), [0020](0020-analytics-v7.md)

## Context and problem statement

The owner wants to improve the app from what people do with it, without waiting for a report or a review: which screens are used and which are not, what is easy to find, what is useful, and where people stop. The existing tracking plan (v2) was written for design v8: tabs, doors, the hizb, a community. Design v10 has none of them, and its answers gave usage data one switch, off until turned on, with these words under it: counts of what is used, and the words of searches that found nothing; no name, no place, and nothing about what is read (ADR 0038). A switch four screens deep and off would count almost nobody. Told this, and told what the other choice risks, the owner decided on 23 December that collection is **on by default**.

## Decision drivers

- A number must lead to an action, or it is not worth collecting.
- What the app tells the person under the switch must be exactly true.
- The numbers must speak for enough people to be read.
- Nothing about what a person reads is sent at all, and a person can stop all of it in one tap.
- The plan must be enforceable by tests, not by care.

## Options considered

1. **Keep plan v2** and drop the events of removed features.
2. **A new plan for v10,** built around four questions for every screen, with fixed rules for reading the numbers.
3. **No usage data;** rely on the stores and on «رأيك».

## Decision outcome

**Chosen: option 2.** The plan is [docs/analytics/tracking-plan.md](../analytics/tracking-plan.md), v3.

- **Four questions for every place and feature:** is it used (reach), is it easy to find (reach, read with the door people came through), is it useful (return, and success of its task), and what is in the way (dead ends, refusals, failures).
- **A fixed reading.** Reach and return place each named feature in one of four cells, and each cell has its action; between the bars nothing is changed. The bars start as stated numbers and are set once from the first month. A line with too few people behind it is left blank.
- **A rhythm:** after each release, every month, every three months, each with a place where it is written.
- **Stricter privacy than v2:**
  - nothing about what is read or heard: no surah, ayah, page, juz or hizb in any event, only how long and how much, in buckets;
  - no place from us: not the city, and no longer the kind of location source;
  - **people who hold a role are never counted.** An owner, a moderator and a reciter are few and known, so their events would point at a person. Their work is understood from the service's totals and by asking them;
  - usage events are never joined to the service's records, and what the service already counts (a question's subject, a message to the team) is not sent from the phone.
- **Collection is on by default** (owner, 2026-12-23). The switch of ADR 0038 stays, and now turns it off. It covers usage counts and crash reports together. This reverses ADR 0008's "consent first" and ADR 0038's "off until turned on".
  - People are told: one line on the main page in the first week, and plain words beside the switch.
  - Turning it off stops collection at once and asks for what that phone sent before to be deleted. Nothing is sent afterwards, so there is no record of who turned it off.
- **Searches that find nothing** stay as ADR 0020 decided: the words only, through a separate place that keeps no link to a phone or a person, for six months. New here: they are sent after a random wait and kept with the week only, so they cannot be matched by time with the phone's own events.
- **What Firebase adds by itself is said, not hidden:** its own events, a random number for each install, the phone's model and language, and a country taken from the connection. Its finer location is turned off.
- **Not used in v10:** Remote Config (there is no layout to switch), the ease question, and task timing. No A/B tests, as before.
- **In code:** `core:analytics` holds the plan's events as types. It knows nothing of Firebase; the sink that sends to Firebase is added with the switch (plan, stage 1b).

### What this choice risks

Written at the owner's request, so the decision is made with open eyes. None of this is legal advice.

- **Europe and the United Kingdom.** Their rules ask for a person's yes before an app stores or reads this kind of data on a phone. On by default does not meet that.
- **A Quran app's usage says something about religion.** Many laws protect that kind of data most strictly and ask for a clear yes first. Jordan's 2023 data protection law is believed to be among them.
- **Google's own terms** for Firebase ask for consent from people in Europe.
- **The stores** ask that the store page declares what is collected. That is done in stage 7.
- **Children.** The app has no age limit, and both stores have stricter rules where children are among the users.

**What lowers the risk, all of it built:** no identity; nothing about what is read; no place sent by us; people who hold a role never counted; people told in the app; one tap to stop; the phone's earlier data deleted when they do.

**What would remove most of it,** if a lawyer or a store asks: keep it on by default, except where the law asks for a yes first, and ask there. The code allows it: the switch's starting state is one value.

**Before the first store upload** the owner has a lawyer read this section (plan, stage 7).

### What stays open

- **The words.** The design's line on the main page (H1f) and the words beside the switch say that nothing is sent until the switch is turned on. They must now say that counting is on and how to stop it. Asked of the designer.
- **The switch's «لا موقع».** We send no place, but Firebase records a country and a region from the connection. The words are put to the owner and the designer.

### Consequences

- **Good:** each number has a decision attached before it is collected.
- **Good:** what the switch's words promise is checked by tests: nothing before the switch, no reading position, no place, no free text.
- **Bad:** v2's reading questions (which pages, where people stop) can no longer be answered. That is the price of the promise.
- **Good:** with collection on by default the plan speaks for nearly everyone, so its numbers can be counted on.
- **Bad:** the legal risk above, accepted by the owner and to be read by a lawyer before the first store upload.
- **Neutral:** the events of v2 are removed from code; none was ever sent.

### Confirmation

- `TrackingPlanTest`: every event, parameter, value and user property in code is in the plan.
- `TrackingPlanTest` also checks the other direction, event by event: what the plan lists, the code sends.
- `AnalyticsTest`: collection starts on; nothing is sent once the switch is off, or for a person who holds a role; turning it off forgets the phone once; no parameter is named after a reading position, a place or a role; user properties carry codes only; no event uses a name Firebase keeps for itself; only the unlinked record carries words.
- From stage 1: every screen the navigation can open has a `screen_name`, or the build fails.
- Every change to the plan is reviewed by the analysis agent. Its review of this plan removed the events of moderators and reciters, the count of pages read and a name Firebase would have dropped, and added what Firebase collects by itself.

## Pros and cons of the options

### 1. Keep plan v2

- Good: little work.
- Bad: its questions are about screens that no longer exist, it sends reading positions the switch now promises not to send, and it has no rule for turning numbers into actions.

### 2. A new plan for v10

- Good: answers the owner's four questions directly, and is true to the switch's words.
- Bad: the code's event list is rewritten before any event was used.

### 3. No usage data

- Good: nothing to explain to anyone.
- Bad: the app would be improved by guesswork, and a hidden feature would look the same as an unwanted one.

## Links

- [The tracking plan](../analytics/tracking-plan.md); [Firebase Analytics privacy controls](https://firebase.google.com/docs/analytics/configure-data-collection)
- [0008](0008-analytics-and-crash-reporting.md), [0020](0020-analytics-v7.md), [0038](0038-design-v10-answers.md)
