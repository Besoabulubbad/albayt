package app.albayt.feature.clip

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.albayt.core.common.Cause
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.clip.ClipProgress
import app.albayt.core.designsystem.clip.RowStep
import app.albayt.core.designsystem.clip.StepRow
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.OptionBox
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.SheetAnswers
import app.albayt.core.designsystem.component.SheetTitle
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.core.model.ClipFollow
import app.albayt.core.model.ClipShape
import app.albayt.core.ui.dataOrNull
import app.albayt.core.ui.words
import app.albayt.feature.clip.resources.Res
import app.albayt.feature.clip.resources.clip_ayah_after
import app.albayt.feature.clip.resources.clip_ayah_before
import app.albayt.feature.clip.resources.clip_ayahs
import app.albayt.feature.clip.resources.clip_done
import app.albayt.feature.clip.resources.clip_fetch
import app.albayt.feature.clip.resources.clip_fetch_body
import app.albayt.feature.clip.resources.clip_fetch_body_many
import app.albayt.feature.clip.resources.clip_fetch_later
import app.albayt.feature.clip.resources.clip_fetch_offline
import app.albayt.feature.clip.resources.clip_fetch_offline_many
import app.albayt.feature.clip.resources.clip_fetch_title
import app.albayt.feature.clip.resources.clip_fetch_title_many
import app.albayt.feature.clip.resources.clip_fetching
import app.albayt.feature.clip.resources.clip_follow
import app.albayt.feature.clip.resources.clip_from
import app.albayt.feature.clip.resources.clip_network_body
import app.albayt.feature.clip.resources.clip_network_now
import app.albayt.feature.clip.resources.clip_network_title
import app.albayt.feature.clip.resources.clip_network_wifi
import app.albayt.feature.clip.resources.clip_retry
import app.albayt.feature.clip.resources.clip_shape
import app.albayt.feature.clip.resources.clip_stop
import app.albayt.feature.clip.resources.clip_to
import app.albayt.feature.clip.resources.clip_too_long
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The sheets of a clip's page: its three choices, and the recitation that is brought first (V6). */
@Composable
internal fun ClipSheets(
    state: ClipUiState,
    format: AppFormatter,
    onIntent: (ClipIntent) -> Unit,
    reducedMotion: Boolean,
) {
    val sheet = state.sheet
    val close = { onIntent(ClipIntent.CloseSheet) }
    ModalSheet(
        sheet == ClipSheet.Ayahs,
        close,
        reducedMotion = reducedMotion,
        actions = { Button(stringResource(Res.string.clip_done), close, Modifier.fillMaxWidth()) },
    ) { Ayahs(state, format, onIntent) }
    ModalSheet(sheet == ClipSheet.Shape, close, reducedMotion = reducedMotion) {
        Options(Res.string.clip_shape, ClipShape.entries, state.choice.shape, { it.words() }) {
            onIntent(ClipIntent.Shape(it))
        }
    }
    ModalSheet(sheet == ClipSheet.Follow, close, reducedMotion = reducedMotion) {
        Options(Res.string.clip_follow, ClipFollow.entries, state.choice.follow, { it.words() }) {
            onIntent(ClipIntent.Follow(it))
        }
    }
    FetchSheet(state, format, onIntent, reducedMotion)
    NetworkSheet(sheet as? ClipSheet.Network, format, onIntent, reducedMotion)
}

/** «الآيات»: from an ayah to an ayah of the same surah, one at a time; the clip behind it follows. */
@Composable
private fun Ayahs(state: ClipUiState, format: AppFormatter, onIntent: (ClipIntent) -> Unit) {
    val run = state.run
    val most = state.content.dataOrNull?.surah?.ayahCount ?: run.to
    val before = stringResource(Res.string.clip_ayah_before)
    val after = stringResource(Res.string.clip_ayah_after)
    fun step(from: Int, to: Int): (() -> Unit)? = {
        onIntent(ClipIntent.Run(from, to))
    }.takeIf { from in 1..to && to <= most }
    SheetTitle(
        stringResource(Res.string.clip_ayahs),
        Modifier.padding(bottom = Space.s10),
        value = state.lengthMs?.let { lengthOf(it, format) },
    )
    RowList(inSheet = true) {
        StepRow(
            stringResource(Res.string.clip_from),
            format.digits(run.from),
            back = RowStep(before, step(run.from - 1, run.to)),
            on = RowStep(after, step(run.from + 1, run.to)),
        )
        Divider()
        StepRow(
            stringResource(Res.string.clip_to),
            format.digits(run.to),
            back = RowStep(before, step(run.from, run.to - 1)),
            on = RowStep(after, step(run.from, run.to + 1)),
        )
    }
    if (state.tooLong) Words(stringResource(Res.string.clip_too_long))
}

@Composable
private fun <T> Options(
    title: StringResource,
    options: List<T>,
    chosen: T,
    words: (T) -> StringResource,
    onChoose: (T) -> Unit,
) {
    SheetTitle(stringResource(title), Modifier.padding(bottom = Space.s10))
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        options.forEach { OptionBox(stringResource(words(it)), it == chosen, { onChoose(it) }) }
    }
}

/** V6: the recitation comes first, once, with its size; then how much of it has come, or why it did not. */
@Composable
private fun FetchSheet(
    state: ClipUiState,
    format: AppFormatter,
    onIntent: (ClipIntent) -> Unit,
    reducedMotion: Boolean,
) {
    val now = state.sheet as? ClipSheet.Fetch
    val fetch = lastOf(now)
    val many = state.run.to > state.run.from
    val close = { onIntent(ClipIntent.CloseSheet) }
    ModalSheet(
        now != null,
        close,
        reducedMotion = reducedMotion,
        actions = {
            when {
                fetch == null -> Unit
                fetch.percent != null ->
                    Button(stringResource(Res.string.clip_stop), close, Modifier.fillMaxWidth(), ButtonKind.Secondary)
                else -> SheetAnswers(
                    first = stringResource(if (fetch.problem == null) Res.string.clip_fetch else Res.string.clip_retry),
                    onFirst = { onIntent(ClipIntent.Fetch) },
                    second = stringResource(Res.string.clip_fetch_later),
                    onSecond = close,
                )
            }
        },
    ) {
        if (fetch == null) return@ModalSheet
        SheetTitle(stringResource(if (many) Res.string.clip_fetch_title_many else Res.string.clip_fetch_title))
        when {
            fetch.percent != null -> {
                Words(stringResource(Res.string.clip_fetching, format.percent(fetch.percent)))
                ClipProgress(fetch.percent / WHOLE)
            }
            fetch.problem?.cause == Cause.Offline || fetch.problem?.cause == Cause.Lost -> Words(
                stringResource(if (many) Res.string.clip_fetch_offline_many else Res.string.clip_fetch_offline),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            fetch.problem != null -> Words(
                fetch.problem.words()?.body.orEmpty(),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            else -> Words(
                stringResource(
                    if (many) Res.string.clip_fetch_body_many else Res.string.clip_fetch_body,
                    sizeOf(fetch.bytes, format),
                ),
            )
        }
    }
}

/** The app's own question on mobile data, for a person who keeps downloads to Wi-Fi. It is asked of this part alone. */
@Composable
private fun NetworkSheet(
    now: ClipSheet.Network?,
    format: AppFormatter,
    onIntent: (ClipIntent) -> Unit,
    reducedMotion: Boolean,
) {
    val asked = lastOf(now)
    ModalSheet(
        now != null,
        { onIntent(ClipIntent.CloseSheet) },
        reducedMotion = reducedMotion,
        actions = {
            SheetAnswers(
                first = stringResource(Res.string.clip_network_now),
                onFirst = { onIntent(ClipIntent.FetchAnyway) },
                second = stringResource(Res.string.clip_network_wifi),
                onSecond = { onIntent(ClipIntent.CloseSheet) },
            )
        },
    ) {
        SheetTitle(stringResource(Res.string.clip_network_title))
        if (asked != null) Words(stringResource(Res.string.clip_network_body, sizeOf(asked.bytes, format)))
    }
}

@Composable
private fun Words(text: String, modifier: Modifier = Modifier) = BasicText(
    text,
    modifier.fillMaxWidth().padding(top = Space.s4, bottom = Space.s12),
    style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
)

/** What a sheet was about, kept while it goes down. */
@Composable
private fun <T : Any> lastOf(now: T?): T? {
    var last by remember { mutableStateOf(now) }
    if (now != null) last = now
    return now ?: last
}

private const val WHOLE = 100f
