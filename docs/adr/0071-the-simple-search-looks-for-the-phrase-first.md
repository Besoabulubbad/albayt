# 0071 — The simple search looks for the phrase first, also when a word of it is wrong or not finished

- **Status:** accepted
- **Date:** 2027-01-01
- **Deciders:** the owner (what is wanted), engineering (how)
- **Tags:** search
- **Amends:** the ladder of [search-rules.md](../specs/search-rules.md) §5, as it was since 2 December 2026

## Context and problem statement

On 1 January 2027 the owner typed «ولا يعلم تأويله إلا الله» and «تأتون الرجال شهوة» in the simple search, and wrote: "It must be simpler … I get many unrelated verses." Later the same day: "I would like to prove the results and make sure that the search will know the intention of the reader and give them the results they are asking for."

What they met came from three places in the ladder:

1. **One word different lost the phrase.** The Mushaf has «وَمَا» where «ولا» was typed. Step 1 needs every word, so the search went on to ayahs that hold the words anywhere, in any form: two ayahs of يوسف, and not the one meant.
2. **An unfinished last word lost it too.** Step 1 read the last word as finished, so between «الرجال» and «شهوة» the list showed any ayah with both, البقرة ٢٨٢ among them.
3. **One letter after other words found nothing at all.**

The search was proven, and it was proven to follow rules that did not serve a person who remembers an ayah a little wrongly.

## Options considered

1. **Show fewer of the loose results.** Simple; it hides the wrong ayahs and still does not bring the right one.
2. **Order the loose results by how near they are.** The right ayah comes first, with many under it that have nothing to do with it, and the Mushaf's order is lost.
3. **A step of its own for the nearest phrase.** The typed words are read in order against each ayah, a mistake costs, and only the nearest ayahs are shown.

## Decision outcome

**Option 3,** with the last word read as the start of a word when nothing has it whole.

- **The phrase comes first.** In order: the words as typed; the phrase with one word in another form or a letter wrong; the words anywhere in the ayah; the phrase with a word wrong, missing or too many; then the wider steps as before.
- **Only the nearest are shown,** in the Mushaf's order. The page says that they are the nearest, and not what was typed.
- **The words apart are one tap away,** as before, and so is the nearest phrase where the words apart come first.
- **Nothing is guessed silently:** quoted words are still found exactly or not at all.
- **Counted twice, like every step,** and the meaning is now measured as well: words of every ayah, typed the ways people type them ([testing/search.md](../testing/search.md), "Intention").

### Consequences

- Good: an ayah remembered with one mistake is found, and the lists are short.
- Good: what a change of the rules does to the people who search can be read as a number.
- Bad: a phrase the Quran has nowhere now shows its nearest ayahs where it showed nothing. The line above them says so.
- Neutral: the engine reads up to some hundreds of ayahs against the phrase; `SearchSpeedTest` holds its time.
