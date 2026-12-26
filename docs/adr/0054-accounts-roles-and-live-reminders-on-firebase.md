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
- **A person can ask to become a reciter, with a full request and a conversation** (the owner, the same day: "we want to add a way for users to request to be reciter. And owner can see them and accept them", and then: "it will be like a full request, because we need to speak with them maybe in app chat. And the request have good information about the reciter what he's looking for"). No frame of the design draws it, and ADR 0040 has roles given only from above. So:
  - **The request.** A signed-in member finds «اطلب أن تكون قارئًا» in حسابي. It is a page, not a line: what they would like to recite and for whom; what they are looking for in reciting here; ~~the reading they recite in (the riwayah);~~ what they have recited for others before; the days and hours that suit them, with their time zone taken from the phone. Every answer is the person's own words; nothing is asked that the page does not say why it asks. No phone number, no address, no document. **The question about the reading is struck** (the owner, 26 December 2026, in Arabic; in substance: "the matter of the riwayah in the recitation: drop it, and take it out of the radio; we do not want to speak of it in the app"): the page asks four questions, the service takes and gives no such answer, and the app names no riwayah anywhere.
  - **The conversation.** Each request has one conversation between the person and whoever may give the reciter's role (ADR 0040: an owner or a «مشرف أول»). Text only. Either side can write while the request is open; each is told of a new message by a push that says only that there is one. It is how a time to listen to the person is agreed.
  - **Hearing them.** A reciter is judged by ear. The way to hear a person is the app's own live: a room that only the person and those who answer the request can enter, opened from the request. Nothing is recorded there either. Proposed by engineering and taken by the owner the same day ("good idea for live room with reciter"); a recorded sample attached to the request was the other way, and was not taken because the app records no voice anywhere.
  - **Its states:** being written, sent, in conversation, accepted, declined, taken back. One request at a time. The person sees its state and can take it back at any moment.
  - **Answering.** Those who may answer see the requests in «إدارة البيت», newest first: the person's name and picture, how long they have been a member, and the whole request with its conversation. Accepting gives the role through the same function that gives any role, so it is written in the record of changes (O5). Declining can carry a sentence; asking again is possible after a week.
  - **What is kept, and until when.** The request and its conversation are kept while it is open and for thirty days after its answer, so that a person can read why; then both are deleted. Taking a request back deletes them at once. The record of changes keeps only who was made a reciter and by whom, as for every role. Only the person and those who may answer can read any of it; the rules refuse everyone else, and that refusal is tested.
  - **Its look** is engineering's, from the pieces that exist (the form's fields, the chat's bubbles of L4, M5's request row, O2's rows), logged in `design-requests.md` when it is built. It is a version of its own in the map's cut, after حسابي signed in and the owner's page.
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
