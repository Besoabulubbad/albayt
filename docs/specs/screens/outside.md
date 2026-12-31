# Screens: outside the app, the widgets and the icon's shortcuts

Part of [the screens' page](../screens.md). The frames are the board's G1 and G2 (the widgets) and G4 (the shortcuts), with the design answers' point 28. How the widgets are made and kept true is [ADR 0065](../../adr/0065-widgets-in-the-apps-own-letters.md). What engineering chose where the board is silent is in [design-requests.md](../../design-requests.md), "Decided, not asked". Android has them; the iPhone's come with its turn, and G3 (its lock screen) with them.

## The rule of both

**Each opens its own place, over the pages it is reached through inside the app.** Back then walks out the way a person would have come in: from the search to قُرآن to the main page. The window in front answers, once; one that is closing leaves the ask to the one that opens. Opening the app again from the phone's recent apps is no press: it opens as from its icon.

## The icon's shortcuts (G4)

A long press on the app's icon.

| Shortcut | Opens | Behind it |
|---|---|---|
| «ابحث في القرآن» | The search, ready to type | قُرآن |
| «الفهرس» | قُرآن's index, at سورة | the main page |
| «إذاعة القرآن» | The radio's page, **and begins the sound** | ذِكر |
| «تلاوة اليوم» | The day's page, or its first opening | ذِكر |

## قُرآن's widget

| Form | Where | What it holds |
|---|---|---|
| Medium, 4 × 2 | A home screen whose cells are as tall as the board's | The title, the search's field, and the three doors as chips |
| Medium on taller cells | From 184 dp of height | The same, the doors as the large one's round buttons, so that the height is not left empty |
| Large, 4 × 3 | From 288 dp of height | The same, and three rows |

- **The field** opens the search. **«الفهرس», «الأجزاء», «المرجعيات»** open the index at سورة, at الجزء and at المرجعيات. The title and the ground open the index.
- **The rows** are the last three searches, newest first, under «آخر ما بحثت عنه», each with its day: «اليوم», «أمس», a day of the week up to six days, and nothing after that. A press asks that search again. A search of parts is shown by its words as it is in the app.
- **Before any search** the rows are الكهف, يس and الملك, with no title over them, and each opens its surah. They come back when no search is kept any more.
- **What a person searched for stands on their home screen** only in the large form, and only if they put it there. It is what the app's own search page shows, read from the same place on the phone; it is sent nowhere.

## The radio's widget

| Form | What it holds |
|---|---|
| Small, 2 × 2 | The title, the dial, and «علي جابر» |
| Medium, 4 × 2 | The dial beside the title, «علي جابر», «الآن: سورة …» and «بعدها: سورة …» |

- **The dial plays and stops in place,** with the app closed too. While the sound is on its way the dial shows the ring. **Everything else** opens the radio's page and begins nothing.
- **The accent dot by the title** is there only while the sound is heard.
- **What is on air** is worked out on the phone with no connection, as on the radio's page, whether or not it plays.
- **With no connection:** «الإذاعة تحتاج اتصالًا». **When the sound could not be had:** «تعذّر تشغيل الإذاعة». The words take the place of the station's name (small) or of what is on air (medium), and the dial tries again.

## The moon's widget

Always dark, as the moon's pages are.

| Form | With a city | With none |
|---|---|---|
| Small, 2 × 2 | «الليلة ٢٣», and the phase with the next rise or set | The phase alone |
| Medium, 4 × 2 | «الليلة ٢٣ من ذو الحجة», the phase and how much is lit, the rise and the set | The phase, how much is lit, and «اختر مدينتك في البيت» |

- The night is counted the way the person chose (from the crescent or from the full moon), and the moon stands as it does in the sky of their half of the earth.
- A press opens the Moon page.

## What every widget does

- **Light and dark** follow the phone, not the app's own setting: it stands among the phone's things.
- **Text** follows the phone's size up to 1.3.
- **On a phone with more room** the dial, the moon and the rows grow with it.
- **The phone's list of widgets** shows each as it looks, with a line that says what it does.
- **Until its first drawing** a widget is its empty ground. **If a drawing fails** the one before it stays.

## What is counted

`widget_open` with the widget and the door, never what was searched for and never which surah; `shortcut_open` with the shortcut; the search's and the radio's own events with `from=widget` or `from=shortcut`. The plan has no code for two of them, and they are not counted by one until it does: the shortcut «تلاوة اليوم», and the radio's page opened from its widget. Both still count as the page's own `screen_view`, by the door it was reached through.
