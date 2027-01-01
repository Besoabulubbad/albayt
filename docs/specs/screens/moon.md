# Screens: The Moon

Part of [the screens' page](../screens.md), which lists every part and where it is. Each screen's decisions are written here when it is built; the board draws it, and these are the decisions on top of the board.

### The Moon page, tonight, and the city (H4, H4b)

Built 24 December 2026, as the board draws it, with what is written here on top. It is the first of the Moon pages. The month (H5), the next crescent (H6) and the notable moments (H10) followed the same day, then the moon with the sun (H8) and why it changes (H9), then where the moon is now (H7) and the reminders (H4c); each is written under it. With those the Moon page is whole.

- **Always dark,** whatever look the person chose: the page and the phone's own bars over it. No dock shows under the Moon's pages (ADR 0051; "The dock", above).
- **Every number is computed on the phone** for the chosen city, and read again each minute while the page is on screen, since the moon moves.
- **The moon is drawn as it is seen in the sky** (owner, 25 December 2026: "add the more details on moon surface to make it look more realistic … when it's dark, details must make it clear not a block of black"; shown a preview with choices: "natural with dark with its surface showing"). The same drawing serves every place a moon at its phase stands: the head of the main page (36), this page (150) and the nights of the month (30).
  - **Its surface** is NASA's map of the near side, north up (`THIRD_PARTY.md`). The lit part is `moonLit`, darker in the seas (by up to 37%) and as the design gives it on the highlands.
  - **The unlit part keeps its surface:** `moonDark` lifted by a half, darker in the seas, in the light look as in the dark one. It is never one flat colour.
  - **The edge between light and shadow is soft,** as on the real moon. So a moon a night past full already differs from a full one, also at the head's size. (With a hard edge, a 97% moon's unlit part was a sliver one dp wide in the head: the owner saw the Moon page's moon change and the head's stand still, though one reading fed both.)
  - **How much is lit** is drawn to a thousandth, the number this page says («مضيء ٩٩٫٧٪»). The rule for a point of the disc is in `Moon.kt` and `MoonShade.kt`, and `MoonShadeTest` holds it to numbers worked out by hand.
  - **Its outline** is on the light look's ground only, `line` at about half its strength. On a dark ground it has none (owner, 1 January 2027: "look at the corner of the moon. There's a line that looks odd").
  - **It leans as the moon outside does** (owner, the same day: "real moon light from different angle. Not only from left to right. Can we match real moon?"), here and in the head of the main page. Its light comes from where the sun is, its surface is turned as it is in the sky over the city, and both turn through the night as it rises, crosses and sets. While it is down it is drawn as it will stand when it next rises. With no city, the sky's north is up. Checked against JPL Horizons through a month from three places: the surface within a tenth of a degree, the light within a fifth (`MoonStandReferenceTest`). What is left out: the slow rocking by which the moon shows a little more of one side and then of the other, up to 8 degrees.
  - **The nights of the month stand upright,** so that they are compared with each other. The widget's moon leans as the page's does, and is drawn again every half hour while it is up. South of the equator they are turned by half a turn, surface and light together.
  - **It has light** (owner, 24 December 2026): a soft light of its own colour around its lit part, outside the disc, stronger the more of it is lit, none at new moon. It thins out past the two ends of the lit edge, without a step. It is drawn on dark grounds: this page always, the head on the dark look. On the light look's ground there is none.
  - **The same on Android and the iPhone:** one rule shades each pixel on both, from the same file.
  - **How it is made.** A moon's picture is shaded once, off the main thread, for its size in pixels, its lit part to a thousandth, whether it grows, and the half of the world; then it is kept, and drawing the moon is drawing that picture. Nothing is worked out as a frame is drawn. The pictures asked for last are kept, 4 MB of them at most: on the densest screen tonight's moon is 1.4 MB, the head's 0.1 MB and a month's thirty 1.7 MB together; on most phones about half of that. Beside them the surface itself, under 1 MB.
  - **A moon's first frame is never empty.** If its picture is kept, that is drawn. If not, the same moon is drawn from a small picture, a quarter the size, made at once (the same phase and tones, less detail), and the picture follows as soon as it is made, without the page being composed again. While this page is open and the lit part moves on a step, the last picture stays until the next is made. For the first moon after the app starts, before the surface's file has been read, the small picture has the phase and the tones on an even ground.
  - **The small moons inside the pages' drawings** (the crescent over the horizon, the earth and the moon from above) stay signs, in the design's two flat colours.
- **The stars around it are the real ones** (owner, 1 January 2027: "make this screen more realistic by adding stars"): the 2,715 the eye sees (to magnitude 5.5) and the five planets, each where it stands from the moon at this moment as seen from the city, turned with the sky. While the moon is down they are those it will stand among when it next rises, as the moon itself is drawn. The table is read out of NASA's star map (`THIRD_PARTY.md`).
  - **The scale is not the moon's.** A phone's width is some 45 degrees of sky, and the moon is drawn some thirty times larger than it is in it: at its own size there would be no star on the page. So a star behind the drawn disc is hidden that in the sky stands clear of it. The page shows them by day too, when the sky hides them.
  - **A star is a small still point:** larger and stronger the brighter it is, a little yellow where it is warm, in the design's own colours. The faint ones beside a bright moon are drowned by its light, as they are in the sky.
  - **They go from the top of the screen and its sides to the words under the moon,** fading, and none is among the cards. They move with the moon when the page is pushed up.
  - **No star stands behind a word.** An Arabic letter is told from another by its dots, and a star beside one reads as a dot. The stars fade out beside a word and beside the bar's buttons, also as the page is pushed up; nothing is painted behind them. A star bright enough to shine loses its halo within 24 of a word or of the moon's disc (round 6), and keeps its place.
  - **To a screen reader** they are nothing. Where the table cannot be read, the page is whole without them.
- **The moon passes over the top bar** when the page is pushed up (owner, 24 December 2026: "can't we make it overlay the top bar … literally go over it"). It is not cut by the bar: it rides over it and out of the top of the screen, while everything else on the page still ends at the bar. The back arrow and the bell stand beyond the moon's edge and are never covered; the page's name is, for the moment the moon passes it.
- **Opening another page while the moon is over the bar** (owner, 24 December 2026: "animate this thing and make it blend in"): the moon goes out whole and evenly with its page, before the next one comes in, and comes back whole on the way back ("One page gives way to the next", above). For that the Moon page reaches the top of the screen, behind the status bar, and each of the other moon pages brings the dark strip behind the status bar with it.
- **Under it:** the night of the month with the month's known name («الليلة ١٥ من رجب»), then the phase in a word, how much is lit to one decimal, and how far it is to the nearest hundred kilometres («بدر ، مضيء ٩٩٫٧٪ ، يبعد ٣٥٧٬٠٠٠ كم»). The engine's distance is good to about 50 km, so the page does not tell it to the kilometre as the board does.
- **«القمر الآن»:** its direction in one of eight names and its height («القمر الآن في الشرق», «ارتفاعه ٥٥° فوق الأفق»). Below the horizon: «القمر تحت الأفق الآن», and under it its next rise, «يشرق ٤:٤٩ م من الشمال الشرقي».
- **The card of three:** when it rises, is highest and sets, each with its direction and degrees or its height. They are those of the passage the moon is on, or of the next one while it is down. From large text (150%) the three lie under each other.
- **Times** are told as a clock shows them at that moment, their seconds dropped, in the city's own time, whatever the phone's. (The first version rounded to the nearest minute; the board drops the seconds in all but one of its times, and so does the app from 0.2.0.)
- **The city's row** at the foot names the city, with «غيّر المدينة», and opens the sheet.
- **The doors** to the moon's other pages, in the board's order, each with one line of what it holds:
  - «القمر والشمس», with tonight's moonrise against the sunset («أشرق قبل غروب الشمس بـ ٤٨ دقيقة»). A moon still to rise «يشرق»; one that rises after the sunset says «بعد غروب الشمس». From an hour on the span is told in hours and minutes («بـ ١ س و٢٨ د»). A night with no moonrise has no line.
  - «الشهر» («رجب ، ٣٠ ليلة»).
  - «الهلال القادم» («شعبان ، مساء الجمعة ٨ يناير»).
  - «لماذا يتغيّر» («القمر بين الشمس والنجوم»).
  - «لحظات مميزة», with the nearest of them («بدر الشتاء الليلة ، وأقرب بدر في السنة»).

  A door whose page has nothing for the city is not shown. They are read when the page comes on screen, not each minute.
- **«دلّني»** on the card of where the moon is now opens the page that points at it (H7), also while the moon is below the horizon.
- **The bell** in the top bar opens the sheet «نبّهني» (H4c). It is not drawn in a build that cannot remind (the iPhone app, for now).

**Without a city**

- The page shows the moon, the phase's name as its title, how much is lit and how far it is.
- Everything that needs a place, the night of the month included, is replaced by the one row «اختر مدينتك لترى الشروق والغروب», which opens the sheet.

**The sheet «مدينتك» (H4b)**

- **Before anything is typed** it lists the largest cities of the phone's own time zone, which says roughly where the person is and asks for nothing; where the list has none there, its largest cities.
- **Typing** searches the whole list kept in the app (every place of 15,000 people or more), in Arabic or Latin letters. Two cities of one name are told apart by their region. A name the list does not have says «لم نجد مدينة بهذا الاسم».
- **«استخدم موقعي التقريبي»** asks the phone for its approximate place, only then, takes the nearest city of the list, and closes the sheet. A ring turns while the phone looks. The list is still there whatever comes of it.
  - **A sheet comes before the phone's own question** (31 December 2026): «نختار أقرب مدينة إليك», «نحتاج إذن الموقع التقريبي لنعرف أقرب مدينة إليك. يُستعمل مرة على هاتفك ، ولا نحفظه ولا نرسله.», with «اسمح» and «ليس الآن». «ليس الآن» asks nothing and says nothing.
  - **Why there is no place is said by its own reason,** in the row's second line: the leave refused, «إذن الموقع متوقف في إعدادات الهاتف.», with «افتح الإعدادات» under it; the phone's location turned off, «خدمة الموقع متوقفة في هاتفك ، شغّلها أو اختر مدينتك من القائمة.»; no place to give now, «الموقع غير متاح ، اختر مدينتك من القائمة». After a refusal a press goes to the phone's question while it still shows it, and to its settings after that; back from them with the leave given, the nearest city is found by itself.
  - **The list itself not read** says «حدث خلل لم نتوقعه.» in the list's place, and not that no city has that name.
- **The list names no «إسرائيل»** (owner, 24 December 2026). The cities its source files under that name are listed under «فلسطين», as the cities of the West Bank and Gaza are, and the region the source calls "Judea and Samaria Area" is «الضفة الغربية». A test holds it over the whole list.
- **What is kept** is the city's number in the app's own list, on the phone only. The person's position is not kept at all, and nothing is sent anywhere.
- The sheet keeps one height while a name is typed, never more than nine tenths of the screen, and its list scrolls inside it.

**Far in the north or the south**

- Where the sun does not set or rise for days, no night can be counted: the title is the phase's name, as without a city.
- A moon that stays up for days: its rise is «—» and its set is «لا يغرب». The dash is a mark for the eye: a screen reader hears the fact as «يشرق ، لا شروق اليوم» (the answers, round 4, point 10), and the highest's, where that has no time either, by the same words after its name.
- A moon that does not come up within two days: «القمر تحت الأفق الآن», «لا يشرق اليوم», and no card of three.
- Where nights cannot be counted, the doors to the moon with the sun, to the month and to the next crescent are not shown; why it changes and the notable moments still are.
- **One of those three pages reached all the same** (it was open when the city changed, or the phone kept it) is not empty: under its bar it says «لا تغرب الشمس في مدينتك هذه الأيام ، فلا ليلة تُعدّ.», in the middle, with nothing to press (round 4, point 10). Without a city nothing is said of the sun: any of the Moon's pages reached with none chosen (a history the phone brought back) says «هذه الصفحة تُحسب لمدينتك ، ولم تُختر مدينة بعد.», with «اختر مدينتك», which goes back to the Moon page, where it is chosen (31 December 2026; until then the page had its bar alone).
- **The keyboard does not take the search away** (mended 25 December 2026, from the owner's phone). A keyboard that opens leaves an upright phone as little room as a phone on its side, so the sheet «مدينتك» turns to its short form the moment its search is pressed. The search keeps its place through that change, with its cursor and what was typed. From 0.9.0 to 0.12.1 it was made anew at that moment, the keyboard closed at once, and on a phone of ordinary height no city's name could be typed. A rule for every sheet and page: a field a person types in never changes its place in the page's make-up when the room changes.

### How a month is named

By the owner's word of 24 December 2026 (ADR 0047), which replaces the board's month names.

- **The twelve Arabic names go by their order in the year:** محرم is January's, رمضان September's, ذو الحجة December's, every year.
- **A month of the moon takes the name of the calendar month most of its nights fall in,** whichever way the month is counted. So 23 December 2026 in Amman is «الليلة ١٥ من ذو الحجة», where the board, by the Islamic calendar, has «من رجب».
- **This is not the Islamic calendar,** whose months move through the seasons, and the app says so: the month's page ends «واسم الشهر بترتيبه في السنة ، لا بالتقويم الهجري.», and the Moon's page of settings has «اسم الشهر بترتيبه في السنة: الشهر الثاني عشر ذو الحجة. وليس هذا التقويم الهجري.»
- **Now and then** two months in a row carry one name, or a name is passed over, since a year has twelve or thirteen months of the moon.
- Wherever this page still writes رجب or شعبان for the board's evening, the app now shows ذو الحجة and محرم.

### How the month is counted («بداية الشهر», on the Moon's page of settings)

Built 24 December 2026 (ADR 0046), at the owner's word. The board has no such choice.

- **Two ways,** chosen under «بداية الشهر» on the Moon's page of settings: «من الهلال», the app's own and the default, or «من البدر».
- **The page of settings «القمر»** (26 December 2026, when الإعدادات became a short list; [account.md](account.md)) holds «بداية الشهر» and the way to the reminders. It opens two ways, and it is the same page: from الإعدادات, by the row «القمر»; and from the month's page, by the row «بداية الشهر» under its line about the count ("The moon's month, night by night", below). The month's page was chosen for the Moon's own way in because the count shows there; tonight's page has the bell, which opens the reminders themselves.
- **«من الهلال»:** night 1 is the first evening the moon sets after the sun. The line under the choice says so.
- **«من البدر»:** night 1 begins at the first sunset after the moment the moon is fullest, so the moon wanes through all of night 1 and the fullest moon is in the month's last night. The month is named as every month is here, by its order in the year. The line says «الليلة ١ أول ليلة بعد اكتمال القمر.»
- **Either way the line ends** «أوقات القمر نفسها لا تتغير ، العدّ وحده يتغير.»
- **What follows the choice:** the night and the month's name in the head of the main page and on tonight's page; the month's page (its nights, its length, which night is named for the crescent, the quarters, the full moon and the dark moon, and its line about the count: «العدّ من البدر في عمّان: الليلة ١ أول ليلة بعد اكتمال القمر. واسم الشهر بترتيبه في السنة ، لا بالتقويم الهجري.»); the numbers under the week of moonrises; and the reminders.
- **What does not:** every time, place and percentage of the sky; the crescent's page, whose evening is the same and whose last line then reads «الهلال أول مساء يغرب فيه القمر بعد الشمس.»; the notable moments.
- **The crescent's reminder** is titled «هلال محرم الليلة» when the month is counted from the full moon, since that evening is then not night 1.
- **A month from the full moon has 29 or 30 nights** wherever the sun sets every day, also far in the north.

### The moon's reminders (H4c)

Built 24 December 2026, as the board draws it. How they are kept and set is ADR 0045.

- **The sheet «نبّهني»** has three reminders, each off until the person turns it on, and the line «كلها متوقفة حتى تشغّلها.» It opens from the bell on tonight's page, and from the Moon's page of settings (الإعدادات, «القمر»), the row «القمر» under «التنبيهات», which opens the Moon page with the sheet over it.
- **What each sends,** quietly, on the channel «القمر», in the city's own time:
  - «ليلة الهلال», at the sunset of the first night of each month: «الليلة ١ من شعبان», then «يغرب القمر ٦:١٩ م ، بعد الشمس بـ ٣١ دقيقة.»
  - «البدر», at the sunset of the night the moon is full in, which is the night the month's page names «البدر»: «الليلة بدر», then «أشرق القمر ٤:٤٩ م من الشمال الشرقي.» A moon still to rise at that sunset «يشرق».
  - «الخسوف والكسوف», an hour before it begins, only what can be seen from the city: «كسوف الشمس اليوم», then «جزئي من عمّان. يبدأ ١١:٤٢ ص ، وذروته ١:٠١ م.» An eclipse of the moon: «خسوف القمر الليلة», then «جزئي. يبدأ ٦:٤٣ ص ، وذروته ٧:١٣ ص.»
- **The crescent's page (H6)** ends in the switch «نبّهني ليلة الهلال», «عند غروب ذلك المساء». It is the same reminder as «ليلة الهلال»: turning one turns the other.
- **Each notable moment (H10)** has a bell at its row's end; the whole row is its switch. Its reminder says the row's own words («القمر قرب المشتري», then «الأحد ٢٧ ديسمبر ، ٩:٤٩ م ، بينهما ٢٫٩°»): an eclipse an hour before it begins, anything else at the sunset that begins its night. A moment whose reminder time has passed (a moment of the night that has begun) has no bell.
- **A year ahead.** The reminders of the three kinds are worked out for the coming year, again each time the app opens and whenever a choice or the city changes.
- **Another city** turns the moments' bells off, since their times and words were the first city's; the three kinds stay on and follow the new city.
- **Without a city** the switches can be turned on, and a line says «تصلك بعد أن تختار مدينتك.»
- **Leave to notify.** The first time something is turned on while the app may not notify, a small sheet comes before the phone's own question: «ننبّهك في وقته», «نحتاج إذن الإشعارات لنرسل لك التنبيه في وقته.», with «اسمح» and «ليس الآن». «ليس الآن» leaves the reminder off and asks nothing. When something is on and the phone does not let the app notify, the sheet «نبّهني» says «الإشعارات متوقفة في إعدادات الهاتف.» and offers «افتح الإعدادات».
- **Notifications turned off after a reminder was set** (31 December 2026): the main page says it once, under its head: «تنبيهات القمر لا تصلك», «الإشعارات متوقفة في إعدادات الهاتف.», with «افتح الإعدادات» and «حسنًا». Either press takes the line away; it comes again only if the phone let the app notify in between and stopped. It is read each time the app comes to the front.
- **What is kept of the reminders and does not read** is taken away, and never ends the app when the alarm rings with it closed; the reminders are set anew the next time the app opens.
- **A press on a reminder** opens the app on the Moon page.
- **Late or missed.** Android may show a reminder some minutes late. One that is more than two hours past its moment (the phone was off) is not shown.
- **Nothing leaves the phone:** the choices, the city and the reminders are kept on it, and no server knows of them.

### Where the moon is now (H7)

Built 24 December 2026, as the board draws it.

- **The bar** says «أين القمر الآن», with the time in the city and the city's name («٩:٤١ م ، عمّان»).
- **Which way:** a ring that is a compass. Its top is where the top of the phone points; the ticks and the four names turn against the phone, so «شمال» stays over the real north. A yellow arrow from the middle points at the moon, which stands on the ring there. When the arrow points up, the moon is straight ahead.
- **Under the ring:** the direction in one of eight names with its degrees («في الشرق ، ٨٧°»), and «استدر حتى يصير السهم أمامك». Within ten degrees of straight ahead it reads «القمر أمامك الآن», and a screen reader says the change.
- **True north.** On Android the compass is corrected from magnetic north to true north for the city's part of the earth, by Android's own model of the earth's field. On the iPhone it is true north when the phone knows where it is, and magnetic north otherwise.
- **Held up,** as when looking for the moon, the compass reads where the back of the phone faces; lying flat, where its top points.
- **How high:** a dial from the horizon to the point overhead, «ارتفاعه ٥٥°», and one sentence without degrees: «انظر قرب الأفق.» under 10°; «ارفع نظرك أقل من نصف المسافة بين الأفق وما فوق رأسك.» to 40°; «… نحو نصف المسافة …» to 50°; «… أكثر من نصف المسافة …» to 75° (the designer's, at 55°); «انظر فوق رأسك تقريبًا.» above.
- **Below the horizon:** «تحت الأفق الآن», and «يشرق ٤:٤٩ م من الشمال الشرقي». The compass stays, and its arrow points to where the moon will rise («السهم يشير إلى حيث يشرق.»); there is no dial, since there is no height to give. (The first version hid the compass while the moon was down; on the owner's phone that read as a compass that did not work.)
- **A phone with no compass** has no ring: the direction is given in words only, as the line at the foot says.
- The moon's place is read again each minute; the compass is followed for as long as the page is open. It needs no permission, and nothing it reads is kept.

### The moon's month, night by night (H5)

Built 24 December 2026, as the board draws it.

- **The bar** names the month by its known name, with no year, and how many nights it has. Two arrows go to the month before and the month after; in Arabic the one that points right goes back in time. An arrow towards a month that cannot be counted is drawn quiet and does nothing.
- **The grid** has every night with its moon at the sunset the night begins at: six in a row, four from large text. Night 1 is at the start. Tonight has the accent outline. The moons are drawn as tonight's is ("The Moon page" above), with their surface and the soft edge, and without their light here, which would run into the numbers.
- **Five nights have a name:** night 1 is «الهلال»; the nights the moon is half lit are «التربيع»; the night it is full is «البدر»; the night of the next conjunction is «المحاق». Each is the night its moment falls in, so they are not always nights 8, 15, 22 and 30.
- **A tap on a night** fills the card under the grid: «الليلة ١٥ ، البدر»; the evening it begins on («بدأت مع غروب الأربعاء ٢٣ ديسمبر ، ٥:٣٧ م», and «تبدأ» for a night still to come); its moonrise and moonset; how much is lit as it begins, in whole percent.
- **A night's rise and set** are those of the moon seen in its dark hours. On a night the moon is never up in the dark the card says «لا يُرى القمر هذه الليلة».
- The page opens on tonight. Another month opens on its first night.
- **One line under the card** says how the count is made and that it can differ by a day from the official calendar, naming the city.
- **The row «بداية الشهر»** under that line (26 December 2026) says which way the month is counted, «من الهلال» or «من البدر», and opens the Moon's page of settings, where it is chosen ("How the month is counted", above). Back from there is this page, counted anew if the choice changed, open on tonight. Where the month cannot be counted the page holds only its bar, and no row.

### The next crescent (H6)

Built 24 December 2026, as the board draws it; its reminder joined with the reminders (H4c, above).

- **The bar** names the crescent («هلال شعبان») and says which evening and how many nights away, counting tonight («مساء الجمعة ٨ يناير ، بعد ١٦ ليلة»).
- **The drawing** is the western horizon at sunset, to scale: one degree is the same length up and along. The sun is half down at the point it sets at; the crescent stands at its real height and its real place beside that point, turned the way its lit edge will face. Dashed lines mark every 5°, to 10° at least and as far up as the crescent needs. The crescent is drawn thicker than it is, to be seen at that size. Seen from the south the crescent stands to the right of the sunset point, and the drawing shows it so.
- **Six facts:** when the sun sets, when the moon sets, how long it stays after the sun, its height at sunset, how far to the left or the right of the sunset point, and how much is lit with its age in hours.
- **One line about seeing it:** under 5° at sunset, or less than 40 minutes after the sun, it reads «هلال رقيق ومنخفض ، قد لا تراه العين هذا المساء.» (the designer's limits, the owner's to set). The line then gives the evening after: how long the moon stays and how high it is. Above those limits only the evening after is given.
- **The evening before:** where the moon set before the sun that evening, a line says so and by how many minutes; the rule is said always: «الليلة ١ عندنا أول مساء يغرب فيه القمر بعد الشمس.»
- The app shows the sky, not a ruling: it never says a month has or has not begun for worship.

### The moon with the sun (H8)

Built 24 December 2026, as the board draws it. Three drawings, each with one sentence under it, and the numbers side by side.

- **«متى يظهر كلٌّ منهما»** is one line of a day, read from the right: from the noon before tonight's sunset to the noon after. The sun's hours above the horizon are yellow, the moon's a cream bar over them, with their moments named and a tick each quarter.
- **Its sentence** sets tonight's moonrise against the sunset: «أشرق القمر قبل غروب الشمس بـ ٤٨ دقيقة ، ويبقى الليل كله. ليلة الغد يشرق بعد الغروب بـ ٢٤ دقيقة.» A moon still to rise «يشرق». «ويبقى الليل كله» is said when the moon is up from the sunset to the sunrise after. A night with no moonrise has no sentence.
- **«من أين يأتيان وإلى أين»** is the sky from above: the circle is the horizon, its middle is overhead, north at the top and east at the right, as on a map. Three paths cross it: the moon's of tonight, the sun's of the day beside it, and the sun's on the longest day, dashed, to compare. Each path's highest point says its height.
- **Its sentence:** on the night of the winter full moon, north of the equator, with the moon at 75° or more, the designer's: «بدر الشتاء يمشي في طريق شمس الصيف: يشرق من الشمال الشرقي ويمرّ فوق رأسك. وشمس اليوم تبقى منخفضة في الجنوب.» On every other night: «يبلغ القمر الليلة ٨٥° ، والشمس ٣٥° في نهارها.»
- **Side by side,** the moon and the sun: where each rises, how high it gets, where it sets, and how steeply it climbs from the horizon, in whole degrees. What does not happen that day is «—».
- **«كل ليلة يتأخر شروقه»** has a bar for each of seven nights, as tall as the minutes its moonrise came after the one before, with tonight's in yellow: the two nights before tonight, tonight, and the four after. A week that crosses two months names both.
- **Under it, the week of the autumn full moon** on the same scale, around the evening of its date, and what autumn does: «في الخريف يتأخر ٢٦ دقيقة فقط ، فيشرق القمر قريبًا من غروب الشمس ٣ ليالٍ متتالية. مساء الخميس ١٦ سبتمبر ٢٠٢٧ يشرق ٦:٤٣ م ، بعد الغروب بدقيقتين.» "Near sunset" is within 40 minutes of it, before or after; the nights counted are the longest run of them; the evening named is the one whose moonrise is nearest its sunset.
- **To a screen reader** the drawings and the key to their colours say nothing and their sentences say it; each row of numbers and each bar is read whole («يشرق من ، القمر ٥٧° ، الشمس ١١٧°», «الليلة ١٥ ، ٦٤ دقيقة»). Each card's title is a heading. On the month's page a night is a button that says whether it is chosen: until 1 January 2027 it was heard and could not be pressed (`MoonHeardTest`).
- **At large text** the day's line grows taller with its words, and words that would meet are moved apart.
- **By day** the page stays on the night that began at the last sunset, as the head of the main page does: its line of a day, its moonrise and its moon's path are that night's, until the next sunset.
- Where nights cannot be counted the page has nothing to read, and its door is not shown; reached all the same, it says so in one sentence ("Far in the north or the south", above).

### Why the moon changes (H9)

Built 24 December 2026, as the board draws it. Both drawings are made from tonight's real positions, so they change every night.

- **«كما يُرى من فوق»:** the sun's light comes from one side; the earth is in the middle with the moon on its circle, at tonight's angle from the sun, each with its lit half towards the sun.
- **Its sentence:** «نصف القمر مضيء دائمًا ، وهو الذي يواجه الشمس.», then one by tonight's phase. Four are the designer's: full «الليلة القمر مقابل الشمس ، فنرى نصفه المضيء كله.»; a quarter «الليلة القمر على جنب الشمس ، فنرى نصف وجهه المضيء.»; a crescent «الليلة القمر قريب من الشمس ، فنرى من وجهه المضيء حافة رقيقة.»; the dark moon «الليلة القمر بيننا وبين الشمس ، فوجهه المضيء بعيد عنا.» Between a quarter and full, ours: «الليلة القمر بين جنب الشمس ومقابلتها ، فنرى أكثر وجهه المضيء.»
- **«طريقه بين النجوم»** is one strip for the whole road the sun and the moon travel, east at the left. Thirteen stretches are named by the star group each crosses (الحمل، الثور، الجوزاء، السرطان، الأسد، العذراء، الميزان، العقرب، الحوّاء، القوس، الجدي، الدلو، الحوت), nine bright stars near the road are dots, and the sun and the moon stand where they are tonight, with a bracket that says the angle between them.
- **Its sentence** names the group the moon is over, the bright star nearest it with how far, and the group the sun is in: «القمر الليلة في الثور ، قرب نجم قرن الثور (٦°). والشمس في القوس. كلما ابتعد القمر عن الشمس على هذا الطريق رأينا منه أكثر.»
- **The moon's group** is the stretch of the road it stands over, as the strip draws it, also on the nights it strays into a neighbouring group or one outside the thirteen.
- **The nine stars** by the names Arabic has for them: الثريا، الدبران، قرن الثور، الهنعة، رأس التوأم المقدم، رأس التوأم المؤخر، قلب الأسد، السماك الأعزل، قلب العقرب.
- **Four facts** close the page: the moon goes «١٣° نحو الشرق» each day (its mean), so its rise comes later each night by tonight's own delay («١ س و٤ د الليلة», «—» with no moonrise to compare), it returns to the sun every «٢٩ أو ٣٠ ليلة», and the sun takes a year.
- **One line under them** says what the dots are and whose names and borders these are.
- **At large text** the strip grows taller: a group's name with no room beside the one before it goes a line further from the strip.
- The page needs only a city, so it opens also where nights cannot be counted; its bar then names no night.

### The moon's notable moments (H10)

Built 24 December 2026, as the board draws it; the bell on each row joined with the reminders (H4c, above).

- **What is listed,** in time order: the full moons that have a name («بدر الشتاء», «بدر الحصاد»), each year's closest and farthest full moon, the moon near a planet, and eclipses of the sun and the moon. Only what can be seen from the city.
- **How far ahead:** the coming twelve months, and always the next eclipse of each kind even when it is later.
- **What makes each moment** (owner, 26 November and 2 December 2026):

  | Moment | When |
  |---|---|
  | بدر الشتاء | the full moon nearest the winter solstice of the place's hemisphere: December in the north, June in the south |
  | بدر الحصاد | the full moon nearest the autumn equinox of the place's hemisphere |
  | أقرب بدر ، أبعد بدر | the year's closest and farthest full moon |
  | القمر قرب كوكب | Venus, Jupiter, Mars, Saturn or Mercury within 3° of the moon, seen from the place, with both above the horizon and the sun at least 6° below it. The night is read every ten minutes, and the closest of those moments is the one shown |
  | خسوف القمر | partial or total, never penumbral, with the moon above the horizon at some minute of the partial phase |
  | كسوف الشمس | partial, annular or total, with the sun above the horizon at a contact or at the peak |

- **Each month's dark moon and crescent are not listed** (in November they were agreed to be). The month's page and the crescent's page tell them now, and the board's list has neither: twenty-four rows a year would bury what is rare.
- **One full moon with two names is one row:** «بدر الشتاء ، وأقرب بدر في السنة».
- **A moment in the night now** is said to be «الليلة» («الليلة ، يكتمل ٤:٢٨ ص»). Any other is given by its weekday and date, with its year when it is more than half a year away.
- **Eclipses** say their kind, the hour of their peak and their span. An eclipse of the sun says how much of the disc is covered, from the city. An eclipse of the moon says «والقمر يغرب» when the moon is within 2° of the horizon and sinking as the partial phase ends, and «والقمر يشرق» when it is that low and climbing as it begins.
- Distances are told to the nearest hundred kilometres, as on tonight's page.
