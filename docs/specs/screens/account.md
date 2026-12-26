# Screens: حسابي and الإعدادات

Part of [the screens' page](../screens.md), which lists every part and where it is. Each screen's decisions are written here when it is built; the board draws it, and these are the decisions on top of the board.

### حسابي, الإعدادات, «عن البيت» and the sources (A1, A3, A8, U7, U8)

Built 23 December 2026, as a visitor sees them: accounts come with the live (stage 5). What a build with a service adds to them, built 26 December 2026 and shown by no published build yet, is in [its own section](#an-account-the-sign-in-the-name-حسابي-signed-in-the-pictures-and-the-rules-a1-a1b-a1c-a4-a4b-a7-a9-h1) below.

- **The way in** is the chip in the main page's head. In a build with no way to sign in, which is every published build until the service exists, it says «حسابي», not the board's «دخول»: nothing signs in, and a chip that says so would not be true. In a build that has a way in it is the board's «دخول», and for a signed-in person their circle (below).
- **حسابي** has the rows whose pages exist: الإعدادات and «عن البيت», and nothing else in a build with no service. With one it gains the way in, the account's head, «قواعد البيت» and خروج (below). أسئلتي, مرجعياتي, «رأيك» and «الآراء» join with their pages.
- **الإعدادات is a short list** (the owner, 26 December 2026: "settings looks crowded. Let's rethink it. You are okay if you want to move each page settings in it screen. Or organise them for easier use you do it."; ruled by engineering on his leave). Until then it was one long page with every control and every explanation on it. Now it fits one screen at ordinary text size, and each place's settings have a page of their own:
  - **A row for each place,** in this order: «المظهر», «عرض الآيات وأسماء السور», «القمر», «الإذاعة» (the fourth since 26 December 2026, with the radio's settings built). Each has an icon, its name, one line that says its present choice in words, and the chevron, and opens its place's settings. With four rows the list still fits one screen at ordinary text size.
  - **What each line says:** «حسب الجهاز ، حجم الخط ١٠٠٪»; the chosen form, «رسم المصحف»; «بداية الشهر من الهلال ، التنبيهات متوقفة», or «… التنبيهات مفعّلة» once the moon reminds of anything (one of its three reminders, or a notable moment's bell). A build that cannot remind says the count alone.
  - **«الإذاعة» says the radio's two choices** as its own settings keep them ([dhikr.md](dhikr.md), "The radio's settings (R3)"): the timer's choice, then whether the radio starts when ذِكر is opened.

    | «مؤقت النوم» | «شغّلها عند فتح ذِكر» off | on |
    |---|---|---|
    | «مطفأ» | «مؤقت النوم مطفأ ، لا تبدأ عند فتح ذِكر» | «مؤقت النوم مطفأ ، تبدأ عند فتح ذِكر» |
    | «١٥ د» | «مؤقت النوم ١٥ دقيقة ، لا تبدأ عند فتح ذِكر» | «مؤقت النوم ١٥ دقيقة ، تبدأ عند فتح ذِكر» |
    | «٣٠ د» | «مؤقت النوم ٣٠ دقيقة ، لا تبدأ عند فتح ذِكر» | «مؤقت النوم ٣٠ دقيقة ، تبدأ عند فتح ذِكر» |
    | «ساعة» | «مؤقت النوم ساعة ، لا تبدأ عند فتح ذِكر» | «مؤقت النوم ساعة ، تبدأ عند فتح ذِكر» |

    - **The timer is said by its choice, never by the time left:** a line that counted down on a page of settings would say the radio plays; the time left is the radio's page's to say. The minute is written whole here, where the radio's own segments say «١٥ د».
    - **It opens no page of الإعدادات.** The radio's settings are a sheet over the radio's own page (R3), and the row opens that: «إذاعة القرآن» with «إعدادات الإذاعة» open over it, the same sheet the radio's gear opens. No control of the radio is drawn a second time here. Back closes the sheet and leaves the person on the radio's page; Back again returns to الإعدادات, whose row says what was chosen.
    - **Opening it starts nothing,** and stops nothing: the radio is as it was.
    - **Its icon** is the radio's own, the one of its card on ذِكر and of «المحطة».
    - **`:feature:account` does not know the radio's feature:** the row reads the two choices from where they are kept (`DeviceRadioChoices` in `:core:domain`) and opens a key of the app's one history (`RadioSettingsKey`), which the radio's feature answers.
  - **The same page opens from the place itself:** «عرض الآيات وأسماء السور» from the ⋮ menu of قُرآن's index ([quran.md](quran.md)), and «القمر» from the month's page of the Moon ([moon.md](moon.md)). A setting has one page and one control; no control is drawn in two forms.
  - **Nothing was lost:** every setting, every line of explanation and every state is on its page with the same words. What is kept on the device, how a change is counted (`setting_change`) and what each setting does are as they were.
  - **Each page is a page of the app's one history:** it arrives and leaves as every page does, Back returns to where it was opened from, and it keeps to the column on a wide screen. Nothing of a page is drawn before its setting is read from the device.
  - **«المظهر» (its own page):** حسب الجهاز, فاتح, داكن. The whole app follows at once, and so do the phone's own bars. The choice is kept on the device. The control has no heading of its own: the page's title names it.
  - **«حجم الخط»,** on the page «المظهر»: six steps, 100, 115, 130, 150, 175 and 200%, added on top of the phone's own size; the two together never pass 200%. When the phone is already at 200% the slider stays at its first step and says «حجم الخط في هاتفك كبير بالفعل», and the row of الإعدادات says ١٠٠٪ with it. The Mushaf page never follows it.
  - **«عرض الآيات وأسماء السور» (its own page):** «رسم المصحف», «نص مشكول», «نص بلا تشكيل», the chosen one checked, and the line «كيف تُعرض أسماء السور، والآيات في نتائج البحث وفي القوائم. صفحة المصحف تبقى كما طُبعت.» (ADR 0050).
  - **«القمر» (its own page):** «بداية الشهر» with its two choices, the line of the one chosen and the line about the months' names ([moon.md](moon.md), "How the month is counted"); then «التنبيهات», with the row «القمر», «ليلة الهلال ، والبدر ، والخسوف والكسوف», which opens the Moon page with the sheet of its reminders over it. A build that cannot remind has no «التنبيهات». The page is in the look the person chose, not always dark as the Moon's own pages are.
- **Under the rows, الإعدادات keeps what belongs to no one place, as it was:**
  - **التحديث**, last: the row of U7 with its six states (U8). It did not move and its words did not change: the scripted trial of every version drives it from الإعدادات by those words (`tooling/release/update-flow.yaml`). «افحص الآن» asks at once. A check that cannot reach the place is not a failed update: the row stays «البيت محدَّث» and says «تعذّر الفحص ، لا اتصال الآن.» where the last check was. «ثبّت» installs the same way as the line on the main page, with the sheet before Android's question the first time. A copy that its store updates (the store build, the iPhone app) shows its version only.
  - **«النسخ المبكرة»**, a switch under the update's row, off until turned on (ADR 0043). Its second line says what it costs: «تصلك كل نسخة قبل الجميع ، فتكثر التحديثات.» On, the app also asks the earlier place, where every tried version goes before it becomes the newest for everyone. Either change asks at once: turned on, a version waiting there shows right away; turned off, a version heard of only there is taken back, with its download and its file, also with no connection. A version everyone is offered stays. A copy that its store updates has no such switch.
  - **الخصوصية:** one row, «ما نحفظه عنك», which opens that page. Its second line is «ما على هاتفك ، وما نعدّه» for everyone who is not signed in, so in every published build; for a signed-in person it is the board's «اسمك ، وأسئلتك ، وما نعدّه». «المحجوبون» and «احذف حسابي» join with what an account holds (the map of stage 5, version 7).
  - The other notifications join with what they switch.
- **Counted** (tracking plan v3.12): each of the three pages is a screen of its own (`appearance_settings`, `text_form_settings`, `moon_settings`), and its door says which way in was taken. The row «الإذاعة» opens the radio's own screen, so it is `screen_view` of `radio` with `from` `settings` (v3.14); the row itself sends nothing, and a switch changed in the sheet is counted there, as from the gear.
- **Checked by,** for the row «الإذاعة»: `SettingsViewModelTest` (the row follows the radio's kept choices in each of their eight states, a later start finds them, the row opens the radio's key and counts nothing); `SettingsRadioRowTest`, which lays the real page out and reads the line in each of the eight states, that the row is one button after the Moon's and a whole target, and that nothing of it is drawn before the settings are read; in the real shell `NavigationJourneyTest` (the row's line as the app starts, the sheet over the radio's page, a timer and the switch chosen there, Back to the radio's page, Back to الإعدادات with the new line, and all the way out), `DockJourneyTest` (no dock on that page for either sound, one control that stops the radio) and `ScreenViewsTest`; pictures of الإعدادات in every state with the fourth row, and with the radio's other choices. Not seen on a phone or an emulator.
- **The app opens in the look that was chosen:** nothing is drawn before it is read from the device, and Android keeps its splash until then.
- **«عن البيت»:** the mark, the name, the version in use, the one paragraph, «مصادر النص والصوت» and «ما نحفظه عنك». The row «قواعد البيت» stands between them, as the board draws A8, in a build that has a service; the rules speak of the live and of an account, so a build that has neither does not show them.
- **«ما نحفظه عنك» (A9)**, built 24 December 2026 with what exists today:
  - **«على هاتفك»**, the board's two rows, with one line under them: «تبقى على هاتفك ولا تصل إلينا. إن كان النسخ الاحتياطي في هاتفك يعمل ، حُفظت معه لتجدها في هاتفك الجديد.» The board's heading says «على هاتفك فقط». The owner was told on 24 December 2026 that the phone's own backup takes the shelf, the recent searches and the city with it (the app allows backup, and its rules leave out only the install's number), and chose to keep the backup and make the words true.
  - **«ما نعدّه»**, the designer's five rows and closing line (answers, round 3). The switch «ساعدنا بتحسين البيت» is on until the person turns it off. Its second line says which it is now: the board's words while on, and «… متوقف الآن ، وتشغّله من هنا متى شئت.» while off.
  - Turning it off stops the counting at once and forgets what the phone sent before (ADR 0048). Turning it on counts again.
  - **Since problems are counted too** (25 December 2026, tracking plan v3.10), the first row of «ما نعدّه» reads «الشاشات والأزرار ، وتقارير الأعطال وما يتعذّر», and under it «أيّها يُستخدم وكم ، وفي أيّ جزء من البيت يتعذّر شيء ولماذا ، كانقطاع الاتصال أو قلّة المساحة. لا اسم ولا مدينة ولا ما تقرأ أو تسمع.» The lines are the analysis agent's; the owner is asked to confirm them ([design-requests.md](../../design-requests.md)). The other rows hold as they were.
  - **The switch is kept in two places** (the same day): in the person's database and in a small file apart from it, outside the phone's backup. Either saying "off" is off, so a database that is lost or cannot be read never turns the counting on again. Turning it off stops the counting before the choice is written, so a phone too full to write it still stops; turning it on counts only once the choice is kept.
  - Nothing of the switch is drawn before it is read from the device.
  - **«عندنا»** and the line a person who holds a role sees in place of the switch are built, for a signed-in person alone (below). **«لا نحفظه أبدًا»** speaks of the live and joins with it; **«احذف حسابي»** joins with what an account holds (the map of stage 5, version 7).
  - **«ليصلك خبر التحديث»** (ADR 0049), in the app that updates itself: one row, «رقم عشوائي لهذا التثبيت», with «عند خدمة الإشعارات ، ليبلغ هاتفك خبر النسخة الجديدة فور نشرها. لا اسم ولا رقم هاتف.» It stands between «على هاتفك فقط» and «ما نعدّه», and does not depend on the switch.
  - **A build that counts nothing** (a developer's build, the iPhone app for now) shows no «ما نعدّه»: the page never says the app counts when it does not.
- **The line that says counting is on (H1f)**, built the same day: the designer's words and two equal buttons under the main page's head. Since 25 December 2026 its sentence names the crash reports too: «أعداد مجهولة ، وتقارير الأعطال ، وكلمات بحث لم نجد لها نتيجة. لا اسم ولا مدينة ولا ما تقرأ. وتوقفه متى شئت.» (the board's has no «وتقارير الأعطال ،»; [design-requests.md](../../design-requests.md)). Never the first time the app is opened; from the second time, until one of the two buttons is pressed; then never again. «افتح الإعداد» opens «ما نحفظه عنك»; «حسنًا» closes the line. Neither changes the switch. The update's line comes before it. It is not shown once counting is off, or in a build that counts nothing. From large text (150%) the two buttons stand one over the other.
- **«مصادر النص والصوت»** lists what the app holds from others, as `THIRD_PARTY.md` does: what it is, whose it is, and on what terms. A name in Latin letters keeps its place in its line.
- **What a version brings** (owner, 24 December 2026: "can we write what's in the update in the app after it finds there's a newer version?"). The words are the release's own, one line, written when the version is tagged. They show wherever a found version waits for the person: under the update's line on the main page while it says «حدّث» or «ثبّت»; in الإعدادات as a row «في هذا الإصدار» under the update's row; and in the update's notification when it is opened out. A version that says nothing shows nothing more.
- **The ready update's words** are «الإصدار ١٫١. يُغلق البيت أثناء التثبيت.», not the board's «ويفتح من جديد», until the install is tried on the emulator (requests, round 4, point 1).

### An account: the sign-in, the name, حسابي signed in, the pictures and the rules (A1, A1b, A1c, A4, A4b, A7, A9; H1)

Built 26 December 2026, version 5 of [the map of stage 5](../stage-5-map.md), over the seam to the service ([realtime.md](../realtime.md): `Session`, `OwnAccount`) and the stand-in behind it. No server and no real sign-in exist yet.

- **Nothing of this shows in a published build.** Every published build is bound to no service (`NoService`): nobody is signed in and no way to sign in is offered, so حسابي, «عن البيت», الإعدادات, «ما نحفظه عنك» and the main page's head are what they were before this was built ("the app says only what is true of its build", ADR 0048). Their pictures did not change, and a journey over the app's own modules holds each of those pages to showing none of what is below.
- **Where it is reached:** in the tests, the pictures and the journeys, with the stand-in bound; and in a developer's build that is given `-Palbayt.standIn=true` ([realtime.md](../realtime.md), "What is bound", says exactly how). There «تابع بحساب Google» signs in a person with no account yet, and «تابع بحساب Apple» one of the house's people.
- **The service decides, and the page follows the session.** A request changes nothing on a page by itself. Every answer is one of three (realtime.md): done, which says nothing; refused, in the rules' own reason; or failed, by one of the nine causes, said in that cause's one line with «أعد المحاولة» ([errors.md](../errors.md), rows K5 to K8). A sheet that failed stays, with what was typed.
- **Whom a page is for is known in its first frame:** the session always has a value, so no page of an account has a loading state of its own, and none is drawn as a visitor's first and a person's a moment later. What takes time is a request, and each says so where it was asked.

**The main page's head (H1, H1c).**
- **A visitor in a build with a way in** has the board's chip «دخول», with the person's icon as before. It opens حسابي under the sheet of the sign-in.
- **A signed-in person** has their circle where the chip was: their picture, or the first letter of the name they chose; empty until a name is chosen. It says «حسابي» aloud and opens حسابي. It follows the account by itself: a picture chosen or a name changed is there when the person returns.
- **While a sign-in is under way** the head is the visitor's still.

**The sheet «الدخول» (A4).**
- **It is a sheet over حسابي,** not over the main page as the board draws it: the main page's «دخول» opens حسابي with the sheet over it (its own key in the app's history, as the radio's settings have). The board gives a visitor no way to الإعدادات once the chip says «دخول»; this way, closing the sheet (Back, or a press beside it) leaves them on حسابي, where الإعدادات and «عن البيت» are, with a row «دخول» that opens the sheet again. Back again returns to the main page. A person who signs in stays on the page, which is then theirs. *For the designer* ([design-requests.md](../../design-requests.md)).
- **Its words** are the board's: «ادخل لتسأل وتشارك», the paragraph that says what works without an account and what an account is for, then a button for each way in this build has and no other («تابع بحساب Google», «تابع بحساب Apple», in that order). A build with no way in has no sheet at all.
- **Its last line is the rewritten one,** with the board's own last sentence kept: «نحفظ الاسم الذي تختاره ، وصورتك ، وبريد دخولك ، وأسئلتك. كل ما نحفظه مكتوب في «ما نحفظه عنك». بدخولك تقبل قواعد البيت.» Under it two buttons of words lead to the two pages it names, «ما نحفظه عنك» and «قواعد البيت» (A7's caption: "also linked from the sign-in sheet"); Back from either returns to the sheet. From 130% they stand one over the other.
- **Signing in:** from the press until the answer, the buttons cannot be pressed and a line under them says «جارٍ الدخول» beside the turning ring. The sheet does not close meanwhile: the provider's own sheet is in front.
- **A sign-in the person closed at the provider** says nothing: the sheet is as it was.
- **A sign-in that failed** is said in the sheet, over the buttons: «تعذّر الدخول», then the cause's own line, as «تعذّر الدخول ، لا اتصال الآن.», with «أعد المحاولة» at its end, which tries the same way again. The buttons stay, so the other way can be tried, and a new try takes the line away. A second failure in a row of the unexpected kind adds that cause's second sentence. No connection is said at once and is not waited for: a sign-in that began by itself when the connection returned would put a provider's sheet in front of a person who had moved on.
- **A way the sheet drew and the service does not offer after all** is a fault of the app, and is said as the unexpected cause. "Already signed in" is never said: the session says who is there, and the sheet closes.
- **The row «دخول»** of a visitor's حسابي has the person's icon and, as its second line, the board's own words for what an account is for: «للسؤال عن آية ، والكتابة في الاستراحة ، وطلب الانضمام».

**The name people see, after a first sign-in (A4b).**
- **It opens by itself,** over a حسابي that shows nothing of the account yet, as the board draws it: an account has no name until its person chooses one.
- **Its words** are the board's. The field is in use with the keyboard up, and starts with the first name the provider gave; a provider that gave none leaves it empty, with «الاسم» in its place (the map's point 2).
- **«تابع» cannot be pressed until the name may be kept:** two to thirty characters once the spaces around it are gone, by the same rule the service refuses with (`nameRefusal`). A key past thirty changes nothing. A name the service does not take all the same is said as the field's fault, in the line under it, until the next key.
- **While the name is on its way** the button cannot be pressed, the field takes no key, and a line says «جارٍ الحفظ». **A failure** is said under the field, «تعذّر الحفظ ، لا اتصال الآن.», with «أعد المحاولة»; the words stay in the field.
- **Leaving the sheet without a name** (Back, or a press beside it) leaves حسابي: the page has nothing to show for an account with no name. The person is signed in; the main page's circle is empty; حسابي asks again each time it is opened. What a nameless person may do in a live is the live's to decide.

**حسابي, signed in (A1, A1b).**
- **The head** is the design system's (`AccountHead`): the circle at 52 with the picture or the letter, the name, the role's tag for a person who holds one («قارئ», «مشرف», «مشرف أول», «مالك»; the first owner's is an owner's), «في البيت منذ مارس ٢٠٢٦», and «رقم الحساب ٤٨٢١٧٧٣٠».
  - **Since when** is the month and the year the account was made, in the months' names the board writes («مارس»: يناير to ديسمبر), also for an account made today.
  - **The number's line is a button** that copies the number, and a line at the page's foot says «نُسخ رقم الحساب» for four seconds. What is copied is the number as the service wrote it, in Latin digits, so that it finds the person wherever it is pasted; the page shows it in Arabic-Indic digits.
  - **A press on the circle** opens «صورتك»; **«عدّل»** opens the sheet of the name.
- **The rows** are the ones whose pages exist: الإعدادات, «قواعد البيت» and «عن البيت» in one list, then خروج alone, as the board draws it. أسئلتي, مرجعياتي, «رأيك» and, for a moderator, «الآراء» join with their pages.
- **A role given or taken by someone else** reaches the head by itself, as the session says it.
- **A person signed out elsewhere** (the account deleted, the sign-in ended by the service) finds the page a visitor's, with every sheet closed.

**The «عدّل» sheet** (A1's caption; no frame draws it).
- Its head is «الاسم الذي يراه الناس», the words of the row of «عندنا». The field starts with the name as it is; under it «من حرفين إلى ٣٠ حرفًا.»; then the row «صورتك», which opens the pictures; and «احفظ», by the same rule as «تابع».
- The same name asks nothing of the service and closes the sheet. Its states are those of A4b; leaving it changes nothing.

**«صورتك» (A1c).**
- The page's two opening lines are the board's; under them the design system's picker draws «حرف اسمك» and the thirty-six pictures in their four groups ("A person, as drawn", below).
- **A press chooses and saves at once.** The ring moves to the pressed picture at once, so a slow service is not a press that did nothing; if the choice could not be kept the ring returns to what the account keeps. One choice is asked at a time. A press on the picture the account already keeps asks nothing. «حرف اسمك» gives the choice back.
- **A failure** is said in a line at the page's foot, over the pictures wherever the page was scrolled to: «تعذّر الحفظ ، لا اتصال الآن.» with «أعد المحاولة», which asks for the same picture again. It stays until that choice or another is made.
- **A page with nobody to choose for** (signed out, or no name chosen yet) leaves.
- **A picture chosen on another phone** of the same account arrives by itself.

**خروج.**
- **It asks first** (ruled with this version; the map's point 8 had proposed that it ask nothing): a sheet, «تخرج من حسابك؟», «ما على هاتفك يبقى عليه: علاماتك ومجموعاتك وملاحظاتك. وتعود إلى حسابك متى دخلت من جديد.», then «خروج» over «ليس الآن». Leaving the sheet is «ليس الآن».
- **While the phone signs out** neither button can be pressed and a line says «جارٍ الخروج». **A failure** is said in the sheet, «تعذّر الخروج ، لا اتصال الآن.», with «أعد المحاولة»; the person is still signed in.
- **Signed out,** the person stays on حسابي, which is a visitor's again. What the seam promises holds: what came from the service is forgotten by the phone, and what is the phone's own stays ([realtime.md](../realtime.md)). Nothing of the account is deleted; signing in again finds it.
- **«احذف حسابي» is not here:** the map puts it with what an account holds (version 7).

**«قواعد البيت» (A7).** The owner's six rules of 23 December 2026, each a numbered row (`NumberedRow`, the board's `.anum`, new in the design system). A page of fixed words. It opens from حسابي, from «عن البيت» and from the sheet of the sign-in, in a build that has a service.

**«ما نحفظه عنك», for a signed-in person (A9).**
- **«عندنا»** stands first: the nine rows as rewritten on 26 December 2026 ([design-requests.md](../../design-requests.md), "Three sets of words rewritten"), one for each thing kept and nothing kept that is not a row, and under them «محفوظة لدى خدمة Firebase من Google ، وتُحذف كلها حين تحذف حسابك.» A visitor has no such group.
- **A person who holds a role** has, in the switch's place, the board's one line: «لا نعدّ استخدامك ، لأن لك دورًا في البيت.» Under it, as the row's second line, is the one word the phone keeps for that: «يحفظ هاتفك أنّ لك دورًا ، لا أيّ دور هو ، لئلا يُعدّ استخدامك وهو بلا اتصال.» The rows that say what is counted stay; the line about turning the switch off goes with the switch. A build that counts nothing shows no «ما نعدّه» to such a person either.
- **Such a person is never counted,** from the moment the session says they hold a role, from the app's first moment at its next start, and with no connection (`RoleHeld`, [realtime.md](../realtime.md)). The page only says so; the app's shell is what stops the counting.

**Counted** (tracking plan v3.15): `screen_view` of `sign_in`, `picture` and `rules`; `sign_in_prompt` `account`, `sign_in_result` and the sign-in's dead end. Nothing of an account is an event, and a person who holds a role sends nothing.

**Checked by:** `AccountViewModelTest` (32: a build with no service; each way in; signing in, closed at the provider, failed by each of the nine causes and mended, no connection; a person who holds a role is not counted; the name after a first sign-in and from «عدّل», its limits, its failure by each cause; the number copied; every role in the head and a role given elsewhere; خروج asked, answered, failed by each cause; a page made anew is the person's from its first frame); `PictureViewModelTest` (11: each of the thirty-six, the ring at once, one choice at a time, a failure by each cause, a picture changed elsewhere, nobody to choose for); `WhatWeKeepViewModelTest` and `SettingsViewModelTest` (whom each page is for, every role); `HomeViewModelTest` and `HomeHeadTest` (the head for a visitor, with a way in, and for a person); in the real shell `AccountJourneyTest` (signing in from the main page, the name, a picture, «عدّل», the app closed and opened and still signed in, خروج asked twice, signing in again; a person who holds a role, not counted from the sign-in nor from the next start; a phone with no connection; a visitor who closes the sheet), `NavigationJourneyTest` (a published build shows none of it, page by page), `DockJourneyTest` (no dock for either sound on the three new pages) and `ScreenViewsTest`; `AppModulesTest`; 466 new pictures (412 of حسابي's pages and sheets in each state, 42 of the main page's head, 12 of the numbered row), and 12 changed, all the design system's sheet of icons, which gained `shield`. The shared code and these tests compile for the iPhone.

**Not done, or not seen.**
- The real providers and the service (the map's version 6): a press signs in one of the stand-in's people.
- «احذف حسابي», أسئلتي, «المحجوبون», «رأيك» and «الآراء» (version 7); «لا نحفظه أبدًا» (the live).
- The line under «عندنا» names Firebase, which is true of the service that will be and not of the stand-in in a developer's build; and it speaks of deleting an account before the app has a way to.
- The full name a provider gives is seen by owners and a «مشرف أول» (realtime.md) and has no row in «عندنا» as rewritten: *for the owner* ([design-requests.md](../../design-requests.md)).
- The stand-in keeps nothing once the app's process ends, so a developer's build is signed out at each start. "Still signed in after the app is closed" is proven in a journey, over a house that outlives the app's object graph.
- `signed_in` is still said as `no` to the counts (the tracking plan's owner reads that first).
- A visitor who closed the sheet of the sign-in, left the app and had it ended by the phone finds the sheet open again on return: the page is made anew from its key, which says "with the sheet".
- Not seen on a phone or an emulator. `tooling/flows/account.yaml` is written for a developer's build and was not run. The iPhone's pictures are the weekly check's.

### A person, as drawn (A1, A1b, A1c, A1d, A4b, O3, O4, and the people of L3c, L4 and M5)

Built 26 December 2026 in `core:designsystem`, as looks only: the pieces every account screen and every live screen draws a person with. حسابي signed in draws the head, the circle and the picker (the section before this one); the owner's page and the live come after ([the map of stage 5](../stage-5-map.md), versions 8 and 9). Each piece shows what it is given and decides nothing: who a person is, what they chose and what another may see of them are the service's to say, and the screen's to pass on.

- **What everyone sees of a person** (the owner, 26 December 2026): the name they chose, their picture or their letter, and a role's tag. Nothing else of a person is drawn for everyone. A full name, a sign-in email and the account's number are lines the head and the row draw only when a screen gives them, to the people the service lets see them (ADR 0040, ADR 0041).
- **The pictures are the set without eyes or mouths, as drawn** (the owner, 26 December 2026).
- **The 36 pictures, by number.** An account keeps a picture's number and nothing else (ADR 0054: "the number of their picture (one of 36, or none)"). The design's answers say "by its id"; the ADR is the later and the product's, and is followed. The numbers are the design's order on the day they were given, and are in the table under this list.
  - **A picture's number never changes.** A picture the design adds takes the next number, at the end, whatever its group; a picture the design takes away keeps its number, which then draws the letter. So no number ever comes to mean another picture.
  - **A number no picture has draws the letter,** as no number does: 0, 37, a number from a newer app.
  - **The shapes are the design's own files** (`design/v10/brand/avatars`: 36 SVG for each look, and `avatars.json`). They are read when the app is built and become the app's drawing; the app's tree holds no copy of a picture. The design's two sets are one drawing in two colourings, so the app keeps one set of shapes and draws it in the six tones of the token file (`avatarDisc`, `avatarLine`, `avatarDark`, `avatarLight`, `avatarFace`, `avatarAccent`). A picture follows the look the person chose in الإعدادات, as every colour does, and dark hair stays dark and white hair white in both.
  - **A build fails** when the two sets are not the same drawing, when a colour is none of the six tones, when the tones of `avatars.json` are not the token file's, or when a file holds something the app does not draw. A test fails when a picture has no number or a group no name.
  - **The set with eyes,** should the owner choose it later, changes the design's files and nothing in the app.
- **The circle** (the board's `.av`). A picture fills the circle its letter had.
  - **Sizes:** 32 in the chat, in a list of people and for the others on the stage; 40 for who is speaking, on the main page and in the row «حرف اسمك»; 52 in حسابي, on a person's page and in the grid of everyone in a live; 56 in the picker. These are the answers' and the tokens' (round 3); the captions of A1c and A1d say 28 and are older.
  - **The letter** is the first letter of the name the person chose, with the marks written over it, as a capital where the script has one. A space, a mark or a drawing before the name is passed over; a name with no letter leaves the circle empty. It is drawn in a `line` outline with no fill: 14 in a circle of 40 and 12 in one of 32, both growing with the text as far as 130% and no further, so that the letter stays inside its circle; 17 in one of 52, which does not grow, as the board draws it.
  - **A picture** has a hairline of `lineSoft` just inside its edge, where the letter's outline was.
  - **Who is speaking** has a ring of `accent` around the circle, 2 wide and 2 away, the gap in `bg`; a letter's outline turns to `text`. The ring is outside the circle's own size.
  - **The others while only the reciter is heard** (the board's strip during the recitation): a letter in `textMuted` with a `lineSoft` outline. A picture stays as it is.
  - **The microphone:** a mark of 20 at the circle's lower corner on the start side, a little outside it, on the circles of 52 and 40 (L3c, S5). Open, a disc of `accent` with `mic`; closed, a disc of `bg` with a `lineSoft` outline and `mic-off`. The two differ by their drawing, not by colour alone.
  - **The reciter, and a raised hand:** the board draws nothing on a circle for either, so nothing is drawn. Who recites is said by the ring while they recite and by the role's word beside or under the name; a raised hand is a row of the moderator's list (M5).
  - **A screen reader** is told nothing by a circle that stands beside the person's name (a row, a message, the head): the name is read once. A circle that stands by itself (the small circles of the stage, the grid) says the name, then the role in its tag's word, «عنان ، قارئ», and its state in the screen's own words («يقرأ الآن», that a microphone is open or closed, that a hand is raised). The picture's own name is not said there: it is for the page where a picture is chosen. A circle that can be pressed is a button, 48 to touch at every size.
  - **The main page's head** draws the same circle: the person's picture at 40 once they have chosen one, and a letter that stops growing at 130%, where until now it grew to 200%. Its circle is now a button to a screen reader as well; until this change the words «حسابي» hid that it could be pressed (nobody met it: nobody is signed in yet).
- **The role's tag** (the board's `.tag`): a small pill in `accentTint` with its word in `onAccentTint`, 11 at weight 500, growing with the text. Four words, the board's (A1b's caption): «قارئ», «مشرف», «مشرف أول», «مالك». A member and a visitor have none; the first owner's is an owner's. A role is named as a role, in one word for everyone who holds it, never as a description of the person: no «مشرفة», whatever the board writes. No line follows a person's gender, and a chosen picture's group is never read as an answer (the owner, 26 December 2026; [design-requests.md](../../design-requests.md), "Three sets of words rewritten"). What a screen reader is told of a circle uses the same four words. The same pill carries a count in the moderator's list of reports (M7).
- **The picker** (A1c): the row «حرف اسمك» with «يظهر ما لم تختر صورة», then the pictures under their four groups' names, «رجال» (8), «نساء» (12), «صغار» (4), «من الطبيعة» (12), in the design's order.
  - **Four in a row at every width,** each picture 56 across in a cell at least 64 high, 4 between cells and 12 between rows, 16 from the screen's sides. On a wide screen the page's column keeps the rows to its width; on a phone on its side the page scrolls. Nothing is written under a picture.
  - **The chosen picture has the ring of `accent`,** the one who is speaking has. A press on a picture chooses it; the whole cell is the target.
  - **«حرف اسمك» gives the choice back,** and has no mark of its own, as the board draws it: its second line says when the letter shows.
  - **A screen reader** hears one group of choices: the letter's row with its two lines, then each group's name as a heading and each picture by the plain name the design gives it, chosen or not.
  - **Text size** changes the words only: a picture is a drawing.
- **The account's head** (A1, A1b, O4, O4c): the circle at 52, the chosen name in `title` with the role's tag beside it, and up to three lines under it: one in `meta` (since when in A1, «في البيت منذ مارس ٢٠٢٦» where the board writes «عضوة منذ …», by the same ruling; the full name in O4), the sign-in email set left to right and kept at the start side (O4, for an owner), and the account's number in `caption`.
  - **In A1 the number's line ends in the copy mark and is one button,** 48 high to touch, that a screen reader hears as the number and what a press does. A press on the circle opens the pictures; the chip «عدّل» stands at the end.
  - **From large text (150%) the chip goes under the words,** at the end, as a row's button does. The board draws the head at ordinary text only.
  - **Another person's head (O4) offers nothing to press.**
- **A person's row** (O3, O3b, and the rows of people in M5): the circle at 32, the name in `label` with the tag beside it, lines under it in `meta` (a full name; «بريد مخفي ، ٤٨٢١٧٧٣٠»; how long ago a request was made), an email set left to right, and a chevron or the row's one button at the end. A row of the accounts is at least 56 high, as O3 draws it; a row of a live's list is a list's row of 48. The row is read as one; it is a button when it opens something. What one list alone needs (M5's two buttons side by side, the stage's strip) comes with that list.
- **The words of these pieces** that are the design's own, the four groups, the 36 spoken names and the four roles, are kept with the design system. Every other word is its screen's.
- **Checked by:** `PersonPictureCodegenTest` (the design's 72 files and their list are read whole: 36 pictures in four groups, 222 shapes, each tone from its two colours, a moved group, and each kind of broken file refused); `PersonNumbersTest` (every number from 1 to 36 is a picture with shapes, no other number is, the numbers are the ones first given, every picture the design draws has a number and every group a name, the letter of a name); `PersonPicturesTest` (the 36 numbers draw 36 different pictures; a picture's tones are its look's, and dark hair stays dark); `PersonPiecesTest` (a circle draws the letter until a picture is chosen and for a number that is no picture's; its sizes at every text size; what a screen reader is told; the tag's four words; the head's and the row's targets, words and large-text forms; the main page's head with a picture); `PicturePickerTest` (the groups and the 36 names against `avatars.json`, the choice marked, what a press reports, cells of 64 four in a row at 320 dp and at every text size); 122 pictures of the pieces in light and dark at 100, 130 and 200%, at 390 and 320 dp, with the picker as a whole page on a phone on its side and on a tablet. Not seen on a phone or an emulator; the iPhone's pictures are the weekly check's.

| Number | In the design | What a screen reader says | Group |
|---|---|---|---|
| 1 | `young-man` | شاب | رجال |
| 2 | `young-man-curly` | شاب ، شعر مجعّد | رجال |
| 3 | `young-man-glasses` | شاب بنظارة | رجال |
| 4 | `man` | رجل بلحية خفيفة | رجال |
| 5 | `father` | رجل بلحية | رجال |
| 6 | `uncle` | رجل بشماغ وشارب | رجال |
| 7 | `sheikh` | شيخ بشماغ | رجال |
| 8 | `grandfather` | جدّ بنظارة | رجال |
| 9 | `young-woman` | شابة ، شعر طويل | نساء |
| 10 | `young-woman-hijab` | شابة بحجاب | نساء |
| 11 | `young-woman-glasses` | شابة بنظارة | نساء |
| 12 | `woman-curly` | امرأة ، شعر مجعّد | نساء |
| 13 | `woman` | امرأة ، شعر قصير | نساء |
| 14 | `woman-hijab` | امرأة بحجاب | نساء |
| 15 | `mother` | امرأة ، شعر مرفوع | نساء |
| 16 | `mother-hijab` | امرأة بخمار | نساء |
| 17 | `aunt` | امرأة بحجاب ونظارة | نساء |
| 18 | `niqab` | منتقبة | نساء |
| 19 | `grandmother` | جدّة ، شعر أبيض | نساء |
| 20 | `grandmother-hijab` | جدّة بحجاب | نساء |
| 21 | `boy` | ولد | صغار |
| 22 | `boy-curly` | ولد ، شعر مجعّد | صغار |
| 23 | `girl` | بنت | صغار |
| 24 | `girl-hijab` | بنت بحجاب | صغار |
| 25 | `rose` | وردة | من الطبيعة |
| 26 | `jasmine` | ياسمينة | من الطبيعة |
| 27 | `olive` | غصن زيتون | من الطبيعة |
| 28 | `palm` | نخلة | من الطبيعة |
| 29 | `wheat` | سنبلة | من الطبيعة |
| 30 | `pomegranate` | رمّانة | من الطبيعة |
| 31 | `apple` | تفاحة | من الطبيعة |
| 32 | `grapes` | عنقود عنب | من الطبيعة |
| 33 | `lemon` | ليمونة | من الطبيعة |
| 34 | `tree` | شجرة | من الطبيعة |
| 35 | `mountain` | جبل | من الطبيعة |
| 36 | `star` | نجمة | من الطبيعة |
