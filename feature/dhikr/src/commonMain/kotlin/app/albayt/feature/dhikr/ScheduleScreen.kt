package app.albayt.feature.dhikr

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.LiveBlocks
import app.albayt.core.designsystem.component.NoticeCard
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.feature.dhikr.resources.Res
import app.albayt.feature.dhikr.resources.dhikr_back
import app.albayt.feature.dhikr.resources.live_none_text
import app.albayt.feature.dhikr.resources.live_none_title
import app.albayt.feature.dhikr.resources.live_row_now
import app.albayt.feature.dhikr.resources.live_schedule_title
import org.jetbrains.compose.resources.stringResource

/**
 * «مواعيد البث», the page «الكل» opens from ذِكر, stateless. No frame draws it (the map of stage 5, part 1, "What
 * this stage needs and no frame draws", 5): it is the schedule whole, in the rows W2 and W2b draw.
 *
 * - **One list:** the lives on air first, each with «مباشر الآن» before who recites it and no bell; then every live
 *   to come by its hour, each with its bell. Under a row's line stand what it recites and, for a live that
 *   repeats, on which days.
 * - **Its other states** are ذِكر's own: grey blocks while the schedule is on its way, the card of E3 with no
 *   connection, the cause's line for any other failure, and «لا بث الآن» when the schedule holds no live.
 * - **A build with no service** has no way to this page. Reached all the same it draws its bar and nothing under
 *   it: there is no schedule to say anything of.
 * - **«ذكّرني»** is the row's bell, as on ذِكر, with the same sheet before the phone's own question (X1) and the
 *   same card under the list: what a reminder brings for someone who asked for one, and for a visitor that one
 *   needs an account.
 *
 * With [still], whatever moves is held still: so do the theme's reduced motion and the pictures.
 */
@Composable
fun ScheduleScreen(
    state: ScheduleUiState,
    onIntent: (ScheduleIntent) -> Unit,
    modifier: Modifier = Modifier,
    mayNotify: Boolean = true,
    still: Boolean = false,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    Box(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
        Column(Modifier.fillMaxSize()) {
            TopBar(
                title = stringResource(Res.string.live_schedule_title),
                back = TopBarBack(stringResource(Res.string.dhikr_back)) { onIntent(ScheduleIntent.Back) },
            )
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.s24)) {
                when (val part = state.part) {
                    LivePart.NotHere -> Unit
                    LivePart.Loading -> if (rememberLoadingBlocksShown(true)) LiveBlocks()
                    is LivePart.Unknown -> UnknownCard(part.cause, onIntent)
                    is LivePart.Known -> {
                        EveryLive(part, format, onIntent, mayNotify, reminds = state.viewer.signedIn)
                        ReminderCard(state, part, mayNotify, onIntent)
                    }
                }
            }
        }
        SaidLine(state.said, onIntent)
        LeaveSheet(state, onIntent, still)
    }
}

@Composable
private fun EveryLive(
    part: LivePart.Known,
    format: AppFormatter,
    onIntent: (ScheduleIntent) -> Unit,
    mayNotify: Boolean,
    reminds: Boolean,
) {
    if (part.onAir.isEmpty() && part.coming.isEmpty()) {
        NoticeCard(
            stringResource(Res.string.live_none_title),
            stringResource(Res.string.live_none_text),
            Modifier.padding(horizontal = Space.screenGutter),
        )
        return
    }
    RowList {
        var first = true
        part.onAir.forEach { live ->
            if (!first) Divider()
            first = false
            ListRow(
                title = live.title,
                // It has no bell and opens nothing, so nothing makes it one thing: a screen reader hears its lines
                // together all the same, as it hears a row that has a bell.
                modifier = Modifier.semantics(mergeDescendants = true) {},
                subtitle = format.parts(
                    listOfNotNull(stringResource(Res.string.live_row_now), reciterLine(live.reciter, format)),
                ),
                note = announcedLine(live.announced, format),
                strongTitle = true,
            )
        }
        part.coming.forEach { live ->
            if (!first) Divider()
            first = false
            val about = listOfNotNull(announcedLine(live.announced, format), repeatLine(live.repeat, format))
            val note = about.takeIf { it.isNotEmpty() }?.let(format::parts)
            ComingRow(live, part, format, onIntent, mayNotify, note, reminds)
        }
    }
}
