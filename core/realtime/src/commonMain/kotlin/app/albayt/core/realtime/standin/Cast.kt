package app.albayt.core.realtime.standin

import app.albayt.core.live.PersonId
import app.albayt.core.live.Role

/**
 * What a sign-in provider says of the person who signed in with it: who they are to it ([key]), and the names and
 * the email it gives, any of which may be missing (the map of stage 5, point 2).
 */
data class Identity(
    val key: String,
    val firstName: String? = null,
    val fullName: String? = null,
    val email: String? = null,
)

/** One of the people the stand-in's house starts with. */
data class CastMember(
    val id: PersonId,
    val role: Role,
    val name: String,
    val picture: Int?,
    /** How many days before the house's first moment the account was made. */
    val memberForDays: Int,
    val identity: Identity,
)

/**
 * The people the stand-in starts with: a few of each role, so that every screen has someone to be and someone to
 * look at. They are nobody: the names are plain first names, and the addresses are of a domain kept for examples.
 */
object Cast {
    val topOwner = member("abdullah", Role.TopOwner, "عبد الله", "عبد الله الأمين", picture = 3, days = 400)

    /** An owner who recites: the schedule starts with a live she set, as an owner may with no other role. */
    val owner = member("fatima", Role.Owner, "فاطمة", "فاطمة الزهراء", picture = 20, days = 380)
    val seniorModerator = member("yusuf", Role.SeniorModerator, "يوسف", "يوسف الحسن", picture = 7, days = 300)
    val otherSeniorModerator = member("maryam", Role.SeniorModerator, "مريم", "مريم الصالح", picture = 22, days = 250)
    val moderator = member("khalid", Role.Moderator, "خالد", "خالد العمر", picture = 9, days = 240)
    val otherModerator = member("huda", Role.Moderator, "هدى", "هدى النور", picture = null, days = 200)
    val reciter = member("ahmad", Role.Reciter, "أحمد", "أحمد السالم", picture = 12, days = 330)
    val otherReciter = member("anas", Role.Reciter, "أنس", "أنس الكريم", picture = 14, days = 150)
    val sara = member("sara", Role.Member, "سارة", "سارة الأمل", picture = 25, days = 240)
    val nour = member("nour", Role.Member, "نور", "نور الهدى", picture = 30, days = 90)
    val omar = member("omar", Role.Member, "عمر", "عمر الفاروق", picture = null, days = 30)

    /** A member who joined today, and whose provider hid the email. */
    val layla = member("layla", Role.Member, "ليلى", null, picture = 33, days = 0, email = null)

    val everyone: List<CastMember> = listOf(
        topOwner,
        owner,
        seniorModerator,
        otherSeniorModerator,
        moderator,
        otherModerator,
        reciter,
        otherReciter,
        sara,
        nour,
        omar,
        layla,
    )

    /** Someone with no account yet: signing in makes one, with no name chosen (A4b). */
    val newcomer = Identity("id:reem", firstName = "ريم", fullName = "ريم السعيد", email = "reem@example.org")

    /** Someone whose provider gives no name and no email at all. */
    val nameless = Identity("id:nameless")

    private fun member(
        id: String,
        role: Role,
        name: String,
        fullName: String?,
        picture: Int?,
        days: Int,
        email: String? = "$id@example.org",
    ) = CastMember(PersonId(id), role, name, picture, days, Identity("id:$id", name, fullName, email))
}
