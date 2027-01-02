# Screens: قُرآن: the index, the search, the downloads

Part of [the screens' page](../screens.md), which lists every part and where it is. Each screen's decisions are written here when it is built; the board draws it, and these are the decisions on top of the board.

### The index, سورة and الجزء (Q1, Q1b)

Built 24 December 2026, as the board draws it. These are the decisions on top of the board.

- **قُرآن opens here.** The top bar has back, «قُرآن» and ⋮. Under it are the search field, the tabs, and the list of the chosen tab.
- **The field is a way in, not a field:** a tap opens the search with the keyboard up. Its words are the search's own, «ابحث ، أو اكتب سورة وآية», on one line, cut with «…» where the screen is too narrow for them.
- **The tabs are the ones whose lists exist:** «سورة», «الجزء», and since 25 December 2026 «المرجعيات» ("«المرجعيات»" below). The chosen tab has the line under it; a screen reader hears which one is chosen. Each list keeps the place it was scrolled to while another one shows.
- **«سورة»** lists the 114 surahs in order, with a band where each juz starts: over the surah a juz opens with, and after the surah a juz starts inside (so «الجزء ٢» and «الجزء ٣» follow البقرة). A band says the juz and its first page. It is a heading, not a button: a juz is opened from its own tab, by the first row under its band.
- **A row** has the surah's number in a circle, its name, its number of ayahs, and its first page at the end. The whole row is one button and opens the Mushaf at that page. There is no «مكية» or «مدنية», no arrow and no play button.
- **«الجزء»** lists the thirty juz, each under its own band (the juz and its first page), with its two hizbs in quarters: eight rows. A row has a pie, where the quarter begins, and its first page; it opens the Mushaf at that page. Where a hizb starts the pie is a whole circle with the hizb's number; then a quarter, a half and three quarters, filled clockwise from the top. The lists «الأجزاء» and «الأحزاب» of the old index are this one list.
- **A quarter says where it begins by reference,** «الأنفال ، الآية ٤١», in the app's font. The board draws the quarter's opening words, cut with «…»; a verse is never cut, so they are not shown.
- **A screen reader hears a quarter as** «ربع الحزب ١٩ ، الأنفال ، الآية ٦١ ، الصفحة ١٨٤»: the pie is a drawing, so its words are said in its place («الحزب ١٩», «ربع الحزب ١٩», «نصف الحزب ١٩», «ثلاثة أرباع الحزب ١٩»).
- **The name is written as the Mushaf writes it,** in the font of the reader's surah band, once that font is on the device; until then it is in the app's own font, on the same line, so nothing moves when the font comes. The font is read once, behind the app's first screen, so the index's first frame already has it. A screen reader is always given the name's letters.
- **A screen reader hears a row as** «الفاتحة ، ٧ آيات ، الصفحة ١». The number in the circle is not read; the name says which surah it is.
- **The ⋮ menu** is a sheet with one list, as the board draws a menu (L4e). It holds what exists: «التنزيلات», and since 26 December 2026 «عرض الآيات وأسماء السور», which opens the page of that setting, the same page الإعدادات opens ([account.md](account.md)): how surah names and verses in lists are drawn is قُرآن's own setting, so its way in is here too. Back from it is the index. «إعدادات القراءة» belongs to the reader, which is another part of the app: it is reached from the reader's ⋮ only («إعدادات القراءة», above). The download button beside the title and the card «استمع دون اتصال» are gone.
- **While the index loads** the screen shows grey blocks in the shape of a band and its rows, but only once the wait has lasted 400 ms: the index is made ready behind the app's first screen, so they are rarely seen. They stand still.
- **If the index cannot be read** the list says «تعذّر فتح الفهرس.» with «أعد المحاولة». The index comes from the app's own data, so it has no empty form and never speaks of a connection.
- **On a phone on its side** (under 480 dp of height) the top bar stays; the field leads the list and scrolls away with it; the tabs stop under the top bar. Upright and on a tablet the top bar, the field and the tabs all stay and the list scrolls under them.
- **At large text** nothing is cut: a name wraps and its row grows, a tab's words wrap inside their part. A name in calligraphy is one shape and cannot wrap: where it is wider than its room it is drawn smaller, whole.
- **Counted** (the tracking plan): the tab a person chooses, `index_tab`, once per choice; and an index that cannot be read, `screen_state`, once per visit. Nothing about which surah is opened.

### The search before typing, and a typed place (Q6c, Q6b)

Built 24 December 2026, in v10's look. How a text is searched, and which texts are places, is as before ([search-rules.md](../search-rules.md), §8); this is what the screen draws before anything is typed and for a place.

- **Before anything is typed** the screen shows the person's recent searches under the line «آخر ما بحثت عنه»: the newest first, twenty at most, as slim rows that run from one side of the screen to the other.
  - **A tap on a row** searches for its words again, and they lead the list from then on.
  - **× at a row's end takes that one search out of the list,** at once and without a question. The others keep their order. A screen reader hears «امسح الصبر والصلاة».
  - **«امسح» at the line's end** takes them all.
  - **With none kept, nothing is drawn under the field:** no line and no words in their place. The field's own words invite.
  - They are kept on the phone only.
- **«افتح سريعًا» and its chips are not drawn.** The board's six are example data, and the app has no list of its own to fill them with: it does not keep what a person reads (brief, §5). See [design-requests.md](../../design-requests.md), "Decided, not asked".
- **«بحث متقدم» ends the screen's first line,** under the field, before typing as after: see "The results of a search" below.
- **A text that is a place** shows one slim row that opens it. The keyboard's search key opens it too, except a surah's name, which may also be a word.
  - **Its words:** «افتح الرحمن ٥٢», «افتح البقرة ٢١٩–٢٢٠», «افتح سورة الرحمن», «افتح الصفحة ٢٥٥», «افتح الجزء ٢٩», «افتح الحزب ٥٧».
  - **At its end, where the place is,** as the index has it: an ayah says «الآية ٥٢ من ٧٨»; a run of ayahs, «الآيات ٢١٩–٢٢٠ من ٢٨٦»; a surah, a juz and a hizb say the page they open at, «الصفحة ٥٣١». A page has said its number, and says nothing more. From 150% text this goes under the row's words, in line with them.
  - **«اكتب سورة وآية لتفتحها مباشرة.»** stands under the row while the place is all the text finds. Over results (a surah's name that is also a word of the Quran) it is not shown.
  - **The ayah is not drawn under its row,** as the board does not draw it: the row opens its page with the ayah lit. Before v10 a typed ayah was also shown in a card.
  - **A number alone is a page** (search-rules, §8), where the board's caption says "that page or juz".
- **Other states.** The recent searches are read from the phone, so there is nothing to wait for and nothing that can fail on the screen; a kept search that can no longer be read is left out. Nothing here needs a connection. If the index cannot be read, a place's row says its words alone.
- **Shapes.** The page is in the column of 560 like every page and has no short form: it scrolls under its field.
- **Counted:** with the results, below.

**Not built yet**

- **The quick chips,** until the app has a true list for them.

### The results of a search (Q6, Q6r, the results of Q7)

Built 24 December 2026. What a search finds, in what order and how it is counted are the rules' ([search-rules.md](../search-rules.md)) and did not change; this is how the results are drawn. The owner's change of that day is ADR [0050](../../adr/0050-search-results-in-three-forms.md).

- **The first line,** under the field, says what was found, once: «٥٧ موضعًا في ٥٦ آية» for one word, «٤٢ آية» otherwise. «بحث متقدم» ends it, and stays there whatever is typed. From large text the chip goes under the count.
- **The readings as chips** (2 January 2027, [ADR 0075](../../adr/0075-the-simple-search-shows-what-is-attached-first.md)), each with its count, from the narrowest: «كما كتبتها», «وما اتصل بها», and for several words «الكلمات معًا». **«وما اتصل بها» is the one a search opens on.** A reading that would show the same ayahs as the one before it has no chip, and one reading alone has none. Where no ayah has the words in a row, «أقرب عبارة» and «الكلمات معًا» ([ADR 0071](../../adr/0071-the-simple-search-looks-for-the-phrase-first.md)). One is pressed to see its ayahs, and for one word the first line then says its places too. Where the nearest phrase is what is shown, a line says so: «لم نجد العبارة كما كتبتها، فعرضنا أقرب الآيات إليها.».
- **A recent search that is pressed** stands in the field with the cursor after its last letter.
- **«ادرس هذه الكلمة»** stands under the first line for one word typed, where the study is open: a row for each form the letters may be, three at most, each with its places ([study.md](study.md)).
- **Each result is a flat row** from one side of the screen to the other, with a hairline under it and no card: the whole verse, then one short line that says where it is, «السورة ٢ ، البقرة ١٥٣ ، الصفحة ٢٣». A tap opens the Mushaf at that ayah, lit, as before.
- **A result that is opened puts the keyboard away at once,** and Back returns to the results where they were left, with no keyboard: they are what a person comes back for. A press in the field goes on writing ([shell.md](shell.md), "The keyboard").
- **The verse is whole in every row,** however long (البقرة ٢٨٢ is taller than the screen), from the verse data, never typed and never cut. The words the search matched are lit: in the light look a band behind the whole word, in the dark look the word itself in the accent. A phrase is one band.
- **A row shows its verse in the form chosen in الإعدادات, «عرض الآيات وأسماء السور»:**
  1. **«رسم المصحف»,** the form the app starts with: each word as its page prints it, in the page's own font; the end mark stays with the last word. While a page's font is not on the phone, Digital Khatt draws the verse by the same rules, and the page's own takes its place the moment it arrives.
  2. **«نص مشكول»:** the verse's ordinary text (Tanzil's simple text, as the app holds it), its vowel marks and its pause marks too.
  3. **«نص بلا تشكيل»:** the same text with its marks hidden. Only marks are hidden; no letter changes ([testing/search.md](../../testing/search.md), "Drawing").
  - Neither text form shows the basmala that the text's file writes before a surah's first ayah: it is not of that ayah.
  - The two text forms are in the app's own text font and follow the text size; the printed shape is three quarters of the page's letter and stops growing at 150%.
- **A screen reader** hears a row once: where it is, then the verse's own words with their marks, in every form.
- **Under the last result** stands «تتابع النتائج بترتيب المصحف». The list loads twenty results at a time as it is read.
- **The setting** is a group of its own in الإعدادات, «عرض الآيات وأسماء السور», with the three choices as rows, the chosen one checked, and one line under them: «كيف تُعرض أسماء السور، والآيات في نتائج البحث وفي القوائم. صفحة المصحف تبقى كما طُبعت.». It is kept on the phone, and a search that is open changes its form at once.
  - **It is one setting for all Quran text outside the page** (the owner, 24 December 2026): the search's results; a collection's verses, a root's places and similar verses when they are built; and a surah's name.
  - **A surah's name follows it in the index:** in «رسم المصحف» in the Mushaf's hand, as before; in the two text forms in ordinary letters, in the app's own font. A screen reader hears the same name. The app's theme carries the choice, so the index's screen was not changed. The band at a surah's head on the Mushaf's page is the page, and stays as printed.
  - **Elsewhere a surah is named in ordinary letters in every form** (the search's rows and places, «التنزيلات», the player's bar, the reader's bars), as before. Whether those are drawn in the Mushaf's hand in «رسم المصحف» is put to the owner ([design-requests.md](../../design-requests.md)).
- **Asking for a result's font does not disturb the reader's.** The page a person is reading keeps the front of the download; a result's font comes when the download reaches its page.
- **The advanced search** draws its results the same way. While it is in use, its conditions and «البحث البسيط» stand under the first line.
- **Other states.** Before the first results: nothing is drawn under the first line (the search answers in milliseconds). Nothing found: as before. Nothing here needs a connection.
- **A search that could not be run** (25 December 2026, [errors.md](../errors.md), version 1) says three things, in the shape of the board's U5: «تعذّر البحث.» (without «الآن», which promised that waiting helps); then the cause's own line from the app's one set of failure words, which today is «حدث خلل لم نتوقعه.»; then «أعد المحاولة», which searches again. When trying again fails once more the second line adds «إن تكرّر ، أغلق البيت وافتحه من جديد.». Work of the page that throws what nothing caught is said the same way, and does not close the app. «حاول مجددًا» is no longer said anywhere.
- **Shapes.** In the column of 560 like every page; a verse is sized by the column's width.
- **Counted** (tracking plan, "When a search is counted"): `search` once for a query the person is done with, `search_open_result` for each result opened, `search_option` with an advanced search, and the screen's `screen_state` when a search cannot be run. A result opened is never counted without its search. Never the words, the verse, the surah or the page. `setting_change` when the form is changed.

**Not built yet**

- **The search without its two chips, and what it offers when nothing is found (E2).** «كما كتبتها» and «وما اتصل بها» stay until then.
- **The advanced search on its own page (Q7)** in a version for everyone: where the study is open it is built, and the chip opens it ([study.md](study.md)).

### «التنزيلات» (Q10, Q10b)

Built 24 December 2026, in v10's look. What downloads, and how, is as before (ADR 0034); this is the page.

- **«صفحات المصحف»**, one list of two rows.
  - **«٦٠٤ صفحات»** says where the pages are: «الصفحات كلها على جهازك ، ٥١ م.ب» with a check; «يُنزَّل ، ١٢٠ من ٦٠٤» with a bar; «ينتظر Wi-Fi ، ١٢٠ من ٦٠٤» or «ينتظر الاتصال ، ١٢٠ من ٦٠٤» with a button that asks for them now. The size is the app's own number, not the board's example. Until the phone has said how many pages it holds, the row turns a ring.
  - **«التنزيل عبر»**, «Wi-Fi فقط» or «أي شبكة»: the app's one choice of networks, for the pages and the recitation. It stands at the row's end where it fits beside its name, and under the name, as wide as the row, where it does not (large text, a narrow phone).
- **«التلاوة»**, of one reciter at a time ([ADR 0076](../../adr/0076-more-reciters-each-with-a-table-of-times-and-our-own-copy.md)). Until version 0.44.1 «علي جابر» stood at the head's end.
  - **«القارئ»** is the first row of its list, with the reciter's name under it. It opens the sheet of reciters that the reader's settings open ([the reader](reader.md), "The three listening rows"), and it is the same choice: who is heard, and whose surahs the page shows, sizes and all. What is downloaded of another reciter stays on the phone and is there when they are chosen again.
  - **What was asked for of one reciter goes on when another is chosen.** One file comes at a time: the surahs of the second wait with «في الانتظار» until the first's are here.
  - **«المساحة المستخدمة»** says how much of the recitation is on the phone and how much all of it is, «٨٨ م.ب من ١٫٤ غ.ب», with a bar of the same share.
  - **When the phone is full,** a row under it says «لا توجد مساحة كافية على جهازك» and «احذف سورة أو أفرغ مساحة ، ثم نزّل من جديد.», and each waiting surah says «ينتظر مساحة كافية».
  - **«أظهر التنزيل في الإشعارات»** is a row in the same list while something is asked for and the phone's notifications are off for the app.
  - **«نزّل كل القرآن»** asks for every surah that is not here. While surahs are asked for it is «أوقف التنزيل», which takes them all out of the queue. Once every surah is here there is no button.
  - **A row for each surah** says one of the board's eight things and has one thing to do: its size, with the button that asks for it; «يُنزَّل ، ٦٠٪», with a bar and × ; «في الانتظار», «ينتظر Wi-Fi», «ينتظر الاتصال» or «ينتظر مساحة كافية», with × ; «على جهازك», with the bin; «تعذّر التنزيل», with the button that asks again. A ninth is ours (31 December 2026): a file that did not play says «ملف التلاوة على هاتفك تالف ، احذفه ونزّله من جديد.», with the bin ([listening](listening.md), "A sound that fails"). The downloader does not say why a surah failed, so the row does not either.
- **Deleting asks first:** «حذف تلاوة البقرة», how much leaves the phone, «احذف» and «أبقِها».
- **On mobile data, asking for something that only Wi-Fi may bring opens one sheet.** What was asked for is in the queue already, waiting for Wi-Fi.
  - **For the pages it is the sheet of Q10b,** word for word: «نزّل صفحات المصحف», «نحو ٥١ م.ب تُنزَّل مرة واحدة ، لترى الصفحة كما طُبعت. ويمكنك تغيير ذلك من التنزيلات.»
  - **For the recitation** it says «أنت على بيانات الهاتف» and the size of what was asked for.
  - **«نزّل الآن»** allows every network from then on; **«على Wi-Fi فقط»** keeps to Wi-Fi. They are the two choices of «التنزيل عبر».
  - **Closing the sheet without an answer remembers nothing,** as Q10b says: the choice stays as it was, and the reader's own first question is still to come.
- **Other states.** While the list of surahs is read from the phone, nothing is drawn under the recitation's first list; if it cannot be read, the page says «تعذّر عرض السور.», then the cause's own line from the app's one set of failure words (today «حدث خلل لم نتوقعه.», and «إن تكرّر ، أغلق البيت وافتحه من جديد.» after it once trying again has failed), with «أعد المحاولة» ([errors.md](../errors.md), version 1). Work of the page that throws what nothing caught is said the same way and does not close the app; «أعد المحاولة» then starts the whole page anew, the list and what it follows. The page never speaks of being offline apart from what a row waits for: nothing on it needs a connection to be shown.
- **Shapes.** The page is in the column of 560 like every page and has no short form: it scrolls under its top bar. It is pictured on a phone on its side and on a tablet.
- **Counted** (tracking plan, `download`): what is asked for here and what is stopped here. How a download ends is not counted yet.

**Not built yet**

- **The line of progress under the reader's top bar** (Q10b), and the reader's own sheet in the board's words: they are the reader's, and come with its bars.
- ~~**The two ways in of the design,** the ⋮ menu of the index and the row in reading settings with its status line.~~ Both are built: the index's menu, and the row of «إعدادات القراءة» with its line.
- **Grey blocks while the list is read** (design answers, point 24) come when the component exists.
