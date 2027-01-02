# Tracking plan

What «البيت» collects about its use, and how that becomes decisions (ADR [0008](../adr/0008-analytics-and-crash-reporting.md), [0020](../adr/0020-analytics-v7.md), [0039](../adr/0039-usage-data-v10.md)). It exists so the app can be improved from what people do, without waiting for a report or a review. **Every event the app sends is listed here, and each answers a question below. No question, no event.** What Firebase adds by itself is listed too. Owned by the analysis agent (`.claude/agents/analytics-analyst.md`); changed only through a reviewed PR.

- **Status:** v3.19, 2027-01-02 (v3 of 2026-12-23, amended nineteen times: "Changes in v3.1" to "Changes in v3.19"), for design v10 (ADR [0036](../adr/0036-design-v10-final.md)). It replaces v2 (design v8); "Changes from v2" is at the end.

## What we want to know

For every place and every feature, four things:

| | The question | How it is measured |
|---|---|---|
| **Used** | Do people open it? | **Reach:** of the people counted who used the app in a week, the share who opened it |
| **Easy to find** | Do people get to it, and through which door? | Reach, read together with the door people came through (`from`). A feature most people reach only through search, or only by going back, has no door of its own |
| **Useful** | Do they come back to it, and does it do its job? | **Return:** of the people who used it in a week, the share who use it again in the next four. **Success:** of those who start its task, the share who finish |
| **In the way** | Where do people stop or fail? | Dead ends (`screen_state`), refused permissions, tasks started and not finished, searches that find nothing, problems (`problem`), crashes |

## How the numbers become decisions

### The scoreboard's lines

These are judged by the table below: **search, advanced search, the reader, listening, «دراسة», المرجعيات, collections, «التنزيلات», the radio, joining a live, listening to a live without joining, asking in a live, raising a hand, the chat, the moon, each widget, each shortcut.**

Pages a person must be able to reach whatever their numbers (settings, sign-in, «قواعد البيت», «عن البيت», «ما نحفظه عنك», the blocked list, «رأيك») have their reach read, and are never judged by the table.

### The reading

The reading is fixed in advance, so a number leads to an action and not to a debate.

| Reach | Return | What it means | What we do |
|---|---|---|---|
| High | High | Found and useful | Keep it, and protect it in any redesign |
| Low | High | Useful to those who find it, but hidden | Move it closer, rename its door, or add a door where people already are |
| High | Low | Found, then not used again | It does not do its job: read its success and its dead ends, and fix that |
| Low | Low | Neither found nor missed | Look once at its dead ends. If they do not explain it, simplify it or remove it |
| Between the bars, in either | | Not clear yet | Change nothing; read it again next month |

- **Starting bars:** reach is low under 10% and high from 30%; return is low under 20% and high from 40%. The first month's numbers replace these, once, in a PR.
- **Not enough to read.** A line is left blank, never shown as zero, when:
  - fewer than 100 counted people used the app that week (reach);
  - fewer than 30 counted people used the feature in the week being followed (return);
  - fewer than 30 started the task (success).
- **When each can be read.** Reach and success need two weeks. Return needs five: the week, and the four after it.
- **Who is counted:** everyone who has not turned the switch off, except people who hold a role. That is nearly everyone, so shares can be trusted; totals still leave out those who turned it off.
- **A part that can be closed** (ADR 0040) is read among the counted people for whom it is open (`open_study`, `open_diyaa`, `open_furqan`), not among everyone. While it is open for fewer than 30 of them its line is blank. Taps on a closed part (`locked_tap`) said how much it is wanted before it opens; no part is drawn closed since v3.11, so they are not counted: see "Changes in v3.11".
- **One change at a time.** A change made because of a number is checked against the same number once it can be read again. There are no A/B tests.

### The switch, and what people are told

Collection is on from the first day, so the numbers speak for nearly everyone. That only stays fair if people know:

- **People are told.** One line on the main page says that anonymous counts of what is used are collected, and opens the switch. It is not shown the first time the app is opened; from the second time it stays until the person answers it, and never returns. Its words and its place are the designer's ([design-requests.md](../design-requests.md)).
- **«ما نحفظه عنك» says it plainly,** with the switch beside the words.
- **Turning it off is one tap,** and it asks for the counts that phone sent before to be deleted (rule 2). Crash reports already sent are not deleted at once: Firebase removes them with the install's number, and keeps none longer than 90 days.
- **Every month the review compares** the people counted with the stores' count of active phones. The gap is the people who turned it off.

## The rhythm

| When | What | Where it is written |
|---|---|---|
| Two weeks after a release | The changed feature's reach and success, against the two weeks before | The release's PR |
| Every month | The whole scoreboard, with return where five weeks have passed; the three worst dead ends; at most three changes to make; what to stop measuring | `docs/analytics/reviews/YYYY-MM.md`, by the analysis agent |
| Every three months | Is each event still answering a question someone acts on? Events that are not are removed | A PR on this page |

In the free tier the exported tables are kept for about two months, so each monthly review saves its totals in the repository. A review holds numbers only: never the words of a search.

## Rules for every event

1. **On, until the person turns it off** (owner, 2026-12-23). The switch «ساعدنا بتحسين البيت» (A9, under «ما نحفظه عنك») starts on. It covers usage counts and crash reports together. The app tells people it is on and where to turn it off. Turning it off stops collection at once, drops anything waiting, counts and crash reports alike, and asks for what that phone sent before to be deleted. Nothing is sent afterwards, not even that it was turned off, except the one deletion request of rule 2. A crash that happens while the switch is off is deleted on the phone and never sent, also if the switch is turned on again.
2. **No identity.** No user ID, even when signed in. No name, sign-in, account id or advertising ID, and no install id of our own. Firebase gives each install a random number of its own, which is how one phone's events are told from another's; we never join it to an account and never keep it anywhere but on the phone. It is read only when the person turns the switch off, to have that install's counts deleted: the phone sends that number and no other data to our function, which passes it to Firebase and stores and logs nothing of its own (ADR 0048). Until the function answers, the number waits on the phone, outside its backups, and is sent again at each start; once answered it is erased. Like any request, that one reaches the function from the phone's address: the function uses it in memory to limit how often it is asked, and keeps nothing. Google's own log of requests to the function is switched off for it (an exclusion in the project's logging), so the address is not kept there either.
3. **Nothing about what is read or heard.** No surah, ayah, page, juz, hizb, word or root, in any event. How long is sent only as a bucket.
4. **No place from us.** We never send the city, the coordinates or the time zone. What Firebase itself derives is said below.
5. **No free text, with one exception.** Chat messages, notes, names, feedback and searches are never sent. The exception is the words of a search that found nothing, under "Searches that find nothing".
6. **People who hold a role are never counted.** An owner, a moderator and a reciter are few and known, so their events would point at a person. The app sends nothing for them, whatever their switch says, and no event names a role or another person.
7. **Never joined.** Usage events are never matched with the service's records, by time or by any other means.
   - *Since a phone is told of its account (26 December 2026; ADR 0054, its amendment; decided by the owner the same day, answer 1): rules 2 and 7 are unchanged and are kept as written. We still join nothing and give the counting library nothing of who is signed in. What changed is beside them: for a signed-in person who lets the app notify, the accounts' service keeps the install's Firebase number, which is how one phone is sent a message. It is not rule 2's number (the counting library's own, 32 digits in base 16), but the counting library carries it too with what it sends (read in the pinned library: `firebase_instance_id` beside `app_instance_id`), and crash reports are held under it. So Google holds an install's counts beside a number that our service now holds beside an account. Nothing we use shows us that number with a count, so we cannot join them; that no export would was not established. Nothing new is counted: no event, no property, no screen name. The owner accepted this as it is, to be said plainly in the app and on the public pages; the two other answers are written in ADR 0054's amendment as not taken.*
8. **Names** are `snake_case`, at most 40 characters, and never a name Firebase keeps for itself. Parameters and their values come only from "Parameter values"; values are short codes or buckets.
9. **Screen views** are sent by the navigation layer as `screen_view` with the screen's code, never automatically and never with the screen's arguments.
10. **Measure without nudging.** Nothing here builds streaks, goals or reminders.
11. **The device for paths, the service for totals.** What the service already knows as a total is read from the service, with no phone behind it, and is not sent again from the phone.
12. **Crash reports and problem reports carry no content.** No key, log line or message in either may hold a position in the Quran, a search, a name or a message. The app sets no key and writes no log line for them, and hands on a crash, and a caught error it did not expect, as the kind of error and its place in the code, with the error's own words taken out at every depth.

## What Firebase adds by itself

The app sends only the events of this page. Firebase Analytics adds these on its own while the switch is on, and they are part of what is collected:

- **Its own events:** `first_open`, `session_start`, `user_engagement` (the time a screen stayed open), `app_update`, `os_update`, `app_remove` (Android), `app_clear_data`, and `app_exception` with the crash reports. On each event it also stamps the screen the app last named, the app's one Android screen class, and its own number for that screen.
- **The install's random number** (rule 2). Every reach and return figure rests on it.
- **With a crash report, and with a report of a caught error the app did not expect:** two more random numbers of the install (Firebase's installation number, and one of Crashlytics' own), the phone's make, model and exact system version, and where in the app's code it stopped. Crashlytics also attaches the last events the app counted before it, as it does for a crash: they are the events of this page, codes only. Never the error's words: the app takes them out before the report is made (rule 12). Firebase keeps such a report 90 days.
- **About the phone:** whether it is a phone or a tablet, its system and that system's main version, the app's version and the phone's language. Firebase's "granular location and device data" is turned off for every region, so the phone's make and model are not kept with the counts.
- **A rough place, which we did not ask for:** the country and the region within it, taken from the connection, and how far the phone's clock is from world time. With that setting off the city is not kept. Firebase has no setting that stops the country.

The switch's words say «لا موقع». A country and a region are not a person's place, but they are not nothing, so the words are put to the owner and the designer ([design-requests.md](../design-requests.md), round 2). Counting on our own service, once it is hosted, would keep no place at all.

### Read on a phone, 1 January 2027

The published 0.30.1 was walked through on an emulator, nobody signed in, and each package was read as it was handed over to be sent (`FA-SVC`): the first opening, the search with and without a result, the references, the reader, the radio, the moon and its city, the settings. This is what the library says it hands over, not a reading of the encrypted connection.

- **The app's own events were these and no others:** `screen_view`, `search`, `search_open_result`, `index_tab`, `screen_state`, `ayah_select`, `radio_play`, `moon_city` (`how`: `list`), `setting_change`. Each carried codes from "Parameter values" alone: no words of a search, no surah or ayah, no city.
- **The field for an advertising number was empty in every one of our packages.**
- **What the library added** is what "What Firebase adds by itself" names. On an emulator the phone's language and its distance from world time are in each package, and its model is not.
- **The switch turned off:** nothing was counted on the pages opened after it, and what waited on the phone was wiped at once.
- **Not read yet:** a crash report; the events of a person who is signed in, and of a live.

## Questions and the events that answer them

| # | Question | Events (parameters) |
|---|---|---|
| Q1 | Which places and screens are opened, by how many, and for how long? | `screen_view` (`screen_name`, `from`); time on a screen comes from `user_engagement` |
| Q2 | Through which door do people reach each screen, and which doors are never used? | `screen_view` `from`; `index_tab` (`tab`); `widget_open` (`widget`, `link`); `shortcut_open` (`shortcut`); `notification_tap` (`category`) |
| Q3 | Do people find what they search for? | `search` (`kind`, `step`, `results_bucket`, `from`), once per finished query, never per key; `search_open_result` (`kind`, `rank`); `search_option` (`option`); `search_zero` (below) |
| Q4 | Is the ayah bar understood: which actions are used, and how often is an ayah selected and nothing done? | `ayah_select` (`count`); `ayah_action` (`action`) |
| Q5 | Which parts of «دراسة» are used, and does it lead anywhere? | Opening it is a `screen_view` of the study screen; `study_tab` (`tab`); `study_follow` (`target`) |
| Q6 | Do people keep things, and come back to them? | `bookmark_set` (`on`); `note_save` (`new`); `collection_create` (`count`); `collection_add` (`from`); `shelf_filter` (`filter`); `shelf_open_item` (`kind`) |
| Q7 | Is listening in the Mushaf used, how is it controlled, and does it fail? | `audio_play` (`mode`); `audio_stop` (`minutes_bucket`, `reason`); `media_control` (`action`, `source`); `download` (`what`, `result`) |
| Q8 | Is the radio used, from where, and for how long? | `radio_play` (`from`); `radio_stop` (`minutes_bucket`, `reason`); `station_change`; `radio_open_surah` |
| Q9 | Do people enter lives, by joining or by listening only, and how long do they stay? | `live_remind` (`on`); `live_join` (`mode`); `live_leave` (`minutes_bucket`, `reason`) |
| Q10 | Do listeners take part? | `wheel_browse`; `wheel_return` (`how`); `ask_open`; `question_send`; `question_undo`; `hand` (`action`); `chat_open`; `chat_send`; `message_menu` (`action`) |
| Q11 | Does asking for an account or a permission lose people? | `sign_in_prompt` (`reason`); `sign_in_result` (`result`, `provider`); `permission_answer` (`permission`, `step`, `answer`) |
| Q12 | Which settings do people change? | `setting_change` (`setting`, `value`); `moon_city` (`how`) |
| Q13 | Where do people meet a dead end? | `screen_state` (`screen_name`, `state`), once per visit |
| Q14 | What breaks: in which part of the app, from which cause, and for how many people? | Crash reports, under the same switch (`app_exception`); `problem` (`kind`, `part`, `status`), and for the unexpected kind a report without words (rule 12) |
| Q15 | Who leaves? | `app_remove` |

### When a search is counted (Q3)

A `search` is sent once for a query, when the person is done with it: they press the search key, press «اعرض n آية», open a result, empty the field after its results were shown, or leave the search with words still in the field. Never on a timer and never per letter. The same words with the same choices are not counted again while the search stays open: opening a second result sends `search_open_result` alone. Going to the reader through a result and coming back is not leaving; nor is the app going out of sight. A query replaced letter by letter is not counted, so the share that succeed is neither bound: replaced queries are missing from the starts, and a verse read in its row without being opened is missing from the successes.
- `kind`, `step` and `results_bucket` are what the screen showed at that moment. `kind` is `advanced` while the choices are on, `reference` when the words were a place, `surah` when they named a surah, and `text` otherwise. A typed place counts as `1-10`. Only a `text` search carries `step`.
- `from` is the door the search was opened through, the same for every query of that visit: `index` or `reader` today. It is given by the page that opens the search. A search that no page gave a door sends nothing, neither `search` nor `search_open_result`: a result opened is never counted without its search.
- `search_open_result` `rank` is the row's place in the list on screen; a typed place's row is `1`. A place opened by the search key is counted like a tap on its row.
- A search that could not be run is not a `search`: it is the search's `screen_state` `error`.
- `search_option` is sent with an advanced `search`, once for each choice that was set, not at each press in the panel.
- The choices open inside the search, so `advanced_search` is not sent as a screen. Its line of the scoreboard is read from `search` with `kind` `advanced`.

### When an ayah's actions are counted (Q4, Q6)

- `ayah_select` is sent once for a selection. A selection begins with the tap or long press that selects an ayah while none is selected, and lasts until it is cleared. `one` is sent when it begins; `several` once, the first time a long press makes it more than one. Moving it to another ayah, or making a range longer or shorter, is the same selection and sends nothing; nor does clearing it. So `one` counts selections, and `several` the part of them that became a range.
- «المزيد» holds «ملاحظة» since notes were built. «نزّل تلاوة …», which it held before, left it: a surah's recitation is asked for in «التنزيلات», and is counted there as before.
- `more` alone is not the task's success: "Act on an ayah" succeeds with any `ayah_action` but `more`.
- An ayah that is already «محفوظة» reaches «أضف إلى مجموعة» only by taking its bookmark off and setting it again: the shelf opens a collection, but does not put an ayah in one. Until there is another way, `bookmark_set` `no` is not read as people removing bookmarks.
- `ayah_action` is sent at each press of an action, on the bar or in the sheet of «المزيد»: `listen`, `copy`, `share`, `bookmark`, `more` when that sheet opens, and `note` when «ملاحظة» is pressed in it, whether the place has a note already or not. `study` waits for its place. A selection whose ayahs are of two surahs has no «المزيد»: a note is written on ayahs of one surah, and the sheet holds nothing else yet.
- `note_save` is sent once in a visit of a note's page, the first time what the person typed there is kept on the phone as a note that is new or changed. `new` is `yes` when the place had no note when the page was opened, and `no` when it had one. Nothing is sent for a page that was only looked at, for typing that left the note as it was, or for typing that kept nothing (only spaces). There is no save button: what is typed is kept as it is typed, so one visit is one count however long the person goes on. A note deleted, by its menu or by emptying its field, sends nothing: the plan has no event for it. Never the note's words, their length, or the ayahs it is on.
- `bookmark_set` is sent once for a press of «علامة», however many ayahs are selected: `yes` when it set the bookmark, `no` when it took it off.
- `collection_add` is sent once when the selected ayahs are put in a collection, also the one just made; taking them out sends nothing. Its `from` is `saved_line` in the reader; `shelf` waits for a way to put an ayah in a collection from the shelf, which the shelf does not have: a collection made there starts empty and sends `collection_create` alone.
- `collection_create` says how many collections the person has once the new one is made, in the reader or on the shelf. «العلامات» is not counted among them.
- `shelf_open_item` is sent when a row of the shelf is opened: `bookmark` for a bookmark's row, which opens the Mushaf at its ayah, `collection` for a collection's card, which opens that collection, `note` for a note's row, which opens the page that note is written on. A note opened from an ayah of a collection's page, by its line or by the ayah's menu, sends nothing of its own: it is the note page's `screen_view`, with `from` `collection`. An ayah opened from inside a collection sends nothing: it is the reader's `screen_view`, with `from` `collection`. `shelf_open_item` `collection` and `screen_view` `collection` are the same count today, since a card is the only way to a collection's page, and are never summed.
- `shelf_filter` waits for the shelf's chips, which are not drawn.
- Nothing is sent when a collection is renamed or deleted, or when an ayah is moved in one or taken out of one: the plan has no event for them (the map of stage 3, point 29).

### When a download is counted (Q7)

- A download is one ask: «نزّل» on a surah's row (`surah`), «نزّل كل القرآن» (`all_surahs`), or the row of the Mushaf's pages (`pages`). Until notes were built the reader's «المزيد» also asked for a surah («نزّل تلاوة …»). `started` is sent at the ask, wherever it is made.
- It ends once: `done` when all it asked for is on the phone; `failed` when the app gave up on any of it after its own tries; `stopped` when the person stopped it while part of it was still to come. `stopped` carries the `what` of the ask it ends, not of the button pressed.
- Waiting for Wi-Fi, for a connection or for room on the phone is not an end. What the app fetches by itself (the pages at first start, a file renewed by the weekly check) is not an ask and sends nothing.
- Never one event for each surah of an ask. `done` and `failed` are sent when the app is next started, not at the moment they happen, so the time between an ask and its end says nothing of a file's size.
- To say how an ask ended, the open asks are kept on the phone, as the downloader's own queue is. They are kept only while counting is on, dropped when the switch is turned off, and never sent.
- A `failed` whose app was ended before its next start is never said: the downloader remembers a failure only while the app runs. So `failed` is a lower bound, in every app version so far. It stops being one in the app version that keeps the failure on the phone (errors.md, version 4), and this line then names that version.

### When listening is counted (Q7)

- A recitation, for the counts, begins when sound is asked for from silence or in place of another recitation, and is over when it ends by itself, fails, or the person stops it. Pausing, playing on, «التالي» and «السابق» are inside it.
- `audio_play` is sent once when it begins: `ayah` when it is one ayah or runs on from one, `selection` when it is several selected ayahs. Play pressed after a recitation has ended begins another.
- `audio_stop` is sent once when it is over. Its `reason` is `finished` when it reached its own end (its ayah, its selection, or «استمع حتى»), `sleep_timer` when the timer stopped it, `user` when the person stopped it or started another recitation in its place, `other_sound` when another sound began and the recitation gave way to it, `error` when its sound could not be had: its surah could not be fetched, or the phone's player gave up on the file, at its opening or in its middle. An `error` is sent once and nothing is tried again by itself; play pressed after it begins another recitation. Closing a player that had already ended or failed sends nothing.
- `minutes_bucket` is the time the recitation sounded, by the clock: not the time it was paused, not the wait for the sound, and not the time a call or another app had silenced it. It is counted from the player's own word that sound is heard, never from the wish to play, which outlasts both a silence and a failure. An `error`'s minutes are those that sounded before it failed.
- A call, or another app that takes the sound, ends no recitation and sends nothing: the recitation is still under way, silent, and its time stands still. What the sound does then is the phone's: on Android it plays on by itself after a call, and stands paused when another app took the sound for good.
- A recitation still under way when the app is closed, by the person or by the phone, sends no `audio_stop`. Listen's success is read over `audio_play`; the plays with no stop are counted as not succeeded, and their number is the gap between the two.
- `other_sound` is given when the radio is started over a recitation: playing, paused or loading. One that had already ended sent its `audio_stop` then, and sends nothing more. It is sent from the app version in which the radio plays (v3.8).
- Both are sent by the player's own side of the app, so a recitation is counted the same whichever screen or control starts or stops it. Nothing of what was recited is in either.
- Why the sound could not be had is the `problem` of `listen`, never a value here.

### When a problem is counted (Q14)

- A problem is a piece of the app's work that failed and that the app did not put right by itself. `problem` is sent when the person is shown a cause's line (errors.md, part 2), wherever it is shown; and, for work nobody is in front of, when the app gives up on it after its own tries. What the app tries again and then manages sends nothing; nor does waiting for Wi-Fi, for a connection or for room; nor does work that was cancelled.
- `kind` is the cause the person is told. `part` is whose work failed, not the screen in front: `app` is the start and the shell, and the person's own database as a whole. `status` is sent only with `service`, and only when the service answered: `429` for too many requests, `4xx` for any other refusal, `5xx` for its own trouble. A `service` without `status` did not answer, or answered what could not be read. `5xx` is read with the function's own counts, which tell its own fault from its source's (rule 11).
- **Once for each different report in a run of the app.** A report is `kind`, `part` and `status` together. The same report again in the same run sends nothing. There is no other limit: the lists bound how many different reports there are. What was said is remembered in the running app only.
- **Work that fails while the app is not in front is said when the app is next opened, never at the moment,** so a report's time says nothing of the person's day, and a job that fails every quarter of an hour is said once. Until then it waits on the phone as its codes, one of each different report at most, outside the phone's backup. It waits only while counting is on, is dropped when the switch is turned off, and is dropped, not tried again, if it cannot be kept.
- **Read as people, never as events.** The number is the counted people who sent a report at least once in a week, over the counted people of that week; for a part with a start, also over those who started it (`listen`: `audio_play`; `search`: `search`; `recitation_download`: `download` `started`). It is read app version by app version. The count of events is a count of runs and is not read: how many times a failure met one person is not collected. Under the floors of "Not enough to read" the share is blank and the people are given as a count.
- **Lower bounds.** A problem in the background of a person who never opens the app again is never said. A run that lasts across two weeks says a report in the first only.
- **`kept` is sent only when the switch was read as on from a place other than the database that could not be opened.** Where the switch cannot be read, nothing is sent.
- **For `unexpected` only, a report without words goes to Crashlytics** (rule 12): the caught error as its kind and its place in the code. One for each different place in a run, five in a run at most; from work not in front, one for each different place until the app is next opened. It is read as the people it reached, never as its count.
- **Never summed with** `screen_state` (where people stop, by visit), `audio_stop` `error` (how many recitations fail) or `download` `failed` (how an ask ended). Those say how often; `problem` says why, and for how many people. Firebase's own stamp of the screen on a `problem` is not read: one kept from the background is said under whatever screen is in front later.
- Until each part's failures are told apart (errors.md, versions 3 to 9), `unexpected` holds causes that later have their own kind. It is not compared across those versions.

### When the radio is counted (Q8)

- A listening to the radio, for the counts, begins when the radio is asked for while it is not under way, and is over when the person stops it, its sleep timer runs out, another sound begins, or its sound cannot be had. The radio has no pause, so there is nothing inside a listening but sound and the wait for it; a change of surah on air is inside it and sends nothing.
- `radio_play` is sent once when it begins, with `from`: the control that asked. Today that is `dhikr` (the dial of the radio's card on the ذِكر page, or the page's own opening on a phone where «شغّلها عند فتح ذِكر» is on: the plan has no value for a start by the switch, and the page is what started it) or `radio` (the dial of the radio's own page, or its «أعد المحاولة»). `widget` is the dial of the radio's widget and `shortcut` the icon's «إذاعة القرآن», which begins the sound as it opens the page (since 31 December 2026). `dock` cannot be sent: the radio's dock only stops. `notification` waits for what it names. A play asked for while the radio is already under way is the same listening and sends nothing.
- `radio_stop` is sent once when it is over. Its `reason` is `user` when the person stopped it, from the dial, from the dock, or by a pause that came from outside the app, which a radio takes as a stop; `sleep_timer` when the radio's own timer stopped it; `other_sound` when a recitation began and the radio gave way to it; `error` when its sound could not be had: the surah on air could not be fetched, the phone's player could not open the file, or it gave up on the file in its middle and opening it anew, which the radio tries once by itself, did not bring sound back. A file lost and opened anew with success ends nothing and sends nothing: the listening goes on. `finished` is never given: a station has no end. An `error` is sent once and nothing is tried again by itself; a press after it begins another listening.
- A pause from outside the app cannot be told from the person's own stop: both are `user`. Another app that takes the sound for good is among them.
- `minutes_bucket` is the time the radio sounded: not the wait for the sound, not the time a call had silenced it, and nothing after a file failed. As for a recitation, it is counted from the player's own word that sound is heard, never from the wish to hear it. An `error`'s minutes are those that sounded before it failed; a try that never sounded is `0-1`.
- A listening still under way when the app is closed, by the person or by the phone, sends no `radio_stop`. "Hear the radio" is read over `radio_play`, and the plays with no stop are counted as not succeeded, as for Listen.
- `radio_open_surah` is sent each time «افتح السورة التي تُتلى» opens the Mushaf, whether or not the radio plays. The reader's own `screen_view` follows it, from `radio`.
- A start by the page's opening is counted only when a listening begins: with the switch on and nothing to play, or another sound under way, nothing starts and nothing is sent. One that began and failed before any of it was heard sends its `radio_stop` with `error` and `0-1`, though the screen says nothing of it. How many starts are the switch's cannot be read from `radio_play`; the phones that turned it on are those with `setting_change` `radio_autoplay` `on`.
- Choosing the radio's sleep timer sends nothing. The plan's `sleep_timer` setting is the one of «إعدادات القراءة»; the radio's is another choice, kept apart, and counting it under the same code would mix the two. That it is used is read from `radio_stop` `sleep_timer`.
- Both `radio_play` and `radio_stop` are sent by the radio's own side of the app, so a listening is counted the same whichever control starts or stops it. Nothing of the surah, the ayah or the station is in any of the three, and the app asks no server what is on air (ADR 0052), so no request says who listens.

### The index's tabs (Q2)

- `index_tab` is sent when a person chooses another tab. The tab the index opens on sends nothing: `juz` and `shelf` are read against the index's `screen_view`, not against `surah`.
- The shelf is a tab of the index, not a screen of its own: opening it is `index_tab` `shelf`, and the time on it is the index's. `collections` waits for the page that lists the collections as rows (the board's Q9); `collection` is one collection opened.
- The shelf's dead ends are its own all the same (Q13): `screen_state` with `shelf` as its `screen_name`, `error` when the shelf cannot be read and `empty` when nothing is kept on it. `shelf` is a `screen_name` for `screen_state` only: it is never a `screen_view` and never a `from`. A collection's page says `collection` `error` when it cannot be read, and `collection` `empty` when it shows with no ayah in it, whoever emptied it.
- Each of these is said once in a visit, so one visit can say both. A visit of the shelf lasts from the first time its tab is chosen until the index is closed: choosing another tab and coming back, or opening a bookmark or a collection and coming back, is the same visit, as going to the reader through a result is for the search. A visit of a collection lasts from its page being opened until it is closed; an ayah opened from it, and back, is the same visit.

### Where a setting starts (Q12)

- `setting_change` is sent when a setting changes, never for the value a person starts with. The starts are: `page_colour` `app`, `keep_screen_on` `on`, `hide_bars` `on`, `listen_until` `whole_quran` (`surah_end` before 0.46), `sleep_timer` `off`, `text_form` `printed`, `radio_autoplay` `off`. A phone with no `setting_change` for a setting is at its start, or changed it before the tables begin: the events cannot tell the two apart.
- A setting's events say how often it is changed and to what; they do not say where it stands now, since the exported tables are kept for about two months. Where that is wanted the setting is also a user property: `theme`, and `text_form`, which is set with the others each time the app starts and whenever it changes ("User properties").
- `listen_until` `chosen_ayah`, when the way to pick an ayah is built: a chosen ayah goes back to `whole_quran` by itself, with no event, once a recitation reaches it or starts past it. So `chosen_ayah` is read as uses, never as a state.

### Tasks and their success (Useful)

| Task | Starts | Succeeds |
|---|---|---|
| Find an ayah | `search` | `search_open_result` |
| Act on an ayah | `ayah_select` | `ayah_action` |
| Listen | `audio_play` | `audio_stop` whose `reason` is `finished`, or whose `minutes_bucket` is above `0-1` |
| Hear the radio | `radio_play` | `radio_stop` with `minutes_bucket` above `0-1` |
| Follow a live | `live_join` | `live_leave` with `minutes_bucket` `5-15` or more |
| Ask in a live | `ask_open` | `question_send` |
| Sign in | `sign_in_prompt` | `sign_in_result` `done` |

«دراسة» and المرجعيات have no task to finish; they are read by reach and return alone.

Listen: a recitation replaced by another ends as `user`. A person who listens ayah by ayah, starting each before the one before it has ended, reads as `user`, `0-1` each time, so for that habit Listen's success is a lower bound.

## Searches that find nothing

The words of a search that found nothing are the clearest sign of what people look for and cannot find. They are the one piece of text this plan allows, and the switch's own words name them.

**Not sent, and not said, until its place is built** (v3.16). No build sends `search_zero`: the separate place that would keep the words does not exist, and the app is given nothing to send them to. So since 26 December 2026 the switch's words, «ما نحفظه عنك» and the main page's line no longer name them: the app says only what it counts. The rules below stand as the plan for it; the words return to those pages in the change that builds the place.

- Sent only when the whole search found nothing: as written, the nearest phrase, all the words, every form, the root and the near spellings.
- Not for an advanced search: there the person set the limits, so a zero says nothing about the Quran's words.
- If the typed text holds a digit, a Latin letter or `@`, nothing is sent, so a number, an address or a handle never leaves the phone.
- After the search's own normalisation it is 2 to 50 Arabic letters and spaces.
- The same words are sent at most once a day from one phone.
- **Not a Firebase Analytics event.** `search_zero` (`query`) goes through the same switch to a separate place that keeps the words and the week, and nothing else: no install, no account, no address, no day or hour.
- **Sent late, on purpose.** The phone waits a random time, up to a day, before sending, so the record cannot be matched by its time with that phone's `search` event.
- **Deleted after six months,** and never copied into this repository or a review.

## Parameter values

| Parameter | Events | Values |
|---|---|---|
| `screen_name` | `screen_view` | `main`, `moon`, `moon_month`, `moon_crescent`, `moon_moments`, `moon_sun`, `moon_why`, `moon_now`, `index`, `search`, `advanced_search`, `reader`, `study`, `similar_verses`, `reading_settings`, `downloads`, `collections`, `collection`, `note`, `dhikr`, `radio`, `stations`, `radio_settings`, `live`, `live_people`, `live_ended`, `account`, `my_questions`, `settings`, `appearance_settings`, `text_form_settings`, `moon_settings`, `sign_in`, `feedback`, `rules`, `about`, `sources`, `what_we_keep`, `blocked`, `picture`, `reciting_request`, `live_schedule` |
| `screen_name` | `screen_state` | any `screen_name` of the row above, or `shelf` |
| `from` | `screen_view` | any `screen_name` (the screen that led here), or `launch`, `notification`, `widget`, `shortcut`, `link`, `dock`, `back` |
| `from` | `search` | `index`, `reader`, `shelf`, `widget`, `shortcut` |
| `from` | `radio_play` | `dhikr`, `radio`, `dock`, `widget`, `shortcut`, `notification` |
| `from` | `collection_add` | `saved_line`, `shelf` |
| `tab` | `index_tab` | `surah`, `juz`, `shelf` |
| `tab` | `study_tab` | `words`, `similar`, `notes` |
| `kind` | `search`, `search_open_result` | `text`, `reference`, `surah`, `advanced` |
| `kind` | `shelf_open_item` | `bookmark`, `note`, `collection` |
| `kind` | `problem` | `offline`, `lost`, `service`, `storage`, `file`, `permission`, `kept`, `gone`, `unexpected` |
| `part` | `problem` | `app`, `listen`, `recitation_download`, `pages`, `quran_data`, `search`, `shelf`, `settings`, `moon`, `update` |
| `status` | `problem` | `4xx`, `429`, `5xx` |
| `step` | `search` | `as_written`, `attached`, `nearest`, `all_words`, `all_forms`, `root`, `near`, `none` |
| `step` | `permission_answer` | `sheet`, `system` |
| `results_bucket` | `search` | `0`, `1-10`, `11-100`, `100+` |
| `rank` | `search_open_result` | `1`, `2-5`, `6+` |
| `option` | `search_option` | `forms`, `words`, `place`, `exclude`, `marks` |
| `count` | `ayah_select` | `one`, `several` |
| `count` | `collection_create` | `1`, `2-5`, `6+` |
| `action` | `ayah_action` | `listen`, `copy`, `share`, `bookmark`, `more`, `note`, `study` |
| `action` | `media_control` | `play`, `pause`, `next`, `previous`, `repeat`, `speed`, `stop` |
| `action` | `hand` | `raise`, `cancel`, `accepted`, `declined`, `leave_stage` |
| `action` | `message_menu` | `report`, `block`, `delete_own` |
| `mode` | `audio_play` | `ayah`, `selection` |
| `mode` | `live_join` | `inside`, `listen_only` |
| `target` | `study_follow` | `root_places`, `similar_ayah`, `reader` |
| `on` | `bookmark_set`, `live_remind` | `yes`, `no` |
| `new` | `note_save` | `yes`, `no` |
| `filter` | `shelf_filter` | `all`, `bookmarks`, `collections`, `notes` |
| `minutes_bucket` | `audio_stop`, `radio_stop`, `live_leave` | `0-1`, `1-5`, `5-15`, `15-45`, `45+` |
| `reason` | `audio_stop`, `radio_stop` | `user`, `finished`, `sleep_timer`, `other_sound`, `error` |
| `reason` | `live_leave` | `user`, `ended`, `removed`, `lost` |
| `reason` | `sign_in_prompt` | `ask`, `chat`, `hand`, `report`, `account` |
| `source` | `media_control` | `app`, `notification`, `lock_screen`, `headset` |
| `what` | `download` | `pages`, `surah`, `all_surahs` |
| `result` | `download` | `started`, `done`, `failed`, `stopped` |
| `result` | `sign_in_result` | `done`, `cancel`, `error` |
| `provider` | `sign_in_result` | `google`, `apple` |
| `how` | `wheel_return` | `tap`, `auto` |
| `how` | `moon_city` | `approximate`, `list` |
| `setting` | `setting_change` | `tap_opens`, `page_colour`, `listen_until`, `sleep_timer`, `keep_screen_on`, `hide_bars`, `theme`, `text_size`, `notify_live`, `notify_question`, `notify_news`, `radio_stop_on_live`, `radio_data_saver`, `radio_autoplay`, `radio_lock_screen`, `month_start`, `early_versions`, `text_form` |
| `value` | `setting_change` | `on`, `off`, or the choice's code: `tools`, `study`; `app`, `light`, `dark`, `system`; `whole_quran`, `surah_end`, `hizb_end`, `quarter_end`, `chosen_ayah`; `15`, `30`, `60`; `100`, `115`, `130`, `150`, `175`, `200`; `crescent`, `full_moon`; `printed`, `with_marks`, `plain` |
| `category` | `notification_tap` | `live_now`, `live_reminder`, `question_shown`, `news` |
| `widget` | `widget_open` | `quran`, `radio`, `moon` |
| `link` | `widget_open` | `search`, `index`, `juz`, `shelf`, `surah`, `play`, `moon` |
| `shortcut` | `shortcut_open` | `search`, `index`, `radio` |
| `permission` | `permission_answer` | `notifications`, `microphone` |
| `answer` | `permission_answer` | `allow`, `not_now`, `denied` |
| `state` | `screen_state` | `error`, `offline`, `empty` |
| `query` | `search_zero` | the normalised words, 2 to 50 Arabic letters and spaces |

The screens only a moderator, a reciter or an owner sees have no `screen_name`: nothing is sent from them (rule 6).

`shelf` is the index's third tab and not a screen: it names the tab's own dead ends in `screen_state`, and is never a `screen_view` nor a `from` ("The index's tabs").

## User properties

| Property | Values | Why |
|---|---|---|
| `theme` | light, dark, system | Which theme the screenshots must serve first |
| `text_scale` | normal, large, largest | How many people read at large text |
| `text_form` | printed, with_marks, plain | Which form of Quran text outside the page people have (ADR 0050): whether the printed shape is the right one to start with, and whether each form is held by enough people to go on drawing it |
| `signed_in` | yes, no | Reading a feature's reach among people who can use it |
| `open_diyaa` | yes, no | Whether ضِياء is open on this phone (ADR 0040) |
| `open_furqan` | yes, no | Whether فُرقان is open on this phone |
| `open_study` | yes, no | Whether «دراسة» is open on this phone |

## What needs no switch

These hold no phone and no person, so they are not part of the switch:

- **The service's totals** for a live: how many listened at its peak, how long it ran, how many questions each subject got, how many requests to speak, how many reports, and how many times the place was corrected by hand. They are how verse tracking is judged in real lives ([testing/verse-tracking.md](../testing/verse-tracking.md), layer 6), and how a reciter's and a moderator's work is understood, together with asking those few people.
- **The stores' own pages:** installs, removals and crashes, as Google and Apple report them.
- **«رأيك»:** what people choose to write to us, and how many did.

## How this plan is kept true

- The `Analytics` wrapper is the only way to send. Events and user properties are typed, so nothing outside this page can be sent, and no value can be free text (unit tests).
- The code and this page say the same thing in both directions, event by event: every event, parameter and value (`TrackingPlanTest`).
- Nothing is sent once the switch is off, or for a person who holds a role; turning it off forgets that phone (unit tests, and a check of the phone's network before release). The switch is kept in two places, the person's database and a small file apart from it, and either saying "off" is off: a database that is lost or cannot be read never turns counting on again (`UsageStoreTest`, `UsageSwitchKeptTest`).
- No parameter is named after a reading position, a place, a role or another person, and no event uses a name Firebase keeps for itself (unit tests).
- Every screen a reader, a listener or a member can open has a `screen_name`, or the app does not compile, so no screen is left unmeasured by accident (`screenName` in the app's shell; `ScreenViewsTest`).
- Before each release the new events are watched arriving in Firebase's debug view, from a release build (a developer's build counts nothing), and the PR says so.
- A crash report holds no words of the error, and neither does the report of a caught error: not its message, not its causes', not an error it suppressed (`CrashWordsTest`, `FirebaseSinkTest`); a crash kept while the switch was off is deleted, not sent (`FirebaseSinkTest`). One function in the app hands Crashlytics a caught error, it takes only an error whose words were taken out, and the app sets no key, log line or user id (an architecture test).
- A `problem` is built from the plan's lists only, can be sent only through the wrapper's own limit, and is said once for each different report in a run; what waits from the background is codes and nothing else (`ProblemCountingTest`, an architecture test).
- Only the wrapper and the wiring hold the place events are sent to; a screen cannot send a name of its own (an architecture test).
- Names and values fit Firebase's limits (unit tests). The built release file is checked to ask for no advertising permission (the release workflow).

**In Firebase's own settings:** data sharing, Google signals and ads personalisation are off; no advertising ID is collected; granular location and device data are off for every region; data is kept 14 months.

**In the app's own build (ADR 0048):** Firebase's collection is off in the app's manifest and turned on by the app only after it has read its own switch, so nothing is collected before that; a developer's build, and a build that was not given the app's Firebase settings, collect nothing. Screens are named by the app, never by Firebase. The advertising ID is not collected, everything Firebase asks on advertising's behalf is refused, and the permissions its libraries add for advertising and for the store's install referrer are taken out of the app.

**The word of a new version is not a count** (ADR 0049). The app that updates itself listens for it through Firebase's messaging, which gives the install a random number of its own. It is not under the switch, carries nothing of the person, and is said in «ما نحفظه عنك».

## Not used

- **Remote settings.** Design v10 has no layout to switch from afar, so Remote Config is not used.
- **The ease question** («كم كان هذا سهلًا؟»). Design v10 asks nothing in a pop-up.
- **A/B tests.** As before (ADR 0020).

## What is sent today

Kept current with every version that changes it; the dated sections after it say what changed and when.

- **From the app's shell:** `screen_view` for every screen, with its door (`launch`, `back`, `notification`, `dock`, or the screen before it), and the user properties. `dhikr` is reached from `main`, and `radio` from `dhikr`, through the radio's `dock`, or from `settings` (the row «الإذاعة», which opens the radio's page with its settings over it).
- **The main page:** nothing of its own. `locked_tap` is no longer sent since v3.11: nothing is locked on the main page. **The Moon:** `moon_city`.
- **الإعدادات and its pages:** `setting_change` for `theme` and `text_size` (from «المظهر»), `text_form` (from «عرض الآيات وأسماء السور»), `month_start` (from «القمر») and `early_versions` (from الإعدادات itself). Each page is a `screen_view` of its own (`appearance_settings`, `text_form_settings`, `moon_settings`), whose `from` says which way in was taken: `settings`, or the place itself (`index` for the form of text, `moon_month` for the moon's).
- **«إعدادات القراءة»:** `setting_change` for `page_colour`, `keep_screen_on`, `hide_bars`, `listen_until` (`whole_quran`, `surah_end`, `hizb_end`, `quarter_end`) and `sleep_timer` (`off`, `15`, `30`, `60`), each time the setting changes; a choice made again sends nothing, and neither does a timer's time chosen again to start it over. `chosen_ayah` waits for the way to pick an ayah. `tap_opens` waits for its control, which waits for «دراسة».
- **The index:** `index_tab` (`surah`, `juz`, `shelf`), and `screen_state` when it cannot be read.
- **The shelf:** `shelf_open_item` (`bookmark`, `collection`, `note`) and `collection_create` from its tab; `screen_view` of `collection`; `screen_state` of `shelf` and of `collection`, each with `error` and `empty`, each once in a visit.
- **Notes:** `screen_view` of `note`, with its door (`reader`, `index`, `collection`); `note_save` (`yes`, `no`), once in a visit of the page; `screen_state` of `note` with `error` when a note's page cannot be read, once in a visit.
- **Downloads:** `download` with all four results, from wherever a download is asked; `screen_state` for «التنزيلات».
- **The search:** `search`, `search_open_result` and `search_option`, as "When a search is counted" says, and `screen_state` when a search cannot be run.
- **Problems:** `problem` from the three pages that say a cause's line today: «التنزيلات» (`quran_data` when its list of surahs cannot be read, `recitation_download` when its own work fails), a collection's page (`shelf`) and the search (`search`); and from the app's shell (`app`) when it says «حدث خلل لم نتوقعه.» over a page that has no words of its own for a failure. Until each part's failures are told apart, nearly all of these are `unexpected`. No worker says a problem from the background yet, so nothing waits to be said; the pages and the parts that are not listed send theirs with their own versions of errors.md. The report without words is made for every error the app caught and did not expect, shown or not.
- **The reader's ayah bar:** `ayah_select`, `ayah_action` (all but `study`), `bookmark_set`, `collection_create`, `collection_add` (`saved_line`).
- **The recitation:** `audio_play` and `audio_stop`, with every reason.
- **The radio:** `radio_play` (`dhikr`, `radio`), `radio_stop` (`user`, `sleep_timer`, `other_sound`, `error`) and `radio_open_surah`, as "When the radio is counted" says. `station_change` waits for a second station. **The radio's settings (R3):** `setting_change` for `radio_autoplay` (`on`, `off`), each time the switch changes. `radio_stop_on_live`, `radio_data_saver` and `radio_lock_screen` wait for their switches, which are not drawn; the radio's timer sends nothing, as before; the sheet is not a screen and sends no `screen_view` (`radio_settings` is sent by nothing).
- **ذِكر's live part (v3.18), in a build that has a schedule (since 26 December 2026 the handed-out Android app, for a person who is signed in; nothing new is sent, and the page that sets a live has no name and no event, being a reciter's and an owner's alone):** `live_remind` (`yes`, `no`) for each choice the service kept; `screen_view` of `live_schedule` from `dhikr`; `screen_state` of `dhikr` (`offline`, `error`) and of `live_schedule` (`offline`, `error`, `empty`), each once in a visit.
- **Not yet:** the player's `media_control` (the owner, 25 December 2026: it waits for the radio's stage; until then nothing measures whether people reach for a control on the pages where the dock no longer shows, ADR 0051), and the live's events but `live_remind` (v3.18), come as their screens are built in the new look; `permission_answer` is owed where a leave is asked; `search_zero` waits for its separate place. Nothing is sent on the iPhone.
- **The account's pages (v3.15), for a person who is offered the sign-in** (since v3.16: in the handed-out Android app, a person who chose «النسخ المبكرة»; before it, no published build)**:** `screen_view` of `sign_in` (حسابي under the sheet of the sign-in, which the main page's «دخول» opens), of `picture` and of `rules`; `sign_in_prompt` `account` each time that sheet opens; `sign_in_result` (`done`, `cancel`, `error`; `google`, `apple`) for each sign-in that ends; `screen_state` of `sign_in` (`offline`, `error`), once in a visit. A person who holds a role sends none of them from the moment they are signed in, their own `sign_in_result` included.
- **A person who signs in and holds a role is not counted from that moment** (rule 6; since v3.16 the session is real on Android for people who chose the app's early versions, and the owners' list names the owners at their sign-in). A phone nobody is signed in on is counted like any other, the owner's own too, unless its switch is off. `signed_in` is still said as `no` by every phone, and the three `open_` properties as `no`.

## Changes in v3.19 (2 January 2027, with the search's readings)

**Not yet read by the analysis agent.** Two values of `step` of `search` were added. No event and no parameter was added or taken away.

- **`nearest`** (since 1 January 2027, ADR 0071) is «أقرب عبارة»: the phrase was in no ayah, and its nearest ayahs were shown.
- **`attached`** (ADR 0075) is «وما اتصل بها», which every search now opens on. **From this version `as_written` no longer says that a search found its words as typed:** it says that the person pressed «كما كتبتها», or typed between quotation marks. `all_words` is «الكلمات معًا» of several words; for one word it is no longer sent. Numbers of `step` from before are not compared with those after.

## Changes in v3.18 (26 December 2026, with ذِكر's live part)

**Not yet read by the analysis agent.** One value of `screen_name` was added. No event and no parameter was added or taken away; one event the plan has had since v3 is now sent.

- **`live_schedule`** is «مواعيد البث», the page of every live on air and to come, which «الكل» opens from ذِكر's live part ([screens/dhikr.md](../specs/screens/dhikr.md)). It is a `screen_view` that phones send and can be a `from`; its door is `dhikr`. It says whether people look further than the next live. Its dead ends are `screen_state` of `live_schedule`: `offline` and `error` while the schedule cannot be known, `empty` when it holds no live, each once in a visit.
- **`live_remind` is now sent** (Q9), with `on` `yes` or `no`: once for each choice the service kept (no reminder is sent for it yet, and the page says so), from the card of the next live, from a row's bell on ذِكر, or from a row of «مواعيد البث». A press the service refused or that failed sends nothing, and neither does «ليس الآن» on the sheet before the phone's question. Nothing says which live.
- **`screen_state` of `dhikr` can now be `offline` or `error`,** once in a visit, while the lives' schedule cannot be known. Until now ذِكر sent no `screen_state`. A schedule with no live in it is not sent as `empty` for `dhikr`: the page has its radio, and is no dead end.
- **Who sends any of it.** Nobody yet, in a published build: none has a schedule, so none shows the live's part, and the handed-out Android app's real service does not answer the schedule ([realtime.md](../specs/realtime.md), "What is bound"). A person who holds a role sends none of it (rule 6).
- **Nothing of a live on the page is an event:** not that one was on air, not its listeners, not who recites, not when. The main page's «مباشر» sends nothing.
- **Still owed:** `permission_answer` for the sheet before the phone's question (X1), as for the moon's and the update's sheets: its `system` step cannot be read from the phone's answer today. `live_join` and `live_leave` come with listening.
- **Open, for the analysis agent:** whether `live_remind` should say where the choice was made (the card, a row of ذِكر, a row of «مواعيد البث»). It has no such parameter, and none was added.

## Changes in v3.17 (26 December 2026, with the request to recite)

**Not yet read by the analysis agent.** One value of `screen_name` was added. No event and no parameter was added or taken away.

- **`reciting_request`** is «طلبك أن تتلو», the page of a signed-in member's own request to become a reciter (ADR 0054; [screens/account.md](../specs/screens/account.md), "The request to recite"). It is a `screen_view` that phones send and can be a `from`, like any other screen; it is opened from حسابي, so its door is `account`. It says how many people open the page, and whether they come back to it.
- **Nothing of a request is an event:** not that one was begun, written, sent, answered or taken back, not a line of its conversation, and no word of any of it (rules 2 and 3). The page has one name through all of the request's states, so the counts cannot tell a person who is writing from one who was declined.
- **Who sends it.** A member of the Android app that is handed out as a file, who chose «النسخ المبكرة» and signed in: nobody else is offered the page. A person whose request was accepted holds a role from that moment and is not counted (rule 6), so the page is counted for people who hold none.
- **The two pages of those who answer** («طلبات التلاوة», and one request) have no `screen_name`, like the owner's pages: only an owner and a «مشرف أول» see them, and nothing is sent on the way into them, through them or between them.
- **Open, for the analysis agent:** whether the page needs a `screen_state` for its dead ends (no connection as it opens, a request that could not be sent). None was added: `screen_state` has no value for this screen, and adding one changes what is sent.

## Changes in v3.16 (26 December 2026, with the real sign-in on Android)

**Not yet read by the analysis agent.** No event, parameter or value was added or taken away.

- **The sign-in is real for some people.** In the Android app that is handed out as a file, a person who turned on «النسخ المبكرة» is offered «دخول» and can sign in with Google ([realtime.md](../specs/realtime.md), "The Android side"). So `sign_in_prompt`, `sign_in_result` and the account's `screen_view`s are sent from published phones for the first time, by those people alone. Read with that in mind: the people who see the way in are the ones who asked for early versions, not everyone.
- **`sign_in_result` `cancel`** is a sheet the person closed at Google, and also a sign-in Google did not let finish: Android gives the app the same answer for both, and the app cannot tell them apart. **`error`** is every failure by a cause, as before. A phone with no Google Play services ends as `error` once, and is offered no way in after it.
- **Nothing is sent of the usage library about who is signed in.** The module that signs in and the modules that count do not know each other, no user id is set anywhere, and a test holds both (`ArchitectureTest`; ADR 0057). Rule 7, "never joined", is unchanged.
- **«احذف حسابي» sends nothing,** as signing out sends nothing: nothing of an account is an event.
- **The words of a search that found nothing are no longer named by the app's pages,** since nothing sends them ("Searches that find nothing"). This changes words, not what is sent.
- **`signed_in` is still `no`** from every phone. With real sessions it is now untrue of a signed-in person; changing it changes what is sent, which is the analysis agent's to read first. **Open, for the analysis agent,** with v3.15's.

## Changes in v3.15 (26 December 2026, with حسابي signed in)

**Not yet read by the analysis agent.**

Nothing of this version reaches a phone that is handed out: the screens of an account are built over a stand-in for the service, which only a developer's build and the tests bind ([realtime.md](../specs/realtime.md), "What is bound"), and a developer's build counts nothing. It says what those screens will send once a build has a service.

- **One value of `screen_name` was added: `picture`,** for «صورتك» (A1c), the page where a signed-in person chooses one of the 36 pictures. It is a `screen_view` that phones send and can be a `from`, like any other screen. It says how many people go to choose a picture, never which one: no event names a picture, a name or an account's number (rule 2).
- **`sign_in` is now sent as a `screen_view`:** it is حسابي with the sheet «الدخول» (A4) open over it, which the main page's «دخول» opens. A visitor who closes the sheet is still on that page, which then shows the visitor's rows, so `settings` and `about` can have `from` `sign_in`: that is a visitor who pressed «دخول» to reach الإعدادات, since a build with a way in has no other chip in the main page's head. A person who signs in stays on the page too: their first visit to their own حسابي is under `sign_in`, and `account` is every later one.
- **`rules` is now sent,** from حسابي, from «عن البيت» and from the sheet of the sign-in.
- **`sign_in_prompt` `account` is now sent,** each time the sheet opens in حسابي: by the main page's «دخول», and by the row «دخول» of a visitor's حسابي. The other four reasons wait for the live.
- **`sign_in_result` is now sent,** once for each sign-in that ends: `done`, `cancel` (the person closed the provider's own sheet) or `error` (it failed, by any cause), with the provider. `done` is not sent for a person who holds a role (rule 6): the account is known to hold one when the answer arrives, so nothing is sent from that moment. So Sign in's success ("Tasks and their success") is read among people who hold no role.
- **`screen_state` of `sign_in`** is sent once in a visit when a sign-in fails: `offline` for no connection, `error` for every other cause (Q13). The cause itself is not counted: `problem` has no `part` for an account, and none was added.
- **The sheet of a first sign-in's name (A4b), the «عدّل» sheet and the question before خروج are sheets, not screens,** and send nothing. Neither does a name changed, a picture chosen, a number copied or a sign-out: nothing of an account is an event.
- **`signed_in` is not changed:** every phone still says `no`. What it says changes what is sent, and that is the analysis agent's to read first ([realtime.md](../specs/realtime.md), "Left for the pieces that follow").
- **Open, for the analysis agent:** whether a person's first visit to their own حسابي should be `account` and not `sign_in`; whether a failed sign-in wants a `part` of `problem`; whether signing out is worth an event; and `signed_in`, above.

## Changes in v3.14 (26 December 2026, with the row «الإذاعة» of الإعدادات)

**Not yet read by the analysis agent.**

- **`screen_view` of `radio` can now have `from` `settings`.** الإعدادات has a fourth row, «الإذاعة», which opens the radio's own page with the sheet of its settings over it. It is the radio's screen, not a page of settings, so it is counted as `radio`; the door says that the row was the way in. Against `radio` from `dhikr` and from `dock`, it answers whether the row is used (Q2).
- **The row sends nothing of its own,** and the sheet is still not a screen (v3.13). A switch changed in the sheet is `setting_change` `radio_autoplay` whichever way the sheet was opened; the events do not say which.
- **`radio` from `settings` is a visit to the settings, not to the radio:** nothing plays by it. Reach of the radio as a place is read from `radio_play`, as before, never from this `screen_view`.
- No event, no parameter and no value was added: `from` takes any `screen_name`.

## Changes in v3.13 (26 December 2026, with the radio's settings)

**Not yet read by the analysis agent.**

- **`setting_change` `radio_autoplay` is now sent,** `on` or `off`, when the switch «شغّلها عند فتح ذِكر» of the radio's settings (R3) changes; never for the value it has. It starts `off`. The code and its values were in the plan; nothing sent them.
- **`radio_play` `dhikr` now also counts a start by the ذِكر page's opening,** on a phone where that switch is on. Until now `dhikr` was a press on the card's dial alone. The plan has no `from` for the switch (the open question of v3.8), and none was added: the page is what started it. So `dhikr` is no longer only presses, and the share of it that is the switch's cannot be read from the event.
- **A start by the switch that cannot be made sends nothing:** no way to play, or another sound under way. One that began and failed before it was heard sends `radio_play` and then `radio_stop` `error` `0-1`, and shows no failure on the screen. So the radio's `error` now holds some that the person never saw.
- **The other three codes are not sent:** `radio_stop_on_live`, `radio_data_saver` and `radio_lock_screen` wait for switches that are not drawn, each because it would do nothing today (`docs/specs/screens/dhikr.md`, "The radio's settings (R3)").
- **R3 sends no `screen_view`.** It is a sheet over the radio's page, not a page: `radio_settings` stays a name of the plan that nothing sends, as `stations` is.
- **Nothing is sent for the radio's sleep timer,** as in v3.8, though it is now chosen in the settings' sheet.
- No event, no parameter and no value was added.
- **Open, for the analysis agent:** whether a start by the switch should have a `from` of its own (the v3.8 question, now with something that sends it); whether a sheet of settings should be counted as opened; and whether the radio's timer wants a code of its own.

## Changes in v3.12 (26 December 2026, with الإعدادات by place)

**Not yet read by the analysis agent.**

- **الإعدادات became a short list** (the owner, 26 December 2026: "settings looks crowded. Let's rethink it. You are okay if you want to move each page settings in it screen. Or organise them for easier use"). Each place's settings have a page of their own, opened from الإعدادات and from the place itself: «المظهر», «عرض الآيات وأسماء السور» (also from the ⋮ menu of the index) and «القمر» (also from the month's page of the Moon). The update stays on الإعدادات.
- **Three values of `screen_name` were added,** in the style of `reading_settings` and `radio_settings`: `appearance_settings`, `text_form_settings` and `moon_settings`. They are `screen_view`s that phones send, and each can be a `from` and a `screen_name` of `screen_state` like any other screen, though none of the three has a dead end to say.
- **They answer Q1 and Q2 for the settings, which one page could not:** which settings people go to, and through which door. `text_form_settings` from `index` against from `settings`, and `moon_settings` from `moon_month` against from `settings`, say whether a place's own way in is used.
- **`setting_change` is not changed:** the same settings, codes and rule (a choice made again sends nothing). Only the page each is changed on moved. `early_versions` is still changed on الإعدادات.
- **`settings` now counts the list alone.** Until this version a `screen_view` of `settings` was a visit to every control at once; from it on, a person who changes the appearance sends `settings` and then `appearance_settings`. The two are never summed, and `settings` before and after this version is not one series.
- **The moon's reminders are reached one page deeper from الإعدادات:** `moon` with `from` `moon_settings`, where it was `from` `settings`.
- No event and no parameter was added.

## Changes in v3.11 (25 December 2026, with the main page of two places)

**Not yet read by the analysis agent.**

- **ضِياء and فُرقان left the main page** (the owner, 25 December 2026: "remove فرقان و ضياء tabs please keep quran and ذكر"). The page has قُرآن and ذِكر, and both are open. Nothing on it is closed, and no part of the app is drawn closed.
- **`locked_tap` is struck,** from the plan's questions, from its values and from the code, as `audio_error` was in v3.10: nothing can send it. It was sent from the first version that counted (v3.1) until this one, only from the main page, with `place` `diyaa` or `furqan`; `study` was among its values and was never sent. What phones sent stays in Firebase and can be read as it was: how often each of the two closed rows was pressed while it was drawn.
- **Q2 no longer asks whether the locked places are wanted.** It is the question of the doors alone. "A part that can be closed" keeps its rule for reading an open part, and says that taps on a closed one are not counted.
- **It comes back with the first part that is drawn closed.** The map of stage 3 gives «دراسة» closed (Q8L) `locked_tap` with `study`. Whoever builds that puts the event, its row of values and its part of Q2 back, in the version that draws it.
- **The user properties are not changed.** `open_diyaa`, `open_furqan` and `open_study` are still set, each to `no`, on every phone. Whether the first two stay while their parts are not in the app is a question for the analysis agent.
- **The main page sends nothing of its own.** Its `screen_view` is the shell's, as before.
- No event, no parameter and no value was added.

## Changes in v3.10 (25 December 2026, with problems that are counted)

The analysis agent decided this version before it was built (its review of 25 December 2026, of part 3 of [errors.md](../specs/errors.md)); the texts of the event, of rule 12 and of "When a problem is counted" are its own. It has not read what was built.

- **Its number.** The review named this version v3.8; the radio took that number and notes took v3.9 before it was built, so it is v3.10.
- **`problem` is new** (`kind`, `part`, `status`), and Q14 asks more: in which part of the app, from which cause, and for how many people. "When a problem is counted" is new and says when one is sent, how it is limited and how it is read. It has no `screen_name`: no question asks for it.
- **`audio_error` is struck,** from the plan and from the code. Nothing ever sent it. Why a sound could not be had is the `problem` of `listen`.
- **A caught error the app did not expect is reported to Crashlytics, without words** (rule 12 is rewritten for it; ADR 0048 is amended). It is under the same switch and the same rule for people who hold a role. "With a crash report" now also says what Crashlytics attaches by itself: the last events counted before it.
- **The switch is no longer kept only in the person's database.** A database that Android deleted as damaged took "off" with it, and the person was counted again from the next start, without a word; that broke rule 1. "Off" is now also kept in a small file apart from the database and outside the backup, written there first and read from there first; either place saying "off" is off, and a place that cannot be read is off.
- **Turning the switch off stops the counting before the choice is kept,** so a phone too full to keep it still stops. Nothing is sent about the switch: `part` has no value for it.
- **An install Firebase could not name is asked for again.** When the switch is turned off and Firebase cannot say the install's number, the forgetting stays owed and is tried at each start, so that the deletion «ما نحفظه عنك» promises is still asked for (errors.md, row K3). Before, it was never asked.
- **`kept` cannot be sent yet,** and is held to its condition already: only when the switch was read as on from the place apart.
- **`download` `failed` is a lower bound,** and "When a download is counted" now says so: the failure is not yet kept across the app's end. The analysis agent decided that it is to be kept; that is errors.md, version 4.
- **What phones send from this version:** see "What is sent today", "Problems". The owner is asked to confirm the two new lines of «ما نحفظه عنك» and the main page's line, which now names crash reports ([design-requests.md](../design-requests.md)).
- **Owed, and not claimed:** none of this was watched arriving from a phone. What must be watched, from a release build, is listed in ADR 0048's amendment.

## Changes in v3.9 (25 December 2026, with notes)

**Not yet read by the analysis agent.**

- **One screen name was added: `note`,** the page a note is written on. Every page a person can open has a name, or the app does not compile; the plan had none for this page (the map of stage 3, point 29). Nothing else was added: no event, no parameter, no value.
- **Notes send what the plan had waiting for them:** `ayah_action` `note`, `shelf_open_item` `note` and `note_save`. When each is sent is in "When an ayah's actions are counted".
- **`note_save` is once in a visit, not once a save.** There is no save button: what is typed is kept half a second after a key. A count for each keeping would count keys. So it is sent the first time a visit's typing is kept as a new or a changed note, and `new` says whether the place had a note when the page was opened.
- **A note's page that cannot be read is a dead end:** `screen_state` `note` `error`, once in a visit. It has no `empty`: a place with no note opens ready to write one.
- **Not counted, for want of a question:** a note deleted (by its menu, or by emptying its field); a note opened from a collection's page, beyond the page's own `screen_view`.
- **«نزّل تلاوة …» left the sheet of «المزيد»,** which is now the design's list (Q3b) with «ملاحظة». A download asked for is counted where it is asked, in «التنزيلات», as before; the reader no longer asks for one.
- **A selection across two surahs has no «المزيد».** So `ayah_action` `more` is no longer sent for such a selection: the share of selections that open «المزيد» is read among selections of one surah, which the events do not tell apart. It was sent for every selection before.
## Changes in v3.8 (25 December 2026, with the radio that plays)

Not yet read by the analysis agent.

- **The radio is counted.** `radio_play`, `radio_stop` and `radio_open_surah` were in the plan and nothing sent them. They are now sent, the first two from the radio's own side, once each for a listening. "When the radio is counted" is new, and says what a listening is, what each `from` and each reason means, and what the minutes measure.
- **Only sound is counted, as for a recitation since v3.7.** The radio's minutes are counted from the player's own word that sound is heard. A file the phone's player gives up on is opened anew once, by itself; only when that does not bring sound back is the listening over, as an `error`, once. So the radio's `error` is rarer than a recitation's for the same loss of connection: the two are not compared as they stand. This holds from the first version that sends the events: there are no earlier radio minutes to read differently.
- **`other_sound` is now sent for both sounds:** `audio_stop` when the radio is started over a recitation, which was built in v3.4 and could not happen, and `radio_stop` when a recitation is started over the radio.
- **`dhikr` and `radio` are now `screen_view`s that phones send.** ذِكر's row on the main page is open; `locked_tap` never had a value for it.
- **Nothing is sent for the radio's sleep timer.** It is the radio's own, apart from the reading settings' `sleep_timer`. Whether it should have a code of its own is a question for the analysis agent; until it is answered, `radio_stop` `sleep_timer` is its only trace.
- **A pause from outside the app is `user`.** A radio takes it as a stop, and the app cannot tell the person's hand on a headset from another app taking the sound.
- No event and no value was added. `finished` stays among the values of `reason` for `audio_stop`; `radio_stop` never gives it.
- **Open, for the analysis agent:** `radio_play` has no `from` for a start by «شغّلها عند فتح ذِكر» (R3, not built); and a radio the phone ends with the app gone sends no stop (as for a recitation).

## Changes in v3.7 (25 December 2026, after the analysis agent's review of v3.3 to v3.6)

Does what that review asked, item by item. The last bullet lists what the review did not word; only that is not yet read by the analysis agent.

- **Only sound is counted as listening.** `minutes_bucket` was counted from the wish to play. On Android that wish outlasts a call's silence and a failure of the file, so silent time was counted, with no end, and a file that failed became a success after a minute. It is now counted from the player's own word that sound is heard (Media3's `isPlaying`; on the iPhone, AVPlayer's `timeControlStatus`).
- **A file the phone's player gives up on is an `error`.** It ended nothing before. The recitation is now over, once, with the minutes that sounded before it, and the screen says «الاستماع غير متاح بعد», as for a surah that cannot be fetched. Nothing is tried again by itself.
- **Both hold from app version 0.12.1.** In 0.11.0 and 0.12.0 `minutes_bucket` may hold silent time, and `error` means only a surah that could not be fetched.
- **A start can have no end.** "When listening is counted" says that a recitation still under way when the app is closed sends no `audio_stop`, and how Listen is then read. v3.5 names the app version its sentence holds from.
- **A result opened is never counted without its search.** A search that no page gave a door sent `search_open_result` alone; it now sends nothing. Every page that opens the search gives it a door today; only a search restored from a history that an older version kept has none.
- **What the search's success is, and is not:** neither bound, where the plan said an upper bound. Only a `text` search carries `step`.
- **`text_form` is also a user property,** with the same three codes, set as `theme` is: each time the app starts and whenever it changes, never for a person who holds a role and never while the switch is off. The event stays for the moment of change. Its reading is now the share of counted people at each form, from the property; "the share whose last change was to each form" could not be read once the exported tables, kept about two months, had lost the change.
- **"Where a setting starts" is new:** the start of each setting of «إعدادات القراءة» and of `text_form`, and why `chosen_ayah` will be read as uses.
- **The shelf's dead ends are counted.** `shelf` joined `screen_name`, for `screen_state` only, with `error` and `empty`; a collection's page says `empty` beside `error`. This reverses the last bullet of v3.6.
- **Renaming, deleting, moving and taking out stay uncounted,** by decision: no question asks for them. `shelf_open_item` `collection` and `screen_view` `collection` are one count and are never summed.
- **A page asked for from outside names its door.** The shell counted every such page as `notification`. Only the downloads' notification opens a page that way today, so nothing sent so far was wrong; a widget, a shortcut or a link cannot inherit that door.
- **v3.2 and v3.3 are put right.** `text_form` had been written into v3.2, under a line that says the section was read, and #266, #267 and #272 had changed the plan with no entry. The bullet is out of v3.2; v3.3 has its true title and a bullet for each; "No event and no value was added" is struck from it.
- **The marks come off v3.3 to v3.6,** which the review read.
- **Not done:** ending a paused recitation's count when its app is swiped away. The service that holds the sound is made by Android and has no way to the app's player. It would need one, as the downloads' notification has its way to the downloader, and a phone to show that the count is written before Android ends the app. "A start can have no end" stays the truth.
- **Not yet read by the analysis agent,** because the review did not word them:
  - what a visit of the shelf is, and that each dead end is said once in it, so one visit can say both;
  - that a collection the person emptied is `empty` like one opened empty;
  - that an `error`'s minutes are those that sounded before it failed, and that play after an `error` begins another recitation;
  - how the minutes and the errors of 0.11.0 and 0.12.0 are read beside those of later versions;
  - what a call does to a recitation: on Android the sound is silenced and plays on by itself afterwards, by Media3's own handling of the phone's sound; on the iPhone a call pauses it, and whether it plays on by itself afterwards is not known yet. Read in Media3's and Apple's documents, not yet watched on a phone.

## Changes in v3.6 (25 December 2026, with the shelf)

Read by the analysis agent on 25 December 2026 (its review of v3.3 to v3.6); what that review asked is in v3.7.

- **The shelf sends what the plan had waiting for it:** `index_tab` `shelf`, `shelf_open_item` with `bookmark` and `collection`, `collection_create` from the shelf, and the screen `collection`. No event, no value and no screen name was added.
- **What still waits, and why:** `shelf_filter` (no chips are drawn: only «الكل» is on the board, and no document says what the others show); `shelf_open_item` `note` and `note_save` (notes; *sent since v3.9*); `collection_add` `shelf` (the shelf has no way to put an ayah in a collection); the screen `collections` (the board's Q9, the list of collections as rows, is not built: on the shelf they are cards).
- **Not counted, for want of an event:** renaming and deleting a collection, moving an ayah in one, taking one out. They are not counted: no question asks for them.
- **A shelf that cannot be read is not a `screen_state`.** The shelf is a tab of the index, and `index` `error` means the index itself could not be read. A collection that cannot be read is `collection` `error`, once in a visit. *Reversed in v3.7: the shelf has its own name for its dead ends.*

## Changes in v3.5 (25 December 2026, with the player's close, ADR 0051)

Read by the analysis agent on 25 December 2026 (its review of v3.3 to v3.6); what that review asked is in v3.7.

- **No event, no parameter and no value was added or taken away.** What changed is where two of them can come from.
- **A recitation can be ended from the dock.** The dock has close at its end, where it had the next ayah. It ends the recitation as the close of the reader's player bar does: one `audio_stop` with the reason `user`, sent by the player's own side, so it is counted the same from either place. Before, a recitation could be paused outside the reader and not ended; one left paused sent no `audio_stop` at all. When `audio_stop` is read against `audio_play` (Q7), more recitations have their end from app version 0.12.0; 0.11.0, the only earlier version that counted listening, is set aside when the two are read together. That is the control, not a change in how people listen.
- **The dock is on fewer pages:** the main page and قُرآن's pages, and no longer the Moon's, حسابي, الإعدادات and the pages under them. A `screen_view` of `reader` with `from` `dock` can come only from where the dock is.
- The dock's next ayah was never counted (`media_control` is not sent yet), so nothing is lost with it.

## Changes in v3.4 (25 December 2026, with one sound)

Read by the analysis agent on 25 December 2026 (its review of v3.3 to v3.6); what that review asked is in v3.7.

- **`other_sound` has its meaning for `audio_stop`:** a recitation that gave way to the radio. It was in the plan's values and nothing could give it. It is not also counted as `user`: one `audio_stop` for one recitation, as before.
- No event and no value was added. Nothing is sent for the radio: `radio_play` and `radio_stop` wait for a page that can start it. When they are sent, a radio that gives way to a recitation will have the same reason, `other_sound`, on `radio_stop`.

## Changes in v3.3 (24 December 2026, with listening, the search and the reading settings)

Read by the analysis agent on 25 December 2026 (its review of v3.3 to v3.6); what that review asked is in v3.7. Its title and its last four bullets were written then: three pull requests of that day had changed the plan and left no entry here.

- **Listening is counted.** `audio_play` and `audio_stop` were in the plan and nothing sent them. They are now sent from the player's side, once each for a recitation. "When listening is counted" is new, and says what a recitation is, what each reason means and what the minutes measure.
- `sleep_timer` became a reason the app can give, and `finished` one that a recitation running on from an ayah can have: before, there was no timer, and such a recitation had no end of its own.
- **The search is counted** (#267). `search`, `search_open_result` and `search_option` were in the plan and nothing sent them. "When a search is counted" is new.
- **`text_form` joined `setting_change`,** with its three values `printed`, `with_marks` and `plain` (#267; ADR 0050). It answers whether the printed shape is the right form to start with for verses in lists and for surah names, and whether each text form is chosen by enough people to go on drawing it. It is sent when the choice changes, never for the form a person starts with.
- **`page_colour`, `keep_screen_on` and `hide_bars` are sent** (#266), from «إعدادات القراءة». They were in the plan's values.
- **`listen_until` and `sleep_timer` are sent** (#272), from the two listening rows of the same sheet. They were in the plan's values; `chosen_ayah` waits for the way to pick an ayah.

## Changes in v3.2 (24 December 2026, with the first pages of قُرآن's final look)

Read by the analysis agent on main that day, after the index, «التنزيلات» and the reader's ayah bar began to send.

- **A selection is counted once.** `ayah_select` `one` was sent for every ayah a selection moved to: a count of ayahs touched, which rule 3 does not allow. It is now sent when a selection begins, and `several` once in a selection.
- **A download is counted where it is asked and where it ends,** not on one page: an ask from the reader was not counted, `stopped` did not carry the `what` of what it stopped, and `done` and `failed` were never sent. "When a download is counted" is new.
- **The dock is a door.** The reader opened from the dock was recorded as reached from the page under it.
- **"What is sent today" has its own place,** above; a dated section is no longer rewritten.

## Changes in v3.1 (24 December 2026, with the first version that counts)

- **The Moon's pages have their own names** (`moon_month`, `moon_crescent`, `moon_moments`, `moon_sun`, `moon_why`, `moon_now`). They were designed after v3; without names, which of them is opened could not be read (Q1). They are read under the Moon's one line of the scoreboard, not judged one by one. The reminders' sheet opened from الإعدادات is tonight's page, `moon`, with `from` saying `settings`.
- **Two settings joined `setting_change`:** `month_start` (`crescent`, `full_moon`) and `early_versions` (`on`, `off`). Both are choices of the app's own, with nothing of the person in them. The people who take early versions are few; their line is left blank below the plan's floor like any other.
- **Rules 1 and 2 say how an install is deleted,** and what that one request leaves behind. **Rule 12 says how crash reports are kept free of words.** "What Firebase adds by itself" lists what comes with a crash report.
- **What was sent in that first version:** `screen_view`, `locked_tap`, `moon_city`, `setting_change` and the user properties. Nothing on the iPhone.
- **Still to be checked before a counting version goes to everyone:** what leaves the phone, read on the network, for any identifier of the device itself.

## Changes from v2

- Rewritten for design v10: the tabs, the doors, الضياء, the hizb, the community and the admin suite have no events.
- **Rule 3 is stricter:** v2 allowed the page, the hizb and the surah; v3 sends nothing about what is read, not even how many pages. `mushaf_page`, `reading_end`, `hizb_open`, `hizb_finish`, `hizb_next`, `door_open`, `station_open` are gone.
- **Rule 6 is new:** people who hold a role are never counted, and there is no `staff` property.
- **Rule 7 is new:** usage events are never joined to the service's records. A question's subject and a message to the team are counted by the service, not by the phone.
- **Collection is on by default** (owner, 2026-12-23), with one switch in «ما نحفظه عنك» to turn it off. v2 asked first; ADR 0039 says what that choice risks.
- `screen_view` carries `from`, so the door to each screen can be read.
- `notification_open` became `notification_tap`: Firebase keeps the first name for itself.
- New: `screen_state`, `locked_tap`, the listener's events in a live, the radio's events, `permission_answer`, the decision table and the rhythm, and what Firebase adds by itself.
- Removed with their features: Remote Config, the ease question, task timing, every `compose_*`, `save_*`, `tab_open`, `dhikr_card_open`, `update_*` and community event.
