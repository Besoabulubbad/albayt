# البيت v10: answers to the design requests

For Claude Code. This answers every point of `docs/design-requests.md`, section "v10: questions for the designer (23 December 2026)", with the same numbers. **Round 2** (the owner's page, the update notice, the line about usage data, and two small points) and **round 3** (usage data on by default, the rest of the update's cycle, the real page fonts, and what was found while building the theme) are answered in their own parts near the end. After them come **the moon page**, **sizes, the phone on its side, tablets and large text** with what the tests of 23 December changed, and **profile pictures**. The owner chose each answer on 23 December 2026; where a point needed no choice, the designer decided and says so.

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

- A caption line says what is playing («البقرة ١٥٢» and the reciter). Under it, six controls in one row, **each a full 48 dp target**: repeat (off, the ayah, the surah), previous, play or pause, next, speed (١×, ١٫٢٥×, ١٫٥×, ٠٫٧٥×), and a visible **×** that stops the recitation and removes the bar. The long press that stopped it is removed.
- *(Changed after the tests of 23 December. A title and six controls cannot share one row on a phone without the targets dropping under 48 dp. Where the bar is 420 dp wide or more, the caption sits beside the controls on one row.)*
- **«استمع حتى»** and **«مؤقت النوم»** are two rows in reading settings (Q5), not on the bar.
  - «استمع حتى»: نهاية السورة (default)، نهاية الحزب، نهاية الربع، آية أختارها.
  - «مؤقت النوم»: متوقف (default)، ١٥ دقيقة، ٣٠ دقيقة، ٦٠ دقيقة. The same choices as the radio.
- The ayah being recited is lit with `accentTint` behind its whole words. A selected ayah keeps the neutral band (`mushafPage.neutral`: `#E8E4D8` on the light page, `#2C2C30` on the dark one). *(Corrected in round 3, point 4: this line said `surface2`.)* The reader turns to the recited ayah's page, as built.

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
- **Checked on 23 December with the real fonts** (round 3, point 3). The table stands. Four rules were added there: the gap between words, the line height, the scale of page 1, and the end-of-verse mark.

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
- On the dark page the selection band is `#2C2C30` (`mushafPage.dark.neutral`) and the recited ayah's band is the dark theme's `accentTint` (`mushafPage.dark.recited`). *(Corrected in round 3, point 4: this line said `surface2`. The page now has eight colours of its own for each side.)*
- The frame of pages 1 and 2 keeps its own light and dark colours from the code.

### 9. Landscape and tablets

**Designed on 23 December.** See "Sizes, the phone on its side, tablets and large text" near the end, and Z1 to Z10 on the board. The three rules that were here still hold: the reader fills the width and scrolls; every other screen sits in a column at most 560 dp wide; no screen is locked to one direction.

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
- **The fuller moon page is designed** (H4 to H10). See "The moon page" near the end. The H4 that was drawn before is replaced.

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
- What every screen does as the text grows is in "Sizes, the phone on its side, tablets and large text" near the end.

### 23. Consent for usage data

**Changed by round 3.** Counting is on from the first day, and «ساعدنا بتحسين البيت» turns it off. The words are in round 3, point 1. One thing stands: no question pops up anywhere.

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

- **Spacing** (dp), named by value: 2, 4, 6, 8, 10, 12, 14, 16, 20, 24, 32, 40, 48. With roles: screen gutter 16, card padding 12, gap between cards 8, gap between the main page's rows 12, sheet padding 16 with 8 above the handle, row padding 10 and 12. *(Corrected in round 3, point 4: the roles written here did not match the board.)*
- **Motion:** fast 120 ms (a press, a switch), base 200 ms (a sheet, the bars, a line appearing), slow 320 ms (the wheel rolling, a page sliding), the on-air pulse 1600 ms. Easing: standard `(0.2, 0, 0, 1)`, leaving `(0.4, 0, 1, 1)`. With reduced motion every duration is 0 and the pulse is a still dot.
- **Elevation:** the app is flat, and cards are fills, not shadows. Three levels exist: 1 for the thumb of a segmented control, 2 for what floats (the ayah bar, the dock, a line of confirmation, the pill that returns to the recited verse), 3 for sheets and menus, which also get the scrim. In dark a shadow does not show, so what floats has an outline; round 3, point 4 says which floats need none.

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

**Replaced by round 3, point 1.** The line (H1f) stays, and now says that counting is on.

### 6. Reporting and blocking while signed out

Yes. «بلّغ» and «احجب» open the sign-in sheet (A4) for a visitor. After signing in and choosing a name, the action they asked for is done.

### 7. The two pictures of «قواعد البيت»

Fixed. The previews of A7 in this package show «نتدبّر الآيات معًا.»

### Round 1's open list, after round 2

- **The full admin page:** answered by O1 to O8.
- **The four question subjects:** the owner sets them in O7. The four on the board stay as the starting values.
- **First launch:** the only step is choosing a name right after sign-in (A4b). Nothing else is designed.
- Still open: the moon page's redesign, the desktop console, and the screenshots with the real page fonts.

## Round 3: answers (23 December 2026)

### 1. Usage data is on by default

**The search words stay** (owner, 23 December). The words of a search that found nothing are still sent, as ADR 0020 and 0039 describe: the words alone, with no link to a phone or a person, kept six months. The page says so in plain words.

**The line on the main page (H1f).**

- Title: «نعدّ ما يُستخدم في البيت ، لنحسّنه»
- Under it: «أعداد مجهولة ، وكلمات بحث لم نجد لها نتيجة. لا اسم ولا مدينة ولا ما تقرأ. وتوقفه متى شئت.»
- Two equal buttons: «افتح الإعداد», which opens «ما نحفظه عنك» at the switch, and «حسنًا», which closes the line. Neither changes the switch.
- **When:** never in the first session. From the second time the app is opened, which for most people is inside the first week. It stays until one of the two buttons is pressed, then never returns. *(Designer's choice: this line tells people about something already happening, so it should not go away by itself and be missed.)*
- Its turn among the lines under the head is unchanged: the update first, then a role given, then this line.
- A person who holds a role is not counted and never sees it.

**The switch (A9).** A group of its own, «ما نعدّه», under the three groups that were there. Five rows and one closing line:

| Row | The words under it |
|---|---|
| «ساعدنا بتحسين البيت», with the switch, drawn on | «نعدّ ما يُستخدم في البيت بأعداد مجهولة ، لنحسّنه. يعمل الآن ، وتوقفه من هنا متى شئت.» |
| «الشاشات والأزرار ، وتقارير الأعطال» | «أيّها يُستخدم وكم. لا اسم ولا مدينة ولا ما تقرأ أو تسمع.» |
| «كلمات بحث لم نجد لها نتيجة» | «الكلمات وحدها ، بلا رابط بك أو بهاتفك. تُحذف بعد ستة أشهر.» |
| «ما تسجّله أداة العدّ بنفسها» | «رقم عشوائي لهذا التثبيت ، ونوع هاتفك ولغته ، وبلدك ومنطقتك من اتصالك. المدينة متوقفة.» |
| «من له دور في البيت» | «المالك والمشرف والقارئ لا يُعدّ استخدامهم.» |

- The closing line: «إن أوقفته: يتوقف العدّ فورًا ، ونحذف ما عددناه من هاتفك. كلمات البحث لا رابط لها بهاتفك ، فتُحذف وحدها بعد ستة أشهر.»
- **«لا موقع» is gone everywhere.** The words are «لا اسم ولا مدينة ولا ما تقرأ» on the line, and «لا اسم ولا مدينة ولا ما تقرأ أو تسمع» on the page. The country and the region have their own row.
- **Two things changed so that every word is true.**
  - Your draft said «ونحذف ما وصلنا من هاتفك». The search words carry no link to a phone, so they cannot be picked out and deleted. The closing line says that, and that they go after six months.
  - «ما بحثت عنه» stood under «على هاتفك فقط». It is now «آخر ما بحثت عنه», because some search words do leave the phone.
- The row that opens this page in الإعدادات reads «ما نحفظه عنك», then «اسمك ، وأسئلتك ، وما نعدّه».
- For a person who holds a role, the switch's row is replaced by one line: «لا نعدّ استخدامك ، لأن لك دورًا في البيت.»
- The fourth row is the one whose truth depends on a setting outside the app. If what Firebase records by itself changes, change that row with it.
- The legal side is in ADR 0039 and is the owner's and a lawyer's. These words are what the stores' privacy forms should match.

### 2. The update: the rest of its cycle

**The notification (U6).**

| Part | Words |
|---|---|
| Title | «تحديث متوفر للبيت» |
| Line | The version and its size: «الإصدار ١٫١ ، ٢٤ م.ب» |
| Action | «حدّث» |
| Its channel | «تحديثات البيت». In the phone's settings its line reads «حين يتوفر إصدار جديد من البيت.» |

- Sent once for each version, with no sound and no vibration, and only if the app has not been opened since that version was found.
- A tap on it opens the main page with the line of U1. «حدّث» starts the download without opening the app.
- **It is one notification that changes in place:**
  - while it downloads: «يُنزَّل تحديث البيت», the percent and a bar. It cannot be swiped away.
  - when ready: «تحديث البيت جاهز», then «الإصدار ١٫١. يُغلق البيت ويفتح من جديد.», with «ثبّت». That opens the app and installs. The first time, the sheet of U3 comes first.
  - if it fails: «تعذّر تحديث البيت», the reason (one of the three of U5), and «أعد المحاولة».
- It goes away when the app is updated, and when the person opens the app: the line of U1 takes over.
- **Every channel by its name,** as the phone's settings list them: «بدء البث», «آية سألتَ عنها», «القمر», «تحديثات البيت», «إعلانات البيت», and «التشغيل» for the player.

**The row in الإعدادات (U7, U8).**

- **Where it sits:** a group of its own, «التحديث», the last on the page, after «الخصوصية». One row.

| State | Title | Under it | At the row's end |
|---|---|---|---|
| On the newest version | «البيت محدَّث» | «الإصدار ١٫٠ ، آخر فحص اليوم ٩:٤١ ص» | «افحص الآن» |
| Checking | «نبحث عن تحديث» | «الإصدار ١٫٠» | a turning ring, no button |
| A version is ready | «تحديث متوفر» | «الإصدار ١٫١ ، ٢٤ م.ب» | «حدّث» |
| Downloading | «يُنزَّل التحديث ، ٤٠٪» | «أكمل ما تفعل ، ونخبرك حين يجهز.» | the bar |
| Ready to install | «التحديث جاهز» | «الإصدار ١٫١. يُغلق البيت ويفتح من جديد.» | «ثبّت» |
| It failed | «تعذّر التحديث» | the reason, one of the three of U5 | «أعد المحاولة» |

- A check that cannot reach the server is not a failed update. The row returns to the first state and says «تعذّر الفحص ، لا اتصال الآن.» where the last check was.
- The app also checks by itself when it opens, at most once a day. The row, the line on the main page and the notification always show the same state.
- A copy installed from a store shows the version only: no button and no states.
- At large text the button goes under the words.
- الإعدادات also gained one row under «التنبيهات»: «القمر», which opens the moon's reminders (H4c).

### 3. The real page fonts

**The kit works.** Q6, Q8, Q9, L3a and L4a, and L4b with them, were drawn with it at 320, 360 and 412 dp wide, at 100% and 200% text, in light and dark: 72 pictures. A script checked every word of every picture: none leaves the screen, none is cut, and the ayah being recited is always whole. Then I looked at them.

**The fonts are not in this package and not on the board.** They stayed in the designer's own work folder. The board shows five pairs of pictures made with them, in the section «الخط المطبوع» (Q6r, Q8r, Q9r, L3ar, L4ar). `previews/real-fonts/` holds one sheet for each screen with every size.

**The sizes of round 1's point 2 stand.** Four rules are added:

| Rule | Value | Why |
|---|---|---|
| The gap between two words | 0.14 of the letter size | The fonts' own space is 0.04; with it the words touch in a list. A typed space is about 0.25; it is loose and breaks lines early. |
| Line height | 1.9 | The fonts' own line box is 1.91 (1.24 above the line, 0.67 below). On the six pages of the kit the tallest mark reaches 1.23 and the deepest letter 0.60, so 1.85 clears by 0.03 only. 1.9 holds for the pages not seen. |
| A verse from page 1, outside the page | 4/3 of the size | Page 1's font is drawn at three quarters of the scale of the others: its end-of-verse mark is 1907 units wide, and 2544 on pages 7, 23, 24, 324 and 365. Without this, الفاتحة looks small beside every other result. Page 2 is not in the kit and is very likely the same: measure its mark the same way. |
| The end-of-verse mark | stays with the verse's last word | Otherwise the mark starts a line alone, as it did in Q8 and L3a. |

Also:

- **Take each word's drawing from its place in its verse, never by its letters.** Two verses can hold the same words (الفاتحة ١ and ٣ share two), and each has its own drawing. My first picture of Q6 used the wrong pair for that reason.
- **The highlight** works as written: the band behind the whole word in light; the word in `accent` in dark, with an underline for the word being recited.
- **What a whole line measures.** The five whole printed lines in the kit are 13.95 to 14.06 letter sizes wide, counting the drawings alone. ADR 0033 says 14.7. The difference is the gaps between the words. Both are right; say which one P is divided by.
- **The end-of-verse mark in dark.** On the board it was a fixed grey that failed contrast on dark surfaces (2.7 to 1). With the real fonts the mark is part of the verse and takes the verse's colour. The stand-in now uses `textMuted`.
- Verses outside the page follow the text size up to 150%, as written. At 200% the screens around them reflow by the rules in "Sizes" below, and the verses still fit.
- Still owed, as your file says: the same five screens from the app itself, as each is built.

### 4. Found while building the theme

I read what you built before answering: `BoardMeasures.kt`, `Interaction.kt`, `Elevation.kt`, `ButtonKind.kt`, `PrintedLine.kt`, the generator and its tests, and the recorded screenshots. **Everything you decided is confirmed, except the five points marked "Change" below.** The board now draws all of it in a new section, «القياسات والحالات» (K1 to K5).

**Change, in short**

1. **Pressed:** keep the wash, change its colour. It is 10% of the ink that sits on the component's fill, not `surface2` at 60%.
2. **Focus:** keep the ring, move it. It is outside the component, 2 away, not on its edge.
3. **Corners:** ten names replace the eight numbers, and three of your numbers move: the ayah bar's buttons 13 to 12, the bands on the Mushaf page 6 to 4, the band behind a matched word 2 to 4.
4. **A button of words only** («الكل») is `label` (13, weight 500), not `button`.
5. **In dark,** the ayah bar and the line of confirmation need no outline. Low priority.

#### The two files now say the same

| What | Value | Name in `tokens.json` |
|---|---|---|
| Inside a card | 12 | `space.roles.cardPadding` |
| Between cards, and between lists | 8 | `space.roles.cardGap` |
| Between the main page's rows | 12 | `space.roles.mainRowGap`, new |
| Inside a sheet | 16 at the sides and the bottom, 8 above the handle | `sheetPadding`, and `sheetPaddingTop`, new |
| Inside a row | 10 above and below, 12 at the sides, 12 between its parts | `rowPaddingV`, `rowPaddingH`, `rowPartsGap`, new. `rowGap` is gone: it named nothing on the board. |
| The band behind a selected ayah | `#E8E4D8` on the light page, `#2C2C30` on the dark page | `mushafPage.light.neutral`, `mushafPage.dark.neutral` |

You were right to follow the board each time. The token file was wrong on the spacings. This file was wrong in points 1 and 8, where it said `surface2` for the band, and in point 25. All are corrected.

**So that it stays so.** `tests/tokens_check.py` is new in the package. It does three things, and it passes today.

- It measures every phone on the board, 278 of them, and fails when a corner, a line width, a shadow, a text style, a colour, a fade or a spacing has no name in the token file.
- It compares 77 named roles and measures with the component each one names. For example `cardPadding` with `.card`, and `measure.button` with `.btn`.
- It applies the rules of `DesignTokenCodegen.kt` to the file, and looks for the 25 values that `DesignTokenCodegenTest.kt` expects. The Kotlin itself was not run here: the rules were copied into the script by reading your code.

To pass, the board itself had to be made even. What moved is listed at the end of this point.

#### Names for what had none

| On the board | Name in `tokens.json` | In your code today |
|---|---|---|
| Words at 14, weight 500: buttons, the chosen index tab, the letter of a picture | `type.button` (14, 500, 1.4) | `AppTextStyles.button` |
| Words at 14, weight 400: fields, index tabs, a chat message | `type.field` (14, 400, 1.6) | `AppTextStyles.field` |
| Words at 13, weight 400: chips, segments, a line of confirmation. The chosen segment is `label`. | `type.chip` (13, 400, 1.4) | `AppTextStyles.chip` |
| Words at 12, weight 500: the on-air pill, an ayah's number in a row, the letter of a small picture | `type.metaStrong` (12, 500, 1.5) | none yet |
| Words at 11, weight 500: a tag, a small count | `type.captionStrong` (11, 500, 1.4) | none yet |
| A line of 1, of 1.5, of 2 | `border.hairline`, `border.strong`, `border.focus`. Also `border.tab` (2, under the chosen index tab), `border.ring` (2, the ring around who is speaking and the gap inside it) and `border.focusGap` (2). | `Border` |
| Corners | `radius.band` 4, `small` 8, `inner` 12, `option` 16, `bar` 18, beside `card` 20, `sheet` 24, `mainRow` 28, `mainSquare` 32 and `pill` | `Corner.c2` to `c18` |
| The moon | `colorFixed.moonLit` `#F1E9D2`, `colorFixed.moonDark` `#2B2A27`. For the moon pages also `moonSun` and `moonSummerSun`. | `MoonColors` |
| The Mushaf page's bands | `mushafPage.<side>.neutral`, `.recited`, `.shown` and `.shownRing`, with `.muted` and `.line` | `PageBands`, `PageColors` |
| The components' sizes | `measure.*`, under your own names | `Measure` |
| Icons at 14, 16, 18 and 28 | `size.iconMini`, `iconSmall`, `iconMedium`, `iconBig`, beside `icon` 20 and `iconLarge` 22 | `Measure.iconSmall`, `Measure.iconMedium` |
| What is faded | `share.faded` 0.55: the far ayah of the wheel, the radio dial without a connection | none yet |

**Change: the corners, one by one.**

| Yours | Where you use it | Now |
|---|---|---|
| `c2` | A sheet's handle | `pill`: a thin bar is fully round |
| `c2` | The band behind a matched word (`Verse.kt`) | `band`, 4 |
| `c6` | The bands on the Mushaf page (`PrintedLine.kt`) | `band`, 4 |
| `c8` | The frame of the surah band | `small`, 8 |
| `c12` | The shape that takes a press: a row of results, a tab, the reader's title | `inner`, 12. A row inside a list has no corner of its own: its wash fills the row and the list cuts it (K2). |
| `c13` | A button of the ayah bar | `inner`, 12. The bar is 18 with 6 inside it, so 12 is the right corner. |
| `c14` | Not used yet | Gone from the board. The pieces that had it are `option` 16 or `inner` 12. |
| `c16` | A line of confirmation, the dock | `option`, 16. An option box has it too. |
| `c18` | The ayah bar | `bar`, 18 |

**Measures.** Every one of yours matches the board and is in `measure` under the same name, with three notes.

- `iconSmall` and `iconMedium` are in `size`, beside the other icon sizes.
- `progress` (3) is not on the board: the v10 reader has no line of progress under its bar. The board's only bar of progress is 6 tall, `measure.progressBar`.
- `badge` (20) is the small count on a button (`.hbk`, on the hand and chat buttons of the live). It was 19 on the board and is 20 now. No row on the board carries a filled count: a count in a row is plain `count` text.

New measures: `chipPadding` 12, and `chipPaddingTight` 8 for the moderator's tools, where four chips share a row; `radio` 18, `playDisc` 40 (the yellow disc of play, inside its 48 target), `avatarLarge` 52, `avatarPicker` 56, `avatarPickerCell` 64, `mainSquare` 164, `mainRow` 72.

**A correction to "Profile pictures".** A picture fills the circle its letter had: 32 (`measure.avatarSmall`) in the chat and for the others on the stage; 40 (`avatar`) for who is speaking, in lists and on the main page; 52 (`avatarLarge`) in حسابي and on a person's page; 56 in the picker. That part said 28 for the chat; the board draws 32, and the check found it.

#### The file's shape, for the generator

The file keeps to the generator's rules: numbers where it reads numbers, a light and a dark value for every colour, words only under `note`, `use`, `unit`, `dark` and `reducedMotion`. What you need to change:

1. **Three new groups.** Add `border`, `measure` and `share` to `GROUPS`. `border` and `measure` are dp, like `radius` and `size`: add them to the list in `dimensions()`, and the generated `Border` and `Measure` take the place of the hand-written ones. `share` is plain numbers, like `verseSize`: one line in `numbers()`.
2. **`mushafPage.light` and `.dark` hold eight colours each** instead of two. `MushafPaper` needs the six new ones. The generator reads `paper` and `ink` by name today, so the others are skipped without an error until you add them.
3. **One name changed:** `verseSize.lineHeightStart` (1.85) is `verseSize.lineHeight` (1.9), measured with the real fonts in point 3. `AppTheme.kt` reads the old name in one place.
4. **The last package's file had four groups your generator does not know** (`verse`, `layout`, `avatar`, `moon`). They are gone. Their values sit in groups you already read, so they need nothing: the profile pictures' six tones are colour roles (`avatarDisc`, `avatarLine`, `avatarDark`, `avatarLight`, `avatarFace`, `avatarAccent`); the moon's colours are in `colorFixed`; the measures of other sizes are in `size` (`minWidth`, `columnMaxWidth`, `sheetMaxWidth`, `shortHeightBelow`, `playerOneRowFrom`, `chipRowPitch`); the text sizes where layouts change are in `textScale` (`mid` 1.3, `large` 1.5); the new verse numbers are in `verseSize` (`wordInChat`, `wordGap`, `page1Scale`).
5. **Then `BoardMeasures.kt` can go.** `Corner` becomes the names of `radius`, `MoonColors` and `PageBands` become token colours, and the three text styles become roles of `type`.

`screenWidthBoard` is 346, not 360: the board's phone is 360 wide with a frame of 7 on each side.

#### States (K1, K2)

**Pressed. Change.** The component is washed with 10% (`share.pressedWash`) of the ink that sits on its fill. It fades in and out over `fast`, as you built.

| The fill | The ink of the wash | Pressed, light | Pressed, dark |
|---|---|---|---|
| `bg` | `text` | `#E7E7E7` | `#222223` |
| `surface` | `text` | `#DBDBD9` | `#303031` |
| `surface2` | `text` | `#D2D2CF` | `#39393A` |
| `accent`: the main button | `onAccent` | `#DBA606` | `#E7C036` |
| `text`: the chosen chip, the ayah bar, a line of confirmation | `bg` | `#232324` | `#DBDBD9` |
| `accentTint` | `onAccentTint` | `#ECDEAF` | `#4E431E` |
| The delete button, on `bg` | `danger` | `#F7E9E8` | `#221C1D` |

- Why: `surface2` at 60% turns the dark theme's main button to `#7C6A2E`, an olive, with its black words at 3.7 to 1. It turns the light theme's chosen chip to `#90908E` with white words at 3.2 to 1. With the new rule every fill keeps its colour, and the lowest contrast of words on a pressed fill is 5.5 to 1.
- On `bg` the new wash lands on `surface2` itself, a little stronger than yours.
- The wash has the component's own shape. A row inside a list is washed from edge to edge.

**Focus. Change.** A ring of `accentInk`, 2 wide (`border.focus`), drawn **outside** the component, 2 away from it (`border.focusGap`), following its shape.

- Why: you draw it on the component's own edge. In dark, `accentInk` and `accent` are the same yellow, so the ring on the main button cannot be seen (1 to 1). Outside, it stands on the page and shows on every fill in both themes: 19.7 to 1 on `bg` in light, 13.8 to 1 in dark.
- A list cuts what leaves it, so the ring of a row inside a list is drawn just inside the row's edge.
- A field in use needs no ring: it shows it by itself, with an outline of 1.5 in `accentInk` and its words in `text`.
- It shows for a keyboard or a switch control only, never after a touch, as you wrote.

**Disabled. Confirmed.** `surface` fill, `lineSoft` outline, `textMuted` words (5.7 to 1 in light, 6.6 in dark), for the main, the second and the delete button. A disabled button of words only is its words in `textMuted`, with no fill and no outline; yours gives it both today.

- The board was the one out of step. It drew a disabled button as the yellow button at 40%, in L6, L6a, S2b and S2c. Those four are redrawn your way. A disabled button carries no yellow: the yellow comes when the action can be taken.
- `disabled()` is right as you have it: the phone's reader says it in its own words. Do not add «معطّل» to the label, or it is said twice. Keep the role of a button while it is disabled, so the reader still says that it is one.
- Only buttons are ever disabled. A chip, a row or an icon that cannot be used now is not shown.

**A button of words only. Change.** «الكل», «ادخل», «اذهب إليها»: `label` (13, 500) in `accentInk`, inside a 48 target. `ButtonKind.Text` draws it with `button` (14) today.

#### Shadows (K3)

**Confirmed, as built.** The board now draws each one, which it did not before.

- **1:** the thumb of a segmented control, with its ring of 1 in `lineSoft`. Both, as you have it.
- **2:** what floats over content: the ayah bar, a line of confirmation, the player bar, the dock, and the pill that returns to the recited verse.
- **3:** a sheet or a menu, over the scrim.
- **In dark. Change, low priority.** `elevated()` adds a `lineSoft` outline to every level. The ayah bar and the line of confirmation are filled with `text` and stand out by themselves: they need none. The thumb keeps its ring, the player bar and the dock their `line`, and a sheet its top line.

#### The Mushaf page and the surah band (K4)

**The page's colours** are eight for each side, in `mushafPage`. The page takes them from its own light or dark set whatever the app's theme, when «لون الصفحة» is فاتح or داكن.

| Name | Light page | Dark page | What it is |
|---|---|---|---|
| `paper`, `ink` | `#FBF8F1`, `#0B0B0C` | `#121214`, `#E8E4D8` | As before |
| `muted` | `#5F5F5C` | `#A0A09C` | The quiet words on paper: the page number, the line above the page |
| `line` | `#D9D5CA` | `#3A3A3D` | A hairline on paper: the ring of the thumb in the reader's bar |
| `neutral` | `#E8E4D8` | `#2C2C30` | The band behind a selected ayah, the fill of the surah band, the track of the segmented control on paper |
| `recited` | `#FCEFC2` | `#3A3110` | The band behind the ayah being recited. It is `accentTint` of the same side, as you built. |
| `shown`, `shownRing` | `#FCE29A`, `#0B0B0C` | `#3A3110`, `#FFD43B` | The band behind the ayah shown to the listeners in the break, with an outline of 1.5 |

Every band has corners of 4 and runs from the ayah's first word to its last on each line.

**The surah band inside the page. Confirmed, as built.** The frame and the words in the page's `ink`, the band's fill in `neutral`, the cartouche and the two medallions on `paper`; an outer line of 2, inner lines of 1, corners of 8. I redrew it on the board from `drawBandFrame`, on the light page and on the dark one, and it holds. The same colour behind a selected ayah does not confuse: the band has its frame.

**Outside the page,** a surah's name stands between two thin lines, as you have it. The lines are `lineSoft` and the words `text`: the app's colours, not the page's. The board's rule had fixed greys; it is corrected.

**Not yet in the new shape:** noted. Nothing to answer until those screens are redrawn.

#### What moved on the board

All of it is small. The previews are exported again.

- **Corners:** a sheet's handle, sliders and bars of progress are fully round (they were 2, 3 and 4). The band behind a matched word 3 to 4. The ayah bar's buttons 13 to 12. The verse card inside the wheel and a day of the moon's month 14 to 12. A candidate row, a warning line and a chosen row 14 to 16. The wheel 22 to 20.
- **Lines:** a radio's circle 1.5 to 1, and 1.5 when chosen. The line under the chosen index tab 2.5 to 2. Two odd lines of 1.2 and 1.25 to 1.
- **Shadows:** drawn now on the thumb, the line of confirmation, the player bar, the dock and the sheet.
- **Words:** 11.5 is now 12 or 11, 12.5 is 13, 10 is 11. A tag is weight 500. The line of confirmation, a chat's system line and an email in the owner's page now follow the text size; they were fixed.
- **Spacing,** all on the steps now: a tag and a verse chip 1 to 2 above and below; the on-air pill 3 to 4; a chat message 7 to 8; the index tabs 11 to 10 below; the page's top line, its page bar and the search results 18 to 16 at the sides, in line with the verse; a few gaps of 3, 5 and 7 to 4 and 8.
- **Icons:** 12 to 14, 15 to 16, 19 to 20 (the ayah bar), 24 to 22, 40 to 28.
- **Chips:** three small chips of 30 in the live's top bars are ordinary chips of 32.
- **The Mushaf page:** the band behind the recited ayah is `accentTint` itself (it was a near twin of it). The track of «قراءة ، دراسة» on paper is `neutral`.
- **Fades:** the radio dial without a connection 0.35 to 0.55, the same as the far ayah of the wheel.
- **At large text:** a line of confirmation puts its action under its words; an email breaks instead of being cut.

---

## The moon page (H4 to H10)

**The owner's choices (23 December).** Keep the computed rule for the first night, and show how long the moon stays after the sun. The months by their known names, with no year. To follow: the month night by night, the next crescent, where the moon is now. To understand: why it changes, and the notable moments. Reminders: the first night, the full moon, eclipses. And, added while it was drawn: **the moon is always shown with the sun and the stars**: where each rises and sets, at what angle, and the autumn nights when the full moon rises as the sun goes down.

**Every number on the board is real.** Amman, the evening of Wednesday 23 December 2026: the 15th night of رجب, a full moon, the winter one and the closest of the year. They were computed for the board; in the app, `core/astronomy` is the source.

| Screen | What it holds |
|---|---|
| **H4** tonight | The moon at its exact phase; «الليلة ١٥ من رجب»; the phase in a word, how much is lit, how far. «القمر الآن»: its direction and height, with «دلّني» (H7). When it rises, its highest, when it sets, each with its direction. Five doors: with the sun (H8), the month (H5), the next crescent (H6), why it changes (H9), notable moments (H10). The city. The bell opens the reminders (H4c). |
| **H4b** the city | «استخدم موقعي التقريبي», a search, and the list kept in the app. The city stays on the phone. |
| **H4c** reminders | Three switches, each off until turned on: «ليلة الهلال», «البدر», «الخسوف والكسوف» (only what can be seen from the city). |
| **H5** the month | Every night with its moon, 29 or 30. Tonight ringed. Five nights named: الهلال, the two quarters (التربيع), البدر, المحاق. A tap on a night fills the card under the grid. The arrows go to the month before and after. |
| **H6** the next crescent | The western horizon at sunset, drawn to scale: where the sun sets, and the crescent at its real height and its real place beside that point. Then the facts, one honest line about seeing it, the evening before and the evening after, and its reminder. |
| **H7** where it is now | A compass that turns with the phone, and how high to look, in words as well as degrees. |
| **H8** with the sun | Three drawings: when each is up, across one day; the sky from above with both paths, and the summer sun's path for comparison; how many minutes later the moon rises each night, this week and in the week of the autumn full moon. Between them, the numbers side by side. |
| **H9** why it changes | From above: the sun's light, the earth, the moon where it stands tonight. Then its road among the stars: where the sun and the moon are tonight, the star groups along the road, the bright stars near it, and the angle between the two. Four plain facts close the page. |
| **H10** notable moments | The coming ones in time order, as `docs/specs/screens.md` lists them. Each row has a bell for a reminder of that one moment. |

**Rules.**

- **Always dark,** like the widgets that open it.
- **A night begins at sunset.** «الليلة ١٥» begins at sunset on Wednesday and runs to sunset on Thursday.
- **The first night** is unchanged: the first evening after the conjunction on which the moon sets after the sun at the person's city.
- **The month's known name, no year.** One line on H5 says how the count is made and that it can differ: «العدّ بحساب القمر في عمّان: الليلة ١ أول مساء يغرب فيه القمر بعد الشمس. وقد يختلف يومًا عن التقويم الرسمي.»
- **The main page's head names the month too:** «الليلة ١٥ من رجب» (it was «من الشهر»). The moon widgets match. *(Designer's choice.)*
- **The app shows the sky, not a ruling.** It never says a month has or has not begun for worship.
- **Seeing the crescent (H6).** One line reads two numbers: how high the crescent is at sunset, and how long it stays. On the board, under 5° or under 40 minutes reads «هلال رقيق ومنخفض ، قد لا تراه العين هذا المساء.», and the line gives the evening after. The limits are the owner's to set.
- **Directions** are said in eight plain names (الشمال، الشمال الشرقي، الشرق and so on), with the degrees beside them.
- **A night's rise and set** are those of the moon seen in that night's dark hours. On a night when the moon is never up in the dark, the card says «لا يُرى القمر هذه الليلة».
- **Below the horizon (H7):** «تحت الأفق الآن ، يشرق ٤:٤٩ م من الشمال الشرقي». Without a compass in the phone, the direction is given in words only.
- **Without a city,** the phase, the night and how much is lit still show. Everything that needs a place is replaced by one row: «اختر مدينتك لترى الشروق والغروب».
- **In the southern half of the earth** the moons are drawn mirrored, as they are seen there.
- **The sky from above (H8).** The circle is the horizon and its middle is the point overhead. It replaced a view of the horizon, because a moon that passes almost overhead, as on this night, cannot be drawn truthfully on a flat horizon.
- **The star groups (H9)** are thirteen, by the sky's agreed borders, with their common Arabic names. The page says so in one line.
- **The list of moments (H10)** covers the coming twelve months, and always the next eclipse of each kind even when it is later. Only what can be seen from the city is listed.
- **The drawings** grow and shrink with the screen's width. The words inside them follow the text size up to 130%.

**The sentences are templates filled with the computed numbers.** Their Arabic is a draft for the owner, as the spec asks. The ones on the board:

- H4: «بدر ، مضيء ٩٩٫٧٪ ، يبعد ٣٥٦٬٩٧٩ كم»; «القمر الآن في الشرق», «ارتفاعه ٥٥° فوق الأفق»; «أشرق قبل غروب الشمس بـ ٤٨ دقيقة».
- H8, first drawing: «أشرق القمر قبل غروب الشمس بـ ٤٨ دقيقة ، ويبقى الليل كله. ليلة الغد يشرق بعد الغروب بـ ٢٤ دقيقة.»
- H8, second drawing, for the full moon nearest the shortest day: «بدر الشتاء يمشي في طريق شمس الصيف: يشرق من الشمال الشرقي ويمرّ فوق رأسك. وشمس اليوم تبقى منخفضة في الجنوب.» On other nights: «يبلغ القمر الليلة ٨٥° ، والشمس ٣٥° في نهارها.»
- H8, third drawing: «في الخريف يتأخر ٢٦ دقيقة فقط ، فيشرق القمر قريبًا من غروب الشمس ٣ ليالٍ متتالية. مساء الخميس ١٦ سبتمبر ٢٠٢٧ يشرق ٦:٤٣ م ، بعد الغروب بدقيقتين.»
- H9: «نصف القمر مضيء دائمًا ، وهو الذي يواجه الشمس.», then one of four: at the full moon «الليلة القمر مقابل الشمس ، فنرى نصفه المضيء كله.»; at a quarter «الليلة القمر على جنب الشمس ، فنرى نصف وجهه المضيء.»; as a crescent «الليلة القمر قريب من الشمس ، فنرى من وجهه المضيء حافة رقيقة.»; at the conjunction «الليلة القمر بيننا وبين الشمس ، فوجهه المضيء بعيد عنا.»
- H9, the road: «القمر الليلة في الثور ، قرب نجم قرن الثور (٦°). والشمس في القوس. كلما ابتعد القمر عن الشمس على هذا الطريق رأينا منه أكثر.»

**What the reminders send,** quietly, on the channel «القمر»:

| Reminder | When | Title | Line |
|---|---|---|---|
| «ليلة الهلال» | at sunset of the first night | «الليلة ١ من شعبان» | «يغرب القمر ٦:١٩ م ، بعد الشمس بـ ٣١ دقيقة.» |
| «البدر» | at sunset of the night of the full moon | «الليلة بدر» | «أشرق القمر ٤:٤٩ م من الشمال الشرقي.» |
| «الخسوف والكسوف» | one hour before it begins | «كسوف الشمس اليوم» | «جزئي من عمّان. يبدأ ١١:٤١ ص ، وذروته ١:٠١ م.» |

**What these screens need from the engine** beyond what `Sky.kt` already gives: the sun's and the moon's paths as direction and height through the day and the night; the star group each is in; the bright star nearest the moon (nine stars along the road are enough); the nightly delay of moonrise for a week; and the week of the autumn full moon. All are small.

---

## Sizes, the phone on its side, tablets and large text

This replaces point 9 and completes point 22. It is drawn in Z1 to Z10. The tests behind it are in `TEST-REPORT.md`.

**Widths.**

- The app supports screens from 320 dp wide. The board is drawn at 360.
- Every screen but the reader keeps the phone layout, in a column in the middle, at most 560 dp wide. Sheets too.
- No screen is locked to one direction.

**Short screens.** A screen is short when it has less than 480 dp of height: a phone on its side, a small split window, or a phone upright with the keyboard open.

- A screen with nothing pinned simply scrolls. Its top bar scrolls away with it and comes back on the first pull down.
- A screen with pinned parts uses its **short form**. The pinned bars stay; what is between them gives way.
  - The live, reading (Z3): the stage folds into the top bar's second line, which says who is speaking; a tap on it opens the stage as a sheet. The wheel shows the ayah being recited, whole, then the next. The line of help and the ayah before are dropped.
  - The live, break (Z4): the fixed ayah in its two-line form, the chat, the composer. This is L4b.
  - The moderator's and the reciter's live screens follow the same rule: bars stay, the middle scrolls.
- **The main page** puts قُرآن beside the three rows on a short screen (Z1), so the first screen is whole. Nothing else is rearranged.
- **The keyboard on a phone on its side:** let the system show its own full-screen writing box. That is Android's default; do not turn it off.

**The reader** is the exception to the column: the page fills the width and scrolls, as built (Z2). The bars hide as they do upright. While a recitation plays the player stays, and the page scrolls by itself to keep the recited ayah in view. A tablet shows one page too.

**Sheets** are never taller than nine tenths of the screen. When the content is taller it scrolls inside the sheet, and the sheet's main button stays pinned at its bottom (Z5).

**Tablets** are tall, so every screen keeps its full form in the 560 dp column (Z6). The wheel grows with the height. Nothing uses the extra width yet.

**Text size.** The app's words follow it from 100% to 200%.

- **The Mushaf page never follows it.** Its letters follow the screen's width only.
- **Verses outside the page** follow it up to 150%.
- **Up to 130%** nothing rearranges, with one exception: a row that ends in two buttons puts them under its words.
- **From 150% up:**
  - A status pill in a top bar moves under the title. The title may take two lines, then it is cut with an ellipsis.
  - A button that sits beside words moves under them, at the row's end. A switch and an arrow stay where they are.
  - Two buttons side by side stack. A row of three tool buttons stacks.
  - A row of chips wraps, with 48 dp from one line to the next. Where the board marks a row as scrolling sideways, it scrolls.
  - A segmented control's words wrap inside their part.
  - In the live, the stage's small circles move under the speaker, and the wheel's head takes two lines. The ayah being recited is never cut; the ayahs around it take what is left.
  - Cards that sit side by side go one under the other. A grid of choices becomes one column.
- A field's hint stays on one line and is cut with an ellipsis.
- A button's words may wrap to two lines; the button grows.
- Words inside a drawing (the moon pages, the radio's dial) follow the text size up to 130%.

**Tap targets.** 48 by 48 dp, and two targets never share their 48.

- A control drawn smaller (a 32 dp chip, a 36 dp circle) is fine when nothing tappable is within its 48.
- A confirmation line that floats may cover a control for its five seconds. It never covers the bar it belongs to.

**What the tests of 23 December changed.**

| What | Before | Now |
|---|---|---|
| The player bar (Q4) | A title and six 36 dp controls on one row, 40 dp apart | A caption line, then six controls, each 48 dp. One row from 420 dp of width |
| Wrapped rows of chips (Q6c, Q7, the moderator's tools) | 38 dp from line to line | 48 dp |
| The end-of-verse mark in dark | A fixed grey, 2.7 to 1 on dark surfaces | `textMuted` |
| The Mushaf page at large text | Grew with the text size on the board | Follows the width only, as the rule always said |
| A tall sheet (Q5 at 200%) | Left the screen | At most nine tenths of the screen, scrolls inside |
| The wheel at large text | The ayah being recited could be cut | Never cut; its neighbours give way |
| The live's top bar at 200% | The pill sat on the title | The pill moves under the title |
| The moon's drawings on a 320 dp screen | Left the screen by 30 dp | Follow the width |

---

## Profile pictures (asked by the owner on 23 December)

A person chooses a picture from a set drawn for the app. It is shown wherever their letter was shown: the stage, the chat, the moderator's and the reciter's lists, and حسابي.

- **No photos and no uploads.** Nothing to moderate.
- **Four groups, by plain names** (A1c): «رجال» (8), «نساء» (12), «صغار» (4), «من الطبيعة» (12). 36 pictures.
  - Men: young and old; a light beard, a full beard, a shemagh with a moustache, a shemagh with a white beard, a cap with glasses; straight hair and curly hair.
  - Women: **with their hair showing and with a hijab, side by side** (owner, 23 December): long hair, short hair, curly hair, hair tied up, white hair; a hijab, a long khimar, a niqab; with and without glasses.
  - Children: two boys, a girl, a girl with a hijab.
  - From nature, for whoever prefers no face: وردة، ياسمينة، غصن زيتون، نخلة، سنبلة، رمّانة، تفاحة، عنقود عنب، ليمونة، شجرة، جبل، نجمة.
- **The set welcomes everyone and takes no side** (owner, 23 December).
  - No picture is a symbol of a cause, a country or a group. Keep it so when pictures are added.
  - None is put ahead of another. Inside a group the order is by age, and hair and hijab alternate.
  - The groups' names are plain words. Nothing is written under a picture.
- **Blended with the app.** Only the app's own colours: its ink, its yellow, and a neutral behind. No skin tones, no other colour. The tones keep their meaning in dark: white hair stays white, dark hair stays dark (`tokens.json`, the six `avatar` colours).
- **Drawn without eyes or mouths.** They read as people at 32 dp and stay calm in a list. **The same set with eyes is drawn too; the owner chooses.** Until then, build the set without.
- **Choosing.** A tap on the circle in حسابي opens A1c; «عدّل» has a row «صورتك» that opens it too. A tap on a picture chooses and saves at once. The yellow ring marks the choice. «حرف اسمك» goes back to the letter.
- **Until a person chooses, their letter shows,** as now. Letters and pictures sit side by side (A1d).
- **Sizes:** a picture fills the circle its letter had. 32 dp in the chat and for the others on the stage, 40 dp for who is speaking, in lists and on the main page, 52 dp in حسابي and on a person's page, 56 dp in the picker, where each cell is at least 64 dp. *(Corrected in round 3, point 4: this line said 28 for the chat.)*
- **Words:** «صورتك», then «يراها الناس مع اسمك في المحادثة وعلى المنصة. اختر ما يشبهك ، أو شيئًا تحبه.» Each picture has a plain name for screen readers, for example «شابة ، شعر طويل» and «رجل بلحية»; they are in `brand/avatars/avatars.json`.
- **The files:** `brand/avatars/light/` and `brand/avatars/dark/`, 36 SVG each on a 48 by 48 box, with `avatars.json` for the groups, the names and the tones.
- The picture is kept with the account by its id (for example `young-woman`), never as an image.


---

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

1. **The pictures: with eyes or without.** They are drawn without. The same set with eyes is ready; the owner chooses.
2. **The moon page's sentences,** and the two limits behind «قد لا تراه العين», are drafts for the owner.
3. **Page 2's scale** is not in the kit. Measure its end-of-verse mark as page 1's was measured.
4. **The desktop console** is not final (point 29).
5. From the brief, still open: whether Tilawa runs on iOS, first launch, ضِياء and فُرقان, the daily reading.
6. Owed by engineering: the five screens of point 2 from the app itself.

## Where each answer is drawn

Every screen below is on the board in light and dark, with the "Build now" tag unless it says later. The moon's screens are dark only.

| Area | Redrawn | New |
|---|---|---|
| قُرآن | Q1c, Q2, Q3, Q5, Q7, Q8 | Q3b («المزيد»), Q3c (saved), Q3d (the collections), Q4 (the player bar and the lit ayah), Q4b (the dock), Q10 («التنزيلات»), Q10b (the first download), E1 (an empty shelf), E2 (search with no result) |
| ذِكر | W2, W2b, W2c (no TikTok; «استمع» on the live's card) | W2d (listening to the live without joining), W2e (the dock while listening), X1 (before the notification permission), E3 (offline) |
| The live, listener | L4a, L4c | L3i and L3j (the chat while reciting), L4d (the chat is off), L4e (a message's menu), L6 (joining), L6a (a lost connection), L6b (the reciter is away), L6c (stopped from writing), L6d (removed), X2 (before the microphone permission), L7 (in the background) |
| The live, moderator | M1, M2, M6 | M2b (nudge at a chosen word), M7 («البلاغات»), M8 (the reciter is away) |
| The live, reciter | S1, S2, S3, S5 | S2b and S2c (the tracking file), S3d (the chat switch) |
| حسابي and the moon | A1, A3, H4 | A1b (a moderator's account), A5 («رأيك»), A6 and A6b («الآراء»), A7 («قواعد البيت»), A8 («عن البيت»), A9 («ما نحفظه عنك»), E4 (no questions yet), H4b (the city) |
| The owner's page (round 2) | A1, A9 | O1 to O8 (the owner's page), A4b (the name people see), H1d (a part opened), H1e (given a role), H1f (the line about usage data), U1 to U5 (the update), Q8L («دراسة» closed) |
| Round 3 | H1f (the line now says counting is on), A9 (the switch, on), A3 (one more row, one more group) | U6 (the update notification and every channel's name), U7 (the update row), U8 (its six states) |
| The moon | H4, H4b, the head of the main page, the moon widgets (G1, G2) | H4c (reminders), H5 (the month), H6 (the next crescent), H7 (where it is now), H8 (with the sun), H9 (why it changes), H10 (notable moments) |
| Sizes and the tests | Q4 (the player bar), Q6c and Q7 (rows of chips) | Z1 to Z5 (the phone on its side), Z6 (a tablet), Z7 to Z9 (text at 200%), Z10 (a 320 dp screen) |
| The printed shape | | Q6r, Q8r, Q9r, L3ar, L4ar: pictures made with the real page fonts |
| Profile pictures | A1 | A1c (choosing), A1d (in a live) |
| Measures and states (round 3, point 4) | L6, L6a, S2b, S2c (the disabled button, as built). Small measures on many screens, listed in that point. | K1 and K2 (pressed, focused, disabled), K3 (shadows, lines, corners), K4 (the Mushaf page's colours and the surah band), K5 (text styles and icon sizes) |
| Later | D1, D2 (the desktop console) | |

The dark page of point 8 is the dark twin of every reader screen (Q2, Q3, Q4, S3 and the rest), not a screen of its own.
