# البيت: product brief v10

For Claude Code. This file replaces BRIEF-v9. It says what the app is, who uses it, and what every part must do. The look of every screen is on the board (`board/index.html`), in light and dark, with the same codes used here. If something is not covered, ask; do not guess.

> This brief and the board now match `DESIGN-ANSWERS-v10.md`, the answers to the 29 points of `docs/design-requests.md`. That file has the exact rules and words for each point; where it is more detailed than this brief, follow it.

Written 22 December 2026. Updated 23 December, final (rounds 1 to 3, the moon page, sizes and the tests, profile pictures): the answers to Claude Code's 29 points are drawn and written in; status of every part (section 0), قُرآن as a research place with a compact search, the daily reading moved to later, the live's server on the team's MacBook for now, the logo (the lit door), speakers (the strip).

Updated 30 December (rounds 4 and 5): the chat's reply, names and likes; «في البث», the voice, cuts and returns; **«تلاوة اليوم» is designed and is to build** (T0 to T7); the main page of two places; the required update's other states; the play button while it loads; the launcher icon inside its safe circle. The changes are listed in section 12.

Updated 1 January 2027 (round 6 and three new things from the general supervisor): **the study of the Quran is redrawn** around one word, its places, its written shapes, what stands beside it, and studies with findings, and has its own file, `STUDY.md`; the widgets as built, at two sizes, with their settings; **wallpapers inside the app**; **verses as a short video**; the paper is `#F8F3E7`. The changes are listed in section 12.

## 0. Status: what to build, what to keep for later

The board shows the same thing with a tag on every screen: a black «Build now», or a dashed «Later, not final» on a faded screen.

### Build now

| Part | Codes | Notes |
|---|---|---|
| Main page | H1, H1b, H1c | Two places since 25 December: قُرآن and ذِكر. The head names the month: «الليلة ١٥ من رجب» |
| قُرآن: the index, the search, the reader | Q1, Q1b, Q1c, Q6, Q6b, Q6c, Q2, Q3, Q3b, Q3c, Q3d, Q4, Q4b, Q4c, Q4d, Q5, Q10, Q10b, E1, E2 | Section 5. Listening stays. The reader has no switch |
| قُرآن: study | Q8, Q8b, Q8c, Q8L, C1, C1b, C2, C3, C4, C5, Q7, Q7a, Q7b, Q7c, Q7e, Q9, Q9b, Q9c, Q9d, Q9e | Redrawn on 1 January. **`STUDY.md` is its brief.** One ayah, one word, place by place, the advanced search, studies and findings |
| ذِكر: the page and the radio | W2, W2b, W2c, W2d, W2e, X1, E3, R1, R2, R3 | The تلاوة اليوم card is built; W2c shows its states (section 6.1) |
| تلاوة اليوم | T0, T1, T2, T3, T4, T4b, T5, T6, T7, T8 | Designed on 30 December. Three recitations a day, a hizb at each, an alarm like the clock's. Section 6.1 |
| The live, listener | L3a, L3c to L3k, L4a to L4i, L5, L6, L6a to L6e, X2, L7 | Round 5: an answer inside a message, names, «أعجبني», the menu by a long press, «في البث» in two parts, the line of a cut |
| The live, moderator | M1, M2, M2b, M3, M3b, M4, M5, M6, M7, M8 | |
| The live, reciter on the phone | S0, S1, S2, S2b, S2c, S3, S3b, S3c, S3d, S3e, S3f, S4, S5, S6, S6b, S7 | |
| حسابي | A1, A1b, A1c, A1d, A2, A3, A3b, U7, U8, A4, A4b, A5, A6, A6b, A7, A8, A9, E4 | Feedback and its panel are new. A4b: the name people see. A1c, A1d: profile pictures. U7, U8: the update row in الإعدادات |
| The owner's page | O1, O2, O3, O3b, O4, O4b, O4c, O5, O6, O7, O8, O8b | Roles, what is open, subjects, stations, the announcement. Round 2 |
| Lines on the main page | H1e, H1f, U1 to U6, U4b, U4c | A part opened, a role given, the line that says counting is on, the update and its notification |
| The moon | H4, H4s, H4b, H4c, H5, H6, H7, H8, H9, H10 | The full page, designed on 23 Dec. Dark only. Section 8c. H4s: the sky as built on 1 January, which is the reference |
| The language | F1, F2 | The question on a new phone; the app in English as built, with one fault to mend |
| Sizes | Z1 to Z10 | Not new screens: how the screens behave on a phone on its side, a tablet, at large text and at 320 dp. Section 8d |
| The printed shape | Q6r, Q8r, Q9r, L3ar, L4ar | Pictures of five screens made with the real page fonts. Nothing to build; they show the look to reach |
| Measures and states | K1 to K7 | Not screens: the pressed, focused and disabled states, the shadows, the lines, the corners, the Mushaf page's colours and the surah band, the text styles. Section 10 |
| Logo, icons, splash, store | I1 to I4 | The lit door. Files in `brand/` |
| Widgets, lock screen, shortcuts, notifications | G5 to G8, G3, G4, N1 | G5 to G7: the three widgets as built, corrected, at two sizes. G8: a widget's settings. G1 and G2 are the older drawings. Section 9 |
| Wallpapers | P1, P2, P3, P4 | New on 1 January. Twenty, inside the app, in the widgets' colours. Section 9b |
| Verses as a short video | V1, V2, V3, V4, V5, V6 | New on 1 January. **Two things wait for the owner before it is built** (section 9c) |

### Later: designed but not final, do not build yet

| Part | Codes | What hangs on it |
|---|---|---|
| The reciter on desktop | D1, D2 | Built after mobile, for Mac and Windows. Its design is not final |
| A part opened for one person | H1d | Kept for the first part that is drawn closed again. Nothing on the main page is closed now |
| The books of the language | C4b | It waits for the owner's word and for a text with clear terms. `STUDY.md`, section 9 |

### Later: not designed yet

- ضِياء and فُرقان. They are not on the main page (the owner, 25 December).
- Hidden until decided: TikTok, and «الموضوعات» (until a source is named).
- First launch, past its one page: the language question (F1) comes first, then the main page.

### Removed on 23 Dec, do not build

- «مكية» and «مدنية» labels, anywhere.
- «تابع» (resume reading): the button in the index, the «هنا» tag, the «عند فتح قُرآن» setting, the «تابع» block in the قُرآن widget and the «تابع القراءة» shortcut.
- The memorizing helper (old Q8b), «شكل المصحف», «بحث ذكي», the trust mark, the chat's slow mode and link rule, and every action that existed only as a long press.
- The «كما كتبتها» and «وسّع البحث» chips in the basic search. Those choices are in the advanced search.

### A good order to build in (a suggestion)

1. Tokens, the two themes, the shared pieces (top bar, rows, sheets, buttons), the main page.
2. قُرآن: the index, the reader, then the search.
3. Study, in the order of `STUDY.md`, section 10.
4. ذِكر and the radio.
5. The live: the shared state on the local server first, then the listener, the reciter on the phone, the moderator. The desktop comes after mobile.
6. Widgets and notifications, then the wallpapers.
7. Verses as a short video, once its two questions are settled.

## 1. The product

البيت is a calm app built around the Quran. It has four places; two of them are on the main page today:

| Place | What it is | State |
|---|---|---|
| قُرآن | The Mushaf as a place to read and research: index, search, the page, study | Build now |
| ذِكر | A Quran radio, live recitation, and the daily reading | Build now |
| ضِياء | Study room, part one | Not on the main page since 25 December; not designed |
| فُرقان | Study room, part two | Not on the main page since 25 December; not designed |

Plus القمر (the moon page) and حسابي (the account).

**What it is not:** a social network, a fatwa service, or a marketplace. There is no community feed, no public posts, no private messages, no points, no streaks.

The app is non-profit. The app calls itself «البيت», never «بيت الله».

## 2. Rules that do not change

- **Language:** Arabic first, right to left, Arabic-Indic digits. «،» separates parts of a line, never «·». Layouts must survive longer words in other languages later.
- **Source:** the Quran is the only source. A verse is always shown whole, from the app's data, never retyped.
- **The Mushaf page** is the printed page in its own font and paper colour. Never restyled. Every word of the Quran anywhere in the app is set in the Mushaf font.
- **Copy:** no exclamation marks, no emoji, no guilt, no streaks, no counting of missed days.
- **Colour:** black, white, greys, and one yellow. Yellow is only for what is happening now (live, playing, today's reading) and for the one main action of a screen. In light mode yellow is a fill with black on it; it is never text or a thin line on white.
- **Tokens:** every value is a token (section 10).
- **Privacy:** initials, not photos. Nothing personal is shown that the person did not choose to show. No recordings of lives. Chat text is deleted when a live ends.
- **Ages:** no age limit. Design for everyone.
- **Accessibility:** tap targets at least 48 dp, every layout works at 200% text, contrast passes in both themes, no main action hidden behind a gesture.

## 3. People

One app for everyone. A role adds a few tools; it never opens a different app.

**Names.** Sign-in takes the first name, the last name and the email. Right after, the person chooses the name people see (A4b). Everyone sees only that name. Owners and «مشرف أول» also see the full name and can search by it; only owners see the email. Each account has an eight-digit number the person can read and send.

| Person | Can do | What is added |
|---|---|---|
| Visitor (not signed in) | Read, listen to and study the Quran, play the radio, listen to a live, send feedback | Nothing. Sign-in appears only when they try to ask, write, or raise a hand (A4) |
| Member | Ask about an ayah in a live, write in the chat when it is open, ask to join the live, report and block | حسابي with their questions |
| Moderator (مشرف) | Everything a member does. In a live: control verse tracking, nudge the reciter, accept or decline join requests, mute or remove speakers, delete messages, mute or remove a listener | A tool row inside the live (M1), and «الآراء» in حسابي (A6). Nothing on the main page |
| Reciter (قارئ) | Start and run a live from the phone or the desktop | «بث جديد» in ذِكر (S0) |
| «مشرف أول» | Everything a moderator does. Gives and takes away «مشرف» and «قارئ». Finds one person at a time by name, account number or whole email | «الأدوار» on top of الإعدادات (O3b) |
| Owner (مالك) | Gives every role below owner, opens parts of the app for some people or for everyone, sets the question subjects, the radio stations and the announcement line. Browses all accounts | «إدارة البيت» on top of الإعدادات (O1 to O8) |
| The top owner | Everything an owner does, and removes other owners. Cannot be removed. Owners are named on the server only | The same page |

## 4. Structure

No tab bar. The app opens on the main page (H1):

- Head: the moon with tonight's night of the month (opens H4), «البيت», and حسابي as initials (signed out: «دخول»).
- قُرآن as one centred square, then ذِكر as one row: two places since 25 December. Each is an icon in a circle and a name. Nothing else. The room under the head is shared, two parts over the pair and three under it.
- When a live is on, the ذِكر row shows «مباشر» with the on-air dot and a stronger outline (H1b).
- While the radio plays, a mini player docks at the bottom of every screen.

Back always walks out the way you came in. Notifications, widgets and shortcuts open the right place directly.

## 5. قُرآن

**Think of this place as a research tool for the Quran.** People come to find an ayah, read it on its page, and study it: every place of a word, how the Mushaf writes it, what stands beside it, the verses like an ayah, and their own notes, studies and findings. **The study is in `STUDY.md`;** this section keeps the index, the simple search, the reader and the downloads. Listening to the recitation while reading stays, as built. It is not a memorizing app, and it does not track reading.

**The index (Q1).** قُرآن opens here.
- Top bar: back, «قُرآن», and ⋮. The ⋮ menu has «إعدادات القراءة» and «التنزيلات».
- A search field, then three tabs:
  - **سورة:** surahs in order, with a band where each juz starts. A row: number, name in the Mushaf font, number of ayahs, start page.
  - **الجزء:** each juz with its two hizbs in quarters (a full circle with the hizb number, then a pie for the quarter, half, three quarters), opening words, surah and ayah, page.
  - **المرجعيات (Q1c):** the shelf. «دراساتي», the person's studies, which take the place of the collections; «أدوات الدراسة», three rows: «بحث متقدم» (Q7a), «قارن كلمتين» (Q7e), «الآيات المتشابهة»; then the bookmarks and the notes, as built. Stored on the device; no account needed. «الموضوعات» is hidden until a source is named.

**Search (Q6, Q6b, Q6c).** Basic, fast, and compact. It searches what is typed, as written, with results while typing.
- **The results are a flat list, not cards.** Each result is the whole ayah in its printed shape at 0.75 of the page's letter size, right aligned, with every word that holds the match lit as a whole word. Under it one small line: surah, ayah and page. A thin line between results. No surah headers, no boxes, no buttons on a row. A tap opens the page with the ayah selected.
- One line above the list: the count («٥٧ موضعًا في ٥٦ آية») and a «بحث متقدّم» button.
- **«ادرس هذه الكلمة» (1 January):** when one word was typed and found, a slim row over the results names its form and root and opens the word's page (C1).
- The ayah keeps its Mushaf drawing and is always whole. A long ayah simply takes more lines.
- **Quick open** stays, as one slim row above the results:
  - A surah name offers «افتح سورة …».
  - A surah and a number opens that ayah («الرحمن ٥٢», «البقرة ٢٥٥», «٢:٢٥٥»). A number alone offers that page or juz. Western and Arabic digits both work.
- Before typing (Q6c): a few surahs to open quickly, the recent searches (each removable), and «بحث متقدّم».
- If nothing matches as written, the search widens by itself and says so in one line (SEARCH-ENGINE.md from v8 still stands for matching).

**Advanced search (Q7, Q7a, Q7b, Q7c, Q7e).** Redrawn on 1 January, on its own page: a search built row by row as it would be said. Each word has its own «بأي صورة» (as typed, with its marks, as the Mushaf writes it, every form, the whole root); a second word has «صلتها بالأولى»; then «أين», «موضعها في الآية» and «دون كلمة». Four ways to look at the results, and two words compared. All of it is in `STUDY.md`, section 4.5.

**The reader (Q2).** Back, search and ⋮ on top. **There is no switch «قراءة ، دراسة»** (1 January): study is reached from an ayah.
- A tap on an ayah selects it, and brings the bars back if they were hidden. A tap on the selected ayah, or Back, clears it.
- A tap outside the words hides or shows the bars. They hide by themselves after 4 seconds and on a page turn; never while an ayah is selected, a sheet is open, or a screen reader is on.
- **The page follows the app:** cream paper in light, dark paper (`#121214`) with light ink (`#E8E4D8`) in dark. «لون الصفحة» in reading settings changes it: كالتطبيق، فاتح، داكن. Only paper and ink change.
- On a screen wider than it is tall the page fills the width and scrolls, as built. Every other screen keeps the phone layout in a centred column at most 560 dp wide.

**The ayah bar (Q3 to Q3d).** It floats beside the selection, above it or below it, and never covers the selected ayah.
- Five buttons: استمع (the filled one), انسخ، شارك، علامة، المزيد.
- «المزيد» holds ملاحظة and ادرس (ملاحظة only for several ayahs). «ادرس» opens the ayah's study page (Q8).
- «شارك» opens a sheet of two rows: «نصًّا», as today, and «مقطع فيديو» (V1, section 9c).
- «علامة» saves at once and turns into «محفوظة». Its confirmation line offers «أضف إلى دراسة» (Q3d).
- One ayah plays from it onwards; several play exactly those.

**Listening (Q4, Q4b).**
- The player is one bar above the page's footer: what is playing, repeat (off, the ayah, the surah), previous, play or pause, next, speed, and × to stop and close.
- The ayah being recited is lit in the accent tint behind its whole words; a selected ayah keeps the neutral band.
- **One dock, one sound.** Only one of the radio, the recitation and a live plays at a time. One slot at the bottom of every screen shows whichever is playing. On the Mushaf page that slot is the player bar.
- **A recitation that loses its connection (Q4d)** waits up to five minutes and goes on by itself: the pause button keeps its place with the turning ring, and the line says «انقطع الاتصال ، تُكمل وحدها حين يعود».

**Study (Q8 to Q8c, C1 to C5, Q9 to Q9e).** In `STUDY.md`. In short: «ادرس» on an ayah opens its page, with its words, the verses like it, and what the person kept about it. A word opens its own page: every place, its written shapes, what stands beside it, the language. Places are walked one at a time with the ayahs around them. What a person gathers and concludes is kept in a study, with findings that keep every earlier wording.

**Reading settings (Q5).** In this order:
1. «الضغط على آية يفتح»: أدوات الآية (default)، الدراسة مباشرة.
2. «لون الصفحة»: كالتطبيق (default)، فاتح، داكن.
3. «استمع حتى»: نهاية السورة (default)، نهاية الحزب، نهاية الربع، آية أختارها. «مؤقت النوم»: متوقف، ١٥، ٣٠، ٦٠ دقيقة.
4. «أبقِ الشاشة مضيئة» and «أخفِ الأشرطة وحدها».
5. «التنزيلات», with its status in one line.

**«التنزيلات» (Q10, Q10b).** Two ways in: the index's ⋮ menu and reading settings.
- On top, the Mushaf's own pages (about 52 MB, once): their status and the app's one network choice, «Wi-Fi فقط» or «أي شبكة».
- Under it, the recitation to hear offline, with «نزّل كل القرآن» above the surahs.
- The first download starts by itself on Wi-Fi. On mobile data one sheet asks once. While a page waits for its font, a quiet line in the reader gives the progress. Nobody is stopped from reading.

**Studies (Q9).** They take the place of the collections: every collection becomes a study with its ayahs. `STUDY.md`, sections 4.6 and 6.

## 6. ذِكر

One page (W2) with two cards side by side, then the live. Without a connection the page says so in place (E3); the reading's card works all the same.

### 6.1 تلاوة اليوم (W2c, T0 to T7)

**Build now** (designed on 30 December, by the owner's word). The exact rules are in DESIGN-ANSWERS, round 5, Part C.

- **Three recitations a day:** «الفجر», «الصباح», «المساء». Each has its time, filled from the sun over the person's city (the moon page's city): the first light, a little after sunrise, sunset. The times follow the sun day by day. A time set by hand stays, with one press back to the sun's. Without a city, three fixed times. Any of the three can be turned off, and more can be added.
- **The measure is the hizb:** one at each recitation, from where the person stopped, in the Mushaf's order, and round again after the sixtieth. The app recommends two a day in one sentence, once (T0). It never counts a missed day, shows no streak, and says nothing when a recitation was not read.
- **Each recitation calls** as nothing, a notification, or an alarm like the clock's. All three begin as a notification.
- **The card (W2, W2c):** the hizb in hand, how far, the next recitation and its time. One button.
- **The page (T1):** the ring of dots, one for each page; «تابع من الصفحة ٢٥»; today's recitations; the khatma's quiet line; the way to the settings. **The first opening (T0)** comes once.
- **In the Mushaf (T2):** a mode of its own, with the reading's bar: how much of the hizb is left, and «توقّف هنا». A page counts when it is turned. The place (the hizb, the page, what was read) is kept on the phone alone.
- **Done (T3):** «أتممت الحزب ٣», what comes next, and «اقرأ من الحزب ٤ الآن» for whoever reads on.
- **The settings (T4, T4b):** «أوقات التلاوة». The recitations as a clock lists its alarms, the alarm's sound and its «بعد عشر دقائق», the place, the city.
- **The alarm's page (T5):** over a locked phone, always dark. The recitation, the time, the sun against the horizon, the hizb and where it begins. Three answers: «اقرأ الآن», «بعد عشر دقائق», «ليس الآن».
- **Outside the app (T6, T7):** the quiet notification, the alarm's own with the same three answers, and the two leaves, each asked when it is needed.

### 6.2 الإذاعة (R1 to R3)

- A radio, not a player. One station per reciter; each station recites the Quran from start to end on a loop, and everyone hears the same moment. No seek, no skip, no queue.
- **What is on air comes from Firebase** (owner, 23 Dec): for each station, a value says what is playing now. The app plays that recitation from its downloads when it has them, otherwise from the API, joined at the same moment. This replaces the clock rule of ADR 0031; the details are engineering's.
- The first station is علي جابر (Hafs). More stations can be added by the owner without changing the screens.
- **R1:** a dial with one button (play or stop), the station, what is on now and what comes next. Three rows: the station, the sleep timer, «افتح السورة التي تُتلى» (opens the Mushaf there).
- **R2:** choose a station. Switching joins the new station where it is now.
- **R3 settings:** sleep timer (off, 15, 30, 60 minutes); stop the radio when the person enters a live (on); data saver on mobile data (off); start playing when ذِكر opens (off); show on the lock screen (on).
- Plays in the background with a notification and lock-screen control that has only stop (it is a live stream).

### 6.3 The live card

- While a live is on: the reciter as «القارئ: » and the name, how many are listening, the title, one line, and «ادخل البث». TikTok is hidden for now.
- **Listening without entering (W2d, W2e).** Beside «ادخل البث» the card has «استمع», which plays the live's sound right there: no wheel, no chat, no hand. The person can leave the page or the app. They count as a listener. The card then offers «أوقف» and «افتح البث», and the dock on every other screen shows the live with stop.
- Otherwise: the next live with «ذكّرني», then the week. The first «ذكّرني» shows a small sheet before the system's question (X1).
- A live's time is one moment, shown in each phone's own clock. No city is named.

## 7. The live

The heart of this release. A live is a reciter reading a portion of the Quran by voice, with listeners following the verses, and breaks for questions and talk.

### 7.1 Two states

The reciter controls the state with one button. Everyone's screen follows at once.

| | تلاوة (reciting) | استراحة (break) |
|---|---|---|
| Who is heard | The reciter only. Every other microphone is muted and cannot be opened | The reciter and anyone on the stage whose microphone is open |
| Listener's screen | The verse wheel (L3) | One fixed ayah and the chat (L4) |
| Questions about an ayah | Can be sent | Can be sent |
| Chat | Off until the reciter turns it on (L3i) | Off until the reciter turns it on (L4d) |
| Join requests | Can be sent; answered in the break | Can be sent; accepted or declined |
| Verse tracking | Follows the reciter | Stays on the ayah the reciter chose |

The chat does not follow the state: the reciter has a «المحادثة» switch and can use it at any time. It closes by itself when he presses play, and he can open it again while reciting.

There are no tabs in the live. The pill in the top bar says the state: «مباشر ، تلاوة» or «مباشر ، استراحة».

### 7.2 Who is in the live

- Up to **nine** people are "in the live" (on the stage), counting the reciter. Everyone else listens.
- Listeners see who is in the live and who is speaking, in both states, as a strip (L3a): the speaker first with a yellow ring, name and sound level; then up to four others; then «+n». Whoever starts speaking moves to the front.
- A tap opens everyone (L3c): a three-by-three grid with role and microphone state.
- With the keyboard open in the break (L4b) the strip shrinks to one line: who speaks now, and a count that opens everyone.

### 7.3 The verse wheel (listener, تلاوة)

- One card. Its top line has the surah and ayah, the juz, and «يتبع القارئ» with a sound level.
- The ayah being recited is large in a band in the middle. The ayah before shows its last two lines above; the ayah after shows its first two lines below. Both are fully readable.
- Word by word: recited words in full colour, the current word marked, the rest muted.
- The wheel rolls by itself as the reciter moves on.
- **Scrolling:** the listener can drag the wheel. The band then holds the ayah they stopped on, the card says «تتصفّح», and the reciter's ayah keeps a «القارئ هنا» mark (L3d).
- **Going back:** a pill «عُد مع القارئ ، الآية n». One tap returns. It also returns by itself after 20 seconds without a touch.
- A very long ayah grows to the card's height, then scrolls inside itself to keep the current word in view.
- When tracking is unsure (L3h) the wheel holds the last sure ayah and says so in grey. Listeners never see guesses. The sound never stops because of the wheel.

### 7.4 Asking about an ayah

- The yellow button always names the ayah in the band: «اسأل عن الآية ١٥٢». Scroll to another ayah and it becomes that ayah.
- The button slides a sheet up (L3e) with **four subjects**. The names on the board are placeholders: «شرح كلمات», «تأويل», «آيات متصلة», «التلاوة». The owner sets the final list; build it as data.
- A question is an ayah and a subject. There is no typing. One question per person, ayah and subject.
- «أرسل السؤال» closes the sheet, returns the wheel to the reciter, and shows one line with «تراجع» for five seconds (L3f).
- The reciter and moderators see counts by ayah and subject, never who asked.
- The person's questions are kept in حسابي ، أسئلتي with whether the reciter showed that ayah (A2).

### 7.5 Asking to join

- The hand beside the ask button. One tap sends the request; the button turns dark with a check and a line says «أُرسل طلب الانضمام» (L3g). A second tap cancels.
- Accepted: a small sheet asks for the microphone first (X2), then the hand becomes a microphone (L4c). One tap mutes or opens. «غادر المنصة» is a visible button beside it and asks once. In تلاوة it shows closed and cannot be opened.
- If the stage is full the request still goes: «أُرسل طلبك ، المنصة ممتلئة الآن».
- A speaker's microphone closes by itself when the app goes to the background.
- Declined: it returns to the plain hand, with no message.

### 7.6 The break (listener, استراحة)

- The wheel is replaced by one ayah: the one the reciter chose, or the last one recited. It does not scroll (L4a).
- The chat is under it when the reciter has turned it on: a picture or a letter, the name, a role tag for whoever runs the live, the time. No photos. When it is off: «المحادثة مغلقة الآن» (L4d).
- **Round 5.** A message may answer another: what it answers stands inside it, in one box with the answered person's picture, their name and one line of their words; a press goes to that message, which is marked for 1.6 seconds (L4a, L4i). A person is named after «@», from a short list over the field (L4h). «أعجبني» is the hand at a message's end with its count; «لم يعجبني» is in the menu, and its count is for those who run the live alone. A message for this person has a yellow tag: «ردّ عليك» or «إشارة إليك». All the pieces and their states are on K6.
- No waiting between messages. The longest message is 300 characters, with a counter from 250. Links are plain text and cannot be tapped.
- A long press on a message opens its menu, and so does the ⋮ at its end (L4e, L4f): «ردّ» first, then «لم يعجبني», «بلّغ» (one tap) and «احجب». On one's own: «ردّ» and «احذف». Three reports hide a message for everyone until a moderator looks.
- With the keyboard open (L4b): the speakers shrink to one line and the ayah to two lines beside its chip; the chat keeps the rest.
- When the reciter presses play: the chat closes, every microphone mutes, and everyone returns to the wheel.

**Other moments (L6 to L7).** Joining shows the screen at once with grey blocks. A lost connection turns the pill grey, says so in a tinted line under the bar for as long as it lasts, and retries; the return is one dark line over the foot (L6a, L6e). A person who is muted, stopped from writing or removed is always told in one line. In the background the live keeps playing with a notification that has mute and leave.

### 7.7 The moderator

A moderator sees the listener's screen plus:

- **A tool row (M1):** the tracking state, reported messages with a count (M7), «السابقة», «التالية». Beside «نكز القارئ» a smaller «اسأل» lets a moderator ask about the ayah like anyone.
- **«نكز القارئ» (M2):** tells the reciter he made a mistake. One tap nudges at the word being recited. To nudge at another word, tap that word first; the button then reads «انكز عند هذه الكلمة» (M2b). The reciter's device vibrates and the word gets a wavy line (S3c). Nobody else sees it. «تراجع» for five seconds. At most one nudge every ten seconds per moderator. Moderators only.
- **Verse tracking (M3, M3b, M4):**
  - Modes: **مقفل** (follow the reciter only inside the range; the default), **مفتوح** (follow anywhere), **يدوي** (the moderator moves it: drag, previous and next, or type «البقرة ١٥٣»).
  - Range: a hizb, a juz, a surah, from ayah to ayah, or open. Set by the reciter when starting (S1); a moderator can change it.
  - Two places fit the words: take the one inside the range and offer the other with one tap.
  - An ayah heard from outside the range: do not move; tell the moderator in one line with «اذهب إليها».
  - The place is lost: listeners keep the last ayah; offer «ضعها يدويًا».
- **Join requests and the stage (M5):** accept or decline; mute or take off the stage. A moderator cannot mute the reciter.
- **The chat (M6, M7):** the ⋮ on a message: delete it, stop that person writing until the live ends, or remove them from the live. «البلاغات» lists reported messages with quick actions.
- **The reciter is away (M8, L6b):** ten seconds after his connection drops the live moves to استراحة. Moderators hold his chat switch and can end the live. While a moderator is in the live it stays open with no time limit. With no moderator it ends after ten minutes, or as soon as fewer than 3 listeners remain.

### 7.8 The reciter on the phone

- **Start (S0, S1, S2):**
  - «بث جديد» in ذِكر.
  - Choose what to read: a hizb (default, set to today's hizb), a juz, a surah, or from ayah to ayah. This opens the Mushaf at the right page, sets the tracking range, and tells listeners what the live is.
  - A title, now or later (a scheduled live shows in ذِكر with «ذكّرني»), «يتكرر» (لا، كل يوم، أيام محددة), and the moderators.
  - A check before going live: microphone level, tracking ready, a test ayah, moderators present, a headset tip. The tracking file (33 MB) downloads here, with progress; if it fails he can retry or start with يدوي (S2b, S2c). The live starts in تلاوة with the chat off.
- **The chat switch (S3d, S5):** «المحادثة», behind a chat button in the top bar while reciting, and in الغرفة in the break.
- **Reciting (S3):** the full Mushaf page. The ayah being read is marked by itself, and the word under it. Top: state, time, listeners, number of questions. Bottom: one big button «أوقف للاستراحة».
  - A tap on an ayah (S3b): «اعرضها» shows it to the listeners (it becomes the fixed ayah of the break); «أنا هنا» corrects the tracking.
  - The page turns by itself at its end; a swipe also turns it.
- **Break (S4 to S6b):** the button becomes a yellow play, and three places appear beside it: المصحف, الغرفة, الأسئلة. A swipe left or right moves between them too.
  - **المصحف (S4):** the page; the shown ayah has an outline; a tap on another ayah shows that one.
  - **الغرفة (S5):** everyone in the live, who is speaking, join requests to accept or decline, the chat, and his own field. His microphone stays open.
  - **الأسئلة (S6):** every ayah that got questions with counts by subject, most asked first, with a filter by subject. A tap goes to that ayah on the page and shows it to the listeners (S6b), with a card saying what was asked and buttons back to the list and to the next asked ayah. Shown ayahs are ticked.
  - Play, from any of the three, returns to the page and to تلاوة.
- **End (S7):** a short summary and one choice: keep the chat open for two hours after the live with the moderators, or close now. Nothing is recorded either way.

### 7.9 The reciter on desktop (later)

**Not final. Built after mobile.** What follows is the current direction.

The same live in one window, nothing to switch between (D1, D2):

- Right column: questions by ayah. Middle: the Mushaf page, large. Left column: who is in the live, join requests, the chat.
- Bottom: one wide button (the space bar does the same), the tracking state, and the page turner (arrow keys).
- In تلاوة the left column shows the chat and microphones as closed. In the break it wakes up.
- Minimum window 1024 by 700. Under 1100 wide the questions column becomes a drawer.

### 7.10 How verse tracking works

- The recognition library is Tilawa (MIT, offline, about 33 MB downloaded once, Hafs only, Android SDK still experimental).
- It runs **once per live, on the reciter's device**, listening to his own microphone. The result (surah, ayah, word, state) is sent to every listener with the live's state. Listeners never run the library or download its file.
- If the reciter's device cannot run it (to be checked for desktop and iOS), a moderator's phone can run it from the live's sound, or tracking is يدوي.
- Library states map to the screens like this: acquiring → «يستمع ليجد الموضع»; locked → follows; ambiguous → hold the last sure ayah, candidates go to the moderator; lost → hold, offer manual.
- Known limits to state plainly in S2: Hafs only; very fast recitation, echo and noise lower accuracy; repeated or similar ayahs stay unclear until a distinct word.

### 7.11 The live's shared state

One small object, sent to everyone when it changes:

```
live:      id, title, portion {kind, from, to}, state (reciting | break), startedAt
verse:     surah, ayah, word, trackState (acquiring | locked | ambiguous | lost | manual)
tracking:  mode (locked | open | manual), range {from, to}
shown:     surah, ayah            # the fixed ayah of the break
stage:     up to 9 {userId, role, micOpen, speaking}
counts:    listeners, questions by ayah and subject
```

Events: state changed, verse moved, shown ayah changed, stage changed, question added, join request sent, accepted or declined, nudge (to the reciter only), chat message, message deleted, person muted or removed, live ended.

The voice needs a service that carries up to nine speakers to thousands of listeners with low delay. The app carries voice only, never video.

### 7.12 Where the live runs for now

**For now the live's server runs on the team's MacBook, for development and testing.** Both parts run there: the voice, and the shared state of 7.11. There is no cloud service in this stage.

- Choose something that can be self-hosted and runs on macOS with one command. Do not build on a cloud-only service.
- One candidate to check first: LiveKit, an open-source voice server. It installs on macOS with `brew install livekit` and starts with `livekit-server --dev`; add `--bind 0.0.0.0` so phones on the same network can reach it. Its data messages can carry the shared state, or a small separate service on the same Mac can. This is a suggestion, not a decision; confirm before building on it.
- The server address and keys come from build config, never from code. Debug builds point at the MacBook's address on the local network; nothing else changes when the server moves to real hosting later.
- Keep everything that talks to the server behind one interface (join, leave, publish microphone, mute, send and receive state and events), so the server can be swapped.
- Test phones are on the same Wi-Fi as the MacBook. Testers outside that network need a tunnel or a hosted server; that is a later step.
- One laptop is for tens of listeners, not thousands. Load is not a goal of this stage.
- Verse tracking does not depend on the server: it runs on the reciter's device (7.10) and only its result is sent.
- The desktop reciter screens (D1, D2) can run on the same MacBook.

## 8. حسابي

- **A1:** the picture or the initial, the chosen name, since when. A tap on the circle opens the pictures (A1c). «عدّل» opens a sheet with one field. Rows: أسئلتي, مرجعياتي (the same shelf as in قُرآن), الإعدادات, قواعد البيت, رأيك, عن البيت, خروج. A moderator or reciter has a small role tag beside the name (A1b). There is no trust mark and, for now, no «وردي» row.
- **A2 أسئلتي:** every question sent in a live: ayah, subject, and whether the reciter showed that ayah. Answers are by voice and are not kept. Empty: E4.
- **A3 الإعدادات:** appearance (device, light, dark); text size, which adds on top of the phone's own and never passes 200%; notifications, one switch each, and a row «القمر» that opens the moon's reminders; «ما نحفظه عنك»; «المحجوبون»; delete the account; and last, the group «التحديث» (U7, U8).
- **A4 sign-in:** Google and Apple. Shown only when needed. Keeps the name and the questions only.
- **A5 رأيك:** a form: the kind (خلل، اقتراح، غير ذلك), the text, an optional way to reply. Works signed out and is sent later if there is no connection.
- **A6 الآراء:** the panel for feedback, seen only by moderators and the owner: a list by state (جديد، قيد النظر، تم) and kind, and one item with a note for the readers (A6b).
- **A7 قواعد البيت, A8 عن البيت** with «مصادر النص والصوت».
- **A9 ما نحفظه عنك:** what is kept with us, on the phone, and never; then the group «ما نعدّه». Counting is **on from the first day** (round 3); the «ساعدنا بتحسين البيت» switch turns it off. Under it, in plain rows: what is counted, the words of searches that found nothing, what the counting tool records by itself (the country and the region among it), and that people who hold a role are never counted.
- **Profile pictures (A1c, A1d):** section 8e.

## 8b. The owner's page and the app's own lines

**إدارة البيت (O1 to O8).** One row on top of الإعدادات, seen only by owners and «مشرف أول».
- **Accounts and roles:** owners browse and search everyone (O3); a «مشرف أول» only searches (O3b). A person's page (O4) sets the role as one choice. Taking a role away asks once (O4b). Only the top owner can remove an owner (O4c). Every change is in a record (O5). A role takes effect at once.
- **What is open (O6):** each part («دراسة», ضِياء, فُرقان) is مغلق, لأشخاص or للجميع. People are chosen on their own page. A closed «دراسة» stays visible with a lock (Q8L); when a part opens for a person, the lock simply goes (H1d).
- **What the owner sets:** the question subjects (O7), the radio's stations and the announcement line (O8).

**Lines under the main page's head.** One at a time, in this order: the update (U1 to U5), a role given (H1e), the line about usage data (H1f).
- **The update:** for the app handed out as a file. A line when a version is ready, its progress, a sheet before Android's own question, a full screen when an update is required, and what went wrong if it fails.
- **Usage data:** counting is on by default. One line says so, from the second time the app is opened, and stays until one of its two buttons is pressed: «افتح الإعداد» or «حسنًا».
- **The update outside the app:** one notification that changes in place (U6), on the channel «تحديثات البيت», and a row in الإعدادات with six states (U7, U8).

Reporting and blocking need an account: for a visitor they open the sign-in sheet.

## 8c. The moon page (H4 to H10)

Opened by the moon on the main page. Always dark. Everything is computed on the phone for the chosen city; the numbers on the board are one real night (Amman, 23 December 2026). The exact rules and words are in `DESIGN-ANSWERS-v10.md`, "The moon page".

- **H4 tonight:** the phase, «الليلة n من <الشهر>», how much is lit and how far; where the moon is now, with «دلّني»; when it rises, its highest, when it sets; five doors; the city; the bell.
- **H5 the month:** every night with its moon, the five named nights, a card for the chosen night. The month has its known name and no year, and one line says the count can differ by a day from the official calendar.
- **H6 the next crescent:** the horizon at sunset drawn to scale, the facts, one honest line about seeing it.
- **H7 where it is now:** a compass that turns with the phone, and how high to look.
- **H8 with the sun:** when each is up, where each rises and sets and how high it goes (the sky from above), and how much later the moon rises each night, with the autumn week when it rises close to sunset.
- **H9 why it changes:** the sun's light, the earth and the moon from above; then the moon's road among the stars.
- **H10 notable moments:** in time order, only what can be seen from the city.
- **H4b** the city, **H4c** three reminders, each off until turned on.
- A night begins at sunset. Night 1 is the first evening after the conjunction on which the moon sets after the sun. The app shows the sky, not a ruling.

## 8d. Sizes, the phone on its side, tablets, large text (Z1 to Z10)

The rules are in `DESIGN-ANSWERS-v10.md`, "Sizes". In short:

- Screens from 320 dp wide. Everything but the reader sits in a column at most 560 dp wide. Nothing is locked to one direction.
- **Short screens** (under 480 dp of height): scrolling screens scroll; screens with pinned parts use their short form (Z3, Z4); the main page puts قُرآن beside the three rows (Z1).
- **The reader** fills the width and scrolls (Z2). **Sheets** are at most nine tenths of the screen and scroll inside (Z5). **Tablets** keep the column (Z6).
- **Text size** 100% to 200%. The Mushaf page never follows it; verses outside the page follow it to 150%. From 150% up, a pill moves under its title, a button moves under its words, buttons side by side stack, chips wrap (Z7 to Z9).
- **Tap targets** 48 by 48 dp, and two targets never share their 48.
- All of it was tested on the board: `TEST-REPORT.md`.

## 8e. Profile pictures (A1c, A1d)

- A person chooses a picture from 36 drawn for the app, in four groups: «رجال», «نساء», «صغار», «من الطبيعة». No photos, no uploads.
- Women are drawn with their hair showing and with a hijab, side by side. The set welcomes everyone and takes no side: no picture is a symbol of a cause, a country or a group.
- Only the app's own colours. Drawn without eyes or mouths; a set with eyes is ready if the owner prefers it.
- Until a person chooses, their letter shows. The picture shows wherever the letter did.
- Files: `brand/avatars/`.

## 9. Outside the app

| Item | What it does | Status |
|---|---|---|
| Widget قُرآن (medium, large) | A search field (opens the search with the keyboard up) and doors into the index: الفهرس, الأجزاء, المرجعيات. Large adds the recent searches. No «تابع» | Build now |
| Widget إذاعة القرآن (small, medium) | The station and the dial; the dial plays or stops in place | Build now |
| Widget القمر (small, medium) | Tonight's phase, the night of the month with its name, and when the moon rises and sets; always dark; opens H4 | Build now |
| Widget تلاوة اليوم | Not drawn any more: since 1 January the reading stands inside قُرآن's widget, as its card (G5) | Gone |
| Lock screen (iOS) | The radio, and قُرآن with «ابحث في القرآن»; drawn in white, tinted by the system. The daily reading's ring is later | Build now, without the ring |
| Notifications | A live started («انضم»); the reminder asked for before a live; the reciter showing an ayah the person asked about; a new version of the app (U6); the moon's three reminders (H4c). Quiet by default. The channels by name: «بدء البث», «آية سألتَ عنها», «القمر», «تحديثات البيت», «إعلانات البيت», «التشغيل». Round 5: the reading's two, the quiet one and the alarm's own, with the channels «تلاوة اليوم» and «منبّه التلاوة» (T6) | Build now |
| The live in the background (L7) | One notification and lock-screen control: the live's title, its state and the ayah, with «اكتم الصوت» and «غادر» | Build now |
| Radio in the notification and lock screen | Title is the surah on air, one stop button, «على الهواء» | Build now |
| Shortcuts (long press) | ابحث في القرآن, الفهرس, إذاعة القرآن. «تلاوة اليوم» is later | Build now |
| App icon | The lit door (below) | Build now |

Widgets refresh on events (a station change, sunset, moonrise), not on a timer.

**The logo: the lit door.** Chosen 23 December. An arch, a threshold line, and a door inside the arch that is filled.
- On yellow or on white it is one colour, black: `brand/svg/mark.svg`.
- On black the arch is white and the door is yellow (#FFD43B), like a lit doorway: `brand/svg/mark-lit.svg`. This is the iOS dark icon, the dark splash and the dark lockup.
- App icon: the black mark on yellow (#F2B705). Themed and tinted icons and the notification icon use the one-colour mark.
- 108 grid, stroke 7, round caps. Android resources are in `brand/android/res` (adaptive icon with monochrome layer, splash for Android 12 and up with a `splash_door` colour for night, notification icon, colours). PNGs for the stores are in `brand/png`.

### 9a. The widgets as built, and a widget's settings (G5 to G8)

Added on 1 January. Where this differs from the lines above, this wins.

- **Three widgets:** قُرآن, the radio, the moon. Each is drawn at the board's room, 324 wide, and at the room a real phone gives, about 400. A part grows with the room, by the widget's width over `measure.widgetRoom`, up to `share.widgetGrowMost` more.
- **قُرآن (G5):** the search; the card of «تلاوة اليوم» (the hizb in hand, the page to go on from, the next recitation and its time; before the person has begun, «ثلاث تلاوات في اليوم ، حزب في كل تلاوة»); the three doors; the recent searches. As the room shrinks the recent searches go first, then the doors, then the card; in the least room the doors stand in for the card, without icons. The field is never taller than 56.
- **The radio (G6):** the dial stays. The button is 0.34 of the dial and it alone plays; everything else opens the radio's page; the gear opens the settings. A medium one adds what is on now and what is next.
- **The moon (G7):** the Moon page's sky, always dark, as built.
- **A widget's settings (G8):** one page for the three. The widget on top over the person's own wallpaper; under it «القارئ», «اللون» (six, each with a disc of its colour), «شفافية الخلفية» in steps of 20% with its value, «حجم الخط», the switches «تلاوة اليوم» and «النجوم حول القمر», and «خلفية تناسب هذا اللون». Nothing changes until «تم».
- **A clear ground:** the pieces inside keep at least 0.6 of their own ground; words that stand on the ground itself take the phone's label colour from 60% clear, and a soft shade when they are light.

### 9b. Wallpapers (P1 to P4)

Added on 1 January, by the general supervisor's word.

- **What they are:** twenty wallpapers inside the app, drawn by it at the phone's own size. Four designs in each of the four widget grounds, «نجوم», and the three skies of «تلاوة اليوم». Files: `brand/wallpapers`.
- **The rule:** the upper 0.62 of each is its ground alone, the exact colour of the widget ground of the same name, so a widget of that colour has no edge. Everything drawn is in the lower part.
- **The pages:** a shelf with the grounds as chips (P1); one wallpaper whole, with the house's three widgets on it in the matching colour (P2); where it goes, the home screen, the lock screen or both, with «لوّن ودجات البيت مثلها» (P3).
- **Ways in:** «الخلفيات» in الإعدادات (A3b); «خلفية تناسب هذا اللون» in a widget's settings.
- **A phone that lets no app set its wallpaper** saves it to the pictures and says how to set it.

### 9c. Verses as a short video (V1 to V6)

Added on 1 January, by the general supervisor's word. **Before it is built, the owner settles two things:** the house's rule that a verse is shared as plain text alone, and the terms of the recitation for a clip that a person posts (`DESIGN-ANSWERS-v10.md`, round 6).

- **The way in:** «شارك» on the ayah bar opens «نصًّا» or «مقطع فيديو» (V1). One ayah or a run in one surah.
- **Setting it up (V2):** the clip is seen and heard before it is made. Six designs (V3); the ayahs; the reciter; the shape, «طولي ٩:١٦» first; «تتبّع الصوت», word by word, ayah by ayah, or none; the house's name at the end.
- **The verse:** from the verse data, in the printed page's letters, whole; a long one passes in turns of up to five lines that follow the recitation. Nothing is drawn over it. No music and no effect.
- **Making it (V4, V5):** on the phone, 1080 × 1920, 30 pictures a second, H.264 with AAC, MP4, up to three minutes. Then «شارك» through the phone's own sheet, or «احفظ في هاتفك». The app uploads nothing and keeps no copy.
- **Its states:** the recitation not on the phone yet (V6), no connection for that, the making paused when the app leaves the front, no room, a damaged file, too long.

## 10. Design tokens

| Token | Light | Dark |
|---|---|---|
| bg | #FFFFFF | #0B0B0C |
| surface | #F2F2F0 | #1A1A1C |
| surface2 | #E8E8E5 | #242426 |
| line | #8A8A88 | #6B6B6D |
| lineSoft | #E2E2DF | #2A2A2C |
| text | #0B0B0C | #F2F2F0 |
| textMuted | #5F5F5C | #A0A09C |
| accent | #F2B705 | #FFD43B |
| onAccent | #0B0B0C | #0B0B0C |
| accentInk (text or thin line that carries the accent) | #0B0B0C | #FFD43B |
| accentTint / onAccentTint | #FCEFC2 / #5A4300 | #3A3110 / #FFE89A |
| searchHighlight | #FCE29A behind black text | none; the text turns #FFD43B |
| searchResultAyah (size / line height) | 0.75 P / 1.9 | same |
| danger | #B3261E | #F2B8B5 |
| mushafPage: paper / ink | #F8F3E7 / #0B0B0C | #121214 / #E8E4D8 |
| mushafPage: muted / line | #5F5F5C / #D9D5CA | #A0A09C / #3A3A3D |
| mushafPage: neutral (a selected ayah, the surah band) | #E8E4D8 | #2C2C30 |
| mushafPage: recited / shown, with its ring | #FCEFC2 / #FCE29A, #0B0B0C | #3A3110 / #3A3110, #FFD43B |

- Type: IBM Plex Sans Arabic for the app's words, weights 400 and 500, in thirteen styles: display 28, title 20, count 17, subhead 15, body 15, button 14, field 14, label 13, chip 13, metaStrong 12, meta 12, captionStrong 11, caption 11 (K5). The Mushaf font for every word of the Quran.
- Radius, ten names: band 4, small 8, inner 12, option 16, bar 18, card 20, sheet 24, mainRow 28, mainSquare 32, pill (K3).
- Lines: 1 for every line, 1.5 for what is on now or chosen, 2 under the chosen index tab and for the rings.
- Spacing: the steps 2, 4, 6, 8, 10, 12, 14, 16, 20, 24, 32, 40, 48. A card has 12 inside and 8 after it; a sheet 16, with 8 above its handle; a row 10 and 12; the main page's rows are 12 apart.
- Shadows, three: the thumb of a segmented control; what floats over content (the ayah bar, a line of confirmation, the player bar, the dock, the return pill); a sheet or a menu. The app is otherwise flat (K3).
- States (K1, K2): pressed is a wash of 10% of the ink on the component's fill; focus is a ring of accentInk, 2 wide and 2 away, outside the component; a disabled button is surface, lineSoft and textMuted. Only buttons are ever disabled.
- Tap targets 48, and two targets never share their 48. Icons 14, 16, 18, 20, 22 and 28, stroke 1.75.
- Verses outside the page: sizes as parts of P (the page's letter size), the gap between words 0.14, line height 1.9, a verse from page 1 at 4/3. In `tokens.json` under `verseSize`.
- Profile pictures have their own six tones for each theme, in `tokens.json` as the six `avatar` colours.
- Round 5 added, in groups that were already there: the text style `clock` (56, for the alarm's page); the measures `avatarMini` 20, `alarmButton` 56, `sunDisc` 48, `voiceRing` 4, `voiceBar` 16, `voiceBarRest` 3; five numbers of the chat and one of the live.
- 1 January added, in groups that were already there: in `colorFixed`, the two widget grounds with their pieces (`widgetPaper`, `widgetPaperPiece`, `widgetLamp`, `widgetLampPiece`, `widgetLampMuted`), `wallLampTone`, `starCool` and `starWarm`; in `measure`, `widgetRoom` 324, `widgetDoor` 40, `widgetFieldMost` 56, `colourDisc` 16, `hizbCircle` 36, `starSmall` 0.6, `starLarge` 1.8, `starClear` 24; in `share`, `widgetDialButton` 0.34, `widgetGrowMost` 0.3, `widgetPieceLeast` 0.6, `widgetShadeFrom` 0.6, `wallPlain` 0.62, and six parts of a clip (`clipSafeWidth`, `clipSafeTop`, `clipSafeBottom`, `clipVerse`, `clipHead`, `clipMeta`). The wallpapers and the clips use colours that were already named.
- Motion only to explain where something went. Respect reduced motion.

`tokens.json` in this package holds these values for both themes, with spacing, line widths, the components' measures, motion, elevation, the Mushaf page's light and dark colours, and verse sizes. `tests/tokens_check.py` measures the board and fails when a value on it has no name in that file, so the two cannot drift. `ICONS.md` lists every icon. `COPY.md` lists the words on each screen, taken from the board. For a component's size, read `measure` in `tokens.json` first, then the CSS inside `board/index.html` for anything it does not name. `DESIGN-SYSTEM.md` from v9 is older than this brief and is not in the package. If two files disagree, the board and this file win.

## 11. Screens

Codes match the board. Every screen exists in light and dark.

| Area | Codes |
|---|---|
| Main page | H1, H1b (a live is on), H1c (signed out), H1d (a part opened), H1e (given a role), H1f (counting is on), U1 to U5 (the update), U4b, U4c (the required update's other states), U6 (its notification) |
| The moon | H4 (tonight), H4s (the sky as built), H4b (the city), H4c (reminders), H5 (the month), H6 (the next crescent), H7 (where it is now), H8 (with the sun), H9 (why it changes), H10 (notable moments) |
| قُرآن | Q1, Q1b, Q1c (index tabs, the shelf); Q6, Q6b, Q6c (search); Q2 (the reader), Q3, Q3b, Q3c, Q3d (the ayah bar, add to a study), Q4, Q4b, Q4c, Q4d (listening, the button while it loads, the dock while it waits), Q5 (settings), Q10, Q10b (downloads), E1, E2 |
| قُرآن, study (`STUDY.md`) | Q8, Q8b, Q8c (one ayah: its words, the verses like it, in my studies), Q8L (closed); C1, C1b (a word's places, a root's forms), C2 (written shapes), C3 (what stands beside it), C4 (the language), C4b (the books of the language, later), C5 (place by place); Q7, Q7a, Q7b, Q7c, Q7e (the advanced search, compare); Q9, Q9b, Q9c, Q9d, Q9e (a study, its ayahs, its findings, a finding, a new study) |
| ذِكر | W2, W2b, W2c (the reading's card in its states), W2d, W2e (listening to the live without entering), X1 (notification permission), E3 (offline); R1 to R3 (radio) |
| تلاوة اليوم | T0 (the first opening), T1 (the page), T2 (in the Mushaf), T3 (done), T4, T4b (the settings, one recitation), T5 (the alarm's page), T6 (notifications), T7 (the leaves), T8 (start from another hizb) |
| Live, listener | L3a (reading), L3c, L3k («في البث»), L3d (scrolled), L3e (ask), L3f (sent), L3g (join request), L3h (unsure), L3i, L3j (chat while reciting), L4a (break), L4b (keyboard), L4c (on the stage), L4d (chat off), L4e, L4f (a message's menu), L4g (writing an answer), L4h (naming), L4i (brought to the answered message), L5 (ended), L6, L6a, L6e (joining, lost, back), L6b (reciter away), L6c, L6d (stopped, removed), X2 (microphone permission), L7 (background) |
| Live, moderator | M1 (reading), M2, M2b (nudge), M3, M3b, M4 (tracking), M5 (stage), M6 (chat), M7 (reports), M8 (reciter away) |
| Live, reciter, phone | S0 (ذِكر for a reciter), S1 (new live), S2, S2b, S2c (check), S3, S3b, S3c, S3d (reciting), S3e, S3f (cut off, heard again), S4 (break, page), S5 (room), S6, S6b (questions), S7 (end) |
| Live, reciter, desktop (later) | D1 (reciting), D2 (break) |
| حسابي | A1, A1b, A1c (your picture), A1d (pictures in a live), A2, A3, A3b (the language and the wallpapers), U7 and U8 (the update row), A4, A4b, A5, A6, A6b, A7, A8, A9, E4 |
| The owner's page | O1, O2, O3, O3b, O4, O4b, O4c, O5, O6, O7, O8, O8b (the announcement as a notification) |
| Sizes | Z1 to Z5 (the phone on its side), Z6 (a tablet), Z7 to Z9 (text at 200%), Z10 (320 dp) |
| The printed shape | Q6r, Q8r, Q9r, L3ar, L4ar (pictures) |
| Measures and states | K1, K2 (states), K3 (shadows, lines, corners), K4 (the Mushaf page's colours, the surah band), K5 (text styles, icon sizes), K6 (the chat's pieces), K7 (the voice is seen) |
| Outside the app | I1 to I4, G3, G4, N1; G5, G6, G7 (the three widgets as built), G8 (a widget's settings); G1, G2 (the older widget drawings) |
| Wallpapers | P1 (the shelf), P2 (one, with the widgets on it), P3 (where it goes), P4 (all twenty) |
| Verses as a short video | V1 (share), V2 (set up), V3 (the six designs), V4 (being made), V5 (ready), V6 (the recitation is not on the phone) |
| The language | F1 (the question), F2 (English as built) |

Each screen also needs its loading, empty, error and offline states in the same language; the pattern is drawn in E1 to E4. Offline: قُرآن and المرجعيات work; the radio and the live say they need a connection.

## 12. Changed

**30 December, rounds 4 and 5**

- **The chat.** A long press opens a message's menu, with «ردّ» first; the ⋮ stays. An answer carries what it answers inside it. Names from a short list after «@». «أعجبني» on the row, «لم يعجبني» in the menu. Two yellow tags for the person holding the phone.
- **The live's page.** «في البث» says what is recited, then who is heard. A cut is a tinted line that stays; a return is a dark line that passes. The dock of a live ends its sound at its end.
- **«تلاوة اليوم» is designed and to build** (6.1). The «قريبًا» card is gone.
- **The main page has two places.** ضِياء and فُرقان are not on it.
- **Round 4.** The required update while it downloads and when it stops (U4b, U4c). The play button while it loads (Q4c). The launcher icon and the splash mark redrawn inside the safe circle: they were outside it, and the board's caption was wrong.
- **Words.** «ادخل البث» where the board said «انضم للبث». «القارئ: » and the name. No tag follows a person's gender.
- **Files.** New names in `tokens.json`, all inside groups the generator already reads. Nine icons in `ICONS.md`. The token check holds 80 pins and looks for the 39 values the generator's tests expect today.

**23 December, round 3, point 4: the theme**

- `tokens.json` and the board say the same, and a check keeps them so (`tests/tokens_check.py`). The spacing roles are corrected: a card 12 and 8, a sheet 16.
- Every value the board uses has a name: five more text styles, three line widths, ten corners, six icon sizes, the components' measures, the Mushaf page's eight colours.
- The states are drawn (K1, K2). Pressed is a wash of the component's own ink. The focus ring sits outside the component. A disabled button carries no yellow.
- The three shadows are drawn where they belong (K3). The surah band inside the page is drawn as built (K4).
- Small measures were made even across the board: odd corners, lines, text sizes, spacings and icon sizes moved to the nearest named value. The list is in DESIGN-ANSWERS, round 3, point 4.

**23 December, round 3, the moon, the tests, the pictures**

- Usage data is on by default. The line on the main page and the page «ما نحفظه عنك» say so in words meant to be exactly true; «لا موقع» is gone.
- The update has a notification and a row in الإعدادات with six states.
- Five screens are shown with the real page fonts. Added rules: the gap between words 0.14, line height 1.9, page 1 at 4/3, the end-of-verse mark stays with its word.
- The moon page is designed: seven screens, read with the sun and the stars.
- Every screen was tested at four widths and three text sizes, light and dark. The player bar was redrawn with full-size targets; rules for short screens, tablets and large text were added.
- Profile pictures: 36 in four groups, in the app's own colours. Women with their hair showing and with a hijab, side by side.

**23 December, round 2**

- The owner's page is drawn: roles on five levels, accounts, a record of changes, what is open, the question subjects, the stations, the announcement.
- Sign-in is followed by choosing the name people see. Owners and «مشرف أول» also see the full name.
- Parts of the app can be closed, open for some people, or open for everyone. A closed «دراسة» shows a lock.
- The app handed out as a file has an update line. One quiet line points to the usage-data switch.

**23 December, the answers to Claude Code's 29 points**

- Listening in the Mushaf stays: a floating ayah bar (استمع، انسخ، شارك، علامة، المزيد), one player bar, one dock for all sound, «التنزيلات».
- The page follows the app, with «لون الصفحة». One printing, so no «شكل المصحف». «بحث ذكي» is gone; «طابق التشكيل» is in.
- The chat is off until the reciter turns it on, at any time. No slow mode, nothing refused, 300 characters. Members can report and block; moderators get «البلاغات».
- A live whose reciter is away stays open while a moderator is in it.
- A live can be listened to from ذِكر without joining it; that person counts as a listener.
- Moderators can ask. A live can repeat. Times follow the listener's clock. TikTok and «الموضوعات» are hidden.
- Feedback is a form with a panel for moderators. The trust mark is gone. Text size adds on top of the phone's. Consent is one switch in settings.
- The radio reads what is on air from Firebase. The desktop console is later.

**23 December, earlier**

- قُرآن is a research place. Removed: «مكية / مدنية», «تابع», the memorizing helper (Q8b), the «عند فتح قُرآن» setting.
- Search results became a compact flat list. «كما كتبتها» and «وسّع البحث» left the basic search; «بحث متقدّم» opens Q7.
- The daily reading (T1 to T4) and everything that hangs on it moved to later.
- The قُرآن widget, lock-screen widget and shortcuts start from search, not from «تابع».
- The live's server runs on the team's MacBook for now (7.12).
- The logo is the lit door. Speakers in the live are the strip (L3a).

**Since v9**

- The courtyard with wings became four places on one simple page.
- المجتمع, public questions and threads, «اسأل المشرفين», member pages and the old moderation suite are removed.
- The universal recitation player (المرتّل) is gone. Listening is the radio and the live.
- The live moved from "on TikTok with a schedule" to a live room in the app, with TikTok as an option.
- The stage holds nine (was four). Questions are an ayah and a subject (was free text). Flagging a mistake is for moderators only («نكز»).
- The two-hour space after a live is now a switch the reciter sets when ending.
- حلقات (many communities), giving and meals are not part of this release.

### 1 January 2027, round 6 and the new work

- **Study is redrawn** and has its own file, `STUDY.md`: one ayah (Q8 to Q8c), one word (C1 to C5), the advanced search (Q7 to Q7e), studies and findings (Q9 to Q9e). The reader's switch is gone. Collections become studies.
- **The widgets** are drawn from what was built, at two sizes, with their settings page (G5 to G8, section 9a).
- **Wallpapers** inside the app (P1 to P4, section 9b). **Verses as a short video** (V1 to V6, section 9c), which waits for two answers of the owner.
- **Round 6's frames:** the sky as built (H4s), the language question (F1), English as built (F2), the language and the wallpapers in الإعدادات (A3b), the announcement as a notification (O8b), the dock while it waits (Q4d), the sixty hizbs (T8).
- **The paper is `#F8F3E7`.** New names in `colorFixed`, `measure` and `share`; no new group.
- **Fourteen icons** from Lucide's own files.

## 13. Open questions

1. For the owner, fourteen choices, six of 1 January and eight of round 5, each drawn with a pick so nothing waits; and four things that only the owner can settle, two of them before the video is built: DESIGN-ANSWERS, "Still open".
2. Page 2's scale in the real fonts: not in the kit; measure it.
3. Does Tilawa run on iOS, and later on the reciter's desktop? If not, which device listens.
4. The voice server: confirm the choice (7.12), and where it moves after testing on the MacBook.
5. The radio from Firebase: the shape of the value and who updates it. Engineering's to design.
6. First launch: the language question (F1) is its first page, and the name people see (A4b) comes at sign-in. Anything more is not designed.
7. ضِياء and فُرقان: content and design.
8. The desktop console (D1, D2).
9. The «تلاوة اليوم» shortcut is not drawn. Its widget is gone: the reading stands inside قُرآن's widget.
10. The English pages were not set on the board: the rules are in DESIGN-ANSWERS, round 6, part C.
