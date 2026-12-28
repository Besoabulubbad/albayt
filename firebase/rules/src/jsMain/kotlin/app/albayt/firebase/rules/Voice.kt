@file:OptIn(ExperimentalJsExport::class)

package app.albayt.firebase.rules

import app.albayt.core.live.DeviceId
import app.albayt.core.live.Link
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveState
import app.albayt.core.live.LocalDay
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.Plan
import app.albayt.core.live.Portion
import app.albayt.core.live.Present
import app.albayt.core.live.Way
import app.albayt.core.live.voiceRefusal as ruleOfTheVoice

/**
 * [voiceRefusal][ruleOfTheVoice] over a live as the service keeps it, of which only this is read: `{"id","phase",
 * "reciter","reciterHolds":bool,"removed":[id],"people":{id:{"role","phones":{phone:{"way":"Inside"|"Card",
 * "lost":bool}}}}}`. The refusal's name, or null when the pass may be given.
 */
@JsExport
fun voiceRefusal(live: String, byId: String, byRole: String, device: String): String? =
    liveFrom(read(live)).ruleOfTheVoice(asker(byId, byRole, device))?.name

/**
 * Whether [byId] is the reciter of [live], who is the one a pass lets speak from its first moment: while he holds a
 * role that may recite, by his account as it is now ([byRole]) and by the live. One whose role was taken while it ran
 * is not, also where the live could not be told of it, and though the role came back; nor is he of a live that does
 * not say.
 */
@JsExport
fun isReciter(live: String, byId: String, byRole: String): Boolean =
    role(byRole).recites && liveFrom(read(live)).isReciter(PersonId(byId))

private fun liveFrom(kept: dynamic): LiveState {
    val start = Moment(0)
    val people = names(kept.people).associate { id ->
        val person = kept.people[id]
        val links = names(person.phones).associate { phone ->
            val link = person.phones[phone]
            val way = Way.valueOf(link.way.unsafeCast<String>())
            DeviceId(phone) to Link(way, start, lostAt = if (link.lost == true) start else null)
        }
        PersonId(id) to Present(role(person.role.unsafeCast<String>()), links)
    }
    return LiveState(
        id = LiveId(kept.id.unsafeCast<String>()),
        plan = Plan(title = "", portion = Portion.Hizb(1), day = LocalDay(0), minute = 0),
        at = null,
        reciter = PersonId(kept.reciter.unsafeCast<String>()),
        reciterHolds = kept.reciterHolds == true,
        subjects = emptySet(),
        phase = Phase.valueOf(kept.phase.unsafeCast<String>()),
        asOf = start,
        openedAt = start,
        people = people,
        removed = kept.removed.unsafeCast<Array<String>?>().orEmpty().map { PersonId(it) }.toSet(),
    )
}
