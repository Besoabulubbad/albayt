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
    }

    @Test
    fun `nothing_is_sent_before_consent_or_after_a_denial`() {
        val sink = RecordingSink()
        val analytics = Analytics(sink)
        analytics.log(AnalyticsEvent.WheelBrowse())
        analytics.setUserProperty(UserProperty.Theme, "dark")
        analytics.setConsent(AnalyticsConsent.Denied)
        analytics.log(AnalyticsEvent.ChatOpen())
        assertEquals(emptyList(), sink.events)
        assertEquals(listOf(false, false), sink.enabled)
    }

    @Test
    fun `events_flow_only_while_consent_is_granted`() {
        val sink = RecordingSink()
        val analytics = Analytics(sink)
        analytics.setConsent(AnalyticsConsent.Granted)
        analytics.log(AnalyticsEvent.StationChange())
        analytics.setConsent(AnalyticsConsent.Denied)
        analytics.log(AnalyticsEvent.StationChange())
        assertEquals(listOf("station_change"), sink.events)
        assertEquals(listOf(false, true, false), sink.enabled)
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
    fun `nothing_unlinked_is_recorded_without_consent`() {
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
    fun `a_step_belongs_to_a_text_search_only_and_a_subject_is_one_of_four`() {
        assertFailsWith<IllegalArgumentException> {
            AnalyticsEvent.Search(SearchKind.Text, ResultsBucket.Few, SearchFrom.Index)
        }
        assertFailsWith<IllegalArgumentException> {
            AnalyticsEvent.Search(SearchKind.Reference, ResultsBucket.Few, SearchFrom.Index, SearchStepCode.Root)
        }
        assertFailsWith<IllegalArgumentException> { AnalyticsEvent.QuestionSend(subject = 0) }
        assertFailsWith<IllegalArgumentException> { AnalyticsEvent.QuestionSend(subject = 5) }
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
        assertEquals(
            listOf("1", "1", "2-5", "2-5", "6-20", "6-20", "21+"),
            listOf(0, 1, 2, 5, 6, 20, 21).map { PagesBucket.of(it).code },
        )
    }

    @Test
    fun `nothing_says_what_is_read_or_where_the_person_is`() {
        val names = allEvents.flatMap { it.params.keys }.toSet() + UserProperty.entries.map { it.key }
        assertEquals(emptySet(), names intersect READING_AND_PLACE, "tracking plan, rules 3 and 4")
    }

    private companion object {
        const val MAX_VALUE = 40

        /** Tracking plan, rules 3 and 4: nothing about what is read, and no place. */
        val READING_AND_PLACE = setOf(
            "surah", "ayah", "page", "last_page", "juz", "hizb", "quarter", "city", "country", "timezone",
            "location", "location_source",
        )

        /** ADR 0008: no identity, no free text, no exact location. */
        val FORBIDDEN = setOf(
            "query", "text", "word", "root", "lemma", "verse", "verse_key", "ayah_text", "name", "email",
            "user_id", "uid", "lat", "lng", "latitude", "longitude", "note", "collection_name",
        )
    }
}
