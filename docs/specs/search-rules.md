# Search rules

The exact rules of the Quran search (design v8 `design/SEARCH-ENGINE.md`, ADR 0022). The engine (`core:quran` `QuranSearch`) implements them, and an independent oracle in the tests implements them again, separately, from this file. The two must agree on every query in the exhaustive suites. **If a rule here changes, both change in the same PR, and the golden numbers are recomputed.**

Where SEARCH-ENGINE.md is silent or contradicts itself, this file decides. Each such point is marked **(decided here)** and is listed in `docs/design-requests.md` for the designer.

## 1. The text searched

- **The matching text is Tanzil simple** (`core/quran/sources/quran-simple.txt`), split into words on spaces.
  - Pause marks (ۖ ۗ ۘ ۙ ۚ ۛ ۜ and the rest of U+06D6–U+06ED) and ۞ are not words.
  - In the first ayah of every surah except الفاتحة and التوبة, the leading basmala (4 words) is not part of the ayah.
  - These are the **content words**. Word ranges count them, 1-based (as `QuranText.words`).
- The **Mushaf words** are the printed page's words. A content word maps to the Mushaf word it is written in through `MushafAlignment` (يا / ويا / ها joined to the next word, «يا ابن أم», 37:130, 72:16). That mapping is proven on all 6,236 ayahs by `MushafAlignmentTest`.
- **Roots and lemmas** come from QUL morphology (`word-root.db`, `word-lemma.db`, ADR 0012). They are attached to Mushaf words, and through `MushafAlignment` to every content word of that Mushaf word. Three lemma links in the source point at ayah-end markers (13:5:26, 2:275:46, 4:176:51); they are ignored.
- **Slipped links are repaired (2026-12-22).** Checking the source against itself showed links that slipped onto a neighbouring word: «كَبُرَ» (10:71) linked to «كان», «حِزْبَهُ» (35:6) to «دعا». Every form of «كبر» then brought every «كان». The database build repairs them, in this order:
  1. **Roots:** one link is extra: 2:282:116 («وَإِن») has the root of the word after it («تَفْعَلُوا۟»). It is dropped.
  2. **Read by hand:** eight lemma links are on the wrong word and nothing else shows it: 4:162:19, 5:5:10, 5:5:13, 6:56:19, 28:79:12, 59:9:28, 60:10:24, 64:16:13. They are dropped.
  3. **Against the root:** a lemma's **main root** is the root most of its words have (no root counts as one; on a tie there is none). A link is dropped when the word's root is not its lemma's main root, unless the word is written with the lemma's letters (at least two, ا aside).
  4. **Filled in:** a word left without a lemma takes the one that the same drawing (pause marks aside) with the same root has everywhere else, if they all agree.
  5. **Under its own name (1 January 2027):** the source has no lemma «مَن» and puts its 835 words under «مِن». They are two words, and the Mushaf writes the vowel that tells them apart: a word of «مِن» whose first meem has a fatha («مَن», «أَفَمَن», «أَمَّن») is «مَن»; «مِمَّن» stays with «مِن». Seven «أَنَّمَآ» under «إِنّ» are «أَنّ» (8:28:2, 11:14:5, 13:19:3, 18:110:8, 21:108:5, 38:70:5, 41:6:8), and seven «لَمَّا» under «لَم» are «لَمَّا» (3:142:6, 9:16:5, 10:39:7, 38:8:13, 49:14:10, 62:3:3, 80:23:2). The proofs reach the same answer another way, from the source's stems.
- **A word's form is its lemma and its root together,** so «عاد» (the people, عود) and «عادٍ» (the transgressor, عدو) are two forms.

## 2. Normalisation (text and query, the same way)

`N(word)`:
1. Remove every combining mark (Unicode category Mn: tashkeel, shadda, sukun, the small alif U+0670, the small waw and ya), the tatweel ـ, and U+06D6–U+06ED.
2. أ إ آ ٱ become ا. ى and ئ become ي. ة becomes ه. ؤ becomes و. A standalone ء is removed.
3. Spaces are collapsed; Arabic-Indic and Latin digits are treated as the same.

**Every drawing of a word finds it (owner, 2026-12-02).** The Mushaf draws many words differently from ordinary spelling: الصلوة / الصلاة, الحيوة / الحياة, اليل / الليل, إسرءيل / إسرائيل, إبرهم / إبراهيم, الربوا / الربا, رحمت / رحمة. The engine does not keep a list of these; it takes every drawing from the texts it ships, word by word, and a typed word matches if it matches **any** drawing:
- the Tanzil simple word;
- the Mushaf's word (Digital Khatt, the printed page's text), when that Mushaf word is this one content word (a Mushaf word that joins two content words, such as «يا» with the next word, is found through the simple words);
- **the open taa (owner, 2026-12-02):** the Mushaf writes a closed list of nouns with ت where ordinary spelling has ة, and both texts keep it (رحمت الله، امرأت العزيز). This cannot be told from plurals (صلوٰت) or verb endings (أنزلت، لعنت) by letters, so the Uthmani list is written down: رحمت، نعمت، امرأت، سنت، لعنت، معصيت، كلمت، بقيت، قرت، فطرت، شجرت، جنت، ابنت، مرضات، غيابت، بينت. A word that is one of these, with attached letters in front, is also spelled with ة, **only when its lemma is that noun, or the word has no lemma in QUL's data** (مرضات at 4:114 and 66:1): so the verb «لَعَنَتْ» (7:38), whose lemma is لَعَنَ, is not touched. This gives **52 places**, pinned by a test.

QUL's «imlaei» word-by-word text was checked as a third drawing (2026-12-02): it agrees with the simple text on 77,059 of 77,432 words and keeps the open taa too, so it adds nothing and is not shipped.

On today's text, the Mushaf drawing alone adds 1,378 words whose drawings share no spelling with the simple text (530 distinct pairs). Every drawing of every word must find that word (tested on the whole Quran).

**The small alif is optional (decided here).** Over a ى it is how that letter is read and never a letter more: «إلى» is not «إليا», nor «الأولى» «أولياء» (2 January 2027). SEARCH-ENGINE §2 turns it into ا. But the simple text writes it in 3,330 places that people type without an alif: «على» (428), «ذلك» (280), «هذا» (190), «الرحمن» (157), «أولئك» (133), «لكن» (112), «إله» (73). Turning it into ا would make all of those unfindable as typed. So each text word has **variants**: one with the small alif removed, and one with it read as ا in its place (the text has at most one small alif per word, so at most two variants). A typed word matches the text word if it matches any variant. So «هذا» and «هاذا», and «السموات» and «السماوات», both find the word.

## 3. Words in the query

- The query is split on spaces after `N`. Empty words are dropped.
- **At most 10 words are used.** The result says when words were dropped.
- A query wrapped in «…» or "…" is **quoted**: step 1 only, never widened.
- A query that is a reference (§8) opens that place instead.
- **An empty query finds nothing.** A one-letter query is searched like any other, so the openings ص (38:1), ق (50:1) and ن (68:1) are found as written. Live results while typing start from the second letter; that is the screen's rule (C4), not the engine's.

## 4. How one typed word matches one text word

Let `q` be a typed word and `t` a text word, both normalised (`t` through its variants). **P** is the set of attached prefixes: nothing; one of و ف ب ك ل س; or one of the pairs Arabic joins, وب وك ول وس فب فك فل فس فو لب (2026-12-22: any two letters were allowed before, so «يمن» found «سليمان» as س + ل + يمن).

- **W1, as written (step 1; owner, 2026-12-02).** `t` = p + `q`, where p is in P («لل» is not a prefix). When `q` starts with ال and p ends with ل, `t` may also be p + ل + (`q` without ال); this is how ل + ال is written (للصابرين). So «عباد» does not find «للعباد» (ل + ال + عباد: the article was not typed).
  - Examples: «الصابرين» matches الصابرين، والصابرين، للصابرين، فالصابرين.
  - No endings, and no letters inside.
  - **A one-letter typed word matches only itself** (no letters in front): «ق» finds the opening of ق (50:1), not «فوق».
- **W2, with what is attached.** Let `b` be `q` with a leading ال or لل removed, if at least 2 letters remain; otherwise `b` = `q`. `t` matches in one of two ways:
  - **The word itself:** by W1, or `t` = p + a + `q`, where p is an attached prefix as in W1, and a is ال or لل. It is no article, and does not match, where the form at that place begins with ال itself («الذي» for «ذي»), unless `q` does too.
  - **The word changed:** `t` = p + a + `b` + s or p + a + `q` + s, where s is nothing, an attached pronoun (ه ها هم هما هن ك كم كن ي نا), or the accusative alif ا; **and it is the same word** (2 January 2027): at that place stands a form (§1) that also stands where `q` itself is found. Where the source gives that place no form, or gives `q` none anywhere, one root is enough. When `q` itself is nowhere in the Quran, the letters alone decide.
  - **The alif** after a typed ه, هم, كم or تم counts only where the word has two fathas: «إله» finds «إلها», and «عليه» does not find «عليها».
  - **A one-letter typed word matches only itself, as in W1.**
  - Examples: «صبر» matches صبر، الصبر، بالصبر، صبرا، صبرهم، فاصبر is **not** a match (اصبر ≠ صبر), and neither is صبروا (وا is not an attached pronoun).
  - **Why the same word:** letters alone made «ذلك» of «الذل», «إذا» of «إذ», «له» of «الله», «لهم» of «اللهم» and «الموتى» of «الموت». 961 of the Quran's 14,614 spellings brought a word that was not theirs, and «كل صيغها» brought all its forms with it.
- **W3, all forms (step 3).** Let L(`q`) be the forms (lemma and root, §1) of every text word in the Quran that matches `q` by W2, and every form whose lemma is spelled `q`, or `q` without ال («استضعف» is a dictionary form the Quran never writes so). `t` matches if it matches by W2, or its form is in L(`q`).
- **W4, root (step 4).** Let R(`q`) be the roots of every text word that matches `q` by W3. `t` matches if it matches by W3, or its root is in R(`q`).
- **W5, near spelling (step 5).** For a typed word of 4 or more letters, the **candidates** are the distinct spellings of the Quran's words (every drawing, §2) at Levenshtein distance exactly 1: one letter wrong, missing or extra. They are ordered by how many words are spelled so, most first, then by their letters. `t` matches if it matches any candidate by W2. Words shorter than 4 letters are never corrected.
- **Wp, a partial last word (while typing).** Let `b` be the typed word's bare form as in W2 (at least 2 letters). `t` matches if `t` = p + a + x, with p and a as in W2, and x **starts with** `b`. So «والصل» finds «والصلاة» before it is finished.

- **W1p, a last word begun (step 1, and a last word of one letter).** `t` = p + x, with p as in W1, and x **starts with** `q` as it was typed, one letter too; ل + ال is read as in W1. So «الرجال شه» finds «الرجال شهوة», and «وما يعلم ت» finds «وما يعلم تأويله» (1 January 2027).

By construction, W1 ⊆ W2 ⊆ W3 ⊆ W4 for the same `q` and `t`.

## 5. Smart search (the ladder)

For a query of words `q1…qn` (n ≥ 1):

| Step | Name | An ayah matches when | Highlighted |
|---|---|---|---|
| كما كُتبت | العبارة كما كتبتها | It has n adjacent words `t1…tn`, in order, with each `ti` matching `qi` by W1. For n ≥ 2, when no ayah in the place searched has them so, `tn` matches `qn` by W1p | the words of every such run |
| 1 | وما اتصل بها | It has n adjacent words `t1…tn`, in order, with each `ti` matching `qi` by W2. A last word that may not be finished: see "What is attached", below | the words of every such run |
| أقرب | أقرب عبارة | n ≥ 2, step 1 found nothing, and the ayah is among those nearest to the phrase (below) | every word that stands for a typed word in any reading of the least cost |
| 2 | الكلمات معًا | n ≥ 2, and every `qi` matches some word of the ayah by W2 (any order, anywhere) | every word matching any `qi` by W2 |
| 3 | بكل صيغها | The same, by W3 | by W3 |
| 4 | بالجذر | The same, by W4 | by W4 |
| 5 | أقرب نتيجة | The same, by W5 for each word that W4 cannot find anywhere in the Quran, and W2 for the others | by W5 / W2 |

- The engine runs the numbered steps in order and **stops at the first step with at least one ayah**.
- **What is attached (owner, 2 January 2027; [ADR 0075](../adr/0075-the-simple-search-shows-what-is-attached-first.md)).** A search shows the typed words with what is attached to them: «صبر» shows «الصبر», «بالصبر» and «صبرا» too. «كما كتبتها» is no step that is stopped at: it is the narrower reading, counted beside step 1, and every ayah of it is in step 1. Only a quoted query shows it by itself.
  - **One word:** W2. While it is being typed, and only when no ayah in the place searched has it by W2, by W1p and Wp too. So «قل» is not «قلوب», «صلو» already finds «صلوات», and «الس» «للسائل».
  - **Several words** stay in a row, each by W2: «صلاة فجر» finds «صلاة الفجر». When no ayah in the place searched has them in a row by W1, the last one matches by W1p and Wp too, finished or not.
- For n = 1 there is no step 2: one word with its attachments is step 1.
- **Step 5** runs only if steps 1–4 found nothing and the query is not quoted. A word is **corrected** when W4 finds it nowhere in the whole Quran and it has at least one candidate; every other word keeps W2. If no word is corrected, the result is **nothing found**. The result names, for each corrected word, its candidates in order («هل تقصد: الأنهار؟» shows the first).
- **The nearest phrase (owner, 1 January 2027; [ADR 0071](../adr/0071-the-simple-search-looks-for-the-phrase-first.md)).** The typed words are read against the ayah in order, beginning and ending at any of its words. A reading costs the sum of:
  - nothing for a typed word on a word it matches by W2. The last word also matches by Wp while it is being typed, and by W1p when it is one letter;
  - a half for one on a word it matches by W3. When W2 (with the last word's ways above) and W4 find the typed word nowhere in the Quran, it has candidates (W5) and it is not the word being typed, the half is for a word that matches any candidate by W2 instead;
  - one for a typed word on any other word, for a typed word left out, and for a word of the ayah passed over between two that are read.
  - **How far is near:** at most a half for 2 words, one for 3 or 4, two for 5 and more. An ayah is considered only when it holds, by the ways above, at least as many of the typed words as n less that number (rounded down).
  - **Only the ayahs of the least cost** in the place searched are the result.
  - **Where it stands in the ladder:** at a cost of a half or less it is the phrase itself, and comes **before** step 2. Farther, it comes **after** step 2 and before step 3, and only where it has an ayah that step 2 has not.
- **Quoted queries** are «كما كتبتها» and nothing else, and W1p is not used.
- **Partial last word (live typing):** while the reader is still typing, the last word matches by W2 or Wp at step 2 (by W2 or W1p when it is one letter after other words), and W3 and W4 widen from those matches. «كما كتبتها» is the same, and the last word is never corrected at step 5 (it is not finished).
- **The result reports:**
  - the step used and its ayahs;
  - the ayah count of «كما كتبتها» and at **every** step 1–4, and of the nearest phrase when it is in the ladder, whichever step was used, so the chips can show the step used, the narrower and the wider one (a quoted query reports «كما كتبتها» only), and step 5's count when it ran;
  - the corrected words (step 5);
  - the words dropped by the 10-word limit.
- **Places:** for one-word queries, the number of highlighted words.
- **Order:** Mushaf order (surah, then ayah). No ayah appears twice.

**What the app asks for (owner, 2026-12-22):** the simple search shows «كما كتبتها», step 1, the nearest phrase and step 2 with their counts, so it asks for a quicker answer (`everyCount = false`). Steps 3 and 4 are then looked up only when steps 1 and 2 find nothing. The step, the ayahs, the highlights and the corrections are the same as the full answer's; the proofs compare the two on every query. Every form and the root are chosen by the reader in «بحث متقدم» (§6).

## 6. Manual search (C7)

| Option | Values | Rule |
|---|---|---|
| الكلمات | العبارة كما هي / كل الكلمات / أي كلمة | phrase = step 1's adjacency; all = every word in the ayah; any = at least one |
| صيغ الكلمة | كما كتبتها / كل الصيغ / الجذر | W1 for a phrase or W2 otherwise / W3 / **WR** (below). A phrase with all forms or root uses W3 or WR per word, still adjacent |
| أين | كل القرآن / سورة / جزء / حزب / من آية إلى آية | a filter on the ayahs; the result equals the whole-Quran result filtered to it |
| استبعد | words | an ayah is dropped if any excluded word matches one of its words: by W2 (as typed), W3 or WR per the forms option, or exactly when «طابق التشكيل» is on. Exclusions never highlight |
| طابق التشكيل | on / off | **what was typed is checked, what was left out is not** (below); no affixes, no forms |

There is no widening in manual mode.

**WR, the root (2026-12-22).** Someone who picks «الجذر» types a root, and most roots are not words of the Quran:
- **A typed root** finds exactly the words of that root, and nothing spelled like it. A word is a typed root when its letters are a root's, every hamza (ء أ إ آ ؤ ئ) read as ا as QUL writes it, and otherwise after `N`.
- **It may be typed letter by letter:** three to five single letters (two while typing), apart («ص ب ر») or joined by - – . ، , / («ص-ب-ر»), are one root.
- **Any other word** is matched by W4: the roots of what it matches.
- The result names the roots it used, so the reader sees what was searched.

**«طابق التشكيل» (2026-12-22).** Before, a word typed without its marks found nothing, which is how nearly everyone types. Now, after tatweel and pause marks are removed, a text word (in any of its drawings) matches when it has the same number of letters and, letter by letter:
- **the letter** is the same, and a bare ا also stands for أ إ آ ٱ. ه is not ة, and ي is not ى;
- **every mark typed on it** is on the text's letter. A typed sukun also fits a letter with no vowel, tanween or shadda.

So «ملك» finds «مَلِك», «مُلْك» and «مَلَك»; «مُلك» finds only «مُلْك».

**While typing,** if the finished words find nothing, the last word is read as the start of a word: by Wp added to W2 (or W1 in a phrase) before W3 or W4; for the root, the roots that begin with its letters, or, when there are none, W4 from Wp; and with «طابق التشكيل», by its letters so far.

**When nothing is found** (not while typing), the result names the nearest spellings (§5, step 5) of each word that W4 finds nowhere, and the app offers what would find something: each choice relaxed alone, with its count.

## 7. Highlights and the Mushaf

- A highlight is a set of content-word ranges per ayah, merged and sorted, with no duplicates.
- Every range lies inside the ayah.
- On the printed page, a range covers every Mushaf word that contains any of its content words (`MushafAlignment.mushafPositions`).

## 8. References

All accepted forms, with Arabic-Indic or Latin digits, and with «:», «：» or a space between the numbers:

| Typed | Opens |
|---|---|
| `2:219`, `٢:٢١٩` | البقرة ٢١٩ |
| `البقرة ٢١٩`, `سورة البقرة ٢١٩`, `بقرة ٢١٩` | البقرة ٢١٩ |
| `البقرة ٢١٩–٢٢٠`, `2:219-220` (– or -) | the range |
| `ص ٥٦٢`, `صفحة ٥٦٢` | page 562 (1–604) |
| `٢٥٥`, `255` (a number alone; owner, 2026-12-22) | page 255 (1–604) |
| `الجزء ٢٩`, `جزء ٢٩` | juz 29 (1–30) |
| `الحزب ٥٧`, `حزب ٥٧` | hizb 57 (1–60) |
| a surah's name alone, with or without «سورة» and «ال» | that surah first, then any verse matches |

A reference that points nowhere (2:300, page 700, juz 31, a range that ends before it starts) is not a reference; the text is searched as words.

**«ص» followed by a number is a page (decided here):** «ص ٥» is page 5, not سورة ص ayah 5, which is typed «سورة ص ٥». «ص» alone is the surah.

The page, juz, hizb and surah words come from the app's strings (the parser carries no copy).

## 9. Golden numbers

Computed on the shipped text under these rules. Small results list their ayahs. The exhaustive suites check every word anyway; these are the numbers people quote.

| Query | Expected |
|---|---|
| يا ايها الذين امنوا | as typed: 89 ayahs in 20 surahs |
| يا أيها الناس | as typed: 20 ayahs in 9 surahs |
| الصابرين | as typed: 15 ayahs: 2:153, 2:155, 2:177, 2:249, 3:17, 3:142, 3:146, 8:46, 8:66, 16:126 (للصابرين), 21:85, 22:35, 33:35, 37:102, 47:31 |
| عباد | as typed: 15 ayahs: 7:194, 21:26, 25:63 (وعباد), 37:40, 37:74, 37:128, 37:160, 37:169, 39:10, 39:16, 39:17, 43:19, 43:68, 44:18, 76:6 |
| الصبر والصلاة | as typed: 2 ayahs, 2:45 and 2:153; counts as typed, then by step 2 / 2 / 4 / 7 |
| انهار جنه | as typed and step 1: 0, then step 2: 6 ayahs (2:266, 7:43, 13:35, 17:91, 29:58, 47:15); counts as typed, then by step 0 / 6 / 42 / 42 (the design's 42) |
| عباد | counts as typed, then by step 15 / 95 / 235 / 251; not «عبادة» (18:110), another word |
| صلاه | opens on «وما اتصل بها»: 63 ayahs, 67 places; counts as typed, then by step 1 / 63 / 78 / 90 |
| صبر | counts as typed, then by step 4 / 19 / 69 / 93 |
| صلاة فجر | with what is attached, in a row: 24:58 |
| عذاب اليم | as typed 46, with what is attached 66, the words together 70 |
| اللهم | 5 ayahs, none of them «لهم» |
| رحمة | as typed: 73 ayahs, including the open taa (7:56, 11:73…); counts as typed, then by step 73 / 79 / 140 / 313 |
| ق | as typed: 50:1 only |
| ولا يعلم تأويله إلا الله | the nearest phrase: 3:7 |
| تأتون الرجال شهوة | as typed: 7:81, 27:55 |
| الرجال شه | step 1, the last word begun: 7:81, 27:55 |
| لا إكراه بالدين / ادعوني أستجيب لكم | the nearest phrase: 2:256 / 40:60 |
| موسى فرعون هامان | step 2: 28:38, 29:39 |
| ٢:٢١٩ | opens البقرة ٢١٩ |

| «الجذر»: صبر, ص ب ر, ص-ب-ر, الصابرين | 103 words in 93 ayahs |
| «الجذر»: جبر / جحم (never written so) | 10 in 10 / 26 in 26 |
| «الجذر»: وفي | 66 words in 64 ayahs, none of them «وَفِي» (and in) |
| «كل الصيغ»: استضعف (a dictionary form) | 8 ayahs |
| «طابق التشكيل»: ملك / مُلك | 33 / 21 words |

Engine and oracle agree on every count above; the golden test pins them on Android and iOS.

## 10. Places, forms and roots in the study of a word

Written 1 January 2027 for «دراسة» (design v10, `STUDY.md`; [study.md](screens/study.md)). The search and the study say one number for one question.

- **A place («موضع») is one printed word.** Two in one ayah are two. A call that the Mushaf prints joined to its word, «يَٰقَوْمِ», is one place, though ordinary spelling writes two words: every content word of it is lit. Until this day the search counted such a place twice; its ayahs were always right.
- **A form, for the study, is a lemma with its marks, and its root.** The search reads letters, so a typed «علم» is «عَلِمَ» (382), «عِلْم» (105) and «عَلَّمَ» (41) at once. Whoever studies a form studies it by itself. 327 spellings of one root hold more than one form.
- **A form's name** is the lemma as the data writes it, without a shadda on its first letter, which is the article's doing: «دَّهْر» is «دَهْر». Three names then meet another of the same root, and are one form with it: 4,794 forms in all.
- **A root's forms** are listed the most frequent first, then by their letters. They add up to the root. 494 words have a root and no form in the data; where a root has such words they are the last of its list, as «بلا صيغة».
- **A word with neither** (3,308: «لَهُمْ», «هُوَ») is studied by the way it is written, the pause signs beside it aside.

Proven over the whole Quran by `WordStudyProof`, which counts everything a second time from the source files: every form's places; every root's places, equal to the search «الجذر»; its forms, which add up to it; the forms of one spelling, which are together what the search calls one form; and every word of every ayah, which is among the places its row opens and says their number.

## 11. The search of whoever studies

Written 1 January 2027 for «بحث متقدم» of «دراسة» (design v10, `STUDY.md` §4.5, §5.2, §5.4, §5.5; ADR 0070). §6 stays as it is for a phone where «دراسة» is closed.

**A word of the search** is what was typed in one field, by one way («بأي صورة»). Several words in one field are a phrase: they stand in a row, each taken by that way.

| «بأي صورة» | Rule |
|---|---|
| كما كتبتها | W1 (§4) |
| بتشكيلها | «طابق التشكيل» (§6): what was typed is checked |
| كما رُسمت في المصحف | its letters as the Mushaf writes them (below) |
| كل صيغها | W3 |
| الجذر كله | WR (§6) |

**A typed ة is a ة.** The simple search takes it for ه too, since people type one for the other; so «الزكاة» found «زَكَّىٰهَا», and with «كل صيغها» all of that verb. Here a word that ends with a typed ة is found where the text has a ة or a ت at its end, before its forms or its root are looked for. Where no word is written so, it is taken for both.

**Counted and lit by the printed word**, as in §10. A match lights the whole printed words it is in, and distances are counted in printed words.

**How a written shape is read.** From the Mushaf's own word (Digital Khatt) every mark is taken off. A hamza is a letter here and stays, though that text sets it as a mark: with its letter it is أ إ ؤ ئ, and over no letter it stands by itself, drawn «ـٔ». The small waw and ya after a word, the signs of a quarter and a sajda, and the stroke under a small letter are not letters.

- **The whole shape** is the printed word so read: «ٱلصلوة», «للصلوة».
- **The word's own shape** is the part of it where its stem's letters stand: «صلوة». It is cut from the Mushaf's word, since the data writes its stems otherwise (ٱ as ا, ي as ى): 7,983 of 77,427 stems are not in their word letter for letter, and with those two taken for one, all are but three. Where the stem is not in its word, the whole word is its own shape.
- **One written word of one form has one own shape.** The data cuts some in two ways, «ألا» whole and as «لا» after «أ». It is taken as most of its places are cut, and the longer where two are even.

**«كما رُسمت في المصحف».** The typed word, its marks aside, is a printed word when it is its last letters, each the same, and only attached letters stand in front, by W1's rule (ل before the article writes لل). A typed bare ا also stands for ٱ أ إ آ, and a typed ء for a hamza over no letter. When it finds nothing, the whole shapes of the places that W1 finds are named, the most frequent first. The page offers each with the places a press of it finds, and leaves out one whose places another already finds: «ٱلصلوة» is offered with 65, and «وٱلصلوة» is not offered.

**«صلتها بالأولى».** Each added word is tied to the first.

| Choice | Rule |
|---|---|
| في الآية نفسها | it matches in the ayah |
| تليها مباشرة | it begins at the printed word after the first ends, or goes on inside the same printed word («يا» then «قوم») |
| قريبة منها ، حتى خمس كلمات | it begins within five printed words after the first ends, or ends within five before it begins |
| في آيتين متتاليتين | it matches in the ayah, or in the one before or after it in the same surah. The ayah of the first word is the result; the other is drawn with it when the word is not in the result itself |
| أي منهما | the ayah is found if either is in it |

An ayah is found when one and the same place of the first word stands where «موضعها في الآية» asks (its first or last printed word being the ayah's) and has every «تليها» and «قريبة» it was asked for, and the ayah has the rest; or when it has a word tied by «أي منهما». Then an ayah that holds the word of «دون كلمة», taken by its own way, is left out, and «أين» is a filter on what is left.

**The places** of a search, which are counted, grouped, walked and lit in a group, are those of the first word and of the words tied by «أي منهما». «حسب الصيغة» groups them by their form, «حسب الرسم» by the word's own shape: most places first, then by letters. Each place is in one group.

| Query | Expected |
|---|---|
| «الصلوة» كما رُسمت / «الصلاة» كما رُسمت | 65 places / none; the Mushaf's writing is «ٱلصلوة» (58) |
| الصلاة + الزكاة, كل صيغها, in one ayah | 26 ayahs |
| the form «صَلَوٰة» | صلوة 67, صلات 9, صلوت 7 |

Proven over the whole Quran by `StudySearchProof` against `StudyOracle`, written a second time from this page: every one of the 14,867 whole shapes, searched; every shape of every form, equal to the search of it and adding up to the form; every form and root, equal to the search; every word as typed and by its marks; and 8,000 searches at random of up to four words, by every way, tie, place and exclusion.

## 12. Words together, and ayahs alike

Written 1 January 2027 for «الجوار», «قارن كلمتين» and «المتشابهة» of «دراسة» (design v10, `STUDY.md` §5.3; ADR 0072). Everything is counted in printed words and places, as in §10.

**What stands beside a form («الجوار»)**, over all its places:

- **«قبلها مباشرة»:** the printed word right before it in the same ayah. A place that begins its ayah counts «أول الآية».
- **«بعدها مباشرة»:** the printed word right after it. A place that ends its ayah counts «آخر الآية». So each of these two lists adds up to the form's places.
- **«معها في الآية»:** every other form that has a root and stands in the same ayah, once for each ayah, however often either is in it. Forms without a root («مِن», «فِى») are in nearly every ayah and are left out here alone.
- **A neighbour's name** is its form; where the data gives it none, its whole shape as the Mushaf draws it (§11).
- **Order:** the most frequent first, then by letters.
- **A row opens** the places of the form that stand so, with both words lit.

**Two words compared («قارن كلمتين»).** Each word is taken by one way, the same for both. Three searches of §11 part the ayahs: both words in one ayah («معًا»), the first without the second, the second without the first. No ayah is in two of them, and together they are every ayah of either word.

**Ayahs alike («المتشابهة»).** Two ayahs are alike when they share **four words or more in a row**, equal by letters (§2), counted as the text's words are. The runs are found when the database is built:

- A **run** is as long as the two ayahs agree, on both sides. Each run is listed once, with every place it stands.
- The ayahs like an ayah are those that share any run with it: the longest first, then in the Mushaf's order. What is shared is lit in both, whole runs joined where they meet.
- **All the Quran's runs** are listed the longest first, then by where each first stands: 2,181 of them, the longest of 24 words.

What this does not find is said on the page by its own name, «أربع كلمات متتابعة»: two ayahs that differ by a word in every three are not listed as alike.

| Query | Expected |
|---|---|
| «صَلَوٰة», 83 places: before it | «أَقَامَ» 39, «عَلَىٰ» 6, «إِنّ» 4 |
| after it | «ءَاتَى» 19, «إِنّ» 5, then those with 3, «مِن» among them |
| with it in the ayah | «ٱللَّه» 41, «أَقَامَ» 40, «زَكَوٰة» 26 |
| «الصلاة» and «الزكاة», كل صيغها | 26 ayahs together, 52 the first alone, 6 the second alone |
| like البقرة ٤٣ | النور ٥٦, البقرة ١١٠, البقرة ٨٣, النساء ٧٧, المزمل ٢٠ |

Proven over the whole Quran by `WordsTogetherProof`, from the source files: the three lists of every one of the 4,794 forms, 359,892 rows, and the places 290,279 of them open (of the forms with more than 200 places, the first twenty rows of «معها في الآية» are opened); the first rows of every form against the search that asks the same, 20,547 pairs; 3,000 pairs of words compared; the ayahs like every ayah; and every run with every place, found a second time another way.
