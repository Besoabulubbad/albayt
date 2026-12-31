package app.albayt.feature.home

import app.albayt.core.designsystem.component.HeadLine
import app.albayt.core.designsystem.component.HeadNotice
import app.albayt.core.designsystem.component.LineAction
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.domain.MoonToday
import app.albayt.core.model.HijriMonth
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen

/**
 * The main page (design v10 H1) with its two places, قُرآن and ذِكر, in its states: as a visitor sees it in a build
 * with no way to sign in, with the board's «دخول» in one that has a way (H1c), and with a signed-in person's circle.
 * Light and dark at 100, 130 and 200 %, also at 320 dp. The page and the page with a line under its head are also
 * drawn on a phone on its side, where قُرآن stands beside ذِكر (Z1), and on a tablet, in the column (Z6).
 */
internal val homeSnapshots = listOf(
    // The question at the first use, before the main page.
    SnapshotCase("language_question", fullMatrix = true, screen = SnapshotScreen.Page) { LanguageQuestion({}) },
    SnapshotCase("home", fullMatrix = true, screen = SnapshotScreen.Page) { HomeScreen(HomeUiState(moon), {}) },
    SnapshotCase("home_withPlace") {
        HomeScreen(HomeUiState(moon.copy(lunarNight = 25, lunarMonth = HijriMonth.Rajab)), {})
    },
    // A line under the head, as an update draws it (U1); the app's shell gives the real one.
    SnapshotCase("home_withLine") {
        HomeScreen(HomeUiState(moon), {}) {
            HeadLine("تحديث متوفر", AppIcon.Download, text = "الإصدار ١٫١", action = LineAction("حدّث") {})
        }
    },
    // The update's line with what the version brings under it.
    SnapshotCase("home_withLineAndNote", fullMatrix = true) {
        HomeScreen(HomeUiState(moon), {}) {
            HeadLine(
                title = "تحديث متوفر",
                icon = AppIcon.Download,
                text = "الإصدار ١٫١",
                action = LineAction("حدّث") {},
                note = "القمر: أسماء الشهور بترتيبها في السنة ، وبداية الشهر من الهلال أو من البدر",
            )
        }
    },
    // The line that says counting is on (H1f); the app's shell gives the real one.
    SnapshotCase("home_usageLine", fullMatrix = true, screen = SnapshotScreen.Page) {
        HomeScreen(HomeUiState(moon.copy(lunarNight = 15, lunarMonth = HijriMonth.Rajab)), {}) {
            HeadNotice(
                title = "نعدّ ما يُستخدم في البيت ، لنحسّنه",
                text = "أعداد مجهولة ، وتقارير الأعطال. لا اسم ولا مدينة ولا ما تقرأ. وتوقفه متى شئت.",
                first = LineAction("افتح الإعداد") {},
                second = LineAction("حسنًا") {},
            )
        }
    },
    // The line that says a role was given or taken (H1e); the app's shell gives the real one.
    SnapshotCase("home_roleGiven", fullMatrix = true, screen = SnapshotScreen.Page) {
        HomeScreen(HomeUiState(moon, HomeAccount.Person("سلمى", picture = 14)), {}) {
            HeadLine(
                title = "لك الآن دور المشرف في البيت",
                icon = AppIcon.Rules,
                text = "أدوات المشرف داخل البث.",
                action = LineAction("تمّ") {},
            )
        }
    },
    SnapshotCase("home_roleTaken") {
        HomeScreen(HomeUiState(moon, HomeAccount.Person("سلمى", picture = 14)), {}) {
            HeadLine("لم يعد لك دور المشرف في البيت", AppIcon.Rules, action = LineAction("تمّ") {})
        }
    },
    SnapshotCase("home_beforeTheMoon") { HomeScreen(HomeUiState(), {}) },
    // The head's way to the account once a build has a service (no published build has one yet): the board's
    // «دخول» for a visitor (H1c), and a signed-in person's circle (H1), with the letter of their name, with a
    // picture, and with nothing in it until a name is chosen (A4b).
    SnapshotCase("home_maySignIn", fullMatrix = true) { HomeScreen(HomeUiState(moon, HomeAccount.MaySignIn), {}) },
    SnapshotCase("home_signedIn", fullMatrix = true) {
        HomeScreen(HomeUiState(moon, HomeAccount.Person("سلمى", picture = null)), {})
    },
    SnapshotCase("home_signedIn_picture", fullMatrix = true) {
        HomeScreen(HomeUiState(moon, HomeAccount.Person("سلمى", picture = 14)), {})
    },
    // A live is on air (H1b): ذِكر's row carries «مباشر» and the stronger outline. Its dot is drawn as it is at rest.
    SnapshotCase("home_liveOnAir", fullMatrix = true, screen = SnapshotScreen.Page) {
        HomeScreen(HomeUiState(moon, HomeAccount.Person("سلمى", picture = null), liveOnAir = true), {})
    },
    SnapshotCase("home_signedIn_noName") {
        HomeScreen(HomeUiState(moon, HomeAccount.Person(name = null, picture = null)), {})
    },
)

private val moon = MoonToday(
    phase = MoonPhaseName.WaningCrescent,
    litPercent = 31,
    waxing = false,
    litFraction = 0.31,
    ageDays = 24,
    nightsToNewMoon = 5,
    lunarNight = null,
)
