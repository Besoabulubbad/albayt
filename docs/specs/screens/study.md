# Screens: «دراسة»

Part of [the screens' page](../screens.md), which lists every part and where it is. Each screen's decisions are written here when it is built; the board draws it and `design/v10/STUDY.md` explains it, and these are the decisions on top of them.

Built 1 January 2027, the first of four versions ([ADR 0067](../../adr/0067-round-6-study-wallpapers-and-clips.md), [ADR 0069](../../adr/0069-the-study-of-a-word-and-a-collection-is-a-study.md)): an ayah and its words, a word and its places, and the walk. It is open in the early versions alone. What a place, a form and a root are is in [the search's rules](../search-rules.md), section 10.

### The ways in

- **From the reader:** «ادرس» in «المزيد» (Q3b), under «ملاحظة», while one ayah is selected. Over several ayahs it is not drawn: the page is one ayah's. Back returns to the reader with the ayah still selected.
- **By a tap on an ayah,** once «دراسة الآية» is chosen under «الضغط على آية يفتح» in «إعدادات القراءة» (Q5). The ayah is selected and its page opens over the reader, so «استمع» and the rest are there on the way back. A long press selects, as always.
- **From the search** (Q6): under the count, a row «ادرس هذه الكلمة» for the one word typed. Typed letters may be several forms: each has its row, the most frequent first, three at most.
- **From a study** on the shelf ([shelf.md](shelf.md)).
- Where the study is closed, none of these is drawn.

### An ayah and its words (Q8)

- **The head:** the ayah's place, «الفاتحة ٥», over its page and hizb, and two arrows, to the ayah before and the one after. An arrow changes the ayah inside the same page, so Back leaves it in one step. They go on over a surah's end, and are off at the Quran's two ends.
- **The ayah's card** is always in the printed shape. «السياق» adds the ayahs around it in a fainter ink: none, one on each side, two, and none again. It stops at the surah's ends.
- **The card stays in sight** over the words while it takes half the height or less. A taller one is the first thing of the list and scrolls with it.
- **«من اللغة»: the words,** each in the page's own letters, under them the root and the root's places: «الجذر ع ب د ، ٢٧٥ موضعًا». A word with no root says «بلا جذر» and the places of its own form. A press opens the word's page.
- **The foot:** «ملاحظة», which opens the ayah's note; «علامة», which sets and takes off the bookmark; «إلى دراسة».
- **On a screen wider than 560** the page stands in two halves, the ayah and its words.

### A word and its places (C1, C1b)

- **The head:** the word, over its root and «من اللغة».
- **Two chips:** «هذه الصيغة ٨٣» and «الجذر كله ٩٩». A word with no root has neither.
- **The line of places:** «٨٣ موضعًا في ٧٨ آية», and «٣١ سورة», which opens the list of surahs with each one's places; a surah pressed moves the list to it.
- **The places** are a list of verses, drawn as a result of the search is and in the form chosen in الإعدادات (ADR 0050), the word lit. An ayah that holds it twice is one row with both lit. A press opens the Mushaf there. The list reads twenty at a time.
- **The whole root (C1b)** lists its forms with the count of each, the most frequent first, and adds up to the root. A form pressed opens its own page. Words the data gives a root and no form are the last row, «بلا صيغة».
- **The foot:** «إلى دراسة», and «موضعًا موضعًا», which begins the walk. A word with one place has no walk.

### The walk, one place at a time (C5)

- **The head:** the word, over «الموضع ١٢ من ٨٣».
- **The ayah** in the printed shape with this place's word lit, where it is under it, and one ayah on each side from the start. «السياق» changes them as on Q8.
- **«السابق» and «التالي»** at the foot. A finger drawn to the right goes on, as a page is turned. At the last place «بلغت آخر المواضع.» stands over the foot.
- **«ملاحظة» and «إلى دراسة»** are rows under the ayah: the first shows the note's first line, the second the studies that hold this ayah.
- **⋮** has «كل مواضعها» and «افتح في المصحف».
- **Where it stopped** is kept with the word in its study, each time the person moves. Opened again from the study it goes on there; finished, it begins from the first. A walk begun from a word's page, outside any study, is not remembered.

### «إلى دراسة»

- A sheet with the person's studies, each with what it holds, a check on those that have this ayah or this word, and «دراسة جديدة», which asks for a name by the rules of a collection's ([reader.md](reader.md), "The ayah bar"). A press puts it in or takes it out. This is also how a word leaves a study.

### Every page's states

- **While it is read,** grey blocks in the shape of what comes, once the wait has lasted 400 ms.
- **What cannot be read** says so: «تعذّر فتح دراسة الآية.» and the like, the cause's own line, and «أعد المحاولة».
- **A word that is not there** (a page restored by a version with other data): «لا مواضع لهذه الكلمة.» and «رجوع».
- **What cannot be kept** says why where it was pressed, and the page stays as it was.
- **The page fonts.** A verse whose font is not on the phone is drawn with Digital Khatt until it comes, as everywhere (ADR 0036).
- **A screen reader** hears a word's row as the word, its root and its count, one button; a place as where it is and then the verse.
- **The dock** shows under all of them: they are قُرآن's pages (ADR 0051).
- **Counted:** nothing yet. The tracking plan has no names for these pages.

- **How soon a page stands:** on the emulator, in a developer's build, a word with 1,464 places stood whole 0.35 seconds after the press, the page's own change included (1 January 2027). It is to take no longer than half a second: the grey blocks are not to be seen.

### Not built yet

- **Update 4:** the new advanced search, and a word's spellings («الرسم»).
- **Update 5:** words that stand together, and the ayahs close in wording.
- **Update 6:** a study's question, its sections, findings, a note on a root, a study as text, and the lock (Q8L). Words are put in order then too.
- **The parts of Q8 and C1** that hold these are not drawn, nor a control with one part.
- **Not seen on a real phone;** and the iPhone's pictures wait for its weekly run.
