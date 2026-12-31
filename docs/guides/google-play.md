# The app on Google Play

How the store's version of البيت is made, tried and sent, and what Google is told about it ([ADR 0061](../adr/0061-google-play-first-as-a-closed-test-without-the-live.md)). The file handed out on GitHub has its own guide: [release.md](release.md).

## In short

1. `tooling/store/build.sh 0.22.0 <folder>` makes the file from a commit of `main`, and refuses one that should not go there.
2. `tooling/store/trial.sh <folder>/albayt-0.22.0.aab` tries it on an emulator as the store would serve it, over the version everyone has.
3. A person uploads it in Google's console. Nothing here speaks to the store by itself, and nobody presses its buttons but the owner of the account.
4. Google asks a new personal account for **a closed test: at least twelve people who stay in it for fourteen days in a row.** Only then may the app be opened to everyone.

## What the store's version is

The `play` build: the Mushaf, the search, listening and its downloads, the shelf, the radio, the moon, the settings. It has no updater, no sign-in, no live and no messages from us, and `checkPlayReleaseStoreRules` fails a build that holds any of them. What it asks of a phone is listed, each with its reason, in [`tooling/store/permissions.txt`](../../tooling/store/permissions.txt).

**Its number** ends in `.0`: `0.22.0`. The early version with the live of one house takes the same code and ends in `.1`. The store's number is always above everyone's on GitHub, so that a person can move to the store, and always below the early version's, so that the store never takes the live from a phone that has it. `build.sh` asks GitHub for both and holds to it.

**Its commit** is marked with a tag once it is uploaded: `play-0.22.0`. It does not begin with `v`, which would start a release on GitHub.

## The id and its key

- **The id is `app.albayt`, for good.** Google asks for it when the app is made in the console, and from then on it cannot be changed, deleted or used again.
- **The key that phones see** is the one that signs the app on GitHub. Google is given a copy, sealed so that Google alone can open it, and signs with it what the store serves. It must be given before the first tester installs the app.
- **The upload key** is another one, for the upload alone. Its public fingerprint is in [`tooling/store/upload-certificate.sha256`](../../tooling/store/upload-certificate.sha256). If it is lost, a new one is made and Google is asked, in the console, to take it instead.
- **Both keys** are in the owner's folder of keys, outside the repository, with their passwords, and are copied to a second place by the owner. Neither is ever in the repository, in a message or in a log.
- **The app is registered as ours** under Android developer verification, with the release key's fingerprint, before the app is made in the console. From 2027 Android checks this on phones everywhere, for the file from GitHub too.

Two scripts serve these steps. Both name the release key through the environment, as [a release](release.md) does:

```bash
tooling/store/proof.sh <the console's words, in a file> <proof.apk>              # shows Google that the id is ours, if it asks
PEPK=<pepk.jar> tooling/store/seal-key.sh <encryption_public_key.pem> <sealed.zip>   # the copy of the key; only on the owner's word
```

`pepk.jar` and the public key it seals with come from the console's own page (Protected with Play > Play Store distribution > Go to Play app signing > Change key). `seal-key.sh` was tried with a key made for the trial, never with the real one.

## Making the file

```bash
cd <a clean tree on main, with app/android/google-services.json>
export ALBAYT_KEYSTORE=… ALBAYT_KEYSTORE_PASSWORD=… ALBAYT_KEY_ALIAS=… ALBAYT_KEY_PASSWORD=…   # the upload key
tooling/store/build.sh 0.22.0 <folder>
```

It refuses, and says why: a tree with changes that no commit holds; a commit that is not on `main`; a missing `google-services.json`; a number that is not between the two on GitHub; words of the store's page that the store would refuse; an updater, a voice library, a sign-in or a receiver of messages in the build; a permission that is not on the list, or one on the list that the build no longer asks; a file that the upload key did not sign. With `--trial` it takes any tree, and its file is named so.

## Trying it

```bash
BUNDLETOOL=<bundletool.jar> tooling/store/trial.sh <folder>/albayt-0.22.0.aab     # the release key in the environment; an emulator
```

The store makes small files out of the uploaded one, for each kind of phone. Google's own tool ([bundletool](https://github.com/google/bundletool/releases)) does the same here and signs them with the release key. Then `kept.sh` installs the version everyone has, makes a person's things in it, puts the store's over it and looks for them again, and three drives go through the main page, the settings and the radio. It fails if anything is lost, if a drive fails or if the app crashes. About two minutes.

## The page

**The words** are in [`docs/store`](../store): the name, the short and the full description, and what is new, in Arabic and in English. Arabic is the page's own language and English is added to it. `tooling/store/words.py` holds them to Google's lengths and to [our rules of copy](copy-and-accessibility.md). Every sentence must be true of the version that is in the store: a change to the app that makes one untrue changes it, in the same pull request.

- **No rank, no price, no praise,** in the words or on a picture. Google refuses the first two, and [the project's pages](../specs/public-pages.md) say none of the three.
- **The English page says early that the app's pages are in Arabic,** so that nobody is surprised.

**The pictures** are photographs of the store's own version on an emulator, with nothing drawn into the app:

```bash
tooling/store/build.sh 0.22.0 <folder> --trial          # then install it on the emulator, which has Arabic and no sound
for name in fonts made; do python3 -I tooling/store/shots.py <shots> phone $name; done      # the page fonts; a person's shelf
python3 -I tooling/store/shots.py <shots> phone                                             # all of them
python3 -I tooling/store/shots.py <shots> unfolded search index shelf moon radio
python3 -I tooling/store/shots.py <shots> wide listen index search
python3 -I tooling/store/shots.py <shots> folded listen search
python3 -I tooling/store/shots.py <shots> tablet page listen search index moon shelf
tooling/store/pictures.sh <shots> <pictures>            # a line of words over each phone picture, in both languages
```

| In the console | What goes there |
|---|---|
| App icon, 512 × 512 | `design/v10/brand/png/play-512.png`, saved with a transparency channel, which Google asks for and the design's file does not have (`ffmpeg -i play-512.png -pix_fmt rgba icon-512.png`) |
| Feature graphic, 1024 × 500 | `design/v10/brand/png/feature-1024x500.png` |
| Phone, 1080 × 1920 | `ar/` or `en/`, eight, in their order |
| Foldable | `unfolded/` (square), `wide/` (4:3), `folded/` (10:16): eight at most, one of each kind at least |
| Tablet of 7 and of 10 inches, Chromebook | `tablet/`, the same six for each |

**What each picture shows** is written for whoever hears the page: `pictures.txt` in each language, a line for a picture, given beside it in the console.

**The film** that one of Google's forms asks for (below) shows a recitation begun by a press, the app left, the recitation going on in the phone's notifications, and stopped there. It stands on [the site](../../site/README.md), at `https://besoabulubbad.github.io/albayt/store/recitation-in-the-background.mp4`, and is made by:

```bash
python3 -I tooling/store/shots.py <shots> phone film
ffmpeg -i <shots>/phone/film.mp4 -an -vf "scale=540:-2,fps=30" -c:v libx264 -crf 27 -pix_fmt yuv420p \
    -movflags +faststart -map_metadata -1 site/store/recitation-in-the-background.mp4
```

## What Google asks, and the answers

Each answer is about the store's version alone. The proof of what the app keeps and sends is [the public pages' own table](../specs/public-pages.md); an answer here that disagrees with it is a defect.

| The form | The answer |
|---|---|
| Privacy policy | `https://besoabulubbad.github.io/albayt/privacy/` |
| App access | Everything is open without a sign-in |
| Ads | None |
| Advertising ID | Not used |
| Content rating | "All other app types"; every question no |
| Target audience | 13 to 15, 16 to 17, 18 and over. Not made for children |
| News, government, financial features, health | None of them |
| Category | Books & Reference |
| Foreground service | Media playback: a recitation or the radio that the person started and that goes on when they leave the app. With the film |

**Data safety:**

- **Collected:** yes. **Shared:** no. Google's Firebase works on it for us, which the form does not call sharing.
- **Encrypted on its way:** yes, all of it.
- **An account:** the app makes none.
- **Can a person ask for their data to be deleted:** yes. Turning off «ساعدنا بتحسين البيت» asks for it, and so does a letter to the address on the privacy page.

| What | Why it is there | Collected for | Can it be refused |
|---|---|---|---|
| Approximate location | The country and region that the counting tool takes from the connection. The place a person gives for the moon stays on the phone | Analytics | Yes, by the switch |
| App interactions | Which page was opened, which button pressed, a rough group for how long | Analytics | Yes |
| Crash logs | The app closed by a fault | Analytics | Yes |
| Diagnostics | What could not be done, and why, as a code | Analytics | Yes |
| Device or other IDs | The number the tool makes for each install | Analytics | Yes |

**Not collected, each looked for:** a name, an email, a precise location, the city chosen for the moon, what is read or heard, what is searched for, notes, marks, collections, sound, pictures, contacts, other apps. A change to the counts, to the service or to a library is a reason to read this table again.

## The first time, in order

What the owner of the account does, since only they may accept Google's terms. Two things in it cannot be undone: **the id (step 2)**, which the owner settled on 29 December 2026, and **the copy of the key (step 3)**, which is sealed only when the owner brings Google's encryption key from the console.

**First, on the account itself** (Google's help, read on 29 December 2026):

- Home > "Verify that you have access to an Android mobile device": once, with the Play Console app on a phone. Without it no app opens to everyone.
- Manage account > Account details > About you: whether the account is a trader's. Every developer is asked, by **1 February 2027**; after that an account without an answer may have its updates blocked and its apps removed ([Google's page](https://support.google.com/googleplay/android-developer/answer/17594752)). It is a legal answer, so it is the account owner's alone.
- Google Play shows the owner's legal name, their country and the developer's email. It shows no address while the app makes no money.

**Then, for the app:**

1. **Register the id.** Android developer verification > Package names: `app.albayt`, with the release key's fingerprint. If the console asks for a proof, it shows a few words; `proof.sh` makes the small file that carries them.
2. **Create the app:** its name in Arabic, Arabic as the language, an app, free; the console's declarations. The id is given here.
3. **The key:** Play app signing > change the key > a copy of our own, sealed by `seal-key.sh`, with the upload key's certificate. It comes before the file: one sent earlier would have to be sent again. Where the console has no such page yet, the same choice stands on the first release's own page (App integrity > Change app signing key).
4. **The file goes up as an internal test** with nobody on its list. It needs no form and no review. Its notes are in Arabic alone: the console takes a second language only once the store's page has it. Google then gives back the app as phones will get it ("signed, universal APK", under the file's downloads): `tooling/release/signer.sh <file>` says whether Google signed it with our key, and `tooling/release/kept.sh <file>` tries it over the version everyone has.
5. **The forms** above, and **the page.**
6. **The closed test:** all countries, the list of testers by their addresses, a way to write back. The first one is looked at by Google, for up to seven days. *A person in the internal test must leave it to be given the closed one, and a phone with an early version from GitHub stays on it: the store does not put a lower number over a higher.*
7. **Fourteen days in a row** with at least twelve people who joined by the link and did not leave. More are invited than twelve, since some leave.
8. **Ask for the opening to everyone.** Google asks how the test went, what people said and what was changed for it, so what they say is written down as it comes, without their names.

The testers' addresses are kept in the console alone: never in the repository, a pull request or a message.

## Before it opens to everyone

- [ ] A lawyer has read the privacy pages, ADR 0039's risks and `USING.md`.
- [ ] The two letters about the word data and the page's fonts and layout are sent, and their answers are read.
- [ ] A short page of terms is on the site, which Quran Foundation asks of each app that uses its service, read by the owner first.
- [ ] The reciter's records that a phone keeps come through Quran Foundation's Content Sync, as ADR 0007 decided and its terms ask, or its answer says that ours may stay as they are.
- [ ] The counting is looked at beside Quran Foundation's own requirement, which asks an app for a clear yes before anything about a person's religion is collected ([their page](https://api-docs.quran.foundation/legal/developer-privacy/), read on 29 December 2026). Ours is on until it is switched off (ADR 0039). Asking first, or their word that such counts are not meant: the owner's to decide.
- [ ] The owner has looked once more at the months' names (ADR 0047), now for people who meet the app in a store and do not know the reason. By their order in the year, the month of fasting in 2027 is called صفر in the app. The app says on two pages that this is not the Hijri calendar, and the store's page says it too; the Hijri month is worked out already, so showing it instead, or by choice, is a small change.
- [ ] What is kept cannot be lost without a word ([errors.md](../specs/errors.md), version 6).
- [ ] The privacy page no longer says that the store's version is on trial (row G1).

## A later version

The same three steps with the next number. The store's file and everyone's on GitHub are made from the same commit and carry the same number; the store's is made first, before that version is the newest for everyone, since `build.sh` wants a number above everyone's. The early version goes above both. What is new is written first, in `docs/store/ar/new.txt` and `docs/store/en/new.txt`.
