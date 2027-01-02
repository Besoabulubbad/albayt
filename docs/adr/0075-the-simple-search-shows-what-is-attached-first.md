# 0075 — The simple search shows the words with what is attached to them

- **Status:** accepted
- **Date:** 2027-01-02
- **Deciders:** the owner (what is wanted), engineering (how, and the rule for several words)
- **Tags:** search
- **Amends:** the ladder of [search-rules.md](../specs/search-rules.md) §5, and [0071](0071-the-simple-search-looks-for-the-phrase-first.md)

## Context and problem statement

On 2 January 2027 the owner searched for «صلاه». The page opened on «كما كتبتها» with one ayah, and «وما اتصل بها» beside it with 63. The owner wrote: "I prefer to see ما اتصل بها as default. For all searches."

For one word that reading exists. For several words it did not: the only wider reading was «الكلمات معًا», the words anywhere in an ayah, and ADR 0071 was written the day before because those are not what a person means.

## Options considered

1. **One word only.** Several words stay as they were. It is not "all searches".
2. **The wider reading there is, for all.** «الكلمات معًا» would come first for several words, and bring back the unrelated ayahs of ADR 0071.
3. **The same reading for several words too:** they stay in a row, and each may have something attached to it.

## Decision outcome

**Option 3.**

- **What is attached** is what the rules already call so (W2): و ف ب ك ل س, the article, a pronoun and the accusative alif. It is not every form of the word, which is «بحث متقدم».
- **It stays the same word.** The rule went by letters alone, which was a small fault behind a chip and would be a large one in front: «اللهم» brought every «لهم», «الذل» every «ذلك», «إذ» every «إذا». An ending, or a typed article taken off, now counts only where the morphology says that the word found is the word typed. The same rule stands under «كل صيغها» and «الجذر», so these are mended with it.
- **«كما كتبتها» is one tap away** with its count, where it holds fewer ayahs; «الكلمات معًا» after it, where the words apart are in more.
- **The chips stand from the narrowest to the widest,** so the chosen one may stand second.
- **A word being typed** is read as the start of a longer word only when no ayah has it with its attachments. Before, «وما اتصل بها» counted «قلوب» while «قل» was in the field.
- **Words between quotation marks** are still found exactly, or not at all.

### Consequences

- Good: a search shows every ayah a person would call an ayah of that word, at once.
- Good: the chips and the count of places say the same while a word is typed and after the search key is pressed.
- Bad: the lists are longer. A word whose letters are also another word's («عالمين») still brings both.
- Neutral: a feminine or a plural is another word here: «واحدة» is not brought by «واحد». «كل صيغها» brings them.
- Neutral: «أقرب عبارة» comes less often, since a phrase that differs only by an attached letter is now found in a row.

### Confirmation

The whole-Quran proofs hold every reading a chip opens against the oracle, not only the one shown first; and the measure of intention is run again ([testing/search.md](../testing/search.md)).
