package app.albayt.feature.dhikr

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.HizbRow
import app.albayt.core.designsystem.component.JuzBand
import app.albayt.core.designsystem.component.LocalReducedMotion
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.SheetAnswers
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.DailyDay
import app.albayt.core.domain.HizbSpan
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.feature.dhikr.resources.Res
import app.albayt.feature.dhikr.resources.daily_begins_at
import app.albayt.feature.dhikr.resources.daily_here
import app.albayt.feature.dhikr.resources.daily_juz
import app.albayt.feature.dhikr.resources.daily_page
import app.albayt.feature.dhikr.resources.daily_start_ask
import app.albayt.feature.dhikr.resources.daily_start_ask_line
import app.albayt.feature.dhikr.resources.daily_start_from
import app.albayt.feature.dhikr.resources.daily_start_here
import app.albayt.feature.dhikr.resources.dhikr_back
import app.albayt.feature.dhikr.resources.live_leave_later
import org.jetbrains.compose.resources.stringResource

/**
 * «ابدأ من حزب آخر» (the board's T8): the Mushaf's sixty hizbs under the bands of their juz.
 *
 * - **It is drawn as the index is,** with a hizb's own row alone: the reading goes by whole hizbs, so the index's
 *   quarters would each lead to a place the reading cannot begin from.
 * - **It opens at the juz of the hizb in hand,** whose circle alone is filled, with «أنت هنا».
 * - **A press asks once,** in a sheet that says where the hizb begins and where the person is now. «ابدأ من هنا»
 *   moves the place and closes the page; «ليس الآن» leaves everything as it was. The hizb whose first page is the
 *   place already asks nothing, and only closes the page.
 *
 * **States** are the daily pages': the bar alone while the sixty are read, the failure with «أعد المحاولة», content.
 */
@Composable
fun DailyHizbsScreen(
    state: DailyUiState,
    onIntent: (DailyIntent) -> Unit,
    modifier: Modifier = Modifier,
    still: Boolean = false,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val day = state.day
    val hizbs = state.hizbs
    Box(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
        Column {
            TopBar(
                title = stringResource(Res.string.daily_start_from),
                back = TopBarBack(stringResource(Res.string.dhikr_back)) { onIntent(DailyIntent.Back) },
            )
            when {
                state.failed -> DailyFailed(onIntent)
                day != null && hizbs != null -> {
                    val list = rememberLazyListState(bandOf(day.hizb.number))
                    LazyColumn(Modifier.fillMaxSize(), list, contentPadding = PaddingValues(bottom = Space.s16)) {
                        hizbs(hizbs, day.hizb.number, format, onIntent)
                    }
                }
            }
        }
        if (day != null) Question(state.startFrom, day, format, still, onIntent)
    }
}

private fun LazyListScope.hizbs(
    hizbs: List<HizbSpan>,
    inHand: Int,
    format: AppFormatter,
    onIntent: (DailyIntent) -> Unit,
) {
    hizbs.forEach { hizb ->
        if (hizb.number % HIZBS_IN_A_JUZ == 1) {
            val juz = (hizb.number + 1) / HIZBS_IN_A_JUZ
            item(key = "j$juz", contentType = "band") {
                JuzBand(
                    title = stringResource(Res.string.daily_juz, format.digits(juz)),
                    page = format.digits(hizb.firstPage),
                    pageSpoken = stringResource(Res.string.daily_page, format.digits(hizb.firstPage)),
                    head = true,
                )
            }
        }
        item(key = "h${hizb.number}", contentType = "row") {
            HizbRow(
                number = format.digits(hizb.number),
                numberSpoken = hizb.name(format),
                title = stringResource(
                    Res.string.daily_begins_at,
                    format.surah(hizb.surahName),
                    format.digits(hizb.from.ayah),
                ),
                page = format.digits(hizb.firstPage),
                pageSpoken = stringResource(Res.string.daily_page, format.digits(hizb.firstPage)),
                onClick = { onIntent(DailyIntent.Hizb.Ask(hizb.number)) },
                here = if (hizb.number == inHand) stringResource(Res.string.daily_here) else null,
            )
        }
    }
}

/** The one question before the place moves. It keeps what it asked, and the place it named, while it goes away. */
@Composable
private fun Question(
    asked: HizbSpan?,
    day: DailyDay,
    format: AppFormatter,
    still: Boolean,
    onIntent: (DailyIntent) -> Unit,
) {
    var shown by remember { mutableStateOf<Pair<HizbSpan, DailyDay>?>(null) }
    asked?.let { shown = it to day }
    ModalSheet(
        visible = asked != null,
        onDismiss = { onIntent(DailyIntent.CloseSheet) },
        reducedMotion = still || LocalReducedMotion.current,
        actions = {
            SheetAnswers(
                first = stringResource(Res.string.daily_start_here),
                onFirst = { onIntent(DailyIntent.Hizb.Start) },
                second = stringResource(Res.string.live_leave_later),
                onSecond = { onIntent(DailyIntent.CloseSheet) },
            )
        },
    ) {
        shown?.let { (hizb, now) ->
            SheetText(
                title = stringResource(Res.string.daily_start_ask, format.digits(hizb.number)),
                text = stringResource(
                    Res.string.daily_start_ask_line,
                    format.surah(hizb.surahName),
                    format.digits(hizb.firstPage),
                    format.digits(now.hizb.number),
                    format.digits(now.page),
                ),
            )
        }
    }
}

private const val HIZBS_IN_A_JUZ = 2

/** The place in the list of the band over [hizb]: each juz before it is a band and its two hizbs. */
private fun bandOf(hizb: Int): Int = (hizb - 1) / HIZBS_IN_A_JUZ * (HIZBS_IN_A_JUZ + 1)
