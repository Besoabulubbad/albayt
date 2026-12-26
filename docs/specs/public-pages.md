# The public pages

- **Written:** 26 December 2026, by engineering, at the owner's request.
- **What it covers:** the three pages under [`site/`](../../site/README.md), each in Arabic and in English: what «البيت» is, the privacy page, and how an account is deleted.
- **Not published.** The pages hold gaps that are the owner's to fill, and the check fails on them. Publishing is by hand ([site/README.md](../../site/README.md)).

**The rule above all: every sentence on these pages is exactly true of the app as it is, and says less rather than more** (ADR [0039](../adr/0039-usage-data-v10.md): "what the app tells the person … must be exactly true"). So the pages were written from the documents and the code, not from what a privacy policy usually says. This page is their proof: each statement, and where it comes from. Where the documents and the code disagree, the page says what the code does, and the disagreement is listed below.

## The pages

| Page | Arabic | English | Parts, in order |
|---|---|---|---|
| What «البيت» is | `site/index.html` | `site/en/index.html` | `what`, `links` |
| Privacy | `site/privacy/index.html` | `site/en/privacy/index.html` | `who`, `phone`, `counted`, `reports`, `account`, `live`, `others`, `kept-for`, `yours`, `children`, `changes` |
| Deleting an account | `site/delete-account/index.html` | `site/en/delete-account/index.html` | `in-app`, `by-request`, `deleted`, `remains`, `counts` |

- **What is not built is in a marked box** (`later` in the stylesheet): the words of searches that found nothing, the four rows of «عندنا» that come with the live, the live's own promises, and the button «احذف حسابي».
- **The date at the top of a page** is the day its words last changed. It is changed with them.

## The look

The site is outside the app, so it cannot name the design system's tokens. **It copies them by value** from `design/v10/tokens.json` into `site/style.css`, each under a comment that names the token:

- **Colours:** `bg`, `surface`, `line`, `lineSoft`, `text`, `textMuted`, `accent`, `onAccent`, `accentInk`, `accentTint`, `onAccentTint`, light and dark. The look follows the reader's system; there is no switch.
- **Type:** `display` for a page's title, `title` for a part's, `subhead`, `body`, `label`, `meta`. Sizes are in `rem` (the token over 16), so the reader's own text size is followed.
- **Radii, spaces, sizes:** `card`, `option`, `pill`; the spaces 4 to 48 and the gutter; the column of 560, the least width of 320, the target of 48, the top bar's 56.
- **The accent's rule is kept** (`colorNotes.accent`, `accentInk`): a link is black in light and yellow in dark, underlined; yellow is never words on white.

When a token changes in the design, it is changed in the stylesheet by hand. Nothing checks that the two agree.

**Decided, not asked:**

- **No font file is shipped.** The design's font is named first, so a reader who has IBM Plex Sans Arabic sees it; everyone else sees their system's Arabic font. The board's own files are cut down to the board's letters and could not be read here for what they hold; the app's two files are 478 KB together. Serving them from the site is the owner's to choose.
- **No script at all,** no image, no icon. A browser asks for `favicon.ico` by itself and is answered that there is none.
- **`referrer` is `no-referrer`,** so GitHub is not told which page a reader came from when they follow a link to the code or the releases.

## Every statement, and where it comes from

"As built" names code. A document is named by its file; an ADR by its number. Strings are those of `feature/account/src/commonMain/composeResources/values/strings.xml`. "Research" is [accounts-on-firebase.md](../research/accounts-on-firebase.md); "the emulator" is [accounts-on-firebase-emulator.md](../research/accounts-on-firebase-emulator.md); "the plan" is [the tracking plan](../analytics/tracking-plan.md).

### The first page

| # | The page says | From |
|---|---|---|
| I1 | A calm home for the Quran and remembrance; non-profit, no advertising | The app's own paragraph, `about_text` |
| I2 | قُرآن: the Mushaf's page as printed; search by word, form or root; a recitation with the recited ayah lit; bookmarks, notes, collections | `README.md`, "What it does"; the plan, "What is sent today" (each is sent, so each is built). **Left out:** the README's "study of an ayah", which is not built (the plan: `ayah_action` "all but `study`") |
| I3 | ذِكر: a Quran radio where everyone hears the same moment | ADR 0052; `README.md` |
| I4 | القمر: tonight's moon, its night, rise and set, worked out by the phone | [moon.md](screens/moon.md): "Every number is computed on the phone" |
| I5 | The Quran is its only source; reading and listening need no account | `README.md`, "Principles"; ADR 0054 |
| I6 | Handed out today as a file for Android from the releases, and updates itself | `README.md`; ADR 0010, ADR 0041 |
| I7 | The code is public so that anyone can read it and check | `USING.md` |

### Privacy: who runs it (`who`)

| # | The page says | From |
|---|---|---|
| W1 | A non-profit project with no advertising, run by one person; not a company or a registered body | `USING.md` ("a non-profit project", "the project's owner"); `about_text`; research, part 6, question 1 ("a private person running a non-profit app … should there be a body other than you?"). The person's name is a gap |
| W2 | Questions go to an address | A gap |
| W3 | The code is public to be read and checked | `USING.md` |
| W4 | The page describes the Android app of today; what is not built is said as not built | `README.md` ("the stores and the iPhone app come later"); this page's rule |

### Privacy: on the phone (`phone`)

| # | The page says | From |
|---|---|---|
| P1 | The app's three lines, quoted: notes, collections and bookmarks; last searches and the city; they stay on the phone and go with its backup | `keep_phone_shelf`, `keep_phone_search`, `keep_phone_text`; `WhatWeKeepScreen.kt` |
| P2 | Settings stay on the phone | [account.md](screens/account.md): "The choice is kept on the device" |
| P3 | The downloaded recitation and the page fonts stay on the phone | ADR 0007 ("into the app's private storage"); `THIRD_PARTY.md` (the fonts, "downloaded at runtime") |
| P4 | The moon's reminders are worked out and set by the phone; nothing is sent | ADR 0045: "No server, no account, nothing sent" |
| P5 | The city is chosen from a list in the app; the approximate place is asked only on the press, the nearest city taken, the position not kept, nothing sent | [moon.md](screens/moon.md), "Without a city"; the app's manifest asks for the approximate location only |
| P6 | The backup is the phone's service | [account.md](screens/account.md), «على هاتفك»; `backup_rules.xml` and `data_extraction_rules.xml` leave out only the file `usage` |

### Privacy: what is counted (`counted`)

| # | The page says | From |
|---|---|---|
| C1 | Anonymous counts, to improve the app; on from the first opening until turned off | ADR 0039; the plan, rule 1; `keep_switch_on` |
| C2 | A line on the main page says so, from the second opening, until answered | The plan, "The switch, and what people are told" |
| C3 | Processed by Google's Firebase: Analytics and Crashlytics | ADR 0048 |
| C4 | The four rows of «ما نعدّه», quoted | `keep_screens`, `keep_search`, `keep_tool`, `keep_roles` and their `_text` |
| C5 | No version sends the words of failed searches yet; what will hold when it is built | The plan, "What is sent today" ("`search_zero` waits for its separate place") and "Searches that find nothing"; as built: `Analytics` is given `NoUnlinkedSink`. **Differs from the app's page:** disagreement 1 |
| C6 | Codes and counts: the screen and its door, a button, a search's results as a group, a download's end | The plan, Q1 to Q7 and rules 5, 8 and 9 |
| C7 | Listening's length as a group | The plan, rule 3; `minutes_bucket` |
| C8 | Some choices of the settings | The plan, Q12 (`setting_change`) and "User properties" (`theme`, `text_scale`, `text_form`) |
| C9 | Whether an account is signed in, and whether a part is open: yes or no | The plan, "User properties" (`signed_in`, `open_diyaa`, `open_furqan`, `open_study`). Every phone says `no` to all four today |
| C10 | The tool's own events | The plan, "What Firebase adds by itself" |
| C11 | A random number for the install; never joined to an account; kept nowhere but on the phone | The plan, rule 2 |
| C12 | Phone or tablet, the system and its main version, the app's version, the language | The plan, "What Firebase adds by itself" |
| C13 | The country, the region and the clock's distance from world time, from the connection; not asked for; no setting stops the country; the city is not kept | The same; ADR 0039, "What stays open" |
| C14 | Never sent: a position in the Quran; a place from us; an identity; anything written | The plan, rules 3, 4, 2 and 5 |
| C15 | In Firebase's settings: data sharing, Google signals and ads personalisation off; kept 14 months | The plan, "In Firebase's own settings" |
| C16 | The switch, where it is, and that it covers counts and crash reports together | The plan, rule 1; [account.md](screens/account.md), الخصوصية |
| C17 | Off: counting stops at once and what waits is deleted | The plan, rule 1; ADR 0048 |
| C18 | Off: the phone sends its install's number alone to a service of ours, which asks Google to delete and keeps and logs nothing; the number waits and is sent again until answered | The plan, rule 2; ADR 0048, "Forgetting an install"; as built: `InstallForgetter.kt`, `firebase/functions/src/index.ts` (`forgetInstall`). The page says "is asked to be deleted", where the app's line says «نحذف» |
| C19 | Crash reports already sent go with the install's number; none is kept past 90 days | The plan, "The switch, and what people are told" |
| C20 | Nothing is sent afterwards, not even that it was turned off | The plan, rule 1 |
| C21 | A person who holds a role is not counted; the phone keeps that they hold one, not which | The plan, rule 6; `keep_role_text`; as built: `Role.holdsARole` |
| C22 | The iPhone app is not handed out and counts nothing | ADR 0048; the plan ("Nothing is sent on the iPhone") |

### Privacy: reports (`reports`)

| # | The page says | From |
|---|---|---|
| R1 | Under the same switch; a crash while it is off is deleted on the phone | The plan, rule 1 |
| R2 | A crash report is the kind of error and its place in the code, its words taken out; the same for a caught error the app did not expect | The plan, rule 12; ADR 0048 and its amendment; [errors.md](errors.md), part 3 |
| R3 | Crashlytics adds two more random numbers, the make, model and system version, and the last counted events; 90 days | The plan, "What Firebase adds by itself" |
| R4 | A problem is three codes, once for each different report in a run | The plan, "When a problem is counted" |

**Owed, and said here so that nobody takes it for seen:** ADR 0048, "Owed: crash reports seen arriving". Nobody has yet watched a report arrive from a phone and read it for words. R2 and R3 say what the code and its tests do.

### Privacy: the account (`account`)

| # | The page says | From |
|---|---|---|
| A1 | Only for a person who signs in; a version that offers no sign-in keeps none of it | [realtime.md](realtime.md), "What is bound"; ADR 0054 |
| A2 | Reading, listening and the radio need no account | ADR 0054, "Consequences" |
| A3 | Sign-in is with a Google account through Firebase's sign-in; no password of ours, no phone number | ADR 0054. Apple's sign-in comes with the iPhone app and is not mentioned |
| A4 | The nine rows of «عندنا», quoted | `keep_ours_name` to `keep_ours_request_text`; [design-requests.md](../design-requests.md), "Three sets of words rewritten" |
| A5 | Kept with Google's Firebase; deleted with the account, except what the deletion page names | `keep_ours_text` for the first half. **The second half differs from the app's line:** disagreement 2 |
| A6 | Questions, blocked people, a live's reminders and the request to recite are not kept before their parts are built | [stage-5-map.md](stage-5-map.md) (version 7, and the live); [account.md](screens/account.md), "Not done, or not seen" |
| A7 | The full name: kept by Google's sign-in record by itself, and a copy with the account so that a search finds the person; seen by the owners and a «مشرف أول» | ADR [0056](../adr/0056-the-providers-full-name-is-kept-with-the-account.md) (proposed); the emulator, "The full name"; as built: `account.ts` (`fullName`, `fullNameKey`), `owners.ts`, `seesFullNames`. **Not yet a row of the app's page:** disagreement 3. **Who sees it is open:** disagreement 4 |
| A8 | Firebase's id and Google's id for the person, shown to nobody | Research, part 3; as built: `account.ts`, `subject` |
| A9 | When the sign-in was made, the last sign-in, whether the email is verified | Research, part 3, the same table |
| A10 | The address of the Google account's photo: emptied where it can be, never read or shown; a copy stays in Google's own part of the record | The emulator, "Smaller, and decided in building"; as built: `account.ts` (`photoURL: null`). **Seen in the emulator only**; what the real service keeps is the real project's step 13 |
| A11 | Each phone's notification address and when it last gave it, to tell of a role; removed at sign-out | As built: `account.ts`, `phone` and `leave`; `owners.ts`, `tellPhones`; research, part 6, "What accounts add" |
| A12 | When the role last changed | Research, part 3 (`roleAt`) |
| A13 | The record of role changes: by whom, to whom, from, to, when | Research, part 3 (`record/{line}`); as built: `account.ts`, `owners.ts` |
| A14 | A part opened for the person by name | The emulator, "Wrong, or changed in building", 1 (`private/parts`; the account's `open`) |
| A15 | Google keeps the address of a sign-in for a few weeks; the address of a phone's requests to the accounts' service is not kept in Google's log | Research, part 3: "Firebase Authentication keeps logged IP addresses for a few weeks"; the emulator, "The real project, step by step", line 11; as built: `firebase/functions/scripts/log-exclusion.mjs` (the requests to `account` and `house`). **The owner's yes is given and the step was not run when this was written** |
| A16 | You see all of your own; people see the chosen name, the picture and the role, never the full name or the email | Research, part 6, "Who can read it"; `name_first_text` («اسمك الكامل وبريدك لا يراهما الناس») |
| A17 | A «مشرف أول» who looks a person up also sees the account number, the day of joining and the full name; a person is looked up by the name people see, the whole full name, the account number, or the whole email by someone who knows it, and the email is not shown to them | As built: `houseRefusal` (finding one person: owners and a «مشرف أول»); `owners.ts`, `find`, `rows`, `seesFullNames`, `seesEmails` |
| A18 | Owners also see the email, the list of all accounts and the record | As built: `seesEmails`, `browse`, `houseRefusal` |
| A19 | Whoever administers the project at Google can read everything in it | Research, part 6, "Who can read it" |
| A20 | Google holds and processes it for the project | Research, part 6 (Firebase's own description of itself as the processor) |
| A21 | No phone writes to the database; every change is asked of the service, which checks who asks | Research, part 3, "Two decisions that shape it"; the emulator (978 tries from outside) |
| A22 | Counts are never tied to an account | ADR 0054; the plan, rules 2 and 7 |
| A23 | The sign-in record, with the email and the full name, is held by Firebase's sign-in service, run from the United States only | Research, parts 3 and 6, quoting Firebase's privacy page |
| A24 | The account's record, with the copy of the full name, is in a database in Belgium, with the accounts' service beside it | Research, part 7, "Answered" (Belgium, `europe-west1`); ADR 0056; as built: `firebase/firebase.json` (the database's place), `accounts/functions.ts` (`REGION`). **Decided and written into the code; nothing was made in the project when this was written** |
| A25 | The notification service runs on Google's global network | Research, part 6, "Where it is held" |

### Privacy: the live (`live`)

| # | The page says | From |
|---|---|---|
| L1 | The live is not built. When it is: only the reciter is heard during the recitation; nothing is recorded; chat text is deleted when a live ends; listeners never see a guessed verse | `CLAUDE.md`, "The live keeps its promises" |
| L2 | The page is changed then, to say what the live adds | A duty this page takes on: the live's own pull request changes the privacy page |

### Privacy: who else (`others`)

| # | The page says | From |
|---|---|---|
| O1 | Every server contacted sees the connection's address, the time and what was asked | The plan, rule 2 ("Like any request, that one reaches the function from the phone's address"); ADR 0052, context |
| O2 | Google's Firebase: counts and crash reports, the update's word, our small services, the account | ADR 0048, 0049, 0007, 0054 |
| O3 | The update's word: the app's two lines, quoted; not under the switch; kept while the app is installed; never read; tied to no account | `keep_told_number`, `keep_told_text`; ADR 0049, "What it costs" |
| O4 | Quran Foundation: the page fonts and the surah names at the first opening; the recitation and the radio heard or downloaded surah by surah; it sees the address and the file, so the surah | `THIRD_PARTY.md`; ADR 0007; ADR 0052; as built: `FontDownload.kt` |
| O5 | Our service "recitation", at Google in the United States, is asked by the surah's number; it keeps and logs nothing of the request; Google's log of requests to it keeps the address and the time for 30 days | As built: `firebase/functions/src/index.ts` (`recitation` reads `surah`, and writes no log line); research, "What is there today" (`us-central1`) and part 3, "What the logs keep"; ADR 0048 (only `forgetInstall` is taken out of the log). **Disagreement 6** |
| O6 | GitHub: the version that updates itself asks it for the new version, at opening and about twice a day, and downloads from it | ADR 0041, ADR 0049; as built: `app/android/build.gradle.kts` (`releases`), `UpdateCheckWorker.kt` |
| O7 | The radio asks nobody what is on air; the moon is computed on the phone; no advertising and no advertising ID | ADR 0052; [moon.md](screens/moon.md); ADR 0048, "Nothing for advertising" |

### Privacy: how long (`kept-for`), yours (`yours`), children, changes

| # | The page says | From |
|---|---|---|
| K1 | Counts 14 months; crash reports 90 days; the install's number with messaging while the app is installed | C15, C19, R3, O3 |
| K2 | An account is kept until it is deleted; no length of time deletes it | Research, part 6, "What accounts add" ("Until: the account is deleted"); as built: `tick.ts` sweeps requests, phones and marks, never accounts |
| K3 | A phone's address: until sign-out, deletion, or two months without the phone giving it | As built: `account.ts` (`leave`), `tick.ts` (`PHONE_UNSEEN_MS`) |
| K4 | The record of role changes has no end date today | Research, part 6, "Kept without an end today"; the emulator ("nothing sweeps it yet") |
| K5 | Google's logs: a sign-in's address a few weeks; the recitation service's requests 30 days; the accounts' requests and the request to delete counts not kept | A15; O5; ADR 0048 (`forget-install-requests`) |
| K6 | After deletion Google removes the sign-in's data from its systems and backups within 180 days | Research, part 3, "Deleting an account", quoting Firebase's privacy page |
| K7 | When built: failed searches six months; the request to recite thirty days after its answer | The plan, "Searches that find nothing"; ADR 0054 |
| Y1 | See: حسابي and «ما نحفظه عنك»; what that page does not list yet is listed here | [account.md](screens/account.md); A7 to A15 |
| Y2 | Change the name with «عدّل» and the picture from «صورتك»; the email and the full name are the Google account's and are changed there; the full name kept with the account follows at the next sign-in | `account_edit`, `account_picture`; ADR 0056; the emulator, "The full name" ("It follows the provider"), seen in the emulator only. Of the email nothing is said: whether Firebase's copy follows a change is **not checked** |
| Y3 | Sign out: what is on the phone stays; the account is there at the next sign-in | `leave_text`, quoted |
| Y4 | The app has no way to take a copy; a person can write | Research, part 6 ("There is no way to take a copy away"). Writing is a gap, and answering it is a duty the owner takes on by publishing |
| H1 | The app asks nobody's age and keeps nothing more for anyone; reading needs no account; sign-in is with a Google account, whose age rules are Google's | ADR 0039 ("The app has no age limit"); research, part 6, "Children". The research's proposal (an account only for people old enough to hold their own Google account) is **not decided**, so the page does not say it |
| X1 | The page changes with the app; its date is at its top; its history is in the repository | This page; the link is to the file's commits on `main` |
| X2 | The site is plain pages: no program, no tracker, nothing from another server; GitHub hosts it and sees the address | `tooling/check/site.sh`; `.github/workflows/pages.yml`. True only while the site is served by GitHub Pages |

### Deleting an account

| # | The page says | From |
|---|---|---|
| D1 | «احذف حسابي» is not built in the app; when it is, it stands in حسابي ← الإعدادات ← الخصوصية and on «ما نحفظه عنك», and deletes at once | [stage-5-map.md](stage-5-map.md) (A3, A9; version 7); [account.md](screens/account.md); ADR 0054 ("at once"). **Disagreement 5** |
| D2 | Without the app: a message from the sign-in's own email, with the account number if known; the account is found by its email, deleted as the app deletes it, and the person answered | **Proposed here.** Finding by the whole email is built (`owners.ts`, `find`). Running the deletion for someone else is not: see "Before the pages are published" |
| D3 | Within a number of days | **Proposed: 30.** A gap until the owner says the number |
| D4 | A message from another email deletes nothing | **Proposed here** |
| D5 | An owner's account is not deleted until the role is given up | As built: `deleteRefusal` (proposed in the code itself; the map's point 7); the emulator, step 8 |
| D6 | Deleted at once: the record (name, the full name's copy, picture's number, role, day); the phones' addresses; the name on a part's list; the sign-in with its email and full name | As built: `account.ts`, `deleteAccount`, steps 1, 3, 6 and 7; the emulator, step 8, and "The full name" ("It goes with the account") |
| D7 | And, when built: questions, blocked people, the request to recite with its conversation, a live set and not begun | The same, steps 1, 2 and 3 |
| D8 | The Google account itself is not touched | As built: step 7 deletes Firebase's sign-in only |
| D9 | The number stays taken with nobody, so that it is never given twice | Step 5; research, part 7, question 21 |
| D10 | Lines of the record stay with a mark in the person's place, so that the owners know who changed what | Step 4; [realtime.md](realtime.md) ("the record of changes keeps its line without the name"); the emulator ("three lines of the record with a mark") |
| D11 | Google's copies: within 180 days; the database as it was an hour before, readable only by whoever administers the project | Research, part 3, "What remains that we cannot read" |
| D12 | Google's logs: a sign-in's address, a few weeks | A15 |
| D13 | What is on the phone stays | As built: `Session.deleteAccount` ("The phone is signed out when it is done") and `Session.signOut` |
| D14 | Counts were never tied to the account, so deleting it does not delete them | ADR 0054; the plan, rule 2 |
| D15 | The counts of a phone: the switch, with no account and no message | C16 to C19 |
| D16 | With the app removed while the switch was on, a phone's counts cannot be found, and go at 14 months | Follows from the plan's rule 2 (the number is kept nowhere but on the phone) and C15. An inference of this page, not a sentence of a document |

## Where the documents and the code disagree

Each is said on the pages as the code has it.

1. **The words of searches that found nothing.** The app's page («ما نعدّه») and the main page's line say they are counted. Nothing sends them: the place that would keep them is not built (the plan, "What is sent today"; `NoUnlinkedSink`). The app's own page says more than the app does.
2. **«وتُحذف كلها حين تحذف حسابك».** The function leaves a taken number, the record's lines with a mark, and Google's backups (research, question 14; [design-requests.md](../design-requests.md), "Open, for the owner"). The public page does not repeat the line.
3. **"Nothing kept that is not a row."** The full name (its row is written and owed with the app's Firebase side: [design-requests.md](../design-requests.md)), the two ids, the sign-in's times, each phone's address from the sign-in on, `roleAt`, the record's lines, a part opened by name and Google's log of sign-ins are kept and are not rows of «عندنا» (research, "Against «ما نحفظه عنك»"). The public page lists them.
4. **Who sees the full name.** The task's summary, and the owner's answer as it reached engineering (ADR 0056, "Open"), say owners only. In the code a «مشرف أول» sees it too, and can look a person up by it (`seesFullNames`; ADR 0041); the email stays the owners'. The page says what the code does. If owners alone is meant, one rule changes and two lines of each privacy page with it.
5. **Where «احذف حسابي» is.** The task gave حسابي ← «احذف حسابي». The design puts it under الخصوصية in الإعدادات (A3) and on «ما نحفظه عنك» (A9), and it is not built (the map, version 7). The page says so, and that the request by message is the way until then.
6. **"Nothing about what you read or hear."** True of the counts. But to play a surah that is not on the phone, the phone asks our `recitation` function by the surah's number, and Quran Foundation's servers then serve that file: both see an address and a surah. Google's log of requests to `recitation` keeps the address and the time for 30 days; it was switched off for `forgetInstall` only. Whether the log's line also holds the surah was not read; our own code writes none. The page says all of this under "Who the app contacts".
7. **`README.md` lists the study of an ayah** under "What it does". It is not built. The first page leaves it out.
8. **`CLAUDE.md` names the licence PolyForm Noncommercial (ADR 0030);** `LICENSE`, `README.md` and `USING.md` say PolyForm Strict (ADR 0053). The pages name no licence.
9. **«لا اسم ولا مدينة»** beside a country and a region taken from the connection: known, and open in ADR 0039. The page quotes the app's line and says the country and the region in the next list.

## What the pages deliberately do not say, and why

- **No legal words.** No "controller", "processor", "legal basis", "consent", "rights under" any law, and no law's name. No law was read; which laws apply is the first question for a lawyer.
- **No "we never sell or share your data"** and no other sentence privacy pages usually carry. Each would be a promise no document makes. What is true is said as what happens: who processes, what is off in Firebase's settings, no advertising ID.
- **No organisation, address or country.** None exists in the documents. The name and the contact are gaps.
- **Not that signing in is offered to the early channel first.** No document says it; A1 is true whichever builds offer it.
- **Not where the counts are held.** No document says where Firebase keeps Analytics' data.
- **Not that Google deletes an install's counts within some time** after it is asked. No document gives a time.
- **Not Apple's sign-in,** which comes with the iPhone app.
- **Not what an account is for in a live** (asking, writing, speaking), nor the request to recite as a thing a person can do today: none is built.
- **Not an age.** No least age is decided (research, question 17).
- **Not how long the record of role changes will be kept.** Two years is a recommendation (research, question 18); today nothing deletes it, and the page says that.
- **Not that the email and the full name follow a change made at Google.** Not checked.
- **Not «رأيك»,** which is not built, nor the voice server, which is the live's.
- **Not the owner's own name as a fact.** The ADRs name him as a decider; whether and how his name stands on a public page is his.

## The gaps, for the owner

The check fails while any is left. Each is in both languages.

| Gap | Where | What it needs |
|---|---|---|
| `[[LEGAL-NAME]]` | Privacy, `who` | The name of the person who runs the project, as he wants it shown, in Arabic and in Latin letters. A lawyer may ask for more than a name (question 1 below) |
| `[[CONTACT]]` | Privacy, `who` and `yours`; deleting an account, `by-request` | One address that is read, and is not a personal one. It should be the address Google's sign-in sheet shows (research, part 7, question 2). Once filled it should be a `mailto:` link |
| `[[DAYS=30]]`, `[[DAYS=٣٠]]` | Deleting an account, `by-request` | The owner's yes to 30 days, or his number. **Proposed, not decided** |

## Before the pages are published

The pages were written on 26 December 2026, when no published build could sign in and nothing of an account was deployed. They are true of the code in the repository; these must also be true of what runs, on the day of publishing:

1. **Every gap filled,** and the check passing.
2. **The account's part is read again against the build that offers the sign-in.** It was written from the functions as the emulator's half built them and from the screens over the stand-in. The app's own Firebase side was not built: what its libraries add and send by themselves is not read (research, "Not read").
3. **The database is in Belgium and the accounts' functions beside it** (A24): steps 6 and 9 of "The real project, step by step" have been run, and say Belgium.
4. **Google's log of the accounts' functions is switched off** (A15, K5): step 11 of the same list has been run. Until it is, Google keeps the address and the time of each request to them for 30 days, and the pages say less than is kept.
5. **ADR 0056 is accepted or corrected,** and with it who sees the full name (A7, A17; disagreement 4).
6. **The photo's address on the real service** (A10): the real project's step 13 says what Google's part of the record keeps.
7. **A way for the owner to run a deletion that was asked by message** (D2). The function deletes at the person's own request only. Until a tool runs the same seven steps for an account the owner names, a deletion by message is done by hand in the console, and "as the app deletes it" is only as true as that hand.
8. **`forgetInstall` answers** on the day (C18). ADR 0048 saw it deployed and answering on 24 December 2026.
9. **The app's own page is brought in step,** or the differences stay listed here: disagreements 1, 2 and 3 are the app saying more, or less, than the code.
10. **The address the site is served from.** Google's review of the sign-in asks for a home page and a privacy page on a domain the project has verified (research, part 7, question 16). Whether the address GitHub Pages gives a repository is accepted for that was not checked. If the site moves to another host, X2 changes.
11. **A lawyer has been asked** the questions below, or the owner has chosen to publish before that, knowing it.

## For a lawyer

**These pages were written by engineering and are not legal advice.** No law's text was read for them. They say what the app does, as exactly as the code and the documents allow, so that a lawyer's time goes to the questions and not to finding the facts. They do not replace a lawyer's reading before the first store upload (ADR 0039; ADR 0054, "Owed"). The questions are those of the research's part 6 and of ADR 0039's "What this choice risks", with what writing these pages added.

1. **Which laws apply,** given where the owner lives and where the people who use the app live; and does a private person running a non-profit app answer for this data as a company would, or should there be a body other than him?
2. **Counting that is on by default.** Europe's and the United Kingdom's rules ask for a yes before an app stores or reads such data on a phone. Is "on, said plainly, one tap to stop" enough anywhere, and where must the app ask first?
3. **A Quran app's use says something about religion,** and an account adds a name and an email to it. Is a clear yes needed before counting, and before an account is made? Jordan's 2023 law is believed to be among those that ask.
4. **Google's own terms for Firebase** ask for consent from people in Europe. Are they met, and are Google's terms as the one that processes the data accepted in the form the law needs?
5. **Where it is held.** The email and the full name are in the United States; the account's record, with a copy of the full name, in Belgium. Is that allowed from where the people are?
6. **Who reads it.** Owners read every email, a «مشرف أول» every full name, and whoever administers the project can read everything. Is saying so enough, and should the people given those roles promise anything in writing?
7. **Children.** The app asks no age. From what age may a person hold an account, is a parent's yes needed below some age, and what must the stores be told?
8. **The record of role changes.** How long may it be kept, and must a deleted person's lines go entirely and not only lose the name?
9. **"Deleted", with Google's backups kept up to 180 days.** Is the deletion page's wording right? Is a deletion asked by message, answered within the proposed 30 days, soon enough, and is the sign-in's own email enough proof of who asks?
10. **A copy of one's data.** Must a person be able to take one away, in what form and how fast?
11. **A break-in.** What must be done, and how fast, if an owner's account or the project's console is broken into?
12. **The full name beside Apple's hidden email,** when Apple's sign-in is built.
13. **What listening tells a server.** Our function and Quran Foundation each see an address and which surah it asked for. Is that data about a person's religion in the law's sense, and must Google's log of those requests be switched off?
14. **The pages themselves.** They name no legal basis, no rights by a law's name, no postal address and no authority to complain to. What must a privacy page say that these do not, and must the one who answers for the data be named with more than a name?
15. **The stores' declarations** of what is collected, and Google's review of the sign-in: do these pages serve as the page each asks for?
16. **The live,** before it opens: voices sent live and not recorded, a chat that is deleted, reports and blocks, questions kept with an account.

## How this page is kept true

- **A change to what the app keeps, sends or deletes changes the page, its row here and the page's date, in the same pull request.** The tracking plan, the account's functions, «ما نحفظه عنك» and `THIRD_PARTY.md` are the four places such a change begins.
- **`tooling/check/site.sh`** holds what a script can: links, nothing from another host, no script, no gap, the twins and their parts, the words' rules. It cannot hold that a sentence is true: that is this table's work, and a reviewer's.
- **Publishing is by hand** and runs the check first ([site/README.md](../../site/README.md)).

## The gaps, filled (26 December 2026)

By the owner's word the same day: the name shown as who runs the project is the one the licence carries; the contact is his own address, which he asked to be published on these pages (it is in no other file of the repository); a request to delete an account without the app is answered within 30 days. The site is still not published: that is switched on by hand, after the app's own words are brought in step with these pages ("Documents against code", above).
