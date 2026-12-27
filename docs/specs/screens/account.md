# Screens: حسابي and الإعدادات

Part of [the screens' page](../screens.md), which lists every part and where it is. Each screen's decisions are written here when it is built; the board draws it, and these are the decisions on top of the board.

### حسابي, الإعدادات, «عن البيت» and the sources (A1, A3, A8, U7, U8)

Built 23 December 2026, as a visitor sees them: accounts come with the live (stage 5). What a build with a service adds to them, built 26 December 2026 and shown, since the sign-in was bound, to a person who chose the app's early versions and to nobody else, is in [its own section](#an-account-the-sign-in-the-name-حسابي-signed-in-the-pictures-and-the-rules-a1-a1b-a1c-a4-a4b-a7-a9-h1) below.

- **The way in** is the chip in the main page's head. In a build with no way to sign in, which is every published build until the service exists, it says «حسابي», not the board's «دخول»: nothing signs in, and a chip that says so would not be true. In a build that has a way in it is the board's «دخول», and for a signed-in person their circle (below).
- **حسابي** has the rows whose pages exist: الإعدادات and «عن البيت», and nothing else in a build with no service. With one it gains the way in, the account's head, «قواعد البيت» and خروج (below). أسئلتي, مرجعياتي, «رأيك» and «الآراء» join with their pages.
- **الإعدادات is a short list** (the owner, 26 December 2026: "settings looks crowded. Let's rethink it. You are okay if you want to move each page settings in it screen. Or organise them for easier use you do it."; ruled by engineering on his leave). Until then it was one long page with every control and every explanation on it. Now it fits one screen at ordinary text size, and each place's settings have a page of their own:
  - **A row for each place,** in this order: «المظهر», «عرض الآيات وأسماء السور», «القمر», «الإذاعة» (the fourth since 26 December 2026, with the radio's settings built). Each has an icon, its name, one line that says its present choice in words, and the chevron, and opens its place's settings. With four rows the list still fits one screen at ordinary text size. A signed-in person whose phone can be told of their account has a fifth, «أخبار حسابك» ([below](#what-a-phone-is-told-the-accounts-notifications-the-leave-and-أخبار-حسابك)); no published build shows it to anyone else.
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
  - **A choice is kept from the press.** A setting is written though its page closes at once (a press on Back straight after the choice): the pages write with `ScreenViewModel.write` ([errors](../errors.md), "A write outlives its page").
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
  - **«ما نعدّه»**, the designer's rows and closing line (answers, round 3), **without the row and the sentence about the words of a search that found nothing** (26 December 2026): nothing sends them, since the place that would keep them is not built (the tracking plan, "Searches that find nothing"; `NoUnlinkedSink`), and the page must not say the app counts what it does not. The row was «كلمات بحث لم نجد لها نتيجة» with «الكلمات وحدها ، بلا رابط بك أو بهاتفك. تُحذف بعد ستة أشهر.»; the closing line is now «إن أوقفته: يتوقف العدّ فورًا ، ونحذف ما عددناه من هاتفك.» Both return with the place, in the change that builds it ([design-requests.md](../../design-requests.md)). The switch «ساعدنا بتحسين البيت» is on until the person turns it off. Its second line says which it is now: the board's words while on, and «… متوقف الآن ، وتشغّله من هنا متى شئت.» while off.
  - Turning it off stops the counting at once and forgets what the phone sent before (ADR 0048). Turning it on counts again.
  - **Since problems are counted too** (25 December 2026, tracking plan v3.10), the first row of «ما نعدّه» reads «الشاشات والأزرار ، وتقارير الأعطال وما يتعذّر», and under it «أيّها يُستخدم وكم ، وفي أيّ جزء من البيت يتعذّر شيء ولماذا ، كانقطاع الاتصال أو قلّة المساحة. لا اسم ولا مدينة ولا ما تقرأ أو تسمع.» The lines are the analysis agent's; the owner is asked to confirm them ([design-requests.md](../../design-requests.md)). The other rows hold as they were.
  - **The switch is kept in two places** (the same day): in the person's database and in a small file apart from it, outside the phone's backup. Either saying "off" is off, so a database that is lost or cannot be read never turns the counting on again. Turning it off stops the counting before the choice is written, so a phone too full to write it still stops; turning it on counts only once the choice is kept.
  - Nothing of the switch is drawn before it is read from the device.
  - **«عندنا»** and the line a person who holds a role sees in place of the switch are built, for a signed-in person alone (below). **«لا نحفظه أبدًا»** speaks of the live and joins with it. **«احذف حسابي»** is built on حسابي, under خروج (below); its rows on this page and in الإعدادات, where the board draws them, join with what an account holds (the map of stage 5, version 7).
  - **«ليصلك خبر التحديث»** (ADR 0049), in the app that updates itself: one row, «رقم عشوائي لهذا التثبيت», with «عند خدمة الإشعارات ، ليبلغ هاتفك خبر النسخة الجديدة فور نشرها. لا اسم ولا رقم هاتف.» It stands between «على هاتفك فقط» and «ما نعدّه», and does not depend on the switch.
  - **A build that counts nothing** (a developer's build, the iPhone app for now) shows no «ما نعدّه»: the page never says the app counts when it does not.
- **The line that says counting is on (H1f)**, built the same day: the designer's words and two equal buttons under the main page's head. Since 25 December 2026 its sentence names the crash reports too, and since 26 December 2026 it no longer names the words of a search that found nothing, which nothing sends: «أعداد مجهولة ، وتقارير الأعطال. لا اسم ولا مدينة ولا ما تقرأ. وتوقفه متى شئت.» (the board's is «أعداد مجهولة ، وكلمات بحث لم نجد لها نتيجة. …»; [design-requests.md](../../design-requests.md)). Never the first time the app is opened; from the second time, until one of the two buttons is pressed; then never again. «افتح الإعداد» opens «ما نحفظه عنك»; «حسنًا» closes the line. Neither changes the switch. The update's line comes before it. It is not shown once counting is off, or in a build that counts nothing. From large text (150%) the two buttons stand one over the other.
- **«مصادر النص والصوت»** lists what the app holds from others, as `THIRD_PARTY.md` does: what it is, whose it is, and on what terms. A name in Latin letters keeps its place in its line. **A build that holds the voice library names it too, last:** «صوت البث المباشر», then LiveKit and WebRTC, each with its terms (ADR 0058). The page reads the build's own word for that (`VoiceLibrary`, [realtime.md](../realtime.md), "The voice"), so the store's build, the iPhone app and every build that was given no voice server, which is every published one, say nothing of it (`SourcesPageTest`).
- **What a version brings** (owner, 24 December 2026: "can we write what's in the update in the app after it finds there's a newer version?"). The words are the release's own, one line, written when the version is tagged. They show wherever a found version waits for the person: under the update's line on the main page while it says «حدّث» or «ثبّت»; in الإعدادات as a row «في هذا الإصدار» under the update's row; and in the update's notification when it is opened out. A version that says nothing shows nothing more.
- **The ready update's words** are the version and what becomes of the app after the install on this phone (27 December 2026; [shell.md](shell.md), "What the person is told before the app closes"): «الإصدار ١٫١. يُغلق البيت ويفتح من جديد.», the board's own line, where that is true; «… يُغلق البيت ، ثم يظهر إشعار يفتحه.» and «… يُغلق البيت ويبقى مغلقًا ، ويُفتح من أيقونته.» where it is not. They stay while the row says «يُثبَّت التحديث». Until then it said «يُغلق البيت أثناء التثبيت.» on every phone.

### An account: the sign-in, the name, حسابي signed in, the pictures and the rules (A1, A1b, A1c, A4, A4b, A7, A9; H1)

Built 26 December 2026, version 5 of [the map of stage 5](../stage-5-map.md), over the seam to the service ([realtime.md](../realtime.md): `Session`, `OwnAccount`) and the stand-in behind it. The same day the session and the account were bound to the real service on Android (version 6, in part; [realtime.md](../realtime.md), "The Android side"), with «احذف حسابي».

- **Who is offered the way in** (the owner, 26 December 2026: the sign-in is tried on the early channel first). The app that is handed out as a file offers «دخول» only to a person who has turned on «النسخ المبكرة» in الإعدادات. Google's own sign-in is open to any Google account; the limit is the app's.
  - **Everyone else sees حسابي exactly as before.** To them the session is a build's with no service (`NoService`), state for state: the chip says «حسابي», the page has الإعدادات and «عن البيت», and «عن البيت» has no «قواعد البيت». Their pictures did not change, and a journey over the app's own modules holds each of those pages to showing none of what is below ("the app says only what is true of its build", ADR 0048).
  - **It says so in one plain line,** under the row «دخول» of a visitor's حسابي: «الدخول قيد التجربة ، ويظهر لك لأنك فعّلت «النسخ المبكرة» في الإعدادات.» The session says that its ways in are on trial (`onTrial`); the stand-in's are not, so a developer's build has no such line.
  - **The switch turned on or off is followed at once,** also while حسابي is open: the way in comes or goes, its line and an open sheet «الدخول» with it. The last answer is kept on the phone, so the first frame of a start is right before the setting is read.
  - **A person who is signed in stays signed in** whatever the switch says. Signed out with the switch off, they are a visitor with no way in.
  - **One way in:** «تابع بحساب Google». Apple's comes with the iPhone app.
  - **The store's build and the iPhone app** have no way in: the first has no such switch, and the second has nothing of the service yet.
  - **A phone with no Google Play services** has no way in after its first try, and nothing false is said: the sheet closes and the page is a visitor's ([realtime.md](../realtime.md), "What each ending is"). *For the designer:* a line that says why ([design-requests.md](../../design-requests.md)).
- **Where else it is reached:** in the tests, the pictures and the journeys, with the stand-in bound; and in a developer's build that is given `-Palbayt.standIn=true` ([realtime.md](../realtime.md), "What is bound", says exactly how). There «تابع بحساب Google» signs in a person with no account yet, and «تابع بحساب Apple» one of the house's people.
- **What a signed-in person is not shown yet:** the schedule and the live. Those areas of the seam are still bound to nothing, so their rows are not offered, to an owner either. The owner's page («إدارة البيت») is bound since later the same day, for an owner and a «مشرف أول» ([below](#إدارة-البيت-the-way-in-the-owners-page-the-accounts-a-persons-account-and-the-record-o1-to-o5)). The request to recite is bound too, the same day ([below](#the-request-to-recite-اطلب-أن-تتلو-طلبك-أن-تتلو-طلبات-التلاوة-and-one-request)).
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
- **The rows** are the ones whose pages exist: الإعدادات, «قواعد البيت» and «عن البيت» in one list, then خروج alone, as the board draws it. Over them, for a member and for a person who has a request, the row of the request to recite ([below](#the-request-to-recite-اطلب-أن-تتلو-طلبك-أن-تتلو-طلبات-التلاوة-and-one-request)). أسئلتي, مرجعياتي, «رأيك» and, for a moderator, «الآراء» join with their pages.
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

**«احذف حسابي».** Built 26 December 2026, with the real sign-in: a person who can make an account can delete it.
- **Where:** a row of حسابي, under خروج in the same list, with the bin's icon. The board draws it under الخصوصية in الإعدادات (A3) and at the foot of «ما نحفظه عنك» (A9), and draws no question for it; those two rows join with what an account holds (the map's version 7) and will open this same question ([design-requests.md](../../design-requests.md)).
- **An owner of the house is not shown the row:** an owner's account is not deleted from the app (the rules' `deleteRefusal`, proposed with the map's point 7). The service refuses it too.
- **It asks first.** A sheet: «تحذف حسابك؟»; «يُحذف الآن اسمك وصورتك وبريد دخولك ودورك ، ولا يُستعاد شيء منها. وإن دخلت بعدها فهو حساب جديد برقم جديد.»; then what stays, «يبقى رقم حسابك محجوزًا بلا صاحب ، وسطور سجلّ الأدوار بعلامة مكان اسمك ، ونُسخ Google الاحتياطية حتى ١٨٠ يومًا. وما على هاتفك يبقى عليه: علاماتك ومجموعاتك وملاحظاتك.»; then «احذف حسابي» in the look of a deletion (the board's `.btnd`) over «ليس الآن». Leaving the sheet is «ليس الآن». One question at a time: خروج's is not asked over it.
- **While the account is deleted** neither button can be pressed and a line says «جارٍ الحذف». **A failure** is said in the sheet, «تعذّر الحذف ، لا اتصال الآن.», with «أعد المحاولة»; the account is still there, and a second failure in a row says so as every failure does.
- **Deleted,** the person stays on حسابي, which is a visitor's with its way in. The phone keeps nothing of the account, at once and at the next start. The service has deleted the record, what is kept under it and the sign-in itself, in that order ([accounts-on-firebase.md](../../research/accounts-on-firebase.md), "Deleting an account").
- **Signing in again with the same Google account makes a new account:** its name is asked for anew, and its number is a new one.
- **A refusal that arrives all the same** (the person was made an owner while the sheet was open) is said in the sheet, «حساب مالك البيت لا يُحذف من هنا.», and only «ليس الآن» can be pressed. An account already deleted from another phone closes the sheet, and the page is a visitor's.
- **Counted:** nothing. Nothing of an account is an event.

**«قواعد البيت» (A7).** The owner's six rules of 23 December 2026, each a numbered row (`NumberedRow`, the board's `.anum`, new in the design system). A page of fixed words. It opens from حسابي, from «عن البيت» and from the sheet of the sign-in, in a build that has a service.

**«ما نحفظه عنك», for a signed-in person (A9).**
- **«عندنا»** stands first: the nine rows as rewritten on 26 December 2026 ([design-requests.md](../../design-requests.md), "Three sets of words rewritten"), and three more since the real sign-in, so that nothing is kept that is not a row ([public-pages.md](../public-pages.md), "Where the documents and the code disagree", 2 and 3). A visitor has no such group.
  - **The three new rows:** «الاسم الكامل» with «يراه الملّاك والمشرف الأول» (ADR 0056; the owner, 26 December 2026: "owners and top moderators"), after the sign-in's email; «ما يعرّفنا به Google أنك أنت» with «رقم من Google ورقم منّا لحسابك ، لا يراهما أحد» (Google's own id for the person and Firebase's), after it; and «سطور سجلّ الأدوار التي تذكرك» with «من أعطاك دورًا أو أخذه ومتى ، ومن أعطيته أنت. يراها الملّاك», after the role.
  - ~~**The row of the reminders,** «البثوث التي طلبت التذكير بها» with «وعنوان هاتفك الذي يصله التنبيه».~~ Gone since 26 December 2026 with «أسئلتك» and «من حجبتهم»: a row is shown only for what is kept today ([below](#ما-نحفظه-عنك-exactly-as-it-is-26-december-2026)). The phone's address has a row of its own while it is kept.
  - **Under the rows, two lines.** Where: «محفوظة لدى خدمة Firebase من Google.» And what a deletion leaves, which the page said wrongly until now («وتُحذف كلها حين تحذف حسابك»): «حين تحذف حسابك تُحذف فورًا ، إلا ثلاثة: رقم حسابك يبقى محجوزًا بلا صاحب ، وسطور سجلّ الأدوار تبقى بعلامة مكان اسمك ، ونُسخ Google الاحتياطية تُمحى خلال ١٨٠ يومًا.»
  - **Still kept and not a row:** when the sign-in was made and last used and whether its email is verified (Firebase keeps them by itself); when the role last changed; a part of the app opened for the person by name; and Google's own log of a sign-in's address, for a few weeks. *For the owner* ([design-requests.md](../../design-requests.md)).
- **A person who holds a role** has, in the switch's place, the board's one line: «لا نعدّ استخدامك ، لأن لك دورًا في البيت.» Under it, as the row's second line, is what the phone keeps of the role: «يحفظ هاتفك دورك ، لئلا يُعدّ استخدامك وهو بلا اتصال ، ولنخبرك مرة واحدة إن تغيّر.» (Until 27 December 2026 it said "that you hold a role, not which one"; the phone now also keeps the role its person was last told of, for [the main page's line](main-page.md).) The rows that say what is counted stay; the line about turning the switch off goes with the switch. A build that counts nothing shows no «ما نعدّه» to such a person either.
- **Such a person is never counted,** from the moment the session says they hold a role, from the app's first moment at its next start, and with no connection (`RoleHeld`, [realtime.md](../realtime.md)). The page only says so; the app's shell is what stops the counting.

**Counted** (tracking plan v3.15): `screen_view` of `sign_in`, `picture` and `rules`; `sign_in_prompt` `account`, `sign_in_result` and the sign-in's dead end. Nothing of an account is an event, and a person who holds a role sends nothing.

**Checked by:** `AccountViewModelTest` (32: a build with no service; each way in; signing in, closed at the provider, failed by each of the nine causes and mended, no connection; a person who holds a role is not counted; the name after a first sign-in and from «عدّل», its limits, its failure by each cause; the number copied; every role in the head and a role given elsewhere; خروج asked, answered, failed by each cause; a page made anew is the person's from its first frame); `AccountDeleteViewModelTest` (8: a way in on trial saying so, and following the switch; «احذف حسابي» asked, answered, failed by each cause twice over, not offered to an owner, refused for one, already deleted elsewhere, and the same person signing in to a new account); `PictureViewModelTest` (11: each of the thirty-six, the ring at once, one choice at a time, a failure by each cause, a picture changed elsewhere, nobody to choose for); `WhatWeKeepViewModelTest` and `SettingsViewModelTest` (whom each page is for, every role); `HomeViewModelTest` and `HomeHeadTest` (the head for a visitor, with a way in, and for a person); in the real shell `AccountJourneyTest` (signing in from the main page, the name, a picture, «عدّل», the app closed and opened and still signed in, خروج asked twice, signing in again; a person who holds a role, not counted from the sign-in nor from the next start; a phone with no connection; a visitor who closes the sheet), `AccountDeletedJourneyTest` (the row under خروج, the question's words, «ليس الآن», the deletion, a visitor at once and after the app is closed and opened, found by nobody, and the same person signing in to a new account with a new number; an owner not offered it), `NavigationJourneyTest` (a build with no service shows none of it, page by page), `DockJourneyTest` (no dock for either sound on the three new pages) and `ScreenViewsTest`; `AppModulesTest`. Behind the seam, `:core:accounts` ([realtime.md](../realtime.md), "Proven against the emulator suite"): 33 tests of its rules, 9 of its requests, and against the Firebase emulator suite the seam's 11 promises and 8 tests of the whole flow.

**Pictures** (Android, `feature/account/screenshots`): 466 with حسابي signed in, on 26 December 2026. With this change, 62 are new (12 of a visitor's حسابي with the trial's line; 50 of the question before «احذف حسابي»: asked, while it deletes, failed, and for an owner) and 171 changed: every signed-in حسابي that is not an owner's gained the row «احذف حسابي», also under the sheets drawn over it (111); «ما نحفظه عنك» for a signed-in person gained three rows and its two closing lines, and lost the row about failed search words (36); and «ما نحفظه عنك» for a visitor lost that row and its sentence (24). The main page's line that says counting is on changed in 20 pictures of `feature/home`. Looked at: the new ones at 390 in both looks, the owner's refusal at 320 and 200%, «ما نحفظه عنك» signed in on a tablet and in dark. The shared code and these tests compile for the iPhone; its pictures are the weekly check's.

**Not done, or not seen.**
- **Google's real sheet, and a sign-in on a real phone:** nothing but the owner's phone shows them ([realtime.md](../realtime.md), "What to try on your phone").
- The other four areas of the service, Apple, and the iPhone's side (the map's version 6).
- أسئلتي, «المحجوبون», «رأيك» and «الآراء», and the rows «احذف حسابي» of الإعدادات and of «ما نحفظه عنك» (version 7); «لا نحفظه أبدًا» (the live).
- The line under «عندنا» names Firebase, which is not true of the stand-in in a developer's build.
- A first name is kept nowhere: a person who left the name's sheet and closed the app finds its field empty at the next start.
- `signed_in` is still said as `no` to the counts (the tracking plan's owner reads that first).
- A visitor who closed the sheet of the sign-in, left the app and had it ended by the phone finds the sheet open again on return: the page is made anew from its key, which says "with the sheet".
- Not seen on a phone or an emulator. `tooling/flows/account.yaml` is written for a developer's build and was not run. The iPhone's pictures are the weekly check's.

### «إدارة البيت»: the way in, the owner's page, the accounts, a person's account and the record (O1 to O5)

Built 26 December 2026, the first part of version 8 of [the map of stage 5](../stage-5-map.md) (its second part, O6 to O8 with O4's «مفتوح له», is [the next section](#what-an-owner-sets-ما-هو-مفتوح-مواضيع-الأسئلة-الإذاعة-والإعلان-o6-to-o8)), over the seam's `House` ([realtime.md](../realtime.md), "Roles and the owner's page") and the stand-in behind it, which runs the real rules of [live-rules.md](../live-rules.md). The same day, after the owner's first real sign-in, it was bound to the real service on Android ([realtime.md](../realtime.md), "The owner's page"): the pages are the same, and what differs behind them is said under "Over the real service" below.

- **Where it shows.** In the Android app that is handed out as a file, when its build has the service, to a signed-in person whose role holds it: an owner and a «مشرف أول». Signing in is still offered only with «النسخ المبكرة» on ("Who is offered the way in", above). **A build with no service shows nothing of it:** its `House` (`NoService`) says that nobody's role holds anything of the page, so الإعدادات has no row on top and nothing leads to these pages; that is the store's build, the iPhone app, and any build that was not given the service's settings. `NavigationJourneyTest` holds الإعدادات to it over the app's own modules.
- **Nothing of it shows to a person who may not use it.** The row is there for an owner and for a «مشرف أول», as the seam says who the person is, and for nobody else: a member, a «قارئ» and a «مشرف» have no way in. A page reached all the same (a role taken while it was open, a page kept from before) is **closed**: its bar, the rules' reason, «ليس لك دور يفتح هذه الصفحة.» or «هذه الصفحة تحتاج دخولًا بحساب.», the way back, and nothing else. A closed page asks the service for nothing and holds nothing of anyone.
- **The app only shows or hides; the service decides** (ADR 0036, ADR 0040). A press changes nothing on a page by itself. Every answer is one of three: done, which shows what the service now has; refused, said in the rules' own reason; or failed, by one of the nine causes, said in that cause's line with «أعد المحاولة» ([errors.md](../errors.md), rows K9 to K12). The service's own no also closes a page that the phone still believed was its person's.
- **No line follows a person's gender, and no name is put into a grammatical case** (the owner, 26 December 2026; [design-requests.md](../../design-requests.md), "Three sets of words rewritten"). A name stands after a colon, as its person wrote it, and a sentence about another person speaks of «الحساب». The board's own sentences on these frames do neither, and are rewritten here.
- **While something is asked for,** grey blocks stand in its shape once the wait has lasted 400 ms (design answers, point 24): rows of people, and a person's head.
- **Not counted.** The screens only an owner or a «مشرف أول» sees have no screen name (tracking plan, "Parameter values"; rule 6): the shell's list of screens says so for the four keys, nothing is sent on the way into them, through them or between them, and a person who holds a role is never counted anyway (`RoleHeld`).

**The way in (O1).**
- **One row in a list of its own, on top of الإعدادات,** with the shield. For an owner it says «إدارة البيت» and opens the owner's page; its second line is the board's, «الأدوار ، ما هو مفتوح ، الإذاعة» (since 27 December 2026, when the page got all of its rows).
- **For a «مشرف أول» it says «الأدوار»** and opens the search (O3b): he never sees the owner's page. Its second line is the two roles that are his to give, «دور المشرف ، ودور القارئ».
- **It comes and goes with the role,** as the service says it: given or taken by someone else while الإعدادات is open, the row is there or gone at once.

**«إدارة البيت» (O2).** Owners only.
- **Every row of the board, in its groups** (since 27 December 2026): «الحسابات والأدوار» and «ما هو مفتوح»; «مواضيع الأسئلة», «محطات الإذاعة» and «سطر الإعلان», of which the last two open one page (O8); «سجل التغييرات». Between the first group and the second stands «طلبات التلاوة», which no frame draws ([below](#the-request-to-recite-اطلب-أن-تتلو-طلبك-أن-تتلو-طلبات-التلاوة-and-one-request)).
- **What the owner sets is said in a line of its own row:** «دراسة للجميع», «دراسة لأشخاص» or «دراسة مغلقة»; «موضوعان», «٤ مواضيع»; «محطة واحدة»; «ظاهر الآن» or «متوقف». The lines are what the phone last knew and follow the seam; they are asked for again with the count. A row with nothing known keeps its line's room, and says «لم يُعرف بعد» only once it could not be asked.
- **«الحسابات والأدوار» says how many accounts there are:** «حساب واحد», «حسابان», «٣ حسابات», «٢٬١٤٠ حسابًا». The count is asked when the page opens and each time it comes back to the front; while it is asked again the known count stays. The first time, the line keeps its room and says «جارٍ العدّ» only once the wait has lasted. A count that could not be asked says so in the row, «تعذّر العدّ ، لا اتصال الآن.»; the row still opens the accounts, which say it in full.
- **«سجل التغييرات» says when the newest line was written:** «آخر تغيير اليوم», «آخر تغيير أمس», «آخر تغيير ٢١ ديسمبر»; «لا تغيير بعد» for an empty record. It follows the record by itself, and counts a part opened or closed as a change.

**The accounts (O3 for an owner, O3b for a «مشرف أول»).** One page, which the seam says is one or the other.
- **For an owner, «الحسابات»:** the field («اسم ، بريد ، أو رقم حساب»), the five chips, and everyone in the service's order. A row is the design system's `PersonRow`: the circle, the name people see with the role's tag, the full name, and the sign-in email set left to right; «بريد مخفي ، ٤٨٢١٧٧٣٠» for a person who hid it. Every row opens its person's page, an owner's and the asker's own too.
- **The chips narrow what was found, on the phone:** «الكل», «ملّاك» (the first owner among them), «مشرفون» (the «مشرف» and the «مشرف أول»), «قرّاء», «أعضاء». They move sideways where the screen is too narrow for the five.
- **The field asks the service to find,** by the name people see, the full name, the account number or the whole email; a part of an email finds nobody, for an owner too. The service is asked 300 ms after the last key, or at once by the keyboard's search key, and one ask at a time: a new one takes the place of the one under way. What was found stays on the page until the new answer. The field emptied gives everyone again.
- **Both kinds of digits find a number:** «٤٨٢١٧٧٣٠» and «۴۸۲۱۷۷۳۰» are asked for as 48217730, which is how the service writes it. The field keeps what was typed.
- **For a «مشرف أول», «الأدوار»:** the field is in use as the page opens (not on the way back from a person's page, where it holds his words and the keyboard stays down over their people), with «ابحث بالاسم أو رقم الحساب ، أو البريد كاملًا.» under it; there are no chips, and nobody is listed until he types. Then only the people who match: the name people see, the tag, the full name. **No email is drawn,** hidden or not, whatever the service sent. A row opens its person's page only where the role is his to change; an owner, another «مشرف أول» and he himself are found and shown, with no chevron, and a press does nothing.
- **A search that found nobody** says «لم نجد أحدًا», with what does find a person. **Nobody under the chosen chip** is «لا أحد». **A failure** is «تعذّر عرض الحسابات» with the cause's line and «أعد المحاولة», which asks for the same words again; what was typed stays in the field.
- **The list follows what others change.** An owner's is asked for again when the record gains a line, and everyone's when the page comes back to the front, so a role given on a person's page is on that person's row. A list that was only being asked again and could not be stays as it was.

**«حساب» (O4), a person's page.** Opened for an account's number; who that is and what may be seen and given are asked of the service.
- **The head** is the design system's `AccountHead`, with nothing to press: the name people see and the role's tag, the full name, the sign-in email for an owner's eyes alone («بريد مخفي» beside the full name for one its person hid), and «رقم الحساب ٣٣٠٩١٢٤٨ ، منذ مارس ٢٠٢٦».
- **«الدور» is one choice,** the design system's option boxes: «عضو» («بلا دور»), «قارئ», «مشرف», «مشرف أول», each with the board's one line. They are the role the person holds and those the service says the asker may give now, and no others: four for an owner, three for a «مشرف أول».
- **Giving a role asks nothing.** While it is on its way the options cannot be pressed and a line says «جارٍ الحفظ»; the role shown is still the service's. Then the page shows the role as it now is, and a line at its foot says so for five seconds with «تراجع»: «أُعطي دور القارئ إلى: أبو يوسف», the record's own sentence. «تراجع» gives back the role held before, and has no line of its own. Both are written in the record.
- **Taking a role away or lowering it is asked about first** (O4b), and so is every change that takes something from the person: a person holds one role, so that is every change away from a role, but for a «مشرف» made «مشرف أول», who keeps everything a moderator does.
- **A refusal is said under the options,** in its own sentence, and the person is shown as the service has them: most refusals mean that something changed under the page.

  | The rules' reason | The page says |
  |---|---|
  | The person holds that role already | «لهذا الحساب هذا الدور الآن.» |
  | Only an owner makes or unmakes a «مشرف أول» | «دور المشرف الأول يعطيه المالك ويزيله ، لا غيره.» |
  | The asker gives nothing | «ليس لك دور يعطي الأدوار ويزيلها.» |
  | The account is no longer there | «لم يعد هذا الحساب موجودًا.» |
  | Nobody changes their own role | «لا أحد يغيّر دوره بنفسه.» |
  | Nobody removes the top owner | «المالك الأول لا يُزال.» |
  | Owners are made on the server only | «الملّاك يُسمَّون على الخادم ، لا من التطبيق.» |
  | Only the top owner removes an owner | «المالك الأول وحده يزيل الملكية.» |
  | A removed owner becomes a member, and nothing else | «إزالة الملكية تترك الحساب بلا دور ، لا غير.» |

  A role that is no role («زائر») is never asked for; a page that asked for it is at fault, and says so as the unexpected cause.
- **A failure** is said under the options, «تعذّر الحفظ ، لا اتصال الآن.», with «أعد المحاولة», which asks for the same role again.
- **A role changed by someone else while the page is open** reaches an owner's page by itself, through the record: the page shows the role as it is, closes a question that no longer holds, and says «تغيّر دور هذا الحساب من حساب آخر.» A «مشرف أول» has no record, so nothing tells his phone: he learns of it at his next press, by the service's refusal, and the page then shows the person as they are.
- **Where there is nothing to choose,** the role stands in a card with its line, as O4c draws an owner's: on an owner's page, and on the page of a «مشرف أول» as another sees it, with «يعطي هذا الدور ويزيله المالك وحده.» under it.
- **While the person is asked for:** blocks in the head's shape. **An account that is no longer there** (deleted, or a number nobody has) says «لم يعد هذا الحساب موجودًا» with the way back. **A failure** is «تعذّر فتح الحساب» with the cause's line and «أعد المحاولة».
- **«مفتوح له»** stands under the role for an owner's eyes ([below](#what-an-owner-sets-ما-هو-مفتوح-مواضيع-الأسئلة-الإذاعة-والإعلان-o6-to-o8)).

**Over the real service** (Android; [realtime.md](../realtime.md), "The owner's page"). The pages ask the same seam and say the same words. What is true there and not of the stand-in:

- **A name is found whole.** The service finds the name people see exactly as it was chosen, and the full name whole in any letters' case; a part of a name finds nobody, as a part of an email finds nobody ([ADR 0056](../../adr/0056-the-providers-full-name-is-kept-with-the-account.md)). So the field narrows an owner's list only once a name is typed whole: until then it says «لم نجد أحدًا». The chips narrow what is listed on the phone, as before. *For the owner:* whether the service should also find a name by its beginning, for an owner's eyes only (a «مشرف أول» "has no list", and must not be able to make one a letter at a time).
- **What is typed says how it is looked for:** eight digits are an account's number; words with an @ are an email; anything else is a name. A name people see that is itself eight digits, or holds an @, is not found by name.
- **Who sees what is the service's alone.** A «مشرف أول»'s phone is sent the full name and no email; an owner's is sent both. Nothing is hidden on the phone, because nothing was sent to hide; the page's own rule (no email drawn for a «مشرف أول», whatever was sent) stands behind it.
- **Nothing is told to a phone by itself.** The pages follow the seam, and the seam asks: at a start, at each return to the app, with the list of everyone, and after each role this phone gave or took. So:
  - **the row on top of الإعدادات comes and goes with the role** at the person's next start or return to the app, not "at once". A role taken while their page is open is learned at their next press: the service refuses it, the phone then has who they are now, and the page closes with «ليس لك دور يفتح هذه الصفحة.»;
  - **«سجل التغييرات» and «آخر تغيير» follow a change someone else made** when the owner next opens «إدارة البيت», returns to the app or gives a role, not while the record's page stands open;
  - **a role changed by someone else while a person's page is open** («تغيّر دور هذا الحساب من حساب آخر.») reaches an owner's page with the record, so at that next asking; a «مشرف أول» learns of it at his next press, as before.
- **The record is the phone's last known copy** from a start's first moment and with no connection, kept on an owner's phone and gone from it at a sign-out or when the ownership is ([realtime.md](../realtime.md)).
- **The record's first lines are the service's own.** An owner is named by the service, from its list, and the record says so: «صار المالك الأول: عبد الله» or «أُعطيت الملكية إلى: فاطمة», with «من قِبل: الخادم» where a person's name stands on other lines ([design-requests.md](../../design-requests.md), "Decided, not asked"). The stand-in writes no such line.
- **The list is the newest 500 accounts and the record its newest 200 lines:** the service's own limits. «٣ حسابات» is the number listed ([the map](../stage-5-map.md), point 54).
- **An account deleted from another phone** while a page of the house is open signs this phone out at the page's next request, and the page closes with «هذه الصفحة تحتاج دخولًا بحساب.»

**The question before a role is taken (O4b).** A sheet over the page.
- **Its head names the role and the person:** «تزيل دور المشرف عن: أبو يوسف؟», as ruled; the board's «تزيل الإشراف عن أبي يوسف؟» puts the name into a case.
- **Its line says what goes at once and what the account holds afterwards,** where the board's «يفقد أدوات المشرف فورًا ، حتى لو كان في بث الآن. ويبقى عضوًا.» follows the person's gender:

  | The role taken | What goes |
  |---|---|
  | «مشرف» | «تزول عن هذا الحساب أدوات المشرف فورًا ، حتى في بث يجري الآن.» |
  | «قارئ» | «يزول عن هذا الحساب بدء البث وإدارته فورًا ، حتى في بث يجري الآن.» |
  | «مشرف أول» | «يزول عن هذا الحساب إعطاء الأدوار وأدوات المشرف فورًا ، حتى في بث يجري الآن.» |
  | «مشرف أول», made a «مشرف» | «يزول عن هذا الحساب إعطاء الأدوار وإزالتها فورًا.» |

  Then «ويبقى الحساب بلا دور.», or «ويصير للحساب دور القارئ.» with the role given in its place.
- **Its buttons** are the act in the danger's look, «أزل دور المشرف», over «تراجع». Leaving the sheet is «تراجع», and changes nothing.
- **While it is asked** neither button can be pressed and a line says «جارٍ الحفظ»; done, the sheet closes and the page shows the role, with no line to undo it. **A failure** is said in the sheet with «أعد المحاولة»; **a refusal** closes the sheet and is said on the page.

**An owner's page (O4c).**
- **The role's card** in the options' place: «مالك», «يفعل كل شيء في إدارة البيت. الملّاك يُسمَّون على الخادم ، لا من التطبيق.» An owner is not made or changed from the app.
- **«أزل الملكية»,** in the danger's look, with «يرى هذا الزر المالك الأول وحده.», is there for the top owner alone, on another owner's page: the service says so by what it lets him give. Other owners see the page without it, and the top owner has none on his own.
- **It asks first** (the caption's "after one question", whose words no frame draws): «تزيل الملكية عن: عبد الله؟», «يزول عن هذا الحساب كل ما للمالك فورًا ، حتى في بث يجري الآن ، ويبقى بلا دور. والملكية لا تُعطى إلا من الخادم.», «أزل الملكية» over «تراجع». The person is then a member like any, with the four roles to choose from.

**«سجل التغييرات» (O5).** Owners only; nobody edits it.
- **One row for each role given or taken, newest first.** Its first line says what was done and to whom; its second, who did it and when:

  | What was done | The line |
  |---|---|
  | A role given to a person who held none | «أُعطي دور المشرف إلى: أبو يوسف» |
  | A role given in the place of another | «أُعطي دور القارئ بدل دور المشرف إلى: نور» |
  | A role taken away | «أُزيل دور القارئ عن: خالد» |
  | Ownership taken | «أُزيلت الملكية عن: فاطمة» |
  | Ownership given, and the first owner named, which only the server does | «أُعطيت الملكية إلى: …», «صار المالك الأول: …» |

  Under it «من قِبل: عبد الله ، اليوم ، ٩:١٢ ص». The verbs agree with the role and never with a person, so each sentence holds for anyone, where the board's «عبد الله جعل أبا يوسف مشرفًا» and «ليلى جعلت نور قارئة» follow two people's gender and a name's case.
- **When:** «اليوم ، ٩:١٢ ص», «أمس ، ٧:٠٥ م», then the day alone, «٢١ ديسمبر», with its year when it is not this one, in the phone's own time.
- **A line whose person deleted their account stays,** with «حساب محذوف» where the name was; an account with no name chosen yet is «حساب بلا اسم».
- **The record is the seam's own state,** given whole: the page asks for nothing, so it has no loading and no failure of its own. With no connection it is the record as the phone last had it. Over the stand-in a change made by anyone is its first line at once; over the real service, at the phone's next asking ("Over the real service", above).
- **A line the service itself wrote,** when it named an owner from its list, says «من قِبل: الخادم»: nobody gave that role in the app, and nobody's account was deleted.
- **An empty record** says «لا تغيير بعد», «كل دور يُعطى أو يُزال ، وكل قسم يُفتح أو يُغلق ، يُكتب هنا: لمن ، ومن قِبل من ، ومتى.»
- **A part opened or closed is a line too** (since 27 December 2026), among the roles by its time: «فُتح قسم «دراسة» للجميع», «صار قسم «دراسة» لأشخاص», «أُغلق قسم «دراسة»», «فُتح قسم «دراسة» لحساب: أبو يوسف», «أُغلق قسم «دراسة» عن حساب: أبو يوسف». Each verb agrees with «قسم», never with a person or with the part's own name, where the board's «عبد الله فتح ضِياء لأربعة أشخاص» follows a person's. A part only another version of the app has is «لا يعرفه هذا الإصدار».
- **A subject renamed, moved or removed, and the announcement changed, are not lines of it:** the board's record has roles and parts, and nobody's access changes with them.

**Checked by:** `HouseViewModelTest` (11: a build with no service; every role; the count asked, kept while asked again, failed by each of the nine causes, with no connection; the record's line; ownership taken while open; signed out; the service's own no), `AccountsViewModelTest` (22: whom the page is for; the list, each chip, each way to find a person; both kinds of digits; one ask after the last key; what a «مشرف أول» is shown, also by a service that sends an email; which rows open; each cause; a role changed by someone else; a role taken while open), `PersonViewModelTest` (30: the person as each of the three sees them; nothing to choose where the role is not the asker's; giving, undoing, raising, taking, lowering, ownership; every pair of roles against "is it asked about"; each cause on the page and in the question; every one of the ten refusals, three of them made by the stand-in's own rules after another phone acted first; a role changed elsewhere; the page closed), `RecordViewModelTest` (7: every role; lines by anyone, newest first; a deleted account; an account with no name; a line the service itself wrote; each of the 49 pairs of roles has its kind) and `SettingsViewModelTest` (4 more: no service, every role from the first frame, where each row leads, a role given and taken while open); `HousePagesTest` (11: the pages laid out and read as an eye and a screen reader do: who has the row, what a closed page holds on each of the four pages, no address for a «مشرف أول», the options and their targets, the question's words for each role, the line's five seconds and «تراجع», each refusal's sentence, an owner's page with and without the button, the record's sentences against the board's own); in the real shell `OwnersPageJourneyTest` (an owner finds a person, gives a role, reads it in the record and takes it back, and none of it is counted; a «مشرف أول» goes straight to the search, sees no email and has no way to make an owner or a «مشرف أول», which the service also refuses in the rules' reasons; a member, a «مشرف» and a «قارئ» have no way in; an owner whose ownership is taken while the page is open finds it closed and the row gone), `NavigationJourneyTest` (a published build has no row), `DockJourneyTest` (no dock for either sound on the four pages) and `ScreenViewsTest` (the four keys have no name, and nothing is sent from them); 694 new pictures (688 of these pages in each state, 6 of the grey blocks) and 12 changed, all the design system's sheet of icons, which gained three meanings. The shared code and its tests are common to both platforms.

**Checked, over the real service** ([realtime.md](../realtime.md), "Proven against the emulator suite"): against the Firebase emulator suite, the seam's contract for the session, the account and the owner's page (17 promises) and the pages' own steps through the seam (`EmulatorHouseTest`, 7); over a service in memory, `HouseOnFirebaseTest` (17: whom the house is for by every role and from a start's first moment; each request as it leaves the phone; every refusal, a failure by each of the nine causes at every request, an answer that is not what it must be; a role taken, lowered or given elsewhere; the record kept and forgotten; what is open). The stand-in's tests and journeys above are unchanged and pass. **Pictures:** 6 new, the record with the service's own lines (`record_by_service`), looked at in light at 100% and in dark at 200%; none changed.

**Not done, or not seen.**
- **The list is asked for whole.** The seam gives everyone in one answer; the page builds only the rows on screen, and a list in pages (the board's 2,140) waits for the service ([the map](../stage-5-map.md), point 54).
- **Nothing tells a «مشرف أول»'s phone that a role was changed elsewhere** while a person's page is open: the record is the owners'. He learns of it by the service's refusal (the map's point 55).
- **Over the real service nothing tells any phone by itself:** no listener and no push yet. What each page shows meanwhile is under "Over the real service".
- **Seen on no phone with the real service yet:** proven against the Firebase emulator suite ([realtime.md](../realtime.md), "Proven against the emulator suite"); what to try is in [realtime.md](../realtime.md), "What to try on your phone", steps 13 to 27.
- **A circle draws the first letter of «حساب بلا اسم»** for an account with no name chosen yet: the design system's row takes one name for both. Such accounts are few, and short-lived.
- **«يشرف داخل البث ، ويقرأ الآراء»** names «الآراء», which is not built: the board's line for the role, kept as drawn.
- **A developer's build keeps the service's clock at its first moment,** 1 January 2027, so the record there says a day and never «اليوم».
- The way in from a person in a live (L3c) joins with the live.
- Not seen on a phone. `tooling/flows/owners-page.yaml` (an owner's developer build) was run whole on an emulator, 27 December 2026; `owners-page-roles.yaml` (a «مشرف أول»'s) was not run. The iPhone's pictures are the weekly check's.

### What an owner sets: «ما هو مفتوح», «مواضيع الأسئلة», «الإذاعة والإعلان» (O6 to O8)

Built 27 December 2026, with O4's «مفتوح له» and O5's lines of a part: what was left of version 8 of [the map of stage 5](../stage-5-map.md). Over the seam's `House` ([realtime.md](../realtime.md)), the stand-in and the real service on Android alike; every request is judged by the rules of [live-rules.md](../live-rules.md), "What an owner sets". Who has the pages, how a closed one looks, that nothing of them is counted and that a press changes nothing by itself are the section's above.

**What all four pages share.**
- **What is shown is what the phone last knew,** from the page's first frame, and the service is asked again each time the page comes to the front. ADR 0040: "Offline, the app keeps the last answer it had."
- **With something known and the service not to be asked,** one line stands over it: «لا اتصال الآن. هذا آخر ما عُرف.», with the cause's own words before the second sentence. **With nothing known:** grey blocks once the wait has lasted, then «تعذّر عرض هذه الصفحة» with the cause and «أعد المحاولة».
- **A change on its way** says «جارٍ الحفظ» where it was asked and takes no second press; it outlives its page. **A failure** is «تعذّر الحفظ ، لا اتصال الآن.» with «أعد المحاولة», which asks the same again. **A refusal** is the rules' reason in its own sentence; one about the role closes the page.

**«ما هو مفتوح» (O6).**
- **A card for each part the app has a name for,** in the app's order: its name, where it is («في قُرآن»), and one choice of three, «مغلق», «لأشخاص», «للجميع». Today that is «دراسة» alone: ضِياء and فُرقان are not in the app (the owner, 25 December 2026), and a switch for them would change nothing. The service knows the three; a part joins the page with its name in the app (`AppPart`).
- **«دراسة» itself is not built yet** (stage 3 of the plan), so its card says «لم يصل قسم «دراسة» إلى البيت بعد. ما تختاره هنا يُحفظ ، ويعمل يوم يصل.» The choice is kept by the service, told to each phone and kept there; no page reads it yet. The line goes the day «دراسة» comes (`AppPart.here`).
- **A part for people** says how many where its place was, «٤ أشخاص ، غيّرهم», and that opens their list. With nobody named: «لا أحد بعد ، اخترهم».
- **Opening asks nothing.** A choice that takes the part from those who have it, or lets go of the names it was opened for, is asked about first, in a sheet that says which of the two and from whom: closing for everyone, «يُغلق عن الجميع.»; for people instead of everyone, «يُغلق عن الجميع ، إلا من تفتحه لهم من صفحات حساباتهم.»; closing for those named, «يُغلق عن كل من فُتح لهم ، وتُمحى قائمتهم. …»; everyone instead of those named, «يُفتح للجميع ، وتُمحى قائمة من فُتح لهم. …». Closing is in the danger's look.
- **«لأشخاص» never lets go of anyone.** Pressed on a page that has not heard that another owner named someone meanwhile, it keeps them: naming nobody asks for the state, not for an empty list (a rule).
- **From 150% text** the three states are whole-width boxes, one under the other: in a third of a narrow phone «لأشخاص» breaks in the middle of the word.
- **The list of a part's people** («دراسة ، لأشخاص»; no frame draws it): their rows as the accounts draw an owner's, each opening its person's page, where the switch is; «يُفتح القسم لكل حساب ويُغلق عنه من صفحته.»; and «اختر من الحسابات», which opens the accounts. The board: "people are added from their own page (O4)". It is asked for again when the page comes back and when the part changes under it. A part that is no longer «لأشخاص» says what it is now.

**«مفتوح له» (O4), «مفتوح لهذا الحساب».** Under the role, for an owner's eyes alone.
- **A switch for each part.** One open for everyone has none, «مفتوحة للجميع». On a closed part the line says what the switch does, «مغلقة ، وفتحها هنا لهذا الحساب وحده»: the part is then for people, with this one named.
- **It asks nothing first,** also when it takes the part away: the same switch gives it back.
- **It is on an owner's page too,** which O4c does not draw: a part for people is an owner's only by name, like anyone's, and without it no owner could open a part for himself before the others.

**«مواضيع الأسئلة» (O7).** The board draws a mark at a row's start, a pen at its end and a plus in the bar, and its caption names four acts. Read together:
- **The plus adds** («موضوع جديد»: the name, up to 24 letters, and one line, up to 48, which may be empty). With six it is not there.
- **The pen changes** the two («الموضوع»), and holds «احذف الموضوع», which asks once: «لا يظهر في البث القادم. والبث الجاري يبقى على مواضيعه.» With two, it says why it cannot: «لا يُحذف الآن: أقل ما يكون موضوعان.»
- **The mark at the start moves** the subject: a sheet of the places, «الأول» to «السادس», each with the subject that stands there now, and one press sends it there. Nothing needs a drag, which not every hand can make.
- **Each act is one ask of the whole list,** with the list the sheet was opened over. If another owner changed the subjects since, nothing is written over it: words that were typed stay in their sheet, which says so and saves them over the new list at the second press; a place chosen in a list that is no more is let go, «تغيّرت المواضيع من حساب آخر ، وهذه هي الآن.»; a subject removed meanwhile closes its sheet, «حُذف هذا الموضوع من حساب آخر.»
- **A house begins with three subjects** on the real service: the board's four without «تأويل» («المراد بالآية»), which is the owner's to add or not (the map, point 26).
- **What waits, on the page:** «السؤال عن آية في البث يأتي في إصدار قادم.» No page of the app asks a question yet. A live has the subjects as they are when it begins, whenever it was set, and keeps them by the names they had then: so on the real service too the change shows from the next live.

**«الإذاعة والإعلان» (O8).**
- **«محطات الإذاعة»** is the one station, «علي جابر», «تعمل الآن», with nothing to press: a station is a release ([ADR 0052](../../adr/0052-the-radio-place-is-worked-out-from-a-schedule-and-the-clock.md)), so there is no «أضف» and no turning off, and the page says it: «تأتي المحطات مع إصدارات البيت ، فلا تُضاف من هنا ولا تُوقف.»
- **«سطر الإعلان»:** the switch «أظهر السطر», the field, «حتى ٨٠ حرفًا ، بلا روابط.» with the count, and «احفظ» once the words differ from those kept. The switch takes the words in the field with it, so what is shown is what the page says; turned off while the field holds words that may not be a line, it keeps the ones kept before. The field takes no more than eighty letters and no line break. A link is refused as it is typed, «الروابط لا تُقبل هنا.»; a line with no words cannot be shown.
- **Whom it reaches, on the page:** «يراه في ذِكر من دخل بحسابه ، حين يفتح البيت أو يعود إليه. ولا يصل به تنبيه.» A phone nobody is signed in on asks the service nothing (ADR 0057), and no message is sent for the line. Where it stands: [dhikr.md](dhikr.md), "The announcement line".

**Checked by:** the rules, `HouseRulesTest` (every sequence of three asks of a part by four askers from every state; every sequence of changes to the subjects; each refusal); the seam's contract, four promises more, kept by the stand-in and by the real side against the emulator suite; the functions from outside, `owners-page.test.ts` (each ask by each role against the rules themselves; three hundred random asks of two parts among three people against the rules' own answer) `delete.test.ts`, and `onair.test.ts` (a live's subjects before, while and after it runs); `HouseSetOnFirebaseTest` (6: the access tests of ADR 0040 on the phone's side among them: closed, open for one and no other, open for all, kept offline, closed at the next answer); `PartsViewModelTest` (16, the list of people with it), `SubjectsViewModelTest` (12), `AirViewModelTest` (8), and more in `HouseViewModelTest`, `RecordViewModelTest`, with `PersonPartsViewModelTest` (5); `OwnerSetsPagesTest` (13: the pages laid out and read state by state); in the real shell `OwnersPageJourneyTest` (a part closed, opened for one person and read in the record, with two other phones watched; a subject added and moved; a line shown and read in ذِكر by a member), `DockJourneyTest`, `ScreenViewsTest`; pictures of each state in light and dark; and the drive `tooling/flows/owner-sets.yaml`, run whole on an emulator over the stand-in, 27 December 2026.

**Not done, or not seen.** Not seen on a phone, nor over the real service on any device: `house` is to be deployed first (what to try: [realtime.md](../realtime.md), "What to try on your phone", steps 56 to 61). Words typed in a field and not saved go with the page. Nothing tells an open page of another owner's change on the real service until it asks again. The iPhone's side of the seam. The day «دراسة» is built, its lock (Q8L) reads what is chosen here.

### The request to recite: «اطلب أن تتلو», «طلبك أن تتلو», «طلبات التلاوة» and one request

Built 26 December 2026, the request's own version of [the map of stage 5](../stage-5-map.md), to [ADR 0054](../../adr/0054-accounts-roles-and-live-reminders-on-firebase.md) ("A person can ask to become a reciter, with a full request and a conversation") and the rules of [live-rules.md](../live-rules.md), "The request to become a reciter" (`decideRequest`). Over the seam's `RecitingRequests` ([realtime.md](../realtime.md)): the stand-in in tests and in a developer's build, and, in the Android app that is handed out as a file, the real service ([realtime.md](../realtime.md), "The Android side").

**No frame of the design draws any of it.** Its look is engineering's, from pieces that exist: the tall field of A5 for each answer, the sentence and the conversation's field; a card for where the request stands, for what was written and for each line of the conversation; a section's head; `PersonRow` for the list, with M5's lines (who, since when in the house); O2's row with a count; the question sheets of خروج and O4b. The design system has no chat bubble yet (the live's chat, L4, is not built), so a line of the conversation is the plainest honest thing: one card, with which side wrote it and when over its words. Every word is engineering's, in the manner of `design/v10/COPY.md`, and is listed in [design-requests.md](../../design-requests.md), "Decided, not asked", for the owner's eye.

- **The service decides; the app only shows or hides** (ADR 0036). A press changes nothing by itself. Every answer is one of three: done, which shows the request as the service now has it; refused, said in the rules' own reason; or failed, by one of the nine causes, said in that cause's line with «أعد المحاولة» ([errors.md](../errors.md)).
- **A phone is told of an answer, a message and a new request, if its person lets it be** ([below](#what-a-phone-is-told-the-accounts-notifications-the-leave-and-أخبار-حسابك); [realtime.md](../realtime.md), "A phone is told"). Every page that speaks of the answer says which is so on this phone, in one of three plain lines, and never promises a notice that will not come:

  | This phone | The person's own page | The empty list of those who answer |
  |---|---|---|
  | Is told | «يصلك تنبيه بالرد وبكل رسالة جديدة ، وتجدهما هنا.» | «حين يطلب عضو أن يتلو يظهر طلبه هنا ، ويصلك تنبيه به.» |
  | Is not told now: turned off here, not allowed by the phone, or the service could not be given the phone | «لا يصلك تنبيه بالرد أو برسالة على هذا الهاتف: تجدهما هنا حين تفتح البيت. وتشغّل التنبيه من الإعدادات ، «أخبار حسابك».» | «… ولا يصلك تنبيه به على هذا الهاتف: تجده حين تفتح هذه الصفحة. وتشغّل التنبيه من الإعدادات ، «أخبار حسابك».» |
  | A build whose service tells no phone | «لا يصلك تنبيه بالرد أو برسالة: تجدهما هنا حين تفتح البيت.» | «… ولا يصلك تنبيه به: تجده حين تفتح هذه الصفحة.» |

  Each page still asks the service what is so as it comes to the front; the real service is also asked at each start, each time the app returns, and when the phone is told.
- **The private room to hear the person is not built and not drawn.** It needs the voice, which is a later stage. No page names it; the seam and the service already hold its steps.
- **No line follows a person's gender, and no name is put into a case** ([design-requests.md](../../design-requests.md), "Three sets of words rewritten"): a name stands after a colon, a sentence about another person speaks of «الحساب» or «من طلب», and the house's side of a conversation is «البيت».
- **While something is asked for,** grey blocks stand in a person's row's shape once the wait has lasted 400 ms.

**The row of حسابي.**
- **«اطلب أن تتلو»,** with «اكتب طلبك ، ويقرؤه الملّاك والمشرف الأول», in a list of its own under the account's head, with the reciter's icon: for a signed-in member who holds no role and has no request.
- **«طلبك أن تتلو»,** once there is a request, with where it stands as its second line: «لم يُرسل بعد», «أُرسل ، ولم يُردّ عليه بعد», «في محادثة», «قُبل», «اعتُذر عنه». A person whose request was accepted holds a role now and still has the row, to read the answer for as long as the service keeps it (thirty days).
- **Who has no row:** a visitor (whose row «دخول» already says «وطلب الانضمام»); a person who has not chosen a name yet; a person who holds a role and has no request (a «قارئ», a «مشرف», a «مشرف أول», an owner: the rules' `HoldsARole`, "a person has one role, and theirs is taken"); and everyone in a build whose service keeps no requests, which is every published build but the Android app handed out as a file, for a person who chose «النسخ المبكرة» and signed in.
- **It follows the request by itself,** as the seam says it.

**«طلبك أن تتلو»,** one page for the whole of the person's request. What it shows is where the service says the request stands.

| The request | The page |
|---|---|
| None | «اطلب أن تتلو في البيت»: what a reciter does and who reads a request; four plain lines (four questions and no phone number, address or document; what is typed is kept on the phone and read by nobody before it is sent; whether a notice of the answer comes to this phone; kept thirty days after the answer and deleted at once if taken back); «ابدأ الطلب» |
| Being written | The four questions; «أرسل الطلب»; «احذف ما كتبت» |
| Sent | «أُرسل طلبك», when, who reads it and how an answer is learnt of; what was written; the conversation with its field; «اسحب الطلب» |
| In conversation | The same, under «طلبك في محادثة» with when the last line was written |
| Accepted | «قُبل طلبك», «قُبل اليوم ، ٩:١٢ ص ، وصار لك دور القارئ.», how long it is kept; what was written and what was said, read and not changed |
| Declined | «اعتُذر عن طلبك», when; the sentence under «كُتب لك مع الاعتذار:» if one was given; «تستطيع أن تطلب من جديد من يوم ٨ يناير.»; from that day «تستطيع أن تطلب من جديد الآن. حين تبدأ طلبًا جديدًا يُحذف هذا الطلب ومحادثته.» with «اطلب من جديد» |
| Taken back | It is deleted at once: the page is the first row's again, with the line «حُذف طلبك وما كُتب فيه» for four seconds |

- **The four questions,** each a label, a tall field, one plain line that says why it is asked, and how much is written of the 2,000 characters an answer may be:

  | The question | Why it is asked |
  |---|---|
  | «ماذا تحب أن تتلو ، ولمن؟» | «ليُعرف أي بث يناسب تلاوتك ، ومن يحضره.» |
  | «ما الذي تبحث عنه في التلاوة هنا؟» | «ليُعرف هل يعطيك البيت ما تريده.» |
  | «ماذا تلوت لغيرك من قبل؟» | «ليُعرف ما اعتدته: مسجد ، أو حلقة ، أو بث ، أو لا شيء بعد. ولا يُشترط شيء منها.» |
  | «أي الأيام والساعات تناسبك؟» | «ليُعرف أي أوقات البث تناسبك.» |

  Under the last, the phone's own time zone as the phone names it: «يُرسل مع طلبك توقيت هاتفك: Asia/Amman ، ليُفهم أي ساعة تقصد.» It is sent with the request and shown with it to those who answer.
- **No question asks which reading a person recites in.** ADR 0054 first listed one, «بأي رواية تتلو؟», and it was built and struck the same day (the owner, 26 December 2026, in Arabic; in substance: "the matter of the riwayah in the recitation: drop it, and take it out of the radio; we do not want to speak of it in the app"). The app names no riwayah anywhere ([design-requests.md](../../design-requests.md), "The app names no riwayah"). A draft an earlier version kept with that answer is read without it, and the answer goes at the file's next writing; the service takes a request that still carries the old field and does not keep it, and never gives one it kept before.
- **What is typed is kept from each key,** and found again as it was: on leaving the page, after the app is closed, and with no connection in the real app, where it is kept on the phone and reaches the service only with «أرسل الطلب». It is written with `ScreenViewModel.write` ([errors.md](../errors.md), "A write outlives its page"), one writing at a time, the newest words last. Words that could not be kept say so, «تعذّر حفظ ما كتبت ، …», with «أعد المحاولة», and stay in their fields.
- **«أرسل الطلب» cannot be pressed until every question has words,** and a line says so: «أجب عن الأسئلة الأربعة ليُرسل الطلب.» While the request is on its way no field takes a key and a line says «جارٍ الإرسال». What was sent is not rewritten.
- **«اسحب الطلب» asks first,** at any moment before an answer: «تسحب طلبك؟», «يُحذف الطلب ومحادثته فورًا ، ولا يُستعاد شيء منهما. وتستطيع أن تطلب من جديد متى شئت.», «اسحب الطلب» in the danger's look over «ليس الآن». While it is being written the same question is asked in other words, «تحذف ما كتبت؟», «يُحذف ما كتبته في هذا الطلب ، ولا يُستعاد.», «احذف ما كتبت». Leaving the sheet is «ليس الآن».
- **Asking again after a decline** is offered from the day it is possible, a week later on the phone's calendar. The service decides: a phone whose clock is ahead is answered «لم يمضِ أسبوع على الاعتذار بعد.»
- **A page with nobody to show it to is closed:** its bar, the rules' reason and the way back. «هذه الصفحة تحتاج دخولًا بحساب.» for a visitor and a build with no service; «لك دور في البيت ، والطلب لمن لا دور له.» for a person who holds a role and has no request, said only once the service has answered that they have none.
- **Before the service has answered,** nothing is said to be so: a request the phone already has is shown at once; with none on the phone the page waits, and if the service could not be asked it says «تعذّر فتح الطلب» with the cause's line and «أعد المحاولة». When a request is on the page and the service cannot be asked again, the request stays and a line over it says «تعذّر التحديث ، لا اتصال الآن.» with «أعد المحاولة».

**The conversation,** on the person's page and on the page of those who answer.
- **Text only, either side, while the request is open.** Oldest first, so the newest line is at the bottom. A line says which side wrote it and when, never who of the house: «أنت ، اليوم ، ٩:١٢ ص» and «البيت ، أمس ، ٧:٠٥ م» to the person; the person's name and «البيت» to those who answer. The service keeps a line with its side and not its writer ([accounts-on-firebase-emulator.md](../../research/accounts-on-firebase-emulator.md)).
- **Its field** is a tall one, «رسالتك», with «نص فقط. يصل قارئها تنبيه بأن هناك رسالة ، لا بنصّها ، إن سمح هاتفه بالتنبيهات.» (in a build whose service tells no phone: «نص فقط. تُقرأ حين يُفتح البيت ، فلا تنبيه بها.»), how much of a line's 1,000 characters is written, and «أرسل». The line is about whoever reads the message, so it does not follow this phone's own switch. While a line is on its way neither can be used and a line says «جارٍ الإرسال».
- **A line that was not sent says so,** «لم تُرسل الرسالة ، لا اتصال الآن.», with «أعد المحاولة»; its words stay in the field. Sent again, it is one line: the real service is given the same name for it.
- **Nothing is written after the answer:** the field is gone, and a line says «أُجيب عن الطلب ، فلا يُكتب في محادثته بعدها.» An empty conversation says «لا رسالة بعد.»

**The row of those who answer** (an owner, a «مشرف أول»: those who may give the reciter's role).
- **«طلبات التلاوة»,** with how many wait for an answer: «لا طلب ينتظر ردًّا», «طلب واحد ينتظر ردًّا», «طلبان ينتظران ردًّا», «٣ طلبات تنتظر ردًّا», «١١ طلبًا ينتظر ردًّا». The reciter's icon.
- **For an owner it is a row of «إدارة البيت»** (O2), in a list of its own between the accounts and the record. **For a «مشرف أول»,** who never sees that page, it stands in the list on top of الإعدادات, under «الأدوار». In a build whose service keeps requests and has no owner's page, an owner would find it there too.
- **The count is asked for** as the page opens and each time it comes back to the front, quietly; what was known stays when it cannot be asked.
- **Nobody else has the row,** and no published build but the one named above draws it.

**«طلبات التلاوة»,** the list.
- **Newest first, in two groups:** «تنتظر ردًّا» (sent, in conversation) over «أُجيب عنها» (accepted, declined: the service keeps them thirty days). A request still being written is its person's alone and is on no list.
- **A row** is the design system's `PersonRow`: the circle, the name the person chose, «في البيت منذ مايو ٢٠٢٦», the first words of what they would recite (a line's worth, cut at a word), and where it stands: «أُرسل اليوم ، ٩:١٢ ص», «في محادثة ، آخر رسالة أمس ، ٧:٠٥ م», «قُبل ٢١ ديسمبر», «اعتُذر عنه ٩ ديسمبر». No full name, no email and no account number: the service gives none with a request.
- **No request at all:** «لا طلب بعد», and one of the three lines above, by whether this phone is told. **A failure:** «تعذّر عرض الطلبات» with the cause's line and «أعد المحاولة»; with a list on the page, a line over it. **Closed** to anyone who answers none: «يجيب عن الطلبات المالك والمشرف الأول ، لا غيرهما.»

**One request, «طلب تلاوة».**
- **Who asks:** the account's head with nothing to press (the circle, the name, since when in the house); where the request stands; «الطلب», the four answers with the phone's time zone; the conversation with its field; then «اقبل» over «اعتذر».
- **«اقبل» asks first:** «تقبل طلب: نور؟», «يصير لهذا الحساب دور القارئ فورًا ، ويُكتب ذلك في سجل التغييرات. ولا يُكتب في المحادثة بعدها.», «اقبل» over «تراجع». The role is given through the rule that gives any role, so «سجل التغييرات» gains its line, «أُعطي دور القارئ إلى: نور».
- **«اعتذر» opens a sheet with a sentence it may carry:** «تعتذر عن طلب: نور؟», «يصل من طلب تنبيه بالاعتذار إن سمح هاتفه بالتنبيهات ، ويقرؤه في البيت. ويمكن الطلب من جديد بعد أسبوع. ولا يُكتب في المحادثة بعدها.» (in a build whose service tells no phone, as before: «يقرأ من طلب اعتذارك حين يفتح البيت ، …»), a field «جملة لمن طلب ، إن شئت» with «تُقرأ مع الاعتذار. اتركها فارغة إن لم تشأ.», «اعتذر» in the danger's look over «تراجع». A sentence with nothing in it is no sentence.
- **While either is asked** neither button can be pressed and a line says «جارٍ القبول» or «جارٍ الإرسال»; a failure is said in the sheet with «أعد المحاولة», and the sentence stays in its field.
- **After the answer** the page says «قُبل هذا الطلب اليوم ، ٩:١٢ ص.» or «اعتُذر عن هذا الطلب …» with the sentence under «كُتب مع الاعتذار:»; nothing can be written or pressed.
- **A request that is no longer there** (taken back, or thirty days past its answer): «لم يعد هذا الطلب موجودًا», «سُحب ، أو مضى ثلاثون يومًا على الرد عليه.»

**Every refusal the rules give is said as what it is,** under what was asked, and the service is then asked what is so, since most mean that something changed under the page:

| The rules' reason | The page says |
|---|---|
| Nobody is signed in | The page closes: «هذه الصفحة تحتاج دخولًا بحساب.» |
| The person holds a role | The page closes: «لك دور في البيت ، والطلب لمن لا دور له.» |
| It is neither theirs nor theirs to answer | The page closes: «هذا الطلب ليس لك أن تراه.» |
| Only those who answer do this | «يجيب عن الطلبات المالك والمشرف الأول ، لا غيرهما.» |
| Only its person does this | «يكتب الطلب ويرسله ويسحبه من طلب ، لا غيره.» |
| One request at a time | «لك طلب قائم ، ولا يُفتح طلبان معًا.» |
| A week has not passed since the decline | «لم يمضِ أسبوع على الاعتذار بعد.» |
| There is no request | «لم يعد هذا الطلب موجودًا.» |
| It was not sent yet | «لم يُرسل هذا الطلب بعد.» |
| It was answered or taken back | «انتهى هذا الطلب: أُجيب عنه أو سُحب ، فلا يُغيَّر فيه شيء.» |
| The rule that gives any role refused | «لم يُقبل الطلب: قواعد البيت لا تعطي هذا الحساب دور القارئ الآن.» (as when the person was given the role elsewhere while the request waited) |
| It is so already | Nothing: the page shows how it is |

The room's own reason («its room is not open») is never said: no page asks for the room, and one that did is at fault and says so as the unexpected cause.

**What is kept, and where it is said.** «ما نحفظه عنك» has the row since the accounts' rewrite: «طلبك أن تتلو ، ومحادثته», «يُحذفان بعد ثلاثين يومًا من الرد». It stays true and was not changed. What the page itself adds: taking back deletes at once; and what is being written is kept on the phone, in the session's own small file, which the phone's backup leaves out, by whose it is, until it is sent, deleted, or its account is deleted on that phone.

**Counted** (tracking plan v3.17): `screen_view` of `reciting_request`, the person's own page, and nothing else. Nothing of a request is an event: not that one was begun, sent, answered or taken back, and no word of it. The two pages of those who answer have no screen name, like the owner's (rule 6).

**In a developer's build** ([realtime.md](../realtime.md), "The stand-in in a developer's build") two members have already asked, نور with one line in the conversation and ليلى, so that an owner's or a «مشرف أول»'s build has requests to answer; a member's build (`sara`) begins with none.

**Checked by:** `RecitingRequestViewModelTest` (24: a build with no service; a visitor and a person signed out while it is open; a member and every role; the service asked as the page comes to the front, and nothing shown as so before it answers; each of the nine causes for the page, for beginning, for keeping what was typed, for sending, for a line and for taking back; what was typed kept though the page closed at once, one writing at a time, kept to its length; sent only once complete, with the phone's time zone, and not rewritten; the conversation both ways; taking back and deleting what was written; accepted; declined with and without a sentence, the day, a second short of a week, and a phone ahead of the service; an answer that came first; each of the thirteen refusals), `RequestsViewModelTest` (8), `RequestAnswerViewModelTest` (13: whom the page is for; the whole request; the conversation; «اقبل» with the role given and the record's line, by an owner and by a «مشرف أول»; «اعتذر» with and without its sentence; each cause; a request taken back or answered by another first; each refusal), `RecitingRowsTest` (5) and `SettingsViewModelTest` (2 more); in the real shell `RecitingRequestJourneyTest` (4: a member writes, leaves, closes the app, returns, sends, talks and takes it back, with only the screen's name counted; an owner answers from the owner's page, the record has its line, and the person reads the answer; a «مشرف أول» declines with a sentence, and the person cannot ask again for a week, on the page or at the service; nobody else has a way in), `DockJourneyTest` (no dock for either sound on the three pages) and `ScreenViewsTest`; behind the seam `StandInContractTest`, `RequestsOnFirebaseTest` (10) and, against the Firebase emulator suite, the seam's promises and the whole flow ([realtime.md](../realtime.md), "Proven against the emulator suite"). 846 new pictures, none changed. With the question about the riwayah struck the same day, 452 of them changed (every page that shows the questions or the answers, and the first page's line, which says four) and none was added; `PhoneKeptSessionTest` (2) holds the draft, and a draft an earlier version kept; the functions' own test holds that the old field is neither kept nor given. The shared code and its tests are common to both platforms.

**Not done, or not seen.**
- **The private room:** above. ~~The push for an answer or a message.~~ Built ([below](#what-a-phone-is-told-the-accounts-notifications-the-leave-and-أخبار-حسابك)).
- **The iPhone app** has no service, so no row; its pictures are the weekly check's.
- **A draft is one phone's.** Begun on one phone, a request is «being written» on another phone of the same account with its fields empty; sent from there, it is sent with what that phone holds.
- **The list is asked for whole,** with every request's conversation: right for a house of this size, and the service's to page when it is not.
- **An open page follows a change made elsewhere only on a phone that is told:** its word makes the phone ask, and the page shows the new message by itself. On a phone that is not told, a person with the page open reads a new message when they leave it and return, or return to the app.
- **The pages were not laid out and read by a test of their own** as O1 to O5 were (`HousePagesTest`): their words are held by the journeys and the pictures.
- Not seen on a phone or an emulator. `tooling/flows/reciting-request.yaml` (a member's build, `sara`) and `reciting-requests.yaml` (an owner's, `fatima`) are written for a developer's build and were not run.

### What a phone is told: the account's notifications, the leave, and «أخبار حسابك»

Built 26 December 2026, to [ADR 0054](../../adr/0054-accounts-roles-and-live-reminders-on-firebase.md) ("A person who was given or lost a role is told on their own phones"; "each is told of a new message by a push that says only that there is one") and the owner's "real-time reminders on firebase maybe? With push notification. We need something nice." Over the seam's `Notices` ([realtime.md](../realtime.md), "What this phone is told" and "A phone is told"): the stand-in in tests and in a developer's build, and, in the Android app that is handed out as a file, the real service.

**No frame of the design draws any of it.** The board's U6 names the phone's notification categories («بدء البث», «آية سألتَ عنها», «القمر», «تحديثات البيت», «إعلانات البيت») and none for an account; X1 draws the sheet before the phone's question. The look is from pieces that exist; every word is engineering's, in the manner of `design/v10/COPY.md`, and is listed in [design-requests.md](../../design-requests.md), "Decided, not asked".

**The notifications.** Each on the channel «أخبار حسابك» (with «الرد على طلبك أن تتلو ، ورسالة جديدة فيه ، ودور يُعطى لك في البيت.» under it in the phone's settings), with the app's mark and accent, the phone's ordinary sound, and a tap that opens the page it is about over the main page and takes the notice away.

| What happened | Its title | Under it | A tap opens |
|---|---|---|---|
| A role was given | «صار لك دور القارئ في البيت», or «دور المشرف», «دور المشرف الأول» | «اضغط لتفتح حسابك.» | حسابي |
| The person's request was accepted | «قُبل طلبك أن تتلو» | «صار لك دور القارئ في البيت. اضغط لتفتح طلبك.» | «طلبك أن تتلو» |
| It was declined | «اعتُذر عن طلبك أن تتلو» | «اضغط لتقرأ الرد في صفحة طلبك.» | «طلبك أن تتلو» |
| The house wrote in its conversation | «رسالة جديدة في طلبك أن تتلو» | «من البيت. اضغط لتقرأها.» | «طلبك أن تتلو» |
| A request arrived, for one who answers | «طلب تلاوة جديد» | «ينتظر ردًّا. اضغط لتفتح طلبات التلاوة.» | «طلبات التلاوة», over «إدارة البيت» for an owner and over الإعدادات for a «مشرف أول» |
| A request's person wrote, for one who answers | «رسالة جديدة في طلب تلاوة» | «اضغط لتفتح طلبات التلاوة.» | «طلبات التلاوة» |

- **Nothing in one names another person or quotes a message,** and the sentence of a decline is not in it. A request's notice to those who answer does not say whose it is, so its tap opens the list and not one request.
- **No line follows its reader's gender.** A role is said as what the person was given, «دور القارئ», never as what they became: the board's H1e has «صرتِ مشرفة» and «صرتَ مشرفًا», and the phone does not know which to say.
- **A role taken away shows nothing** ("Losing a role is one quiet line and no notification", the design's answers, round 2). The phone is still told, quietly: the role goes from the app at once, and the notice of a role given goes with it. *The task this was built to asked for a notification here too; the design's answer was followed, and it is the owner's to turn.*
- **An accepted request is one notification,** the answer's: the role it gave is not said a second time.
- **One notification for each page:** a second message takes the place of the first. A notice of a request goes when a page of a request is opened; the role's goes with its tap.
- **Shown also while the app is open,** since no line in the app says a role or an answer yet (the main page's H1e is not built).

**Where the phone's leave is asked.** Never at a sign-in, and never twice by itself.
- **Once, after the first request to recite was sent:** a sheet rises over the page, «نخبرك بالرد», «نحتاج إذن التنبيهات لنخبرك حين يُردّ على طلبك ، أو تصلك رسالة فيه.», «اسمح» over «ليس الآن» (X1's sheet, with words for a request's answer). «اسمح» opens the phone's own question, or the app's page in the phone's settings where the phone asks no more. Sending never waits for it.
- **Not asked** of a phone that already lets the app notify (as one that allowed the update's notifications does), of a person who turned «أخبار حسابك» off, or in a build whose service tells no phone. It is kept on the phone that it was asked, apart from the update's own asking.
- **Those who answer requests** are never asked by a sheet: they find «اسمح» on the page «أخبار حسابك», which their lists point to.

**The row and the page «أخبار حسابك».**
- **The row** is the last of the places' rows of الإعدادات, with the bell, for a signed-in person in a build whose service tells phones. Its line: «يصلك تنبيه بها على هذا الهاتف»; «التنبيه بها متوقف»; «هاتفك لا يسمح بالتنبيه بها»; or «تعذّر تشغيل التنبيه بها», when the service could not be given this phone.
- **The page** has one switch, «نبّهني على هذا الهاتف», on until turned off, with «يصلك تنبيه حين يحدث شيء مما يلي.» or «متوقف الآن ، وتشغّله من هنا متى شئت.» It is this phone's: a person with two phones chooses on each, and a phone that was turned off stays off for whoever signs in on it next.
- **Off takes this phone's address back from the service at once,** and the switch is off once the service has said so: a press changes nothing by itself. While it is asked a line says «جارٍ الحفظ». A service that could not be told leaves the switch as it was and says «تعذّر إيقاف التنبيه ، لا اتصال الآن.» (or «تعذّر تشغيل التنبيه ، …») with «أعد المحاولة»; a second failure in a row says so as every failure does. The choice is asked though the page closes at once ([errors.md](../errors.md), "A write outlives its page").
- **Where the phone does not let the app notify,** a line stands over the switch, «هاتفك لا يسمح للبيت بهذا التنبيه. اسمح به ، أو شغّله من إعدادات الهاتف ، إشعارات البيت.», with «اسمح». The switch's choice is kept and takes effect when the phone allows it. Turning the channel alone off in the phone's settings is read at the next return to the app, and is said the same way.
- **«ما ننبّهك به»,** rows with nothing to press: «الرد على طلبك أن تتلو» («قبوله ، أو الاعتذار عنه»); «رسالة جديدة في محادثة طلبك» («أن هناك رسالة ، لا نصّها»); «دور يُعطى لك في البيت» («وإن أُزيل دور فلا تنبيه به»); and, for one who answers requests, «طلبات التلاوة التي تجيب عنها» («طلب جديد ، أو رسالة جديدة في طلب»).
- **Two lines under them:** «التنبيه لا يذكر اسم أحد ، ولا ينقل نص رسالة.» and what is kept for it, «ليصلك التنبيه نحفظ مع حسابك عنوان هذا الهاتف عند خدمة الإشعارات ، ولا شيء غيره من هاتفك. يُحذف من عندنا فور إيقافك التنبيه هنا ، وحين تخرج من حسابك أو تحذفه.»
- **Closed** to anyone nobody is signed in as: «هذه الصفحة تحتاج دخولًا بحساب.» and the way back.

**What is kept, and where it is said.** The service keeps the phone's address with the account while the person wants the notices and the phone allows them, and nothing else of the phone; the page says so, and «ما نحفظه عنك» has its row while it is kept ([below](#ما-نحفظه-عنك-exactly-as-it-is-26-december-2026)). A sign-out with no connection cannot take it back: it stays until someone signs in on that phone or two months pass, and nothing sent to it is shown ([realtime.md](../realtime.md), "A phone is told"). *The page's last line says "when you sign out" without that exception; it is the owner's to weigh.*

**Counted:** nothing. Nothing of an account is an event (tracking plan, rule 6): the page has no screen name, the switch is no `setting_change`, the phone's question is no `permission_answer`, and a notice's tap is no `notification_tap`. The page a tap opens is counted as any page is, with the door `notification`, where it has a screen name (`account`, `reciting_request`), and never for a person who holds a role.

**Checked by:** `AccountNewsViewModelTest` (8: whom the page is for; the switch as the service answers it, with the phone then told nothing; waiting, and one ask at a time; each of the nine causes, twice in a row, and mended; the phone's leave; a phone the service could not be given; who is shown the requests' row), `SettingsViewModelTest` (2 more: the row for whom, its four lines, that it counts nothing), `RecitingRequestViewModelTest` (2 more: the three lines; a request sent says so once, and one that failed does not); behind the seam `NoticesOnFirebaseTest` (17), `AccountNoticeBoardTest` (6, the notifications as Android is handed them) and, against the Firebase emulator suite, `EmulatorNoticesTest` (6); in the functions, who is told of what ([realtime.md](../realtime.md), "Proven against the emulator suite"); pictures of the page in eight states and of الإعدادات with the row's four lines.

**Not done, or not seen.**
- **Nothing was seen to arrive on a phone.** Cloud Messaging has no emulator, and nothing here ran against the real project: what would be sent, to which address, is proven; that it arrives, is heard and opens its page is the owner's to try ([realtime.md](../realtime.md), "What to try on your phone", steps 34 to 45).
- **The sheet after a request is sent** is held by its picture and by the class that decides it, not by a journey in the real shell: the test phone already allows notifications, so it never rises there.
- **A message that arrives while its own page is open** is shown on the page and as a notice.
- **The iPhone app** has no service, so none of this.
- `tooling/flows/account-news.yaml` is written for a developer's build (`sara`) and was not run.

### «ما نحفظه عنك», exactly as it is (26 December 2026)

After the owner's answer on the install's number (ADR 0054, its amendment: answer 1, "said plainly"), and three inexact things the public pages' author found on the page. Every line is engineering's and is listed in [design-requests.md](../../design-requests.md).

- **A row of «عندنا» is shown only for what is kept today** (the project's rule for controls, applied to claims). «أسئلتك» and «من حجبتهم» have no row: their parts are not built and nothing of them is kept. Each returns with its part.
- **The lives' reminders have their row while one is kept** (since 26 December 2026, with the schedule for real; ADR 0054, its second amendment): «تذكيراتك بالبث», «أي بث طلبت أن تُذكَّر به ، ومتى طلبت. تُحذف حين ينتهي البث أو يُلغى ، أو حين تلغي التذكير». It is there while the schedule says the person asked to be reminded of a live, and goes when the last is taken back or its live is gone. "Tell me of every live" joins the row with its switch, which no page has yet.
- **Whoever set a live has a row while it has not begun:** «ما حدّدته من بث», «عنوانه وموعده ، ومنطقتك الزمنية ليبقى في ساعته عندك. يراه في المواعيد كل من دخل بحسابه ، إلا المنطقة ، ويُحذف حين ينتهي أو يُلغى». A «قارئ»'s and an owner's alone, since nobody else sets one.
- **Both follow the schedule and the session** (`WhatWeKeepViewModel`): nothing of one person's is said to the next who signs in on the phone, and a build with no schedule has neither. `WhatWeKeepViewModelTest` holds it; the pictures are `what_we_keep_reminders` and `what_we_keep_lives`.
- **The phone's address has a row while the service holds it,** and not otherwise: «عنوان هذا الهاتف للتنبيه», «ليصله تنبيه بأخبار حسابك. وهو الرقم الذي تعرف به Google هذا التثبيت». The service holds it exactly while the phone is told (the seam's `Notices`, `arrive`): signed in, the notices wanted, the phone allowing them, and the service given the phone.
- **The update's row says the same number is that address,** where it is kept: «عند خدمة الإشعارات ، ليبلغ هاتفك خبر النسخة الجديدة فور نشرها. وهو نفسه عنوان هاتفك المحفوظ مع حسابك.» For everyone else it ends, as before, «لا اسم ولا رقم هاتف.»
- **Under «ما نعدّه», for a signed-in person who is counted,** one line: «لا نربط الأعداد بحسابك ، ولا نعطي أداة العدّ شيئًا منه.» Where the address is kept it goes on: «عنوان هاتفك المحفوظ مع حسابك هو الرقم الذي تعرف به Google هذا التثبيت ، وأداة العدّ تحمله مع الأعداد: لا نربطها به ، ولا يُعرض علينا ما يربطها.» A person who holds a role has no such line: nothing of theirs is counted.
- **Five things remain after a deletion, and the page says five:** «حين تحذف حسابك تُحذف فورًا ، ويبقى خمسة: رقم حسابك محجوزًا بلا صاحب ، وسطور سجلّ الأدوار بعلامة مكان اسمك ، ونُسخ Google الاحتياطية حتى ١٨٠ يومًا ، وقاعدة البيانات كما كانت قبل ساعة لمن يدير المشروع وحده ، وعنوان الاتصال الذي جاء منه دخولك في سجل Google بضعة أسابيع.» The question before «احذف حسابي» says the same five: «يبقى رقم حسابك محجوزًا بلا صاحب ، وسطور سجلّ الأدوار بعلامة مكان اسمك. وعند Google: نُسخها الاحتياطية حتى ١٨٠ يومًا ، وقاعدة البيانات كما كانت قبل ساعة ، وعنوان اتصال دخولك بضعة أسابيع. وما على هاتفك يبقى عليه: علاماتك ومجموعاتك وملاحظاتك.»
- **Two lines elsewhere named «أسئلتك» as kept, and no longer do:** the sign-in sheet, «نحفظ الاسم الذي تختاره ، وصورتك ، وبريد دخولك واسمك من Google. …», and the row of الإعدادات for a signed-in person, «اسمك ، ودورك ، وما نعدّه» (the board's is «اسمك ، وأسئلتك ، وما نعدّه»).
- **«احذف حسابي» and an owner: read again, and not changed.** The service refuses every owner, the top one and the others (`deleteRefusal`: `role.isOwner`; [live-rules.md](../live-rules.md): "Anyone signed in but an owner, whose ownership is given up first"; the function `account`, `delete`, asks that same rule, and its emulator test holds it). The app follows the service: the row is hidden from every owner, and a refusal that arrives all the same says «حساب مالك البيت لا يُحذف من هنا.» An owner whose ownership the top owner takes can then delete their account; nobody takes the top owner's. The task's words said "only the top owner": that is not what the service does, and changing the service's rule is the owner's.

**Checked by:** `WhatWeKeepViewModelTest` (1 more: the address's row only while the service holds it), the journeys that read the sheet's line, the row's line and the question before a deletion, and the pictures: `what_we_keep_signed_in` (changed) and `what_we_keep_signed_in_told` (new).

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
