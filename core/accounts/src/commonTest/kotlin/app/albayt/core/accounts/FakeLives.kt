package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.Asker
import app.albayt.core.live.Ayah
import app.albayt.core.live.DeviceId
import app.albayt.core.live.Event
import app.albayt.core.live.Holder
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveState
import app.albayt.core.live.LocalDay
import app.albayt.core.live.Moment
import app.albayt.core.live.Opening
import app.albayt.core.live.Phase
import app.albayt.core.live.Plan
import app.albayt.core.live.PlanAsk
import app.albayt.core.live.Portion
import app.albayt.core.live.Repeat
import app.albayt.core.live.Replanned
import app.albayt.core.live.StateAsk
import app.albayt.core.live.Weekday
import app.albayt.core.live.decide
import app.albayt.core.live.openLive
import app.albayt.core.live.planFault
import app.albayt.core.live.reminderRefusal
import app.albayt.core.live.replan
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * The lives' schedule as the function `house` answers it (`firebase/functions/src/accounts/lives.ts`), kept in
 * memory: it asks the shared rules for every answer, as the function does, and reads a plan's hour on the world's
 * own clock. What reached it is kept, as it left the phone.
 */
internal class FakeLives {
    val asks = ArrayList<JsonObject>()
    var failing: Asked? = null

    /** What an answer is made to hold or lack, for one that is not what it must be. */
    var spoil: (JsonObject) -> JsonObject = { it }

    val lives = LinkedHashMap<String, LiveState>()
    val reminded = HashMap<String, Set<String>>()
    val everyLive = HashSet<String>()

    /** The time zones plans arrived with. */
    val zones = ArrayList<String>()
    private var made = 0

    private fun JsonObject.text(field: String): String = (getValue(field) as JsonPrimitive).content

    @Suppress("CyclomaticComplexMethod", "ReturnCount") // the function's own asks, one each
    fun ask(by: Holder, asked: JsonObject, now: Long, face: (String) -> Pair<String?, Int?>): Asked {
        asks += asked
        failing?.let { return it }
        val at = Moment(now)
        return when (asked.text("ask")) {
            "schedule" -> Asked.Done(spoil(schedule(by, now, face)))
            "setLive" -> {
                val plan = planOf(asked.getValue("plan") as JsonObject) ?: return Asked.Failed(Cause.Unexpected)
                zones += asked.text("zone")
                val hour = if ((asked.getValue("now") as JsonPrimitive).boolean) null else momentOf(plan)
                val id = "live-${++made}"
                val asker = Asker(by.id, by.role, DeviceId(""))
                when (val opening = openLive(LiveId(id), asker, plan, hour, at, emptySet())) {
                    is Opening.Refused -> Asked.Refused(opening.why.name)
                    is Opening.Opened -> {
                        lives[id] = opening.state
                        Asked.Done(spoil(buildJsonObject { put("live", id) }))
                    }
                }
            }
            "changeLive", "cancelLive" -> {
                val id = asked.text("live")
                val live = lives[id] ?: return Asked.Refused("LiveEnded")
                val plan = (asked["plan"] as? JsonObject)?.let { planOf(it) ?: return Asked.Failed(Cause.Unexpected) }
                if (plan != null) zones += asked.text("zone")
                val ask = plan?.let { PlanAsk.Change(it, momentOf(it)) } ?: PlanAsk.Cancel
                when (val answer = live.replan(by, ask, at)) {
                    is Replanned.Refused -> Asked.Refused(answer.why.name)
                    is Replanned.Changed -> Asked.Done(JsonObject(emptyMap())).also { lives[id] = answer.state }
                    is Replanned.Cancelled -> Asked.Done(JsonObject(emptyMap())).also {
                        lives -= id
                        reminded -= id
                    }
                }
            }
            "remind" -> {
                val id = asked.text("live")
                val on = (asked.getValue("on") as JsonPrimitive).boolean
                reminderRefusal(by.role, lives[id]?.phase, on)?.let { return Asked.Refused(it.name) }
                val had = reminded[id].orEmpty()
                reminded[id] = if (on) had + by.id.value else had - by.id.value
                Asked.Done(JsonObject(emptyMap()))
            }
            "everyLive" -> {
                if ((
                        asked.getValue(
                            "on",
                        ) as JsonPrimitive
                        ).boolean
                ) {
                    everyLive += by.id.value
                } else {
                    everyLive -= by.id.value
                }
                Asked.Done(JsonObject(emptyMap()))
            }
            else -> Asked.Failed(Cause.Unexpected)
        }
    }

    /** Time passes: what the rules say it does to each live; one that is over is not kept. */
    fun pass(now: Long) {
        for ((id, live) in lives.toList()) {
            val next = live.decide(Event.TimePassed(Moment(now))).state
            if (next.phase == Phase.Ended) {
                lives -= id
                reminded -= id
            } else {
                lives[id] = next
            }
        }
    }

    /** Its reciter begins [id], as nothing of the app can yet. */
    fun begin(id: String, now: Long) {
        val live = lives.getValue(id)
        val reciter = Asker(live.reciter, app.albayt.core.live.Role.Reciter, DeviceId("phone"))
        lives[id] = live.decide(Event.Asked(reciter, StateAsk.Begin, Moment(now))).state
    }

    private fun schedule(by: Holder, now: Long, face: (String) -> Pair<String?, Int?>) = buildJsonObject {
        putJsonArray("lives") {
            lives.values
                .sortedWith(compareBy<LiveState> { !it.phase.running }.thenBy { (it.at ?: it.openedAt).ms })
                .forEach { live -> add(card(live, by, face(live.reciter.value))) }
        }
        put("everyLive", by.id.value in everyLive)
        put("asOf", now)
    }

    private fun card(live: LiveState, by: Holder, face: Pair<String?, Int?>) = buildJsonObject {
        put("id", live.id.value)
        put("title", live.plan.title)
        putJsonObject("portion") {
            when (val portion = live.plan.portion) {
                is Portion.Hizb -> put("kind", "Hizb").also { put("number", portion.number) }
                is Portion.Juz -> put("kind", "Juz").also { put("number", portion.number) }
                is Portion.Surah -> put("kind", "Surah").also { put("number", portion.number) }
                is Portion.Range -> {
                    put("kind", "Range")
                    putJsonObject("from") { put("surah", portion.from.surah).also { put("ayah", portion.from.ayah) } }
                    putJsonObject("to") { put("surah", portion.to.surah).also { put("ayah", portion.to.ayah) } }
                }
            }
        }
        putJsonObject("reciter") {
            put("id", live.reciter.value)
            put("name", face.first)
            put("picture", face.second)
        }
        put("at", live.at?.ms)
        val repeat = live.plan.repeat
        put("repeat", if (repeat is Repeat.OnDays) "OnDays" else if (repeat == Repeat.Daily) "Daily" else "Once")
        putJsonArray("days") { (repeat as? Repeat.OnDays)?.days.orEmpty().forEach { add(JsonPrimitive(it.name)) } }
        put("phase", live.phase.name)
        put("listeners", live.listeners)
        put("reminded", by.id.value in reminded[live.id.value].orEmpty())
    }

    /** A plan as it was sent; null for one the rules call faulty, which the function answers as the app's fault. */
    private fun planOf(said: JsonObject): Plan? {
        val portion = said.getValue("portion") as JsonObject
        fun ayah(of: String) = (portion.getValue(of) as JsonObject).let {
            Ayah((it.getValue("surah") as JsonPrimitive).int, (it.getValue("ayah") as JsonPrimitive).int)
        }
        fun number() = (portion.getValue("number") as JsonPrimitive).int
        val days = (said.getValue("days") as JsonArray).map { Weekday.valueOf((it as JsonPrimitive).content) }.toSet()
        val plan = Plan(
            title = said.text("title"),
            portion = when (portion.text("kind")) {
                "Hizb" -> Portion.Hizb(number())
                "Juz" -> Portion.Juz(number())
                "Surah" -> Portion.Surah(number())
                else -> Portion.Range(ayah("from"), ayah("to"))
            },
            day = LocalDay((said.getValue("day") as JsonPrimitive).int),
            minute = (said.getValue("minute") as JsonPrimitive).int,
            repeat = when (said.text("repeat")) {
                "Daily" -> Repeat.Daily
                "OnDays" -> Repeat.OnDays(days)
                else -> Repeat.Once
            },
        )
        return plan.takeIf { planFault(it) == null && said["title"] !is JsonNull }
    }

    companion object {
        private const val DAY_MS = 86_400_000L
        private const val MINUTE_MS = 60_000L

        /** The moment of a plan's day and minute on the world's own clock. */
        fun momentOf(plan: Plan): Moment = Moment(plan.day.epochDay * DAY_MS + plan.minute * MINUTE_MS)

        val ASKS = setOf("schedule", "setLive", "changeLive", "cancelLive", "remind", "everyLive")
    }
}
