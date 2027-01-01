package app.albayt.feature.account

import app.albayt.core.analytics.Analytics
import app.albayt.core.common.AppClock
import app.albayt.core.common.Cause
import app.albayt.core.data.MonthCountStore
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.Appearance
import app.albayt.core.domain.ChosenMoment
import app.albayt.core.domain.DailyReadingStore
import app.albayt.core.domain.DailyRules
import app.albayt.core.domain.DeviceRadioChoices
import app.albayt.core.domain.Look
import app.albayt.core.domain.MonthCountChoice
import app.albayt.core.domain.MoonReminderKind
import app.albayt.core.domain.MoonReminderSettings
import app.albayt.core.live.Role
import app.albayt.core.localization.AppLanguage
import app.albayt.core.localization.LanguageChoice
import app.albayt.core.model.MonthCount
import app.albayt.core.model.SleepTimer
import app.albayt.core.model.TextForm
import app.albayt.core.navigation.DailyTimesKey
import app.albayt.core.navigation.HouseAccountsKey
import app.albayt.core.navigation.HouseKey
import app.albayt.core.navigation.HouseRequestsKey
import app.albayt.core.navigation.RadioSettingsKey
import app.albayt.core.navigation.SettingsAccountNewsKey
import app.albayt.core.navigation.SettingsAppearanceKey
import app.albayt.core.navigation.SettingsMoonKey
import app.albayt.core.navigation.SettingsTextFormKey
import app.albayt.core.navigation.WallpapersKey
import app.albayt.core.navigation.WhatWeKeepKey
import app.albayt.core.platform.AfterInstall
import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.CheckOutcome
import app.albayt.core.platform.InstallStart
import app.albayt.core.platform.LastCheck
import app.albayt.core.platform.NoAppUpdates
import app.albayt.core.platform.NoReminders
import app.albayt.core.platform.Reminder
import app.albayt.core.platform.ReminderChannel
import app.albayt.core.platform.Reminders
import app.albayt.core.platform.UpdateState
import app.albayt.core.realtime.House
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.Notices
import app.albayt.core.realtime.NoticesState
import app.albayt.core.realtime.RecitingRequests
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * الإعدادات over the real settings (kept in memory here) and an updater the test moves by hand: what its rows say,
 * where they lead, and the update. The settings themselves are changed on their pages ([SettingsPagesViewModelTest]).
 */
class SettingsViewModelTest {

    private val running = AppVersion(1000, "0.1.0")
    private val release = AppRelease(AppVersion(1001, "0.1.1"), "https://example.org/a.apk", 10, "a".repeat(64), "", 0)
    private val preferences = Prefs()
    private val sent = RecordingSink()
    private val updates = HandUpdater(running)

    // 06:41 in UTC is 09:41 in Amman.
    private val clock = object : AppClock {
        override val timeZone: TimeZone = TimeZone.of("Asia/Amman")
        override fun now(): Instant = Instant.parse("2026-12-23T06:41:00Z")
    }

    private val can = object : Reminders {
        override val supported = true
        override fun replace(channel: ReminderChannel, reminders: List<Reminder>) = Unit
    }

    private val language = object : LanguageChoice {
        override val language = MutableStateFlow(AppLanguage.Arabic)
        override val asks = MutableStateFlow(false)
        override fun choose(language: AppLanguage) {
            this.language.value = language
        }
    }

    @Test
    fun the_language_is_chosen_on_the_page_and_the_page_says_the_one_that_is() = runAppTest {
        val settings = viewModel()
        assertEquals(AppLanguage.Arabic, settings.state.value.language)
        settings.onIntent(SettingsIntent.ChooseLanguage(AppLanguage.English))
        testScheduler.runCurrent()
        assertEquals(AppLanguage.English, language.language.value)
        assertEquals(AppLanguage.English, settings.state.value.language)
    }

    /** Over a build with no service, as every published build is, unless the test gives a [session] or a [house]. */
    private fun viewModel(
        updates: AppUpdates = this.updates,
        reminders: Reminders = NoReminders,
        session: Session = NoService.session,
        house: House = NoService.house,
        requests: RecitingRequests = NoService.requests,
        notices: Notices = NoService.notices,
    ) = SettingsViewModel(
        AppSettings(preferences),
        updates,
        clock,
        MonthCountChoice(MonthCountStore(preferences)),
        MoonReminderSettings(preferences),
        Analytics(sent),
        reminders,
        DeviceRadioChoices(preferences),
        session,
        house,
        requests,
        notices,
        language,
        daily = DailyReadingStore(preferences),
    )

    // ---- The privacy row's line follows who is there

    @Test
    fun the_privacy_row_speaks_of_an_account_only_to_a_signed_in_person() = runAppTest {
        assertFalse(viewModel().state.value.signedIn, "a build with no service has nobody signed in")

        val phone = StandInHouse().phone("this-phone")
        val settings = viewModel(session = phone.session)
        assertFalse(settings.state.value.signedIn, "a visitor, in a build that has a way in")
        phone.signInAs(Cast.sara)
        testScheduler.runCurrent()
        assertTrue(settings.state.value.signedIn)
        assertTrue(viewModel(session = phone.session).state.value.signedIn, "from the page's first frame")
        phone.session.signOut()
        testScheduler.runCurrent()
        assertFalse(settings.state.value.signedIn)
    }

    // ---- The row on top (O1): for an owner and a «مشرف أول», and for nobody else

    @Test
    fun a_build_with_no_service_has_no_row_on_top_and_opens_nothing_of_the_owners_page() = runAppTest {
        val settings = viewModel()
        assertNull(settings.state.value.house)
        testScheduler.runCurrent()
        assertNull(settings.state.value.house, "every published build")
        settings.effects.test {
            settings.onIntent(SettingsIntent.OpenHouse)
            settings.onIntent(SettingsIntent.OpenWhatWeKeep)
            assertEquals(SettingsEffect.Open(WhatWeKeepKey), awaitItem(), "the row that is not there opened nothing")
        }
    }

    @Test
    fun the_row_on_top_is_there_for_each_role_that_has_one_from_the_pages_first_frame() = runAppTest {
        val expected = mapOf(
            Cast.topOwner to HouseWay.Owner,
            Cast.owner to HouseWay.Owner,
            Cast.seniorModerator to HouseWay.Roles,
            Cast.otherSeniorModerator to HouseWay.Roles,
            Cast.moderator to null,
            Cast.reciter to null,
            Cast.sara to null,
        )
        for ((person, way) in expected) {
            val phone = StandInHouse().phone("this-phone")
            assertNull(viewModel(session = phone.session, house = phone.house).state.value.house, "a visitor")
            phone.signInAs(person)
            val settings = viewModel(session = phone.session, house = phone.house)
            assertEquals(way, settings.state.value.house, "${person.role}, before anything is collected")
            testScheduler.runCurrent()
            assertEquals(way, settings.state.value.house, "${person.role}")
        }
    }

    @Test
    fun an_owners_row_opens_the_owners_page_and_a_senior_moderators_opens_the_search() = runAppTest {
        val house = StandInHouse()
        val owner = house.phone("an-owner").also { it.signInAs(Cast.owner) }
        val senior = house.phone("a-senior").also { it.signInAs(Cast.seniorModerator) }
        viewModel(session = owner.session, house = owner.house).let { settings ->
            settings.effects.test {
                settings.onIntent(SettingsIntent.OpenHouse)
                assertEquals(SettingsEffect.Open(HouseKey), awaitItem())
            }
        }
        viewModel(session = senior.session, house = senior.house).let { settings ->
            settings.effects.test {
                settings.onIntent(SettingsIntent.OpenHouse)
                assertEquals(SettingsEffect.Open(HouseAccountsKey), awaitItem(), "he never sees the owner's page")
            }
        }
    }

    @Test
    fun the_row_comes_and_goes_as_the_persons_role_is_given_and_taken_by_someone_else() = runAppTest {
        val house = StandInHouse()
        val owner = house.phone("an-owner").also { it.signInAs(Cast.owner) }
        val phone = house.phone("this-phone").also { it.signInAs(Cast.moderator) }
        val settings = viewModel(session = phone.session, house = phone.house)
        testScheduler.runCurrent()
        assertNull(settings.state.value.house, "a «مشرف» has no row")

        owner.house.setRole(Cast.moderator.id, Role.SeniorModerator)
        testScheduler.runCurrent()
        assertEquals(HouseWay.Roles, settings.state.value.house, "given while the page is open")

        owner.house.setRole(Cast.moderator.id, Role.Member)
        testScheduler.runCurrent()
        assertNull(settings.state.value.house, "taken while the page is open")
        settings.effects.test {
            settings.onIntent(SettingsIntent.OpenHouse)
            settings.onIntent(SettingsIntent.Back)
            assertEquals(SettingsEffect.Back, awaitItem(), "the row that went opened nothing")
        }

        // Signed out: nothing of it stays.
        owner.house.setRole(Cast.moderator.id, Role.SeniorModerator)
        testScheduler.runCurrent()
        assertEquals(HouseWay.Roles, settings.state.value.house)
        phone.session.signOut()
        testScheduler.runCurrent()
        assertNull(settings.state.value.house)
    }

    // ---- «أخبار حسابك», for a signed-in person where the service tells phones

    @Test
    fun the_news_row_is_a_signed_in_persons_where_phones_are_told_and_its_line_says_how_it_stands() = runAppTest {
        assertNull(viewModel().state.value.news, "every published build: nothing tells its phones")
        val phone = StandInHouse().phone("this-phone")
        val settings = viewModel(session = phone.session, notices = phone.notices)
        testScheduler.runCurrent()
        assertNull(settings.state.value.news, "a visitor is told of no account")
        settings.effects.test {
            settings.onIntent(SettingsIntent.OpenNews)
            expectNoEvents()
        }

        phone.signInAs(Cast.sara)
        testScheduler.runCurrent()
        assertEquals(NewsLine.On, settings.state.value.news)
        // A page made anew has the row from its first frame.
        assertEquals(NewsLine.On, viewModel(session = phone.session, notices = phone.notices).state.value.news)
        settings.effects.test {
            settings.onIntent(SettingsIntent.OpenNews)
            assertEquals(SettingsEffect.Open(SettingsAccountNewsKey), awaitItem())
        }
        assertTrue(sent.events.isEmpty(), "the row counts nothing")

        phone.notices.want(false)
        testScheduler.runCurrent()
        assertEquals(NewsLine.Off, settings.state.value.news)
        phone.notices.want(true)
        phone.allowsNotices = false
        phone.notices.leaveAnswered()
        testScheduler.runCurrent()
        assertEquals(NewsLine.PhoneRefuses, settings.state.value.news)

        phone.session.signOut()
        testScheduler.runCurrent()
        assertNull(settings.state.value.news)
    }

    @Test
    fun the_news_row_says_when_the_service_could_not_be_given_this_phone() = runAppTest {
        val told = MutableStateFlow<NoticesState>(
            NoticesState.Here(wanted = true, allowed = true, failed = Cause.Service),
        )
        val notices = object : Notices by NoService.notices {
            override val state = told
        }
        val settings = viewModel(notices = notices)
        assertEquals(NewsLine.Failed, settings.state.value.news)
        // Off, and then not allowed, are said before a failure: they are why nothing is given at all.
        told.value = NoticesState.Here(wanted = false, allowed = false, failed = Cause.Service)
        testScheduler.runCurrent()
        assertEquals(NewsLine.Off, settings.state.value.news)
        told.value = NoticesState.Here(wanted = true, allowed = false)
        testScheduler.runCurrent()
        assertEquals(NewsLine.PhoneRefuses, settings.state.value.news)
    }

    // ---- «طلبات التلاوة», for one who answers them and has no owner's page

    @Test
    fun the_requests_row_is_a_senior_moderators_alone_with_how_many_wait_and_it_opens_the_list() = runAppTest {
        val house = StandInHouse()
        house.asks(Cast.sara)
        house.asks(Cast.nour)
        val expected = mapOf(
            // An owner finds the requests on the owner's page.
            Cast.topOwner to null,
            Cast.owner to null,
            Cast.seniorModerator to 2,
            Cast.moderator to null,
            Cast.reciter to null,
            Cast.omar to null,
        )
        for ((person, waiting) in expected) {
            val phone = house.phoneOf(person)
            val settings = viewModel(session = phone.session, house = phone.house, requests = phone.requests)
            assertEquals(waiting, settings.state.value.requests, "${person.role}, before anything is collected")
            testScheduler.runCurrent()
            assertEquals(waiting, settings.state.value.requests, "${person.role}")
        }
        assertNull(viewModel().state.value.requests, "every published build")

        val senior = house.phoneOf(Cast.seniorModerator, "the-senior")
        val asked = AskedRequests(senior.requests)
        val settings = viewModel(session = senior.session, house = senior.house, requests = asked)
        testScheduler.runCurrent()
        settings.effects.test {
            settings.onIntent(SettingsIntent.OpenRequests)
            assertEquals(SettingsEffect.Open(HouseRequestsKey), awaitItem())
        }
        // An answered request no longer waits; one more sent does.
        senior.requests.decline(Cast.sara.id)
        testScheduler.runCurrent()
        assertEquals(1, settings.state.value.requests)
        // The role taken: the row goes, and opens nothing.
        house.phoneOf(Cast.owner, "an-owner").house.setRole(Cast.seniorModerator.id, Role.Member)
        testScheduler.runCurrent()
        assertNull(settings.state.value.requests)
        settings.effects.test {
            settings.onIntent(SettingsIntent.OpenRequests)
            settings.onIntent(SettingsIntent.Back)
            assertEquals(SettingsEffect.Back, awaitItem(), "the row that went opened nothing")
        }
    }

    @Test
    fun an_owner_in_a_build_with_no_owners_page_finds_the_requests_in_the_settings() = runAppTest {
        // The requests are served and the owner's page is not: the row stands where the person can reach it.
        val house = StandInHouse()
        house.asks(Cast.sara)
        val owner = house.phoneOf(Cast.owner)
        val settings = viewModel(session = owner.session, house = NoService.house, requests = owner.requests)
        assertNull(settings.state.value.house)
        assertEquals(1, settings.state.value.requests)
    }

    // ---- What each row's line is made of

    @Test
    fun nothing_is_shown_before_the_settings_are_read_and_then_every_row_has_its_start() = runAppTest {
        val viewModel = viewModel(reminders = can)
        assertNull(viewModel.state.value.look, "nothing is shown before it is read")
        testScheduler.runCurrent()
        val state = viewModel.state.value
        assertEquals(Look(Appearance.System, 1f), state.look)
        assertEquals(TextForm.Printed, state.textForm, "the printed shape, until chosen")
        assertEquals(MonthCount.Crescent, state.monthCount, "the app's own count, until chosen")
        assertEquals(false, state.moonReminders, "every reminder is off until turned on")
        assertEquals(SleepTimer.Off, state.radioTimer, "the radio's timer is off until chosen")
        assertEquals(false, state.radioAutoplay, "and it does not start by itself until that is turned on")
        assertEquals(false, state.earlyVersions)
    }

    @Test
    fun a_row_follows_what_its_page_changed() = runAppTest {
        val viewModel = viewModel(reminders = can)
        testScheduler.runCurrent()
        // Each is changed where its own page changes it: the settings kept on the device.
        val settings = AppSettings(preferences)
        settings.setAppearance(Appearance.Dark)
        settings.setTextScale(1.3f)
        settings.setTextForm(TextForm.Bare)
        MonthCountChoice(MonthCountStore(preferences)).choose(MonthCount.FullMoon)
        testScheduler.runCurrent()
        val state = viewModel.state.value
        assertEquals(Look(Appearance.Dark, 1.3f, TextForm.Bare), state.look)
        assertEquals(TextForm.Bare, state.textForm)
        assertEquals(MonthCount.FullMoon, state.monthCount)

        // Another start of the app finds what was chosen.
        val again = viewModel(reminders = can)
        testScheduler.runCurrent()
        assertEquals(state.copy(update = again.state.value.update), again.state.value)
    }

    @Test
    fun the_moons_row_says_whether_it_reminds_of_anything() = runAppTest {
        val asked = MoonReminderSettings(preferences)
        val viewModel = viewModel(reminders = can)
        testScheduler.runCurrent()
        assertEquals(false, viewModel.state.value.moonReminders)

        // One of the three kinds is a reminder.
        asked.set(MoonReminderKind.FullMoon, on = true)
        testScheduler.runCurrent()
        assertEquals(true, viewModel.state.value.moonReminders)
        asked.set(MoonReminderKind.FullMoon, on = false)
        testScheduler.runCurrent()
        assertEquals(false, viewModel.state.value.moonReminders)

        // So is the bell of a notable moment.
        asked.choose(ChosenMoment("moment", clock.now(), "القمر قرب المشتري", "الأحد ٢٧ ديسمبر"))
        testScheduler.runCurrent()
        assertEquals(true, viewModel.state.value.moonReminders)
        asked.drop("moment")
        testScheduler.runCurrent()
        assertEquals(false, viewModel.state.value.moonReminders)
    }

    @Test
    fun the_daily_readings_row_names_the_recitations_that_are_on_and_opens_their_page() = runAppTest {
        val reading = DailyReadingStore(preferences)
        val viewModel = viewModel()
        testScheduler.runCurrent()
        assertEquals(DailyRules.standing.map { it.id }, viewModel.state.value.dailyTimes.map { it.id })

        reading.update { kept -> kept.copy(times = kept.times.map { it.copy(on = it.id != DailyRules.MORNING) }) }
        testScheduler.runCurrent()
        assertEquals(listOf(DailyRules.DAWN, DailyRules.EVENING), viewModel.state.value.dailyTimes.map { it.id })

        reading.update { kept -> kept.copy(times = kept.times.map { it.copy(on = false) }) }
        testScheduler.runCurrent()
        assertEquals(emptyList(), viewModel.state.value.dailyTimes)

        viewModel.effects.test {
            viewModel.onIntent(SettingsIntent.OpenDaily)
            assertEquals(SettingsEffect.Open(DailyTimesKey), awaitItem())
        }
        assertTrue(sent.events.isEmpty(), "nothing of the reading is counted")
    }

    @Test
    fun the_radios_row_says_its_timer_and_whether_it_starts_with_dhikr_as_the_radios_settings_keep_them() =
        runAppTest {
            // The radio's own settings are what changes them: its sheet writes through these.
            val radio = DeviceRadioChoices(preferences)
            val viewModel = viewModel()
            testScheduler.runCurrent()

            // Every choice of the timer, with the switch off and with it on.
            listOf(false, true).forEach { autoplay ->
                radio.setAutoplay(autoplay)
                SleepTimer.entries.forEach { timer ->
                    radio.setSleepTimer(timer)
                    testScheduler.runCurrent()
                    assertEquals(timer, viewModel.state.value.radioTimer)
                    assertEquals(autoplay, viewModel.state.value.radioAutoplay)
                }
            }

            // Another start of the app finds what was chosen: the last timer, and the switch on.
            val again = viewModel()
            testScheduler.runCurrent()
            assertEquals(SleepTimer.Sixty, again.state.value.radioTimer)
            assertEquals(true, again.state.value.radioAutoplay)
            assertTrue(sent.events.isEmpty(), "the row counts nothing: the radio's own sheet counts its switch")
        }

    @Test
    fun a_build_that_cannot_remind_says_nothing_of_reminders() = runAppTest {
        MoonReminderSettings(preferences).set(MoonReminderKind.Crescent, on = true)
        val viewModel = viewModel()
        testScheduler.runCurrent()
        assertNull(viewModel.state.value.moonReminders)
    }

    @Test
    fun each_row_opens_its_page() = runAppTest {
        val viewModel = viewModel()
        viewModel.effects.test {
            viewModel.onIntent(SettingsIntent.OpenAppearance)
            assertEquals(SettingsEffect.Open(SettingsAppearanceKey), awaitItem())
            viewModel.onIntent(SettingsIntent.OpenTextForm)
            assertEquals(SettingsEffect.Open(SettingsTextFormKey), awaitItem())
            viewModel.onIntent(SettingsIntent.OpenWallpapers)
            assertEquals(SettingsEffect.Open(WallpapersKey()), awaitItem())
            viewModel.onIntent(SettingsIntent.OpenMoon)
            assertEquals(SettingsEffect.Open(SettingsMoonKey), awaitItem())
            // «الإذاعة» opens the radio's own page with its settings over it, not a page of الإعدادات.
            viewModel.onIntent(SettingsIntent.OpenRadio)
            assertEquals(SettingsEffect.Open(RadioSettingsKey), awaitItem())
            viewModel.onIntent(SettingsIntent.OpenWhatWeKeep)
            assertEquals(SettingsEffect.Open(WhatWeKeepKey), awaitItem())
        }
        assertTrue(sent.events.isEmpty(), "opening a page changes no setting")
    }

    // ---- The update, which stays on this page

    @Test
    fun early_versions_are_counted_when_they_change_and_not_when_chosen_again() = runAppTest {
        val viewModel = viewModel()
        testScheduler.runCurrent()
        viewModel.onIntent(SettingsIntent.ChooseEarlyVersions(false))
        testScheduler.runCurrent()
        assertTrue(sent.events.isEmpty(), sent.events.toString())
        viewModel.onIntent(SettingsIntent.ChooseEarlyVersions(true))
        testScheduler.runCurrent()
        assertEquals(listOf("setting_change{setting=early_versions, value=on}"), sent.events)
    }

    @Test
    fun the_updates_row_follows_the_update_through_its_states() = runAppTest {
        val viewModel = viewModel()
        testScheduler.runCurrent()
        assertEquals(UpdateRow(running, selfUpdating = true), viewModel.state.value.update)

        viewModel.onIntent(SettingsIntent.CheckNow)
        testScheduler.runCurrent()
        assertEquals(1, updates.checks)

        updates.checking.value = true
        testScheduler.runCurrent()
        assertEquals(true, viewModel.state.value.update.checking)

        updates.checking.value = false
        updates.lastCheck.value = LastCheck(clock.now())
        testScheduler.runCurrent()
        val today = LocalDate(2026, 12, 23)
        assertEquals(CheckedAt.At(LocalTime(9, 41), today, today), viewModel.state.value.update.checked)

        updates.lastCheck.value = LastCheck(clock.now(), Cause.Offline)
        testScheduler.runCurrent()
        assertEquals(CheckedAt.Unreachable, viewModel.state.value.update.checked)

        updates.lastCheck.value = LastCheck(clock.now(), Cause.Service)
        testScheduler.runCurrent()
        assertEquals(CheckedAt.Unwell, viewModel.state.value.update.checked)

        updates.state.value = UpdateState.Available(release, required = false)
        testScheduler.runCurrent()
        assertEquals(UpdateState.Available(release, required = false), viewModel.state.value.update.update)
    }

    @Test
    fun early_versions_are_off_until_chosen_and_each_change_asks_at_once() = runAppTest {
        val viewModel = viewModel()
        testScheduler.runCurrent()
        assertEquals(false, viewModel.state.value.earlyVersions)

        viewModel.onIntent(SettingsIntent.ChooseEarlyVersions(true))
        testScheduler.runCurrent()
        assertEquals(true, viewModel.state.value.earlyVersions)
        assertEquals(1, updates.checks, "turned on, it asks the earlier place at once")

        viewModel.onIntent(SettingsIntent.ChooseEarlyVersions(false))
        testScheduler.runCurrent()
        assertEquals(false, viewModel.state.value.earlyVersions)
        assertEquals(2, updates.checks, "turned off, what was heard of only there is taken back at once")

        // Another start of the app finds what was chosen.
        viewModel.onIntent(SettingsIntent.ChooseEarlyVersions(true))
        testScheduler.runCurrent()
        val again = viewModel()
        assertNull(again.state.value.look, "the switch is drawn once, with the rest")
        testScheduler.runCurrent()
        assertEquals(true, again.state.value.earlyVersions)
    }

    @Test
    fun being_told_of_updates_is_kept_as_chosen_and_asks_first_where_the_phone_does_not_allow_it() = runAppTest {
        val viewModel = viewModel()
        testScheduler.runCurrent()
        assertNull(viewModel.state.value.updateNotices, "nobody chose yet: the switch follows the phone")

        // Off is kept at once, whatever the phone says.
        viewModel.onIntent(SettingsIntent.ChooseUpdateNotices(on = false, phoneAllows = true))
        testScheduler.runCurrent()
        assertEquals(false, viewModel.state.value.updateNotices)

        viewModel.effects.test {
            // On, while the phone does not let the app notify: the sheet asks first, and nothing is kept yet.
            viewModel.onIntent(SettingsIntent.ChooseUpdateNotices(on = true, phoneAllows = false))
            assertEquals(SettingsEffect.AskNotifyLeave, awaitItem())
            testScheduler.runCurrent()
            assertEquals(false, viewModel.state.value.updateNotices)

            // «اسمح» keeps it; the phone's question is the shell's to open.
            viewModel.onIntent(SettingsIntent.AllowUpdateNotices)
            testScheduler.runCurrent()
            assertEquals(true, viewModel.state.value.updateNotices)

            // Where the phone still refuses, the row's button leads to its settings.
            viewModel.onIntent(SettingsIntent.OpenNotifySettings)
            assertEquals(SettingsEffect.OpenNotifySettings, awaitItem())
        }

        // On, where the phone allows it, asks nothing.
        viewModel.onIntent(SettingsIntent.ChooseUpdateNotices(on = false, phoneAllows = true))
        viewModel.onIntent(SettingsIntent.ChooseUpdateNotices(on = true, phoneAllows = true))
        testScheduler.runCurrent()
        assertEquals(true, viewModel.state.value.updateNotices)
        // Another start of the app finds what was chosen, and nothing of it is counted.
        val again = viewModel()
        testScheduler.runCurrent()
        assertEquals(true, again.state.value.updateNotices)
        assertTrue(sent.events.isEmpty(), sent.events.toString())
    }

    @Test
    fun fetching_and_installing_are_the_shells_to_do_and_back_leaves() = runAppTest {
        val viewModel = viewModel()
        viewModel.effects.test {
            viewModel.onIntent(SettingsIntent.Download)
            assertEquals(SettingsEffect.Download, awaitItem())
            viewModel.onIntent(SettingsIntent.Install)
            assertEquals(SettingsEffect.Install, awaitItem())
            viewModel.onIntent(SettingsIntent.Back)
            assertEquals(SettingsEffect.Back, awaitItem())
        }
        assertEquals(0, updates.downloads, "the first time, the shell also asks for leave to notify")
        assertEquals(0, updates.installs, "the first time, the sheet before Android's question comes first")
    }

    @Test
    fun the_row_says_it_is_installing_for_as_long_as_androids_installer_has_the_update() = runAppTest {
        val viewModel = viewModel()
        testScheduler.runCurrent()
        assertEquals(false, viewModel.state.value.update.installing)
        updates.installing.value = true
        testScheduler.runCurrent()
        assertEquals(true, viewModel.state.value.update.installing)
        // The person closes Android's question: «ثبّت» is back.
        updates.installing.value = false
        testScheduler.runCurrent()
        assertEquals(false, viewModel.state.value.update.installing)
    }

    @Test
    fun the_row_holds_what_becomes_of_the_app_after_the_install_as_the_phone_stands() = runAppTest {
        val viewModel = viewModel()
        AfterInstall.entries.forEach { after ->
            updates.afterInstall.value = after
            testScheduler.runCurrent()
            assertEquals(after, viewModel.state.value.update.after)
        }
    }

    @Test
    fun a_copy_that_its_store_updates_shows_its_version_only() = runAppTest {
        val viewModel = viewModel(NoAppUpdates(running))
        testScheduler.runCurrent()
        assertEquals(UpdateRow(running, selfUpdating = false), viewModel.state.value.update)
    }

    /** Preferences in memory. */
    private class Prefs : PreferencesRepository {
        private val values = MutableStateFlow<Map<String, String>>(emptyMap())
        override fun observe(key: String): Flow<String?> = values.map { it[key] }
        override suspend fun put(key: String, value: String) {
            values.value = values.value + (key to value)
        }
        override suspend fun remove(key: String) {
            values.value = values.value - key
        }
    }

    private class HandUpdater(override val running: AppVersion) : AppUpdates {
        override val supported = true
        override val state = MutableStateFlow<UpdateState>(UpdateState.UpToDate)
        override val checking = MutableStateFlow(false)
        override val installing = MutableStateFlow(false)
        override val afterInstall = MutableStateFlow(AfterInstall.StaysClosed)
        override val lastCheck = MutableStateFlow<LastCheck?>(null)
        var checks = 0
        var downloads = 0
        var installs = 0

        override suspend fun check(): CheckOutcome {
            checks++
            return CheckOutcome.UpToDate
        }

        override fun download() {
            downloads++
        }

        override fun install(): InstallStart {
            installs++
            return InstallStart.Started
        }

        override fun openInstallPermission() = Unit
        override val installAsked = MutableStateFlow(false)
        override fun installTaken() = Unit
    }
}
