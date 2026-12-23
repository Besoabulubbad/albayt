# Tracking plan

What «البيت» collects about its use, and how that becomes decisions (ADR [0008](../adr/0008-analytics-and-crash-reporting.md), [0020](../adr/0020-analytics-v7.md), [0039](../adr/0039-usage-data-v10.md)). It exists so the app can be improved from what people do, without waiting for a report or a review. **Every event the app sends is listed here, and each answers a question below. No question, no event.** What Firebase adds by itself is listed too. Owned by the analysis agent (`.claude/agents/analytics-analyst.md`); changed only through a reviewed PR.

- **Status:** v3, 2026-12-23, for design v10 (ADR [0036](../adr/0036-design-v10-final.md)). It replaces v2 (design v8); "Changes from v2" is at the end.

## What we want to know

For every place and every feature, four things:

| | The question | How it is measured |
|---|---|---|
| **Used** | Do people open it? | **Reach:** of the counted people who used the app in a week, the share who opened it |
| **Easy to find** | Do people get to it, and through which door? | Reach, read together with the door people came through (`from`). A feature most people reach only through search, or only by going back, has no door of its own |
| **Useful** | Do they come back to it, and does it do its job? | **Return:** of the people who used it in a week, the share who use it again in the next four. **Success:** of those who start its task, the share who finish |
| **In the way** | Where do people stop or fail? | Dead ends (`screen_state`), refused permissions, tasks started and not finished, searches that find nothing, crashes |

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
- **Who is counted:** only people who turned the switch on, and nobody who holds a role. They are not everyone and not typical, so we read shares and changes, never totals.
- **A part that can be closed** (ADR 0040) is read among the counted people for whom it is open (`open_study`, `open_diyaa`, `open_furqan`), not among everyone. While it is open for fewer than 30 of them its line is blank. Taps on a closed part (`locked_tap`) say how much it is wanted before it opens.
- **One change at a time.** A change made because of a number is checked against the same number once it can be read again. There are no A/B tests.

### The switch decides how much this plan can tell us

The switch is four screens from the main page (حسابي، الإعدادات، ما نحفظه عنك) and off, and nothing asks about it.

- **Few will be counted.** If one person in a hundred turns it on, a hundred counted people a week needs ten thousand people using the app each week.
- **Those counted are not typical.** They found the deepest page of the app, so they find other things more easily than most.
- **قُرآن would be dark.** Reading, searching and studying use no service, so nothing but the switch tells us how they are used.
- **So, as designed, this plan cannot be counted on,** and a switch that nobody sees does not tell people anything either. What would change it is the owner's to decide ([design-requests.md](../design-requests.md), round 2): one quiet line, shown once, that points to the switch.
- **Every month the review says how many people the numbers speak for,** beside the stores' count of active phones, so nobody reads a handful as everyone.

## The rhythm

| When | What | Where it is written |
|---|---|---|
| Two weeks after a release | The changed feature's reach and success, against the two weeks before | The release's PR |
| Every month | The whole scoreboard, with return where five weeks have passed; the three worst dead ends; at most three changes to make; what to stop measuring | `docs/analytics/reviews/YYYY-MM.md`, by the analysis agent |
| Every three months | Is each event still answering a question someone acts on? Events that are not are removed | A PR on this page |

In the free tier the exported tables are kept for about two months, so each monthly review saves its totals in the repository. A review holds numbers only: never the words of a search.

## Rules for every event

1. **The switch first.** Nothing is sent until the person turns on «ساعدنا بتحسين البيت» (A9, under «ما نحفظه عنك»). It is off for everyone at the start, it covers usage counts and crash reports together, and turning it off stops collection at once and drops anything waiting. We do not count who leaves it off.
2. **No identity.** No user ID, even when signed in. No name, sign-in, account id or advertising ID, and no install id of our own. Firebase gives each install a random number of its own, which is how one phone's events are told from another's; we never read it, store it or join it to an account.
3. **Nothing about what is read or heard.** No surah, ayah, page, juz, hizb, word or root, in any event. How long is sent only as a bucket.
4. **No place from us.** We never send the city, the coordinates or the time zone. What Firebase itself derives is said below.
5. **No free text, with one exception.** Chat messages, notes, names, feedback and searches are never sent. The exception is the words of a search that found nothing, under "Searches that find nothing".
6. **People who hold a role are never counted.** An owner, a moderator and a reciter are few and known, so their events would point at a person. The app sends nothing for them, whatever their switch says, and no event names a role or another person.
7. **Never joined.** Usage events are never matched with the service's records, by time or by any other means.
8. **Names** are `snake_case`, at most 40 characters, and never a name Firebase keeps for itself. Parameters and their values come only from "Parameter values"; values are short codes or buckets.
9. **Screen views** are sent by the navigation layer as `screen_view` with the screen's code, never automatically and never with the screen's arguments.
10. **Measure without nudging.** Nothing here builds streaks, goals or reminders.
11. **The device for paths, the service for totals.** What the service already knows as a total is read from the service, with no phone behind it, and is not sent again from the phone.
12. **Crash reports carry no content.** No key, log line or message in a crash report may hold a position in the Quran, a search, a name or a message.

## What Firebase adds by itself

The app sends only the events of this page. Firebase Analytics adds these on its own once the switch is on, and they are part of what is collected:

- **Its own events:** `first_open`, `session_start`, `user_engagement` (the time a screen stayed open), `app_update`, `os_update`, `app_remove` (Android), `app_clear_data`, and `app_exception` with the crash reports.
- **The install's random number** (rule 2). Every reach and return figure rests on it.
- **About the phone:** whether it is a phone or a tablet, its system and that system's main version, the app's version and the phone's language. Firebase's "granular location and device data" is turned off for every region, so the phone's make and model are not kept.
- **A rough place, which we did not ask for:** the country and the region within it, taken from the connection, and how far the phone's clock is from world time. With that setting off the city is not kept. Firebase has no setting that stops the country.

The switch's words say «لا موقع». A country and a region are not a person's place, but they are not nothing, so the words are put to the owner and the designer ([design-requests.md](../design-requests.md), round 2). Counting on our own service, once it is hosted, would keep no place at all.

## Questions and the events that answer them

| # | Question | Events (parameters) |
|---|---|---|
| Q1 | Which places and screens are opened, by how many, and for how long? | `screen_view` (`screen_name`, `from`); time on a screen comes from `user_engagement` |
| Q2 | Through which door do people reach each screen, which doors are never used, and are the locked places wanted? | `screen_view` `from`; `index_tab` (`tab`); `widget_open` (`widget`, `link`); `shortcut_open` (`shortcut`); `notification_tap` (`category`); `locked_tap` (`place`) |
| Q3 | Do people find what they search for? | `search` (`kind`, `step`, `results_bucket`, `from`), once per finished query, never per key; `search_open_result` (`kind`, `rank`); `search_option` (`option`); `search_zero` (below) |
| Q4 | Is the ayah bar understood: which actions are used, and how often is an ayah selected and nothing done? | `ayah_select` (`count`); `ayah_action` (`action`) |
| Q5 | Which parts of «دراسة» are used, and does it lead anywhere? | Opening it is a `screen_view` of the study screen; `study_tab` (`tab`); `study_follow` (`target`) |
| Q6 | Do people keep things, and come back to them? | `bookmark_set` (`on`); `note_save` (`new`); `collection_create` (`count`); `collection_add` (`from`); `shelf_filter` (`filter`); `shelf_open_item` (`kind`) |
| Q7 | Is listening in the Mushaf used, how is it controlled, and does it fail? | `audio_play` (`mode`); `audio_stop` (`minutes_bucket`, `reason`); `media_control` (`action`, `source`); `audio_error` (`kind`); `download` (`what`, `result`) |
| Q8 | Is the radio used, from where, and for how long? | `radio_play` (`from`); `radio_stop` (`minutes_bucket`, `reason`); `station_change`; `radio_open_surah` |
| Q9 | Do people enter lives, by joining or by listening only, and how long do they stay? | `live_remind` (`on`); `live_join` (`mode`); `live_leave` (`minutes_bucket`, `reason`) |
| Q10 | Do listeners take part? | `wheel_browse`; `wheel_return` (`how`); `ask_open`; `question_send`; `question_undo`; `hand` (`action`); `chat_open`; `chat_send`; `message_menu` (`action`) |
| Q11 | Does asking for an account or a permission lose people? | `sign_in_prompt` (`reason`); `sign_in_result` (`result`, `provider`); `permission_answer` (`permission`, `step`, `answer`) |
| Q12 | Which settings do people change? | `setting_change` (`setting`, `value`); `moon_city` (`how`) |
| Q13 | Where do people meet a dead end? | `screen_state` (`screen_name`, `state`), once per visit |
| Q14 | What breaks? | Crash reports, under the same switch (`app_exception`) |
| Q15 | Who leaves? | `app_remove` |

### When a search is counted (Q3)

A `search` is sent once, when the person is done with a query: they press the search key, press «اعرض n آية», open a result, or leave the search with words still in the field. Never on a timer, so a word half typed is not counted as a search that failed.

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

## Searches that find nothing

The words of a search that found nothing are the clearest sign of what people look for and cannot find. They are the one piece of text this plan allows, and the switch's own words name them.

- Sent only when the whole search found nothing: as written, all the words, every form, the root and the near spellings.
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
| `screen_name` | `screen_view`, `screen_state` | `main`, `moon`, `index`, `search`, `advanced_search`, `reader`, `study`, `similar_verses`, `reading_settings`, `downloads`, `collections`, `collection`, `dhikr`, `radio`, `stations`, `radio_settings`, `live`, `live_people`, `live_ended`, `account`, `my_questions`, `settings`, `sign_in`, `feedback`, `rules`, `about`, `sources`, `what_we_keep`, `blocked` |
| `from` | `screen_view` | any `screen_name` (the screen that led here), or `launch`, `notification`, `widget`, `shortcut`, `link`, `dock`, `back` |
| `from` | `search` | `index`, `reader`, `shelf`, `widget`, `shortcut` |
| `from` | `radio_play` | `dhikr`, `radio`, `dock`, `widget`, `shortcut`, `notification` |
| `from` | `collection_add` | `saved_line`, `shelf` |
| `tab` | `index_tab` | `surah`, `juz`, `shelf` |
| `tab` | `study_tab` | `words`, `similar`, `notes` |
| `kind` | `search`, `search_open_result` | `text`, `reference`, `surah`, `advanced` |
| `kind` | `shelf_open_item` | `bookmark`, `note`, `collection` |
| `kind` | `audio_error` | `network`, `source`, `timing`, `storage`, `other` |
| `step` | `search` | `as_written`, `all_words`, `all_forms`, `root`, `near`, `none` |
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
| `setting` | `setting_change` | `tap_opens`, `page_colour`, `listen_until`, `sleep_timer`, `keep_screen_on`, `hide_bars`, `theme`, `text_size`, `notify_live`, `notify_question`, `notify_news`, `radio_stop_on_live`, `radio_data_saver`, `radio_autoplay`, `radio_lock_screen` |
| `value` | `setting_change` | `on`, `off`, or the choice's code: `tools`, `study`; `app`, `light`, `dark`, `system`; `surah_end`, `hizb_end`, `quarter_end`, `chosen_ayah`; `15`, `30`, `60`; `100`, `115`, `130`, `150`, `175`, `200` |
| `category` | `notification_tap` | `live_now`, `live_reminder`, `question_shown`, `news` |
| `widget` | `widget_open` | `quran`, `radio`, `moon` |
| `link` | `widget_open` | `search`, `index`, `juz`, `shelf`, `surah`, `play`, `moon` |
| `shortcut` | `shortcut_open` | `search`, `index`, `radio` |
| `place` | `locked_tap` | `diyaa`, `furqan`, `study` |
| `permission` | `permission_answer` | `notifications`, `microphone` |
| `answer` | `permission_answer` | `allow`, `not_now`, `denied` |
| `state` | `screen_state` | `error`, `offline`, `empty` |
| `query` | `search_zero` | the normalised words, 2 to 50 Arabic letters and spaces |

The screens only a moderator, a reciter or an owner sees have no `screen_name`: nothing is sent from them (rule 6).

## User properties

| Property | Values | Why |
|---|---|---|
| `theme` | light, dark, system | Which theme the screenshots must serve first |
| `text_scale` | normal, large, largest | How many people read at large text |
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
- Nothing is sent before the switch is on, or for a person who holds a role; turning the switch off stops it (unit tests, and a check of the phone's network before release).
- No parameter is named after a reading position, a place, a role or another person, and no event uses a name Firebase keeps for itself (unit tests).
- Every screen a reader, a listener or a member can open has a `screen_name`, or the build fails, so no screen is left unmeasured by accident (a unit test, added with the new navigation in stage 1).
- Before each release the new events are watched arriving in Firebase's debug view, and the PR says so.

**In Firebase's own settings:** data sharing, Google signals and ads personalisation are off; no advertising ID is collected; granular location and device data are off for every region; data is kept 14 months.

## Not used

- **Remote settings.** Design v10 has no layout to switch from afar, so Remote Config is not used.
- **The ease question** («كم كان هذا سهلًا؟»). Design v10 asks nothing in a pop-up.
- **A/B tests.** As before (ADR 0020).

## Changes from v2

- Rewritten for design v10: the tabs, the doors, الضياء, the hizb, the community and the admin suite have no events.
- **Rule 3 is stricter:** v2 allowed the page, the hizb and the surah; v3 sends nothing about what is read, not even how many pages. `mushaf_page`, `reading_end`, `hizb_open`, `hizb_finish`, `hizb_next`, `door_open`, `station_open` are gone.
- **Rule 6 is new:** people who hold a role are never counted, and there is no `staff` property.
- **Rule 7 is new:** usage events are never joined to the service's records. A question's subject and a message to the team are counted by the service, not by the phone.
- **Consent is a switch,** off by default, in «ما نحفظه عنك». The first-launch question is gone.
- `screen_view` carries `from`, so the door to each screen can be read.
- `notification_open` became `notification_tap`: Firebase keeps the first name for itself.
- New: `screen_state`, `locked_tap`, the listener's events in a live, the radio's events, `permission_answer`, the decision table and the rhythm, and what Firebase adds by itself.
- Removed with their features: Remote Config, the ease question, task timing, every `compose_*`, `save_*`, `tab_open`, `dhikr_card_open`, `update_*` and community event.
