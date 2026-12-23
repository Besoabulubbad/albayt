# Tracking plan

The only list of what «البيت» collects (ADR [0008](../adr/0008-analytics-and-crash-reporting.md), amended by ADR [0020](../adr/0020-analytics-v7.md)). **Every event answers a product question. No question, no event.** Owned by the analysis agent (`.claude/agents/analytics-analyst.md`); changed only through a reviewed PR.

- **Status:** v2, 2026-12-02, revised for design v8 (ADR [0022](../adr/0022-design-v8.md)) under ADR [0020](../adr/0020-analytics-v7.md). Replaces v1 (2026-11-28, design v7); the differences are listed in "Changes from v1" at the end.

## Rules for every event

1. **Consent first.** Nothing is collected before the user agrees (F1 step 2 or Settings «ما نجمعه»). Turning the switch off stops collection at once and drops anything queued. We do not count declines; the consent rate is unknown by design.
2. **No identity.** No user ID (even when signed in), name, email, Google or Firebase Auth ID, profile or post author, precise location, contacts or advertising ID. No random install id of our own.
3. **No free text, with one exception.** Post, reply, live-comment, moderator-message and feedback text, and search queries, are never sent. **The single exception:** the normalised words of a Quran search that found **nothing at any step**, sent under the conditions in "Zero-result searches" below, through a channel that carries no user or install link. Every other search is counts and codes only.
4. **Quran position** is allowed only at page, hizb, surah, door or station level. Never verse text, never a verse key (surah:ayah), never which word, root or lemma, never which verses were picked.
5. **Names** are `snake_case`, at most 40 characters. Parameters and their values come only from "Parameter values" below; values are short codes, small integers or buckets.
6. **Screen views** are sent manually from the navigation layer as `screen_view` with the destination's `screen_name` code (list below), never automatically, and **never with the destination's arguments** (no page, verse key, door entry, post id, show id, user id or video id in `screen_name`).
7. **Measure without nudging.** Nothing here is used to build streaks, "days in a row", goals or reminders that push. وقتي مع القرآن and the WeekStrip stay on the device and are never sent. Points, grades, «مفيد» and best answers are never turned into engagement targets.
8. **Analytics for paths, Firestore for outcomes.** Analytics measures what only the device sees: how people move, where they stop, what fails. What the server already holds (posts accepted or rejected, «مفيد» marks, best answers, comment counts per live, every moderator action) is counted from Firestore in aggregate and is **not** duplicated as an event.

## Product questions and the events that answer them

| # | Question | Events (parameters) |
|---|---|---|
| Q1 | Which areas do people use, how often, and for how long? | `screen_view` (`screen_name`); engagement time is automatic |
| Q2 | Do people read the Mushaf, how much, and where do they stop? | `mushaf_page` (`page`), at most once per page per visit; `reading_end` (`surface`, `pages`, `minutes_bucket`, `last_page`) |
| Q3 | Do people keep their «تلاوة» (the hizb reading), and do they continue or stop when one is finished? | `hizb_open` (`hizb`); `hizb_finish` (`hizb`) when C8 «أتممت» is reached; `hizb_next` (`hizb`) for «تابع إلى الحزب n الآن». «يكفي اليوم» is a `hizb_finish` with no `hizb_next`. Reminders: `notification_open` and `reminder_set` |
| Q4 | Is listening used, from where, and does it fail? | `audio_play` (`mode`, `reciter`) when a new recitation starts; `audio_download` (`surah`); `audio_error` (`kind`) |
| Q5 | Which topics (موضوعات, the doors) interest people? Does «تذكرة» lead anywhere? | `door_open` (`door_id`); the تذكرة card is `dhikr_card_open` with `card` `tadhkira_door` or `tadhkira_mushaf` (Q19); the تذكرة widget is `widget_open` (Q22) |
| Q6 | Do people travel through الضياء? Where do they stop? | `station_open` (`station`); `journey_finish` |
| Q7 | Do people find what they search for, from which field, and what do they look for and not find? | `search` (`kind`, `step`, `results_bucket`, `terms`, `typing`, `scoped`, `from`, and in manual mode `match`, `forms`, `exclude`, `ops`), once per settled query (see "When a search is counted"), never per keystroke; `search_open_result` (`kind`, `step`, `rank`); zero-result words: `search_zero` (`query`, `kind`), see its own section |
| Q8 | Do people save, and what? | `save_add` (`kind`, `from`, `in_other`) on the tick, not on «احفظ»; `save_remove` (`kind`) |
| Q9 | Where do people drop out of posting in المجتمع, and where do posts start? | `compose_start` (`type`, `from`); `compose_submit` (`type`); `compose_cancel` (`type`, `step`). Acceptance and rejection rates, and how many sub-questions and verses questions carry, come from Firestore, not Analytics |
| Q10 | Are lives and videos watched, and do live details and «ذكّرني» help? | `live_room_open` (`from`) when B2 opens, without `show_id` (owner, 2026-12-02); `live_open_tiktok` (`show_id`, `from`); `remind_toggle` (`show_id`, `on`, `from`); `video_play` (`video_id`); live details (B4) views are `screen_view` `live_details` |
| Q11 | Which notifications help, and which annoy? | `notification_open` (`category`); `notification_setting` (`category`, `on`) |
| Q12 | Which settings do people change? | `theme_set` (`mode`); `location_source` (`source`); `reminder_set` (`which`, `on`) |
| Q13 | Do people update the APK? | `update_seen` (`version`); `update_open` (`version`) |
| Q14 | Who leaves? | `app_remove` (automatic, Android); FCM unregistered tokens |
| Q15 | What breaks? | Crashlytics crashes and non-fatals; non-fatal `content_mismatch` if a quote cannot be placed at runtime |
| Q16 | Which study tools are used, from where, and do they lead back to reading? | `study_open` (`tool`, `from`); `study_follow` (`tool`, `target`). **Entry points pending:** word tap is off and the AyahSheet has no study action (ADR 0018, unchanged in ADR 0022), so today only `from` = `search`, `collection`, `panel` and `index` can occur; the others stay defined for when entry points are decided |
| Q17 | Is manual search («البحث المتقدم», C7) found, understood, and does it find something? | `search_options_open` when C7 is opened; `search` with `kind` `manual` and its `match`, `forms`, `exclude`, `ops`, `scoped`; found-rate from `results_bucket` and `search_open_result` |
| Q18 | Do people organise verses into collections (now under الإعدادات › حسابي), and use them? | `collection_create` (`count`: collections held after creating); `save_add` (`from`, `in_other`); `collection_share` (`target`); `note_add`; listening to a collection is `audio_play` `mode` `collection`; finding مجموعاتي in its new place is `screen_view` `collections` after `settings` |
| Q19 | Do the four tabs and الذكر's cards work: which are used, in which position, and what is never tapped? Does opening المجتمع on البثوث suit people? | `tab_open` (`tab`) on a TabBar tap; `dhikr_card_open` (`card`, `position`); views of الذكر from `screen_view` `dhikr` are the denominator. For المجتمع: `screen_view` `live` (B1, the default) followed at once by `community_discussion`, read against the live schedule in Firestore (a live on, or none today), answers the UX-STRATEGY §3 variant |
| Q20 | Which AyahSheet actions are used, is their order right, and how often is the sheet closed with no action? | `ayah_sheet_open` (`from`); `ayah_action` (`action`, `position`) |
| Q21 | Is recitation controlled from the mini player or from outside the app, and are play scope and the sleep timer found? | `media_control` (`action`, `source`) for every control on a recitation already loaded; `player_option` (`option`, `value`) |
| Q22 | Are the home-screen widgets used, and which? | `widget_open` (`widget`, `link`); the القرآن widget's player is `media_control` `source` `widget` |
| Q23 | *Retired in v2.* «حسب الرسم» was removed (ADR 0022); Q28 takes its place | (none) |
| Q24 | Is the direct line to the moderators (المشرفون) used, and for what kind of message? | `moderator_message_send` (`kind`, `with_verse`). Volume, reply time and outcome come from Firestore, not Analytics |
| Q25 | Does asking signed-out people to sign in lose them, and at which action? | `sign_in_prompt` (`reason`) when B11 opens; `sign_in_result` (`reason`, `result`) |
| Q26 | Do the core tasks (UX-STRATEGY §2, tasks 1, 2, 3, 6 and 8) meet their tap targets, and how long do they take? | `task_time` (`task`, `seconds`, `taps`, `outcome`), definitions below. Task 9 is answered by Q29 |
| Q27 | How easy do people find the core tasks? | `ease_answer` (`task`, `score`), from the «كم كان هذا سهلًا؟» prompt, at most once a month per device |
| Q28 | Does smart search stop at the right step, and do people move off the step it chose? | `search` `step` and `results_bucket` (which step answered, and how often nothing was found); `search_step_chip` (`step`, `direction`, `results_bucket`) when a step chip or «ابحث بالجذر» is tapped; `search_open_result` `step` (from which step the opened result came) |
| Q29 | Do people reach the live room, and do those in it take part in the comments? (task 9) | `live_room_open` (`from`); `live_comment_send` (`with_verse`), **no `show_id`**; signed-out people stopped by sign-in are `sign_in_prompt` `reason` `comment`. Comment counts per live come from the server's counter on the live, not Analytics |
| Q30 | Is «مفيد» used, and do questions end with a «أفضل رد», chosen by whom? | **No events.** From Firestore in aggregate: «مفيد» marks per answer and per question (is «الأكثر فائدة» sorting meaningful, or are most answers at zero?), the share of questions with a best answer, and whether the asker or a moderator chose it. Signed-out taps on «مفيد» are `sign_in_prompt` `reason` `helpful` |
| Q31 | Can people attach the verses they mean to a question or answer, and how? | `verse_picker_add` (`count`, `via`, `range`) on «أضف n»; opens are `screen_view` `verse_picker`; giving up on the verse step is `compose_cancel` `step` `verse`. Searches inside the picker are `search` `from` `verse_picker` |
| Q32 | Is moderation keeping up (H1–H13)? | **No events.** Queue sizes, waiting times, reports, live-comment deletions and mutes, trust changes, and announcement sends come from Firestore and the audit log, in aggregate. Moderators' screens send only `screen_view` `admin` (below) |

### When a search is counted (Q7, Q17, Q28)

Results appear while typing (C4), so a "query" is counted once it **settles**, as one `search`:

- the keyboard's search key, or «اعرض n آية» in C7, is pressed (`typing` `no`); or
- with the query still as typed, a result is opened, a step chip is tapped, C7 is opened, or the person leaves search (back, another tab, the app goes to the background) with 2 or more letters in the field (`typing` `yes`).

The same query with the same options is counted once; editing it and settling again is a new `search`. A reference row or the surah row opened from live results settles the query with `kind` `reference` or `surah`.

`kind` is what the engine understood (docs/specs/search-rules.md): `reference` (§8: an ayah, a range, a page, a juz or a hizb), `surah` (a surah's name), `quoted` («…», step 1 only), `smart` (words, the ladder), `manual` (the «بحث ذكي» switch off in C7, or the expert syntax typed). `step` is sent for `smart` and `quoted` only: the ladder step whose results were shown, or `none` when nothing was found. `match`, `forms`, `exclude` and `ops` are sent for `manual` only.

### Task times (Q26)

Counted on the device, sent once per task as one `task_time`, bucketed. Taps are taps on the app's own controls between start and finish (keyboard keys are not taps).

| `task` | §2 | Start | Finish (`outcome` `done`) | `abandoned` |
|---|---|---|---|---|
| `tilawa` | 1 | a visit starts on الذكر | the Reader opens at the تلاوة page | not sent (a visit is not an intention) |
| `find_verse` | 2 | the search field is focused | a result is opened from a `smart` search at `step` `as_written`, a `quoted` search, or a `manual` search | a query was settled and search was left with no result opened, and the last query was not counted as `open_ayah` or `find_words` |
| `open_ayah` | 3 | the search field is focused | a result of `kind` `reference` is opened | as above, when the last query was a `reference` |
| `find_words` | 8 | the search field is focused | a result is opened from a `smart` search with 2 or more `terms` at a wider `step` (`all_words`, `all_forms`, `root`, `near`) | as above, when the last query was `smart` with 2 or more `terms` and its `step` was wider than `as_written` or `none` |
| `save_ayah` | 6 | «احفظ» is tapped in the AyahSheet | the tick saves (`save_add`) | the picker is closed without saving |

A visit starts at launch or on returning after 30 minutes or more (docs/specs/screens.md §1). Task 9 (join the live comments) has no `task_time`: its path is two fixed taps (المجتمع, then «ادخل البث»), and leaving البثوث cannot be told apart from browsing it; Q29 measures it. Task success rates "without help" come from the quarterly usability rounds, not from these events.

### The ease prompt (Q27)

One question, «كم كان هذا سهلًا؟» 1–7, shown after a `done` task from the table above, at most once a month per device (the limit is kept on the device), always dismissible with no follow-up. Dismissing sends `score` `skip`. It never asks for text; written opinions stay in «أرسل ملاحظة» (Firestore).

## Zero-result searches

The words of a Quran search that found nothing are the clearest sign of what readers look for and cannot find (ADR 0020 §3). With the v8 ladder, "nothing" means **the whole ladder found nothing**: as written, all words, all forms, root, and near spelling (docs/specs/search-rules.md §5). They are sent **only** when all of these hold:

- Consent is on (rule 1); turning it off deletes anything not yet sent.
- The settled `search` has `kind` `smart` and `step` `none`, and the query **run as complete** (every word treated as finished, so the partial last word of live typing is not a reason) also finds nothing at steps 1 to 5. If near spelling corrected a word and found something, nothing is sent.
- **Not** `quoted`: a quoted query is never widened, so a zero only says the exact phrase is absent; the smart ladder may well find it. **Not** `manual`: the reader set the limits (range, exclusions, forms, «طابق التشكيل»), so a zero reflects the settings, and the normalised form erases the tashkeel that «طابق التشكيل» compares. **Not** `reference` or `surah`: references and names, counts are enough.
- The raw query has no digit (Arabic-Indic or Latin), no Latin letter and no `@`. If it has any, **nothing** is sent (we do not strip and send the rest), so phone numbers, emails and handles never leave the device.
- After the app's normalisation (search-rules §2, the same as search) it is 2 to 50 characters of Arabic letters and spaces.
- The same normalised query is sent at most once per device per day.

`kind` therefore always carries `smart`. It is kept so the server record's shape does not change and stays self-describing if another kind is ever allowed (a plan change). With near spelling in the ladder, zeros will mostly be words not in the Quran, misspelt words under 4 letters, and words that each exist but never meet in one ayah; the monthly review reads them with that in mind. If `search.morphology` is off (SEARCH-ENGINE §1), "the ladder" is the ladder as shipped.

**What protects it.** `search_zero` is **not a Firebase Analytics event**, because Analytics attaches an app-instance id to every event, which would be the install link ADR 0020 forbids. It goes through the same `Analytics` wrapper and consent gate to a separate sink: **a callable Cloud Function** (owner, 2026-11-28) that stores a record no client can read, list or change, holding exactly `query`, `kind` and the month (`2026-12`), with no auth uid, installation id, device data, timestamp finer than the month, or request log of the payload. It cannot be joined to `search` events or to anyone. The function also limits the rate and drops repeats on the server, and logs nothing of the payload. Records are deleted after **6 months** (owner, 2026-11-28); the analyst reads them only in aggregate (the monthly review lists queries with their counts) and never copies them into issues or docs with anything that could identify the person who typed them.

## Remote settings (Firebase Remote Config)

ADR 0020 §1. The app **only downloads** a small settings file; it sends nothing about the user, and it sets no user property for the active settings. Defaults are bundled, so the app works offline and before the first fetch, and keeps the last fetched file when offline.

What it may switch, and nothing else without a plan change:

- the order of the الذكر items, and showing or hiding each card;
- each section tile (ادرس، الضياء، الفرقان) shown or hidden;
- each المجتمع segment (البثوث، النقاش، الفيديوهات، المشرفون) shown or hidden, and the default segment;
- the UX-STRATEGY §3 variants (v8): the AyahSheet order, search results (Mushaf order with surah chips; grouped by surah always; or «الأقرب أولًا» first), the المجتمع default (البثوث, or النقاش when no live is on today), and the search placement.

Rules:

- **Everyone gets the same settings at the same time.** Conditions may use only app version and platform; never percentages, random percentiles, Analytics audiences or user properties.
- **Effects are read before and after a change**, by date, from the change log below. `position` on `dhikr_card_open` and `ayah_action` records the order the person actually saw, so a reorder is readable without knowing which file was active. That is why no `config` user property is needed.
- Remote Config fetches carry the Firebase installation ID as Firebase requires; we never read, store or export it.
- **The fetch may happen before consent** (owner, 2026-11-28), like the update check, so everyone gets the same layout from the first launch. «ما نجمعه» says so in one line: the app downloads its layout settings and sends nothing about you.

| Date | Setting | From → to | Question it tests |
|---|---|---|---|
| (none yet) | | | |

## No A/B tests

There are no experiments: no random install id, no 50/50 assignment, no Firebase A/B Testing, no percentage conditions in Remote Config (ADR 0020 §4). A §3 variant is tried by switching it for everyone and comparing periods. A later ADR can revisit this at about 1,000 users a week.

## User properties (no identity)

| Property | Values |
|---|---|
| `theme` | light, dark, system |
| `signed_in` | yes, no |
| `staff` | yes, no (never which role); lets staff use be excluded from community numbers |
| `location_source` | gps, city, none |

## Parameter values

Any value not listed here is a plan change.

| Parameter | Events | Values |
|---|---|---|
| `screen_name` | `screen_view` | `dhikr` (A1), `moon` (A2), `study` (A3 موضوعات), `door` (A4 a topic), `door_all`, `hikma`, `diyaa` (A5), `station` (A6), `live` (B1 البثوث), `live_room` (B2, and its ended state B3), `live_details` (B4), `community_discussion` (B5 النقاش), `post` (B6), `compose` (B7), `verse_picker` (B8), `videos` (B9), `video`, `moderators` (B10), `profile` (D3 ملفي, or a member's profile), `grades` (D4), `quran` (C1), `mushaf` and `hizb` (C2, C3), `tilawa_done` (C8), `search` (C4, C5, C6), `collections` (D5), `collection` (D6), `settings` (D1), `tilawa_settings` (D2), `reciter`, `offline_audio`, `appearance`, `notifications`, `location`, `city_picker`, `about`, `what_we_collect`, `feedback`, `sources`, `update`, `onboarding` (F1), `admin` (every moderator screen, H1–H13), `word_study`, `ayah_study`, `surah_overview`. Sheets (AyahSheet, C7, B11) are not screen views; they have their own events |
| `tab` | `tab_open` | dhikr, community, quran, settings |
| `card` | `dhikr_card_open` | search, tilawa, week, moon, tadhkira_door, tadhkira_mushaf, tile_study, tile_diyaa, tile_furqan |
| `position` | `dhikr_card_open`, `ayah_action` | 1–9, the place on screen as shown, counted from the top or the start |
| `page`, `last_page` | `mushaf_page`, `reading_end` | 1–604 |
| `pages` | `reading_end` | pages read in that reading, an integer |
| `surface` | `reading_end` | mushaf, hizb (the «تلاوة» reading) |
| `minutes_bucket` | `reading_end` | 0-1, 1-5, 5-15, 15+ |
| `hizb` | `hizb_open`, `hizb_finish`, `hizb_next` | 1–60 |
| `mode` | `audio_play` | ayah, from_here, hizb, surah (index row play), collection |
| `mode` | `theme_set` | light, dark, system |
| `reciter` | `audio_play` | the reciter's code (ali_jaber) |
| `surah` | `audio_download` | 1–114 |
| `kind` | `audio_error` | network, source, timing, storage, other |
| `door_id` | `door_open` | the door ids in `abwab-4.json` |
| `station` | `station_open` | 1–11 |
| `kind` | `search`, `search_open_result`, `search_zero` | reference, surah, quoted, smart, manual (see "When a search is counted"); `search_zero` only smart |
| `step` | `search`, `search_open_result` | as_written (1 العبارة كما كتبتها), all_words (2 الكلمات معًا), all_forms (3 بكل صيغها), root (4 بالجذر), near (5 أقرب نتيجة), none (nothing found; `search` only). Only for `kind` smart and quoted |
| `step` | `search_step_chip` | as_written, all_words, all_forms, root (the step moved to) |
| `direction` | `search_step_chip` | narrower, wider |
| `results_bucket` | `search`, `search_step_chip` | 0, 1-10, 11-100, 100+ (ayahs) |
| `terms` | `search` | 1, 2, 3+ (words used after normalisation, at most 10) |
| `typing` | `search` | yes (settled from live results), no (search key or «اعرض n آية») |
| `scoped` | `search` | yes, no (a range set: the C4 range control or C7 «أين») |
| `match` | `search`, manual only | phrase, all, any (C7 الكلمات) |
| `forms` | `search`, manual only | as_written, all_forms, root (C7 صيغ الكلمة), tashkeel («طابق التشكيل» on, which overrides the forms) |
| `exclude`, `ops` | `search`, manual only | yes, no (words excluded in C7 «استبعد»; the expert syntax typed: + \| أو - بدون جذر:) |
| `from` | `search` | dhikr, quran, widget, link, verse_picker |
| `rank` | `search_open_result` | 1, 2-5, 6+ |
| `query` | `search_zero` only | the normalised words, 2–50 Arabic letters and spaces |
| `kind` | `save_add`, `save_remove` | ayah, quote |
| `from` | `save_add` | ayah_sheet, panel, word, search_results |
| `in_other` | `save_add` | yes, no |
| `count` | `collection_create` | 1, 2-5, 6+ (collections held) |
| `count` | `verse_picker_add` | 1, 2-5, 6+ (verses and ranges added; a range counts as one) |
| `via` | `verse_picker_add` | search («بالبحث»), number («بالسورة والرقم») |
| `range` | `verse_picker_add` | yes, no (a «مقطع: من … إلى …» range was added) |
| `target` | `collection_share` | text, community |
| `type` | `compose_start`, `compose_submit`, `compose_cancel` | question, verse (شارك آية), reflection (تأمّل), answer, comment (a reply in a thread) |
| `from` | `compose_start` | fab, ayah_sheet, live (B3 «اسأله في النقاش» or B4 «اكتب سؤالك»), collection, thread, widget |
| `step` | `compose_cancel` | type, title, verse, questions (sub-questions), text, send (the last part touched) |
| `show_id`, `video_id` | `live_open_tiktok`, `remind_toggle`, `video_play` | ids of shows and videos in Firestore. Never on `live_room_open` or `live_comment_send` (owner, 2026-12-02: a live's audience says something about who joined; per-live numbers come from the server's counters) |
| `on` | `remind_toggle`, `notification_setting`, `reminder_set` | yes, no |
| `from` | `live_room_open`, `live_open_tiktok`, `remind_toggle` | banner (B1 LiveNowCard), list (a LiveRow on B1), details (B4), room (B2, «شاهد البث على تيك توك»), ended (B3, the next live's «ذكّرني»), notification, widget |
| `with_verse` | `moderator_message_send`, `live_comment_send` | yes, no (a verse or VerseChip attached) |
| `category` | `notification_open`, `notification_setting` | reminder_morning, reminder_evening, live_reminder, live_now, answers, moderator_replies, new_posts, update, announcement («الإعلانات», off by default), playback (one code per channel or push category) |
| `source` | `location_source` | gps, city, none |
| `which` | `reminder_set` | morning («قبل طلوع الشمس»), evening («قبل الغروب») |
| `version` | `update_seen`, `update_open` | the app's version name |
| `tool` | `study_open`, `study_follow` | panel, word, related_phrase, related_root, overview |
| `from` | `study_open` | ayah_sheet, mushaf, search, collection, panel, index |
| `target` | `study_follow` | mushaf, door |
| `from` | `ayah_sheet_open` | mushaf, hizb, search, door, station, collection, community, dhikr |
| `action` | `ayah_action` | listen, from_here, save, share, copy, ask («اسأل عنها في المجتمع»), door («في موضوعين: …») |
| `action` | `media_control` | play, pause, next, previous, repeat, speed, stop |
| `source` | `media_control` | app (the mini player or any in-app control), notification, lock_screen (a media control while the device is locked), headset (any media button: headset, car, Bluetooth), widget |
| `option`, `value` | `player_option` | `scope`: surah, hizb, quarter, ayah, off; `sleep`: 15, 30, 60, end (end of the current scope), off. New timer choices are a plan change |
| `widget` | `widget_open` | quran (E1, the القرآن widget), tilawa, moon, tadhkira, community |
| `link` | `widget_open` | search, page, moon, ayah, community, compose |
| `kind` | `moderator_message_send` | question, report, suggestion |
| `reason` | `sign_in_prompt`, `sign_in_result` | ask, answer, send, comment (a live comment), helpful («مفيد»), moderators, settings |
| `result` | `sign_in_result` | done, cancel, error |
| `task` | `task_time`, `ease_answer` | tilawa, find_verse, open_ayah, find_words, save_ayah |
| `seconds` | `task_time` | 0-5, 5-10, 10-30, 30-60, 60+ |
| `taps` | `task_time` | 1, 2, 3, 4-5, 6+ |
| `outcome` | `task_time` | done, abandoned |
| `score` | `ease_answer` | 1, 2, 3, 4, 5, 6, 7, skip |

## v8's event list, mapped (UX-STRATEGY §4)

| v8 name | In this plan |
|---|---|
| `search_submitted` | `search`, once per settled query; the query length is not sent (no question needs it; `terms` covers phrase length) |
| `search_result_opened` | `search_open_result` |
| `search_options_opened` | `search_options_open` |
| `search_step` | the `search` parameter `step` |
| `search_step_chip_tapped` | `search_step_chip` |
| `search_manual_used` | `search` with `kind` `manual` (and `match`, `forms`, `exclude`, `ops`) |
| `live_room_opened` | `live_room_open` |
| `live_comment_sent` | `live_comment_send`, without `show_id` |
| `answer_marked_best`, `helpful_tapped` | not events: Firestore aggregates (Q30, rule 8) |
| `verse_picker_used` | `verse_picker_add` (`count` bucketed) |
| `ayah_sheet_opened`, `ayah_action` | `ayah_sheet_open`, `ayah_action` |
| `player_action` | `media_control` with `source` `app`; starting a new recitation is `audio_play` |
| `tab_opened`, `dhikr_card_tapped` | `tab_open`, `dhikr_card_open` |
| `section_opened` | `screen_view` |
| `tilawa_page_read`, `tilawa_finished` | `mushaf_page` with `reading_end` `surface` `hizb`; `hizb_finish` |
| `tilawa_reminder_opened`, `notification_opened` | `notification_open` |
| `widget_tapped` | `widget_open` |
| `media_control` | `media_control` |
| `moderator_message_sent` | `moderator_message_send` |
| `sign_in_prompt_shown`, `sign_in_completed` | `sign_in_prompt`, `sign_in_result` |
| `live_reminder_set`, `live_opened`, `video_played` | `remind_toggle`, `live_open_tiktok`, `video_play` |
| `collection_saved` | `save_add` |
| `post_started`, `post_sent` | `compose_start`, `compose_submit` |
| `task_time` | `task_time` (tasks 1, 2, 3, 6 and 8) |
| A/B assignment | not adopted (ADR 0020) |

## Where each event is sent

| Code point | Events |
|---|---|
| Navigation layer (every destination change) | `screen_view` |
| TabBar | `tab_open` |
| الذكر (A1) items and tiles | `dhikr_card_open` |
| Reader (C2, C3), Mushaf and تلاوة | `mushaf_page`, `reading_end`, `hizb_open`, `hizb_finish` and `hizb_next` (C8) |
| AyahSheet, wherever it opens | `ayah_sheet_open`, `ayah_action` |
| Player service (Media3 session; iOS remote commands) | `audio_play`, `audio_error`, `media_control` (all sources), `player_option` |
| Offline audio | `audio_download` |
| Search (C4–C7; the same search in B8) | `search`, `search_open_result`, `search_step_chip`, `search_options_open`, `search_zero` (separate sink) |
| Collections (D5, D6) and the save picker | `save_add`, `save_remove`, `collection_create`, `collection_share`, `note_add` |
| Topics (A3, A4), الضياء (A5, A6) | `door_open`, `station_open`, `journey_finish` |
| البثوث: B1, live room B2/B3, details B4 | `live_room_open`, `live_comment_send`, `live_open_tiktok`, `remind_toggle` |
| النقاش and posting: B6, Compose B7, VersePicker B8 | `compose_*`, `verse_picker_add` |
| B9, B10, B11 | `video_play`, `moderator_message_send`, `sign_in_prompt`, `sign_in_result` |
| Widgets (Glance, WidgetKit) on opening a deep link | `widget_open` |
| Notification tap handling; Settings الإشعارات | `notification_open`, `notification_setting` |
| Settings and onboarding | `theme_set`, `location_source`, `reminder_set`, user properties |
| Update check | `update_seen`, `update_open` |
| Task timer (one small on-device tracker) and the ease prompt | `task_time`, `ease_answer` |
| Quote placement at runtime | `content_mismatch` |
| Study engine screens (entry points pending) | `study_open`, `study_follow` |
| الإدارة (H1–H13) | `screen_view` `admin` only |

The wrapper's allow-list and its test must include every event, parameter and value above; `search_zero` must be refused by the Firebase Analytics sink.

## What we deliberately do not collect

- Verse text, verse keys (surah:ayah), the word, root or lemma searched or studied, the forms the ladder matched, and which verse a sheet, study tool or picker was opened on or added.
- Search queries, **except** the normalised words of zero-result searches under the conditions above, which are unlinked to any user or install.
- Post, reply, live-comment, moderator-message, note and feedback text; collection names; the number of verses or notes a person holds.
- **Which live a person commented in**: `live_comment_send` carries no `show_id`, and the analyst never sequences a person's comments against their `live_room_open` events. Live comment texts are deleted by the server when the live ends (ADR 0022) and never reach Analytics.
- Who marked «مفيد», whose answer was chosen best, points and grades per person.
- Names, emails, account, Auth, Google or installation IDs, who wrote a post or whose profile was opened.
- Any moderator action, and which moderator screen (H2–H13) was opened: moderators are a handful of identifiable people; their work is counted from the audit log in aggregate.
- Exact location, contacts, the advertising ID.
- Which audience filter a person picks (owner, 2026-11-28); interest by audience is read from `show_id`, joined to the show's data in the analysis only.
- وقتي مع القرآن, the WeekStrip's days, any "days in a row".
- Anything for experiments: no random install id, no variant assignment.

## Not measured (no question yet)

Reordering collections, recent searches, the surah chips above search results, «الأقرب أولًا», «+ كلمة», «إعادة ضبط», «هل تقصد» beyond the `near` step, P6 recent pages, the تذكرة swipe, post search and the النقاش filters (الأحدث / بلا جواب / أسئلتي), «أتابعه», sub-question tags on answers, comments blocked by slow mode or a mute, which widgets are installed but never tapped, the reading amount in D2 (the unit stays the hizb, ADR 0018). Add a question first if one is needed.

**Codes kept with no v8 screen** (keep the plan honest; remove if still unused at the next revision): `screen_name` `hikma`, `word_study`, `ayah_study`, `surah_overview`; `save_add` `from` `panel` and `word`; `study_open` `from` `ayah_sheet` and `mushaf`.

## Changes from v1

No call sites exist yet outside `core/analytics`, so renames cost only the wrapper and its tests. Removed names are written below without code formatting on purpose: `TrackingPlanTest` only checks that coded names appear in backticks, so a removed name in backticks would let stale code pass.

**Kept unchanged (name, parameters and values):** `screen_view` (codes changed, below), `mushaf_page`, `reading_end`, `hizb_open`, `hizb_finish`, `hizb_next`, `audio_play`, `audio_download`, `audio_error`, `door_open`, `station_open`, `journey_finish`, `save_add`, `save_remove`, `collection_create`, `collection_share`, `note_add`, `compose_submit`, `video_play`, `notification_open`, `notification_setting`, `theme_set`, `location_source`, `reminder_set`, `update_seen`, `update_open`, `content_mismatch`, `study_open`, `study_follow`, `tab_open`, `dhikr_card_open`, `ayah_sheet_open`, `ayah_action`, `media_control`, `player_option`, `search_options_open`, `moderator_message_send`, `ease_answer` (new `task` value only); user properties unchanged.

**Removed:**
- spelling_form_open (rank, form_count): the «حسب الرسم» panel is gone (ADR 0022). Delete `SpellingFormOpen` and `FormCountBucket`. `RankBucket` stays for `search_open_result`.
- The form_count parameter, with it.
- `screen_name` value admin_inbox: every H screen now sends `admin`.
- `screen_name` value my_time: no v8 screen (owner, 2026-12-02); the week on الذكر stays on the device and is never sent.
- show_id on live_room_open (owner, 2026-12-02): per-live numbers come from the server's counters.
- Q23 retired; Q28 replaces it.

**Changed values:**
- `search`, `search_open_result`, `search_zero` `kind` (`SearchKind`): surah, jump, letters, whole_word, phrase, root, lemma, exact, mixed become `reference`, `surah`, `quoted`, `smart`, `manual`. jump maps to `reference`; root, lemma, exact, phrase and mixed are now manual options or ladder steps.
- `search_zero` `kind`: only `smart` (was letters, whole_word, phrase). `SearchZero.of` must also require that the complete query found nothing at steps 1–5 (see "Zero-result searches").
- `search` `forms`: repurposed. Was yes/no "spelling forms shown"; now the C7 forms option, sent for manual only: `as_written`, `all_forms`, `root`, `tashkeel`. Make it an enum.
- `search` `ops`: same name and values (yes, no), new meaning: the expert syntax was typed; manual only.
- `search` `from`: added `verse_picker`.
- `widget_open` `widget`: quick_bar becomes `quran`.
- `compose_cancel` `step`: added `title`, `questions`.
- `live_open_tiktok` / `remind_toggle` `from` (`LiveFrom`): added `room`, `ended`; `banner` now means B1's LiveNowCard.
- `sign_in_prompt` / `sign_in_result` `reason`: added `comment`, `helpful`.
- `task_time` / `ease_answer` `task`: added `find_words` (task 8). `find_verse` and `open_ayah` finish on the new `kind` values.
- `screen_view` `screen_name`: added `live_room`, `grades`; removed admin_inbox; `live` now means B1 البثوث (v7: B2), `live_details` B4, `profile` includes D3 ملفي. Screen letters updated to v8 codes.

**Added parameters to existing events:**
- `search`: `step`, `typing`, `match`, `exclude`.
- `search_open_result`: `step`.

**Added events:**
- `search_step_chip` (`step`, `direction`, `results_bucket`)
- `live_room_open` (`from`)
- `live_comment_send` (`with_verse`)
- `verse_picker_add` (`count`, `via`, `range`)

**Not added (v8 names answered elsewhere):** answer_marked_best and helpful_tapped (Firestore, Q30); search_manual_used and search_step (parameters of `search`).

**Owner decisions (2026-12-02):** `live_room_open` carries no show_id; zero-result words come only from `smart` searches; task 9 has no `task_time`; my_time is removed.

**Added sections:** "When a search is counted", rule 8 (Analytics for paths, Firestore for outcomes), Q28–Q32, v8 mapping (replaces the v7 mapping), codes kept with no v8 screen.
