# 0054 — Accounts, roles and the live's reminders live in Firebase; the voice server stays on the owner's Mac

- **Status:** accepted
- **Date:** 2026-12-26
- **Deciders:** the owner
- **Tags:** live, accounts, privacy, firebase
- **Amends:** [0036](0036-design-v10-final.md) and [0040](0040-roles-and-access.md) (where accounts and roles live), [0045](0045-reminders-are-kept-on-the-phone-and-set-by-its-alarm.md) (the live's reminders)

## Context and problem statement

ADR 0036 and ADR 0040 put accounts and roles in "our own small service", on the owner's MacBook while the live is built, and refused Firebase for roles. The map of stage 5 ([stage-5-map.md](../specs/stage-5-map.md)) put what that means to the owner: an account could be made or read only while the laptop is awake, the names and emails of real people would sit in a file on it, and in stage 5 nobody would be told that a live began until they opened the app. On 26 December 2026 he answered:

> "let's think of a way. An easy way for user and easy to get back their account. Whatever Google or other own approach."
> "accounts can sit in firebase no problem i think."
> "voice server run on my mac"
> "real-time reminders on firebase maybe? With push notification. We need something nice."

## Decision drivers

- Signing in is one press, and an account is never lost with a forgotten password.
- Accounts answer at any hour, not only while one laptop is awake.
- People learn that a live began when it begins.
- The app's privacy promise holds: nothing about what is read or heard, no usage count tied to a person, and the service, not the app, decides who may do what (CLAUDE.md).
- No bill worth the name while the app is small.

## Options considered

1. **Our own service on the MacBook** (ADR 0036, ADR 0040): no cloud; asleep when the laptop is; data on a personal machine.
2. **Firebase for accounts, roles, the schedule and push; the voice server on the Mac.**
3. **Rented hosting for our own service now:** always on, a monthly bill and a server to keep, before anything is proven.

## Decision outcome

**Chosen: option 2.**

- **Sign-in is Google's and Apple's, through Firebase Authentication,** and nothing else: no password of ours, no phone number. A person presses one button and is in; getting the account back on a new phone is signing in again with the same Google or Apple account. Google is built first, on Android; Apple with the iPhone app. This choice was left to engineering by the owner, who may turn it back.
- **An account is a small record in Firestore,** keyed by the sign-in's id: the name the person chose, the number of their picture (one of 36, or none), the eight-digit account number, and the day it was made. The email stays inside Firebase Authentication and is read only by an owner, through a function. Nothing else about a person is kept that the screens do not show them («ما نحفظه عنك» lists it).
- **The service enforces every permission.** The list of owners is a record only the administrator's tools can write; it is never in the repository. Roles (ADR 0040's five levels) are set only by a function that checks who asks, and are carried as claims on the sign-in. Firestore's rules refuse every write a role does not allow, and are tested from outside for each refusal ADR 0040 lists. The app only shows or hides controls.
- **Deleting an account deletes it:** the record, its questions, its device addresses and the sign-in itself, by a function, at once.
- **The live's reminders are pushed** (Firebase Cloud Messaging, which the app already uses to learn of a new version, ADR 0049):
  - «ذكّرني» on a scheduled live subscribes the phone to that live alone; it is told a little before the hour, and again when the live really begins, early or late.
  - A person may ask to be told of every live as it begins. Off until they ask.
  - A person who was given or lost a role is told on their own phones.
  - A message names the reciter and what was announced. It never names a verse being recited: "listeners never see a guessed verse" holds outside the app too.
  - The moon's reminders stay on the phone, as ADR 0045 decided.
- **A person can ask to become a reciter** (the owner, the same day: "we want to add a way for users to request to be reciter. And owner can see them and accept them"). No frame of the design draws it and ADR 0040 has roles given only from above. So:
  - A signed-in member finds «اطلب أن تكون قارئًا» in حسابي. They may add a few words about themselves. One request at a time; they can take it back; they see its state (sent, accepted, declined).
  - Whoever may give the reciter's role (ADR 0040: an owner or a «مشرف أول») sees the requests in «إدارة البيت», newest first, each with the person's name, picture, how long they have been a member and their words, and accepts or declines. Accepting gives the role through the same function that gives any role, so it is written in the record of changes (O5).
  - The person is told of the answer by a push and in حسابي. A declined request says only that it was declined; asking again is possible after a week.
  - A request is kept until it is answered or taken back, then deleted with its words; the record of changes keeps who was made a reciter and by whom, as for every role.
  - Its look is engineering's, from the pieces that exist (M5's request row, O2's rows), logged in `design-requests.md` when it is built.
- **The voice server stays on the owner's Mac** through the trials and the first rehearsals (ADR 0036). The way into it is a pass that a function makes after checking the person's role; the server's own key lives in Firebase's secret store with the Quran Foundation's (ADR 0007).
- **Usage counts are never tied to an account.** The counting library is given no user id, and counting stays off for a person who holds a role (ADR 0039).
- **The iPhone app gets Firebase** for these same uses. It is the one new SDK this decision adds, and it is added by this ADR.

### Consequences

- Good: one press to sign in, nothing to remember, the account back by signing in again.
- Good: accounts, roles and the schedule answer at any hour; people hear of a live when it begins.
- Good: nothing of a person's sits on a personal laptop.
- Bad: every account is held by Google's service. «ما نحفظه عنك» and the sign-in sheet say where it is kept, in plain words.
- Bad: a person without a Google or an Apple account cannot sign in. Reading, listening, the radio and listening to a live need no account, so they lose asking, speaking and roles only. A sign-in by a link sent to an email can be added if this is felt.
- Bad: the live's rules run in two places, the phone and the functions; they are the same shared code, tested once, and the functions are the ones that are believed.
- Neutral: the cost was not measured. As far as engineering knows the free allowances cover an app of this size; the accounts' trial reads Firebase's own prices and writes down what a month of a thousand people would cost.
- Neutral: the third trial of the plan becomes "accounts and roles on Firebase": a sign-in from its first press to its end, a role given and refused, the rules tried from outside, the pass into the voice server, an account deleted.
- **Owed:** each change to the owner's Google project (switching on Authentication and Firestore, deploying rules and functions) is made on his word for that step. The privacy review of accounts ([the map](../specs/stage-5-map.md), decision 6) is written by engineering at his request; it does not replace a lawyer's reading before the stores.

### Confirmation

- A test from outside, for each role and each refusal of ADR 0040, against the rules and the functions.
- A test that an account's deletion leaves nothing behind.
- A check that no file in the repository holds an owner's email or a key.
- The trial's written result in `docs/research/`.

## Links

- [stage-5-map.md](../specs/stage-5-map.md), "What is the owner's to decide or do"; ADR [0005](0005-firebase-blaze-push-notifications.md), [0039](0039-usage-data-v10.md), [0048](0048-firebase-on-android-usage-counts-and-crash-reports.md), [0049](0049-the-word-that-a-version-is-published.md)
