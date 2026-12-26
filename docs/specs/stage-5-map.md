# Stage 5, the live: a map of what is built and what is left

**What this page is.** A reading of the tree as it stood on 26 December 2026 (commit `ec1926f5`), made to plan stage 5 of [the plan](../plan.md), "the live": accounts and profiles, the owner's page, the listener, the reciter, the moderator and verse tracking. It holds every board frame of the stage against today's code, the design-system pieces the frames need, where the documents leave something open or disagree, what is the owner's to decide, and a proposed cut into small versions ([the working rhythm](../guides/working-rhythm.md)). The owner, that day: "lets start working on live, profiles". It was written by an agent that changed, built and ran nothing.

**How to use it.** It is a working paper, not a decision. The plan, the ADRs, [screens.md](screens.md) and [design-requests.md](../design-requests.md) win wherever they differ from it. Each open point in part 3 is settled in its own document, in the version that needs it, and is struck here when it is. Every answer this page gives to a question the documents leave open is marked *proposed*. When stage 5 ends, this page is deleted.

**Checked by engineering so far:**

- Version 1 of the proposed cut, the live's rules, is built (26 December 2026): `:core:live`, pure Kotlin with no library, for Android, the iPhone and the JVM. The rules as built are written out in [live-rules.md](live-rules.md): seven states, thirty-one requests and three things the service raises itself, thirty-three reasons for a refusal, the roles' rule, and the request to become a reciter with its conversation and its room (ADR 0054).
  - **Its tests** are layer 1 of [testing/live.md](../testing/live.md): a table of every request in every state by every kind of person (35 names, 7 states, 16 kinds: 3,920 answers, and a combination with no row fails); each rule on its own; the promises as properties, held after every one of 88,984 sequences of two requests from six states of a small live a «قارئ» recites in and 88,200 of one an owner recites in, and through 300 generated sequences of 200 events with time, drops and changes of role; every giver, person and role of the roles' rule; every request in every state of the request to recite.
  - **Points settled and struck below,** each as it was proposed and each still the owner's to change ([live-rules.md](live-rules.md), "Proposed"): 9 (one account on several phones), 18 (a role taken in the middle of a live), 34 (who is a listener, which had no proposal: the rules' own), 35 (every number is a field), 36 (time is an event).
  - **Points the rules answer in part,** noted below: 12 (a report of a person), 37 (the chat kept after a live), 42 (ten minutes before the hour), 43 (the hizb after the last one recited).
  - **Twenty answers the documents did not give** are listed on that page, eleven of them the rules' own: among them that an owner moderates a live he is in, and that the reciter holds a moderator's acts in his own live. One of them the owner has ruled on since (26 December 2026, "Owner can"): an owner sets and begins a live and is its reciter without holding «قارئ», where the rules had only a «قارئ» recite; the rules, their table and their properties follow it ([live-rules.md](live-rules.md), "Ruled").
  - **Not in it:** the place the listening engine finds (version 2), and anything of a screen or a server.
- Version 4 of the proposed cut, the interface to the server and its stand-in, is built (26 December 2026): `:core:realtime`. What each interface promises and what a real service must do behind it is in [realtime.md](realtime.md).
  - **Its tests:** the contract of the seam as one suite of 36 promises that any implementation runs; the default binding, which is nothing; the stand-in's own; a walk that holds every value of every state flow to the rules; and the guard that a person who holds a role is never counted.
  - **Points settled and struck below,** each as it was proposed: 22 (the last answer about a role is kept on the phone) and 29 (a build with no service is a visitor's app with no way in).
  - **Points taken in part, or decided since by ADR 0054,** noted below: 5, 6, 7, 8, 10, 24, 27, 28, 31.
  - **Fifteen answers the documents did not give** are listed on that page, six of them its own; and [live-rules.md](live-rules.md) now lists twenty-five, with the rules that joined `:core:live` for the seam.
  - **Not in it:** any screen, any real service, the sign-in sheet, the voice, and the binding of the stand-in in a developer's build.
- Version 5 of the proposed cut, حسابي signed in, is built (26 December 2026), over the seam and its stand-in: the sheet of the sign-in (A4, as a screen over `Session`; the real providers stay version 6's), the name people see (A4b), حسابي signed in (A1, A1b) with the «عدّل» sheet and خروج, «صورتك» (A1c), «قواعد البيت» (A7), A9's «عندنا» with the line a person who holds a role reads in the switch's place, and the main page's head (H1, H1c). What each is and does is in [screens/account.md](screens/account.md), "An account".
  - **No published build shows any of it:** every one is bound to no service, and its pages and their pictures are as they were. A developer's build binds the stand-in when it is given `-Palbayt.standIn=true` ([realtime.md](realtime.md), "The stand-in in a developer's build").
  - **Its tests:** the view models over the stand-in, for every state, every refusal it can give and a failure by each of the nine causes; pictures of every screen and sheet in each state; journeys in the real shell with the stand-in bound (signing in, the name, the picture, the app closed and opened, signing out; a person who holds a role, who is never counted; a phone with no connection; a visitor who only wanted الإعدادات); and, over the app's own modules, a journey that holds every page to showing nothing of an account.
  - **Points settled and struck below:** 8 (خروج asks first: ruled with this version, against the proposal).
  - **Points taken in part,** noted below: 2 (the field of A4b with no name from the provider), 4 (the rewritten words are on screen; the full name has no row), 52 (the names of the new screens).
  - **Decided where the design was silent,** listed in [design-requests.md](../design-requests.md), "Decided, not asked": where the sheet of the sign-in stands and how a visitor still reaches الإعدادات; the sheet's two ways on; the «عدّل» sheet's look; the question before خروج; a sheet left without a name; the months' names; what is copied.
  - **Not in it:** «احذف حسابي», which this cut puts in version 7 with what an account holds; «لا نحفظه أبدًا» of A9, which is the live's; the rows أسئلتي, مرجعياتي, «رأيك» and «الآراء»; `signed_in` as the session says it; the iPhone's developer build.

**What this rests on**
- **Read:** `CLAUDE.md`; the plan (its decisions table, stages 4 to 7, the owner's actions); ADRs 0027 (its head), 0036, 0038, 0039, 0040, 0041, and the lines of 0045, 0048, 0049 and 0052 that touch reminders, Firebase and the radio's stations; [testing/live.md](../testing/live.md) and [testing/verse-tracking.md](../testing/verse-tracking.md); `docs/architecture/modules.md`; the tracking plan's questions, values, user properties and "What is sent today"; `docs/specs/errors.md`, parts K and L; `docs/specs/screens/account.md` and the lines of `dhikr.md`, `main-page.md` and `shell.md` that name the live or accounts; `docs/design-requests.md`, round 4 and the lines of "Decided, not asked" that name an account or a frame of this stage; [the map of stage 4](stage-4-map.md), whole. Of the design: `BRIEF-v10.md` sections 0, 3, 6.3, 7, 8, 8b, 8e, 9, 11 and 13; `DESIGN-ANSWERS-v10.md` points 11 to 18, 21 and 24, rounds 2 and 3, "Profile pictures", "Also decided on 23 December", "Still open" and "Where each answer is drawn"; `COPY.md` for every frame below; the caption of every frame below on the board, and the markup of twelve of them; the board's styles for the live's pieces; `ICONS.md`, `tokens.json` (the avatar's colours and sizes), `brand/avatars/avatars.json`.
- **Read of the code:** `feature/account`, `feature/dhikr` and `feature/home` (contracts, screens, navigation); `app/shared` (`DockPlace.kt`, `SoundDock.kt`, the lines under the head, `UsageCounts.kt`); `core/navigation/AppNavKey.kt`; `core/model/Sound.kt`; `core/audio/OneSound.kt` and the head and manifest of `PlaybackService`; `core/analytics` (the events and codes of the live and of sign-in, `setHoldsRole`); `core/platform` (`Reminders`, `NotificationPermission`); the list of components and icons of `core/designsystem`; `firebase/functions/src/index.ts` and `firebase/README.md`; `gradle/libs.versions.toml`; `build-logic`'s `albayt.kmp.library`; the file lists of `core/domain`, `core/data`, `core/firebase`, `core/testing` and `iosApp`.
- **Looked at:** no preview picture and no committed screenshot. The frames were read as markup and words, in light.
- **Counted by me:** the frames (89 of this stage, part 1); the pictures (36 files in `brand/avatars/light`).
- **Not read:** the documentation of Tilawa, of LiveKit, of Google's or Apple's sign-in, of Media3 or of Android's services; `STATUS.md`; the other ADRs. Where a point below hangs on what one of those can do, it says "not checked". The three trials, described before the cut, are where they are checked.
- **Quran text:** the board draws verses in its frames. None is copied here; a frame's verse is named by its reference only.

## 1. The screens

**How the list was decided.** The plan's stage 5 names A1 to A9 with A1c, A1d and A4b, O1 to O8, the L, S and M screens, W2d and W2e. The brief's section 0 gives the full codes of each part, and `modules.md` gives `:feature:live` the L, M and S screens, `:feature:account` A1 to A9 with the owner's page, and `:feature:dhikr` W2, W2b to W2e and S0. I added the frames of the main page and of ذِكر that only an account or a live can fill (H1b, H1c, H1e, W2, W2b, W2c, X1, E3), the sizes drawn over the live (Z3, Z4, Z6, Z7, Z8) and the two pictures of the live in the printed shape (L3ar, L4ar). That is 89 frames: 15 of حسابي, 11 of the owner's page, 10 of the main page and ذِكر, 22 of the listener, 10 of the moderator, 14 of the reciter, 7 of sizes and pictures. Frames of other stages with a part that waits for this one are in their own table. Left out: D1 and D2 (the desktop, later), T1 to T4 (later).

Names, numbers, times and people on the board are example data (`COPY.md`, its head). `COPY.md` leaves the Quran's words out of every frame.

**Nothing of the live was in the tree on that day** (its rules have joined since: see the top of this page). There was no `feature/live`, `core/live`, `core/realtime`, `core/tracking` or `server` folder (`settings.gradle.kts`; `modules.md` gives all five to stage 5). No type in `core/model` names an account, a role, a live, a question or a message. No library for sign-in, for voice or for tracking is in `gradle/libs.versions.toml`. `core/platform` has no microphone permission, though `modules.md` lists it there. So in the tables below "Not built" is the rule, and the last column says what a frame can already stand on and what it is missing that is its own.

### حسابي (A1 to A9, E4)

Files are under `feature/account/src/commonMain/kotlin/app/albayt/feature/account/`.

| Code, name | Shows | State today |
|---|---|---|
| **A1** حسابي | Back, «حسابي». A head: the circle with the picture or the initial, the name people see, «عضوة منذ مارس ٢٠٢٦», «رقم الحساب ٤٨٢١٧٧٣٠» with a copy mark, and a chip «عدّل». Three lists: أسئلتي («٥ أسئلة في ٣ بثوث») and مرجعياتي («علامات ، مجموعات ، ملاحظات»); الإعدادات, قواعد البيت, رأيك, عن البيت; then خروج alone. Caption: «عدّل» opens a sheet with one field for the name (2 to 30 characters), «احفظ», and a row «صورتك»; a tap on the circle opens A1c | **Built as a visitor sees it** (`AccountScreens.kt`, `AccountScreen`): two rows, الإعدادات and «عن البيت» (`screens/account.md`). Stands on: `AccountKey`, `ListRow`, `RowList`, `NameField` (the board's field of A4b, built for a collection's name), the icons `Person`, `SignOut`, `Copy`, the screen name `account`. Missing: an account anywhere in the code; the head; the «عدّل» sheet (described in the caption, not drawn); the rows أسئلتي, مرجعياتي (the shelf as a page of its own "comes with its piece", `modules.md`), قواعد البيت, رأيك, خروج; what خروج asks and leaves (open point 8) |
| **A1b** حسابي ، مشرفة | A1 with a role tag beside the name («مشرفة») and one more row, «الآراء» with «٣ جديدة». Caption: the tag is «قارئ», «مشرف», «مشرف أول» or «مالك»; only moderators and the owner see «الآراء» | **Not built.** Missing: a role in the model, the tag (the board's `.tag`), the row |
| **A1c** صورتك | «صورتك», «يراها الناس مع اسمك في المحادثة وعلى المنصة. اختر ما يشبهك ، أو شيئًا تحبه.», then «حرف اسمك» with «يظهر ما لم تختر صورة», then four groups by name: «رجال» (8), «نساء» (12), «صغار» (4), «من الطبيعة» (12). A grid of four columns, each cell at least 64, the picture at 56, a yellow ring on the chosen one. A tap chooses and saves at once. No words under a picture; each has a name a screen reader says | **Not built.** The files are in the design: `design/v10/brand/avatars/light` and `dark`, 36 SVG each on a 48 box, and `avatars.json` with the groups, the ids and the spoken names. `tokens.json` has the six `avatar` colours and the sizes `avatar` 40, `avatarSmall` 32, `avatarLarge` 52, `avatarPicker` 56, `avatarPickerCell` 64. Missing: the pictures in the app (nothing in `core/designsystem` draws one), the page, its key, and a screen name (the tracking plan has none for it; open point 52) |
| **A1d** الصور في البث | Not a screen: L4a with pictures where letters were, on the stage, in the strip and in the chat, and a person with no picture keeping the letter beside them | **Not built.** A rule for every circle of this stage. The caption's sizes (28, 40, 52) are older than the answers file's and the tokens' (32, 40, 52, 56); open point 13 |
| **A2** أسئلتي | Back, «أسئلتي». Groups by live (its title and «اليوم», «أمس», «قبل يومين»); each row an ayah's reference, a subject and «عُرضت في الاستراحة» or «لم تُعرض». Under them: «يجيب القارئ بصوته في الاستراحة ، والبث لا يُسجَّل. نحفظ هنا سؤالك وهل عُرضت آيته.» Caption: a tap opens the ayah in the Mushaf | **Not built.** Stands on: `MushafKey(verseKey)`, which opens the reader at an ayah; the screen name `my_questions`. Missing: everything else; the questions live with the service |
| **E4** أسئلتي فارغة | «لم تسأل بعد», «اسأل عن آية أثناء البث ، فتجد سؤالك هنا.» | **Not built.** Stands on `EmptyState` (`core/designsystem/component/Containers.kt`) |
| **A3** الإعدادات | Back, «الإعدادات». المظهر (three segments); حجم الخط (a slider and its line); التنبيهات: «بدء البث» with «حين يبدأ بث ضغطتَ «ذكّرني» عليه», «آية سألتَ عنها» with «حين يعرضها القارئ», «القمر» with «ليلة الهلال», «إعلانات البيت»; الخصوصية: «ما نحفظه عنك» with «اسمك ، وأسئلتك ، وما نعدّه», «المحجوبون» with «لا أحد», «احذف حسابي»; التحديث (U7, U8) | **Built in part** (`SettingsScreen.kt`): المظهر, حجم الخط, التنبيهات with the row «القمر» alone, الخصوصية with «ما نحفظه عنك» alone (its second line is «ما على هاتفك ، وما نعدّه» until accounts exist), التحديث with «النسخ المبكرة»; and two groups the board does not draw, «بداية الشهر» and «عرض الآيات وأسماء السور». Stands on: the setting codes `notify_live`, `notify_question`, `notify_news`; the screen name `blocked`. Missing: the three switches and what each switches (open point 5); «المحجوبون» as a list (the caption describes it, with «ألغِ الحجب»; no frame draws it); «احذف حسابي» and its question (no frame; open point 7) |
| **A4** الدخول | A sheet over the main page as a visitor has it: «ادخل لتسأل وتشارك», «القراءة والتلاوة والإذاعة والاستماع للبث بلا حساب. الحساب للسؤال عن آية ، والكتابة في الاستراحة ، وطلب الانضمام.», «تابع بحساب Google», «تابع بحساب Apple», «نحفظ اسمك وأسئلتك فقط. بدخولك تقبل قواعد البيت.» Caption: never at the start; the first time a visitor tries to ask, write or raise a hand, and from «دخول» on the main page | **Not built.** Stands on: `ModalSheet`; the events `sign_in_prompt` and `sign_in_result` and the screen name `sign_in` (`AnalyticsEvent.kt`, `AnalyticsCodes.kt`); nothing sends them. Missing: sign-in itself on both platforms (`iosApp/iosApp` holds two Swift files and no capability; open points 1 to 3); the two providers' buttons, whose look each provider rules (not checked); the sheet's last line says less than is kept (open point 4) |
| **A4b** بعد الدخول ، اسمك الظاهر | A sheet over حسابي: «اختر اسمًا يراه الناس», «يظهر في المحادثة وعلى المنصة. اسمك الكامل وبريدك لا يراهما الناس.», the field holding the first name, «من حرفين إلى ٣٠ حرفًا. تغيّره متى شئت من حسابي.», «تابع» | **Not built.** Stands on: `ModalSheet`, `NameField` with its note and its refusing form. Missing: the account to keep it with; what the field holds when sign-in gave no first name (open point 2); what a name may not be (open point 12) |
| **A5** رأيك | Back, «رأيك», «يقرؤه المشرفون وصاحب البيت.» «نوعه» as three chips (خلل, اقتراح, غير ذلك); «رسالتك» as a tall field with «٣٨ / ١٠٠٠»; «كيف نرد عليك ، إن شئت» with «بريد أو رقم»; «نرفق إصدار التطبيق ونوع الجهاز.»; «أرسل». Caption: works signed out; without a connection it is kept and sent later («سيُرسل حين تتصل»); then «وصلنا ، شكرًا لك» | **Not built.** Stands on: `Chip`, `NoteField` (a tall field, built for notes), `AppUpdates.running` for the version, the screen name `feedback`. Missing: where it is sent and kept (open point 15), the queue that sends it later |
| **A6** الآراء | Back, «الآراء». Chips by state («جديد ٣», «قيد النظر ٢», «تم») and by kind; a list, newest first, each with its day and its first words | **Not built.** No screen name, by rule 6 of the tracking plan: only moderators and owners see it |
| **A6b** رأي واحد | «رأي», «خلل ، اليوم ٨:٤٠ ص», the text, «الإصدار والجهاز», «الرد عليه» with «لم يترك طريقة», «الحالة» as three segments, «ملاحظة يراها المشرفون فقط» | **Not built** |
| **A7** قواعد البيت | Back, «قواعد البيت», the six rules the owner chose on 23 December. Caption: also linked from the sign-in sheet and from the line shown to a removed person | **Not built.** A page of fixed words; it needs nothing from a server. The screen name `rules` exists. `screens/account.md`: "«قواعد البيت» joins with the live" |
| **A8** عن البيت | The mark, the name, the version, one paragraph, then «مصادر النص والصوت», «قواعد البيت», «ما نحفظه عنك» | **Built** (`AboutScreen`), without the row «قواعد البيت» |
| **A9** ما نحفظه عنك | Four groups. «عندنا»: «اسمك الظاهر» («يراه الجميع»), «اسمك الكامل وبريد دخولك» («يراهما ملّاك البيت. والمشرف الأول يرى اسمك الكامل.»), «أسئلتك في البث» («الآية وموضوعها»), «من حجبتهم ، وتذكيراتك». «على هاتفك فقط»: two rows. «لا نحفظه أبدًا»: «تسجيل البث», «المحادثة» («تُحذف حين ينتهي البث»). «ما نعدّه»: the switch and four rows, the closing line. Then «احذف حسابي». For a person who holds a role the switch is one line: «لا نعدّ استخدامك ، لأن لك دورًا في البيت.» | **Built in part** (`WhatWeKeepScreen.kt`): «على هاتفك» with a line of ours about the phone's backup, «ليصلك خبر التحديث» (ours, ADR 0049), and «ما نعدّه». `screens/account.md`: "«عندنا», «لا نحفظه أبدًا» and «احذف حسابي» speak of an account and of the live, and join with them (stage 5). So does the line a person who holds a role sees in place of the switch." Missing: those; and «عندنا» lists less than the service will keep, and names reminders that ADR 0045 keeps on the phone (open points 4 and 5) |

### The owner's page (O1 to O8)

Nothing of it is built: no key, no screen, no type for a role, and no service to answer it. `modules.md` gives it to `:feature:account`. By the tracking plan's rule 6 none of these screens has a screen name. What each can stand on in the design system is in part 2.

| Code, name | Shows | Missing that is its own |
|---|---|---|
| **O1** الإعدادات ، المدخل | A3 with one row on top: «إدارة البيت», «الأدوار ، ما هو مفتوح ، الإذاعة». Caption: only owners and «مشرف أول» see it; for a «مشرف أول» it reads «الأدوار» and opens O3b | Knowing the person's role on the phone, also without a connection (open point 22) |
| **O2** إدارة البيت | Six rows in three groups: «الحسابات والأدوار» («٢٬١٤٠ حسابًا»), «ما هو مفتوح» («دراسة للجميع ، ضِياء لأشخاص»); «مواضيع الأسئلة» («أربعة»), «محطات الإذاعة» («محطة واحدة»), «سطر الإعلان» («متوقف»); «سجل التغييرات» («آخر تغيير اليوم») | Each row's second line is a count or a state from the service |
| **O3** الحسابات | Owners only. A search field («اسم ، بريد ، أو رقم حساب»); chips الكل, ملّاك, مشرفون, قرّاء, أعضاء; a row a person: the circle, the name people see, the role tag, the full name, and the sign-in email set left to right, or «بريد مخفي ، ٤٨٢١٧٧٣٠» | A list of every account, in pages (2,140 in the example); the search on the service; both kinds of digits |
| **O3b** الأدوار ، للمشرف الأول | «الأدوار», the field with a name typed, «ابحث بالاسم أو رقم الحساب ، أو البريد كاملًا.», and only the people who match: the name people see, the tag, the full name, no email | The rule that a part of an email finds nobody, held on the service |
| **O4** حساب شخص | The head (circle, name, tag, full name, «رقم الحساب …، منذ مارس ٢٠٢٦»). «الدور» as four options with a radio circle: عضو («بلا دور»), قارئ («يبدأ البث ويديره»), مشرف («يشرف داخل البث ، ويقرأ الآراء»), مشرف أول («يعطي دور المشرف والقارئ ويزيلهما»). «مفتوح له»: «دراسة» («مفتوحة للجميع», no switch), ضِياء and فُرقان with a switch each. Caption: a «مشرف أول» sees three options and cannot open the page of an owner or of another «مشرف أول»; only owners see «مفتوح له»; giving a role asks nothing and shows a line with «تراجع» for five seconds | The page as each of the three who may open it sees it; the way in from a person in a live (L3c) |
| **O4b** إزالة دور | A sheet over O4: «تزيل الإشراف عن أبي يوسف؟», «يفقد أدوات المشرف فورًا ، حتى لو كان في بث الآن. ويبقى عضوًا.», «أزل الإشراف», «تراجع» | The words for each role taken or lowered: the board gives the moderator's |
| **O4c** حساب مالك | An owner's page as the top owner sees it: «يفعل كل شيء في إدارة البيت. الملّاك يُسمَّون على الخادم ، لا من التطبيق.», «أزل الملكية» in the danger colour, «يرى هذا الزر المالك الأول وحده.» | The question before it (the caption says "after one question"; its words are not drawn) |
| **O5** سجل التغييرات | A list, newest first: who did what to whom («عبد الله جعل أبا يوسف مشرفًا»), and when | A sentence for each kind of change, with the names in their grammatical case, as the board writes them |
| **O6** ما هو مفتوح | Three parts, each with three segments (مغلق, لأشخاص, للجميع): «دراسة» («في قُرآن»), ضِياء («٤ أشخاص ، غيّرهم»), فُرقان. Its closing line: «لأشخاص» يحتاج دخولهم بحساب. دون اتصال يبقى التطبيق على آخر ما عرفه. | The list that «غيّرهم» opens (not drawn). Two of the three parts are no longer in the app (open point 24) |
| **O7** مواضيع الأسئلة | A mark in the top bar; «يختار السائل واحدًا منها حين يسأل عن آية.»; four rows, each with a mark at its start and one at its end, a name and one line; «من موضوعين إلى ستة. التغيير يظهر في البث القادم.» | Adding, renaming, reordering and removing: the caption names the four acts, and the frame draws marks without saying which does what (open point 26) |
| **O8** الإذاعة والإعلان | «محطات الإذاعة» with «أضف» and one row («علي جابر», «حفص ، تعمل الآن»); «سطر الإعلان» with the switch «أظهر السطر», a field («سطر واحد يراه الجميع في ذِكر») and «حتى ٨٠ حرفًا ، بلا روابط.» | The place of the line on ذِكر, which no W2 frame draws; and a meaning for «أضف», since a station is a release (ADR 0052; open point 25) |

### The main page and ذِكر: what an account or a live fills

| Code, name | Shows | State today |
|---|---|---|
| **H1c** الرئيسية ، زائر | The head's chip says «دخول». Caption: reading, the radio and listening to a live work without an account | **Built with other words:** the chip says «حسابي» and opens حسابي (`HomeScreen.kt`, `HeadAccount.SignIn`; `screens/main-page.md`: "the board's «دخول» returns with sign-in") |
| **H1** for a signed-in person (no frame of its own) | The head's chip is the person's circle | **Half there:** `HeadAccount.Initials` (`core/designsystem/component/MainPage.kt`) draws initials. Missing: the picture in it, at 40 (answers, "Profile pictures": "40 dp ... on the main page") |
| **H1b** الرئيسية ، بث مباشر الآن | The row «ذِكر» carries «مباشر» with the on-air dot and a stronger outline | **Drawn, waiting:** `PlaceMark.OnAir` and `OnAirPill`. `HomeUiState` holds the moon only: nothing tells the main page a live is on, and the page must learn it without being asked to refresh |
| **H1e** الرئيسية ، أُعطيت دورًا | One line under the head: «صرتَ مشرفًا في البيت», «تجد أدوات المشرف داخل البث.», «تمّ». A role taken away: one quiet line, «لم تعودي مشرفة في البيت», and no notification | **Not built.** Stands on: `HeadNotice` and `HeadLine`, and the shell's order of lines (the update first, then this, then H1f; `AppScaffold.kt`, `UsageCounts.kt`). Missing: how the phone learns of a role given while the app is closed (open point 21); words that do not need the person's gender (open point 11) |
| **W2** ذِكر ، بث مباشر الآن; **W2c** للبناء الآن | Under the two cards: «البث المباشر» with the pill «مباشر الآن»; the live's card: «القارئ عنان المصري», the listeners' count with the `users` mark, the title, one line about it, a rule, then «استمع» and «انضم للبث»; «القادم» with «الكل» and one row with a bell | **Built down to the two cards** (`DhikrScreen.kt`): "Nothing stands under the cards. The live's part comes with the live (stage 5)." Missing: the section head with a pill at its end (the map of stage 4, part 2), the live's card, the row with a bell, the list «الكل» opens (not drawn), and a use case that gives the page the live and the schedule |
| **W2b** ذِكر ، لا بث الآن | «البث القادم» as a card («غدًا ٦:٠٠ ص ، بعد ٩ ساعات ، مع القارئ عنان المصري», «ذكّرني»); «هذا الأسبوع» with «الكل» and two rows | **Not built.** Stands on: `Card`, `Button`, `Reminders` in `core/platform` (ADR 0045 was written to serve «ذكّرني» too). No frame draws the page with nothing scheduled (`screens/dhikr.md`; open point 44) |
| **W2d** ذِكر ، تستمع للبث دون دخوله | The live's card with «تستمع الآن ، البقرة ١٥٢» in place of its line, and «أوقف» and «افتح البث». The radio's card stopped. Caption: no account needed; they count as a listener; "starting it stops the radio or a recitation"; «افتح البث» opens the live "without a gap in the sound" | **Not built.** Stands on: `OneSound` (`core/audio/OneSound.kt`), which seats each sound and stops the others; `Sound` (`core/model/Sound.kt`) has `Recitation` and `Radio`, and its comment says "A live joins them with its stage" |
| **W2e** تستمع للبث ، في بقية التطبيق | The main page with «مباشر» on ذِكر's row, and the dock: the live's title, «مباشر ، تلاوة ، البقرة ١٥٢» with the dot, and a square to stop. Caption: a tap opens the live's screen; if the reciter is away the dock says «انقطع اتصال القارئ»; when the live ends the dock goes | **Not built.** Stands on: `OnAirDock` (`component/OnAirDock.kt`), built for the radio with stop at its end and the dot in its line; `SoundDock.kt`, which draws the one dock for whichever sound plays; `dockShowsOn(sound, key)` (`DockPlace.kt`), whose head says "A live will have its own lines when its stage builds it". Missing: the icon `square` (the radio's stop is drawn as the two bars; the map of stage 4, point 22), and on which pages a live's dock shows (open point 33) |
| **X1** قبل إذن الإشعارات | A sheet on the first «ذكّرني»: «نذكّرك قبل البث», «نحتاج إذن الإشعارات لنرسل لك تذكيرًا قبل أن يبدأ.», «اسمح», «ليس الآن» | **Built in shape, with other words,** for the update and for the moon (`design-requests.md`, "Decided, not asked"). `NotificationPermission` is in `core/platform`. Missing: «ذكّرني» itself |
| **E3** ذِكر دون اتصال | In the live's place: «لا نعرف مواعيد البث دون اتصال», «نعرضها حين يعود الاتصال.», «أعد المحاولة» | **Half there:** `NoticeCard` and `SystemLine` exist (`component/Radio.kt`); nothing shows them, since nothing asks for a schedule. A phone with a connection and a service that does not answer is another case, with no words on the board (open point 31) |

### The listener (L3 to L7)

`:feature:live`, not started. Every frame has the top bar: back, the live's title over «١٬٤٢٠ يستمعون», and the pill at its end.

| Code, name | Shows | Stands on, and what is missing |
|---|---|---|
| **L6** الدخول إلى البث | The title, «جارٍ الدخول», the pill «مباشر ، تلاوة», grey blocks where the stage and the wheel will be, the bottom row off. Caption: the sound starts when the connection is made; after 10 seconds «تعذّر الدخول» with «أعد المحاولة» | The loading blocks' rule (after 400 ms; `rememberLoadingBlocksShown` in `component/Index.kt`); the disabled button (K2). Missing: the blocks in the live's shapes |
| **L3a** التلاوة | The stage as a strip: who speaks now first, at 40 with a yellow ring, the name and «يقرأ الآن» with a sound level; then four small circles and «+٤». The wheel: one card with a head (a chip «البقرة ١٥٢», «الجزء ٢», «يتبع القارئ» with a level), the ayah before in two lines, the ayah recited large with its words in three states (recited, the one being recited, not yet), the ayah after in two lines and the one after it faded, and a line of help. The bottom row: the hand in a ring of 48, and the main button «اسأل عن الآية ١٥٢» | `PrintedVerse` and `ResultRow`'s `DrawnWord` (a verse outside the page in its printed shape, with lit words, in `component/`), `rememberPageFontFamilies`, `OnAirPill`, `Button`. Missing: the strip, the wheel, the level, the hand's button, and the state they show |
| **L3c** كل من في البث | A sheet: «في البث», «٩ من ٩ ، ١٬٤٢٠ يستمعون», «أثناء التلاوة يُسمع القارئ وحده.», a grid of three by three: the circle at 52, a small microphone mark (open or closed), the name, the role | `ModalSheet`. Missing: the grid. Its caption ("Listeners only look") and the answers file (a tap offers «بلّغ» and «احجب») disagree (open point 39) |
| **L3d** تتصفّح آية أخرى | The wheel dragged: the head says «تتصفّح», the reciter's ayah keeps «القارئ هنا», a dark pill «عُد مع القارئ ، الآية ١٥٢», and the button asks about the ayah stopped on | Missing: the wheel's drag, the 20 seconds, the mark, the pill |
| **L3e** اسأل عن الآية | A sheet: «سؤالك عن البقرة ١٥١», «اختر موضوعه. يرى القارئ عدد الأسئلة على كل آية ، ويجيب في الاستراحة.», four boxes two by two, each a radio circle, a name and a line, then «إلغاء» and «أرسل السؤال» | `OptionBox` (built for R2). Missing: the grid of two columns (one column at large text), the subjects as data from the service (O7) |
| **L3f** وصل السؤال | The wheel back on the reciter, and a line: «وصل سؤالك عن الآية ١٥١ ، شرح كلمات.» with «تراجع», five seconds | `Toast` with its action. Its time today is the caller's (four seconds elsewhere) |
| **L3g** طلب الانضمام | The hand dark with a check, and a line «أُرسل طلب الانضمام.» with «ألغِ». Full stage: «أُرسل طلبك ، المنصة ممتلئة الآن» (answers, point 13) | `Toast`. Missing: the hand's three looks (plain, asked, a microphone) |
| **L3h** التتبّع غير متأكد | The wheel's head says «نتأكد من الموضع» in grey. Caption: at the start «يستمع ليجد الموضع»; lost, «التتبّع متوقف ، آخر آية» | Missing: the head's states; what it says while tracking is by hand (open point 47) |
| **L3i** التلاوة والمحادثة مفتوحة | L3a with a chat button in the bottom row and a count of new messages | Missing: the button with its count |
| **L3j** التلاوة ، المحادثة | The chat as a sheet over the lower half: «المحادثة», messages, the field «اكتب للجميع». Closed while writing: the text stays, with «أغلق القارئ المحادثة» | `SheetSurface`. Missing: a sheet that leaves the upper half in use, the message row, the composer |
| **L4a** الاستراحة | The pill «مباشر ، استراحة»; the strip with «يتحدث الآن»; one fixed ayah in a card with its chip and «اختارها القارئ»; «فتح القارئ المحادثة»; messages (circle at 32, name, role tag, time, ⋮); the composer with the hand beside the field | Missing: the fixed-ayah card, the message row, the composer, the counter from 250 |
| **L4b** مع لوحة المفاتيح | The strip in one line («عمر ، يتحدث الآن» and a count), the ayah in two lines beside its chip, the chat, the field | Missing: the short forms; this is also the form under 480 of height (Z3, Z4) |
| **L4c** أنت في البث | The strip's first is «أنت», «ميكروفونك مفتوح», with «غادر المنصة»; the hand is a yellow microphone; a line «قُبل طلبك. ميكروفونك مفتوح ، اضغطه لتكتمه.» | Missing: the microphone, its permission, its closing when the app leaves the front |
| **L4d** المحادثة مغلقة | Where the chat would be: «المحادثة مغلقة الآن», «يفتحها القارئ حين يشاء.»; the bottom row as in L3a | `EmptyState` is near; the board's is plain words |
| **L4e** قائمة الرسالة | A sheet: «رسالة عمر», then «بلّغ» with «يصل بلاغك للمشرفين», and «احجب عمر» with «لا ترى رسائله بعد الآن». The message is tinted behind it. Own message: «احذف». A visitor gets A4 | `MenuSheet` (`component/MenuItem.kt`), which `design-requests.md` says was drawn after this frame; the icon `Report`. Missing: a second line under a menu's row; the line «وصل بلاغك للمشرفين» with «تراجع» |
| **L5** انتهى البث | «انتهى البث», «قرأ القارئ الحزب ٣ ، البقرة ١٤٢ إلى ٢٠٢.»; «أسئلتي في هذا البث» («سؤالان ، محفوظان في حسابي»); «البث القادم» with «ذكّرني»; and, if kept, «المحادثة ما زالت مفتوحة», «أبقاها القارئ ، تُغلق بعد ١:٥٤», «ادخل» | The screen name `live_ended`. Missing: what «ادخل» opens, which no frame draws (open point 37) |
| **L6a** انقطع الاتصال | The pill grey, «انقطع الاتصال»; the strip says «آخر من تكلّم»; the wheel's head «متوقف»; the buttons off; a line «انقطع الاتصال ، نعيد المحاولة.» On return «عدت إلى البث» for three seconds; after 30 seconds «تعذّر الاتصال», «أعد المحاولة», «اخرج» | `errors.md`'s `lost` line is this frame's. Missing: a pill with no dot |
| **L6b** القارئ منقطع | A line under the top bar, «انقطع اتصال القارئ ، ننتظر عودته»; the break; the ayah's card says «آخر آية تُليت» | Missing: the line itself (the board's `.warnl`, an accent-tinted line with a mark; `SystemLine` is the plain line of E3 and of «فتح القارئ المحادثة»), and the rule behind it (`:core:live`) |
| **L6c** أُوقفت كتابتك | The field replaced by «أوقف المشرف الكتابة لك حتى نهاية البث» | |
| **L6d** أُخرجت من البث | Back on ذِكر, a sheet: «أخرجك المشرف من هذا البث», «لا يمكنك دخوله حتى ينتهي. قواعد البيت في حسابي.», «حسنًا». Caption: the card says «لا يمكنك دخول هذا البث» "and the button is off" | `ModalSheet`. Which of the card's two buttons is off is not said (open point 41) |
| **X2** قبل إذن الميكروفون | A sheet: «افتح الميكروفون لتتكلم», «يسمعك من في البث حين يكون ميكروفونك مفتوحًا ، ولا نسجّل شيئًا.», «اسمح», «ليس الآن» | X1's sheet, the events `permission_answer` with `microphone`. Missing: the permission in `core/platform`, the manifest's line and the iPhone's usage sentence |
| **L7** البث في الخلفية | A lock screen: the live's title, «مباشر ، تلاوة ، البقرة ١٥٢», «اكتم الصوت» and «غادر» | `PlaybackService` is a Media3 session over one ExoPlayer, declared as `mediaPlayback` (`core/audio/src/androidMain`). A live's sound does not come from that player (open point 32) |

### The moderator (M1 to M8)

`:feature:live`. "Same screen as the listener, plus one row and two buttons" (M1's caption). No screen name for any of them (rule 6).

| Code, name | Shows | Missing that is its own |
|---|---|---|
| **M1** المشرف أثناء التلاوة | Under the wheel, a row of chips: the tracking state («مقفل ، الحزب ٣»), the flag with a count, «السابقة», «التالية». The bottom row: the hand with a count of requests, «اسأل», and «نكز القارئ» as the wide button | The row (the board's `.mbar`), which wraps; a count on a round button (`.hbk`) |
| **M2** نكز القارئ | A line: «نكزتَ القارئ عند [the word] ، الآية ١٥٢.» with «تراجع» | The word in the line is the Quran's own, from the verse data, in its printed shape |
| **M2b** نكز عند كلمة | A word of the recited ayah marked by a tap; the button reads «انكز عند هذه الكلمة» | A tap on one word of a verse drawn outside the page |
| **M3** تتبّع الآية | A sheet: «تتبّع الآية» with «ثقة عالية»; three segments مقفل, مفتوح, يدوي; «النطاق» («الحزب ٣ ، البقرة ١٤٢ إلى ٢٠٢») with «غيّر»; a field «اذهب إلى: اكتب سورة وآية»; a last line «يسمع من صوت البث ، جاهز» | A field that reads a reference; the quick-open rules of the search already read one (`core/quran`; not checked how far they can be shared). The last line says where tracking listens (open point 45) |
| **M3b** غير متأكد أو خرج عن النطاق | Three cards: «موضعان محتملان» with two candidates (one «ضمن النطاق», one «خارج النطاق ، الجزء ١») and «اختر»; «سمعنا آية من خارج النطاق» with «اذهب إليها»; «إن ضاع الموضع» with «ضعها يدويًا» | The candidate box (`.cand`); all of it waits for automatic tracking |
| **M4** نطاق التتبّع | A sheet: «نطاق التتبّع», «الآية تتبع القارئ داخل هذا النطاق فقط.», five options (حزب, جزء, سورة, من آية إلى آية with «حدّد», مفتوح), a switch «نبّهني إذا سُمعت آية من خارجه» with «ولا تنتقل إليها», «احفظ» | The pickers behind «حدّد» and the surah's name (not drawn) |
| **M5** طلبات الانضمام والمنصة | A sheet: «في البث», «٩ من ٩»; «طلبات الانضمام ٣», a row a request (name, «منذ دقيقة ، عضوة منذ ٨ أشهر», «ارفض», «اقبل»), «المنصة ممتلئة. أنزِل أحدًا لتقبل طلبًا.»; «على المنصة», a row a person with «اكتم» and «أنزله» | A row with two buttons, which at large text moves them under the words (Z8) |
| **M6** إدارة المحادثة | A message's menu for a moderator: «احذف الرسالة», «أوقف كتابتها حتى نهاية البث» («ترى سطرًا يخبرها بذلك»), «أخرجها من البث» («لا تعود إليه»), and «تُحذف كل الرسائل عند نهاية البث.» | The menu's words follow the person's gender (open point 11) |
| **M7** البلاغات | A sheet: «البلاغات»; each: the writer, «٣ بلاغات ، مخفية» or «بلاغ واحد», the text, and four actions: «أبقِها», «احذف», «أوقف كتابته», «أخرجه» | Four small buttons in one row, at every size of text |
| **M8** القارئ منقطع ، المشرف | L6b with a tool row: «المحادثة مفتوحة» with a switch, and «أنهِ البث» | The question «أنهِ البث» asks (the caption says it asks once; not drawn) |

### The reciter on the phone (S0 to S7)

`:feature:dhikr` for S0, `:feature:live` for the rest. No screen name (rule 6).

| Code, name | Shows | Stands on, and what is missing |
|---|---|---|
| **S0** ذِكر كما يراها القارئ | Between the two cards and the live's part, a strip with an accent outline: a microphone mark, «أنت قارئ في البيت», «بثك القادم غدًا ٦:٠٠ ص», and the button «بث جديد». Caption: a scheduled live shows here with «ابدأ» when its time comes | Missing: the strip (the board's `.strip`; the map of stage 4 left it to this stage), the role |
| **S1** بث جديد ، ماذا ستقرأ | «بث جديد», «ماذا ستقرأ؟», four segments (حزب, جزء, سورة, من آية إلى آية), a stepper on «الحزب ٣» with «البقرة ١٤٢ إلى ٢٠٢ ، ١٠ صفحات», «هذا حزب اليوم في ورد البيت. يُقفل تتبّع الآية على هذا النطاق.»; «العنوان»; «الموعد» (الآن, لاحقًا); «يتكرر» (لا, كل يوم, أيام محددة); «المشرفون» («أحمد ، ليلى»); «التالي: فحص الصوت» | `SegmentedControl`, `NameField`; the hizbs, juz and surahs with their ranges are in `core/quran`. Missing: the stepper, a day and hour picker, the weekdays, choosing moderators (none of the four is drawn); "today's hizb" has no source (open point 43) |
| **S2** فحص قبل البث | Five rows: «الميكروفون» with a level bar («تكلّم لترى المستوى»); «تتبّع الآية» («جاهز. الملف منزّل (٣٣ م.ب ، مرة واحدة)»); «جرّب: اقرأ أي آية من الحزب» («سمعنا: البقرة ١٤٢»); «المشرفون» («أحمد حاضر ، ليلى حاضرة»); «سماعة» («تمنع الصدى إذا تحدث أحد معك», «اختياري»). «رواية حفص فقط. التتبّع أقل دقة مع القراءة السريعة جدًا والصدى.» «ابدأ البث», «يبدأ بالتلاوة. المحادثة مغلقة حتى تفتحها أنت.» | `LevelBar` (`component/MainPage.kt`, built for a download's progress). Missing: a level that follows a microphone; rows two and three only mean something with automatic tracking |
| **S2b**, **S2c** ملف التتبّع | The second row as «يُنزَّل ملف التتبّع ، ٦٠٪ من ٣٣ م.ب»; failed: «تعذّر تنزيل ملف التتبّع» with «أعد المحاولة» and «ابدأ بالتتبّع اليدوي». Microphone refused: «لا نستطيع فتح الميكروفون», «افتح الإعدادات», and the live cannot start | The downloads' own pattern (`errors.md`, part C). Both frames exist only if tracking listens on the reciter's phone (open point 45) |
| **S3** القارئ يتلو | The top: the pill, a clock («٠٠:١٢:٤٠»), the listeners' count, a chat chip, a questions chip («٣٤»). The whole Mushaf page with the recited ayah on a tinted band and the word under it marked. The page bar. A foot: «يتبعك تلقائيًا», one round button of 64 with the two bars, «أوقف للاستراحة», and «الميكروفونات مغلقة أثناء التلاوة» | `PrintedPage` (`component/PrintedLine.kt`), the reader's page, which already lights an ayah for the recitation. Missing: a word marked on the page; the foot (`.dock2`, `.bigb`); the page in a feature that may not depend on `:feature:mushaf` (open point 49); the screen kept awake (not said; open point 50) |
| **S3b** القارئ يختار آية | A dark bar over the tapped ayah with two acts: «اعرضها», «أنا هنا» | `AyahBar` and `AyahBarPopup` (`component/AyahBar.kt`), the reader's own |
| **S3c** نكزة من المشرف | The word with a wavy line under it, and a line «نكزك المشرف أحمد عند هذه الكلمة.» with «تمّ»; the phone vibrates once | Haptics are in `core/platform`. Missing: a wavy underline on a word of the page |
| **S3d** القارئ يفتح المحادثة | A sheet: «المحادثة» with a switch and «مفتوحة للجميع», and the messages under it | |
| **S4** الاستراحة ، المصحف | The pill «مباشر ، استراحة». The page, the shown ayah with an outline; «البقرة ١٥٣ معروضة للمستمعين. اضغط آية أخرى لتعرضها.» The foot: a yellow play of 52, three segments (المصحف, الغرفة ٩, الأسئلة ٣٤), «التشغيل يكمل التلاوة ، ويغلق المحادثة والميكروفونات» | Missing: an outline on an ayah of the page; a swipe between the three places beside a page that itself turns by a swipe (open point 51) |
| **S5** الاستراحة ، الغرفة | Nine circles in a row of five and four with their microphone marks; «هدى تطلب الانضمام», «وطلبان آخران», «ارفض», «اقبل»; «المحادثة مفتوحة للجميع» with its switch; messages; the field | The grid in five columns (`.sg.five`) |
| **S6** أسئلة الآيات | «أسئلة الآيات», «الأكثر سؤالًا أولًا»; chips with counts (الكل ٣٤, شرح كلمات ١٤, …); a row an ayah with its counts by subject; a line of help | `Chip`, `ListRow` |
| **S6b** آية من الأسئلة معروضة | The page at the ayah, a card over the foot: «معروضة للمستمعين ، البقرة ١٥٣», the counts, «القائمة», «التالية: ١٥١» | The card (`.shb`) |
| **S7** إنهاء البث | A sheet: «أنهِ البث؟», the portion, three rows (المدة «٤٢ دقيقة», المستمعون, الأسئلة «٣٤ على ٣ آيات»), a switch «أبقِ المحادثة مفتوحة ساعتين» («للأسئلة بعد البث ، مع المشرفين»), «تراجع», «أنهِ البث» in the danger form. Caption: "From ⋯ or by holding the play button" | The danger button (`.btnd`). The top bar of S3 and S4 draws no ⋯: two chips, the chat's and the questions' (open point 51) |

### Sizes and pictures of the live

| Code | Shows | State today |
|---|---|---|
| **Z3** الهاتف على جنبه ، التلاوة | Under 480 of height: the top and bottom bars stay, the stage folds into the top bar's second line (a tap opens it as a sheet), the wheel takes the rest with the recited ayah whole and then the next; the help line and the ayah before are dropped | **Not built.** `screens/shell.md`: "The short forms of the live (Z3, Z4) come with the live." The short-height rule and the column exist (`PageColumn`, `size.shortHeightBelow`) |
| **Z4** الهاتف على جنبه ، الاستراحة | The fixed ayah in two lines, the chat, the composer pinned. With the keyboard up the system's own full-screen writing box is left on | **Not built** |
| **Z6** لوح ، التلاوة | The live in the 560 column; the wheel grows with the height | **The column is built** (`PageColumn`); the live in it is not |
| **Z7** خط ٢٠٠٪ ، التلاوة | From 150%: the pill moves under the title, the small circles move under the speaker, the wheel's head wraps; the recited ayah is never cut and follows the text size up to 150% only; a button's words may wrap | **Not built.** The rule for a verse outside the page at large text exists (`VerseList`, `PrintedVerse`) |
| **Z8** خط ٢٠٠٪ ، المنصة | M5 at 200%: a button beside words moves under them when the words would need more than two lines; with two buttons already at 130% | **Not built** |
| **L3ar**, **L4ar** | Pictures in the real page fonts: the recited ayah at 1.0 of the page's letter and the ayahs around it at 0.8, line height 1.9; the fixed ayah at 0.9 (0.75 in two lines); "a word quoted inside a chat message at 0.8 P" | **Nothing to build** (brief, section 0). They give the wheel's measures. The quoted word in a message is an open point (38) |

### Frames of other stages with a part that waits for this one

| Code | The part | State today |
|---|---|---|
| **H1d** a part opened for this person | A row of the main page without its lock, for a person the owner opened it for | The two rows it draws, ضِياء and فُرقان, left the app on 25 December 2026 (ADR 0036, amended). Nothing on the main page is closed (open point 24) |
| **H1f** the line that says counting is on | "A person who holds a role is not counted and never sees it" (answers, round 3) | Built for everyone. `Analytics.setHoldsRole` exists and nothing calls it outside tests (open point 22) |
| **Q8L** «دراسة» مغلقة (stage 3) | The lock follows what O6 says | `UsageCounts.kt` sets the three `open_` properties to `no` on every phone. No code asks anyone what is open |
| **U7**, **U8** the update's row | The last group of A3 | Built (stage 1b) |
| **R3** the radio's settings (stage 4) | «أوقفها عند بدء البث», «إذا دخلت البث المباشر» | Open in the map of stage 4 (its point 19): two sounds never play together, so what the switch can turn off is not said |
| **Q4b** the dock | W2e's form of it | Built for the recitation and the radio |
| **N1**, **U6** notifications (stage 6) | N1's caption names four kinds, among them "a live started («انضم»)", "the reminder you asked for before a live" and "the reciter showing an ayah you asked about"; U6 names the channels «بدء البث», «آية سألتَ عنها», «إعلانات البيت», «التشغيل» | The plan puts them in stage 6 and push messages in stage 7. Two of the three need a message from a server (open point 5) |
| **D1**, **D2** the desktop (later) | The same live in one window | Not built, not final. The brief asks that everything that talks to the server stay behind one interface, which also serves it |

### What this stage needs and no frame draws

1. The sheet «عدّل» of A1 (one field, «احفظ», a row «صورتك»): described in A1's caption.
2. «المحجوبون» as a list with «ألغِ الحجب»: described in A3's caption; the screen name `blocked` exists.
3. The question before «احذف حسابي», and what the page says after; the question before خروج, if there is one.
4. حسابي and its pages for a signed-in person with no connection, or with a service that does not answer.
5. The page «الكل» opens from «القادم» and «هذا الأسبوع» (W2, W2b).
6. ذِكر with no live on air and none scheduled.
7. The announcement line on ذِكر (O8 sets it; no W2 frame shows it).
8. The chat after a live, which L5's «ادخل» opens (S7's switch).
9. The live's card for a person who was removed, beyond its one line (L6d's caption).
10. The wheel, and its head, while tracking is by hand.
11. S1's four pickers: the day and hour, the weekdays, the moderators, the two ends of "from ayah to ayah" (the last also in M4).
12. A scheduled live as its reciter sees it afterwards: changing it, cancelling it, a repeat's next time.
13. The list «غيّرهم» opens in O6; the sheets that add and rename a subject in O7; what «أضف» opens in O8; the question before «أزل الملكية» in O4c.
14. A person's page opened from L3c by an owner or a «مشرف أول» (the answers file says it opens "the same person's page", O4).
15. "The live's settings page for testers", on which [testing/live.md](../testing/live.md) writes the number of listeners the MacBook was tested with. No frame and no other document names it.
16. Every L, M and S frame's own loading, error and offline forms beyond L6, L6a and L6b (brief, section 11: "Each screen also needs its loading, empty, error and offline states").

## 2. The components

Files are under `core/designsystem/src/commonMain/kotlin/app/albayt/core/designsystem/`. A piece's own sizes are read from the board's styles when it is built; the ones given here are the ones I read.

**Pieces that exist**

| Piece (board style) | Needed by | State | File |
|---|---|---|---|
| Top bar with a second line under the title (`.top`) | every L and M frame | Near: `TopBar` takes a title, a `subtitle` and actions. The live puts a pill at its end, not an action; from 150% the pill moves under the title (Z7) | `component/TopBar.kt` |
| «مباشر» pill with the pulsing dot (`.livepill`) | W2, L, M, S | Matches while on air. L6a's grey pill with no dot is not there | `component/OnAir.kt` |
| The main page's row on air, the head's account (`.hrow`) | H1b, H1 | The row matches (`PlaceMark.OnAir`). The head's circle draws initials only (`HeadAccount.Initials`) | `component/MainPage.kt` |
| One line under the main page's head | H1e | Matches (`HeadNotice`, `HeadLine`) | `component/MainPage.kt` |
| List and row: an icon, a second line, a chevron, a switch, a value (`.list`, `.row`) | A1, A3, A9, O1, O2, O5, O8, S7 | Matches | `component/Containers.kt` |
| Section head with a link at its end (`.sec`) | A3, O8, W2 | Matches. W2 puts the pill «مباشر الآن» at its end, which it does not take | `component/Containers.kt` |
| Sheet and scrim (`.sheet`) | A4, A4b, L3c, L3e, L4e, M3 to M7, S3d, S7, O4b, X2 | Matches, also on a short screen (Z5). L3j's sheet over the lower half, with the wheel above it still in use, is not checked | `component/Sheet.kt` |
| Menu behind ⋮ | L4e, M6 | Near: `MenuSheet` was drawn after L4e, a row an act. The board's has a title («رسالة عمر») and a second line under each act | `component/MenuItem.kt` |
| Segmented control (`.seg`) | A3, A6b, O6, M3, S1 | Matches for words. S4's three places carry an icon and a count each, which it does not take | `component/Chips.kt` |
| Chip, with an icon (`.chip`) | A1 («عدّل»), A5, A6, O3, S6, M1, S3's top bar | Matches | `component/Chips.kt` |
| Option box with a radio circle (`.ropt`, `.opt`, `.rd`) | L3e, O4, M4 | Matches as a row (built for R2). L3e lays four out two by two, one column at large text (`.opts`) | `component/OptionBox.kt` |
| A field of one line (`.field`) | A4b, the «عدّل» sheet, O3, O3b, M3 | Matches (`NameField`; `SearchField` for O3) | `component/NameField.kt`, `component/SearchFieldLabels.kt` |
| A tall field | A5, A6b, O8 | Near: `NoteField` is the notes' page; a count («٣٨ / ١٠٠٠») and a limit are not checked | `component/NoteField.kt` |
| Line of confirmation with an action (`.toast`) | L3f, L3g, L4c, L6a, M2, S3c, O4 | Matches. How long it stays is the caller's: five seconds here, three for «عدت إلى البث» | `component/Containers.kt` |
| Buttons (`.btn`, `.btn2`, `.btnd`) and the disabled look (K2) | everywhere; S7 | Matches (`ButtonKind.Danger` exists) | `component/ButtonKind.kt` |
| A plain line under a bar, and a card that says something is not known | L4a («فتح القارئ المحادثة»), E3 | Matches (`SystemLine`, `NoticeCard`) | `component/Radio.kt` |
| An empty page | E4, L4d | Matches for E4. L4d is plain words with no circle | `component/Containers.kt` |
| The dock with stop (`.mp`) | W2e | Near: `OnAirDock` is the radio's, with the dot in its line. W2e draws the stop as a square | `component/OnAirDock.kt` |
| A verse outside the page, in its printed shape, with lit words | the wheel, the fixed ayah, S6b, M2 | The engine exists (`PrintedVerse`, `DrawnWord`, `PageFontFamilies`); the search results and the shelf use it | `component/PrintedVerse.kt`, `component/ResultRow.kt` |
| The Mushaf page with an ayah lit | S3 to S6b | Exists (`PrintedPage`). A marked word, an outlined ayah and a wavy line under a word are not there | `component/PrintedLine.kt` |
| The bar over a tapped ayah | S3b | Exists (`AyahBar`, `AyahBarPopup`), for the reader's five acts | `component/AyahBar.kt` |
| A bar that fills (`.lvl`) | S2 | Near: `LevelBar` is a download's progress | `component/MainPage.kt` |
| Loading blocks after 400 ms (`.skl`) | L6, every list | The rule exists (`rememberLoadingBlocksShown`); the live's shapes do not | `component/Index.kt` |

**Pieces that are missing**

| Piece (board style) | Needed by | What it is |
|---|---|---|
| A person's circle (`.av`, `.av.s`, `.av.l`) | every frame with a person | A circle with a `line` outline and the name's first letter, at 32, 40 and 52 (the tokens' `avatarSmall`, `avatar`, `avatarLarge`); with a picture the outline goes. The speaker's ring: 2 of `bg` then 2 of `accent` (`.av.sp`) |
| The 36 pictures | A1c, A1d, and every circle | Drawings in six tones that keep their meaning in dark (the tokens' `avatarDisc`, `avatarLine`, `avatarDark`, `avatarLight`, `avatarFace`, `avatarAccent`). For the launcher icon "a test keeps the app's copies the same as the design's files" (`design-requests.md`, round 4, point 5); the same fits here |
| The picker (`.avg`, `.avc`) | A1c | Four columns, a cell at least 64, the picture at 56, a ring on the chosen one, a spoken name for each |
| The account's head (`.r12`) | A1, A1b, O4, O4c | The circle at 52, the name with its tag, two lines under it, a chip at the end |
| Role tag (`.tag`) | A1b, O3, O4, L4a, M5, M7, A6 | A small pill in the accent tint. `Badge` is another thing: a count, in `text` |
| The stage as a strip (`.stg`, `.avs`, `.more`) | L3a and every frame over it | The speaker at 40 with name and line, up to four circles of 32 overlapping by 8, then «+n»; one line with the keyboard up (L4b); the small circles under the speaker from 150% |
| The stage as a grid (`.sg`, `.sgi`, `.mc`) | L3c, S5 | Three by three, or five in a row; a microphone mark on each circle |
| A sound level | L3a's strip, the wheel's head, S2 | A small mark that moves with a voice. Not in `ICONS.md` by a name I found |
| The verse wheel (`.lv`, `.lvh`, `.lvb`, `.ia`, `.lvf`) | L3a to L3j, M1 to M3b | One `surface` card of radius 20: a head (a verse chip, the juz, the state), the ayah before in two lines, the recited ayah, the ayahs after, a line of help. Words in three states (`.wr`, `.cw`, `.wu`). Drag, the «القارئ هنا» mark (`.here`), the dark return pill (`.backpill`). Sizes from L3ar: 1.0 and 0.8 of the page's letter, line height 1.9 |
| The fixed ayah's card (`.vs`, `.vs.cpt`) | L4a to L4e, L6b | A `surface` card with the ayah at 0.9, and its two-line form at 0.75 beside its chip |
| A message (`.msg`, `.mm`) | L4a, L3j, S3d, S5, M6, M7 | The circle at 32, the name with its tag and time, the words, ⋮ at the end as a target of 48; a tinted ground when its menu is open (`.selm`) |
| The composer (`.cmp`) | L4a, L4b, L3j, S5 | A hairline over a field and a send button, the hand beside it; the counter from 250; the line that replaces it (L6c) |
| A round outlined button of 48 with three looks and a count (`.hb`, `.hb.on`, `.hb.mic`, `.hbk`) | the hand, the microphone, the chat button | Plain, dark with a check, yellow with a microphone; a count at its corner |
| The bottom row (`.bb`) | L and M frames | The round button and the wide one; from 150% they stack |
| The moderator's tool row (`.mbar`) | M1 to M3b, M8 | Chips with icons and counts, wrapping |
| A warning line (`.warnl`) | L6b, M8 | An accent-tinted line of radius 16 with a mark |
| A candidate (`.cand`) | M3b | An outlined box of radius 16, `accentInk` at 1.5 when chosen |
| A reported message (`.repi`) | M7 | The message with its count and four small buttons |
| The reciter's foot (`.dock2`, `.bigb`, `.nav3`) | S3 to S6b | A round button of 64 (52 in the break, yellow), words at its two sides or three places with icons and counts |
| The card over the foot (`.shb`) | S6b | An `accentInk` outline of 1.5, radius 18 |
| The reciter's strip (`.strip`) | S0 | An outlined box of radius 16, at least 56 high, a button at its end |
| The live's card (`.lcard`) | W2, W2c, W2d | A card with a head line, a title, a line, a rule and two buttons |
| A stepper (`.stp`) | S1 | Two arrows around a value |
| Icons | | `hand`, `mic-off`, `users`, `square` and `ear` have no drawable. `mic` exists under the name `Reciter`, `flag` as `Report`, `message-circle` as `Reply`, `message-circle-question` as `Ask`, `bell` as `Reminders` (`icon/AppIcon.kt`). `AppIconTest` holds which meanings may share a drawing |

## 3. Left open, or where documents disagree

Nothing here is decided. Where a point says *proposed*, it is engineering's proposal, to be taken or changed where the point is settled. The points the owner alone can answer are gathered, in plain words, in the part after this one.

**Accounts and sign-in**

1. **Who checks a sign-in.** A4 draws «تابع بحساب Google» and «تابع بحساب Apple», and the brief says "Google and Apple" (section 8). ADR 0036 puts accounts in "one small service of ours"; it amended ADR 0005 with "Firebase is no longer the home of accounts and roles for now"; ADR 0040 refused Firebase's own tools for roles because "accounts and roles live on our own service". No document says how a provider's answer becomes an account: who checks it, what the phone holds afterwards, for how long, and how it is taken back. *Proposed:* the phone gets the provider's signed answer and hands it to our service, which checks it and gives the phone a pass of its own; the pass is kept in the phone's protected store and is never in a log. The third trial tries it and its ADR decides it.

2. **What a provider gives.** The answers file (round 2): "Sign-in takes the first name, the last name and the email from the Google or Apple account", and A4b's "field starts with their first name". O3 already draws «بريد مخفي» for "a person who hid their email from Apple". As far as I know (not checked) Apple gives the name only at a person's first sign-in and may give none, and a Google account may have one name only. No document says what A4b's field holds then, what "the full name" is for such a person, or what an owner searches by. *Proposed:* the field starts empty; the full name is whatever the provider gave, possibly nothing; O3 then shows the account number, as it does for a hidden email. *Taken in part with version 5, as proposed: A4b's field starts empty, with «الاسم» in its place, when the provider gave no first name. The rest is the owner's page's.*

3. **Each provider on each phone.** The design draws both buttons once, and the plan builds Android and iPhone together. Not checked: what Apple's sign-in needs on Android (as far as I know a web flow with an address of ours to return to, so a domain), and what either needs from a developer account. The plan's owner actions put "Google Play and Apple developer accounts" before stage 7 and "choose the domain" at "now". If Apple's sign-in needs the paid account, it is needed in stage 5. Nothing is in the tree for either: no library in `gradle/libs.versions.toml`, and `iosApp/iosApp` has no capability.

4. **What is kept, against what the app says.** *Ruled, 26 December 2026:* rewritten; the lines are in `design-requests.md`, "Three sets of words rewritten".  A4's last line is «نحفظ اسمك وأسئلتك فقط». A9's «عندنا» lists more: the name people see, the full name and the sign-in email, the questions, the people blocked, the reminders. The designs add more still: the picture's id ("kept with the account by its id"), the account number, the role, the parts opened for the person (O4), the lines of the record of changes that name them (O5), the day they joined («عضوة منذ مارس ٢٠٢٦»), and a message to «رأيك» with a way to reply. ADR 0039 asks that "what the app tells the person under the switch must be exactly true", and A9's caption says "Every word under it is meant to be exactly true". The two pages disagree with each other and with what the service must hold. *Proposed:* A4's line becomes true or goes («نحفظ اسمك وبريد دخولك وأسئلتك.» is nearer), and «عندنا» gains a row for the picture, the number, the role and the day of joining. The words are the owner's and the designer's; they are logged in `design-requests.md` when A4 is built. *On screen with version 5: A4's last line and A9's «عندنا» as rewritten. Still open: the full name a provider gives, which the seam shows to owners and a «مشرف أول», has no row in «عندنا» as rewritten; and the line under it names Firebase and the deleting of an account before either exists (`design-requests.md`).*

5. **Reminders and notifications: on the phone, or with us.** *Ruled, 26 December 2026 (ADR 0054):* a live's reminders are pushed and are listed under «عندنا»; the moon's stay on the phone.  A9 puts «تذكيراتك» under «عندنا». ADR 0045 keeps reminders on the phone, set by its alarm clock, with "No server, no account, nothing sent", and says the same seam "serves the moon now and the live's «ذكّرني» later". The two disagree. Beyond «ذكّرني»: *The seam has them as the phone's own, a visitor's too: «ذكّرني» on one live, and "tell me of every live" ([realtime.md](realtime.md)).*
   - A3's switch «بدء البث» says «حين يبدأ بث ضغطتَ «ذكّرني» عليه»; N1's caption lists "a live started («انضم»)" and "the reminder you asked for before a live" as two kinds. A phone's alarm knows a time, not that a live began: a live that starts late, or with no schedule («الآن» in S1), can be told only by a message from a server.
   - «آية سألتَ عنها», H1e's notification of a role given, and «إعلانات البيت» each need a message from a server too. No document says what an «إعلانات البيت» notification is, or who sends one (O8 sets a line on ذِكر, not a notification).
   - ADR 0036: push messages "are decided when the server moves to real hosting"; the plan puts notifications in stage 6 and push in stage 7. Since then Firebase's messaging came into the Android app for the update's word (ADR 0049), by topic and with no account.
   - *Proposed:* in stage 5 «ذكّرني» is the phone's alarm at the scheduled moment (ADR 0045), so nothing of it is kept with us and A9's row loses «وتذكيراتك»; the three switches of A3 are built with the notifications they switch, in stage 6; nothing in stage 5 needs a push.

6. **The account number.** "Eight digits" (ADR 0041), "the person can read and send". No document says how it is made. A number given in order would tell anyone how many accounts there are and who came first. *Proposed:* drawn at random, never reused, never beginning with zero, checked for being free when it is made. *Taken as proposed with version 4: eight digits, the first not a zero, is a rule of `:core:live`; the stand-in draws it at random from a seed and never gives one twice. How the service draws it is version 6's.*

7. **Deleting an account.** «احذف حسابي» stands on A3 and on A9. No frame draws its question, and no document says what is deleted and when: the questions, the blocked list, the lines of the record of changes that name the person (O5 says "nobody can edit it"), a message to «رأيك» sent while signed in, the seat in a live that is running. Nor what happens when the last owner, or the top owner, asks for it (ADR 0040 suggests "the last owner can never be removed"). As far as I know both stores ask that an account made in an app can be deleted in it (not checked). *Proposed:* everything kept under the account is deleted at once; the record keeps its line with «حساب محذوف» in place of the name; an owner must give up ownership on the server first. *Taken in part with version 4, as proposed: an owner's account is not deleted from the app (a rule of `:core:live`); in the stand-in everything kept under an account goes at once and the record keeps its line without the name. The question it asks, a message to «رأيك» and أسئلتي are still open.*

8. ~~**خروج.** No document says whether it asks first, or what stays on the phone. The shelf, the notes and the city are on the phone only and are not the account's (A9), so they stay. Not said: the blocked list and أسئلتي as the phone last had them, a live being listened to, and what the phone does about an account another person then signs into. *Proposed:* it asks nothing; what came from the service is forgotten by the phone; a live being heard goes on as a visitor's listening. *Taken in part with version 4, as proposed: the seam promises that signing out forgets what came from the service and that a live being heard goes on as a visitor's listening ([realtime.md](realtime.md)). Whether it asks first is still the screen's.*~~ Settled with version 5 (26 December 2026; [screens/account.md](screens/account.md), "An account"): it asks first, by the ruling that came with that version and against the proposal here; the question says what stays on the phone; the person stays on حسابي, a visitor again. What the phone forgets and a live being heard are the seam's, as taken with version 4.

9. ~~**One account on two phones, and twice in a live.** No document says whether one account may be signed in on two phones (the brief's reciter has a phone and, later, a desktop), whether it counts as one listener or two, or which phone holds a seat on the stage. [testing/live.md](../testing/live.md) tests "an expired or borrowed pass", which needs an answer. *Proposed:* any number of phones; one seat on the stage, on the phone that accepted it; counted once.~~ Settled for the rules with version 1, as proposed: any number of phones; the seat is on the phone the request came from, which is where the microphone is allowed; a person is counted once ([live-rules.md](live-rules.md)). A pass that is expired or borrowed is the service's to refuse, in version 6.

10. **A visitor in a live.** «استمع» "needs no account" and the person "counts as a listener" (answers, "Also decided"); H1c's caption says listening works without an account. So the service lets in, and counts, a person it does not know. No document says what a visitor's phone shows the service to be let in, whether a visitor may open the live's screen and read the chat (L4e's caption implies it: a visitor meets A4 from «بلّغ»), or what stops one phone from counting as many listeners. *Proposed:* a pass with no identity, good for one live, limited by the address it was asked from; a visitor may open the screen and read, and every control that needs an account opens A4. *Taken in part with version 4, as proposed: a visitor is in a live by a pass of the phone's own, and one who is inside is sent the chat (`seenBy`, [live-rules.md](live-rules.md)). What the pass is and what limits it are version 6's.*

11. **Words that follow a person's gender.** *Ruled, 26 December 2026:* no line follows a person's gender and no name is put into a case; the lines are in `design-requests.md`, "Three sets of words rewritten".  The board writes «عضوة منذ», «مشرفة», «صرتَ مشرفًا», «لم تعودي مشرفة», «أوقف كتابتها», «أخرجها», «ميكروفونها مفتوح», «أبا يوسف» and «أبي يوسف». Sign-in gives no gender, the app asks for none, and no document says how a sentence is chosen. A chosen picture's group must not be read as an answer. *Proposed:* a question for the designer; meanwhile each line is written so that it holds for anyone («عضو منذ», «لك الآن دور المشرف», «أُوقفت كتابة سارة»), and a name is never put into a grammatical case.

12. **What a name may be, and reporting a person.** The name is "2 to 30 characters" and "need not be unique" (answers, round 2). Not said: whether it may be «القارئ», «مشرف» or «البيت», hold a link, or be only marks; and where a report of a person goes. The answers file gives L3c a «بلّغ» for a person, and M7 lists reported messages only. *Proposed:* letters, spaces and the common marks of a name, no role's word alone, checked by the shared rules on the phone and on the service; a person's reports reach the moderators' list as a row with no message.
    In part with version 1: a report of a person is in the rules as proposed, a row with no message that hides nothing. What a name may be is not built.

13. ~~**The pictures.**~~ Settled with version 3 (26 December 2026; [screens/account.md](screens/account.md), "A person, as drawn").
    - ~~With eyes or without is the owner's (the brief's open question 1): "Until then, build the set without."~~ Ruled by the owner, 26 December 2026: without eyes or mouths, as drawn.
    - ~~Sizes: A1d's caption says 28, 40 and 52, and A1c's says "they read as people at 28 dp". The answers file corrected this in round 3 ("this line said 28 for the chat"): 32 in the chat and for the others on the stage, 40 for who is speaking, in lists and on the main page, 52 in حسابي and on a person's page, 56 in the picker. `tokens.json` agrees with the answers. The captions are stale; the answers and the tokens are followed.~~ Built so.
    - ~~How 72 SVG files become drawings in the app is not said. They are two sets, one a theme, in fixed colours, while the tokens name the six tones. Not checked: whether Compose resources draw SVG on Android. *Proposed:* one set, drawn in the six tokens, with a test that holds the app's shapes to the design's files.~~ Built as proposed, and one step further: the app keeps no copy to hold. The build reads the design's 72 files, refuses two sets that are not one drawing or a colour that is none of the six tones, and gives the app one set of shapes that it draws in the six tokens.
    - **Settled by engineering with it,** each written under "Decided, not asked" in [design-requests.md](../design-requests.md): the account keeps a picture's number, as ADR 0054 says, where the design's answers say its id, and a number never changes its picture; the letter is the name's first letter; «حرف اسمك» has no mark when it is the choice, as A1c draws it; nothing is drawn on a circle for the reciter or for a raised hand, since no frame draws anything; the head's chip goes under its words from 150%; a tag goes under a name too long to leave it room.

14. **«أسئلتي».** The service keeps each question with its account, so that A2 can list it and "the reciter showing an ayah you asked about" can be told. Promise 4 of [testing/live.md](../testing/live.md) is that "a question shows no name": no answer of the service carries who asked. No document says how long a question is kept, whether a person can delete one from A2, or whether the owners, who can read the service's data, are among those who must not see who asked. *Proposed:* kept until the person deletes the account; the service's own tools show counts only.

15. **«رأيك».** It "works signed out" and is read by "moderators and the owner". No document says where a message is kept (the service is the only place the panel A6 can read from), for how long, whether one sent by a signed-in person is tied to the account, or who may read the «كيف نرد عليك» line, which may be a phone number. A9 does not list it. *Proposed:* kept on the service with no account beside it; the way to reply is shown to owners only; a row for it joins A9.

16. **Age.** The pictures have a group «صغار»; ADR 0039 says "The app has no age limit, and both stores have stricter rules where children are among the users". With accounts, a chat and voices, that is a larger question than it was for usage counts. No document answers it. It is the lawyer's (the part after this one).

**Roles and the owner's page**

17. **How the first owners are named.** "Owners are named on the server only" (ADR 0041), and the plan asks the owner for "the accounts of the other owners" before stage 5. No document says in what form: a sign-in email is known before a person's first sign-in, an account number only after it. *Proposed:* a short list of sign-in emails in the service's own settings, outside the repository, the first of them the top owner; a person on it becomes an owner at the first sign-in.

18. ~~**A role taken in the middle of a live.** "A change takes effect at once, also in the middle of a live" (ADR 0040); O4b gives the moderator's case. No document says what happens to a live whose reciter loses the role while reciting, or to a seat on the stage held by a moderator who becomes a member. *Proposed:* the reciter's case is the rule for a reciter who is away, from its first second; a seat stays a seat.~~ Settled for the rules with version 1, as proposed, and one step further: a reciter whose role was taken does not become that live's reciter again if the role returns, so that nobody becomes a reciter in the middle of a live ([live-rules.md](live-rules.md)).

19. **The record of changes.** O5 keeps "who did it, to whom, what, and when". Not said: for how long, and whether it also keeps what is not a role or an opened part (a subject renamed, the announcement changed, an owner removed).

20. **What a moderator sees of a person.** ADR 0041's table gives a «مشرف» "the name people see" and nothing more. M5 shows a request's «عضوة منذ ٨ أشهر» and «جديدة» to moderators. How long a person has been a member is not in the table. *Proposed:* it is shown, as drawn, and A9 says so.

21. **A role learned while the app is closed.** H1e: one line "the next time they open the app, and a notification if they allow notifications". The line can be asked for when the app opens. The notification needs a message from a server (point 5).

22. ~~**The role on the phone.** "The service decides ... The app asks, and shows or hides" (ADR 0040). Three things hang on the phone knowing a role when it cannot ask: the row O1, the tools inside a live, and the rule that a person who holds a role is never counted (ADR 0039; `Analytics.setHoldsRole`, which nothing calls today). No document says whether the last answer is kept, as it is for an opened part ("Offline, the app keeps the last answer it had"). If it is not, an owner's phone with no connection is counted. *Proposed:* the last answer is kept beside the usage switch's own kept "off"; either saying "holds a role" stops the counting.~~ Settled with version 4, as proposed: `RoleHeld` (`:core:domain`) follows the session; the last answer is kept beside the switch, apart from the person's database, and the counting starts from it, so a person who holds a role is not counted with no connection or after a restart; a role lost starts it again only once that is kept and only with the switch on ([realtime.md](realtime.md)). The row O1 and the tools inside a live read the same session when their screens are built.

23. **What a phone sent before its person held a role.** Turning the switch off "asks for what that phone sent before to be deleted" (ADR 0039). No document says whether being given a role does the same. The reason for the rule ("their events would point at a person") speaks of events sent while holding it.

24. **Two of the three parts that can be opened are not in the app.** O6, O4 and H1d draw «دراسة», ضِياء and فُرقان. On 25 December 2026 the owner took ضِياء and فُرقان off the main page: "the two are not in the app; whether and where they return is his to say" (ADR 0036, amended). The tracking plan's v3.11 keeps `open_diyaa` and `open_furqan`, set to `no`. *Proposed:* O6 lists the parts the app has, which is «دراسة» alone, from data; H1d is not built. *Taken in part with version 4, as proposed: a part is data (`PartId`), and the stand-in lists «دراسة» alone. The `open_` properties are unchanged.*

25. **O8.** "The owner adds a station or turns one off. What a station plays comes from the server" (answers, round 2). ADR 0052 decided since: "A station is a release, for now. A second reciter needs his timings studied as the first one's were; when there is one, his table joins the app. Stations added without a release wait for the owner's page (O8) and a service." The page and the service are this stage's; the study of a reciter's timings is not something «أضف» can do, so what the button adds is still not said (the map of stage 4, point 18). The announcement line is shown "at the top of ذِكر", which no W2 frame draws. *Proposed:* the stations' group shows the one station and no «أضف» until a second reciter's table exists; the line is drawn under ذِكر's top bar as `SystemLine`, logged in `design-requests.md`.

26. **O7.** The frame draws a mark in the top bar and two marks on each row, and the caption names four acts (add, rename, reorder, remove) without saying which mark is which. The four starting subjects are the board's placeholders, among them «تأويل» («المراد بالآية»). `CLAUDE.md`: "The Quran is the only source. No hadith, tafsir, or people cited as authorities." A subject is the owner's data and an answer is a voice that is not kept; no document says how that rule meets what is asked and said in a break. W2b's example data also has a live named «أسئلة حول آيات الصيام» «مع الشيخ أحمد», while S1 can only start a recitation of a portion. The first is the owner's to say; the second I take as example data.

**The service and the voice**

27. **What the service is.** ADR 0036: "one small service of ours on the same MacBook". `modules.md` gives `:server` the dependencies `:core:live` and `:core:model`, so it is Kotlin on the JVM, running the same rules. Today every `core` module is built for Android and the iPhone only (`build-logic`, `albayt.kmp.library`: `iosArm64`, `iosSimulatorArm64`, `android`); the two it needs must gain a JVM target. No document says what it stores its accounts in, how that file is backed up, or how it is started. The plan's decisions table says "two ADRs to come (stage 5)" while its stage 5 says each of three trials ends in an ADR. *Proposed:* Ktor, whose client is already in the build at a pinned version, over one SQLite file through SQLDelight, which the app also uses; three ADRs (tracking, the voice server, the service). *Decided since, by [ADR 0054](../adr/0054-accounts-roles-and-live-reminders-on-firebase.md): accounts, roles and the schedule are in Firebase, with functions that are the ones believed, so the proposal here (Ktor over SQLite) is not taken. The seam built with version 4 names neither: nothing in its types is Firebase's, and nothing assumes a service of our own ([realtime.md](realtime.md)). `:core:live` is built for the JVM; `:core:realtime` is the phone's and is not.*

28. **How the live's state travels.** The brief, 7.12: the voice server's "data messages can carry the shared state, or a small separate service on the same Mac can". [testing/live.md](../testing/live.md): "The service decides. An app only asks. The voice server lets a person speak only when the service says so." Not decided. ذِكر's page needs the live's state without entering the voice (the card, the count, H1b), and W2d needs the ayah without the wheel. *Proposed:* the service holds the state and sends it over its own connection; the voice server carries sound alone and takes its leave to speak from the service. The second trial measures both ways. *Taken as proposed for the seam's shape, with version 4: the live's state comes from the service (`Lives`, and the cards of `Schedule` for ذِكر's page), and the voice is given a pass and nothing else (`VoiceDoor`). The second trial still measures both ways; if the state must travel otherwise, that changes behind the seam.*

29. ~~**Who can reach a MacBook.** "Test phones are on the same Wi-Fi as the MacBook. Testers outside that network need a tunnel or a hosted server; that is a later step" (brief, 7.12). The app is handed out as a file to people who are not on that Wi-Fi, and "the live server's address and keys come from build settings" (`CLAUDE.md`). No document says what a handed-out version does about accounts and the live while the server is a laptop: nothing in the design is a "closed" state for حسابي or for the live's part. *Proposed:* a build with no server's address is the app as it is today, a visitor's, with nothing under ذِكر's cards; the builds for a rehearsal carry the address. Not checked: whether Android and the iPhone let a release build talk to a plain address on a local network.~~ Settled with version 4, as proposed: a build with no service is bound to nothing (`NoService`, the default among the app's own modules): signed out with no way in offered, no schedule, out of every live. `AppModulesTest` holds the published app to it ([realtime.md](realtime.md)). Since ADR 0054 the accounts are not on the MacBook; the voice server's reach is still the second trial's.

30. **The iPhone.** The plan: "a stage is done on both". `modules.md` puts "the Swift side of the voice library" in `iosApp`. Nothing there today but the app's two files; no background mode (the map of stage 4, point 29), no microphone sentence, no sign-in. Not checked: whether Tilawa runs on the iPhone (the brief's open question 4), and how a Swift voice library is driven from shared code.

31. **A service that does not answer.** E3 is the phone with no connection: «لا نعرف مواعيد البث دون اتصال». A phone that is connected while the MacBook sleeps is another case. `errors.md` has its line, «الخدمة لا تستجيب الآن ، حاول بعد قليل.» (ours, logged), and no frame of حسابي or ذِكر draws it. With a laptop as the server it will be the common case. *Taken in part with version 4: it is the cause `service`, typed, in every answer of the seam and in the schedule's state, told apart from no connection and never guessed; the stand-in can be told to fail with it. Where its line stands on حسابي and ذِكر is still their pages'.*

32. **The live's sound.** ADR 0038: "The radio, the recitation and a live never play together. One dock, one notification and one lock-screen control show whichever plays." `OneSound` seats a sound and stops the others, and both players today share one `AudioEngine` and one Media3 session over one ExoPlayer (`PlaybackService`). A live's sound comes from the voice library, not from that engine or that player. No document says how L7's control («اكتم الصوت», «غادر») is shown by a session built around a player, what Android service a speaker's open microphone runs under (the manifest declares `mediaPlayback` only), or what a headset's button does in a live. Not checked against Media3's or Android's documentation. The radio's switch «أوقفها عند بدء البث» (the map of stage 4, point 19) meets this: a live cannot play with the radio whatever the switch says.

33. **The live's dock, and opening without a gap.** W2e: "the dock at the bottom of every other screen shows the live". ADR 0051, later: "The dock shows in the sound's own place and on the main page, and nowhere else", "The radio and the live will follow the same rule with their stages: ذِكر's pages and the main page", and "A page that holds the sound's own control shows no dock". So the caption is the older word and the ADR holds: the live's dock shows on the main page and on the radio's own page, and not on ذِكر (whose card has «أوقف») or on the live's own screen; `dockShowsOn` gains a line for every page, and `Sound` a third value. And «افتح البث» opens the live "without a gap in the sound", so listening from the card and being inside are one connection with two faces: that is a demand on the interface to the server, to be held by a test.

34. ~~**Who is a listener.** «١٬٤٢٠ يستمعون» is on every frame; the rule for a reciter who is away ends a live "as soon as fewer than 3 listeners remain". No document says whether the people on the stage, the moderators and the reciter are among the listeners, or how a phone that lost its connection is counted and for how long. The number that ends a live must be defined to be tested.~~ Settled for the rules with version 1, with the rules' own proposal: a listener is every person in the live other than its reciter, inside or from the card, signed in or not, on the stage or not, once whatever their phones; and a person whose phone lost its connection is counted for the thirty seconds it keeps trying ([live-rules.md](live-rules.md)).

35. ~~**Rules or settings.** The designs give numbers: nine on the stage; ten seconds, ten minutes and three listeners for a reciter who is away; 300 characters and a counter from 250; three reports; one nudge in ten seconds; five seconds of «تراجع»; twenty seconds before the wheel returns; ten and thirty seconds of trying to connect; two hours of chat after a live; two to six subjects. ADR 0038 makes only "the numbers that end an unattended live" settings on the service. *Proposed:* all of them are fields of one value in `:core:live` with the designs' numbers as its start, so a test can change any of them; the service may change the three ADR 0038 names.~~ Settled with version 1: `LiveNumbers`, with three numbers no design gives (ten minutes before the hour, an hour for a live nobody began, a week before asking to recite again; [live-rules.md](live-rules.md), "The numbers").

36. ~~**Time in the rules.** [testing/live.md](../testing/live.md): the rules are "one piece of shared code, with no network in it", tested "for every sequence of events". Several rules are about time. No document says how time enters code that has no clock. *Proposed:* every event carries the service's time, and the passing of time is itself an event the service raises, so the tests generate it like any other.~~ Settled with version 1: every event carries the service's moment and "time passed" is an event; what time brings is done at its own moment, so the live at a moment does not depend on how often the service said so ([live-rules.md](live-rules.md)).

**The live's rules, where the documents are silent or disagree**

37. **The chat after a live.** S7 keeps "the chat open for two hours after the live, with the moderators"; L5 shows «المحادثة ما زالت مفتوحة» with «ادخل». `CLAUDE.md` says "chat text is deleted when a live ends", and [testing/live.md](../testing/live.md) adds "(and after its two hours, if kept)". No frame draws what «ادخل» opens, and no document says who holds the chat's switch then, whether reports and the three moderator acts work, or whether a moderator can close it early. *Proposed:* L4a without the stage and with no sound; moderators hold the switch; everything is deleted at the two hours or when the last moderator closes it.
    In part with version 1: the rules take the proposal (no stage, no sound, gone at two hours) and say who holds the switch: the reciter and the moderators, and the chat closes when none of them is in it. What «ادخل» opens is still not drawn.

38. **What a message is.** L4ar gives a size for "a word quoted inside a chat message", in the printed shape, and the board draws a message with a word of the Quran inside it (`COPY.md` leaves the word out: «ما معنى … في الآية ١٥١؟»). A message is typed, and a typed word cannot be known to be the Quran's; drawn in the page's font it would look as if it were. No document says how a word of an ayah gets into a message. Also not said: how much of the chat a person who joins late sees, whether a blocked person's messages are held back by the service or hidden by the phone, and what the flood guard's number is ("far above normal use", «تمهّل قليلًا»). *Proposed:* a message is plain text in the app's own font, and nothing in it is drawn as a verse; a word chosen from the fixed ayah by a tap is a later question for the designer. A late joiner sees the messages since the chat was last opened.

39. **L3c: look, or act.** Its caption: "Listeners only look. Moderators and the reciter can act on a person from here (M5)." The answers file (point 12) and L4e's caption: a tap on a person there "offers «بلّغ» and «احجب»", and for an owner or a «مشرف أول» it "opens the same person's page". ADR 0038: on behaviour the answers file wins. What a report of a person does is point 12.

40. **Blocking.** "The person who blocks no longer sees that person's messages, in this live and later ones." Not said: whether a moderator or the reciter can be blocked, whether the blocked person's voice and place on the stage are still shown (the voice cannot be taken out of one listener's sound, as far as I know), and whether the blocked person can tell. "Nobody is shown who reported or who blocked" ([testing/live.md](../testing/live.md)) answers the last.

41. **A removed person.** "They cannot rejoin this live: its card says «لا يمكنك دخول هذا البث» and the button is off until it ends" (L6d's caption). The card has two buttons, «استمع» and «انضم للبث»; "the button" is one. A removed member who signs out is a visitor, whom nothing tells apart from any other. *Proposed:* both buttons are off for the account; listening as a visitor is not prevented, since a visitor can do nothing but listen.

42. **A scheduled live.** «ذكّرني» reminds "before it starts" (X1) with no number. A reminder kept on the phone (point 5) does not hear of a live that was moved or cancelled, and «كل مرة» on a repeating live needs the phone to know times that do not exist yet. No frame lets a reciter change or cancel a scheduled live. *Proposed:* ten minutes before; the phone asks for the schedule when ذِكر opens and when a reminder is about to be shown, and drops one whose live is gone.
    In part with version 1: "ten minutes before" is a number of the rules, and those who asked are told again when the live really begins (ADR 0054). A live nobody began ends an hour after its hour, so that one that repeats goes on (the rules' own proposal). Changing or cancelling a scheduled live is still not said.

43. **"Today's hizb".** S1: "a hizb (the default, already set to today's hizb)" and «هذا حزب اليوم في ورد البيت». That is the daily reading, which is later and not final: "Do not build these screens and do not store reading progress" (brief, section 0). The answers file gives a repeat its own rule: "the hizb after the last one recited". *Proposed:* the default is the hizb after the last one this reciter's lives recited, the first hizb when there is none, and the line about «ورد البيت» is not shown.
    In part with version 1: the rules give a repeating live's next time the hizb after the last one recited, the first when there is none and after the sixtieth. The line about «ورد البيت» is the screen's.

44. **ذِكر with nothing scheduled.** No frame draws it (W2b always has a next live). `screens/dhikr.md` says so and leaves the place empty. With the live built, the place must say something.

**Verse tracking**

45. **Where it listens.** The brief, 7.10: "once per live, on the reciter's device". ADR 0036 and [testing/verse-tracking.md](../testing/verse-tracking.md): the reciter's device or the server, chosen by the trial "with numbers". The board says both: S2 has «جاهز. الملف منزّل (٣٣ م.ب ، مرة واحدة)», and M3 has «يسمع من صوت البث ، جاهز». If it listens on the server, S2b and S2c are not built and S2's second row has other words.

46. **The library.** From [testing/verse-tracking.md](../testing/verse-tracking.md): it "sends usage counts unless told not to, and downloads its model (about 33 MB) from its authors' site on first use", and its phone libraries are "marked experimental and not yet measured on phones". `CLAUDE.md`: "Never add an SDK that sends data without an ADR". Its words are "those of the Tanzil Uthmani text"; whether they are ours word for word is layer 1's proof. It is not in `THIRD_PARTY.md` yet. All of this is the first trial's.

47. **Tracking by hand.** The plan builds the listener "with tracking moved by hand" first, and the live ships that way until the automatic mode meets its bars. By hand there is no word: the wheel's three states of a word, M2's "the word being recited" and S3's marked word have nothing to follow. No frame draws the wheel, its head or the nudge without a word. Nor is it said who moves the place in a live with no moderator: the reciter's only act is a tap on an ayah and then «أنا هنا» (S3b), two taps an ayah while he recites. *Proposed, until the designer answers:* the recited ayah is drawn whole in the text's colour with no word marked; the head says «يتبع القارئ»; a nudge is at the ayah; and for the reciter, in this mode, a tap on an ayah moves the place at once.

48. **The wheel's own bar.** "A bar is a number" ([testing/README.md](../testing/README.md)). The live has bars for the state ("9 in 10 listeners within one second") and for the mark against the sound (verse tracking, layer 5). None for the wheel: how soon after the place arrives it has moved, and that it draws a verse it has not shown before (another page's font) without a blank. *Proposed:* the page fonts of the live's portion are readied when the live is entered; the wheel has moved within 100 ms of the place arriving, measured on the mid-range phone.

**The reciter's page, and the rest**

49. **The Mushaf page inside a live.** S3 is "the whole page, as printed". The page is the design system's (`PrintedPage`), but what makes it a reader (the fonts' download, the turn of a page, arriving at an ayah) is `:feature:mushaf`'s, and a feature may not depend on another (`modules.md`). Any change to the page's drawing also meets the whole-Mushaf page check.

50. **The screen.** No document says whether the screen stays awake in a live, for the reciter or for a listener. `core/platform` can keep it awake (the reader's setting).

51. **Three small things on S3 to S7.** S7 opens "from ⋯ or by holding the play button": the top bar of S3 and S4 draws two chips and no ⋯, and an act that exists only as a hold was removed everywhere (answers, point 11). The three places of the break are reached by "a swipe left or right" too, on a page that itself turns by a swipe. And the clock in the top bar («٠٠:١٢:٤٠») is the live's time or the state's; not said.

52. **The tracking plan.** It has the listener's events and the names `live`, `live_people`, `live_ended`, `account`, `my_questions`, `sign_in`, `feedback`, `rules`, `blocked`. It has no name for A1c (the pictures) or A4b, no `part` of `problem` for the live or for an account, and no `reason` of `live_leave` for a live that another sound stopped. `sign_in_prompt` has `account` for the main page's «دخول». "The screens only a moderator, a reciter or an owner sees have no `screen_name`", while `screenName` (`app/shared/.../UsageCounts.kt`) gives every key a name and a key without one does not compile: the function needs a way to say "none" that cannot be reached by forgetting. Every change to the plan is the analysis agent's to review, and no event is added that the plan does not list. *Taken in part with version 5 (tracking plan v3.15, not yet read by the analysis agent): A1c is `picture`; A4b is a sheet over حسابي and has no name, like the «عدّل» sheet; حسابي under the sheet of the sign-in is `sign_in`. The `part` of `problem`, the `reason` of `live_leave` and the way to say "none" are still open.*

53. **Where this stage ends.** The stage's exit includes rehearsals that "start on time from a reminder", and the plan puts notifications in stage 6 and push messages in stage 7. With point 5's proposal the reminder of a rehearsal is the phone's alarm. If that is not taken, a part of stage 6 is needed inside stage 5.

## What is the owner's to decide or do, and what can start without him

### His decisions

> **Answered on 26 December 2026** ([ADR 0054](../adr/0054-accounts-roles-and-live-reminders-on-firebase.md)). 1: Google and Apple through Firebase, engineering's choice on his leave. 2: accounts and roles in Firebase, which changes what is said below about the MacBook and makes the third trial "accounts and roles on Firebase". 3: the voice server on his Mac. 4: himself, alone; his sign-in email is on the server's list only. 5: yes. 6: engineering writes the privacy review; it does not replace a lawyer's reading before the stores. 7: yes. 8: rewrite them ("Fix those. Yes rewrite"): `design-requests.md`, "Three sets of words rewritten". 9: pushed reminders, not the phone's alarm. Also the same day: an owner can recite ("Owner can"). New the same day: a person can ask to become a reciter, with a full request, a conversation with whoever answers it, and a private room to be heard in; no frame draws it (ADR 0054). It is a version of its own, after versions 5 and 8.

Nine, written so that several can be answered at once. Each says what the documents already hold, what engineering recommends, and what waits for the answer. The work listed under "What can start now" waits for none of them.

**1. How a person signs in.**
- *The documents:* Google and Apple, and nothing else: no password of ours, no phone number (brief, section 8; A4).
- *Recommended:* yes to both and to nothing else. Google is built first, on Android, where the handed-out app is; Apple comes with the iPhone app.
- *From him:* a yes to making the sign-in's client in the Google project he already holds (`quran-community-380a5`); as far as I know it asks for the app's name, an email of his and a page that says what is kept (not checked). If the third trial shows that Apple's sign-in needs the paid developer account or an address of ours, then that account and the domain now, not "before stage 7" (open point 3).
- *Waits for it:* the real sign-in sheet (A4). Everything behind it is built against a stand-in meanwhile.

**2. Where accounts and roles live, and what that costs.**
- *The documents:* our own small service, on his MacBook for now (ADR 0036, ADR 0040); Firebase was refused for roles; "no cloud bill while the live is being built".
- *What it costs, in plain words:* no money. But an account can be made or read only while the MacBook is awake and reachable. And the names and sign-in emails of real people will sit in a file on his laptop: its disk should be encrypted and the file backed up somewhere safe, and he is the one who holds that data. Moving it to real hosting is stage 7.
- *The other way,* for comparison: Google's own sign-in and database in the Firebase project. Always on, and free at this size as far as I know (not checked). It reverses two accepted ADRs, puts every account with Google, and the iPhone app has no Firebase at all yet.
- *Recommended:* stay with the ADRs. The third trial shows it working before anything is built on it.
- *Waits for it:* the service; the real sign-in; the owner's page for real.

**3. Where the voice server runs, and who can reach it.**
- *The documents:* the MacBook, with test phones on the same Wi-Fi; "testers outside that network need a tunnel or a hosted server; that is a later step" (brief, 7.12); "a laptop serves tens of listeners" (ADR 0036). The plan asks him, before stage 5, for "a mid-range Android phone and an iPhone".
- *What the trials need:* the MacBook awake, on a Wi-Fi that lets its devices see each other (some guest networks do not); the two phones; a headset; and him for about an hour, to speak into one phone and listen on the other.
- *The question:* will the first rehearsals have people outside that Wi-Fi? If yes, something must be rented or opened to the internet, which is a cost and a new decision.
- *Recommended:* the MacBook and one Wi-Fi through the trials and a first rehearsal with people in one place. Decide the rest when a rehearsal with people elsewhere is wanted. Until then the versions that are handed out carry no server's address, so friends see no change in حسابي or in ذِكر (open point 29).
- *Waits for it:* nothing that can be built; only who can try it.

**4. The first owners.**
- *The documents:* more than one owner; they are named on the server only; the first cannot be removed (ADR 0040, ADR 0041). The plan asks for "the accounts of the other owners".
- *From him:* how many, who, and for each the email they will sign in with; and which email is his own, as the first.
- *Recommended:* himself alone to begin, or one more person he would trust with every account's name and email, since an owner sees them all. A «مشرف أول» is enough for the daily work of naming reciters and moderators, and sees no email.
- *Waits for it:* the first role anyone is given.

**5. What other people see of a person.**
- *The documents:* everyone sees the name the person chose, their picture or letter, and a role's tag. No page of a person is drawn for others: a tap on someone in a live offers «بلّغ» and «احجب». Moderators also see how long someone has been a member (M5). A «مشرف أول» also sees the full name; owners also see the email. The account number is shown to the person, to give to an owner.
- *Recommended:* exactly that and nothing more, with «ما نحفظه عنك» saying all of it (open points 4 and 20). And the pictures without eyes, as drawn: the designer's reason is that they "stay calm in a list", and the set with eyes is ready if he prefers it.
- *Waits for it:* nothing; the words of one page.

**6. What a lawyer reads, and when.** None of this is legal advice.
- *The documents:* "Before the first store upload the owner has a lawyer read" the risks of ADR 0039 (the plan, stage 7). That section is about usage counts.
- *What stage 5 adds to read:* names and sign-in emails are kept, and owners can read them; a person's questions about ayahs are kept with their account, in an app whose use already says something about religion (ADR 0039's own words); people's voices are sent live to strangers, and not recorded; a chat, which is deleted, with reports and blocks; children, in an app with no age limit and a group of pictures named «صغار»; all of it on a personal laptop, which may be in another country than the person; how an account is deleted; and whether the words of the sign-in sheet and of «ما نحفظه عنك» are enough (open points 4, 7, 14, 15, 16).
- *Recommended:* the lawyer reads it before the first person who is neither an owner nor a tester he named signs in, which is the first rehearsal with invited people, and not only before the stores. Until then sign-in is for people he names, told in words what is kept.
- *Waits for it:* no building; the first rehearsal with people from outside.

**7. A reciter for the tracking trial, and people for the rehearsals.**
- *The documents:* "reciters willing to record a hizb each for the tracking tests" (the plan's owner actions); "Set C needs each reciter's consent. The recordings stay on the owner's machine, outside the repository, and are never uploaded" ([testing/verse-tracking.md](../testing/verse-tracking.md)). The stage ends with rehearsals: "a real reciter, a moderator and listeners on real phones".
- *Recommended:* the first trial begins with the radio's reciter, whose ayah times are already checked; one reciter of ours, recording a hizb on his own phone, joins when found.
- *Waits for it:* the second half of the first trial; later, the rehearsals.

**8. Three places where the app's words must change to stay true.**
- The sign-in sheet says «نحفظ اسمك وأسئلتك فقط» and more than that is kept (open point 4).
- «ما نحفظه عنك» says reminders are kept with us, and they are kept on the phone (open point 5).
- Many lines are written for a woman or for a man, and the app does not know which (open point 11).
- *Recommended:* the lines are corrected as proposed in those points and logged in `design-requests.md`; he confirms the Arabic.
- *Waits for it:* the versions that show those lines.

**9. Reminders of a live in this stage.**
- *The documents:* the phone's own alarm serves «ذكّرني» (ADR 0045); messages pushed from a server are decided with real hosting (ADR 0036) and built in stages 6 and 7.
- *What it means for a person:* in stage 5 a reminder comes shortly before the hour a live was scheduled for (open point 42). Nothing tells them that a live began early, late or with no schedule, that the reciter showed their ayah, or that they were given a role, until they open the app.
- *Recommended:* yes to that for stage 5 (open points 5 and 53).
- *Waits for it:* «ذكّرني»; the words of A3's switches.

### What can start now, with no answer from him and no server

The plan's own order allows it: "the live's rules as shared code ... tested without a server" is its second step, and the brief asks that "everything that talks to the server" stay "behind one interface ... so the server can be swapped". A stand-in behind that interface is the first thing swapped in.

| What | Why it needs nothing | Where |
|---|---|---|
| The live's rules: the state, the events, who may do what in each state, the roles and who gives them | Pure Kotlin, no network (`modules.md`). The rules are written in the brief (7.1 to 7.8, 7.11), the answers (points 11 to 17) and [testing/live.md](../testing/live.md), layer 1. Where they are silent (open points 9, 18, 34 to 36) the code takes the proposal and says so | `:core:live`, new |
| The tracking rules, by hand first | "Pure code with no clock, no audio and no network" ([testing/verse-tracking.md](../testing/verse-tracking.md), layer 2). The engine's events are an input | `:core:tracking`, new |
| A person's circle, the 36 pictures, the picker, the role's tag, the account's head | The files and the tokens are in the design. With or without eyes changes the files, not the code | `core:designsystem` |
| The microphone's permission and its sheet (X2) | The phone's own; X1's sheet is its pattern | `core:platform`, `core:designsystem` |
| The interface to the server, and a stand-in behind it that keeps accounts, roles, a schedule and one scripted live in memory, running the real rules | It is the seam the brief asks for. The stand-in is bound in tests and in a developer's build only | `:core:realtime`, new; `core:domain`. **Built** (version 4) |
| حسابي as a signed-in person has it: A1, A1b, the «عدّل» sheet, A1c, A4b, A2 and E4, A7, A9's missing groups, «المحجوبون», A5 | Each is a screen over the interface. Their words are the board's | `feature:account` |
| The owner's page as screens: O1 to O7 | The rules of roles are in `:core:live`; the stand-in answers | `feature:account` |
| ذِكر's lower part (W2, W2b, W2c, E3), the main page's row on air (H1b), and the listener's first screens over the scripted live | The wheel moved by hand needs no sound to be drawn, tested and pictured | `feature:dhikr`, `feature:home`, `:feature:live`, new |
| The documents each of those starts in: a page for the live among the screens' pages; the rows of `errors.md` for sign-in, «رأيك», أسئلتي and «احذف حسابي» ("written when their pages are"); the tracking plan's missing names, through the analysis agent | Documents | `docs/` |

**None of it is handed out before its server exists.** "The app says only what is true of its build" (ADR 0048): a chip that says «دخول» when nothing signs in "would not be true" (`screens/account.md`). So these screens are reached in tests, pictures and a developer's build, and a published version shows them when the service is there to answer (open point 29).

### The three trials

The plan: "three short trials, each ending in a written result in `docs/research/` and an ADR". `docs/research/` holds none of them yet. The lengths below are engineering's estimates of working days, not promises. The second and third can run side by side; the first needs the second's server for its last question.

**Trial 1. Tilawa's tracking**

- **What it must answer.**
  1. Are its words ours? Its reference against our verse data, for all 6,236 ayahs: the count and the letters of the words of each, and every difference listed (layer 1).
  2. How accurate is it on real recitation, against the starting bars of [testing/verse-tracking.md](../testing/verse-tracking.md): the longest wrong stretch, the wrong-ayah time, false jumps, the time to the first place, recovery, following time, the ayah's delay. On a fixed sample of the radio's reciter (some long surahs, the last juz, the refrains), and on one recording made with a phone's microphone.
  3. Does it run in real time on a phone: the owner's, the mid-range Android, and the iPhone, where the brief's open question 4 asks whether it runs at all. "Emulator numbers do not count."
  4. What does it make of the sound as listeners receive it, after the voice server's compression and with packets lost?
  5. What does it send by itself, can that be turned off and shown to be off, where does its model come from, and under what licences are its code, its model and its reference?
- **What it needs.** A Mac. The library at the version the testing page read (2.5.1), with its model and its reference, pinned by checksum. Recorded recitation: the radio's reciter's files, whose ayah times are already checked (ADR 0025); and a hizb by a reciter of ours on his own phone (decision 7). The phones of decision 3. For question 4, the server of trial 2. No account.
  - Not said anywhere: whether fetching Quran Foundation's files to a Mac for a test is within their terms, which the map of stage 4 reads in ADR 0007 as audio that is streamed, or downloaded when the person asks.
- **The owner's presence.** An hour or two with the phones; finding the reciter.
- **How long.** Three days: one for the words and a first scoring tool (`tooling/tracking-check`, which `modules.md` names); one for the phones; one for the sound through the voice server and the writing.
- **What is decided from it.** Where tracking listens, in its ADR, and with it whether S2b and S2c exist and what the app gains in size. Whether the automatic mode is built in this stage or the live ships by hand and tracking follows as its own piece. The first thresholds of the tracking rules. Whether the word-by-word wheel of L3a can be met at all, from the word's delay.

**Trial 2. The voice server on the MacBook**

- **What it must answer.**
  1. Does the candidate (LiveKit, self-hosted; ADR 0036) start on the MacBook with one command and carry one voice to two phones on the Wi-Fi? How late is the sound, and is joining under three seconds ([testing/live.md](../testing/live.md), layer 6)?
  2. Is "only the reciter is heard" held by the server and not by the app: a client made to send sound without leave is refused, and a mute lands within a second (layer 3)?
  3. Nine speakers and simulated listeners, as the plan says. The stage's own bar is 50 listeners for 60 minutes; the trial writes down what the MacBook's processor and memory do on the way there.
  4. Is nothing recorded: are the recording features off in its settings, where a test can read them?
  5. How does shared code drive it on both platforms: the Android library, and the Swift one behind a bridge (`modules.md`)? What does each add to the app: its size, its permissions, anything it sends by itself (`CLAUDE.md`: an SDK that sends data needs an ADR)?
  6. Does the sound go on in the background on both platforms, with the control L7 draws, and does it give way to the radio and the recitation and they to it (open point 32)?
  7. Does the live's state travel in the server's own messages or beside them (open point 28), and what does each do with a message that is late, repeated or lost (layer 4)?
- **What it needs.** The MacBook on a Wi-Fi whose devices can reach each other, and macOS's leave for incoming connections. An Android phone and an iPhone, and a headset. The simulated speakers and listeners run on the Mac. No account: the server's own test keys, in build settings and never in the repository.
- **The owner's presence.** About an hour, to speak and to listen. The rest needs nobody.
- **How long.** Three days: one to stand it up with two phones; one for the rules tried from outside and the load; one for the iPhone's bridge and the writing.
- **What is decided from it.** The voice server, in its ADR, or the next candidate. The shape of the interface in `:core:realtime`. How the state travels. Whether the iPhone moves with Android in this stage or a week behind it. The number of listeners a MacBook was seen to carry. The two-device setup that [testing/README.md](../testing/README.md) says "is built with the live's first trial".

**Trial 3. The small service: accounts and roles**

- **What it must answer.**
  1. A sign-in from its first tap to its end with one provider on Android: the provider's answer checked by the service, an account made with its eight digits, a pass given to the phone, kept, refused when it is old, and taken back (open points 1, 2, 6).
  2. Roles: an owner from the server's own list (open point 17); a role given and taken by an owner; and every refusal ADR 0040's confirmation lists, tried from outside.
  3. The pass into the voice server: to listen only, to speak, and the leave to speak taken away in the middle.
  4. The rules of `:core:live` running inside the service on the JVM, the same code the phone runs (open point 27).
  5. What it stores its accounts in, how that is backed up, and that its log holds no name, no email and no message.
  6. One command that starts it beside the voice server, and what a phone is told while it sleeps (open point 31).
  7. The schedule and a question, as two plain requests, to see the shape of the rest.
- **What it needs.** The MacBook. A sign-in client made in the Google project (decision 1), which is the owner's to make or to allow. One Android phone with a Google account. His own sign-in email, for the list of owners. Apple's side only if its account exists.
- **The owner's presence.** A quarter of an hour in Google's console, and one sign-in.
- **How long.** Four days.
- **What is decided from it.** The service, in its ADR: what it is written in, what it stores in, what a pass is. How sign-in is checked, and whether Apple's waits. Decision 2, confirmed with something that runs, or put back to the owner with what stood in its way.

## 4. A proposed cut into versions

Before any of it, as plain changes with nothing to try:
- **A module joins with its first code** (`ModulesTest` fails on a module that holds none): `:core:live`, `:core:tracking`, `:core:realtime`, `:feature:live`, `:server`. Their rows in `modules.md` are already written. `:core:live` has joined, with version 1, and `:core:realtime` with version 4.
- **`Sound` gains its third value** and `dockShowsOn` a line for every page (open point 33); the compiler asks for both in one change.
- **A page for the live** joins the screens' pages (`docs/specs/screens/`), and each version below writes its section there first.

The rules first, since they need no answer; then what a person is, behind a stand-in; then the service, which needs the owner; then the live, one role at a time; automatic tracking last, and only if it meets its bars. A version here is a piece of work with its tests. What reaches people, and when, follows the working rhythm and open point 29.

**1. The live's rules** (`:core:live`): built, 26 December 2026 ([live-rules.md](live-rules.md))
- Needs first: nothing.
- What it is: the state of the brief's 7.11; the events; for each role in each state, what may be asked and what is refused; the stage of nine; the chat's switch; reports and blocks; the reciter away; questions and their undo; nudges; removal; roles on five levels and who gives them; the list of accounts and who may ask for it. Time is an event (open point 36), and every number is a field (open point 35).
- Replaces: nothing.
- Could break: nothing that exists. `ArchitectureTest` and `ModulesTest` meet a new module.
- Guards (new): layer 1 of [testing/live.md](../testing/live.md), rule by rule: every sequence a small live can produce (a reciter, two moderators, a few members, a visitor), and generated sequences for larger ones. ADR 0040's and 0041's confirmations: no sequence gives a role that was not granted; nobody changes their own; only the top owner removes an owner.

**2. The tracking rules, by hand first** (`:core:tracking`)
- Needs first: nothing for the mode by hand. The thresholds for a far jump come from the first trial.
- What it is: the mode, the range, a person's corrections, and what listeners see for each engine state; in يدوي the engine changes nothing.
- Could break: nothing that exists.
- Guards (new): layer 2 of [testing/verse-tracking.md](../testing/verse-tracking.md): the shown place changes only on a lock or by a person's act; the shown word exists in the shown ayah; events that arrive twice, late or out of order give the same result.

**3. A person's circle and the pictures** (`core:designsystem`): built, 26 December 2026 ([screens/account.md](screens/account.md), "A person, as drawn")
- Needs first: nothing. Decision 5 (eyes) changes files only: ruled without, 26 December 2026.
- What it is: the circle at its sizes with a letter or a picture, the speaker's ring, the 36 pictures in the six tones, the picker's grid, the role's tag, the account's head.
- As built: `PersonCircle` (32, 40, 52; a letter or a picture by its number; speaking, quiet, the microphone's mark; what a screen reader is told), `Tag` and `RoleTag`, `PicturePicker`, `AccountHead`, `PersonRow` (what O3, O3b and M5 share), and `HeadAccount.Initials` with a picture for the main page's head. The pictures are read from `design/v10/brand/avatars` when the app is built (the plugin `albayt.tokens`); the app holds no copy. `mic-off` joined the icons, for the mark; the other four icons of version 9 did not.
- Left for the versions that need them: the stage's strip with its «+٤» and its sound level, and the grid of nine (version 9); M5's two buttons in a row (version 15); the pages that use the pieces (versions 5 and 8).
- Could break: the main page's head, if its circle is redrawn (`HomeHeadTest`, `HomeScreenshots`); `AppIconTest` if a picture is made an icon. *It did not,* but for one rule on purpose: the head's pictures are the same to the pixel at 100% and 130%, and at 200% its letter is now held at 130% so that it stays inside its circle (four pictures). `AppIconTest` gained the pair `mic`, the recitation and an open microphone, as `ICONS.md` lists it.
- Guards (new): pictures of all 36 in both themes; a test that each has its spoken name from `avatars.json` and that the app's shapes are the design's; the picker's cell is a target of 64 with a spoken choice. *As built:* `PersonPictureCodegenTest`, `PersonNumbersTest`, `PersonPicturesTest`, `PersonPiecesTest`, `PicturePickerTest`, and 122 pictures.

**4. The interface to the server, and its stand-in** (`:core:realtime`, `core:domain`): built, 26 December 2026 ([realtime.md](realtime.md))
- Needs first: version 1.
- What it is: the seam, by area (the session, the account, roles and the owner's page, the schedule, the request to become a reciter, a live, the pass into the voice), each a flow of state and requests that answer with a result, the rules' refusal or one of the nine causes; the default binding, which is nothing; the stand-in; and `RoleHeld`, which calls `Analytics.setHoldsRole` with the last answer kept (open point 22). Decided since this was written: the service is Firebase (ADR 0054), and the seam is shaped so that it fits behind without a screen changing.
- Joined `:core:live` with it, so that the stand-in and the service refuse with one reason: what an account's name, picture and number may be; who may delete an account; who may ask what of the owner's page; the three states of a part; what one phone is sent of a live; who is given the pass into its voice.
- Not done, and why: `UserProperty.SignedIn(false)` and the three `open_` properties are still fixed values (`UsageCounts.kt`): what is sent changes with them, so the tracking plan's owner reads that first, and no published build has a session to say otherwise. No use case stands between a screen and the seam but `RoleHeld`: a feature may depend on the seam itself (`modules.md`). The stand-in is bound in tests only; a developer's build binds it with the first screen over it (version 5).
- Guards (new): the seam's contract, 36 promises that any implementation must keep (`RealtimeContract`, in `:core:testing`; the stand-in passes it, and the Firebase implementation will be held to the same list); every state and answer of the default binding, and `AppModulesTest`: the app as published has no session at all; a walk of ten phones over six seeds in which no state flow gives a state the rules do not allow; the stand-in's own (its people, schedule, script, clock, slowness, lost connections); `RoleHeldTest`: a person who holds a role is not counted, also with no connection and after a restart, and a role lost starts the counting again only with the switch on; an architecture rule that no shipped file names the stand-in but the seam's own module.

**5. حسابي, signed in** (A1, A1b, A1c, A4b, the «عدّل» sheet, A7, A9, خروج; H1's head): built, 26 December 2026 ([screens/account.md](screens/account.md), "An account")
- As built: all of the above over the seam and the stand-in, and with them the sheet of the sign-in (A4) as a screen over `Session`, whose real providers stay version 6's; three keys (`SignInKey`, `PictureKey`, `RulesKey`); `NumberedRow` and the icon `shield` in the design system; the stand-in bound in a developer's build by a build setting. A9 gained «عندنا» and the role's line; «لا نحفظه أبدًا» stays the live's, and «احذف حسابي» version 7's. *None of what "Could break" lists broke:* the tests it names were given the session and pass, and the pictures of the pages a published build shows did not change.
- Needs first: versions 3 and 4. Open points 4, 8, 11 and 12 for words; each has a proposal to build on.
- Replaces: `AccountScreen`'s two rows; the head's chip «حسابي» for a signed-in person; A9's second line in الإعدادات.
- Could break: `SettingsViewModelTest`, `WhatWeKeepViewModelTest`, `AccountScreenshots`, `HomeViewModelTest`, `NavigationJourneyTest` (it reaches every built screen), `ScreenViewsTest` (new keys need names; A1c's and A4b's wait on the tracking plan, open point 52).
- Guards: those; new ViewModel tests for every state of each page (signed out, signed in, loading, the service silent); pictures at 320 and 390, three text sizes, both themes; a journey from the head to a chosen picture and a changed name.

**6. The service, and the real sign-in** (A4; `:server`)
- Needs first: trial 3; decisions 1, 2 and 4; its ADR.
- What it is: the service with accounts, roles and the pass; the sheet A4 on Android; the stand-in swapped for the real thing in a build that has the server's address.
- Replaces: nothing a published version shows.
- Could break: the store build's rules (`check…StoreRules`), if a sign-in library asks for something the `play` build may not hold; the dependency check.
- Guards (new): the service's own tests; layer 2 begun, a client that plays each role and sends what it may not; `sign_in_prompt` and `sign_in_result` in `TrackingPlanTest`; a test that searches the built app for the server's secret ([testing/live.md](../testing/live.md), "Privacy checks").

**7. What an account holds** (A2, E4, A5, A6, A6b, «المحجوبون», «احذف حسابي»)
- Needs first: versions 5 and 6. Open points 7, 14 and 15.
- Could break: nothing beyond version 5's list.
- Guards: ViewModel tests; A5 kept and sent later with no connection and after the app is closed; a deleted account leaves nothing on the service but what open point 7 settles, proven from outside.

**8. The owner's page** (O1 to O5 and H1e; then O6, O7, O8)
- Needs first: version 6 for real use; version 4 is enough to build the screens. Open points 17 to 26.
- Could break: `SettingsViewModelTest` (a row on top of الإعدادات); the main page's order of lines (`UnansweredLineJourneyTest`, `UpdateJourneyTest`).
- Guards: the test client asks for the list of accounts as each role and is refused in all but the allowed; a «مشرف أول» never receives an email; access tests for O6 (closed, open for one, open for all, kept offline, closed at the next answer; ADR 0040).

**9. The live's pieces** (`core:designsystem`)
- Needs first: version 3. Open point 47 for the wheel by hand.
- What it is: the strip and the grid of the stage, the wheel, the fixed ayah's card, a message and the composer, the round button's three looks, the bottom row, the tool row, the warning line, the reciter's foot, the live's card, the reciter's strip, the five icons.
- Could break: `AppIconTest`; the verse drawing shared with the search results (`SearchDrawingTest`, `ResultRow`'s pictures), if `PrintedVerse` is changed for the wheel; the whole-Mushaf page check, if `PrintedPage` gains a word's mark or an outline.
- Guards (new): pictures in both themes at 320 and 390 and three text sizes, with Z3, Z4, Z7 and Z8 as named cases; every round button a target of 48; the wheel's ayah is never cut at 200%. The quotes' build-time test holds wherever a verse is shown.

**10. ذِكر's live part and the schedule** (W2, W2b, W2c, E3, X1, H1b, the announcement line)
- Needs first: versions 4 and 9; for real, version 6. Open points 5, 25, 31, 42 and 44.
- Replaces: the empty place under the two cards.
- Could break: `DhikrViewModelTest`, `DhikrScreenTest`, `DhikrScreenshots`, `RadioJourneyTest`, `HomeViewModelTest`; `AndroidRemindersTest` if a reminder's channel is added.
- Guards: those; a time shown in the phone's own zone, across midnight and a change of clocks; a reminder dropped when its live is gone.

**11. Entering and listening** (L6, L3a, L3c, L3d, L3h, L5, L6a, L6b; W2d, W2e, L7)
- Needs first: trial 2 and its ADR; versions 1, 2, 4, 9 and 10. Open points 10, 32 to 34, 47 and 48.
- What it is: the voice behind the interface; the live as the third sound; its dock; its control outside the app; the wheel following a place moved by hand.
- Replaces: `PlaybackService` as the only thing that plays in the background.
- Could break: the recitation and the radio, through `OneSound` and the notification (`RecitationPlayerTest`, `RadioPlayerTest`, `DockJourneyTest`, `RadioJourneyTest`, `ReaderJourneyTest`); the dock's rule (`DockTest`).
- Guards: those; new: each order of starting the three sounds; a late joiner shows the present place at once; the pill, the wheel and the buttons in each state of the answers' point 13; `live_join` and `live_leave` in `TrackingPlanTest`; on two phones, by hand and written down: the screen off, a call, a headset pulled.

**12. Asking, and the hand** (L3e, L3f, L3g, L4c, X2)
- Needs first: version 11; version 6 (a member is needed). Open points 9 and 12.
- Could break: nothing beyond version 11's list.
- Guards: one question for each person, ayah and subject; «تراجع» inside five seconds and not after; a seat taken, left, and taken away; the microphone refused once at each step; layer 3: a member's app made to send sound during the recitation is not heard.

**13. The chat** (L4a, L4b, L4d, L3i, L3j, L4e, L6c, L6d; reports and blocks)
- Needs first: version 12. Open points 37 to 41.
- Guards: the chat's rules from outside (writing while it is off, 301 characters, one message reported many times by one person); after a live ends the service holds no message, and no log holds one; the keyboard's forms (L4b, Z4).

**14. The reciter** (S0 to S7, with a live that repeats)
- Needs first: versions 11 to 13; open points 43, 45, 49 to 51.
- Could break: the reader's page, if it is shared (`ReaderJourneyTest`, `PageChangeJourneyTest`, the whole-Mushaf page check).
- Guards: the reciter's journey of [testing/live.md](../testing/live.md), layer 5, with a second device as the listener; a repeat across a change of clocks; a lost connection and a return.

**15. The moderator** (M1, M2, M2b with S3c, M3 by hand, M4, M5, M6, M7, M8)
- Needs first: versions 13 and 14.
- Guards: the moderator's journey on three devices; a nudge reaches the reciter only; the live held and ended while the reciter is away, and not while he is present.

**16. The iPhone's side** (the voice, the microphone, sign-in, the background)
- Needs first: trials 2 and 3 for what it takes; then it is built beside versions 6 and 11, and checked weekly (ADR 0043).
- Could break: the recitation on the iPhone.
- Guards: the weekly iPhone check; by hand on an iPhone, written down.

**17. Automatic tracking** (M3's modes, M3b, L3h, S2's rows, S2b and S2c)
- Needs first: trial 1 and its ADR; version 2; `tooling/tracking-check`; the recordings.
- What it is: the engine behind `:core:tracking`'s seam, where the trial put it; the word in the wheel; the automatic mode behind a switch that stays off.
- Guards: layers 1, 3, 4 and 5 of [testing/verse-tracking.md](../testing/verse-tracking.md). It is switched on only by that page's list, written in the stage's PR; "until then the live ships with tracking by hand".

**18. The stage's proof**
- Needs first: everything above.
- What it is: layers 2 to 6 of [testing/live.md](../testing/live.md) complete (the service from outside, the voice, staying in step, the screens by role, 9 speakers and 50 simulated listeners for 60 minutes), then the rehearsals: two in a row with nothing new to fix, and five for tracking if it is to be switched on.
- Guards: this is the guard.

**Not versions of this stage:** the desktop (D1, D2); the notifications that need a message from a server, and the three switches of A3 (stage 6; open point 5); real hosting, the privacy policy and the stores (stage 7).

**In parallel**
- **The rules:** 1, then 2. Files: new modules only.
- **The design system:** 3, then 9. Files: new files under `component/`, `icon/AppIcon.kt`, the pictures' lists.
- **The account:** 4, then 5, 7 and the screens of 8. Files: `core/realtime` (new), `core/domain`, `feature/account`, `feature/home`, `AppNavKey.kt`.
- **The service:** trial 3, then 6, then the service's half of 7, 8 and 10. Files: `server` (new), the build's conventions for a JVM target, the ADRs.
- **The voice:** trial 2, then the real thing behind `:core:realtime`, then 11 and 16. Files: `core/realtime`, `core/audio` (`OneSound`, the service that plays), `iosApp`.
- **The live's screens:** 10, then 11 to 15, over the stand-in first. Files: `feature/live` (new), `feature/dhikr`.
- **Tracking:** trial 1, then `tooling/tracking-check`, then 17. Files: `core/tracking`, `tooling/`.
- **At once, side by side, with no answer from the owner:** 1 with 3; then 2 beside 4; then 5 beside 9; the three trials beside all of them, as his hours allow.
- **Where the tracks meet:** the interface in `:core:realtime`; `AppNavKey.kt`, `DockPlace.kt`, `UsageCounts.kt` (`screenName`), `AppScaffold.kt` and `AppModules.kt` in the shell; `Sound` and `OneSound`; `HomeContract.kt`; `PrintedVerse` and `PrintedPage`; and the documents: `modules.md`, the tracking plan, `errors.md`, the screens' pages, `design-requests.md`, `THIRD_PARTY.md`, `STATUS.md`.

**What the stage's exit asks for and the tree does not have**
- The three written results and their ADRs.
- A JVM target for the shared rules, and a service to run them.
- A client that plays every role and sends what it may not (layer 2).
- Simulated speakers and listeners, and a listener that records what it hears (layers 3, 4 and 6).
- A way to drive two or three devices in one journey. `tooling/flows` drives one.
- `tooling/tracking-check`, and the recordings it scores: sets B, C and D.
- Anything for a microphone, on either platform; background sound on the iPhone.
- A test that searches the built app for the server's secret.
- People: a reciter, a moderator and listeners, for the rehearsals.
