# Screens: The shell: failures, page changes, shapes of screen, the update

Part of [the screens' page](../screens.md), which lists every part and where it is. Each screen's decisions are written here when it is built; the board draws it, and these are the decisions on top of the board.

### The first use: which language

Built 31 December 2026, on the owner's word that day: "main language of the app is Arabic. And we should ask users first use which language they prefer" ([ADR 0014](../../adr/0014-language-ready.md)). No frame of the design draws it; what was chosen is in [the design requests](../../design-requests.md).

- **It is the first thing the app shows** on a phone it was newly put on: the mark and the name, «بأي لغة تكون الصفحات؟» with "Which language should the pages be in?", and two buttons, «العربية» and "English". One press answers, and the app opens on the main page in that language.
- **«العربية» is first, and is the page's one main action.** The page is laid out right to left. Each line stands in both languages, since nobody knows yet which is read, and each button is in its own.
- **A note says what does not change:** the Quran is in Arabic in both, and the language can be changed in الإعدادات.
- **Nothing of the app begins before the answer:** no page, no line under the head, no download of the pages' fonts. What a widget or a notification asked for waits, and opens after it.
- **It is asked until it is answered.** Closed without an answer, the app asks again the next time.
- **Whoever had the app before is not asked,** and stays in Arabic. The app knows them by Android's own two times: a phone where it was updated since it was put there. So a person who puts it on a phone, never answers and then updates it is not asked again either; they have Arabic, and the choice in الإعدادات. On the iPhone, which nobody has yet, it asks whenever nothing was chosen.
- **Back closes the app,** as on the main page.
- **Every size:** in the column on a tablet; on a phone on its side the two buttons stand beside each other, so that both are seen; it scrolls when the text is large.
- **Checked by** `KeptLanguageTest` (asked until answered, never after an update), `LanguageJourneyTest` (asked first, each answer, and الإعدادات there and back) and the pictures `language_question`. The scripted flows answer it with «العربية» (`tooling/flows/parts/first-use.yaml`).

### When what the person keeps does not open

Built 31 December 2026 ([errors.md](../errors.md), version 6). No frame of the design draws these; what was chosen is in [the design requests](../../design-requests.md).

- **A newer version made the file:** one page in the app's place, drawn as the page of a required update is, with «ما على هاتفك حفظته نسخة أحدث من البيت.», «لم نغيّر فيه شيئًا. حدّث البيت لتجده كما تركته.» and «حدّث», which becomes the update's own progress and then «ثبّت».
- **The phone has no room for the file, at the first start:** the same page with «لا مساحة كافية على هاتفك.», what to do, and «أعد المحاولة».
- **The file was damaged and some of it did not read:** a sheet over whatever page is open when it is found, once: «تلف الملف الذي يحفظ مرجعياتك وإعداداتك.», what became of it, and «حسنًا».

### A failure no page answers: the shell's line

Built 25 December 2026 ([errors.md](../errors.md), "Nothing the net takes is silent"). The board has no frame for it; the designer answered it in round 5 ("A failure that belongs to no page"): the same dark line, with the mark of a failure in the place of the check, for six seconds, and no red.

- **When.** A press on a page starts work, the work throws what nothing caught, and the page has no words of its own for it. The app does not close (errors.md, version 1); and so that the press is not met with silence, the shell says the cause's line over whatever page is in front: «حدث خلل لم نتوقعه.» for what nothing foresaw.
- **How.** The design system's `Toast`, at the bottom of the page's column, above the dock, with the page's own 16 at its sides. The mark of a failure leads it (the icon of the warning line), and it has no button: the shell cannot do the page's work again, and the page under it is as it was, so the person presses again there.
- **How long.** Six seconds, two more than a line of confirmation, then it goes by itself.
- **One at a time.** A failure that comes while a line stands takes its place, and its time starts over: three that fail at once are one line.
- **For a screen reader** it is a polite live region: said once, when it appears.
- **Never a second line.** A page that says its own failure (today «التنزيلات», a collection, and the search while words are in its field) is not answered for. The search with an empty field shows its recent searches and has no place for a failure's words, so there the shell says it.
- **Not for work behind the pages:** what the app does by itself at its start or while it is open (the downloads' start, making القرآن ready, the check for a newer version) is written down and never shown.
- **Counted** ([tracking plan](../../analytics/tracking-plan.md), "When a problem is counted"): `problem` with the cause and the part `app`, once in a run for each different cause.

### One page gives way to the next

Built 24 December 2026. The owner, that day: "our motion in app was designed before the shape of the [app's] idea. I think we need to reset it, I don't like exit screen motion, does not feel that it blends. This app must be very wise for performance and feel." He was shown what the app did and three other ways, side by side, and took the first: "all cool for the new motion implement it."

- **What it was.** The app had never set this motion. It was the navigation library's own: on Android both pages faded through each other for 700 ms, so that two half-clear pages were seen at once; on the iPhone the same step was a 500 ms slide. Neither used the design's times, and neither stood still for a person who turned motion off.
- **Going in:** the page that leaves fades out first, in `motion.fast` with the `leaving` easing. The page that arrives then fades in over `motion.base` with the `standard` easing, moving a short step into its place. The two are never seen through each other. The whole change takes `motion.slow`, the design's time for "a page sliding".
- **Coming back** is the same, turned round: the page on top fades out with the same short step, and the page before fades in, still.
- **Which way.** A deeper page lies towards the end of the line: to the left in Arabic. It comes from there and goes back there.
- **Back under the finger** (Android's back gesture, the iPhone's swipe from the edge): the page before is there at once, underneath, and the page on top goes evenly as the finger moves, over `motion.slow`. A person sees where they are going and can change their mind.
- **Reduced motion:** the page changes at once. Nothing fades and nothing moves.
- **The same on Android and the iPhone,** in every place of the app: there is one history (above), so there is one motion.
- It lives in the design system (`PageChange`), and the shell hands it to the navigation's display. A screen never sets it.

**The other movements, read again the same day.** Sheets, the reader's bars, the turning ring and the on-air dot already took the design's times and stood still with reduced motion. Five did not stand still, and now do: a switch's thumb, a chip filling, the wash of a press, the reader turning by itself to the page being recited, and a scrolled page bringing the recited line into view. The last two also take `motion.slow` in place of the library's own spring. The theme hands the answer down (`LocalReducedMotion`), so a small movement inside a component needs no screen to pass it along.

**What a page costs as it arrives** (measured and worked on, 25 December 2026). The bar is `docs/guides/quality-bar.md`'s: "any screen transition: no dropped frames".

- **On the emulator** (version 0.11.0, the published build, nothing else running; the emulator's numbers, not a phone's): from the main page into قُرآن and back, twenty times, twice. 13.7% and 13.9% of frames took longer than a frame, about three at each change; median 19 ms, 90th percentile 30 ms, 99th 44 and 40 ms. Scrolling the index: 3.1%, median 17 ms, 99th 26 ms. The second round was no better than the first, so each change does real work in its first frames.
- **On the developer's machine,** `ArrivingPageSpeedTest` now reads seven arrivals frame by frame ([testing/README.md](../../testing/README.md), "Speed on the developer's machine"). Its times are that machine's main thread composing, measuring and laying out; nothing is drawn. They compare before with after and show which frames are heavy. They are not a phone's times.
- **Every arrival has one shape.** The press; a frame in which the history changes; **the frame in which the arriving page is composed and laid out, which is the heavy one,** and falls inside the leaving page's fade; a frame in which what the page read arrives; then about twenty frames in which only the motion runs (a tenth of a millisecond to one, each); and, when the change is over, a frame in which the page that left is taken down (2 to 5 ms there).
- **What an arrival asks for:** the index, the main page and حسابي run no statement and read no file as they arrive: the index is kept from the first time it is built, and the words of the screens are kept once read. The search runs 2 statements, the Moon page 3, الإعدادات 6, the reader 26; none on the main thread. (الإعدادات runs 7 since 26 December 2026: as a short list it reads what each row says, and the moon's row says whether anything reminds. And 10 since 31 December 2026: the row «تلاوة اليوم» reads the recitations, one kept value.)

**Found and removed**

- **A downloaded font was read from its file again by every screen that drew with it,** on the main thread, as the screen was composed: the surahs' names in the index, and in the reader each page's own font, the first page's (for the basmala) and the surahs' names, once for each of its three pages. A font's file is now read once and the family kept (`KeptFamilies`, Android): the surahs' names for as long as the app runs, and the eight pages asked for last, about a megabyte of files held open. In the index's heavy frame the reading alone was a fifteenth of the main thread's samples; none are left.
- **The reader laid out three pages where one is seen.** The pages beside the open one are kept ready for a swipe, and were laid out in the same frame as the open page. The reader now arrives with its open page alone; the two beside it follow once it has arrived, after the time a page takes to arrive and each in a frame of its own, the next one first. A page that is moved before that, by a finger or by the recitation, has them at once, so a swipe never meets an empty page.
- **The reader laid a page out twice when its font was on the phone:** first in Digital Khatt, then, a moment later, in its own font. A page is now shown together with the first word about its font, so it is laid out once, in the font it keeps, and never changes its letters after it is seen.

**The numbers, before and after** (that machine, busy with other work; before and after run in turn, twice; each number is the middle of ten arrivals, in milliseconds; with the Mushaf's own fonts on the device, as most people have them)

| Arrival | All its frames, before | Its heaviest frame, before | All its frames, after | Its heaviest frame, after |
|---|---|---|---|---|
| main page → قُرآن's index | 23.9, 21.2 | 8.7, 6.6 | 19.4, 16.4 | 5.2, 4.7 |
| قُرآن → main page (back) | 22.3, 21.7 | 7.2, 6.9 | 21.5, 20.6 | 6.3, 5.4 |
| the index → the search | 24.6, 20.1 | 6.5, 6.0 | 32.4, 30.7 | 9.4, 6.8 |
| the index → the reader at a page | 51.1, 53.7 | 15.6, 18.9 | 54.8, 45.4 | 11.4, 9.8 |
| main page → the Moon page | 17.2, 16.5 | 3.1, 2.7 | 17.9, 19.6 | 3.3, 3.2 |
| main page → حسابي | 19.6, 19.4 | 3.8, 4.8 | 22.4, 21.9 | 5.2, 4.4 |
| حسابي → الإعدادات | 25.6, 24.5 | 5.9, 5.8 | 26.0, 24.2 | 6.1, 5.5 |

- **What these show.** Two runs of the same code differ by up to a third on a busy machine: the search, which nothing here changed, read 20 to 32 ms. So only two differences are ones the measure can show. The reader's heavy work no longer falls in the leaving page's fade: before, two frames in a row there took 15 to 19 ms and 9 to 12 ms; after, one takes 6 to 9 ms, and the two pages beside follow after the change in frames of 6 to 11 ms each. Without the Mushaf's fonts, where three pages in Digital Khatt were fitted in one frame, the reader's heaviest frame went from 23.4 and 22.8 ms to 15.4 and 13.9 ms. The index's heavy frame is lighter by about a third. The same machine at rest reads about half of every number here.
- **The reader does the same work in all as before, in more frames:** it is composed in 8 frames where it was 7, and none is as heavy as its heaviest was.

**The moon's new drawing** (25 December 2026; "The Moon page" below says how it is made). The moon is now a picture shaded from its surface, in the head of the main page and on the Moon page, the two pages this measure walks. What it must not do is make either arrive heavier.

- **What an arrival does for its moon:** it finds the kept picture, and draws it. From the main page the Moon page's picture is made ahead, off the main thread, so the Moon page finds it. A moon whose picture is not kept draws a small picture made at once: 0.02 ms for the Moon page's, 0.16 ms for a month's thirty together, on that machine. Shading a picture takes 0.06 ms at the head's size and 0.8 ms at the Moon page's there, off the main thread (`MoonPicturesTest` prints them).
- **Held, and unchanged:** each of the two is composed in 5 frames, as before; the Moon page runs 3 statements and the main page none; neither reads a file as it arrives. The picture's arrival composes nothing.
- **The times, before and after in turn, twice** (that machine, busier than on the morning of the table above, with other builds waiting their turn; the middle of ten arrivals, in milliseconds; each cell is without the Mushaf's fonts, then with them):

| Arrival | All its frames, before | Its heaviest frame, before | All its frames, after | Its heaviest frame, after |
|---|---|---|---|---|
| main page → the Moon page, first round | 16.6, 23.9 | 3.4, 5.0 | 21.6, 23.8 | 4.4, 4.0 |
| main page → the Moon page, second round | 23.0, 20.9 | 4.6, 3.8 | 22.4, 28.0 | 4.7, 7.2 |
| قُرآن → main page (back), first round | 13.2, 29.4 | 3.5, 8.8 | 40.9, 24.6 | 12.7, 8.7 |
| قُرآن → main page (back), second round | 34.4, 23.2 | 10.4, 8.3 | 35.3, 25.4 | 11.5, 8.9 |
| main page → قُرآن's index, which nothing here changed, first round | 14.1, 33.0 | 5.3, 14.6 | 33.4, 29.8 | 9.2, 11.2 |
| the same, second round | 30.9, 32.8 | 7.9, 12.9 | 33.4, 26.1 | 9.7, 11.3 |

- **What these show.** The very first walk met a quiet machine: the index, which this change does not touch, read 14.1 ms there and 30.9 to 33.4 ms in the three walks after it. Past that walk no arrival differs by more than the index does. The fastest of each ten, which other work can only slow: the Moon page 12.1, 11.7, 16.0 and 13.7 ms before, 11.2, 11.5, 15.8 and 16.3 ms after. The measure shows no cost. It could not show one under a millisecond.

**Found and left**

- **The arriving page's own first composition** is what is left of the heavy frame: the index's is a dozen rows and some forty-five pieces of text, composed and laid out in one frame. Nothing in it was found to be done twice or without need. Making it lighter means composing a page before it is asked for or over several frames, which is a change to how pages are built, not a repair.
- **The page that left is taken down in one frame** after the change. It is the navigation's own work.
- **Settings are read from the database at each arrival** (الإعدادات, the reader's look, the Moon page), off the main thread, and arrive a frame after the page. Keeping them in memory would put that frame's work into the heavy frame, not remove it, so they are left.
- **The reader fits a page by measuring each of its words** on the main thread, about 150 on a full page: two fifths of the frame in which a page is laid out. A cheaper measure that gives the same widths is possible; it is the page's own fitting, which the whole-Mushaf page check guards, and is a change of its own.
- **Each reader reads the basmala's words again** (up to 6 of its 26 statements), off the main thread.

**Not known until it is measured on a phone:** whether a frame is dropped. The developer's machine draws nothing: what the two pages cost the graphics processor while each fades in a layer of its own, and what the arriving page's first drawing costs when it becomes visible, are in none of the numbers above. On a real phone, in the middle of the range, with the release build: the same seven arrivals, twenty times each, read from the phone's own frame times, and which frame of a change is late (the one the page is composed in, the first one it is seen in, or the one the page that left is taken down in).

### The keyboard

Mended 27 December 2026. The owner, on his phones that day: "I found the shrinking problem while moving between screens in quran search. the keyboard squeeze it. if it's not open it's so smooth."

- **What it was.** The shell kept every page on the screen above the keyboard, whether it was written on or not. A result pressed with the keyboard up opened the Mushaf's page in the room the keyboard left, drew it small, held it so through the whole change of pages, and let it jump to its size as the keyboard closed. The keyboard did not even begin to close until the change was over, because the search, with its field in use, was still on the screen. The other way it was the same: a page left for the search was squeezed as the field took the keyboard.
- **Only what is written on ends above the keyboard:** a page with a field in it, or a sheet with a field in it. It ends where the keyboard stands at each moment, so the field in use and the button that keeps what is written stay in sight.
- **Every other page has its whole room at once,** whatever the keyboard does: going, coming back, and while two pages are on the screen together. The keyboard opens and closes over it.
- **A sheet that is written on stands on the keyboard by itself.** The page under it stays as it is: the Mushaf's page is no longer fitted again behind «مجموعة جديدة», nor the Moon's page behind «مدينتك». The scrim stays whole.
- **No page says which it is; its field does.** Each field of the design system tells the page or the sheet around it (`KeyboardRoom`). So a page newly made with a field ends above the keyboard with nobody remembering to ask for it. `:tooling:konsist` holds that a field is drawn only in the design system, and that each one says it.
- **A page that is left puts its keyboard away at once,** in the moment another place comes on the screen, and does not leave it to the next page to close. A sheet does the same as it closes.
- **Coming back to a page with a field does not bring the keyboard up.** The search shows its results, where they were left; a press in the field goes on writing. The search takes the keyboard once, when it is opened.
- **The dock** stands on the keyboard while the keyboard is up, as before, and takes no more of the pages' room than it does without it. The shell's own line for a failure stands above the keyboard too.

**Every page and sheet that is written on** (27 December 2026)

| Where | What is written | What stands with it |
|---|---|---|
| The search | What is searched for, and in «بحث متقدم» the words to leave out | «اعرض …», at the page's foot |
| A note's page | The note | Nothing: it is kept as it is typed |
| «بث جديد», and the page of a live its person set | The live's title | Its button, reached by scrolling |
| «طلبك أن تتلو» | The four answers; once it is sent, the conversation | «أرسل الطلب»; «أرسل» |
| A request, for those who answer it | The conversation; in its sheet, the sentence of a no | «أرسل»; «اعتذر» over «تراجع» |
| «الحسابات» and «الأدوار» | Who is looked for | The people found, under it |
| «سطر الإعلان» | The line | «احفظ», once it is changed |
| The sheet of a subject | Its name and its line | «احفظ» |
| The sheet of the name people see | The name | «تابع», or «احفظ» |
| The sheets of a collection's name: in the reader, on «المرجعيات», on its own page | The name | «أضف», or «احفظ» |
| The sheet «مدينتك» | The city looked for | The cities found, under it |

**Checked by**

- `KeyboardNeverSqueezesTest`, in the real shell over the real Quran, one frame at a time, with a keyboard slower than any phone's (it stands through the whole change and then closes): every word of the Mushaf's page is in the same box, from the first frame it is laid out in, as with no keyboard; on the way back too, and while a search opened from the page takes the keyboard. The live's check, a page of another feature with a button at its foot, the same.
- `WrittenPagesTest`: every row of the table above, in the real shell, on a phone of 320 by 568 at 200% text with a keyboard of 253: the field in use is in sight above the keyboard, a sheet's button whole with no scrolling, a page's button whole once scrolled to, and the Mushaf's page under its sheet as it was.
- `KeyboardRoomTest`, on the pieces alone.
- **On the emulator, before** (main as it stood just after 0.19.1; Android 17, 1080 by 2424; a screen recording read frame by frame): البقرة ٢٥٥ opened from the search with the keyboard up. How tall the lit ayah stood on the screen, whose own height is 756 pixels: 428 for the first 14 frames (0.39 s), the whole change of pages and more; then 444, 744 and 756 as the keyboard went. The page had its size 0.62 s after it was first seen. In those 14 frames the keyboard had not moved.

**Not looked at:** the iPhone. The code is the same; its keyboard was not tried.

### Every shape of screen: the column, the phone on its side, sheets (Z1, Z5, Z6)

Built 24 December 2026, on what the app has today. The rules are the design's (the answers file, "Sizes"); these are the decisions on top of them. Their numbers are the token file's: `size.columnMaxWidth` and `size.sheetMaxWidth` (560), `size.shortHeightBelow` (480), `share.sheetMaxHeight` (nine tenths).

**The column**

- **Every page but the reader keeps the phone layout, in a column in the middle, at most 560 dp wide.** The sides stay empty. The app's shell does it for every page, in one place, so a new page is in its column without doing anything. On a phone held upright the column is the whole screen and nothing changes.
- **The reader fills the width,** as before: its page says so to the shell.
- **The sides show the ground of the page:** the app's own, and the Moon pages' dark under a Moon page, where they come and go with the page.
- **The dock keeps to the column** under every page that has it (Z6: the bottom bar stays at the bottom of the column). The page of a required update (U4) is in the column too.
- **No screen is locked to one direction.**

**A short screen: under 480 dp of height**

- **The height that counts is the room a page has:** under the status bar, over the dock and, where it is written on, over the keyboard ("The keyboard", above). So a phone upright with its keyboard open is short too, as the design says.
- **The main page puts قُرآن beside ذِكر (Z1, for the page of two places; 25 December 2026):** the square at the start in its own size, 164 by 164; the row 12 from it, as high as a row is anywhere (72 at least), in the middle of the square's height; 6 under the head. Neither is stretched to the other: the board's Z1 has three rows that share the height of a square 190 wide, and one row as tall as that would be a second square (design-requests.md, "The main page of two places"). With the head, all of it fits a phone on its side without scrolling. Nothing else is rearranged.
- **It needs width as well as shortness:** the square stands beside its row only where the row keeps at least the width a 320 dp phone gives it, which is from 496 dp. A room that is short and narrow (a small split window) keeps the upright layout and scrolls.
- **At large text the square stays beside its row** on a short screen; it does not lie down as a row there. It is 164 at least and grows to what its name needs, so a name is never cut.
- **With a line under the head** (an update, the word about counting) the page may be taller than a phone on its side, and then it scrolls.
- **No other page has a short form of its own yet:** each keeps its layout in the column and scrolls under its top bar. الإعدادات and the Moon pages are pictured that way; the search, the downloads, حسابي, «عن البيت», the sources and «ما نحفظه عنك» are in the column by the same rule and have no picture on a phone on its side yet. The index has its short form: see "The index, سورة and الجزء" above.

**Sheets**

- **A sheet is never taller than nine tenths of its room,** so the page under it always shows.
- **What is taller scrolls inside the sheet, and the sheet's main button stays at its bottom (Z5).** This holds for every sheet without its doing anything: the sheet's content scrolls by itself. The sheets with answers keep them in place: before Android's question on installing (U3), before the phone's question on notifications (the update's and the moon's), the question on mobile data (the reader's and the downloads'), and deleting a surah's recitation.
- **A sheet whose content is a list that scrolls by itself** (the cities, the places of the advanced search) keeps its head in place over the list. **On a short screen the city sheet lets all of it scroll,** the row for the phone's place, the search and the cities together under the title, so the cities are not left a sliver.
- **A sheet is at most 560 dp wide, in the middle,** over the reader as well. **Its scrim covers the whole width,** the empty sides of the column too, and a tap anywhere on it closes the sheet.
- **Its scrim reaches the top of the screen,** behind the phone's status bar (25 December 2026). In version 0.11.0 the strip behind the status bar stayed light over a dimmed page, seen with «إعدادات القراءة» open on the emulator: the shell keeps a page under the status bar, a sheet is part of its page, and its scrim was as tall as the page. The shell now tells a page how tall that strip is, and the scrim covers it, on every page. A page that reaches the top itself (the Moon page) had it right. Under the sheet nothing changed: the sheet stands over the dock and over the strip behind the phone's navigation bar, which are not dimmed.

**Checked by**

- Tests that lay the real components out and read where everything is: the main page on five shapes of screen, a sheet's height, width, scrolling and pinned button, a tap on the scrim beside the column, the scrim's own bounds under a strip the height of a status bar; and the real shell on a phone on its side, where the pages keep to the column, a sheet is 560 in the middle and the reader fills the width. The real shell on a phone with a status bar (`SheetScrimJourneyTest`): the test's phone has none, so the window is told of one as Android tells it, the page is first seen to stand under it, and then the scrim of a sheet of the index and of «إعدادات القراءة» begins at the very top. The pictures have no status bar, so none of them shows the strip and none changed.
- Pictures on Android, as the board draws the two shapes: a phone on its side at 800 by 360 (light and dark, at 100, 130 and 200%) and a tablet upright at 800 by 1140 (light and dark). They are drawn for the pages whose layout answers to the shape: the main page (alone, and with a line under its head), الإعدادات, each Moon page, the Moon page's two sheets, and a sheet with two answers.

**Not built yet**

- **A page's top bar does not scroll away on a short screen.** The design lets the top bar of a page with nothing pinned leave with the page and come back on the first pull down. Today every top bar stays, as it does upright.
- The short forms of the live (Z3, Z4) come with the live. The reader on its side (Z2) is as built before.

### The app's own update (U1 to U6)

Built 23 December 2026, for the app handed out as a file (ADR 0041); the notification's states on 24 December. The store build and the iPhone app show none of it.

- **The line under the main page's head** carries the update: «تحديث متوفر» with «حدّث» (U1), «يُنزَّل التحديث ، ٤٠٪» with its bar (U2), «التحديث جاهز» with «ثبّت», and «تعذّر التحديث» with its reason and «أعد المحاولة» (U5). It is on the main page only, stays until the person updates, and never blocks the page.
- **A fourth reason** (25 December 2026, [errors.md](../errors.md), version 1): when the update's own work throws what nothing caught, the app does not close; the line, the row in الإعدادات and the notification say «تعذّر التحديث» with «حدث خلل لم نتوقعه.» and «أعد المحاولة», which goes on from what is already on the phone. It is never said for a cause one of U5's three names.
- **Two reasons more, and each of the others said only where it is true** (31 December 2026, [errors.md](../errors.md), version 8, in part). The line, the row in الإعدادات, the required update's page and the notification say the same:
  - **The place answered, and not with the file** (a refusal, or an error of its own): «الخدمة لا تستجيب الآن ، حاول بعد قليل.» with «أعد المحاولة». It was said as «لا اتصال الآن.», which is untrue of a phone that is connected. What is here of the file stays and is gone on from.
  - **The phone blocked the install** (Android's own answer for a device's policy or a service that checks app files): «لم يسمح هاتفك بتثبيت التحديث.» with «ثبّت». It said nothing before. The checked file stays; nothing is fetched again, since a new download cannot change what the phone allows. A person's own no still says nothing.
  - **Android will not put the file in the app's place** (it conflicts with what is installed, or does not fit the phone): «حدث خلل لم نتوقعه.» It was said as a file that did not pass its check and fetched anew, to end the same way. The file passed its checks and stays; «أعد المحاولة» leads to «ثبّت».
  - **More bytes than were published** is a file that did not pass its check, and what came is deleted. **A write that fails** is no room on a full phone, and on a phone with room what the app did not expect; it is no longer guessed from the room left after any failure.
  - **A part of the file that the place cannot go on from** is deleted and the file is asked for whole, once, without a word.
  - Not seen on a device: the published place does not refuse its files, and nothing on the emulator blocks an install. The tests plant each end.
- **The app asks for the latest version** each time it comes to the front, at most once in fifteen minutes, and in the background about twice a day.
- **«ثبّت» the first time** opens the sheet before Android's question (U3). «تابع» opens Android's screen; back from it, the install goes on by itself if the person allowed it. «ليس الآن» keeps the fetched file and its line.
- **From «ثبّت» until Android's installer is done** (owner, 24 December 2026: on his phone the installer took a while to show, and the app gave no sign it had heard the press). The line, the row in الإعدادات and the required update's page say «يُثبَّت التحديث» at once, with a turning ring where the button was, and keep saying it through Android's own question and its installing. If the person closes Android's question, or the install stops, «ثبّت» is back; if Android ends the install without telling the app, the app notices that too and does the same. What becomes of the app then is said with it ("What the person is told before the app closes", below). The app's own part of the hand-over was measured on the emulator at a tenth of a second (an 8 MB file copied in 10 ms, Android's question on screen 80 ms after); what a phone adds to that is Android's.
- **A required update (U4)** takes the whole app: no screen, no dock, and Back opens nothing. While it downloads, the button becomes the bar with «يُنزَّل التحديث ، ٤٠٪» under it. When it stops, the reason takes the place of the page's line and the button says «أعد المحاولة»; the board does not draw this state.
- **The notification (U6)** is for a person who is not in the app. It is one notification, on its own channel «تحديثات البيت», with no sound and no vibration, and each state takes the place of the one before:

  | State | Title | Line | Button |
  |---|---|---|---|
  | A version the background check found | «تحديث متوفر للبيت»; a required update takes U4's «حدّث البيت لتكمل» | The version and its size: «الإصدار ٠٫١٫١ ، ٨٫٤ م.ب» | «حدّث» |
  | The file is coming | «يُنزَّل تحديث البيت» | The percent, «٤٠٪», and a bar | None |
  | The file is here and passed its checks | «تحديث البيت جاهز» | «الإصدار ٠٫١٫١. يُغلق البيت أثناء التثبيت.» | «ثبّت» |
  | It stopped | «تعذّر تحديث البيت» | The reason, one of U5's three | «أعد المحاولة» |

  - **It is told once for each version,** by the background check that found it, and only while the app is not on screen. A version the app learned of while it was open is not told.
  - **«حدّث» and «أعد المحاولة» fetch the file without opening the app.** The download runs as a foreground service, so it goes on while the app is not on screen; the notification shows its percent, at most once a second, and then how it ended. Pressed in a process that has just started, it first asks for the latest version, which brings back what was found before.
  - **While the file comes** Android is asked not to let the notification be swiped away. Up to Android 13 it stays; from Android 14 a person may swipe it, and it comes back with the next percent.
  - **«ثبّت» opens the app, which installs** as its own «ثبّت» does: the sheet before Android's question the first time (U3), then Android's own question. Nothing is installed from the notification itself.
  - **A tap on the notification itself** opens the app, in every state, as the person left it. That is the main page unless they left the app on another screen. U6 asks for the main page always; that is not built.
  - **One state has a channel of its own:** the update a person asked for is done, and the app stayed closed ("After the install", below).
  - **It goes when the app comes to the front,** in every state. A download under way goes on, and the line on the main page carries it from there. What it says of a version on offer also goes when a check finds that nothing newer is left; the notice that an update is done does not (below).
  - **Nothing is shown** while the app is on screen, to a person who does not allow the app's notifications, or once they turned «تحديثات البيت» off. The app asks for that leave once, the first time «حدّث» is pressed in the app (below).
  - **A download that is under way when the person leaves the app is taken up by the notification** (the design's answers to round 4, point 8; built 31 December 2026). It is the person's own, whichever «حدّث» began it, the app's or the notification's. As the app's last screen leaves, the service behind the notification's «حدّث» is started and follows the same download from where it is: its percent, then «تحديث البيت جاهز» with «ثبّت», or «تعذّر تحديث البيت» with its cause and «أعد المحاولة», in the quiet channel, with no sound. Android keeps the app alive while that service runs.
    - **It goes when the app is opened;** the download goes on, and the line on the main page carries it from there. Left again, it is taken up again.
    - **Only a download under way is taken up.** A version that is on offer, or a file that is ready, is told of as before: by the background check, once for each version.
    - **A turn of the phone is not a leaving,** and starts nothing.
    - **Whoever does not allow the app's notifications** is shown nothing, and the download is kept running all the same. «تحديثات البيت» turned off does not hide it: that switch is for what the app tells by itself, and this the person asked for.
    - **Android's own rule:** an app may start a foreground service as it "transitions from a user-visible state, such as an activity" (Android's documentation, "Restrictions on starting a foreground service from the background"). Where Android refuses all the same, the download goes on as before this: for as long as Android keeps the app, its end told by the line the next time the app is opened.
    - **Tried on an emulator with Android 17** (31 December 2026), with a build of the change that was offered a published version. Left with the press of «حدّث»: the service was in the foreground within two seconds (Android's log: "Background started FGS: Allowed") and the notification said «يُنزَّل تحديث البيت» with ١٩٪, ٥٣٪, ٩٦٪, then «تحديث البيت جاهز»; it went when the app was opened. On a link made slow, where nothing arrived, it said «تعذّر تحديث البيت» with «لا اتصال الآن.» after about twenty seconds. In the runs where the file was ready before the app was left, Android's log shows no start, and Android froze the app within two minutes of the leaving, which is what a download left alone would meet. **Not tried on a real phone:** a maker's own rules for background work are not Android's.
    - **Not covered:** a download that begins only after the app has left the screen is not taken up; Android lets the service start at the leaving and not later.
  - **If Android ends the app while the file comes,** the notification goes with it. What was fetched is kept, and the next «حدّث» goes on from there.
- **At large text (from 150%)** the line's button goes under its words, at the line's end.
- **What the person is told before the app closes** (27 December 2026; the owner, with two phones: "one of them close the app the other dose not. it's unpredictabhle"). Android ends the app for its update on every phone. What follows differs, and one short sentence says which it will be on this phone:

  | What this phone does | The sentence |
  |---|---|
  | The app is open again by itself | «يُغلق البيت ويفتح من جديد.» (the board's own words, U6 and U8) |
  | Android opens it again, and now and then takes that back; its notice comes up then | «يُغلق البيت ويفتح من جديد ، أو يظهر إشعار يفتحه.» |
  | The same, and it may not notify | «يُغلق البيت ويفتح من جديد ، أو يُفتح من أيقونته.» |
  | It stays closed, and its notice comes up over the screen | «يُغلق البيت ، ثم يظهر إشعار يفتحه.» |
  | It stays closed, and it may not notify | «يُغلق البيت ويبقى مغلقًا ، ويُفتح من أيقونته.» |

  - **Which one is a matter of the phone's Android and of the person's leave, never of the phone's make:**

    | Android | After the update | Known by |
    |---|---|---|
    | 17 and later | The system shows its own page («Updating…») in the app's place and opens the app again, when it was in front as the install ended. **Not every time:** it may stop the app a second time as it replaces it, and with that it throws away both the screen it had just opened and its own word to the new version that it was updated | Emulator, every time; a Samsung S25, open again after 0.3 s going to 0.19.1, and closed going to 0.20.0 |
    | 10 to 16 | The app stays closed. Android stops an app that is not on screen from opening a screen ([Android's page](https://developer.android.com/guide/components/activities/background-starts)), and an update is not among the exceptions. Three ways were tried on Android 16, each written as Android documents it, and it refused each («Background activity launch blocked»): the new version opening its screen as it is told of the update; the install's own answer handed to a screen in place of a receiver, plain and with the app's leave given to it; and `setDontKillApp`, which is for a part added to an app and changes nothing for a new version | Emulator with Android 16; the owner's Samsung A34 |
    | 8 and 9 | The new version opens itself: the limit above begins with Android 10 | Emulator with Android 9 |

  - **Where it is said.** While it installs («يُثبَّت التحديث»): in the main page's line, in the version's place; in the row in الإعدادات; and on the required update's page, under the ring. **In the row and on the required page it stands beside «ثبّت» already, before the press:** Android's own question comes up in the middle of the screen within a tenth of a second, over both of them, and once it is answered a quick phone ends the app within a twentieth of a second. The line on the main page is above that question and stays readable behind it.
  - The app looks at what the phone lets it do each time the person comes to one of its screens, and at the press.
- **After the install,** where the app stays closed, the new version says that the update is done, in the update's notification: «اكتمل تحديث البيت», «الإصدار ٠٫١٫٧ ، اضغط لتفتح البيت.»; a tap opens the app. Not shown while the app is on screen, or to a person who does not allow notifications.
  - **After an update the person asked for with «ثبّت», it comes up over the screen** (27 December 2026): until then it was silent in every sense and waited among the notifications, and on the owner's phone it was not seen. It is on a channel of its own, «اكتمال تحديث البيت» («يظهر فوق الشاشة ، بلا صوت ، حين يكتمل التحديث ، ليُفتح منه البيت.»), of high importance, with no sound and no vibration. Android shows it over the screen for about five seconds and then keeps it among the notifications.
  - **After any other update** (a developer's install over the app, another installer's) it is said in the shade alone, on «تحديثات البيت», as before. The app tells the two apart by Android's own word: which app the install came from. Only «ثبّت» makes البيت that app.
  - **A person who turned «تحديثات البيت» off is not told through the new channel either.** One who turns the new channel alone off is still told of new versions.
  - **Where the app is on its way back by itself nothing is said,** so that no notice flashes over it. A second after it starts, the new version asks Android whether a screen of the app is here or on its way. When none is (the person had left the app while it installed, or Android took the screen back), the notice comes up at once; when one is, it is waited for, up to four seconds more.
  - **The new version finds for itself that it was just updated** (27 December 2026), and does not wait to be told: Android's word may never come. Its process looks, as it starts, whether the app's own install put this version here in the last half minute. Whichever comes first, the word or the look, sees to it, once. *What it mends:* on the owner's S25, going to 0.20.0, Android stopped the old version, queued its word to the new one and started the screen again; a hundredth of a second later it stopped the app a second time, which dropped the word and the screen. The process then started with no screen and knew nothing. He waited before a closed app, and opened it from its icon after 6.7 seconds.
  - **It stays until the person taps it, swipes it away or opens the app.** Only a newer version found takes its place. A check that finds nothing newer leaves it: the new version's first check always finds nothing newer, and when the check twice a day has fallen due it runs in the second the new version starts. Before 26 December 2026 that check took the notice away (on the emulator, 0.15.0 over 0.14.1: the notice was up for six tenths of a second).
  - **Android's own clearing does not take it.** As Android replaces an app it takes away every notification of that app, and nothing orders that before the new version's notice. So the new version looks at its notice once more, three seconds after it said it, and puts it back if it is gone. Not once the person has opened the app, and not over a newer version found meanwhile. (26 December 2026, on an emulator kept busy: Android's clearing came a hundredth of a second after the notice of 0.15.0 and took it.)
- **Where the app comes back to:** the main page, by either way, on every Android, wherever «ثبّت» was pressed. Android 17 opens the app anew, without what its screens had saved and without what first opened it; a tap on the notice opens an app that is not running. Android 17 can also hand an app's own state over an update (`persistableMode`); it is not used, since the main page is where U6 sends the tap, and where a new version says what it has to say.
- **Android 9 could not update itself until 27 December 2026.** Every file was refused with «الملف لم يجتز الفحص»: Android 9 knows the newer way to ask who signed a file and gives nothing under it unless the older one is asked for as well (`PackageSigner`). A phone on Android 9 that has a version from before then is updated once by hand, from the file.
- **Leave to notify** (24 December 2026). From Android 13 an app's notifications are off until the person allows them. The first time «حدّث» is pressed in the app, on the main page's line or in الإعدادات, and that leave is missing, the download starts and a sheet comes up: «نخبرك بتحديثات البيت», «نحتاج إذن الإشعارات لنخبرك حين يتوفر إصدار جديد ، وحين يكتمل تحديثه.», «اسمح» and «ليس الآن». «اسمح» opens the phone's own question. The app asks by itself once: after «ليس الآن», the leave is the person's to give in the phone's settings, or with the switch «تحديثات البيت» in الإعدادات, which brings this same sheet whenever it is turned on without the leave ([account.md](account.md), «التحديث»; the answers, round 4, point 6). The page of a required update does not ask. The app never asks after an install: that question would come from nowhere.
- **The two sheets of the update stand over the phone's bottom bar** (27 December 2026). They belong to the shell and not to a page, and lay behind that bar: with three buttons at the bottom «ليس الآن» could not be pressed, and a tap on it left the app.
