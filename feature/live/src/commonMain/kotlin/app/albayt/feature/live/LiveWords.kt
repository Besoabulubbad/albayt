package app.albayt.feature.live

import androidx.compose.runtime.Composable
import app.albayt.core.domain.LiveVerse
import app.albayt.core.live.Phase
import app.albayt.core.localization.AppFormatter
import app.albayt.core.ui.Plural
import app.albayt.core.ui.pluralString
import app.albayt.feature.live.resources.Res
import app.albayt.feature.live.resources.live_listeners_many
import app.albayt.feature.live.resources.live_listeners_one
import app.albayt.feature.live.resources.live_listeners_two
import app.albayt.feature.live.resources.live_listeners_zero
import app.albayt.feature.live.resources.live_person_unnamed
import app.albayt.feature.live.resources.live_pill_break
import app.albayt.feature.live.resources.live_pill_on
import app.albayt.feature.live.resources.live_pill_reciting
import app.albayt.feature.live.resources.live_reciter
import app.albayt.feature.live.resources.live_reciter_unnamed
import app.albayt.feature.live.resources.live_strip_count_many
import app.albayt.feature.live.resources.live_strip_count_one
import app.albayt.feature.live.resources.live_strip_count_two
import app.albayt.feature.live.resources.live_verse_said
import org.jetbrains.compose.resources.stringResource

// The lines of a live's page. Every number goes through the app's formatter, a name stands apart from the words
// around it, and no line follows a person's gender: the role is named as a role, and the name comes after a colon
// as the person wrote it (the owner, 26 December 2026).

/** «١٬٤٢٠ يستمعون», under the live's title. */
@Composable
internal fun listenersLine(count: Int, format: AppFormatter): String =
    pluralString(LISTENERS, count, format.number(count))

/** What the pill says of a live that runs: «مباشر ، تلاوة», «مباشر ، استراحة»; «مباشر» where its state is not known. */
@Composable
internal fun pillWords(phase: Phase?): String = when (phase) {
    Phase.Reciting -> stringResource(Res.string.live_pill_reciting)
    Phase.Break, Phase.ReciterAway -> stringResource(Res.string.live_pill_break)
    Phase.Scheduled, Phase.AboutToBegin, Phase.AfterChat, Phase.Ended, null -> stringResource(Res.string.live_pill_on)
}

/** A person on the stage by the name they chose; a reciter with none is named by the role, anyone else as unnamed. */
@Composable
internal fun nameOf(person: OnStage): String = person.name?.takeIf { it.isNotBlank() }
    ?: stringResource(if (person.isReciter) Res.string.live_reciter_unnamed else Res.string.live_person_unnamed)

/** «القارئ: أحمد», as a screen reader hears who recites; «القارئ» for a reciter with no name. */
@Composable
internal fun reciterSaid(person: OnStage, format: AppFormatter): String {
    val name = person.name?.takeIf { it.isNotBlank() } ?: return stringResource(Res.string.live_reciter_unnamed)
    return stringResource(Res.string.live_reciter, format.isolate(name))
}

/** «٣ على المنصة»: how many are on the stage, as a screen reader hears the strip. */
@Composable
internal fun onStageSaid(count: Int, format: AppFormatter): String = pluralString(ON_STAGE, count, format.digits(count))

/** «البقرة ١٥٢»: where an ayah is, as the wheel's chip writes it. */
internal fun placeOf(verse: LiveVerse, format: AppFormatter): String =
    format.reference(verse.surahName, verse.key.ayah)

/** Where an ayah is and then its own words with their marks: what a screen reader hears of a verse on this page. */
@Composable
internal fun verseSaid(verse: LiveVerse, format: AppFormatter): String =
    stringResource(Res.string.live_verse_said, placeOf(verse, format), verse.spoken)

private val LISTENERS = Plural(
    zero = Res.string.live_listeners_zero,
    one = Res.string.live_listeners_one,
    two = Res.string.live_listeners_two,
    few = Res.string.live_listeners_many,
    many = Res.string.live_listeners_many,
    other = Res.string.live_listeners_many,
)

private val ON_STAGE = Plural(
    zero = Res.string.live_strip_count_many,
    one = Res.string.live_strip_count_one,
    two = Res.string.live_strip_count_two,
    few = Res.string.live_strip_count_many,
    many = Res.string.live_strip_count_many,
    other = Res.string.live_strip_count_many,
)
