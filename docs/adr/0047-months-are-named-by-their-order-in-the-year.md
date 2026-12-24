# 0047 — The moon's months are named by their order in the year

- **Status:** accepted
- **Date:** 2026-12-24
- **Deciders:** the owner
- **Tags:** moon, calendar, copy

## Context and problem statement

The app named a month of the moon as the Islamic calendar does: the month that follows its conjunction («الليلة ١٥ من رجب» on 23 December 2026, as the design's board draws it; DESIGN-ANSWERS-v10, "the month's known name, no year"). That calendar's year is about eleven days shorter than the sun's, so each of its months moves earlier every year.

On 24 December 2026 the owner, looking at the Moon page on his phone, asked why it said رجب: «مو المفروض احنا ذو الحجة؟ … ذو الحجة ترتيبه ١٢ as December». Earlier the same day he had said: "we need to present the real month name, not the Hijri calendar that keeps changing each year", and that the name must be the same whether the month is counted from the crescent or from the full moon (ADR 0046), "just the beginning different".

## What the owner was told before he chose

That this is not how the Islamic calendar works: by it, that evening is in رجب 1448; ذو الحجة, the month of Hajj, was in May and June 2026 and comes next in May 2027; رمضان 1448 is in February and March 2027. Tied to the common calendar by order, the app will show «رمضان» every September and «ذو الحجة» every December, while fasting and Hajj are in other months, and people may read the app as wrong about them.

He was offered three namings with a preview of each: the Islamic calendar's own months (the recommendation), the common calendar's names (يناير … ديسمبر), or the twelve Arabic names by order. The third preview said "Does NOT match the Islamic calendar".

## Decision outcome

**The twelve Arabic names by their order,** in both ways of counting the month.

- **محرم is the first month of the year and ذو الحجة the twelfth,** each tied to the month of the common calendar with the same number: محرم to January, رمضان to September, ذو الحجة to December.
- **A month of the moon takes the name of the calendar month its middle falls in,** which is the one most of its nights are in. The middle is taken by the place's own sun time, so no time zone is needed.
- **The same naming by either count** (ADR 0046): counted from the crescent, 23 December 2026 in Amman is «الليلة ١٥ من ذو الحجة»; counted from the full moon it is «الليلة ٢٩ من ذو الحجة», and the night after the full moon is «الليلة ١ من محرم».
- **The crescent is named the same way:** «هلال محرم» for the crescent of 8 January 2027.
- **The pages say so.** The month's page and الإعدادات each carry one line: the name is by its order in the year, and is not the Hijri calendar. This line is engineering's addition, so that nobody takes the app's «رمضان» for the month of fasting; it stays unless the owner removes it.
- **A year has twelve or thirteen months of the moon,** so by this naming two months in a row now and then carry one name, or a short month of the calendar is passed over. Over the months tested a name never moved by more than two.

This replaces the naming of DESIGN DECISIONS #6 and of the design's answers ("the month's known name"), and the two namings ADR 0046 passed through the same day.

## Consequences

- **What the owner wanted:** the names stand still through the years, and December is always ذو الحجة.
- **Bad, and known to the owner:** the app's month names no longer match the Islamic calendar. A person who reads «رمضان» in September, or looks for the nights of ذو الحجة in May, is told only by one line on two pages that these are not the calendar's months.
- **The app still shows the sky, not a ruling.** It says nothing about when a month begins for worship; this decision makes that more important to keep.
- **The Islamic calendar's month is still computed** (`HijriMonth.of`, held to the published calendar from 1900 to 2076), and is not shown. If the owner reverses this decision, nothing has to be rebuilt.
- **The designer's board no longer matches** the app on every month name.

## Confirmation

- `FullMoonCountTest`: by either count a month is named by the calendar month its middle falls in, at seven cities over five years; December is ذو الحجة, January محرم, September رمضان.
- `HijriMonthReferenceTest`: the conjunction a night's month follows still gives the published month of the Islamic calendar.
- `MoonJourneyTest`: every page that names a month, over the real engine.

## Links

- ADR 0046 (the month counted from the full moon), ADR 0036 (design v10).
- `core/astronomy/src/commonMain/kotlin/app/albayt/core/astronomy/MonthNames.kt`
