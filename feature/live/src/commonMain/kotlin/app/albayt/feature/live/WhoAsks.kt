package app.albayt.feature.live

import app.albayt.core.live.LiveView
import app.albayt.core.live.PersonId
import app.albayt.core.realtime.Face
import app.albayt.core.realtime.SeenLive
import kotlin.time.Duration

/** Who is on the stage, the reciter first and then as they came, each with the face the service sent. */
internal fun LiveView.onStage(faces: Map<PersonId, Face>): List<OnStage> = stage
    .map { seat ->
        val face = faces[seat.person]
        OnStage(seat.person, face?.name, face?.picture, seat.micOpen, isReciter = seat.person == reciter)
    }
    .sortedByDescending { it.isReciter }

/** A person of this live as whoever wrote in it, or was reported in it, is named: with what they are in it. */
internal fun SeenLive.writer(person: PersonId): Writer {
    val face = faces[person]
    val part = when (person) {
        view.reciter -> LivePart.Reciter
        in view.moderators -> LivePart.Moderator
        else -> null
    }
    return Writer(person, face?.name, face?.picture, part)
}

/**
 * Who asks to join the stage, the longest waiting first. How long is by the service's clock up to when this was sent,
 * and by the phone's own [since].
 */
internal fun LiveView.asking(faces: Map<PersonId, Face>, since: Duration): List<JoinRequest> =
    running?.hands.orEmpty().sortedBy { it.at }.map { hand ->
        val waited = (asOf - hand.at) + since
        JoinRequest(
            id = hand.person,
            name = faces[hand.person]?.name,
            picture = faces[hand.person]?.picture,
            minutes = waited.inWholeMinutes.toInt().coerceAtLeast(0),
        )
    }
