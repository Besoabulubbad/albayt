package app.albayt.core.live

import kotlin.jvm.JvmInline

/** An account, or for a visitor the pass that let them in (the map of stage 5, point 10). */
@JvmInline
value class PersonId(val value: String)

/** One phone of a person. An account may be on any number of them (point 9, proposed). */
@JvmInline
value class DeviceId(val value: String)

/**
 * What a person holds in the house: one choice (the answers, round 2, O4). The five levels of ADR 0040 and ADR 0041
 * are [Reciter], [Moderator], [SeniorModerator] («مشرف أول»), [Owner] and [TopOwner]; a [Member] is signed in and
 * holds nothing, and a [Visitor] is not signed in.
 */
enum class Role {
    Visitor,
    Member,
    Reciter,
    Moderator,
    SeniorModerator,
    Owner,
    TopOwner,
    ;

    val signedIn: Boolean get() = this != Visitor

    /**
     * Holds a moderator's tools inside a live. The brief gives them to a «مشرف» and, in its own words, to a
     * «مشرف أول» ("everything a moderator does"). For an owner the documents are silent: PROPOSED here that an owner
     * holds them too (docs/specs/live-rules.md, "Proposed").
     */
    val moderates: Boolean get() = this in MODERATING

    val isOwner: Boolean get() = this == Owner || this == TopOwner

    /**
     * Holds one of the five roles: a reciter, a moderator, a «مشرف أول», an owner. Such a person is never counted
     * by usage counts, whatever their switch says (ADR 0039).
     */
    val holdsARole: Boolean get() = signedIn && this != Member

    /**
     * May set and begin a live, and is then that live's reciter: a «قارئ», and an owner, who needs no other role for
     * it and loses nothing an owner may do (the owner, 26 December 2026: "Owner can"). Nobody else: whether a
     * «مشرف أول» or a «مشرف» may recite was not asked.
     */
    val recites: Boolean get() = this == Reciter || isOwner

    /** May give and take the reciter's role, so also reads and answers the requests for it (ADR 0054). */
    val givesTheRecitersRole: Boolean get() = this == SeniorModerator || isOwner

    private companion object {
        val MODERATING = setOf(Moderator, SeniorModerator, Owner, TopOwner)
    }
}

/**
 * Who asks, as the service knows them: the account and its role come from the checked sign-in, never from the
 * request ("a role is granted, never claimed", docs/testing/live.md). [device] is the phone the request came from.
 */
data class Asker(val id: PersonId, val role: Role, val device: DeviceId)
