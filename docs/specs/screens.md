# Screen walkthrough: what we agreed per screen

The owner and Claude go through every screen to agree what it shows, where its data comes from, its states, and where each action leads. The design, `design/v10/`, is the visual source of truth; these pages record the decisions on top of it. Open design questions go to [design-requests.md](../design-requests.md).

## Design v10: the screens as built


Each screen's decisions are written in its place's page when it is built.

The page grew to 34,000 words, so on 26 December 2026 it was divided by place, its words unchanged. A reference in the code or in another document to `docs/specs/screens.md` and a section's name is found here:

| Part | Its sections |
|---|---|
| [The main page and the one history](screens/main-page.md) | The main page (H1, H1c) and the app's one history · The row on air (H1b) · One history |
| [Listening: the dock, the player bar, the radio's sound](screens/listening.md) | The dock (Q4b) · The player bar in the reader (Q4) · «استمع حتى» and «مؤقت النوم»: what the player does (Q5's two listening rows) · The radio: what its player does (the sound under R1, W2c and the dock) · One sound: the recitation and the radio never play together (ADR 0038) · The two listening rows (Q5) |
| [The reader](screens/reader.md) | The reader's bars (Q2) · The reader's bars hide by themselves (Q2, Z2) · «إعدادات القراءة» (Q5) · The radio on the Mushaf page · The ayah bar, «علامة» and «أضف إلى مجموعة» (Q3, Q3c, Q3d) |
| [قُرآن: the index, the search, the downloads](screens/quran.md) | The index, سورة and الجزء (Q1, Q1b) · The search before typing, and a typed place (Q6c, Q6b) · The results of a search (Q6, Q6r, the results of Q7) · «التنزيلات» (Q10, Q10b) |
| [The shelf and notes](screens/shelf.md) | Studies, which collections are since 1 January 2027 · «المرجعيات»: the shelf's tab, and one collection opened (Q1c, Q9, E1) · Notes (Q3b's «ملاحظة», Q1c's «ملاحظاتي», E1) |
| [«دراسة»](screens/study.md) | The ways in · An ayah and its words (Q8) · The ayahs like it (Q8b) · A word and its places (C1, C1b) · How the Mushaf writes a word (C2) · What stands beside a word (C3) · Two words compared (Q7e) · «الآيات المتشابهة», of the whole Quran (Q1c) · The advanced search (Q7a, Q7, Q7b, Q7c) · The walk, one place at a time (C5) · «إلى دراسة» |
| [A clip of ayahs: «مقطع فيديو»](screens/clip.md) | Where it is offered (V1) · The page (V2) · The verse · The sound (V6) · Making it, and after (V4, V5) |
| [The shell: failures, page changes, shapes of screen, the update](screens/shell.md) | A failure no page answers: the shell's line · One page gives way to the next · Every shape of screen: the column, the phone on its side, sheets (Z1, Z5, Z6) · The app's own update (U1 to U6) |
| [حسابي and الإعدادات](screens/account.md) | حسابي, الإعدادات (a short list, and the pages «المظهر», «عرض الآيات وأسماء السور» and «القمر»), «عن البيت» and the sources (A1, A3, A8, U7, U8) · «الخلفيات» and a wallpaper (P1 to P4) · A person, as drawn: the circle, the 36 pictures, the role's tag, the picker, the account's head and a person's row (A1, A1b, A1c, A1d, O3, O4) |
| [The Moon](screens/moon.md) | The Moon page, tonight, and the city (H4, H4b) · How a month is named · How the month is counted («بداية الشهر», on the Moon's page of settings) · The moon's reminders (H4c) · Where the moon is now (H7) · The moon's month, night by night (H5) · The next crescent (H6) · The moon with the sun (H8) · Why the moon changes (H9) · The moon's notable moments (H10) |
| [ذِكر, the radio and the lives' schedule](screens/dhikr.md) | ذِكر (W2c), with the radio's card that plays in place · ذِكر's live part (W2, W2b, W2c, E3, X1) · «مواعيد البث», the page of every live · The radio's own page (R1), «إذاعة القرآن» · The radio's settings (R3), «إعدادات الإذاعة» · The radio's dock |
| [«تلاوة اليوم», the daily reading](screens/daily-reading.md) | The rules: the recitations, their times, the hizb and the place, what calls · The card on ذِكر (W2c) · The first opening (T0) · The day (T1) · A hizb finished (T3) · «أوقات التلاوة» (T4), a recitation's sheet (T4b), the leave to notify (T7) · In the Mushaf (T2) · The calls on the phone: the quiet one and the alarm (T5, T6) · What is kept |
| [Outside the app](screens/outside.md) | The icon's shortcuts (G4) · The widgets of قُرآن, the radio and the moon (G1, G2) |
| [The live](screens/live.md); heard without entering, not built yet: [a live heard beside](live-heard-beside.md) | The live's pieces, as drawn: the live's card, a live to come, the schedule's rows, the stage as a strip and as a grid, the round button and the bottom row, the warning line, the reciter's line |

A new screen is written in its place's page, and its section is added to this table.

## The numbered sections of the designs before v10

Sections 1 to 13 of this page were the decisions on designs v5 to v8. They left the tree on 28 December 2026, when what still stands of them had its place elsewhere. A comment in the code or in an older document that says `screens.md §n` is read by this table; the sections themselves are in the history, at commit `212fe3aa`.

| Section | What stands of it, and where |
|---|---|
| §1 Home, §3 الذكر, §6 الأبواب, §7 the door pages | Nothing in the app. What the owner may want back is in [the plan](../plan.md), "Later, not in this version" |
| §2 Moon | [The Moon](screens/moon.md); which moments are listed is under "The moon's notable moments (H10)" there |
| §4 Mushaf, listening, Hizb | [The reader](screens/reader.md), "Where the reader is". The hizb reading was ended by design v10 |
| §8 الضياء | [The plan](../plan.md), "Later, not in this version"; its counts are proven in [station-6-counts.md](../content/station-6-counts.md) |
| §9 المحفوظات | [The shelf and notes](screens/shelf.md) |
| §10 البثوث | [The live](screens/live.md) and [ذِكر](screens/dhikr.md) |
| §11 the index and the search | [قُرآن](screens/quran.md) and [the search's rules](search-rules.md) |
| §12 Settings, the place | [حسابي and الإعدادات](screens/account.md); the approximate place and the city, [the Moon](screens/moon.md) |
| §13 The study engine | [ADR 0012](../adr/0012-study-engine.md) and [the search's rules](search-rules.md) |
