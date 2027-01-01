package app.albayt.feature.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.albayt.core.common.Cause
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.ChoiceRow
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.DailyKind
import app.albayt.core.domain.DailyRules
import app.albayt.core.domain.DailyTime
import app.albayt.core.domain.Look
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.AppLanguage
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.localization.within
import app.albayt.core.model.MonthCount
import app.albayt.core.model.SleepTimer
import app.albayt.core.platform.AfterInstall
import app.albayt.core.platform.UpdateFailure
import app.albayt.core.platform.UpdateState
import app.albayt.core.ui.NamedLine
import app.albayt.core.ui.Plural
import app.albayt.core.ui.lines
import app.albayt.core.ui.pluralString
import app.albayt.feature.account.resources.Res
import app.albayt.feature.account.resources.account_back
import app.albayt.feature.account.resources.blocked_few
import app.albayt.feature.account.resources.blocked_many
import app.albayt.feature.account.resources.blocked_one
import app.albayt.feature.account.resources.blocked_other
import app.albayt.feature.account.resources.blocked_title
import app.albayt.feature.account.resources.blocked_two
import app.albayt.feature.account.resources.blocked_zero
import app.albayt.feature.account.resources.early_versions
import app.albayt.feature.account.resources.early_versions_text
import app.albayt.feature.account.resources.house_about
import app.albayt.feature.account.resources.house_roles
import app.albayt.feature.account.resources.house_roles_about
import app.albayt.feature.account.resources.house_title
import app.albayt.feature.account.resources.keep_title
import app.albayt.feature.account.resources.settings_appearance
import app.albayt.feature.account.resources.settings_daily
import app.albayt.feature.account.resources.settings_form
import app.albayt.feature.account.resources.settings_keep_about
import app.albayt.feature.account.resources.settings_keep_about_account
import app.albayt.feature.account.resources.settings_language
import app.albayt.feature.account.resources.settings_language_arabic
import app.albayt.feature.account.resources.settings_language_english
import app.albayt.feature.account.resources.settings_line_daily_dawn
import app.albayt.feature.account.resources.settings_line_daily_evening
import app.albayt.feature.account.resources.settings_line_daily_morning
import app.albayt.feature.account.resources.settings_line_daily_off
import app.albayt.feature.account.resources.settings_line_month
import app.albayt.feature.account.resources.settings_line_radio_autoplay_off
import app.albayt.feature.account.resources.settings_line_radio_autoplay_on
import app.albayt.feature.account.resources.settings_line_radio_timer_hour
import app.albayt.feature.account.resources.settings_line_radio_timer_minutes
import app.albayt.feature.account.resources.settings_line_radio_timer_off
import app.albayt.feature.account.resources.settings_line_reminders_off
import app.albayt.feature.account.resources.settings_line_reminders_on
import app.albayt.feature.account.resources.settings_line_text_size
import app.albayt.feature.account.resources.settings_moon
import app.albayt.feature.account.resources.settings_news
import app.albayt.feature.account.resources.settings_news_failed
import app.albayt.feature.account.resources.settings_news_off
import app.albayt.feature.account.resources.settings_news_on
import app.albayt.feature.account.resources.settings_news_refused
import app.albayt.feature.account.resources.settings_off
import app.albayt.feature.account.resources.settings_on
import app.albayt.feature.account.resources.settings_privacy
import app.albayt.feature.account.resources.settings_radio
import app.albayt.feature.account.resources.settings_title
import app.albayt.feature.account.resources.settings_update
import app.albayt.feature.account.resources.update_after_closed
import app.albayt.feature.account.resources.update_after_notice
import app.albayt.feature.account.resources.update_after_opens
import app.albayt.feature.account.resources.update_after_opens_or_icon
import app.albayt.feature.account.resources.update_after_opens_or_notice
import app.albayt.feature.account.resources.update_available
import app.albayt.feature.account.resources.update_bad_file
import app.albayt.feature.account.resources.update_brings
import app.albayt.feature.account.resources.update_check_now
import app.albayt.feature.account.resources.update_checking
import app.albayt.feature.account.resources.update_current
import app.albayt.feature.account.resources.update_downloading
import app.albayt.feature.account.resources.update_downloading_text
import app.albayt.feature.account.resources.update_failed
import app.albayt.feature.account.resources.update_from_store
import app.albayt.feature.account.resources.update_install
import app.albayt.feature.account.resources.update_installing
import app.albayt.feature.account.resources.update_last_check
import app.albayt.feature.account.resources.update_megabytes
import app.albayt.feature.account.resources.update_no_connection
import app.albayt.feature.account.resources.update_no_space
import app.albayt.feature.account.resources.update_notices
import app.albayt.feature.account.resources.update_notices_open_settings
import app.albayt.feature.account.resources.update_notices_refused
import app.albayt.feature.account.resources.update_notices_text
import app.albayt.feature.account.resources.update_now
import app.albayt.feature.account.resources.update_ready
import app.albayt.feature.account.resources.update_ready_text
import app.albayt.feature.account.resources.update_retry
import app.albayt.feature.account.resources.update_today
import app.albayt.feature.account.resources.update_unreachable
import app.albayt.feature.account.resources.update_unwell
import app.albayt.feature.account.resources.update_version
import app.albayt.feature.account.resources.update_yesterday
import app.albayt.feature.account.resources.wallpapers_row
import app.albayt.feature.account.resources.wallpapers_row_alone
import app.albayt.feature.account.resources.wallpapers_title
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * الإعدادات (design v10 A3, as the owner asked for it on 26 December 2026: "settings looks crowded … move each page
 * settings in it screen. Or organise them for easier use"). A short list that fits one screen at ordinary text size:
 *
 * - **«اللغة»** first, by itself, with its two choices in the row: it changes every page at once.
 * - **A row for each place's settings,** drawn as the rows of حسابي and «عن البيت» are (A1, A8): an icon, the name,
 *   one line that says the present choice in words, and the chevron. Each opens a page of its own, where the controls
 *   have room and keep their explanations ([AppearanceSettingsScreen], [TextFormSettingsScreen],
 *   [MoonSettingsScreen]). The same pages open from the places themselves.
 * - **«الإذاعة»,** the fourth of those rows, opens no page of الإعدادات: the radio's settings are a sheet over the
 *   radio's own page (R3), and the row opens that page with the sheet over it. Its line says the timer's choice
 *   and whether the radio starts when ذِكر is opened.
 * - **«الخصوصية»** keeps its one row, the way to «ما نحفظه عنك».
 * - **«التحديث»,** last, is as it was (U7, U8): its row in each of its states, what a found version brings, and the
 *   switch «النسخ المبكرة» in the app that updates itself only (ADR 0043), drawn as the board's switch rows are: its
 *   words and the switch, no icon. The scripted trial of every version drives these rows by their words
 *   (`tooling/release/update-flow.yaml`).
 * - Nothing is drawn before the settings are read, so no row is seen changing its line.
 * - [reducedMotion] holds the turning ring still.
 */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
    phoneNotifies: Boolean = true,
    /** Whether this phone has the app's widgets, whose colours the wallpapers are in. */
    widgets: Boolean = true,
) {
    Column(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
        TopBar(
            title = stringResource(Res.string.settings_title),
            back = TopBarBack(stringResource(Res.string.account_back)) { onIntent(SettingsIntent.Back) },
        )
        // Nothing is drawn before the settings are read, so no row is seen changing its line.
        val look = state.look ?: return@Column
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.s24)) {
            HouseRow(state.house, state.requests, onIntent)
            RowList(Modifier.padding(top = Space.s4)) { LanguageRow(state.language, onIntent) }
            RowList(Modifier.padding(top = Space.s8)) {
                PlaceRow(Res.string.settings_appearance, appearanceLine(look), AppIcon.ThemeLight) {
                    onIntent(SettingsIntent.OpenAppearance)
                }
                Divider()
                PlaceRow(Res.string.settings_form, stringResource(state.textForm.words()), AppIcon.MushafAndListening) {
                    onIntent(SettingsIntent.OpenTextForm)
                }
                Divider()
                val wallpapers = if (widgets) Res.string.wallpapers_row else Res.string.wallpapers_row_alone
                PlaceRow(Res.string.wallpapers_title, stringResource(wallpapers), AppIcon.Wallpaper) {
                    onIntent(SettingsIntent.OpenWallpapers)
                }
                Divider()
                PlaceRow(Res.string.settings_moon, moonLine(state.monthCount, state.moonReminders), AppIcon.Calendar) {
                    onIntent(SettingsIntent.OpenMoon)
                }
                Divider()
                PlaceRow(Res.string.settings_radio, radioLine(state.radioTimer, state.radioAutoplay), AppIcon.OnAir) {
                    onIntent(SettingsIntent.OpenRadio)
                }
                Divider()
                PlaceRow(Res.string.settings_daily, dailyLine(state.dailyTimes), AppIcon.DailyReading) {
                    onIntent(SettingsIntent.OpenDaily)
                }
                // The account's notices, for a signed-in person where the service tells phones (ADR 0054).
                state.news?.let { news ->
                    Divider()
                    PlaceRow(Res.string.settings_news, stringResource(news.words()), AppIcon.Reminders) {
                        onIntent(SettingsIntent.OpenNews)
                    }
                }
            }
            SectionHeader(stringResource(Res.string.settings_privacy), Modifier.sectionSpace())
            RowList {
                ListRow(
                    title = stringResource(Res.string.keep_title),
                    subtitle = stringResource(
                        if (state.signedIn) Res.string.settings_keep_about_account else Res.string.settings_keep_about,
                    ),
                    trailing = RowTrailing.Chevron,
                    onClick = { onIntent(SettingsIntent.OpenWhatWeKeep) },
                )
                state.blocked?.let { BlockedRow(it, onIntent) }
            }
            SectionHeader(stringResource(Res.string.settings_update), Modifier.sectionSpace())
            RowList {
                UpdateRowItem(state.update, onIntent, reducedMotion)
                WhatItBringsRow(state.update)
                if (state.update.selfUpdating) {
                    Divider()
                    UpdateNoticesRow(state.updateNotices, phoneNotifies, onIntent)
                    Divider()
                    EarlyVersionsRow(state.earlyVersions, onIntent)
                }
            }
        }
    }
}

/** «اللغة»: each language by its own name, whichever the page is in, so that it is found from the other one. */
@Composable
private fun LanguageRow(language: AppLanguage, onIntent: (SettingsIntent) -> Unit) {
    val offered = AppLanguage.offered
    ChoiceRow(
        title = stringResource(Res.string.settings_language),
        options = offered.map {
            stringResource(
                when (it) {
                    AppLanguage.Arabic -> Res.string.settings_language_arabic
                    AppLanguage.English -> Res.string.settings_language_english
                },
            )
        },
        selected = offered.indexOf(language),
        onSelect = { onIntent(SettingsIntent.ChooseLanguage(offered[it])) },
    )
}

/** «المحجوبون» under «ما نحفظه عنك» (A3), for a signed-in person: «لا أحد», or how many. */
@Composable
private fun BlockedRow(people: Int, onIntent: (SettingsIntent) -> Unit) {
    Divider()
    ListRow(
        title = stringResource(Res.string.blocked_title),
        subtitle = pluralString(Blocked, people, formatter().number(people)),
        trailing = RowTrailing.Chevron,
        onClick = { onIntent(SettingsIntent.OpenBlocked) },
    )
}

private val Blocked = Plural(
    Res.string.blocked_zero,
    Res.string.blocked_one,
    Res.string.blocked_two,
    Res.string.blocked_few,
    Res.string.blocked_many,
    Res.string.blocked_other,
)

/**
 * The row on top (design v10 O1), in a list of its own as the board draws it, for the two who have one. An owner's
 * says «إدارة البيت» and names what that page has today; a «مشرف أول»'s says «الأدوار» and names the two roles that
 * are his to give. Nobody else has the row, and no published build draws it.
 */
@Composable
private fun HouseRow(way: HouseWay?, requests: Int?, onIntent: (SettingsIntent) -> Unit) {
    if (way == null && requests == null) return
    val owner = way == HouseWay.Owner
    RowList(Modifier.padding(top = Space.s4, bottom = Space.s8)) {
        if (way != null) {
            PlaceRow(
                name = if (owner) Res.string.house_title else Res.string.house_roles,
                line = stringResource(if (owner) Res.string.house_about else Res.string.house_roles_about),
                icon = AppIcon.House,
            ) { onIntent(SettingsIntent.OpenHouse) }
        }
        // «طلبات التلاوة» (ADR 0054), for one who answers them and has no owner's page to find them on.
        if (requests != null) {
            if (way != null) Divider()
            RequestsRow(requests, formatter()) { onIntent(SettingsIntent.OpenRequests) }
        }
    }
}

/** The row of one place's settings: its [name], the [line] that says the present choice, and the chevron. */
@Composable
private fun PlaceRow(name: StringResource, line: String, icon: AppIcon, onOpen: () -> Unit) {
    ListRow(
        title = stringResource(name),
        subtitle = line,
        icon = icon,
        trailing = RowTrailing.Chevron,
        onClick = onOpen,
    )
}

/** «حسب الجهاز ، حجم الخط ١٠٠٪»: the appearance, and the step of the text size as its own page says it. */
@Composable
private fun appearanceLine(look: Look): String {
    val format = formatter()
    val size = stringResource(Res.string.settings_line_text_size, format.percent(textStep(look).percent))
    return format.parts(stringResource(look.appearance.words()), size)
}

/**
 * «بداية الشهر من الهلال ، التنبيهات متوقفة»: how the month is counted, and whether the moon reminds of anything.
 * A build that cannot remind ([reminders] null) says the count alone.
 */
@Composable
private fun moonLine(count: MonthCount, reminders: Boolean?): String {
    val month = stringResource(Res.string.settings_line_month, formatter().within(stringResource(count.words())))
    return when (reminders) {
        null -> month
        true -> formatter().parts(month, stringResource(Res.string.settings_line_reminders_on))
        false -> formatter().parts(month, stringResource(Res.string.settings_line_reminders_off))
    }
}

/** «الفجر ، الصباح ، المساء»: the recitations that are on, one the person added by its time; or that none is. */
@Composable
private fun dailyLine(times: List<DailyTime>): String {
    val format = formatter()
    if (times.isEmpty()) return stringResource(Res.string.settings_line_daily_off)
    return format.parts(
        times.map { time ->
            when (time.kind) {
                DailyKind.Dawn -> stringResource(Res.string.settings_line_daily_dawn)
                DailyKind.Morning -> stringResource(Res.string.settings_line_daily_morning)
                DailyKind.Evening -> stringResource(Res.string.settings_line_daily_evening)
                DailyKind.Own -> (time.own ?: DailyRules.OFFERED).let {
                    format.clock(it / DailyRules.MINUTES_IN_AN_HOUR, it % DailyRules.MINUTES_IN_AN_HOUR)
                }
            }
        },
    )
}

/**
 * «مؤقت النوم مطفأ ، لا تبدأ عند فتح ذِكر»: the radio's two choices as its own settings keep them (R3). The timer is
 * said by its choice, with the minute written whole («مؤقت النوم ٣٠ دقيقة», «مؤقت النوم ساعة»): the time left on one
 * that counts is the radio's page's to say. Then whether «شغّلها عند فتح ذِكر» is on: «تبدأ عند فتح ذِكر», or that
 * it does not.
 */
@Composable
private fun radioLine(timer: SleepTimer, autoplay: Boolean): String {
    val format = formatter()
    val sleep = when (timer) {
        SleepTimer.Off -> stringResource(Res.string.settings_line_radio_timer_off)
        SleepTimer.Sixty -> stringResource(Res.string.settings_line_radio_timer_hour)
        SleepTimer.Fifteen, SleepTimer.Thirty ->
            stringResource(Res.string.settings_line_radio_timer_minutes, format.digits(timer.minutes))
    }
    val onOpening = stringResource(
        if (autoplay) Res.string.settings_line_radio_autoplay_on else Res.string.settings_line_radio_autoplay_off,
    )
    return format.parts(sleep, onOpening)
}

/** The update's row in the state it is in (U8). */
@Composable
private fun UpdateRowItem(row: UpdateRow, onIntent: (SettingsIntent) -> Unit, reducedMotion: Boolean) {
    val format = formatter()
    val running = stringResource(Res.string.update_version, format.version(row.running.name))
    val update = row.update
    when {
        // A copy that its store updates says which version it is and who brings it the next, with nothing to press. It
        // asked nobody whether it is the newest, so it does not say that it is.
        !row.selfUpdating -> ListRow(title = running, subtitle = stringResource(Res.string.update_from_store))
        update is UpdateState.Found -> FoundRow(update, row, onIntent, reducedMotion)
        row.checking -> ListRow(
            title = stringResource(Res.string.update_checking),
            subtitle = running,
            icon = AppIcon.Download,
            trailing = RowTrailing.Busy(still = reducedMotion),
        )
        else -> ListRow(
            title = stringResource(Res.string.update_current),
            subtitle = row.checked?.let { format.parts(running, checked(it, format)) } ?: running,
            icon = AppIcon.Done,
            trailing = RowTrailing.Button(
                stringResource(Res.string.update_check_now),
                { onIntent(SettingsIntent.CheckNow) },
            ),
        )
    }
}

/** «في هذا الإصدار»: what a found version brings, as its release wrote it (owner, 24 December 2026). */
@Composable
private fun WhatItBringsRow(row: UpdateRow) {
    val english = LocalAppLanguage.current == AppLanguage.English
    val notes = (row.update as? UpdateState.Found)?.release?.notes(english).orEmpty()
    if (!row.selfUpdating || notes.isEmpty()) return
    Divider()
    ListRow(title = stringResource(Res.string.update_brings), subtitle = notes)
}

/**
 * «تحديثات البيت» (the answers, round 4, point 6): whether the app tells of a new version and of an update that is
 * done. It is on while the person has not turned it off and the phone lets the app notify. Turned on without that
 * leave, it brings the sheet that asks before the phone does. Where the person turned it on and the phone refuses,
 * the row says so, with the way to the phone's settings in the switch's place: the switch could not be on there.
 */
@Composable
private fun UpdateNoticesRow(choice: Boolean?, phoneNotifies: Boolean, onIntent: (SettingsIntent) -> Unit) {
    val title = stringResource(Res.string.update_notices)
    if (choice == true && !phoneNotifies) {
        ListRow(
            title = title,
            subtitle = stringResource(Res.string.update_notices_refused),
            trailing = RowTrailing.Button(
                stringResource(Res.string.update_notices_open_settings),
                { onIntent(SettingsIntent.OpenNotifySettings) },
            ),
        )
    } else {
        ListRow(
            title = title,
            subtitle = stringResource(Res.string.update_notices_text),
            trailing = RowTrailing.Toggle(
                checked = choice != false && phoneNotifies,
                onCheckedChange = { onIntent(SettingsIntent.ChooseUpdateNotices(it, phoneNotifies)) },
                onLabel = stringResource(Res.string.settings_on),
                offLabel = stringResource(Res.string.settings_off),
            ),
        )
    }
}

@Composable
private fun EarlyVersionsRow(on: Boolean, onIntent: (SettingsIntent) -> Unit) {
    ListRow(
        title = stringResource(Res.string.early_versions),
        subtitle = stringResource(Res.string.early_versions_text),
        trailing = RowTrailing.Toggle(
            checked = on,
            onCheckedChange = { onIntent(SettingsIntent.ChooseEarlyVersions(it)) },
            onLabel = stringResource(Res.string.settings_on),
            offLabel = stringResource(Res.string.settings_off),
        ),
    )
}

@Composable
private fun FoundRow(
    found: UpdateState.Found,
    row: UpdateRow,
    onIntent: (SettingsIntent) -> Unit,
    reducedMotion: Boolean,
) {
    val format = formatter()
    val version = format.version(found.release.version.name)
    when (found) {
        is UpdateState.Available -> ListRow(
            title = stringResource(Res.string.update_available),
            subtitle = format.parts(
                stringResource(Res.string.update_version, version),
                stringResource(Res.string.update_megabytes, format.megabytes(found.release.size)),
            ),
            icon = AppIcon.Download,
            trailing = RowTrailing.Button(
                stringResource(Res.string.update_now),
                { onIntent(SettingsIntent.Download) },
                filled = true,
            ),
        )
        is UpdateState.Downloading -> ListRow(
            title = stringResource(
                Res.string.update_downloading,
                format.percent((found.fraction * PERCENT).toInt().coerceIn(0, PERCENT)),
            ),
            subtitle = stringResource(Res.string.update_downloading_text),
            icon = AppIcon.Download,
            trailing = RowTrailing.Level(found.fraction),
        )
        // From «ثبّت» until Android's installer is done, the row says so, and the button is a turning ring. What
        // becomes of the app is said before the press and after it.
        is UpdateState.Ready -> ListRow(
            title = stringResource(if (row.installing) Res.string.update_installing else Res.string.update_ready),
            subtitle = stringResource(Res.string.update_ready_text, version, row.after.line()),
            icon = AppIcon.Download,
            trailing = if (row.installing) {
                RowTrailing.Busy(still = reducedMotion)
            } else {
                RowTrailing.Button(
                    stringResource(Res.string.update_install),
                    { onIntent(SettingsIntent.Install) },
                    filled = true,
                )
            },
        )
        is UpdateState.Failed -> ListRow(
            title = stringResource(Res.string.update_failed),
            subtitle = stringResource(
                when (found.failure) {
                    UpdateFailure.NoConnection -> Res.string.update_no_connection
                    UpdateFailure.NoSpace -> Res.string.update_no_space
                    UpdateFailure.BadFile -> Res.string.update_bad_file
                    // From the shared words of a failure; the three above are the design's own (U5).
                    UpdateFailure.Service -> Cause.Service.lines().line
                    UpdateFailure.Blocked -> NamedLine.InstallRefused.lines.line
                    UpdateFailure.Unexpected -> Cause.Unexpected.lines().line
                },
            ),
            icon = AppIcon.Warning,
            // An install the phone blocked has its file: the way on is to install, never to fetch again.
            trailing = if (found.failure == UpdateFailure.Blocked) {
                RowTrailing.Button(stringResource(Res.string.update_install), { onIntent(SettingsIntent.Install) })
            } else {
                RowTrailing.Button(stringResource(Res.string.update_retry), { onIntent(SettingsIntent.Download) })
            },
        )
    }
}

/** What becomes of the app once Android has installed its update: said before Android closes it. */
@Composable
private fun AfterInstall.line(): String = stringResource(
    when (this) {
        AfterInstall.OpensAgain -> Res.string.update_after_opens
        AfterInstall.OpensOrNotice -> Res.string.update_after_opens_or_notice
        AfterInstall.OpensOrStays -> Res.string.update_after_opens_or_icon
        AfterInstall.NoticeOpens -> Res.string.update_after_notice
        AfterInstall.StaysClosed -> Res.string.update_after_closed
    },
)

/** «آخر فحص اليوم ٩:٤١ ص», or that the place could not be reached. An older day than yesterday says the hour only. */
@Composable
private fun checked(at: CheckedAt, format: AppFormatter): String = when (at) {
    CheckedAt.Unreachable -> stringResource(Res.string.update_unreachable)
    CheckedAt.Unwell -> stringResource(Res.string.update_unwell)
    is CheckedAt.At -> {
        val day = when (at.day) {
            at.today -> stringResource(Res.string.update_today)
            at.today.minus(1, DateTimeUnit.DAY) -> stringResource(Res.string.update_yesterday)
            else -> ""
        }
        stringResource(Res.string.update_last_check, day, format.clock(at.time.hour, at.time.minute))
            .replace("  ", " ")
    }
}

@Composable
internal fun formatter(): AppFormatter {
    val language = LocalAppLanguage.current
    return remember(language) { AppFormatter(language) }
}

/** The room above and below a group's title (the board's `.sec`). */
internal fun Modifier.sectionSpace(): Modifier = padding(top = Space.s8, bottom = Space.s6)

internal const val PERCENT = 100

/** What the line of «أخبار حسابك» says. */
private fun NewsLine.words(): StringResource = when (this) {
    NewsLine.On -> Res.string.settings_news_on
    NewsLine.Off -> Res.string.settings_news_off
    NewsLine.PhoneRefuses -> Res.string.settings_news_refused
    NewsLine.Failed -> Res.string.settings_news_failed
}
