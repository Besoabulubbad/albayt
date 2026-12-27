package app.albayt.core.live

/** One thing the voice server must do about one person. */
data class VoiceNeed(val kind: VoiceOrderKind, val person: PersonId)

/**
 * What the voice server must be told so that it lets be heard whom the live lets be heard: [needs], and who holds
 * its leave to speak once they are done.
 */
data class VoiceFollowing(val needs: List<VoiceNeed>, val holders: Set<PersonId>)

/**
 * The voice server follows the live (ADR 0058, ADR 0059): what has to be ordered of it now that the live went from
 * [before] to this, when [holders] are the people who hold its leave to speak.
 *
 * - **Leave is given to a person of the stage who opens their microphone,** and to nobody else. The reciter's comes
 *   with his pass, so it is noted here and never ordered: when a live begins he is in no room yet. He holds it for as
 *   long as he is in his live, whether or not his microphone is open.
 * - **It is taken when they may not be heard any more:** from everyone but the reciter when he presses play, also
 *   from one whose microphone is closed at that moment, because the leave is what a changed app would use; from a
 *   person who left the stage or the live; and from the reciter once he is away.
 * - **A person removed from the live is put out of its room.**
 *
 * It says what is owed from [holders] and not from the change alone, so an order that was not carried out is owed
 * again at the next asking. A live that does not run has no room, and nobody holds leave in it.
 */
fun LiveState.voiceFollows(before: LiveState, holders: Set<PersonId>): VoiceFollowing {
    if (!phase.running) return VoiceFollowing(emptyList(), emptySet())
    val removedNow = removed - before.removed
    val taken = holders.filterNot { maySpeak(it) || it in removedNow }
    val opened = stage.filter { it.micOpen }.map { it.person }
    val byHisPass = listOfNotNull(reciter.takeIf { isReciter(it) && phase != Phase.ReciterAway && seatOf(it) != null })
    // Asked for each time a microphone opens, also of one who is thought to hold it: it is so already at worst.
    val given = opened.filterNot { isReciter(it) || it in holders && before.seatOf(it)?.micOpen == true }
    return VoiceFollowing(
        needs = removedNow.map { VoiceNeed(VoiceOrderKind.Remove, it) } +
            taken.map { VoiceNeed(VoiceOrderKind.TakeLeave, it) } +
            given.map { VoiceNeed(VoiceOrderKind.GiveLeave, it) },
        holders = holders - removedNow - taken.toSet() + opened + byHisPass,
    )
}

/** Whether [person] may hold the voice server's leave to speak as the live now stands. */
private fun LiveState.maySpeak(person: PersonId): Boolean {
    val seat = seatOf(person) ?: return false
    return when (phase) {
        Phase.Reciting -> isReciter(person)
        Phase.Break -> true
        // The reciter who is away is not heard. One who lost the role is a person like any other on the stage.
        Phase.ReciterAway -> person != reciter || seat.micOpen
        Phase.Scheduled, Phase.AboutToBegin, Phase.AfterChat, Phase.Ended -> false
    }
}
