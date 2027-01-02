package app.albayt.app.shared

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsConsent
import app.albayt.core.analytics.Entry
import app.albayt.core.analytics.UserProperty
import app.albayt.core.domain.Appearance
import app.albayt.core.model.TextForm
import app.albayt.core.navigation.AccountKey
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.navigation.ClipKey
import app.albayt.core.navigation.CollectionKey
import app.albayt.core.navigation.DhikrKey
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
import app.albayt.core.navigation.LiveScheduleKey
import app.albayt.core.navigation.MoonKey
import app.albayt.core.navigation.MoonMonthKey
import app.albayt.core.navigation.MoonRemindersKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.MushafSearchKey
import app.albayt.core.navigation.NoteKey
import app.albayt.core.navigation.PictureKey
import app.albayt.core.navigation.QuranHubKey
import app.albayt.core.navigation.RadioKey
import app.albayt.core.navigation.RadioSettingsKey
import app.albayt.core.navigation.RecitingRequestKey
import app.albayt.core.navigation.RulesKey
import app.albayt.core.navigation.SearchDoor
import app.albayt.core.navigation.SettingsAccountNewsKey
import app.albayt.core.navigation.SettingsAppearanceKey
import app.albayt.core.navigation.SettingsKey
import app.albayt.core.navigation.SettingsMoonKey
import app.albayt.core.navigation.SettingsTextFormKey
import app.albayt.core.navigation.SignInKey
import app.albayt.core.navigation.WallpaperKey
import app.albayt.core.navigation.WallpapersKey
import app.albayt.core.testing.RecordingSink
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Each screen is counted as it comes to the front, by its name and its door (tracking plan, rule 9, Q1 and Q2). */
class ScreenViewsTest {

    private val sent = RecordingSink()
    private val views = ScreenViews(Analytics(sent))

    @Test
    fun the_first_screen_is_reached_by_starting_the_app() {
        views.moved(listOf(HomeKey))
        assertEquals(listOf("screen_view{screen_name=main, from=launch}"), sent.events)
    }

    @Test
    fun a_screen_opened_from_another_names_it_and_the_way_back_is_its_own_door() {
        views.moved(listOf(HomeKey))
        views.moved(listOf(HomeKey, MoonKey))
        views.moved(listOf(HomeKey, MoonKey, MoonMonthKey))
        views.moved(listOf(HomeKey, MoonKey))
        views.moved(listOf(HomeKey))
        assertEquals(
            listOf(
                "screen_view{screen_name=main, from=launch}",
                "screen_view{screen_name=moon, from=main}",
                "screen_view{screen_name=moon_month, from=moon}",
                "screen_view{screen_name=moon, from=back}",
                "screen_view{screen_name=main, from=back}",
            ),
            sent.events,
        )
    }

    @Test
    fun a_screen_drawn_again_is_not_counted_again() {
        views.moved(listOf(HomeKey, AccountKey))
        views.moved(listOf(HomeKey, AccountKey)) // the phone turned, or the app came back to the front
        assertEquals(1, sent.events.size)
    }

    @Test
    fun a_screen_opened_by_a_notification_says_so_once() {
        views.moved(listOf(HomeKey))
        views.through(Entry.Notification) { listOf(HomeKey, MoonKey) }
        views.moved(listOf(HomeKey, MoonKey)) // the same history, seen again by the shell
        views.moved(listOf(HomeKey, MoonKey, MoonMonthKey))
        assertEquals("screen_view{screen_name=moon, from=notification}", sent.events[1])
        assertEquals("screen_view{screen_name=moon_month, from=moon}", sent.events[2])
        assertEquals(3, sent.events.size)
    }

    @Test
    fun a_notification_that_changes_nothing_does_not_mark_the_next_step() {
        views.moved(listOf(HomeKey, MoonKey))
        views.through(Entry.Notification) { listOf(HomeKey, MoonKey) } // already on the page it opens
        views.moved(listOf(HomeKey, MoonKey, MoonMonthKey))
        assertEquals("screen_view{screen_name=moon_month, from=moon}", sent.events.last())
        assertEquals(2, sent.events.size)
    }

    @Test
    fun the_reminders_sheet_is_the_moon_page_reached_from_the_moons_settings() {
        views.moved(listOf(HomeKey, SettingsKey))
        views.moved(listOf(HomeKey, SettingsKey, SettingsMoonKey))
        views.moved(listOf(HomeKey, SettingsKey, SettingsMoonKey, MoonRemindersKey))
        assertEquals("screen_view{screen_name=moon, from=moon_settings}", sent.events.last())
    }

    @Test
    fun the_radios_settings_opened_from_the_settings_are_the_radios_page_reached_from_there() {
        assertEquals("radio", screenName(RadioSettingsKey)?.code)
        views.moved(listOf(HomeKey, AccountKey, SettingsKey))
        views.moved(listOf(HomeKey, AccountKey, SettingsKey, RadioSettingsKey))
        assertEquals("screen_view{screen_name=radio, from=settings}", sent.events.last())
        // Back from the page: الإعدادات again. The sheet's own closing moved no page and sent nothing.
        views.moved(listOf(HomeKey, AccountKey, SettingsKey))
        assertEquals("screen_view{screen_name=settings, from=back}", sent.events.last())
    }

    @Test
    fun a_page_of_settings_says_which_way_in_was_taken() {
        // From الإعدادات, each of the three.
        val settings = listOf(HomeKey, AccountKey, SettingsKey)
        listOf(SettingsAppearanceKey, SettingsTextFormKey, SettingsMoonKey).forEach { page ->
            views.moved(settings)
            views.moved(settings + page)
        }
        // From the place itself: the index's menu, and the month's page of the Moon.
        views.moved(listOf(HomeKey, QuranHubKey))
        views.moved(listOf(HomeKey, QuranHubKey, SettingsTextFormKey))
        views.moved(listOf(HomeKey, MoonKey, MoonMonthKey))
        views.moved(listOf(HomeKey, MoonKey, MoonMonthKey, SettingsMoonKey))
        assertEquals(
            listOf(
                "screen_view{screen_name=appearance_settings, from=settings}",
                "screen_view{screen_name=text_form_settings, from=settings}",
                "screen_view{screen_name=moon_settings, from=settings}",
                "screen_view{screen_name=text_form_settings, from=index}",
                "screen_view{screen_name=moon_settings, from=moon_month}",
            ),
            sent.events.filter { "_settings, " in it },
        )
    }

    @Test
    fun what_a_screen_was_opened_with_is_never_counted() {
        views.moved(listOf(HomeKey, QuranHubKey))
        views.moved(listOf(HomeKey, QuranHubKey, MushafKey(page = 44)))
        views.moved(listOf(HomeKey, QuranHubKey, MushafKey(verseKey = "16:90")))
        views.moved(listOf(HomeKey, QuranHubKey, MushafSearchKey("صبر")))
        assertEquals(
            listOf(
                "screen_view{screen_name=index, from=launch}",
                "screen_view{screen_name=reader, from=index}",
                "screen_view{screen_name=reader, from=reader}",
                "screen_view{screen_name=search, from=reader}",
            ),
            sent.events,
        )
        assertTrue(sent.events.none { "44" in it || "16:90" in it || "صبر" in it })
    }

    @Test
    fun the_search_is_one_screen_whatever_its_key_holds() {
        // The words and the door a search was opened with are the key's own: the screen's name is read from the
        // key's kind alone, and the door is what the history says, not what the key says.
        views.moved(listOf(HomeKey, QuranHubKey))
        val first = MushafSearchKey(from = SearchDoor.Reader)
        views.moved(listOf(HomeKey, QuranHubKey, first))
        views.moved(listOf(HomeKey, QuranHubKey, first, MushafKey(page = 44)))
        views.moved(listOf(HomeKey, QuranHubKey, first, MushafKey(page = 44), MushafSearchKey("صبر", SearchDoor.Index)))
        assertEquals(
            listOf(
                "screen_view{screen_name=index, from=launch}",
                "screen_view{screen_name=search, from=index}",
                "screen_view{screen_name=reader, from=search}",
                "screen_view{screen_name=search, from=reader}",
            ),
            sent.events,
        )
    }

    @Test
    fun a_note_s_page_is_counted_by_its_name_and_its_door_and_never_by_where_the_note_is() {
        views.moved(listOf(HomeKey, QuranHubKey))
        // From the shelf, which is the index's tab; from «المزيد» in the reader; from a collection's page.
        views.moved(listOf(HomeKey, QuranHubKey, NoteKey(surah = 67, fromAyah = 1, toAyah = 5)))
        views.moved(listOf(HomeKey, QuranHubKey))
        views.moved(listOf(HomeKey, QuranHubKey, MushafKey(page = 562)))
        views.moved(listOf(HomeKey, QuranHubKey, MushafKey(page = 562), NoteKey(67, 3, 3)))
        views.moved(listOf(HomeKey, QuranHubKey))
        views.moved(listOf(HomeKey, QuranHubKey, CollectionKey("c")))
        views.moved(listOf(HomeKey, QuranHubKey, CollectionKey("c"), NoteKey(67, 3, 3)))
        assertEquals("note", screenName(NoteKey(67, 1, 5))?.code)
        assertEquals(
            listOf(
                "screen_view{screen_name=note, from=index}",
                "screen_view{screen_name=note, from=reader}",
                "screen_view{screen_name=note, from=collection}",
            ),
            sent.events.filter { "screen_name=note" in it },
        )
        assertTrue(sent.events.none { "67" in it || "562" in it })
    }

    @Test
    fun the_size_of_the_text_is_counted_as_one_of_three_codes() {
        assertEquals("normal", textScaleCode(1f).code)
        assertEquals("normal", textScaleCode(1.15f).code)
        assertEquals("large", textScaleCode(1.3f).code)
        assertEquals("large", textScaleCode(1.5f).code)
        assertEquals("largest", textScaleCode(1.75f).code)
        assertEquals("largest", textScaleCode(2f).code)
    }

    @Test
    fun dhikr_and_the_radios_own_page_are_counted_under_the_plans_names_with_the_door_each_was_reached_through() {
        assertEquals("dhikr", screenName(DhikrKey)?.code)
        assertEquals("radio", screenName(RadioKey)?.code)

        // The main page's row opens ذِكر; the card's words open the radio's page; Back walks out the same way.
        views.moved(listOf(HomeKey))
        views.moved(listOf(HomeKey, DhikrKey))
        views.moved(listOf(HomeKey, DhikrKey, RadioKey))
        views.moved(listOf(HomeKey, DhikrKey))
        views.moved(listOf(HomeKey))
        // From the main page the radio's dock opens the radio's page: through the dock, not from the main page.
        views.through(Entry.Dock) { listOf(HomeKey, RadioKey) }
        assertEquals(
            listOf(
                "screen_view{screen_name=main, from=launch}",
                "screen_view{screen_name=dhikr, from=main}",
                "screen_view{screen_name=radio, from=dhikr}",
                "screen_view{screen_name=dhikr, from=back}",
                "screen_view{screen_name=main, from=back}",
                "screen_view{screen_name=radio, from=dock}",
            ),
            sent.events,
        )

        // «مواعيد البث», the page of every live, is counted under its own name, reached from ذِكر.
        assertEquals("live_schedule", screenName(LiveScheduleKey)?.code)
        views.moved(listOf(HomeKey, DhikrKey))
        views.moved(listOf(HomeKey, DhikrKey, LiveScheduleKey))
        assertEquals("screen_view{screen_name=live_schedule, from=dhikr}", sent.events.last())
        views.moved(listOf(HomeKey, DhikrKey))
        assertEquals("screen_view{screen_name=dhikr, from=back}", sent.events.last())
    }

    @Test
    fun a_page_asked_for_from_outside_is_counted_through_the_door_its_ask_names_and_none_is_assumed() {
        try {
            AppEntry.open(listOf(QuranHubKey), Entry.Shortcut)
            assertEquals(Entry.Shortcut, AppEntry.ask.value?.door)
            AppEntry.open(listOf(MoonKey), Entry.Widget)
            assertEquals(Entry.Widget, AppEntry.ask.value?.door, "a widget does not inherit another ask's door")
            AppEntry.openDownloads()
            assertEquals(Entry.Notification, AppEntry.ask.value?.door, "the downloads' notification opens its page")
            // The account's notices (ADR 0054): each opens the page it is about, over the pages it is reached by.
            AppEntry.openAccount()
            assertEquals(listOf<AppNavKey>(AccountKey), AppEntry.ask.value?.path)
            AppEntry.openRecitingRequest()
            assertEquals(listOf(AccountKey, RecitingRequestKey), AppEntry.ask.value?.path)
            assertEquals(Entry.Notification, AppEntry.ask.value?.door)
            AppEntry.openRequestsToAnswer()
            // For a «مشرف أول» the list's row is in الإعدادات; for an owner it is on the owner's page.
            assertEquals(listOf(AccountKey, SettingsKey, HouseRequestsKey), AppEntry.ask.value?.path)
            assertEquals(listOf(AccountKey, SettingsKey, HouseKey, HouseRequestsKey), AppEntry.ask.value?.ownersPath)
            assertEquals(Entry.Notification, AppEntry.ask.value?.door)
        } finally {
            // The ask is the app's one: none is left for a test that opens the shell.
            AppEntry.reached()
        }
        assertNull(AppEntry.ask.value)

        // The shell counts the page through that door, whichever it is.
        views.moved(listOf(HomeKey))
        Entry.entries.forEach { door ->
            views.through(door) { listOf(HomeKey, MoonKey) }
            views.moved(listOf(HomeKey))
            assertEquals("screen_view{screen_name=moon, from=${door.code}}", sent.events[sent.events.size - 2])
        }
    }

    @Test
    fun the_look_is_said_as_the_plans_user_properties_with_the_text_form_as_one_of_three_codes() {
        val analytics = Analytics(sent)
        usageProperties(Appearance.Dark, scale = 1.3f, form = TextForm.Printed).forEach(analytics::setUserProperty)
        assertEquals(UserProperty.keys, sent.properties.keys.toList(), "every property of the plan, and no other")
        assertEquals("dark", sent.properties["theme"])
        assertEquals("large", sent.properties["text_scale"])
        assertEquals("printed", sent.properties["text_form"], "also for a person who never changed it")
        assertEquals(
            listOf("printed", "with_marks", "plain"),
            TextForm.entries.map { form ->
                usageProperties(Appearance.System, 1f, form).single { it.key == "text_form" }.value
            },
        )
    }

    @Test
    fun nothing_of_the_look_is_said_for_a_person_who_holds_a_role_or_while_the_switch_is_off() {
        val analytics = Analytics(sent)
        val look = usageProperties(Appearance.Light, scale = 1f, form = TextForm.Bare)
        analytics.setHoldsRole(true)
        look.forEach(analytics::setUserProperty)
        assertEquals(emptyMap(), sent.properties, "a person who holds a role")
        analytics.setHoldsRole(false)
        analytics.setConsent(AnalyticsConsent.Denied)
        look.forEach(analytics::setUserProperty)
        assertEquals(emptyMap(), sent.properties, "the switch turned off")
        analytics.setConsent(AnalyticsConsent.Granted)
        look.forEach(analytics::setUserProperty)
        assertEquals("plain", sent.properties["text_form"], "and said again once it is turned on")
    }

    @Test
    fun settings_and_the_account_have_their_own_names() {
        assertEquals("settings", screenName(SettingsKey)?.code)
        assertEquals("account", screenName(AccountKey)?.code)
    }

    /**
     * The pages of an account (tracking plan v3.15). حسابي under the sheet of the sign-in is the screen that asks
     * for an account; the pictures have a name of their own; the rules had theirs.
     */
    @Test
    fun the_owners_pages_have_no_name_and_nothing_is_sent_from_them() {
        val requests = listOf(HouseRequestsKey, HouseRequestKey("sara"))
        val sets = listOf(HousePartsKey, HouseChosenKey("study"), HouseSubjectsKey, HouseAirKey)
        val pages = listOf(HouseKey, HouseAccountsKey, HousePersonKey("48217730"), HouseRecordKey) + requests + sets
        pages.forEach { assertNull(screenName(it), "$it") }
        // Nor has the page of the account's notices: nothing of an account is counted (tracking plan, rule 6).
        assertNull(screenName(SettingsAccountNewsKey))
        // Nor have the wallpapers, until the plan names them.
        assertNull(screenName(WallpapersKey("Paper")))
        assertNull(screenName(WallpaperKey("Door-Dark", dark = true)))
        assertNull(screenName(ClipKey(2, 152)))

        val views = ScreenViews(Analytics(sent))
        views.moved(listOf(HomeKey, AccountKey, SettingsKey))
        val before = sent.events.toList()
        // Into the owner's page, through it and back inside it: no screen is counted.
        views.moved(listOf(HomeKey, AccountKey, SettingsKey, HouseKey))
        views.moved(listOf(HomeKey, AccountKey, SettingsKey, HouseKey, HouseAccountsKey))
        views.moved(listOf(HomeKey, AccountKey, SettingsKey, HouseKey, HouseAccountsKey, HousePersonKey("48217730")))
        views.moved(listOf(HomeKey, AccountKey, SettingsKey, HouseKey, HouseAccountsKey))
        views.moved(listOf(HomeKey, AccountKey, SettingsKey, HouseKey))
        views.moved(listOf(HomeKey, AccountKey, SettingsKey, HouseKey, HouseRecordKey))
        views.moved(listOf(HomeKey, AccountKey, SettingsKey, HouseKey))
        // What the owner sets (O6 to O8), and the people of a part.
        views.moved(listOf(HomeKey, AccountKey, SettingsKey, HouseKey, HousePartsKey))
        views.moved(listOf(HomeKey, AccountKey, SettingsKey, HouseKey, HousePartsKey, HouseChosenKey("study")))
        views.moved(listOf(HomeKey, AccountKey, SettingsKey, HouseKey, HouseSubjectsKey))
        views.moved(listOf(HomeKey, AccountKey, SettingsKey, HouseKey, HouseAirKey))
        views.moved(listOf(HomeKey, AccountKey, SettingsKey, HouseKey))
        // The requests to recite, and one of them (ADR 0054): the pages of those who answer.
        views.moved(listOf(HomeKey, AccountKey, SettingsKey, HouseKey, HouseRequestsKey))
        views.moved(listOf(HomeKey, AccountKey, SettingsKey, HouseKey, HouseRequestsKey, HouseRequestKey("sara")))
        views.moved(listOf(HomeKey, AccountKey, SettingsKey, HouseKey, HouseRequestsKey))
        views.moved(listOf(HomeKey, AccountKey, SettingsKey, HouseKey))
        assertEquals(before, sent.events)
        // Back out of it, to a screen that has a name: the way back, which names no screen.
        views.moved(listOf(HomeKey, AccountKey, SettingsKey))
        assertEquals(before + "screen_view{screen_name=settings, from=back}", sent.events)
    }

    @Test
    fun the_pages_of_an_account_have_their_names_and_the_sign_in_is_counted_as_reached_from_the_main_page() {
        assertEquals("sign_in", screenName(SignInKey)?.code)
        assertEquals("picture", screenName(PictureKey)?.code)
        assertEquals("rules", screenName(RulesKey)?.code)
        // A member's own request to recite (tracking plan v3.17): a screen with a name, opened from حسابي.
        assertEquals("reciting_request", screenName(RecitingRequestKey)?.code)

        val views = ScreenViews(Analytics(sent))
        views.moved(listOf(HomeKey))
        views.moved(listOf(HomeKey, SignInKey))
        views.moved(listOf(HomeKey, SignInKey, PictureKey))
        views.moved(listOf(HomeKey, SignInKey))
        views.moved(listOf(HomeKey, SignInKey, RulesKey))
        views.moved(listOf(HomeKey, SignInKey))
        views.moved(listOf(HomeKey, SignInKey, RecitingRequestKey))
        assertEquals(
            listOf(
                "screen_view{screen_name=main, from=launch}",
                "screen_view{screen_name=sign_in, from=main}",
                "screen_view{screen_name=picture, from=sign_in}",
                "screen_view{screen_name=sign_in, from=back}",
                "screen_view{screen_name=rules, from=sign_in}",
                "screen_view{screen_name=sign_in, from=back}",
                "screen_view{screen_name=reciting_request, from=sign_in}",
            ),
            sent.events,
        )
    }
}
