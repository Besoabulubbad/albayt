package app.albayt.feature.clip

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.clip.ClipDesigns
import app.albayt.core.designsystem.clip.ClipPicture
import app.albayt.core.designsystem.clip.ClipPictureWords
import app.albayt.core.designsystem.clip.ClipProgress
import app.albayt.core.designsystem.clip.ClipStage
import app.albayt.core.designsystem.clip.ClipStudio
import app.albayt.core.designsystem.clip.ClipVerses
import app.albayt.core.designsystem.clip.rememberClipStage
import app.albayt.core.designsystem.clip.rememberClipStudio
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.core.ui.ProblemButton
import app.albayt.core.ui.dataOrNull
import app.albayt.core.ui.problem
import app.albayt.core.ui.words
import app.albayt.feature.clip.resources.Res
import app.albayt.feature.clip.resources.clip_ayahs
import app.albayt.feature.clip.resources.clip_back
import app.albayt.feature.clip.resources.clip_failed
import app.albayt.feature.clip.resources.clip_follow
import app.albayt.feature.clip.resources.clip_joined_after
import app.albayt.feature.clip.resources.clip_joined_before
import app.albayt.feature.clip.resources.clip_make
import app.albayt.feature.clip.resources.clip_making
import app.albayt.feature.clip.resources.clip_making_line
import app.albayt.feature.clip.resources.clip_making_waits
import app.albayt.feature.clip.resources.clip_name
import app.albayt.feature.clip.resources.clip_name_line
import app.albayt.feature.clip.resources.clip_off
import app.albayt.feature.clip.resources.clip_on
import app.albayt.feature.clip.resources.clip_pause
import app.albayt.feature.clip.resources.clip_picture
import app.albayt.feature.clip.resources.clip_play
import app.albayt.feature.clip.resources.clip_ready
import app.albayt.feature.clip.resources.clip_reciter
import app.albayt.feature.clip.resources.clip_reciter_name
import app.albayt.feature.clip.resources.clip_retry
import app.albayt.feature.clip.resources.clip_save
import app.albayt.feature.clip.resources.clip_save_failed
import app.albayt.feature.clip.resources.clip_saved
import app.albayt.feature.clip.resources.clip_shape
import app.albayt.feature.clip.resources.clip_share
import app.albayt.feature.clip.resources.clip_stays
import app.albayt.feature.clip.resources.clip_stop
import app.albayt.feature.clip.resources.clip_title
import app.albayt.feature.clip.resources.clip_too_long
import org.jetbrains.compose.resources.stringResource
import app.albayt.core.designsystem.clip.Film as FilmView

/**
 * «مقطع فيديو», stateless (design v10 V2, V4, V5, V6; docs/specs/screens/clip.md). The picture at the top is the clip
 * itself in all of them, drawn by what the film is made with. [positionMs] is how far its sound is, read at each frame
 * while it plays.
 */
@Composable
fun ClipScreen(
    state: ClipUiState,
    onIntent: (ClipIntent) -> Unit,
    positionMs: () -> Long,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    val format = formatter()
    val content = state.content.dataOrNull
    val studio = content?.let {
        val verses = remember(it) { ClipVerses(it.ayahs, it.pages) }
        rememberClipStudio(verses, it.score, it.captions(), state.fonts)
    }
    val stage by rememberClipStage(studio, state.choice)
    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Head(state, format, onIntent)
            when {
                state.film != null -> Ready(state, state.film, stage, onIntent)
                state.making != null -> InTheMaking(state, state.making, stage, studio, format, onIntent)
                content == null && state.content.problem() != null -> NotHere(state, onIntent)
                else -> Setting(state, studio, stage, rememberMoment(state, stage, positionMs), format, onIntent)
            }
        }
        ClipSheets(state, format, onIntent, reducedMotion)
    }
}

@Composable
private fun Head(state: ClipUiState, format: AppFormatter, onIntent: (ClipIntent) -> Unit) {
    val length = state.lengthMs?.let { lengthOf(it, format) }
    TopBar(
        title = stringResource(if (state.film == null) Res.string.clip_title else Res.string.clip_ready),
        back = TopBarBack(stringResource(Res.string.clip_back)) { onIntent(ClipIntent.Back) },
        subtitle = when (state.film) {
            null -> state.place(format)?.let { format.parts(listOfNotNull(it, length)) }
            else -> format.parts(listOfNotNull(length, sizeOf(state.film.clip.bytes, format)))
        },
    )
}

/** «البقرة ١٥٢–١٥٣», or null until the surah's name is read. */
private fun ClipUiState.place(format: AppFormatter): String? =
    content.dataOrNull?.let { format.reference(it.surah.name, run.from, run.to) }

/** Where the clip is now: where its sound is, the two seconds after it, or where it stands. */
@Composable
private fun rememberMoment(state: ClipUiState, stage: ClipStage?, positionMs: () -> Long): () -> Long {
    val playback = state.playback
    val end = state.content.dataOrNull?.score?.lengthMs ?: 0
    var now by remember(playback) { mutableLongStateOf(if (playback == Playback.Playing) positionMs() else end) }
    LaunchedEffect(playback) {
        when (playback) {
            Playback.Playing -> while (true) withFrameNanos { now = positionMs() }
            Playback.Closing -> {
                val begun = withFrameNanos { it }
                while (true) withFrameNanos { now = end + (it - begun) / NANOS_IN_A_MILLI }
            }
            is Playback.Still -> Unit
        }
    }
    return { if (playback is Playback.Still) playback.atMs ?: stage?.posterMs ?: 0 else now }
}

@Composable
private fun pictureWords(state: ClipUiState) = ClipPictureWords(
    what = stringResource(Res.string.clip_picture, state.place(formatter()).orEmpty()),
    play = stringResource(Res.string.clip_play),
    pause = stringResource(Res.string.clip_pause),
)

/** V2: the clip, the six designs, its choices, and the button that makes it. */
@Composable
private fun ColumnScope.Setting(
    state: ClipUiState,
    studio: ClipStudio?,
    stage: ClipStage?,
    moment: () -> Long,
    format: AppFormatter,
    onIntent: (ClipIntent) -> Unit,
) {
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        ClipPicture(
            stage = stage,
            shape = state.choice.shape,
            moment = moment,
            words = pictureWords(state),
            playing = state.playback !is Playback.Still,
            onPress = { onIntent(ClipIntent.PressPicture) },
            modifier = Modifier.padding(top = Space.s6, bottom = Space.s10),
        )
        ClipDesigns(
            studio = studio,
            choice = state.choice,
            name = { stringResource(it.words()) },
            onChoose = { onIntent(ClipIntent.Design(it)) },
            modifier = Modifier.padding(bottom = Space.s10),
        )
        Choices(state, format, onIntent)
        Joined(state)
    }
    if (state.tooLong) {
        Line(stringResource(Res.string.clip_too_long), AppTheme.text.meta, Modifier.padding(top = Space.s8))
    }
    Button(
        stringResource(Res.string.clip_make),
        { studio?.let { onIntent(ClipIntent.Make { it.stage(state.choice).frames() }) } },
        Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter, vertical = Space.s8),
        enabled = studio != null && state.settled != null && !state.tooLong,
    )
}

@Composable
private fun Choices(state: ClipUiState, format: AppFormatter, onIntent: (ClipIntent) -> Unit) = RowList {
    ListRow(
        stringResource(Res.string.clip_ayahs),
        icon = AppIcon.Quran,
        trailing = RowTrailing.Choice(state.place(format).orEmpty()),
        onClick = { onIntent(ClipIntent.Open(ClipSheet.Ayahs)) },
    )
    Divider()
    // There is one reciter whose word times the app holds, so there is nothing to choose, and no arrow.
    ListRow(
        stringResource(Res.string.clip_reciter),
        icon = AppIcon.Reciter,
        trailing = RowTrailing.Value(stringResource(Res.string.clip_reciter_name)),
    )
    Divider()
    ListRow(
        stringResource(Res.string.clip_shape),
        icon = AppIcon.ClipShape,
        trailing = RowTrailing.Choice(stringResource(state.choice.shape.words())),
        onClick = { onIntent(ClipIntent.Open(ClipSheet.Shape)) },
    )
    Divider()
    ListRow(
        stringResource(Res.string.clip_follow),
        icon = AppIcon.ClipFollow,
        trailing = RowTrailing.Choice(stringResource(state.choice.follow.words())),
        onClick = { onIntent(ClipIntent.Open(ClipSheet.Follow)) },
    )
    Divider()
    ListRow(
        stringResource(Res.string.clip_name),
        subtitle = stringResource(Res.string.clip_name_line),
        icon = AppIcon.Mark,
        trailing = RowTrailing.Toggle(
            checked = state.choice.named,
            onCheckedChange = { onIntent(ClipIntent.Named(it)) },
            onLabel = stringResource(Res.string.clip_on),
            offLabel = stringResource(Res.string.clip_off),
        ),
    )
}

/** Where the reciter does not stop at the clip's ends, it says so before the clip is made. */
@Composable
private fun Joined(state: ClipUiState) {
    val score = state.settled?.score?.takeIf { !state.tooLong } ?: return
    val lines = listOfNotNull(
        Res.string.clip_joined_before.takeIf { score.joinedBefore },
        Res.string.clip_joined_after.takeIf { score.joinedAfter },
    )
    lines.forEach { Line(stringResource(it), AppTheme.text.caption, Modifier.padding(top = Space.s8)) }
}

/** V4: the picture faded, how much is done, and the one way out of it. */
@Composable
private fun ColumnScope.InTheMaking(
    state: ClipUiState,
    making: Making,
    stage: ClipStage?,
    studio: ClipStudio?,
    format: AppFormatter,
    onIntent: (ClipIntent) -> Unit,
) {
    val failed = making.problem?.words()
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        StillPicture(state, stage, dim = true)
        Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
            Line(
                stringResource(if (making.problem == null) Res.string.clip_making else Res.string.clip_failed),
                AppTheme.text.subhead,
                color = AppTheme.colors.text,
            )
            when {
                making.problem != null -> failed?.let { Line(it.body, AppTheme.text.meta) }
                making.waits -> Line(stringResource(Res.string.clip_making_waits), AppTheme.text.meta)
            }
        }
        if (making.problem == null) {
            if (!making.waits) {
                // Not read out at each hundredth part: the bar's line is there to be asked for.
                Line(
                    stringResource(Res.string.clip_making_line, format.percent(making.percent)),
                    AppTheme.text.meta,
                )
            }
            ClipProgress(making.percent / WHOLE)
        }
    }
    Column(
        Modifier.padding(horizontal = Space.screenGutter, vertical = Space.s8),
        verticalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        if (failed?.action(ProblemButton.Retry) != null && studio != null) {
            Button(
                stringResource(Res.string.clip_retry),
                { onIntent(ClipIntent.Make { studio.stage(state.choice).frames() }) },
                Modifier.fillMaxWidth(),
            )
        }
        Button(
            stringResource(if (making.problem == null) Res.string.clip_stop else Res.string.clip_back),
            { onIntent(ClipIntent.Stop) },
            Modifier.fillMaxWidth(),
            ButtonKind.Secondary,
        )
    }
}

/** V5: the film itself, and its two ways out of the app. */
@Composable
private fun ColumnScope.Ready(
    state: ClipUiState,
    film: Film,
    stage: ClipStage?,
    onIntent: (ClipIntent) -> Unit,
) = Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
    ClipPicture(
        stage = stage,
        shape = state.choice.shape,
        moment = { stage?.posterMs ?: 0 },
        words = pictureWords(state),
        playing = film.playing,
        onPress = { onIntent(ClipIntent.PressPicture) },
        modifier = Modifier.padding(top = Space.s6, bottom = Space.s10),
        film = { place -> FilmView(film.clip.path, film.playing, { onIntent(ClipIntent.FilmEnded) }, place) },
    )
    Column(
        Modifier.padding(horizontal = Space.screenGutter).padding(top = Space.s10),
        verticalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        Button(
            stringResource(Res.string.clip_share),
            { onIntent(ClipIntent.Share) },
            Modifier.fillMaxWidth(),
            icon = AppIcon.Share,
        )
        if (state.saves) {
            Button(
                stringResource(Res.string.clip_save),
                { onIntent(ClipIntent.Save) },
                Modifier.fillMaxWidth(),
                ButtonKind.Secondary,
                icon = AppIcon.Download,
                enabled = !film.saving && film.said != Saved.Done,
            )
        }
    }
    film.said?.let { said ->
        val line = when (said) {
            Saved.Done -> stringResource(Res.string.clip_saved)
            is Saved.Failed ->
                listOfNotNull(stringResource(Res.string.clip_save_failed), said.problem.words()?.body).joinToString(" ")
        }
        Line(
            line,
            AppTheme.text.meta,
            Modifier.padding(top = Space.s10).semantics { liveRegion = LiveRegionMode.Polite },
            color = AppTheme.colors.text,
        )
    }
    Line(stringResource(Res.string.clip_stays), AppTheme.text.caption, Modifier.padding(vertical = Space.s10))
}

/** The clip as it stands, to be looked at. */
@Composable
private fun StillPicture(state: ClipUiState, stage: ClipStage?, dim: Boolean) = ClipPicture(
    stage = stage,
    shape = state.choice.shape,
    moment = { stage?.posterMs ?: 0 },
    words = pictureWords(state),
    playing = false,
    onPress = null,
    modifier = Modifier.padding(top = Space.s6, bottom = Space.s10),
    dim = dim,
)

@Composable
private fun NotHere(state: ClipUiState, onIntent: (ClipIntent) -> Unit) {
    val words = state.content.problem()?.words()
    EmptyState(
        title = words?.line.orEmpty(),
        body = words?.more,
        action = stringResource(Res.string.clip_retry),
        onAction = { onIntent(ClipIntent.Retry) },
    )
}

/** A line in the middle of the page. */
@Composable
internal fun Line(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = AppTheme.colors.textMuted,
) = BasicText(
    text,
    modifier.fillMaxWidth().padding(horizontal = Space.s24),
    style = style.copy(color = color, textAlign = TextAlign.Center),
)

private const val NANOS_IN_A_MILLI = 1_000_000
private const val WHOLE = 100f
