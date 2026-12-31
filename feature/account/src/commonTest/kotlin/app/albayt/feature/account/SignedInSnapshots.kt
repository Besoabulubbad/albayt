package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.Look
import app.albayt.core.live.PersonId
import app.albayt.core.live.Role
import app.albayt.core.platform.AppVersion
import app.albayt.core.realtime.Face
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen
import kotlinx.datetime.LocalDate

/**
 * What a build with a service shows of an account, which no published build does yet (design v10 A1, A1b, A1c, A4,
 * A4b, A7, A9; docs/specs/screens/account.md): حسابي for a visitor with a way in and for a signed-in person, each
 * sheet over it in each of its states, «صورتك», «قواعد البيت», and «ما نحفظه عنك» with what an account adds. Light
 * and dark at 100, 130 and 200 %, also at 320 dp; the pages also on a phone on its side and on a tablet.
 */
internal val signedInSnapshots = listOf(
    // حسابي for a visitor in a build that has a way in: the row «دخول», and the rules between the two rows.
    SnapshotCase("account_may_sign_in", fullMatrix = true) { AccountScreen(AccountUiState(visitor), {}) },
    // The way in while it is being tried: Google alone, and the line that says who is shown it and why.
    SnapshotCase("account_may_sign_in_trial", fullMatrix = true) {
        AccountScreen(AccountUiState(AccountWho.Visitor(listOf(SignInProvider.Google), onTrial = true)), {})
    },
    // A1: a member, with the letter of their name. A1b: a person who holds a role, with a picture.
    SnapshotCase("account_member", fullMatrix = true, screen = SnapshotScreen.Page) {
        AccountScreen(AccountUiState(salma), {})
    },
    SnapshotCase("account_member_role", fullMatrix = true) {
        AccountScreen(AccountUiState(salma.copy(picture = 14, role = Role.Moderator)), {})
    },
    SnapshotCase("account_member_senior") {
        AccountScreen(AccountUiState(salma.copy(picture = 20, role = Role.SeniorModerator)), {})
    },
    SnapshotCase("account_member_owner") { AccountScreen(AccountUiState(salma.copy(role = Role.TopOwner)), {}) },
    SnapshotCase("account_member_reciter") { AccountScreen(AccountUiState(salma.copy(role = Role.Reciter)), {}) },
    // The longest name a person may choose, with the longest tag.
    SnapshotCase("account_member_long_name", fullMatrix = true) {
        val long = salma.copy(name = "عبد الرحمن بن عبد العزيز الأول", role = Role.SeniorModerator)
        AccountScreen(AccountUiState(long), {})
    },
    SnapshotCase("account_copied", fullMatrix = true) { AccountScreen(AccountUiState(salma, copied = true), {}) },

    // A4: the sheet «الدخول», with both ways in, with one, signing in, and failed by a cause of each kind.
    SnapshotCase("sign_in", fullMatrix = true, screen = SnapshotScreen.Page) {
        AccountScreen(AccountUiState(visitor, signIn = SignInSheet(both)), {})
    },
    // A phone with no Google services, found when the way was tried: the sentence, and «حسنًا».
    SnapshotCase("sign_in_none_here") {
        val nobody = AccountWho.Visitor(emptyList())
        AccountScreen(AccountUiState(nobody, signIn = SignInSheet(emptyList(), noneHere = true)), {})
    },
    SnapshotCase("sign_in_one_way") {
        val google = listOf(SignInProvider.Google)
        AccountScreen(AccountUiState(AccountWho.Visitor(google), signIn = SignInSheet(google)), {})
    },
    SnapshotCase("sign_in_busy", fullMatrix = true) {
        val busy = SignInSheet(both, busy = SignInProvider.Google)
        AccountScreen(AccountUiState(visitor, signIn = busy), {}, reducedMotion = true)
    },
    SnapshotCase("sign_in_offline", fullMatrix = true) { AccountScreen(signInFailed(Cause.Offline), {}) },
    SnapshotCase("sign_in_service") { AccountScreen(signInFailed(Cause.Service), {}) },
    SnapshotCase("sign_in_unexpected") { AccountScreen(signInFailed(Cause.Unexpected), {}) },
    SnapshotCase("sign_in_unexpected_again", fullMatrix = true) {
        AccountScreen(signInFailed(Cause.Unexpected, again = true), {})
    },
    SnapshotCase("sign_in_storage") { AccountScreen(signInFailed(Cause.Storage), {}) },

    // A4b: the name people see, over a حسابي that shows nothing of the account yet.
    SnapshotCase("name_first", fullMatrix = true, screen = SnapshotScreen.Page) {
        AccountScreen(AccountUiState(unnamed, naming = NameSheet(first = true, text = "سلمى")), {})
    },
    SnapshotCase("name_first_empty") {
        AccountScreen(AccountUiState(unnamed, naming = NameSheet(first = true, text = "")), {})
    },
    SnapshotCase("name_first_saving") {
        val saving = NameSheet(first = true, text = "سلمى", saving = true)
        AccountScreen(AccountUiState(unnamed, naming = saving), {}, reducedMotion = true)
    },
    SnapshotCase("name_first_offline", fullMatrix = true) {
        val failed = NameSheet(first = true, text = "سلمى", failed = Problem.of(Cause.Offline))
        AccountScreen(AccountUiState(unnamed, naming = failed), {})
    },
    // «عدّل»: the name as it is, «احفظ», and the row «صورتك».
    SnapshotCase("name_edit", fullMatrix = true, screen = SnapshotScreen.Page) {
        AccountScreen(AccountUiState(salma, naming = NameSheet(first = false, text = "سلمى")), {})
    },
    SnapshotCase("name_edit_refused") {
        val refused = NameSheet(first = false, text = "عبد الرحمن بن عبد العزيز الأول", refused = true)
        AccountScreen(AccountUiState(salma, naming = refused), {})
    },
    SnapshotCase("name_edit_service") {
        val failed = NameSheet(first = false, text = "سلمى أحمد", failed = Problem.of(Cause.Service))
        AccountScreen(AccountUiState(salma, naming = failed), {})
    },

    // The question before خروج, while the phone signs out, and when it could not.
    SnapshotCase("leave", fullMatrix = true, screen = SnapshotScreen.Page) {
        AccountScreen(AccountUiState(salma, leaving = LeaveSheet()), {})
    },
    SnapshotCase("leave_busy") {
        AccountScreen(AccountUiState(salma, leaving = LeaveSheet(busy = true)), {}, reducedMotion = true)
    },
    SnapshotCase("leave_offline", fullMatrix = true) {
        AccountScreen(AccountUiState(salma, leaving = LeaveSheet(failed = Problem.of(Cause.Offline))), {})
    },

    // The question before «احذف حسابي», while the account is deleted, when it could not be, and for an owner.
    SnapshotCase("delete", fullMatrix = true, screen = SnapshotScreen.Page) {
        AccountScreen(AccountUiState(salma, deleting = DeleteSheet()), {})
    },
    SnapshotCase("delete_busy") {
        AccountScreen(AccountUiState(salma, deleting = DeleteSheet(busy = true)), {}, reducedMotion = true)
    },
    SnapshotCase("delete_offline", fullMatrix = true) {
        AccountScreen(AccountUiState(salma, deleting = DeleteSheet(failed = Problem.of(Cause.Offline))), {})
    },
    SnapshotCase("delete_owner", fullMatrix = true) {
        AccountScreen(AccountUiState(salma, deleting = DeleteSheet(refused = true)), {})
    },

    // A1c: «صورتك», with the letter as the choice, with a picture chosen, and with a choice that could not be kept.
    SnapshotCase("picture", fullMatrix = true, screen = SnapshotScreen.Page) {
        PictureScreen(PictureUiState(name = "سلمى"), {})
    },
    SnapshotCase("picture_chosen", fullMatrix = true) { PictureScreen(PictureUiState(name = "سلمى", chosen = 14), {}) },
    SnapshotCase("picture_offline", fullMatrix = true) {
        PictureScreen(PictureUiState(name = "سلمى", chosen = 14, failed = Problem.of(Cause.Offline)), {})
    },
    SnapshotCase("picture_storage") {
        PictureScreen(PictureUiState(name = "سلمى", failed = Problem.of(Cause.Storage)), {})
    },
    // A page with nobody to choose for is leaving: its bar, and nothing under it.
    SnapshotCase("picture_nobody") { PictureScreen(PictureUiState(), {}) },

    // A7: the six rules.
    SnapshotCase("rules", fullMatrix = true, screen = SnapshotScreen.Page) { RulesScreen({}) },

    // A9 for a signed-in person: «عندنا» over what the page had; and for a person who holds a role, the line in the
    // switch's place.
    SnapshotCase("what_we_keep_signed_in", fullMatrix = true, screen = SnapshotScreen.Page) {
        WhatWeKeepScreen(WhatWeKeepUiState(counts = true, counting = true, told = true, signedIn = true), {})
    },
    // A phone that is told of its account: the address has its row, the update's number says it is the same one,
    // and the line under «ما نعدّه» says what that means for the counts.
    SnapshotCase("what_we_keep_signed_in_told", fullMatrix = true, screen = SnapshotScreen.Page) {
        val told = WhatWeKeepUiState(counts = true, counting = true, told = true, signedIn = true, addressKept = true)
        WhatWeKeepScreen(told, {})
    },
    // The lives' reminders, and for whoever set a live its plan with their time zone: a row each, while it is kept.
    SnapshotCase("what_we_keep_blocked") {
        WhatWeKeepScreen(WhatWeKeepUiState(counts = true, counting = true, signedIn = true, blockedKept = true), {})
    },
    SnapshotCase("what_we_keep_reminders", fullMatrix = true) {
        val reminded = WhatWeKeepUiState(
            counts = true,
            counting = true,
            told = true,
            signedIn = true,
            addressKept = true,
            remindersKept = true,
        )
        WhatWeKeepScreen(reminded, {})
    },
    SnapshotCase("what_we_keep_lives") {
        val reciter = WhatWeKeepUiState(
            counts = true,
            counting = true,
            signedIn = true,
            holdsRole = true,
            remindersKept = true,
            livesKept = true,
        )
        WhatWeKeepScreen(reciter, {})
    },
    SnapshotCase("what_we_keep_role", fullMatrix = true) {
        val role = WhatWeKeepUiState(counts = true, counting = true, signedIn = true, holdsRole = true)
        WhatWeKeepScreen(role, {})
    },
    // A build that counts nothing says nothing of counting, to a person who holds a role too.
    SnapshotCase("what_we_keep_role_nothing_counted") {
        WhatWeKeepScreen(WhatWeKeepUiState(counts = false, counting = true, signedIn = true, holdsRole = true), {})
    },
    // الإعدادات for a signed-in person: the privacy row's line is the board's.
    SnapshotCase("settings_signed_in") {
        val update = UpdateRow(AppVersion(1000, "1.0"), selfUpdating = true)
        SettingsScreen(SettingsUiState(Look(), update, moonReminders = false, signedIn = true, blocked = 0), {})
    },
    // «المحجوبون» (A3's row, and its page, which no frame draws): two people, one with no name; nobody; and one who
    // could not be let go.
    SnapshotCase("settings_blocked") {
        val update = UpdateRow(AppVersion(1000, "1.0"), selfUpdating = true)
        SettingsScreen(SettingsUiState(Look(), update, moonReminders = false, signedIn = true, blocked = 2), {})
    },
    SnapshotCase("blocked", fullMatrix = true, screen = SnapshotScreen.Page) {
        BlockedScreen(BlockedUiState(blockedPeople), {})
    },
    SnapshotCase("blocked_nobody", fullMatrix = true) { BlockedScreen(BlockedUiState(), {}) },
    SnapshotCase("blocked_failed", fullMatrix = true) {
        BlockedScreen(BlockedUiState(blockedPeople, failed = Problem.of(Cause.Offline)), {})
    },
)

private val blockedPeople = listOf(Face(PersonId("omar"), "عمر", 9), Face(PersonId("nameless"), null, null))

private val both = listOf(SignInProvider.Google, SignInProvider.Apple)
private val visitor = AccountWho.Visitor(both)

/** The board's own person (A1): سلمى, since March 2026, account 48217730. */
private val salma = AccountWho.Member(
    name = "سلمى",
    picture = null,
    role = Role.Member,
    number = "48217730",
    since = LocalDate(2026, 3, 14),
)
private val unnamed = salma.copy(name = null)

private fun signInFailed(cause: Cause, again: Boolean = false) = AccountUiState(
    who = visitor,
    signIn = SignInSheet(both, failed = Problem.of(cause, again), failedWith = SignInProvider.Google),
)
