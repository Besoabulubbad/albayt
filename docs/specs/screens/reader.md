# Screens: The reader

Part of [the screens' page](../screens.md), which lists every part and where it is. Each screen's decisions are written here when it is built; the board draws it, and these are the decisions on top of the board.

### The reader's bars (Q2)

Built 24 December 2026, as the board draws them. They replace the bar that held the surah's name, the gear and «الفهرس», and the page number in one piece.

- **The top bar** is on the page's paper: back at its start, search and ⋮ at its end. Each is a whole 48 target around the board's circle of 44, and stands where the board draws it.
- **The ⋮ opens «إعدادات القراءة»** (Q5), and that is the name a screen reader hears for it.
- **The switch «قراءة ، دراسة» is not drawn yet.** It joins with «دراسة» (stage 3): a control whose place does not exist is not drawn, greyed or locked. Until then the middle of the bar is paper.
- **There is no «الفهرس» in the bar,** and the surah's name is no longer a button. Back leaves the reader the way it was entered ("One history" above).
- **The line over the page** says the surah open at the top of the page at its start («سورة البقرة») and the place at its end («الجزء ٢ ، الحزب ٣»). The quarter is no longer said: the board's line has none.
  - It belongs to the page, not to the bars: each page carries its own line, which turns with it.
  - A page that is not there yet keeps the room of its line, so nothing moves when the page comes.
  - The surah is a heading for a screen reader.
- **The page bar** has «الصفحة ٢٣» at its start and «من ٦٠٤» at its end.
- **Both lines** are in `caption`, in the page's quiet colour (`mushafPage.muted`).
  - They stand in line with the verse: at the page's own margin, the narrow one or the wider one of «الهوامش».
  - They follow the text size, as all the app's words do. On the narrowest phone at the largest text, with the wider margin, the longest places do not fit beside the surah: the place then goes under it, still at the line's end. Nothing is cut or broken in its middle.
- **The paper around the page** is the board's: 6 above the line over the page, the page's first line straight under that line, and 6 under its last line. It was 8 above and below the page.
- **On a phone on its side (Z2)** the form is as before: the top bar lies over the top of the page, which is scrolled. The line over the page is the head of what is scrolled, under the bar's room, and the page bar follows the last line. Both stand at that form's margin of 32. How the bar leaves is in the next part.
- **The room left to the page.** The top bar no longer grows with the text, since it holds no words. On a screen where the page is fitted to its height, what the bars and lines take is in "The page check" of [the Quran's testing page](../../testing/quran.md).
- **Not in this version:** the fonts' progress line moving under the top bar (Q10b, with «التنزيلات»). «لون الصفحة» changes the page's colours alone since «إعدادات القراءة» was built (below).

### The reader's bars hide by themselves (Q2, Z2)

Built 24 December 2026, by point B.6 of the design's answers. Where that point is silent, what was chosen is in [design-requests.md](../../design-requests.md), "Decided, not asked".

- **The top bar is the one that leaves:** back, search and the ⋮. The line over the page and the page bar belong to the page and always stay. The recitation's player bar is not the page's bar and stays too.
- **When it leaves:**
  - 4 seconds after the last touch on the screen. Every touch starts the 4 seconds again, whatever it touched, and they do not run while a finger is on the screen.
  - When a page is turned, by a swipe or by the recitation moving on to the next page.
- **A tap outside the words:**
  - With an ayah selected, it clears the selection, as before, and leaves the bar as it is.
  - With none selected, it hides the bar if it shows, and shows it if it is hidden.
  - Outside the words is the paper around the words and between them, the line over the page, the page bar, and the top bar's own room, between its controls and when it is hidden. The player bar is not: a tap on it between its controls does nothing.
  - A tap is a finger that came down and went up in one place. A finger that moved is not one, also where nothing scrolls.
- **A tap on an ayah** selects it, and brings the bar back if it was hidden.
- **What holds the bar.** While any of these lasts the bar does not leave, by the wait, by a page turn or by a tap:
  - an ayah is selected;
  - a sheet is open;
  - a line of confirmation shows;
  - the page on screen is loading or could not be opened;
  - TalkBack or VoiceOver is on.

  Each of them also brings a hidden bar back. When the last of them ends the bar is still there, and the 4 seconds start again.
- **The page never moves.** A hidden bar keeps its room: the page is fitted once, with that room counted, and its letters and lines are the same with the bar and without it. The bar fades out and in, in `motion.base`; with reduced motion it goes and comes at once.
- **Hidden is hidden at once,** for a finger, a keyboard and whatever reads the screen: from the moment the bar starts to fade its controls cannot be pressed, focused or read.
- **With a screen reader the bar never hides.** A person who cannot see where the paper is cannot tap it to bring the bar back. The app asks the phone (`ScreenReader` in `core:platform`: TalkBack's touch exploration on Android, VoiceOver on iPhone) and follows the answer while the reader is open: turned on while the bar is hidden, it brings the bar back.
- **Back leaves the reader in one press,** whether the bar shows or not. A selection or an open sheet still takes Back first, as before.
- **On a phone on its side (Z2)** the rule is the same. Until this version the bar left while reading down and came back on scrolling up or on a page turn. Now scrolling does neither, and a page turn hides it. The bar lies over the top of the scrolled page: while it is hidden its place is the page's, and the words under it can be tapped.
- **«أخفِ الأشرطة وحدها»** is kept with the reading settings (`ReaderSettings.hideBars`), on until the person turns it off. Its switch is in «إعدادات القراءة» (Q5, below). Off, neither the 4 seconds nor a page turn hides the bar; a tap outside the words still does.
- **Nothing is counted here.** `setting_change` with `hide_bars` is sent by the switch.

### «إعدادات القراءة» (Q5)

Built 24 December 2026, as the board draws it; its two listening rows on 25 December 2026. Where the board is silent, what was chosen is in [design-requests.md](../../design-requests.md), "Decided, not asked".

- **The reader's ⋮ opens it,** and nothing else does in this version: it is the reader's own sheet, and the index's menu does not hold it.
- **What it holds, in order:** the title; «لون الصفحة» (كالتطبيق، فاتح، داكن); «الهوامش» (ضيقة، عادية); then one list of five rows: «استمع حتى» and «مؤقت النوم», each with what is chosen under its name and an arrow ("The two listening rows", below); «أبقِ الشاشة مضيئة» with its switch; «أخفِ الأشرطة وحدها» with «بعد ٤ ثوانٍ» and its switch; and «التنزيلات» with one line that says where the Mushaf's pages are, and an arrow.
  - «الهوامش» is not on the board. It is built, so it stays (design answers, "One printing"), right after «لون الصفحة», with the page's other look.
  - A switch is its whole row. A screen reader hears the row's name and «مفعّل» or «مغلق»; each label over a choice is a heading, and the chosen part says that it is chosen.
- **Every change applies at once and is kept on the device** (`ReaderSettings`; the two listening rows in the player's own settings, `ListeningSettings`). Choosing does not close the sheet.
- **The look is read before the reader draws anything:** its page never opens in one look and jumps to another. The page's colour is read before the app draws at all, with the app's own look.
- **«لون الصفحة» changes the Mushaf page's own colours, and nothing of the app's look.** «كالتطبيق» is the default: the page is light in a light app and dark in a dark one. «فاتح» and «داكن» give the page its light or dark set whatever the app's look (`mushafPage`, eight colours a side).
  - **With the page:** its paper and ink, the bands behind a selected and a recited ayah, the surah band, the frame of pages 1 and 2, the line over the page, the page bar, the line of the fonts' progress, and the top bar's icons, which are drawn on the paper.
  - **On the page's side too,** since they stand on the paper: the words and the button of a page that could not be opened, the focus ring of the top bar's controls, the ayah bar and the line of confirmation, which are filled with the ink of the ground under them, and the reader's player bar, which stands in the page's own column between the page and its page bar. On a dark page in a light app they look as they do in a dark app: a dark page does not carry a white player bar.
  - **The app's look, as everywhere:** every sheet, «إعدادات القراءة» itself included. A sheet comes over the scrim, not on the paper. The dock is the app's too.
  - **Behind the phone's own bars,** in the reader, the ground is the page's paper in that colour, and the bars' icons are light on a dark page and dark on a light one. Outside the reader both are the app's, as before. On the iPhone the icons do not follow the page yet (below).
- **«أبقِ الشاشة مضيئة» is on until the person turns it off.** While it is on, the phone does not dim or lock by itself as long as the reader is the screen in front.
  - It is let go the moment the reader is left (Back, or another page opened over it, such as the search or «التنزيلات»), the moment the app goes to the background, and the moment the switch is turned off. It is held again when the reader comes back to the front.
  - An open sheet of the reader does not let go: the reader is still the screen in front.
  - A recitation that goes on outside the reader does not hold the screen.
  - The app asks the phone through `ScreenAwake` in `core:platform`: the keep-screen-on flag of the app's window on Android, which asks for no permission and which Android drops with the window; the idle timer on the iPhone.
- **«أخفِ الأشرطة وحدها»** is the switch of what "The reader's bars hide by themselves" describes: on until the person turns it off. Off, neither the 4 seconds nor a page turn hides the top bar; a tap outside the words still does. Turned on again, the bar waits its 4 seconds once the sheet is closed.
- **«التنزيلات»** closes the sheet and opens that page over the reader; Back returns to the page. Its line says, in the words of the pages' row there: «الصفحات كلها على جهازك»; «يُنزَّل ، ١٢٠ من ٦٠٤»; «ينتظر Wi-Fi ، ١٢٠ من ٦٠٤»; or «ينتظر الاتصال ، ١٢٠ من ٦٠٤». Until the phone has said how many pages it holds, the row has no line. It says nothing of the recitation.
- **What left the sheet:** «تنزيل الخط» with its line, its size and the choice «Wi-Fi فقط» or «أي شبكة». They are in «التنزيلات», which holds the app's one choice of networks. The reader's one question on mobile data now says so, in the words of Q10b: «نزّل صفحات المصحف», «نحو ٥١ م.ب تُنزَّل مرة واحدة ، لترى الصفحة كما طُبعت. ويمكنك تغيير ذلك من التنزيلات.»
- **Its size.** The sheet is as tall as what it holds and never more than nine tenths of the screen; on a short screen or at large text its content scrolls inside it (Z5). It has no main button, so nothing is pinned.
- **Other states.** Everything here is on the phone: nothing loads, nothing needs a connection or an account, and there is no empty form. A choice cannot fail in a way a person could act on.
- **Counted** (tracking plan, `setting_change`): `page_colour` (`app`, `light`, `dark`), `keep_screen_on` and `hide_bars` (`on`, `off`), `listen_until` (`surah_end`, `hizb_end`, `quarter_end`) and `sleep_timer` (`off`, `15`, `30`, `60`), once each time the setting changes. A choice made again is no change and sends nothing. «الهوامش» is not in the plan and sends nothing.

### The ayah bar, «علامة» and «أضف إلى مجموعة» (Q3, Q3c, Q3d)

Built 24 December 2026, as the board draws them. Selecting is as before: a tap selects an ayah, a long press on another extends the selection, a tap on it again or Back clears it.

- **The bar** has, from its start: «استمع», «انسخ», «شارك», «علامة», «المزيد». It replaces the order استمع، احفظ، شارك، انسخ، المزيد and the word «احفظ».
  - There is no «مجموعة» button on the bar (Q3c says so). The way to the collections is the line that follows «علامة».
  - «المزيد» opens the board's sheet (Q3b) with «ملاحظة» since notes were built ("Notes", above). «ادرس» joins with «دراسة». It is on the bar while the selected ayahs are of one surah: a note is written on ayahs of one surah, and the sheet holds nothing else.
  - **The bar follows «حجم النص»** like every other word. It is a window of its own, and on Android it used to take the phone's text size only. At large text it wraps to two rows, as Q3 says, and it is never wider than the page less 8 at each side.
- **«علامة» saves at once** and the button says «محفوظة», with its mark filled. A second tap takes the bookmark off. With several ayahs selected it sets the bookmark on all of them, and says «محفوظة» once they all have it.
- **A bookmark is apart from the collections.** «علامة» puts the ayah in «العلامات» and nowhere else; taking it off leaves the ayah in every collection it is in. A collection's check does not make an ayah «محفوظة». Ayahs saved by earlier versions are bookmarks.
- **The line of confirmation is at the foot of the page,** 14 from its sides and 12 over what stands under the page (the page bar, or the player bar while a recitation is under way). It was at the top.
  - «حُفظت في العلامات.» carries «أضف إلى مجموعة» and stays five seconds. From large text the action goes under the words.
  - Every other line stays four seconds and has nothing to press: «أُزيلت من العلامات.», «نُسخت الآية», «نُسخت الآيات», and the lines about listening and downloads.
  - It is on the page, so a sheet covers it: it waits for the sheet to close, and its time starts then.
  - The saved line is about the selected ayahs: it goes when the selection changes or is cleared, so its action never has nothing to act on.
  - The ayah bar keeps clear of it: where the bar would stand at the page's foot (a selection that fills the page), it stands over the line.
  - A tap on the line does not reach the ayah under it, and a screen reader is told the line when it comes.
- **«أضف إلى مجموعة» (Q3d)** is a sheet over the selected ayahs, which stay lit under it. The ayah bar is hidden while it is open.
  - It lists the collections the person named, in the order they were made, each with the `layers` icon and how many ayahs it holds («٤ آيات»). «العلامات» is not one of them.
  - A collection that holds every selected ayah has a still check at its row's end; a screen reader hears that the row is selected. A tap puts the selected ayahs in, or, when it holds them all, takes them out. Nothing else of theirs changes.
  - The last row is «مجموعة جديدة». Before the person has any collection it is the only row.
  - The list is taller than its sheet's nine tenths only with many collections; then it scrolls inside the sheet like any other.
- **«مجموعة جديدة» asks for a name** in a sheet of its own, which takes the list's place. The board says it asks and does not draw it.
  - The sheet has the head «مجموعة جديدة», one field («اسم المجموعة») that is in use with the keyboard up as soon as it opens, a line under it, and the button «أضف», which stays at the sheet's bottom.
  - **A name** has at least one character that shows, once the spaces around it are left out, and at most 40 characters. The field takes no more than 40. Several spaces in a row are kept as one.
  - **No two collections share a name.** While the name typed is one the person already has, the line under the field says «لديك مجموعة بهذا الاسم.» and «أضف» cannot be pressed. Otherwise the line says «حتى ٤٠ حرفًا.»
  - «أضف», or the keyboard's done key, makes the collection and puts the selected ayahs in it. The list comes back with the new collection in it, checked.
  - Closing the sheet (Back, or a tap beside it) comes back to the list without making anything. What was typed is still in the field if «مجموعة جديدة» is pressed again, until the list itself is closed.
  - The sheet stands over the keyboard, as every page of the app ends above it.
- **Other states.** Everything here is on the phone: there is no loading to wait for, nothing to be offline for and no account. Until the collections are read (at once), the sheet shows its one fixed row.
- **Counted** (tracking plan, Q4 and Q6): that an ayah was selected (`ayah_select`), which action of the bar was used (`ayah_action`), a bookmark set or taken off (`bookmark_set`), a collection made (`collection_create`) and ayahs put in one (`collection_add`). Never which ayah or surah, and never a collection's name.

**Not built yet**

- **The way to put an ayah in a collection is only the saved line,** as on the board. For an ayah that is already «محفوظة», that means taking the bookmark off and setting it again. (The shelf lists the bookmarks and the collections, and renames, deletes and reorders a collection, since 25 December 2026: "«المرجعيات»" above. It does not put an ayah in one.)
- ~~**A note on an ayah in a collection** comes with notes.~~ Built: "Notes", above.
- **Nothing in Q3, Q3c or Q3d only opens the shelf or a collection's page,** so no control was left out for that reason. Left out for theirs: «ادرس», and the switch «قراءة ، دراسة» of the top bar.
- **What is typed for a name does not outlive the app being killed** while the sheet is open: it is kept with the screen's state, as the selection is, and not in what the phone saves for a killed app.
