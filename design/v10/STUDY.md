# البيت: the study of the Quran

For engineering. 1 January 2027, from the designer, by the general supervisor's word.

This file is the whole of «دراسة» and the advanced search, redrawn. The screens are on the board under قُرآن, with these codes:

| What | Codes |
|---|---|
| One ayah, studied | Q8, Q8b, Q8c, and its lock Q8L |
| One word | C1, C1b, C2, C3, C4, C5, and C4b (later) |
| The advanced search | Q7, Q7a, Q7b, Q7c, Q7e |
| A study and its findings | Q1c, Q9, Q9b, Q9c, Q9d, Q9e, Q3d |
| The ways in | Q3b, Q6 |

The board draws them; this file says what they do, what the engine must give them, and what is kept. Where it is silent, the board and the rules of the house hold. If something is not covered, ask; do not guess.

## 1. What the owner asked for

His words of 1 January, as typed, with the spelling mended:

> "First of all we believe that Quran is unique and very perfect so any small thing is there for a reason, for example the way the same word is drawn, or written can differ from place to place and that carries meaning."

> "Quran does not have a book scroll. For example I want to know who are المؤمنين: we have to find all the verses that speak about it and understand context, and maybe after that we understand."

> "We use اللسان العربي to understand a word's meaning, which requires the use of the word in Arabic, how they used to use it."

> "Reimagine advanced search and Quran studying to make an easy tool, fully equipped to study Quran and keep coming back to it, and to save our findings and build on them."

What each became:

| He said | It is |
|---|---|
| The same word is written differently from place to place | «الرسم» on a word's page (C2); «كما رُسمت في المصحف» as a way to search (Q7b); results grouped «حسب الرسم» (Q7c) |
| Find every verse, and understand the context | «المواضع» (C1), walked one place at a time with the ayahs around it (C5); the verses like an ayah (Q8b); two words compared (Q7e) |
| How the Arabs used the word | «الجوار», what stands beside a word in the Quran itself (C3); «اللغة», with the person's own note on a root (C4); the old dictionaries, later (C4b) |
| Easy, and fully equipped | A search built as it would be said, row by row, with four ready starts (Q7, Q7a) |
| Keep coming back, save findings, build on them | A study: its question, its words, its ayahs in sections, its findings with what they rest on and every earlier wording (Q9 to Q9e) |

## 2. Five rules of this part

1. **The app gathers, counts and shows. It never explains.** No line says why a word is written one way, what a verse means, or that two words differ. What the app states can be counted from the text.
2. **The simple search makes writings alike; study keeps them apart.** The simple search treats الصلوة and الصلاة as one word so that people find what they type. Study shows each writing as its own thing. These are two ways of reading letters and they are never mixed (section 5.2).
3. **Three kinds of words never share a block.** The text: verses, from the verse data, in the Mushaf's letters. «من اللغة»: roots, forms and written shapes, in the app's font, under that label. A person's own writing: notes and findings, in the app's font, with their icon.
4. **A verse is whole wherever it is shown,** and drawn in the form chosen in «عرض الآيات وأسماء السور». A word stands alone only as the name of a row, under its whole ayah or one press from it. It is never a quote.
5. **One engine, one count.** Every number on these screens is the number the search gives for the same question. A place is counted as the search counts it (`search-rules.md`, §1). This is proven, not sampled (section 5.7).

## 3. Words

| Word | What it is |
|---|---|
| «موضع» | One word in one ayah. Two in one ayah are two |
| «صيغة» | A form: a lemma with its root, as the search already defines it |
| «جذر» | A root |
| «صورة», under «الرسم» | A written shape: letters with every mark taken off (section 5.2) |
| «دراسة» | A study: what a person gathers and concludes around one question |
| «قسم» | A section of a study's ayahs, named by the person |
| «خلاصة» | A finding: what the person understood, in their words, resting on ayahs |
| «ملاحظة» | A note on an ayah, as built. New: a note on a root |

«دراسة» is also the name of this whole part of قُرآن, the one the owner may open or close (section 4.7).

## 4. The screens

### 4.1 The ways in

- **From an ayah.** «المزيد» on the ayah bar, then «ادرس» (Q3b), opens the ayah's page (Q8). With «الدراسة مباشرة» chosen under «الضغط على آية يفتح» (Q5), a tap on an ayah opens Q8 at once.
- **From a typed word.** When the simple search found one word, the row «ادرس هذه الكلمة» stands over the results and opens the word's page (C1). Two forms behind one typed word give two rows (Q6).
- **From the shelf.** «المرجعيات» (Q1c) holds «دراساتي» and the three rows of «أدوات الدراسة»: «بحث متقدم» (Q7a), «قارن كلمتين» (Q7e), «الآيات المتشابهة».
- **The switch «قراءة ، دراسة» is gone** from the reader's top bar. It was never built; do not build it. The middle of the bar stays paper.

### 4.2 One ayah (Q8, Q8b, Q8c)

A page of its own over the reader, in the column of 560. It adds one step to the history. Back returns to the Mushaf's page at that ayah, with the ayah selected and its bar showing, so every tool of the ayah is there without a hidden gesture.

- **Top bar:** back; the ayah's place over its page and hizb; two round arrows at the end, to the ayah before and the ayah after. They cross a surah's end. At the first ayah of the Quran the first arrow is off, at the last the second.
- **The card:** the ayah whole, at `verseSize.studyAyah`. «السياق» opens the ayah before and the ayah after inside the card, whole, faded to `share.faded`; a second press gives two of each; a third closes them. Context stops at the surah's end.
- **A control of three parts:** «الكلمات», «المتشابهة», «في دراساتي». A part that is not built yet is not drawn; with one part there is no control.
- **«الكلمات» (Q8).** The label «من اللغة» once, then a row for every word of the ayah in its order: the word as its page prints it at `verseSize.studyWord`; under it «الجذر ق و م ، ٦٦٠ موضعًا», or for a word with no root «بلا جذر ، ١٦٤ موضعًا», which counts the places of its own form. Every row opens the word's page. A word with neither root nor form counts the places of its own written shape.
- **«المتشابهة» (Q8b).** One line says how many ayahs share a run of four words or more with this one. Then each, whole. What is lit is the shared run, in the card on top and in each ayah under it. Order: the longest run first, then the Mushaf's. A row opens that ayah's own Q8. None: «لا آية تشاركها أربع كلمات متتابعة.»
- **«في دراساتي» (Q8c).** The person's note on the ayah, the studies that hold it with its section, the findings that rest on it. Nothing kept: «لا شيء هنا بعد» and «اكتب ملاحظة أو أضف الآية إلى دراسة ، فتجدها هنا.»
- **Bottom:** «ملاحظة», «علامة», «إلى دراسة» (Q3d).
- **While a recitation plays,** the dock shows under Q8 as under every page of قُرآن. Q8 does not follow the recited ayah.
- **With «الدراسة مباشرة»,** a long press on an ayah still selects it and shows its bar. It is a shorter way, not the only one: Back from Q8 arrives at the same place.
- **On a phone on its side and on a tablet,** the card keeps the start half and the chosen part the end half. On a phone upright the card stays in sight while the part scrolls under it.

### 4.3 One word (C1 to C4)

The unit of study is one word. Its page is titled with the form as the data names it (a leading shadda is dropped), and under it «الجذر ص ل و ، من اللغة». Four parts.

- **«المواضع» (C1, C1b).**
  - Two chips: «هذه الصيغة ٨٣» and «الجذر كله ٩٩».
  - «هذه الصيغة»: one line, «٨٣ موضعًا في ٧٨ آية», and a chip «٣١ سورة» that opens a sheet of the surahs with their counts; a surah there scrolls the list to it. Then every ayah, whole, with the word lit, drawn as a result of the search.
  - «الجذر كله»: the root's forms as rows, each with its count, the most frequent first, then by their letters. A form opens its own page. Forms are never merged in one list: the owner studies each by itself.
  - Bottom: «موضعًا موضعًا» (C5) and «إلى دراسة».
- **«الرسم» (C2).** Section 5.2. A card for each shape of the word's own letters with its count; inside it a chip for each whole written word of that shape with its count. A chip opens its places. One line on top says how many shapes there are.
- **«الجوار» (C3).** Section 5.3. Three lists of three rows: «قبلها مباشرة», «بعدها مباشرة», «معها في الآية». «الكل» at a heading's end opens that whole list. A row opens the places where the two stand so, with both lit.
- **«اللغة» (C4).** The label, then three facts: the root, the form, how many forms the root has in the Quran and in how many places. Then «ما كتبته عن هذا الجذر»: one note for a root, written on the note's page as an ayah's note is, with the same limit and the same keeping. It shows on the page of every word of that root.
- **The books of the language (C4b) are later.** See section 9.
- **A word with one place** shows that place and no «موضعًا موضعًا». A word with no root has no «الجذر كله» chip and its «اللغة» says «بلا جذر».

### 4.4 Place by place (C5)

The way the owner works: one place at a time, in context.

- **Title:** the form, and «الموضع ٢ من ٨٣».
- **The place:** its ayah whole in a card with the word lit, and where it is. Over it the ayah before, under it the ayah after, whole, faded to `share.faded`, at the size of a search result.
- **«السياق»** is on when the page opens. It turns through one ayah each side, two each side, and none. The line beside it says which. Context stops at the surah's end.
- **«ملاحظة»** is the ayah's own note, the same one everywhere.
- **The study's sections,** as chips, when the walk began from a study: a press files the ayah under a section or takes it out; «قسم» asks for a new section's name. Begun from a bare word's page, the row is «إلى دراسة».
- **«السابق» and «التالي»** move through the places in the Mushaf's order; a swipe does the same. At the first place «السابق» is off, at the last «التالي».
- **Where the person stopped is remembered,** for each word or search of each study, and the study's row says it: «توقفت عند ١٢». Reaching the end says «بلغت آخرها». It is a bookmark of the work and not a score: nothing counts what was not done, no bar fills, and no line asks the person to return.
- A walk of a search's results, or of a list of Q7e, is the same page with the search's words as its title.

### 4.5 The advanced search (Q7, Q7a, Q7b, Q7c, Q7e)

- **Where it starts (Q7a).** From the shelf, with nothing typed: «ماذا تريد أن تجمع؟» and four rows, each opening Q7 already set: «كل مواضع كلمة», «كلمتان معًا», «عبارة كما هي», and «قارن كلمتين», which opens Q7e. Under them «بحوث محفوظة», the searches kept in studies, the last used first. From the simple search's chip, with a word typed, Q7 opens at once with the word in it.
- **The conditions (Q7).** Each is a row that opens a sheet of choices.
  - A word, with its own «بأي صورة».
  - «كلمة أخرى» adds a word, up to ten. Each added word has its own «بأي صورة» and «صلتها بالأولى».
  - «أين»: «كل القرآن», «سور» (one or several), «جزء», «حزب», «من آية إلى آية».
  - «موضعها في الآية»: «أي موضع», «أول الآية», «آخر الآية». It speaks of the first word.
  - «دون كلمة»: ayahs that hold it are left out. Its «بأي صورة» is its own.
  - One line says the whole search in words. The button counts as the person chooses. «البحث البسيط» returns to the simple search with the first word.
- **«بأي صورة» (Q7b).** Five ways, each row with its count for this word:
  1. «كما كتبتها»: today's W1.
  2. «بتشكيلها»: today's «طابق التشكيل». No count until a mark is typed.
  3. «كما رُسمت في المصحف»: new, section 5.4.
  4. «كل صيغها»: today's W3.
  5. «الجذر كله»: today's WR.
  When «كما رُسمت» finds nothing because the Mushaf writes the word otherwise, its line names the Mushaf's writing, and a press on that name searches for it.
- **«صلتها بالأولى»:** «في الآية نفسها», «تليها مباشرة», «قريبة منها ، حتى خمس كلمات», «في آيتين متتاليتين», «أي منهما». Section 5.5.
- **The results (Q7c).** The title is the count, with the search in words under it; the sliders return to Q7 with everything as it was. Four ways to look at one result, as chips: «ترتيب المصحف»; «حسب السورة»; «حسب الصيغة»; «حسب الرسم». In the last three the list is headings with counts, closed; a heading opens its ayahs. «حسب الصيغة» and «حسب الرسم» group by the first word. Bottom: «احفظ في دراسة» and «موضعًا موضعًا».
- **Nothing found:** as E2 today, each condition loosened alone with its count.
- **Compare (Q7e).** Two words and one «بأي صورة» for both. A table: places, ayahs and surahs of each; a name opens that word's page. Then three lists by a control: «معًا», «الأولى وحدها», «الثانية وحدها», each drawn and looked at as Q7c.

### 4.6 A study (Q1c, Q9 to Q9e, Q3d)

- **On the shelf (Q1c).** «دراساتي» takes the place of «مجموعاتي للدراسة». A card: the name, what it holds («٨٣ موضعًا ، ٤ خلاصات», or «١٢ آية» for one with ayahs only), the day it was last worked on. The last worked on comes first.
- **A new study (Q9e).** A name, by the rules of a collection's name today, and a question that may be left empty, up to 500 characters.
- **The study's page (Q9).**
  - Top bar: back, the name with what it holds, ⋮.
  - «سؤال الدراسة» and the pen that changes it.
  - «تابع من حيث توقفت»: the word or search in hand and the place reached, with «تابع». Only while a walk is unfinished.
  - A control of three parts.
- **«الكلمات» (Q9).** The words and the kept searches the study gathers from, in the person's order. A word: its form, its count, where its walk stopped. A search: its words, «بحث محفوظ», its count. «أضف كلمة أو بحثًا» opens the search. Under them «دراسات متصلة»: other studies tied to this one, as chips. A tie shows on both studies. There is no map.
- **«الآيات» (Q9b).** The ayahs kept, under sections the person names; an ayah may stand in several; ayahs in none come last under «بلا قسم». An ayah is drawn as in a collection today, with its note's first line. Its ⋮: «ملاحظة», «انقل إلى قسم», «حرّك لأعلى», «حرّك لأسفل», «مقطع فيديو», «أزل من الدراسة». A section's ⋮, at its heading's end: «أعد التسمية», «احذف القسم» (its ayahs stay).
- **«الخلاصات» (Q9c).** The findings, the last changed first. A card: its words, «تستند إلى ٣ آيات», its day, and «عُدّلت مرتين» where it was reworded.
- **A finding (Q9d).** Its words in a tall field, kept as typed, up to 2,000 characters. «تستند إلى»: the ayahs it rests on, whole; a press on a word there lights it as the word meant. «أضف آية من الدراسة». **Every earlier wording is kept:** when the words change and the page is left, the wording before is kept with its day; «صيغتان سابقتان» lists them, newest first, and any one can be brought back with «أعد هذه الصيغة».
- **Adding (Q3d).** One sheet for an ayah, a word and a search. A study that holds the ayah opens its sections as chips under its row. For a search it asks: «احفظ البحث نفسه» or «احفظ آياته».
- **The study's ⋮:** «أعد التسمية», «صدّر نصًّا», «احذف الدراسة». Deleting asks first and takes the study, its sections and its findings; notes and bookmarks stay.
- **«صدّر نصًّا»** makes plain text and hands it to the phone's own sheet: the name, the question, each finding with its ayahs (each whole, then its reference), then each section with its ayahs. Nothing else is in it. Whether this exists is the owner's choice (the answers, "Your choices").

### 4.7 The lock (Q8L)

The owner may close «دراسة», open it for some, or for everyone (O6). Closed for a person:

- Locked, each with the lock and «قريبًا»: «ادرس» (Q3b), «الدراسة مباشرة» (Q5), and the three rows of «أدوات الدراسة» (Q1c). A word's page, place by place and compare are reached only through these, so they close with them. «ادرس هذه الكلمة» is not drawn.
- Always open: the simple search; studies, sections, findings, notes, bookmarks; a kept search opens its results as the simple list, without the four views.
- A person inside a page of «دراسة» when it closes finishes that page; the next way in is locked.

## 5. What the engine must give

### 5.1 Forms and roots

As today. A form is a lemma with its root. What is new is only what is shown: the form's name is the lemma as the data has it, without a leading shadda; a root's forms are ordered by their count, then by their letters.

### 5.2 Written shapes

A **shape** is a string of letters made from a word of the Mushaf's text (the Digital Khatt words) by taking off:

- every combining mark (Unicode category Mn): the vowel marks, the shadda, the sukun, the small alif above, the small high signs;
- the small waw and the small ya (U+06E5, U+06E6);
- the tatweel, and the pause marks (U+06D6 to U+06ED).

Nothing else changes. ٱ stays ٱ, ة is not ه and not ت, ى is not ي, ؤ is not و. **This is not the search's `N`.**

Two levels, both made when the database is built:

- **The core shape** is the shape of the word's stem (QUL's stem of that word). For a word with no stem it is the shape of the whole word.
- **The whole shape** is the shape of the whole Mushaf word, with what is joined to it.

C2 lists, for one form: each core shape with the number of places; inside it each whole shape with its number of places; the most frequent first, then the Mushaf's order of their first place.

The example on the board, for the form «صَلَوٰة», counted from the repository's files:

| Core shape | Places | Whole shapes |
|---|---|---|
| صلوة | 67 | ٱلصلوة 58, وٱلصلوة 3, بٱلصلوة 3, صلوة 2, للصلوة 1 |
| صلات | 9 | صلاتهم 6, صلاتي 1, بصلاتك 1, صلاته 1 |
| صلوت | 7 | وصلوت 2, صلوت 1, ٱلصلوت 1, صلوتك 1, أصلوتك 1, صلوتهم 1 |

These were counted before the build's repairs of the lemma links; count them again after, and pin them.

### 5.3 What stands beside a word

For one form, over all its places, made at build:

- **Before:** the Mushaf word right before it in the same ayah. A place that begins its ayah counts «أول الآية».
- **After:** the word right after it in the same ayah. A place that ends its ayah counts «آخر الآية».
- **With it in the ayah:** every other form that has a root and stands in the same ayah, counted once for each ayah.

A neighbour is named by its form where it has one, otherwise by its whole shape. Each list is ordered by count, then by letters. Three rows show; «الكل» shows all.

The example on the board, for «صَلَوٰة»: before it «أَقَامَ» 39; after it «آتَى» 19; with it «أَقَامَ» in 40 ayahs and «زَكَوٰة» in 26. For «صَلَّىٰ»: after it «عَلَىٰ» in 5 of its 12 places.

### 5.4 «كما رُسمت في المصحف»

The typed word is compared with the **whole shape** of a Mushaf word, letter by letter:

- a typed bare ا also stands for ٱ أ إ آ; every other letter must be the same letter;
- marks typed are ignored (that is «بتشكيلها»'s work);
- the attached letters of W1 may stand in front of the typed word, by W1's own rule, and nothing may follow it.

So «الصلوة» finds 65 places and «الصلاة» finds none; «صلاتهم» finds 6 and «صلوتهم» finds 1; «رحمت» finds the places written with the open ت and no other.

When it finds nothing, the engine names the whole shapes that the same typed word finds by «كما كتبتها», most frequent first, so the screen can offer the Mushaf's own writing.

### 5.5 How a second word stands to the first

| Choice | An ayah matches when |
|---|---|
| «في الآية نفسها» | both words match in it, anywhere. Today's "all the words" |
| «تليها مباشرة» | a match of the second is the very next word after a match of the first. Today's phrase, with each word's own «بأي صورة» |
| «قريبة منها ، حتى خمس كلمات» | a match of the second is within five words of a match of the first, before or after, in the same ayah |
| «في آيتين متتاليتين» | the first matches in it, and the second matches in it, in the ayah before it or in the ayah after it, within the same surah. The ayah of the first word is the result; the ayah of the second is drawn with it when it is another |
| «أي منهما» | either matches. Today's "any word" |

With three words or more, each added word is tied to the first.

«موضعها في الآية» asks that a match of the first word be the first, or the last, word of its ayah, counting words as the search does.

### 5.6 The verses like an ayah

As built: runs of four words or more, alike in the search's letters, that stand in two ayahs or more. New here is only how they are shown: the run is lit in both ayahs, and the order is the longest run first, then the Mushaf's. The page behind «الآيات المتشابهة» on the shelf lists the runs themselves, the longest first, each with the number of ayahs that hold it; a run opens its ayahs.

### 5.7 Proofs and bars

To add to the whole-Quran proofs:

- For every form: the count on C1 equals the search «كل صيغها» for that form, places and ayahs.
- For every root: the count on C1b equals the search «الجذر كله», and the forms' counts add up to it.
- For every whole shape of every form: the chip's count equals the search «كما رُسمت» for that shape limited to that form; and a form's core shapes add up to its places.
- For every pair on C3: «بعدها مباشرة» equals the search of the two forms with «تليها مباشرة»; «معها في الآية» equals the search with «في الآية نفسها», in ayahs.
- For every ayah: every root shown on Q8, typed as the board writes it, is found by the search in that ayah.
- Compare: the three lists have no ayah in common, and together they are the ayahs of «أي منهما».

Bars, as numbers: a word's page shows its first places within the search's own bar; «الرسم» and «الجوار» are read, not worked out, when the page opens.

## 6. What a person keeps

Everything here is on the phone and in the phone's own backup, as the shelf is today, and never reaches us. «ما نحفظه عنك» gains «دراساتك وخلاصاتك».

| Kept | What it holds |
|---|---|
| A study | Its name (40 characters, no two alike), its question (500), when it was made, when it was last worked on |
| A tie | Two studies |
| A word or a search of a study | Which form or root, or the search's conditions; its place in the list; where its walk stopped |
| A section | Its name (40), its place in the list |
| An ayah of a study | The ayah, its place in the list, the sections it stands in |
| A finding | Its words (2,000), when it was written and last changed |
| What a finding rests on | The ayah, and the word lit in it where one was chosen |
| An earlier wording | The words, and the day they were replaced |
| A note on a root | The root, the words (2,000), when last changed |

- **Collections become studies.** Every collection a person has becomes a study with the same name, no question, and its ayahs in their order under no section. Nothing is lost, and the change is tested from every version that was ever published.
- **Deleting is deleting,** as for a note: the row goes and its words are overwritten. An earlier wording goes with its finding.
- **What cannot be kept says so,** as built for a note: the words stay in their field with the cause's line and «أعد المحاولة».

## 7. Counting

The tracking plan's rule holds: never a word, a root, an ayah, a search's words or anything a person wrote. Which of these pages is counted as a screen is the plan's to say.

## 8. How the board's examples were counted

From the repository's own files at commit `0793b095`: the Digital Khatt words, and QUL's roots, lemmas and stems. Words with no lemma were given the lemma that the same drawing with the same root has everywhere else, as the build's fourth repair does (862 words). The other repairs were not applied, so a count may differ by a little from the app's. **The app's own numbers win**; the board shows what kind of thing each screen says.

| On the board | Counted |
|---|---|
| The root ص ل و | 99 places in 90 ayahs; four forms: صَلَوٰة 83, صَلَّىٰ 12, مُصَلِّين 3, مُصَلًّى 1 |
| The form «صَلَوٰة» | 83 places in 78 ayahs, in 31 surahs |
| «صَلَوٰة» and «زَكَوٰة» | Together in 26 ayahs, in 14 surahs; the first alone in 52; the second alone in 6 |
| البقرة ٤٣ | Five ayahs share its first four words: النور ٥٦, البقرة ١١٠, البقرة ٨٣, النساء ٧٧, المزمل ٢٠ |

## 9. Later

- **The books of the language (C4b).** A root's entry in the old dictionaries. It waits for two things: the owner's word, since the house cites no person as an authority and these books quote hadith, poetry and earlier explanations; and a text with clear terms, which the repository does not have.
- **Verbs first.** The owner studies a root's verb before its adjectives and nouns. The data does not say which form is which, so C1b orders by count. A source of that would let the list follow his order.
- **A study shared with somebody else.** «صدّر نصًّا» is the only way out today.
- **Verses alike by their rarer roots,** the second half of ADR 0012's S4.

## 10. A good order to build in

1. What is kept: collections become studies, with nothing new on the screen but the word.
2. Q8 with «الكلمات», and C1 with its two chips.
3. C5, place by place, and «تابع من حيث توقفت».
4. Q7 on its own page with a «بأي صورة» for each word, then Q7a and Q7c's four views.
5. C2 and «كما رُسمت في المصحف».
6. C3, and «صلتها بالأولى».
7. Q7e.
8. Findings: Q9c and Q9d, with the earlier wordings.
9. Sections, ties between studies, the note on a root.
10. Q8b, Q8c, and the lock on the new ways in.
