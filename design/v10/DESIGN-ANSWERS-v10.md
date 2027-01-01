# البيت v10: answers to the design requests

For Claude Code. This answers every point of `docs/design-requests.md`, section "v10: questions for the designer (23 December 2026)", with the same numbers. **Round 2** (the owner's page, the update notice, the line about usage data, and two small points) and **round 3** (usage data on by default, the rest of the update's cycle, the real page fonts, and what was found while building the theme) are answered in their own parts near the end. **Round 6 and the new work** (1 January 2027: what was built since, the study of the Quran redrawn, wallpapers, verses as a short video) come first among the later rounds, and replace what older answers below say of the reader's switch «قراءة ، دراسة», of «مجموعة» and of the advanced search's rows. The study has its own file, `STUDY.md`. **Round 5** (30 December: the chat's reply, names and likes, the live's page, and «تلاوة اليوم») and **round 4** (the ten points that were open, the launcher icon among them) follow round 3, with what engineering decided without asking and left for the designer. After them come **the moon page**, **sizes, the phone on its side, tablets and large text** with what the tests of 23 December changed, and **profile pictures**. The owner chose each answer on 23 December 2026; where a point needed no choice, the designer decided and says so.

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
- **Acting on a message (L4a, M6):** a ⋮ at the end of every message, 48 dp to tap. *Since round 5 a long press on the message opens the same menu (the owner, 30 December), and «ردّ» is its first row. The ⋮ stays, so the act is still not behind a gesture alone.*
  - A member sees: «ردّ», «لم يعجبني», «بلّغ», «احجب».
  - Whoever runs the live sees: «ردّ», «احذف الرسالة», «أوقف الكتابة حتى نهاية البث», «أخرِج من البث».
  - On one's own message: «ردّ», «احذف».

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

**A lost connection (listener).** The pill in the top bar turns grey, and a tinted line under the bar says «انقطع الاتصال ، نعيد المحاولة.» for as long as the cut lasts (round 5, B3). The wheel holds and the buttons are off. On return: «عدت إلى البث» for three seconds, over the foot. After 30 seconds: «تعذّر الاتصال», with «أعد المحاولة» and «اخرج».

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

The «تلاوة اليوم» widget is later. The reading itself is designed (round 5, Part C); the widget follows its card in the next round.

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
- **The main page (H1d):** a part that is open for this person is a row without its lock. *Since 25 December the main page has two places, قُرآن and ذِكر, and no closed row (the owner). H1d is kept for the first part that is drawn closed again.*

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

## Round 6: answers (1 January 2027)

Round 6 came as a file of seven parts with pictures of the app. With it the general supervisor asked for three new things: the study of the Quran and the advanced search made again, wallpapers inside the app, and verses made into short videos. All of it is answered here, drawn on the board, and named in the files.

**A choice that is the owner's is drawn with the designer's pick,** so nothing waits. The choices are listed under "Still open".

### Change in short

- **The widgets** are drawn from what was built, at the board's room and at a real phone's, with their settings page (G5 to G8). The corrections are few, and each is named in part A.
- **The Moon page's sky** stays as built; its pictures are on the board as the reference (H4s).
- **English:** the language question and its row are confirmed (frames F1 and A3b). One fault to mend in the reader (frame F2).
- **The announcement as a notification:** the word is «إشعار», and a button that cannot send is off (O8b).
- **«ابدأ من حزب آخر»:** outlined circles, and the hizb in hand among them (T8). **The dock while it waits** is drawn (Q4d).
- **The paper is `#F8F3E7`,** the supervisor's, in `tokens.json` and on the board.
- **New: the study of the Quran** (Q8 to Q8c, C1 to C5, Q7 to Q7e, Q9 to Q9e, Q1c). Its own file is `STUDY.md`.
- **New: wallpapers** (P1 to P4), twenty, with their files in `brand/wallpapers`.
- **New: verses as a short video** (V1 to V6), six designs.

### Part A. The widgets

**A1. قُرآن (G5).** Drawn from the built one.

- The card of «تلاوة اليوم» stands under the search, the three doors under it, the recent searches last.
- **What goes first when the room shrinks:** the recent searches, then the doors, then the card. The search never goes. In the least room the card cannot stand, since it needs two lines, so the doors take its place without their icons. This is the order built; it is now a rule.
- **Two corrections.**
  1. The search field is never taller than `measure.widgetFieldMost` (56), however large the words.
  2. The sun's mark sits on the card's first line, beside «تلاوة اليوم».
- The rest of the card is as built: the time of the next recitation ends the first line, and the hizb and the page are the second.
- **Two sizes.** The board's room is 324 wide (`measure.widgetRoom`). A part's size is its size at 324 times the widget's width over 324, never less than its size at 324 and never more than 1.3 times it (`share.widgetGrowMost`). That is what was built, as a number.

**A2. The radio (G6).**

- **The button is a third of the dial:** `share.widgetDialButton` is 0.34. Its target is never under 48.
- **The gear** ends the title's line, in the top corner at the end, a 48 target. In the medium one it sits on the title's line as well.
- **One dot.** The yellow dot beside the title while it plays is taken out; the dial's dot and the button already say it.
- **The medium one** is drawn: the dial at the start, then the title, the reciter, «الآن: سورة المؤمنون», «بعدها: سورة النور». With no connection the two lines are «الإذاعة تحتاج اتصالًا», and the dial fades to `share.faded`.
- While the sound is on its way, the quarter ring of Q4c turns around the button.

**A3. The moon (G7).** Right as built; the pictures are on the board. One rule to hold to: in the medium one the words keep 16 from the moon's glow at every text size, and the third line goes before the second does.

**A4. A widget's settings (G8).**

1. **The drawing** is G8.
2. **A colour shows its colour:** yes. A disc of 16 with a hairline before each word (`measure.colourDisc`). «مثل الهاتف» is half light and half dark; «من خلفيتك» is two tones taken from the wallpaper.
3. **The two grounds are right, and none is missing.** They have names now: `colorFixed.widgetPaper`, `widgetPaperPiece`, `widgetLamp`, `widgetLampPiece`, `widgetLampMuted`.
4. **A clear ground.** The slider clears the widget's ground alone. The pieces inside keep at least 0.6 of their own ground (`share.widgetPieceLeast`). Where words stand on the ground itself, from 60% clear (`share.widgetShadeFrom`) they take the phone's own colour for labels on a wallpaper, and light words take a soft shade (`elevation.1`).

Two more things on the page: the slider says its value at the end of its heading and shows its six stops; and the new row «خلفية تناسب هذا اللون» opens the wallpapers at that colour.

### Part B. The Moon page's sky

**Keep it as built.** The stars' number, size and brightness and the glow are right, and nothing twinkles. H4s holds the app's own two pictures, and they are the reference for H4, H4b and the moon at the head of the main page; the board's flat moon on H4 to H10 gives way to them.

- One rule added: a star with a halo stays at least 24 from any word and from the moon's glow (`measure.starClear`).
- In the second picture the words say «الليلة ١٥ من رجب» over a last quarter. That pair cannot be real. Check that it is only the picture's sample.
- Named: `colorFixed.starCool`, `starWarm`; `measure.starSmall` 0.6, `starLarge` 1.8. The glow's strength is in the app's code and not in the round's file: name it `share.moonGlow` with the value built.

### Part C. The app in English

**C1, the language question (frame F1).** As built. Two words changed in the English: "Which language should the pages be in?" and "at any time".

**C2, «اللغة» in the settings (frame A3b).** As built.

**C3, the pages.**

- **One fault:** the band at the head of a surah reads «الفاتحةSurah». The band is part of the printed page. It keeps the surah's name in the Mushaf's own hand and takes no English word, in either language (frame F2).
- **What mirrors from left to right:** everything, but for the printed page and every verse, the player's order (previous, play, next), the moon and the sky, the radio's dial, and the numbers inside a reference.
- **Icons:** the ones `ICONS.md` marks as mirrored for Arabic turn back in English, and no other. Two of this round's icons join them: `list-ordered` and `text-quote`.
- **Words:** "Hide the bars automatically".
- **Where a longer English word breaks a row: not found by the designer.** The English words were not set on the board's screens, so the board cannot show it. The rules of large text decide every case: a label is never cut and never made smaller; two buttons side by side stand one over the other when either label needs two lines; a control of three parts lets a label take two lines; a top bar's title is one line, cut with «…». The app's own pictures at 320 wide in English will show the rows; send the ones that look wrong.

### Part D. The announcement line as a notification (O8b)

As built, with three changes.

- **The word is «إشعار», not «تنبيه».** In this app a «تنبيه» is a reminder a person asked for; what arrives from the house is an «إشعار», and its channel is «إعلانات البيت». So «أرسله إشعارًا», «يصل السطر إلى الهواتف إشعارًا».
- **After sending:** the button goes, and «أُرسل هذا السطر إشعارًا ، اليوم ٩:٤١ ص.» stands in its place.
- **Within a day of one sent:** the button is off, and the line under it says when: «أُرسل إشعار اليوم. يُرسل التالي بعد ٩:٤١ ص غدًا.»

### Part E. The moderator's tools

Everything stays as built, but two words.

- On a report about a person, «لا شيء» becomes **«أغلق البلاغ»**.
- **«أخرِج»** is written in the danger ink, in the reports and in the stage's list.

The line over the bar for a nudge, going to an ayah that shows it whole first, requests answered in the break, removing asked once more, the flag that comes with the first report: all confirmed. A moderator's page on its side follows Z1.

### Part F. What fails, and what waits

- **The round's points F1 to F6:** as built.
- **Point F7, «ابدأ من حزب آخر» (frame T8):** the sixty filled discs become outlined circles of 36 (`measure.hizbCircle`), and only the hizb in hand is filled, with «أنت هنا». All sixty are listed, the one in hand among them.
- **The waiting in the dock (Q4d):** the pause button keeps its place with the turning ring around it, and the second line says «انقطع الاتصال ، تُكمل وحدها حين يعود». The pause still pauses. After five minutes it is the failed sound, as built.
- **A file made by a newer version:** as built.

### Part G. Values for `tokens.json`

1. **The paper:** `mushafPage.light.paper` and `colorFixed.mushafPage` are `#F8F3E7`. The board is repainted. The five pictures made with the real page fonts were not made again. **One test of yours follows it:** `DesignTokenCodegenTest` expects `Color(0xFFFBF8F1)` for `mushafPage` (line 62) and will fail on the new file until that line says `0xFFF8F3E7`.
2. **The widgets' grounds** are kept and named (A4).
3. **The stars** are named (part B).

### The study of the Quran, redrawn

Everything is in `STUDY.md`. What engineering should know before opening it:

- **The switch «قراءة ، دراسة» is gone.** Study is a page reached from an ayah, a word or the shelf.
- **A word has a page** (C1 to C4): every place, how the Mushaf writes it, what stands beside it, and the language.
- **Place by place** (C5) is the owner's way of working, with the ayahs around each place.
- **The advanced search** (Q7) gives each word its own way of being taken, and adds the Mushaf's writing, nearness, and a word's place in its ayah.
- **A collection becomes a study** (Q9): a question, words, ayahs in sections, and findings that keep every earlier wording.
- **The engine's new work** is five things, each with its rule in `STUDY.md`, section 5: written shapes, what stands beside a word, «كما رُسمت في المصحف», how a second word stands to the first, and the proofs.

**The open points of `docs/specs/stage-3-map.md`, answered:**

| Point | Answer |
|---|---|
| 1. What a word's row shows | The word, its root and the root's count. The form is the title of the word's page |
| 2. A word with no root | It has a row, says «بلا جذر», counts its form's places and opens its page |
| 3. Where roots come from | Not a design matter. The screens show roots as the search already uses them |
| 5. A word drawn alone | Yes, as the name of a row under its whole ayah. The ayah's card stays in sight. A root and a form are in the app's font |
| 6. What "similar" means | As built: a run of four words or more. The screen says so in words |
| 7. "Side by side" | What is lit is what is shared. One over the other on a phone, halves on a tablet |
| 8. The page «الآيات المتشابهة» | The runs, the longest first, each with its number of ayahs |
| 10. Q8r's caption | Q8r and Q9r are pictures of the layout of 23 December. Their sizes hold for the new Q8 and Q9b |
| 22. A mode or a place | A place of its own, one step in the history |
| 23. Listening inside it | The dock shows; the page does not follow the recited ayah |
| 24. «الدراسة مباشرة» | A tap opens Q8. Back from Q8 arrives at the ayah selected with its bar; a long press does the same sooner |
| 25. A control of three parts when one exists | Only the parts that exist are drawn; with one there is no control |
| 26 to 28. The lock | Q8L and `STUDY.md`, section 4.7 |
| 30, 32. Proofs and bars | `STUDY.md`, section 5.7 |

### Wallpapers inside the app (P1 to P4)

By the owner's word: "I want wallpapers to blend main screen with our widgets for all styles and colors. Those must be inside the app."

- **Twenty wallpapers,** drawn by the app at the phone's own size; nothing is downloaded. Four designs in each of the four widget grounds («سادة», «أفق», «الباب», «الرواق»), «نجوم», and the three skies of «تلاوة اليوم».
- **The one rule that makes them blend:** the upper 0.62 of every wallpaper is its ground alone (`share.wallPlain`), the exact colour of the widget ground of the same name. A widget of that colour has no edge on it. Everything drawn is in the lower part.
- **The way in:** «الخلفيات» in الإعدادات (A3b), and «خلفية تناسب هذا اللون» in a widget's settings (G8).
- **Setting one (P3):** the home screen, the lock screen, or both. «لوّن ودجات البيت مثلها», on when the sheet opens, gives every widget of the house already on the home screen the matching colour with a solid ground. The moon's widget is not touched.
- **A phone that lets no app set its wallpaper,** which is every iPhone: «احفظها في الصور», and «حُفظت في صورك ، اجعلها خلفية من إعدادات الهاتف.»
- **The files:** `brand/wallpapers`, an SVG and a PNG of each at 1080 × 2400. Draw them in code from the SVG's numbers. A gradient on the dark ground is dithered.
- Nothing in them is a symbol of a country, a cause or a group.

### Verses as a short video (V1 to V6)

By the owner's word: "I want to be able to select verses and export them as a video for promotion on TikTok and short videos platform with multiple designs. It will have verse following sound."

- **The way in:** «شارك» on the ayah bar now opens a sheet of two rows, «نصًّا» and «مقطع فيديو» (V1). One ayah or a run in one surah.
- **Set up (V2):** the clip is seen and heard before it is made. Six designs; the ayahs; the reciter; the shape («طولي ٩:١٦», «مربع ١:١», «عرضي ١٦:٩»); «تتبّع الصوت» («كلمة كلمة», «آية آية», «بلا تتبّع»); and «اسم البيت في آخر المقطع».
- **The designs (V3):** «ليل», «ورق», «نور», «مصباح», «الباب», «الصفحة». Their colours are all colours already named.
- **The verse:** from the verse data, in the printed page's letters, whole. A long verse passes in turns of up to five lines that follow the recitation, and every word of it passes. Nothing is drawn over it. No music, no effect.
- **Made on the phone (V4, V5):** 1080 × 1920, 30 pictures a second, H.264 with AAC, MP4. Up to three minutes. Nothing is uploaded by the app.
- **The fixed numbers of a clip** are not in `tokens.json`, since they are not sizes of a screen: two seconds for «الخاتمة»; a turn of the lines in `motion.durationMs.slow`; 180 seconds at most.

**Two things only the owner can settle, before it is built:**

1. **The rule of sharing changes.** `docs/guides/copy-and-accessibility.md` says a verse is shared as plain text alone, with no picture and no name of the app. A clip is a picture and may carry the name. The rule needs his word, written there.
2. **The recitation's terms.** `THIRD_PARTY.md` quotes them as allowing playing and downloading on request and forbidding hosting the files again. Whether a person may put part of a recitation into a video they post is not said there. The designer is not a lawyer and did not read the terms themselves.

### What changed in the files (1 January)

- **`STUDY.md`:** new.
- **The board:** 38 new frames and 7 redrawn; the reader's frames lost their switch. Two new sections, «الودجات والخلفيات» and «مقطع فيديو». 209 frames in all.
- **`tokens.json`:** the paper; 8 names in `colorFixed`, 8 in `measure`, 11 in `share`. No new group.
- **`ICONS.md`:** 14 Lucide icons, drawn on the board from Lucide's own files.
- **`COPY.md`:** taken again from the board, with the words that stand on no drawn phone.
- **`brand/wallpapers`:** new, 20 SVG and 20 PNG.
- **`BRIEF-v10.md`:** sections 0, 4, 5, 9, 10, 11, 12 and 13.

## Round 5: answers (30 December 2026)

I read the round 5 file with its pictures, `docs/specs/screens/live.md` (the chat, the voice, the cuts, the question, the hand), `live-heard-beside.md`, the parts of "Decided, not asked" that the file names, and your recorded pictures at 390 and at 320 with 200%. **What you marked as fixed is kept everywhere.** Where the look differs from what is built, the point says "Change". Everything else is confirmed as built, and drawn so the board says the same.

**Change, in short**

1. **The reply.** A long press opens the message's menu. What a message answers moves inside the message, as one box with the answered person's picture. The same box stands over the field. The answered message is marked with the accent's tint, not `surface`.
2. **Naming.** A short list of people over the field, not a row of chips.
3. **The two tags for this person** («ردّ عليك», «إشارة إليك») are on the accent itself, not on the tint.
4. **A listener's cut** is a tinted line under the bar that stays, not a line of confirmation over the foot. **A return** is said over the foot, never on the top bar, for the reciter too.
5. **«في البث»** says what is recited as a row, then who is heard.
6. **The main page of two places** shares its room, two parts over the pair and three under.
7. **«تلاوة اليوم»** is drawn whole: T0 to T7, and the card.

New frames: L3k, L4f, L4g, L4h, L4i, L6e, S3e, S3f, T0, T4b, T5, T6, T7, U4b, U4c, Q4c, K6, K7. Redrawn: H1 and every frame that shows the main page, Z1, W2, W2c, W2d, W2e, L3c, L4a, L4e, L6a, M6, S5, T1, T2, T3, T4, U6, I2, and every chat on the board (the hand of «أعجبني» before the ⋮).

### Part A. The chat of a live

#### A1. Answering a message. Change

**The way in (L4e).** A long press anywhere on a message's row opens its menu. The row is washed from the press until the menu closes (10% of the ink, `share.pressedWash`). While a finger is on a message, or its menu is open, the list does not move: what arrives waits under the pill.

- **What appears is a sheet,** the app's one shape for a menu, not a bar at the message. Its rows need their second lines («يصل للمشرفين وحدهم ، ولا يراه غيرهم.»), and a sheet holds at 320 dp and 200% where an anchored bar does not.
- **The second way is the ⋮,** which stays at the row's end and opens the same sheet. Round 1, point 11 gave every hidden gesture a visible way, and that still holds. *The owner may choose to drop it: see "Still open".*
- **No swipe.** The list scrolls under the same finger, the two large chat apps swipe in opposite directions, and a swipe is no use to a screen reader. It can join later without changing a drawing.
- A screen reader gets the menu's acts as the message's own actions. A mouse opens the menu by its second button.
- **One line says it, once:** «اضغط مطولًا على رسالة لتردّ عليها.» in the list's small centred style, after «فتح القارئ المحادثة», the first time this person sees an open chat on this phone. Never again.

**What a message answers, inside the list (L4a).** One box, under the writer's name line and over the words.

| | |
|---|---|
| Fill and corners | `surface`, corners 12 (`radius.inner`) |
| Inside | 6 above and below, 10 at the sides. 4 over the box, 2 under it |
| First line | The reply mark (`reply`, 14, `textMuted`), the answered person's picture or letter at 20 (`measure.avatarMini`, new), their name in `metaStrong`, in `text` |
| Second line | One line of their words in `meta`, `textMuted`, cut with an ellipsis |
| To touch | The whole box, 48 high at least. A press goes to the answered message |

One look says who answers whom: the picture and the name are the answered person's, and the box sits inside the answer.

**Over the field (L4g).** The same box, the field's width, with «ردّ على» before the name and a ✕ of 44 beside it (48 to touch, «إلغاء الردّ» to a screen reader). A hairline of `lineSoft` over it; the field under it has no line of its own.

**The answered message, when brought to it (L4i).** The row stands on `accentTint` with corners 12, 4 in from the screen's sides, for 1.6 seconds (`chat.answeredShownMs`). The tint fades out over the last 400 ms (`chat.answeredFadeMs`). With reduced motion it shows and goes with no fade. *Why not `surface`:* grey on a white page is hard to find in a moving list, and the tint is the app's colour for "this one". The way back down is the dark pill over the list's end, as built: «آخر الرسائل», or «٣ رسائل جديدة».

**«ردّ عليك» and «رسالة لم تعد هنا».** The tag stands after the time, as built. It is `captionStrong` on `accent` with `onAccent`, so it is not taken for the tag of a role, which stays on the tint. One tag at most: where a message answers this person and names them, it says «ردّ عليك». A message that is gone is the same box with one muted line, «رسالة لم تعد هنا», the reply mark and no picture. It is not pressed.

**In the reciter's room (S5).** The same pieces, drawn there with an answer in the list and one being written.

#### A2. Naming a person. Change

- **A short list, not chips (L4h).** Rows of 48 (`measure.row`): the picture at 32, the whole name in `label`, and the tag of whoever runs the live at the row's end. A hairline over the list, no shadow. It takes its room from the list of messages, as the keyboard does.
- It shows as many rows as fit between the page's bar and the field, 4 at most (`chat.namesShown`); the rest of the 8 (`chat.namesOffered`) scroll. Each letter typed after «@» narrows it.
- **Where fewer than two rows fit** (a phone on its side), it is your row of chips, as built.
- **A name inside the words:** as built. The accent's tint, the weight of `label`, corners 4, 2 at each side. The sign and the name are one piece and run in the name's own direction, so «@» stays at the name's start in Arabic and in Latin letters.
- **«إشارة إليك»** is the second of the two tags above. Five names at most in a message (`chat.namesInMessage`).

#### A3. «أعجبني» and «لم يعجبني». Confirmed

- **The hand:** `thumbs-up` at 20 in a target of 48, at the message's end before its ⋮, the count under it in `caption`. Nobody yet: the empty hand and no number, never «٠». One's own: the hand filled, in `accentInk`, the count in `captionStrong`. On one's own message the hand shows the count and is not pressed; with nobody, nothing stands there. Every state is on K6.
- **Change, at large text:** from 150% the hand and the ⋮ stand under the words, at the row's end, with the count beside the hand, and the words take the row's whole width. Beside the words, two columns of 48 left room for two or three words a line at 200% (the board's test found it in L3j).
- **«لم يعجبني»** lives in the message's menu and not on the row. I agree with each of your reasons.
- **Its count is for those who run the live alone.** I looked for a reason to show it to everybody and found none: a number against a person, shown to the room and to its writer, is the guilt the copy rules keep out, and it invites a pile-on in a place of recitation. To a moderator it is useful and light. It stays «لم يعجب ٢» after the message's time, in `caption`, muted (M6, K6).

#### A4. A message's menu

One sheet, opened by the long press and by the ⋮ (L4e, L4f, M6).

- **Its head is the message itself:** a box on `surface` with corners 16, the picture at 20, the name in `metaStrong`, and two lines of the words in `meta`. The person sees what they act on, also when the sheet covers the list.
- **«ردّ» is first and stands alone,** in a card of its own. The other rows are in a second card, 8 under it.
- Each row is the app's list row: the icon at 20, the name in `label`, what follows from it in `meta`.

| Whose phone, whose message | The rows, in order |
|---|---|
| A listener, their own | «ردّ», «احذف». Under them: «تُحذف كل الرسائل عند نهاية البث.» |
| A listener, another's | «ردّ», «لم يعجبني», «بلّغ», «احجب» |
| Whoever runs the live, another's | «ردّ», «احذف الرسالة», «أوقف الكتابة حتى نهاية البث», «أخرِج من البث». Under them the same line |

- After «لم يعجبني» its row reads «تراجع عن «لم يعجبني»». A visitor's menu has no «ردّ».
- No row is red. Red is for the last press of an act that cannot be taken back: «أخرِج من البث» asks once more, and there its button is `danger`.
- Icons: `reply`, `thumbs-down`, `flag`, `ban`, `trash-2`, `message-square-off`, `log-out`.

#### A5. The states the board was silent on

I looked at the four. None wants a frame of its own.

- **The chat as a sheet in the recitation** (L3j): the same rows and the same menu.
- **Stopped from writing** (L6c): as drawn and as built.
- **Somebody I blocked:** your line of confirmation, as built.
- **The flood guard:** «تمهّل قليلًا» under the field, in `meta` and muted, with the send button at rest and the words kept in the field. No countdown. It is drawn on K6 with the field's other states.

### Part B. The live's page

#### B1. «في البث» (L3c, L3k)

Drawn in two parts. The words are yours.

- **What is recited:** one list row, the book icon, «الحزب ٣», «البقرة ١٤٢ إلى ٢٠٢».
- **Who is heard:** «على المنصة» with «٩ من ٩» at the line's end, the rule line under it while he recites («أثناء التلاوة يُسمع القارئ وحده.»), then the nine, three by three.
- **Heard, three ways at once:** the yellow ring, the yellow microphone on the picture, and «يقرأ الآن» or «يتحدث الآن» under the name in `text`. Everybody else: the grey crossed microphone, and their role or nothing in `textMuted`. An open microphone that is silent is yellow with no ring.
- **The order is the stage's own and does not change while the sheet is open.** Nobody jumps place when they begin to speak.
- **How many listen** stands at the sheet's foot, apart: listeners are not on the stage.
- A role under a name shows where the service sends it; today that is the reciter's.

#### B2. The voice is seen (K7)

- **How far:** the soft ring of `accentTint` grows from nothing to 4 (`measure.voiceRing`) outside the yellow ring. The four bars go from dots of 3 (`measure.voiceBarRest`) through the board's drawing to 16 at the loudest (`measure.voiceBar`). Nothing else moves.
- **How fast:** up at once, within one beat of 40 ms (`live.voiceBeatMs`). Down over `slow` (320 ms), with the standard easing.
- **How it rests:** an open, silent microphone keeps its ring and shows the four dots, still. It does not pulse.
- Reduced motion: as built.

#### B3. Cuts and returns. Change

One grammar for the whole live: **the tint stays while something is wrong, and the dark line passes when it is right again.**

| | The cut | The return |
|---|---|---|
| Listener (L6a, L6e) | A tinted line under the bar, for as long as the cut lasts, with your own two sentences: «انقطع الاتصال ، نعيد المحاولة.» while the app tries again, «يُكمل وحده حين يعود الاتصال» while the phone has no connection. The pill is grey, the wheel says «متوقف». | The dark line over the foot, 3 seconds: «عدت إلى البث» |
| Reciter (S3e, S3f) | The foot itself, tinted, as you built it: the crossed microphone on the accent, «لا يسمعك أحد», why, and «أوقف للاستراحة». The page over it at 55%. | The dark line over the foot, 4 seconds: «يسمعك المستمعون الآن.» |

- **Change for the listener:** the built line of confirmation stood over the hand and the question button, and it is a shape that passes for a state that lasts. The tinted line is the one that already says the reciter is away (L6b), in the same place.
- **Change for both returns:** over the foot, not on the top bar. The built «عدت إلى البث» of the reciter hid the state and the clock.
- The reciter's cut stays in the foot and not under the bar: his page never moves.

#### B4. Listening without entering (W2d, W2e). Confirmed

- **The card:** as built. «تستمع الآن ، البقرة ١٥٢» with the voice's bars, or «تستمع الآن ، استراحة»; «أوقف» and «افتح البث»; the reason a live is not heard under the buttons.
- **The dock:** redrawn as built. The words are the button, the square that ends the sound is at the dock's end, and there is no chevron.
- The board now says «ادخل البث» where it said «انضم للبث».

#### B5, B6, B7. The hand, the question, the reciter's five. Confirmed

I looked at each picture. All are confirmed as built, and none differs from what I would draw: the hand raised (the filled hand with its check, and the line with «ألغِ»), the sheet before the microphone, the open microphone and the speaking one in the foot, the question's sheet and its line with «تراجع», the reciter's list of questions, and his five screens.

### Part C. «تلاوة اليوم»

Drawn as you fixed it. Amman on the board's day gives the three times: ٦:٠٨ ص, ٧:٤٨ ص, ٥:٣٧ م. The second assumes fifteen minutes after sunrise; that number is yours.

| | Frame | What is drawn |
|---|---|---|
| C1 | W2, W2c | The card: the hizb in hand, how far (the count and a dot for each page), the next recitation with its time and the sun's mark. W2c has its five states. |
| C2 | T1 | The ring of dots, «تابع من الصفحة ٢٥», «تلاوات اليوم», the khatma's line, the way to the settings. |
| C3 | T0 | The first opening: three times filled, how each calls, the one sentence, «ابدأ». |
| C4 | T2 | The Mushaf in the reading's mode. |
| C5 | T3 | «أتممت الحزب ٣», what comes next, «اقرأ من الحزب ٤ الآن». |
| C6 | T4, T4b | «أوقات التلاوة», and one recitation's own sheet. |
| C7 | T5 | The alarm's page, at the three times. |
| C8 | T6 | The quiet notification and the alarm's own. |
| C9 | T7 | The two leaves. |

**The alarm's page (T5).**

- **Always dark,** also for a person who keeps the app light. A white page at dawn is unkind, and one page serves the three times.
- **Four things:** «تلاوة اليوم» with the recitation's name, the time, the sun against the horizon, and the hizb with where it begins.
- **The sun's place is your idea, drawn:** one hairline across the page and a disc of 48 (`measure.sunDisc`) in the accent. Under the line as an outline at «الفجر»; over it and full at «الصباح»; on it at «المساء», the upper half full and the lower half an outline. No glow, no gradient, nothing that moves.
- **Three answers, each 56 high** (`measure.alarmButton`): «اقرأ الآن» on the accent and the full width; under it, side by side, «بعد عشر دقائق» and «ليس الآن». Nothing to slide and no puzzle. From 150% the lower two stand one over the other.
- The clock is a text style of its own, `type.clock` (56, weight 500, line height 1.1). It grows to 130% at most.
- **The name is «تلاوة اليوم» over «الفجر»,** and in the notification «تلاوة اليوم ، الفجر». Not «تلاوة الفجر» alone: a live can carry that very title, and the alarm must never be taken for a live that begins.
- The sound is one of the phone's own alarm sounds, chosen in the phone's picker where the phone has one, and the phone's default alarm sound where it has none. The app ships no sound, and a recitation of the Quran is never an alarm's sound. It begins low and rises over twenty seconds.

**Your three questions.**

1. **One hizb at each recitation.** A person who wants two at one sitting reads on: T3 offers «اقرأ من الحزب ٤ الآن», and the next recitation begins from wherever they stopped. Nothing to set.
2. **«بث اليوم يقرأ هذا الحزب» goes.** The reading is the person's own now; that its hizb is the live's would be chance.
3. **«أوقات التلاوة».** It says what the page holds. «وردي» named a portion the person chose, and the portion is no longer chosen.

**Also decided, for the owner's eye.**

- **All three recitations begin as «إشعار».** An alarm that rings at dawn is chosen, never given.
- **The one sentence:** «نوصي بتلاوتين في اليوم على الأقل: حزبان جزء ، وجزء كل يوم ختمة كل شهر.» It is on T0 alone.
- **Nothing marks a recitation that was not read.** Its row is the same before and after its time. T1's rows promise no hizb in advance.
- **A row «تلاوة اليوم» in الإعدادات,** drawn as your other rows there, leads to T4. Its line is the names of the recitations that are on, «الفجر ، الصباح ، المساء», or «كل التلاوات متوقفة».
- **Two channels:** «تلاوة اليوم» and «منبّه التلاوة».
- The «تلاوة اليوم» widget of G1 is from before; it follows the card in the next round.

## Round 4: answers (30 December 2026)

The ten points of "Round 4, open".

1. **After an update is installed.** Confirmed as you decided on 27 December: the app says what is true of the phone in hand, in one of your five sentences. U6 now says «الإصدار ١٫١. يُغلق البيت أثناء التثبيت.» in the ready notification.
2. **The required update when its download stops.** Confirmed as built, and drawn: U4b (the bar in the button's place and height, «يُنزَّل التحديث ، ٤٠٪») and U4c (the reason in the line's place, «أعد المحاولة»).
3. **The head's line without a city.** Confirmed as built: the phase's name alone. On H4 the phase's name in the title's place, how much is lit and how far, and the row «اختر مدينتك لترى الشروق والغروب». My note on H4b said the night of the month still shows without a place. That was wrong, since a night begins at a sunset, and the note is corrected.
4. **The player while it loads.** Confirmed as built, and drawn on Q4c in the three places: a quarter ring in `text`, 2 wide and 2 away from the button, once round in 1.6 seconds; the button already shows the pause; «يُحمَّل الصوت» where a line names what plays, and to a screen reader, once.
5. **The launcher icon under a round mask.** Redrawn. **This was my mistake:** the board drew the whole 108 grid inside each mask, so the mark looked safe, and its caption said it was. Measured, the threshold line's round ends reached 37.9 from the centre; the safe circle is 33.
   - `ic_launcher_foreground.xml` and `ic_launcher_monochrome.xml`: the same three paths, in a group with `scaleX` and `scaleY` 0.78 and `translateY` -2.73 (pivot 54, 54). The farthest ink is now 32.0 from the centre.
   - `splash_mark.xml` has the same fit: Android masks the splash icon to the same circle.
   - iOS, Google Play and the notification icon keep 0.86. Nothing masks them to a circle.
   - I2 now draws the Android icons as a launcher shows them, the middle 72 under each mask.
6. **Where a person allows the update's notification.** Both. Keep what is built: the app asks once, the first time «حدّث» is pressed in the app, with X1's sheet. And add a switch «تحديثات البيت» in the group «التحديث» of الإعدادات, with «إشعار حين يتوفر إصدار جديد ، وحين يكتمل تحديثه.» under it. Turned on without the leave, it brings X1's sheet. Refused in the phone's settings, its line is «الإشعارات متوقفة في إعدادات الهاتف.» with «افتح الإعدادات». Never ask after an install: that question would come from nowhere.
7. **What a screen reader is told on the Mushaf page.**
   - **The recited ayah:** «تُتلى الآن» before its name: «تُتلى الآن ، البقرة ، الآية ٢٥٥», then its words. It is said when focus reaches that ayah. It is not announced each time the recitation moves: that would talk over the recitation.
   - **The ayah a search arrived at:** focus goes to it, and «نتيجة البحث» is said before its name, once.
   - **Pause marks** are passed over. They guide a reciter's voice; read aloud they break the ayah.
   - **A sajda** is said after the ayah's words: «موضع سجدة». **A quarter mark** is said before the ayah it stands at: «بداية ربع حزب».
   - The verse data is not changed: these are the ayah's spoken label.
8. **A download under way when the person leaves.** Yes, the notification takes it up, in both cases. "Once for each version" is about telling of a version nobody asked for. A download the person started is theirs: while it runs with the app off the screen, the notification shows its percent, then «تحديث البيت جاهز» or «تعذّر تحديث البيت», with no sound. It goes when the app is opened.
9. **The Mushaf page at large text on a short screen.** The bars give way. Wherever the page is fitted to its height, the reader's bars keep the height they have at 100%, and their words grow only as far as that height holds, in practice to 130% (`textScale.mid`). Every button keeps its 48 and its spoken name. The page never gets fewer pixels than at 100%. *Not scrolling:* a page that scrolls is no longer the printed page seen whole. *Not hiding sooner:* bars that vanish faster for the people who read slowest help nobody.
10. **The moon page's words.** Confirmed as written, with two changes.
    - A page that cannot be computed for the city gets one sentence, not an empty page: «لا تغرب الشمس في مدينتك هذه الأيام ، فلا ليلة تُعدّ.»
    - «—» in the card of three is heard as «لا شروق اليوم» by a screen reader.
    - The eight phases are now in `COPY.md`.

## What engineering decided without asking: confirmed, and the points left for the designer

Of the entries you named as most worth my eye, I read these in full and confirm each as built: the keyboard and what it does to a page; how one page gives way to the next (the step of 16, `fast` to leave, `base` to arrive); the Mushaf page on an unfolded phone and a tablet (one whole page, as large as the height allows); the words of a failure (nine causes, four buttons); the chat where L4a, L4e, L6c, S3d and S5 are silent. I read the titles of all the others and their text where this round touches them. **I did not read every entry in full,** so silence on an entry is not a confirmation of each line in it.

The entries that end in a question for the designer:

- **The main page of two places.** Drawn (H1 and every frame with the main page, Z1). Upright, the room is shared two parts over the pair and three under it, so the two doors stand a little above the middle, in the thumb's reach; on a small phone the parts shrink to the board's own margins. Nothing is added under the row. On its side: as built.
- **An ayah beside the wheel's band that is cut.** The fade is as I would draw it, at the strength you built.
- **«مع» before «القارئ: ».** No. The role, a colon, the name. The board now says so too.
- **A phone with no Google Play services.** In the sheet «الدخول», in place of the button: «لا دخول من هذا الهاتف: خدمات Google ليست عليه.» with «حسنًا».
- **«حرف اسمك» while the letter is the choice.** Yes, its circle carries the ring. The ring marks the choice, whatever it is.
- **A failed page with a second button.** The one that mends is the outlined button. Under it, 8 away, the way back as a button of words (`label`, `accentInk`, 48 to touch). This is your «أعد المحاولة» over «اخرج».
- **A failure in the dock and in the player bar.** The second line says the cause's sentence, in place of the state, for as long as the dock or the bar stays; its button shows play, which tries again. A press on the words opens the sound's own page.
- **How long a line with a button stays.** A line of confirmation: 4 seconds, as built (a return to the live keeps its 3). With «تراجع»: 5 (`live.undoSeconds`). With a button that mends («أعد المحاولة»): until it is pressed, the cause ends or the page is left.
- **A failure that belongs to no page.** The same dark line, with the `alert` icon in place of the check, for 6 seconds. No red.
- **The radio's sheet with one switch.** Nothing stands in for the three that wait: a sheet is as tall as what it holds. The time left stays at the end of the label's line, as built; where the two no longer share a line it moves under the label, over the segments.
- **«الإذاعة» in الإعدادات.** As built: the radio's page with its sheet over it.

**Words on the board brought in line with yours:** «ادخل البث»; «القارئ: » and the name; «مشرف» for every moderator; the rows of M6 and L4e, which name the act and not the person. **Not yet:** H1e, M5, M7, Z8, A1, A1b, O3 to O5 and N1 still carry older words that the owner has since changed, and the board's moon is still a flat drawing. The app's words win; the board follows in the next round.

## What changed in the files (30 December)

- **`tokens.json`.** New, all inside groups the generator already reads: `type.clock`; `measure.avatarMini` (20), `alarmButton` (56), `sunDisc` (48), `voiceRing` (4), `voiceBar` (16), `voiceBarRest` (3); `chat.answeredShownMs` (1600), `answeredFadeMs` (400), `namesShown` (4), `namesOffered` (8), `namesInMessage` (5); `live.voiceBeatMs` (40). Nothing was renamed or removed.
- **`ICONS.md`.** Six from Lucide: `reply`, `thumbs-up`, `thumbs-down`, `message-square-off`, `alarm-clock`, `volume-2`. Three drawn for the app, with their paths: `sun-dawn`, `sun-morning`, `sun-evening` (also in `brand/svg/`).
- **`COPY.md`.** Every new screen, and a last part with the words of this round that stand on no drawn screen.
- **`brand/android/res/drawable/`.** `ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`, `splash_mark.xml`.
- **`tests/`.** `tokens_check.py` now looks for the 39 values your generator's tests expect today (25 before), and holds the new sizes to the board with three more pins (80 in all).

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

- The live's card in ذِكر has two buttons: «ادخل البث» (it read «انضم للبث» until round 5), which opens the live, and **«استمع»**, which plays the live's sound right there without opening it (W2d).
- Listening only: no wheel, no chat, no hand. The person can leave the page or the app and it keeps playing. It needs no account.
- **They count as a listener,** the same as someone inside the live.
- While they listen, the card says «تستمع الآن» with the ayah being recited, and its buttons become «أوقف» and «افتح البث». «افتح البث» opens the live's screen without a gap in the sound.
- The dock at the bottom of every other screen shows the live with stop; a tap opens the live's screen (W2e). The notification and the lock screen have the control of point 15.
- One dock, one sound: starting it stops the radio or a recitation. When the live ends, the sound stops and the dock goes.

## Still open

**For the owner.** Each is drawn with the designer's pick, so nothing waits. Say the number and the letter to change one.

*New on 1 January.*

9. **The name of what a person keeps in «المرجعيات».** *Drawn:* «دراسة», and the shelf says «دراساتي». *Or:* «دفتر» («دفاتري»), which sounds more like a person's own notebook. *Or:* «مجموعة» as built, though it is now more than a group of ayahs.
10. **The books of the language.** *Drawn:* none in the app for now; the person writes their own note on a root (C4), and the place for the books is drawn as later (C4b). *Or:* one book, «مقاييس اللغة», which gives each root's first meanings briefly. *Or:* several books side by side, «العين», «الصحاح», «لسان العرب» among them. The last two bring hadith and earlier explanations inside their entries, which the house's rule keeps out today.
11. **The house's name at a clip's end.** *Drawn:* on when the page opens, two seconds, and a person may turn it off. *Or:* off until a person turns it on. *Or:* never.
12. **A study leaves the phone as text.** *Drawn:* yes, «صدّر نصًّا» in a study's ⋮: the question, each finding with its ayahs, the sections. *Or:* no; what a person concludes never leaves the app.
13. **«السياق» when place by place opens.** *Drawn:* on, one ayah before and one after. *Or:* off until the person asks.
14. **The widgets when a wallpaper is set.** *Drawn:* «لوّن ودجات البيت مثلها» is on. *Or:* off, and the person colours them from each widget's settings.

*From round 5, still the owner's.*

1. **The ⋮ on a message.** *Drawn:* a long press and the ⋮ both open the menu. *Or:* the long press alone, and the rows end with the hand of «أعجبني» only: calmer, and the words get the ⋮'s width.
2. **How many said «لم يعجبني».** *Drawn:* for those who run the live alone. *Or:* for everybody.
3. **Two hizbs at one sitting.** *Drawn:* one hizb at each recitation, and «اقرأ من الحزب ٤ الآن» when one is done. *Or:* a setting of one or two for each recitation.
4. **The line that tied the day's hizb to the live.** *Drawn:* gone. *Or:* kept, on the days the two are the same hizb.
5. **The name of the reading's settings.** *Drawn:* «أوقات التلاوة». *Or:* «وردي».
6. **How the three recitations call at first.** *Drawn:* all three as «إشعار». *Or:* «الفجر» as «منبّه» from the start.
7. **The alarm's page.** *Drawn:* always dark. *Or:* it follows the app's look.
8. **The main page of two places.** *Drawn:* the pair a little above the middle. *Or:* against the head, as built.

**Only the owner can settle these, and they are not choices of design.**

1. **The rule of sharing.** A verse is shared as plain text alone today. A clip is a picture and may carry the app's name. The rule needs his word before V1 to V6 are built.
2. **The recitation's terms,** for a clip that holds its sound and is posted by a person. To be read by whoever answers for the app.
3. **A text of the old dictionaries with clear terms,** if choice 10 is not the first.
4. **The roots' permission,** which the plan already lists: study shows roots on more screens than before.

**Settled since 23 December,** and no longer open: the pictures are without eyes, the moon page's sentences are the designer's drafts, and the two limits behind «قد لا تراه العين» stand (the owner handed the three to engineering).

**Still open from before.**

1. **Page 2's scale** is not in the kit. Measure its end-of-verse mark as page 1's was measured.
2. **The desktop console** is not final (point 29).
3. From the brief: whether Tilawa runs on iOS, ضِياء and فُرقان. **First launch** now has one page, the language question (F1); nothing else of it is designed.
4. The board still carries older words on H1e, M5, M7, Z8, A1, A1b, O3 to O5 and N1. The app's words win. Its moon on H4 to H10 is a flat drawing; H4s holds the sky as built.
5. **The English pages were not set on the board.** The rules are in round 6, part C.
6. **Q8r and Q9r** are pictures of the layout of 23 December, and all five pictures of the printed shape keep the older paper. Their sizes hold.
7. **The widgets G1 and G2** are the older drawings; G5 to G8 replace them. The «تلاوة اليوم» widget of its own is not drawn: the reading now stands inside قُرآن's widget.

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
| Round 5, the chat | L4a, L4e, M6, S5, and every chat on the board (the hand before the ⋮) | L4f (one's own menu), L4g (writing an answer), L4h (naming), L4i (brought to the answered message), K6 (the chat's pieces in every state) |
| Round 5, the live's page | L3c, L6a, W2d, W2e | L3k («في البث» in a break), L6e (the listener is back), S3e and S3f (the reciter cut off, and heard again), K7 (the voice is seen) |
| Round 5, «تلاوة اليوم» | W2, W2c (the card and its states), T1, T2, T3, T4 | T0 (the first opening), T4b (one recitation), T5 (the alarm's page), T6 (notifications), T7 (the leaves) |
| Round 4 | U6 (the ready notification's line), I2 (the Android icons under their masks), H4b (its note) | U4b and U4c (the required update, downloading and stopped), Q4c (the play button while it loads) |
| The main page of two places | H1, H1b, H1c, H1e, H1f, U1, U2, U3, U5, W2e, A4, Z1 | |
| Round 6 | O8 notes; M2, M3, M5, M7, M8 (their notes) | H4s (the sky as built), F1 (the language question), F2 (English as built), A3b (the language and the wallpapers in الإعدادات), O8b (the announcement as a notification), Q4d (the dock while it waits), T8 (the sixty hizbs), G5 to G8 (the widgets and their settings) |
| The study of the Quran | Q1c (the shelf), Q2 and every reader screen (no switch), Q3d (add to a study), Q6 (the row of a word), Q7 (the conditions), Q8 (one ayah), Q8L (the lock), Q9 (a study), E1, E2 (their notes) | Q8b (the verses like an ayah), Q8c (in my studies), C1 and C1b (a word's places, a root's forms), C2 (its written shapes), C3 (what stands beside it), C4 (the language), C5 (place by place), Q7a (where a search starts), Q7b (how a word is taken), Q7c (the results, four ways), Q7e (two words compared), Q9b (a study's ayahs), Q9c (its findings), Q9d (a finding), Q9e (a new study) |
| Wallpapers | | P1 (the shelf), P2 (one, with the widgets on it), P3 (where it goes), P4 (all twenty) |
| Verses as a short video | | V1 (share as text or as a video), V2 (setting it up), V3 (the six designs), V4 (being made), V5 (ready), V6 (the recitation is not on the phone) |
| Later | D1, D2 (the desktop console), H1d (a part opened, until a part is closed again), C4b (the books of the language) | |

The dark page of point 8 is the dark twin of every reader screen (Q2, Q3, Q4, S3 and the rest), not a screen of its own.
