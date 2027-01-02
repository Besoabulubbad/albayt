# The public pages

- **Written:** 26 December 2026, by engineering, at the owner's request. **Read again the same evening,** against the app as published then: version 0.16.0 for a person on early versions, 0.14.1 for everyone. Between the two readings the sign-in, «احذف حسابي», the owner's page and the request to recite were built and published; what changed on the pages is under "Read again against the published app", below.
- **What it covers:** the three pages under [`site/`](../../site/README.md), each in Arabic and in English: what «البيت» is, the privacy page, and how an account is deleted.
- **Published** since 26 December 2026, at `https://besoabulubbad.github.io/albayt/`. A change to `site/` reaches nobody until the workflow is run again, by hand: ["Publishing"](#publishing), below. **The app opens the Arabic privacy page** from «ما نحفظه عنك» (29 December 2026), so its address may not move: `tooling/check/site.sh` holds the app to it.

**The rule above all: every sentence on these pages is exactly true of the app as it is published, and says less rather than more** (ADR [0039](../adr/0039-usage-data-v10.md): "what the app tells the person … must be exactly true"). So the pages were written from the documents and the code, not from what a privacy policy usually says. This page is their proof: each statement, and where it comes from. Where the documents and the code disagree, the page says what the code does, and the disagreement is listed below.

## The pages

| Page | Arabic | English | Parts, in order |
|---|---|---|---|
| What «البيت» is | `site/index.html` | `site/en/index.html` | `what`, `links` |
| Privacy | `site/privacy/index.html` | `site/en/privacy/index.html` | `who`, `store`, `phone`, `counted`, `reports`, `account`, `live`, `others`, `kept-for`, `yours`, `children`, `changes` |
| Deleting an account | `site/delete-account/index.html` | `site/en/delete-account/index.html` | `in-app`, `by-request`, `deleted`, `remains`, `counts` |

- **What is not built is in a marked box** (`later` in the stylesheet): on the first page, the live room; on the privacy page, the three rows of «عندنا» that are ahead of what is built (with the phone's notification address, which the service can keep and no published version sends), a part opened for a person by name, and that a live is on trial.
- **Two published versions are described at once,** the one for everyone and the early one, and since 29 December 2026 the one on Google Play beside them. Where they differ the page says which: the sign-in and the live (in their own parts), and the store's version (`store`).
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

"As built" names code. A document is named by its file; an ADR by its number. "Done" is the dated list ["What was done"](../research/accounts-on-firebase-emulator.md#what-was-done-26-december-2026) of what was run on the real project. Strings are those of `feature/account/src/commonMain/composeResources/values/strings.xml`. "Research" is [accounts-on-firebase.md](../research/accounts-on-firebase.md); "the emulator" is [accounts-on-firebase-emulator.md](../research/accounts-on-firebase-emulator.md); "the plan" is [the tracking plan](../analytics/tracking-plan.md).

### The first page

| # | The page says | From |
|---|---|---|
| I1 | A calm home for the Quran and remembrance; non-profit, no advertising | The app's own paragraph, `about_text` |
| I2 | قُرآن: the Mushaf's page as printed; search by word, form or root; a recitation with the recited ayah lit; bookmarks, notes, collections | `README.md`, "What it does"; the plan, "What is sent today" (each is sent, so each is built). **Left out:** the README's "study of an ayah", which is not built (the plan: `ayah_action` "all but `study`") |
| I3 | ذِكر: a Quran radio where everyone hears the same moment | ADR 0052; `README.md` |
| I4 | القمر: tonight's moon, its night, rise and set, worked out by the phone | [moon.md](screens/moon.md): "Every number is computed on the phone" |
| I5 | Reading, listening and the radio need no account (that the Quran is the only source left the page on 27 December 2026, by the owner's word: it stays a rule of the work, and is not a thing the pages say) | `README.md`, "Principles"; ADR 0054, "Consequences" |
| I6 | Handed out today as a file for Android from the releases, and updates itself; the iPhone app is not published yet | `README.md` ("the stores and the iPhone app come later"); ADR 0010, ADR 0041 |
| I7 | The code is public so that anyone can read it and check | `USING.md` |
| I8 | Accounts: signing in with a Google account is on trial today, for a person who turned on «النسخ المبكرة» | [account.md](screens/account.md), "Who is offered the way in"; `account_sign_in_trial`, whose words these are |
| I9 | A live room where one recites and the rest follow ayah by ayah: being built, and on trial in early versions, for phones on one network (changed 28 December 2026: it said that no published version has it) | `STATUS.md`; [screens/live.md](screens/live.md); ADR 0059, amended |
| I10 | The link «الإصدارات» leads to the newest version for everyone | It is GitHub's `releases/latest`, which passes over a version marked as a pre-release, and every early version is one ([release.md](../guides/release.md)). Asked of GitHub on 26 December 2026: the repository is public, and `latest` was 0.14.1 while 0.15.0 and 0.16.0 were pre-releases |

### Privacy: who runs it (`who`)

| # | The page says | From |
|---|---|---|
| W1 | A non-profit project with no advertising, run by one person; not a company or a registered body | `USING.md` ("a non-profit project", "the project's owner"); `about_text`; research, part 6, question 1 ("a private person running a non-profit app … should there be a body other than you?"). The name is the owner's word ("The gaps, filled") |
| W2 | Questions go to an address | The owner's word ("The gaps, filled") |
| W3 | The code is public to be read and checked | `USING.md` |
| W4 | The page describes the Android app as it is published today; what is not built is said as not built | `README.md` ("the stores and the iPhone app come later"); this page's rule |

### Privacy: the version on Google Play (`store`)

Written 29 December 2026, for the closed test (ADR [0061](../adr/0061-google-play-first-as-a-closed-test-without-the-live.md)). Google's reviewer reads this page beside that version, and it must not speak of a microphone the version does not have.

| # | The page says | From |
|---|---|---|
| G1 | The same app, with no account and no live; today on trial, for people who are invited to it | ADR 0061; as built: `app/android/src/play` (`Flavor.kt` binds nothing). *When it opens to everyone, "today it is on trial" goes, in both languages* |
| G2 | Nobody signs in to it, and it does not ask for the microphone | `checkPlayReleaseStoreRules`, run on the built app: none of the sign-in's or the voice's code, and none of their permissions |
| G3 | The store updates it; GitHub is not asked; the notification service has no number for it | The same check (no updater, no messaging); as built: the store's file declares no messaging service |
| G4 | What Google knows of a person who downloads from its store is in Google's own privacy policy | Google's to say, so it is a link |
| G5 | (in `others`) Google, Firebase, Quran Foundation and GitHub each have a page on privacy, linked | The four pages, each opened on 29 December 2026. Quran Foundation's is quran.com's, which begins by naming the foundation; it speaks of its site and not of the files our app asks it for, so our page says only that it is theirs |

### Privacy: on the phone (`phone`)

| # | The page says | From |
|---|---|---|
| P1 | The app's three lines, quoted: notes, collections and bookmarks; last searches and the city; they stay on the phone and go with its backup | `keep_phone_shelf`, `keep_phone_search`, `keep_phone_text`; `WhatWeKeepScreen.kt` |
| P2 | Settings stay on the phone | [account.md](screens/account.md): "The choice is kept on the device" |
| P3 | The downloaded recitation and the page fonts stay on the phone | ADR 0007 ("into the app's private storage"); `THIRD_PARTY.md` (the fonts, "downloaded at runtime") |
| P4 | The moon's reminders are worked out and set by the phone; nothing is sent | ADR 0045: "No server, no account, nothing sent" |
| P4a | The daily reading's times, its place and its calls stay on the phone; nothing is sent and what is read is not counted. Said "in the versions that have it" until a version for everyone carries it; the app's own row (`keep_phone_daily`) joins P1's quoted lines then | [ADR 0062](../adr/0062-the-daily-reading-three-times-a-day-with-an-alarm.md): on the phone only, no event; [daily-reading.md](screens/daily-reading.md), "What is kept, and where" |
| P5 | The city is chosen from a list in the app; the approximate place is asked only on the press, the nearest city taken, the position not kept, nothing sent | [moon.md](screens/moon.md), "Without a city"; the app's manifest asks for the approximate location only |
| P6 | The backup is the phone's service | [account.md](screens/account.md), «على هاتفك»; `backup_rules.xml` and `data_extraction_rules.xml` leave out only the files `usage` and `session` |
| P7 | For a person who signed in the phone also keeps: the sign-in itself, and a copy of the account as the service last gave it (the chosen name, the picture's number, the account number, the role, the day); what is being written in a request to recite, until it is sent or deleted, and through a sign-out; on an owner's phone, the last copy of the record | ADR 0057, "What the phone keeps" and its amendment ("What an owner's phone keeps is one thing more"); as built: `PhoneKeptSession.kt` |
| P8 | That file is left out of the phone's backup; signing out or deleting the account removes the sign-in, the copy and the record from the phone | The same; the two files of backup rules. Of Firebase's own file with the sign-in the page says only that it is removed at a sign-out: whether a backup carries it is ADR 0057's ("a sign-in that a backup carries to another phone … is dropped"), and the page does not say it |

### Privacy: what is counted (`counted`)

| # | The page says | From |
|---|---|---|
| C1 | Anonymous counts, to improve the app; on from the first opening until turned off | ADR 0039; the plan, rule 1; `keep_switch_on` |
| C2 | A line on the main page says so, from the second opening, until answered | The plan, "The switch, and what people are told" |
| C3 | Processed by Google's Firebase: Analytics and Crashlytics | ADR 0048 |
| C4 | The three rows of «ما نعدّه», quoted | `keep_screens`, `keep_tool`, `keep_roles` and their `_text`; `WhatWeKeepScreen.kt`, `counted`. As version 0.16.0 has them |
| C5 | The words of a search are not sent, whether it found something or nothing | The plan, "Searches that find nothing" ("No build sends `search_zero`") and rule 5; as built: `Analytics` is given `NoUnlinkedSink`. The strings of the tag `v0.14.1` (`keep_search`, `keep_search_text`, `keep_if_off`) against those of `v0.16.0`, where they are gone; [account.md](screens/account.md), «ما نعدّه». Until 29 December 2026 the page also said that 0.14.1 and versions before it told the person that such words are counted, which was not true: disagreement 1, ended |
| C6 | Codes and counts: the screen and its door, a button, a search's results as a group, a download's end | The plan, Q1 to Q7 and rules 5, 8 and 9 |
| C7 | Listening's length as a group | The plan, rule 3; `minutes_bucket` |
| C8 | Some choices of the settings | The plan, Q12 (`setting_change`) and "User properties" (`theme`, `text_scale`, `text_form`) |
| C9 | Two fields of "yes" or "no": whether an account is signed in, and whether a part is open. Every phone sends "no" in both today, also one with an account signed in | The plan, "User properties" (`signed_in`, `open_diyaa`, `open_furqan`, `open_study`) and "Changes in v3.16" ("`signed_in` is still `no` from every phone"). **Disagreement 11** |
| C9a | For a person who is offered the sign-in: that the sheet was opened, how a sign-in ended (done, closed, failed) and by which provider; nothing of the account | The plan, "The account's pages (v3.15)" and "Changes in v3.16": `sign_in_prompt`, `sign_in_result` (`done`, `cancel`, `error`; `google`, `apple`) |
| C10 | The tool's own events | The plan, "What Firebase adds by itself" |
| C11 | The tool's own random number for the install; never joined to an account; kept nowhere but on the phone. And a second number the tool carries with the counts: the install's number at Firebase, which is kept with the account of a person who signed in and allowed notices (A11) | The plan, rule 2 and the note under rule 7; ADR 0054, its amendment (read in the pinned counting library: `firebase_instance_id` beside `app_instance_id`) |
| C12 | Phone or tablet, the system and its main version, the app's version, the language | The plan, "What Firebase adds by itself" |
| C13 | The country, the region and the clock's distance from world time, from the connection; not asked for; no setting stops the country; the city is not kept | The same; ADR 0039, "What stays open" |
| C14 | Never sent: a position in the Quran; a place from us; an identity; anything written | The plan, rules 3, 4, 2 and 5 |
| C15 | In Firebase's settings: data sharing, Google signals and ads personalisation off; kept 14 months | The plan, "In Firebase's own settings" |
| C16 | The switch, where it is, and that it covers counts and crash reports together | The plan, rule 1; [account.md](screens/account.md), الخصوصية |
| C17 | Off: counting stops at once and what waits is deleted | The plan, rule 1; ADR 0048 |
| C18 | Off: the phone sends its install's number alone to a service of ours, which asks Google to delete and writes the number nowhere, not in its log either; the number waits and is sent again until answered | The plan, rule 2; ADR 0048, "Forgetting an install"; as built: `InstallForgetter.kt`, `firebase/functions/src/index.ts` (`forgetInstall`). The page says "is asked to be deleted", where the app's line says «نحذف». It says "writes nowhere" and not "keeps nothing": the function counts requests by the connection's address in its memory to turn back a flood (`RateLimiter`), which is said under O5 |
| C19 | Crash reports already sent go with the install's number; none is kept past 90 days | The plan, "The switch, and what people are told" |
| C20 | Nothing is sent afterwards, not even that it was turned off | The plan, rule 1 |
| C21 | A person who holds a role is not counted, from the moment they sign in; the phone keeps that they hold one, not which | The plan, rule 6 and "Changes in v3.16"; `keep_role_text`; as built: `Role.holdsARole`, `RoleHeld` |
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

The numbers A1 to A25 are those of the first writing, so that a row named elsewhere is still that row; A26 onwards are new.

| # | The page says | From |
|---|---|---|
| A1 | Only for a person who signs in | [realtime.md](realtime.md), "What is bound"; ADR 0054 |
| A2 | Reading, listening and the radio need no account | ADR 0054, "Consequences" |
| A26 | Signing in is on trial: offered in the Android version that updates itself, and only to a person who turned on «النسخ المبكرة». Nothing of this part is kept about a person who has not begun a sign-in, and nothing is sent from their phone to the sign-in service | [account.md](screens/account.md), "Who is offered the way in"; `account_sign_in_trial`; ADR 0057, "How the rules of privacy are held" ("Nothing of these libraries runs for a person who is not signed in and is not signing in"). "Begun", not "signed in": see "What the pages deliberately do not say" |
| A3 | Sign-in is with a Google account through Firebase's sign-in; no password of ours, no phone number; Apple's sign-in is not built and the iPhone app has none | ADR 0054; ADR 0057 ("Owed: the iPhone's side") |
| A4 | The twelve rows of «عندنا», quoted | `keep_ours_name` to `keep_ours_request_text`; `WhatWeKeepScreen.kt`, `ours`; [account.md](screens/account.md), "«ما نحفظه عنك», for a signed-in person" |
| A5 | The two lines under them, quoted: kept with Google's Firebase; deleted at once, and five things remain | `keep_ours_text`, `keep_ours_deleted` (five since 26 December 2026: disagreement 13, mended) |
| A36 | Two rows more of «عندنا», quoted, each shown only while it is kept: «تذكيراتك بالبث» and «ما حدّدته من بث», with their lines (since 26 December 2026, with the lives' schedule) | `keep_ours_reminders`, `keep_ours_reminders_text`, `keep_ours_lives`, `keep_ours_lives_text`; `WhatWeKeepViewModel` (`remindersKept`, `livesKept`); ADR 0054, its second amendment |
| A37 | **The lives' schedule and its reminders** (`#schedule`): who sees the schedule (a person who is signed in; a phone nobody is signed in on asks nothing); what is kept for a live that was set (title, what is recited, day and hour, repeat, who set it, the name of their time zone); what a signed-in person sees, and that the zone is shown to nobody; «ذكّرني» kept with the live for the account, with when; a notice ten minutes before and another when the live begins, to the phones whose address is kept; what a live's notice carries (its kind and the live's id; the app writes the title and the reciter's name; never a verse); when each is deleted; who changes and cancels; that a signed-in person's phone listens for one word, that the schedule changed, what it does not say, who else could listen and what they would learn, and when the phone stops (since 27 December 2026); that no live is begun from the app yet | ADR 0054, its second amendment, and its third for the word (`house.ts`, `Moved`; `lives.ts`, `scheduleMoved`; `ScheduleWord`; `moved.test.ts`, `ScheduleWordTest`); [realtime.md](realtime.md), "The schedule, on Firebase"; [live-rules.md](live-rules.md), "A live's place in the schedule" (`remindBefore`, ten minutes: **if that number changes, this sentence does**); as built: `lives.ts` (`KeptLive`, `cardOf`, `remind`, `after`, `passTime`), `NoticesOnFirebase.ofALive`; `EmulatorScheduleTest`. **"A person who is signed in" is held by a test:** the functions write nothing to `lives/`, the one collection of lives the database's rules let anyone read, and `emulator/lives.test.ts` reads it empty after a live is set, changed, near, begun and set again, and reads `plans/` refused with no sign-in. If a card is ever written there, or the rule for `plans` opened, this sentence changes first |
| A6 | A row is shown only for what is kept today: the reminders' row while a reminder is kept, the lives' row for a reciter and an owner while they have a live that has not begun; the row of the blocked people while there is somebody. The rows of the questions and of what is written in a live are there for everyone who is signed in, and nothing of them is kept but from a live the person is in, until it ends (changed 28 December 2026: it said that neither had a page) | [account.md](screens/account.md), "«ما نحفظه عنك», exactly as it is" (26 December 2026: disagreement 10, mended in the app) |
| A11 | **The phone's address for notices:** kept with the account, with when the phone last gave it and a note of whose it is, only for a signed-in person whose phone lets the app notify and who has not turned «أخبار حسابك» off; what the phone is then told; what a notice carries; that it is the install's number at Firebase, which the counting tool carries with the counts, and that we do not join them and are shown nothing that would; when it is removed; a sign-out with no connection | ADR 0054, its amendment (the owner, 26 December 2026, answer 1); [realtime.md](realtime.md), "A phone is told"; as built: `account.ts` (`phone`, `leave`), `house.ts` (`PhoneWord`, `tellPhones`), `NoticesOnFirebase`; the emulator, `EmulatorNoticesTest` |
| A7 | The full name: kept by Google's sign-in record by itself, and a copy with the account so that a search finds the person | ADR [0056](../adr/0056-the-providers-full-name-is-kept-with-the-account.md) (accepted); as built: `account.ts` (`fullName`, `fullNameKey`). Who sees it is the app's own row, quoted in A4 |
| A8 | What Google tells us it is you by: Firebase's id and Google's id for the person | Research, part 3; as built: `account.ts`, `subject`. "Nobody sees them" is the app's row; A19 says who can all the same |
| A13 | The record's lines: one for each role given to the person or taken, or given or taken by them: by whom, to whom, from, to, when; a person the service named an owner has a line that says so | Research, part 3 (`record/{line}`); as built: `owners.ts` (`give`), `requests.ts` (an accepted request), `account.ts` (`SERVER`) |
| A27 | The request to recite: a member who holds no role can ask, from حسابي. Kept: the four answers in the person's words, with the name of the phone's time zone; no phone number, address or document | ADR 0054, "A person can ask to become a reciter"; [account.md](screens/account.md), "The request to recite"; as built: `requests.ts`, `FORM` |
| A28 | Kept too: where the request stands and since when; the conversation, text only, of each line its text, its time and which side wrote it, never who of the house; the sentence written with a decline | As built: `requests.ts` (`Kept`, `SaidLine`, `sentence`); the emulator, "A conversation's line says which side wrote it, not who" |
| A29 | What is written before sending stays on the phone; the service is told only that a request was begun | [realtime.md](realtime.md), "What is being written stays on the phone"; `EmulatorRequestFlowTest` ("begun, with no word of it in the database") |
| A30 | Who reads it: the person; the owners and a «مشرف أول» once it is sent. With it they are given the chosen name, the picture's number and the day of joining, and not the full name, the email or the account number | As built: `requests.ts` (`requests`, `RequestPage`, `pageOf`); the emulator, "Reading, as an ask" |
| A31 | Kept while it is open and thirty days after its answer, then deleted with its conversation; taken back, deleted at once; a new one after a decline deletes the old one and its conversation | ADR 0054, "What is kept, and until when"; as built: `requests.ts` (`KEPT_AFTER_ANSWER_MS`, `Start`), `tick.ts` (`sweep`) |
| A32 | Accepted, the person holds the reciter's role and the record gains a line; no notification reaches a phone for an answer or a message | As built: `requests.ts`; [account.md](screens/account.md), "Nothing tells a phone of an answer, a message or a new request yet" |
| A9 | When the sign-in was made, the last sign-in, whether the email is verified | Research, part 3, the same table |
| A10 | The address of the Google account's photo: our service empties the field it can reach at the first request, never read or shown; a copy may stay in Google's own part of the record | The emulator, "Smaller, and decided in building"; as built: `account.ts` (`photoURL: null`). **"May": seen in the emulator only.** What the real service keeps there was not looked at ("What was done" does not have it) |
| A12 | When the role last changed, and a copy of the role on the sign-in itself | Research, part 3 (`roleAt`; "the claim") |
| A33 | For a person named an owner: their sign-in email is also in the owners' list, in the database, written by whoever administers the project and read by no phone | Research, part 3, "The owners' list"; as built: `account.ts` (`ownership`), `owners.ts` (an owner unmade is taken off it); Done (the owners' record) |
| A15 | Google keeps the address of a sign-in for a few weeks; the address of a phone's requests to the accounts' service is not kept in Google's log; our service's own log line is a fixed word for what was asked and answered | Research, part 3: "Firebase Authentication keeps logged IP addresses for a few weeks"; Done ("The requests to `account` and `house` are kept out of Google's log"); as built: `firebase/functions/scripts/log-exclusion.mjs`, `accounts/functions.ts` (`callable`) |
| A14 | The service is able to keep a part opened for the person by name; the page that opens one is not built | The emulator, "Wrong, or changed in building", 1; as built: `owners.ts` (`setPart`); [account.md](screens/account.md) («ما هو مفتوح», O6, "a later piece") |
| A16 | You see, in حسابي, your name, picture, role, when you joined and your account number, and your request on its page. People see the chosen name, the picture and the role, never the full name or the email; today no page shows an account to a person who holds no role, or to a «مشرف» or a «قارئ» | [account.md](screens/account.md), "حسابي, signed in" and "Nothing of it shows to a person who may not use it"; `name_first_text` («اسمك الكامل وبريدك لا يراهما الناس»). The first writing said "you see all of your own", which was more than حسابي shows |
| A17 | A «مشرف أول» who looks a person up also sees the account number, the day of joining and the full name; a person is looked up by the whole name people see, the whole full name, the account number, or the whole email by someone who knows it, and the email is not sent to them; they read the requests to recite | As built: `houseRefusal`; `owners.ts`, `find`, `rows`, `seesFullNames`, `seesEmails`; [account.md](screens/account.md), "Over the real service" ("A name is found whole"); `requests.ts` (`answersRequests`) |
| A18 | Owners also see the email, the list of accounts and the record | As built: `seesEmails`, `browse` (the newest 500), `houseRefusal` |
| A19 | Whoever administers the project at Google can read everything in it | Research, part 6, "Who can read it" |
| A20 | Google holds and processes it for the project | Research, part 6 (Firebase's own description of itself as the processor) |
| A21 | No phone writes to the database or reads from it; everything is asked of the service, which checks who asks | Research, part 3, "Two decisions that shape it"; ADR 0057, "No Firestore"; the emulator (978 tries from outside) |
| A22 | We never join the counts to an account, and are shown nothing that would | ADR 0054, its amendment; ADR 0057 (`ArchitectureTest`); the plan, rules 2 and 7 with their note |
| A23 | The sign-in record, with the email and the full name, is at Firebase's sign-in service; **Google says** that this service is run only from data centres in the United States | Research, parts 3 and 6, quoting Firebase's privacy page: "The Firebase Authentication service is run only from US data centers". Said as Google's own statement, which is all the research could establish: nobody looked at where a record lies |
| A24 | The account's record and what is under it, with the copy of the full name, the record of roles and the requests to recite, is in a database in Belgium | Done ("The database is in Belgium"); as built: `firebase/firebase.json` (`europe-west1`) |
| A34 | The accounts' service runs at Google in Belgium, beside the database | Done (`account`, `house` and `tick` deployed in `europe-west1`); as built: `accounts/functions.ts` (`REGION`) |
| A35 | Our older services, which are for every phone: the recitation's, the one that deletes an install's counts, the one for the word of an update, run at Google in the United States | Done ("The three older functions were never touched"); research, part 6, "Where it is held" ("today in Iowa (`us-central1`)"); the emulator's listing |
| A25 | *(Moved to `others`, O3: the notification service, in Google's own words.)* | |

### Privacy: the live (`live`)

| # | The page says | From |
|---|---|---|
| L1 | What a live adds while it runs, for a person who is signed in and in it; a phone nobody is signed in on is in no live. During the recitation only the reciter is heard; nothing is recorded; chat text is deleted when a live ends; listeners never see a guessed verse (changed 27 December 2026: it said that the live room is not built, and that the page would be changed when it was) | `CLAUDE.md`, "The live keeps its promises"; [realtime.md](realtime.md), "A live, on Firebase" |
| L2 | **What is kept while a live runs** (`#live-kept`): that the person is in it, since when, from which phone by a word drawn at each start of the app, and when that phone was last heard from; what they do in it; who sees what; when it is deleted (as the live ends; ten minutes of how it ended; two hours for a chat its reciter kept); the people they block; their account deleted meanwhile | [realtime.md](realtime.md), "What is kept, and for how long"; [live-rules.md](live-rules.md), "What a phone is sent" and "An account deleted while a live runs"; as built: `onair.ts` (`OnAir`, `Over`, `WAITS`), `account.ts` (`unblock`, `blockedBy`) |
| L3 | The sound passes through a voice server on the owner's own computer, which is given a name made for that live alone | ADR 0058, ADR 0059; `token.ts`, `identity` |
| L4 | In the box: the live is on trial, its sound is in early versions alone and reaches only a phone on the network of the computer it passes through, for which Android 17 and later asks the person's leave; what the part names is kept of that live alone (changed twice on 28 December 2026: it said that no live runs, and then that no published version has its sound) | [screens/live.md](screens/live.md); [screens/dhikr.md](screens/dhikr.md), "«بث جديد»"; ADR 0059, amended. **The version for everyone that has a live's sound takes the box out** |
| L5 | **What the microphone is for:** the leave is asked only of whoever is to be heard, a reciter before the live and a person let onto the stage; the voice leaves the phone only in a live and with the microphone open in it, and is recorded nowhere; the check before a live sends nothing; whoever listens is asked for none (28 December 2026, with the first published version that holds the voice library) | [screens/live.md](screens/live.md), "The sound of a live" and "The reciter's page"; `LiveRoute`, `ReciteRoute`, `microphoneBefore` |

### Privacy: who else (`others`)

| # | The page says | From |
|---|---|---|
| O1 | Every server contacted sees the connection's address, the time and what was asked | The plan, rule 2 ("Like any request, that one reaches the function from the phone's address"); ADR 0052, context |
| O2 | Google's Firebase: counts and crash reports, the update's word, our small services, the sign-in and the account | ADR 0048, 0049, 0007, 0054, 0057 |
| O3 | The update's word: the app's two lines, quoted; not under the switch; kept while the app is installed; never read; tied to no account; Google says the notification service runs on its global network | `keep_told_number`, `keep_told_text`; ADR 0049, "What it costs"; research, part 6, "Where it is held" (Google's "global infrastructure"). **"Tied to no account" is re-read when the phone's address is sent:** see that section. **Since 26 December 2026:** never read and tied to no account, except for a person who signed in and allowed notices, for whom it is the phone's address (A11); the app's row then ends «وهو نفسه عنوان هاتفك المحفوظ مع حسابك.» (`keep_told_text_account`). **Since 27 December 2026:** by the same number the phone of a signed-in person listens for a change of the lives' schedule, and the app's row says so (`keep_told_text_signed_in`, `keep_told_text_account`); the notification service's own item says what is sent for it and what Google learns by it (ADR 0054, its third amendment) |
| O4 | Quran Foundation: the page fonts and the surah names at the first opening; the recitation and the radio heard or downloaded surah by surah; it sees the address and the file, so the surah | `THIRD_PARTY.md`; ADR 0007; ADR 0052; as built: `FontDownload.kt` |
| O4b | mp3quran.net and GitHub: a surah of a reciter who is not علي جابر, heard from the first and downloaded from the second, each in the other's place when it does not answer; each sees the address and the file, so the surah. Said "in the versions that have them" until a version for everyone does | [ADR 0076](../adr/0076-more-reciters-each-with-a-table-of-times-and-our-own-copy.md); [listening.md](screens/listening.md), "The reciter"; `RecitersTest` |
| O4a | mp3quran.net: a clip's part of a surah's file, after «نزّل»; it sees the address and the part. Said "in the versions that make clips" until a version for everyone does | [ADR 0074](../adr/0074-a-clip-is-made-on-the-phone-from-mp3qurans-recitation.md); [clip.md](screens/clip.md), "The sound"; `ClipSoundsTest` |
| O5 | Our service "recitation", at Google in the United States, is asked by the surah's number; it writes nothing of the request anywhere, and nothing in its log; in its memory alone it counts requests by the connection's address for a minute, to turn back a flood; Google's log of requests to it keeps the address and the time for 30 days | As built: `firebase/functions/src/index.ts` (`recitation` reads `surah`, writes no log line, and asks `RateLimiter` with `rawRequest.ip`); `recitation.ts` (`RateLimiter`, a list in the instance's memory); research, "What is there today" (`us-central1`) and part 3, "What the logs keep"; ADR 0048 (only `forgetInstall` is taken out of the log). **Disagreement 6.** The first writing said "keeps nothing", which passed over the limiter |
| O6 | GitHub: the version that updates itself asks it for the new version, at opening and about twice a day, and downloads from it | ADR 0041, ADR 0049; as built: `app/android/build.gradle.kts` (`releases`), `UpdateCheckWorker.kt` |
| O7 | The radio asks nobody what is on air; the moon is computed on the phone; no advertising and no advertising ID | ADR 0052; [moon.md](screens/moon.md); ADR 0048, "Nothing for advertising" |
| O8 | The sign-in, for a person who begins one: Google's services on the phone show their sheet, and Google is given the project's sign-in id, a random word for that request, the app's package name and signature; Firebase's sign-in service is handed Google's signed word (the Google id, the email, the full name, the photo's address), and with every sign-in and renewal the connection's address, its library's version and the phone's system, and the app's id in Firebase | ADR 0057, the table of the three libraries, quoting [Firebase: data disclosure](https://firebase.google.com/docs/android/play-data-disclosure) |
| O9 | The accounts' service, in Belgium: asked for a signed-in person at the sign-in, at each opening of the app and each return to it, and with everything asked in the account; a request carries the sign-in's pass and what is asked, and nothing else; while the person is in a live, each few seconds for its reciter and from each ten seconds to each half a minute for a listener (since 27 December 2026); the schedule, when ذِكر or «مواعيد البث» is opened, each minute while it is in front, and at the word that it changed | `onair.ts`, `WAITS`; `ScheduleViewModel` (`shown`, `beats`), `ScheduleWord`; ADR 0057, "No functions library of Firebase's" (`HttpFunctionsTest`); [realtime.md](realtime.md), "The role" and "When it is asked" |

### Privacy: how long (`kept-for`), yours (`yours`), children, changes

| # | The page says | From |
|---|---|---|
| K1 | Counts 14 months; crash reports 90 days; the install's number with messaging while the app is installed, and its listening for a change of the schedule, or for an announcement sent, until the person signs out or deletes the account | C15, C19, R3, O3; `ScheduleWord` (`follow`) |
| K2 | An account is kept until it is deleted; no length of time deletes it | Research, part 6, "What accounts add" ("Until: the account is deleted"); as built: `tick.ts` sweeps requests, phones and marks, never accounts |
| K3 | The phone's address for notices: until «أخبار حسابك» is turned off, the notifications are stopped, the person signs out on that phone, the account is deleted, or two months pass without the phone giving it | As built: `account.ts` (`leave`), `tick.ts` (`PHONE_UNSEEN_MS`), `house.ts` (`forgetPhone`, when the sender calls it dead); `NoticesOnFirebase` (`settle`, `leaving`) |
| K4 | The record of role changes has no end date today | Research, part 6, "Kept without an end today"; the emulator ("nothing sweeps it yet") |
| K5 | Google's logs: a sign-in's address a few weeks; the recitation service's requests 30 days; the accounts' requests and the request to delete counts not kept | A15; O5; ADR 0048 (`forget-install-requests`); Done (`accounts-requests`) |
| K6 | After deletion Google removes the sign-in's data from its systems and backups within 180 days | Research, part 3, "Deleting an account", quoting Firebase's privacy page |
| K7 | The request to recite and its conversation: while it is open and thirty days after its answer; at once if taken back | A31. The first writing's "when built: failed searches six months" is gone from the page with the app's own row (C5) |
| Y1 | See: حسابي and «ما نحفظه عنك»; what is not a row of that page is listed here | [account.md](screens/account.md), "Still kept and not a row"; A9, A10, A12, A14, A15, A33 |
| Y2 | Change the name with «عدّل» and the picture from «صورتك»; the email and the full name are the Google account's and are changed there; the full name kept with the account follows at the next sign-in | `account_edit`, `account_picture`; ADR 0056; the emulator, "The full name" ("It follows the provider"), seen in the emulator only. Of the email nothing is said: whether Firebase's copy follows a change is **not checked** |
| Y3 | Sign out: what is on the phone stays; the account is there at the next sign-in | `leave_text`, quoted |
| Y3a | Take back a request to recite: «اسحب الطلب» on its page, deleted at once with its conversation. Delete the account: حسابي ← «احذف حسابي» | [account.md](screens/account.md), "«اسحب الطلب» asks first" and "«احذف حسابي»" |
| Y4 | The app has no way to take a copy; a person can write | Research, part 6 ("There is no way to take a copy away"). The address is the owner's word; answering it is a duty he takes on by publishing |
| H1 | The app asks nobody's age and keeps nothing more for anyone; reading needs no account; sign-in is with a Google account, whose age rules are Google's | ADR 0039 ("The app has no age limit"); research, part 6, "Children". The research's proposal (an account only for people old enough to hold their own Google account) is **not decided**, so the page does not say it |
| X1 | The page changes with the app; its date is at its top; its history is in the repository | This page; the link is to the file's commits on `main` |
| X2 | The site is plain pages: no program, no tracker, nothing from another server; GitHub hosts it, and GitHub says a visitor's connection address is logged and stored for security purposes | `tooling/check/site.sh`; `.github/workflows/pages.yml`; [GitHub: what is GitHub Pages](https://docs.github.com/en/pages/getting-started-with-github-pages/what-is-github-pages), "Data collection" ("the visitor's IP address is logged and stored for security purposes"). True only while the site is served by GitHub Pages |

### Deleting an account

| # | The page says | From |
|---|---|---|
| D1 | In the app: حسابي ← «احذف حسابي», under «خروج»; the app asks first («تحذف حسابك؟») and says what is deleted and what remains; then the account is deleted at once and the phone has nobody signed in; signing in again with the same Google account makes a new account with a new number | [account.md](screens/account.md), "«احذف حسابي»"; [design-requests.md](../design-requests.md) ("The public page's path is: حسابي ← «احذف حسابي»"); `account_delete`, `delete_title`, `delete_text`; ADR 0054 ("at once") |
| D5 | An account that holds an owner's role is not shown «احذف حسابي», and the service refuses to delete it; by message it is not deleted while it holds the role | As built: `deleteRefusal` (`role.isOwner`: every owner, the top one and the others), `AccountScreens.kt`; `delete_owner`; the emulator, step 8. **The task's words said "the top owner":** disagreement 12 |
| D2 | Without the app: a message from the sign-in's own email, with the account number if known; the account is found by its email, deleted as the app deletes it, and the person answered | **Proposed here, and taken by the owner with the three gaps.** Finding by the whole email is built (`owners.ts`, `find`). Running the deletion for someone else is not: see "Before the pages are published" |
| D3 | Within 30 days | The owner, 26 December 2026 ("The gaps, filled") |
| D4 | A message from another email deletes nothing | **Proposed here** |
| D6 | Deleted at once: the record (name, the full name's copy, picture's number, role, day, what Google tells us it is the person by); the request to recite with its conversation; the sign-in with its email and full name | As built: `account.ts`, `deleteAccount`, steps 2, 6 and 7; the emulator, step 8, and "The full name" ("It goes with the account") |
| D17 | On the phone the deletion was made from: the sign-in, and the copy of the account the phone keeps | [realtime.md](realtime.md), "Deleting the account" and "Lost cleanly"; as built: `Session.deleteAccount`, `PhoneKeptSession.keep(null)` |
| D7 | Deleted besides: the blocked people; what the person wrote, asked about and reported in a live that runs; the name on a part's list; a live set and not begun. The phone's address for notices is in D6's list since it is kept (changed 28 December 2026: the questions and the blocked people were in a box, as what nothing keeps yet) | The same function, steps 1 and 3; A6, A11, A14 |
| D8 | The Google account itself is not touched | As built: step 7 deletes Firebase's sign-in only |
| D18 | The app's own words before it deletes, quoted | `delete_stays` |
| D9 | The number stays taken with nobody, so that it is never given twice | Step 5; research, part 7, question 21 |
| D10 | Lines of the record stay with a mark in the person's place, which the app shows as «حساب محذوف», so that the owners know who changed what; the line holds neither the name nor the id; an owner's phone may show the line with the name until it next asks the service | Step 4 (`GONE`); [account.md](screens/account.md), «سجل التغييرات» ("A line whose person deleted their account stays") and "Over the real service"; ADR 0057's amendment (an owner's phone keeps the record as last given, with the names) |
| D11 | Google's copies: within 180 days; the database as it was an hour before, readable only by whoever administers the project | Research, part 3, "What remains that we cannot read" |
| D12 | Google's logs: a sign-in's address, a few weeks | A15 |
| D13 | What is on the phone stays | As built: `Session.deleteAccount` and `Session.signOut`; `delete_stays` |
| D14 | We do not join the counts to the account, so deleting it does not delete them; a phone's address kept with the account is deleted with it | ADR 0054, its amendment; the plan, rule 2 |
| D15 | The counts of a phone: the switch, with no account and no message | C16 to C19 |
| D16 | With the app removed while the switch was on, a phone's counts cannot be found, and go at 14 months | Follows from the plan's rule 2 (the tool's own number is kept nowhere but on the phone) and C15. An inference of this page, not a sentence of a document |

## Where the documents and the code disagree

Each is said on the pages as the code has it. The numbers are those of the first writing, and other pages name a point by its number; a point the app has since mended says so and stays, so that its number still means it.

**Mended since the first writing:**

- **2. «وتُحذف كلها حين تحذف حسابك».** *Mended in 0.15.0.* The app's line now says what a deletion leaves, in the words of `keep_ours_deleted`, and the public page quotes it. What is left of the point is 13, below.
- **3. "Nothing kept that is not a row."** *Mended in part in 0.15.0:* the full name, the two ids and the record's lines are rows of «عندنا». Still kept and not a row: when the sign-in was made and last used and whether its email is verified; when the role last changed, and the role's copy on the sign-in; an owner's email in the owners' list; Google's log of a sign-in's address ([account.md](screens/account.md), "Still kept and not a row"; [design-requests.md](../design-requests.md), *for the owner*). The public page lists them.
- **4. Who sees the full name.** *Answered:* the owner, 26 December 2026, "owners and top moderators" (ADR 0056, accepted). The code, the app's row and the page agree.
- **1. The words of searches that found nothing.** Nothing ever sent them, and up to 0.14.1 the app said they were counted. *Ended* on 27 December 2026, when 0.19.1 became the newest for everyone; the page's sentence about it left on 29 December.
- **5. Where «احذف حسابي» is.** *Built in 0.15.0* on حسابي, under خروج, and the page's path is that. The board's two places (الإعدادات under الخصوصية, and «ما نحفظه عنك») are not built, and the page does not name them.

**Still standing:**

- **6. "Nothing about what you read or hear."** True of the counts. But to play a surah that is not on the phone, the phone asks our `recitation` function by the surah's number, and Quran Foundation's servers then serve that file: both see an address and a surah. Google's log of requests to `recitation` keeps the address and the time for 30 days; it was switched off for `forgetInstall` and for the accounts' two functions only. Whether the log's line also holds the surah was not read; our own code writes none. The page says all of this under "Who the app contacts".
- **7. `README.md` lists the study of an ayah** under "What it does". It is not built. The first page leaves it out.
- **8. `CLAUDE.md` names the licence PolyForm Noncommercial (ADR 0030);** `LICENSE`, `README.md` and `USING.md` say PolyForm Strict (ADR 0053). The pages name no licence.
- **9. «لا اسم ولا مدينة»** beside a country and a region taken from the connection: known, and open in ADR 0039. The page quotes the app's line and says the country and the region in the next list.

**New with the second reading:**

- **10. Three rows of «عندنا» say what is not kept.** «أسئلتك», «من حجبتهم» and «البثوث التي طلبت التذكير بها» with «وعنوان هاتفك الذي يصله التنبيه» are rows of the app's page for every signed-in person, and nothing of them is kept: their parts are not built, and no published version gives the service a phone's address. The sign-in sheet's line (`sign_in_kept`: «… وبريد دخولك ، وأسئلتك») and the settings' row for a signed-in person (`settings_keep_about_account`: «اسمك ، وأسئلتك ، وما نعدّه») name the questions too. The app says more than it keeps; the public page says which rows are ahead (A6, A11). **Mended in the app, 26 December 2026: a row is shown only for what is kept today, and the sign-in sheet's line and the settings' row no longer name the questions.**
- **11. `signed_in` says "no" for a signed-in person.** The tracking plan's user property is sent as `no` by every phone, though sessions are real since 0.15.0 (the plan, "Changes in v3.16": the analysis agent's to read first). The page says what is sent (C9).
- **12. Which owner is not shown «احذف حسابي».** The task for the second reading said "the top owner is not shown it". The rule (`deleteRefusal`) refuses every account that holds an owner's role, and the row is hidden from each of them. The page says "an account that holds an owner's role". **Read again, 26 December 2026: the service refuses every owner and the app follows the service; nothing was changed.**
- **13. "Except three."** The app's line under «عندنا», and its question before a deletion, name three things a deletion leaves: the number, the record's lines, Google's backups. Two more remain for a while and are not in those lines: Google's log of the address a sign-in came from (a few weeks), and the database as it was an hour before, readable by whoever administers the project. The deletion page lists all five. **Mended in the app, 26 December 2026: its line under «عندنا» and its question before a deletion name all five.**
- **14. "Keeps nothing."** ADR 0048 and the functions' own comments say `forgetInstall` and `recitation` keep nothing. Each counts requests by the connection's address in its instance's memory, to turn back a flood (`RateLimiter`); nothing is written anywhere. The page says "writes nothing anywhere" and names the count (O5).
- **15. ADR 0054 names the row «اطلب أن تكون قارئًا».** The app's is «اطلب أن تتلو», by the ruling that no line follows a person's gender ([design-requests.md](../design-requests.md)). The page names neither.

## What the pages deliberately do not say, and why

- **No legal words.** No "controller", "processor", "legal basis", "consent", "rights under" any law, and no law's name. No law was read; which laws apply is the first question for a lawyer.
- **No "we never sell or share your data"** and no other sentence privacy pages usually carry. Each would be a promise no document makes. What is true is said as what happens: who processes, what is off in Firebase's settings, no advertising ID.
- **No organisation, address or country.** None exists in the documents.
- **Not where the counts are held.** No document says where Firebase keeps Analytics' data.
- **Not that Google deletes an install's counts within some time** after it is asked. No document gives a time.
- **Not where a sign-in's record lies, as a fact of ours.** The page gives Google's own sentence about its sign-in service and says it is Google's (A23).
- **Not which reading a reciter recites in.** The app names no riwayah (the owner, 26 December 2026), and the pages do not either.
- **Not the private room in which a person who asked to recite is heard.** It is not built and no page of the app names it.
- **Not what an account is for in a live** (asking, writing, speaking): none is built.
- **Not what is left by a sign-in that Firebase took and our service did not finish.** The page says nothing is kept about a person "who has not begun a sign-in", and no more. By the flow as written ([realtime.md](realtime.md), "The flow of a sign-in"), a sign-in that Firebase accepted at step 3 and that failed before step 5 leaves the phone signed out; whether Firebase's own record of that sign-in, with the email and the full name, then stays until a later sign-in is finished was **not checked**, in the emulator or on the real project. *For the owner and whoever next works on the sign-in.*
- **Not that Google's sign-in is open to any Google account.** It is ("What was done": left "In production"); the limit on who is offered it is the app's, which is what the page says.
- **Not the three permissions the sign-in's libraries add** (ADR 0057): the phone asks the person for none of them and the app uses none.
- **Not all that the voice library adds** (ADR 0058; [realtime.md](realtime.md), "The voice"): the kinds of foreground service, the sound's settings, and Bluetooth on Android 11 and older, for which no phone asks the person anything. What the person is asked is on the page since 28 December 2026, when the early versions got the library: the microphone (L5) and the devices of the network (L4). A version for everyone holds none of it, and its phone's page for the app lists no microphone.
- **Not an age.** No least age is decided (research, question 17).
- **Not how long the record of role changes will be kept.** Two years is a recommendation (research, question 18); today nothing deletes it, and the page says that.
- **Not that the email follows a change made at Google.** Not checked. Of the full name the page says it follows at the next sign-in, which was seen in the emulator only.
- **Not «رأيك»,** which is not built, nor the voice server, which is the live's.

## The gaps

**None is left** (the owner, 26 December 2026; "The gaps, filled", at the end of this page). A word that only the owner can give is still written as a marker in double square brackets, and the check fails on one.

## When the phone's notification address is sent

**Done, 26 December 2026,** in the change that sends it (ADR 0054, its amendment; the owner's answer 1: kept, and said plainly). The pages and the app changed together:

- **Privacy, `account`:** the list of «عندنا» is the app's own again (no «أسئلتك», «من حجبتهم» or lives' reminders; the row «عنوان هذا الهاتف للتنبيه»; five things remain after a deletion). The `later` box is gone. A part of its own, "Your phone's address for notices" (`#phone-address`), says what is kept and when, what the phone is told, what a notice carries, that the address is the install's number at Firebase which the counting tool carries with the counts, that we do not join them and are shown nothing that would, when it is removed, and what a sign-out with no connection leaves.
- **Privacy, `counted`:** the tool's own number is told apart from the install's number at Firebase; "the counts are never tied to an account" became "we never join the counts to an account, and are shown nothing that would", there and under `account`.
- **Privacy, `others`:** the update's word says for whom the number is read and kept with an account; the accounts' service says the address is among what is asked; the notification service has an item for what is sent through it.
- **Privacy, `phone` and `kept-for`:** what the phone keeps for its notices; how long the address is kept.
- **Privacy, «طلب التلاوة»:** a notice of the answer and of a message reaches a phone whose address is kept.
- **Deleting an account:** the address is in the list of what is deleted, and out of the `later` box; the app's question is quoted with its five; the counts are "not joined", and the number kept nowhere but on the phone is "the tool's".
- **The English twins:** the same.

`tooling/check/site.sh` and `tooling/check/links.sh` pass. The main session publishes the site with the version.

## With a listener's chat (28 December 2026)

**Done in the change that builds it,** for the reason of the lives' schedule, below: the pages said that the questions, the chat and blocking "have no page yet" and that nothing of them is kept. The questions had been sent since the version before with no such row in the app; that is mended with it. The sentences that changed, each with its English twin:

- **Privacy, `account`, the list of «عندنا»:** three rows more, quoted from the app (`keep_ours_questions`, `keep_ours_chat`, `keep_ours_blocked`, each with its line), the sentence under the list (A6), and that the app's page says under «لا نحفظه أبدًا» «تسجيل البث» (`keep_never_recording`).
- **Privacy, `account` and `live`:** that no live is begun from a published version (A37), and the box (L4).
- **Deleting an account:** the box is gone, and its two are in the list (D7), as built: `account.ts` and the rules' `forget`.

**For the owner's eye:** the Arabic of the three rows is engineering's. And whether the rows of the questions and of the chat should stand for everyone who is signed in, as they do, or only while a person is in a live, which is when something of them is kept: then hardly anybody would ever read them, since a person who leaves a live's page has left the live.

## With the lives' schedule (26 December 2026)

**Done in the change that builds it,** because the pages said, in both languages, that the lives a person asks to be reminded of "are not built yet ... and nothing of them is kept", which stops being true the day that version is handed out. The sentences that changed, each with its English twin:

- **Privacy, `account`, the list of «عندنا»:** two rows more, quoted from the app (A36).
- **Privacy, `account`, under the list:** the sentence about what has no row (A6).
- **Privacy, `account`, a part of its own,** "The lives' schedule and its reminders" (`#schedule`, A37).
- **Privacy, "Your phone's address for notices":** what the phone is told gains a live that is near or called off; what a notice carries gains the live's id.
- **Privacy, `live`:** the schedule is built, the room is not (L1).
- **Deleting an account, "what is deleted":** the person's reminders, and the lives they set that have not begun with the reminders of whoever asked for them.

**Not said, on purpose:** "tell me of every live". The service keeps that choice with an account and no page of the app sets it, so nothing of it is kept for anybody today; it joins the page with its switch.

`tooling/check/site.sh` and `tooling/check/links.sh` pass. The main session publishes the site with the version.

## With the word that the schedule changed (27 December 2026)

**Done in the change that sends it** (ADR 0054, its third amendment), because the pages said what the install's number at the notification service is for, and when the app asks the accounts' service, and neither was the whole truth any more. The sentences that changed, each with its English twin:

- **Privacy, "The lives' schedule and its reminders":** one line more, "When the schedule changes" (A37).
- **Privacy, `others`:** the update's word (O3); when the accounts' service is asked for the schedule, the minute's asking among it, which the page had not said (O9); and what goes through the notification service, where the live's id was missing too.
- **Privacy, `kept-for`:** how long the phone listens (K1).
- **In the app, «ما نحفظه عنك»:** the row of the install's number, for a signed-in person.

**Not before the version that carries it is handed out:** a phone with an earlier one listens for nothing.

`tooling/check/site.sh` and `tooling/check/links.sh` pass. The main session publishes the site with the version.

## Before the pages are published

What had to be true of what runs, on the day of publishing, and where each stands after the second reading:

1. **Every gap filled, and the check passing.** *Done.*
2. **The account's part read again against the build that offers the sign-in.** *Done, 26 December 2026, against 0.16.0:* the strings of `feature/account`, `WhatWeKeepScreen.kt`, `:core:accounts`, ADR 0057 (what the libraries send) and the functions.
3. **The database is in Belgium and the accounts' functions beside it** (A24, A34). *Done* ("What was done").
4. **Google's log of the accounts' functions is switched off** (A15, K5). *Done* (the same list).
5. **ADR 0056 accepted,** and with it who sees the full name. *Done.*
6. **The photo's address on the real service** (A10). **Not looked at.** The page says a copy "may" stay.
7. **A way for the owner to run a deletion that was asked by message** (D2). **Not built.** The function deletes at the person's own request only. Until a tool runs the same seven steps for an account the owner names, a deletion by message is done by hand in the console, and "as the app deletes it" is only as true as that hand.
8. **`forgetInstall` answers** on the day (C18). ADR 0048 saw it deployed and answering on 24 December 2026; the older functions were not touched since.
9. **The app's own page brought in step.** *Done for the version on early versions; not for 0.14.1,* which everyone has: disagreement 1. Disagreements 10 and 13 are the app saying more, or less, than the code.
10. **The address the site is served from.** Google's review of the sign-in asks for a home page and a privacy page on a domain the project has verified (research, part 7, question 16). Whether the address GitHub Pages gives a repository is accepted for that was not checked. If the site moves to another host, X2 changes.
11. **A lawyer has been asked** the questions below, or the owner has chosen to publish before that, knowing it.
12. **Real people on the real service.** Version 0.16.0's «إدارة البيت» and a request between two real accounts were not yet seen on a phone when this was written (`STATUS.md`); the pages say what the code and its tests against the emulator do.

## Publishing

**Nothing here has been run.** The steps are the main session's, on the owner's word, after this page's pull request is merged. They are written from GitHub's own pages, read on 26 December 2026, and from the workflow as it is ([`.github/workflows/pages.yml`](../../.github/workflows/pages.yml)): run by hand only, the site's check first, then `site/` without its `README.md`. On that day the repository was public and had no Pages site (asked of GitHub's API: `has_pages` false).

1. **Before anything:** the pull request is merged, and on `main` `tooling/check/site.sh` ends `site read: 6 pages, 0 problems`. "To trigger the `workflow_dispatch` event, your workflow must be in the default branch" ([GitHub: manually running a workflow](https://docs.github.com/en/actions/how-tos/manage-workflow-runs/manually-run-a-workflow)); it is.
2. **Switch Pages on, with GitHub Actions as its source.** In the repository: Settings, then Pages, then, "under 'Build and deployment', under 'Source', select GitHub Actions" ([GitHub: configuring a publishing source](https://docs.github.com/en/pages/getting-started-with-github-pages/configuring-a-publishing-source-for-your-github-pages-site), "Publishing with a custom GitHub Actions workflow"). GitHub then suggests workflows: "If you already have a workflow to publish your site, you can skip this step." Nothing is published by this step alone.
   - **Or from a terminal,** by the same account: `gh api -X POST repos/Besoabulubbad/albayt/pages -f build_type=workflow` ([GitHub REST: Pages](https://docs.github.com/en/rest/pages/pages), "Create a GitHub Pages site": `build_type`, "Can be one of: `legacy`, `workflow`"; answered 201). The page shows no example with `workflow`; if GitHub answers 422, use the settings page.
   - **It worked when** `gh api repos/Besoabulubbad/albayt/pages --jq '{build_type, html_url}'` says `workflow` and the site's address.
3. **Let only `main` publish.** The workflow's job names the environment `github-pages`; "if your repository does not already include an environment called `github-pages`, the environment will be created automatically", and GitHub recommends "a deployment protection rule so that only the default branch can deploy to this environment" (the same page). After the first run, look at that environment in the repository's settings (Environments, `github-pages`): if its rule for which branches may deploy does not already name `main` alone, set it so. The names of that page's controls were not read for this.
4. **Run the workflow, from `main`:** Actions, "Public pages", "Run workflow", branch `main`; or `gh workflow run pages.yml --repo Besoabulubbad/albayt --ref main`, then `gh run watch --repo Besoabulubbad/albayt`. It fails at "The site's check" if the pages could not be published as they are, and at `actions/configure-pages` if step 2 was not done. Done, the run's page shows the address under the job "Check and publish".
5. **The address.** A project's site is served at "`http(s)://<owner>.github.io/<repositoryname>`" ([GitHub: what is GitHub Pages](https://docs.github.com/en/pages/getting-started-with-github-pages/what-is-github-pages)), so, with no domain of the owner's:

   | Page | Arabic | English |
   |---|---|---|
   | What «البيت» is | `https://besoabulubbad.github.io/albayt/` | `https://besoabulubbad.github.io/albayt/en/` |
   | Privacy | `https://besoabulubbad.github.io/albayt/privacy/` | `https://besoabulubbad.github.io/albayt/en/privacy/` |
   | Deleting an account | `https://besoabulubbad.github.io/albayt/delete-account/` | `https://besoabulubbad.github.io/albayt/en/delete-account/` |

   The address to believe is the `html_url` of step 2's answer and the one the run prints. The owner's name is written here in small letters; a host's name does not tell capital letters from small ones.
6. **Check each page, once it is up** (a first publishing can take some minutes):
   - each of the six addresses, and `…/albayt/style.css`, answers 200: `curl -s -o /dev/null -w '%{http_code}\n' <address>`; and `…/albayt/README.md` answers 404, since the folder's own page is not published;
   - each page is the file of `main`, byte for byte: `curl -s https://besoabulubbad.github.io/albayt/privacy/ | diff - site/privacy/index.html`, and so for the other five;
   - in a browser, on each page: the date at its top is the file's; «English» and «العربية» lead to its twin; the links of its foot and of its list of parts work; the two links to GitHub (the releases, the code) open; it is read at a phone's width and a wide one, in the light look and the dark one.
7. **After it is up,** a change to `site/` on `main` reaches nobody until the workflow is run again: step 4, each time.
8. **To take the site down:** Settings, Pages, the menu beside "Your site is live at", "Unpublish site". "When you unpublish your site, your current deployment is removed and the site will no longer be available"; it "does not permanently delete the site", and repository "settings or content will not be affected" ([GitHub: unpublishing a GitHub Pages site](https://docs.github.com/en/pages/getting-started-with-github-pages/unpublishing-a-github-pages-site)). The site returns only if the workflow is run again. **To switch Pages off altogether:** `gh api -X DELETE repos/Besoabulubbad/albayt/pages` (the REST page, "Delete a GitHub Pages site"; answered 204); step 2 is then needed again before any publishing.

**What publishing itself adds,** and the privacy page already says: GitHub serves the pages, and "the visitor's IP address is logged and stored for security purposes" (X2).

## For a lawyer

**These pages were written by engineering and are not legal advice.** No law's text was read for them. They say what the app does, as exactly as the code and the documents allow, so that a lawyer's time goes to the questions and not to finding the facts. They do not replace a lawyer's reading before the app opens to everyone in a store (ADR 0039; ADR 0054, "Owed"; ADR 0061: a closed test of invited people comes before it). The questions are those of the research's part 6 and of ADR 0039's "What this choice risks", with what writing these pages added.

1. **Which laws apply,** given where the owner lives and where the people who use the app live; and does a private person running a non-profit app answer for this data as a company would, or should there be a body other than him?
2. **Counting that is on by default.** Europe's and the United Kingdom's rules ask for a yes before an app stores or reads such data on a phone. Is "on, said plainly, one tap to stop" enough anywhere, and where must the app ask first?
3. **A Quran app's use says something about religion,** and an account adds a name and an email to it. Is a clear yes needed before counting, and before an account is made? Jordan's 2023 law is believed to be among those that ask. Quran Foundation, whose service the app uses, asks it of every app: "explicit, affirmative consent" before "any religious data" is collected (its requirements for developers' privacy pages, read on 29 December 2026).
4. **Google's own terms for Firebase** ask for consent from people in Europe. Are they met, and are Google's terms as the one that processes the data accepted in the form the law needs?
5. **Where it is held.** The email and the full name are in the United States; the account's record, with a copy of the full name, in Belgium. Is that allowed from where the people are?
6. **Who reads it.** Owners read every email, a «مشرف أول» every full name, and whoever administers the project can read everything. Is saying so enough, and should the people given those roles promise anything in writing?
7. **Children.** The app asks no age. From what age may a person hold an account, is a parent's yes needed below some age, and what must the stores be told?
8. **The record of role changes.** How long may it be kept, and must a deleted person's lines go entirely and not only lose the name?
9. **"Deleted", with Google's backups kept up to 180 days.** Is the deletion page's wording right, and the app's own ("deleted at once, except three")? Is a deletion asked by message, answered within 30 days, soon enough, and is the sign-in's own email enough proof of who asks?
10. **A copy of one's data.** Must a person be able to take one away, in what form and how fast?
11. **A break-in.** What must be done, and how fast, if an owner's account or the project's console is broken into?
12. **The full name beside Apple's hidden email,** when Apple's sign-in is built.
13. **What listening tells a server.** Our function and Quran Foundation each see an address and which surah it asked for. Is that data about a person's religion in the law's sense, and must Google's log of those requests be switched off?
14. **The pages themselves.** They name no legal basis, no rights by a law's name, no postal address and no authority to complain to. What must a privacy page say that these do not, and must the one who answers for the data be named with more than a name?
15. **The stores' declarations** of what is collected, and Google's review of the sign-in: do these pages serve as the page each asks for?
16. **The request to recite.** A person writes about themselves in their own words, and talks with the owners in text; both are kept thirty days after the answer, with the name of the phone's time zone. Is anything owed for free text of this kind, and is thirty days right?
17. **The sign-in on trial.** Google's sign-in is open to any Google account, and the app offers it only to a person who chose its early versions. Does a trial change what must be said or asked before an account is made?
18. **The live,** before it opens: voices sent live and not recorded, a chat that is deleted, reports and blocks, questions kept with an account.

## How this page is kept true

- **A change to what the app keeps, sends or deletes changes the page, its row here and the page's date, in the same pull request.** The tracking plan, the account's functions, «ما نحفظه عنك» and `THIRD_PARTY.md` are the four places such a change begins.
- **A version made the newest for everyone is a reason to read the page again** beside it: what was true of the early version alone may now be true of both.
- **`tooling/check/site.sh`** holds what a script can: links, nothing from another host, no script, no gap, the twins and their parts, the words' rules. It cannot hold that a sentence is true: that is this table's work, and a reviewer's.
- **Publishing is by hand** and runs the check first (["Publishing"](#publishing), above).

## Read again against the published app (26 December 2026, evening)

Every sentence that changed, and why. The Arabic and the English changed together.

| Page, part | What changed | Why |
|---|---|---|
| First page | The radio joins what needs no account; a line for accounts on trial; the live room in a box as planned and not built; "the iPhone app is not published yet"; the releases' line says "for everyone" | The app as published (I5, I6, I8 to I10) |
| Privacy, the opening list | "What you write and keep" became the notes, collections and bookmarks by name; the account's line says the trial and the deletion in the app | A request to recite is written in the app and sent; sign-in and «احذف حسابي» are built |
| Privacy, `phone` | What the phone keeps of a signed-in person | ADR 0057 (P7, P8) |
| Privacy, `counted` | The app's rows are three; the words of a search are said as not sent, with what 0.14.1 still shows; the sign-in's events; the two yes-or-no fields as sent today; "writes the number nowhere" for "keeps nothing"; a role counts from the sign-in | C4, C5, C9, C9a, C18, C21 |
| Privacy, `account` | The trial and who is offered it; the twelve rows and the two closing lines as the app has them; which rows are ahead; the request to recite; what is kept and is not a row; who sees what, as the app shows it; where each thing is held | A1 to A35 |
| Privacy, `others` | The sign-in and the accounts' service; the recitation's count in memory; the notification service in Google's own words | O3, O5, O8, O9 |
| Privacy, `kept-for` | The request to recite; no phone's address; no "when built" | K3, K5, K7 |
| Privacy, `yours` | Taking a request back; the path to «احذف حسابي» | Y3a |
| Privacy, `changes` | GitHub's own sentence about a visitor's address | X2 |
| Deleting an account, `in-app` | The path حسابي ← «احذف حسابي», its three steps, what follows, and the owners | D1, D5 |
| Deleting an account, `deleted` and `remains` | The request to recite; the phone's own copy; what nothing keeps today in a box; the app's own words quoted; the mark as the app shows it; an owner's phone | D6, D7, D10, D17, D18 |

## The gaps, filled (26 December 2026)

By the owner's word the same day: the name shown as who runs the project is the one the licence carries; the contact is his own address, which he asked to be published on these pages (it is in no other file of the repository); a request to delete an account without the app is answered within 30 days. The site is still not published: that is switched on by hand ("Publishing").
