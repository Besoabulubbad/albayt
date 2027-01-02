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
  - They follow the text size as far as their line's height holds, to 130% ("Large text around the page", below); on a phone on its side, where the page is scrolled, they follow it whole, as all the app's words do. Where the longest places do not fit beside the surah, the place goes under it, still at the line's end. Nothing is cut or broken in its middle.
- **The paper around the page** is the board's: 6 above the line over the page, the page's first line straight under that line, and 6 under its last line. It was 8 above and below the page.
- **On a phone on its side (Z2)** the form is as before: the top bar lies over the top of the page, which is scrolled. The line over the page is the head of what is scrolled, under the bar's room, and the page bar follows the last line. Both stand at that form's margin of 32. How the bar leaves is in the next part.
- **On a wide screen held upright** (an unfolded phone, a tablet: wider than the app's column of 560, and taller than it is wide) **the page keeps the shape it was printed in and stands in the middle,** as large as its height allows. The line over it and the page bar stand at its own edges; the rest is paper. *What it mends* (27 December 2026): the page was given the whole width, and as its letters are held by the height, its words were drawn apart to reach both edges. On an unfolded phone of 690 by 829 a line stood half as wide again as it is printed.
  - The page does not move sideways when a recitation begins or the radio plays: the player bar takes a little of its height, and the gaps between the words take that.
  - On a phone held upright nothing changed: the page has the width, at the margin the person chose.
- **The room left to the page.** The top bar holds no words and does not grow with the text. Around an upright page nothing else does either: "Large text around the page", below.

### Large text around the page

The design's answer (round 4, point 9; built 31 December 2026): **the bars give way, not the page.**

- **Where:** wherever the page is fitted to its height, which is the reader held upright, on a phone, an unfolded phone and a tablet. On a phone on its side the page is scrolled and loses nothing to a taller bar: there the bars follow the text size whole, as before. A live's reciter scrolls his page too, so his page's lines are not held either.
- **Every bar is as tall as it is at 100%,** at every text size: the line over the page, the page bar, the player bar, the dock of the radio and of a live, the foot and the top bar of «تلاوة اليوم», «نهاية الحزب ٣», and the line of the fonts' download. So the page has the same room, and its letters the same size, at 100%, 130% and 200%.
- **Their words grow with the text size as far as that height holds, to 130% at most** (`textScale.mid`). A bar whose height comes from its buttons (the player bar, the two top bars) holds 130% as it is. A bar whose height comes from its words gives of the room over and under them, in the measure the two have: the line over the page has 4 over its words and 2 under them at 100%, and at 130% its words take nearly all of that. The sizes are tried from the largest down, a tenth at a time, and the largest that keeps the height is drawn.
- **Every button keeps its whole target and its spoken name.** Nothing of a bar hides sooner, and the page does not scroll.
- **Nothing is cut.** Where words need a line more than the bar has (the foot of «تلاوة اليوم» on the narrowest phone, the place under the surah), the bar is as tall as those lines make it at 100%, and the words are as large as that height holds, which can be less than 130%.
- **The foot of «تلاوة اليوم» keeps its button beside its words** at every text size here; its going under them from 150% is for a page that scrolls.
- The design system holds it in one place (`BarsOfAFittedPage`, `BarWords`), and the reader says which bars stand around a fitted page.
- **Checked by** `FittedBarsTest` (each bar's height at 115, 130, 150 and 200% against 100%, also at 320 of width; the words' size; the buttons' targets; a page that is scrolled; words on two lines), `FittedPageTest` (on a short screen the page's verse stands in the same place and is as large under every foot at every text size), and the page check, which finds no page made smaller by its bars on any of the 604 pages ([the Quran's testing page](../../testing/quran.md), "The page check").
- **The light page's paper is the cream inside the frame of الفاتحة's page** (`#F8F3E7`; the owner, 30 December 2026: "in quran light mode, I need to change the background color similar to الفاتحة yellowish"), so every light page is of one paper with the first two. The design has it since round 6 (1 January 2027).
- **Not in this version:** the fonts' progress line moving under the top bar (Q10b, with «التنزيلات»). «لون الصفحة» changes the page's colours alone since «إعدادات القراءة» was built (below).

### Where the reader is

The Mushaf remembers one place, on the phone alone: the last page read, with its first ayah (owner, 26 November 2026). A way in that names no page («افتح المصحف» on an empty shelf) opens there; before anything was read, page 1.

- **Reading moves it:** a page turned to by hand, by a recitation or by the radio.
- **A jump does not:** a result of the search, a row of the index or a link opens its page, and the place stays where the reading was.

### The page's letters

The reader and a live's reciter draw a page through the same piece (`MushafPageLines`, `core:ui`), so what is said here holds for both.

- **A page is drawn once, in the letters it will keep.** Until the phone has said which font the page has, its own or Digital Khatt, and page 1's where the page has a basmala, the page is its paper, with its line and its number in their places. It takes a moment at most: the font is on the phone, or it is said that it is not.
- **Its own font is read whole before anything is measured with it.** A font that cannot be read gives Digital Khatt, which draws the words' own letters. A page's codes are never given to another font.
- **Its font stays on the phone for as long as the app runs** once a page was opened, however many pages are turned after it; the next start keeps the thirty newest. Before 27 December 2026 the thirty newest were all that was ever kept: a page turned back to after a long sitting, and the basmala of a surah thirty pages after the first page opened, came out in the phone's own letters.

### What a screen reader is told on the page

The whole of it, with how it is proven, is in [the Quran's testing page](../../testing/quran.md), "Screen readers". In short (the design's answers, round 4, point 7):

- Each ayah is one stop: its name, then its words. The pause marks are passed over.
- «تُتلى الآن» comes before the name of the ayah that is heard, a recitation's or the radio's. It is not announced as the recitation moves.
- «بداية ربع حزب» comes between the name and the words where the print writes the quarter's sign; «موضع سجدة» after the words where it writes the prostration's.
- **Owed:** «نتيجة البحث» before the name of the ayah a search arrived at, once, with the reader's place moved to it. The reader does not know yet that a jump came from a search.

### The reader's bars hide by themselves (Q2, Z2)

Built 24 December 2026, by point B.6 of the design's answers. Where that point is silent, what was chosen is in [design-requests.md](../../design-requests.md), "Decided, not asked".

- **The top bar is the one that leaves:** back, search and the ⋮. The line over the page and the page bar belong to the page and always stay. The recitation's player bar is not the page's bar and stays too, and so does the radio's dock, which has that bar's slot while the radio plays.
- **When it leaves:**
  - 4 seconds after the last touch on the screen. Every touch starts the 4 seconds again, whatever it touched, and they do not run while a finger is on the screen.
  - When a page is turned, by a swipe, or by the recitation or the radio moving on to the next page.
- **A tap outside the words:**
  - With an ayah selected, it clears the selection, as before, and leaves the bar as it is.
  - With none selected, it hides the bar if it shows, and shows it if it is hidden.
  - Outside the words is the paper around the words and between them, the line over the page, the page bar, and the top bar's own room, between its controls and when it is hidden. The player bar is not, nor is the radio's dock: a tap on either between its controls does nothing.
  - A tap is a finger that came down and went up in one place. A finger that moved is not one, also where nothing scrolls.
- **A tap on an ayah** selects it, and brings the bar back if it was hidden.
- **What holds the bar.** While any of these lasts the bar does not leave, by the wait, by a page turn or by a tap:
  - an ayah is selected;
  - a sheet is open;
  - a line of confirmation shows;
  - the page on screen is loading or could not be opened;
  - TalkBack or VoiceOver is on;
  - the reader is in the daily reading's mode: the bar on top is then the reading's own, whose marks show the hizb's pages as they are turned ([daily-reading.md](daily-reading.md), "In the Mushaf").

  Each of them also brings a hidden bar back. When the last of them ends the bar is still there, and the 4 seconds start again.
- **The page never moves.** Neither does the keyboard move it: opened from a search whose keyboard is still closing, left for one that takes it, or under a sheet that is written on, the page is laid out in its whole room from its first frame ([shell.md](shell.md), "The keyboard"). A hidden bar keeps its room: the page is fitted once, with that room counted, and its letters and lines are the same with the bar and without it. The bar fades out and in, in `motion.base`; with reduced motion it goes and comes at once.
- **Hidden is hidden at once,** for a finger, a keyboard and whatever reads the screen: from the moment the bar starts to fade its controls cannot be pressed, focused or read.
- **With a screen reader the bar never hides.** A person who cannot see where the paper is cannot tap it to bring the bar back. The app asks the phone (`ScreenReader` in `core:platform`: TalkBack's touch exploration on Android, VoiceOver on iPhone) and follows the answer while the reader is open: turned on while the bar is hidden, it brings the bar back.
- **Back leaves the reader in one press,** whether the bar shows or not. A selection or an open sheet still takes Back first, as before.
- **On a phone on its side (Z2)** the rule is the same. Until this version the bar left while reading down and came back on scrolling up or on a page turn. Now scrolling does neither, and a page turn hides it. The bar lies over the top of the scrolled page: while it is hidden its place is the page's, and the words under it can be tapped.
- **Under a keyboard** (a tablet's, a foldable's, a computer's; 27 December 2026) the bar does not leave while the focus is on one of its controls: what a person stands on is not taken from under them. When the focus comes to the pages from outside them, it comes to the open page. *What it mends:* a search opened with a keyboard's Enter left the focus on the bar; four seconds later the bar left, the focus went to the page beside, and the reader turned to it by itself. With the keyboard on the screen this never happened.
- **«أخفِ الأشرطة وحدها»** is kept with the reading settings (`ReaderSettings.hideBars`), on until the person turns it off. Its switch is in «إعدادات القراءة» (Q5, below). Off, neither the 4 seconds nor a page turn hides the bar; a tap outside the words still does.
- **Nothing is counted here.** `setting_change` with `hide_bars` is sent by the switch.

### «إعدادات القراءة» (Q5)

Built 24 December 2026, as the board draws it; its two listening rows on 25 December 2026. Where the board is silent, what was chosen is in [design-requests.md](../../design-requests.md), "Decided, not asked".

- **The reader's ⋮ opens it,** and nothing else does in this version: it is the reader's own sheet, and the index's menu does not hold it.
- **What it holds, in order:** the title; «لون الصفحة» (كالتطبيق، فاتح، داكن); «الهوامش» (ضيقة، عادية); then one list of six rows: «القارئ», «استمع حتى» and «مؤقت النوم», each with what is chosen under its name and an arrow ("The three listening rows", below); «أبقِ الشاشة مضيئة» with its switch; «أخفِ الأشرطة وحدها» with «بعد ٤ ثوانٍ» and its switch; and «التنزيلات» with one line that says where the Mushaf's pages are, and an arrow.
  - «الهوامش» is not on the board. It is built, so it stays (design answers, "One printing"), right after «لون الصفحة», with the page's other look.
  - A switch is its whole row. A screen reader hears the row's name and «مفعّل» or «مغلق»; each label over a choice is a heading, and the chosen part says that it is chosen.
- **Every change applies at once and is kept on the device** (`ReaderSettings`; the three listening rows in the player's own settings, `ListeningSettings`). Choosing does not close the sheet.
- **The look is read before the reader draws anything:** its page never opens in one look and jumps to another. The page's colour is read before the app draws at all, with the app's own look.
- **«لون الصفحة» changes the Mushaf page's own colours, and nothing of the app's look.** «كالتطبيق» is the default: the page is light in a light app and dark in a dark one. «فاتح» and «داكن» give the page its light or dark set whatever the app's look (`mushafPage`, eight colours a side).
  - **With the page:** its paper and ink, the bands behind a selected and a recited ayah, the surah band, the frame of pages 1 and 2, the line over the page, the page bar, the line of the fonts' progress, and the top bar's icons, which are drawn on the paper.
  - **On the page's side too,** since they stand on the paper: the words and the button of a page that could not be opened, the focus ring of the top bar's controls, the ayah bar and the line of confirmation, which are filled with the ink of the ground under them, and the reader's player bar, which stands in the page's own column between the page and its page bar, and the radio's dock when it has that slot ("The radio on the Mushaf page", below). On a dark page in a light app they look as they do in a dark app: a dark page does not carry a white player bar.
  - **The app's look, as everywhere:** every sheet, «إعدادات القراءة» itself included. A sheet comes over the scrim, not on the paper. The dock under the app's other pages is the app's too.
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
- **Counted** (tracking plan, `setting_change`): `page_colour` (`app`, `light`, `dark`), `keep_screen_on` and `hide_bars` (`on`, `off`), `listen_until` (`whole_quran`, `surah_end`, `hizb_end`, `quarter_end`) and `sleep_timer` (`off`, `15`, `30`, `60`), once each time the setting changes. A choice made again is no change and sends nothing. «الهوامش» is not in the plan and sends nothing.

### The radio on the Mushaf page

Built 26 December 2026 (stage 4 of [its map](../stage-4-map.md), point 20; the owner, the same day: "ayah on air lit in the reader"). The design's answers give it in one sentence: on the Mushaf page "the radio's dock sits in that same slot" as the player bar. What the page does with the air is the owner's ruling; what was chosen where both are silent is in [design-requests.md](../../design-requests.md), "Decided, not asked".

- **While the radio plays, its dock stands in the player bar's slot:** between the page and its page bar. It is the dock the radio has on the main page ([ذِكر and the radio](dhikr.md), "The radio's dock"): the chosen station by its reciter's name («علي جابر»), over «على الهواء ، الآن: سورة البقرة» with the on-air dot, and stop at its end.
  - **It is the page's one control of the radio,** and the reader draws it itself. So the app's shell draws no dock under the Mushaf page, for either sound (ADR 0051: a page that holds the sound's own control shows no dock).
  - **Stop** ends the radio, as its dial does. The dock goes and the page has its height back. A screen reader hears «أوقف الإذاعة».
  - **A tap on its words** opens the radio's own page (R1) on top of the Mushaf; Back returns to the page ([the one history](main-page.md)). The radio plays on.
  - **While its sound is on its way** the line is «يُحمَّل الصوت», there is no dot, a ring turns around the button, and the button still stops. When the surah's name cannot be read the line is «على الهواء» alone.
  - **It never says an ayah.** The page lights it.
  - **It takes the page's side,** as the player bar does: dark on a dark page, light on a light one, whatever the app's look.
  - **A tap on it beside its two parts does nothing,** as on the player bar: it is not the page's paper.
  - **It is as wide as the player bar is:** the page's own width, 10 from its sides, also on a phone on its side and on a tablet. Upright it is 74 tall at every text size, and its words grow to 130% inside it ("Large text around the page"); the player bar is 98 at every size. On a phone on its side, where the page is scrolled, it grows with the text: 83 at 130% and 107 at 200%.
  - **It is under every page of the Mushaf,** whichever way the reader was opened: from «افتح السورة التي تُتلى», from the index, from a search.
- **The ayah on air is lit as a recited ayah is lit:** the same band, behind the ayah's own words in their printed shape, placed by the ayah's words on the page like every lit ayah.
  - **Which ayah.** The one this phone's sound is in, read against the timings the surah's file came with, the same ones a recitation follows. What is recited before a surah's first ayah is lit as its first ayah, as on a recitation.
  - **It is what this phone sounds** (changed in 0.14.1, 26 December 2026). The light follows the sound the person hears, whatever the clock says and however far this phone is from the air: a phone knows exactly which ayah it is sounding. In 0.14.0 the light also waited for the clock to be corrected by a server and for the phone to be within 2 seconds of the air; on the owner's phone, where the surahs' answers were already kept and no server was asked after the app started, nothing was ever lit.
- **Nothing is lit while no sound is heard. An ayah is never guessed.** The dock still shows, since the radio is on. That is:
  - **while the sound is on its way:** from the tap to the first sound, whenever it stops to fetch more, and in the gap between two surahs;
- **While the radio plays, the verse the page was opened at is not lit either.** A still ayah beside a sound that moves reads as the ayah being heard; «افتح السورة التي تُتلى» opens the page at the ayah the air was in at the tap, which with no timings is the surah's first. With no sound under way it is lit again, as after a recitation.
- **The page turns with the air by the rule it follows a recitation with.** There is one rule, for both:
  - The reader turns to the page of the ayah that is heard only while it is on the page of the ayah heard before it: it is following along.
  - **Turned away by hand,** or opened elsewhere, it stays where it is. The ayah on air is lit on its own page, which is not the one in front.
  - **Following is taken up again** by turning back to the page of the ayah on air: the next ayah on another page turns the reader.
  - **A gap does not end it.** The ayah last lit is remembered while the sound is on its way, so a reader that was following turns when the sound comes back on the next page.
  - **The next surah** is followed in the same way: the dock names it, its first ayah is lit, and the page turns to it. After the Mushaf's last surah the first is on air, and a reader that was following turns to the first page.
  - A turn made for the radio hides the top bar and moves the reading's place, as one made for a recitation does. On a phone on its side the lit ayah is brought into sight on the scrolled page, as a recited one is.
- **One sound** ([listening](listening.md), "One sound"). «استمع» on an ayah starts a recitation, which ends the radio at the tap: its dock goes, the recitation's player bar has the slot, and the ayah being recited is the one that is lit. The radio does not come back by itself.
- **A radio that cannot go on.** Its dock goes, as everywhere. Since nothing else on this page would say why, the line at the page's foot says it once, in the words of the radio's own page: «تعذّر تشغيل الإذاعة», or «الإذاعة تحتاج اتصالًا» when the next surah is not on the phone and could not be fetched. It stays four seconds, has nothing to press, and a screen reader is told it. A reader opened after the radio failed says nothing. A radio the person stopped, or that gave way to a recitation, or that its timer stopped, says nothing either.
- **A screen reader** hears the dock as on the main page: the station and the line as one button, and «أوقف الإذاعة», with «يُحمَّل الصوت» as its state while the sound is on its way. The ayah on air is not announced as it changes: it would be spoken over the recitation. The lit ayah has no words of its own for a screen reader, as a recited one has none.
- **Reduced motion:** the dot does not pulse and the ring does not turn; the page turns at once, as for a recitation.
- **Counted** ([tracking plan](../../analytics/tracking-plan.md), "When the radio is counted"): the dock's stop is the listening's one `radio_stop`, with `user`; the radio's page opened from its words is a `screen_view` of `radio` from `dock`. Nothing of the ayah on air, the surah or the page is sent, and no event is new.
- **It is not verse tracking.** Nothing listens to the sound: the ayah comes from the reciter's timings and the phone's place in the file. [The live's tracking](../../testing/verse-tracking.md) is another thing, and its page does not apply here; its first promise, that nobody sees a guess, is kept here too.

**Not built yet**

- **The words of a tap on the lit ayah.** It is an ayah like any other: a tap selects it, and «استمع» on it starts a recitation.
- **Outside the app:** nothing of the ayah on air is in the notification or on the lock screen.

**Checked by**

- `RadioListeningTest` in `core/audio`, over the radio's real player: the ayah said while it is heard and into the next surah, and none while the sound is on its way, off the air, on a clock that was not corrected, stopped or failed.
- `RadioOnPageModelTest`, over the app's own radio and recitation: the dock and the lit ayah in every state above, the page turning, turned away and taken up again, the gap and the next surah, stop, a recitation started over it, both failures, and what is counted.
- `RadioOnPageTest`, which lays the real reader out: where the dock stands, what it says in each state, its two targets, the tap beside them, the page's height given back, never with the player bar, the largest text on the narrowest phone, and a phone on its side.
- In the real shell, over the app's own table and loop: `RadioJourneyTest` (from «افتح السورة التي تُتلى» the ayah on air is lit, moves down the page with the air, the page turns at its end, a page turned by hand stays and following is taken up again, «استمع» stops the radio; on a clock that was never corrected the dock shows and nothing is lit; the dock in a reader opened from the index opens the radio's page and stops the radio) and `DockJourneyTest` (on every page of the app, one control stops the radio where there is one and never two). The lit ayah is read there from the picture of the screen.
- Pictures on Android: the page with the dock and the ayah on air lit in light and dark at 100, 130 and 200%, also at 320 dp; the sound on its way; the ayah not known; a page set apart from the app; the line of a radio that failed.
- The scripted drive `tooling/flows/radio-in-reader.yaml`, written and not yet run.
- Not seen or heard on a phone or an emulator.

### A live on the Mushaf page

Built 28 December 2026, in a build that has a sound for a live ([live-heard-beside.md](../live-heard-beside.md), "The dock").

- **While a live is heard beside the app its dock stands in the player bar's slot,** in the radio's own frame: the live's title over what is heard of it («مباشر ، تلاوة ، البقرة ١٥٢»), and the square at its end, which stops it. Its sizes, its side of the paper and what a tap beside its parts does are the radio's dock's, above.
- **A press on its words** opens the live's page on top of the Mushaf, and Back returns to the page with the live still heard.
- **Nothing of the live is on the page itself:** its ayah is not lit, and the page does not turn with it. The verse the page was opened at keeps its light.
- **A live whose sound stopped by itself is said** in the line at the page's foot, «توقّف صوت البث.», since a dock that goes is not seen by whoever reads. One that ended, or that the person stopped, is not said.
- **An ayah played on the page leaves the live:** one sound.
- **Checked by** `LiveOnPageModelTest` (the dock through a recitation, a break and the recitation again, with nothing lit and no page turned; its two parts; a sound that stopped and a live that ended; an ayah played), `LiveOnPageTest` (laid out: where it stands, every line it may have, the player bar in its place, the line at the foot, 200% at 320 dp), `LiveSoundJourneyTest` and the pictures `reader_live*`.

### The ayah bar, «علامة» and «أضف إلى مجموعة» (Q3, Q3c, Q3d)

**Since 1 January 2027 a collection is called «دراسة»** ([shelf.md](shelf.md), "Studies"): the sheet is «أضف إلى دراسة», its last row «دراسة جديدة», and the field «اسم الدراسة». The rules are those below.

Built 24 December 2026, as the board draws them. Selecting is as before: a tap selects an ayah, a long press on another extends the selection, a tap on it again or Back clears it.

- **The bar** has, from its start: «استمع», «انسخ», «شارك», «علامة», «المزيد». It replaces the order استمع، احفظ، شارك، انسخ، المزيد and the word «احفظ».
  - **«شارك» asks which,** as text or as a clip (V1), since 2 January 2027: [clip.md](clip.md), "Where it is offered".
  - There is no «مجموعة» button on the bar (Q3c says so). The way to the collections is the line that follows «علامة».
  - «المزيد» opens the board's sheet (Q3b) with «ملاحظة» since notes were built ("Notes", above). Under it is «ادرس» while one ayah is selected and the study is open ([study.md](study.md)). Last is «القارئ» with the name of who «استمع» will be heard from, since 2 January 2027 (version 0.45.1): a press opens the choice, and a choice comes back to the page with the ayah still selected, so that «استمع» is there. «المزيد» is on the bar while the selected ayahs are of one surah: a note is written on ayahs of one surah.
  - **The bar follows «حجم النص»** like every other word. It is a window of its own, and on Android it used to take the phone's text size only. At large text it wraps to two rows, as Q3 says, and it is never wider than the page less 8 at each side.
- **«علامة» saves at once** and the button says «محفوظة», with its mark filled. A second tap takes the bookmark off. With several ayahs selected it sets the bookmark on all of them, and says «محفوظة» once they all have it.
- **A bookmark is apart from the collections.** «علامة» puts the ayah in «العلامات» and nowhere else; taking it off leaves the ayah in every collection it is in. A collection's check does not make an ayah «محفوظة». Ayahs saved by earlier versions are bookmarks.
- **The line of confirmation is at the foot of the page,** 14 from its sides and 12 over what stands under the page (the page bar, or the player bar while a recitation is under way). It was at the top.
  - «حُفظت في العلامات.» carries «أضف إلى مجموعة» and stays five seconds. From large text the action goes under the words.
  - Every other line stays four seconds and has nothing to press: «أُزيلت من العلامات.», «نُسخت الآية», «نُسخت الآيات», and the lines about the radio, a live and downloads. A recitation that fails has no such line since 31 December 2026: its player bar stays and says why ([listening.md](listening.md), "A sound that fails").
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
  - The sheet stands on the keyboard. The page under it keeps its whole room and is not fitted again ([shell.md](shell.md), "The keyboard").
- **Other states.** Everything here is on the phone: there is no loading to wait for, nothing to be offline for and no account. Until the collections are read (at once), the sheet shows its one fixed row.
- **Counted** (tracking plan, Q4 and Q6): that an ayah was selected (`ayah_select`), which action of the bar was used (`ayah_action`), a bookmark set or taken off (`bookmark_set`), a collection made (`collection_create`) and ayahs put in one (`collection_add`). Never which ayah or surah, and never a collection's name.

**Not built yet**

- **The way to put an ayah in a collection is only the saved line,** as on the board. For an ayah that is already «محفوظة», that means taking the bookmark off and setting it again. (The shelf lists the bookmarks and the collections, and renames, deletes and reorders a collection, since 25 December 2026: "«المرجعيات»" above. It does not put an ayah in one.)
- ~~**A note on an ayah in a collection** comes with notes.~~ Built: "Notes", above.
- **Nothing in Q3, Q3c or Q3d only opens the shelf or a collection's page,** so no control was left out for that reason. The switch «قراءة ، دراسة» of the top bar is no longer in the design: round 6 opens the study from «ادرس».
- **What is typed for a name does not outlive the app being killed** while the sheet is open: it is kept with the screen's state, as the selection is, and not in what the phone saves for a killed app.
