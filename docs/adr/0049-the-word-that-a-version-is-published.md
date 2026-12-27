# 0049 — A phone is told at once when a version is published

- **Status:** accepted
- **Date:** 2026-12-24
- **Deciders:** the owner (asked for it on 23 December 2026), Claude (how it is built)
- **Tags:** update, notifications, firebase, privacy

## Context and problem statement

The app that is handed out as a file updates itself (ADR 0010, ADR 0041). It learns of a version when it is opened, and from a check in the background about twice a day. On the owner's phone, with the first update, that meant hours before a published version was offered. He asked that the phone learn of it at once. ADR 0005 had named a push for app updates; this record says how it is built now that the app updates itself, and what it costs in privacy.

## Decision

- **One message, to everyone who listens.** When a version is made the newest (for everyone, or for early versions), one Firebase Cloud Messaging data message goes to a subject: `updates`, or `updates-early` for phones whose «النسخ المبكرة» is on. It says "a version is published" and the version's number, and nothing else. It shows nothing by itself.
- **The phone then does what its own check does.** It asks for the small file, and when that brings a version it did not know, it shows the update's notification (U6); the line is on the main page when the app is opened. The check twice a day stays as the net under it, for a phone without Google's services or one that missed the message.
- **The word may come before the file.** The published file's fixed address follows a new version within a minute or two. So the function waits until it sees the version there before it sends, and a phone that was told of a version and finds less looks again a few times, half a minute apart. *Amended, 27 December 2026: a phone that is told of a version and does not find it at the fixed addresses asks for that version's own small file (`…/releases/download/v0.19.1/latest.json`), whose address never names another version. GitHub serves the fixed addresses from many places that do not change at the same moment: with 0.19.1 the function already saw the version, and the owner's phone in Amman was still given the one before, for 92 seconds. The word's subject says whom the version is for, so the word sent to early versions says nothing to a person who has left them. Looking again stays, for a phone that reaches neither.*
- **Sent by a function, with no key anywhere.** `announceUpdate` runs as the Firebase project itself, so no key is kept on a machine or in the repository's secrets. `tooling/release/promote.sh` calls it after a promotion. The function trusts nothing it is given: it reads the two published small files itself and sends their numbers. Called out of turn, it only repeats what phones already know, and a phone does nothing with the number of a version it already is. It answers twice a minute at most.
- **A failure never undoes a promotion.** If the function cannot be reached, the script says so and the version is still published.
- **Only the app that updates itself listens,** and only in a build that was given the app's Firebase settings. The store's build has no part of this.
- **What it costs.** To listen, Firebase's messaging gives the install a random number and keeps it while the app is installed. The app never reads it and no account is tied to it. *Amended, 26 December 2026 ([ADR 0054](0054-accounts-roles-and-live-reminders-on-firebase.md), "what a phone is told of an account"): for a signed-in person who lets the app notify of their account, the app reads that number and the service keeps it with the account, for sending and nothing else. For everyone else both still hold. The word itself is unchanged: it goes to a subject, and the pinned messaging library makes a subscription under the install's own registration either way ([realtime.md](../specs/realtime.md), "The update's word, with the phone registered by its install's number").* This holds also for a person who turned usage counts off, since the update's word is not a count. «ما نحفظه عنك» says so, in a group of its own, «ليصلك خبر التحديث». Turning usage counts off deletes the install's number (ADR 0048); Firebase then gives it a new one, and the app listens again under it.

## Consequences

- Good: a published version reaches phones within minutes, without anyone opening the app.
- Good: no key to guard. The key the owner made for this on 24 December is not needed and can be deleted in the Firebase console.
- Bad: every install of the handed-out app is known to Firebase's messaging by a random number, whatever the usage switch says.
- Bad: anyone who finds the function's address can make it send, at most twice a minute. Phones ignore what they already know.
- Owed: the iPhone, which the stores update.

## Confirmation

- `firebase/functions/test/announce.test.ts`: each subject is told what its own file publishes; early is never told of less than everyone; it waits for the version it was told of; the number sent is never the caller's.
- `UpdateCheckWorkerTest`: told of a version the file does not show yet, the check looks again, and not for ever; finding it, the person is told once.
- `ToldOfAVersionTest`, `HttpVersionPlaceTest`: told of a version the fixed addresses do not name yet, its own address is asked and it is offered at once; an address that is silent or names another version changes nothing; the word to early versions is not followed by a person who has left them.
- `UpdateModuleTest`: only the word of a newer version asks for a check, and once.
- On the emulator, after the function is deployed: a promotion's message arrives and the update's notification shows without the app being opened.

## Links

- ADR [0005](0005-firebase-blaze-push-notifications.md), [0010](0010-self-updating-apk.md), [0041](0041-round-2-and-the-apps-own-update.md), [0043](0043-the-working-rhythm.md), [0048](0048-firebase-on-android-usage-counts-and-crash-reports.md)
- [Firebase Cloud Messaging: topic messaging on Android](https://firebase.google.com/docs/cloud-messaging/android/topic-messaging)
