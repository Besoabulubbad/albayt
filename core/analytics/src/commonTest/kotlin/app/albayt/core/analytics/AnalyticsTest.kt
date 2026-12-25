package app.albayt.core.analytics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AnalyticsTest {

    private class RecordingSink : AnalyticsSink {
        val events = mutableListOf<String>()
        val enabled = mutableListOf<Boolean>()
        override fun log(name: String, params: Map<String, Any>) {
            events += name
        }
        override fun setUserProperty(name: String, value: String) {
            events += "property:$name"
        }
        override fun setCollectionEnabled(enabled: Boolean) {
            this.enabled += enabled
        }
        override fun forgetThisPhone() {
            forgotten++
        }
        var forgotten = 0
    }

    @Test
    fun `collection_is_on_until_the_switch_is_turned_off`() {
        val sink = RecordingSink()
        val analytics = Analytics(sink)
        analytics.log(AnalyticsEvent.WheelBrowse())
        analytics.setUserProperty(UserProperty.Theme(ThemeCode.Dark))
        analytics.setConsent(AnalyticsConsent.Denied)
        analytics.log(AnalyticsEvent.ChatOpen())
        analytics.setUserProperty(UserProperty.SignedIn(true))
        assertEquals(listOf("wheel_browse", "property:theme"), sink.events)
        assertEquals(listOf(true, false), sink.enabled)
    }

    @Test
    fun `turning_the_switch_off_forgets_this_phone_once_and_on_again_resumes`() {
        val sink = RecordingSink()
        val analytics = Analytics(sink)
        analytics.setConsent(AnalyticsConsent.Denied)
        analytics.setConsent(AnalyticsConsent.Denied)
        assertEquals(1, sink.forgotten)
        analytics.log(AnalyticsEvent.StationChange())
        analytics.setConsent(AnalyticsConsent.Granted)
        analytics.log(AnalyticsEvent.StationChange())
        assertEquals(listOf("station_change"), sink.events)
        assertEquals(listOf(true, false, false, true), sink.enabled)
        assertEquals(1, sink.forgotten)
    }

    @Test
    fun `a_phone_that_starts_with_the_switch_off_sends_nothing`() {
        val sink = RecordingSink()
        val analytics = Analytics(sink, AnalyticsConsent.Denied)
        analytics.log(AnalyticsEvent.StationChange())
        assertEquals(emptyList(), sink.events)
        assertEquals(listOf(false), sink.enabled)
        assertEquals(0, sink.forgotten)
    }

    @Test
    fun `names_and_parameters_follow_the_plans_rules`() {
        val name = Regex("[a-z][a-z0-9_]{0,39}")
        allEvents.forEach { event ->
            assertTrue(name.matches(event.name), "bad event name ${event.name}")
            event.params.forEach { (key, value) ->
                assertTrue(name.matches(key), "bad parameter $key in ${event.name}")
                assertTrue(value is Int || (value is String && value.length <= MAX_VALUE), "bad value $value in $event")
                // Only the unlinked zero-result record may carry the query (tracking plan, rule 3).
                val forbidden = if (event.unlinked) FORBIDDEN - "query" else FORBIDDEN
                assertTrue(key !in forbidden, "${event.name} carries forbidden parameter $key")
            }
        }
    }

    @Test
    fun `every_event_has_a_distinct_name_per_type`() {
        val byName = allEvents.groupBy { it.name }.mapValues { (_, events) -> events.map { it::class }.toSet() }
        byName.forEach { (name, types) -> assertEquals(1, types.size, "$name is used by $types") }
    }

    @Test
    fun `an_unlinked_event_never_reaches_the_analytics_sink`() {
        val sink = RecordingSink()
        val unlinked = mutableListOf<Pair<String, Map<String, Any>>>()
        val analytics = Analytics(sink, AnalyticsConsent.Granted) { name, params -> unlinked += name to params }
        val zero = assertNotNull(AnalyticsEvent.SearchZero.of("صبر جميل", "صبر جميل", SearchKind.Text))
        analytics.log(zero)
        analytics.log(AnalyticsEvent.SearchOption(SearchOptionCode.Forms))
        assertEquals(listOf("search_option"), sink.events)
        assertEquals(listOf("search_zero" to mapOf<String, Any>("query" to "صبر جميل")), unlinked)
        assertEquals(listOf("search_zero"), allEvents.filter { it.unlinked }.map { it.name })
    }

    @Test
    fun `nothing_unlinked_is_recorded_once_the_switch_is_off`() {
        val unlinked = mutableListOf<String>()
        val analytics = Analytics(RecordingSink(), AnalyticsConsent.Denied) { name, _ -> unlinked += name }
        analytics.log(assertNotNull(AnalyticsEvent.SearchZero.of("صبر", "صبر", SearchKind.Text)))
        assertEquals(emptyList(), unlinked)
    }

    @Test
    fun `zero_result_words_are_sent_only_under_the_plans_conditions`() {
        fun of(raw: String, normalised: String = raw, kind: SearchKind = SearchKind.Text) =
            AnalyticsEvent.SearchZero.of(raw, normalised, kind)

        // Text searches only: not an advanced search, a reference or a surah's name.
        SearchKind.entries.filter { it != SearchKind.Text }.forEach { assertNull(of("صبر", kind = it), it.code) }
        assertNull(of("رقمي ٠٥٩١٢٣", "رقمي"), "Arabic-Indic digits: nothing is sent, not even the rest")
        assertNull(of("رقمي 0591", "رقمي"), "Latin digits")
        assertNull(of("اسمي ali", "اسمي"), "Latin letters")
        assertNull(of("ب@ريد", "بريد"), "@")
        assertNull(of("ص"), "too short")
        assertNull(of("ص".repeat(51)), "too long")
        assertNull(of("صبر!", "صبر!"), "not letters and spaces")
        assertEquals(
            mapOf<String, Any>("query" to "صبر جميل"),
            of("  صَبْرٌ   جَمِيلٌ ", "  صبر   جميل ", SearchKind.Text)?.params,
            "spaces are collapsed; the normalised form is what is sent",
        )
    }

    @Test
    fun `a_step_belongs_to_a_text_search_only`() {
        assertFailsWith<IllegalArgumentException> {
            AnalyticsEvent.Search(SearchKind.Text, ResultsBucket.Few, SearchFrom.Index)
        }
        assertFailsWith<IllegalArgumentException> {
            AnalyticsEvent.Search(SearchKind.Reference, ResultsBucket.Few, SearchFrom.Index, SearchStepCode.Root)
        }
    }

    @Test
    fun `amounts_fall_in_the_plans_buckets`() {
        assertEquals(
            listOf("0", "1-10", "1-10", "11-100", "11-100", "100+"),
            listOf(0, 1, 10, 11, 100, 101).map { ResultsBucket.of(it).code },
        )
        assertEquals(
            listOf("0-1", "1-5", "1-5", "5-15", "15-45", "15-45", "45+"),
            listOf(0, 1, 4, 5, 15, 44, 45).map { MinutesBucket.of(it).code },
        )
    }

    @Test
    fun `a_person_who_holds_a_role_is_never_counted`() {
        val sink = RecordingSink()
        val unlinked = mutableListOf<String>()
        val analytics = Analytics(sink, AnalyticsConsent.Granted) { name, _ -> unlinked += name }
        analytics.setHoldsRole(true)
        analytics.log(AnalyticsEvent.ChatSend())
        analytics.log(assertNotNull(AnalyticsEvent.SearchZero.of("صبر", "صبر", SearchKind.Text)))
        analytics.setUserProperty(UserProperty.SignedIn(true))
        assertEquals(emptyList(), sink.events)
        assertEquals(emptyList(), unlinked)
        analytics.setHoldsRole(false)
        analytics.log(AnalyticsEvent.ChatSend())
        assertEquals(listOf("chat_send"), sink.events)
        assertEquals(listOf(true, false, true), sink.enabled)
    }

    @Test
    fun `user_properties_carry_codes_only`() {
        val sent = mutableListOf<Pair<String, String>>()
        val sink = object : AnalyticsSink {
            override fun log(name: String, params: Map<String, Any>) = Unit
            override fun setUserProperty(name: String, value: String) {
                sent += name to value
            }
            override fun setCollectionEnabled(enabled: Boolean) = Unit
            override fun forgetThisPhone() = Unit
        }
        val analytics = Analytics(sink, AnalyticsConsent.Granted)
        analytics.setUserProperty(UserProperty.Theme(ThemeCode.System))
        analytics.setUserProperty(UserProperty.TextScale(TextScaleCode.Largest))
        analytics.setUserProperty(UserProperty.TextForm(TextFormCode.WithMarks))
        analytics.setUserProperty(UserProperty.SignedIn(false))
        LockedPlace.entries.forEach { analytics.setUserProperty(UserProperty.Open(it, open = it == LockedPlace.Study)) }
        assertEquals(
            listOf(
                "theme" to "system",
                "text_scale" to "largest",
                "text_form" to "with_marks",
                "signed_in" to "no",
                "open_diyaa" to "no",
                "open_furqan" to "no",
                "open_study" to "yes",
            ),
            sent,
        )
        assertEquals(UserProperty.keys, sent.map { it.first })
    }

    @Test
    fun `no_event_uses_a_name_Firebase_keeps_for_itself`() {
        val ours = allEvents.map { it.name }.toSet()
        assertEquals(emptySet(), ours intersect FIREBASE_RESERVED, "Firebase drops an event with a reserved name")
        assertTrue(ours.none { name -> FIREBASE_PREFIXES.any(name::startsWith) }, "a reserved prefix is used")
        val keys = allEvents.flatMap { it.params.keys }.toSet() + UserProperty.keys
        assertTrue(keys.none { key -> FIREBASE_PREFIXES.any(key::startsWith) }, "a reserved prefix is used")
    }

    @Test
    fun `nothing_says_what_is_read_or_where_the_person_is`() {
        val names = allEvents.flatMap { it.params.keys }.toSet() + UserProperty.keys
        assertEquals(emptySet(), names intersect NEVER_SENT, "tracking plan, rules 2 to 4 and 6")
    }

    @Test
    fun `every name and value fits what Firebase takes`() {
        // Firebase: an event's or a parameter's name up to 40, a text value up to 100; a property's name up to 24 and
        // its value up to 36. Longer ones are dropped or cut without a word.
        allEvents.filterNot { it.unlinked }.forEach { event ->
            assertTrue(event.name.length <= EVENT_NAME, event.name)
            event.params.forEach { (key, value) ->
                assertTrue(key.length <= EVENT_NAME, "${event.name}.$key")
                assertTrue(value.toString().length <= TEXT_VALUE, "${event.name}.$key")
            }
        }
        val properties = listOf(
            UserProperty.Theme(ThemeCode.System),
            UserProperty.TextScale(TextScaleCode.Largest),
            UserProperty.SignedIn(false),
        ) + TextFormCode.entries.map { UserProperty.TextForm(it) } +
            LockedPlace.entries.map { UserProperty.Open(it, open = true) }
        properties.forEach { property ->
            assertTrue(property.key.length <= PROPERTY_NAME, property.key)
            assertTrue(property.value.length <= PROPERTY_VALUE, property.key)
        }
        assertEquals(UserProperty.keys.toSet(), properties.map { it.key }.toSet())
    }

    private companion object {
        const val MAX_VALUE = 40

        /** Tracking plan: nothing about what is read (3), no place (4), no role and nobody else (2, 6). */
        val NEVER_SENT = setOf(
            "surah", "ayah", "page", "last_page", "pages", "pages_bucket", "juz", "hizb", "quarter", "subject",
            "city", "country", "timezone", "location", "location_source", "role", "staff", "target_user",
        )

        /** Names Firebase Analytics collects by itself; an app event with one of them is dropped. */
        val FIREBASE_RESERVED = setOf(
            "ad_activeview", "ad_click", "ad_exposure", "ad_impression", "ad_query", "ad_reward",
            "adunit_exposure", "app_background", "app_clear_data", "app_exception", "app_remove",
            "app_store_refund", "app_store_subscription_cancel", "app_store_subscription_convert",
            "app_store_subscription_renew", "app_update", "app_upgrade", "dynamic_link_app_open",
            "dynamic_link_app_update", "dynamic_link_first_open", "error", "firebase_campaign", "first_open",
            "first_visit", "in_app_purchase", "notification_dismiss", "notification_foreground",
            "notification_open", "notification_receive", "os_update", "session_start",
            "session_start_with_rollout", "user_engagement",
        )
        val FIREBASE_PREFIXES = listOf("firebase_", "google_", "ga_")

        /** ADR 0008: no identity, no free text, no exact location. */
        val FORBIDDEN = setOf(
            "query", "text", "word", "root", "lemma", "verse", "verse_key", "ayah_text", "name", "email",
            "user_id", "uid", "lat", "lng", "latitude", "longitude", "note", "collection_name",
        )
    }
}

private const val EVENT_NAME = 40
private const val TEXT_VALUE = 100
private const val PROPERTY_NAME = 24
private const val PROPERTY_VALUE = 36
