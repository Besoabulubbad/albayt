# Requests to the designer

What engineering still needs from the design. **The open list is the first section: design v10.** Everything after it is the record of requests on designs v4 to v9, kept as history; a later design or [ADR 0036](adr/0036-design-v10-final.md) has answered or ended them.

## v10: answered three times, and what is still open (23 December 2026)

Rounds 1, 2 and 3 are answered in [`design/v10/DESIGN-ANSWERS-v10.md`](../design/v10/DESIGN-ANSWERS-v10.md), and the board is redrawn to match (ADR [0038](adr/0038-design-v10-answers.md), [0041](adr/0041-round-2-and-the-apps-own-update.md), [0042](adr/0042-design-v10-final-package.md)). Every "meanwhile" of those rounds has ended: build what that file says. The final package also brought the moon page (H4 to H10), the rules for sizes (Z1 to Z10), profile pictures, and the measures and states of the theme (K1 to K5), with a test report.

### Round 4, open

Not sent yet. Ten points. Until a point is answered, the app does what is written under "Meanwhile".

#### 1. After an update is installed, Android does not open the app again

The update's row and its notification say «الإصدار ١٫١. يُغلق البيت ويفتح من جديد.» (U6, U8).

- When an app replaces itself, Android closes it and removes its screen. Since Android 10 an app may not open a screen by itself from the background, so the new version cannot bring itself back. Only the store's own updater can.
- **Tried on the emulator (Android 17, 23 December):** when the install ended, the system opened the app again by itself, each time it was tried.
- **On the owner's phone (a Samsung), the same evening:** the app updated, closed, and stayed closed. So the drawn words are not true on every phone.

**Please say** what the row and the notification should promise when the app cannot open itself: for example «الإصدار ١٫١. يُغلق البيت أثناء التثبيت ، ثم افتحه.»

*Meanwhile:* the words promise only what happens on every phone: «الإصدار ١٫١. يُغلق البيت أثناء التثبيت.» And since 24 December 2026 the new version says that the update is done, in the update's notification: «اكتمل تحديث البيت», «الإصدار ١٫١ ، اضغط لتفتح البيت.»; a tap opens the app. It stays until the person taps it, swipes it away or opens the app (26 December 2026).

#### 2. The required update when its download stops

U4 draws the page with its button and says the button becomes the progress. U5 draws the stop as a line on the main page. The required page with a stopped download is not drawn.

*Meanwhile:* the reason (one of U5's three) takes the place of the page's line, and the button says «أعد المحاولة». While it downloads, the bar stands where the button was, with «يُنزَّل التحديث ، ٤٠٪» under it.

#### 3. The head's line without a city

The moon page's rules say that without a city "the phase, the night and how much is lit still show". Our astronomy cannot count the night without a place: a night starts at sunset, and the first night is the first evening the moon sets after the sun at the person's city. The same holds for the month's name near its first and last nights.

**Please say** what the head's line and H4 show before a city is chosen.

*Meanwhile:* the head's line is the phase's name alone («تربيع أخير»). On H4 the phase's name takes the title's place under the moon, with how much is lit and how far it is, and the row «اختر مدينتك لترى الشروق والغروب» takes the place of everything else.

#### 4. The player while it loads (the owner asked on 23 December)

Playing over the internet takes a moment, and nothing on the player says so. The owner wants it shown in قُرآن's player bar, in the dock and in the radio, from the tap until the first sound. It is not drawn, also not in the redrawn player bar (Q4).

**Please design:** the play button while the sound is being fetched, in the player bar (Q4), the dock (Q4b) and the radio (R1), and what it says to a screen reader.

*Meanwhile, built (24 December 2026):* a ring turns around the play button, a gap away from it (the ring token for the gap and for the line; the turning ring's colours and its 1.6 seconds), in the player bar and in the dock. The button shows the pause while it loads. A screen reader hears «يُحمَّل الصوت». The radio takes the same button with its stage.

#### 5. The launcher icon under a round mask

The Android icon is built from `brand/android/res` as delivered, and the final package did not change it. Under a round mask (the Pixel launcher) the two ends of the threshold line reach the edge of the circle. Android keeps only the middle 66 of the 108 grid safe from every mask; the mark is about 58 wide and sits low, so its lowest corners fall outside that circle.

**Please redraw** `ic_launcher_foreground.xml` (and the monochrome layer) so the whole mark, the line's round ends included, sits inside a circle of 66 at the centre of the 108 grid.

*Meanwhile:* the files as delivered. A test keeps the app's copies the same as the design's files, so the fix arrives by replacing them there.

#### 6. Where a person allows the update's notification

From Android 13 an app's notifications are off until the person allows them. The answers file asks for that leave on the first «ذكّرني» and when a notification switch is turned on in الإعدادات. An update needs neither, and الإعدادات (A3) has no switch for «تحديثات البيت», so a person who only reads never sees the update's notification. The owner's phone showed none.

**Please say** when the app asks: for example a switch «تحديثات البيت» in the group «التحديث», or once, after the first update is installed.

*Meanwhile, built (24 December 2026):* the app asks once, the first time «حدّث» is pressed in the app and the leave is missing. The download starts at once, and X1's sheet comes up with words for the update: «نخبرك بتحديثات البيت», «نحتاج إذن الإشعارات لنخبرك حين يتوفر إصدار جديد ، وحين يكتمل تحديثه.», «اسمح», «ليس الآن». After «ليس الآن» the app does not ask by itself again. A switch for «تحديثات البيت» in الإعدادات is not built.

#### 7. What a screen reader is told on the Mushaf page

A screen reader is now given the page ayah by ayah: the ayah's name, «البقرة ، الآية ٢٥٥», then its own words (24 December 2026; before, with the page fonts on the device, it was given the fonts' codes). Two things have no words in the design:

- the ayah being recited, or the one a search arrived at: nothing says so to a person who cannot see the lit band;
- the pause, sajda and quarter marks inside the text: the phone's voice reads them as it finds them, and the verse data is not changed for it.

**Please say** what is said of the recited ayah, and whether those marks are spoken or passed over.

*Meanwhile:* the recited ayah is not announced, and the marks are left to the phone's voice.

#### 8. A download that is under way when the person leaves the app

U2's line says «أكمل ما تفعل ، ونخبرك حين يجهز.», and the answers file says the row, the line and the notification always show the same state. U6 says the notification is for a person who has not opened the app, is sent once for each version, and goes away when the app is opened. So two cases are not drawn:

- the person presses «حدّث» in the app and leaves it before the file is here;
- the person presses «حدّث» on the notification, opens the app while the file comes, and leaves again.

**Please say** whether the notification takes the download up again when the app is left (its percent, then «تحديث البيت جاهز» or «تعذّر تحديث البيت»), although the app was opened since the version was found.

*Meanwhile:* it does not. Once the app was on screen, nothing more is posted for that version. The download goes on only as long as Android keeps the app alive, and the line says how it ended the next time the app is opened.

#### 9. The Mushaf page at large text on a short screen

The page never follows the text size: its letters follow the screen's width only. But the bars above and below it do grow with the text, and on a screen where the page is fitted to its height (the narrowest phone, the 560 column, most phones at 200% with the player open) they leave the page less height, so its letters come out smaller than at 100%: on the narrowest phone, 57 pixels at 100% become 53 at 200%, and 47 become 40 while the player is open. A person who made their text larger gets a smaller Mushaf. (Measured with the bars of Q2, 24 December 2026. The top bar of Q2 holds no words and no longer grows; under the bars before it, 60 became 44.)

**Please say** which gives way: the bars keep to their 100% size on the reader, or the page keeps its letters and scrolls, or the bars hide by themselves sooner at large text.

*Meanwhile:* as built. The page check lists every page and look where it happens (`KnownFaults.kt`).

#### 10. The Moon page's words where the design is silent

H4 and H4b are built (24 December 2026). The board gives one evening in one city; the page also has to speak on every other evening and place. Each line below is what the app says now.

- **The moon below the horizon:** «القمر تحت الأفق الآن», and under it «يشرق ٤:٤٩ م من الشمال الشرقي».
- **Where the moon does not rise or set for days** (far north or south): «لا يشرق اليوم» under the first; in the card of three, «لا يغرب» for a moon that stays up, and «—» for a rise that is days old. Where it does not come up at all, the card of three is not drawn.
- **Where the sun does not set,** so no night can be counted: the phase's name takes the title's place, as without a city.
- **A search that finds no city:** «لم نجد مدينة بهذا الاسم».
- **The approximate location refused or not to be had:** the row's second line becomes «الموقع غير متاح ، اختر مدينتك من القائمة».
- **The eight phases** in words are the main page's: محاق، هلال، تربيع أول، أحدب متزايد، بدر، أحدب متناقص، تربيع أخير، هلال متناقص. `COPY.md` has «بدر» only.
- **On the month, the crescent and the moments:** «تبدأ مع غروب…» for a night still to come; «على يمين مغرب الشمس»; «والقمر يشرق»; the planets' names (عطارد، الزهرة، المريخ، المشتري، زحل); «حلقي» and «كلي» for the other kinds of eclipse; and a page that cannot be computed for the city (no night can be counted there), which holds only its bar and the way back, with no words.

**Please say** if any of these should read otherwise.

*Meanwhile:* as written.

### Decided, not asked

The final package left three choices to the owner. The owner handed them to engineering on 23 December ("you decide"). Each takes the designer's own default.


- **The public pages' look** (`site/`; engineering, 26 December 2026). No frame draws a web page. The site copies the design's colours, type scale, radii and spaces by value from `tokens.json` into its one stylesheet, follows the reader's light or dark, and keeps the accent's rule (a link is black in light and yellow in dark, never yellow words on white). It ships no font file: IBM Plex Sans Arabic is named first and the reader's own Arabic font stands in. No script, no image, no icon. What was decided and why: [specs/public-pages.md](specs/public-pages.md), "The look".
- **The real sign-in, «احذف حسابي», and the words that had to become true with them** (engineering, 26 December 2026, with the session and the account bound to Firebase on Android; `docs/specs/screens/account.md`, `docs/specs/realtime.md`, "The Android side"; the public pages' "Where the documents and the code disagree"). The Arabic is engineering's and waits for the owner's eye. Every line that changed, before and after:
  - **Who is shown the way in, said in one line** (no frame). Under the row «دخول» of a visitor's حسابي, while the sign-in is being tried: «الدخول قيد التجربة ، ويظهر لك لأنك فعّلت «النسخ المبكرة» في الإعدادات.» It is a line under a group of rows, as «ما نحفظه عنك» has them. It goes when the sign-in is open to everyone.
  - **«احذف حسابي» stands on حسابي, under خروج,** in the same list, with `trash-2`, and with no chevron, as خروج has none. The board draws it under الخصوصية in الإعدادات (A3) and at the foot of «ما نحفظه عنك» (A9). It was put on حسابي by the main session's instruction for this version, beside the account's other act; the board's two rows join with what an account holds (the map's version 7) and open the same question. **The public page's path is: حسابي ← «احذف حسابي».**
  - **An owner of the house is not shown «احذف حسابي»** (the rules' `deleteRefusal`). If the service refuses all the same: «حساب مالك البيت لا يُحذف من هنا.», and «احذف حسابي» in the question cannot be pressed.
  - **The question before «احذف حسابي»** (no frame; the map's open point 7). Head: «تحذف حسابك؟». What goes: «يُحذف الآن اسمك وصورتك وبريد دخولك ودورك ، ولا يُستعاد شيء منها. وإن دخلت بعدها فهو حساب جديد برقم جديد.» What stays: «يبقى رقم حسابك محجوزًا بلا صاحب ، وسطور سجلّ الأدوار بعلامة مكان اسمك ، ونُسخ Google الاحتياطية حتى ١٨٠ يومًا. وما على هاتفك يبقى عليه: علاماتك ومجموعاتك وملاحظاتك.» Then «احذف حسابي» as the board's `.btnd` (a `danger` outline and `danger` words) over «ليس الآن». While it deletes: «جارٍ الحذف». When it could not: «تعذّر الحذف» with the cause's line and «أعد المحاولة». The words are the research's recommendation for question 14: "what is deleted at once, what stays with nobody's name, and that Google's backups follow within months".
  - **«عندنا» gains three rows,** so that what is kept is a row. After «بريد الدخول»: «الاسم الكامل» with «يراه الملّاك والمشرف الأول» (ADR 0056; the owner: "owners and top moderators". This takes the place of the words proposed for it under "Three sets of words rewritten", «اسمك الكامل» with «كما في حساب Google أو Apple ، …»). After it: «ما يعرّفنا به Google أنك أنت» with «رقم من Google ورقم منّا لحسابك ، لا يراهما أحد» (the provider's lasting id and Firebase's own). After «دورك ، ومتى انضممت»: «سطور سجلّ الأدوار التي تذكرك» with «من أعطاك دورًا أو أخذه ومتى ، ومن أعطيته أنت. يراها الملّاك».
  - **«عندنا»'s closing line was not true.** Before: «محفوظة لدى خدمة Firebase من Google ، وتُحذف كلها حين تحذف حسابك.» After, two lines: «محفوظة لدى خدمة Firebase من Google.» and «حين تحذف حسابك تُحذف فورًا ، إلا ثلاثة: رقم حسابك يبقى محجوزًا بلا صاحب ، وسطور سجلّ الأدوار تبقى بعلامة مكان اسمك ، ونُسخ Google الاحتياطية تُمحى خلال ١٨٠ يومًا.»
  - **The row of the reminders is unchanged,** «البثوث التي طلبت التذكير بها» with «وعنوان هاتفك الذي يصله التنبيه»: read again and true of the service as it will be. **But nothing of a phone is kept with an account by this version:** the app does not give the service its messaging address at a sign-in, though the function can take one. That address is the install's own number, which the counting's library also knows the install by; whether an account may be tied to it is not decided anywhere, so it was not sent. *For the owner,* with the reminders. The public page says the address is kept "from the sign-in on": that is not so yet.
  - **The words of a search that found nothing are not counted, so the app no longer says they are** (words the owner has seen, changed). Nothing sends them: the place that would keep them is not built (the tracking plan, "Searches that find nothing"; `NoUnlinkedSink` is what every build is given). Taken out, each to return in the change that builds the place:
    - «ما نحفظه عنك», «ما نعدّه»: the row «كلمات بحث لم نجد لها نتيجة» with «الكلمات وحدها ، بلا رابط بك أو بهاتفك. تُحذف بعد ستة أشهر.»
    - The same group's closing line. Before: «إن أوقفته: يتوقف العدّ فورًا ، ونحذف ما عددناه من هاتفك. كلمات البحث لا رابط لها بهاتفك ، فتُحذف وحدها بعد ستة أشهر.» After: «إن أوقفته: يتوقف العدّ فورًا ، ونحذف ما عددناه من هاتفك.»
    - The main page's line that says counting is on (H1f). Before: «أعداد مجهولة ، وتقارير الأعطال ، وكلمات بحث لم نجد لها نتيجة. لا اسم ولا مدينة ولا ما تقرأ. وتوقفه متى شئت.» After: «أعداد مجهولة ، وتقارير الأعطال. لا اسم ولا مدينة ولا ما تقرأ. وتوقفه متى شئت.»
  - **A phone with no Google Play services is told nothing.** Google's sheet cannot be shown on it; the session then offers no way in for that run of the app, the sheet «الدخول» closes and the page is a visitor's. Nothing false is said, and nothing is said. *For the designer:* one line for it; none of the nine causes' lines is true of it.
  - **A way in the person closed, and one Google did not let finish, look the same to the app** (Android's own page says so), and nothing is said for either: Google's own sheet has said what it had to.
  - **Still kept and not a row of «عندنا»:** when the sign-in was made and last used and whether its email is verified (Firebase's own); when the role last changed; a part of the app opened for the person by name; Google's log of a sign-in's address, for a few weeks. *For the owner:* a row for each, or one row for "what the sign-in's service records by itself".
  - **Three permissions came with the sign-in's libraries** and are left in for the first version (ADR 0057): two for fingerprints and one of Google's services, none of which the app uses or the phone asks the person for. *Proposed:* taken out once a sign-in has been seen to work on a phone.
- **Three sets of words rewritten so that they stay true once accounts exist** (the owner, 26 December 2026: "Fix those. Yes rewrite"; the map of stage 5, points 4, 5 and 11; ADR 0054). They bind every screen built from here on; the Arabic is engineering's and waits for the owner's eye.
  - **The sign-in sheet's last line (A4).** «نحفظ اسمك وأسئلتك فقط» is not true: more is kept. It becomes «نحفظ الاسم الذي تختاره ، وصورتك ، وبريد دخولك ، وأسئلتك. كل ما نحفظه مكتوب في «ما نحفظه عنك».»
  - **«ما نحفظه عنك», the part «عندنا» (A9),** for a signed-in person, one row each, and nothing kept that is not a row: «الاسم الذي يراه الناس»; «صورتك» with «رقمها بين ٣٦ صورة»; «رقم حسابك»; «بريد الدخول» with «يراه الملّاك وحدهم»; «دورك ، ومتى انضممت»; «أسئلتك»; «من حجبتهم»; «البثوث التي طلبت التذكير بها» with «وعنوان هاتفك الذي يصله التنبيه»; «طلبك أن تتلو ، ومحادثته» with «يُحذفان بعد ثلاثين يومًا من الرد». Under them one line: «محفوظة لدى خدمة Firebase من Google ، وتُحذف كلها حين تحذف حسابك.» Reminders are split by where they truly are: the moon's stay under «على هاتفك»; a live's are under «عندنا», since they are pushed.
  - **One more row of «عندنا», owed with the app's Firebase side** (the owner's answer to the accounts' question 3, 26 December 2026, as it reached engineering; [ADR 0056](adr/0056-the-providers-full-name-is-kept-with-the-account.md), proposed): the full name that Google or Apple gives is kept with the account. Engineering's words for the row: «اسمك الكامل» with «كما في حساب Google أو Apple ، يراه الملّاك ومن له دور «مشرف أول»». The second line says who the rules show it to today; the answer as it reached engineering says owners alone, and if that is meant, the line becomes «يراه الملّاك وحدهم» and the rule changes with it. The Arabic waits for the owner's eye. Not built: no published build has an account.
  - **No line follows a person's gender, and no name is put into a grammatical case.** The app asks nobody for it and a chosen picture is not an answer. A role is named as a role, not as a description of the person: the tag says «مالك», «مشرف أول», «مشرف», «قارئ» for everyone; «عضوة منذ مارس ٢٠٢٦» becomes «في البيت منذ مارس ٢٠٢٦»; «صرتَ مشرفًا» becomes «لك الآن دور المشرف», and «لم تعودي مشرفة» becomes «لم يعد لك دور المشرف»; «أوقف كتابتها» becomes «أوقف الكتابة», and what is said after it «أُوقفت كتابة سارة»; «أخرجها» becomes «أخرج من البث»; «ميكروفونها مفتوح» becomes «الميكروفون مفتوح» under the person's name; a question about a person puts the name after a colon as the person wrote it: «تزيل دور المشرف عن: أبو يوسف؟».
- **An account's screens: the sign-in, the name, حسابي signed in, the pictures, the rules** (A1, A1b, A1c, A4, A4b, A7, A9, H1, H1c; engineering, 26 December 2026, with the map of stage 5's version 5; `docs/specs/screens/account.md`, "An account"). Built over a stand-in for the service; no published build shows any of it. The owner ruled with it that خروج asks first. Decided inside that, not asked:
  - **The sheet of the sign-in stands over حسابي, not over the main page.** A4 draws it over the main page, and H1c puts «دخول» where the way to حسابي was; so by the board a visitor has no way to الإعدادات once a build can sign in. The main page's «دخول» opens حسابي with the sheet over it: closing the sheet leaves the visitor on حسابي, with الإعدادات, «قواعد البيت», «عن البيت» and a row «دخول» that opens the sheet again. A4b's sheet is drawn over حسابي already, so a first sign-in goes from one sheet to the next on one page. The cost: a visitor who wants الإعدادات meets the sheet first, every time. *For the designer:* where a visitor's way to الإعدادات is, once the chip says «دخول». Until answered, as built; the counts will say how many visitors press «دخول» and then open الإعدادات (`settings` from `sign_in`).
  - **The row «دخول» of a visitor's حسابي** has the person's icon and, as its second line, A4's own words for what an account is for: «للسؤال عن آية ، والكتابة في الاستراحة ، وطلب الانضمام». No frame draws the row.
  - **The sheet's last line keeps the board's last sentence.** The rewrite of 26 December replaced «نحفظ اسمك وأسئلتك فقط»; «بدخولك تقبل قواعد البيت.» was never untrue and stays after it.
  - **Two buttons of words under that line,** «ما نحفظه عنك» and «قواعد البيت», since the line names both pages and A7's caption says the rules are "also linked from the sign-in sheet". The board draws the line alone. Words inside a sentence that can be pressed have no look in the design and no target of 48.
  - **While a sign-in is under way** the two buttons cannot be pressed and a line under them says «جارٍ الدخول» beside the turning ring: the design's words for entering a live (answers, point 13), which are the same word in Arabic. A button has no working look in the design.
  - **A failed sign-in is one line over the buttons,** «تعذّر الدخول ، لا اتصال الآن.», with «أعد المحاولة» at its end, as a note's failed keeping is said. «تعذّر الدخول» is the design's for a live that could not be entered; here it is the sign-in's. The same shape says «تعذّر الحفظ» for a name and «تعذّر الخروج» for a sign-out.
  - **A name's sheet left with no name leaves حسابي.** A4b draws no way out of its sheet. Back, and a press beside it, leave the page; the person is signed in with no name, and is asked again whenever حسابي is opened. Holding a person inside a sheet they cannot leave was the other way, and was not taken. *For the owner:* what a signed-in person with no name may do in a live.
  - **A4b's field with no name from the provider** is empty, with «الاسم» in its place (the map's point 2).
  - **The «عدّل» sheet,** which A1's caption describes and no frame draws: the head «الاسم الذي يراه الناس» (A9's rewritten row), the field, «من حرفين إلى ٣٠ حرفًا.», the row «صورتك» with a chevron, and «احفظ».
  - **The question before خروج** (no frame): «تخرج من حسابك؟», «ما على هاتفك يبقى عليه: علاماتك ومجموعاتك وملاحظاتك. وتعود إلى حسابك متى دخلت من جديد.», then «خروج» as the sheet's one filled button over «ليس الآن». Not in the look of a deletion: nothing is deleted. The Arabic is engineering's and waits for the owner's eye.
  - **«في البيت منذ» names a month and a year,** in the months' names the board writes («مارس»): يناير, فبراير, مارس, أبريل, مايو, يونيو, يوليو, أغسطس, سبتمبر, أكتوبر, نوفمبر, ديسمبر. Also for an account made today.
  - **The number is copied in Latin digits,** as the service wrote it, and shown in Arabic-Indic ones. The line that says so, «نُسخ رقم الحساب», is the design's line of confirmation, for four seconds.
  - **A chosen picture shows as chosen at once,** before the service has answered, and returns to the one the account keeps if it could not be kept; the failure is a line at the page's foot with «أعد المحاولة». The board says "a tap chooses and saves at once" and draws no state between.
  - **حسابي signed in has the rows whose pages exist:** الإعدادات, «قواعد البيت», «عن البيت», then خروج alone. الإعدادات keeps the second line it has, «المظهر ، حجم الخط ، التحديث», not the board's «… ، التنبيهات».
  - **«قواعد البيت» shows only in a build that has a service** (in حسابي and in «عن البيت»): its rules speak of the live, of moderators and of messages, and a build with none of them would say what is not true of it (ADR 0048).
  - **The numbered row of A7** (the board's `.anum`) joined the design system as `NumberedRow`: the box grows with the text, where the board fixes its height at 28. **`shield` joined the icons,** for the rules' row, from the same Lucide version.
  - **A9 for a person who holds a role:** the board's one line stands in the switch's place, with a second line that is engineering's, for the one word the phone keeps so that such a person is not counted with no connection: «يحفظ هاتفك أنّ لك دورًا ، لا أيّ دور هو ، لئلا يُعدّ استخدامك وهو بلا اتصال.» The rows that say what is counted stay; the line about turning the switch off goes with the switch.
  - **Answered, 26 December 2026** (the entry above this one, "The real sign-in"): the full name has its row, the closing line says what a deletion leaves, and «احذف حسابي» is built. What follows is as it was written. **Open, for the owner, in the rewritten rows of «عندنا»:** (1) the full name a provider gives is shown to owners and a «مشرف أول» (ADR 0040; the seam) and has no row, so "nothing kept that is not a row" does not hold for it; (2) the line under the rows says everything goes "when you delete your account", and «احذف حسابي» comes with a later version; (3) it names Firebase, which is the service that will be. None of the three reaches a person before the service exists.
- **A person, as drawn: the circle, the pictures, the tag, the picker, the head, a row** (A1, A1b, A1c, A1d, O3, O4; engineering, 26 December 2026, with the map of stage 5's version 3; `docs/specs/screens/account.md`, "A person, as drawn"). The owner ruled the same day that the pictures are the set without eyes or mouths and that everyone sees of a person only the chosen name, the picture or the letter, and a role's tag. Decided inside that, not asked:
  - **An account keeps a picture's number, not its id.** The answers say "kept with the account by its id (for example `young-woman`)"; ADR 0054, which is later and the product's, says "the number of their picture (one of 36, or none)". The numbers are the order of `avatars.json` on 26 December 2026, 1 for `young-man` to 36 for `star`, and never change: a picture added later takes 37, whatever its group, and a number whose picture is taken away draws the letter.
  - **One set of shapes, in the six tones by name.** The design gives 36 files for each look in fixed colours, and the token file names the six tones. The build reads both sets, holds them to be one drawing, reads each shape's tone from its two colours together, and the app draws that one set in the tokens. The app's tree holds no copy of a picture.
  - **The hairline around a picture is `border.hairline` in `lineSoft`,** inside the edge. The board draws it as a line of 1 on the picture's own 48 box, so it is 0.7 at 32 and 1.2 at 56; a line's width has a token, and it is used.
  - **The letter** is the first letter or digit of the chosen name, with the marks written over it, as a capital where the script has one; what comes before it and is neither is passed over. A name with no letter leaves the circle empty. The board shows Arabic first letters only.
  - **A letter stays inside its circle.** In a circle of 52 it does not grow with the text, as the board's style has it (`.av.l{font-size:17px}`). In circles of 40 and 32 the board's style grows it with the text without end, which at 200% is a letter of 24 in a circle of 32: it left its circle in the first pictures. It grows as far as 130% (`textScale.mid`) and stops, as the other words inside a drawing of a fixed size do (the index's hizb mark, the moon's drawings). The main page's circle follows the same rule, so its letter is smaller than it was at 150% and above.
  - **«حرف اسمك» has no mark when the letter is the choice.** A1c draws that state, with no ring anywhere; its caption says "the yellow ring marks the choice" and that the letter "is what everyone has until they choose". So a chosen picture has the ring, and the letter's row says by its second line when it shows. A screen reader is told the row is the chosen one. *For the designer:* whether the letter's circle should carry the ring while it is the choice.
  - **The chosen picture's ring is the speaker's:** `border.ring` of `accent`, `border.ring` away. A picture of 56 with it is the cell's 64 exactly.
  - **A press on a picture washes its whole cell,** in the corner `option`, and a keyboard's ring follows the cell. The board draws no pressed look for it.
  - **Four in a row at every width.** In the page's column of 560 a cell is 129 wide; the pictures do not grow and no fifth joins them.
  - **Nothing is drawn on a circle for the reciter or for a raised hand,** because no frame draws anything: L3c says «القارئ» under the name, and M5 lists who asks as rows. The states a circle has are the ones drawn: the speaker's ring, the quiet letters of the strip during the recitation (`.avs.mt`), and the microphone's mark (`.mc`).
  - **The microphone's mark stands at the start side,** where the board's Arabic frames put it at the right: 4 below the circle, and 6 beside one of 52 or 7 beside one of 40, as measured on L3c and S5. No frame draws it on a circle of 32; there it takes the measures of 40.
  - **`mic-off` joined the icons now,** for that mark, from the same Lucide version; `mic` gained a second meaning, an open microphone, as `ICONS.md` lists it.
  - **What a screen reader is told of a circle.** Beside the person's name, nothing: the name is read once. By itself: the name, then the role in its tag's word, «عنان ، قارئ», and the state in the screen's own words. The picture's name is said only where a picture is chosen. The board has no words for any of it.
  - **The head's chip «عدّل» goes under the words from 150%,** at the end, as a row's button does. The board's rule for large text names rows, strips and cards, not the head; at 200% on a narrow phone the chip beside the words leaves the name a third of the width.
  - **A tag goes under a name too long to leave it room,** at the start, in the head and in a row. The board draws short names with the tag beside them; with the longest name a person may choose (30 letters) at 200%, a tag kept beside it squeezed the name into five lines.
  - **The number's line in A1 is one button,** the words and the copy mark together, 48 high to touch over the line above it and the room under the head, and it takes only its line's height. A screen reader hears the number, and that a press copies it, in the screen's word.
  - **The head keeps 14 under it with the chip and 12 without,** as A1 and O4 draw their two forms.
  - **A person's row has two heights:** 56 with 8 above and below and 10 between its parts in the list of accounts (the board's `.acc`), and a list's own 48, 10 and 12 for the people of a live (`.row`).
  - **The four groups' names, the 36 spoken names and the four roles' words are kept with the design system,** the first words it holds: they belong to its own pictures and tag, on whichever screen those are drawn, and a test holds the first two to `avatars.json`. Every other word stays its screen's.
  - **The main page's circle is now a button to a screen reader.** Its spoken words «حسابي» had hidden that it can be pressed. Nobody met it: nobody is signed in yet.
- **The request to become a reciter: «اطلب أن تتلو», «طلبك أن تتلو», «طلبات التلاوة», one request** (no frame; engineering, 26 December 2026, to ADR 0054, which the owner asked for in his own words: "we want to add a way for users to request to be reciter. And owner can see them and accept them", "it will be like a full request, because we need to speak with them maybe in app chat"; `docs/specs/screens/account.md`, "The request to recite"). No frame of the design draws any of it, and there is no designer to ask: the look is made of pieces that exist, and every word is engineering's and waits for the owner's eye. Decided, not asked:
  - **Its look.** Each answer is the tall field of A5, with a label over it and a line under it; where the request stands, what was written and each line of the conversation are cards; the list is `PersonRow` with M5's lines; the rows are O2's; the questions are the sheets of خروج and O4b. **The conversation has no bubbles:** the design system has none until the live's chat (L4) is built, so a line is a card with which side wrote it and when over its words, oldest first. When L4's bubbles exist, this conversation takes them.
  - **Its name on the row** is «اطلب أن تتلو», the words the owner's task gave, and «طلبك أن تتلو» once there is a request, as «ما نحفظه عنك» already names it. ADR 0054's «اطلب أن تكون قارئًا» follows a person's gender, which the ruling of 26 December forbids.
  - **Where the rows stand.** In حسابي, a list of its own between the head and the places. For an owner, a row of «إدارة البيت» between the accounts and the record. For a «مشرف أول», who never sees that page, a second row of the list on top of الإعدادات.
  - **Who is offered to ask:** a member. A visitor has no row; a person who holds a role has none either ("a person has one role, and theirs is taken"), and a page reached all the same says «لك دور في البيت ، والطلب لمن لا دور له.» A person whose request was accepted keeps the row, to read the answer, for the thirty days the service keeps it.
  - **One page for the person,** which changes with where the request stands, and not a page for each state. It begins with what a request is, before anything is asked: «اطلب أن تتلو في البيت», «القارئ يتلو القرآن في بث البيت لمن يحضر. تكتب طلبك بكلماتك ، فيقرؤه الملّاك والمشرف الأول ، ويكتبون إليك هنا.», then «خمسة أسئلة ، وتحت كل سؤال لماذا نسأله. لا رقم هاتف ولا عنوان ولا وثيقة.», «يُحفظ ما تكتبه على هاتفك وأنت تكتب ، ولا يقرؤه أحد قبل أن ترسله.», «لا يصلك تنبيه بالرد أو برسالة بعد: تجدهما هنا حين تفتح البيت.», «يُحذف الطلب ومحادثته بعد ثلاثين يومًا من الرد ، وفورًا إن سحبته.», and «ابدأ الطلب».
  - **The five questions and why each is asked.** «ماذا تحب أن تتلو ، ولمن؟» («ليُعرف أي بث يناسب تلاوتك ، ومن يحضره.»); «ما الذي تبحث عنه في التلاوة هنا؟» («ليُعرف هل يعطيك البيت ما تريده.»); «بأي رواية تتلو؟» («لتُكتب روايتك مع بثك ، فيعرفها من يسمع.»); «ماذا تلوت لغيرك من قبل؟» («ليُعرف ما اعتدته: مسجد ، أو حلقة ، أو بث ، أو لا شيء بعد. ولا يُشترط شيء منها.»); «أي الأيام والساعات تناسبك؟» («ليُعرف أي أوقات البث تناسبك.»), with «يُرسل مع طلبك توقيت هاتفك: Asia/Amman ، ليُفهم أي ساعة تقصد.» An empty field says «إجابتك»; under each, «٢٤ / ٢٠٠٠».
  - **A request needs all five answers** before «أرسل الطلب» can be pressed: «أجب عن الأسئلة الخمسة ليُرسل الطلب.» The owner asked for a request with "good information about the reciter"; the service itself takes any. An answer is at most 2,000 characters and a line of the conversation 1,000, the service's own guards.
  - **Its states' words.** On the row: «لم يُرسل بعد», «أُرسل ، ولم يُردّ عليه بعد», «في محادثة», «قُبل», «اعتُذر عنه». On the page: «أُرسل طلبك» with «أُرسل اليوم ، ٩:١٢ ص.»; «طلبك في محادثة» with «آخر رسالة …»; under both «يقرؤه الملّاك والمشرف الأول. لا يصلك تنبيه بالرد أو برسالة بعد: تجدهما هنا حين تفتح البيت.»; «قُبل طلبك», «قُبل … ، وصار لك دور القارئ.»; «اعتُذر عن طلبك», «اعتُذر عنه ….», «كُتب لك مع الاعتذار:», «تستطيع أن تطلب من جديد من يوم ٨ يناير.», then «تستطيع أن تطلب من جديد الآن. حين تبدأ طلبًا جديدًا يُحذف هذا الطلب ومحادثته.» with «اطلب من جديد»; under an answered request «يبقى الطلب ومحادثته هنا ثلاثين يومًا من الرد ، ثم يُحذفان.» The verb for a decline is «اعتُذر», never «رُفض».
  - **«اسحب الطلب» asks first:** «تسحب طلبك؟», «يُحذف الطلب ومحادثته فورًا ، ولا يُستعاد شيء منهما. وتستطيع أن تطلب من جديد متى شئت.», «اسحب الطلب» over «ليس الآن»; then the line «حُذف طلبك وما كُتب فيه». While it is being written the same act is «احذف ما كتبت», with «تحذف ما كتبت؟» and «يُحذف ما كتبته في هذا الطلب ، ولا يُستعاد.»
  - **The conversation's words.** «المحادثة»; «أنت» and «البيت» to the person, the person's name and «البيت» to those who answer, each with its "when" as the record says one; «لا رسالة بعد.»; the field «رسالتك» with «نص فقط. تُقرأ حين يُفتح البيت ، فلا تنبيه بها بعد.» and «أرسل»; «جارٍ الإرسال»; «لم تُرسل الرسالة ، …» with «أعد المحاولة»; after the answer «أُجيب عن الطلب ، فلا يُكتب في محادثته بعدها.»
  - **Those who answer.** «طلبات التلاوة» with «لا طلب ينتظر ردًّا», «طلب واحد ينتظر ردًّا», «طلبان ينتظران ردًّا», «٣ طلبات تنتظر ردًّا», «١١ طلبًا ينتظر ردًّا»; the list's two groups «تنتظر ردًّا» and «أُجيب عنها»; a row's lines «في البيت منذ مايو ٢٠٢٦», the request's first words, and «أُرسل …», «في محادثة ، آخر رسالة …», «قُبل …», «اعتُذر عنه …»; «لا طلب بعد» with «حين يطلب عضو أن يتلو يظهر طلبه هنا. ولا يصلك تنبيه به بعد: تجده حين تفتح هذه الصفحة.»; the page «طلب تلاوة» with «الطلب», «توقيت الهاتف: Asia/Amman», «قُبل هذا الطلب ….», «اعتُذر عن هذا الطلب ….», «كُتب مع الاعتذار:», «لم يعد هذا الطلب موجودًا» with «سُحب ، أو مضى ثلاثون يومًا على الرد عليه.»
  - **Both answers ask first.** «اقبل»: «تقبل طلب: نور؟», «يصير لهذا الحساب دور القارئ فورًا ، ويُكتب ذلك في سجل التغييرات. ولا يُكتب في المحادثة بعدها.», «اقبل» over «تراجع». Giving a role from a person's page asks nothing (O4); this one ends the request and its conversation, which cannot be undone. «اعتذر»: «تعتذر عن طلب: نور؟», «يقرأ من طلب اعتذارك حين يفتح البيت ، ويمكن الطلب من جديد بعد أسبوع. ولا يُكتب في المحادثة بعدها.», the field «جملة لمن طلب ، إن شئت» with «تُقرأ مع الاعتذار. اتركها فارغة إن لم تشأ.», «اعتذر» over «تراجع».
  - **Each refusal's sentence,** in the table of `screens/account.md`: «يجيب عن الطلبات المالك والمشرف الأول ، لا غيرهما.», «يكتب الطلب ويرسله ويسحبه من طلب ، لا غيره.», «لك طلب قائم ، ولا يُفتح طلبان معًا.», «لم يمضِ أسبوع على الاعتذار بعد.», «لم يعد هذا الطلب موجودًا.», «لم يُرسل هذا الطلب بعد.», «انتهى هذا الطلب: أُجيب عنه أو سُحب ، فلا يُغيَّر فيه شيء.», «لم يُقبل الطلب: قواعد البيت لا تعطي هذا الحساب دور القارئ الآن.», «هذا الطلب ليس لك أن تراه.»
  - **The states no frame draws:** waiting («جارٍ البدء», «جارٍ الإرسال», «جارٍ الحذف», «جارٍ القبول»), failed («تعذّر بدء الطلب», «تعذّر إرسال الطلب», «تعذّر حفظ ما كتبت», «تعذّر حذف الطلب», «تعذّر فتح الطلب», «تعذّر التحديث», «تعذّر عرض الطلبات», «تعذّر القبول», «تعذّر الاعتذار», each with the cause's own line), closed, and the grey blocks of a wait.
  - **Not drawn, because not built:** the private room to hear the person, and any word about a notification other than that there is none yet. *For the owner:* the words above; and whether a request should need all five answers.
- **The owner's page: the way in, «إدارة البيت», the accounts, a person's account, the record** (O1, O2, O3, O3b, O4, O4b, O4c, O5; engineering, 26 December 2026, with the first part of the map of stage 5's version 8; `docs/specs/screens/account.md`, "«إدارة البيت»"). Built over a stand-in for the service; no published build shows any of it, and no signed-in person who may not use it. The Arabic is engineering's and waits for the owner's eye. Decided, not asked:
  - **The page has the rows whose pages exist:** «الحسابات والأدوار» and «سجل التغييرات», each in its own list. O2's other four rows join with O6, O7 and O8.
  - **O1's second line names what the page has today,** «الأدوار ، سجل التغييرات»; the board's «الأدوار ، ما هو مفتوح ، الإذاعة» is the page with all of its rows, and returns with them.
  - **O1 for a «مشرف أول»** reads «الأدوار», as the caption says, with a second line the caption does not give: «دور المشرف ، ودور القارئ», the two roles that are his to give.
  - **O2's count has the plural's forms** («حساب واحد», «حسابان», «٣ حسابات», «١١ حسابًا»), says «جارٍ العدّ» only once the wait has lasted, and «تعذّر العدّ» with the cause's line when it could not be asked. Its record line says a day: «آخر تغيير اليوم», «… أمس», «… ٢١ ديسمبر»; «لا تغيير بعد» for an empty record.
  - **O3b's field has O3's own placeholder,** «اسم ، بريد ، أو رقم حساب»: the board draws that field with words typed in it. The line under it says that an email must be whole.
  - **A person a «مشرف أول» may not open is found and shown,** with the tag and the full name, with no chevron, and a press does nothing. The caption says he "cannot open this page for an owner or another «مشرف أول»"; hiding them from the search would say that they are not there.
  - **An owner opens every page, another owner's and their own too,** as O4c's caption says ("other owners see this page without the button"; the top owner "has no such button on his own page").
  - **The roles are the design system's option boxes as they are,** on the page's ground, 16 from its sides and 8 apart, as R2 lays them out. O4 draws them inside a list's surface, whose style would cut their corners.
  - **A change that takes something away is asked about first:** every change away from a role, but for a «مشرف» made «مشرف أول». O4b's caption says "taken away or lowered"; a «قارئ» made a «مشرف» recites no longer, so that is asked about too.
  - **The question's words for every role,** where the board gives the moderator's, and all of them rewritten by the ruling of 26 December: «تزيل دور المشرف عن: أبو يوسف؟», then what goes at once and what the account holds afterwards, in sentences about «الحساب» ([account.md](specs/screens/account.md) lists each). The button is «أزل دور المشرف» where the board says «أزل الإشراف».
  - **The question before ownership is taken,** which O4c's caption names and no frame draws: «تزيل الملكية عن: عبد الله؟», «يزول عن هذا الحساب كل ما للمالك فورًا ، حتى في بث يجري الآن ، ويبقى بلا دور. والملكية لا تُعطى إلا من الخادم.», «أزل الملكية» over «تراجع».
  - **The line that says a role was given** is the record's own sentence, «أُعطي دور القارئ إلى: أبو يوسف», with «تراجع», for the caption's five seconds. «تراجع» gives back the role held before, and both changes are in the record.
  - **While a role is on its way** the options cannot be pressed and a line says «جارٍ الحفظ»; a failure is «تعذّر الحفظ» with the cause's line and «أعد المحاولة», as on حسابي.
  - **Every refusal has its own sentence** under the options, nine of them (account.md lists each), and a role changed by someone else its own: «تغيّر دور هذا الحساب من حساب آخر.» The board draws none.
  - **Where there is nothing to choose, the role stands in O4c's card:** on an owner's page, and on a «مشرف أول»'s as another sees it, with «يعطي هذا الدور ويزيله المالك وحده.»
  - **O4's «مفتوح له» waits for O6,** whose switches it holds.
  - **The record's sentences are in the passive, with the name after a colon:** «أُعطي دور المشرف إلى: أبو يوسف», «أُعطي دور القارئ بدل دور المشرف إلى: نور», «أُزيل دور القارئ عن: خالد», «أُزيلت الملكية عن: فاطمة», and under each «من قِبل: عبد الله ، اليوم ، ٩:١٢ ص». The board's «عبد الله جعل أبا يوسف مشرفًا» and «ليلى جعلت نور قارئة» follow two people's gender and a name's case; a verb whose subject is the role holds for anyone. *For the designer and the owner:* the doer moved from the head of the sentence to the line under it.
  - **A line the service itself wrote says «من قِبل: الخادم»** (engineering, 26 December 2026, with the owner's page over the real service). An owner is named by the service, from its list, and the real record begins with such a line: «صار المالك الأول: عبد الله», «أُعطيت الملكية إلى: فاطمة». No frame draws who gave it. The word is the app's own for the same thing on O4c, «الملّاك يُسمَّون على الخادم ، لا من التطبيق», so the line reads «من قِبل: الخادم ، اليوم ، ٩:١٢ ص». It waits for the owner's eye with the rest of these sentences.
  - **The record's "when":** today and yesterday with the hour, an older day alone («٢١ ديسمبر»), with its year when it is not this one. The board draws the first three.
  - **A deleted account is «حساب محذوف»** where its name was, and one with no name chosen yet «حساب بلا اسم», in a row and in a sentence.
  - **An empty record, a search that found nobody, nobody under a chip:** «لا تغيير بعد» with «كل دور يُعطى أو يُزال يُكتب هنا: لمن ، ومن قِبل من ، ومتى.»; «لم نجد أحدًا» with O3b's own line under it; and the design's «لا أحد».
  - **A page that is not the person's to see** holds the lock, the rules' reason («ليس لك دور يفتح هذه الصفحة.», «هذه الصفحة تحتاج دخولًا بحساب.») and «رجوع». No frame draws it. It was chosen over leaving the page without a word: a person whose role was taken while they worked is told why the page emptied.
  - **Loading is grey blocks in the shape of what is coming** (answers, point 24): rows of people, and a person's head. Both joined the design system, with **`users`** for O2's first row, from the same Lucide version.
  - **Open, for the owner:** (1) the record keeps who gave or took which role, to whom and when, and A9's «عندنا» as rewritten has no row for it; (2) «يشرف داخل البث ، ويقرأ الآراء» names «الآراء» before it exists; (3) whether a «مشرف أول» should be told when someone else changes the role of a person whose page he has open (the map's point 55).
- **How one page gives way to the next** (24 December 2026). The board is still, and the token file gives times and easings but no motion between pages. The owner chose the shape from a live preview (`docs/specs/screens.md`, "One page gives way to the next"). Decided inside that shape, not asked:
  - **The step is 16.** How far the arriving page moves into place, and the leaving page out of it on the way back. Enough to say which way the page lies, too little to be a slide. It is a named size inside the design system, beside the sizes read from the board.
  - **The times are the design's:** `fast` for the page that leaves, `base` for the one that arrives, `slow` in all.
  - **Back under the finger is even,** over `slow`, with the page before already there underneath. The two-step change cannot follow a finger: for a third of the way there would be no page at all.
- **«على هاتفك فقط» became «على هاتفك», with a line under its rows** (A9; the owner's answer of 24 December 2026, `docs/specs/screens.md`). The word «فقط» was not true while the phone's backup is on. The line's words are ours.
- **The empty shelf says «علّم آية ، فتجدها هنا.»** (E1; engineering, 25 December 2026). The board's sentence is «علّم آية أو اكتب ملاحظة ، فتجدها هنا.», and notes are not built yet: the app does not tell a person to do what it cannot do. The board's whole sentence returns with notes. *It returned on 25 December 2026, with notes ("Notes", below).*
- **The dock says nothing when a recitation fails outside the reader** (Q4b; engineering, 25 December 2026). In the reader a sound that fails says «الاستماع غير متاح بعد» and the player bar goes. Outside it the board's dock has no line for a failure, and no words are ours to add: the dock stays where the recitation failed, with play, which starts it again from that ayah. A person who was listening with the screen on, outside the reader, sees the pause turn to play and is told nothing. Put to the owner in the PR: whether the dock should say so, and in which words.
- **Profile pictures are drawn without eyes or mouths.** The set with eyes is not used.
- **The moon page's sentences** are the designer's drafts, as written in the answers file.
- **«قد لا تراه العين»** is said when the crescent is under 5° at sunset or stays under 40 minutes, as on the board.

Also decided while building, where the package is silent:

- **The moon has light** (owner, 24 December 2026: "don't change its colour, just make it have light"). Wherever the moon is drawn, a soft light of its own lit colour lies around its lit part, outside the disc only: strongest at the moon's edge, gone at half its radius, stronger the more of the moon is lit, none at new moon. The moon's two colours stay as `tokens.json` gives them; the light is the lit colour made faint, not a new colour. On a white ground it could barely show, and since 25 December 2026 it is not drawn there (below).
- **The moon is drawn with its surface, and the edge of its light is soft** (owner, 25 December 2026, with two pictures from his phone: "For the moon I love it, but in light mode it's different than dark. Also I see the moon started changing but not on main page. Also it will be a nice touch if you can add the more details on moon surface to make it look more realistic, and make it live also on the main page. Also think of it when it's dark, details must make it clear not a block of black."). He was shown a live preview with three strengths of the surface and two ways for the unlit part in the light look, and answered: "I love it natural with dark with it's surface showing." The token file's note says "The moon is drawn in moonLit and moonDark in both themes", and it still is: those two colours, each shaded by the moon's own surface. The design's files are not changed. Decided inside his answer, not asked:
  - **The surface** is NASA's map of the near side (`THIRD_PARTY.md`), north up. In the light a sea is `moonLit` darkened by 37%; the highlands are `moonLit` itself.
  - **The unlit part** is `moonDark` lifted by a half and darkened in the seas by up to three tenths of that, in the light look as in the dark one, so its surface shows faintly and it is never one flat colour.
  - **The edge between light and shadow** is a soft band, as on the real moon, about an eighth of the moon's width at half moon. This is what makes a moon a night past full differ from a full one in the head of the main page. The head's moon was live before: the same reading feeds it and the Moon page. At 97% lit a hard edge left a sliver one dp wide there, which nobody saw.
  - **The moon's outline** is `line` at about half its strength: the disc's own edge is soft now.
  - **The light around the moon is on dark grounds only** (it is unchanged there). On the light look's white ground it could barely show, and a moon that is dark with its surface showing does not shine on white.
  - **How much is lit is drawn to a thousandth,** the number the Moon page says («مضيء ٩٩٫٧٪»), where it was drawn to the last digit the engine gives. A step moves the edge by 0.15 dp at most on the Moon page's moon.
  - **The first frame of a moon whose picture is not made yet** is the same moon from a small picture, a quarter the size: the same phase, the same tones, less detail. The picture follows as soon as it is made, off the main thread; from the main page the Moon page's moon is made ahead, so it is there in that page's first frame.
  - **The small moons inside the moon pages' drawings stay signs:** the crescent over the horizon (H6), which is drawn thicker than it is, and the earth and the moon seen from above (H9) keep the design's two flat colours and a hard edge. They are parts of a diagram, not the moon in the sky.
- **The whole head of the main page opens the Moon page** (owner, 25 December 2026: "currently on main screen i have to tap on moon to open moon page, make it when we type on the whole bar it will be better"). The board gives the moon its own target. Decided, not asked:
  - **The moon, the app's name and the line under it are one target;** the way to the account keeps its own, 8 from it.
  - **Pressed,** the three are washed together as every pressed thing is (K1), in a rectangle with the corners of `inner`, as the dock's words are.
  - **A screen reader is told one thing for the three,** in our words: the name, the phase, the night where it is known, and what the button does: «البيت ، القمر: بدر ، الليلة ١٥ من ذو الحجة ، افتح صفحة القمر». Without a city: «البيت ، القمر: بدر ، افتح صفحة القمر». The app's name is still the page's heading.
  - **Until the moon is known** the head opens nothing, as before: there is nothing to open the page with for that moment.
- **«صورة سطح القمر»** is the surface's row on «مصادر النص والصوت», in our words: «NASA Scientific Visualization Studio ، من قياسات المركبة Lunar Reconnaissance Orbiter ، ملكية عامة».
- **The Moon page, tonight (H4) and the city (H4b),** where the board is silent or the app differs from it:
  - **Nothing is left undrawn:** the five doors came with H8 and H9, the bell and «دلّني» with H4c and H7.
  - **Room for the light:** the moon sits 40 under the top bar where the board, which draws no light, has 4, so the light is whole.
  - **The moon goes over the top bar when the page is pushed up** (owner, 24 December 2026, from his phone: the bar cut the moon flat). It is drawn over the bar and moves with the page; the rest of the page still ends at the bar. Drawn under the bar's words, white letters stood on the cream moon and could not be read at large text, so the moon is on top: it covers the page's name while it passes, and never the arrow or the bell, which are beyond its edge at every width from 320. While a page fades in or out its drawing is cut to the page's own edges, which cut the moon at the bar for that moment; so the Moon page now reaches the top of the screen (the shell tells it how much room the status bar takes), and the moon fades with it, whole.
  - **The top bar's title** is in `title` as on every page; the board draws «القمر» in the smaller `t-sub`.
  - **Directions** are the eight plain ones, with their degrees: الشمال، الشمال الشرقي، الشرق، الجنوب الشرقي، الجنوب، الجنوب الغربي، الغرب، الشمال الغربي. **Months** are the twelve known names: محرم، صفر، ربيع الأول، ربيع الآخر، جمادى الأولى، جمادى الآخرة، رجب، شعبان، رمضان، شوال، ذو القعدة، ذو الحجة.
  - **Times drop their seconds,** as a clock shows them at that moment. Across the moon pages the board does so in all of its times but one: 7:58:50 is «٧:٥٨ ص», 4:28:45 is «٤:٢٨ ص», 1:01:50 is «١:٠١ م»; only the moon's highest, 12:24:53, is «١٢:٢٥ ص» on the board and «١٢:٢٤ ص» in the app. (Version 0.1.9 rounded to the nearest minute, from H4 alone; 0.2.0 follows the board.)
  - **Times are in the city's own time,** whatever the phone's, so a person who chose a city elsewhere reads that city's evening.
  - **The distance is told to the nearest hundred kilometres** («يبعد ٣٥٧٬٠٠٠ كم», where the board has «٣٥٦٬٩٧٩»). The engine's distance is good to about 50 km, and the page does not claim more than is proven.
  - **Which passage the card of three shows:** the one the moon is on; while the moon is down, the next one.
  - **Before anything is typed,** the sheet lists the twelve largest cities of the phone's own time zone, which says roughly where the person is without asking for anything; where the list has none there, its twelve largest. A search shows up to thirty.
  - **A country is named as the city list names it** («المملكة العربية السعودية», where the board has «السعودية»), and **two cities of one name** show their region before the country («دمياط ، مصر»).
  - **The sheet keeps one height** while a name is typed, so it does not jump with the number of cities found. No sheet is taller than nine tenths of the screen (`share.sheetMaxHeight`), which the app now holds for every sheet.
  - **The page reads the sky again each minute** while it is on screen.
- **The month, the next crescent and the notable moments (H5, H6, H10),** where the board is silent or the app differs from it:
  - **The moons of the month's grid have no light,** as the board draws them: thirty lights side by side would run into each other and into the numbers.
  - **The night chosen** in the grid stands on `surface`, like tonight, without tonight's outline. The board draws tonight only.
  - **A night still to come** «تبدأ مع غروب…», where the board's one night «بدأت».
  - **A month has as many nights as the rule gives:** 29 or 30 in most places, and its bar says how many. Far from the equator the rule can give 28 or 31 (the map of the Moon pages, question 1).
  - **The crescent to the right of the sunset point** (seen from the south) reads «على يمين مغرب الشمس»; the board has the left only.
  - **A crescent above the limits** has no line about missing it: the line gives the evening after alone.
  - **The evening before** is explained only where the moon set before the sun; where it did not (the conjunction came after that sunset), the rule alone is said.
  - **The notable moments do not list each month's dark moon and crescent,** as the board does not; `screens.md` section 2 listed them before those had pages of their own.
  - **A date says its year when it is more than half a year away.** The board gives «الأحد ٢٤ يناير» without a year and «الأحد ١٨ يوليو ٢٠٢٧» with one.
  - **«في سماء مظلمة» is not said** beside a meeting with a planet: by the rule every listed meeting is in a dark sky, and the board says it of one and not of the next.
  - **«والقمر يغرب»** is said of an eclipse of the moon when the moon is within 2° of the horizon and sinking as its partial phase ends (on the board's eclipse it sets four minutes after); «والقمر يشرق» when it is that low and climbing as it begins.
  - **Where the engine and the board differ,** the app shows the engine's: the meeting with Jupiter at «٩:٤٩ م» (board «٩:٥١»), the eclipse of the sun from «١١:٤٢ ص» (board «١١:٤١»), and the closest full moon of 2027, «الجمعة ٢٢ يناير», which the board's list leaves out.
- **The moon with the sun and why it changes (H8, H9),** where the board is silent or the app differs from it:
  - **The door's line on tonight's page** at any phase: «أشرق» or «يشرق», «قبل غروب الشمس» or «بعد غروب الشمس», and the span, in hours and minutes from an hour on. A night with no moonrise has no line.
  - **The day's line** runs from the noon of the day tonight's sunset falls on to the noon after.
  - **By day the page is still the last night's:** its moon's path is the passage the moon was on as that night began (or the next after it), not the one to come. Found on the emulator in the afternoon, where the rows gave the coming night's moon under the past night's name.
  - **«ويبقى الليل كله»** is said when the moon is up from the sunset to the sunrise after.
  - **The winter sentence** names northern directions and a moon overhead, so it is said only north of the equator and with the moon at 75° or more; elsewhere the general sentence is said on that night too.
  - **The week of bars** is the two nights before tonight, tonight, and the four after, as the board's 13 to 19 around 15. **The autumn week** is drawn around the evening of the full moon's date (11 at night there), which gives the board's nights 14 to 20 and its numbers.
  - **"Near sunset"** is within 40 minutes of it, before or after: the same forty minutes that make a crescent's stay short. The nights counted are the longest run of such nights in the week. Under two, the run is not said.
  - **A week that crosses two months** names both: «بالدقائق ، من ليلة ٢٨ من رجب إلى ليلة ٤ من شعبان».
  - **A night with no moonrise** has «—» over an empty bar. What a body does not do that day is «—» in the rows.
  - **A gibbous moon,** which the designer's four sentences do not cover: «الليلة القمر بين جنب الشمس ومقابلتها ، فنرى أكثر وجهه المضيء.»
  - **The moon's group** is the stretch of the road it is over, by its place along the road. On about one night in ten the moon is in a neighbour of that group or in none of the thirteen; the strip and the sentence then still name the stretch.
  - **The nine stars' names:** الثريا، الدبران، قرن الثور، الهنعة، رأس التوأم المقدم، رأس التوأم المؤخر، قلب الأسد، السماك الأعزل، قلب العقرب. Each is said after «نجم» but الثريا, which is a cluster. The board names «قرن الثور» only.
  - **«١٣°»** is the moon's mean way in a day and does not change with the night; the row beside it, the delay, is tonight's own.
  - **The names on the strip** go alternately over and under it; a name with no room beside the one before it goes a line further out. The sun's and the moon's words are moved apart when the two are close.
  - **The drawings' words** follow the text size up to 130%, since a drawing has no more room than its width; the sentences under them follow it all the way. The two drawings that are lines of words (the day's line, the strip) grow taller with their words.
  - **Their rows speak whole** to a screen reader: «يشرق من ، القمر ٥٧° ، الشمس ١١٧°», «الليلة ١٥ ، ٦٤ دقيقة».
  - **Sizes read from the board:** a compare column (74), a delay bar (26 wide, 0.65 for each minute).
  - **Where nights cannot be counted** the page of the moon with the sun has nothing to read and its door is not shown; why it changes needs only a city.
- **Where the moon is now (H7),** where the board is silent:
  - **The other heights' sentences.** The designer wrote one, at 55°. Ours, by the same pattern: «انظر قرب الأفق.» (under 10°), «ارفع نظرك أقل من نصف المسافة بين الأفق وما فوق رأسك.» (to 40°), «ارفع نظرك نحو نصف المسافة بين الأفق وما فوق رأسك.» (to 50°), the designer's to 75°, and «انظر فوق رأسك تقريبًا.» above.
  - **«القمر أمامك الآن»** takes the place of «استدر حتى يصير السهم أمامك» when the arrow is within ten degrees of straight up.
  - **True north** on Android, by the platform's own model of the earth's field at the chosen city, so no new data comes into the app. The iPhone gives true north only when it knows where it is.
  - **A phone held up** reads where its back faces, since its top then points at the sky.
  - **The ring moves in whole degrees,** without an animation of its own: the sensor's own readings are smooth enough.
  - **Below the horizon** the compass points to where the moon will rise, with «السهم يشير إلى حيث يشرق.»; there is no dial. (At first the page had the sentence alone, which looked like a broken compass.)
  - **«دلّني»** is drawn also while the moon is down: its page then says when and where it rises.
  - **At large text** the chip goes under the card's words.
- **The reminders (H4c, the switch of H6, the bells of H10),** where the board is silent or the app differs from it:
  - **The sheet before the phone's question** takes X1's shape with words for the moon: «ننبّهك في وقته», «نحتاج إذن الإشعارات لنرسل لك التنبيه في وقته.»
  - **Notifications turned off in the phone:** «الإشعارات متوقفة في إعدادات الهاتف.» with «افتح الإعدادات», in the sheet «نبّهني», while something is on.
  - **Without a city:** «تصلك بعد أن تختار مدينتك.»
  - **The night of the full moon** is the night its moment falls in, as the month's page names «البدر», also when that moment is by day.
  - **A full moon that rises after its sunset** reads «يشرق القمر … من …»; with no moonrise that night, «يكتمل القمر ٤:٢٨ ص.»
  - **An eclipse of the moon:** «خسوف القمر الليلة», then its kind, when it begins and its peak. The other kinds of an eclipse of the sun say «حلقي من عمّان» and «كلي من عمّان».
  - **Where the engine and the board differ** the reminder says the engine's: the eclipse of the sun «يبدأ ١١:٤٢ ص» (board «١١:٤١»).
  - **The switch on H6 is the reminder «ليلة الهلال» itself,** for every month, not for that one evening.
  - **A moment's bell** says the row's own words. It is said at the sunset that begins the moment's night, or an hour before an eclipse begins. A row whose reminder time has passed has no bell, so tonight's row has none where the board draws one.
  - **The whole row is the bell's switch,** as a row with a switch is.
  - **Choosing another city turns the moments' bells off.**
  - **A year ahead, some minutes late at most, never more than two hours late** (ADR 0045).
  - **A press on a reminder opens the Moon page.**
  - **The channel's line in the phone's settings:** «ليلة الهلال ، والبدر ، والخسوف والكسوف ، ولحظات اخترتها».
  - **In الإعدادات** the group «التنبيهات» has the one row «القمر», with the bell's icon and the line «ليلة الهلال ، والبدر ، والخسوف والكسوف»; the live's switches join it with the live.
  - **Not on the iPhone yet:** it has no leave to notify, so no bell or switch is drawn there.

- **The months' names** are the owner's, by their order in the year (ADR 0047), where the board has the Islamic calendar's: «الليلة ١٥ من ذو الحجة» for the board's «من رجب». The month's page ends «واسم الشهر بترتيبه في السنة ، لا بالتقويم الهجري.» in place of the designer's «وقد يختلف يومًا عن التقويم الرسمي.», and الإعدادات says the same in one line; that line is ours.
- **«بداية الشهر» in الإعدادات** (ADR 0046; the board has no such choice): its place is after the text size and before «التنبيهات»; it is the two-part control the appearance uses, «من الهلال» and «من البدر»; under it one line in `caption` says what night 1 is by the one chosen and that the moon's own times do not change. Counted from the full moon: the month's page names the crescent's night where the crescent is, in the middle; the crescent's page says «الهلال أول مساء يغرب فيه القمر بعد الشمس.»; the crescent's reminder is titled «هلال شعبان الليلة».

- **A required update found in the background** takes U4's title in its notification, «حدّث البيت لتكمل», in place of «تحديث متوفر للبيت». Once it downloads, is ready or stops, the notification says so with U6's own titles, as for any update.
- **Installing, which the board does not draw:** from «ثبّت» until Android's installer is done, closed or stopped, the update's line, its row and the required update's page read «يُثبَّت التحديث», with the turning ring (`.spin`) where the button was. The words under them stay.
- **The update's notification, where U6 is silent:**
  - Its ready line is the row's (round 4, point 1): «الإصدار ١٫١. يُغلق البيت أثناء التثبيت.», not the board's «ويفتح من جديد».
  - A tap on the notification itself opens the app in every state, as it does in the first.
  - In the moment after «حدّث», before the download says how far it is, it reads «يُنزَّل تحديث البيت» with a bar that only moves, and no percent.
  - While the file comes it has no button. U6 draws none, and no screen of the update has a way to stop a download.
  - "It cannot be swiped away" is asked of Android, which grants it up to Android 13. From Android 14 a person may swipe such a notification; it comes back with the next percent.
  - When the app comes to the front while the file comes, the notification goes and the download goes on under the main page's line.
- **The main page as built:** it has two places, قُرآن and ذِكر, since 25 December 2026 ("The main page of two places", below); until then ذِكر, and then ضِياء and فُرقان, were drawn closed, with the lock, and a tap on a closed place said «قريبًا» in a line of confirmation for four seconds; the dock for the recitation has «علي جابر ، تلاوة» as its second line, and close at its end where the board has the next ayah (ADR 0051, below).
- **A size the token file does not name** is read from the board's styles and kept in the design system (`BoardMeasure`): the moon in the head (36), the bar at the end of a line (56 wide, 8 tall), the tile of U4 (72) and its mark (56), a row's chip (36), the slider (a track of 4, a thumb of 20), the turning ring (20).
- **The chip in the main page's head says «حسابي»** in a build with no way to sign in, which is every published build until the service exists. The board's «دخول» is built for a build that has one (26 December 2026; "An account's screens", above).
- **حسابي for a visitor** is not drawn. It is A1 without what an account brings: the rows whose pages exist.
- **The turning ring** turns once in 1.6 seconds, the time of the on-air pulse; with reduced motion it is still.
- **The speed on the player bar at large text.** The board grows «١٫٢٥×» with the text size, and at 200% on a 320 dp phone it would be wider than its 48 target and take the room of the control beside it. Its text grows only as far as its target holds it.
- **The reader's bars (Q2),** where the board is silent or the app differs from it (24 December 2026):
  - **What the ⋮ is called.** The icons page names it "the ⋮ menu" and gives it no Arabic name. In the reader it opens «إعدادات القراءة» at once (Q5's caption: "From ⋮"), so that is what a screen reader hears.
  - **The middle of the bar is paper** until «دراسة» exists. The switch is not drawn greyed, locked or with one part.
  - **The bar is 60 tall,** as the board draws it (8, the circle of 44, 8), where its style gives a least height of 54. Each control is a whole 48 target and the bar's padding is 2 less on every side, so each icon stands where the board has it.
  - **The line over the page follows the text size,** like the page bar. The board draws the first at a fixed 11 and the second following the text size; the answers file says the app's words follow it, and only the Mushaf page does not.
  - **Both lines stand at the page's own margin.** The board has one margin of 16 and says the lines are "in line with the verse"; the app also has the narrow margin of «الهوامش» (8), and 32 on a phone on its side, and the lines follow.
  - **Where the two ends do not fit on one line** (the narrowest phone, the largest text, the wider margin, a juz and a hizb of two digits), the place goes under the surah, still at the line's end. Nothing is cut or broken in its middle.
  - **Each page carries its own line,** which turns with the page, as the board draws it inside the page. On a phone on its side it is the head of the scrolled page, as Z2 draws it over the first line; the page bar follows the last line, as built.
  - **The quarter is no longer said** over the page: the board's line has the juz and the hizb.
  - **The page bar is two stops for a screen reader,** «الصفحة ٢٣» and «من ٦٠٤», as it is drawn.
- **The words of two things the design does not draw for the update:** the sheet before the phone's question about notifications («نخبرك بتحديثات البيت», with the line above), after X1's own words; and the notification after an install («اكتمل تحديث البيت», «الإصدار … ، اضغط لتفتح البيت.»), after U6's.
- **«يُحمَّل الصوت»** is what a screen reader hears from the play button while the sound is being fetched. The design has no words for it yet (round 4, point 4); these follow «يُنزَّل التحديث» and «يُحمَّل المصحف المطابق للطبعة».
- **«ما نحفظه عنك» before accounts exist** (24 December 2026). The board draws the page for a signed-in person. Until sign-in exists the page shows «على هاتفك فقط» and «ما نعدّه» only, and its row in الإعدادات says «ما على هاتفك ، وما نعدّه».
- **What a version brings** is not on the board (U1, U6, U7 show the version and its size only). It is one more line in `meta` under the update's line, a row «في هذا الإصدار» under the update's row, and the second paragraph of the notification opened out.
- **«ليصلك خبر التحديث»** is not on the board. The word of a new version needs a random number for the install with Firebase's messaging, also when counting is off, so the page says it in a group of its own (ADR 0049).
- **The rules for sizes on what is built (Z1, Z5, Z6),** where the answers file is silent:
  - **The main page's short form needs width too.** The design says a short screen puts قُرآن beside the rows. In a room that is short and narrow (a small split window, 360 by 400) a row beside the square would be too narrow for a name. So the square stands beside its row only where the row keeps at least what a 320 dp phone gives it (`size.minWidth`): from 496 dp of width (522 while the square beside the three rows was 190 wide; "The main page of two places", below). Narrower, the page keeps its upright layout and scrolls.
  - **At 200% the square stays beside its row** on a short screen. Z1 is drawn at 100% only; upright, the square lies down as a row at 200% because it is a fixed 164 and a name could be cut. Beside its row it is 164 at least and grows to what its words need, so a name cannot be cut there.
  - **Which height makes a screen short:** the room a page has, under the status bar, above the dock and the keyboard. The design counts "a phone upright with the keyboard open" as short, which only this height sees.
  - **The sides of the column** are the ground of the page: the app's `bg`, and the Moon pages' dark under a Moon page.
  - **A sheet's scrim covers the sides of the column too.** Z5 draws the sheet's overlay over the whole phone; a scrim that stopped at the column would leave two lit bands beside a dimmed page.
  - **The dock keeps to the column** (Z6 says so of the live's bottom bar), and so does the page of a required update (U4).
  - **The city sheet on a short screen** lets the row for the phone's place, the search and the cities scroll together under the title. Upright the first two stay over the list; in the 300 dp a phone on its side leaves the sheet, that would leave the cities under two rows, and none at large text.
  - **A sheet's own list** (the cities upright, the places of the advanced search) scrolls by itself, with its head in place; every other sheet's content scrolls whole, with its main button in place.
  - **The pictures of the two shapes** are drawn at the board's own sizes: a phone on its side at 800 by 360 and a tablet at 800 by 1140.
- **The switch's words while it is off.** The board gives them only while on («يعمل الآن ، وتوقفه من هنا متى شئت»), which would not be true once it is off. Off, the same sentence ends «متوقف الآن ، وتشغّله من هنا متى شئت.»
- **The row «كلمات بحث لم نجد لها نتيجة» is shown though nothing of it is sent yet.** The page says the most that is ever collected; the words of a search are not sent until their separate place exists.
- **The line's two buttons at large text** stand one over the other from 150%, as the update's button moves under its words there.
- **«النسخ المبكرة»** (ADR 0043) is not on the board. It is a row in the update's list, under the update's row and split from it by the list's line, drawn as the board's switch rows in A3 are: its name in `label`, one line in `meta`, the switch, no icon. Its words: «النسخ المبكرة», and «تصلك كل نسخة قبل الجميع ، فتكثر التحديثات.» A screen reader hears «مفعّل» or «مغلق».
- **«مصادر النص والصوت»** is named on the board and not drawn. It is a list of rows: what the app holds, then whose it is and on what terms, in our words.
- **The search before typing, and a typed place (Q6c, Q6b),** where the board is silent or the app differs from it:
  - **«افتح سريعًا» and its six chips are not drawn** (the owner's ruling, 24 December 2026: only what the app can fill truthfully, and no list is made up). الكهف، يس، الملك، الرحمن، الواقعة and «آية الكرسي» are the board's example data; no document fixes the list, and the app keeps nothing of what a person reads to make one from (brief, §5). The line and its chips join when there is a true source for them.
  - **«بحث متقدم» ends the screen's first line,** as on the board, since the results were rebuilt (below). Before typing, that line is the line of the chips that are not drawn: it holds the chip alone.
  - **The line «آخر ما بحثت عنه» is as tall as «امسح» needs,** 48, where the board's is 30: «امسح» is a whole 48 target, and × of the first row is right under it. Two targets never share their 48 (design answers, "Tap targets").
  - **× is spoken «امسح الصبر والصلاة»:** the word of «امسح» and of the field's own ×, with the search it takes out.
  - **With no recent search, nothing is drawn under the field.** The board draws this screen with three.
  - **A number alone is a page** (the owner's ruling, 24 December 2026): the search rules, §8, stand, where the caption of Q6b says "that page or juz". A juz is typed with its word, «جزء ٢٩».
  - **What a row says at its end, for the places the board does not draw.** The board gives «الآية ٥٢ من ٧٨» for an ayah (Q6b) and «الصفحة ٥٣١» for a surah (Q6). By the same two patterns: a run of ayahs says «الآيات ٢١٩–٢٢٠ من ٢٨٦», with the dash the row's own words use; a juz and a hizb say the page they open at; a page says nothing more, having said its number.
  - **«اكتب سورة وآية لتفتحها مباشرة.»** is drawn under the row of any place that stands alone, a page or a juz too, and not over results: the board draws it once, under an ayah's row.
  - **The ayah is not drawn under its row.** The board's Q6b has the row and the line only. The app drew the ayah in a card under the row; it left with this version, and the row opens its page.
  - **A row's words wrap** when they are longer than the row (a search of ten words, large text); the row grows and nothing is cut. The board's examples are short.
- **The results of a search (Q6, Q6r, the results of Q7),** where the board is silent or the app differs from it:
  - **Three forms, of which the printed shape is the first** (ADR 0050). In the morning of 24 December 2026 the owner, with his phone beside another Quran app, asked for plain results by default and the printed shape as an option ("Look how easy to read the results [there]. I want it to be easier in both the printed result and normal one."). That evening he made the printed shape the default again, and one setting of the two: "we want the setting to affect also surah names, and by default will be the drawn. And if someone does not want it can switch it to normal. All of them one setting." The board draws one form, the printed one (Q6r).
  - **The choice is not the search's alone** (the owner, the same day: "the same setting everywhere"). Its group in الإعدادات is «عرض الآيات وأسماء السور»: the lists still to come (a collection's verses, a root's places, similar verses) read it, and a surah's name follows it.
  - **A surah's name in the two text forms is in `title`, in the app's own font,** on the same line the name in the Mushaf's hand has, so a row of the index keeps its height whichever is chosen. It is what the index already drew while the surah-names font was not on the phone.
  - **Only the index draws a surah's name in the Mushaf's hand.** ADR 0050 names every place a surah is named outside the page. The search's rows and places, «التنزيلات», the player's bar and the reader's bars name a surah in ordinary letters today, inside a line of other words («افتح سورة الرحمن», «السورة ٢ ، البقرة ١٥٣ ، الصفحة ٢٣», «البقرة ١٥٢»), and the board draws them so. So in the two text forms they are already what the ADR asks. In «رسم المصحف» they are still in ordinary letters: no drawing says how a name in the Mushaf's hand stands inside a line of words (its size, its line, which of the words beside it stay letters). **Not decided here: it is put to the owner.**
  - **The line under a verse says the surah's number too, and is in `meta`:** «السورة ٢ ، البقرة ١٥٣ ، الصفحة ٢٣», where the board has «البقرة ١٥٣ ، الصفحة ٢٣» in `caption` (the owner's words above, as passed on: "under each verse one short line saying where it is (surah's number and name, the ayah, the page), in `meta`"). The juz left the line.
  - **The two text forms are in the app's own text font, at `body`.** Digital Khatt, which writes a verse's letters elsewhere outside the page, was tried first: it is a Mushaf hand, so a list in it read like the printed shape with wider gaps, and three results took a third more of the screen. In the app's own font the same three took 830 of the picture's pixels where Digital Khatt took 1140. The two were looked at side by side before choosing.
  - **A pause mark in «نص مشكول» is drawn where the data has it,** as a word of its own between two words. The text font draws it small, over the space. The printed shape has it over its word, as printed.
  - **«تتابع النتائج بترتيب المصحف»** stands under the last result of all, once the whole list is loaded, and not under a search's single result.
  - **The first line is always there.** With results it says their count; before typing, over a typed place and when nothing is found it holds «بحث متقدم» alone, so the chip never changes its place between one letter and the next. The board's Q6b draws no chip. The line is 48 tall, the chip's whole target, where the board's is 44.
  - **While the advanced search is in use,** its conditions and «البحث البسيط» stand under the first line, and the root that was searched under them. The board draws them on the advanced search's own page (Q7), which is not built yet.
  - **The chips «كما كتبتها» and «وما اتصل بها» stay** until the search without them is built (E2): the board ends them.
  - **A verse in the printed shape is drawn with one font, its page's.** In this print every page ends where an ayah ends, so no ayah is on two pages; a test holds that over all 6236. While that font is not on the phone the whole verse is in Digital Khatt.
  - **Digital Khatt has twice the printed gap between two words** (0.28 of the letter). 0.14 was measured for the page fonts, whose drawings carry some of the printed space; with it Digital Khatt's words touch.
  - **Pages 1 and 2 are both drawn a third larger outside the page.** The designer measured page 1 and asked for page 2 to be measured the same way: its end-of-verse mark is 1925 units wide, page 1's 1930, and 2545 on pages 3, 7, 23, 324, 365 and 604. So page 2 is cut as page 1 is (ADR 0033 says so of both), and `verseSize.page1Scale` is used for both.
  - **The three choices of «عرض الآيات وأسماء السور» are rows of a list, the chosen one checked,** not the segments of one control as «المظهر» is. Tried as segments first: at 320 wide and 200% text «رسم المصحف» broke in the middle of a word. Under them, one line in `caption`, as the board's settings have under a group.
  - **Inside the column of 560 a verse is sized by the column,** not by the window: the letter is the column's width over 14.7 (ADR 0033). On a tablet a result is then the size it has on a phone, like the rest of the column.
  - **At 200% text the line under a verse is larger than a printed verse,** which stops growing at 150% as the design answers say. The two text forms follow the text size to 200%, as the app's words do.
- **«التنزيلات» (Q10, Q10b),** where the board is silent or the app keeps what the board lacks (the owner's ruling, 24 December 2026: what does something a person needs stays, in the board's look):
  - **«المساحة المستخدمة»** is a row of a list of its own under the recitation's head, drawn as the board's row of a surah that is coming: its name, one line in `meta`, a bar at its end. Its line says both numbers, «٨٨ م.ب من ١٫٤ غ.ب», so the bar has a scale and the button can keep the board's words.
  - **«نزّل كل القرآن» says only that,** as on the board. Before v10 it also said how much was left; the whole size is now on the row above it.
  - **«أوقف التنزيل»** takes the button's place while surahs are asked for, drawn as the same outlined button, with the × the rows use for the same act.
  - **A surah that is coming keeps its ×,** after the bar. The board draws the bar alone; without the × one surah could not be stopped without stopping all of them.
  - **A surah on the phone says «على جهازك» alone,** as on the board; its size is said by the question that comes before deleting it.
  - **The phone is full:** a row with the warning icon, in the board's look for something that went wrong (U8): «لا توجد مساحة كافية على جهازك», then «احذف سورة أو أفرغ مساحة ، ثم نزّل من جديد.» These are the words the page had.
  - **«أظهر التنزيل في الإشعارات»** is a row with the bell and an arrow, as the row «القمر» in الإعدادات.
  - **The pages' row before all are here** is not drawn. It keeps the title «٦٠٤ صفحات» and says, in the words of the surahs' rows and of Q10b's line, «يُنزَّل ، ١٢٠ من ٦٠٤», «ينتظر Wi-Fi ، ١٢٠ من ٦٠٤» or «ينتظر الاتصال ، ١٢٠ من ٦٠٤»; a bar while they come, and otherwise the button that asks for them.
  - **The size of the pages is the app's own,** ٥١ م.ب, where the board's example says ٥٢.
  - **«التنزيل عبر» at large text.** The board draws the choice 170 wide at the row's end, at 100% only. It grows with the text, and goes under its name, as wide as the row, where the two do not fit on one line.
  - **The buttons of a row** take the 36 the board draws, so a row is as tall as the board's; each is still a whole 48 to touch, the rest of it lying over the row's own padding.
  - **The question on mobile data.** For the pages it is Q10b's sheet word for word, the last sentence too, though the person is already in «التنزيلات»: the choice it speaks of is on that page. For the recitation, which the board does not draw, the sheet keeps the words it had («أنت على بيانات الهاتف», and the size) and takes Q10b's two answers, «نزّل الآن» and «على Wi-Fi فقط», since they are the same two answers.
  - **Closing that sheet without an answer** remembers nothing, as Q10b says of the reader's. Before, it was kept as «Wi-Fi فقط», so the reader never asked its own question.
  - **Deleting asks first** (the board says so and draws nothing): a sheet as the others, «حذف تلاوة البقرة», «تُحذف من جهازك ١٢٠ م.ب. يمكنك تنزيلها من جديد متى شئت.», «احذف» as the delete button and «أبقِها» as the outlined one.
  - **The list of surahs cannot be read:** «تعذّر عرض السور.» with «أعد المحاولة» (design answers, point 24). It should never happen: the list is on the phone.
- **The reader's bars hiding by themselves (Q2, Z2; answers, B.6),** where the answers are silent or say two things:
  - **Which bars leave.** B.6 speaks of "the bars" and names "the header and footer lines" as places to tap; Z2 says "here the top bar is hidden". The top bar is the one that leaves. The line over the page and the page bar are the page's own and always stay, and so does the player bar, as Z2 says.
  - **A tap outside the words while an ayah is selected** clears the selection and does nothing to the bar. B.6 gives the tap to the bars and says the bars never hide while an ayah is selected, so with a selection the tap had nothing to do; clearing it is what the tap did before, and what a person reaching for the page expects.
  - **The hidden bar keeps its room.** The board draws Q2 with the bar and Z2 without it, and does not say what the page does in between. A page that grew when the bar left would change the size of its letters every few seconds. So the page is fitted once, with the bar's room counted, and the bar fades over that room, in `motion.base` (the token file names it for "the bars").
  - **The 4 seconds are the design's,** from B.6 and Q2's caption. The token file has no name for them (its `motion` holds only how long a movement takes), so they are a named time inside the design system, beside the sizes read from the board.
  - **The 4 seconds do not run while a finger is on the screen,** and start again with every touch, whatever it touched: the player's controls, a scroll, a page half turned.
  - **What holds the bar,** beyond B.6's three (an ayah selected, a sheet open, a screen reader): a line of confirmation showing, and a page that is loading or could not be opened, where the bar holds the only ways out.
  - **What holds the bar also brings it back,** and when it ends the bar stays for its 4 seconds. B.6 says so of a tap on an ayah; the same is done for a sheet, a notice, a page that is not there, and a screen reader turned on.
  - **A page turned by the recitation** hides the bar as a swipe does.
  - **On a phone on its side** scrolling no longer hides or shows the bar (the answers: "The bars hide as they do upright"). Until now it left while reading down and came back on scrolling up or on a page turn.
  - **A tap is a finger that did not move.** Where nothing scrolls, a finger drawn over the page was told as a tap. It is not one now, for the bar and for clearing a selection.
  - **A tap on the top bar between its controls** is a tap outside the words, and hides the bar. On a phone on its side the bar lies over the page, and such a tap reaches the page under it, as it did before: a word there is selected. **Still open:** whether the bar should take that tap for itself; it would then also stop a scroll that starts on it.
  - **A tap on the player bar between its controls** does nothing. It is not paper.
  - **With «أخفِ الأشرطة وحدها» off,** neither the 4 seconds nor a page turn hides the bar. A tap outside the words still does: that is the person's own doing, not the bar's.
  - **A screen reader is TalkBack reading by touch, or VoiceOver.** **Still open:** a person who uses a keyboard or a switch with no screen reader. A hidden bar cannot be focused, and nothing but a touch on the paper brings it back; selecting an ayah does, and Back always leaves. Whether a key press should bring the bar back is not decided.
- **«علامة», its line and «أضف إلى مجموعة» (Q3, Q3c, Q3d),** where the board is silent (the stage-2 map's open points 6, 9, 10 and 14):
  - **A long press still extends a selection** (Q3's caption keeps it; the brief's "Removed" speaks of actions that exist only as a long press, and a range can be made no other way).
  - **A bookmark and a collection are two things.** The board's line says «حُفظت في العلامات.», and the shelf lists «علاماتي» apart from «مجموعاتي». So «علامة» sets and takes off the bookmark alone, and never takes an ayah out of a collection the person put it in. «العلامات» is the collection the app always had (it was called «محفوظاتي»); it is not listed in Q3d.
  - **With several ayahs selected,** «علامة» and a collection's row act on all of them: the button says «محفوظة», and a row has its check, only when every one of them is there; a tap then takes them all out, and otherwise puts in the ones that are missing.
  - **Taking the bookmark off says so,** in the saved line's own words: «أُزيلت من العلامات.» The board draws only the saved line.
  - **The other lines of the reader moved to the foot of the page too,** where Q3c draws the saved line, and keep four seconds; the saved line has the board's five. One place for every line of confirmation.
  - **The line's icon** is the outline bookmark, as Q3c draws it, for the saved and the removed line.
  - **The line waits under an open sheet** and goes with its selection (see [screens.md](specs/screens.md)). Neither is drawn.
  - **Asking for the new collection's name** is not drawn (Q3d: "asks for a name"). It is a sheet in the look of A4b, the board's one sheet that asks for a name: a head, the board's field of one line, a line in `caption` under it, and the main button. The head is «مجموعة جديدة», in the `subhead` of Q3d's own head, not A4b's `title`, since it is a step of the same sheet. New words: «اسم المجموعة» in the empty field; «حتى ٤٠ حرفًا.» under it, after O8's «حتى ٨٠ حرفًا»; «لديك مجموعة بهذا الاسم.» when the name is taken; «أضف» on the button, the board's word for adding (O8) and the first word of the sheet it belongs to.
  - **A name is at most 40 characters.** Neither the board nor the storage gives a number. The longest name on the board is 16 characters («الدعاء في القرآن», Q1c); 40 leaves room for a phrase, and a long name goes on to a second line of its row, never cut.
  - **A taken name is said in the same quiet line,** not in a colour: the board has no look for a field that refuses, and the disabled button already says the name cannot be used.
  - **After «أضف» the list comes back,** with the new collection checked, so the person sees that the ayah is in it. The sheet is not closed for them.
  - **A collection's row says how many ayahs it holds,** in the app's plural («آية واحدة», «آيتان», «٣ آيات», «١٢ آية»); an empty one says «لا آيات».
  - **The ayah bar follows «حجم النص».** Q3 says the bar wraps at large text. On Android the bar's own window took the phone's text size and not the app's; it is now given the app's.
  - **Not drawn in this version:** «ملاحظة» and «ادرس» under «المزيد» (their places are stage 3). «المزيد» keeps the sheet it had, with «نزّل تلاوة …», until then.
- **«إعدادات القراءة» (Q5),** where the board is silent or the app differs from it (24 December 2026; the stage-2 map's open points 9, 12 and 16):
  - **«الضغط على آية يفتح» is not drawn.** Its second choice, «الدراسة مباشرة», leads to «دراسة» (stage 3), and a control whose place does not exist is not drawn. A choice of one, «أدوات الآية» alone, is not a choice, so the whole of it waits. It joins on top of the sheet, as the board has it, when «دراسة» exists.
  - **The rows «استمع حتى» and «مؤقت النوم»** joined the sheet on 25 December 2026: "The two listening rows of Q5", below.
  - **«الهوامش» stays, right after «لون الصفحة».** The answers say it stays as built if it exists, and that v10 does not draw it. It is the page's other look, so it stands with the page's colour, over the list.
  - **«أبقِ الشاشة مضيئة» is on until the person turns it off.** No words give its default. The board draws its switch on, and every other control of Q5 is drawn in the state the brief names as its default («كالتطبيق», «نهاية السورة», «متوقف»); «أخفِ الأشرطة وحدها», drawn on beside it, was read the same way. The answers say of the two switches "as on the board".
  - **When the screen is held.** The board gives the switch and nothing more. It holds only while the reader is the screen in front, the place the switch belongs to: not on the index, not on the search or «التنزيلات» opened over the reader, not while a recitation goes on outside the reader, and not once the app is behind another. The phone's own sleep is the person's setting everywhere else.
  - **What «لون الصفحة» changes.** The answers: "Only the paper and the ink change", and the page "takes all eight colours of its own light or dark set, whatever the app's theme". Until now the choice turned the whole look of the reader, its sheets too. Now:
    - With the page: everything drawn in the page's own colours. That is the page, its bands and frame, the line over it and the page bar, the line of the fonts' progress, and the top bar's icons (the board's `.rtop` is on paper).
    - On the page's side, though they are the app's components: what stands on the paper with no ground of its own (the words and the button of a page that could not be opened, a focus ring), and what is filled with the ink of the ground under it (the ayah bar and the line of confirmation, which are `text` with `bg` words). On a dark page in a light app the last two were black on the dark paper and lost their edge; they are drawn as a dark app draws them. The answers say they "stand out by themselves", which holds only against the ground they were coloured for.
    - **The reader's player bar takes the page's side too** (decided 25 December 2026; it was left open here). It has a fill and an outline of its own, but it stands in the page's own column, between the page and its page bar, and a dark page carried a white bar. Inside the reader it is now drawn as the app of the page's side draws it; its outline is its edge on the paper (3:1 on both papers, in `ContrastTest`). The dock keeps the app's look; under the Moon's pages there is none since ADR 0051.
    - The app's look: every sheet. A sheet comes over the scrim, not on the paper.
  - **Behind the phone's bars in the reader** the ground is the page's paper, as before, now in the page's own colour, and on Android the bars' icons follow the page's side there. **Still owed:** the same on the iPhone, where the app can only turn the side of its whole window, which would turn the app's look with it.
  - **The line under «التنزيلات»** is drawn once, «الصفحات كلها على جهازك». For the other states it takes the words of the pages' row in «التنزيلات», so one thing reads the same in both places: «يُنزَّل ، ١٢٠ من ٦٠٤», «ينتظر Wi-Fi ، ١٢٠ من ٦٠٤», «ينتظر الاتصال ، ١٢٠ من ٦٠٤». It speaks of the Mushaf's pages only, as the board's example does, and is not drawn until the phone has said how many pages it holds. It does not say the size, which the page itself says.
  - **The rows have no icon.** Q5 draws none; the built row of «التنزيلات» had one.
  - **The labels over the two choices** are in `label`, as Q5's `t-label`; they were in `subhead`. Each is a heading for a screen reader.
  - **A switch is spoken «مفعّل» or «مغلق»,** the words the app's other switches have.
  - **The reader's question on mobile data takes Q10b's words.** Its last sentence sent the person to «إعدادات القراءة» for a choice that is no longer there. Its look is as it was.
  - **A switch's row is 68 tall,** the row component's own: a whole 48 target for the switch inside the row's 10 above and below, as in الإعدادات. Q5 draws 48, and 56 with a second line. **Still open,** for every switch row of the app at once.
  - **The sheet is reached from the reader only.** The brief also puts «إعدادات القراءة» in the index's ⋮ menu; the sheet is in the reader's part of the app, and one part may not reach into another (`docs/architecture/modules.md`).
- **A page of the reader for a screen reader** is not written anywhere but in two rules: a verse is read as one block with its reference, and the end mark reads as the ayah's number (DESIGN §9, the quality bar). As built: each ayah is one stop; it says the ayah's name in the words of its sheet, «البقرة ، الآية ٢٥٥», and then the ayah's words; the mark itself is not read again; the band and the basmala are stops in their places; a selected ayah is said to be selected in the phone's own word. No new words were written. **Still open:** what is said of the ayah being recited, which has no words yet, and whether the name comes before the words, as built, or after them, where the mark is printed.

- **The index, سورة (Q1),** where the board is silent or the app differs from it (24 December 2026):
  - **«المرجعيات» is not drawn yet.** Its page is stage 3's; a tab that leads nowhere is not drawn. The tabs are the ones whose lists exist.
  - **The ⋮ menu,** which the board describes and does not draw, is drawn as the one menu the board does draw (L4e, a message's): a sheet with one list, a row for each thing, its icon in `textMuted` and its words in `label`. It has no title: L4e's title names the message it acts on, and this menu acts on nothing.
  - **The menu has one row, «التنزيلات».** The brief gives it two; «إعدادات القراءة» lives in the reader's part of the app, and one part may not reach into another (`docs/architecture/modules.md`), so it joins with the version that builds Q5. A menu of one row is still drawn as a menu.
  - **What a screen reader says of ⋮:** «خيارات أخرى», the phone's own words for this button. The design has none.
  - **The surah's name "in the Mushaf font"** is in the font of the reader's surah band, which is already downloaded with the page fonts; no font was added. Until it is on the device the name is in the app's own font, in `title`. The name's line is the board's (21 at 1.5); the calligraphy fills that line, since its names are shapes of several letters over each other and are too small to read at 21.
  - **A name in calligraphy that is wider than its room** is drawn smaller, whole. It is one shape and cannot wrap, and a name is never cut.
  - **The names are the data's** («الفاتحة», «آل عمران»), without the vowel marks the board writes on them.
  - **A band where a juz starts is not a button.** The board draws it as a strip between rows, with no sign that it can be pressed; a juz is opened from its own tab.
  - **A tab is 48 tall,** where the board's is about 44: a row comes right under it as the list scrolls, and two targets never share their 48.
  - **The number's circle grows into a pill** when three digits at large text are wider than its 34.
  - **Grey blocks while it loads:** a band's strip with one block, then rows of a circle, two blocks and a small one, in `surface2`, still, after 400 ms (design answers §24). A name's block takes 0.45 of the row's words and its details' 0.25; the blocks are 14 tall as the board's `.sk`.
  - **«أعد المحاولة»** is what the index's error says (design answers §24). Since 25 December 2026 it is the only word for trying again anywhere: the reader and the search said «حاول مجددًا» until then (see "The words of a failure" below).
  - **On a phone on its side** the top bar stays, the field scrolls away with the list and the tabs stop under the top bar. The design says a pinned bar stays and what is between gives way; it does not draw the index that way.
  - **A field's hint** keeps to one line and is cut with «…», as the size rules say, in the index and in the search.
  - **Sizes read from the board** (`BoardMeasure`): a row (64), the number's circle (34), the name (21 at 1.5), a grey block (14), a quarter's pie (40).
- **The index, الجزء (Q1b),** where the board is silent or the app differs from it (24 December 2026):
  - **The opening words are not shown.** The board draws each quarter's first words cut with «…». A verse is never cut (`CLAUDE.md`, the quality bar), so the row says where the quarter begins by the surah's name and the ayah's number, «الأنفال ، الآية ٤١», in the app's font: the board's second line, drawn as the row's one line in `body` and `text`.
  - **What a screen reader says of a pie:** «الحزب ١٩» where the hizb starts, then «ربع الحزب ١٩», «نصف الحزب ١٩» and «ثلاثة أرباع الحزب ١٩», the Mushaf's own words for these marks. The board draws the pies without words.
  - **The pies are not mirrored:** they fill clockwise from the top, as the board draws them in an Arabic screen.
  - **The hizb's number on its pie** follows the text size as far as 130%, like the words of any drawing; the pie itself stays 40.
  - **A juz's band is not a button here either.** The first row under it, the start of its first hizb, opens the juz's first page.
  - **A row opens the page its quarter begins on.** The ayah it begins at is not marked on the page.

- **«استمع حتى» and «مؤقت النوم» (Q5), what the player does,** where the design names the choices and says no more (24 December 2026):
  - **Which surah, hizb or quarter:** the one the ayah being recited is in. A quarter is a quarter of a hizb, the Mushaf's own mark, 240 in all.
  - **A selection is not governed by «استمع حتى».** Several selected ayahs are recited exactly, as the design answers say of the ayah bar; the setting is for the recitation that runs on from one ayah.
  - **Play after the stop goes on** from the next ayah, to the next end of the same kind. The design does not say what the play button does once a recitation has reached its limit; hearing the limit's last ayah again would be of no use.
  - **A repeat comes before the limit.** A repeated surah starts over at its end also when «استمع حتى» is the surah's end, which is what the design gives everyone: otherwise the repeat control would do nothing until the setting was changed. A limit that falls before the surah's end still stops there.
  - **«التالي» past the limit** takes the limit of where it lands.
  - **Play pressed on the lock screen after a stop** does what the app's own play does. Left alone, the phone would play on past the limit with the app not following.
  - **A chosen ayah is for one listening.** Reached, or behind the place a recitation starts at, it is given up and the setting is «نهاية السورة» again. A setting that named an ayah already passed would say one thing while the recitation did another.
  - **A chosen ayah before the one being recited is refused,** and nothing changes. The ayah being recited itself can be chosen.
  - **«مؤقت النوم» is kept and holds for every recitation,** like «استمع حتى» beside it in the same list. The count starts with each recitation the person starts.
  - **The timer is a time on the clock:** it goes on through a pause, as the timers people know do. If it runs out over a paused recitation it ends quietly, and play after that starts a new count.
  - **The timer stops any recitation,** a selection and a repeated ayah too, always at the end of the ayah being recited.
  - **After the timer's stop, play goes on from the next ayah** and counts anew.
  - **A timer changed while a recitation plays** counts its new time from the moment of the choice.
  - **Where each choice is made** is decided with the rows ("The two listening rows of Q5", below). **How an ayah is picked** is still owed: from the ayah's own «المزيد» on the page, in a later version.

- **The two listening rows of Q5,** which the board draws as rows that end in arrows, and no further (25 December 2026; the stage-2 map's open point 13):
  - **The row** is the board's: its name in `label`, what is chosen under it in `meta`, the arrow at its end. So a long value takes a second line of its own and neither cuts the name nor moves the arrow.
  - **Where the choice is made:** a press opens the row's choices in a sheet that takes the place of «إعدادات القراءة», and closing it comes back there. The app has one kind of sheet in which a row is chosen from a list, the one of «أضف إلى مجموعة» (Q3d): a head in `subhead`, one list, a still check at the end of the row that holds. It is used as it is; no new kind was built. The radio's settings (R3) draw their timer as a segmented control, but Q5 draws these two as rows with arrows, and «استمع حتى» has choices too long for one line of segments.
  - **A press on a choice chooses and goes back** to «إعدادات القراءة», where the row says it. The other controls of the sheet stay open after a choice because they are on it; here the choice was made one step away, and the row is its confirmation.
  - **The way back:** Back, a tap beside the sheet, or a press on the choice that already holds, which changes nothing. No button was added to the sheet for it.
  - **«استمع حتى» offers the three ends** that need no picking, in the brief's order. **«آية أختارها» is not built here:** an ayah is best picked on the page itself, from the ayah's own «المزيد», in a later version. A choice that led nowhere is not drawn.
  - **A chosen ayah the player holds all the same** (the player allows it; nothing in the app sets one yet) is said truthfully: the row names it as the ayah's sheet does, «آل عمران ، الآية ٢٠٠», and the sheet shows it as a fourth, checked choice, «آية أختارها» with that name. A press on it only goes back.
  - **The timer's choices** are worded as the answers word them for Q5: «متوقف», «١٥ دقيقة», «٣٠ دقيقة», «٦٠ دقيقة». (The radio's own frames say «مطفأ», «١٥ د», «ساعة»; that is the radio's sheet, built with the radio.)
  - **The time left has no words in the design.** While a timer counts, the row says «بقيت ١٢ دقيقة» in place of what is chosen («بقيت دقيقة واحدة», «بقيت دقيقتان», «بقيت ٥ دقائق»), in whole minutes with the minute under way counted, so it never says less time than there is. Once the time is up and the ayah being recited is heard out, it says «حتى نهاية الآية». The words follow «نهاية السورة» in the same row above it and «بقي ٨ صفحات» elsewhere in the design.
  - **The row changes once a minute and is not announced.** A line that changed every second would be read out every second by a screen reader.
  - **The timer's time chosen again while it counts starts its time again.** A person with two minutes left who wants fifteen more presses «١٥ دقيقة»; having to choose another time first and then come back would be a trap. It is not a change of the setting and is not counted.
  - **What a screen reader is told a press does:** «تغيير الاختيار», after the row's name and what is chosen. The design has no words for it.
  - **Until the player's choices are read from the phone the two rows are not drawn,** so a row never says one thing and then another.

- **The player closes from its corner, and the dock keeps to the sound's own place (Q4, Q4b, Z2, Z10; 25 December 2026, ADR [0051](adr/0051-the-player-closes-from-its-corner-and-the-dock-keeps-to-its-place.md)).** The board's Q4, Q4b, Z2 and Z10 are no longer what is drawn. The owner, from his phone, on 24 December 2026: "Also player design is not the best, with the x button. Also I can't stop player outside quran. Also player must not go with you outside quran too much I feel. I'm not sure about this." The ADR decides the shape; decided inside it, not asked:
  - **Why the board's row went.** Q4 draws six controls in one row, and × is the only one that is not a control of the recitation: it ended everything from among the controls that steer it, and left two on one side of play and three on the other. The row now holds the recitation's five, with play in the middle.
  - **Close is the board's own ×, drawn small:** the same icon at `iconSmall` (16, the size the token file gives to what stands at the end of a row), in `textMuted`, where the controls beside it are 20 in `text`. No size and no colour is new. Its target is a whole 48, as every control's.
  - **The caption's line is as tall as that target,** 48, where the board's `.plt` is 18. Two targets never share their 48 (design answers, "Tap targets"): in the bar's corner the close stands right over the speed, so its 48 cannot reach down into the row, and it cannot reach up out of the bar, where a tap belongs to the page's last line. The bar is 98 tall at every text size, measured on its pictures; as the board draws it, it was 75 at 100%, 82 at 130% and 93 at 200%. What that costs the page over it is measured in `docs/testing/quran.md` ("With the player bar of ADR 0051"): nothing in the size of the page's own letters on the two ordinary phones, 6% on the narrowest.
  - **Its place on the narrowest phone.** The close's × stands in line with the speed under it, 28 from the bar's end; the caption begins 16 from the bar's start, as before, and ends 8 before the close's target.
  - **The caption gives way, not the close.** A title too long for the line ends in an ellipsis before the close. A screen reader hears the title whole.
  - **In the one-row form (Z2)** close is the last thing on the row, after the speed, with the row's own 2 between them. It is told apart by its drawing, not by a gap: at 420 the caption has no room to give.
  - **What a screen reader hears:** «أغلق المشغّل», in the bar and in the dock. The board has no words for the control. It was «إيقاف التلاوة»; "close the player" says what the person sees happen, and the words are the ADR's.
  - **The dock's close is the same drawing,** at its end, in place of the next ayah. The same act looks the same in both places.
  - **Where the dock shows** is the ADR's list. The page of a required update (U4) had no dock before and has none now. The dock no longer shows under the Moon's pages, so it is never drawn dark in a light app: that look is gone from the shell, not hidden.
  - **Not built, and why:** no pull or swipe closes the bar or the dock (the ADR weighed it); nothing on a page without the dock says that a recitation is playing. If the owner misses that, it is a question for him, not a mend.
- **The radio's dial and the cards of the ذِكر page (R1, R2, W2c, E3),** as the design system draws them (stage 4, version 4 of [its map](specs/stage-4-map.md)), where the board draws one thing two ways or does not draw it. These are looks only: nothing here says where "on air now" comes from or what a switch does.
  - **Two drawings of the dial.** R1, the widget (G1) and the card of E3 share one rule: 36 ticks with every third one long, an accent dot, and a button of 0.42 of the dial. The card of W2c, and of the six other frames that show the ذِكر page with a connection, has 24 ticks with every sixth long, one thick accent tick, and a larger button (37 of 64). The page's dial and the widget's follow R1; the card's follows W2c, the frame the board marks "build now". From E3 the card takes what E3 alone shows, the dial off: faded to `share.faded`, with the play and without its accent mark.
  - **The accent mark** stays while the radio is stopped, as W2b draws it, and is left out only while the dial is off. It stands where the board draws it, never moves and marks nothing (the map's point 24).
  - **The button's glyph is the board's:** the play, and the two bars while the station plays. Whether it is to be a stop is still open (the map's point 22).
  - **While the sound is fetched** the dial takes the ring of round 4's point 4, a gap away from its button, with the two bars inside. On the card that ring's room is where the four long ticks end, so they are drawn short for as long as it turns.
  - **Off on R1.** The answers give the words and not their place. The dial is faded; «الإذاعة تحتاج اتصالًا» stands where the on-air line was, without the dot and without «بعدها»; «أعد المحاولة» is an outlined button under it, as E3 puts a way on under the words that say what is missing. What the page's three rows show then is left to the screen.
  - **The dial keeps its size at every text size.** It is a drawing with no words in it, so "words inside a drawing follow the text size up to 130%" has nothing to apply to; the words around it grow as all words do.
  - **What answers a touch.** The dial's button alone, in a target of 48 where the disc is smaller (the card, the widget); on the card everything else opens the radio. A dial that is off does nothing when touched; on the card everything around it still opens the radio.
  - **«تلاوة اليوم»** is not a button, since a tap does nothing, and a screen reader hears its title and «قريبًا» as one.
  - **From 150% the two cards stand one over the other,** each as wide as the page and still at least 176 high, as the board's `.big .grid2` has them.
  - **Reduced motion.** The on-air dot does not pulse and the loading ring does not turn when the theme says less motion was asked for, whatever the caller passes; the dial has no other movement.
  - **Words for the card and for R1 while the sound is fetched** are not decided here. The dial's button says «يُحمَّل الصوت», the player's own word, to a screen reader; the pictures show the same word as the line, as a sample.

- **«المرجعيات»: the shelf's tab and one collection (Q1c, Q9, E1),** built 25 December 2026 (`docs/specs/screens.md`, "«المرجعيات»"). The owner handed these to engineering the night before; each was an open point of [the map of stage 3](specs/stage-3-map.md), whose number is given.
  - **The module, and how one screen holds another feature's list (point 21).** The shelf is `:feature:shelf`. The index's third tab is a place the index keeps for it: the index's screen takes the tab's lines as a parameter, and the app's shell, which sees both features, hands it the shelf's. Opened from حسابي's «مرجعياتي» it will be the same list as a page of its own with a top bar; that row is not on حسابي yet, so the page is not made.
  - **Two drawings of the collections (point 17).** On the tab they are the cards of Q1c, and a card opens that collection's page. Q9's list of rows under «مجموعاتي», with its line «على هذا الجهاز ، بلا تسجيل دخول.», is the page a heading's way to "all" would lead to; nothing on Q1c leads there, so it waits. E1 is the tab's content while there is no bookmark and no collection, in the board's words; «افتح المصحف» opens the reader where the reading was left, or on page 1.
  - **No chips (point 18).** Only «الكل» is drawn and no document says what the others show. Nothing is drawn until there is a true set of filters. The «الكل» beside «علاماتي» is not drawn either: the tab lists every bookmark.
  - **Order and days (point 19).** Bookmarks: the last kept first, each with its day. Collections: the last made first. Inside a collection the ayahs keep the person's own order, which the ⋮ of a row changes.
  - **The words of a day.** The board writes «اليوم», «أمس» (Q9) and «الجمعة», and draws no older day. The app had no words for a day outside two places: the update's row (today, yesterday, else the hour alone) and the Moon pages («الأربعاء ٢٣ ديسمبر», with the year when more than half a year away). So: «اليوم», «أمس», the weekday alone for two to six days ago, then the day and its month as the Moon pages write them, with the year once more than half a year ago. The weekday stops at six days: the same weekday a week ago would be read as this week's. A feature holds its own strings, so the names of the weekdays and the months are written again in the shelf's.
  - **Ayahs kept together are one row (point 12),** «الملك ١ إلى ٥» as COPY.md writes it, not the en dash of the formatter's range. What is kept does not change: a bookmark stays ayah by ayah. Neighbouring ayahs of one surah whose kept times are all within two seconds of each other are shown as one row; a tap opens the first. Two seconds is ours: selecting several and pressing «علامة» keeps them milliseconds apart, and no person keeps two ayahs one by one that fast.
  - **A collection's icon is `layers` (point 20),** the one it has in «أضف إلى مجموعة» and the one `ICONS.md` gives a collection, not the folder Q1c and Q9 draw.
  - **No pulling a row by a handle (point 20).** `ICONS.md` has no six dots, and the icons in the tree are made from the Lucide set by a script, not drawn by hand. Each ayah's row has a ⋮ with «حرّك لأعلى», «حرّك لأسفل» and «أزل من المجموعة»; the page's own ⋮ has «أعد التسمية» and «احذف المجموعة». Moving by a menu is also what a screen reader needs.
  - **Those two menus are words alone.** The set has an icon for deleting and none for renaming (`pen-line` is «ملاحظة»). A list with an icon on one row and none on the next reads as two kinds of row, so no row of either menu has one. The menu of the index keeps its icon.
  - **A collection's ayahs (point 9)** are a list of verses, so each is drawn in the form of the person's one setting (ADR 0050): whole, with one line under it that says where it is, as a result of the search is, and its ⋮ at that line's end. Q9 draws a card with the reference over the verse; ADR 0050 is later and the owner's, and asks for flat rows. In «رسم المصحف» the verse is at Q9r's size, 0.85 P (`verseSize.collection`), where a result of the search is at 0.75 P; the two text forms are the app's own text, the same size in every list.
  - **One part empty while the other is not** keeps its heading and says one line in place of its list, with no button: «جديدة» is on the heading, and the other tabs are the way to the Mushaf. E1's "one line and one action" is for the whole shelf empty.
  - **A collection made on the shelf starts empty,** and the shelf stays where it is with the new card first. Its page says how to fill it.
  - **The questions before taking away** are sheets with two answers, as deleting a surah's recitation is: the one that does it in the look of a deletion, over «أبقِها». Taking one ayah out asks too: it cannot be undone from the page.
  - **A top bar's title is one line in the app,** cut with «…»; the board lets it take two. A collection's name of forty characters is cut there. The bar is every page's, so it was not changed here.
  - **The words that are ours,** since COPY.md has none for a collection's page, a part that is empty, or what cannot be read. Written by the rules of copy, plain, no exclamation:
    - Parts empty: «اجمع آيات تدرسها في مجموعة ، فتجدها هنا.» and «علّم آية في المصحف ، فتجدها هنا.», after E1's «علّم آية أو اكتب ملاحظة ، فتجدها هنا.». An empty collection: «أضف إليها آيات من المصحف ، فتجدها هنا.»
    - Cannot be read: «تعذّر فتح المرجعيات.» and «تعذّر فتح المجموعة.», after the index's «تعذّر فتح الفهرس.», with «أعد المحاولة».
    - The menus: «أعد التسمية», «احذف المجموعة», «حرّك لأعلى», «حرّك لأسفل», «أزل من المجموعة». Renaming's button: «احفظ».
    - The questions: «حذف «آيات الصبر»» with «تُحذف هذه المجموعة من جهازك ولا تعود. علاماتك تبقى كما هي.» and «احذف»; «إزالة الفاتحة ٥ من المجموعة» with «تخرج الآية من هذه المجموعة وحدها. علامتها ومجموعاتها الأخرى تبقى كما هي.» and «أزل»; both over «أبقِها», the word of the question in «التنزيلات».
    - For a screen reader: «خيارات المجموعة» for the page's ⋮ and «خيارات الفاتحة ٢» for a row's.
    - The index's own words for the same things are used again: «الصفحة ٢٣», «السورة ٢», the counts of ayahs, «رجوع»; and the reader's for a new collection's name.
  - **Asked of the owner, not decided:** E1's sentence speaks of writing a note, and notes cannot be written yet. It is kept as the designer wrote it; the other reading is «علّم آية ، فتجدها هنا.» until notes exist.
- **ذِكر, the page's frame (W2c, E3),** built 25 December 2026 (stage 4, version 5 of [its map](specs/stage-4-map.md); `docs/specs/screens.md`, "ذِكر, the page's frame"). The radio cannot play yet: where "now" comes from is the owner's to decide. The board draws no page for that, so these are ours.
  - **The radio's card is the stopped card of W2b,** with the dial's play, no on-air dot and no outline, and the station's name. It says nothing of a surah: the app does not know what is on air.
  - **Its line is «قريبًا»,** not the board's «اضغط للاستماع». A press cannot play yet, and a line must not promise what the press will not do. «قريبًا» is W2c's own word, on the card beside it, for what is not there yet.
  - **A press on the card or on its dial** is answered as a closed place of the main page is: the line of confirmation «قريبًا» with the lock, for four seconds, said to a screen reader by itself. No new pattern was made; the shell's page for a place not built was not used, since the page is built and only its sound is missing.
  - **The card and its dial stay two targets,** though both give the same answer for now, so nothing about where a finger lands changes when the radio plays.
  - **The dial's words for a screen reader.** The board has none. «شغّل الإذاعة»: the dock's «شغّل» with the name the board gives the radio's page (R1), so that the button says what it starts; a bare «شغّل» beside a card that is itself a button would not. For the states the page cannot reach yet, kept ready and not heard: «أوقف الإذاعة» (the dock's «أوقف»; the map's point 22 may change it), «يُحمَّل الصوت» (the player's word), «تحتاج اتصالًا» (E3's).
  - **Nothing under the two cards (the map's point 31).** No heading «البث المباشر» over an empty place, and no card that says a live is coming: nothing in the app knows of one. The page is two cards until the live is built.
  - **No line «لا اتصال الآن» (E3).** The page plays nothing and fetches nothing yet, so it does not say that a connection is missing. E3's form joins with the radio.
  - **The recitation's dock does not show on the page.** ADR 0051 keeps a dock to its sound's own place and the main page, and ذِكر is the radio's place. A recitation started in قُرآن goes on while the person is here, with no control on the screen, as on the Moon's pages; the radio's own dock comes with its version.
  - **The main page's row stays closed** in this version, so none of this is seen in a version that is handed out until the radio plays.
- **The radio that plays: its card, its own page and its dock (W2c, W2b, E3, R1, and the dock the answers give in words),** built 25 December 2026 (stage 4, versions 6 to 8 of [its map](specs/stage-4-map.md); `docs/specs/screens.md`, "ذِكر", "The radio's own page", "The radio's dock"). Where "now" comes from is the owner's and ADR 0052's. These are ours, each the reading closest to the design's own words. They replace, in the entry above, the card's «قريبًا», the press that said «قريبًا», and the closed row.
  - **Stop, not pause, drawn as the board draws it (the map's point 22).** The brief and the captions say "play or stop"; the board draws the two bars on R1, the card and the notification, and a square only on the iPhone's lock screen. The glyph is the board's two bars, the act is a stop (nothing is kept of where the sound was, and the next start joins the present), and a screen reader hears «أوقف الإذاعة». The square stays the lock screen's.
  - **While the sound is fetched** the line under the station's name is «يُحمَّل الصوت», the player's own word, on the card, on R1 and in the dock; the dial keeps the ring of round 4's point 4. A press then stops.
  - **R1 stopped** says «اضغط للاستماع», W2b's words for the stopped card, and names no surah. The board draws R1 on air only. The app could work out what is on air without playing; a surah named beside a silent dial reads as if it were playing.
  - **R1 with no connection** is as the entry on the dial has it: the dial off, «الإذاعة تحتاج اتصالًا», «أعد المحاولة» under it. The three rows stay as they are, and «افتح السورة التي تُتلى» still opens the Mushaf.
  - **A failure that is not the connection** has no words in the design. «تعذّر تشغيل الإذاعة», after the index's «تعذّر فتح الفهرس.», on R1 with «أعد المحاولة» and on the card. The dial is then the play: it is not known that a connection is what lacks, so the dial is not "off".
  - **The card after a failure keeps a dial that can be pressed,** with «تحتاج اتصالًا» (E3's words) or «تعذّر تشغيل الإذاعة» as its line. E3 draws the dial faded and off: that is the page that knows it has no connection. This page learns it only from a try that failed, and with downloaded surahs the radio plays with none at all (ADR 0052); a dial that did nothing would be a dead end on the page.
  - **E3's line «لا اتصال الآن» is still not drawn.** Nothing on the page watches the connection.
  - **When a surah's name cannot be read,** the line is «على الهواء» alone, on the card, on R1 and in the dock; R1 then says nothing of what comes next. Not a case the design knows; a name is never guessed.
  - **«المحطة» with one station (the map's point 17)** is drawn, as a row that says «علي جابر ، حفص عن عاصم» and opens nothing: no arrow, not a button. R1's caption counts three rows, and R2's says that more stations are added "without changing the screen", so the row keeps its place; a row that opened a list of one would be a control with nowhere to go. It is also the only place that says the riwaya.
  - ~~**The gear is not drawn,** nor R3: the radio's settings are a later version, and a control whose place does not exist is not drawn.~~ Drawn since 26 December 2026: "The radio's settings (R3)" below.
  - **«مؤقت النوم» on R1: each sound has its own timer (the map's point 34).** The answers say the reading settings' timer has "the same choices as the radio", which is two timers with one set of choices. The radio's is chosen from its row on R1, kept apart on the phone, and never stops a recitation; the recitation's never stops the radio.
    - ~~**The choices are made in the reading settings' kind of sheet** (a head, one list, a check on the one that holds), opened by the row, since R3's segmented control is not built. A press chooses and closes.~~ Since R3 was built the row opens R3, and that list is gone.
    - **Their words are the radio's own:** «مطفأ», «١٥ د», «٣٠ د», «ساعة» (R1, R3). A screen reader hears «١٥ دقيقة» for «١٥ د».
    - **The time left** is said as the reading settings say it, «بقيت ١٢ دقيقة», and «حتى نهاية الآية» at the end: the design has no words for it.
    - **The radio stops at the end of the ayah on air** when the time is up, as a recitation does, by the timings the surah's file comes with. No document says so for the radio; a recitation of the Quran is not cut in the middle of an ayah where it can be helped.
    - **The choice is kept,** and counts anew with each start, as the recitation's does.
  - **«افتح السورة التي تُتلى» (the map's point 20, in part)** opens the Mushaf at the ayah on air and leaves the radio as it is. The page does not light that ayah or turn with the air, and the reader shows no bar for the radio: what the Mushaf page does while the radio plays stays open. The row works while the radio is stopped too.
  - **The radio's dock (the map's point 21)** is not drawn on the board. Ours: the dock's own frame; the station by its reciter's name over R1's line, «على الهواء ، الآن: سورة الكهف», with the on-air dot before it as W2e has it for a live; and one control, stop, at its end, where the recitation's dock has close (ADR 0051: what ends the sound and takes the dock away is at the dock's end). Stop is the dock's round button with the two bars. W2e, the live's dock, has its round button at the start and an arrow at the end; the radio's follows ADR 0051, which is later than the board.
    - **It leaves when the radio stops,** and is not shown for a radio that failed: it has no play, so it can only stop.
    - **A tap on its words opens R1.**
    - **It shows on the main page, and not on ذِكر or on R1** (answered 25 December 2026, after it was put in the PR; ADR 0051 says so now). The first build drew it on all three: on ذِكر and on R1 the page's own dial and the dock both stopped the radio, and a screen reader met «أوقف الإذاعة» twice. A page that holds the sound's own control shows no dock: the reader for the recitation, ذِكر and the radio's page for the radio. A page of ذِكر with no dial of its own, when one is built, will show it.
    - **In the reader** since 26 December 2026: the entry "The radio on the Mushaf page", below.
  - **The main page's row** is the board's open row: no lock, no mark. Nothing is drawn on it while the radio plays; no frame has a mark for that.
  - **What a screen reader is not told by itself:** the surah on air as it changes, and the minutes left on the timer. Either would be spoken over the recitation. The words of a failure are said by themselves.

- **The radio on the Mushaf page** (built 26 December 2026; the map of stage 4, point 20; `docs/specs/screens/reader.md`, "The radio on the Mushaf page"). The answers give one sentence: on the Mushaf page "the radio's dock sits in that same slot" as the player bar. The owner ruled the rest the same day: the ayah on air is lit as a recited ayah is and the page turns with it by the recitation's own rule; one sound; never a guessed ayah. These are ours, each the reading closest to those words.
  - **The dock is the reader's own.** The reader draws it where it draws its player bar, between the page and its page bar, and the shell draws none under the Mushaf page. "That same slot" is the player bar's, which is inside the page's column; and ADR 0051 gives a page one control for a sound.
  - **It takes the page's side,** as the player bar does, where «لون الصفحة» sets the page apart from the app. Everywhere else the dock keeps the app's look; here it stands on the paper, and a dark page does not carry a white bar.
  - **It is as wide as the player bar,** the page's whole width less 10 at each side, also on a phone on its side and on a tablet. The dock elsewhere keeps to the column of 560; the reader has no column.
  - **A tap on its words opens R1 on top of the Mushaf,** as every place opens on the one before it, and Back returns to the page. When the Mushaf was itself opened from R1, that puts R1 twice in the history; going back to the first R1 instead would have closed the page the person was reading.
  - **A tap on the dock beside its two parts does nothing,** as on the player bar.
  - **Which ayah is lit: the one this phone's sound is in, while that is the ayah on air.** The radio keeps a phone within 2 seconds of the air; inside that, the air's own ayah and the one heard differ for a moment at each ayah's end. Lit from the schedule alone, the light would leave an ayah up to 2 seconds before the reciter does on a phone that is a little behind. Lit from the sound, it changes with what is heard, as a recited ayah's does, and is still the ayah on air to within the 2 seconds the radio already allows itself. The schedule decides whether anything is lit; the timings and the sound decide which ayah.
  - **What counts as "not known",** so that nothing is lit and the dock still shows: no sound is heard (its sound on its way, a gap between two surahs); this phone is more than 2 seconds off the air and the one try to bring it back did not hold; the radio's clock was never corrected by an answer of the server (the owner's ruling). The last means that a phone that plays only downloaded surahs and has had no answer since the app started lights nothing: ADR 0052 leaves that phone on its own clock, and what it plays may not be what is on air. It is the first thing to hear on a phone, and the first to change if the owner would rather light what the phone plays.
  - **While the radio plays, the verse the page was opened at is not lit.** For a recitation the reader already lights the recited ayah in place of the arrival verse; while the radio's ayah is not known, the arrival verse alone would stand lit beside a sound that moves, and read as the ayah on air.
  - **Following holds across a gap.** The ayah last lit is kept while the sound is on its way, so a reader that was following turns when the air comes back on the next page, in the next surah, or on the first page when the loop begins again. It ends when the radio is over.
  - **A radio that fails under the page says so in the line at the page's foot,** in R1's own words: «تعذّر تشغيل الإذاعة», or «الإذاعة تحتاج اتصالًا». On the main page the dock just goes and "its page says what happened"; here the person is looking at the Mushaf, the sound stops, and nothing else would say why. The line has the radio's icon and nothing to press: the way to try again is the radio's page. A stop by the person, by the timer or by a recitation says nothing.
  - **The lit ayah is not said to a screen reader,** as a recited one is not: it would be spoken over the recitation.
  - **At the largest text on the narrowest phone the dock's line is cut** («على الهواء ، الآن: سور…»), as it is on the main page: the dock's two lines are each one line. A screen reader hears it whole.
  - **Its height follows the text size** (74 at 100%, 83 at 130%, 107 at 200%), as the dock's does everywhere; the player bar it stands in for is 98 at every size. The page's own letters are fitted to what is left, as they are for the player bar.

- **The words of a failure: nine causes, each in one sentence everywhere, and four buttons** (25 December 2026; [errors.md](specs/errors.md), part 2 and version 1). The owner, on being shown that a recitation whose connection is cut says «الاستماع غير متاح بعد»: "Yes please handle all errors. Not only for playing but also for everything we work. And also I want to collect error problems and crashes." And, on reading the list of causes the same day: "For the problems. Whenever possible to solve we should solve it." He handed the wording to engineering; the lines proposed in the specification's part 2 are taken as written there, and he is shown the list. They live in one set of resources (`core/ui`, `composeResources/values/strings.xml`), so a line is changed in one place.
  - **The shape is the board's U5:** what could not be done (the page's own first line), then why with what the person can do (the cause's line), then one button. A failed page is `EmptyState`, a line over a page is `Toast`, the line under the main page's head is `HeadLine`, a row is `ListRow`: no new component.
  - **The nine lines.** No connection: «لا اتصال الآن.» (the design's, U5). The connection was lost and the app goes on by itself: «انقطع الاتصال ، نعيد المحاولة.» (the design's, L6a). The service refused or was unwell: «الخدمة لا تستجيب الآن ، حاول بعد قليل.» Not enough room: «لا مساحة كافية على هاتفك.» (the design's, U5), and where there is room for a second line «أفرغ مساحة ، ثم أعد المحاولة.» A file that arrived damaged: «الملف لم يجتز الفحص ، سننزّله من جديد.» (the design's, U5). A refused leave: «الإشعارات متوقفة في إعدادات الهاتف.» (built before, for the Moon's reminders), and by the leave «إذن الموقع متوقف في إعدادات الهاتف.», «خدمة الموقع متوقفة في هاتفك ، شغّلها أو اختر مدينتك من القائمة.», «لم يسمح هاتفك بتثبيت التحديث.» Something the app did not expect: «حدث خلل لم نتوقعه.», and when trying again fails once more «إن تكرّر ، أغلق البيت وافتحه من جديد.» A thing that is no longer there: «لم يعد هذا موجودًا.», and by the thing «هذه المجموعة لم تعد موجودة.», «مدينتك لم تعد في القائمة ، اختر مدينة أخرى.», «لم تعد هذه التلاوة متاحة من مصدرها.» Kept data from a newer version: «ما على هاتفك حفظته نسخة أحدث من البيت.», «لم نغيّر فيه شيئًا. حدّث البيت لتجده كما تركته.»
  - **Two more that name the recitation:** «انقطع الاتصال ، فتوقفت التلاوة.» once the app no longer goes on by itself, and «ملف التلاوة على هاتفك تالف ، احذفه ونزّله من جديد.» for a surah kept on the phone.
  - **The four buttons:** «أعد المحاولة», «افتح الإعدادات», «حدّث», «رجوع». «أعد المحاولة» is the only word for trying again; «حاول مجددًا» left the reader (`reader_retry`) and the search (`quran_retry`, deleted). A refused leave never has «أعد المحاولة».
  - **A failure is shown in one of three forms** (the owner's second sentence above). While the app is solving it by itself: the design's own line and no button, «يُكمل وحده حين يعود الاتصال» while it waits for a connection and «انقطع الاتصال ، نعيد المحاولة.» while it tries again over one that was cut; a screen reader is told once, not at each try. Everything else the app can solve by itself it solves without a word. Once it is the person's to solve: the cause's line with its button. Where it cannot be solved from that page: the line and «رجوع».
  - **Where the specification's sentences name what they are about and the screen does not know it,** ours, each the reading closest to the specification's own words:
    - A connection that was cut and is no longer tried is said as «لا اتصال الآن.»; «انقطع الاتصال ، فتوقفت التلاوة.» is for the recitation alone, since it names it.
    - A refused leave has no sentence that does not name the leave. A screen that asked for no leave and still meets one says «حدث خلل لم نتوقعه.» with no button: it did not expect it, and a leave is never offered «أعد المحاولة».
    - Kept data that cannot be opened is said, today, in the newer version's words. A damaged file has no line until the owner's answer on it is built (the specification's version 6).
    - Where a failed page has one place for the cause's two sentences (`EmptyState`'s second line), they stand together in it, the line and then what to do.
  - **«تعذّر البحث.»** takes the place of «تعذّر البحث الآن.»: «الآن» promised that waiting helps, which is not known.
  - **Not yet in the one set,** each with its own version of the specification: the update's three reasons (written three times: the main page's line, the row in الإعدادات, the notification), the Moon's «الإشعارات متوقفة في إعدادات الهاتف.», the downloads' own words for a full phone, and every first line. A notification's words are Android's own resources and cannot read the shared set; the new «حدث خلل لم نتوقعه.» of the update's notification is written beside it, and each of the two is held to these letters by its own test.
  - **For the designer, when there is one:** a failed page has no place for a second button («افتح الإعدادات» beside the way back); the dock and the reader's player bar have no place for a failure; and how long a line with a button stays over a page is not said.
- **Notes** (Q3b, Q1c, E1), built 25 December 2026 (stage 3, version 5 of [its map](specs/stage-3-map.md); `docs/specs/screens.md`, "Notes"). The owner, asked on 25 December 2026 whether a note belongs to an ayah or to an ayah inside a collection: "I don't know you decide. I will use and see if it's useful." So the shape is engineering's, it is kept simple, and he will judge it by using it. The board draws the row «ملاحظة» of «المزيد» and the row «ملاحظاتي» of the shelf; it draws no page for writing one.
  - **A note belongs to an ayah, or to a run of ayahs that follow each other in one surah** when several were selected. It does not belong to a collection, and it is not a bookmark. The storage's old note on an ayah inside a collection (`collection_verse.note`) is not used and not dropped.
  - **One note for a place.** «ملاحظة» on an ayah, or on the same run, that has a note opens that note to go on writing. A single ayah inside a noted run is a place of its own, with its own note or none: this is how the board can say «٧ ملاحظات على ٥ آيات».
  - **Ayahs of two surahs have no note,** so a selection across a surah's end has no «المزيد»: the sheet would hold nothing, and a control that opens nothing is not drawn.
  - **It is kept in a table of its own** in the person's database, with when it was written and when it last changed. This is the first change of what the app keeps since the guard of kept data: migration 1, schema 2 ([the testing page](testing/README.md#changing-what-the-app-keeps)).
  - **A deleted note is a deleted row,** not a marked one, and its words are overwritten in the file (the map's point 15). A person's own words do not stay behind a flag, and there is no sync to keep them for.
  - **Plain text, up to 2,000 characters,** counted as a collection's name is counted, with its words «حتى ٢٠٠٠ حرفًا.» The design gives no number. Kept without the empty lines at its two ends; a note emptied of everything that shows is deleted. No formatting, no links, no sharing and no export.
  - **Writing is a page of its own,** not a sheet (the map's point 13): a keyboard and a long text need the room. Back, the place («البقرة ١٥٢», or «الملك ١ إلى ٥» as the board writes a run), the ayahs whole over the field, and the field.
  - **The ayah over the field is drawn in the person's form for verses in lists** (ADR 0050), as a collection's ayah is, at the collection's size (0.85 of the page's letter in «رسم المصحف»). The design's table of sizes has no row for it. It is not a button there.
  - **There is no save button: it is kept as typed.** What is typed is on the phone half a second after its key, at once when the app leaves the front, and when the page is closed. A page that only showed a note writes nothing.
  - **The field is in use as soon as the page shows only where there is no note yet.** A note that is there is shown first; a press in the field goes on writing.
  - **The field is the board's tall field (A5):** radius `bar`, at least 132, 12 and 14 inside. Near the limit (from 1,800) the count stands under its end in A5's form, «١٨٥٠ / ٢٠٠٠».
  - **Deleting is in the page's ⋮,** which is there only while there is a note, with its question in a sheet first, as a collection's is.
  - **«المزيد» is the board's titled list (Q3b),** with «ملاحظة» and its second line. Once the place has a note the line is the note's first line, on one line, cut with «…». «ادرس» is not drawn: its place does not exist.
  - **What left «المزيد»:** علامة، شارك and انسخ, which the ayah bar has; and «نزّل تلاوة …» with its way to «التنزيلات». A surah's recitation is asked for in «التنزيلات», which the index's ⋮ and «إعدادات القراءة» both open. Nothing the sheet did is now found nowhere, so no row was kept beside the board's. Put to the owner in the PR, since it takes away a shorter way: it is one row to bring back.
  - **On the shelf the notes are a third part, «ملاحظاتي»,** under the bookmarks, the last changed first. The board has a row «ملاحظاتي» under «ادرس» that leads to a page of notes; with no «ادرس» yet, the notes stand on the shelf itself. The board's line for that row, «٧ ملاحظات على ٥ آيات ، لك وحدك», is the line under the part's heading.
  - **A note's row** is its place, its first line on one line, and under it the day it last changed, in the shelf's words for a day.
  - **On a collection's page** an ayah that has a note of its own shows the note's first line under the line that says where it is, with the note's icon; a press on it opens the note. «ملاحظة» is also the first row of the ayah's ⋮, so a note can be written from there. A note on a run that holds the ayah is not shown on the ayah.
  - **The count of notes on a collection's card** («١٢ آية ، ٣ ملاحظات») is not drawn: a note is the ayah's, and a card that counted them would say a collection holds notes.
  - **Nothing marks a noted ayah on the page of the Mushaf.** The board draws no mark.
  - **The words that are ours,** written by the rules of copy:
    - «اكتب ملاحظة على هذه الآيات», for a run, after Q3b's «اكتب ملاحظة على هذه الآية».
    - «اكتب ملاحظة على آية في المصحف ، فتجدها هنا.», the part with no note yet, after E1.
    - The counts: «ملاحظة واحدة», «ملاحظتان», «٧ ملاحظات», «١٢ ملاحظة»; and after «على»: «آية واحدة», «آيتين», «٥ آيات», «١٢ آية».
    - «تعذّر فتح الملاحظة.», «تعذّر حفظ الملاحظة.» and «تعذّر حذف الملاحظة.», after the shelf's, with «أعد المحاولة».
    - «خيارات الملاحظة» for the page's ⋮, «احذف الملاحظة», and the question «حذف الملاحظة» with «تُحذف هذه الملاحظة من جهازك ولا تعود.», «احذف» over «أبقِها».
    - A screen reader hears a note's line under an ayah as «ملاحظة» and then the line.
  - **Used again, not ours:** «ملاحظة» and «اكتب ملاحظة على هذه الآية» (Q3b), «ملاحظاتي» and «لك وحدك» (Q1c), «الملك ١ إلى ٥» (Q1c's form of a run), «٣٨ / ١٠٠٠» (A5's form of a count), «حتى ٤٠ حرفًا.» (the name of a collection), the pen icon (`pen-line`, ICONS.md).
- **A failure no page answers, said by the shell** (25 December 2026; [errors.md](specs/errors.md), "Nothing the net takes is silent"; `docs/specs/screens.md`, "A failure no page answers"). The board has no frame for a failure that belongs to no page. Ours, each the reading closest to the board's own line of confirmation:
  - **It is the board's `.toast`,** with the cause's line and nothing else: no icon, no button.
  - **It stands at the bottom of the page's column, above the dock,** where the main page's and ذِكر's own lines stand, and for the same four seconds.
  - **One at a time:** a newer failure takes the standing line's place.
  - **It is not drawn over the page of a required update,** which has no page under it to press again.
  - **For the designer:** whether a failure that belongs to no page should look different from a confirmation, which today it does not.
- **The words about what is counted, now that problems are counted** (25 December 2026; tracking plan v3.10). `COPY.md` is the designer's and is not edited; the app's strings differ from it in these three sentences, and the owner is asked to confirm each.
  - **«ما نحفظه عنك», the first row of «ما نعدّه»** (the analysis agent's lines, decision 5 of its review): «الشاشات والأزرار ، وتقارير الأعطال وما يتعذّر», where the board has «الشاشات والأزرار ، وتقارير الأعطال»; and under it «أيّها يُستخدم وكم ، وفي أيّ جزء من البيت يتعذّر شيء ولماذا ، كانقطاع الاتصال أو قلّة المساحة. لا اسم ولا مدينة ولا ما تقرأ أو تسمع.», where the board has «أيّها يُستخدم وكم. لا اسم ولا مدينة ولا ما تقرأ أو تسمع.»
  - **The main page's line (H1f)** names the crash reports too, as the analysis agent recommended. Before: «أعداد مجهولة ، وكلمات بحث لم نجد لها نتيجة. لا اسم ولا مدينة ولا ما تقرأ. وتوقفه متى شئت.» After: «أعداد مجهولة ، وتقارير الأعطال ، وكلمات بحث لم نجد لها نتيجة. لا اسم ولا مدينة ولا ما تقرأ. وتوقفه متى شئت.» The reports stand second in the list, between the counts and the words of a search, so the sentence keeps its shape: three things collected, then three that are not, then the way to stop it.
  - **The other rows of «ما نعدّه» hold:** a report of a caught error carries what a crash report carries, which the row «رقم عشوائي لهذا التثبيت ، ونوع هاتفك ولغته …» already says; and «إن أوقفته: … ونحذف ما عددناه من هاتفك» is now true also on a phone where Firebase could not name the install at once (errors.md, row K3).
  - **For the lawyer's reading before the first store upload** (ADR 0039): problem reports with the phone's model are on by default, as the counts are; there is no separate choice.
- **The main page of two places** (25 December 2026; the owner: "Also remove فرقان و ضياء tabs please keep quran and ذكر"; `docs/specs/screens.md`, "The main page"). The board draws the main page with قُرآن's square over three rows (H1) and beside them (Z1). With one row the board's own rules are kept wherever they give a plain result, and decided where they do not:
  - **Upright (H1, Z6) nothing is decided:** the square in its 164, then the one row, by the board's own margins; the room under the row is left empty, as the room under three rows was. At 200% the square lies down as a row, as the board draws it (`.ts2`), over the other: two rows.
  - **On a short screen (Z1) each keeps the size the board gives it by itself.** Z1's square is 190 wide and as tall as the three rows beside it (236), which share its height. One row as tall as that square would be a second, wider square with a name in its corner; a square as low as one row (72) would be a row. So the square is the board's own square (`.hsq`, 164 by 164) at the start, and the row is the board's own row (`.hrow`, 72 at least), 12 from it as in Z1, in the middle of the square's height, as the square's own icon and name are. Nothing is stretched. The 6 under the head is Z1's.
  - **The square is never lower than what stands beside it or than its own words:** where either needs more than 164 it grows to that. This is the one rule of the layout; with the three rows of Z1 it gives a square as tall as the rows, as Z1 draws.
  - **`BoardMeasure.mainSquareBeside` (190) is gone,** since nothing is drawn at it, and the width from which the short form is used is counted with 164: 496 dp where it was 522.
  - **`PlaceMark.Locked` is gone from the design system,** with the muted name and the lock at a row's end: nothing draws a closed row. The board's closed row (`.hrow.locked`) is built again when a part is drawn closed. The lock icon stays: «ما نحفظه عنك» has it.
  - **The design's own files are not edited:** the board, `COPY.md` and `ICONS.md` still show the four places. The owner's word wins over them (CLAUDE.md, "Before you change anything").
  - **For the designer:** how the main page of two places should look on a phone on its side, and whether its upright form wants anything in the room under the one row.
- **The radio's settings (R3)** (26 December 2026; the owner: "Radio you can do settings"; `docs/specs/screens/dhikr.md`, "The radio's settings (R3)"). The board draws the sheet with the timer and four switches, each as it would look, and says nothing of what each does. Decided:
  - **A switch is drawn only if it does something today,** the project's rule for any control. So the sheet has the timer and one switch, «شغّلها عند فتح ذِكر», where the board has four. The three that wait keep the board's words and its order for the day they are drawn: «أوقفها عند بدء البث» first, «توفير البيانات» second, «أظهرها على شاشة القفل» last.
  - **R1's row «مؤقت النوم» opens R3,** and the timer is chosen there alone (the map's point 34 asked whether it does). The board draws the row with an arrow and R3 with the segments; two places to choose one thing would be one too many.
  - **A segment chosen leaves the sheet open.** A sheet of settings is closed by the person, not by a choice in it, as «إعدادات القراءة» is.
  - **The time left on a timer that counts stands at the end of the label's line,** «مؤقت النوم» at its start and «بقيت ١٢ دقيقة» at its end, in `meta` and muted. The board draws the sheet with the timer off, so it has no place for it. On the label's own line nothing in the sheet moves when a timer starts or ends, which under the segments it would; and the words are the row's own, so the sheet and the row under it never say two things.
  - **«١٥ د» and «٣٠ د» are heard as «١٥ دقيقة» and «٣٠ دقيقة»,** as in the list the row had. The design system's segmented control can now be given what is heard for each segment.
  - **The gear is heard as «إعدادات الإذاعة»,** the sheet's own title.
  - **The switch is heard as «مفعّل» or «مغلق»,** the reading settings' words for a switch.
  - **«تكمل آخر محطة» with one station** (the map's point 17 asked what it means) is kept as written: the last station is the one there is. It becomes exact with a second station.
  - **«شغّلها عند فتح ذِكر» starts nothing over another sound** (ruled when the piece was given, 26 December 2026: one sound, ADR 0038), and "another sound" is taken widely: a recitation that plays, that is on its way, or that stands paused or ended with its bar or dock still showing. Starting the radio would end it and lose its place, and nobody pressed anything.
  - **When the radio cannot be had, nothing starts and nothing is said** (ruled the same day, for "no connection and nothing downloaded"). Taken for every reason it cannot be had, not the connection alone: a source that refuses is no more the person's doing. And a start by the switch that fails before any of it is heard ends with the card as it was, and no «تعذّر تشغيل الإذاعة»; a press says what it finds, as before.
  - **An opening is the page shown anew,** from the main page's row or any other way in. Coming back to ذِكر from the radio's own page is not one: a person who stopped the radio there and stepped back did not ask for it again.
  - **It starts on mobile data too** (the map's point 26): the switch is off until the person turns it on, and the app's «Wi-Fi فقط» is written for downloads.
  - **«توفير البيانات» is not drawn** because the source has one file for a surah; **«أظهرها على شاشة القفل» is not drawn** because the phone's media notification cannot be told to stay off the lock screen in a small change, and whether Android's lock screen would obey is not documented and could not be tried. Both reasons are written out in the screen's own page.
  - **For the designer:** whether the sheet with one switch wants anything where the other three will stand; and where the time left belongs when the timer's segments and a longer word for it do not share a line (at 320 dp at 200% the longest, «بقيت دقيقة واحدة», still does).

- **الإعدادات by place** (A3; the owner, 26 December 2026: "settings looks crowded. Let's rethink it. You are okay if you want to move each page settings in it screen. Or organise them for easier use you do it."; ruled by engineering on his leave, `docs/specs/screens/account.md`). The board's A3 is one page with every control on it. Decided, not asked:
  - **The rows are drawn as the rows of حسابي and «عن البيت» are** (A1, A8): an icon, the name in `label`, one line in `meta`, the chevron. «الخصوصية» and «التحديث» keep the board's own rows, without icons.
  - **The line of a row says its present choice, in the words of the choices themselves.** «المظهر»: «حسب الجهاز ، حجم الخط ١٠٠٪». «عرض الآيات وأسماء السور»: the chosen form, «رسم المصحف». «القمر»: «بداية الشهر من الهلال ، التنبيهات متوقفة».
  - **Two new phrases:** «التنبيهات متوقفة» while the moon reminds of nothing, and «التنبيهات مفعّلة» once one of its three reminders or a notable moment's bell is on. Both words are the app's own (the sheet's «كلها متوقفة», a switch's «مفعّل»). A build that cannot remind says the count alone.
  - **«القمر» names the row and its page.** On that page the group «التنبيهات» keeps its row as it was, also named «القمر», with its line «ليلة الهلال ، والبدر ، والخسوف والكسوف»: the owner's and the board's words were not changed to avoid the repeat.
  - **«المظهر» has no heading over its control** on its own page: the page's title names it. «حجم الخط» keeps its heading and its number.
  - **The icons are the nearest the app's set holds.** «المظهر»: `sun` (the app's icon for the light look); `ICONS.md` lists `contrast` for the appearance, which is on no screen and not in the set. «عرض الآيات وأسماء السور»: `book-open-text`, in الإعدادات and in the index's menu; `ICONS.md` lists `type` for text, which is not in the set either. «القمر»: `calendar`, the month's own icon on the Moon page; the moon itself is a drawing, not an icon. The row on the month's page: `settings`.
  - **The Moon's way in is on the month's page,** a row «بداية الشهر» with the present choice under it, below the line that says how the count is made. That is where the count shows and where a person asks why tonight has the number it has. Tonight's page already has the bell, which opens the reminders themselves; a second way to them was not added there. Where no month can be counted (no city, or days without a sunset) the row is not shown, and the page of settings is reached from الإعدادات.
  - **The Moon's page of settings is in the look the person chose,** not always dark as the Moon's pages are: it is a page of الإعدادات, and it is the same page whichever way it is opened.
  - **The index's way in** is a second row of its ⋮ menu, under «التنزيلات», named as the row of الإعدادات is.
  - **The row «الإعدادات» on حسابي keeps its line,** «المظهر ، حجم الخط ، التحديث».
  - **The fourth row, «الإذاعة»** (26 December 2026, once the radio's settings were built; `docs/specs/screens/account.md`).
    - **Its line** is the timer's choice and whether the radio starts when ذِكر is opened: «مؤقت النوم مطفأ ، لا تبدأ عند فتح ذِكر», «مؤقت النوم ٣٠ دقيقة ، تبدأ عند فتح ذِكر», «مؤقت النوم ساعة ، …». «مؤقت النوم», «مطفأ», «ساعة» and «عند فتح ذِكر» are R3's own words. «تبدأ» and «لا تبدأ» are ours: R3's switch is a command, «شغّلها عند فتح ذِكر», and a line that says a state cannot repeat a command; «مفعّل» and «متوقف» after it would be longer than the row at 320 dp.
    - **«١٥ دقيقة», not R3's «١٥ د»:** the short form is for a segment's width; in a sentence the word is written whole, as a screen reader already hears it.
    - **The choice, not the time left.** A timer that counts is the radio's page's to say; here the line would tick on a page of settings.
    - **It opens the radio's page with R3's sheet over it,** not a page of الإعدادات with the controls drawn again: R3 is a sheet over R1 on the board, and a setting has one control. Back closes the sheet onto the radio's page, as it does when the gear opened it, and Back again returns to الإعدادات.
    - **Its icon** is `radio`, the radio's own in the set (its card's, and «المحطة»'s).
    - **For the designer:** whether the row should lead to the sheet over the radio's page, as built, or whether the radio's settings want a page of their own like the other three.

### Still owed to the designer by engineering

- The five screens of round 1's point 2 (Q6, Q8, Q9, L3a, L4a) from the app itself, as each is built.
- Page 2's scale is measured (24 December 2026): the same as page 1's. It is under "Decided, not asked", with the results of a search.

---

# History: designs v4 to v9

## 1. «أوقات التسبيح» (waiting since v4)

The designer has not received the spec yet. It is [specs/screens.md → Home](specs/screens.md#1-home), section «أوقات التسبيح»: the windows, their verses, how each is computed, and the «من اللغة» honesty rule. Please design the day arc under the moon, each window with its full verse and the «من اللغة» label, and the sky tokens for night, dawn, day and dusk in both themes, with text contrast held on each.

## 2. Small fixes in DESIGN.md

- Five strings still use «·» next to numbers, against rule #22 and §8: «{range} · الصفحات a–b» (Hizb header), «الآية n · سورة» (AyahSheet title), «رد · مع آية» (answer overline), `[المقدّم] · {platform} · {how}` (LiveCard), «n آية · ص n» (surah rows). Replace with «،».

## Engineering notes on v5 (no action needed)

- Roots and lemmas: the source is QUL morphology (ADR 0012), credited and part of the permission request; the mockups' «بيانات مثال» counts will be computed from it.
- Motion tokens (`tokens.json → motion`) are generated into code with the rest of the tokens; detekt's `MotionTokensOnly` enforces them.

## 3. The Mushaf download and editions (ADR 0013, 2026-11-27)

- **First-launch download** of the exact Mushaf (≈94 MB), right after onboarding: what it is, size, progress, pause, the mobile-data question (shown once with the size), not-enough-space, and failure with retry. The rest of the app stays usable meanwhile.
- **Fallback note** on a Mushaf page drawn with Digital Khatt while its exact font downloads: «يُحمَّل المصحف المطابق للطبعة» (quiet, never blocking).
- **Settings → «شكل المصحف»:** editions (مصحف المدينة ١٤٢١ default; مصحف التجويد الملوّن ١٤٤١ optional download), each with size, status, download, delete. The tajweed edition has light, dark and sepia palettes.
- **Card font change:** Quran text on cards, the slider, the study panel and posts uses **Digital Khatt V2** (bundled, open licence) instead of KFGQPC HAFS Uthmanic Script, so cards never wait for a download.

## 4. Four quotes in الضياء have no verse reference (2026-11-27)

`design/data/diyaa-food.json`, station 9, block `compare`: the two items carry `quotes` without a `ref`, so the app cannot place them or show them with their full verse (DESIGN §1). One of them («من طيبات ما رزقناكم») occurs in four verses (2:57, 2:172, 7:160, 20:81). Please add the verse key to each quote, for example `{"key": "2:61", "quote": "…", "words": [a, b]}`.

Until then the build lists these four as known gaps (`ContentPlacementTest`), and the screen must not show them.

## 5. Search results «حسب الرسم» (owner, 2026-11-27)

Advanced search can group results by how the Mushaf writes the word (docs/specs/screens.md §13): for example «إِبْرَٰهِيمَ» 54 and «إِبْرَٰهِۦمَ» 15. Please design the switch between «حسب السورة» and «حسب الرسم» on SearchAdvanced and the shape group header (the Mushaf spelling in the Quran font, with its count). The engine is ready.

## 6. Align the v7 files with the owner's decisions (ADR 0018, 2026-11-28)

v7 is adopted as the UI. Where its files say otherwise on these points, the owner's decisions win; please update `DESIGN-SYSTEM.md`, `SCREENS.md`, `DECISIONS.md` and the affected screens:

1. **Fonts (ADR 0013/0016 stand):** verses outside the Mushaf use **Digital Khatt** (bundled), not KFGQPC HAFS. Mushaf page fonts are **downloaded once**, not bundled; while a page's font downloads, the page is drawn in Digital Khatt with the quiet note «يُحمَّل المصحف المطابق للطبعة» (not skeleton lines). Replaces v7 #14, #35 and DESIGN-SYSTEM's font section. A small screen for the download (size, Wi-Fi / mobile data, progress) is still needed (request §3).
2. **Word tap is off for now.** C3 is not built. Tapping anywhere on an ayah selects it and opens the AyahSheet as in C2. Word study and ayah study come back later, with their entry points designed together.
3. **«تلاوة» keeps the decided behaviour:** its own memory, «read from where you left», moving only when the reader reads (no daily schedule, no "behind"). The unit is the **hizb** (no ربع / نصف / جزء choice). Reminders are the two **sun-based** ones, morning «قبل طلوع الشمس» and evening «قبل الغروب», off by default, not a clock time. Please adjust A1 (the «٥:٣٠ ص» time), C4 and D2.
4. **Player:** v7's mini bar, plus **play scope** («استمع حتى»: end of the surah, hizb, quarter, or a chosen ayah) and the **sleep timer** as small options (a long press on the bar or a row in Settings, your choice).
5. **Search options:** six types: كلمة (forgiving, default), كلمة كاملة، عبارة، جذر، **لفظ**، مطابق.
6. **Spelling forms example:** «عباد = 12 (11 + 1)» does not reproduce. The standalone word gives 10 + 1 (الزخرف ١٩ with the small alif); with prefixes 20 + 1; v7 lists الفرقان ٦٣ («وَعِبَادُ», prefixed) among the 11. The app computes the real counts; only the sample needs fixing.
7. **Word ranges** in `data/*.json` count words in the **Tanzil simple text** (pause marks and the basmala prefix removed), as the build checks them, not in KFGQPC word order (DESIGN-SYSTEM §highlight). The app maps them onto the Mushaf's words.
8. **Name:** «مجتمع القرآن» is now the app's name (ADR 0019).

## 7. Notes on v8 (2026-12-02, ADR 0022)

1. **§6 still applies.** v8 has not taken in the alignment list: Digital Khatt for verses outside the Mushaf and as the page fallback (not KFGQPC HAFS, not skeletons); «تلاوة» with the hizb and the two sun-based reminders (D2 and A1 still show a clock time and amounts); play scope and the sleep timer on the player; word ranges in Tanzil order. Please update `DESIGN-SYSTEM.md` (fonts, highlight) and D2, A1, E3.
2. **SEARCH-ENGINE §6 test numbers:**
   - «عباد» is **14 places in 14 ayahs** on the matching text. 39:16 and 43:68 «يا عباد» are two words in the simple text; the 12 counts Mushaf words, where يَٰعِبَادِ is one.
   - «الصبر والصلاة» is 2 at step 1 and **2 at step 2** (the §3.3 affixes do not turn صبروا or واصبر into صبر), 2 at «كل الصيغ» (the noun صَبْر and the verb صَبَرَ are different word forms), and 7 by root. «adds 13:22, 31:17» happens only at the root step.
   - C6's «١٢ موضعًا في ١٢ آية» should read 14.
3. **#75 is answered:** roots and word forms come from QUL (ADR 0012); the Quranic Arabic Corpus is not used. «كل الصيغ» and «الجذر» need no flag.
4. **#52 is answered:** zero-result words with consent, unlinked (ADR 0020, tracking plan).
5. **Replies are full threads** (owner, ADR 0022), not one level: B6 needs nested replies that stop indenting at a set depth, then «ردّاً على [اسم]».
6. **Trust:** «مشارك فاعل» grants trust automatically (owner); H9's switch and H7's trust row show that. Moderators need **one-tap actions on any post, reply, comment or message**: on the item and on the author's profile, without leaving the place. Please design that menu.
7. **Live comments** are instant and moderated during the live (owner): signed-in only, slow mode, delete, mute 10 min, hide on reports.
8. **Collections** stay on the device without sign-in (ADR 0012), although they now sit under «حسابي». D1 must show مجموعاتي to signed-out people too.
9. **Starting roles** are عضو، مراجع، مشرف، مدير، المالك (ADR 0006); H10's «مشرف أول» is an example of a new role.

## 8. Search rules decided for SEARCH-ENGINE.md (2026-12-02, `docs/specs/search-rules.md`)

The spec's examples were produced by different rules (no single rule gives «عباد» 12, «الصابرين» 14 and «الصبر والصلاة» 2 together), so the rules are now written down exactly and tested on the whole Quran. Please align SEARCH-ENGINE.md, C5 and C6:

1. **Step 1, «كما كتبتها» (owner):** the typed word, with only attached و ف ب ك ل س in front (not the same letter twice; ل + ال written لل). No endings. So «الصابرين» = **15 ayahs** (adds للصابرين 16:126) and «عباد» = **15 ayahs** (adds وعباد 25:63; «للعباد» is ل + ال, not found as typed).
2. **The small alif is optional, not ا.** The simple text writes it in 3,330 places that people type without an alif («على» 428, «ذلك» 280, «هذا» 190, «الرحمن» 157). Turning it into ا (SEARCH-ENGINE §2.2) would make them unfindable as typed. Both «هذا» and «هاذا» find the word.
3. **Step 2 affixes:** the accusative alif (صبرا) is accepted as an ending, as the spec's own example needs. صبروا and فاصبر are not affix forms of صبر, so «الصبر والصلاة» is 2 at step 2; the spec's 4 (adding 13:22 and 31:17) comes at «كل الصيغ», where the counts are 2 / 2 / 4 / 7. «انهار جنه» at «كل الصيغ» is 42, as the design says.
4. **Drawings:** every drawing of a word finds it: the simple text, the Mushaf's own drawing (1,378 words such as الصلوة، الحيوة، اليل، إسرءيل), the small alif, and the open taa (16 nouns, 52 places; the verb «لعنت» 7:38 excluded). A one-letter search («ق») finds only the opening, not «فوق».

## 9. Component details the tokens do not give (Phase 5, 2026-12-02)

Found while building the components of DESIGN-SYSTEM §6. **Decided (owner, 2026-12-02):** the values below are final; the design is what we have, and the team picks the best value where it is silent. Each item says what the code does. The designer may still change any of them; that is a normal design change.

1. **Spoken labels.** Icon buttons, the clear button, the switch states, back: TalkBack and VoiceOver need words («رجوع», «امسح», «مفعّل» / «متوقف», «المزيد»…). COPY.md has none. The components take them from each screen, which writes them in the voice of COPY.md.
2. **The press overlay.** §6 says pressed is a `surfaceSunk` overlay but not how strong. The code uses 60% `surfaceSunk` over the component.
3. **The search field's active border** is 1.5 in §6, but the tokens have only `border.hairline` (1) and `border.focus` (2). The code uses `border.focus` (2).
4. **AyahSheet tiles are 56 high**, but no token says 56 for a tile; the code uses `size.settingsRowMin` (56). With large text the five tiles wrap to a second row rather than break a word (checked at 200 %).
5. **The sheet's grab handle** is `grab` (36) wide; its height is not given. The code uses `space.4`.
6. **RuleBox's start line is 3 dp**; the only 3 dp token is `size.progress`, which the code uses.
7. **MiniPlayer, repeat-surah colour.** The design draws it as `repeat` in `accent` on `inverse`. That contrast is 1.9:1 (light) and 1.7:1 (dark), below the 3:1 an icon needs. The code uses `accentSoft` (8.1 and 7.0).
8. **MiniPlayer with large text.** When the whole title doesn't fit beside the controls (for example 130 % on 320 dp), the code puts the title on its own line above the controls instead of cutting it to «البق…».
9. **The 6 dp measure.** The design gives 6 dp for the week bars and their gap, but no token holds it. The code uses 6 dp there, and also for the progress ring's stroke and the pager dots. With large text the ring grows so «٣/١٠» stays inside it.
10. **A section tile that isn't ready** has a dashed `lineStrong` border (dashes and gaps of `space.4`), quiet colours and no tap. It also shows «قريبًا» as its line, as §6 says; A1 shows the name only, but the word tells everyone, not only those who notice the dashes.
11. **ContinueCard** is in §6, but C1 says the القرآن tab has «no continue card», so it is not built. The تلاوة card's «أكمل من الصفحة n» carries reading on.
12. **Composer corners.** §6 says pill. The code uses `xl` (24), half the 48 dp field height: identical to a pill on one line, and a rounded box instead of an oval when the text grows or the text size is large. The placeholder keeps to one line and ends with «…».
13. **GradeBadge.** The dots after the level use `accentSoft`. The name comes first, then the dots, as in B2, B5 and B6.
14. **Sub-question numbers.** The `accentTint` circles are at least 24 and grow with the text, so the number stays inside at 200 %.
15. **The live dot on the `accent` card.** It uses the other theme's `live`: dark `live` on the light theme's navy card (as §6 says), and light `live` on the dark theme's pale card.
16. **SignInPrompt's icon circle** is 56 (`space.40 + space.16`); §6 gives no size (OnboardingStep's is 64).
17. **Checkbox (B8 picker).** The design draws none. The code uses an `iconM` square with `space.4` corners: a 2 dp `lineStrong` border when off, and `accent` with a white check when on (the Switch's colours), inside a 48 dp target.
18. **The search field's options icon** is set apart by a short `line` hairline, as C1 and C4 draw it.
19. **The index row's number** sits in a `surfaceSunk` circle at least `avatar` (32) wide that grows with the text (C1).
20. **DayPicker on a narrow phone.** Seven 48 dp targets need 336 dp; a 320 dp phone has 288. The days wrap to a second line there rather than shrink below 48. On a normal phone they stay in one row.
21. **A multi-line FormField** is at least 72 high, as §6 says; no token holds 72, so the code adds `button` (44) and `chip` (32) less `space.4`.
22. **A disabled button** («السابقة» on the first station, A6) is `surface` with a `lineStrong` border and `textFaint` text, and says «معطّل» to screen readers. §6 asks to avoid disabled states; this is the one the design draws.
23. **The danger button** («ارفض», H2) is the secondary button with `danger` text.
24. **The meta separator** is « ، » with a space on both sides, as the v8 text writes it throughout («مكية ، ٧ آيات»). The formatter now uses it everywhere.
25. **The week strip's «finished» colour** marks a day on which a hizb was completed (the reader records it); any time with the Quran marks a day «started». There are no minute targets. Before any time is counted, COPY.md's empty-state line shows under the strip.
26. **The تلاوة card without a reminder** shows no time: the two sun-based reminders are off by default (ADR 0018), and the time appears once one is on.
27. **The SmartLine at steps 3 and 4** says what it did without the examples in brackets («…بكل صيغها.»): the engine does not yet report which forms or roots matched. The chips carry the counts.
28. **Play on index rows and results** joins with the audio player (Phase 8). Until then the rows end with the chevron, so there is no button that does nothing.
29. **The link to the next step** reads «وسّع البحث» from step 1 to step 2 (the same words with their attached letters), «ابحث بكل الصيغ» to step 3 and «ابحث بالجذر» to step 4.
30. **Owner, 2026-12-03:**
    - **الذكر** starts at the search field: no title or day line. تذكرة is hidden for now and comes back later; its picking (`PickTadhkira`) stays built and tested.
    - **Search results** carry no ref at the top. Under the verse is one line: «السورة ١٢ ، يوسف ، الصفحة ٢٣٧ ، الجزء ١٢».
    - **The ayah's end** is the Mushaf's own mark from the text («۝١٨»), drawn in the Quran font as on the printed page, not «﴿١٨﴾» in the interface font.
    - **Opening search** focuses the field with the keyboard up.
31. **Word spacing in verses outside the Mushaf.** The Quran font's own space is drawn for a justified page and is very narrow in running text, so the words seemed to touch. Verse cards separate words with an en space.
32. **The reader (C2), first version.**
    - Pages are drawn in the bundled Digital Khatt, which follows the Madinah layout line by line (ADR 0013's fallback), until the exact page fonts are downloaded in a later step. The "exact page on its way" note is not shown yet: nothing is downloading.
    - Each page's type is the largest at which every line fits; full lines are justified, centred lines centred.
    - The surah band sits in its line of the page as one framed line, and wraps its details under the name with large text.
    - A jump (search, an index row) lands on the verse, highlighted in `accent`. Only pages the reader turns to move the Mushaf reading's place (docs/specs/screens.md §4).
33. **The ayah sheet (C3), first version.**
    - Tapping any word selects its whole ayah on `selection`, across lines.
    - The sheet shows احفظ / شارك / انسخ. «استمع» (the filled one) and «من هنا» join with the audio player, so no button does nothing meanwhile.
    - احفظ keeps the ayah in the default collection, «المحفوظات», and the tile turns into «محفوظة». Tapping it again takes the ayah out. The add-to sheet with checkmarks comes with the collections screens.
    - شارك and انسخ carry the ayah's words from the text, then «سورة البقرة ، الآية ٣».
    - The confirmation shows at the top while the sheet is open, so it is not hidden behind the sheet.
34. **The exact page fonts in the reader (ADR 0013, 0016), and §3's copy.**
    - The download starts on the first launch, on Wi-Fi, by itself; with onboarding it moves to its end.
    - On mobile data the reader is asked once, as a sheet: «نزّل خط المصحف الدقيق», the size, «نزّل الآن» or «على Wi-Fi فقط». The answer is remembered.
    - While the open page waits for its font, it is drawn in Digital Khatt, and a quiet caption under the page bar reads «يُنزَّل خط المصحف الدقيق ، ١٢٠ من ٦٠٤». It disappears once the page has its font.
    - The basmala and the surah bands stay in the bundled fonts: a page font holds only its own words' glyphs.
35. **The surah band in the reader, like the printed Mushaf's frame.** One line tall. It has a tinted band in a double `accent` frame, with a pointed cartouche on the page's paper in the middle. In the cartouche, «سورة» and the name are written in calligraphy: Quran Foundation's surah-name font, downloaded with the page fonts. Until that font arrives, «سورة المائدة» shows in the Quran font. A ringed medallion sits at each end, «ترتيبها ٥» at the start and «آياتها ١٢٠» at the end, with a small diamond between each medallion and the cartouche. Screen readers hear «سورة المائدة ، ١٢٠ آية ، ترتيبها في المصحف ٥» («مدنية» was said before it until 24 December 2026, when the label left with design v10). It is our own drawing in the tokens, not a copy of anyone's artwork. For the designer to refine.
36. **Exact page fonts on Android are drawn without hinting.** Android's FreeType ran the QPC fonts' hinting programs and mangled some glyphs (page 2's «هُدٗى» and «أُنزِلَ مِنۢ»). Android's TTFs now drop `fpgm`, `prep` and `cvt `. The outlines are then the printed ones, as on iOS.
37. **The reader's page, sizes pass (owner, 2026-12-03).**
    - Every surah's basmala is drawn with 1:1's glyphs in page 1's exact font, which is the printed basmala's calligraphy with the long «بِسۡـــمِ». It spans half the line. Until page 1's font is on the device, it shows in Digital Khatt.
    - Each line sits in an equal share of the page's height, as printed.
    - The page's side margin is `Space.s8`, so the text is larger.
    - The surah name stays inside its cartouche.
    - Words are never clipped, so marks and the basmala's sweep draw in full.
38. **«إعدادات القراءة» (ADR 0023).** Opened from a gear in the reader's top bar, between search and the index (since the bars of Q2, 24 December 2026: from the ⋮ at the bar's end). It is a sheet with three segmented controls (since Q5 was built, 24 December 2026, it is the sheet of "Decided, not asked" above, and «لون الصفحة» changes the page's colours alone):
    - «خط المصحف»: «المطبوع» / «الأرق» / «التجويد». A line under it says what the style is and its size, for example «خط مصحف المدينة كما طُبع ، نحو ١٠٤ م.ب تُنزَّل مرة واحدة».
    - «الهوامش»: «ضيقة» / «عادية».
    - «لون الصفحة»: «كالتطبيق» / «فاتح» / «داكن».
    Every choice applies at once. While a new style downloads, each page switches as it arrives. Back closes any open sheet before the screen; this applies to every `ModalSheet`.
39. **Selecting ayahs in the reader, like Quran.com (owner, 2026-12-03).**
    - A tap selects the whole ayah and lights it as one band per line, from its first word to its last, gaps included (on `selection`).
    - The ayah's sheet opens without a scrim, so the page stays live. Tapping another ayah moves the selection and the sheet, and tapping between words clears it.
    - A long press marks an ayah. The sheet shows it with «اضغط مطولًا على آية أخرى لتحديد ما بينهما». A long press on another ayah, on any page, selects every ayah between the two in Mushaf order.
    - The range's sheet is titled «المائدة ١–٢», or «البقرة ٢٨٦ – آل عمران ٣» across surahs. It has شارك and انسخ, which carry every ayah's words from the text and then «سورة المائدة ، الآيات ١–٢». The confirmation reads «نُسخت الآيات».
    - A sheet takes every touch on it, so nothing falls through to the page.
40. **Listening in the reader (design v8 MushafPlay; ADR 0007, 0024).**
    - The ayah sheet has five actions: «استمع» (filled), «من هنا», احفظ, شارك, انسخ.
    - While a recitation is under way, the mini player sits above the page bar. Its title is «المائدة ، الآية ٢»; it has repeat (off / the ayah / the surah), previous, play/pause, next, and speed (١× → ١٫٢٥× → ١٫٥× → ٠٫٧٥×). Its long-press option stops the recitation until play scope and the sleep timer are designed.
    - The ayah being recited is lit in `accent`, and the reader turns to its page.
    - Until the recitation proxy is deployed, «استمع» says «الاستماع غير متاح بعد».
41. **Selecting ayahs and the ayah bar (owner, 2026-12-04; replaces items 33 and 39).**
    - A tap selects the whole ayah and lights it. A floating bar appears beside it: play (filled), احفظ, شارك, انسخ and «المزيد».
    - The bar sits above the selection, or below it near the page's top. It never covers the selected ayah.
    - Tapping the selected ayah again unselects it and the bar goes. A tap between words, or Back, does the same. (Since 24 December 2026 any tap outside the words does, and with nothing selected it hides or shows the reader's top bar: "Decided, not asked" above.)
    - A long press on another ayah extends the selection from the tapped ayah to it, either direction, on any page.
    - **Play:**
      - with one ayah selected, the recitation plays from it onwards;
      - with several, it plays exactly those and stops after the last.
      - «من هنا» is gone.
    - **«المزيد»** opens the details. For one ayah: its doors and «اسأل عنها في المجتمع». For several: their title.
    - **Save** saves every selected ayah, or removes them all when they're all saved.
42. **Tajweed on dark pages (owner, 2026-12-04).** Tajweed in colour on a dark page uses the font's own dark palette (QPC V4's palette 1: white text, lighter rule colours), not the default palette's black text. Decided, no new token: the colours are the font's.
43. **«تنزيل الخط» in «إعدادات القراءة» (owner, 2026-12-06).** Closing the mobile-data question left no way to download later. (Since Q5 was built, 24 December 2026, all of this is in «التنزيلات», which the sheet's last row opens and the question's last sentence names; the sheet keeps one line of status.)
    - **Status line** under the style:
      - «الصفحات كلها على جهازك»;
      - «يُنزَّل الآن ، ٢٠ من ٦٠٤ صفحة»;
      - «٢٠ من ٦٠٤ صفحة ، يُكمل حين تتصل بشبكة Wi-Fi»;
      - «… ، يُكمل حين يعود الاتصال».
    - **Network choice** «Wi-Fi فقط / أي شبكة», changeable at any time. It is hidden once everything is downloaded.
    - **Closing the question without answering** remembers nothing, and it is asked again next time.
    - **The question's body** adds «ويمكنك تغيير ذلك من إعدادات القراءة».
44. **Design v9, release 1 (`design/v9/`, ADR 0032). Decided (owner and Claude, 2026-12-06):**
    - **Accent:** the yellow «أصفر البيت» (#90, owner).
    - **Verses outside the Mushaf:** Digital Khatt, not KFGQPC HAFS (owner, ADR 0013).
    - **تلاوة اليوم: two hizbs a day, no «كم تقرأ» (owner).**
      - The hizb in progress shows with its ring; when it is finished, the second appears.
      - When both are done, the screen shows «أتممت تلاوة اليوم».
      - Designer: please update T1, the widget and the main page's card.
    - **Matched words in verse cards** use the `searchHighlight` background, never yellow text: v9's rule forbids yellow text on white.
    - **Built screens follow what is built** (#86): Q3, Q5, P2, P3 and the Mushaf style names.
    - **«الموضوعات»** in Q4 and Q8 is hidden until the study room (R4).
    - **Previews in the repository:** three per screen. The board's preview fonts are not committed (their licences are not stated).
45. **The printed page in one size (owner, 2026-12-22: "text size are not" the printed Mushaf's). Decided:**
    - The page's own font has one letter size on every page, set by the printed line's width.
    - No space is added between words: the font carries the printed one. What is left over (about 3 %) is shared between the words, so full lines reach both edges.
    - Pages 1 and 2 keep that size too, so their short lines no longer fill the width.
    - Lines still share the screen's height equally.
46. **One printing, 1405H (owner, 2026-12-22, ADR 0033). Decided:**
    - The «خط المصحف» choice («المطبوع»، «الأرق»، «التجويد») leaves «إعدادات القراءة».
    - «تنزيل الخط» gives the size, «نحو ٥١ م.ب تُنزَّل مرة واحدة», until everything is on the device.
    - The surah's name in the band is sized from the band's height, the same for all 114 names.
    - Pages 1 and 2 have their own frame and letter size: see #47.
    - **Designer:** please take the Mushaf style out of Q5 (reading settings) and H2 (first launch), which then has one step.
47. **The illuminated frame of pages 1 and 2 (owner, 2026-12-22: "Yes I like it"). Decided:**
    - **What it is:** a wide band of lotuses and drops, a narrow band of buds, a blue panel with gold scrolls, the surah's name in a title, and the text in a scalloped oval. No other page has a frame: it would make the text about a quarter smaller.
    - **Whose it is:** our own drawing, made in code (`FrameArt.kt`). The King Fahd Complex's artwork, and other apps', are not copied.
    - **Its colours** (teal, blue, coral, gold; light and dark) are the frame's own (`FrameColors`), not tokens. **Designer:** please add them to the tokens, or adjust them.
    - **Text size:** about 80 % of the other pages', as the print also sets these two pages smaller.
    - **The medallions** «ترتيبها» and «آياتها» are not in the title; a screen reader still reads them with the name.
    - **Screens:** the frame gets taller or shorter with the screen. On a phone on its side it fills the width and is scrolled (#49).
48. **The ayah bar and page turns (owner, 2026-12-22). Decided:** the bar shows only on a page that holds part of the selection. It leaves when the page is turned, comes back with the page, and shows on another page once the selection is extended to it.
49. **The reader on a phone on its side (owner, 2026-12-22: "so it like this, scrollable"). Decided:**
    - The page fills the width, with a 32 dp margin on each side, and is scrolled down. Each line is 1.6 times its letters' height, about as in print. A swipe sideways still turns the page, and the next one starts at its top.
    - The top bar slides away while reading down. It comes back on scrolling up or turning the page. «الصفحة n من ٦٠٤» follows the page's last line. (Since 24 December 2026 the bar hides as it does upright, by design v10's answers, B.6: after 4 seconds and on a page turn, and scrolling does neither.)
    - A jump to a verse, and each ayah of a recitation, scrolls to its first line when that line is out of sight.
    - The same rule covers any screen wider than it is tall, tablets too.
50. **«التنزيلات» (design v9 P3; owner, 2026-12-22; ADR 0034). Decided:**
    - **The page** also has the Mushaf's pages («صفحات المصحف») and the choice of networks, above the recitation.
    - **«نزّل كل القرآن»** is above the surahs, not below all 114 of them. While surahs are on their way it reads «أوقف التنزيل».
    - **A row says** «١٢٠ م.ب», «يُنزَّل ، ٦٠٪», «في الانتظار», «ينتظر Wi-Fi», «ينتظر الاتصال», «ينتظر مساحة كافية», «على جهازك» or «تعذّر التنزيل».
    - **Deleting asks first.** On mobile data, a download says its size and offers «نزّل الآن» or «انتظر Wi-Fi».
    - **The card in القرآن** («استمع دون اتصال») is an invitation (owner, 2026-12-22): it is there only while nothing is downloaded or asked for, and × closes it for good. The way in that always stays is the download button beside the page's title.
    - **While something downloads and the phone's notifications are off for the app,** a row offers «أظهر التنزيل في الإشعارات».
    - **Ways in:** the button beside القرآن's title, a row in «إعدادات القراءة», and «نزّل تلاوة …» in «المزيد» on the selected ayahs. The المصحف wing's tile (W1) comes with the wings.
    - **The question about the page fonts** no longer shows without a connection, or when every page is on the device.
    - **An open sheet hides the ayah bar,** which used to float over it.
51. **Search: simple by default, one button for the rest (owner, 2026-12-22). Decided:**
    - **Simple:** results with every letter, with no pause. Two chips with their counts: «كما كتبتها ٤» and «وما اتصل بها ٥٢» (for several words, «الكلمات معًا»). The links to wider steps are gone.
    - **Quick jumps** («22:21», «بقرة ٤٠», «صفحة ٥٠», «جزء ٢٩», and a number alone, «٢٥٥», for its page) show a row that opens the place, and for one verse, the verse itself. The keyboard's search key opens it. They work in the advanced search too.
    - **«بحث متقدم»** is a button under the field (design v9 Q7's «خيارات»). It opens: صيغ الكلمة (كما كتبتها، كل الصيغ، الجذر), الكلمات (العبارة، كلها، أي منها), أين (كل القرآن، سورة، جزء، حزب), استبعد, and طابق التشكيل. «اعرض ٤٢ آية» counts as you choose. «البحث البسيط» leaves it.
    - **Q7's «بحث ذكي» switch is not used:** the button itself says which search is on.
    - **More results** load by themselves while scrolling; «اعرض المزيد» is gone.
    - **The advanced search as it is used (owner, 2026-12-22: "not functional… press OK, keyboard still visible"). Decided:**
        - **The keyboard's search key** closes the keyboard and the choices, and shows the results, from the main field and from «استبعد». Reading on (dragging the results) puts the keyboard away too, and «امسح» goes back to typing.
        - **Typing closes the choices,** since live results are under the field. «اعرض ٤٢ آية» stays in sight under the open choices, on every phone and text size.
        - **«لم نجد» is said only when typing rests,** never about a word that is not finished.
        - **No dead end:** when the choices find nothing, the screen offers what would find something, each a single change with its count: the nearest spelling, «دون مطابقة التشكيل», «دون الاستبعاد», «في كل القرآن», «الكلمات متفرقة في الآية», «أي من الكلمات», «بكل صيغ الكلمة», «بالجذر»; and when no single change helps, «دون أي شرط».
        - **Every condition in force is written** under «بحث متقدم» («الجذر ، سورة البقرة ، دون: الناس»), and the results of «الجذر» name the root they used («الجذر: ص ب ر»).
        - **What the choices mean** changed with it: docs/specs/search-rules.md §6. A switch's whole row turns it.
52. **Opening القرآن (owner, 2026-12-22: "slow why?"). Decided:** its data and the search's index are prepared after the first screen is drawn, and long lists build only the rows on screen (`CardRow`).
