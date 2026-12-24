# 0046 — The month can be counted from the full moon

- **Status:** accepted
- **Date:** 2026-12-24
- **Deciders:** the owner
- **Tags:** moon, calendar, settings

## Context and problem statement

The app counts the nights of a month by one rule (DESIGN DECISIONS #6, kept by the owner on 23 December 2026): night 1 is the first evening after the conjunction on which the moon sets after the sun at the person's city.

On 24 December, with the Moon page finished, the owner asked for a second way to count, chosen in الإعدادات: from the full moon. In his words: "set the beginning of the month by the full moon and calculate based on it day 1"; then, more exactly, «اول ليلة تناقص بعد اخر اكثر اكتمال للقمر ، يعني بس اليوم يدخل او ما يبدا يتناقص». He asked that it be studied first, to know which night is day 1.

## The study

The app's own engine was run over the 64 full moons from December 2026 to December 2031, at Amman, Mecca, Jakarta, Istanbul, London, Sydney and Stockholm.

- **Two moments are called the full moon.** The moment the lit part of the moon's face is greatest, and the moment the moon is opposite the sun along the sun's road, which is what calendars print. They are up to 33 minutes apart (19 on average), because the moon is seldom exactly on that road. Which one is meant changes day 1 in at most one month of the 64 at a city.
- **By "the first sunset after the fullest moment", a month always has 29 or 30 nights,** at every one of the seven cities. The app's own count gives 28 to 33 nights far in the north, and no answer at all in some months at Stockholm; this count has an answer wherever the sun sets every day.
- **The one case to know.** In about a quarter of months (13 to 18 of 64, by city) the moon is fullest by day, some hours before a sunset. The night that follows is then already night 1, and its moon looks fuller than the night before's: in Amman on Friday 22 January 2027 the moon is fullest at 3:18 in the afternoon; Thursday night it was 99.3% lit and growing, Friday night it is 99.8% and waning.
- **Against the app's own count,** night 1 falls on its night 14 to 17, most often 15 or 16.

## Decision outcome

> **The naming below was replaced the same day by ADR 0047:** a month, by either count, is named by its order in the year (ذو الحجة for December). The rule for night 1 stands as written here.

The owner, 24 December 2026, with the study in front of him: build it, by the rule as described, with a name and a number. On the name he first said "take the name with you", and then, seeing it on the page: "we need to present the real month name, not the Hijri calendar that keeps changing each year". Asked which, he chose the month of the common calendar that most of the month's nights fall in, and that the app's own count keeps its names.

- **A choice in الإعدادات, «بداية الشهر»:** «من الهلال», the app's own count and the default, or «من البدر».
- **From the full moon, night 1 begins at the first sunset at or after the moment the moon is fullest,** where fullest is the moment the lit part is greatest. The moon is waning through all of night 1, and the fullest moon is in the month's last night. This holds also in the months where night 1's moon looks fuller than the night before's.
- **Counted from the full moon, a month goes by the month of the common calendar most of its nights fall in:** «الليلة ٢٩ من ديسمبر» on 23 December 2026 in Amman, for the month that runs from 25 November to 24 December. It is the month its middle falls in, by the place's own sun time. A year has twelve or thirteen such months, so now and then two months in a row carry one name, or a short month of the calendar is passed over; over the 64 months studied a name never moved by more than two.
- **The app's own count keeps the names of the lunar year** («الليلة ١٥ من رجب»).
- **Everything that counts nights follows the choice:** the head of the main page, tonight's page, the month with its named nights, the week of moonrises, and the reminders.
- **Nothing the sky gives changes with it:** the moon's rise, set and place, how much is lit, the moment it is full, the crescent's evening and its facts, the eclipses.
- **The crescent stays the app's own rule** under either count: the first evening the moon sets after the sun. Counted from the full moon that evening is in the middle of the month, so the crescent's page says «الهلال أول مساء يغرب فيه القمر بعد الشمس.» where it said «الليلة ١ عندنا…», and the crescent's reminder is titled «هلال شعبان الليلة» where it was «الليلة ١ من شعبان».
- **The choice is kept on the phone** and sent nowhere.

This keeps the decision of 23 December as the default, and adds the person's own choice beside it.

## Consequences

- **Good:** a person who counts from the full moon sees their own count everywhere, with the sky's numbers untouched.
- **Good:** this count has an answer, and months of 29 or 30 nights, far in the north where the app's own count does not.
- **To know:** the app still shows the sky, not a ruling. Neither count says a month has begun for worship.
- **To know:** the same evening has two names by the two counts («الليلة ١٥ من رجب» and «الليلة ٢٩ من ديسمبر» on 23 December 2026 in Amman). Each page that counts says which count it is by, in its one line about the count.
- **How it is built:** the engine (`core:astronomy`) asks how the person counts each time it counts a night (`MonthCountSource`); `FullMoonCount` holds the rule; `MonthCountStore` (`core:data`) keeps the choice. The crescent's evenings ask for the app's own count by name.

## Confirmation

- `FullMoonCountTest`: the board's evening by hand; over the 64 full moons at the seven cities, every month begins at the first sunset after the fullest moment, has 29 or 30 nights, ends where the next begins, has its full moon in its last night, and goes by the calendar month its middle falls in; the fullest moment is a maximum of the lit part, within 40 minutes of the opposition; the crescent, the moon and its path are the same under both counts.
- `MoonJourneyTest`: the choice made in الإعدادات over the real engine, each page read by it, and back.

## Links

- ADR 0036 (design v10), ADR 0045 (reminders).
- `docs/specs/screens.md`, "How the month is counted".
