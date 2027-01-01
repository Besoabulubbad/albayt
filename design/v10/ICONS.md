# البيت v10: icons

Every icon on the board, what it means, the screens it is on, and the nearest Lucide name. The board's shapes were drawn by hand in the Lucide style, so use the Lucide icon of that name. Six sizes, in `tokens.json` under `size`: 14 inside a pill or a line of meta, 16 inside a chip or at the end of a row, 18 inside a row, 20 by default, 22 in the top bar and on the stage, 28 inside a big round button. Stroke 1.75, round caps and joins, in the text colour unless a screen says otherwise.

Rules: an icon never stands alone for a main action; it has a label, or a spoken label for TalkBack and VoiceOver. Arrows are mirrored for Arabic: back points right, forward points left. Yellow fills an icon's background only for what is happening now.

| Lucide name | Meaning | Screens |
|---|---|---|
| `alarm-clock` | A recitation that calls as an alarm, the alarm's own settings | T1, T3, T4, T4b, T7 |
| `arrow-left-right` | «قارن كلمتين» | Q1c, Q7a, Q9e |
| `arrow-right` | Back (points right in Arabic) | H4, H4b, H4c, H5, H6, H7, H8, H9, H10, Q1, Q1b, Q1c, Q6, Q6b, Q6c, Q2, Q3, Q3b, Q3c, Q3d, Q4, Q4b, Q8, Q8b, Q8c, C1, C1b, C2, C3, C4, C4b, C5, Q8L, Q5, Q10, Q10b, Q7, Q7a, Q7b, Q7c, Q7e, Q9, Q9b, Q9c, Q9d, Q9e, E1, E2, W2, W2d, W2b, W2c, X1, E3, T1, T0, T2, T3, T4, T4b, T7, T8, R1, R2, R3, L3a, L3c, L3k, L3d, L3e, L3f, L3g, L3h, L4a, L4b, L4c, L5, L3i, L3j, L4d, L4e, L4f, L4g, L4h, L4i, L6, L6a, L6e, L6b, L6c, L6d, X2, M1, M2, M2b, M3, M3b, M4, M5, M6, M7, M8, S0, S1, S2, S2b, S2c, A1, A1b, A1c, A1d, A2, A3, A3b, U7, U8, A4b, A5, A6, A6b, A7, A8, A9, E4, O1, O2, O3, O3b, O4, O4b, O4c, O5, O6, O7, O8, O8b, Z3, Z4, Z5, Z6, Z7, Z8, Z9, Z10, K4, P1, P2, P3, V1, V2, V4, V5, V6 |
| `audio-lines` | «تتبّع الصوت» in a clip | V2 |
| `ban` | احجب | L4e |
| `bell` | Remind me, notifications | H4, H4b, H4c, H10, W2, W2d, W2b, X1, T1, T0, L5, L6d, S0, O8b |
| `book-open` | قُرآن, the Mushaf, open a surah | H1, H1b, H1c, H1d, H1e, H1f, U1, U2, U3, U5, Q6, Q6b, W2e, T3, T4, T4b, T7, R1, R2, R3, L3c, L3k, S4, S5, S6, S6b, A3b, A4, A8, Z1, K2, G5, V2 |
| `bookmark` | علامة | Q1c, Q3, Q3c, Q8, Q8c, A1, A1b, K3, K5, G5 |
| `calendar` | A date, the schedule | H4, H4b, H4c, L5, A3b |
| `check` | Done, chosen, sent | Q3d, Q10, T1, L3f, L3g, L5, L6e, M3, M3b, S2, S2b, S2c, A2, A3, U7, U8, O1, Z9 |
| `chevron-down` | Opens a list, next | C1, L3d, L3e, L4b, L4g, L4h, L4i, M1, M2, M2b, M3, M3b, M4, M8 |
| `chevron-left` | Opens the next place (points left in Arabic) | H4, H4b, H4c, H5, Q1c, Q6, Q6b, Q3b, Q8, Q8b, Q8c, C1b, C3, C4, C5, Q8L, Q5, Q7, Q7a, Q7b, Q7e, Q9, Q9e, E2, T0, T4, T4b, T7, R1, R2, R3, L5, S1, S6, S6b, D1, D2, A1, A1b, A3, A3b, U7, A6, A8, O1, O2, O3, O3b, O8, O8b, Z9, K2, G8, V1, V2 |
| `chevron-right` | The ayah or page before | H5, Q8, Q8b, Q8c, C5, D1, D2 |
| `chevron-up` | Closes a list, before | M1, M2, M2b, M3, M3b |
| `chevrons-up-down` | «السياق»: open or close the ayahs around a place | Q8, Q8b, Q8c, C5 |
| `clock` | A time, a recent search | H4, H4b, H4c, Q6c, O2 |
| `contrast` | Appearance: light and dark | not on a screen now |
| `copy` | انسخ | Q3, Q3c, A1, A1b, K3, V1 |
| `download` | التنزيلات, download | U1, U2, Q10, U8, V5 |
| `ear` | Listeners, listening | M3, S2, S2b, S2c, S3, S3b, S3c, S3d, S3f, D1, D2 |
| `ellipsis` | المزيد | Q3, Q3c, K3 |
| `ellipsis-vertical` | The ⋮ menu | Q1, Q1b, Q1c, Q2, Q3, Q3b, Q3c, Q3d, Q4, Q4b, C1, C1b, C2, C3, C4, C4b, C5, Q8L, Q5, Q10b, Q9, Q9b, Q9c, Q9d, Q9e, T2, L4a, L4b, L4c, L3j, L4e, L4f, L4g, L4h, L4i, L6b, L6c, X2, M5, M6, M7, M8, S3d, S5, D2, A1d, Z4, Z8, Z10, K4, K6, V1 |
| `equal-approximately` | «الآيات المتشابهة» | Q1c, Q9e |
| `external-link` | Leaves the app | not on a screen now |
| `eye` | Show an ayah to listeners, تأويل | H4, H4b, H4c, L3d, L3e, S3b, Z5 |
| `film` | «مقطع فيديو» | V1 |
| `flag` | بلّغ, البلاغات | L4e, M1, M2, M2b, M3, M3b |
| `hand` | Ask to join the live | L3a, L3c, L3k, L3d, L3e, L3f, L3g, L3h, L4a, L4b, L3i, L3j, L4d, L4e, L4f, L4g, L4h, L4i, L6, L6a, L6e, L6b, X2, M1, M2, M2b, M3, M3b, M5, A1d, Z3, Z4, Z5, Z6, Z7, Z8, K6 |
| `headphones` | Listening, the headset tip | S2, S2b, S2c |
| `history` | The earlier wordings of a finding | Q9d |
| `info` | About, a quiet note | H4, H4b, H4c, A1, A1b, O2 |
| `languages` | «اللغة» in الإعدادات | A3b |
| `layers` | مجموعة, collections, linked ayahs | Q1c, Q3d, Q8, Q8c, C1, C1b, Q7c, Q9e, L3e, Z5 |
| `link-2` | Two words together, in the advanced search | Q7a |
| `list` | الفهرس, a list | T4, T4b, T7, S6b, O7, G5 |
| `list-ordered` | «موضعًا موضعًا» (mirrored for Arabic: the numbers at the start) | C1, C1b, Q7c |
| `lock` | Locked: a closed part, tracking مقفل | Q8L, M1, M2, M2b, M3, M3b, D1, D2, A8, O2 |
| `log-out` | خروج | M6, A1, A1b |
| `mail` | Contact | A1, A1b |
| `map-pin` | The city for the moon | H4, H4b, H4c, T0, T4, T4b, T7 |
| `message-circle` | The chat | L3k, L3i, L3j, L4d, M8, S3, S3b, S3c, S3d, S3e, S3f, S4, S5, S6, S6b, S7, A1b |
| `message-circle-question` | Ask about an ayah | L3a, L3c, L3k, L3d, L3e, L3f, L3g, L3h, L5, L3i, L3j, L4d, L6, L6a, L6e, M1, M2, M2b, M3, M3b, S3, S3b, S3c, S3d, S3e, S3f, S4, S5, S6, S6b, S7, A1, A1b, O2, Z3, Z5, Z6, Z7 |
| `message-square-off` | Stop a person's writing until the live ends | M6 |
| `mic` | The microphone is open, التلاوة | L3c, L3k, L3e, L4c, M8, S0, S2, S2b, S2c, S3f, S5, D1, D2, Z5, G8, V2 |
| `mic-off` | The microphone is closed | L3c, L3k, M5, S3e, S5, D1, D2, Z8 |
| `minus` | Less, one step down | S1 |
| `pause` | Pause | Q4, Q4b, Q4c, Q4d, R1, R2, R3, M3b, S3, S3b, S3c, S3d, S3f, D1, Z2, Z10, K3 |
| `pen-line` | ملاحظة | Q1c, Q3b, Q8, Q8c, C4, C5, Q8L, Q9b, O7 |
| `pencil` | Change a study's question | Q9 |
| `play` | Play, استمع | Q3, Q3c, Q4d, W2, E3, L6d, S4, S5, S6, S6b, D2, K3, V2, V5, V6 |
| `plus` | Add, new | Q1c, Q3d, C5, Q7, Q7b, Q9, Q9b, Q9c, Q9d, Q9e, E1, T4, T4b, T7, S1, O7 |
| `pointer` | نكز القارئ | M1, M2, M2b, M3, M3b, S3c |
| `radio` | On air: the radio and the live | H1, H1b, H1c, H1d, H1e, H1f, U1, U2, U3, U5, W2, W2d, W2e, W2b, X1, E3, R1, R2, R3, L6d, S0, A3b, A4, O2, O8, O8b, Z1 |
| `ratio` | A clip's shape | V2 |
| `repeat` | Repeat | Q4, Q4c, Z2, Z10, K3 |
| `reply` | ردّ on a message, and the mark of what a message answers (mirrored for Arabic: it points right) | L4a, L4e, L4f, L4g, L4h, L4i, M6, S5, K6 |
| `search` | Search | H4b, Q1, Q1b, Q1c, Q6, Q6b, Q6c, Q2, Q3, Q3b, Q3c, Q3d, Q4, Q4b, Q8L, Q5, Q10b, Q7, Q7b, Q7e, Q9e, E2, M3, O3, O3b, Z10, K1, K2, K4, G5, P2, P3, V1 |
| `send` | Send | L4a, L4b, L4c, L3j, L4e, L4f, L4g, L4h, L4i, L6b, X2, M5, M8, S5, D2, A1d, Z4, Z8, K6 |
| `settings` | الإعدادات | R1, R2, R3, A1, A1b |
| `settings` | The gear on the radio's widget: a widget's settings | G6, G8, P2, P3 |
| `share-2` | شارك | Q3, Q3c, K3, V5 |
| `shield` | Moderator, rules | H1e, S1, S2, S2b, S2c, A1, A1b, A8, O1 |
| `skip-back` | The ayah after, in the player (mirrored for Arabic) | Q4, Q4b, Q4c, Z2, Z10, K3 |
| `skip-forward` | The ayah before, in the player (mirrored for Arabic) | Q4, Q4c, Z2, Z10, K3 |
| `sliders-horizontal` | بحث متقدّم, settings of one thing, «أوقات التلاوة» | Q1c, Q6, Q6c, Q7a, Q7c, Q9, Q9e, E2, T1, T3 |
| `sprout` | ادرس | Q3b, Q8L |
| `square` | Stop | W2d, W2e, M8 |
| `sun` | تلاوة اليوم, daytime | H1d, H4, H4b, H4c, W2, W2d, W2b, W2c, X1, E3, L6d, S0, A3b |
| `target` | Verse tracking, أنا هنا | H4, H4b, H4c, S2, S2b, S2c, S3b |
| `text-quote` | «خلاصة», a finding; «عبارة كما هي» (mirrored for Arabic: the bar at the start) | Q8c, Q7a, Q9c |
| `thumbs-down` | «لم يعجبني», in a message's menu | L4e |
| `thumbs-up` | «أعجبني» at a message's end; drawn filled once it is one's own | L4a, L4b, L4c, L3j, L4e, L4f, L4g, L4h, L4i, L6b, L6c, X2, M5, M6, M7, M8, S3d, S5, D2, A1d, Z4, Z8, K6 |
| `timer` | The sleep timer | R1, R2, R3 |
| `trash-2` | Delete | Q10, L4f, M6 |
| `triangle-alert` | A warning, something failed | U5, L6b, M3b, M8, S2c, U8 |
| `type` | Text size, شرح كلمات | Q6, Q7a, Q9, L3e, Z5 |
| `user` | حسابي, a person | H1c, A4 |
| `users` | How many are listening, the stage | W2, W2d, L3c, L3k, L4b, L4g, L4h, L6d, S3, S3b, S3c, S3d, S3e, S3f, S4, S5, S6, S6b, S7, D1, D2, O2 |
| `volume-2` | The alarm's sound | T4, T4b, T7 |
| `wallpaper` | «الخلفيات» | A3b, G8 |
| `wifi` | Wi-Fi, a connection | L6a |
| `x` | Close, clear | Q6, Q6b, Q6c, Q4, Q4c, Q4d, Q10, Q7, Q7b, Q7e, E2, L3j, L4g, S5, O3b, Z2, Z10, K3 |

Not from Lucide, drawn for the app: the door mark (`brand/svg/mark.svg`), the on-air dot, the hizb quarter pies in the index (a full circle with the hizb number, then a quarter, a half and three quarters), the radio dial, the ring of dots, and the moon's phase.

The Lucide names were matched by eye; confirm each against the icon set the app bundles.

Added on 1 January 2027 and drawn on the board from Lucide's own files (lucide-static 0.469.0), so the board and the icon set agree on these fourteen: `arrow-left-right`, `equal-approximately`, `chevrons-up-down`, `text-quote`, `link-2`, `film`, `wallpaper`, `list-ordered`, `languages`, `history`, `pencil`, `settings`, `ratio`, `audio-lines`. The base gear of the board is an older hand drawing; the gear on the widget is Lucide's `settings`.

## The sun's three marks (round 5)

Drawn for the app, for the three recitations of «تلاوة اليوم». On the 24 grid, stroke 1.75, round caps and joins, no fill, like every icon. Files: `brand/svg/sun-dawn.svg`, `sun-morning.svg`, `sun-evening.svg`. They are not mirrored for Arabic.

| Name | Meaning | Screens | Drawing |
|---|---|---|---|
| `sun-dawn` | الفجر: the sun under the horizon, its light over it | W2c, T1, T0, T4, T4b, T7 | `<path d="M2 13h20M7.5 13a4.5 4.5 0 0 0 9 0M12 5v3M5.6 7.6l1.8 1.8M18.4 7.6l-1.8 1.8"/>` |
| `sun-morning` | الصباح: the sun just over the horizon | T1, T0, T4, T4b, T7, G5 | `<circle cx="12" cy="10" r="4"/><path d="M2 19h20"/>` |
| `sun-evening` | المساء: the sun touching the horizon | W2, W2d, W2b, W2c, X1, E3, T1, T0, T3, T4, T4b, T7, L6d, S0, G5, P2, P3 | `<path d="M2 16h20M7 16a5 5 0 0 1 10 0"/>` |

The alarm's page (T5) draws the same three at large: one hairline across the page and a disc of 48 (`measure.sunDisc`) in the accent, wholly under the line as an outline of 1.5 at الفجر, wholly over it and full at الصباح, centred on it at المساء with the upper half full and the lower half an outline.

## Profile pictures

Drawn for the app, not from Lucide. 36 pictures on a 48 by 48 box, stroke 1.75, round caps and joins, in six tones only (`tokens.json`, `avatar`). Files: `brand/avatars/light/NAME.svg` and `brand/avatars/dark/NAME.svg`. Names and tones: `brand/avatars/avatars.json`. Screens: A1c (choosing), A1d (in a live).

| File name | The name a screen reader says | Group |
|---|---|---|
| `young-man` | شاب | رجال |
| `young-man-curly` | شاب ، شعر مجعّد | رجال |
| `young-man-glasses` | شاب بنظارة | رجال |
| `man` | رجل بلحية خفيفة | رجال |
| `father` | رجل بلحية | رجال |
| `uncle` | رجل بشماغ وشارب | رجال |
| `sheikh` | شيخ بشماغ | رجال |
| `grandfather` | جدّ بنظارة | رجال |
| `young-woman` | شابة ، شعر طويل | نساء |
| `young-woman-hijab` | شابة بحجاب | نساء |
| `young-woman-glasses` | شابة بنظارة | نساء |
| `woman-curly` | امرأة ، شعر مجعّد | نساء |
| `woman` | امرأة ، شعر قصير | نساء |
| `woman-hijab` | امرأة بحجاب | نساء |
| `mother` | امرأة ، شعر مرفوع | نساء |
| `mother-hijab` | امرأة بخمار | نساء |
| `aunt` | امرأة بحجاب ونظارة | نساء |
| `niqab` | منتقبة | نساء |
| `grandmother` | جدّة ، شعر أبيض | نساء |
| `grandmother-hijab` | جدّة بحجاب | نساء |
| `boy` | ولد | صغار |
| `boy-curly` | ولد ، شعر مجعّد | صغار |
| `girl` | بنت | صغار |
| `girl-hijab` | بنت بحجاب | صغار |
| `rose` | وردة | من الطبيعة |
| `jasmine` | ياسمينة | من الطبيعة |
| `olive` | غصن زيتون | من الطبيعة |
| `palm` | نخلة | من الطبيعة |
| `wheat` | سنبلة | من الطبيعة |
| `pomegranate` | رمّانة | من الطبيعة |
| `apple` | تفاحة | من الطبيعة |
| `grapes` | عنقود عنب | من الطبيعة |
| `lemon` | ليمونة | من الطبيعة |
| `tree` | شجرة | من الطبيعة |
| `mountain` | جبل | من الطبيعة |
| `star` | نجمة | من الطبيعة |

The moon pages (H4 to H10) draw their own shapes from the computed sky: the moon at its phase, the horizon, the compass, the sky from above, the road among the stars. They are drawings, not icons; their colours are in `tokens.json` under `moon`.