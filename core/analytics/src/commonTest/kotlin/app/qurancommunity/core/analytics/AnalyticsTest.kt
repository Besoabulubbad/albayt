package app.qurancommunity.core.analytics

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
        analytics.log(AnalyticsEvent.MushafPage(1))
        analytics.setUserProperty(UserProperty.Theme, "dark")
        analytics.setConsent(AnalyticsConsent.Denied)
        analytics.log(AnalyticsEvent.MushafPage(2))
        assertEquals(emptyList(), sink.events)
        assertEquals(listOf(false, false), sink.enabled)
    }

    @Test
    fun `events_flow_only_while_consent_is_granted`() {
        val sink = RecordingSink()
        val analytics = Analytics(sink)
        analytics.setConsent(AnalyticsConsent.Granted)
        analytics.log(AnalyticsEvent.HizbOpen(2))
        analytics.setConsent(AnalyticsConsent.Denied)
        analytics.log(AnalyticsEvent.HizbOpen(3))
        assertEquals(listOf("hizb_open"), sink.events)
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
        val zero = assertNotNull(AnalyticsEvent.SearchZero.of("صبر جميل", "صبر جميل", SearchKind.Smart))
        analytics.log(zero)
        analytics.log(AnalyticsEvent.SearchOptionsOpen())
        assertEquals(listOf("search_options_open"), sink.events)
        assertEquals(listOf("search_zero" to mapOf<String, Any>("query" to "صبر جميل", "kind" to "smart")), unlinked)
        assertEquals(listOf("search_zero"), allEvents.filter { it.unlinked }.map { it.name })
    }

    @Test
    fun `nothing_unlinked_is_recorded_without_consent`() {
        val unlinked = mutableListOf<String>()
        val analytics = Analytics(RecordingSink(), AnalyticsConsent.Denied) { name, _ -> unlinked += name }
        analytics.log(assertNotNull(AnalyticsEvent.SearchZero.of("صبر", "صبر", SearchKind.Smart)))
        assertEquals(emptyList(), unlinked)
    }

    @Test
    fun `zero_result_words_are_sent_only_under_the_plans_conditions`() {
        fun of(raw: String, normalised: String = raw, kind: SearchKind = SearchKind.Smart) =
            AnalyticsEvent.SearchZero.of(raw, normalised, kind)

        // Smart searches only (owner, 2026-12-02): not quoted, manual, reference or surah searches.
        SearchKind.entries.filter { it != SearchKind.Smart }.forEach { assertNull(of("صبر", kind = it), it.code) }
        assertNull(of("رقمي ٠٥٩١٢٣", "رقمي"), "Arabic-Indic digits: nothing is sent, not even the rest")
        assertNull(of("رقمي 0591", "رقمي"), "Latin digits")
        assertNull(of("اسمي ali", "اسمي"), "Latin letters")
        assertNull(of("ب@ريد", "بريد"), "@")
        assertNull(of("ص"), "too short")
        assertNull(of("ص".repeat(51)), "too long")
        assertNull(of("صبر!", "صبر!"), "not letters and spaces")
        assertEquals(
            mapOf<String, Any>("query" to "صبر جميل", "kind" to "smart"),
            of("  صَبْرٌ   جَمِيلٌ ", "  صبر   جميل ", SearchKind.Smart)?.params,
            "spaces are collapsed; the normalised form is what is sent",
        )
    }

    @Test
    fun `positions_and_task_outcomes_are_checked`() {
        assertFailsWith<IllegalArgumentException> { AnalyticsEvent.DhikrCardOpen(DhikrCard.Moon, position = 0) }
        assertFailsWith<IllegalArgumentException> { AnalyticsEvent.AyahActionTap(AyahAction.Copy, position = 10) }
        assertFailsWith<IllegalArgumentException> {
            AnalyticsEvent.TaskTime(CoreTask.Tilawa, SecondsBucket.UpToFive, TapsBucket.One, TaskOutcome.Abandoned)
        }
    }

    @Test
    fun `result_counts_fall_in_v7s_buckets`() {
        assertEquals(
            listOf("0", "1-10", "1-10", "11-100", "11-100", "100+"),
            listOf(0, 1, 10, 11, 100, 101).map { ResultsBucket.of(it).code },
        )
    }

    private companion object {
        const val MAX_VALUE = 40

        /** ADR 0008: no identity, no free text, no exact location. */
        val FORBIDDEN = setOf(
            "query", "text", "word", "root", "lemma", "verse", "verse_key", "ayah_text", "name", "email",
            "user_id", "uid", "lat", "lng", "latitude", "longitude", "note", "collection_name",
        )
    }
}
