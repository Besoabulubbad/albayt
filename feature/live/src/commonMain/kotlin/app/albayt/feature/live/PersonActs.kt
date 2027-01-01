package app.albayt.feature.live

import androidx.compose.runtime.Composable
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.LocalReducedMotion
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.component.lastOf
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.live.PersonId
import app.albayt.core.localization.AppFormatter
import app.albayt.feature.live.resources.Res
import app.albayt.feature.live.resources.live_mic_closed
import app.albayt.feature.live.resources.live_mic_open
import app.albayt.feature.live.resources.recite_mute
import app.albayt.feature.live.resources.recite_mute_note
import app.albayt.feature.live.resources.recite_remove
import app.albayt.feature.live.resources.recite_remove_no
import app.albayt.feature.live.resources.recite_remove_note
import app.albayt.feature.live.resources.recite_remove_title
import app.albayt.feature.live.resources.recite_remove_yes
import app.albayt.feature.live.resources.recite_take_down
import app.albayt.feature.live.resources.recite_take_down_note
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** What whoever runs the live does about one person of its stage: the reciter in his room, a moderator from M5. */
internal class PersonActs(
    val close: () -> Unit,
    val mute: (PersonId) -> Unit,
    val takeDown: (PersonId) -> Unit,
    val askRemove: () -> Unit,
    val remove: (PersonId) -> Unit,
)

/**
 * What may be done about a [person] of the stage (S5, M5, by the rules: "mute, take down, remove", and never the
 * reciter): each with what comes of it. Removing cannot be undone, so it is asked once more in the same sheet
 * ([removing]). While something of it is on its way ([busy]) nothing takes another press.
 */
@Composable
internal fun PersonActsSheet(
    person: OnStage?,
    removing: Boolean,
    busy: Boolean,
    acts: PersonActs,
    format: AppFormatter,
    still: Boolean,
) {
    val shown = lastOf(person)
    val asksOnceMore = lastOf(removing.takeIf { person != null }) == true
    ModalSheet(
        visible = person != null,
        onDismiss = acts.close,
        reducedMotion = still || LocalReducedMotion.current,
        actions = {
            if (asksOnceMore && shown != null) {
                TwoAnswers(
                    stay = stringResource(Res.string.recite_remove_no),
                    go = stringResource(Res.string.recite_remove_yes),
                    enabled = !busy,
                    onStay = acts.close,
                    onGo = { acts.remove(shown.id) },
                )
            }
        },
    ) {
        if (shown == null) return@ModalSheet
        if (asksOnceMore) {
            SheetText(
                title = stringResource(Res.string.recite_remove_title),
                text = format.parts(nameOf(shown), stringResource(Res.string.recite_remove_note)),
            )
            return@ModalSheet
        }
        SheetText(
            title = nameOf(shown),
            text = stringResource(if (shown.micOpen) Res.string.live_mic_open else Res.string.live_mic_closed),
        )
        val offered = listOfNotNull(
            Act(Res.string.recite_mute, Res.string.recite_mute_note, AppIcon.MicClosed) { acts.mute(shown.id) }
                .takeIf { shown.micOpen },
            Act(Res.string.recite_take_down, Res.string.recite_take_down_note, AppIcon.Listeners) {
                acts.takeDown(shown.id)
            },
            Act(
                Res.string.recite_remove,
                Res.string.recite_remove_note,
                AppIcon.SignOut,
                danger = true,
                acts.askRemove,
            ),
        )
        RowList(inSheet = true) {
            offered.forEachIndexed { index, act ->
                if (index > 0) Divider()
                ListRow(
                    title = stringResource(act.title),
                    subtitle = stringResource(act.note),
                    icon = act.icon,
                    danger = act.danger,
                    onClick = act.does.takeIf { !busy },
                )
            }
        }
    }
}

private class Act(
    val title: StringResource,
    val note: StringResource,
    val icon: AppIcon,
    val danger: Boolean = false,
    val does: () -> Unit,
)
