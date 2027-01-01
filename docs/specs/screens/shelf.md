# Screens: The shelf and notes

Part of [the screens' page](../screens.md), which lists every part and where it is. Each screen's decisions are written here when it is built; the board draws it, and these are the decisions on top of the board.

### Studies: what a collection is since 1 January 2027 (Q1c)

**A collection is a study** ([ADR 0069](../../adr/0069-the-study-of-a-word-and-a-collection-is-a-study.md)). Everything kept in one is where it was; it is called «دراسة», and where the study is open it also holds words. Where this section and the ones below differ, this one is right: read «دراسة» where they write «مجموعة», in every title, question and line («دراساتي», «دراسة جديدة», «احذف الدراسة»).

- **A card** says what the study holds and the day it was last worked on: «كلمتان ، ١٢ آية», «اليوم». The last worked on comes first. An ayah, a word or a name changed is work, and so is a step of a walk.
- **One study opened** has two parts, «الكلمات» and «الآيات». It opens on «الكلمات», and on «الآيات» while it has ayahs and no word.
  - **«تابع من حيث توقفت»** stands over the words while a walk was begun and not finished: the word, «الموضع ١٢ من ٨٣», and «تابع».
  - **A word's row** says its places and where its walk stopped: «٨٣ موضعًا ، توقفت عند ١٢», or «بلغت آخرها». A press goes on with the walk; a word with one place opens its page.
  - **«أضف كلمة»** opens the search. With no word yet, «أضف كلمة لتبدأ.» stands over it.
  - **«الآيات»** is the list it was.
- **Where the study is closed** (a version for everyone) a study has no parts: it is its ayahs alone. A word kept on an early version stays kept, and is not shown.
- **A search kept in a study** is a row among its words, with the sliders. A card and a study's head count searches apart: «كلمة واحدة ، بحث واحد ، ١٢ آية».
- **«أدوات الدراسة»** (Q1c) stands after the studies, and under the words of an empty shelf too, where the study is open. It has three rows: «بحث متقدم», «قارن كلمتين» and «الآيات المتشابهة» ([study.md](study.md)).

**Since 2 January 2027 a study is arranged, and concluded in** (Q9 to Q9e; [ADR 0073](../../adr/0073-a-persons-findings-keep-every-wording-and-the-study-has-a-lock.md)). Where this differs from the lines above, this is right.

- **Three parts:** «الكلمات», «الآيات» and «الخلاصات». A card and a study's head count the findings too: «٤ خلاصات».
- **A new study from the shelf (Q9e)** asks for its name and, if the person likes, its question: «سؤالها ، إن شئت». «ابدأ» makes it and opens it. «تبقى على هاتفك ، لك وحدك.» stands under the fields. Made from an ayah's sheet, a study asks for its name alone.
- **The question** stands over the words, with «غيّر سؤال الدراسة». A study without one draws nothing there; «سؤال الدراسة» in the page's ⋮ writes it. An emptied question is none. 500 letters at most.
- **A word's ⋮** moves it up or down, or takes it out, which asks first: «تخرج الكلمة من هذه الدراسة ، ومعها الموضع الذي توقفت عنده.»
- **Sections (Q9b)** are of the ayahs. «قسم» adds one; a section's ⋮ renames or deletes it. Deleting one asks, and leaves its ayahs in the study. An ayah may stand in several, and is listed under each; those in none stand under «بلا قسم», last. Moving an ayah up or down keeps it inside the section it is moved in.
  - **«انقل إلى قسم»** in an ayah's ⋮ shows the sections as chips. With no section yet it asks for the first one's name.
  - **A name** is 40 letters at most, and no two sections of one study share one: «في الدراسة قسم بهذا الاسم.»
- **«دراسات متصلة»** (ties) is the last thing under the words: a chip for each study this one is tied to, which opens it, and «دراسة» with a plus. That opens «اربط بدراسة», the person's other studies; a tied one has «فكّ الربط». A tie holds from both sides. With no other study the part is not drawn.
- **«صدّر نصًّا»** in the page's ⋮ gives the study to the phone's own sheet as plain text: its name and question; each finding with the ayahs it rests on; the ayahs under their sections. Every ayah is whole, in its brackets, with its place. Notes are not in it: they are of an ayah, not of a study.
- **«احذف الدراسة»** says what goes: «تُحذف هذه الدراسة وأقسامها وخلاصاتها من جهازك ولا تعود. ملاحظاتك وعلاماتك تبقى كما هي.»

**«الخلاصات» (Q9c)** are cards, the last changed first: the words, how many ayahs it rests on, and «عُدّلت مرتين». «خلاصة جديدة» opens the page of a new one.

**A finding's page (Q9d):**

- **The field** is kept as it is typed, 2,000 letters at most. Under it, the day it was written and the day it was changed.
- **«تستند إلى»:** its ayahs, each whole and always in the printed shape. A press on a word means that word: it is lit, and a second press puts it out. «اختر الكلمة المقصودة» in the ayah's ⋮ does the same from a list, for whoever does not see the page. «أزل من الخلاصة» takes the ayah out.
- **«أضف آية من الدراسة»** opens the study's ayahs: a press chooses one, and a press on a chosen one lets it go. The ayahs stand in the order they were added.
- **«الصيغ السابقة»** opens in place, the newest first, each with its day and «أعد هذه الصيغة». One visit to the page is one wording.
- **⋮** has «انسخ», the words with their ayahs, and «احذف الخلاصة», which asks.
- **Left with neither words nor ayahs,** it is not kept.

**While «دراسة» is closed for the person** (Q8L), all of this stays open and only the words are locked ([study.md](study.md), "The lock").

### «المرجعيات»: the shelf's tab, and one collection opened (Q1c, Q9, E1)

Built 25 December 2026 (stage 3, versions 3 and 4 of [its map](../stage-3-map.md)). The board draws the tab (Q1c) and the empty shelf (E1); it draws no page for one collection, so that page is ours. Notes joined the same day ("Notes", below). These are the decisions on top of the board; the ones the documents left open are logged in [design-requests.md](../../design-requests.md), "Decided, not asked".

- **The shelf is the index's third tab,** «المرجعيات». Its list is `:feature:shelf`'s and the index is `:feature:quran`'s; a feature never depends on another, so the app's shell hands the shelf's list to the index ([modules.md](../../architecture/modules.md)).
  - **Nothing of the shelf is made, read or drawn until its tab is chosen,** so the index opens exactly as it did. Once chosen, it is followed live: a bookmark set in the reader is on the shelf when the person comes back.
  - The index's head, field and tabs stay the index's. On a phone on its side the shelf's lines scroll under the tabs like the other two lists.
- **What it lists, in this order:**
  1. **«مجموعاتي للدراسة»,** with «جديدة» and its plus at the heading's end. The collections the person named are cards, two to a line: the collection's icon, its name, how many ayahs it holds («١٢ آية»). The last made comes first. «العلامات» is not one of them.
  2. **«علاماتي»,** the bookmarks, as one list: a bookmark icon, the reference, «الصفحة ٢٣ ، اليوم», an arrow. The last kept comes first.
  3. **«ملاحظاتي»,** the notes, as one list ("Notes", below).
- **A card opens that collection's page. A bookmark's row opens the Mushaf at its ayah,** lit, as a result of the search does.
- **Ayahs kept together are one row.** A bookmark is kept ayah by ayah, and nothing remembers that five were kept with one press. So it is read from what is kept: ayahs are one row, «الملك ١ إلى ٥» as the board writes it, when they follow each other in one surah with none missing and were all kept within two seconds of each other, which is what selecting several and pressing «علامة» does.
  - Ayahs kept one by one, some time apart, are a row each, also when they follow each other.
  - A run does not go past its surah's end: the ayahs of the next surah are a row of their own.
  - A bookmark taken off in the middle of a run leaves two rows.
  - The row opens at its first ayah, says the page of its first ayah, and the day its last ayah was kept.
- **A bookmark's day** is «اليوم», «أمس», then the weekday alone for two to six days ago («الجمعة»), then the day and its month («٣ أكتوبر»), with the year once that is more than half a year ago («٢٣ ديسمبر ٢٠٢٥»). A day is the calendar's, on the phone's own clock. A study's card says its day the same way.
- **What is on the board and not drawn,** each because its place does not exist yet (a control whose place does not exist is not drawn):
  - **The chips** «الكل», «العلامات», «المجموعات», «الملاحظات». Only «الكل» is drawn as chosen and no document says what the others show; nothing is drawn until there is a true set of filters.
  - **The rows of «ادرس»:** «البحث المتقدّم» and «الآيات المتشابهة», which are «أدوات الدراسة» since 1 January 2027 (above). Its third row, «ملاحظاتي», led to a page of the notes: the notes are on the shelf itself, as its third part.
  - **«الكل» beside «علاماتي».** The tab lists every bookmark itself.
  - **The count of notes on a card** («٣ ملاحظات»).
  - **Q9's list of the collections as rows, under the head «مجموعاتي»,** with its line «على هذا الجهاز ، بلا تسجيل دخول.»: nothing on Q1c leads to it. It waits for a way to it; the cards are the collections until then.
- **The empty shelf (E1)** is the tab's content while there is no bookmark, no collection and no note: «لا شيء هنا بعد», «علّم آية أو اكتب ملاحظة ، فتجدها هنا.», the board's whole sentence since a note can be written, and «افتح المصحف», which opens the Mushaf where the reading was left, or on its first page.
- **A part with nothing in it while another has** keeps its heading, with one line under it in place of its list: «اجمع آيات تدرسها في مجموعة ، فتجدها هنا.» under «مجموعاتي للدراسة», whose «جديدة» is the way; «علّم آية في المصحف ، فتجدها هنا.» under «علاماتي»; «اكتب ملاحظة على آية في المصحف ، فتجدها هنا.» under «ملاحظاتي».
- **«جديدة» asks for a name** in the same sheet as «مجموعة جديدة» in the reader, with the same rules ("The ayah bar, «علامة» and «أضف إلى مجموعة»" below): «اسم المجموعة», at most 40 characters, no two collections with one name, «أضف». The collection is made empty and its card comes first. Leaving the sheet makes nothing.
- **One collection opened** is a page of its own, over the index; Back returns to the shelf.
  - **The top bar** has back, the collection's name with how many ayahs it holds under it, and ⋮.
  - **Its ayahs are a list of verses** (ADR 0050): each whole, never cut, in the form chosen in الإعدادات, «عرض الآيات وأسماء السور», with one line under it that says where it is, «السورة ١ ، الفاتحة ٢ ، الصفحة ١», drawn as a result of the search is drawn, with nothing lit. In «رسم المصحف» the verse is at 0.85 of the page's letter, the size the design gives a collection's ayah (Q9r), where a result of the search is at 0.75. They keep the person's own order. A tap opens the Mushaf at the ayah.
  - **An ayah that has a note of its own** shows the note's first line under the line that says where it is ("Notes", below).
  - **The ⋮ at the end of an ayah's line** opens its menu: «ملاحظة», which opens the ayah's note; «حرّك لأعلى» unless it is the first, «حرّك لأسفل» unless it is the last; and «أزل من المجموعة». A move is one place. There is no pulling a row by a handle: the design's icons have no handle, and a menu works the same for a finger and a screen reader.
  - **The page's ⋮** has «أعد التسمية» and «احذف المجموعة». Both menus are words alone: the design's icons have none for renaming, so no row of these menus has one.
  - **«أعد التسمية»** opens the name's sheet with the name it has, and «احفظ». The rules are a new name's; the collection's own name is not "taken".
  - **«احذف المجموعة» asks first,** in a sheet: «حذف «آيات الصبر»», «تُحذف هذه المجموعة من جهازك ولا تعود. علاماتك تبقى كما هي.», «احذف» over «أبقِها». Deleted, its page closes and the shelf is there without it.
  - **«أزل من المجموعة» asks first:** «إزالة الفاتحة ٥ من المجموعة», «تخرج الآية من هذه المجموعة وحدها. علامتها ومجموعاتها الأخرى تبقى كما هي.», «أزل» over «أبقِها».
  - **Neither takes a bookmark off:** a bookmark and a collection are apart.
  - **A collection with no ayah** says «لا شيء هنا بعد», «أضف إليها آيات من المصحف ، فتجدها هنا.» and «افتح المصحف». It is still a collection: its ⋮ is there.
  - **A collection that is no longer there** (deleted, then the page restored after the app was killed) closes its page, and «هذه المجموعة لم تعد موجودة.» stands for a moment over the page it returns to.
- **Other states.** Everything here is on the phone, so nothing speaks of a connection or an account.
  - **While the shelf or a collection is read,** grey blocks in the shape of what is coming, only once the wait has lasted 400 ms. They are rarely seen.
  - **If the shelf cannot be read** the tab says «تعذّر فتح المرجعيات.», the cause's own line, and «أعد المحاولة»; a collection, «تعذّر فتح المجموعة.».
  - **A collection that cannot be read says why** (25 December 2026, [errors.md](../errors.md), version 1): under «تعذّر فتح المجموعة.» stands the cause's own line from the app's one set of failure words, today «حدث خلل لم نتوقعه.», and «إن تكرّر ، أغلق البيت وافتحه من جديد.» after it once trying again has failed; then «أعد المحاولة». Work of the page that throws what nothing caught (an ayah that cannot be moved, a name that cannot be kept) is said the same way and does not close the app. Telling a person's own data that does not read from the Quran's, and keeping the sheet with what was typed, are version 6's. The shelf's tab gains its second line with the same version.
  - **What cannot be kept** (31 December 2026, [errors.md](../errors.md), version 6). A new collection and a new name stay in their sheet, with what was typed, and the line under the field says why: on a full phone «تعذّر الحفظ. لا مساحة كافية على هاتفك. أفرغ مساحة ، ثم أعد المحاولة.» The next letter typed takes it away; the button tries again. A move, an ayah taken out and a collection deleted leave the page as it was, and the shell says the cause over it. The sheet of the reader's «مجموعة جديدة» does the same.
- **Shapes.** In the column of 560 like every page. From large text (150%) the cards stand one over the other; a long name wraps and its card grows. A collection's name in the top bar is one line, cut with «…» where it is too long for it, as every top bar's title is; the name is whole in the question that deletes it and in the sheet that renames it.
- **A screen reader** hears a bookmark as «البقرة ١٥٣ ، الصفحة ٢٣ ، اليوم» and a card as its name and its count, each one button; an ayah of a collection as where it is and then the verse's own words with their marks, whichever form is drawn; its ⋮ as «خيارات الفاتحة ٢», a button of its own; the page's ⋮ as «خيارات المجموعة».
- **The dock** shows under the shelf and under a collection's page: they are قُرآن's pages (ADR 0051).
- **Counted** (tracking plan, Q2, Q6, Q13): the tab chosen (`index_tab` `shelf`), a bookmark, a collection or a note opened from the shelf (`shelf_open_item`), a collection made there (`collection_create`), the collection's page as a screen (`collection`), and the dead ends, each once in a visit (`screen_state`): a shelf that cannot be read and one with nothing on it (`shelf`), a collection that cannot be read and one that shows with no ayah in it (`collection`). A visit of the shelf lasts until the index is closed; another tab chosen, or a bookmark or a collection opened, and back, is the same visit. Never which ayah or surah, and never a collection's name. Renaming, deleting, moving and taking out are not counted: no question of the plan asks for them.

### Notes (Q3b's «ملاحظة», Q1c's «ملاحظاتي», E1)

Built 25 December 2026 (stage 3, version 5 of [its map](../stage-3-map.md)). The owner, asked whether a note belongs to an ayah or to an ayah inside a collection: "I don't know you decide. I will use and see if it's useful." So the shape is engineering's, kept simple, and to be judged by use. The board draws the row «ملاحظة» of «المزيد» and the row «ملاحظاتي»; it draws no page to write one on. What was decided is logged in [design-requests.md](../../design-requests.md), "Decided, not asked".

- **A note belongs to an ayah, or to a run of ayahs that follow each other in one surah.** Not to a collection, and it is not a bookmark.
  - **One note for a place.** «ملاحظة» on an ayah, or on the same run, that has a note opens that note to go on writing.
  - **An ayah inside a noted run is a place of its own,** with its own note or none. So seven notes can stand on five ayahs.
  - **Ayahs of two surahs have no note.** A selection across a surah's end has no «المزيد».
  - A note stays when its ayah leaves a collection, when a collection is deleted, and when a bookmark is taken off.
- **Plain text, up to 2,000 characters,** counted as a collection's name is. No formatting, no links.
  - It is kept without the empty lines at its two ends, and otherwise as typed.
  - **A note in which nothing shows is no note:** a field emptied deletes it.
  - A note is not shared or exported.
- **«المزيد» (Q3b)** is a sheet titled with the selection's place, «البقرة ١٥٢», or «الملك ١ إلى ٥» for a run, over one list.
  - **Its row is «ملاحظة»,** with the pen and an arrow. Under its name: «اكتب ملاحظة على هذه الآية» (for a run, «اكتب ملاحظة على هذه الآيات») while the place has no note; once it has, the note's first line, on one line, cut with «…».
  - A press closes the sheet and opens the note's page over the reader. The ayahs stay selected, so Back returns to them.
  - **«ادرس» is not drawn:** its place does not exist.
  - **What left the sheet:** علامة، شارك and انسخ, which the ayah bar has; and «نزّل تلاوة …», since a surah's recitation is asked for in «التنزيلات», which the index's ⋮ and «إعدادات القراءة» open.
- **The note's page** is a page of its own, not a sheet: a keyboard and a long text need the room.
  - **The top bar:** back; the place, «البقرة ١٥٢» or «الملك ١ إلى ٥»; and ⋮ once the place has a note.
  - **The ayahs,** each whole and never cut, in the form chosen in الإعدادات (ADR 0050), drawn as a collection's ayah is, with the line that says where each is. They are not buttons here.
  - **The field,** of several lines, under them: the board's tall field (A5). It grows with what is typed.
  - The ayahs and the field are one scrolled page: a long run scrolls, and the field follows it.
  - **On a place with no note yet the field is in use,** with the keyboard up, as soon as the page shows, and is brought into sight under ayahs longer than the screen. A note that is there is shown at rest; a press in the field goes on writing, from its end.
  - **The keyboard.** The page ends above it, as every page that is written on does ([shell.md](shell.md), "The keyboard"), and the field in use stays in sight when the room shrinks around it.
- **Kept as typed.** There is no save button.
  - What is typed is on the phone **half a second after its key.** A key that comes while a keeping waits is kept with it, so typing on without a pause is never left unkept.
  - It is kept **at once when the app leaves the front,** since a phone may end an app it no longer shows; and **when the page is closed,** whichever way.
  - **A turned phone** keeps the page as it is. **An app ended by the phone** comes back to the note's page with what was typed.
  - **An app killed in front** (a crash, the power) keeps all but the keys of its last half second.
  - A page that only showed a note writes nothing, and one that could not be read deletes nothing.
- **The limit.** Far from it nothing is counted on the screen. From 1,800 characters the count stands under the field's end, «١٨٥٠ / ٢٠٠٠». At 2,000 the field takes no more, and the line under it says «حتى ٢٠٠٠ حرفًا.», which a screen reader hears as the field's fault.
- **Deleting** is «احذف الملاحظة» in the page's ⋮. It asks first, in a sheet: «حذف الملاحظة», «تُحذف هذه الملاحظة من جهازك ولا تعود.», «احذف» over «أبقِها». Deleted, its page closes.
  - **Its words leave the phone's file,** not only the list: the row is deleted, not marked, and what it leaves is overwritten ([the testing page](../../testing/README.md#changing-what-the-app-keeps)).
  - A copy the phone's own backup made before stays there until the phone's next backup.
- **On the shelf, «ملاحظاتي»** is the third part, under the bookmarks.
  - **One line under its heading** says how many notes stand on how many ayahs, in the board's words: «٧ ملاحظات على ٥ آيات ، لك وحدك». An ayah under two notes is counted once.
  - **A note's row:** the pen, the place, the note's first line on one line, under it the day it last changed, and an arrow. The last changed comes first. A press opens the note's page.
  - A day is said as a bookmark's is.
- **On a collection's page** an ayah that has a note of its own shows the note's first line under the line that says where it is, with the pen, on one line. A press on it opens the note, not the Mushaf.
  - «ملاحظة», the first row of the ayah's ⋮, opens the same page, also for an ayah with no note yet.
  - A note on a run that holds the ayah is the run's, and is not shown on the ayah.
- **On the page of the Mushaf nothing marks a noted ayah.** The board draws no mark.
- **Other states.** Everything here is on the phone: nothing speaks of a connection or an account.
  - **While a note's page is read,** grey blocks in the shape of a verse's row, only once the wait has lasted 400 ms.
  - **If it cannot be read** the page says «تعذّر فتح الملاحظة.», under it the cause's own line from the app's one set of failure words ([errors.md](../errors.md), row H5; today «حدث خلل لم نتوقعه.», and «إن تكرّر ، أغلق البيت وافتحه من جديد.» with it once trying again has failed too), and «أعد المحاولة». It has no field and no ⋮.
  - **A failure never takes a page whose field shows** ([errors.md](../errors.md), rows H6 to H8): the page holds what the person typed. A keeping or a deleting that failed is the row under the field; anything else that fails then is written down and the page stays as it is.
  - **If what is typed cannot be kept** the line «تعذّر حفظ الملاحظة.» stands under the field with «أعد المحاولة». The words stay in the field, and the next key tries again. A note that cannot be deleted says «تعذّر حذف الملاحظة.» the same way.
  - A note's page has no empty form: a place with no note opens ready to write one.
- **Shapes.** In the column of 560 like every page. On a phone on its side the ayahs and the field scroll under the top bar. At large text nothing is cut: the place in the top bar is one line, as every top bar's title is.
- **A screen reader** hears the place as the page's heading; each ayah as where it is and then its own words, whichever form is drawn; the field by what it asks for; the ⋮ as «خيارات الملاحظة»; a note's row on the shelf as its place, its first line and its day, one button; and a note's line under an ayah as «ملاحظة» and then the line, a button of its own.
- **The dock** shows under a note's page: it is one of قُرآن's (ADR 0051).
- **Where it is kept.** In the person's database, in a table of its own, on the phone and in the phone's own backup when that is on, as «ما نحفظه عنك» says of notes. It never reaches us.
- **Counted** (tracking plan, Q4, Q6, Q13): «ملاحظة» pressed in «المزيد» (`ayah_action` `note`); a note's row opened from the shelf (`shelf_open_item` `note`); the page as a screen (`note`); a note written or changed, once in a visit of its page, with whether the place had none before (`note_save`); and a page that cannot be read (`screen_state`). Never a note's words, their length, or the ayahs it is on. Deleting is not counted.

**Not built yet, for notes**

- **«ملاحظاتي» inside «دراسة»:** a study's findings come with the last of its four versions.
- **The count of notes on a collection's card** («١٢ آية ، ٣ ملاحظات»). A note is the ayah's; whether a card counts the notes of its ayahs is to be seen in use.
- **A page of all notes, and the chip «الملاحظات».** The shelf lists every note itself.
- **A mark on a noted ayah of the Mushaf's page.**
- **The words removed from a note that is kept** leave the database's file at once, and may stay in the database's own log of recent writes, where a phone keeps one, until that log is next reset. Deleting the note empties it.
- **Not seen on a phone:** all of this was built and tested on the developer's machine. The keyboard over the field, a real kill, and the iPhone are still to be looked at.
- **The iPhone's pictures** of these screens.

**Not built yet, for the shelf**

- **The page behind «حسابي»'s «مرجعياتي»** (A1, stage 5): the same list as a page of its own with a top bar. The row is not on حسابي yet, so the page has no way to it and is not made.
- **Putting an ayah in a collection from the shelf.** A collection is filled from the reader, by «أضف إلى مجموعة».
- **A bar that is a number:** how long the shelf, a collection and a note's page take to show was not measured (the map of stage 3, point 32).
- **A run of bookmarks is read from their times.** Five ayahs kept one by one within two seconds would also be one row; no finger is that fast, and nothing is lost if one were.
