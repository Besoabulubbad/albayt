# Screens: outside the app, the widgets and the icon's shortcuts

Part of [the screens' page](../screens.md). The frames are the board's G5 to G8 (the widgets and their settings, round 6) and G4 (the shortcuts). How the widgets are made and kept true is [ADR 0065](../../adr/0065-widgets-in-the-apps-own-letters.md); their sizes, their settings and the moon's sky are [ADR 0066](../../adr/0066-each-widget-is-as-its-person-wants-it.md). What engineering chose where the board is silent is in [design-requests.md](../../design-requests.md), "Decided, not asked". Android has them; the iPhone's come with its turn, and G3 (its lock screen) with them.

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

The search is always there. As the room shrinks the recent searches go first, then the doors, then the card; in the least room the card, which needs two lines, gives its place to the doors. What stands under the search goes by the widget's height, in dp:

| From | What it holds |
|---|---|
| The least | The search, and the three doors |
| 133 | The search, and «تلاوة اليوم» |
| 179 | The search, «تلاوة اليوم», and the three doors |
| 285 | The same, and three rows |

- **The field** opens the search, and is never taller than 56: what room is left over stands over and under the parts. **«الفهرس», «الأجزاء», «المرجعيات»** open the index at سورة, at الجزء and at المرجعيات; where a door is too narrow for its word and its icon, it has its word. The ground opens the index.
- **«تلاوة اليوم»** ([its page](daily-reading.md)) is the person's own: the hizb in hand and the page they go on from («الحزب ٣ ، من الصفحة ٢٥»), the next recitation and its time at the end of the first line, and that recitation's sun (an alarm clock for one they added) at that line's start. A press opens the Mushaf at that page in the reading's mode, with the day's page behind it. **Before the person has begun** it says what it is, «ثلاث تلاوات في اليوم ، حزب في كل تلاوة», and a press opens the day's page. The widget's settings can hide it.
- **The rows** are the last three searches, newest first, under «آخر ما بحثت عنه», each with its day: «اليوم», «أمس», a day of the week up to six days, and nothing after that. A press asks that search again. A search of parts is shown by its words as it is in the app.
- **Before any search** the rows are الكهف, يس and الملك, with no title over them, and each opens its surah. They come back when no search is kept any more.
- **What a person searched for, and the page they have reached,** stand on their home screen only if they put the widget there. Both are read from the same place on the phone as the app's own pages read them, and are sent nowhere.

## The radio's widget

The dial of the board (G1), with a smaller button.

| Form | What it holds |
|---|---|
| Small, 2 × 2 | The title, the dial, and «علي جابر» |
| Medium, 4 × 2 | The dial; beside it the title on the gear's line, and under it «علي جابر», «الآن: سورة …» and «بعدها: سورة …» |

- **The button in the middle of the dial** plays and stops in place, with the app closed too. It is a third of the dial, in a target of 48 at the least. While the sound is on its way a quarter of a ring turns around it; it stands still before Android 12, and on a phone that asks for less movement. **Everything else, the dial around the button with it,** opens the radio's page and begins nothing.
- **The gear** in the corner opens the widget's settings, where the reciter is chosen. Where the widget is under 138 dp wide or tall, the title and the gear are not there.
- **What is on air** is worked out on the phone with no connection, as on the radio's page, whether or not it plays.
- **With no connection:** «الإذاعة تحتاج اتصالًا». **When the sound could not be had:** «تعذّر تشغيل الإذاعة». The words take the place of the station's name (small) or of what is on air (medium), and the button tries again. With no connection the dial is faded.

## The moon's widget

The sky of the Moon page ([moon.md](moon.md)): always dark, the moon leaning and lit as it is seen from the person's city, its glow, and the real stars around it, which keep clear of the words: a star bright enough to shine has no halo within 24 of a word or of the moon.

Where the words do not all fit, the third line goes before the second.

| Form | With a city | With none |
|---|---|---|
| Small, 2 × 2 | «الليلة ٢٣», and the phase with the next rise or set | The phase alone |
| Medium, 4 × 2 | «الليلة ٢٣ من ذو الحجة», the phase and how much is lit, the rise and the set | The phase, how much is lit, and «اختر مدينتك في البيت» |

- The night is counted the way the person chose (from the crescent or from the full moon).
- **While the moon is up it is drawn again every half hour,** since it turns as it crosses. A moon that is down stands as it will rise.
- A press opens the Moon page.

## A widget's settings

One page for the three, opened by the radio's gear, and by a long press on any of them from Android 12 (the home screen's own «الإعدادات»). Each widget on the home screen has its own.

**The widget itself stands over the person's wallpaper, as it will look,** and the choices are under it. Nothing changes until «تم»; Back leaves it as it was.

| Choice | Which widgets | What is offered |
|---|---|---|
| «القارئ» | The radio | The stations there are, one for each reciter. It is the radio's one station, the same in the app and on every widget, so it changes at once and not with «تم» |
| «اللون» | قُرآن and the radio | «مثل الهاتف» (light or dark as the phone is), «فاتح», «داكن», «ورقي» (the Mushaf page's paper), «أصفر», and from Android 12 «من خلفيتك» (the colours the phone takes from the wallpaper). Each has its colour on a disc before its word: half light and half dark for the phone's, two tones for the wallpaper's |
| «خلفية تناسب هذا اللون» | قُرآن and the radio | A row under the colours that opens «الخلفيات» on the colour chosen ([account.md](account.md)): «مثل الهاتف» on the phone's light or dark, «من خلفيتك» on all of them. What was chosen for the widget is kept first, as «تم» keeps it |
| «شفافية الخلفية» | All | From none to all, in six stops of twenty that the slider shows, with the value at the end of the heading. The words and the drawing stay whole; the pieces (the search, the card, the doors) keep six tenths of their ground. From 60 up, words that stand on the ground itself take the colour the phone gives its own labels over that wallpaper, and light ones a soft shade |
| «حجم الخط» | All | «مثل الهاتف», «كبير», «أكبر». The larger of this and the phone's own is drawn |
| «تلاوة اليوم» | قُرآن | There or not |
| «النجوم حول القمر» | The moon | There or not |

What was chosen for a widget is kept on the phone, forgotten when the widget leaves the home screen, and follows it when the home screen is brought to another phone.

## What every widget does

- **It is drawn for the exact room the phone gives it,** its words and parts growing with the room: its size at 324 wide, as many times as the widget is wider, and 1.3 times at the most.
- **Light and dark** follow the phone, not the app's own setting, unless a colour was chosen: it stands among the phone's things.
- **Text** grows up to 1.3 of its size. A word too wide for its place is drawn smaller before it is ever cut; what a person searched for is cut, so that the rows stay of one size.
- **The phone's list of widgets** shows each as it looks, with a line that says what it does.
- **Until its first drawing** a widget is its empty ground. **If a drawing fails** the one before it stays.

## What is counted

`widget_open` with the widget and the door, never what was searched for and never which surah; `shortcut_open` with the shortcut; the search's and the radio's own events with `from=widget` or `from=shortcut`. The plan has no code for three of them, and they are not counted by one until it does: the shortcut «تلاوة اليوم», the radio's page opened from its widget, and «تلاوة اليوم» on قُرآن's widget. The first two still count as the page's own `screen_view`, by the door it was reached through. What is chosen in a widget's settings is not counted.
