# 0039 — Usage data for design v10: what we measure, and how it becomes decisions

- **Status:** accepted
- **Date:** 2026-12-23
- **Deciders:** Mohammad Abu Lubad (owner), the designer, Claude
- **Tags:** analytics, privacy
- **Amends:** [0008](0008-analytics-and-crash-reporting.md), [0020](0020-analytics-v7.md)

## Context and problem statement

The owner wants to improve the app from what people do with it, without waiting for a report or a review: which screens are used and which are not, what is easy to find, what is useful, and where people stop. He also wants people told, and counted only if they allow it. The existing tracking plan (v2) was written for design v8: tabs, doors, the hizb, a community. Design v10 has none of them, and its answers settle how consent is asked: one switch, off until turned on, with these words under it: counts of what is used, and the words of searches that found nothing; no name, no place, and nothing about what is read (ADR 0038).

## Decision drivers

- A number must lead to an action, or it is not worth collecting.
- What the app tells the person under the switch must be exactly true.
- Nothing is sent without the switch, and nothing about what a person reads is sent at all.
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
- **Consent is the switch of ADR 0038.** It covers usage counts and crash reports together. ADR 0008's question at first launch is gone.
- **Searches that find nothing** stay as ADR 0020 decided: the words only, through a separate place that keeps no link to a phone or a person, for six months. New here: they are sent after a random wait and kept with the week only, so they cannot be matched by time with the phone's own events.
- **What Firebase adds by itself is said, not hidden:** its own events, a random number for each install, the phone's model and language, and a country taken from the connection. Its finer location is turned off.
- **Not used in v10:** Remote Config (there is no layout to switch), the ease question, and task timing. No A/B tests, as before.
- **In code:** `core:analytics` holds the plan's events as types. It knows nothing of Firebase; the sink that sends to Firebase is added with the switch (plan, stage 1b).

### What stays open

**How many people the numbers will speak for.** The switch is four screens deep and off, so few will ever turn it on; those who do are not typical; and قُرآن, which uses no service, would be dark. As designed, the plan cannot be counted on. It says so, reports every month how many people it speaks for, and leans on what needs no switch (the service's totals, the stores' pages, «رأيك») until the owner decides whether one quiet line may point people to the switch.

**The switch's words.** They say «لا موقع», and we send none; but Firebase records a country from the connection. The words are put to the owner and the designer.

### Consequences

- **Good:** each number has a decision attached before it is collected.
- **Good:** what the switch's words promise is checked by tests: nothing before the switch, no reading position, no place, no free text.
- **Bad:** v2's reading questions (which pages, where people stop) can no longer be answered. That is the price of the promise.
- **Bad:** with the switch as designed, the plan may speak for too few people to be read. Mitigated only by the owner's decision above.
- **Neutral:** the events of v2 are removed from code; none was ever sent.

### Confirmation

- `TrackingPlanTest`: every event, parameter, value and user property in code is in the plan.
- `TrackingPlanTest` also checks the other direction, event by event: what the plan lists, the code sends.
- `AnalyticsTest`: nothing is sent while the switch is off, or for a person who holds a role; no parameter is named after a reading position, a place or a role; user properties carry codes only; no event uses a name Firebase keeps for itself; only the unlinked record carries words.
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
