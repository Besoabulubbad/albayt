# The app's words in English

The app's own pages are to be offered in English ([the study](../research/english.md), [ADR 0014](../adr/0014-language-ready.md)). This page is the one place that says how its words are written. It is not offered yet: `AppLanguage.offered` lists Arabic alone until every place has its words and somebody with good English has read them all.

## Where they are

Beside the Arabic, in each module's `composeResources/values-en`, under the same names. The Arabic file has the comments that say where each text stands. `EnglishWordsTest` holds the two together: no text without its English in a place that has any, the same blanks, no Arabic letter.

## What stays in Arabic

- **The Quran's text, and all that is printed on its page:** the lines over and under a page, a surah's band, the ayahs' numbers.
- **What is written on a clip of ayahs:** the place, the reciter, the app's name. It is a page too, and may be seen by anyone.
- **What the search is typed in.**
- **What a person wrote,** and what is recited. It is shown in its own direction (`written`).
- **No translation of the meanings,** of an ayah or of a surah's name.

## How they are written

The rules of the Arabic hold ([copy and accessibility](copy-and-accessibility.md)): short sentences, no exclamation marks, no praise, no guilt, no counts of what a person did. And:

- **Sentence case:** «Add to a collection», not «Add To A Collection».
- **An apostrophe is ’** and quotation marks are “ ”.
- **«We» is the house,** as in the Arabic, and «you» the person. A person who is not named is «they».
- **A line of parts** («٦:١٠ ص ، مع الشمس ، إشعار») begins with a capital and goes on in small letters: «6:10 am, with the sun, notification». Each part is written with its capital, as it stands alone; the formatter does the rest. A name goes in isolated, or is one `EnglishNames` knows.
- **Two sentences are two sentences.** Where the Arabic joins them with «،» the English has a full stop.
- **The pages of management are translated** like every other.
- **The name of a thing stays one name,** as below.

| Arabic | English | |
|---|---|---|
| البيت | Albayt | The app's name. Never «the house» in the app |
| قُرآن | Quran | The place |
| ذِكر | Dhikr | The place |
| المرجعيات | Shelf | What the person kept |
| الفهرس | Index | |
| سورة ، الجزء ، الحزب ، ربع | surah, juz, hizb, quarter | Not translated |
| الآية | ayah, ayahs | Never «verse» |
| المصحف | the Mushaf | |
| علامة ، العلامات | bookmark, bookmarks | |
| مجموعة | collection | |
| ملاحظة | note | |
| تلاوة | recitation when it is heard, reading when it is the person's | |
| تلاوة اليوم | Daily reading | |
| ختمة | khatma | Not translated |
| الفجر ، الصباح ، المساء | Dawn, Morning, Evening | The three readings |
| إذاعة القرآن | Quran radio | |
| على الهواء | On air | |
| بث | live | «a live», «two lives», as people say it |
| قارئ | reciter | |
| مشرف ، مشرف أول ، مشرف عام | moderator, senior moderator, general supervisor | |
| حسابي | My account | |
| تنزيل ، التنزيلات | download, Downloads | |
| موضع سجدة | a place of prostration | |
