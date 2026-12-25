# 0050 — A verse in a list and a surah's name are shown in one of three forms, printed by default

- **Status:** accepted
- **Date:** 2026-12-24
- **Deciders:** the owner
- **Tags:** search, quran-text, settings
- **Amends:** [0036](0036-design-v10-final.md) ("every verse keeps its printed shape wherever it appears"), for the list of search results only

## Context and problem statement

ADR 0036 holds the owner's ruling of 23 December 2026: wherever a verse appears it is drawn in its printed shape, with the 1405H page fonts. Stage 2 was about to redraw the search's results that way (design v10, Q6).

On 24 December the owner searched «رحمن» on his phone and set the result beside the same search in another Quran app, whose results are plain text in flat rows. He wrote: "For search results in printed shape I want this as an option in settings, and the default normal results. Look how easy to read the results [there]. I want it to be easier in both the printed result and normal one."

A list of results is read differently from a page: the eye runs down many verses looking for one. The printed shape is the right way to read a verse; it is not the quickest way to find one among sixty.

## What the owner was asked

The app holds each verse in ordinary spelling with its vowel marks (Tanzil's simple text). The other app shows results without the marks. He was shown both, and told that leaving the marks out means showing the Quran's words in the app with their vowels hidden. He chose to let the person choose.

## Decision

- **Three forms, chosen in الإعدادات in one group:**
  1. **«رسم المصحف»**, the default (see "The default, and surah names" below): the printed shape, each word in its page's font.
  2. **«نص مشكول»:** the verse's ordinary text as the data holds it.
  3. **«نص بلا تشكيل»:** the verse's ordinary text with its vowel marks hidden.
- **Easier to read in every form:** flat rows from side to side with a hairline between them, no cards; the count once, at the top; under each verse one short line saying where it is; the matched words clearly lit.
- **What «نص بلا تشكيل» may and may not do.** It is the same text as «نص مشكول» with marks hidden, never another text and never typed. Only combining marks are hidden: the vowel marks and tanwin, the dagger alif, and the Quran's annotation marks. No letter is removed or changed, no word joined or split. This is proven over all 6236 verses by a test. A screen reader hears the marked text in every form.
- **The verse is whole in every form,** never cut, and the lit words are the search engine's own ranges in all three.
- **The same choice rules every list of verses** (the owner, later the same day, asked how a verse should look in the lists still to come: a collection's verses, the places of a root, similar verses. He chose "the same setting everywhere"). So the setting is not the search's alone: wherever the app lists verses to be looked through, it draws them in the form the person chose. Its group in الإعدادات is named for that, not for the search.
- **The default, and surah names** (the owner, the same evening, with a picture of the index on his phone: "for the setting for search results we want the setting to affect also surah names, and by default will be the drawn. And if someone does not want it can switch it to normal. All of them one setting." Asked whether that also makes search results start in the printed shape, against his choice of the morning, he answered yes). So:
  - **One setting, three values, and it starts on «رسم المصحف».** The morning's default, «نص بلا تشكيل», is withdrawn. A person who finds the drawn shapes hard to read changes one thing and both change.
  - **A surah's name follows it.** In «رسم المصحف» the name is drawn in the surah-names font, as the index draws it today. In the two text forms it is the surah's name in ordinary letters, in the app's own text font; the two text forms show a name alike.
  - **Where:** wherever the app names a surah by itself, as a title, outside the Mushaf's page: the rows of the index today, and a surah's own row in the lists still to come. The band at a surah's head on the Mushaf's page is part of the page and stays as printed.
  - **Inside a line of words the name stays in ordinary letters, in every form** (engineering, 25 December 2026, on building it): the line under a search result, a typed place, the player's caption, the reader's bars, a row of «التنزيلات». A name in the names font is a drawing as tall as a title; set among words it would break the line it stands in, and no design draws it there. This narrows the owner's "also surah names" to the place his picture showed, the index. It is told to him, and is his to widen.
  - A screen reader hears the same name in every form.
- **Everywhere else the rule of ADR 0036 stands:** the Mushaf's page, a verse shown by itself (a quoted verse, the verse of a study page's head), a shared or copied verse. Opening a verse from a list shows the Mushaf's page as printed.
- **The search itself does not change:** what is found, in what order and how it is counted are the rules page's, and the proofs run as before.

## Consequences

- Good: a person finds a verse faster, and reads it in the printed shape the moment they open it.
- Good: the plain forms need no page font, so results show at once on a phone that has not fetched the fonts yet.
- Bad: with the printed shape as the default, a list of results needs the page fonts of every page it shows. Until they are on the phone Digital Khatt draws the verse (ADR 0036), and the time to show results is measured in this form, the one most people will see.
- Bad: in the form «نص بلا تشكيل» the app shows the Quran's words without their vowels. The limits above are what keeps that from becoming a different text, and they are tested, not promised.
- Bad: three forms to draw, test and keep in step.
- The other app's count for the same word differs from ours («١٧٥ نتيجة» against «٥٩ موضعًا في ٥٨ آية»). It also finds the letters inside longer words and counts the basmala at the head of each surah. Ours counts the word, by the rules page; that is not changed here.

## Confirmation

- A test over the whole Quran: the first form holds no combining mark, is a pure filter of the second, and has the same number of words in every verse.
- The drawing test of `docs/testing/search.md`: the words lit on screen are the engine's, in all three forms.
- The whole-Quran search proofs, with 0 problems, on the change that builds this.
- Pictures of the results in each form, of the index and the other places of a surah's name in the drawn and the plain form, and of the setting with each choice.
- The speed of the results measured in the printed form.

## Links

- ADR [0036](0036-design-v10-final.md), [0033](0033-one-printing-1405.md); `docs/specs/search-rules.md`; `docs/testing/search.md`
