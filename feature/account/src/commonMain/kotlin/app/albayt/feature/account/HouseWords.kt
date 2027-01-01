package app.albayt.feature.account

import androidx.compose.runtime.Composable
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.Role
import app.albayt.core.live.RoleRefusal
import app.albayt.core.localization.AppFormatter
import app.albayt.feature.account.resources.Res
import app.albayt.feature.account.resources.accounts_deleted
import app.albayt.feature.account.resources.accounts_nameless
import app.albayt.feature.account.resources.house_closed_account
import app.albayt.feature.account.resources.house_closed_role
import app.albayt.feature.account.resources.record_day
import app.albayt.feature.account.resources.record_day_year
import app.albayt.feature.account.resources.record_the_service
import app.albayt.feature.account.resources.refused_already
import app.albayt.feature.account.resources.refused_gives_nothing
import app.albayt.feature.account.resources.refused_no_account
import app.albayt.feature.account.resources.refused_no_part
import app.albayt.feature.account.resources.refused_only_owner
import app.albayt.feature.account.resources.refused_only_top_owner
import app.albayt.feature.account.resources.refused_open_for_everyone
import app.albayt.feature.account.resources.refused_own
import app.albayt.feature.account.resources.refused_owner_member
import app.albayt.feature.account.resources.refused_server
import app.albayt.feature.account.resources.refused_top_owner
import app.albayt.feature.account.resources.role_member
import app.albayt.feature.account.resources.role_member_about
import app.albayt.feature.account.resources.role_moderator
import app.albayt.feature.account.resources.role_moderator_about
import app.albayt.feature.account.resources.role_owner
import app.albayt.feature.account.resources.role_owner_about
import app.albayt.feature.account.resources.role_reciter
import app.albayt.feature.account.resources.role_reciter_about
import app.albayt.feature.account.resources.role_senior
import app.albayt.feature.account.resources.role_senior_about
import app.albayt.feature.account.resources.role_the_moderator
import app.albayt.feature.account.resources.role_the_ownership
import app.albayt.feature.account.resources.role_the_reciter
import app.albayt.feature.account.resources.role_the_senior
import app.albayt.feature.account.resources.update_today
import app.albayt.feature.account.resources.update_yesterday
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import kotlinx.datetime.number
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// The words the pages of «إدارة البيت» share (design v10 O1 to O8). No line follows a person's gender, and a name is
// never put into a grammatical case: it is written as its person wrote it (the owner, 26 December 2026).

/**
 * A person's name as a row shows it: the one they chose, or the words that stand where there is none. The words of
 * an account with no name are in the app's own voice, and are not a name.
 */
@Composable
internal fun PersonName.words(): String = when (this) {
    is PersonName.Chosen -> name
    PersonName.NotChosen -> stringResource(Res.string.accounts_nameless)
    PersonName.Deleted -> stringResource(Res.string.accounts_deleted)
    PersonName.TheService -> stringResource(Res.string.record_the_service)
}

/**
 * The same name inside a sentence: set apart from the words around it, so that a name in Latin letters keeps its
 * place in an Arabic line.
 */
@Composable
internal fun PersonName.inSentence(format: AppFormatter): String = format.isolate(words())

/** A role as its option names it (O4), and an owner as O4c's card does. A visitor holds nothing, as a member. */
internal fun Role.title(): StringResource = when (this) {
    Role.Visitor, Role.Member -> Res.string.role_member
    Role.Reciter -> Res.string.role_reciter
    Role.Moderator -> Res.string.role_moderator
    Role.SeniorModerator -> Res.string.role_senior
    Role.Owner, Role.TopOwner -> Res.string.role_owner
}

/** What a role is for, in the board's one line (O4, O4c). */
internal fun Role.about(): StringResource = when (this) {
    Role.Visitor, Role.Member -> Res.string.role_member_about
    Role.Reciter -> Res.string.role_reciter_about
    Role.Moderator -> Res.string.role_moderator_about
    Role.SeniorModerator -> Res.string.role_senior_about
    Role.Owner, Role.TopOwner -> Res.string.role_owner_about
}

/**
 * A role as a sentence names it: «دور المشرف», «الإشراف العام». Null for a member and a visitor, who hold none: a
 * sentence about them says so in its own words.
 */
internal fun Role.named(): StringResource? = when (this) {
    Role.Visitor, Role.Member -> null
    Role.Reciter -> Res.string.role_the_reciter
    Role.Moderator -> Res.string.role_the_moderator
    Role.SeniorModerator -> Res.string.role_the_senior
    Role.Owner, Role.TopOwner -> Res.string.role_the_ownership
}

/** Why a page of «إدارة البيت» is closed, in the rules' two reasons. */
internal fun HouseRefusal.words(): StringResource = when (this) {
    HouseRefusal.NeedsAccount -> Res.string.house_closed_account
    // The three that speak of a part of the app are said on its pages: under the part, or under a person's switch.
    HouseRefusal.NotForYourRole -> Res.string.house_closed_role
    HouseRefusal.NoSuchPart -> Res.string.refused_no_part
    HouseRefusal.NoSuchPerson -> Res.string.refused_no_account
    HouseRefusal.OpenForEveryone -> Res.string.refused_open_for_everyone
}

/**
 * Why the service would not give or take a role, each in its own sentence (ADR 0040, ADR 0041). It has no `else`: a
 * new reason does not compile until it has its words. [RoleRefusal.NotARole] is never said: a page that asked for it
 * is at fault, and says so as a failure.
 */
internal fun RoleRefusal.words(): StringResource = when (this) {
    RoleRefusal.NotYourOwn -> Res.string.refused_own
    RoleRefusal.GivesNothing -> Res.string.refused_gives_nothing
    RoleRefusal.NeedsAccount -> Res.string.refused_no_account
    RoleRefusal.NotARole -> Res.string.refused_gives_nothing
    RoleRefusal.TopOwnerStays -> Res.string.refused_top_owner
    RoleRefusal.OnlyTheServer -> Res.string.refused_server
    RoleRefusal.OnlyTheTopOwner -> Res.string.refused_only_top_owner
    RoleRefusal.AnOwnerBecomesAMember -> Res.string.refused_owner_member
    RoleRefusal.OnlyAnOwner -> Res.string.refused_only_owner
    RoleRefusal.AlreadySo -> Res.string.refused_already
}

/** The day of a change: «اليوم», «أمس», or the day and its month, with the year when it is not this one. */
@Composable
internal fun ChangeTime.dayWords(format: AppFormatter): String = when (day) {
    today -> stringResource(Res.string.update_today)
    today.minus(1, DateTimeUnit.DAY) -> stringResource(Res.string.update_yesterday)
    else -> {
        val month = stringResource(monthName(day.month.number))
        if (day.year == today.year) {
            stringResource(Res.string.record_day, format.digits(day.day), month)
        } else {
            stringResource(Res.string.record_day_year, format.digits(day.day), month, format.digits(day.year))
        }
    }
}

/**
 * When a change was made, as the record says it (O5): «اليوم ، ٩:١٢ ص», «أمس ، ٧:٠٥ م», and for an older day the day
 * alone, «٢١ ديسمبر».
 */
@Composable
internal fun ChangeTime.words(format: AppFormatter): String {
    return if (recent) format.parts(dayWords(format), format.clock(time.hour, time.minute)) else dayWords(format)
}

/** Today's or yesterday's: its hour is said with its day. */
internal val ChangeTime.recent: Boolean get() = day == today || day == today.minus(1, DateTimeUnit.DAY)
