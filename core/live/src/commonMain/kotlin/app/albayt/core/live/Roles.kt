package app.albayt.core.live

/** A person and the role they hold, as the service knows them. */
data class Holder(val id: PersonId, val role: Role)

/** Why a change of role was refused (ADR 0040 and ADR 0041). */
enum class RoleRefusal {
    /** "Nobody changes their own role." */
    NotYourOwn,

    /** A moderator, a reciter, a member and a visitor give nothing. */
    GivesNothing,

    /** The person is not signed in. */
    NeedsAccount,

    /** A visitor is not a role anyone is given. */
    NotARole,

    /** "Nobody can remove the top owner." */
    TopOwnerStays,

    /** "Who can make an owner: the server only, never the app." */
    OnlyTheServer,

    /** "Removing an owner is in the app, and only the top owner can do it." */
    OnlyTheTopOwner,

    /** "The removed owner becomes a member", and nothing else. */
    AnOwnerBecomesAMember,

    /** "Only an owner makes a «مشرف أول»", and only an owner unmakes one. */
    OnlyAnOwner,

    /** The person holds that role already. */
    AlreadySo,
}

/** One line of the record of changes (O5): "who did it, to whom, what, and when". */
data class RoleChange(val by: PersonId, val of: PersonId, val from: Role, val to: Role, val at: Moment)

sealed interface RoleOutcome {
    /**
     * [quiet]: "Losing a role is one quiet line and no notification"; a role given is a line and a notification
     * (the answers, round 2, H1e).
     */
    data class Given(val change: RoleChange, val quiet: Boolean) : RoleOutcome
    data class Refused(val why: RoleRefusal) : RoleOutcome
}

/**
 * Who may give and take which role: [by] asks that [of] hold [to]. Taking a role away is giving [Role.Member].
 *
 * | Who | Can give and take away |
 * |---|---|
 * | The top owner | everything an owner can, and takes ownership from an owner |
 * | An owner | reciter, moderator, «مشرف أول» |
 * | «مشرف أول» | moderator and reciter |
 * | Anyone else | nothing |
 */
fun changeRole(by: Holder, of: Holder, to: Role, at: Moment): RoleOutcome {
    val refusal = whoRefusal(by, of, to) ?: levelRefusal(by, of, to)
    return if (refusal != null) {
        RoleOutcome.Refused(refusal)
    } else {
        RoleOutcome.Given(RoleChange(by.id, of.id, of.role, to, at), quiet = to == Role.Member)
    }
}

private fun whoRefusal(by: Holder, of: Holder, to: Role): RoleRefusal? = when {
    by.id == of.id -> RoleRefusal.NotYourOwn
    !by.role.givesTheRecitersRole -> RoleRefusal.GivesNothing
    !of.role.signedIn -> RoleRefusal.NeedsAccount
    to == Role.Visitor -> RoleRefusal.NotARole
    else -> null
}

private fun levelRefusal(by: Holder, of: Holder, to: Role): RoleRefusal? = when {
    of.role == Role.TopOwner -> RoleRefusal.TopOwnerStays
    to.isOwner -> RoleRefusal.OnlyTheServer
    of.role == Role.Owner -> when {
        by.role != Role.TopOwner -> RoleRefusal.OnlyTheTopOwner
        to != Role.Member -> RoleRefusal.AnOwnerBecomesAMember
        else -> null
    }
    !by.role.isOwner && (of.role == Role.SeniorModerator || to == Role.SeniorModerator) -> RoleRefusal.OnlyAnOwner
    of.role == to -> RoleRefusal.AlreadySo
    else -> null
}

/** "Who sees the list of everyone: owners only" (ADR 0041). */
val Role.browsesAccounts: Boolean get() = isOwner

/**
 * Finds one person at a time, by the name people see, the full name, the account number or the whole email: a
 * «مشرف أول», who "has no list", and an owner.
 */
val Role.findsAPerson: Boolean get() = givesTheRecitersRole

/** "A «مشرف أول» also sees the full name; owners also see the email." Everyone sees the name the person chose. */
val Role.seesFullNames: Boolean get() = givesTheRecitersRole

val Role.seesEmails: Boolean get() = isOwner
