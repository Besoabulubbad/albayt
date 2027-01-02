# Screens: «دراسة»

Part of [the screens' page](../screens.md), which lists every part and where it is. Each screen's decisions are written here when it is built; the board draws it and `design/v10/STUDY.md` explains it, and these are the decisions on top of them.

Built from 1 January 2027, in four versions ([ADR 0067](../../adr/0067-round-6-study-wallpapers-and-clips.md)). The first ([ADR 0069](../../adr/0069-the-study-of-a-word-and-a-collection-is-a-study.md)) brought an ayah and its words, a word and its places, and the walk; the second ([ADR 0070](../../adr/0070-an-advanced-search-is-built-in-steps-and-kept-in-a-study.md)) the advanced search and how the Mushaf writes a word; the third ([ADR 0072](../../adr/0072-words-together-are-counted-when-asked-and-alike-means-four-words.md)) the words that stand together and the ayahs alike; the fourth ([ADR 0073](../../adr/0073-a-persons-findings-keep-every-wording-and-the-study-has-a-lock.md)) what a person makes of it, and the lock. It is open in the early versions alone. What a place, a form and a root are is in [the search's rules](../search-rules.md), section 10; what a search finds, in section 11; what stands together and what is alike, in section 12.

### The ways in

- **From the reader:** «ادرس» in «المزيد» (Q3b), under «ملاحظة», while one ayah is selected. Over several ayahs it is not drawn: the page is one ayah's. Back returns to the reader with the ayah still selected.
- **By a tap on an ayah,** once «دراسة الآية» is chosen under «الضغط على آية يفتح» in «إعدادات القراءة» (Q5). The ayah is selected and its page opens over the reader, so «استمع» and the rest are there on the way back. A long press selects, as always.
- **From the search** (Q6): under the count, a row «ادرس هذه الكلمة» for the one word typed. Typed letters may be several forms: each has its row, the most frequent first, three at most. They are read from the word as it was typed, whatever is attached to it in the results; only where it is nowhere by itself, from those (2 January 2027).
- **From a study** on the shelf ([shelf.md](shelf.md)).
- **«بحث متقدم»:** the chip of the simple search opens it with what is typed there; «أدوات الدراسة» on the shelf opens where it starts.
- **In a version without «دراسة»** none of these is drawn. Where it is there and closed for the person, see "The lock", below.

### An ayah and its words (Q8)

- **The head:** the ayah's place, «الفاتحة ٥», over its page and hizb, and two arrows, to the ayah before and the one after. An arrow changes the ayah inside the same page, so Back leaves it in one step. They go on over a surah's end, and are off at the Quran's two ends.
- **The ayah's card** is always in the printed shape. «السياق» adds the ayahs around it in a fainter ink: none, one on each side, two, and none again. It stops at the surah's ends.
- **The card stays in sight** over the words while it takes half the height or less. A taller one is the first thing of the list and scrolls with it.
- **«من اللغة»: the words,** each in the page's own letters, under them the root and the root's places: «الجذر ع ب د ، ٢٧٥ موضعًا». A word with no root says «بلا جذر» and the places of its own form. A press opens the word's page.
- **The foot:** «ملاحظة», which opens the ayah's note; «علامة», which sets and takes off the bookmark; «إلى دراسة».
- **Three parts,** «الكلمات», «المتشابهة» and «في دراساتي», under the card.
- **On a screen wider than 560** the page stands in two halves, the ayah and its words.

### The ayahs like it (Q8b)

- **The line** says what alike means: «٥ آيات تشاركها أربع كلمات متتابعة أو أكثر». With none: «لا آية تشاركها أربع كلمات متتابعة.»
- **What is shared is lit,** in the card's own ayah and in each ayah of the list. The card goes back to no light in «الكلمات».
- **The list** is the longest run first, then the Mushaf's order, each ayah whole. A press opens that ayah's own page here, on «المتشابهة», so alike leads to alike; Back returns.
- **The part stays** when the arrows turn to another ayah.

### «في دراساتي» of an ayah (Q8c)

- **Everything the person wrote or kept about this ayah,** each row opening its own page: «ملاحظتي», by its first line; «في الدراسات», each study with the sections the ayah stands in («في قسم «صلّى على»»); «خلاصات تستند إليها», each by its words and its study.
- **A part with nothing in it is not drawn.** With none of the three: «لا شيء هنا بعد», and «اكتب ملاحظة أو أضف الآية إلى دراسة ، فتجدها هنا.»
- A bookmark is not among them: «علامة» at the foot says it.

### A word and its places (C1, C1b)

- **The head:** the word, over its root and «من اللغة».
- **Two chips:** «هذه الصيغة ٨٣» and «الجذر كله ٩٩». A word with no root has neither.
- **The line of places:** «٨٣ موضعًا في ٧٨ آية», and «٣١ سورة», which opens the list of surahs with each one's places; a surah pressed moves the list to it.
- **The places** are a list of verses, drawn as a result of the search is and in the form chosen in الإعدادات (ADR 0050), the word lit. An ayah that holds it twice is one row with both lit. A press opens the Mushaf there. The list reads twenty at a time.
- **The whole root (C1b)** lists its forms with the count of each, the most frequent first, and adds up to the root. A form pressed opens its own page. Words the data gives a root and no form are the last row, «بلا صيغة».
- **The foot:** «إلى دراسة», and «موضعًا موضعًا», which begins the walk. A word with one place has no walk.
- **Four parts over the page,** «المواضع», «الرسم», «الجوار» and «اللغة», for a form.

### How the Mushaf writes a word (C2)

- **The line:** «كُتبت هذه الصيغة في المصحف على ثلاث صور. الحروف كما رُسمت ، بلا تشكيل.»
- **A card for each way of writing** the word's own letters, the most frequent first, with its places. Under it a chip for every whole written word with that writing: «ٱلصلوة ٥٨», «وصلوت ٢». The chips of a card add up to it, and the cards to the form.
- **A chip opens the places written so,** a page like a word's, headed by the letters, with the form and its root under them. It can be walked and put in a study.
- The page shows and counts. It never says why a word is written so. It has no foot.

### «اللغة» of a word, and the note on its root (C4)

- **Three lines, under «من اللغة»:** its root, its form, and how many forms the root has in the Quran with the places of them all, «أربع ، في ٩٩ موضعًا». Nothing here is a meaning, and nothing is the Quran's text.
- **«ما كتبته عن هذا الجذر»:** the person's own note on the root, by its first line, or «اكتب ما وجدته عن هذا الجذر في كلام العرب». It opens a page to write on, kept as it is typed by the rules of a note ([shelf.md](shelf.md), "Notes"), 2,000 letters at most. Every word of the root shows the same note.
- **«تبقى على هاتفك ، وتظهر مع كل كلمة من هذا الجذر.»** stands under it.
- **A word with no root** says «بلا جذر», and has nothing to write on.

### What stands beside a word (C3)

- **Three lists of three rows,** «قبلها مباشرة», «بعدها مباشرة» and «معها في الآية», the most frequent first, each row with its count. A list with nothing in it is not drawn.
- **«الكل»** at a heading's end opens that whole list, a page of its own; where a list is three rows or fewer there is none. «أكثرها ورودًا. اضغط «الكل» لترى البقية.» stands under the lists while one has more.
- **The ayah's edge is a row:** «أول الآية» before, «آخر الآية» after, with the places that have no word there.
- **A row opens the places where the two stand so,** a page like a word's, with both lit. It is walked and put in a study as a word is.
- The page counts. It never says what a word means by what stands beside it. It has no foot.

### Two words compared (Q7e)

- **Reached** from «أدوات الدراسة» on the shelf and from where the advanced search starts.
- **Two fields and one way for both,** «بأي صورة». Its sheet says both counts beside each way, in the order of the fields: «٨٣ ، ٣٢».
- **The table:** each word's places, ayahs and surahs. A word's name over its column opens its places.
- **Three lists,** «معًا ٢٦», «الأولى وحدها ٥٢», «الثانية وحدها ٦», each a result as the search's is: by the Mushaf's order, by surah, form or writing, kept in a study and walked. A list with nothing says so: «لا تجتمعان في آية.», and has no foot.
- **With a field empty:** «اكتب كلمتين لتقارن بينهما.»

### «الآيات المتشابهة», of the whole Quran (Q1c)

- **Reached** from «أدوات الدراسة» on the shelf.
- **Every run of four words or more that ayahs share,** the longest first. A row is the first ayah it stands in, whole, with the run lit, and under it «٢٤ كلمة متتابعة ، في آيتين ، أولها …».
- **A press opens all its places,** a page like a word's, walked as one. «إلى دراسة» there puts its ayahs in the study.

### The advanced search (Q7a, Q7, Q7b, Q7c)

**Where it starts (Q7a)** is reached with nothing typed, from the shelf:

- «كل مواضع كلمة», «كلمتان معًا» and «عبارة كما هي» each open the conditions already set. «قارن كلمتين» opens its own page.
- **«بحوث محفوظة»:** the searches the person's studies keep, the last used first: «٢٦ آية ، في دراسة الصلاة», or its places where the search is of one word or a phrase. Two searches of one name also say their conditions. A search in two studies is one row. With none kept the heading is not drawn.

**The conditions (Q7):**

- **A card for the word and one for each word added,** ten words at most, with «بأي صورة», and for an added one «صلتها بالأولى» and «أزلها». Several words in one field are a phrase, and follow each other. «كلمة أخرى» puts the person in the new field at once. A screen reader hears each field by its card: «الكلمة», «ومعها ٢».
- **«أين»:** all the Quran; surahs, several if wanted; a juz; a hizb; or from an ayah to an ayah, two places typed as the search reads one («البقرة ٤٠»; a number alone in the second field is of the first one's surah), taken in the Mushaf's order whichever came first.
- **«موضعها في الآية»** is of the first word. **«دون كلمة»** has its field and its ways in its sheet.
- **The line under them** says the whole search, and is what a screen reader hears of it.
- **The foot:** «البحث البسيط», which takes the first word back to the simple search, and «اعرض ٢٦ آية», which counts as the person types and chooses, 150 ms after the last letter. With no word it is off: «اكتب كلمة أولًا». With none found: «لا آية بهذه الشروط», and a press leads to the nearest searches.
- **The page opens with the keyboard up** while the first word is empty. Under a sheet its fields are not written on: «دون كلمة» and «من آية إلى آية» take the keyboard, the others put it away. Left half done, or its memory taken, it comes back as it was.

**«بأي صورة؟» (Q7b):** the five ways, each with its places before it is chosen; «لا شيء» for none; no number beside «بتشكيلها» while no mark was typed. The sheet stays open after a choice, so the ways can be compared.

- Where the Mushaf does not draw the word as it was typed, «لا تُرسم «الصلاة» هكذا في المصحف. رسمها:» and the writings as chips, each with what a press of it finds; a press takes it. One whose places another already finds is not offered beside it. Four at most.

**What was found (Q7c):**

- **The head:** «٢٦ آية» over the search in words, and the sliders, which go back to the conditions with everything as it was. Then «٢٦ آية في ١٤ سورة».
- **Four ways to look at one result:** «ترتيب المصحف», «حسب السورة» (its ayahs), «حسب الصيغة» and «حسب الرسم» (their places). By surah, form and writing the parts are closed, and a press opens one; a part by itself is open. An ayah under a form is lit at that form's places alone.
- **Every matched word is lit.** For «في آيتين متتاليتين», the other ayah stands beside the one found, on its own side, and says «الآية التالية لها» or «الآية السابقة لها»; it is not counted. It is drawn only when the ayah found does not hold the second word itself.
- **Nothing found is never a dead end:** every search with one condition let go of that does find something, with its count.
- **«احفظ في دراسة»** asks «احفظ البحث نفسه» or «احفظ آياته». The search is kept as a question and runs again with a press; the page then says «حُفظ البحث في دراسة «الصلاة».» The ayahs go in together; pressed again in the same sheet, only those that went in come out, so nothing the person had put there is lost.
- **«موضعًا موضعًا»** walks the places, as a word's.

### The walk, one place at a time (C5)

- **The head:** the word, over «الموضع ١٢ من ٨٣».
- **The ayah** in the printed shape with this place's word lit, where it is under it, and one ayah on each side from the start. «السياق» changes them as on Q8.
- **«السابق» and «التالي»** at the foot. A finger drawn to the right goes on, as a page is turned. At the last place «بلغت آخر المواضع.» stands over the foot.
- **«ملاحظة» and «إلى دراسة»** are rows under the ayah: the first shows the note's first line, the second the studies that hold this ayah.
- **Begun from a study,** the walk has the study's sections as chips under the ayah, «في دراسة «الصلاة»»: a press files the ayah under one, or several, and puts it in the study. «بلا قسم» takes it out of all of them, «قسم» with its plus makes a new one with the ayah in it. «إلى دراسة» stays: it is for the other studies.
- **⋮** has «كل مواضعها» and «افتح في المصحف».
- **Where it stopped** is kept with the word in its study, each time the person moves. Opened again from the study it goes on there; finished, it begins from the first. A walk begun from a word's page, outside any study, is not remembered.

### «إلى دراسة»

- A sheet with the person's studies, each with what it holds, a check on those that have this ayah or this word, and «دراسة جديدة», which asks for a name by the rules of a collection's ([reader.md](reader.md), "The ayah bar"). A press puts it in or takes it out. This is also how a word leaves a study.
- **Under a study that holds the ayah, its sections are chips** (Q3d). Leaving the name of a new section returns to the sheet; a section made there has the ayah in it, and the sheets close. In the reader the same sheet files one selected ayah under the sections there are; several ayahs go into the study alone.

### The lock (Q8L)

An owner closes «دراسة», opens it for some or for everyone, in «ما هو مفتوح» ([account.md](account.md)). Closed for a person who is signed in ([ADR 0073](../../adr/0073-a-persons-findings-keep-every-wording-and-the-study-has-a-lock.md)):

- **These stay where they are, with «قريبًا» and the lock, and are not pressed:** «ادرس» in «المزيد»; «الدراسة مباشرة» in «إعدادات القراءة», where a press on an ayah opens its tools whatever was chosen before; the three rows of «أدوات الدراسة»; «أضف كلمة أو بحثًا» in a study; and a word's row there, whose ⋮ still moves it and takes it out.
- **These are not drawn:** «ادرس هذه الكلمة» in the search, and «تابع من حيث توقفت» in a study. «بحث متقدم» opens the search's own conditions, as where there is no «دراسة».
- **These are open as always:** the simple search; the person's studies with their sections and findings; notes and bookmarks. A kept search opens its results as the simple list, without the four ways to look, the conditions or the walk.
- **Whoever is inside a page of «دراسة» when it closes** finishes it; the next way in is locked. It opens again the same way, with nothing to press.
- **Nobody signed in, or no answer from the service yet:** the phone goes by its version. What the service last said is remembered, so a closed «دراسة» does not open for a moment with the app.

### Every page's states

- **While it is read,** grey blocks in the shape of what comes, once the wait has lasted 400 ms.
- **What cannot be read** says so: «تعذّر فتح دراسة الآية.» and the like, the cause's own line, and «أعد المحاولة».
- **A word that is not there** (a page restored by a version with other data): «لا مواضع لهذه الكلمة.» and «رجوع».
- **What cannot be kept** says why where it was pressed, and the page stays as it was.
- **The page fonts.** A verse whose font is not on the phone is drawn with Digital Khatt until it comes, as everywhere (ADR 0036).
- **A screen reader** hears a word's row as the word, its root and its count, one button; a place as where it is and then the verse.
- **The dock** shows under all of them: they are قُرآن's pages (ADR 0051).
- **Counted:** nothing yet. The tracking plan has no names for these pages.

- **How soon a page stands:** on the emulator, in a developer's build, a word with 1,464 places stood whole 0.35 seconds after the press, the page's own change included (1 January 2027). With the neighbours counted too, «صَلَوٰة» and «مِن», then of 3,939 places, took 0.43 seconds, and «ٱللَّه» 0.40. It is to take no longer than half a second: the grey blocks are not to be seen.

### Not done, or not seen

- **Not seen on a real phone;** and the iPhone's pictures wait for its weekly run.
- **The lock over the real service** is tested with the service's emulator, and not yet by an owner on two phones.
