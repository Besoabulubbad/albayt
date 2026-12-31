# Screens: The main page and the one history

Part of [the screens' page](../screens.md), which lists every part and where it is. Each screen's decisions are written here when it is built; the board draws it, and these are the decisions on top of the board.

### The main page (H1, H1c) and the app's one history

Built 23 December 2026. The board draws it; these are the decisions on top of the board.

- **The app opens on the main page,** and it is the bottom of the app's one history. Back there closes the app. There is no tab bar.
- **The head's line** is the night of the month with the month's known name («الليلة ١٥ من رجب») once a city is chosen on the Moon page, and it follows a new choice at once. Without a city it is the phase's name («تربيع أخير»): a night starts at sunset, so it cannot be counted without a place. The board shows the night always; the data wins.
- **The moon in the head is the moon of its own page, small:** its surface, the soft edge of its light, and on the dark look the light around it (owner, 24 and 25 December 2026): see "The Moon page" below. On the light look it has no light around it. South of the equator it is drawn turned round, once the city says so.
- **The whole head opens the Moon page** (owner, 25 December 2026: "currently on main screen I have to tap on moon to open moon page, make it when we tap on the whole bar"). The moon, the app's name and the line under it are one target with one pressed look. The way to the account keeps its own target, 8 from it, and the two share no room at any text size.
  - **A screen reader is told one thing for the three:** the name, the phase, the night where it is known, and what the button does («البيت ، القمر: بدر ، الليلة ١٥ من ذو الحجة ، افتح صفحة القمر»; without a city «البيت ، القمر: بدر ، افتح صفحة القمر»). The app's name is still the page's heading.
  - **Until the moon is known** (a moment after the app starts) the head opens nothing.
  - **While the head is on screen the Moon page's own moon is made ready,** so the page a press opens has its moon in its first frame.
- **The moon is read again** each time the page comes back on screen, since a night may have passed.
- **The head's way to the account follows who is there** (since 26 December 2026; [account.md](account.md), "An account"). In a build with no way to sign in, which is every published build until the service exists, it is the visitor's as it has been: its chip says «حسابي» and opens حسابي. In a build with a way in the chip is the board's «دخول» (H1c) and opens حسابي under the sheet of the sign-in; for a signed-in person it is their circle (H1), with their picture or the letter of their name, which says «حسابي» aloud and opens حسابي.
- **ذِكر is open** (25 December 2026, with the version in which the radio plays), as the board's H1 draws it: its icon in its circle, its name in the colour of the page's words, and nothing at the row's end. A tap opens the ذِكر page (W2c). It was closed, with a lock, until then. Nothing is drawn on the row while the radio plays: no frame gives it a mark for that, and the radio's dock is on this page. While a live is on air the row carries «مباشر» ("The row on air" below).
- **The main page has two places: قُرآن, its square, and ذِكر, its row** (the owner, 25 December 2026: "Also remove فرقان و ضياء tabs please keep quran and ذكر"). The board's other two rows, ضِياء and فُرقان, were drawn closed, with a lock, until that day; they left the main page and are not in the app. Whether and where they return is the owner's to say.
- **Nothing on the main page is closed,** so nothing on it says «قريبًا»: the line of confirmation that answered a tap on a closed place left with the closed rows, and so did the count of such a tap (`locked_tap`; tracking plan v3.11). ذِكر's own page keeps its «قريبًا» for «تلاوة اليوم».
- **Upright, the page is the head, the square, then the row,** and the room they leave is shared two parts over the pair and three under it (round 5; H1 and every frame with the main page), so the two doors stand a little above the middle, in the thumb's reach. In a small room the parts shrink to the board's own margins, 12 over and 16 under, and the page scrolls. Nothing is added under the row. On its side: as before.
- **At 200% text** قُرآن's square lies down as a row like the other, as the board draws it: two rows.
- **On a phone on its side** قُرآن stands beside ذِكر, each in its own size, so the first screen is whole (Z1): see "Every shape of screen" below.
- **A place whose screen is not built yet** says so, with the way back. No place leads to a dead end. (Every place the main page opens today is built.)

### The row on air (H1b)

Built 26 December 2026 (stage 5, version 10 of [its map](../stage-5-map.md)). The row's look was drawn and waiting; what was missing was a source.

- **While a live is on air, ذِكر's row carries «مباشر»** with the on-air dot at its end, and its outline is the stronger one, as H1b draws it. One tap opens ذِكر, where the live's card is ([dhikr.md](dhikr.md), "ذِكر's live part").
- **The source is the seam's schedule** ([realtime.md](../realtime.md), "The schedule"). The page follows it by itself: the mark comes when a live goes on air and goes when it ends, while the page is in front, with nothing pressed. The page asks for no schedule itself: over the real service the mark comes at once by the service's word that the schedule moved (since 27 December 2026; [realtime.md](../realtime.md), "A page that shows the lives follows them"); where that word is lost it is as of the last asking, which is ذِكر's or the app's own return.
- **On air** is a live that recites, is in a break, or waits for a reciter whose connection dropped. A live that is about to begin is not.
- **Never by a guess.** A schedule that cannot be known leaves the row with no mark, though a live was on air a moment before: it may be over. A build with no service has no schedule, so its row never has one, and its page is as it has been.
- **A screen reader hears** «مباشر» as the row's state. With reduced motion the dot does not pulse.
- **Nothing is counted** of the mark.
- **Checked by** `HomeViewModelTest` (the scripted live stepped from before its hour to its end; a live already on air in the page's first frame; a schedule that cannot be known; a build with no service), in the real shell `LiveScheduleJourneyTest`, and pictures in light and dark at the three sizes, at 320 dp, on a phone on its side and on a tablet.

### A role given or taken (H1e)

Built 27 December 2026 (stage 5, version 8 of [its map](../stage-5-map.md)).

- **One line under the head** says it, with the shield and «تمّ», which takes it away. It is there the next time the app is opened, or at once if it is open, and stays, however often the app is opened, until «تمّ» is pressed.
- **Its words name the role and never the person,** so they hold for anyone (the owner's rewrite of 26 December 2026; the board's «صرتِ مشرفة» and «لم تعودي مشرفة» follow the reader's gender): «لك الآن دور المشرف في البيت», with where what it gives is found: for «المشرف», «أدوات المشرف داخل البث.»; for «القارئ», «موعد البث يُحدَّد من ذِكر ، من «بث جديد».»; for «المشرف الأول», ««الأدوار» في أعلى الإعدادات.»; for «المشرف العام», ««إدارة البيت» في أعلى الإعدادات.» **A role taken** is one quiet line and no more: «لم يعد لك دور المشرف في البيت». One role in another's place is said as the one held now.
- **One line at a time under the head,** as the answers order them: the update, then this, then that counting is on. Before the last stands, since 31 December 2026, that the moon's reminders do not reach the person ([the Moon](moon.md), "Reminders").
- **How the phone knows.** It keeps the role its person was last told of (`RoleNews`, `:core:domain`), and the line is due while the session says another. So a role given while the app was closed is said at the next opening with no message needed, and one given and taken back before it was read is not said at all.
- **An account seen for the first time on a phone is told nothing,** whatever it holds: the phone cannot know when that was given. A person signing in on a second phone is not told again of a role they have had for months. The first start of the version that brought the line is such a first time.
- **What is kept is the account's id and the role,** on the phone alone, beside the word that stops the counting, in the file no backup takes along; a sign-out forgets it, and another person who signs in is not told of the last one's. «ما نحفظه عنك» and the public privacy page say so.
- **The notification** of a role given is [the account's](account.md), as before: shown to a phone that allows it, also while this line stands.
- **Checked by** `RoleNewsTest` (6: every role at a first sight, a role given and not read over several starts, taken, given back unread, another person, a sign-out, words that cannot be read, a build with no service), in the real shell `OwnersPageJourneyTest`, and pictures in light and dark, at 320 dp, on a phone on its side and on a tablet.

### The live's dock (W2e)

Built 28 December 2026, in a build that has a sound for a live ([live-heard-beside.md](../live-heard-beside.md), "The dock").

- **While a live is heard beside the app** its dock stands at the foot of this page, where the radio's and the recitation's stand: the live's title, what is heard of it («مباشر ، تلاوة ، البقرة ١٥٢»), and the square that stops it. A press on the words opens the live's page, and Back from there returns here with the live still heard.
- **Checked by** `DockJourneyTest`, `LiveSoundJourneyTest` and the design system's picture `liveDock`.

### One history

- Every place opens on top of the one before it, and Back walks out the way you came in.
- **From the reader,** «ابحث» opens the search on top of the page, and Back returns to the page. The reader's bar has no way to the index of its own (Q2): Back leaves the reader the way it was entered, to the index, to the search's results, or to wherever the dock was tapped.
- **A notification** opens its page over the main page, so Back from it walks home.
