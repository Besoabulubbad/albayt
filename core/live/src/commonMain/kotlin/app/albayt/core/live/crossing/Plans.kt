package app.albayt.core.live.crossing

import app.albayt.core.live.LocalDay
import app.albayt.core.live.PersonId
import app.albayt.core.live.Plan
import app.albayt.core.live.Portion
import app.albayt.core.live.Repeat
import app.albayt.core.live.Weekday

internal fun Portion.asTree(): Tree = when (this) {
    is Portion.Hizb -> mapOf("kind" to "Hizb", "number" to number)
    is Portion.Juz -> mapOf("kind" to "Juz", "number" to number)
    is Portion.Surah -> mapOf("kind" to "Surah", "number" to number)
    is Portion.Range -> mapOf("kind" to "Range", "from" to from.asTree(), "to" to to.asTree())
}

internal fun Tree.portion(field: String): Portion = tree(field).let { said ->
    when (said.text("kind")) {
        "Hizb" -> Portion.Hizb(said.whole("number"))
        "Juz" -> Portion.Juz(said.whole("number"))
        "Surah" -> Portion.Surah(said.whole("number"))
        "Range" -> Portion.Range(said.ayah("from"), said.ayah("to"))
        else -> throw NotThat(field)
    }
}

internal fun Plan.asTree(): Tree = mapOf(
    "title" to title,
    "portion" to portion.asTree(),
    "day" to day.epochDay,
    "minute" to minute,
    "repeat" to when (repeat) {
        Repeat.Once -> "Once"
        Repeat.Daily -> "Daily"
        is Repeat.OnDays -> "OnDays"
    },
    "days" to (repeat as? Repeat.OnDays)?.days.orEmpty().sortedBy { it.ordinal }.map { it.name },
    "moderators" to moderators.map { it.value },
)

internal fun Tree.plan(): Plan = planOn(
    texts("days").map { day -> Weekday.entries.firstOrNull { it.name == day } ?: throw NotThat("days") }.toSet(),
)

private fun Tree.planOn(days: Set<Weekday>): Plan = Plan(
    title = text("title"),
    portion = portion("portion"),
    day = LocalDay(whole("day")),
    minute = whole("minute"),
    repeat = when (text("repeat")) {
        "Once" -> Repeat.Once
        "Daily" -> Repeat.Daily
        "OnDays" -> Repeat.OnDays(days)
        else -> throw NotThat("repeat")
    },
    moderators = if (this["moderators"] == null) emptySet() else texts("moderators").map(::PersonId).toSet(),
)
