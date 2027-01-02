package app.albayt.app.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalDensity
import androidx.navigation3.runtime.NavKey
import app.albayt.app.shared.resources.Res
import app.albayt.app.shared.resources.shell_usage_ok
import app.albayt.app.shared.resources.shell_usage_open
import app.albayt.app.shared.resources.shell_usage_text
import app.albayt.app.shared.resources.shell_usage_title
import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.Entry
import app.albayt.core.analytics.LockedPlace
import app.albayt.core.analytics.ScreenName
import app.albayt.core.analytics.TextFormCode
import app.albayt.core.analytics.TextScaleCode
import app.albayt.core.analytics.ThemeCode
import app.albayt.core.analytics.UserProperty
import app.albayt.core.common.Problems
import app.albayt.core.common.underNet
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.HeadNotice
import app.albayt.core.designsystem.component.LineAction
import app.albayt.core.domain.Appearance
import app.albayt.core.domain.RoleHeld
import app.albayt.core.domain.UsageCounting
import app.albayt.core.model.TextForm
import app.albayt.core.navigation.AboutKey
import app.albayt.core.navigation.AccountKey
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.navigation.BlockedKey
import app.albayt.core.navigation.ClipKey
import app.albayt.core.navigation.CollectionKey
import app.albayt.core.navigation.DailyHizbsKey
import app.albayt.core.navigation.DailyReadingKey
import app.albayt.core.navigation.DailyTimesKey
import app.albayt.core.navigation.DhikrKey
import app.albayt.core.navigation.DownloadsKey
import app.albayt.core.navigation.FindingAyahsKey
import app.albayt.core.navigation.FindingKey
import app.albayt.core.navigation.HomeKey
import app.albayt.core.navigation.HouseAccountsKey
import app.albayt.core.navigation.HouseAirKey
import app.albayt.core.navigation.HouseChosenKey
import app.albayt.core.navigation.HouseKey
import app.albayt.core.navigation.HousePartsKey
import app.albayt.core.navigation.HousePersonKey
import app.albayt.core.navigation.HouseRecordKey
import app.albayt.core.navigation.HouseRequestKey
import app.albayt.core.navigation.HouseRequestsKey
import app.albayt.core.navigation.HouseSubjectsKey
import app.albayt.core.navigation.LiveKey
import app.albayt.core.navigation.LivePlanKey
import app.albayt.core.navigation.LiveScheduleKey
import app.albayt.core.navigation.MoonCrescentKey
import app.albayt.core.navigation.MoonKey
import app.albayt.core.navigation.MoonMomentsKey
import app.albayt.core.navigation.MoonMonthKey
import app.albayt.core.navigation.MoonNowKey
import app.albayt.core.navigation.MoonRemindersKey
import app.albayt.core.navigation.MoonSunKey
import app.albayt.core.navigation.MoonWhyKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.MushafSearchKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.NoteKey
import app.albayt.core.navigation.PictureKey
import app.albayt.core.navigation.QuranHubKey
import app.albayt.core.navigation.QuranHubTabKey
import app.albayt.core.navigation.RadioKey
import app.albayt.core.navigation.RadioSettingsKey
import app.albayt.core.navigation.ReciteKey
import app.albayt.core.navigation.RecitingRequestKey
import app.albayt.core.navigation.RootNoteKey
import app.albayt.core.navigation.RulesKey
import app.albayt.core.navigation.SettingsAccountNewsKey
import app.albayt.core.navigation.SettingsAppearanceKey
import app.albayt.core.navigation.SettingsKey
import app.albayt.core.navigation.SettingsMoonKey
import app.albayt.core.navigation.SettingsTextFormKey
import app.albayt.core.navigation.SignInKey
import app.albayt.core.navigation.SourcesKey
import app.albayt.core.navigation.StudyAlikeKey
import app.albayt.core.navigation.StudyAyahKey
import app.albayt.core.navigation.StudyBesideKey
import app.albayt.core.navigation.StudyCompareKey
import app.albayt.core.navigation.StudyFoundKey
import app.albayt.core.navigation.StudySearchKey
import app.albayt.core.navigation.StudySearchStartKey
import app.albayt.core.navigation.StudyWalkKey
import app.albayt.core.navigation.StudyWordKey
import app.albayt.core.navigation.WallpaperKey
import app.albayt.core.navigation.WallpapersKey
import app.albayt.core.navigation.WhatWeKeepKey
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * The name each screen is counted under (tracking plan, rule 9). Every screen has a line here: a screen added to the
 * app without one does not compile, so none is left unmeasured by accident. Only the name is counted, never what the
 * screen was opened with (a page, a verse, the words of a search).
 *
 * Null for the screens only an owner or a «مشرف أول» sees: they "have no `screen_name`: nothing is sent from them"
 * (tracking plan, "Parameter values"; rule 6).
 */
@Suppress("CyclomaticComplexMethod") // one line for each screen: the list is the point
internal fun screenName(key: AppNavKey): ScreenName? = when (key) {
    HomeKey -> ScreenName.Main
    MoonKey -> ScreenName.Moon
    MoonMonthKey -> ScreenName.MoonMonth
    MoonCrescentKey -> ScreenName.MoonCrescent
    MoonMomentsKey -> ScreenName.MoonMoments
    MoonSunKey -> ScreenName.MoonSun
    MoonWhyKey -> ScreenName.MoonWhy
    MoonNowKey -> ScreenName.MoonNow
    // Tonight's page with the reminders' sheet open over it: the same screen, reached from the Moon's settings.
    MoonRemindersKey -> ScreenName.Moon
    AccountKey -> ScreenName.Account
    // حسابي under the sheet «الدخول» (A4): the screen that asks for an account.
    SignInKey -> ScreenName.SignIn
    PictureKey -> ScreenName.Picture
    RulesKey -> ScreenName.Rules
    // «إدارة البيت» and its pages (O2 to O8): no name, and nothing is sent from them.
    HouseKey, HouseAccountsKey, is HousePersonKey, HouseRecordKey -> null
    HousePartsKey, is HouseChosenKey, HouseSubjectsKey, HouseAirKey -> null
    // A member's own request to recite (ADR 0054). The pages of those who answer it have no name, like the owner's.
    RecitingRequestKey -> ScreenName.RecitingRequest
    HouseRequestsKey, is HouseRequestKey -> null
    SettingsKey -> ScreenName.Settings
    // The pages of الإعدادات, each also opened from its own place: the door says which way was taken.
    SettingsAppearanceKey -> ScreenName.AppearanceSettings
    SettingsTextFormKey -> ScreenName.TextFormSettings
    // The tracking plan has no name for the wallpapers yet: nothing is sent of them.
    is WallpapersKey, is WallpaperKey -> null
    is ClipKey -> null
    SettingsMoonKey -> ScreenName.MoonSettings
    // Nothing of an account is counted: the pages of its notices and of whom it blocked have no name (rule 6).
    SettingsAccountNewsKey, BlockedKey -> null
    AboutKey -> ScreenName.About
    SourcesKey -> ScreenName.Sources
    WhatWeKeepKey -> ScreenName.WhatWeKeep
    QuranHubKey, is QuranHubTabKey -> ScreenName.Index
    is MushafKey -> ScreenName.Reader
    is MushafSearchKey -> ScreenName.Search
    DownloadsKey -> ScreenName.Downloads
    is CollectionKey -> ScreenName.Collection
    is NoteKey -> ScreenName.Note
    // The tracking plan has no name for the pages of «دراسة» yet: nothing is sent from them (ADR 0069).
    is StudyAyahKey, is StudyWordKey, is StudyWalkKey -> null
    StudySearchStartKey, is StudySearchKey, is StudyFoundKey -> null
    is StudyBesideKey, is StudyCompareKey, StudyAlikeKey -> null
    is FindingKey, is FindingAyahsKey, is RootNoteKey -> null
    DhikrKey -> ScreenName.Dhikr
    RadioKey -> ScreenName.Radio
    // The daily reading is on the phone alone, and the tracking plan has no name for its page (ADR 0062).
    DailyReadingKey -> null
    DailyTimesKey -> null
    DailyHizbsKey -> null
    // The radio's page with the sheet of its settings open over it: the same screen, reached from الإعدادات.
    RadioSettingsKey -> ScreenName.Radio
    // «مواعيد البث», the page «الكل» opens from ذِكر's live part (tracking plan v3.18).
    LiveScheduleKey -> ScreenName.LiveSchedule
    // Only a reciter and an owner have this page: a screen only they see has no name (tracking plan, rule 6).
    is LivePlanKey -> null
    // A live's own page is counted with its sound, when `live_join` and `live_leave` join the tracking plan: until
    // then it has no name, and nothing is sent from it.
    is LiveKey -> null
    // A reciter's page of his own live: only a reciter and an owner see it (tracking plan, rule 6).
    is ReciteKey -> null
}

/**
 * Counts each screen as it comes to the front, with the door it was reached through: the screen before it, the
 * way back, the start of the app, or a notification. One for the whole app, so a screen drawn again (the phone
 * turned, the app brought back) is not counted twice.
 */
internal class ScreenViews(private val analytics: Analytics) {

    private var before: List<NavKey> = emptyList()
    private var door: Entry? = null

    /**
     * [move] is not the person's own step from the screen before: it came through [entry]. [move] changes the
     * history and gives it back; the door stands for that one move, also when it changed nothing.
     */
    fun through(entry: Entry, move: () -> List<NavKey>) {
        door = entry
        moved(move())
        door = null
    }

    fun moved(stack: List<NavKey>) {
        if (stack == before) return
        val top = stack.lastOrNull() as? AppNavKey ?: return
        val last = before.lastOrNull() as? AppNavKey
        val back = stack.size < before.size && before.take(stack.size) == stack
        before = stack.toList()
        view(top, last, back, door)?.let(analytics::log)
    }

    /**
     * The count of [top] coming to the front after [last], or null where nothing is counted: a screen with no name,
     * and a step whose door would be one (the screens only an owner or a «مشرف أول» sees).
     */
    private fun view(top: AppNavKey, last: AppNavKey?, back: Boolean, entry: Entry?): AnalyticsEvent.ScreenView? {
        val name = screenName(top) ?: return null
        return when {
            entry != null -> AnalyticsEvent.ScreenView(name, entry)
            last == null -> AnalyticsEvent.ScreenView(name, Entry.Launch)
            back -> AnalyticsEvent.ScreenView(name, Entry.Back)
            else -> screenName(last)?.let { AnalyticsEvent.ScreenView(name, it) }
        }
    }
}

/**
 * What is known of the app's look for the counts (tracking plan, "User properties"): the theme chosen, whether the
 * text is large, and the form of Quran text outside the page, as codes. Nobody signs in yet and no closed part is
 * open, and the properties say so. They are said when the app starts and whenever one of them changes; nothing is
 * said for a person who holds a role, or while the switch is off (`Analytics.setUserProperty`).
 */
@Composable
internal fun UsageProperties(analytics: Analytics, appearance: Appearance) {
    val scale = LocalDensity.current.fontScale
    // The theme carries the form, as it carries the text's size: read where they are in force.
    val form = AppTheme.textForm
    // Said again when counting is turned on again: turning it off forgot them with everything else.
    val switch by analytics.consent.collectAsState()
    LaunchedEffect(analytics, appearance, scale, form, switch) {
        usageProperties(appearance, scale, form).forEach(analytics::setUserProperty)
    }
}

/** The plan's user properties as they stand: every one of them, each time, in the plan's order. */
internal fun usageProperties(appearance: Appearance, scale: Float, form: TextForm): List<UserProperty> {
    val theme = when (appearance) {
        Appearance.System -> ThemeCode.System
        Appearance.Light -> ThemeCode.Light
        Appearance.Dark -> ThemeCode.Dark
    }
    val text = when (form) {
        TextForm.Printed -> TextFormCode.Printed
        TextForm.Marked -> TextFormCode.WithMarks
        TextForm.Bare -> TextFormCode.Plain
    }
    return listOf(
        UserProperty.Theme(theme),
        UserProperty.TextScale(textScaleCode(scale)),
        UserProperty.TextForm(text),
        UserProperty.SignedIn(false),
    ) + LockedPlace.entries.map { UserProperty.Open(it, open = false) }
}

/** The text's size in use, the phone's own times the app's: large from 130%, largest from 175%. */
internal fun textScaleCode(scale: Float): TextScaleCode = when {
    scale >= LARGEST -> TextScaleCode.Largest
    scale >= LARGE -> TextScaleCode.Large
    else -> TextScaleCode.Normal
}

private const val LARGE = 1.3f
private const val LARGEST = 1.75f

/**
 * Counts the screens of [stack] as they come to the front, and says what is known of the app's look. The one it
 * returns is told when a move was not the person's own step ([ScreenViews.through]).
 */
@Composable
internal fun countedScreens(stack: List<NavKey>, appearance: Appearance): ScreenViews {
    val views = koinInject<ScreenViews>()
    UsageProperties(koinInject(), appearance)
    // A person who holds a role is never counted: the session's answer reaches the counting here, for as long as
    // the app is in front (tracking plan, rule 6).
    val roleHeld = koinInject<RoleHeld>()
    LaunchedEffect(roleHeld) { roleHeld.follow() }
    LaunchedEffect(stack, views) { snapshotFlow { stack.toList() }.collect(views::moved) }
    return views
}

/**
 * The line that says counting is on (design v10 H1f), when it is due: what is counted and what is not, and two equal
 * buttons. «افتح الإعداد» opens «ما نحفظه عنك», where the switch is; «حسنًا» closes the line. Neither changes the
 * switch. Null while it is not due. It also counts this opening of the app, which is what makes the line due.
 */
@Composable
internal fun usageLine(navigator: Navigator): (@Composable () -> Unit)? {
    val usage = koinInject<UsageCounting>()
    val scope = rememberCoroutineScope()
    // Under the shell's net: a count that cannot be kept is written down, and the app goes on.
    LaunchedEffect(usage) { underNet { usage.opened() } }
    val due by usage.lineDue.collectAsState(false)
    if (!due) return null
    return {
        HeadNotice(
            title = stringResource(Res.string.shell_usage_title),
            text = stringResource(Res.string.shell_usage_text),
            first = LineAction(stringResource(Res.string.shell_usage_open)) {
                scope.launch { underNet { usage.lineAnswered() }?.let(Problems::unanswered) }
                navigator.goTo(WhatWeKeepKey)
            },
            second = LineAction(stringResource(Res.string.shell_usage_ok)) {
                scope.launch { underNet { usage.lineAnswered() }?.let(Problems::unanswered) }
            },
        )
    }
}
