# البيت v10: answers to the design requests

For Claude Code. This answers every point of `docs/design-requests.md`, section "v10: questions for the designer (23 December 2026)", with the same numbers. **Round 2** (the owner's page, the update notice, the line about usage data, and two small points) is answered in its own part near the end. The owner chose each answer on 23 December 2026; where a point needed no choice, the designer decided and says so.

**How to use this file**

- Each "Meanwhile" in the requests file ends here. Build what this file says.
- The board and `BRIEF-v10.md` now match this file. Every answer is drawn; the table at the end says where. If something still differs, this file wins on behaviour and the board wins on look.
- Arabic words given here are final.

---

## A. The owner's rulings

### 1. Listening in the Mushaf stays

**The ayah bar (Q3).** The bar floats beside the selection, as built. It is not at the bottom.

- Five buttons, in this order: **استمع** (the filled one), **انسخ**, **شارك**, **علامة**, **المزيد**.
- «المزيد» opens a sheet titled with the ayah («البقرة ١٥٢») holding **ملاحظة** and **ادرس**. For a selection of several ayahs it holds ملاحظة only.
- «علامة» saves the ayah at once and turns into «محفوظة»; a second tap removes it. The confirmation line carries «أضف إلى مجموعة», which opens the list of collections with «مجموعة جديدة». There is no «مجموعة» button on the bar.
- There is no download on the bar or in «المزيد».
- Everything else stays as built: the bar sits above the selection, or below it near the top of the page; it never covers the selected ayah; it shows only on a page that holds part of the selection; an open sheet hides it; one ayah plays from it onwards and several play exactly those.
- At large text the bar wraps to two rows and still never covers the selection.

**The player.** One bar with everything, as built, above the page's footer while a recitation is under way.

- On it: the title («البقرة ، الآية ١٥٢»), repeat (off, the ayah, the surah), previous, play or pause, next, speed (١×, ١٫٢٥×, ١٫٥×, ٠٫٧٥×), and a visible **×** that stops the recitation and removes the bar. The long press that stopped it is removed.
- At large text the title goes on its own line above the controls, as built.
- **«استمع حتى»** and **«مؤقت النوم»** are two rows in reading settings (Q5), not on the bar.
  - «استمع حتى»: نهاية السورة (default)، نهاية الحزب، نهاية الربع، آية أختارها.
  - «مؤقت النوم»: متوقف (default)، ١٥ دقيقة، ٣٠ دقيقة، ٦٠ دقيقة. The same choices as the radio.
- The ayah being recited is lit with `accentTint` behind its whole words. A selected ayah keeps the neutral band (`surface2`). The reader turns to the recited ayah's page, as built.

**One dock, one sound.**

- Only one of these plays at a time: the radio, the recitation, a live. Starting one stops the others.
- One slot at the bottom of every screen shows whichever is playing.
  - The radio: the station, the surah on air, «على الهواء», and stop.
  - The recitation, outside the Mushaf page: «البقرة ، الآية ١٥٢», play or pause, next. A tap opens the Mushaf at that ayah.
  - On the Mushaf page the slot is the player bar above. If the radio is what is playing, the radio's dock sits in that same slot.
- One media notification and one lock-screen control, for whichever is playing.

**«التنزيلات».** The page stays as built: «صفحات المصحف» with its status and the network choice on top, then the recitation, with «نزّل كل القرآن» above the surahs.

- Two ways in: a «التنزيلات» row in the index's ⋮ menu (Q1), and a «التنزيلات» row in reading settings (Q5) with the status line under it.
- Removed: the download button beside the title, the «استمع دون اتصال» card in the index, and «نزّل تلاوة …» in «المزيد».
- The network choice («Wi-Fi فقط» or «أي شبكة») lives only on this page. Q5 no longer has its own Wi-Fi switch. *(Designer's choice.)*

### 2. Every verse in its printed shape

The real page fonts cannot be stored in the design package, so the check works the other way round: these are the rules, Claude Code builds the screens with the real fonts, and the owner sends the designer the screenshots.

`P` is the page's letter size on that phone: the one size at which a full printed line fills the page's width.

| Where | Size | Notes |
|---|---|---|
| Search results (Q6, Q7's results) | 0.75 P | Words flow and wrap; right aligned; not justified |
| Study, the ayah on top (Q8) | 1.0 P | |
| Study, the word rows (Q8) | 0.9 P | One word a row |
| Collections and notes (Q9) | 0.85 P | |
| The live's wheel, the ayah being recited (L3) | 1.0 P | |
| The live's wheel, the ayah before and after (L3) | 0.8 P | In `textMuted` |
| The break's fixed ayah (L4a) | 0.9 P | 0.75 P in the two-line form with the keyboard open (L4b) |

- **Line height:** start at 1.85 of the letter size and raise it until the marks of two lines never touch on the pages tested. Report the value you end on.
- **Highlight:** always whole words. A search match lights every word that holds it: in light, the `searchHighlight` band behind the word; in dark, the word itself in `accent`. The count line still counts matches.
- **The wheel's word by word:** recited words in `text`, the word being recited marked (the band in light, `accent` in dark), the rest in `textMuted`.
- **Text size:** verses outside the page follow the person's text size up to 150% and no further. The Mushaf page never scales.
- Until a page's font is on the device, Digital Khatt draws the verse at the same sizes.
- **To check:** Q6, Q8, Q9, L3a and L4a at 360 and 412 wide, at 100% and 200% text, light and dark. Send the screenshots to the owner.

### 3. One printing

«شكل المصحف» is removed from Q5. Reading settings now holds, in this order:

1. «الضغط على آية يفتح»: أدوات الآية (default)، الدراسة مباشرة.
2. «لون الصفحة»: كالتطبيق (default)، فاتح، داكن. See point 8.
3. «استمع حتى» and «مؤقت النوم». See point 1.
4. «أبقِ الشاشة مضيئة» and «أخفِ الأشرطة وحدها», as on the board.
5. «التنزيلات», with the status line.

If «الهوامش» still exists in the build, it stays as it is; v10 does not draw it.

### 4. Hidden for now

- **TikTok:** no switch in S1, no link in W2 or W2b, no mention in S2.
- **«الموضوعات»:** no row in Q1c and no tab in Q8.
  - Q1c keeps everything else: the collections, البحث المتقدّم, الآيات المتشابهة, ملاحظاتي and علاماتي.
  - Q8's tabs: الكلمات، المتشابهة، ملاحظاتي.

---

## B. قُرآن

### 5. «بحث ذكي»

Removed. The advanced search (Q7) stays as built, in v10's look: صيغ الكلمة، الكلمات، أين، استبعد, then **«طابق التشكيل»** as the last row, a switch. The built labels win over the board's. «اعرض ٤٢ آية», «البحث البسيط» and the line of conditions in force stay as built.

### 6. A tap on the page

- A tap on an ayah selects it. If the bars were hidden, it also brings them back.
- A tap on the selected ayah, or Back, clears the selection.
- A tap outside the words (the margins, between lines, the header and footer lines) hides or shows the bars.
- The bars hide by themselves after 4 seconds without a touch, and on a page turn.
- The bars never hide while an ayah is selected, while a sheet is open, or while TalkBack or VoiceOver is on.

### 7. The ayah bar and a full page

The bar floats beside the selection, as built (point 1). The board's bottom bar is withdrawn. The player keeps the bottom slot, so the two never stack.

### 8. The page at night

«لون الصفحة» in reading settings: كالتطبيق (default)، فاتح، داكن. The page follows the app until the person changes it.

- Only the paper and the ink change. Letters, lines and layout stay as printed.
- New tokens: `mushafPage.light` paper `#FBF8F1`, ink `#0B0B0C`; `mushafPage.dark` paper `#121214`, ink `#E8E4D8`.
- On the dark page the selection band is `surface2` and the recited ayah's band is `accentTint`, both from the dark theme.
- The frame of pages 1 and 2 keeps its own light and dark colours from the code.

### 9. Landscape and tablets

Nothing new is designed now.

- The reader stays as built: on any screen wider than it is tall, the page fills the width and scrolls.
- Every other screen, the live included, keeps the phone layout in a centred column at most 560 dp wide. Sheets are also at most 560 dp wide, centred.
- No screen is locked to one orientation.

### 10. The first download of the Mushaf's pages

As built, in v10's look. Nobody is stopped from reading.

- It starts by itself on Wi-Fi.
- On mobile data one sheet asks once: «نزّل صفحات المصحف», the size («نحو ٥٢ م.ب تُنزَّل مرة واحدة»), «ويمكنك تغيير ذلك من التنزيلات», then «نزّل الآن» or «على Wi-Fi فقط». Closing it without an answer remembers nothing.
- While the open page waits for its font, a quiet line under the reader's top bar gives the progress, with the built words.
- The full status and the network choice are in «التنزيلات».

---

## C. The live

### 11. Hidden gestures

Each of the three gets a visible way, and its long press is removed.

- **Leaving the stage (L4c):** a small text button «غادر المنصة» beside the microphone. It asks once: «تغادر المنصة؟», «غادر» or «ابقَ». A tap on the microphone only mutes or opens it.
- **Nudging at a chosen word (M2):** a tap on a word of the ayah being recited marks it, and the button reads «انكز عند هذه الكلمة». A tap elsewhere clears the mark, and the button goes back to «نكز القارئ», which nudges at the word being recited.
- **Acting on a message (L4a, M6):** a ⋮ at the end of every message, 48 dp to tap.
  - A member sees: «بلّغ», «احجب [الاسم]».
  - A moderator sees: «احذف الرسالة», «أوقف كتابته حتى نهاية البث», «أخرجه من البث».
  - On one's own message: «احذف».

### 12. Reporting

- «بلّغ» is one tap, with no reason asked. A line says «وصل بلاغك للمشرفين», with «تراجع» for five seconds.
- The message stays visible to the person who reported it.
- When three different people have reported a message, it is hidden for everyone until a moderator looks at it.
- **Moderators:** the tool row (M1) gets «البلاغات» with a count. It opens a list of reported messages: the text, who wrote it, how many reports. Each has quick actions: «أبقِها» (clears the reports and shows it again), «احذف», «أوقف كتابته», «أخرجه».
- **«احجب»:** the person who blocks no longer sees that person's messages, in this live and later ones. The list is in الإعدادات under «المحجوبون», with «ألغِ الحجب».
- **Reporting a person:** a tap on a person in "everyone in the live" (L3c) offers «بلّغ» and «احجب».
- Reports are deleted with the chat when the live ends.

### 13. States that are not drawn

**Joining.** The live's screen opens at once with its title, and «جارٍ الدخول» where the wheel will be. After 10 seconds without success: «تعذّر الدخول» and «أعد المحاولة».

**A lost connection (listener).** The pill in the top bar turns grey: «انقطع الاتصال ، نعيد المحاولة». The wheel holds and the buttons are off. On return: «عدت إلى البث» for three seconds. After 30 seconds: «تعذّر الاتصال», with «أعد المحاولة» and «اخرج».

**The stage is full.** The hand still sends the request. The line says «أُرسل طلبك ، المنصة ممتلئة الآن». Moderators see the request marked «المنصة ممتلئة» and can accept it once a seat is free.

**Muted, stopped or removed.** The person is always told, in one line.

| What the moderator did | What the person sees |
|---|---|
| Muted the microphone | «كتم المشرف ميكروفونك». They can open it again |
| Took them off the stage | «أنزلك المشرف من المنصة». The microphone turns back into the hand |
| Stopped them writing | The field is replaced by «أوقف المشرف الكتابة لك حتى نهاية البث» |
| Removed them | They return to ذِكر with «أخرجك المشرف من هذا البث». They cannot rejoin this live; its card says «لا يمكنك دخول هذا البث» |

**The microphone refused.** A person accepted onto the stage without the permission stays there muted, with «لا نستطيع فتح الميكروفون» and «افتح الإعدادات». For the reciter, the same line fails the check in S2 and the live cannot start.

**The tracking file (33 MB) in S2.** A row «ملف التتبّع»: «يُنزَّل ، ٦٠٪» with its progress, then «جاهز». On failure: «تعذّر التنزيل», with «أعد المحاولة» and «ابدأ بالتتبّع اليدوي». The live can start once the microphone is fine and tracking is ready or set to يدوي.

**The reciter's app stopped.**

- Ten seconds after his connection drops, the live moves to استراحة by itself. Everyone sees «انقطع اتصال القارئ ، ننتظر عودته» under the top bar. The fixed ayah is the last one recited.
- Moderators can speak. While he is away they also hold his chat switch (point 17), and their tool row shows «أنهِ البث», which asks once.
- If he returns: «عاد القارئ». The live stays in استراحة until he presses play.
- **While at least one moderator is in the live, it stays open.** It ends only when the reciter comes back and ends it, or a moderator presses «أنهِ البث». There is no time limit.
- **With no moderator in the live,** it ends by itself, whichever comes first:
  - ten minutes after the reciter dropped, or after the last moderator left if that was later;
  - as soon as fewer than 3 listeners remain. The number is a setting on the server; 3 is the starting value.
- When it ends by itself, L5 says «انتهى البث ، انقطع اتصال القارئ».
- Who may end a live: the reciter at any time; a moderator only while the reciter is away.

### 14. A moderator asking

Yes. On M1, «نكز القارئ» stays the main button and «اسأل عن الآية ١٥٢» sits beside it as a smaller button. With large text the two stack. A moderator's question is counted like anyone's.

### 15. Listening in the background

The live keeps playing with the app in the background or the screen locked.

- One notification and one lock-screen control. Title: the live's title. Line: «مباشر ، تلاوة ، البقرة ١٥٢» or «مباشر ، استراحة».
- Two buttons: «اكتم الصوت» (then «أعد الصوت») and «غادر».
- A speaker's microphone closes by itself when the app goes to the background. The reciter's stays open. *(Designer's choice, for privacy.)*

### 16. A scheduled live

- **Whose clock:** the listener's own. A live's time is stored as one moment and shown in each phone's own time zone and format. «اليوم» and «غدًا» follow the listener's day. No city is named.
- **Repeating:** yes. S1 gets «يتكرر»: لا (default)، كل يوم، أيام محددة (the weekdays are picked).
  - The hour is the reciter's local hour and stays the same hour for him when clocks change.
  - Each time, the portion is filled in with the hizb after the last one recited, and he can change it before starting.
  - «ذكّرني» on a repeating live offers «هذه المرة» or «كل مرة».

### 17. The chat

The owner changed the rules here. The brief's slow mode and link rule are withdrawn.

- **The chat is off until the reciter turns it on.** He has a «المحادثة» switch and can use it at any time, in the break or while reciting.
  - It closes by itself when he presses play. He can turn it on again while he recites.
  - On the phone the switch is in الغرفة (S5), and behind a chat button in the top bar while reciting (S3), which opens a small sheet with the switch. On desktop it is on the chat column.
- **What listeners see:**

| | Chat on | Chat off |
|---|---|---|
| استراحة | The fixed ayah and the chat, as L4a | The fixed ayah, and «المحادثة مغلقة الآن» where the chat would be |
| تلاوة | The wheel stays. A chat button joins the bottom row, with a dot for new messages. It opens the chat as a sheet over the lower half | The wheel only, as L3a |

- **No waiting between messages.** There is no slow mode and no "too soon".
- **Nothing is refused.** Links are shown as plain text and cannot be tapped. Moderators delete what should not be there.
- **The longest message is 300 characters.** A counter («٢٨٠ / ٣٠٠») shows from 250, and typing stops at 300. Line breaks become spaces.
- If the chat closes while someone is writing, the text stays in the field with «أغلق القارئ المحادثة».
- A guard against flooding is engineering's call. If one is added, it must be far above normal use and say only «تمهّل قليلًا».

---

## D. حسابي and the rest

### 18. Pages named but not drawn

**«رأيك».** A form in the app, and a panel in the app for those who read it.

- The form: the kind as three chips (خلل، اقتراح، غير ذلك), the text (up to 1000 characters), and an optional «كيف نرد عليك». A line says what is attached: «نرفق إصدار التطبيق ونوع الجهاز». Then «أرسل».
- It works signed out. Without a connection it is kept and sent later: «سيُرسل حين تتصل». After sending: «وصلنا ، شكرًا لك».
- **The panel, «الآراء»:** a row in حسابي that only moderators and the owner see, with a count of new items.
  - A list, newest first, filtered by kind and by state: جديد، قيد النظر، تم.
  - An item shows the text, the kind, the date, the app's version and the device, the way to reply if one was given, the state, and a note only the readers see.
  - No replying inside the app for now.

**«قواعد البيت».** A plain page. The owner chose these words on 23 December:

1. البيت للقرآن وذكر الله.
2. اكتب ما ينفع ، باحترام.
3. لا إعلانات ولا ترويج.
4. نتدبّر الآيات معًا.
5. المشرفون يحذفون ما يخالف ، وقد يوقفون الكتابة أو يُخرجون من البث.
6. بلّغ عمّا يسيء ، واحجب من لا تريد أن ترى رسائله.

**«عن البيت».** The mark, the name, the version, one short paragraph, then rows: «مصادر النص والصوت» (the credits of `THIRD_PARTY.md`, as built), «قواعد البيت», «ما نحفظه عنك».

**«ما نحفظه عنك».** What is kept and where, in plain lines:

- With us: your name, your sign-in, your questions from the lives, the people you blocked, your reminders.
- On your phone only: notes, collections, bookmarks, recent searches, your city.
- Never: recordings, and the chat, which is deleted when a live ends.
- Then the «ساعدنا بتحسين البيت» switch (point 23), and «احذف حسابي».

**Editing the name.** «عدّل» beside the name in A1 opens a sheet with one field, 2 to 30 characters, and «احفظ».

### 19. The trust mark

Removed from A1. Nothing replaces it. Moderators and reciters keep their role tag.

### 20. The moon

- H4 always shows the phase, the night of the month and how much is lit. These need no place.
- Where rise, set, direction and tonight's path would be, a person without a place sees one row: «اختر مدينتك لترى الشروق والغروب».
- The row opens the city sheet: «استخدم موقعي التقريبي» on top, then the search and the list kept in the app. After choosing, the row shows the city with «غيّر».
- **H4 will change.** The owner wants a fuller moon page, for following the moon and its calendar. The designer will propose it separately. Build H4 as it is, and keep its parts easy to rearrange.

### 21. Permissions

A small sheet comes before the system's own question, at the moment the permission is needed.

- **Notifications:** on the first «ذكّرني», and when a notification switch is turned on in الإعدادات. «نذكّرك قبل البث», then «نحتاج إذن الإشعارات لنرسل لك تذكيرًا قبل أن يبدأ.», with «اسمح» and «ليس الآن».
- **The microphone:** when a moderator accepts the person onto the stage. «افتح الميكروفون لتتكلم», then «يسمعك من في البث حين يكون ميكروفونك مفتوحًا ، ولا نسجّل شيئًا.», with «اسمح» and «ليس الآن». «ليس الآن» returns them to the listeners and frees the seat. The reciter meets the same question in S2's check.
- «ليس الآن» does not open the system's question, so it can be asked again later.
- After a refusal at the system's question, the sheet says the permission is off in the phone's settings and offers «افتح الإعدادات».

### 22. Text size

The slider adds on top of the phone's own text size.

- The size in use is the phone's scale times the slider, and never passes 200%.
- The slider's steps: 100، 115، 130، 150، 175، 200.
- If the phone's own scale is already 200% or more, the slider stays at 100% with «حجم الخط في هاتفك كبير بالفعل».

### 23. Consent for usage data

No question pops up anywhere. «ساعدنا بتحسين البيت» is a switch under «ما نحفظه عنك», off until the person turns it on. Under it: «أعداد مجهولة لما يُستخدم ، وكلمات البحث التي لم نجد لها نتيجة. لا اسم ولا موقع ولا ما تقرأ.» The one switch covers usage counts and crash reports. Until it is on, nothing is sent.

### 24. Every screen's other states

The pattern for every screen:

- **Loading:** grey blocks in `surface2` in the shape of what is coming, shown only after 400 ms. No spinner over content.
- **Empty:** one line that says what will appear here, and one action.
- **Error:** what went wrong in plain words, and «أعد المحاولة».
- **Offline:** said only on screens that need a connection. قُرآن and المرجعيات never mention it.

The most needed ones:

| Screen | Words |
|---|---|
| An empty المرجعيات | «لا شيء هنا بعد», then «علّم آية أو اكتب ملاحظة ، فتجدها هنا.» |
| Search with no result | As built: no dead end, each suggestion with its count |
| The radio offline (R1) | The dial is off. «الإذاعة تحتاج اتصالًا», with «أعد المحاولة» |
| ذِكر offline (W2) | The radio's card says «تحتاج اتصالًا». The live's part says «لا نعرف مواعيد البث دون اتصال» |
| An empty أسئلتي | «لم تسأل بعد», then «اسأل عن آية أثناء البث ، فتجد سؤالك هنا.» |

---

## E. The files

### 25. Tokens

`tokens.json` now has spacing, motion and elevation. The values come from the board's CSS.

- **Spacing** (dp), named by value: 2, 4, 6, 8, 10, 12, 14, 16, 20, 24, 32, 40, 48. With roles: screen gutter 16, card padding 16, gap between cards 12, gap between rows 10, sheet padding 20.
- **Motion:** fast 120 ms (a press, a switch), base 200 ms (a sheet, the bars, a line appearing), slow 320 ms (the wheel rolling, a page sliding), the on-air pulse 1600 ms. Easing: standard `(0.2, 0, 0, 1)`, leaving `(0.4, 0, 1, 1)`. With reduced motion every duration is 0 and the pulse is a still dot.
- **Elevation:** the app is flat, and cards are fills, not shadows. Three levels exist: 1 for the thumb of a segmented control, 2 for what floats (the ayah bar, the dock, a line of confirmation), 3 for sheets and menus, which also get the scrim. In dark, each level also gets a 1 dp `lineSoft` border, since shadows do not show.

### 26. Icons

`ICONS.md` lists every icon with its meaning, the screens it is on, and the nearest Lucide name. The board's shapes were drawn by hand in that style, so treat the Lucide names as the ones to use.

### 27. The board's fonts

Both may be committed. Each is under the SIL Open Font License 1.1, which allows redistribution with its licence text.

| File | Font | Licence |
|---|---|---|
| `board/fonts/px4.woff2`, `px5.woff2` | IBM Plex Sans Arabic, Regular and Medium | SIL OFL 1.1 |
| `board/fonts/aq.woff2` | Amiri Quran | SIL OFL 1.1 |

Latin text on the board uses the system's own font, so no file. Amiri Quran is a stand-in on the board only; the app never ships it.

### 28. Widgets

| Widget | Android size, in cells | Before the app has been opened |
|---|---|---|
| قُرآن, medium | 4 × 2 | Works at once: the search field and the three doors |
| قُرآن, large | 4 × 3 | The same, with three surahs to open quickly (الكهف، يس، الملك) where recent searches will be |
| إذاعة القرآن, small | 2 × 2 | The first station and play. Play works at once |
| إذاعة القرآن, medium | 4 × 2 | The same, with the surah on air |
| القمر, small | 2 × 2 | The phase and the night of the month |
| القمر, medium | 4 × 2 | The same. In place of rise and set: «اختر مدينتك في البيت» |

The «تلاوة اليوم» widget is later, with the daily reading.

### 29. The desktop console

D1 and D2 move to "Later, not final". They are built after mobile.

---

## Round 2: answers (23 December 2026)

The numbers are those of "Round 2, open" in `docs/design-requests.md`. The owner chose each answer. Every "Meanwhile" of round 2 ends here.

### 1. Roles

**The levels.**

| Level | In Arabic | Can do | Can be removed by |
|---|---|---|---|
| The top owner | مالك | Everything on the owner's page | Nobody. Who he is changes on the server only |
| An owner | مالك | Everything the top owner can, except removing owners | The top owner, in the app |
| | مشرف أول | Gives and takes away «مشرف» and «قارئ» | An owner |
| | مشرف | Moderates the live and reads «الآراء». Gives nothing | An owner or a «مشرف أول» |
| | قارئ | Starts and runs a live. Gives nothing | An owner or a «مشرف أول» |
| A member | عضو | Nothing | |

- The name for a moderator who may choose people is **«مشرف أول»**.
- Engineering's four rules stand: nobody changes their own role; a change takes effect at once, also in the middle of a live; every change is kept in a record the owners read; only an owner makes a «مشرف أول».

**Owner's choice: who sees the list of everyone.** Owners only.

- An owner browses and searches all accounts (O3), with the sign-in emails.
- A «مشرف أول» has no list. He types, and sees only the people who match (O3b). A tap on someone present in a live (L3c) opens the same person's page.

**Owner's choice: who can make an owner.** The server only, never the app.

- **Removing an owner is in the app, and only the top owner can do it** (O4c): «أزل الملكية», after one question. The removed owner becomes a member.
- Nobody can remove the top owner, and his own page has no such button.

**Names (owner, 23 December).** Sign-in takes the first name, the last name and the email from the Google or Apple account. Right after, the person chooses **the name people see** (A4b).

| | Sees the name people see | Sees the full name | Sees the email | Can search by |
|---|---|---|---|---|
| Everyone, and a normal «مشرف» | Yes | No | No | |
| «مشرف أول» | Yes | Yes | No | The name people see, the full name, the account number, the whole email |
| An owner | Yes | Yes | Yes | All four, and can browse |

- The field starts with the first name. 2 to 30 characters. It need not be unique. The person changes it at any time from «عدّل» in حسابي.
- *Designer's reading:* the owner said a «مشرف أول» sees the full name and the name people see; emails were not named, so a «مشرف أول» does not see them, but a whole email still finds its person.

**The account number.** Eight digits, shown under the name in حسابي (A1) with a copy button. The search takes it in either kind of digits. A person whose email is hidden shows «بريد مخفي» and this number.

**What is drawn.**

| Asked for | Screen |
|---|---|
| The way in | O1: one row on top of الإعدادات, «إدارة البيت». Only owners and «مشرف أول» see it; for a «مشرف أول» it reads «الأدوار» and opens O3b |
| The owner's page | O2 |
| The screen of accounts | O3: the search, a row a person, filters by role (الكل، ملّاك، مشرفون، قرّاء، أعضاء) |
| A person's page | O4: who they are, the role as one choice, and «مفتوح له» (owners only) |
| Taking a role away | O4b: one question. Giving a role asks nothing and shows a line with «تراجع» for five seconds |
| The list of changes | O5 |
| What the person sees | H1e: one line under the main page's head the next time they open the app, and a notification if they allow them. Losing a role is one quiet line and no notification |
| The role tag | «قارئ», «مشرف», «مشرف أول», «مالك», beside the name (A1b) |
| The account number | A1 |

**Words.**

- Given a role: «صرتَ مشرفًا في البيت», then «تجد أدوات المشرف داخل البث.» With «تمّ».
- Lost a role: «لم تعد مشرفًا في البيت».
- Before taking away: «تزيل الإشراف عن [الاسم]؟», then «يفقد أدوات المشرف فورًا ، حتى لو كان في بث الآن. ويبقى عضوًا.», with «أزل الإشراف» and «تراجع».
- **«ما نحفظه عنك» (A9):** two lines in place of «اسمك ودخولك». «اسمك الظاهر», with «يراه الجميع». Then «اسمك الكامل وبريد دخولك», with «يراهما ملّاك البيت. والمشرف الأول يرى اسمك الكامل.»

### 2. Opening features for some people or for everyone

The three states are accepted: **مغلق**, **لأشخاص**, **للجميع**. «لأشخاص» needs the person to be signed in. Without a connection the app keeps the last answer it had.

- **The list of parts (O6):** each part with its state as one control. To start with: «دراسة», ضِياء, فُرقان.
- **Choosing the people:** on a person's page, the group «مفتوح له» (O4). On O6, a part that is «لأشخاص» shows how many, and «غيّرهم» opens the list of those people.
- **A closed «دراسة» is shown with a lock** (Q8L). A tap says «قريبًا».
  - The lock is on «دراسة» in the switch on top of the reader, on «ادرس» in «المزيد» (Q3b), on «الدراسة مباشرة» in reading settings (Q5), and on «الآيات المتشابهة» in المرجعيات (Q1c).
  - If the person had chosen «الدراسة مباشرة» and «دراسة» closes, a tap on an ayah opens the ayah tools.
  - Collections, notes, bookmarks and the advanced search stay open. *(Designer's choice: they are not part of «دراسة».)*
- **When a part opens for a person, nothing tells them.** The lock simply goes.
- **The main page (H1d):** a part that is open for this person is a row without its lock. Closed, ضِياء and فُرقان keep their lock and «قريبًا», as before.

### 3. The rest of the owner's page

Drawn now, so the page is designed once.

- **مواضيع الأسئلة (O7):** each subject has a name and one line. The owner adds, renames, reorders and removes them: two at least, six at most. A change shows from the next live.
- **محطات الإذاعة (O8):** one row a station. The owner adds a station or turns one off. What a station plays comes from the server.
- **سطر الإعلان (O8):** one line, up to 80 characters, no links, with a switch. When on, everyone sees it at the top of ذِكر.

### 4. The update notice

| Moment | Screen | Words |
|---|---|---|
| A new version is ready | U1: one line under the main page's head | «تحديث متوفر», the version, and «حدّث» |
| While it downloads | U2: the same line with its progress | «يُنزَّل التحديث ، ٤٠٪», then «أكمل ما تفعل ، ونخبرك حين يجهز.» When ready: «التحديث جاهز» with «ثبّت» |
| Before Android's own question | U3: a sheet, the first time only | «اسمح للبيت بتثبيت التحديث», then «سيسألك أندرويد مرة واحدة أن تسمح للبيت بتثبيت التطبيقات. نستعمل ذلك لتحديث البيت نفسه فقط.», with «تابع» and «ليس الآن» |
| An update that is required | U4: a full screen with only the update | «حدّث البيت لتكمل», then «هذه النسخة لم تعد تعمل. التحديث يأخذ دقيقة.», with «حدّث» |
| It failed | U5: the same line | «تعذّر التحديث» with «أعد المحاولة», and one of: «لا اتصال الآن.», «لا مساحة كافية على هاتفك.», «الملف لم يجتز الفحص ، سننزّله من جديد.» |

- The line never covers anything and never blocks the app. It stays until the person updates.
- **One line at a time under the head.** If several want the place: the update first, then a role given, then the line about usage data.

### 5. Letting people find the usage-data switch

Yes: one quiet line on the main page (H1f).

- Shown once, seven days after the first use, never at first launch.
- It carries the switch's own words: «ساعدنا بتحسين البيت», then «أعداد مجهولة لما يُستخدم ، وكلمات البحث التي لم نجد لها نتيجة. لا اسم ولا موقع ولا ما تقرأ.»
- Two equal actions: «افتح الإعداد», which opens «ما نحفظه عنك» at the switch and does not turn it on, and «ليس الآن».
- After either action it never returns. Nothing is sent until the person turns the switch on.

### 6. Reporting and blocking while signed out

Yes. «بلّغ» and «احجب» open the sign-in sheet (A4) for a visitor. After signing in and choosing a name, the action they asked for is done.

### 7. The two pictures of «قواعد البيت»

Fixed. The previews of A7 in this package show «نتدبّر الآيات معًا.»

### Round 1's open list, after round 2

- **The full admin page:** answered by O1 to O8.
- **The four question subjects:** the owner sets them in O7. The four on the board stay as the starting values.
- **First launch:** the only step is choosing a name right after sign-in (A4b). Nothing else is designed.
- Still open: the moon page's redesign, the desktop console, and the screenshots with the real page fonts.

## Also decided on 23 December

**The radio reads what is on air from Firebase.** For each station, a value in Firebase says what is playing now. The app plays that recitation from its downloads when it has them, otherwise from the API, and joins it at the same moment, so everyone in the world hears the same thing. This replaces the clock rule of ADR 0031. The shape of the value, and what keeps it moving, are engineering's to design. Without a connection the radio says «الإذاعة تحتاج اتصالًا» (point 24).

**Listening to a live without joining it** (owner, 23 December). This is about the live, not the radio; the radio is unchanged.

- The live's card in ذِكر has two buttons: «انضم للبث», which opens the live, and **«استمع»**, which plays the live's sound right there without opening it (W2d).
- Listening only: no wheel, no chat, no hand. The person can leave the page or the app and it keeps playing. It needs no account.
- **They count as a listener,** the same as someone inside the live.
- While they listen, the card says «تستمع الآن» with the ayah being recited, and its buttons become «أوقف» and «افتح البث». «افتح البث» opens the live's screen without a gap in the sound.
- The dock at the bottom of every other screen shows the live with stop; a tap opens the live's screen (W2e). The notification and the lock screen have the control of point 15.
- One dock, one sound: starting it stops the radio or a recitation. When the live ends, the sound stops and the dock goes.

## Still open

1. **The moon page** will be redesigned (point 20).
2. **The desktop console** is not final (point 29).
3. **The real page fonts:** the check of point 2 is still to be run.
4. From the brief, still open: the four question subjects, whether Tilawa runs on iOS, the owner's admin page, first launch, ضِياء and فُرقان, the daily reading.

## Where each answer is drawn

Every screen below is on the board in light and dark, with the "Build now" tag unless it says later.

| Area | Redrawn | New |
|---|---|---|
| قُرآن | Q1c, Q2, Q3, Q5, Q7, Q8 | Q3b («المزيد»), Q3c (saved), Q3d (the collections), Q4 (the player bar and the lit ayah), Q4b (the dock), Q10 («التنزيلات»), Q10b (the first download), E1 (an empty shelf), E2 (search with no result) |
| ذِكر | W2, W2b, W2c (no TikTok; «استمع» on the live's card) | W2d (listening to the live without joining), W2e (the dock while listening), X1 (before the notification permission), E3 (offline) |
| The live, listener | L4a, L4c | L3i and L3j (the chat while reciting), L4d (the chat is off), L4e (a message's menu), L6 (joining), L6a (a lost connection), L6b (the reciter is away), L6c (stopped from writing), L6d (removed), X2 (before the microphone permission), L7 (in the background) |
| The live, moderator | M1, M2, M6 | M2b (nudge at a chosen word), M7 («البلاغات»), M8 (the reciter is away) |
| The live, reciter | S1, S2, S3, S5 | S2b and S2c (the tracking file), S3d (the chat switch) |
| حسابي and the moon | A1, A3, H4 | A1b (a moderator's account), A5 («رأيك»), A6 and A6b («الآراء»), A7 («قواعد البيت»), A8 («عن البيت»), A9 («ما نحفظه عنك»), E4 (no questions yet), H4b (the city) |
| The owner's page (round 2) | A1, A9 | O1 to O8 (the owner's page), A4b (the name people see), H1d (a part opened), H1e (given a role), H1f (the line about usage data), U1 to U5 (the update), Q8L («دراسة» closed) |
| Later | D1, D2 (the desktop console) | |

The dark page of point 8 is the dark twin of every reader screen (Q2, Q3, Q4, S3 and the rest), not a screen of its own.
