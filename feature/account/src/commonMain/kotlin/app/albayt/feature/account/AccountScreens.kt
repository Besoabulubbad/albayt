package app.albayt.feature.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.MarkHead
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.platform.AppVersion
import app.albayt.feature.account.resources.Res
import app.albayt.feature.account.resources.about_name
import app.albayt.feature.account.resources.about_sources
import app.albayt.feature.account.resources.about_sources_about
import app.albayt.feature.account.resources.about_text
import app.albayt.feature.account.resources.about_title
import app.albayt.feature.account.resources.account_about
import app.albayt.feature.account.resources.account_back
import app.albayt.feature.account.resources.account_settings
import app.albayt.feature.account.resources.account_settings_about
import app.albayt.feature.account.resources.account_title
import app.albayt.feature.account.resources.keep_title
import app.albayt.feature.account.resources.sources_app_font
import app.albayt.feature.account.resources.sources_app_font_from
import app.albayt.feature.account.resources.sources_cities
import app.albayt.feature.account.resources.sources_cities_from
import app.albayt.feature.account.resources.sources_cities_terms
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
import app.albayt.feature.account.resources.sources_words
import app.albayt.feature.account.resources.sources_words_from
import app.albayt.feature.account.resources.sources_words_link
import app.albayt.feature.account.resources.update_version
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * حسابي as a visitor sees it (design v10 A1, without what an account brings): the way to الإعدادات and to «عن البيت».
 * The person's name, questions and shelf join with accounts (stage 5) and the shelf (stage 3).
 */
@Composable
fun AccountScreen(onBack: () -> Unit, onSettings: () -> Unit, onAbout: () -> Unit, modifier: Modifier = Modifier) {
    Page(stringResource(Res.string.account_title), onBack, modifier) {
        RowList(Modifier.padding(top = Space.s4)) {
            ListRow(
                title = stringResource(Res.string.account_settings),
                subtitle = stringResource(Res.string.account_settings_about),
                icon = AppIcon.Settings,
                trailing = RowTrailing.Chevron,
                onClick = onSettings,
            )
            Divider()
            ListRow(
                title = stringResource(Res.string.account_about),
                icon = AppIcon.Info,
                trailing = RowTrailing.Chevron,
                onClick = onAbout,
            )
        }
    }
}

/**
 * «عن البيت» (design v10 A8): the mark, the name, the [version] in use, one short paragraph, the sources, and the
 * way to «ما نحفظه عنك». «قواعد البيت» joins with the live.
 */
@Composable
fun AboutScreen(
    version: AppVersion,
    onBack: () -> Unit,
    onSources: () -> Unit,
    onWhatWeKeep: () -> Unit,
    modifier: Modifier = Modifier,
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
 * «مصادر النص والصوت»: where the Mushaf's text, its pages and fonts, the recitation and the rest come from, and on
 * what terms. Each name stands apart from the «،» around it, so a name in Latin letters keeps its place in the line.
 */
@Composable
fun SourcesScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val format = formatter()
    Page(stringResource(Res.string.sources_title), onBack, modifier) {
        RowList(Modifier.padding(top = Space.s4)) {
            sources.forEachIndexed { index, source ->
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
private fun Page(title: String, onBack: () -> Unit, modifier: Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
        TopBar(title = title, back = TopBarBack(stringResource(Res.string.account_back), onBack))
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.s24)) {
            content()
        }
    }
}

@Composable
private fun formatter(): AppFormatter {
    val language = LocalAppLanguage.current
    return remember(language) { AppFormatter(language) }
}
