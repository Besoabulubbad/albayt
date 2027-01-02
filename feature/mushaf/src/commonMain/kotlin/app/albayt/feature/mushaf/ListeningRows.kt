package app.albayt.feature.mushaf

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.core.model.ListenUntil
import app.albayt.core.model.SleepTimer
import app.albayt.core.ui.Plural
import app.albayt.core.ui.ReciterChoices
import app.albayt.core.ui.pluralString
import app.albayt.core.ui.said
import app.albayt.feature.mushaf.resources.Res
import app.albayt.feature.mushaf.resources.reader_choice_change
import app.albayt.feature.mushaf.resources.reader_listen_until
import app.albayt.feature.mushaf.resources.reader_reciter
import app.albayt.feature.mushaf.resources.reader_sheet_title
import app.albayt.feature.mushaf.resources.reader_sleep_ending
import app.albayt.feature.mushaf.resources.reader_sleep_left_few
import app.albayt.feature.mushaf.resources.reader_sleep_left_many
import app.albayt.feature.mushaf.resources.reader_sleep_left_one
import app.albayt.feature.mushaf.resources.reader_sleep_left_two
import app.albayt.feature.mushaf.resources.reader_sleep_minutes
import app.albayt.feature.mushaf.resources.reader_sleep_off
import app.albayt.feature.mushaf.resources.reader_sleep_timer
import app.albayt.feature.mushaf.resources.reader_until_ayah
import app.albayt.feature.mushaf.resources.reader_until_hizb
import app.albayt.feature.mushaf.resources.reader_until_quarter
import app.albayt.feature.mushaf.resources.reader_until_quran
import app.albayt.feature.mushaf.resources.reader_until_surah
import org.jetbrains.compose.resources.stringResource

/**
 * The listening rows of «إعدادات القراءة» (design v10 Q5), first in its list: «القارئ» (ADR 0076), «استمع حتى» and
 * «مؤقت النوم», each with what the player holds under its name and an arrow at its end, as the board draws them. A
 * press opens the row's choices ([ListeningChoiceSheet]). They are not drawn until the player's choices are read.
 *
 * - «مؤقت النوم» says the time left while a timer counts («بقيت ١٢ دقيقة»), in whole minutes, and otherwise what is
 *   chosen.
 * - A screen reader hears the row's name, then what is chosen, and that pressing it changes the choice.
 */
@Composable
internal fun ListeningRowsOfSettings(
    listening: ListeningRows?,
    format: AppFormatter,
    onRow: (ListeningRow) -> Unit,
) {
    if (listening == null) return
    val change = stringResource(Res.string.reader_choice_change)
    ListRow(
        stringResource(Res.string.reader_reciter),
        modifier = Modifier.semantics { onClick(label = change, action = null) },
        subtitle = listening.reciter.said(),
        trailing = RowTrailing.Chevron,
        onClick = { onRow(ListeningRow.Reciter) },
    )
    Divider()
    ListRow(
        stringResource(Res.string.reader_listen_until),
        modifier = Modifier.semantics { onClick(label = change, action = null) },
        subtitle = listening.until.words(listening.untilSurah, format),
        trailing = RowTrailing.Chevron,
        onClick = { onRow(ListeningRow.Until) },
    )
    Divider()
    val left = listening.sleepMinutesLeft
    ListRow(
        stringResource(Res.string.reader_sleep_timer),
        modifier = Modifier.semantics { onClick(label = change, action = null) },
        subtitle = left?.let { pluralString(SleepLeft, it, format.digits(it)) } ?: listening.sleepTimer.words(format),
        trailing = RowTrailing.Chevron,
        onClick = { onRow(ListeningRow.SleepTimer) },
    )
    Divider()
}

/**
 * The choices of a listening row, in a sheet that takes the place of «إعدادات القراءة» (not drawn on the board:
 * docs/design-requests.md, "Decided, not asked"). It is the sheet of «أضف إلى دراسة» (Q3d): the row's name as its
 * head, one list, and a still check on the choice that holds, which a screen reader hears as selected.
 *
 * A press chooses and goes back to the settings, where the row says it. The choice that holds goes back too, so
 * there is always a way back on the sheet itself, beside Back and a tap outside it.
 *
 * «استمع حتى» offers the three ends that need no picking. If the player holds a chosen ayah, it is the fourth row,
 * with its check and the ayah's name: pressing it changes nothing.
 */
@Composable
internal fun ListeningChoiceSheet(
    row: ListeningRow,
    listening: ListeningRows,
    format: AppFormatter,
    onIntent: (MushafIntent) -> Unit,
) {
    // The board keeps 8 between a sheet's head and its list, where a sheet's parts are 12 apart.
    Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        when (row) {
            ListeningRow.Reciter -> {
                SheetHead(stringResource(Res.string.reader_reciter))
                ReciterChoices(listening.reciter) { onIntent(MushafIntent.Choose(ReadingChoice.Who(it))) }
            }
            ListeningRow.Until -> {
                SheetHead(stringResource(Res.string.reader_listen_until))
                UntilChoices(listening, format, onIntent)
            }
            ListeningRow.SleepTimer -> {
                SheetHead(stringResource(Res.string.reader_sleep_timer))
                RowList(inSheet = true) {
                    SleepTimer.entries.forEachIndexed { index, timer ->
                        if (index > 0) Divider()
                        Choice(timer.words(format), chosen = timer == listening.sleepTimer) {
                            onIntent(MushafIntent.Choose(ReadingChoice.Sleep(timer)))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UntilChoices(listening: ListeningRows, format: AppFormatter, onIntent: (MushafIntent) -> Unit) {
    val held = listening.until
    RowList(inSheet = true) {
        ListenEnd.entries.forEachIndexed { index, end ->
            if (index > 0) Divider()
            Choice(end.until.words(surah = null, format), chosen = end.until == held) {
                onIntent(MushafIntent.Choose(ReadingChoice.Until(end)))
            }
        }
        if (held is ListenUntil.Ayah) {
            Divider()
            Choice(
                title = stringResource(Res.string.reader_until_ayah),
                chosen = true,
                about = listening.untilSurah?.let { held.words(it, format) },
            ) { onIntent(MushafIntent.ListeningChoices(row = null)) }
        }
    }
}

/** One choice of a row: its words, [about] it under them, and the check when it is the one that holds. */
@Composable
private fun Choice(title: String, chosen: Boolean, about: String? = null, onClick: () -> Unit) = ListRow(
    title = title,
    // The phone's own word says which choice holds.
    modifier = Modifier.semantics { selected = chosen },
    subtitle = about,
    trailing = if (chosen) RowTrailing.Check else RowTrailing.None,
    onClick = onClick,
)

/**
 * «القرآن كله ، ويتكرر», «نهاية السورة», «نهاية الحزب», «نهاية الربع»;
 * a chosen ayah by its name, «البقرة ، الآية ٢٥٥», as the ayah's sheet
 * names it, or «آية أختارها» while its [surah]'s name is not known.
 */
@Composable
private fun ListenUntil.words(surah: String?, format: AppFormatter): String = when (this) {
    ListenUntil.WholeQuran -> stringResource(Res.string.reader_until_quran)
    ListenUntil.SurahEnd -> stringResource(Res.string.reader_until_surah)
    ListenUntil.HizbEnd -> stringResource(Res.string.reader_until_hizb)
    ListenUntil.QuarterEnd -> stringResource(Res.string.reader_until_quarter)
    is ListenUntil.Ayah -> if (surah != null) {
        stringResource(Res.string.reader_sheet_title, format.surah(surah), format.digits(key.ayah))
    } else {
        stringResource(Res.string.reader_until_ayah)
    }
}

/** «متوقف», or «١٥ دقيقة». */
@Composable
private fun SleepTimer.words(format: AppFormatter): String = when (this) {
    SleepTimer.Off -> stringResource(Res.string.reader_sleep_off)
    else -> stringResource(Res.string.reader_sleep_minutes, format.digits(minutes))
}

/**
 * The time left on a timer that counts: «بقيت دقيقة واحدة»، «بقيت دقيقتان»، «بقيت ٥ دقائق»، «بقيت ١٢ دقيقة». With
 * none left the ayah being recited is heard to its end: «حتى نهاية الآية».
 */
private val SleepLeft = Plural(
    zero = Res.string.reader_sleep_ending,
    one = Res.string.reader_sleep_left_one,
    two = Res.string.reader_sleep_left_two,
    few = Res.string.reader_sleep_left_few,
    many = Res.string.reader_sleep_left_many,
    other = Res.string.reader_sleep_left_many,
)
