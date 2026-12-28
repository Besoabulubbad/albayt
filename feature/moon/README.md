# `:feature:moon`

The Moon page (design v10 H4 to H10), always dark: tonight (H4) and the city (H4b), the month (H5), the next crescent (H6), where the moon is now (H7), the moon with the sun (H8), why it changes (H9), the notable moments (H10), and the reminders (H4c). What each shows and why: [docs/specs/screens/moon.md](../../docs/specs/screens/moon.md).

Every number is computed on the phone by `core:astronomy`, reached through the use cases of `core:domain` (`GetMoonTonight`, `CityChoice`). The chosen city is kept on the phone and never sent anywhere.

Contract and allowed dependencies: [docs/architecture/modules.md](../../docs/architecture/modules.md).
