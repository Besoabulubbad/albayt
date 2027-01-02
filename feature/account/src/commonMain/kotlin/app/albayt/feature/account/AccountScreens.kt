package app.albayt.feature.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.AccountHead
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.HeadAct
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.MarkHead
import app.albayt.core.designsystem.component.NumberedRow
import app.albayt.core.designsystem.component.PersonRole
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.Toast
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.live.RequestState
import app.albayt.core.live.Role
import app.albayt.core.live.deleteRefusal
import app.albayt.core.platform.AppVersion
import app.albayt.feature.account.resources.Res
import app.albayt.feature.account.resources.about_name
import app.albayt.feature.account.resources.about_sources
import app.albayt.feature.account.resources.about_sources_about
import app.albayt.feature.account.resources.about_text
import app.albayt.feature.account.resources.about_title
import app.albayt.feature.account.resources.account_about
import app.albayt.feature.account.resources.account_back
import app.albayt.feature.account.resources.account_copied
import app.albayt.feature.account.resources.account_copy
import app.albayt.feature.account.resources.account_delete
import app.albayt.feature.account.resources.account_edit
import app.albayt.feature.account.resources.account_number
import app.albayt.feature.account.resources.account_picture
import app.albayt.feature.account.resources.account_rules
import app.albayt.feature.account.resources.account_settings
import app.albayt.feature.account.resources.account_settings_about
import app.albayt.feature.account.resources.account_sign_in
import app.albayt.feature.account.resources.account_sign_in_about
import app.albayt.feature.account.resources.account_sign_in_trial
import app.albayt.feature.account.resources.account_sign_out
import app.albayt.feature.account.resources.account_since
import app.albayt.feature.account.resources.account_title
import app.albayt.feature.account.resources.keep_title
import app.albayt.feature.account.resources.month_1
import app.albayt.feature.account.resources.month_10
import app.albayt.feature.account.resources.month_11
import app.albayt.feature.account.resources.month_12
import app.albayt.feature.account.resources.month_2
import app.albayt.feature.account.resources.month_3
import app.albayt.feature.account.resources.month_4
import app.albayt.feature.account.resources.month_5
import app.albayt.feature.account.resources.month_6
import app.albayt.feature.account.resources.month_7
import app.albayt.feature.account.resources.month_8
import app.albayt.feature.account.resources.month_9
import app.albayt.feature.account.resources.reciting_ask
import app.albayt.feature.account.resources.reciting_ask_about
import app.albayt.feature.account.resources.reciting_row_accepted
import app.albayt.feature.account.resources.reciting_row_declined
import app.albayt.feature.account.resources.reciting_row_sent
import app.albayt.feature.account.resources.reciting_row_talked
import app.albayt.feature.account.resources.reciting_row_writing
import app.albayt.feature.account.resources.reciting_title
import app.albayt.feature.account.resources.rules_1
import app.albayt.feature.account.resources.rules_2
import app.albayt.feature.account.resources.rules_3
import app.albayt.feature.account.resources.rules_4
import app.albayt.feature.account.resources.rules_5
import app.albayt.feature.account.resources.rules_6
import app.albayt.feature.account.resources.rules_title
import app.albayt.feature.account.resources.sources_app_font
import app.albayt.feature.account.resources.sources_app_font_from
import app.albayt.feature.account.resources.sources_cities
import app.albayt.feature.account.resources.sources_cities_from
import app.albayt.feature.account.resources.sources_cities_terms
import app.albayt.feature.account.resources.sources_clips
import app.albayt.feature.account.resources.sources_clips_from
import app.albayt.feature.account.resources.sources_clips_timings
import app.albayt.feature.account.resources.sources_icons
import app.albayt.feature.account.resources.sources_icons_from
import app.albayt.feature.account.resources.sources_icons_terms
import app.albayt.feature.account.resources.sources_moon
import app.albayt.feature.account.resources.sources_moon_by
import app.albayt.feature.account.resources.sources_moon_from
import app.albayt.feature.account.resources.sources_moon_terms
import app.albayt.feature.account.resources.sources_open_font
import app.albayt.feature.account.resources.sources_pages
import app.albayt.feature.account.resources.sources_pages_from
import app.albayt.feature.account.resources.sources_pages_through
import app.albayt.feature.account.resources.sources_recitation
import app.albayt.feature.account.resources.sources_recitation_from
import app.albayt.feature.account.resources.sources_recitation_timings
import app.albayt.feature.account.resources.sources_recitations
import app.albayt.feature.account.resources.sources_recitations_from
import app.albayt.feature.account.resources.sources_recitations_timings
import app.albayt.feature.account.resources.sources_sky
import app.albayt.feature.account.resources.sources_sky_by
import app.albayt.feature.account.resources.sources_sky_from
import app.albayt.feature.account.resources.sources_sky_terms
import app.albayt.feature.account.resources.sources_stars
import app.albayt.feature.account.resources.sources_stars_by
import app.albayt.feature.account.resources.sources_stars_from
import app.albayt.feature.account.resources.sources_text
import app.albayt.feature.account.resources.sources_text_from
import app.albayt.feature.account.resources.sources_text_link
import app.albayt.feature.account.resources.sources_title
import app.albayt.feature.account.resources.sources_verse_font
import app.albayt.feature.account.resources.sources_verse_font_by
import app.albayt.feature.account.resources.sources_verse_font_from
import app.albayt.feature.account.resources.sources_voice
import app.albayt.feature.account.resources.sources_voice_apache
import app.albayt.feature.account.resources.sources_voice_bsd
import app.albayt.feature.account.resources.sources_voice_livekit
import app.albayt.feature.account.resources.sources_voice_webrtc
import app.albayt.feature.account.resources.sources_words
import app.albayt.feature.account.resources.sources_words_from
import app.albayt.feature.account.resources.sources_words_link
import app.albayt.feature.account.resources.update_version
import kotlinx.coroutines.delay
import kotlinx.datetime.number
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * حسابي, stateless (design v10 A1, A1b; docs/specs/screens/account.md): the page as the session says whom it is for,
 * with the one sheet that is open over it.
 *
 * - **A visitor in a build with no way in,** which is every published build until the service exists: the way to
 *   الإعدادات and to «عن البيت», as the page has been since it was built. Nothing on it speaks of an account.
 * - **A visitor in a build with a way in:** a row «دخول» over them, which opens the sheet «الدخول» (A4), and
 *   «قواعد البيت» between them. While the way in is being tried, one line under the row says so, and why this
 *   person is shown it.
 * - **A signed-in person:** the account's head, with the role's tag for a person who holds one, the account's number,
 *   which a press copies, and «عدّل»; then الإعدادات, «قواعد البيت» and «عن البيت»; then خروج and, under it, «احذف
 *   حسابي», which an owner of the house is not shown. The rows the board draws beside them (أسئلتي, مرجعياتي, «رأيك»,
 *   «الآراء») join with their pages.
 * - **A person who has not chosen a name yet** sees nothing of the account under the sheet that asks for it, as the
 *   board draws A4b.
 */
@Composable
fun AccountScreen(
    state: AccountUiState,
    onIntent: (AccountIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    Box(modifier.fillMaxSize()) {
        Page(stringResource(Res.string.account_title), { onIntent(AccountIntent.Back) }, Modifier) {
            when (val who = state.who) {
                is AccountWho.Visitor -> VisitorRows(who, onIntent)
                is AccountWho.Member -> if (who.name != null) MemberPage(who, who.name, state.reciting, onIntent)
            }
        }
        Copied(state.copied, onIntent)
        AccountSheets(state, onIntent, reducedMotion)
    }
}

@Composable
private fun VisitorRows(who: AccountWho.Visitor, onIntent: (AccountIntent) -> Unit) {
    val mayEnter = who.ways.isNotEmpty()
    if (mayEnter) {
        val under = if (who.onTrial) Modifier else Modifier.padding(bottom = Space.s8)
        RowList(Modifier.padding(top = Space.s4).then(under)) {
            ListRow(
                title = stringResource(Res.string.account_sign_in),
                subtitle = stringResource(Res.string.account_sign_in_about),
                icon = AppIcon.Person,
                trailing = RowTrailing.Chevron,
                onClick = { onIntent(AccountIntent.AskSignIn) },
            )
        }
        // The way in is being tried: who is shown it, and why, in one plain line.
        if (who.onTrial) Note(stringResource(Res.string.account_sign_in_trial), Modifier.padding(bottom = Space.s8))
    }
    // The rules speak of the live and of an account: a build that has neither does not show them (ADR 0048).
    PlacesRows(rules = mayEnter, onIntent, if (mayEnter) Modifier else Modifier.padding(top = Space.s4))
}

/** The account's head (A1, A1b), the rows under it, and خروج alone, as the board draws it. */
@Composable
private fun MemberPage(
    who: AccountWho.Member,
    name: String,
    reciting: RecitingRow?,
    onIntent: (AccountIntent) -> Unit,
) {
    val format = formatter()
    val number = who.number.toLongOrNull()?.let(format::digits) ?: who.number
    AccountHead(
        name = name,
        pictureNumber = who.picture,
        role = who.role.tag(),
        line = stringResource(
            Res.string.account_since,
            stringResource(monthName(who.since.month.number)),
            format.digits(who.since.year),
        ),
        number = stringResource(Res.string.account_number, number),
        copy = HeadAct(stringResource(Res.string.account_copy)) { onIntent(AccountIntent.CopyNumber) },
        picture = HeadAct(stringResource(Res.string.account_picture)) { onIntent(AccountIntent.OpenPicture) },
        edit = HeadAct(stringResource(Res.string.account_edit)) { onIntent(AccountIntent.Edit) },
    )
    RecitingRow(reciting, onIntent)
    PlacesRows(rules = true, onIntent, Modifier.padding(bottom = Space.s8))
    RowList {
        ListRow(
            title = stringResource(Res.string.account_sign_out),
            icon = AppIcon.SignOut,
            onClick = { onIntent(AccountIntent.AskLeave) },
        )
        // An owner's account is not deleted from the app, so an owner is not offered it (the rules' own word).
        if (deleteRefusal(who.role) == null) {
            Divider()
            ListRow(
                title = stringResource(Res.string.account_delete),
                icon = AppIcon.Delete,
                onClick = { onIntent(AccountIntent.AskDelete) },
            )
        }
    }
}

/**
 * The row of the request to become a reciter (ADR 0054), in a list of its own over the places: «اطلب أن تتلو» for a
 * member with no request, and «طلبك أن تتلو» with where it stands for a person who has one.
 */
@Composable
private fun RecitingRow(row: RecitingRow?, onIntent: (AccountIntent) -> Unit) {
    if (row == null) return
    val (title, line) = when (row) {
        RecitingRow.Ask -> Res.string.reciting_ask to Res.string.reciting_ask_about
        is RecitingRow.Mine -> Res.string.reciting_title to when (row.state) {
            RequestState.BeingWritten, RequestState.TakenBack -> Res.string.reciting_row_writing
            RequestState.Sent -> Res.string.reciting_row_sent
            RequestState.InConversation -> Res.string.reciting_row_talked
            RequestState.Accepted -> Res.string.reciting_row_accepted
            RequestState.Declined -> Res.string.reciting_row_declined
        }
    }
    RowList(Modifier.padding(bottom = Space.s8)) {
        ListRow(
            title = stringResource(title),
            subtitle = stringResource(line),
            icon = AppIcon.Reciter,
            trailing = RowTrailing.Chevron,
            onClick = { onIntent(AccountIntent.OpenReciting) },
        )
    }
}

/** The ways to the pages every person has: الإعدادات and «عن البيت», with «قواعد البيت» between them where it shows. */
@Composable
private fun PlacesRows(rules: Boolean, onIntent: (AccountIntent) -> Unit, modifier: Modifier) {
    RowList(modifier) {
        ListRow(
            title = stringResource(Res.string.account_settings),
            subtitle = stringResource(Res.string.account_settings_about),
            icon = AppIcon.Settings,
            trailing = RowTrailing.Chevron,
            onClick = { onIntent(AccountIntent.OpenSettings) },
        )
        if (rules) {
            Divider()
            ListRow(
                title = stringResource(Res.string.account_rules),
                icon = AppIcon.Rules,
                trailing = RowTrailing.Chevron,
                onClick = { onIntent(AccountIntent.OpenRules) },
            )
        }
        Divider()
        ListRow(
            title = stringResource(Res.string.account_about),
            icon = AppIcon.Info,
            trailing = RowTrailing.Chevron,
            onClick = { onIntent(AccountIntent.OpenAbout) },
        )
    }
}

/** The line that says the number was copied: it stands at the page's foot for four seconds, and is said once. */
@Composable
private fun Copied(shown: Boolean, onIntent: (AccountIntent) -> Unit) {
    if (!shown) return
    LaunchedEffect(Unit) {
        delay(COPIED_MS)
        onIntent(AccountIntent.CopiedShown)
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Toast(
            stringResource(Res.string.account_copied),
            modifier = Modifier
                .padding(start = Space.s14, end = Space.s14, bottom = Space.s12)
                .semantics { liveRegion = LiveRegionMode.Polite },
            icon = AppIcon.Copy,
        )
    }
}

/**
 * A role as its tag says it. A member has none; the first owner's is an owner's, as the board draws no other
 * (docs/specs/screens/account.md, "A person, as drawn").
 */
internal fun Role.tag(): PersonRole? = when (this) {
    Role.Visitor, Role.Member -> null
    Role.Reciter -> PersonRole.Reciter
    Role.Moderator -> PersonRole.Moderator
    Role.SeniorModerator -> PersonRole.SeniorModerator
    Role.Owner, Role.TopOwner -> PersonRole.Owner
}

private val months = listOf(
    Res.string.month_1, Res.string.month_2, Res.string.month_3, Res.string.month_4,
    Res.string.month_5, Res.string.month_6, Res.string.month_7, Res.string.month_8,
    Res.string.month_9, Res.string.month_10, Res.string.month_11, Res.string.month_12,
)

/** The name of the month whose number in its year is [number], from 1. */
internal fun monthName(number: Int): StringResource = months[number - 1]

/** How long the line that says the number was copied stands: a line of confirmation's four seconds. */
private const val COPIED_MS = 4_000L

/**
 * «قواعد البيت» (design v10 A7): the six rules the owner chose on 23 December 2026, each a numbered row. A page of
 * fixed words. It is reached only in a build that has an account or a live to speak of.
 */
@Composable
fun RulesScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val format = formatter()
    Page(stringResource(Res.string.rules_title), onBack, modifier) {
        RowList(Modifier.padding(top = Space.s4)) {
            rules.forEachIndexed { index, rule ->
                if (index > 0) Divider()
                NumberedRow(format.digits(index + 1), stringResource(rule))
            }
        }
    }
}

private val rules = listOf(
    Res.string.rules_1,
    Res.string.rules_2,
    Res.string.rules_3,
    Res.string.rules_4,
    Res.string.rules_5,
    Res.string.rules_6,
)

/**
 * «عن البيت» (design v10 A8): the mark, the name, the [version] in use, one short paragraph, the sources, the rules,
 * and the way to «ما نحفظه عنك». The row «قواعد البيت» shows where it is given something to open ([onRules]): the
 * rules speak of the live and of an account, so a build that has neither does not show them.
 */
@Composable
fun AboutScreen(
    version: AppVersion,
    onBack: () -> Unit,
    onSources: () -> Unit,
    onWhatWeKeep: () -> Unit,
    modifier: Modifier = Modifier,
    onRules: (() -> Unit)? = null,
) {
    val format = formatter()
    Page(stringResource(Res.string.about_title), onBack, modifier) {
        MarkHead(
            name = stringResource(Res.string.about_name),
            line = stringResource(Res.string.update_version, format.version(version.name)),
            modifier = Modifier.padding(top = Space.s10, bottom = Space.s14),
        )
        BasicText(
            stringResource(Res.string.about_text),
            style = AppTheme.text.body.copy(color = AppTheme.colors.text, textAlign = TextAlign.Center),
            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.s24).padding(bottom = Space.s14),
        )
        RowList {
            ListRow(
                title = stringResource(Res.string.about_sources),
                subtitle = stringResource(Res.string.about_sources_about),
                icon = AppIcon.Quran,
                trailing = RowTrailing.Chevron,
                onClick = onSources,
            )
            if (onRules != null) {
                Divider()
                ListRow(
                    title = stringResource(Res.string.account_rules),
                    icon = AppIcon.Rules,
                    trailing = RowTrailing.Chevron,
                    onClick = onRules,
                )
            }
            Divider()
            ListRow(
                title = stringResource(Res.string.keep_title),
                icon = AppIcon.Locked,
                trailing = RowTrailing.Chevron,
                onClick = onWhatWeKeep,
            )
        }
    }
}

/** One source: what it gives the app, then whose it is and on what terms. */
private class Source(val what: StringResource, val from: List<StringResource>)

/** What the app holds from others, in the order a reader meets it (THIRD_PARTY.md). */
private val sources = listOf(
    Source(Res.string.sources_text, listOf(Res.string.sources_text_from, Res.string.sources_text_link)),
    Source(Res.string.sources_pages, listOf(Res.string.sources_pages_from, Res.string.sources_pages_through)),
    Source(
        Res.string.sources_verse_font,
        listOf(Res.string.sources_verse_font_from, Res.string.sources_verse_font_by, Res.string.sources_open_font),
    ),
    Source(
        Res.string.sources_recitation,
        listOf(Res.string.sources_recitation_from, Res.string.sources_recitation_timings),
    ),
    Source(
        Res.string.sources_recitations,
        listOf(Res.string.sources_recitations_from, Res.string.sources_recitations_timings),
    ),
    Source(Res.string.sources_clips, listOf(Res.string.sources_clips_from, Res.string.sources_clips_timings)),
    Source(Res.string.sources_words, listOf(Res.string.sources_words_from, Res.string.sources_words_link)),
    Source(Res.string.sources_app_font, listOf(Res.string.sources_app_font_from, Res.string.sources_open_font)),
    Source(Res.string.sources_icons, listOf(Res.string.sources_icons_from, Res.string.sources_icons_terms)),
    Source(
        Res.string.sources_sky,
        listOf(Res.string.sources_sky_from, Res.string.sources_sky_by, Res.string.sources_sky_terms),
    ),
    Source(Res.string.sources_cities, listOf(Res.string.sources_cities_from, Res.string.sources_cities_terms)),
    Source(Res.string.sources_stars, listOf(Res.string.sources_stars_from, Res.string.sources_stars_by)),
    Source(
        Res.string.sources_moon,
        listOf(Res.string.sources_moon_from, Res.string.sources_moon_by, Res.string.sources_moon_terms),
    ),
)

/**
 * The voice of a live: LiveKit's library and the WebRTC it brings (ADR 0058). Only a build that holds the library
 * names it; the store's build and the iPhone app do not hold it, and say nothing of it.
 */
private val voiceSource = Source(
    Res.string.sources_voice,
    listOf(
        Res.string.sources_voice_livekit,
        Res.string.sources_voice_apache,
        Res.string.sources_voice_webrtc,
        Res.string.sources_voice_bsd,
    ),
)

/**
 * «مصادر النص والصوت»: where the Mushaf's text, its pages and fonts, the recitation and the rest come from, and on
 * what terms. Each name stands apart from the «،» around it, so a name in Latin letters keeps its place in the line.
 * With [voiceLibrary], which is a build that holds the voice library, the page names it too, last.
 */
@Composable
fun SourcesScreen(onBack: () -> Unit, modifier: Modifier = Modifier, voiceLibrary: Boolean = false) {
    val format = formatter()
    val held = if (voiceLibrary) sources + voiceSource else sources
    Page(stringResource(Res.string.sources_title), onBack, modifier) {
        RowList(Modifier.padding(top = Space.s4)) {
            held.forEachIndexed { index, source ->
                if (index > 0) Divider()
                ListRow(
                    title = stringResource(source.what),
                    subtitle = format.parts(source.from.map { format.isolate(stringResource(it)) }),
                )
            }
        }
    }
}

/** A page of حسابي: its top bar with the way back, and what scrolls under it. */
@Composable
internal fun Page(title: String, onBack: () -> Unit, modifier: Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
        TopBar(title = title, back = TopBarBack(stringResource(Res.string.account_back), onBack))
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.s24)) {
            content()
        }
    }
}
