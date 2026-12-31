# 0061 — Google Play begins as a closed test, without the live, signed with our own key

- **Status:** accepted, 29 December 2026. The order of the steps is the owner's. Asked in one question whether to keep the app's id for good and to give Google a sealed copy of our signing key, the owner answered "Yes keep it". The id is settled by that. The copy of the key is sealed only when the owner brings Google's encryption key from the console, and it is the owner who gives it there
- **Date:** 2026-12-29
- **Deciders:** Mohammad Abu Lubad (owner), Claude
- **Tags:** release, android, distribution, privacy
- **Amends:** [0010](0010-self-updating-apk.md) (what the `play` build does about a new version) and [0039](0039-usage-data-v10.md) (when the lawyer reads: before the app is open to everyone in a store, and no longer before the first upload. The contributor terms and `USING.md`, which [0053](0053-the-work-serves-its-community-and-is-used-with-our-word.md) puts before the same lawyer, go with it)

## Context and problem statement

Google verified the project's developer account on 29 December 2026. The owner asked whether to finish everything first or to begin with testers, and said yes to beginning ("Yes prepare it", the same day). Google lets a personal account publish for everyone only after a closed test in which at least twelve people took part for fourteen days in a row. Beginning settles two things. The app's id is fixed for good in the moment the app is made in Google's console. The key that phones will know the app by can be changed until the app is opened to everyone, but every tester would then have to remove the app and install it again.

## Decision drivers

- A person who has the app from GitHub can move to the store's without losing notes, bookmarks and collections.
- Nothing is in the store that is still on trial in one house.
- A lost password or a lost laptop does not end the app.
- What Google is told about the app is what the app does.

## Options considered

**When:** (1) finish the live, the English interface and the lawyer's reading, then upload; (2) a closed test now with what everyone has today, and the rest while people test.

**What signs the app that phones get:** (a) a key that Google makes and keeps; (b) our own key, of which Google is given a copy; (c) no signing by Google, which it no longer offers to a new app.

**The live:** (x) in the store's build from the start, on a rented server; (y) not in it until people outside the house can join.

## Decision outcome

**Chosen: a closed test now (2), with our own key (b), without the live (y).**

| | |
|---|---|
| What is sent | The `play` build: the Mushaf, the search, listening and its downloads, the shelf, the radio, the moon, the settings. No live, no sign-in, no messages from us, no updater of its own |
| Its id | `app.albayt`, as ADR 0037 has it. **It is final once the app is made in the console,** which now asks for it there |
| Its key | The key that signs the app on GitHub, given before the first tester installs anything. Google is given a copy, sealed for Google by Google's own tool, and signs with it what phones download. It is the way Google describes for an app that is also handed out elsewhere |
| What we sign the upload with | A second key, for this alone. If it is lost or leaks, Google replaces it on request, and no phone notices |
| A new version | The store brings it. The app asks nobody and shows no line about it; الإعدادات says «يصلك الجديد من المتجر الذي نزّلت منه البيت.» Play's in-app updates library, which ADR 0010 had in mind, is not added |
| Its number | A version for everyone or for the store ends in `.0`; an early version with the live of one house takes the same number and ends in `.1` |
| Before it opens to everyone | The lawyer's reading, the answers to the two letters about the word data and the page's fonts, and the store's own pages in order |

**Why our own key.** Android puts one app over another only when the same key signed both. With a key of Google's own, everyone who has the app today would have to remove it first, and what they keep on the phone would go with it. And Google now ties an app's id to its verified maker by the key that signs it, for files handed out outside its store too, and will check it on phones everywhere from 2027 ([developer verification](https://developer.android.com/developer-verification)): one id with one key passes that check in both places.

**Why the numbers.** The live's version is the higher of the two, so the store can never put a version without the live over one that has it.

### Consequences

- **Good:** a phone moves from GitHub's file to the store's by installing it, and keeps everything. Tried on an emulator over 0.19.1.
- **Good:** the fourteen days run while other work goes on.
- **Bad:** Google holds a copy of the key that signs the app everywhere, GitHub's file too. It is held as Google holds the keys of nearly every app; and whoever could misuse it could already reach phones through the store.
- **Bad:** for the weeks of the test the app is in a store with its privacy pages read by no lawyer. Those who use it then were asked by the owner in person, and nobody else can install it from there.
- **Bad:** the id says nothing of a domain we own. If a domain is bought later, the id stays as it is.
- **Neutral:** two pages of the app (الإعدادات and «ما نحفظه عنك») and the site's privacy page had to say what a copy from a store does. They do since this change.

### Confirmation

- `checkPlayReleaseStoreRules` reads what the store's build is made of and what its manifest asks: no updater, no sign-in, no voice, no receiver of our messages, and none of their permissions.
- `tooling/store/build.sh` makes the file that is uploaded. It refuses a number that is not between everyone's and the early version's, a permission that is not on its list, a word in the store's page that the store would refuse, and a file that the upload key did not sign. `tooling/store/trial.sh` then tries that file on an emulator as the store would serve it, over the version everyone has.
- `StoreCopyTest` and `PrivacyPageRowTest` hold what الإعدادات and «ما نحفظه عنك» say in the store's copy.

## Pros and cons of the options

### Finish first, then upload

- Good: one opening, with everything in it.
- Bad: the fourteen days cannot be hurried afterwards, and nobody but the owner has used the app until then.

### A key that Google makes

- Good: ours never leaves the owner's machine.
- Bad: the two ways of getting the app could never replace each other; whoever has it loses what they keep.

### The live in the store's build

- Good: the store shows all of the app.
- Bad: it asks for the microphone, an account and an address outside the house, none of which is ready for strangers.

## Links

- Google Play: [testing requirements for new personal accounts](https://support.google.com/googleplay/android-developer/answer/14151465), [signing](https://support.google.com/googleplay/android-developer/answer/9842756), [user data](https://support.google.com/googleplay/android-developer/answer/10787469)
- [google-play.md](../guides/google-play.md): how it is built, tried and sent
- ADR [0037](0037-one-name-albayt.md), [0039](0039-usage-data-v10.md), [0041](0041-round-2-and-the-apps-own-update.md), [0053](0053-the-work-serves-its-community-and-is-used-with-our-word.md), [0058](0058-the-voice-server-and-its-library.md)
