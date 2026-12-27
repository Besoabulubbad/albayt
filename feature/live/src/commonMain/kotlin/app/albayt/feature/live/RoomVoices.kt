package app.albayt.feature.live

import app.albayt.core.live.PersonId

/**
 * The voices of the live as the room draws them: how loud a person is now, read while drawing, and who speaks. The
 * page is given them apart from its state, which they would change twenty-five times a second.
 */
class RoomVoices(val speaking: Set<PersonId> = emptySet(), val levelOf: (PersonId) -> Float = { 0f })
