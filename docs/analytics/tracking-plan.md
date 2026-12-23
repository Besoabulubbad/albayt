# Tracking plan

The only list of what «البيت» collects about its use (ADR [0008](../adr/0008-analytics-and-crash-reporting.md), [0020](../adr/0020-analytics-v7.md), [0039](../adr/0039-usage-data-v10.md)). It exists so the app can be improved from what people do, without waiting for a report or a review. **Every event answers a question below. No question, no event.** Owned by the analysis agent (`.claude/agents/analytics-analyst.md`); changed only through a reviewed PR.

- **Status:** v3, 2026-12-23, for design v10 (ADR [0036](../adr/0036-design-v10-final.md)). It replaces v2 (design v8); "Changes from v2" is at the end.

## What we want to know

For every place and every screen, four things:

| | The question | How it is measured |
|---|---|---|
| **Used** | Do people open it? | **Reach:** of the people who used the app in a week, the share who opened it |
| **Easy to find** | Do people who would want it get to it? | Reach among people in their first week; the door they came through (`from`); how many visits passed before the first use |
| **Useful** | Do they come back to it, and does it do its job? | **Return:** of the people who used it in a week, the share who use it again in the next four. **Success:** of those who start its task, the share who finish |
| **In the way** | Where do people stop or fail? | Dead ends (`screen_state`), refused permissions, tasks started and not finished, searches that find nothing, crashes |

## How the numbers become decisions

Each built screen and each feature gets a line on a scoreboard: reach, return, success. The reading is fixed in advance, so a number leads to an action and not to a debate.

| Reach | Return | What it means | What we do |
|---|---|---|---|
| High | High | Found and useful | Keep it, and protect it in any redesign |
| Low | High | Useful to those who find it, but hidden | Move it closer, rename its door, or add a door where people already are |
| High | Low | Found, then not used again | It does not do its job: read its success and its dead ends, and fix that |
| Low | Low | Neither found nor missed | Look once at its dead ends. If they do not explain it, simplify it or remove it |

- **Starting bars:** reach is low under 10% and high from 30%; return is low under 20% and high from 40%. The first month's numbers replace these, once, in a PR.
- **Not enough to read:** a line is left blank when fewer than 100 people with the switch on used the app that week, or fewer than 30 started the task. A blank is not a zero.
- **Who is counted:** only people who turned the switch on. They are not everyone and not typical, so we read shares and changes, never totals.
- **One change at a time.** A change made because of a number is checked against the same number four weeks later. There are no A/B tests.

### The switch decides how much this plan can tell us

The switch is four screens from the main page (حسابي، الإعدادات، ما نحفظه عنك) and off, and nothing asks about it. Most people never open that page, so most people will never be counted.

- **While that is so,** the scoreboard will be blank more often than not, and this plan cannot be relied on alone. Until the numbers are there, decisions lean on "What needs no switch" below.
- **What would change it** is the owner's to decide ([design-requests.md](../design-requests.md)): something quieter than a question that lets a person find the switch, such as one line on the main page that is shown once and can be dismissed. This plan works the same either way; only how many people it speaks for changes.
- **Every month the review says how many people the numbers speak for,** next to the stores' count of active phones, so nobody reads a handful as everyone.

## The rhythm

| When | What | Where it is written |
|---|---|---|
| After each release | The changed feature's line, two weeks before and two weeks after | The release's PR |
| Every month | The whole scoreboard; the three worst dead ends; at most three changes to make; what to stop measuring | `docs/analytics/reviews/YYYY-MM.md`, by the analysis agent |
| Every three months | Is each event still answering a question someone acts on? Events that are not are removed | A PR on this page |

In the free tier the exported tables are kept for about two months, so each monthly review saves its totals in the repository.

## Rules for every event

1. **The switch first.** Nothing is sent until the person turns on «ساعدنا بتحسين البيت» (A9, under «ما نحفظه عنك»). It is off for everyone at the start, it covers usage counts and crash reports together, and turning it off stops collection at once and drops anything waiting. We do not count who leaves it off.
2. **No identity.** No user ID, even when signed in. No name, sign-in, account id, role name or advertising ID, and no install id of our own.
3. **Nothing about what is read or heard.** No surah, ayah, page, juz, hizb, word or root, in any event. How much and how long are sent only as buckets.
4. **No place.** Never the city, the coordinates or the time zone.
5. **No free text, with one exception.** Chat messages, notes, names, feedback and searches are never sent. The exception is the words of a search that found nothing, under "Searches that find nothing".
6. **Nobody else in an event.** A moderator's or a reciter's action never says whom it was about.
7. **Names** are `snake_case`, at most 40 characters. Parameters and their values come only from "Parameter values"; values are short codes or buckets.
8. **Screen views** are sent by the navigation layer as `screen_view` with the screen's code, never automatically and never with the screen's arguments.
9. **Measure without nudging.** Nothing here builds streaks, goals or reminders.
10. **The device for paths, the service for totals.** What the service already knows as a total (how many listened to a live, how many questions an ayah got) is read from the service, with no device behind it, and is not sent again from the phone.

## Questions and the events that answer them

| # | Question | Events (parameters) |
|---|---|---|
| Q1 | Which places and screens are opened, by how many, and for how long? | `screen_view` (`screen_name`, `from`); time on a screen is automatic |
| Q2 | Through which door do people reach each screen, and which doors are never used? | `screen_view` `from`; `index_tab` (`tab`); `widget_open` (`widget`, `link`); `shortcut_open` (`shortcut`); `notification_open` (`category`) |
| Q3 | Do people find what they search for? | `search` (`kind`, `step`, `results_bucket`, `from`), once per settled query, never per key; `search_open_result` (`kind`, `rank`); `search_option` (`option`); `search_zero` (below) |
| Q4 | Is the ayah bar understood: which actions are used, and how often is an ayah selected and nothing done? | `ayah_select` (`count`); `ayah_action` (`action`) |
| Q5 | Is «دراسة» found, and which of its parts are used? | `reader_mode` (`mode`); `study_tab` (`tab`); `study_follow` (`target`) |
| Q6 | Do people keep things, and come back to them? | `bookmark_set` (`on`); `note_save` (`new`); `collection_create` (`count`); `collection_add` (`from`); `shelf_filter` (`filter`); `shelf_open_item` (`kind`) |
| Q7 | Is listening in the Mushaf used, how is it controlled, and does it fail? | `audio_play` (`mode`, `from`); `audio_stop` (`minutes_bucket`, `reason`); `media_control` (`action`, `source`); `audio_error` (`kind`); `download` (`what`, `result`) |
| Q8 | How long do people read in one sitting? | `reading_end` (`minutes_bucket`, `pages_bucket`) |
| Q9 | Is the radio used, from where, and for how long? | `radio_play` (`from`); `radio_stop` (`minutes_bucket`, `reason`); `station_change`; `radio_open_surah` |
| Q10 | Do people enter lives, by joining or by listening only, and how long do they stay? | `live_card` (`action`); `live_join` (`role`, `mode`); `live_leave` (`minutes_bucket`, `reason`) |
| Q11 | Do listeners take part? | `wheel_browse`; `wheel_return` (`how`); `question_send` (`subject`); `question_undo`; `hand` (`action`); `chat_open`; `chat_send`; `message_menu` (`action`) |
| Q12 | Can a reciter start and run a live without trouble? | `live_start` (`portion`, `timing`, `repeat`); `live_check` (`line`, `result`); `live_state_change` (`to`); `ayah_show` (`from`); `tracking_here`; `chat_switch` (`on`); `live_end` (`minutes_bucket`) |
| Q13 | How often must moderators correct the place or act on people? | `mod_action` (`action`) |
| Q14 | Does asking for an account or a permission lose people? | `sign_in_prompt` (`reason`); `sign_in_result` (`result`, `provider`); `permission_answer` (`permission`, `step`, `answer`) |
| Q15 | Which settings do people change? | `setting_change` (`setting`, `value`); `moon_city` (`how`) |
| Q16 | Where do people meet a dead end? | `screen_state` (`screen_name`, `state`), once per visit |
| Q17 | Is «رأيك» used, and for what? | `feedback_send` (`kind`). The text is never sent here |
| Q18 | What breaks? | Crash reports, under the same switch |
| Q19 | Who leaves? | `app_remove` (automatic, Android) |

### When a search is counted (Q3)

A `search` is sent once, when a query settles: the search key, «اعرض n آية», or two seconds without typing. A result opened from it sends `search_open_result`. A query replaced before it settles sends nothing.

### Tasks and their success (Useful)

| Task | Starts | Succeeds |
|---|---|---|
| Find an ayah | `search` | `search_open_result` |
| Act on an ayah | `ayah_select` | `ayah_action` |
| Listen | `audio_play` | `audio_stop` with `minutes_bucket` above `0-1` |
| Study an ayah | `reader_mode` `study`, or `ayah_action` `study` | `study_tab`, `study_follow`, or `note_save` |
| Hear the radio | `radio_play` | `radio_stop` with `minutes_bucket` above `0-1` |
| Follow a live | `live_join` | `live_leave` with `minutes_bucket` `5-15` or more |
| Ask in a live | `live_join` as a member | `question_send` |
| Sign in | `sign_in_prompt` | `sign_in_result` `done` |
| Start a live | `screen_view` `new_live` | `live_start` |

## Searches that find nothing

The words of a search that found nothing are the clearest sign of what people look for and cannot find. They are the one piece of text this plan allows, and the switch's own words name them.

- Sent only when the whole search found nothing: as written, all the words, every form, the root and the near spellings.
- Not for an advanced search: there the person set the limits, so a zero says nothing about the Quran's words.
- If the typed text holds a digit, a Latin letter or `@`, nothing is sent, so a number, an address or a handle never leaves the phone.
- After the search's own normalisation it is 2 to 50 Arabic letters and spaces.
- The same words are sent at most once a day from one phone.
- **Not a Firebase Analytics event.** `search_zero` (`query`) goes through the same switch to a separate place that keeps the words and a date and nothing else: no install, no account, no address. They are deleted after six months.

## Parameter values

| Parameter | Events | Values |
|---|---|---|
| `screen_name` | `screen_view`, `screen_state` | `main`, `moon`, `index`, `search`, `advanced_search`, `reader`, `study`, `reading_settings`, `downloads`, `collections`, `collection`, `dhikr`, `radio`, `stations`, `radio_settings`, `live`, `live_people`, `live_ended`, `live_reports`, `tracking_control`, `tracking_range`, `stage`, `new_live`, `live_check`, `reciter_room`, `reciter_questions`, `end_live`, `account`, `my_questions`, `settings`, `sign_in`, `feedback`, `feedback_panel`, `rules`, `about`, `sources`, `what_we_keep`, `blocked` |
| `from` | `screen_view` | any `screen_name` (the screen before), or `launch`, `notification`, `widget`, `shortcut`, `link`, `dock` |
| `from` | `search` | `index`, `reader`, `shelf`, `widget`, `shortcut` |
| `from` | `audio_play` | `ayah_bar`, `dock`, `notification` |
| `from` | `radio_play` | `dhikr`, `radio`, `dock`, `widget`, `shortcut`, `notification` |
| `from` | `collection_add` | `saved_line`, `shelf` |
| `from` | `ayah_show` | `page`, `questions` |
| `tab` | `index_tab` | `surah`, `juz`, `shelf` |
| `tab` | `study_tab` | `words`, `similar`, `notes` |
| `kind` | `search`, `search_open_result` | `text`, `reference`, `surah`, `advanced` |
| `kind` | `shelf_open_item` | `bookmark`, `note`, `collection` |
| `kind` | `audio_error` | `network`, `source`, `timing`, `storage`, `other` |
| `kind` | `feedback_send` | `bug`, `idea`, `other` |
| `step` | `search` | `as_written`, `all_words`, `all_forms`, `root`, `near`, `none` |
| `step` | `permission_answer` | `sheet`, `system` |
| `results_bucket` | `search` | `0`, `1-10`, `11-100`, `100+` |
| `rank` | `search_open_result` | `1`, `2-5`, `6+` |
| `option` | `search_option` | `forms`, `words`, `place`, `exclude`, `marks` |
| `count` | `ayah_select` | `one`, `several` |
| `count` | `collection_create` | `1`, `2-5`, `6+` |
| `action` | `ayah_action` | `listen`, `copy`, `share`, `bookmark`, `more`, `note`, `study` |
| `action` | `media_control` | `play`, `pause`, `next`, `previous`, `repeat`, `speed`, `stop` |
| `action` | `live_card` | `join`, `listen`, `stop`, `open`, `remind` |
| `action` | `hand` | `raise`, `cancel`, `accepted`, `declined`, `leave_stage` |
| `action` | `message_menu` | `report`, `block`, `delete_own` |
| `action` | `mod_action` | `previous`, `next`, `set_place`, `mode_locked`, `mode_open`, `mode_manual`, `range`, `nudge`, `nudge_word`, `accept`, `decline`, `mute`, `take_down`, `delete_message`, `stop_writing`, `remove`, `keep_message`, `end_live` |
| `mode` | `reader_mode` | `read`, `study` |
| `mode` | `audio_play` | `ayah`, `selection` |
| `mode` | `live_join` | `inside`, `listen_only` |
| `target` | `study_follow` | `root_places`, `similar_ayah`, `reader` |
| `on` | `bookmark_set`, `chat_switch` | `yes`, `no` |
| `new` | `note_save` | `yes`, `no` |
| `filter` | `shelf_filter` | `all`, `bookmarks`, `collections`, `notes` |
| `minutes_bucket` | `reading_end`, `audio_stop`, `radio_stop`, `live_leave`, `live_end` | `0-1`, `1-5`, `5-15`, `15-45`, `45+` |
| `pages_bucket` | `reading_end` | `1`, `2-5`, `6-20`, `21+` |
| `reason` | `audio_stop`, `radio_stop` | `user`, `finished`, `sleep_timer`, `other_sound`, `error` |
| `reason` | `live_leave` | `user`, `ended`, `removed`, `lost` |
| `reason` | `sign_in_prompt` | `ask`, `chat`, `hand`, `account` |
| `source` | `media_control` | `app`, `notification`, `lock_screen`, `headset` |
| `what` | `download` | `pages`, `surah`, `all_surahs` |
| `result` | `download` | `started`, `done`, `failed`, `stopped` |
| `result` | `live_check` | `ready`, `failed` |
| `result` | `sign_in_result` | `done`, `cancel`, `error` |
| `provider` | `sign_in_result` | `google`, `apple` |
| `role` | `live_join` | `visitor`, `member`, `moderator`, `reciter` |
| `how` | `wheel_return` | `tap`, `auto` |
| `how` | `moon_city` | `approximate`, `list` |
| `subject` | `question_send` | `1`, `2`, `3`, `4` (its place in the list, never its words) |
| `portion` | `live_start` | `hizb`, `juz`, `surah`, `range` |
| `timing` | `live_start` | `now`, `scheduled` |
| `repeat` | `live_start` | `none`, `daily`, `weekdays` |
| `line` | `live_check` | `microphone`, `tracking`, `tracking_file`, `test_ayah`, `moderators` |
| `to` | `live_state_change` | `break`, `reciting` |
| `setting` | `setting_change` | `tap_opens`, `page_colour`, `listen_until`, `sleep_timer`, `keep_screen_on`, `hide_bars`, `theme`, `text_size`, `notify_live`, `notify_question`, `notify_news`, `radio_stop_on_live`, `radio_data_saver`, `radio_autoplay`, `radio_lock_screen` |
| `value` | `setting_change` | `on`, `off`, or the choice's code: `tools`, `study`; `app`, `light`, `dark`, `system`; `surah_end`, `hizb_end`, `quarter_end`, `chosen_ayah`; `15`, `30`, `60`; `100`, `115`, `130`, `150`, `175`, `200` |
| `category` | `notification_open` | `live_now`, `live_reminder`, `question_shown`, `news` |
| `widget` | `widget_open` | `quran`, `radio`, `moon` |
| `link` | `widget_open` | `search`, `index`, `juz`, `shelf`, `surah`, `play`, `moon` |
| `shortcut` | `shortcut_open` | `search`, `index`, `radio` |
| `permission` | `permission_answer` | `notifications`, `microphone` |
| `answer` | `permission_answer` | `allow`, `not_now`, `denied` |
| `state` | `screen_state` | `error`, `offline`, `empty` |
| `query` | `search_zero` only | the normalised words, 2 to 50 Arabic letters and spaces |

## User properties (no identity)

| Property | Values | Why |
|---|---|---|
| `theme` | light, dark, system | Which theme the screenshots must serve first |
| `text_scale` | normal, large, largest | How many people read at large text |
| `signed_in` | yes, no | Reading a feature's reach among people who can use it |
| `staff` | yes, no (never which role) | Leaving the team's own use out of the numbers |

## What needs no switch

These hold no device and no person, so they are not part of the switch:

- **The service's totals** for a live: how many listened at its peak, how long it ran, how many questions each subject got, how many times the place was corrected. They are how verse tracking is judged in real lives ([testing/verse-tracking.md](../testing/verse-tracking.md), layer 6).
- **The stores' own pages:** installs, removals and crashes, as Google and Apple report them.
- **«رأيك»:** what people choose to write to us.

## How this plan is kept true

- The `Analytics` wrapper is the only way to send. Events are typed, so nothing outside this page can be sent, and no parameter can carry free text (unit test).
- Every event, parameter, value and user property in code is on this page (`TrackingPlanTest`).
- Every screen the navigation can open has a `screen_name`, or the build fails, so no screen is left unmeasured by accident (a unit test, added with the new navigation in stage 1).
- Nothing is sent before the switch is on; turning it off stops it (unit test, and a check of the phone's network before release).
- No event says what is read or where the person is: a unit test fails on a parameter named after a surah, an ayah, a page, a juz, a hizb or a place.
- Before each release the new events are watched arriving in Firebase's debug view, and the PR says so.
- In Firebase: data sharing, Google signals and ads personalisation are off; no advertising ID is collected; data is kept 14 months.

## Not used

- **Remote settings.** Design v10 has no layout to switch from afar, so Remote Config is not used.
- **The ease question** («كم كان هذا سهلًا؟»). Design v10 asks nothing in a pop-up.
- **A/B tests.** As before (ADR 0020).

## Changes from v2

- Rewritten for design v10: the tabs, the doors, الضياء, the hizb, the community and the admin suite have no events.
- **Rule 3 is stricter:** v2 allowed the page, the hizb and the surah; v3 sends nothing about what is read. `mushaf_page`, `hizb_open`, `hizb_finish`, `hizb_next`, `door_open`, `station_open` and the `page`, `last_page`, `hizb`, `surah` parameters are gone.
- **Consent is a switch,** off by default, in «ما نحفظه عنك». The first-launch question is gone.
- `screen_view` carries `from`, so findability can be read.
- New: `screen_state`, the live's events, the radio's events, `permission_answer`, the decision table and the rhythm.
- Removed with their features: Remote Config, the ease question, task timing, every `compose_*`, `save_*`, `tab_open`, `dhikr_card_open`, `update_*` and community event.
