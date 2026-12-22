# البيت: design brief v9

Design v9 of **البيت** (al-Bayt, "the house"): the whole product, every release, so we can see where we are going. Every screen carries a release tag (R1, R2, R3, R4). We build R1 first.

**Delivered:** design v9 for release 1 is in `design/v9/` (ADR 0032): the screens, the design system and the assets. Earlier on 6 December 2026 the v9 assets package arrived. Its decisions #78–85 (`DECISIONS-v9.md`), confirmed by the owner, are applied in this brief (ADR 0031). Next delivery: the screens, `DESIGN-SYSTEM.md`, `SCREENS.md`, `ICONS.md` and the complete tokens.

This brief replaces the structure of v8 (four tabs) and keeps most of its components. The decisions behind it were made by the owner on 6 December 2026 and are final unless this file says otherwise. If the design needs something this brief does not cover, ask us; do not guess.

## 1. The product

البيت is a simple, virtual house built around the Quran. The name comes from البقرة ١٢٥ (always quoted whole, from the app's data, never retyped):

> وَإِذْ جَعَلْنَا ٱلْبَيْتَ مَثَابَةࣰ لِّلنَّاسِ وَأَمْنࣰا وَٱتَّخِذُوا۟ مِن مَّقَامِ إِبْرَٰهِـۧمَ مُصَلࣰّىۖ وَعَهِدْنَآ إِلَىٰٓ إِبْرَٰهِـۧمَ وَإِسْمَٰعِيلَ أَن طَهِّرَا بَيْتِيَ لِلطَّآئِفِينَ وَٱلْعَٰكِفِينَ وَٱلرُّكَّعِ ٱلسُّجُودِ
>
> البقرة ١٢٥

The verse gives the house three values. Every screen is checked against them:

| Value | In the app |
|---|---|
| A place people return to | Daily use first: open, continue reading or the day's hizb in one tap. Widgets and shortcuts bring people back without noise. |
| Safety | A respected, moderated community. Nobody is shamed, nothing appears unchecked, private things stay private. |
| Kept clean | No ads, no tracking without consent, no streaks, no guilt, no points race, no clutter. |

**What it is:** the Quran with its study tools, the daily hizb, a house of live recitation rooms run by communities, a moderated place to ask, and later a way to give and to feed people.

**What it is not:** a social network, a fatwa service, a place for people's opinions as authorities (the Quran is the only source), or a marketplace.

**Copy rule about the name:** the app calls itself «البيت». It never calls itself «بيت الله».

**The house is a host.** It does not choose reciters or communities. Any community or single reciter who accepts the house charter (§6) can apply and get its own place. The house never ranks or recommends one over another.

The app is non-profit. Its code may be used for non-profit purposes only.

## 2. Rules that do not change

- **Language:** Arabic first, right to left, Arabic-Indic digits. «،» separates meta parts, never «·». English comes after R1 and Malay and other languages later, so nothing is drawn as an image of text and every layout must survive longer words.
- **Source:** the Quran is the only source, in three labelled levels: the text, «من اللغة», «تأمّل». A verse is always quoted whole, from the data.
- **The Mushaf page** is the printed page in its own fonts, on its own paper colour. Never restyled, cropped or set in another typeface. The new language dresses everything around it.
- **Copy:** no exclamation marks, no emoji, no guilt, no streaks, no points race. All copy goes in `COPY.md`.
- **Tokens:** every value is a token. A value the design needs but does not define is a question to us.
- **Privacy:** nothing personal is shown that the person did not choose to show. Giving and meals never show names.
- **Ages:** there is no age limit in the app. Design for everyone, including young people and the elderly.

## 3. The people and what each sees

One app for everyone. A role never opens a different app: it adds a wing or a few tools, and a few controls inside rooms. Nothing about a role is shown to people who do not have it.

| Person | What they do | What is added for them |
|---|---|---|
| Visitor (not signed in) | Reads and studies the Quran, keeps the daily hizb, listens to the recitation and to live sessions, reads public questions. Works offline except the community and live sessions. | Nothing. Sign-in is asked only when they try to write. |
| Member (signed in) | Asks publicly, asks the house's moderators privately, replies, marks «مفيد», sends feedback. From R2: follows حلقات, asks the reciter, chats in breaks, asks for a place on the stage. From R3: requests or offers meals. | حسابي shows their questions, messages and the حلقات they follow. |
| A حلقة (R2): a community or a single reciter | Applies to the house, gets its own page and rooms, runs sessions in its own language with its own reciters and moderators, can connect its own TikTok account. | Its page, and «حلقتي» with the tools to run it. |
| Inside a حلقة: leader, reciters, moderators | The leader manages the page, schedule, reciters and moderators. Reciters run sessions. The حلقة's moderators keep its rooms clean. | A host bar in the room; moderation tools for their own حلقة only. |
| House moderators | Review public questions before they appear, handle reports, answer «اسأل المشرفين», act on members, schedule TikTok lives (R1). From R2: check applications against the charter, act on a حلقة that breaks it. From R3: verify meal requests in their area. | The الإشراف wing with a count of what waits; one-tap actions on any item. |
| Owner / admin | Everything moderators do, plus roles, the charter, announcements, the giving page and its reports, meal areas, switching wings on and off. | The same الإشراف wing, with the admin sections inside. |

## 4. Structure: the courtyard and its wings

There is no tab bar. The app opens on **the courtyard (الصحن)**: a real courtyard with an open centre and wings (أجنحة) around it, like the courtyard of a great mosque.

- **Top:** the name «البيت» with the day, and حسابي (initials) in the corner. There is no search on the main page: search lives in المصحف, the widget and the shortcuts (#79).
- **The moon** in its own row: tonight's phase and the next notable moment. A tap opens the Moon page (#80, R1).
- **تلاوة اليوم and إذاعة القرآن** side by side: the day's hizb as a ring of dots with «تابع», and the radio dial with play or stop and its station (#82).
- **The doors:** three arched doors, المصحف، الذكر، المجتمع, each with one live fact («البقرة ، ص ٢٥», «بث الليلة ٨:٠٠», «جواب جديد»). Moderators get a fourth, «الإشراف», in two rows of two. R3 and R4 add doors in the same pattern (#78).
- **The mini player** docks at the bottom of every screen while something plays, including a live session.

**The doors are arched,** the shape of the mark (#84), as drawn in `design/v9/previews/H1/light-100-412.png`. At 200% text the page becomes a plain list, so nothing is lost.

**Inside every wing, one pattern:** its name, a strip of what is happening in it now, its tools as tiles, and its rooms as a list. Anything is at most three steps from the courtyard (courtyard, wing, tool or room), and back walks out the same way. Notifications, widgets and shortcuts open the right place directly; back then leads to its wing and the courtyard.

### The wings

| Wing | Shows in the courtyard | Inside | Release |
|---|---|---|---|
| المصحف | Where reading stopped | The Mushaf (1405H), the index, smart and advanced search, ayah and word study, surah overview, related verses, collections, recitation downloads | R1 |
| الذكر | The next TikTok live or «مباشر الآن»; from R2, how many rooms are live | **التلاوات:** the daily hizb with its reminders, and listening to the recitation. **البثوث:** lives on TikTok (schedule, «ذكّرني», «مباشر الآن»). **الغرف** (R2): the حلقات, by language and reciter, each with its page and live sessions; applying for a حلقة | R1, grows in R2 |
| المجتمع | New answers to my questions | Public questions, «اسأل المشرفين», my questions and messages, the house rules, «رأيك». R4: friends and open rooms | R1, grows in R4 |
| الإشراف (staff only) | Items waiting | The moderator suite; from R2 applications and charter reports | R1 |
| العطاء | This month's report in one line | Giving (in the app, or through our website, bank and CliQ), the monthly report, meals by area | R3 |
| The study room (name to come) | Its name | الضياء, الفرقان, the topics, «أوقات التسبيح» | R4 |

**On the main page, outside the doors (R1):** the moon row with the Moon page, تلاوة اليوم, and إذاعة القرآن.

Show the main page at each release (R1 with three doors for members, then R2, R3, R4), for a member, a moderator and a signed-out visitor, in light and dark, and as the list at 200% text.

**Role layers:** show each room as a member sees it, then with the host bar or the moderator menu on top.

**Phone and desktop:** design for phones first. In R2 the same rooms come to Windows and Mac. On desktop show the courtyard, the Mushaf as two pages side by side, and the live room with the host console, which is the desktop app's main use. Windows start at 1024×700.

## 5. The design language

Simple enough for someone who rarely uses apps, calm enough for the Quran. The reference is the feel of **Nothing phones**: monochrome, honest, few elements, information shown as small objects. Take the spirit, not the brand: no Nothing fonts, logos or red.

- **Colour:** black, white and a few greys, tuned for both themes. One accent colour, used only for what is happening now (live, playing, today's hizb) and for the main action of a screen. The accent is «أخضر البيت»: `#17704E` in light, `#4CC38A` in dark (#83).
- **Type:** one Arabic typeface for all words (IBM Plex Sans Arabic today; propose another if it serves better). Numbers use the same font with Arabic-Indic digits; no dot-matrix style (#81).
- **Shapes:** squares and circles, flat, thin outlines, generous space. No shadows, gradients, glass or illustrations.
- **Information as objects:** the hizb as a ring of dots, live as a pulsing dot, waiting items as a small count. Every wing shows a fact, not only a name.
- **Motion and touch:** motion only to explain where something went (a wing opening into its space). Light haptics on the main actions. Respect reduced motion.
- **Accessibility:** tap targets at least 48dp, contrast that passes in both themes, every layout working at 200% text, no main action hidden behind a gesture.

## 6. Live rooms (R2): a house for many حلقات

A session is voice and the Quran: the reciter's voice in the app, the same Mushaf page open on every listener's phone (page and highlighted ayah), and a video of that page with the voice sent to TikTok. The app carries voice only, never video.

**How a حلقة joins:**

1. A community, or a single reciter, applies: name, language, who leads it, its reciters, its TikTok account (optional). It accepts the charter.
2. The house's moderators check the application against the charter only, never against taste, school or origin. Once accepted it becomes a حلقة with its own page under الغرف.
3. The حلقة runs itself: its leader adds reciters and moderators, schedules sessions in its own language, keeps its rooms clean.
4. Listeners browse حلقات by language and reciter, follow the ones they like, and get reminders.
5. Reports reach the حلقة's moderators first, the house when needed. A حلقة that breaks the charter is warned, then suspended, by the house.

**The charter (ميثاق البيت)**, shown when applying and on every حلقة's page. The owner writes the final text; design with this draft: sessions are Quran recitation, with questions and talk about it in the breaks, and nothing else. No selling or advertising, no raising money for themselves, no politics, no attacks on other Muslims or schools, respect in every word, and the house's rule on who joins the stage (one rule for all; a حلقة may be stricter, never looser).

**A حلقة's identity:** name, language, reciter and an initials mark. No logos or photos.

**The two phases of a session:**

| | تلاوة (recitation) | استراحة (break) |
|---|---|---|
| Who speaks | The reciter; stage speakers only if the host allows | The host and the speakers on the stage |
| Public chat | Closed | Open (slow mode, signed-in members only) |
| Questions to the reciter | Can be sent; only the reciter sees them | The host can show chosen questions to everyone and answer by voice |
| Asking for the stage | Can be sent; the host sees requests | The host accepts or declines |
| The Quran page | Follows the reciter | Stays where the host leaves it |

**More rules to design for:**

- The stage holds four speakers with the host.
- Listeners can browse the Mushaf freely and tap «عُد مع القارئ» to rejoin the reciter.
- A session keeps playing in the background, with controls in the notification and on the lock screen.
- Listeners can privately flag a recitation mistake to the reciter.
- Sessions in a riwaya other than Hafs state their riwaya and run with voice only, without the synced page.
- No recordings. Chat texts are deleted when the session ends.
- Each حلقة connects its own TikTok account and has a weekly share of TikTok hours; show the hours left in «حلقتي».

## 7. Giving and meals (R3)

Both open once the organization behind البيت exists.

**العطاء:** one page with what the money is for (the house's upkeep first, then meals and good causes), how to give, and a monthly report of what came in and where it went. Two ways to give, design both:
- **Outside the app:** a link to our website, our bank details and a CliQ alias for people in Jordan.
- **Inside the app:** opens once Apple and Google approve the organization.

No donor names or amounts are ever shown.

**الإطعام (meals), the safe version:**

1. A person in need requests meals: number of meals, area (neighbourhood, never an address), and when. They see clearly who will see what.
2. A coordinator for that area checks the request before anyone else sees it.
3. Members who chose that area get a notice: «٤ وجبات، جبل النزه، اليوم مساءً». Never a name, photo or address.
4. One volunteer accepts. Only then do the two see each other's phone or the exact place, inside the app.
5. The volunteer marks it delivered; the requester confirms; the details are deleted after a short time.

Also: a weekly limit per household, a report button on both sides, no photos, ready or sealed meals only at first, one pilot area first. The giver stays hidden: no public thanks, names or leaderboards.

## 8. Screen inventory

Every screen, by place. "From v8" names the v8 screen it grows from; empty means new.

### The courtyard and the wings' own pages

| Id | Screen | Release | From v8 | Notes |
|---|---|---|---|---|
| H1 | The main page (الصحن) | R1, grows in R2–R4 | A1 | The name and حسابي, the moon row, تلاوة اليوم and إذاعة القرآن, the arched doors (#78). Variants: first day (nothing read yet), signed out, offline, moderator, live now, 200% text as a list |
| H2 | First launch | R1 | F1 | What البيت is, then the main page (no Mushaf style, ADR 0033). Permissions asked later, in context |
| H3 | Announcement in the courtyard | R1 | | One quiet line from the owner, dismissible |
| W1 | المصحف wing | R1 | | Continue reading, search, the index, study tools, collections, downloads |
| W2 | الذكر wing | R1, grows in R2 | | التلاوات (today's hizb, listening), البثوث (TikTok schedule); R2 adds الغرف (rooms live now, حلقات by language and reciter, the ones I follow) |
| W3 | المجتمع wing | R1, grows in R4 | | Latest questions, ask, «اسأل المشرفين», my questions and messages, the rules, «رأيك» |
| W4 | العطاء wing | R3 | | Giving, the monthly report, meals in my area |
| W5 | The study room | R4 | | الضياء, الفرقان, topics, «أوقات التسبيح» |

### المصحف

| Id | Screen | Release | From v8 | Notes |
|---|---|---|---|---|
| Q1 | Quran index | R1 | C1 | السور / الأجزاء / الأحزاب |
| Q2 | Reader | R1 | C2 | Printed page, top bar, page bar, full-screen reading (bars hidden; a tap brings them back) |
| Q3 | Ayah bar | R1 | C3 | As built: a tap selects an ayah, a long press extends the selection; play, احفظ, شارك, انسخ, المزيد. Floats beside the selection, never over it |
| Q4 | «المزيد» sheet | R1 | C3 | Ayah study, the topics it is in, «اسأل عنها» |
| Q5 | Reading settings | R1 | | As built: margins, page colour, font download progress and the Wi-Fi choice |
| Q6 | Search | R1 | C4–C6 | Simple by default: one field, results while typing, the smart widening line (SEARCH-ENGINE.md stands) |
| Q7 | Advanced search options | R1 | C7 | Under the field, closed by default |
| Q8 | Ayah study, word study, surah overview, related verses | R1 | | Reached from Q4 and from search results |
| Q9 | Collections and a collection | R1 | D5, D6 | On the device, no sign-in |
| P1 | Mini player | R1 | | Docked on every screen; also carries a live session in R2 |
| P2 | Full player | R1 | | Play scope, speed, repeat, sleep timer, reciter |
| P3 | Downloads | R1 | | Download surahs, storage used, remove |
| RD1 | إذاعة القرآن | R1 | | One station per reciter, the whole Quran on a loop, the same moment for everyone; play or stop, change station; separate from the Mushaf player (#82) |
| RD2 | Stations | R1 | | The list of stations, one per licensed reciter |
| MO1 | The Moon page | R1 | A2 | Opens from the moon row on the main page (#80) |

### الذكر

| Id | Screen | Release | From v8 | Notes |
|---|---|---|---|---|
| T1 | تلاوة اليوم | R1 | D2, C8 | Today's hizb, continue, finished, the morning and evening reminders by the sun |
| L1 | البثوث on TikTok | R1 | B1, B4 | Schedule, «ذكّرني», «مباشر الآن» opens TikTok |
| L2 | الغرف | R2 | B1 | Sessions live now and coming up; حلقات by language and reciter; the ones I follow |
| L3 | A session, as a listener | R2 | B2 | Voice, the synced page, the phase, «عُد مع القارئ», ask the reciter, chat in breaks, ask for the stage, flag a mistake |
| L4 | A session, as a speaker | R2 | | Mic on and off, leave the stage |
| L5 | Host bar and pre-live check | R2 | | Start, switch phase, questions waiting, stage requests, end; mic and server check |
| L6 | A session, as a moderator | R2 | H5 | Hide, mute 10 minutes, take off the stage, end |
| L7 | Session ended | R2 | B3 | |
| L8 | Schedule a session | R2 | | For a حلقة's reciters |
| L9 | A session in the background | R2 | E3, E4 | Mini player, notification and lock screen |
| L10 | A حلقة's page | R2 | | Name, language, reciter, riwaya, its reciters, sessions live and coming, the charter; follow |
| L11 | Apply for a حلقة | R2 | | Name, language, leader, reciters, TikTok account (optional), accepting the charter; then the application's status |
| L12 | حلقتي: run my حلقة | R2 | | For its leader: page, reciters and moderators, schedule, TikTok connection and hours left this week |

### المجتمع and حسابي

| Id | Screen | Release | From v8 | Notes |
|---|---|---|---|---|
| C1 | الأسئلة | R1 | B5 | Latest, unanswered, mine |
| C2 | A question and its thread | R1 | B6 | Full threads, «مفيد», best answer, verse chips |
| C3 | Ask | R1 | B7, B8 | Text and verses only; the verse picker |
| C4 | «اسأل المشرفين» and my messages | R1 | B10 | Private; status of each message |
| C5 | Report and block | R1 | | Block is new and required by the stores |
| C6 | House rules before the first post | R1 | | Short, accepted once |
| C7 | A member's page | R1 | D3 | Initials, a quiet trust mark, their questions; no points, no grade badges, no photos |
| C8 | «رأيك» | R1 | | Feedback to the team |
| S6 | Friends and open rooms | R4 | | Public and moderated; there are no private messages, now or later |
| A1 | حسابي | R1 | D1, D3 | My questions, my messages, the حلقات I follow, collections, settings |
| A2 | Sign-in sheet | R1 | B11 | Google and Apple; shown only when someone tries to write |
| A3 | Notification settings | R1 | | One switch per channel, quiet by default |
| A4 | Privacy and consent | R1 | | Analytics consent, what we collect |
| A5 | About البيت | R1 | | «من نحن», the house rules and charter, «مصادر النص والصوت», the licence |
| A6 | Delete account | R1 | | Required by both stores |

### الإشراف

| Id | Screen | Release | From v8 | Notes |
|---|---|---|---|---|
| M1 | الإشراف | R1 | H1 | What waits, by kind |
| M2 | Review queue | R1 | H2 | |
| M3 | Reports | R1 | H3 | |
| M4 | Members and a member | R1 | H6, H7 | Without points |
| M5 | Messages from members | R1 | H11 | |
| M6 | Announcement | R1 | H12 | |
| M7 | Feedback | R1 | H13 | |
| M8 | Live schedule | R1 | H4 | TikTok lives in R1 |
| M9 | Roles (owner) | R1 | H10 | Adds roles scoped to a حلقة in R2 and the meals coordinator in R3 |
| M10 | Moderation settings | R1 | H9 | |
| M11 | Applications | R2 | | Check each against the charter: accept, ask for more, decline with a reason |
| M12 | حلقات and charter reports | R2 | | Reports against a حلقة, its history, warn or suspend |

### العطاء, the study room, desktop, shared

| Id | Screen | Release | From v8 | Notes |
|---|---|---|---|---|
| G1 | العطاء | R3 | | What it is for, how to give (in the app, or website, bank and CliQ), this month's report |
| G2 | Monthly report | R3 | | In and out, by purpose |
| F1 | Request meals | R3 | | Count, area, when; who will see what |
| F2 | Requests in my area | R3 | | Count, area and time only; accept |
| F3 | A matched request | R3 | | Contact and place revealed to both; delivered and confirmed |
| F4 | Coordinator | R3 | | Verify requests, manage the area |
| F5 | My area and meal notices | R3 | | |
| S2 | الضياء | R4 | A5, A6 | |
| S3 | Topics | R4 | A3, A4 | |
| S4 | الفرقان | R4 | | Content to come |
| S5 | «أوقات التسبيح» | R4 | | Still to be designed |
| D1 | Desktop windows | R2 | | Courtyard, two-page Mushaf, session with the host console |
| X1 | Shared states | R1 | | Loading, empty, error, offline, signed out, permission asks, as one consistent set |

Every screen shows all its states: content, loading, empty, error, offline, signed out, and each permission (notifications; location for meals) where it applies.

## 9. Outside the app

| Item | What it does | Release |
|---|---|---|
| تلاوة اليوم widget (Android 2×2, iOS small) | The ring of dots; a tap continues the day's hizb | R1 |
| إذاعة القرآن widget (Android 2×2, iOS small) | The dial: play or stop without opening the app; the station | R1 |
| المصحف widget (Android 4×2, iOS medium) | Continue reading, search, play and pause | R1 |
| iOS lock screen | Three circles: today's ring, the radio, search | R1 |
| App icon shortcuts (long press) | «ابحث في القرآن», «تابع القراءة», «تلاوة اليوم», «شغّل الإذاعة» | R1 |
| Notification player and lock screen | The radio or the recitation, one at a time; a live session from R2 | R1 |
| Notifications | Channels: reminders, answers to my questions, lives, announcements (off by default); later meals in my area | R1 |
| App icon and name | البيت, in the new language, light and dark, Android themed icon | R1 |
| Store assets | Google Play and App Store screenshots, the Play feature graphic, Arabic short and long descriptions with a subtitle such as «البيت: القرآن والتلاوة» | R1 |
| Live widget | The next session or «مباشر الآن»; a tap joins | R2 |
| The TikTok frame (9:16) | What our server draws for TikTok: the Mushaf page with the highlighted ayah, the حلقة's name, who is speaking, the البيت mark. Show it in recitation and in a break | R2 |
| Desktop icon, tray and window chrome | Windows and Mac | R2 |

## 10. Keep, change, drop from v8

**Keep** (restyle in the new language, same behaviour): the Mushaf page and its surah band, the ayah bar as built, the reading settings, the search engine and its smart line, the verse card, the verse picker, threads with «مفيد» and best answer, the moderator suite H1–H13, الضياء and the topics (for R4).

**Change:**
- The four tabs become one courtyard with wings.
- الذكر becomes a door holding the daily hizb, the rooms and the lives. The moon moves to the main page (R1), and «أوقات التسبيح» to the study room (R4).
- Profiles lose public points and grade badges; a quiet trust mark stays.
- The community becomes text and verses only (initials instead of photos), with block added beside report.
- The live room becomes voice and the synced Mushaf, with two phases and a stage, inside a حلقة.

**Drop:** the tab bar, public points and the grades screen (D4), the in-app YouTube videos (B9) for now, and v8's colour palette, which the new language replaces.

## 11. What to deliver

In the same files as v8, so the code can read them:

- `tokens.json` (colours, type, spacing, radii, motion) in v8's format: the app generates its theme from it.
- `DESIGN-SYSTEM.md`: components with their states.
- `SCREENS.md`: every screen above, by id, with its release tag and states.
- `ICONS.md`, `COPY.md` (all Arabic copy), and the previews.
- Previews in light and dark, at 100%, 130% and 200% text, at two phone widths, plus desktop windows for R2.

The v8 handoff (`design/` in the repository) is the reference for formats and for every component we keep.
