# Screen walkthrough: what we agreed per screen

> **Design v10 (ADR 0036) replaces the screens these decisions were written for.** What still stands: the Moon's rules (§2), the reader's places, and anything about the Quran's text. The home of v8, «تذكرة», the hizb, the community and the admin suite are ended or postponed; their sections stay as history until each v10 screen is built and its decisions are written here. The code of what ended left on 24 December 2026: the hizb reading's own place and the time with the Quran (neither was ever written by a handed-out version), «مكية» and «مدنية», and the doors line in the ayah's sheet.

The owner and Claude go through every screen to agree what it shows, where its data comes from, its states, and where each action leads. The design, `design/v10/`, is the visual source of truth; this page records the decisions on top of it. Open design questions go to [design-requests.md](../design-requests.md).

> **Design v8 (2026-12-02, ADR 0022)** replaces v7 as the UI; the v7 note below still holds where v8 does not change it.
>
> **Design v7 (2026-11-28, ADR 0018).** The UI now follows `design/` v7: four tabs, the mini player, and the v7 screens. The behaviour agreed below still stands; where v7 differs on fonts, word tap, «تلاوة», the player options, the search types, the first-APK features, the name or analytics, ADR 0018–0020 record the owner's decisions. Screen names below are the v5 ones.

## Design v10: the screens as built


Each v10 screen's decisions are written here when it is built. The sections after this one are the history of earlier designs. They cite the design files of their time (`design/SCREENS.md`, `DESIGN §n`, `DECISIONS #n`), which left the tree on 24 December 2026; what each name means now is in [the rules of copy and accessibility](../guides/copy-and-accessibility.md), §6.

The page grew to 34,000 words, so on 26 December 2026 it was divided by place, its words unchanged. A reference in the code or in another document to `docs/specs/screens.md` and a section's name is found here:

| Part | Its sections |
|---|---|
| [The main page and the one history](screens/main-page.md) | The main page (H1, H1c) and the app's one history · The row on air (H1b) · One history |
| [Listening: the dock, the player bar, the radio's sound](screens/listening.md) | The dock (Q4b) · The player bar in the reader (Q4) · «استمع حتى» and «مؤقت النوم»: what the player does (Q5's two listening rows) · The radio: what its player does (the sound under R1, W2c and the dock) · One sound: the recitation and the radio never play together (ADR 0038) · The two listening rows (Q5) |
| [The reader](screens/reader.md) | The reader's bars (Q2) · The reader's bars hide by themselves (Q2, Z2) · «إعدادات القراءة» (Q5) · The radio on the Mushaf page · The ayah bar, «علامة» and «أضف إلى مجموعة» (Q3, Q3c, Q3d) |
| [قُرآن: the index, the search, the downloads](screens/quran.md) | The index, سورة and الجزء (Q1, Q1b) · The search before typing, and a typed place (Q6c, Q6b) · The results of a search (Q6, Q6r, the results of Q7) · «التنزيلات» (Q10, Q10b) |
| [The shelf and notes](screens/shelf.md) | «المرجعيات»: the shelf's tab, and one collection opened (Q1c, Q9, E1) · Notes (Q3b's «ملاحظة», Q1c's «ملاحظاتي», E1) |
| [The shell: failures, page changes, shapes of screen, the update](screens/shell.md) | A failure no page answers: the shell's line · One page gives way to the next · Every shape of screen: the column, the phone on its side, sheets (Z1, Z5, Z6) · The app's own update (U1 to U6) |
| [حسابي and الإعدادات](screens/account.md) | حسابي, الإعدادات (a short list, and the pages «المظهر», «عرض الآيات وأسماء السور» and «القمر»), «عن البيت» and the sources (A1, A3, A8, U7, U8) · A person, as drawn: the circle, the 36 pictures, the role's tag, the picker, the account's head and a person's row (A1, A1b, A1c, A1d, O3, O4) |
| [The Moon](screens/moon.md) | The Moon page, tonight, and the city (H4, H4b) · How a month is named · How the month is counted («بداية الشهر», on the Moon's page of settings) · The moon's reminders (H4c) · Where the moon is now (H7) · The moon's month, night by night (H5) · The next crescent (H6) · The moon with the sun (H8) · Why the moon changes (H9) · The moon's notable moments (H10) |
| [ذِكر, the radio and the lives' schedule](screens/dhikr.md) | ذِكر (W2c), with the radio's card that plays in place · ذِكر's live part (W2, W2b, W2c, E3, X1) · «مواعيد البث», the page of every live · The radio's own page (R1), «إذاعة القرآن» · The radio's settings (R3), «إعدادات الإذاعة» · The radio's dock |
| [The live](screens/live.md); heard without entering, not built yet: [a live heard beside](live-heard-beside.md) | The live's pieces, as drawn: the live's card, a live to come, the schedule's rows, the stage as a strip and as a grid, the round button and the bottom row, the warning line, the reciter's line |
| [The designs before v10](screens/before-v10.md) | The numbered sections 1 to 13 of the earlier designs |

A new screen is written in its place's page, and its section is added to this table.
