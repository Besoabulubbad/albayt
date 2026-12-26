# 0056 — The provider's full name is kept with the account, so that a search finds it

- **Status:** proposed
- **Date:** 2026-12-26
- **Deciders:** the owner; written by engineering from his answer as the main session passed it on
- **Tags:** accounts, privacy, firebase
- **Amends:** [0054](0054-accounts-roles-and-live-reminders-on-firebase.md) (what an account's record holds)

## Context and problem statement

ADR 0054 lists an account's record: the name the person chose, the picture's number, the account number, the day it was made. It says that "nothing else about a person is kept that the screens do not show them". The owner's page finds a person "by the name people see, the full name, the account number, or the whole email" ([realtime.md](../specs/realtime.md)), and shows the full name to the roles the rules name. The full name comes from Google or Apple and Firebase Authentication keeps it by itself; Authentication cannot be searched by a name. The plan of the accounts' trial asked what to do with it ([accounts-on-firebase.md](../research/accounts-on-firebase.md), open question 3). On 26 December 2026 the owner answered, as it reached engineering: keep it, give it its row in «ما نحفظه عنك», and it may be copied into the database so that a search finds it.

This ADR is **proposed**: engineering did not hear the answer itself. Whoever did marks it accepted, or corrects it.

## Decision drivers

- An owner finds a person by the name they know them by.
- Nothing is kept that the person is not told of.
- Who sees what is decided by the shared rules, in one place.

## Options considered

1. **Keep the full name, copied into the account's record.**
2. **Keep it in Authentication alone:** shown, never searched.
3. **Empty it at the first sign-in,** as the photo's address is.

## Decision outcome

**Proposed: option 1.**

- **The account's record gains two fields:** `fullName`, as the provider gave it and kept as the rules keep any name; and `fullNameKey`, the same without its letters' case, which is what a search looks for. A provider that gives no name leaves both empty.
- **The record is read by its person alone,** as before. No other document holds a full name.
- **It follows the provider.** It is copied at the first request after each sign-in, from the provider's own part of the sign-in.
- **It is found whole or not at all:** by the whole full name, whatever its letters' case; never by a part of it.
- **It goes with the account:** deleting the account deletes the record, and the name with it.
- **«ما نحفظه عنك» gains a row** for it, which says who sees it. The row is built with the app's side.
- **Who is shown it stays the rules' to say** (`seesFullNames` of `:core:live`): an owner and a «مشرف أول», as [ADR 0041](0041-round-2-and-the-apps-own-update.md) decided. **Open:** the answer as it reached engineering says "shown to owners only". If that is meant as said, `seesFullNames` becomes the owners' alone and ADR 0041 is amended by the acceptance of this one; the functions follow the rule and need no change. The row's words wait on it.

### Consequences

- Good: an owner's search finds a person by their full name, with one reading of the database.
- Good: the functions no longer ask Authentication for anyone's name; they ask it for emails only, and only for an owner.
- Bad: one more thing of a person is in the database, in Belgium, beside Authentication's copy in the United States. It is the person's own record, read by them alone.
- Bad: a full name is what its provider says. A person corrects it at Google or Apple, and it follows at their next sign-in.

### Confirmation

- The emulator's tests: the name kept, following the provider, read by its person alone, in no other document, found by the roles the rules name and by nobody else; gone with the account.

## Pros and cons of the options

### 1. Copied into the record

- Good: searched; one place for what an account is.
- Bad: kept twice.

### 2. In Authentication alone

- Good: kept once.
- Bad: never found by it, which the owner's page promises.

### 3. Emptied

- Good: the least kept.
- Bad: an owner gives a role to a name the person chose, and nothing more.

## Links

- [accounts-on-firebase-emulator.md](../research/accounts-on-firebase-emulator.md), "The full name"; [live-rules.md](../specs/live-rules.md), "Roles"; ADR [0040](0040-roles-and-access.md), [0041](0041-round-2-and-the-apps-own-update.md), [0054](0054-accounts-roles-and-live-reminders-on-firebase.md).
