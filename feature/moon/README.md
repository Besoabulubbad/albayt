# `:feature:moon`

The Moon page (design v10 H4 to H10). Built so far: tonight (H4) and the city (H4b). The page is always dark. The month, the next crescent, where the moon is now, the moon with the sun, why it changes, the notable moments and the reminders each come as their own version; the order is in [docs/specs/moon-pages-map.md](../../docs/specs/moon-pages-map.md).

Every number is computed on the phone by `core:astronomy`, reached through the use cases of `core:domain` (`GetMoonTonight`, `CityChoice`). The chosen city is kept on the phone and never sent anywhere.

Contract and allowed dependencies: [docs/architecture/modules.md](../../docs/architecture/modules.md).
